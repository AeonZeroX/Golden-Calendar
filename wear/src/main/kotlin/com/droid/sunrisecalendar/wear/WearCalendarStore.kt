package com.droid.sunrisecalendar.wear

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Wearable
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import org.json.JSONObject

data class WearCalendarEvent(
    val id: String,
    val title: String,
    val dateIso: String,
    val startTimeIso: String,
    val endTimeIso: String,
    val timeRange: String,
    val isAllDay: Boolean = false,
    val location: String = "",
    val platform: String = "GOOGLE_CALENDAR",
    val platformLabel: String = "GCal",
    val colorHex: Long = 0xFFFF5A36,
    val rsvp: String = "GOING",
    val isTask: Boolean = false,
    val isCompleted: Boolean = false,
    val meetingUrl: String = ""
)

data class WearWeatherSnapshot(
    val location: String = "San Francisco, CA",
    val tempDisplay: String = "70°F",
    val icon: String = "☀️",
    val condition: String = "Sunny",
    val summary: String = "70°F · Sunny"
)

data class WearCalendarSnapshot(
    val updatedAtMs: Long = 0L,
    val todayIso: String = LocalDate.now().toString(),
    val accentHex: Long = 0xFFFF5A36,
    val showWeatherOnTile: Boolean = true,
    val hapticReminders: Boolean = true,
    val quickActionsEnabled: Boolean = true,
    val complicationStyle: String = "WEATHER_AND_NEXT",
    val weather: WearWeatherSnapshot = WearWeatherSnapshot(),
    val events: List<WearCalendarEvent> = emptyList()
)

/**
 * Companion local store & Wearable MessageClient bridge for Golden Calendar on Wear OS.
 * Syncs with the main Android Golden Calendar companion app (`sunrise_calendar_phone_app`).
 */
object WearCalendarStore {
    const val PREFS_NAME = "sunrise_wear_snapshot_prefs"
    const val KEY_SNAPSHOT_JSON = "wear_snapshot_json"

    const val CAPABILITY_PHONE_APP = "sunrise_calendar_phone_app"
    const val PATH_SYNC_SNAPSHOT = "/sunrise/wear/sync"
    const val PATH_ACTION_RSVP = "/sunrise/wear/action/rsvp"
    const val PATH_ACTION_TOGGLE_TASK = "/sunrise/wear/action/toggle_task"
    const val PATH_ACTION_QUICK_EVENT = "/sunrise/wear/action/quick_event"
    const val PATH_ACTION_SNOOZE = "/sunrise/wear/action/snooze"
    const val PATH_ACTION_REQUEST_SYNC = "/sunrise/wear/action/request_sync"
    const val KEY_PAYLOAD_JSON = "payload_json"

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

