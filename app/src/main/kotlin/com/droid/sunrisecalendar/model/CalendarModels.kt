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
import kotlin.math.roundToInt

enum class CalendarViewMode(val label: String) {
    AGENDA("Agenda"),
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    WIDGET_PREVIEW("Widget")
}

enum class WidgetViewMode(val label: String, val shortBadge: String, val description: String) {
    AGENDA("Agenda View", "AGENDA", "Chronological stream of upcoming events with social badges"),
    DAY("Daily View", "DAY", "Today's morning, afternoon & evening hourly timeline"),
    WEEK("Weekly View", "WEEK", "7-day week strip with daily event counts & schedule"),
    MONTH("Monthly View", "MONTH", "Compact month calendar grid with event indicator dots")
}

enum class WidgetThemeStyle(
    val label: String,
    val cardBackgroundHex: Long,
    val headerStartHex: Long,
    val headerEndHex: Long,
    val primaryTextHex: Long,
    val secondaryTextHex: Long,
    val isDark: Boolean
) {
    CLASSIC_MIDNIGHT(
        label = "Sunrise Translucent Dark",
        cardBackgroundHex = 0xEB181C22,
        headerStartHex = 0xFFFF5A36,
        headerEndHex = 0xFFFFB340,
        primaryTextHex = 0xFFFFFFFF,
        secondaryTextHex = 0xFFCBD5E1,
        isDark = true
    ),
    WARM_CREAM(
        label = "Sunrise Warm Cream",
        cardBackgroundHex = 0xFFFFFBF7,
        headerStartHex = 0xFFFF5A36,
        headerEndHex = 0xFFFF8F3D,
        primaryTextHex = 0xFF1F242B,
        secondaryTextHex = 0xFF636B78,
        isDark = false
    ),
    CORAL_DAWN(
        label = "Coral Dawn Gradient",
        cardBackgroundHex = 0xFF2B1614,
        headerStartHex = 0xFFE63946,
        headerEndHex = 0xFFFF9F1C,
        primaryTextHex = 0xFFFFFFFF,
        secondaryTextHex = 0xFFFED7AA,
        isDark = true
    ),
    PURE_MINIMAL(
        label = "Minimal Crisp White",
        cardBackgroundHex = 0xFFFFFFFF,
        headerStartHex = 0xFF2563EB,
        headerEndHex = 0xFF60A5FA,
        primaryTextHex = 0xFF111827,
        secondaryTextHex = 0xFF6B7280,
        isDark = false
    )
}

enum class AppThemeAccent(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    SUNRISE_CORAL("Sunrise Coral (Classic)", 0xFFFF5A36, 0xFFFFB340),
    GOLDEN_AMBER("Morning Gold", 0xFFF59E0B, 0xFFFBBF24),
    OCEAN_HORIZON("Pacific Horizon", 0xFF0284C7, 0xFF38BDF8),
    THREADS_VIOLET("Creator Violet", 0xFF7C4DFF, 0xFFB388FF),
    EMERALD_FOREST("Emerald Forest", 0xFF00897B, 0xFF4DB6AC),
    ROSE_BERRY("Rose Berry", 0xFFE91E63, 0xFFF06292)
}

enum class AppFontFamily(
    val label: String,
    val sampleDescription: String
) {
    DEFAULT_SANS("Sunrise Geometric Sans", "Clean modern geometric sans-serif"),
    EDITORIAL_SERIF("Editorial Serif", "Warm classic literary serif"),
    TECH_MONO("Developer Monospace", "Crisp technical monospace"),
    ROUNDED_MODERN("Modern Humanist Sans", "Balanced high-legibility sans"),
    CLASSIC_CURSIVE("Warm Script", "Expressive cursive accent script")
}

enum class GoogleSyncScope(
    val label: String,
    val description: String
) {
    CALENDAR_EVENTS("Google Calendar Events", "Primary calendar events, Google Meet video rooms & workspace invites"),
    GOOGLE_TASKS("Google Calendar Tasks", "Two-way checkable Google Tasks lists, due dates & action items"),
    GOOGLE_CONTACTS("Google Contacts & Birthdays", "Sync Google Contacts, attendee emails, roles & birthday reminders"),
    GOOGLE_DRIVE("Google Drive Data & Backups", "Meeting slide decks, Google Docs, Sheets & Drive cloud backup"),
    GMAIL_RESERVATIONS("Gmail Flights & Bookings", "Automatic flight, hotel & dinner reservations from Gmail")
}

