package com.droid.sunrisecalendar.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

enum class CalendarViewMode(val label: String) {
    AGENDA("Agenda"),
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    WIDGET_PREVIEW("Widget")
}

enum class AdaptiveLayoutMode(val label: String, val description: String) {
    COMPACT("Phone (Single Pane)", "Compact vertical layout with collapsible mini-month header"),
    FOLDABLE_DUAL_PANE("Foldable (Dual Pane)", "Split-screen posture with left mini-month & weather sidebar and right calendar pane"),
    TABLET_GOOGLEBOOK("Tablet & Googlebook", "Wide multi-column desktop workspace with Navigation Rail, sidebar, and inline event inspector")
}

enum class LayoutOverrideMode(val label: String) {
    AUTO_DETECT("Auto-Detect Screen (Foldable / Tablet / Googlebook)"),
    FORCE_COMPACT("Phone Single-Pane View"),
    FORCE_FOLDABLE_DUAL_PANE("Foldable Dual-Pane View"),
    FORCE_TABLET_GOOGLEBOOK("Tablet & Googlebook Desktop View")
}

enum class UiScalePreset(val label: String, val scaleFactor: Float) {
    COMPACT_90("90% · High Density (Googlebook / Desktop)", 0.90f),
    STANDARD_100("100% · Standard Display Scale", 1.00f),
    COMFORTABLE_110("110% · Comfortable (Foldable / Tablet)", 1.10f),
    LARGE_125("125% · Large Text & Touch Targets", 1.25f)
}

enum class IntegrationPlatform(
    val displayName: String,
    val subtitle: String,
    val onboardingPrompt: String,
    val loginButtonLabel: String,
    val inputLabel: String,
    val badgeLabel: String,
    val brandColorHex: Long,
    val defaultAccount: String
) {
    GOOGLE_CALENDAR(
        displayName = "Google Calendar",
        subtitle = "Primary schedule, Google Meet links & workspace rooms",
        onboardingPrompt = "Sign in with your Google account to sync your daily meetings, Google Meet video links, and personal reminders automatically.",
        loginButtonLabel = "Sign in with Google",
        inputLabel = "Google Email Address",
        badgeLabel = "GCal",
        brandColorHex = 0xFF4285F4,
        defaultAccount = "ivy.chen@gmail.com"
    ),
    FACEBOOK(
        displayName = "Facebook Events",
        subtitle = "Community gatherings, concerts & friend RSVPs",
        onboardingPrompt = "Log in to Facebook so Sunrise can show concerts, local events, and gatherings your friends are Going to or Interested in.",
        loginButtonLabel = "Log in with Facebook",
        inputLabel = "Facebook Profile or Email",
        badgeLabel = "Facebook",
        brandColorHex = 0xFF1877F2,
        defaultAccount = "fb.com/ivy.sunrise"
    ),
    THREADS(
        displayName = "Threads",
        subtitle = "Creator AMAs, live audio spaces & community threads",
        onboardingPrompt = "Connect your Threads @handle to track scheduled Threads Live audio rooms, creator Q&As, and community drops in your timeline.",
        loginButtonLabel = "Log in with Threads",
        inputLabel = "Threads @handle",
        badgeLabel = "Threads",
        brandColorHex = 0xFF7C4DFF,
        defaultAccount = "@ivy.designs"
    ),
    BIRTHDAYS(
        displayName = "Birthdays & Celebrations",
        subtitle = "Sunrise birthday cards from contacts & social graphs",
        onboardingPrompt = "Enable Sunrise Birthday Cards to import friend birthdays from Google Contacts & Facebook with morning celebration reminders.",
        loginButtonLabel = "Connect Birthday Feed",
        inputLabel = "Contacts / Social Group Name",
        badgeLabel = "Birthday",
        brandColorHex = 0xFFFF5A36,
        defaultAccount = "Synced Contacts & Friends"
    ),
    TASKS(
        displayName = "Sunrise Tasks",
        subtitle = "Checkable reminders & daily action items",
        onboardingPrompt = "Connect Google Tasks & local reminders so you can check off to-dos directly inside your Agenda and Daily views.",
        loginButtonLabel = "Enable Sunrise Tasks",
        inputLabel = "Task List Account",
        badgeLabel = "Task",
        brandColorHex = 0xFF00BFA5,
        defaultAccount = "Google Tasks & Local"
    )
}

enum class EventColor(val label: String, val hex: Long) {
    SUNRISE_CORAL("Sunrise Coral", 0xFFFF5A36),
    GOOGLE_BLUE("Google Blue", 0xFF4285F4),
    FACEBOOK_BLUE("Facebook Blue", 0xFF1877F2),
    THREADS_VIOLET("Threads Violet", 0xFF7C4DFF),
    EMERALD_TEAL("Emerald Teal", 0xFF00BFA5),
    AMBER_GOLD("Amber Gold", 0xFFFFB300),
    ROSE_BERRY("Rose Berry", 0xFFE91E63)
}

enum class RecurrenceRule(val label: String) {
    NONE("Does not repeat"),
    DAILY("Every day"),
    WEEKLY("Every week"),
    MONTHLY("Every month"),
    YEARLY("Every year")
}

enum class RsvpStatus(val label: String) {
    GOING("Going"),
    INTERESTED("Interested"),
    MAYBE("Maybe"),
    DECLINED("Declined")
}

enum class WeatherCondition(val label: String, val symbol: String) {
    SUNNY("Sunny", "☀️"),
    PARTLY_CLOUDY("Partly Sunny", "⛅"),
    BREEZY("Crisp & Breezy", "🌤️"),
    LIGHT_RAIN("Light Showers", "🌦️"),
    CLEAR_SKY("Clear Sky", "✨")
}

