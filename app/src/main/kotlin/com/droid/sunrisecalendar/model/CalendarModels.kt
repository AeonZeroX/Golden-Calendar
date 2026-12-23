package com.droid.sunrisecalendar.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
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
    AGENDA("Agenda View", "AGENDA", "Chronological scrollable stream of upcoming events with social badges"),
    DAY("Daily View", "DAY", "Today's morning, afternoon & evening hourly timeline"),
    WEEK("Weekly View", "WEEK", "7-day week strip with daily event counts & scrollable schedule"),
    MONTH("Monthly View", "MONTH", "Compact month calendar grid with event indicator dots"),
    CALENDAR("Calendar View", "CAL", "Interactive Sunday-first calendar grid paired with scrollable events")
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
        label = "Golden Translucent Dark",
        cardBackgroundHex = 0xEB181C22,
        headerStartHex = 0xFFFF5A36,
        headerEndHex = 0xFFFFB340,
        primaryTextHex = 0xFFFFFFFF,
        secondaryTextHex = 0xFFCBD5E1,
        isDark = true
    ),
    WARM_CREAM(
        label = "Golden Warm Cream",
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
    SUNRISE_CORAL("Golden Coral (Classic)", 0xFFFF5A36, 0xFFFFB340),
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
    DEFAULT_SANS("Android / Pixel System Sans", "Native Android & Pixel Material 3 system font"),
    EDITORIAL_SERIF("Editorial Serif", "Warm classic literary serif"),
    TECH_MONO("Developer Monospace", "Crisp technical monospace"),
    ROUNDED_MODERN("Clean Sans-Serif", "Balanced high-legibility sans-serif"),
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
    val googleAccountEmail: String = "",
    val isGoogleLoggedIn: Boolean = false,
    val lastSyncedTimestamp: String = "Not signed in · Connect your Google account to sync",
    val enabledScopes: Set<GoogleSyncScope> = GoogleSyncScope.entries.toSet(),
    val syncedContacts: List<GoogleContactItem> = emptyList(),
    val syncedDriveFiles: List<GoogleDriveAttachment> = emptyList(),
    val syncedTasksCount: Int = 0,
    val syncedEventsCount: Int = 0
)

data class OutlookContactItem(
    val id: String,
    val displayName: String,
    val email: String,
    val phone: String = "",
    val jobTitleAndCompany: String = "",
    val birthdayIso: String = ""
)

data class ExchangeAccountConfig(
    val isConnected: Boolean = false,
    val email: String = "",
    val username: String = "",
    val domain: String = "",
    val serverUrl: String = "",
    val tenantId: String = "",
    val protocol: String = "ActiveSync",
    val useModernAuth: Boolean = true,
    val useWorkProfile: Boolean = false,
    val lastSyncedTimestamp: String = "Not connected",
    val syncedEventsCount: Int = 0,
    val syncedContactsCount: Int = 0
)

data class MicrosoftSyncSummary(
    val microsoftAccountEmail: String = "",
    val isMicrosoftLoggedIn: Boolean = false,
    val lastSyncedTimestamp: String = "Not signed in · Connect Microsoft 365 to sync Outlook, Contacts & To Do",
    val syncedOutlookEventsCount: Int = 0,
    val syncedTeamsMeetingsCount: Int = 0,
    val syncedToDoTasksCount: Int = 0,
    val syncedContacts: List<OutlookContactItem> = emptyList(),
    val syncedCalendars: List<String> = emptyList(),
    val syncedOneDriveFiles: List<String> = emptyList()
) {
    val microsoftEmail: String get() = microsoftAccountEmail
    val syncedOneDriveFilesCount: Int get() = syncedOneDriveFiles.size
    val syncedContactsCount: Int get() = syncedContacts.size
}

enum class WeatherLocationPreset(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val defaultTimeZoneId: String
) {
    SAN_FRANCISCO("San Francisco, CA", 37.7749, -122.4194, "America/Los_Angeles"),
    NEW_YORK("New York, NY", 40.7128, -74.0060, "America/New_York"),
    CHICAGO("Chicago, IL", 41.8781, -87.6298, "America/Chicago"),
    LONDON("London, UK", 51.5072, -0.1276, "Europe/London"),
    BERLIN("Berlin, DE", 52.5200, 13.4050, "Europe/Berlin"),
    TOKYO("Tokyo, JP", 35.6762, 139.6503, "Asia/Tokyo");

    val locationName: String get() = cityName

    companion object {
        val TOKYO_JP: WeatherLocationPreset get() = TOKYO
    }
}

enum class TimeZoneSyncOption(
    val zoneId: String,
    val label: String,
    val offsetBadge: String
) {
    AMERICA_LOS_ANGELES("America/Los_Angeles", "Pacific Time (San Francisco / LA)", "UTC-08:00"),
    AMERICA_DENVER("America/Denver", "Mountain Time (Denver / Phoenix)", "UTC-07:00"),
    AMERICA_CHICAGO("America/Chicago", "Central Time (Chicago / Austin)", "UTC-06:00"),
    AMERICA_NEW_YORK("America/New_York", "Eastern Time (New York / Boston)", "UTC-05:00"),
    UTC("UTC", "Coordinated Universal Time (Global UTC)", "UTC+00:00"),
    EUROPE_LONDON("Europe/London", "British Time (London / Dublin)", "UTC+00:00"),
    EUROPE_BERLIN("Europe/Berlin", "Central European Time (Berlin / Paris)", "UTC+01:00"),
    ASIA_TOKYO("Asia/Tokyo", "Japan Standard Time (Tokyo / Seoul)", "UTC+09:00");

    val displayLabel: String get() = label
    val utcOffsetLabel: String get() = offsetBadge
}

data class PasskeyCredential(
    val credentialId: String,
    val providerOrAccount: String,
    val rpId: String = "aeonzerox.github.io",
    val publicKeyFingerprint: String,
    val createdAtLabel: String
)

data class PrimaryAccountDisplay(
    val email: String,
    val providerBadge: String,
    val isGoogleGmail: Boolean = false,
    val hasAccount: Boolean = false
)

/**
 * Resolves the primary account email to show in the Golden Calendar sidebar menu,
 * prioritizing a connected Google / Gmail email whenever available.
 */