data class GoogleContactItem(
    val id: String,
    val name: String,
    val email: String,
    val birthdayMonthDay: String,
    val roleOrGroup: String
)

data class GoogleDriveAttachment(
    val id: String,
    val fileName: String,
    val mimeLabel: String,
    val driveUrl: String,
    val linkedEventTitle: String
)

data class GoogleSyncSummary(
    val googleAccountEmail: String = "ivy.chen@gmail.com",
    val isGoogleLoggedIn: Boolean = false,
    val lastSyncedTimestamp: String = "Ready to sync with Google Account",
    val enabledScopes: Set<GoogleSyncScope> = GoogleSyncScope.entries.toSet(),
    val syncedContacts: List<GoogleContactItem> = emptyList(),
    val syncedDriveFiles: List<GoogleDriveAttachment> = emptyList(),
    val syncedTasksCount: Int = 0,
    val syncedEventsCount: Int = 0
)

data class WidgetCustomizationConfig(
    val widgetViewMode: WidgetViewMode = WidgetViewMode.AGENDA,
    val themeStyle: WidgetThemeStyle = WidgetThemeStyle.CLASSIC_MIDNIGHT,
    val showWeather: Boolean = true,
    val showSocialBadges: Boolean = true,
    val maxVisibleEvents: Int = 5,
    val compactRows: Boolean = false
)

data class AppCustomizationConfig(
    val themeAccent: AppThemeAccent = AppThemeAccent.SUNRISE_CORAL,
    val fontFamily: AppFontFamily = AppFontFamily.DEFAULT_SANS,
    val useCelsius: Boolean = false,
    val startWeekOnMonday: Boolean = false,
    val showWeatherBanner: Boolean = true
)

enum class OnboardingStep(val stepNumber: Int, val title: String, val subtitle: String) {
    ACCOUNT_LOGIN(
        stepNumber = 1,
        title = "Account & SSO Login",
        subtitle = "Sign in with your Sunrise username & password or one-tap SSO for Google, Facebook, and Threads."
    ),
    SOCIAL_INTEGRATIONS(
        stepNumber = 2,
        title = "Social & Calendar Feeds",
        subtitle = "Connect Google Calendar, Facebook Events, Threads, Birthdays, and Tasks."
    ),
    SETUP_CUSTOMIZATION(
        stepNumber = 3,
        title = "App, Foldable & Widget Setup",
        subtitle = "Customize display scaling, app appearance, and your Sunrise Home Screen Widget."
    )
}

enum class SsoProvider(
    val providerName: String,
    val buttonLabel: String,
    val defaultAccountHandle: String,
    val defaultEmail: String,
    val brandColorHex: Long,
    val linkedPlatform: IntegrationPlatform
) {
    GOOGLE(
        providerName = "Google",
        buttonLabel = "Continue with Google SSO",
        defaultAccountHandle = "ivy.chen@gmail.com",
        defaultEmail = "ivy.chen@gmail.com",
        brandColorHex = 0xFF4285F4,
        linkedPlatform = IntegrationPlatform.GOOGLE_CALENDAR
    ),
    FACEBOOK(
        providerName = "Facebook",
        buttonLabel = "Continue with Facebook SSO",
        defaultAccountHandle = "fb.com/ivy.sunrise",
        defaultEmail = "ivy.facebook@sunrise.app",
        brandColorHex = 0xFF1877F2,
        linkedPlatform = IntegrationPlatform.FACEBOOK
    ),
    THREADS(
        providerName = "Threads / Instagram",
        buttonLabel = "Continue with Threads / Instagram SSO",
        defaultAccountHandle = "@ivy.designs",
        defaultEmail = "ivy.threads@sunrise.app",
        brandColorHex = 0xFF7C4DFF,
        linkedPlatform = IntegrationPlatform.THREADS
    )
}