    fun parseSnapshotJson(json: String): WearCalendarSnapshot {
        val clean = json.trim()
        if (clean.isBlank()) return defaultStandaloneSnapshot()
        return runCatching {
            val root = JSONObject(clean)
            val wObj = root.optJSONObject("weather")
            val weather = WearWeatherSnapshot(
                location = wObj?.optString("location").orEmpty().ifBlank { "Local Weather" },
                tempDisplay = wObj?.optString("tempDisplay").orEmpty().ifBlank { "70°F" },
                icon = wObj?.optString("icon").orEmpty().ifBlank { "☀️" },
                condition = wObj?.optString("condition").orEmpty().ifBlank { "Clear" },
                summary = wObj?.optString("summary").orEmpty().ifBlank { "70°F · Clear" }
            )
            val list = mutableListOf<WearCalendarEvent>()
            val arr = root.optJSONArray("events")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val ev = arr.optJSONObject(i) ?: continue
                    list.add(
                        WearCalendarEvent(
                            id = ev.optString("id"),
                            title = ev.optString("title", "Event"),
                            dateIso = ev.optString("date", LocalDate.now().toString()),
                            startTimeIso = ev.optString("startTime", "09:00"),
                            endTimeIso = ev.optString("endTime", "10:00"),
                            timeRange = ev.optString("timeRange", "9:00 AM"),
                            isAllDay = ev.optBoolean("isAllDay", false),
                            location = ev.optString("location", ""),
                            platform = ev.optString("platform", "GOOGLE_CALENDAR"),
                            platformLabel = ev.optString("platformLabel", "GCal"),
                            colorHex = ev.optLong("colorHex", 0xFFFF5A36),
                            rsvp = ev.optString("rsvp", "GOING"),
                            isTask = ev.optBoolean("isTask", false),
                            isCompleted = ev.optBoolean("isCompleted", false),
                            meetingUrl = ev.optString("meetingUrl", "")
                        )
                    )
                }
            }
            WearCalendarSnapshot(
                updatedAtMs = root.optLong("updatedAtMs", System.currentTimeMillis()),
                todayIso = root.optString("todayIso", LocalDate.now().toString()),
                accentHex = root.optLong("accentHex", 0xFFFF5A36),
                showWeatherOnTile = root.optBoolean("showWeatherOnTile", true),
                hapticReminders = root.optBoolean("hapticReminders", true),
                quickActionsEnabled = root.optBoolean("quickActionsEnabled", true),
                complicationStyle = root.optString("complicationStyle", "WEATHER_AND_NEXT"),
                weather = weather,
                events = list
            )
        }.getOrElse { defaultStandaloneSnapshot() }
    }

    fun toSnapshotJson(snapshot: WearCalendarSnapshot): String {
        val eventsJson = snapshot.events.joinToString(prefix = "[", postfix = "]") { ev ->
            """{
                "id":"${jsonEscape(ev.id)}",
                "title":"${jsonEscape(ev.title)}",
                "date":"${jsonEscape(ev.dateIso)}",
                "startTime":"${jsonEscape(ev.startTimeIso)}",
                "endTime":"${jsonEscape(ev.endTimeIso)}",
                "timeRange":"${jsonEscape(ev.timeRange)}",
                "isAllDay":${ev.isAllDay},
                "location":"${jsonEscape(ev.location)}",
                "platform":"${jsonEscape(ev.platform)}",
                "platformLabel":"${jsonEscape(ev.platformLabel)}",
                "colorHex":${ev.colorHex},
                "rsvp":"${jsonEscape(ev.rsvp)}",
                "isTask":${ev.isTask},
                "isCompleted":${ev.isCompleted},
                "meetingUrl":"${jsonEscape(ev.meetingUrl)}"
            }""".replace("\n", "").replace("                ", "")
        }
        return """{
            "version":1,
            "updatedAtMs":${snapshot.updatedAtMs},
            "todayIso":"${jsonEscape(snapshot.todayIso)}",
            "accentHex":${snapshot.accentHex},
            "showWeatherOnTile":${snapshot.showWeatherOnTile},
            "hapticReminders":${snapshot.hapticReminders},
            "quickActionsEnabled":${snapshot.quickActionsEnabled},
            "complicationStyle":"${jsonEscape(snapshot.complicationStyle)}",
            "weather":{
                "location":"${jsonEscape(snapshot.weather.location)}",
                "tempDisplay":"${jsonEscape(snapshot.weather.tempDisplay)}",
                "icon":"${jsonEscape(snapshot.weather.icon)}",
                "condition":"${jsonEscape(snapshot.weather.condition)}",
                "summary":"${jsonEscape(snapshot.weather.summary)}"
            },
            "events":$eventsJson
        }""".replace("\n", "").replace("            ", "")
    }

    fun defaultStandaloneSnapshot(today: LocalDate = LocalDate.now()): WearCalendarSnapshot =
        WearCalendarSnapshot(
            updatedAtMs = 0L,
            todayIso = today.toString(),
            weather = WearWeatherSnapshot(
                location = "Open Phone to Sync",
                tempDisplay = "☀️",
                icon = "☀️",
                condition = "Ready",
                summary = "Sync with Golden Calendar on phone"
            ),
            events = emptyList()
        )

    fun loadSnapshot(context: Context): WearCalendarSnapshot {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SNAPSHOT_JSON, "")
            .orEmpty()
        return if (raw.isBlank()) defaultStandaloneSnapshot() else parseSnapshotJson(raw)
    }

    fun saveSnapshotJson(context: Context, json: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SNAPSHOT_JSON, json)
            .apply()
    }

    fun saveSnapshot(context: Context, snapshot: WearCalendarSnapshot) {
        saveSnapshotJson(context, toSnapshotJson(snapshot))
    }

    fun nextUpcomingEvent(
        snapshot: WearCalendarSnapshot,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): WearCalendarEvent? {
        val todayStr = today.toString()
        val todayCandidates = snapshot.events.filter { ev ->
            ev.dateIso == todayStr && !ev.isCompleted && ev.rsvp != "DECLINED"
        }.filter { ev ->
            if (ev.isAllDay) true else {
                val end = runCatching { LocalTime.parse(ev.endTimeIso) }.getOrNull()
                end == null || !end.isBefore(nowTime)
            }
        }
        return todayCandidates.firstOrNull()
            ?: snapshot.events.firstOrNull { !it.isCompleted && it.rsvp != "DECLINED" }
    }

    fun formatCountdownLabel(
        event: WearCalendarEvent,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): String {
        if (event.isAllDay) return "All day"
        if (event.dateIso != today.toString()) return event.dateIso
        val start = runCatching { LocalTime.parse(event.startTimeIso) }.getOrNull() ?: return event.timeRange
        val mins = Duration.between(nowTime, start).toMinutes()
        return when {
            mins in -45..0 -> "Happening now"
            mins in 1..59 -> "In ${mins} min"
            mins in 60..240 -> "In ${mins / 60}h ${mins % 60}m"
            else -> start.format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
        }
    }

    fun dailyProgressFraction(snapshot: WearCalendarSnapshot, today: LocalDate = LocalDate.now()): Pair<Int, Int> {
        val todayStr = today.toString()
        val todayItems = snapshot.events.filter { it.dateIso == todayStr }
        if (todayItems.isEmpty()) return 0 to 0
        val completed = todayItems.count { it.isCompleted }
        return completed to todayItems.size
    }

    fun buildRsvpActionJson(eventId: String, rsvp: String): String =
        """{"eventId":"${jsonEscape(eventId)}","rsvp":"${jsonEscape(rsvp)}"}"""

    fun buildToggleTaskActionJson(eventId: String): String =
        """{"eventId":"${jsonEscape(eventId)}"}"""

    fun buildQuickEventActionJson(title: String, durationMinutes: Int): String =
        """{"title":"${jsonEscape(title)}","durationMinutes":$durationMinutes}"""

    fun buildSnoozeActionJson(eventId: String, snoozeMinutes: Int = 10): String =
        """{"eventId":"${jsonEscape(eventId)}","snoozeMinutes":$snoozeMinutes}"""

    fun updateEventRsvpLocally(context: Context, eventId: String, newRsvp: String): WearCalendarSnapshot {
        val current = loadSnapshot(context)
        val updated = current.copy(
            events = current.events.map { if (it.id == eventId) it.copy(rsvp = newRsvp) else it }
        )
        saveSnapshot(context, updated)
        return updated
    }

    fun toggleTaskLocally(context: Context, eventId: String): WearCalendarSnapshot {
        val current = loadSnapshot(context)
        val updated = current.copy(
            events = current.events.map { if (it.id == eventId) it.copy(isCompleted = !it.isCompleted) else it }
        )
        saveSnapshot(context, updated)
        return updated
    }

    fun addQuickEventLocally(
        context: Context,
        title: String,
        durationMinutes: Int = 30,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): WearCalendarSnapshot {
        val current = loadSnapshot(context)
        val start = nowTime.plusMinutes(5).withSecond(0).withNano(0)
        val end = start.plusMinutes(durationMinutes.toLong())
        val fmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        val isTask = title.startsWith("Task:", ignoreCase = true)
        val cleanTitle = title.removePrefix("Task:").removePrefix("task:").trim().ifBlank { title }
        val newEvent = WearCalendarEvent(
            id = "wear-local-${System.currentTimeMillis()}",
            title = cleanTitle,
            dateIso = today.toString(),
            startTimeIso = start.toString(),
            endTimeIso = end.toString(),
            timeRange = "${start.format(fmt)} – ${end.format(fmt)}",
            platform = if (isTask) "TASKS" else "GOOGLE_CALENDAR",
            platformLabel = if (isTask) "Task" else "Watch",
            colorHex = if (isTask) 0xFF00BFA5 else current.accentHex,
            rsvp = "GOING",
            isTask = isTask,
            isCompleted = false
        )
        val updated = current.copy(events = listOf(newEvent) + current.events)
        saveSnapshot(context, updated)
        return updated
    }

    /** Discovers the paired Android phone running Golden Calendar companion app, if reachable. */
    fun discoverPairedPhoneName(context: Context): String = runCatching {
        val capInfo = Tasks.await(
            Wearable.getCapabilityClient(context)
                .getCapability(CAPABILITY_PHONE_APP, com.google.android.gms.wearable.CapabilityClient.FILTER_REACHABLE),
            3,
            TimeUnit.SECONDS
        )
        val capNode = capInfo.nodes.firstOrNull { it.isNearby } ?: capInfo.nodes.firstOrNull()
        if (capNode != null) return capNode.displayName
        val nodes = Tasks.await(Wearable.getNodeClient(context).connectedNodes, 3, TimeUnit.SECONDS)
        nodes.firstOrNull { it.isNearby }?.displayName ?: nodes.firstOrNull()?.displayName ?: ""
    }.getOrDefault("")

    /** Sends an action message from Wear OS companion app to paired Android Phone over Wearable MessageClient (off main thread). */
    fun sendActionToPhone(context: Context, path: String, payloadJson: String = "{}"): Boolean = runCatching {
        val nodes = Tasks.await(Wearable.getNodeClient(context).connectedNodes, 3, TimeUnit.SECONDS)
        if (nodes.isEmpty()) return false
        val bytes = payloadJson.toByteArray(Charsets.UTF_8)
        nodes.forEach { node ->
            Tasks.await(Wearable.getMessageClient(context).sendMessage(node.id, path, bytes), 3, TimeUnit.SECONDS)
        }
        true
    }.getOrDefault(false)
}