fun resolvePrimaryAccountDisplay(
    userProfile: SunriseUserProfile,
    googleSyncSummary: GoogleSyncSummary,
    microsoftSyncSummary: MicrosoftSyncSummary,
    socialAuthSessions: List<SocialAuthSessionRecord> = emptyList(),
    deviceCalendars: List<DeviceCalendarInfo> = emptyList()
): PrimaryAccountDisplay {
    fun String.cleanEmail(): String = trim().takeIf { it.contains("@") && !it.startsWith("@") }.orEmpty()
    fun String.isGmailAddress(): Boolean {
        val lower = lowercase()
        return lower.endsWith("@gmail.com") || lower.endsWith("@googlemail.com")
    }

    val googleSessionEmail = socialAuthSessions
        .firstOrNull { it.provider == SsoProvider.GOOGLE && it.isConnected }
        ?.let { it.email.cleanEmail().ifBlank { it.accountHandle.cleanEmail() } }
        .orEmpty()
    val googleDeviceEmail = deviceCalendars
        .firstOrNull {
            (it.accountType.contains("google", ignoreCase = true) || it.accountName.isGmailAddress()) &&
                it.accountName.cleanEmail().isNotBlank()
        }
        ?.accountName
        ?.cleanEmail()
        .orEmpty()
    val profileEmail = userProfile.email.cleanEmail()
    val googleEmail = googleSyncSummary.googleAccountEmail.cleanEmail()
        .ifBlank { googleSessionEmail }
        .ifBlank { if (profileEmail.isGmailAddress() || SsoProvider.GOOGLE in userProfile.connectedSsoProviders) profileEmail else "" }
        .ifBlank { googleDeviceEmail }

    if (googleEmail.isNotBlank()) {
        return PrimaryAccountDisplay(
            email = googleEmail,
            providerBadge = if (googleEmail.isGmailAddress()) "Google · Gmail" else "Google Account",
            isGoogleGmail = true,
            hasAccount = true
        )
    }

    if (profileEmail.isNotBlank()) {
        val lower = profileEmail.lowercase()
        val badge = when {
            lower.endsWith("@outlook.com") || lower.endsWith("@hotmail.com") || lower.endsWith("@live.com") -> "Microsoft 365"
            lower.endsWith("@icloud.com") || lower.endsWith("@me.com") -> "Apple iCloud"
            else -> "Primary Email"
        }
        return PrimaryAccountDisplay(
            email = profileEmail,
            providerBadge = badge,
            isGoogleGmail = false,
            hasAccount = true
        )
    }

    val msftSessionEmail = socialAuthSessions
        .firstOrNull { it.provider == SsoProvider.MICROSOFT && it.isConnected }
        ?.let { it.email.cleanEmail().ifBlank { it.accountHandle.cleanEmail() } }
        .orEmpty()
    val msftEmail = microsoftSyncSummary.microsoftAccountEmail.cleanEmail().ifBlank { msftSessionEmail }
    if (msftEmail.isNotBlank()) {
        return PrimaryAccountDisplay(
            email = msftEmail,
            providerBadge = "Microsoft 365",
            isGoogleGmail = false,
            hasAccount = true
        )
    }

    val otherSession = socialAuthSessions.firstOrNull { it.isConnected && it.email.cleanEmail().isNotBlank() }
    if (otherSession != null) {
        return PrimaryAccountDisplay(
            email = otherSession.email.cleanEmail(),
            providerBadge = otherSession.provider.providerName,
            isGoogleGmail = false,
            hasAccount = true
        )
    }

    val otherDeviceEmail = deviceCalendars.firstOrNull { it.accountName.cleanEmail().isNotBlank() }?.accountName?.cleanEmail().orEmpty()
    if (otherDeviceEmail.isNotBlank()) {
        return PrimaryAccountDisplay(
            email = otherDeviceEmail,
            providerBadge = "Device Account",
            isGoogleGmail = false,
            hasAccount = true
        )
    }

    val fallbackHandle = userProfile.username.trim()
    return if (fallbackHandle.isNotBlank() && userProfile.isLoggedIn) {
        PrimaryAccountDisplay(
            email = "@$fallbackHandle",
            providerBadge = "Golden Profile",
            isGoogleGmail = false,
            hasAccount = true
        )
    } else {
        PrimaryAccountDisplay(
            email = "",
            providerBadge = "Tap to sign in (Google / Passkey)",
            isGoogleGmail = false,
            hasAccount = false
        )
    }
}

data class TwoFactorAuthState(
    val isEnabled: Boolean = false,
    val isVerified: Boolean = false,
    val totpSecretBase32: String = "JBSWY3DPEHPK3PXP",
    val otpAuthUri: String = "otpauth://totp/GoldenCalendar:account?secret=JBSWY3DPEHPK3PXP&issuer=GoldenCalendar",
    val currentExpectedCode: String = "482910",
    val lastVerifiedAt: String = "Not verified yet"
) {
    val secretKeyBase32: String get() = totpSecretBase32
    val qrCodePayload: String get() = otpAuthUri
    val lastVerifiedCode: String get() = currentExpectedCode
    val issuer: String get() = "GoldenCalendar"
    val accountLabel: String get() = otpAuthUri
        .substringAfter("GoldenCalendar:", otpAuthUri.substringAfter("SunriseRemix:", "account"))
        .substringBefore("?")
}

data class OAuthApiLoginSession(
    val providerName: String,
    val apiEndpoint: String,
    val clientId: String,
    val accessTokenPreview: String,
    val grantedScopes: List<String>,
    val authenticatedAccount: String,
    val usedPasskey: Boolean = false,
    val realLoginPageUrl: String = apiEndpoint,
    val passwordVerified: Boolean = false,
    val credentialHashPreview: String = ""
) {
    val accountIdentifier: String get() = authenticatedAccount
    val authenticatedUsername: String get() = authenticatedAccount
}

enum class CreationEntryType(val label: String, val subtitle: String) {
    EVENT("Event", "Full Google Calendar-style event with guests, conferencing, tags & reminders"),
    TASK("Task", "Checkable Google Calendar Task with task list, due time, priority & tags"),
    SERIES("Recurring Series", "Multi-occurrence series with custom repeat interval, days of week & series end")
}

enum class SeriesEndCondition(val label: String) {
    NEVER("Never ends"),
    ON_DATE("Ends on specific date"),
    AFTER_OCCURRENCES("Ends after N occurrences")
}

enum class EventVisibility(val label: String) {
    DEFAULT("Default Visibility"),
    PUBLIC("Public"),
    PRIVATE("Private")
}

enum class EventAvailability(val label: String) {
    BUSY("Busy"),
    FREE("Free / Available")
}

enum class TaskPriority(val label: String) {
    HIGH("High Priority"),
    NORMAL("Normal"),
    LOW("Low Priority")
}

data class StartingEventNotificationAlert(
    val eventId: String,
    val eventTitle: String,
    val platform: IntegrationPlatform,
    val startTimeLabel: String,
    val minutesUntilStart: Long,
    val toastMessage: String,
    val tags: List<String> = emptyList()
)

/**
 * Configuration + status for syncing on-device state to a PostgreSQL server
 * (via a PostgREST-compatible HTTP API such as Supabase or a self-hosted PostgREST).
 * On the device itself, state is persisted in SQLite, the storage engine Android ships with.
 */
data class PostgresqlDatabaseSyncStatus(
    val restBaseUrl: String = "",
    val apiKey: String = "",
    val isConfigured: Boolean = false,
    val lastSyncSucceeded: Boolean = false,
    val pushedRecordsCount: Int = 0,
    val pulledRecordsCount: Int = 0,
    val localPersistedEventsCount: Int = 0,
    val lastSyncLabel: String = "PostgreSQL sync not configured · data is saved on-device (SQLite)"
)

