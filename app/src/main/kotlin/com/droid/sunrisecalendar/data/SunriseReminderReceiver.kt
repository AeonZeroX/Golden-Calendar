package com.droid.sunrisecalendar.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.droid.sunrisecalendar.MainActivity
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.StartingEventNotificationAlert
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

data class ScheduledEventAlarm(
    val alarmKey: String,
    val eventId: String,
    val eventTitle: String,
    val platformName: String,
    val startTimeLabel: String,
    val reminderMinutes: Int,
    val triggerAtMillis: Long,
    val eventStartMillis: Long
)

object SunriseAlarmScheduler {
    const val ACTION_EVENT_REMINDER = "com.droid.sunrisecalendar.ACTION_EVENT_REMINDER"
    const val EXTRA_ALARM_KEY = "extra_alarm_key"
    const val EXTRA_EVENT_ID = "extra_event_id"
    const val EXTRA_EVENT_TITLE = "extra_event_title"
    const val EXTRA_PLATFORM_NAME = "extra_platform_name"
    const val EXTRA_START_TIME_LABEL = "extra_start_time_label"
    const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"

    fun computeUpcomingReminderAlarms(
        events: List<CalendarEvent>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        horizonDays: Long = 7L,
        maxAlarms: Int = 25
    ): List<ScheduledEventAlarm> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val expanded = CalendarDateUtils.expandSeriesWithExceptions(
            events = events.filter { it.deletedAtEpochMs == 0L },
            rangeStart = today,
            rangeEnd = today.plusDays(horizonDays)
        )
        return expanded
            .asSequence()
            .filter { !it.isCompleted && it.rsvpStatus != RsvpStatus.DECLINED && it.reminderMinutes >= 0 }
            .mapNotNull { occ ->
                val occZone = runCatching { ZoneId.of(occ.timeZoneId) }.getOrDefault(zoneId)
                val eventStartMillis = occ.date.atTime(occ.startTime).atZone(occZone).toInstant().toEpochMilli()
                if (eventStartMillis <= nowMillis) return@mapNotNull null
                val triggerMillis = (eventStartMillis - occ.reminderMinutes * 60_000L).coerceAtLeast(nowMillis + 1_000L)
                val alarmKey = "${occ.id}_${occ.date}_${occ.sequence}"
                ScheduledEventAlarm(
                    alarmKey = alarmKey,
                    eventId = occ.id,
                    eventTitle = occ.title,
                    platformName = occ.platform.name,
                    startTimeLabel = CalendarDateUtils.formatTimeRange(occ.startTime, occ.endTime, occ.isAllDay),
                    reminderMinutes = occ.reminderMinutes,
                    triggerAtMillis = triggerMillis,
                    eventStartMillis = eventStartMillis
                )
            }
            .sortedBy { it.triggerAtMillis }
            .distinctBy { it.alarmKey }
            .take(maxAlarms)
            .toList()
    }

    fun scheduleUpcomingReminders(
        context: Context,
        events: List<CalendarEvent>,
        notifiedKeys: Set<String> = emptySet()
    ): Int = runCatching {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return 0
        val alarms = computeUpcomingReminderAlarms(events)
            .filterNot { it.alarmKey in notifiedKeys }
        alarms.forEach { alarm ->
            val intent = Intent(context, SunriseReminderReceiver::class.java).apply {
                action = ACTION_EVENT_REMINDER
                putExtra(EXTRA_ALARM_KEY, alarm.alarmKey)
                putExtra(EXTRA_EVENT_ID, alarm.eventId)
                putExtra(EXTRA_EVENT_TITLE, alarm.eventTitle)
                putExtra(EXTRA_PLATFORM_NAME, alarm.platformName)
                putExtra(EXTRA_START_TIME_LABEL, alarm.startTimeLabel)
                putExtra(EXTRA_REMINDER_MINUTES, alarm.reminderMinutes)
            }
            val requestCode = abs(alarm.alarmKey.hashCode())
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                alarm.triggerAtMillis,
                pendingIntent
            )
        }
        alarms.size
    }.getOrDefault(0)
}

class SunriseReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val dataSource = SqliteCalendarDataSource(context.applicationContext, anchorDate = LocalDate.now())

        when (action) {
            SunriseAlarmScheduler.ACTION_EVENT_REMINDER -> {
                val alarmKey = intent.getStringExtra(SunriseAlarmScheduler.EXTRA_ALARM_KEY).orEmpty()
                val notified = dataSource.loadNotifiedEventKeys()
                if (alarmKey.isNotBlank() && alarmKey !in notified) {
                    val eventId = intent.getStringExtra(SunriseAlarmScheduler.EXTRA_EVENT_ID).orEmpty().ifBlank { alarmKey }
                    val title = intent.getStringExtra(SunriseAlarmScheduler.EXTRA_EVENT_TITLE).orEmpty().ifBlank { "Upcoming Event" }
                    val platformRaw = intent.getStringExtra(SunriseAlarmScheduler.EXTRA_PLATFORM_NAME).orEmpty()
                    val platform = runCatching { IntegrationPlatform.valueOf(platformRaw) }
                        .getOrDefault(IntegrationPlatform.GOOGLE_CALENDAR)
                    val timeLabel = intent.getStringExtra(SunriseAlarmScheduler.EXTRA_START_TIME_LABEL).orEmpty()
                    val reminderMins = intent.getIntExtra(SunriseAlarmScheduler.EXTRA_REMINDER_MINUTES, 15).toLong()
                    val message = if (reminderMins <= 0L) {
                        "Starting now · $timeLabel"
                    } else {
                        "Starts in $reminderMins min · $timeLabel"
                    }
                    val alert = StartingEventNotificationAlert(
                        eventId = eventId,
                        eventTitle = title,
                        platform = platform,
                        startTimeLabel = timeLabel,
                        minutesUntilStart = reminderMins,
                        toastMessage = "⏰ $title (${platform.badgeLabel}) · $message"
                    )
                    SunriseEventNotificationEngine.triggerAndroidEventStartingToastAndNotification(context, alert)
                    dataSource.saveNotifiedEventKeys(notified + alarmKey)
                }
                SunriseAlarmScheduler.scheduleUpcomingReminders(
                    context = context.applicationContext,
                    events = dataSource.loadEvents(),
                    notifiedKeys = dataSource.loadNotifiedEventKeys()
                )
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                SunriseAlarmScheduler.scheduleUpcomingReminders(
                    context = context.applicationContext,
                    events = dataSource.loadEvents(),
                    notifiedKeys = dataSource.loadNotifiedEventKeys()
                )
            }
        }
    }

    companion object {
        fun buildLaunchSchedulePendingIntent(context: Context): PendingIntent {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                9901,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
