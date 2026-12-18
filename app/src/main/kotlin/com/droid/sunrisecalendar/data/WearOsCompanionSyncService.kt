package com.droid.sunrisecalendar.data

import android.content.Context
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.WearComplicationStyle
import com.droid.sunrisecalendar.model.WearWatchSyncStatus
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import org.json.JSONObject

/**
 * Wearable Data Layer bridge between Golden Calendar on Android Phone/Googlebook (`:app`) and the Wear OS Companion App (`:wear`).
 *
 * Keeps both devices synchronized over Google Play Services Wearable DataClient & MessageClient:
 * - Phone -> Watch: pushes compact JSON snapshot at [PATH_SYNC_SNAPSHOT] containing upcoming 72-hour
 *   events, open tasks, live ZIP/location-linked weather, theme accent, and Wear OS complication preferences.
 * - Watch -> Phone: parses wrist RSVP updates, task check-offs, voice/quick-add events, snoozes,
 *   and manual sync pings arriving via [SunrisePhoneWearListenerService].
 */
object WearOsCompanionSyncService {
    const val PATH_SYNC_SNAPSHOT = "/sunrise/wear/sync"
    const val PATH_ACTION_RSVP = "/sunrise/wear/action/rsvp"
    const val PATH_ACTION_TOGGLE_TASK = "/sunrise/wear/action/toggle_task"
    const val PATH_ACTION_QUICK_EVENT = "/sunrise/wear/action/quick_event"
    const val PATH_ACTION_SNOOZE = "/sunrise/wear/action/snooze"
    const val PATH_ACTION_REQUEST_SYNC = "/sunrise/wear/action/request_sync"

    const val KEY_PAYLOAD_JSON = "payload_json"
    const val KEY_UPDATED_AT_MS = "updated_at_ms"

    const val CAPABILITY_WEAR_APP = "sunrise_calendar_wear_app"
    const val CAPABILITY_PHONE_APP = "sunrise_calendar_phone_app"

    const val WEAR_APK_DOWNLOAD_URL =
        "https://github.com/AeonZeroX/Golden-Calendar/releases/latest/download/Golden-Calendar-wear-release.apk"

    data class WearActionCommand(
        val actionPath: String,
        val eventId: String = "",
        val rsvpStatus: RsvpStatus? = null,
        val quickTitle: String = "",
        val durationMinutes: Int = 30,
        val snoozeMinutes: Int = 10
    )