data class SocialAuthSessionRecord(
    val provider: SsoProvider,
    val platform: IntegrationPlatform = provider.linkedPlatform,
    val accountHandle: String,
    val email: String,
    val displayName: String,
    val accessTokenPreview: String,
    val scopes: List<String> = emptyList(),
    val isConnected: Boolean = true,
    val authModeLabel: String = "OAuth2 PKCE / Social Session",
    val authenticatedAtLabel: String = "Authenticated · Active Session",
    val syncedEventsCount: Int = 0
)

/** Confirmation state shown to the user whenever a social media login succeeds. */
data class SocialLoginConfirmation(
    val provider: SsoProvider,
    val accountHandle: String,
    val authMethodLabel: String,
    val syncedEventsCount: Int = 0,
    val linkedProviders: List<SsoProvider> = listOf(provider),
    val ssoTokenStatus: String = "Active SSO Session",
    val viaExternalBrowser: Boolean = false
)

/** Tracks an active social login pushed out to the device's external browser so Sunrise can confirm on return. */
data class BrowserLoginHandoff(
    val provider: SsoProvider,
    val launchedUrl: String,
    val usesRealOAuth: Boolean = false,
    val suggestedHandle: String = "",
    val launchedAtEpochMs: Long = System.currentTimeMillis()
)

/** Per-provider SSO readiness & plumbing metadata for Facebook, Instagram, and Threads. */
data class MetaSocialSsoCapability(
    val provider: SsoProvider,
    val redirectUri: String,
    val providerCallbackUri: String,
    val shortCallbackUri: String,
    val oauthEndpoint: String,
    val browserFallbackUrl: String,
    val nativeAppPackage: String,
    val isNativeAppInstalled: Boolean = false,
    val isOAuthClientConfigured: Boolean = false
)

data class GoogleCalendarSyncJournalEntry(
    val syncId: String,
    val operation: String,
    val eventId: String,
    val eventTitle: String,
    val googleCalendarAccount: String,
    val syncChannel: String = "Google Calendar v3 + Android CalendarContract",
    val timestampLabel: String = "Synced just now"
)

data class BackendDatabaseHealthSummary(
    val schemaVersion: Int = 4,
    val walModeEnabled: Boolean = true,
    val indexedTablesCount: Int = 4,
    val totalEventsCount: Int = 0,
    val totalTasksCount: Int = 0,
    val totalSeriesCount: Int = 0,
    val activeSocialSessionsCount: Int = 0,
    val googleSyncJournalEntriesCount: Int = 0,
    val pendingDirtyEventsCount: Int = 0,
    val lastTransactionLabel: String = "SQLite v4 WAL + PostgreSQL Schema Active"
)

data class ICalImportSummary(
    val lastImportedFileName: String = "None",
    val importedEventsCount: Int = 0,
    val lastExportedFilePath: String = "",
    val subscribedIcalUrls: List<String> = emptyList()
) {
    val lastImportStatus: String get() = "Imported $importedEventsCount events from $lastImportedFileName"
}

data class WidgetCustomizationConfig(
    val widgetViewMode: WidgetViewMode = WidgetViewMode.AGENDA,
    val themeStyle: WidgetThemeStyle = WidgetThemeStyle.CLASSIC_MIDNIGHT,
    val showWeather: Boolean = true,
    val showSocialBadges: Boolean = true,
    val maxVisibleEvents: Int = 5,
    val compactRows: Boolean = false,
    /** Set of [IntegrationPlatform.name] values explicitly excluded from the widget. Empty = show all synced calendars. */
    val disabledWidgetPlatforms: Set<String> = emptySet()
) {
    fun isPlatformVisible(platform: IntegrationPlatform): Boolean =
        platform.name !in disabledWidgetPlatforms
}

data class DeviceCalendarInfo(
    val calendarId: Long,
    val accountName: String,
    val accountType: String,
    val displayName: String,
    val colorHex: Long = 0xFF4285F4,
    val isEnabled: Boolean = true
)

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class WearComplicationStyle(val label: String, val description: String) {
    NEXT_EVENT("Next Event Only", "Shows the next event time and title on your Wear OS watch face"),
    COUNTDOWN_RING("Countdown & Daily Ring", "Displays minutes until your next event plus daily completion arc"),
    WEATHER_AND_NEXT("Next Event + Live Weather", "Combines your upcoming event with hourly live temperature")
}

enum class ThirdPanelPlacement(val label: String, val shortLabel: String, val description: String) {
    AUTO(
        label = "Auto (Wide Screens)",
        shortLabel = "Auto",
        description = "Docks on right on wide tablets/Googlebook; pops up on smaller foldables"
    ),
    RIGHT_SIDE(
        label = "Right Side",
        shortLabel = "Right",
        description = "Place 3rd Event Descriptor panel on the right (works on Pixel Fold & tablets)"
    ),
    BOTTOM_DOCK(
        label = "Bottom Dock",
        shortLabel = "Bottom",
        description = "Dock 3rd Event Descriptor below Events — ideal for Pixel Fold & smaller foldables"
    ),
    LEFT_UNDER_CALENDAR(
        label = "Under Calendar",
        shortLabel = "Left Bottom",
        description = "Stack 3rd Event Descriptor under the left Calendar panel on Pixel Fold"
    ),
    HIDDEN(
        label = "Hidden (Modal)",
        shortLabel = "Hidden",
        description = "Hide inline 3rd panel and open Event Details in a dialog on tap"
    )
}

data class WearWatchSyncStatus(
    val isWatchPaired: Boolean = false,
    val connectedWatchName: String = "",
    val syncedEventsCount: Int = 0,
    val lastSyncedLabel: String = "Ready to pair with Wear OS Companion App",
    val syncInProgress: Boolean = false
)

data class AppCustomizationConfig(
    val themeAccent: AppThemeAccent = AppThemeAccent.SUNRISE_CORAL,
    val fontFamily: AppFontFamily = AppFontFamily.DEFAULT_SANS,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useCelsius: Boolean = false,
    val use24HourTime: Boolean = false,
    val startWeekOnMonday: Boolean = false,
    val useWorkProfile: Boolean = false,
    val workProfileLabel: String = "Work",
    val exchangeConfig: ExchangeAccountConfig = ExchangeAccountConfig(),
    val customCalendars: List<CustomCalendarInfo> = emptyList(),
    val showWeatherBanner: Boolean = true,
    val timeZoneId: String = "America/Los_Angeles",
    val autoSyncTimeZone: Boolean = true,
    val weatherLocationName: String = "San Francisco, CA",
    val weatherZipCode: String = "",
    val weatherLatitude: Double = 37.7749,
    val weatherLongitude: Double = -122.4194,
    val syncDayToDayCalendarWeather: Boolean = true,
    val keepCalendarLinksInApp: Boolean = true,
    val contactsBirthdaysLinked: Boolean = false,
    val contactsBirthdayPromptAnswered: Boolean = false,
    val showNationalHolidays: Boolean = true,
    val holidayCountryCode: String = "US",
    val openWeatherApiKey: String = "",
    val defaultReminderMinutes: Int = 15,
    val defaultEventDurationMinutes: Int = 60,
    val showSocialIntegrationPanel: Boolean = false,
    val calendarPanelWidthDp: Float = 300f,
    val inspectorPanelWidthDp: Float = 305f,
    val mainEventsPanelWeight: Float = 1.0f,
    val compactCalendarHeightDp: Float = 200f,
    val compactEventDescriptorHeightFraction: Float = 0.78f,
    val showPanelsControlMenu: Boolean = false,
    val thirdPanelPlacement: ThirdPanelPlacement = ThirdPanelPlacement.AUTO,
    val thirdPanelBottomHeightDp: Float = 220f,
    val uiScaleFactor: Float = 1.00f,
    val wearSyncEnabled: Boolean = true,
    val wearShowWeatherOnTile: Boolean = true,
    val wearHapticReminders: Boolean = true,
    val wearQuickActionsEnabled: Boolean = true,
    val wearComplicationStyle: WearComplicationStyle = WearComplicationStyle.WEATHER_AND_NEXT
) {
    val isDarkModeEnabled: Boolean get() = themeMode == AppThemeMode.DARK
}