enum class AuthMethod(val label: String) {
    USERNAME_PASSWORD("Username & Password"),
    GOOGLE_SSO("Google Single Sign-On"),
    FACEBOOK_SSO("Facebook Single Sign-On"),
    THREADS_SSO("Threads / Instagram Single Sign-On")
}

data class SunriseUserProfile(
    val username: String = "ivy.sunrise",
    val displayName: String = "Ivy Chen",
    val email: String = "ivy.chen@sunrise.app",
    val isLoggedIn: Boolean = false,
    val authMethod: AuthMethod = AuthMethod.USERNAME_PASSWORD,
    val connectedSsoProviders: Set<SsoProvider> = emptySet()
)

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
        displayName = "Threads & Instagram",
        subtitle = "Creator AMAs, Instagram Live rooms & community threads",
        onboardingPrompt = "Connect your Threads / Instagram @handle to track scheduled Threads Live audio rooms, Instagram creator Q&As, and community drops in your timeline.",
        loginButtonLabel = "Log in with Threads / Instagram",
        inputLabel = "Threads / Instagram @handle",
        badgeLabel = "Threads",
        brandColorHex = 0xFF7C4DFF,
        defaultAccount = "@ivy.designs"
    ),
    BIRTHDAYS(
        displayName = "Birthdays & Celebrations",
        subtitle = "Sunrise birthday cards from Google Contacts & social graphs",
        onboardingPrompt = "Enable Sunrise Birthday Cards to import friend birthdays from Google Contacts & Facebook with morning celebration reminders.",
        loginButtonLabel = "Connect Birthday Feed",
        inputLabel = "Contacts / Social Group Name",
        badgeLabel = "Birthday",
        brandColorHex = 0xFFFF5A36,
        defaultAccount = "Synced Contacts & Friends"
    ),
    TASKS(
        displayName = "Google Calendar Tasks",
        subtitle = "Checkable Google Tasks, due dates & daily action items",
        onboardingPrompt = "Connect Google Calendar Tasks & local reminders so you can check off to-dos directly inside your Agenda, Daily, and Month views.",
        loginButtonLabel = "Sign in to Google Tasks",
        inputLabel = "Google Tasks Account",
        badgeLabel = "Task",
        brandColorHex = 0xFF00BFA5,
        defaultAccount = "ivy.chen@gmail.com (Google Tasks)"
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
    val isCompleted: Boolean = false,
    val driveAttachments: List<String> = emptyList(),
    val googleTaskListName: String = "My Tasks"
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

    fun getMonthGridDates(yearMonth: YearMonth, startWeekOnMonday: Boolean = false): List<LocalDate> {
        val firstOfMonth = yearMonth.atDay(1)
        val startDay = if (startWeekOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val firstGridDay = firstOfMonth.with(TemporalAdjusters.previousOrSame(startDay))
        return (0 until 42).map { offset -> firstGridDay.plusDays(offset.toLong()) }
    }

    fun getWeekDates(date: LocalDate, startWeekOnMonday: Boolean = false): List<LocalDate> {
        val startDay = if (startWeekOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val firstDay = date.with(TemporalAdjusters.previousOrSame(startDay))
        return (0 until 7).map { offset -> firstDay.plusDays(offset.toLong()) }
    }

    fun formatTemperature(tempF: Int, useCelsius: Boolean = false): String {
        return if (useCelsius) {
            val c = ((tempF - 32) * 5.0 / 9.0).roundToInt()
            "${c}°C"
        } else {
            "${tempF}°F"
        }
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

    fun getWeatherForDate(date: LocalDate, useCelsius: Boolean = false): DailyWeather {
        val conditions = WeatherCondition.entries
        val seed = abs(date.toEpochDay().toInt())
        val condition = conditions[seed % conditions.size]
        val baseMorning = 56 + (seed % 9)
        val afternoon = baseMorning + 11
        val evening = baseMorning + 4
        val tempLabel = formatTemperature(afternoon, useCelsius)
        return DailyWeather(
            date = date,
            morningTempF = baseMorning,
            afternoonTempF = afternoon,
            eveningTempF = evening,
            condition = condition,
            summary = "${condition.symbol} $tempLabel · ${condition.label}"
        )
    }
}