data class DailyWeather(
    val date: LocalDate,
    val morningTempF: Int,
    val afternoonTempF: Int,
    val eveningTempF: Int,
    val condition: WeatherCondition,
    val summary: String
)

data class PlatformAccount(
    val platform: IntegrationPlatform,
    val accountHandle: String,
    val isEnabled: Boolean,
    val syncedEventCount: Int,
    val lastSyncedLabel: String
)

data class CalendarEvent(
    val id: String,
    val title: String,
    val description: String,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val isAllDay: Boolean = false,
    val location: String = "",
    val platform: IntegrationPlatform = IntegrationPlatform.GOOGLE_CALENDAR,
    val color: EventColor = EventColor.SUNRISE_CORAL,
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    val rsvpStatus: RsvpStatus = RsvpStatus.GOING,
    val socialHandle: String = "",
    val meetingUrl: String = "",
    val attendees: List<String> = emptyList(),
    val reminderMinutes: Int = 15,
    val isCompleted: Boolean = false
)

object CalendarDateUtils {
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val shortHeaderFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

    fun resolveAdaptiveLayoutMode(
        widthDp: Int,
        overrideMode: LayoutOverrideMode = LayoutOverrideMode.AUTO_DETECT
    ): AdaptiveLayoutMode {
        return when (overrideMode) {
            LayoutOverrideMode.FORCE_COMPACT -> AdaptiveLayoutMode.COMPACT
            LayoutOverrideMode.FORCE_FOLDABLE_DUAL_PANE -> AdaptiveLayoutMode.FOLDABLE_DUAL_PANE
            LayoutOverrideMode.FORCE_TABLET_GOOGLEBOOK -> AdaptiveLayoutMode.TABLET_GOOGLEBOOK
            LayoutOverrideMode.AUTO_DETECT -> when {
                widthDp >= 900 -> AdaptiveLayoutMode.TABLET_GOOGLEBOOK
                widthDp >= 600 -> AdaptiveLayoutMode.FOLDABLE_DUAL_PANE
                else -> AdaptiveLayoutMode.COMPACT
            }
        }
    }

    fun getMonthGridDates(yearMonth: YearMonth): List<LocalDate> {
        val firstOfMonth = yearMonth.atDay(1)
        val firstGridDay = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        return (0 until 42).map { offset -> firstGridDay.plusDays(offset.toLong()) }
    }

    fun getWeekDates(date: LocalDate): List<LocalDate> {
        val sunday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        return (0 until 7).map { offset -> sunday.plusDays(offset.toLong()) }
    }

    fun formatDuration(startTime: LocalTime, endTime: LocalTime, isAllDay: Boolean): String {
        if (isAllDay) return "ALL DAY"
        val totalMinutes = Duration.between(startTime, endTime).toMinutes().coerceAtLeast(15L)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatTime(time: LocalTime): String = time.format(timeFormatter)

    fun formatTimeRange(startTime: LocalTime, endTime: LocalTime, isAllDay: Boolean): String {
        if (isAllDay) return "All day"
        return "${formatTime(startTime)} – ${formatTime(endTime)}"
    }

    fun formatSunriseDayHeader(date: LocalDate, today: LocalDate): String {
        val formattedDate = date.format(shortHeaderFormatter).uppercase(Locale.US)
        return when (date) {
            today -> "TODAY · $formattedDate"
            today.plusDays(1) -> "TOMORROW · $formattedDate"
            today.minusDays(1) -> "YESTERDAY · $formattedDate"
            else -> formattedDate
        }
    }

    fun expandEventOccurrences(
        event: CalendarEvent,
        rangeStart: LocalDate,
        rangeEnd: LocalDate
    ): List<CalendarEvent> {
        if (event.recurrence == RecurrenceRule.NONE) {
            return if (!event.date.isBefore(rangeStart) && !event.date.isAfter(rangeEnd)) {
                listOf(event)
            } else {
                emptyList()
            }
        }

        val occurrences = mutableListOf<CalendarEvent>()
        var cursor = event.date
        var safetyCounter = 0
        while (!cursor.isAfter(rangeEnd) && safetyCounter < 400) {
            if (!cursor.isBefore(rangeStart)) {
                val instanceId = if (cursor == event.date) event.id else "${event.id}_${cursor}"
                occurrences.add(event.copy(id = instanceId, date = cursor))
            }
            cursor = when (event.recurrence) {
                RecurrenceRule.DAILY -> cursor.plusDays(1)
                RecurrenceRule.WEEKLY -> cursor.plusWeeks(1)
                RecurrenceRule.MONTHLY -> cursor.plusMonths(1)
                RecurrenceRule.YEARLY -> cursor.plusYears(1)
                RecurrenceRule.NONE -> rangeEnd.plusDays(1)
            }
            safetyCounter++
        }
        return occurrences
    }

    fun getWeatherForDate(date: LocalDate): DailyWeather {
        val conditions = WeatherCondition.entries
        val seed = abs(date.toEpochDay().toInt())
        val condition = conditions[seed % conditions.size]
        val baseMorning = 56 + (seed % 9)
        val afternoon = baseMorning + 11
        val evening = baseMorning + 4
        return DailyWeather(
            date = date,
            morningTempF = baseMorning,
            afternoonTempF = afternoon,
            eveningTempF = evening,
            condition = condition,
            summary = "${condition.symbol} ${afternoon}°F · ${condition.label}"
        )
    }
}