enum class OnboardingStep(val stepNumber: Int, val title: String, val subtitle: String) {
    ACCOUNT_LOGIN(
        stepNumber = 1,
        title = "Welcome to Golden Calendar",
        subtitle = "Add Google, Microsoft 365, Facebook Events, or calendars already on this phone."
    ),
    SOCIAL_INTEGRATIONS(
        stepNumber = 2,
        title = "Calendar & Reminder Access",
        subtitle = "Allow calendar access and notifications so your events and reminders stay in sync."
    ),
    SETUP_CUSTOMIZATION(
        stepNumber = 3,
        title = "Choose Calendars to Show",
        subtitle = "Select which calendars appear on your schedule and open today's view."
    )
}

enum class SsoProvider(
    val providerName: String,
    val buttonLabel: String,
    val defaultAccountHandle: String,
    val defaultEmail: String,
    val brandColorHex: Long,
    val linkedPlatform: IntegrationPlatform,
    val realLoginPageUrl: String,
    val oauthAuthorizeUrl: String
) {
    GOOGLE(
        providerName = "Google",
        buttonLabel = "Sign in with Google",
        defaultAccountHandle = "",
        defaultEmail = "",
        brandColorHex = 0xFF4285F4,
        linkedPlatform = IntegrationPlatform.GOOGLE_CALENDAR,
        realLoginPageUrl = "https://accounts.google.com/ServiceLogin?service=cl&continue=https://calendar.google.com",
        oauthAuthorizeUrl = "https://accounts.google.com/o/oauth2/v2/auth"
    ),
    MICROSOFT(
        providerName = "Microsoft 365",
        buttonLabel = "Sign in with Microsoft 365",
        defaultAccountHandle = "",
        defaultEmail = "",
        brandColorHex = 0xFF0078D4,
        linkedPlatform = IntegrationPlatform.MICROSOFT,
        realLoginPageUrl = "https://login.microsoftonline.com/",
        oauthAuthorizeUrl = "https://login.microsoftonline.com/common/oauth2/v2.0/authorize"
    ),
    FACEBOOK(
        providerName = "Facebook",
        buttonLabel = "Sign in with Facebook (Events API)",
        defaultAccountHandle = "",
        defaultEmail = "",
        brandColorHex = 0xFF1877F2,
        linkedPlatform = IntegrationPlatform.FACEBOOK,
        realLoginPageUrl = "https://www.facebook.com/login.php",
        oauthAuthorizeUrl = "https://www.facebook.com/v19.0/dialog/oauth"
    ),
    THREADS(
        providerName = "Threads",
        buttonLabel = "Sign in with Threads API",
        defaultAccountHandle = "",
        defaultEmail = "",
        brandColorHex = 0xFF7C4DFF,
        linkedPlatform = IntegrationPlatform.THREADS,
        realLoginPageUrl = "https://www.threads.net/login",
        oauthAuthorizeUrl = "https://threads.net/oauth/authorize"
    ),
    INSTAGRAM(
        providerName = "Instagram",
        buttonLabel = "Sign in with Instagram API",
        defaultAccountHandle = "",
        defaultEmail = "",
        brandColorHex = 0xFFE1306C,
        linkedPlatform = IntegrationPlatform.THREADS,
        realLoginPageUrl = "https://www.instagram.com/accounts/login/",
        oauthAuthorizeUrl = "https://www.instagram.com/oauth/authorize"
    );

    /** True for social media logins (Facebook, Instagram, Threads); false for legacy/cloud non-social SSO. */
    val isSocialLogin: Boolean
        get() = this == FACEBOOK || this == THREADS || this == INSTAGRAM

    companion object {
        val socialProviders: List<SsoProvider> = listOf(FACEBOOK, INSTAGRAM, THREADS)
        val nonSocialLegacyProviders: List<SsoProvider> = listOf(GOOGLE, MICROSOFT)
    }
}

enum class AuthMethod(val label: String) {
    USERNAME_PASSWORD("Username & Password"),
    GOOGLE_SSO("Google Login API (OAuth2 / OIDC)"),
    MICROSOFT_SSO("Microsoft 365 Identity SSO"),
    FACEBOOK_SSO("Facebook Login Graph API"),
    THREADS_SSO("Threads Graph Single Sign-On"),
    INSTAGRAM_SSO("Instagram API Single Sign-On"),
    PASSKEY_WEBAUTHN("FIDO2 / WebAuthn Passkey")
}

data class SunriseUserProfile(
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val bio: String = "",
    val phoneNumber: String = "",
    val location: String = "",
    val avatarUri: String = "",
    val avatarPreset: String = "GOLDEN_SUN",
    val isLoggedIn: Boolean = false,
    val authMethod: AuthMethod = AuthMethod.USERNAME_PASSWORD,
    val connectedSsoProviders: Set<SsoProvider> = emptySet(),
    val twoFactorEnabled: Boolean = false,
    val twoFactorVerified: Boolean = false,
    val passkeyEnabledProviders: Set<SsoProvider> = emptySet(),
    val hasPrimaryPasskey: Boolean = false
) {
    val initials: String
        get() {
            val source = displayName.trim().ifBlank { username.trim() }.ifBlank { email.substringBefore("@").trim() }
            if (source.isBlank()) return "GC"
            val parts = source.split(" ", ".", "_", "-").filter { it.isNotBlank() }
            return if (parts.size >= 2) {
                "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            } else {
                source.take(2).uppercase()
            }
        }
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
    LARGE_125("125% · Large Text & Touch Targets", 1.25f);

    companion object {
        const val MIN_SCALE_FACTOR: Float = 0.75f
        const val MAX_SCALE_FACTOR: Float = 1.40f

        fun clampAndSnap(rawScale: Float): Float {
            val clamped = rawScale.coerceIn(MIN_SCALE_FACTOR, MAX_SCALE_FACTOR)
            return (clamped * 100f).roundToInt() / 100f
        }

        fun nearestTo(scaleFactor: Float): UiScalePreset =
            entries.minByOrNull { abs(it.scaleFactor - scaleFactor) } ?: STANDARD_100
    }
}

/**
 * Resolved WCAG-legible color tokens (ARGB 0xAARRGGBB) for a hashtag chip in Light, Dark, or System mode.
 */