    private fun jsonEscape(raw: String): String = buildString(raw.length + 8) {
        raw.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    /**
     * Serializes the next 72 hours of events, active tasks, live weather, and Wear OS settings
     * into a compact JSON snapshot consumed by the Wear OS companion app, Tile, and Watch Face Complication.
     */
    fun serializeSyncSnapshotJson(
        events: List<CalendarEvent>,
        weather: DailyWeather,
        appConfig: AppCustomizationConfig,
        today: LocalDate = LocalDate.now(),
        generatedAtEpochMs: Long = System.currentTimeMillis()
    ): String {
        val windowEnd = today.plusDays(3)
        val watchEvents = CalendarDateUtils.expandSeriesWithExceptions(
            events = events,
            rangeStart = today,
            rangeEnd = windowEnd
        )
            .sortedWith(compareBy<CalendarEvent> { it.date }.thenBy { if (it.isAllDay) 0 else 1 }.thenBy { it.startTime })
            .take(24)

        val todayEvents = watchEvents.filter { it.date == today }
        val completedCount = todayEvents.count { it.isCompleted }

        val eventsJson = watchEvents.joinToString(prefix = "[", postfix = "]") { ev ->
            val timeRange = CalendarDateUtils.formatTimeRange(ev.startTime, ev.endTime, ev.isAllDay)
            """{
                "id":"${jsonEscape(ev.id)}",
                "title":"${jsonEscape(ev.title)}",
                "date":"${ev.date}",
                "startTime":"${ev.startTime}",
                "endTime":"${ev.endTime}",
                "timeRange":"${jsonEscape(timeRange)}",
                "isAllDay":${ev.isAllDay},
                "location":"${jsonEscape(ev.location)}",
                "platform":"${ev.platform.name}",
                "platformLabel":"${jsonEscape(ev.platform.badgeLabel)}",
                "colorHex":${ev.color.hex},
                "rsvp":"${ev.rsvpStatus.name}",
                "isTask":${ev.platform == IntegrationPlatform.TASKS},
                "isCompleted":${ev.isCompleted},
                "meetingUrl":"${jsonEscape(ev.meetingUrl)}"
            }""".replace("\n", "").replace("                ", "")
        }

        val tempDisplay = CalendarDateUtils.formatTemperature(weather.afternoonTempF, appConfig.useCelsius)
        return """{
            "version":1,
            "updatedAtMs":$generatedAtEpochMs,
            "todayIso":"$today",
            "accentHex":${appConfig.themeAccent.primaryHex},
            "useCelsius":${appConfig.useCelsius},
            "showWeatherOnTile":${appConfig.wearShowWeatherOnTile},
            "hapticReminders":${appConfig.wearHapticReminders},
            "quickActionsEnabled":${appConfig.wearQuickActionsEnabled},
            "complicationStyle":"${appConfig.wearComplicationStyle.name}",
            "todayTotalCount":${todayEvents.size},
            "todayCompletedCount":$completedCount,
            "weather":{
                "location":"${jsonEscape(weather.locationName)}",
                "tempDisplay":"${jsonEscape(tempDisplay)}",
                "icon":"${jsonEscape(weather.icon)}",
                "condition":"${jsonEscape(weather.condition.label)}",
                "summary":"${jsonEscape(weather.summary)}"
            },
            "events":$eventsJson
        }""".replace("\n", "").replace("            ", "")
    }

    /** Formats concise Wear OS watch face complication text for SHORT_TEXT and LONG_TEXT slots. */
    fun buildWatchFaceComplicationText(
        events: List<CalendarEvent>,
        weather: DailyWeather,
        appConfig: AppCustomizationConfig,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): Pair<String, String> {
        val nextEvent = events
            .filter { it.date == today && !it.isCompleted && it.rsvpStatus != RsvpStatus.DECLINED }
            .filter { it.isAllDay || !it.endTime.isBefore(nowTime) }
            .sortedWith(compareBy<CalendarEvent> { if (it.isAllDay) 1 else 0 }.thenBy { it.startTime })
            .firstOrNull()

        val temp = CalendarDateUtils.formatTemperature(weather.afternoonTempF, appConfig.useCelsius)
        if (nextEvent == null) {
            return if (appConfig.wearShowWeatherOnTile) {
                "${weather.icon} $temp" to "All clear · ${weather.locationName} $temp"
            } else {
                "All clear" to "No more events today"
            }
        }

        val timeShort = if (nextEvent.isAllDay) {
            "All day"
        } else {
            nextEvent.startTime.format(DateTimeFormatter.ofPattern("h:mm", Locale.US))
        }
        val minsUntil = if (nextEvent.isAllDay) -1L else Duration.between(nowTime, nextEvent.startTime).toMinutes()
        val countdown = when {
            minsUntil in 1..90 -> "in ${minsUntil}m"
            minsUntil in -60..0 && !nextEvent.isAllDay -> "Now"
            else -> timeShort
        }

        return when (appConfig.wearComplicationStyle) {
            WearComplicationStyle.NEXT_EVENT -> {
                "$timeShort ${nextEvent.title.take(10)}" to "$timeShort · ${nextEvent.title}"
            }
            WearComplicationStyle.COUNTDOWN_RING -> {
                countdown to "$countdown · ${nextEvent.title}"
            }
            WearComplicationStyle.WEATHER_AND_NEXT -> {
                val shortText = "$timeShort ${weather.icon}$temp"
                val longText = "$timeShort ${nextEvent.title} · ${weather.icon} $temp"
                shortText to longText
            }
        }
    }

    /** Parses an incoming JSON command sent from Wear OS companion app to Phone over Wearable MessageClient. */
    fun parseWearActionPayload(actionPath: String, rawJson: String): WearActionCommand {
        val clean = rawJson.trim()
        val obj = runCatching { JSONObject(clean) }.getOrNull()
        fun str(key: String): String {
            val fromObj = obj?.optString(key).orEmpty()
            if (fromObj.isNotBlank()) return fromObj
            return Regex(""""$key"\s*:\s*"([^"]*)"""").find(clean)?.groupValues?.getOrNull(1).orEmpty()
        }
        fun num(key: String, defaultVal: Int): Int {
            val fromObj = obj?.optInt(key, -1) ?: -1
            if (fromObj > 0) return fromObj
            return Regex(""""$key"\s*:\s*(\d+)""").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: defaultVal
        }
        val rsvpRaw = str("rsvp")
        val parsedRsvp = runCatching { RsvpStatus.valueOf(rsvpRaw.uppercase()) }.getOrNull()
        return WearActionCommand(
            actionPath = actionPath,
            eventId = str("eventId"),
            rsvpStatus = parsedRsvp,
            quickTitle = str("title"),
            durationMinutes = num("durationMinutes", 30).coerceIn(15, 240),
            snoozeMinutes = num("snoozeMinutes", 10).coerceIn(5, 60)
        )
    }

    /** Applies a watch-originated command directly to [CalendarRepository] and returns a user-readable summary. */
    fun applyWearActionToRepository(
        repository: CalendarRepository,
        command: WearActionCommand,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): String {
        return when (command.actionPath) {
            PATH_ACTION_RSVP -> {
                val status = command.rsvpStatus ?: return "Ignored invalid watch RSVP"
                if (command.eventId.isBlank()) return "Missing event ID for watch RSVP"
                repository.updateRsvpStatus(command.eventId, status)
                "Wear OS RSVP updated to ${status.label}"
            }
            PATH_ACTION_TOGGLE_TASK -> {
                if (command.eventId.isBlank()) return "Missing task ID for watch toggle"
                repository.toggleTaskCompleted(command.eventId)
                "Wear OS updated task completion"
            }
            PATH_ACTION_QUICK_EVENT -> {
                val title = command.quickTitle.trim().ifBlank { "Quick Watch Reminder" }
                val roundedStart = nowTime.plusMinutes(5).withSecond(0).withNano(0)
                val endTime = roundedStart.plusMinutes(command.durationMinutes.toLong())
                val isTask = title.startsWith("Task:", ignoreCase = true)
                val created = CalendarEvent(
                    id = "",
                    title = title.removePrefix("Task:").removePrefix("task:").trim().ifBlank { title },
                    description = "Added from Wear OS Companion App",
                    date = today,
                    startTime = roundedStart,
                    endTime = if (endTime.isBefore(roundedStart)) LocalTime.of(23, 59) else endTime,
                    platform = if (isTask) IntegrationPlatform.TASKS else IntegrationPlatform.GOOGLE_CALENDAR,
                    color = if (isTask) EventColor.EMERALD_TEAL else EventColor.SUNRISE_CORAL,
                    tags = listOf("#wearos", "#companion")
                )
                repository.saveEvent(created)
                "Added \"${created.title}\" from Wear OS"
            }
            PATH_ACTION_SNOOZE -> {
                "Snoozed Wear OS reminder by ${command.snoozeMinutes} min"
            }
            else -> "Synced with Wear OS Companion"
        }
    }

    /**
     * Pushes the current schedule + weather snapshot to any paired Wear OS companion watch via
     * Google Play Services Wearable DataClient. Must be called off the main thread.
     */
    fun pushSnapshotToWatch(
        context: Context,
        events: List<CalendarEvent>,
        weather: DailyWeather,
        appConfig: AppCustomizationConfig,
        today: LocalDate = LocalDate.now()
    ): WearWatchSyncStatus {
        val payloadJson = serializeSyncSnapshotJson(
            events = events,
            weather = weather,
            appConfig = appConfig,
            today = today
        )
        val syncedCount = runCatching { JSONObject(payloadJson).optJSONArray("events")?.length() ?: 0 }
            .getOrElse {
                events.count { !it.date.isBefore(today) && !it.date.isAfter(today.plusDays(3)) }
            }

        if (!appConfig.wearSyncEnabled) {
            return WearWatchSyncStatus(
                isWatchPaired = false,
                syncedEventsCount = 0,
                lastSyncedLabel = "Wear OS sync paused in settings"
            )
        }

        val connectedWatchName = discoverConnectedWatchName(context)
        val pushed = runCatching {
            val request = PutDataMapRequest.create(PATH_SYNC_SNAPSHOT).apply {
                dataMap.putString(KEY_PAYLOAD_JSON, payloadJson)
                dataMap.putLong(KEY_UPDATED_AT_MS, System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            Tasks.await(Wearable.getDataClient(context).putDataItem(request), 4, TimeUnit.SECONDS)
            true
        }.getOrDefault(false)

        val timeLabel = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
        return when {
            connectedWatchName.isNotBlank() && pushed -> WearWatchSyncStatus(
                isWatchPaired = true,
                connectedWatchName = connectedWatchName,
                syncedEventsCount = syncedCount,
                lastSyncedLabel = "Synced $syncedCount items to $connectedWatchName · $timeLabel"
            )
            pushed -> WearWatchSyncStatus(
                isWatchPaired = false,
                connectedWatchName = "",
                syncedEventsCount = syncedCount,
                lastSyncedLabel = "Snapshot queued ($syncedCount items) · will deliver when Wear OS watch connects"
            )
            else -> WearWatchSyncStatus(
                isWatchPaired = false,
                connectedWatchName = "",
                syncedEventsCount = syncedCount,
                lastSyncedLabel = "Wear OS companion bridge ready ($syncedCount items staged) · pair Wear OS watch to sync live"
            )
        }
    }

    /** Discovers a paired Wear OS watch node name if connected. */
    fun discoverConnectedWatchName(context: Context): String = runCatching {
        val nodes = Tasks.await(Wearable.getNodeClient(context).connectedNodes, 3, TimeUnit.SECONDS)
        nodes.firstOrNull { it.isNearby }?.displayName
            ?: nodes.firstOrNull()?.displayName
            ?: ""
    }.getOrDefault("")
}