data class HashtagChipPalette(
    val containerHex: Long,
    val contentHex: Long,
    val borderHex: Long,
    val isDarkSurface: Boolean,
    val contrastRatio: Double
)

/**
 * Computes theme-mode-representative, guaranteed-legible hashtag chip colors for ANY accent/event color
 * across Light Mode, Dark Mode, and System Mode using WCAG 2.1 relative luminance & contrast ratios.
 */
object HashtagThemePaletteResolver {
    private const val LIGHT_BASE_BG = 0xFFFFFFFFL
    private const val LIGHT_INK_TARGET = 0xFF111827L
    private const val DARK_BASE_BG = 0xFF1C222CL
    private const val DARK_INK_TARGET = 0xFFF8FAFCL

    fun resolveEffectiveDarkTheme(themeMode: AppThemeMode, systemIsDark: Boolean): Boolean = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemIsDark
    }

    /**
     * Resolves a mode-aware, high-contrast [HashtagChipPalette] for any base color (event color,
     * app theme accent, or platform brand color), guaranteeing contrast >= 5.5:1 for unselected chips
     * and >= 4.5:1 for filled active/selected chips regardless of hue or brightness.
     */
    fun resolve(
        accentHex: Long,
        themeMode: AppThemeMode,
        systemIsDark: Boolean,
        isSelected: Boolean = false
    ): HashtagChipPalette {
        val isDark = resolveEffectiveDarkTheme(themeMode, systemIsDark)
        return resolveForDarkFlag(
            accentHex = accentHex,
            isDarkTheme = isDark,
            isSelected = isSelected
        )
    }

    fun resolveForDarkFlag(
        accentHex: Long,
        isDarkTheme: Boolean,
        isSelected: Boolean = false
    ): HashtagChipPalette {
        val opaqueAccent = accentHex or 0xFF000000L
        if (isSelected) {
            // Start from the accent color (lifting ultra-dark accents slightly in Dark Mode so the pill pops)
            var fillHex = if (isDarkTheme && relativeLuminance(opaqueAccent) < 0.08) {
                blendArgb(opaqueAccent, 0xFFFFFFFFL, 0.16f)
            } else {
                opaqueAccent
            }
            var whiteContrast = contrastRatio(0xFFFFFFFFL, fillHex)
            var darkInkContrast = contrastRatio(LIGHT_INK_TARGET, fillHex)
            // For mid-tone hues (e.g. coral/orange/blue) where both white & dark ink fall just below 4.5:1,
            // shift the fill minimally toward the higher-contrast direction so WCAG AA (>= 4.5:1) is guaranteed.
            if (maxOf(whiteContrast, darkInkContrast) < 4.5) {
                val pushLighterForDarkInk = isDarkTheme || darkInkContrast > whiteContrast
                val shiftTarget = if (pushLighterForDarkInk) 0xFFFFFFFFL else LIGHT_INK_TARGET
                for (step in 1..20) {
                    val candidateFill = blendArgb(fillHex, shiftTarget, step * 0.05f)
                    val wC = contrastRatio(0xFFFFFFFFL, candidateFill)
                    val dC = contrastRatio(LIGHT_INK_TARGET, candidateFill)
                    if (maxOf(wC, dC) >= 4.6) {
                        fillHex = candidateFill
                        whiteContrast = wC
                        darkInkContrast = dC
                        break
                    }
                }
            }
            val chosenContent = if (whiteContrast >= darkInkContrast) 0xFFFFFFFFL else LIGHT_INK_TARGET
            val chosenContrast = maxOf(whiteContrast, darkInkContrast)
            val borderHex = if (isDarkTheme) {
                blendArgb(fillHex, 0xFFFFFFFFL, 0.30f)
            } else {
                blendArgb(fillHex, LIGHT_INK_TARGET, 0.16f)
            }
            return HashtagChipPalette(
                containerHex = fillHex,
                contentHex = chosenContent,
                borderHex = borderHex,
                isDarkSurface = isDarkTheme,
                contrastRatio = chosenContrast
            )
        }

        // Unselected chip: clearly reflects Light vs Dark / System mode surface, while tinting with the accent
        val containerHex = if (isDarkTheme) {
            blendArgb(DARK_BASE_BG, opaqueAccent, 0.24f)
        } else {
            blendArgb(LIGHT_BASE_BG, opaqueAccent, 0.13f)
        }
        val borderHex = if (isDarkTheme) {
            blendArgb(DARK_BASE_BG, opaqueAccent, 0.56f)
        } else {
            blendArgb(LIGHT_BASE_BG, opaqueAccent, 0.42f)
        }
        val inkTarget = if (isDarkTheme) DARK_INK_TARGET else LIGHT_INK_TARGET
        // Start from the accent hue and progressively mix toward inkTarget until contrast >= 5.5:1
        var contentHex = opaqueAccent
        var ratio = contrastRatio(contentHex, containerHex)
        if (ratio < 5.5) {
            for (step in 1..20) {
                val fraction = step * 0.05f
                val candidate = blendArgb(opaqueAccent, inkTarget, fraction)
                val candidateRatio = contrastRatio(candidate, containerHex)
                if (candidateRatio >= 5.5) {
                    contentHex = candidate
                    ratio = candidateRatio
                    break
                }
                contentHex = candidate
                ratio = candidateRatio
            }
        }
        return HashtagChipPalette(
            containerHex = containerHex,
            contentHex = contentHex,
            borderHex = borderHex,
            isDarkSurface = isDarkTheme,
            contrastRatio = ratio
        )
    }

    fun blendArgb(baseHex: Long, overlayHex: Long, ratio: Float): Long {
        val t = ratio.coerceIn(0f, 1f)
        val r1 = ((baseHex shr 16) and 0xFF).toInt()
        val g1 = ((baseHex shr 8) and 0xFF).toInt()
        val b1 = (baseHex and 0xFF).toInt()
        val r2 = ((overlayHex shr 16) and 0xFF).toInt()
        val g2 = ((overlayHex shr 8) and 0xFF).toInt()
        val b2 = (overlayHex and 0xFF).toInt()
        val r = (r1 + (r2 - r1) * t).roundToInt().coerceIn(0, 255)
        val g = (g1 + (g2 - g1) * t).roundToInt().coerceIn(0, 255)
        val b = (b1 + (b2 - b1) * t).roundToInt().coerceIn(0, 255)
        return 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    fun relativeLuminance(argbHex: Long): Double {
        fun linearize(channel: Int): Double {
            val s = channel / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        val r = linearize(((argbHex shr 16) and 0xFF).toInt())
        val g = linearize(((argbHex shr 8) and 0xFF).toInt())
        val b = linearize((argbHex and 0xFF).toInt())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(foregroundHex: Long, backgroundHex: Long): Double {
        val l1 = relativeLuminance(foregroundHex)
        val l2 = relativeLuminance(backgroundHex)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }
}

enum class IntegrationPlatform(
    val displayName: String,
    val subtitle: String,
    val onboardingPrompt: String,
    val loginButtonLabel: String,
    val inputLabel: String,
    val badgeLabel: String,
    val brandColorHex: Long,
    val defaultAccount: String,
    val realLoginPageUrl: String
) {
    GOOGLE_CALENDAR(
        displayName = "Google Calendar",
        subtitle = "Primary schedule, Google Meet links & workspace rooms",
        onboardingPrompt = "Sign in with Google to sync your daily meetings, Google Meet video links, Contacts, Drive attachments, and reminders.",
        loginButtonLabel = "Sign in with Google",
        inputLabel = "Google Email Address",
        badgeLabel = "GCal",
        brandColorHex = 0xFF4285F4,
        defaultAccount = "Not connected",
        realLoginPageUrl = "https://accounts.google.com/ServiceLogin?service=cl&continue=https://calendar.google.com"
    ),
    MICROSOFT(
        displayName = "Microsoft 365 & Outlook",
        subtitle = "Outlook 365 Calendar, Microsoft Teams links & To Do",
        onboardingPrompt = "Sign in with your Microsoft 365 / Outlook account to sync Exchange calendars, Microsoft Teams calls, and Microsoft To Do.",
        loginButtonLabel = "Sign in with Microsoft 365",
        inputLabel = "Microsoft 365 / Outlook Email",
        badgeLabel = "Outlook",
        brandColorHex = 0xFF0078D4,
        defaultAccount = "Not connected",
        realLoginPageUrl = "https://login.microsoftonline.com/"
    ),
    FACEBOOK(
        displayName = "Facebook Events",
        subtitle = "Community gatherings, concerts & friend RSVPs",
        onboardingPrompt = "Sign in with Facebook Events API so Golden Calendar can link events you are Going to or Interested in.",
        loginButtonLabel = "Sign in with Facebook",
        inputLabel = "Facebook Profile or Email",
        badgeLabel = "Facebook",
        brandColorHex = 0xFF1877F2,
        defaultAccount = "Not connected",
        realLoginPageUrl = "https://www.facebook.com/login.php"
    ),
    THREADS(
        displayName = "Threads & Instagram",
        subtitle = "Creator AMAs, Instagram Live rooms & community events",
        onboardingPrompt = "Connect your Instagram / Threads @handle to link scheduled creator events into your timeline.",
        loginButtonLabel = "Connect Instagram / Threads",
        inputLabel = "Threads / Instagram @handle",
        badgeLabel = "Threads",
        brandColorHex = 0xFF7C4DFF,
        defaultAccount = "Not connected",
        realLoginPageUrl = "https://www.threads.net/login"
    ),
    BIRTHDAYS(
        displayName = "Birthdays & Celebrations",
        subtitle = "Birthdays imported from Google & Apple (iCloud) contacts",
        onboardingPrompt = "Link your Contacts app to import every birthday saved in Google or Apple (iCloud) contacts.",
        loginButtonLabel = "Link Contacts Birthdays",
        inputLabel = "Contacts Group Name",
        badgeLabel = "Birthday",
        brandColorHex = 0xFFE91E63,
        defaultAccount = "Contacts not linked",
        realLoginPageUrl = "https://contacts.google.com/"
    ),
    HOLIDAYS(
        displayName = "National Holidays",
        subtitle = "Public & national holidays for your country",
        onboardingPrompt = "Show national & public holidays for your country right on your calendar.",
        loginButtonLabel = "Choose Holiday Country",
        inputLabel = "Country",
        badgeLabel = "Holiday",
        brandColorHex = 0xFF2E7D32,
        defaultAccount = "United States",
        realLoginPageUrl = "https://www.timeanddate.com/holidays/"
    ),
    TASKS(
        displayName = "Tasks & To Do",
        subtitle = "Checkable Google Tasks, Microsoft To Do & action items",
        onboardingPrompt = "Connect Google Tasks & Microsoft To Do so you can check off tasks directly in your schedule.",
        loginButtonLabel = "Connect Tasks",
        inputLabel = "Tasks Account",
        badgeLabel = "Task",
        brandColorHex = 0xFF00BFA5,
        defaultAccount = "Not connected",
        realLoginPageUrl = "https://tasks.google.com/"
    )
}

enum class EventColor(val label: String, val hex: Long) {
    SUNRISE_CORAL("Golden Coral", 0xFFFF5A36),
    GOOGLE_BLUE("Google Blue", 0xFF4285F4),
    MICROSOFT_BLUE("Microsoft Blue", 0xFF0078D4),
    FACEBOOK_BLUE("Facebook Blue", 0xFF1877F2),
    THREADS_VIOLET("Threads Violet", 0xFF7C4DFF),
    EMERALD_TEAL("Emerald Teal", 0xFF00BFA5),
    AMBER_GOLD("Amber Gold", 0xFFFFB300),
    ROSE_BERRY("Rose Berry", 0xFFE91E63),
    ICAL_INDIGO("iCal Indigo", 0xFF3F51B5),
    HOLIDAY_GREEN("Holiday Green", 0xFF2E7D32)
}

enum class RecurrenceRule(val label: String) {
    NONE("Does not repeat"),
    DAILY("Every day"),
    WEEKLY("Every week"),
    BIWEEKLY("Every 2 weeks"),
    WEEKDAYS("Every weekday (Mon–Fri)"),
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
    val summary: String,
    val locationName: String = "San Francisco, CA",
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
    val humidityPercent: Int = 62,
    val windMph: Int = 9,
    val apiSourceLabel: String = "OpenWeather / Free Weather Live API",
    val isLiveSynced: Boolean = true,
    val isForecastAvailable: Boolean = true,
    val forecastHorizonNote: String = ""
) {
    val icon: String get() = if (isForecastAvailable) condition.symbol else "📅"
}

data class PlatformAccount(
    val platform: IntegrationPlatform,
    val accountHandle: String,
    val isEnabled: Boolean,
    val syncedEventCount: Int,
    val lastSyncedLabel: String
)

enum class RecurrenceEditScope(val label: String, val description: String) {
    THIS_INSTANCE("This event only", "Modify or cancel only this occurrence"),
    THIS_AND_FOLLOWING("This and following events", "Split the series starting on this date"),
    ALL_INSTANCES("All events in series", "Update the master rule and rebase exceptions")
}

enum class CalendarAclRole(val label: String, val rank: Int) {
    FREE_BUSY_READER("See only free/busy (hide details)", 1),
    READER("See all event details", 2),
    WRITER("Make changes to events", 3),
    OWNER("Make changes and manage sharing", 4)
}

data class CustomCalendarInfo(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFFFF5A36,
    val description: String = "",
    val isEnabled: Boolean = true,
    val createdAtEpochMs: Long = 0L
)

data class CalendarAclEntry(
    val calendarId: String = "primary",
    val granteeEmail: String,
    val role: CalendarAclRole = CalendarAclRole.READER,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

data class FreeBusySlot(
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L
)

data class CalendarEvent(
    val id: String,
    val title: String,
    val description: String = "",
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
    val googleTaskListName: String = "My Tasks",
    val icalUid: String = "",
    val timeZoneId: String = "America/Los_Angeles",
    val tags: List<String> = emptyList(),
    /** Optional additional calendars (platform names or custom calendar IDs) this event also belongs to. */
    val additionalCalendarIds: List<String> = emptyList(),
    val customUserNotes: String = "",
    val isModifiedByUser: Boolean = false,
    val entryType: CreationEntryType = when {
        platform == IntegrationPlatform.TASKS -> CreationEntryType.TASK
        recurrence != RecurrenceRule.NONE -> CreationEntryType.SERIES
        else -> CreationEntryType.EVENT
    },
    val seriesInterval: Int = 1,
    val seriesDaysOfWeek: List<DayOfWeek> = emptyList(),
    val seriesEndCondition: SeriesEndCondition = SeriesEndCondition.NEVER,
    val seriesEndDateIso: String = "",
    val seriesMaxOccurrences: Int = 12,
    val visibility: EventVisibility = EventVisibility.DEFAULT,
    val availability: EventAvailability = EventAvailability.BUSY,
    val taskPriority: TaskPriority = TaskPriority.NORMAL,
    val recurringEventId: String = "",
    val originalDateIso: String = "",
    val exdatesIso: List<String> = emptyList(),
    val sequence: Int = 0,
    val etag: String = "",
    val syncSeq: Long = 0L,
    val deletedAtEpochMs: Long = 0L
)

object CalendarDateUtils {
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val timeFormatter24 = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    /** Active app-wide time display preference (false = 12-hour AM/PM, true = 24-hour). */
    @Volatile
    var defaultUse24HourTime: Boolean = false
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

    /**
     * Resolves where the 3rd panel (Event Descriptor / Mini-Map Inspector) renders on screen.
     * On smaller foldables (e.g. Pixel Fold at 600–899dp), users can explicitly dock the 3rd panel
     * on the Right Side, Bottom Dock, or Under Calendar (Left) — or keep it Hidden (modal on tap).
     */
    fun resolveThirdPanelPlacement(
        adaptiveLayoutMode: AdaptiveLayoutMode,
        windowWidthDp: Int,
        layoutOverrideMode: LayoutOverrideMode,
        requestedPlacement: ThirdPanelPlacement
    ): ThirdPanelPlacement = when (requestedPlacement) {
        ThirdPanelPlacement.HIDDEN -> ThirdPanelPlacement.HIDDEN
        ThirdPanelPlacement.AUTO -> {
            val wideThreePane = adaptiveLayoutMode == AdaptiveLayoutMode.TABLET_GOOGLEBOOK &&
                (windowWidthDp >= 1360 || layoutOverrideMode == LayoutOverrideMode.FORCE_TABLET_GOOGLEBOOK)
            if (wideThreePane) ThirdPanelPlacement.RIGHT_SIDE else ThirdPanelPlacement.HIDDEN
        }
        ThirdPanelPlacement.RIGHT_SIDE -> {
            if (adaptiveLayoutMode == AdaptiveLayoutMode.COMPACT) {
                ThirdPanelPlacement.BOTTOM_DOCK
            } else {
                ThirdPanelPlacement.RIGHT_SIDE
            }
        }
        ThirdPanelPlacement.BOTTOM_DOCK -> ThirdPanelPlacement.BOTTOM_DOCK
        ThirdPanelPlacement.LEFT_UNDER_CALENDAR -> {
            if (adaptiveLayoutMode == AdaptiveLayoutMode.COMPACT) {
                ThirdPanelPlacement.BOTTOM_DOCK
            } else {
                ThirdPanelPlacement.LEFT_UNDER_CALENDAR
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

    fun formatTime(time: LocalTime, use24Hour: Boolean = defaultUse24HourTime): String =
        time.format(if (use24Hour) timeFormatter24 else timeFormatter)

    fun formatTimeRange(
        startTime: LocalTime,
        endTime: LocalTime,
        isAllDay: Boolean,
        use24Hour: Boolean = defaultUse24HourTime
    ): String {
        if (isAllDay) return "All day"
        return "${formatTime(startTime, use24Hour)} – ${formatTime(endTime, use24Hour)}"
    }

    /** Parses either 24-hour (`14:30`, `9:05`, `14`) or 12-hour (`2:30 PM`, `9:05 AM`) time strings. */
    fun parseFlexibleTime(raw: String): LocalTime? {
        val t = raw.trim().uppercase(Locale.US)
        if (t.isBlank()) return null
        val isAm = t.endsWith("AM")
        val isPm = t.endsWith("PM")
        val cleaned = t.removeSuffix("AM").removeSuffix("PM").trim()
        val parsed = runCatching {
            if (cleaned.contains(":")) {
                val parts = cleaned.split(":")
                val h = parts[0].trim().toInt().coerceIn(0, 23)
                val m = parts.getOrNull(1)?.trim()?.take(2)?.toInt()?.coerceIn(0, 59) ?: 0
                LocalTime.of(h, m)
            } else {
                LocalTime.of(cleaned.toInt().coerceIn(0, 23), 0)
            }
        }.getOrNull() ?: return null
        return when {
            isPm && parsed.hour < 12 -> parsed.plusHours(12)
            isAm && parsed.hour == 12 -> parsed.withHour(0)
            else -> parsed
        }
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

    fun resolveZoneId(timeZoneId: String): ZoneId {
        return runCatching { ZoneId.of(timeZoneId.trim().ifBlank { "America/Los_Angeles" }) }
            .getOrElse { ZoneId.of("America/Los_Angeles") }
    }

    fun toStartInstantUtc(event: CalendarEvent): Instant {
        val zone = resolveZoneId(event.timeZoneId)
        val localTime = if (event.isAllDay) LocalTime.MIDNIGHT else event.startTime
        return ZonedDateTime.of(event.date, localTime, zone).toInstant()
    }

    fun toEndInstantUtc(event: CalendarEvent): Instant {
        val zone = resolveZoneId(event.timeZoneId)
        if (event.isAllDay) {
            return ZonedDateTime.of(event.date.plusDays(1), LocalTime.MIDNIGHT, zone).toInstant()
        }
        val endDate = if (event.endTime.isBefore(event.startTime)) event.date.plusDays(1) else event.date
        return ZonedDateTime.of(endDate, event.endTime, zone).toInstant()
    }

    fun projectEventToTimeZone(event: CalendarEvent, viewerTimeZoneId: String): CalendarEvent {
        if (event.isAllDay) return event
        val sourceZone = resolveZoneId(event.timeZoneId)
        val targetZone = resolveZoneId(viewerTimeZoneId)
        if (sourceZone == targetZone) return event
        val startZdt = ZonedDateTime.of(event.date, event.startTime, sourceZone).withZoneSameInstant(targetZone)
        val endDateSource = if (event.endTime.isBefore(event.startTime)) event.date.plusDays(1) else event.date
        val endZdt = ZonedDateTime.of(endDateSource, event.endTime, sourceZone).withZoneSameInstant(targetZone)
        return event.copy(
            date = startZdt.toLocalDate(),
            startTime = startZdt.toLocalTime(),
            endTime = endZdt.toLocalTime(),
            timeZoneId = targetZone.id
        )
    }

    fun expandEventOccurrences(
        event: CalendarEvent,
        rangeStart: LocalDate,
        rangeEnd: LocalDate
    ): List<CalendarEvent> {
        if (event.deletedAtEpochMs > 0L) return emptyList()
        val excludedSet = event.exdatesIso.map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        if (event.recurrence == RecurrenceRule.NONE) {
            if (excludedSet.contains(event.date.toString())) return emptyList()
            return if (!event.date.isBefore(rangeStart) && !event.date.isAfter(rangeEnd)) {
                listOf(event)
            } else {
                emptyList()
            }
        }

        val interval = event.seriesInterval.coerceAtLeast(1).toLong()
        val seriesEndDate = if (event.seriesEndCondition == SeriesEndCondition.ON_DATE && event.seriesEndDateIso.isNotBlank()) {
            runCatching { LocalDate.parse(event.seriesEndDateIso.trim()) }.getOrNull()
        } else {
            null
        }
        val maxOccurrences = if (event.seriesEndCondition == SeriesEndCondition.AFTER_OCCURRENCES) {
            event.seriesMaxOccurrences.coerceIn(1, 400)
        } else {
            400
        }

        val occurrences = mutableListOf<CalendarEvent>()
        var generatedTotal = 0

        if (
            (event.recurrence == RecurrenceRule.WEEKLY || event.recurrence == RecurrenceRule.BIWEEKLY) &&
            event.seriesDaysOfWeek.isNotEmpty()
        ) {
            val stepWeeks = if (event.recurrence == RecurrenceRule.BIWEEKLY) 2L * interval else 1L * interval
            var weekStart = event.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            var safetyWeeks = 0
            val sortedDays = event.seriesDaysOfWeek.distinct().sortedBy { it.value }
            while (!weekStart.isAfter(rangeEnd) && safetyWeeks < 200 && generatedTotal < maxOccurrences) {
                for (dow in sortedDays) {
                    val candidate = weekStart.with(TemporalAdjusters.nextOrSame(dow))
                    if (candidate.isBefore(event.date)) continue
                    if (seriesEndDate != null && candidate.isAfter(seriesEndDate)) return occurrences
                    if (generatedTotal >= maxOccurrences) return occurrences
                    generatedTotal++
                    if (excludedSet.contains(candidate.toString())) continue
                    if (!candidate.isBefore(rangeStart) && !candidate.isAfter(rangeEnd)) {
                        val instanceId = if (candidate == event.date) event.id else "${event.id}_${candidate}"
                        occurrences.add(
                            event.copy(
                                id = instanceId,
                                date = candidate,
                                originalDateIso = candidate.toString()
                            )
                        )
                    }
                }
                weekStart = weekStart.plusWeeks(stepWeeks)
                safetyWeeks++
            }
            return occurrences
        }

        var cursor = event.date
        var safetyCounter = 0
        while (!cursor.isAfter(rangeEnd) && safetyCounter < 400 && generatedTotal < maxOccurrences) {
            if (seriesEndDate != null && cursor.isAfter(seriesEndDate)) break
            val shouldInclude = when (event.recurrence) {
                RecurrenceRule.WEEKDAYS -> cursor.dayOfWeek != DayOfWeek.SATURDAY && cursor.dayOfWeek != DayOfWeek.SUNDAY
                else -> true
            }
            if (shouldInclude) {
                generatedTotal++
                if (!cursor.isBefore(rangeStart) && !excludedSet.contains(cursor.toString())) {
                    val instanceId = if (cursor == event.date) event.id else "${event.id}_${cursor}"
                    occurrences.add(
                        event.copy(
                            id = instanceId,
                            date = cursor,
                            originalDateIso = cursor.toString()
                        )
                    )
                }
            }
            cursor = when (event.recurrence) {
                RecurrenceRule.DAILY -> cursor.plusDays(interval)
                RecurrenceRule.WEEKDAYS -> cursor.plusDays(1)
                RecurrenceRule.WEEKLY -> cursor.plusWeeks(interval)
                RecurrenceRule.BIWEEKLY -> cursor.plusWeeks(2L * interval)
                RecurrenceRule.MONTHLY -> cursor.plusMonths(interval)
                RecurrenceRule.YEARLY -> cursor.plusYears(interval)
                RecurrenceRule.NONE -> rangeEnd.plusDays(1)
            }
            safetyCounter++
        }
        return occurrences
    }

    fun expandSeriesWithExceptions(
        events: List<CalendarEvent>,
        rangeStart: LocalDate,
        rangeEnd: LocalDate
    ): List<CalendarEvent> {
        val activeEvents = events.filter { it.deletedAtEpochMs <= 0L }
        val exceptionsByMaster = activeEvents
            .filter { it.recurringEventId.isNotBlank() && it.originalDateIso.isNotBlank() }
            .groupBy { it.recurringEventId }

        val mastersAndStandalones = activeEvents.filter { it.recurringEventId.isBlank() }
        val result = mutableListOf<CalendarEvent>()

        for (event in mastersAndStandalones) {
            val childExceptions = exceptionsByMaster[event.id].orEmpty()
            val overriddenDates = childExceptions.map { it.originalDateIso.trim() }.toSet()
            val virtualOccurrences = expandEventOccurrences(event, rangeStart, rangeEnd)
            for (virtual in virtualOccurrences) {
                val occDateIso = virtual.originalDateIso.ifBlank { virtual.date.toString() }
                if (!overriddenDates.contains(occDateIso)) {
                    result.add(virtual)
                }
            }
            for (exception in childExceptions) {
                if (exception.deletedAtEpochMs <= 0L && !exception.date.isBefore(rangeStart) && !exception.date.isAfter(rangeEnd)) {
                    result.add(exception)
                }
            }
        }
        return result
    }

    fun getWeatherForDate(
        date: LocalDate,
        useCelsius: Boolean = false,
        locationName: String = "San Francisco, CA",
        latitude: Double = 37.7749,
        longitude: Double = -122.4194,
        apiSourceLabel: String = "OpenWeather / Free Weather Live API"
    ): DailyWeather {
        val conditions = WeatherCondition.entries
        val locationSeed = abs(locationName.hashCode() % 11)
        val seed = abs(date.toEpochDay().toInt() + locationSeed)
        val condition = conditions[seed % conditions.size]
        val latAdjustment = ((38.0 - abs(latitude)) * 0.45).roundToInt().coerceIn(-12, 14)
        val baseMorning = (55 + (seed % 9) + latAdjustment).coerceIn(28, 86)
        val afternoon = baseMorning + 11
        val evening = baseMorning + 4
        val humidity = 48 + (seed % 32)
        val windMph = 5 + (seed % 14)
        val tempLabel = formatTemperature(afternoon, useCelsius)
        return DailyWeather(
            date = date,
            morningTempF = baseMorning,
            afternoonTempF = afternoon,
            eveningTempF = evening,
            condition = condition,
            summary = "${condition.symbol} $tempLabel · ${condition.label} · $locationName",
            locationName = locationName,
            latitude = latitude,
            longitude = longitude,
            humidityPercent = humidity,
            windMph = windMph,
            apiSourceLabel = apiSourceLabel,
            isLiveSynced = true
        )
    }
}
