package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.BackendDatabaseHealthSummary
import com.droid.sunrisecalendar.model.CalendarAclEntry
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.DeviceCalendarInfo
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.GoogleCalendarSyncJournalEntry
import com.droid.sunrisecalendar.model.GoogleContactItem
import com.droid.sunrisecalendar.model.GoogleDriveAttachment
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.ICalImportSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.MicrosoftSyncSummary
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.PostgresqlDatabaseSyncStatus
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import java.time.LocalDate
import java.time.LocalTime

interface CalendarDataSource {
    fun loadEvents(): List<CalendarEvent>
    fun upsertEvent(event: CalendarEvent)
    fun upsertEventsBatch(events: List<CalendarEvent>) {
        events.forEach { upsertEvent(it) }
    }
    fun deleteEvent(eventId: String)
    fun loadPlatformAccounts(): List<PlatformAccount>
    fun updatePlatformEnabled(platform: IntegrationPlatform, isEnabled: Boolean)
    fun updatePlatformLogin(platform: IntegrationPlatform, accountHandle: String, isEnabled: Boolean = true)
    fun isOnboardingCompleted(): Boolean = false
    fun setOnboardingCompleted(completed: Boolean) {}
    fun loadUiScalePreset(): UiScalePreset = UiScalePreset.STANDARD_100
    fun saveUiScalePreset(preset: UiScalePreset) {}
    fun loadLayoutOverrideMode(): LayoutOverrideMode = LayoutOverrideMode.AUTO_DETECT
    fun saveLayoutOverrideMode(mode: LayoutOverrideMode) {}
    fun loadUserProfile(): SunriseUserProfile = SunriseUserProfile()
    fun saveUserProfile(profile: SunriseUserProfile) {}
    fun loadWidgetCustomization(): WidgetCustomizationConfig = WidgetCustomizationConfig()
    fun saveWidgetCustomization(config: WidgetCustomizationConfig) {}
    fun loadAppCustomization(): AppCustomizationConfig = AppCustomizationConfig()
    fun saveAppCustomization(config: AppCustomizationConfig) {}
    fun loadGoogleSyncSummary(): GoogleSyncSummary = GoogleSyncSummary()
    fun saveGoogleSyncSummary(summary: GoogleSyncSummary) {}
    fun loadMicrosoftSyncSummary(): MicrosoftSyncSummary = MicrosoftSyncSummary()
    fun saveMicrosoftSyncSummary(summary: MicrosoftSyncSummary) {}
    fun loadTwoFactorAuthState(): TwoFactorAuthState = TwoFactorAuthState()
    fun saveTwoFactorAuthState(state: TwoFactorAuthState) {}
    fun loadPasskeyCredentials(): List<PasskeyCredential> = emptyList()
    fun savePasskeyCredentials(credentials: List<PasskeyCredential>) {}
    fun loadICalImportSummary(): ICalImportSummary = ICalImportSummary()
    fun saveICalImportSummary(summary: ICalImportSummary) {}
    fun loadPostgresSyncStatus(): PostgresqlDatabaseSyncStatus = PostgresqlDatabaseSyncStatus()
    fun savePostgresSyncStatus(status: PostgresqlDatabaseSyncStatus) {}
    fun loadOAuthAccessToken(provider: SsoProvider): String = ""
    fun saveOAuthAccessToken(provider: SsoProvider, token: String) {}
    fun loadOAuthRefreshToken(provider: SsoProvider): String = ""
    fun saveOAuthRefreshToken(provider: SsoProvider, refreshToken: String) {}
    fun loadCustomOAuthClientId(provider: SsoProvider): String = ""
    fun saveCustomOAuthClientId(provider: SsoProvider, clientId: String) {}
    fun loadSubscribedIcsUrls(): List<String> = emptyList()
    fun saveSubscribedIcsUrls(urls: List<String>) {}
    fun loadSocialAuthSessions(): List<SocialAuthSessionRecord> = emptyList()
    fun saveSocialAuthSession(session: SocialAuthSessionRecord) {}
    fun removeSocialAuthSession(provider: SsoProvider) {}
    fun loadGoogleSyncJournal(): List<GoogleCalendarSyncJournalEntry> = emptyList()
    fun appendGoogleSyncJournalEntry(entry: GoogleCalendarSyncJournalEntry) {}
    fun loadCalendarAclEntries(calendarId: String = "primary"): List<CalendarAclEntry> = emptyList()
    fun saveCalendarAclEntry(entry: CalendarAclEntry) {}
    fun loadBackendDatabaseHealth(): BackendDatabaseHealthSummary {
        val allEvents = loadEvents()
        return BackendDatabaseHealthSummary(
            schemaVersion = 5,
            walModeEnabled = true,
            indexedTablesCount = 5,
            totalEventsCount = allEvents.size,
            totalTasksCount = allEvents.count { it.platform == IntegrationPlatform.TASKS || it.entryType == CreationEntryType.TASK },
            totalSeriesCount = allEvents.count { it.recurrence != RecurrenceRule.NONE || it.entryType == CreationEntryType.SERIES },
            activeSocialSessionsCount = loadSocialAuthSessions().count { it.isConnected },
            googleSyncJournalEntriesCount = loadGoogleSyncJournal().size,
            pendingDirtyEventsCount = allEvents.count { it.isModifiedByUser },
            lastTransactionLabel = "SQLite v5 WAL + PostgreSQL Schema Active"
        )
    }
    fun loadNotifiedEventKeys(): Set<String> = emptySet()
    fun saveNotifiedEventKeys(keys: Set<String>) {}
    fun loadDisabledDeviceCalendarIds(): Set<Long> = emptySet()
    fun saveDisabledDeviceCalendarIds(ids: Set<Long>) {}
    fun loadDiscoveredDeviceCalendars(): List<DeviceCalendarInfo> = emptyList()
    fun saveDiscoveredDeviceCalendars(calendars: List<DeviceCalendarInfo>) {}
    fun resetToFreshInstallation() {}
}

object SunriseSeedData {
    val LEGACY_DEMO_EVENT_IDS: Set<String> = setOf(
        "gcal-morning-sync",
        "msft-q4-exec-review",
        "threads-audio-design",
        "fb-indie-rooftop-concert",
        "bday-marcus-vance",
        "task-ship-widget",
        "gcal-design-critique",
        "threads-creator-ama",
        "gcal-dinner-reservation",
        "fb-farmers-market",
        "bday-elena-rostova",
        "threads-sunday-sketch"
    )

    val LEGACY_DEMO_EVENT_PREFIXES: List<String> = listOf(
        "msft-teams-",
        "msft-onedrive-",
        "gcal-eco-",
        "gtask-eco-",
        "fb-sync-",
        "threads-sync-",
        "ical-sample-",
        "extra-sync-"
    )

    fun freshPlatformAccounts(): List<PlatformAccount> =
        IntegrationPlatform.entries.map { platform ->
            PlatformAccount(
                platform = platform,
                accountHandle = platform.defaultAccount,
                isEnabled = true,
                syncedEventCount = 0,
                lastSyncedLabel = "Not connected · Sign in to sync"
            )
        }

    fun defaultPlatformAccounts(): List<PlatformAccount> =
        IntegrationPlatform.entries.map { platform ->
            PlatformAccount(
                platform = platform,
                accountHandle = platform.defaultAccount,
                isEnabled = true,
                syncedEventCount = 0,
                lastSyncedLabel = "Ready to sync"
            )
        }

    fun initialEvents(anchorDate: LocalDate): List<CalendarEvent> = listOf(
        CalendarEvent(
            id = "gcal-morning-sync",
            title = "Product & Design Morning Standup",
            description = "Daily alignment on Q4 mobile roadmap, Golden Calendar interactions, and sprint velocity.",
            date = anchorDate,
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(9, 45),
            isAllDay = false,
            location = "Google Meet · Studio 4B",
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.GOOGLE_BLUE,
            recurrence = RecurrenceRule.DAILY,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "calendar@account.local",
            meetingUrl = "meet.google.com/sun-morn-sync",
            attendees = listOf("Calendar Organizer", "Marcus Vance", "Elena Rostova", "Devon Brooks"),
            reminderMinutes = 10
        ),
        CalendarEvent(
            id = "msft-outlook-architecture",
            title = "Microsoft 365 & Cross-Platform Calendar Sync",
            description = "Outlook Calendar & Microsoft Teams call reviewing Exchange calendar sync, OneDrive decks, and iCal (.ics) interoperability.",
            date = anchorDate,
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(11, 0),
            isAllDay = false,
            location = "Microsoft Teams · Building 92",
            platform = IntegrationPlatform.MICROSOFT,
            color = EventColor.MICROSOFT_BLUE,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "calendar@microsoft365.local",
            meetingUrl = "teams.microsoft.com/l/meetup-join/sunrise-remix",
            attendees = listOf("calendar@microsoft365.local", "elena.rostova@outlook.com"),
            reminderMinutes = 15,
            driveAttachments = listOf("OneDrive_Enterprise_Roadmap.pptx")
        ),
        CalendarEvent(
            id = "threads-creator-ama",
            title = "Threads Live: Mobile Craft & Micro-Interactions",
            description = "Hosting a live community Q&A thread on Golden Calendar ergonomics and tactile UI motion.",
            date = anchorDate,
            startTime = LocalTime.of(11, 30),
            endTime = LocalTime.of(12, 30),
            isAllDay = false,
            location = "Threads Audio Room · @creator",
            platform = IntegrationPlatform.THREADS,
            color = EventColor.THREADS_VIOLET,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "@creator",
            meetingUrl = "threads.net/@creator/live",
            attendees = listOf("@creator", "@motion.craft", "@compose.daily"),
            reminderMinutes = 15
        ),
        CalendarEvent(
            id = "task-flight-checkin",
            title = "Review keynote deck & export widget assets",
            description = "Finalize the Golden Calendar Agenda home screen widget adaptive previews before afternoon review.",
            date = anchorDate,
            startTime = LocalTime.of(14, 0),
            endTime = LocalTime.of(14, 45),
            isAllDay = false,
            location = "Workspace Desk",
            platform = IntegrationPlatform.TASKS,
            color = EventColor.EMERALD_TEAL,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "Google Tasks",
            attendees = listOf("Calendar Organizer"),
            reminderMinutes = 30,
            isCompleted = false
        ),
        CalendarEvent(
            id = "fb-rooftop-jazz",
            title = "Sunset Vinyl & Espresso Social at Conservatory",
            description = "Facebook Event hosted by Bay Area Design Guild · 48 friends going, 19 interested.",
            date = anchorDate,
            startTime = LocalTime.of(18, 30),
            endTime = LocalTime.of(20, 30),
            isAllDay = false,
            location = "The Conservatory Rooftop · SoMa",
            platform = IntegrationPlatform.FACEBOOK,
            color = EventColor.FACEBOOK_BLUE,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "fb.com/events/sunset-vinyl",
            attendees = listOf("Liam O'Connor", "Sofia Patel", "Noah Kim", "Chloe Bennett"),
            reminderMinutes = 60
        ),
        CalendarEvent(
            id = "bday-maya-lin",
            title = "Maya Lin's Birthday 🎂",
            description = "Send Maya a Golden Calendar birthday card or post a wish on Facebook & Threads!",
            date = anchorDate,
            startTime = LocalTime.of(0, 0),
            endTime = LocalTime.of(23, 59),
            isAllDay = true,
            location = "Synced from Facebook & Contacts",
            platform = IntegrationPlatform.BIRTHDAYS,
            color = EventColor.SUNRISE_CORAL,
            recurrence = RecurrenceRule.YEARLY,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "@maya.creates",
            attendees = listOf("Maya Lin"),
            reminderMinutes = 60
        ),
        CalendarEvent(
            id = "gcal-arch-review",
            title = "Android Glance & Compose Architecture Deep Dive",
            description = "Reviewing widget RemoteViews latency, SQLite persistence, and smooth calendar pager transitions.",
            date = anchorDate.plusDays(1),
            startTime = LocalTime.of(10, 30),
            endTime = LocalTime.of(12, 0),
            isAllDay = false,
            location = "Building 43 · Room Horizon",
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.GOOGLE_BLUE,
            recurrence = RecurrenceRule.WEEKLY,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "calendar@account.local",
            meetingUrl = "meet.google.com/gln-arch-rev",
            attendees = listOf("Calendar Organizer", "Samir Shah", "Hannah Abbott"),
            reminderMinutes = 15
        ),
        CalendarEvent(
            id = "threads-design-crit",
            title = "Threads Drop: Open Source Iconography Pack",
            description = "Scheduled multi-post thread unveiling the new Golden Calendar vector weather & social icon system.",
            date = anchorDate.plusDays(1),
            startTime = LocalTime.of(15, 0),
            endTime = LocalTime.of(16, 0),
            isAllDay = false,
            location = "Threads Scheduled Post",
            platform = IntegrationPlatform.THREADS,
            color = EventColor.THREADS_VIOLET,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.INTERESTED,
            socialHandle = "@sunrise.design",
            meetingUrl = "threads.net/@sunrise.design",
            attendees = listOf("@sunrise.design", "@creator"),
            reminderMinutes = 15
        ),
        CalendarEvent(
            id = "fb-farmers-market",
            title = "Ferry Building Artisans & Coffee Tasting",
            description = "Facebook Community Event · Specialty pour-over flights and local pastries.",
            date = anchorDate.plusDays(2),
            startTime = LocalTime.of(9, 30),
            endTime = LocalTime.of(11, 30),
            isAllDay = false,
            location = "Ferry Building Plaza · Embarcadero",
            platform = IntegrationPlatform.FACEBOOK,
            color = EventColor.FACEBOOK_BLUE,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.INTERESTED,
            socialHandle = "fb.com/events/ferry-coffee",
            attendees = listOf("Sofia Patel", "Lucas Meyer"),
            reminderMinutes = 30
        ),
        CalendarEvent(
            id = "gcal-dinner-rsvp",
            title = "Team Celebration Dinner at Nopa",
            description = "Reservation for 6 under Calendar Organizer. Celebrating the Golden Calendar milestone.",
            date = anchorDate.plusDays(2),
            startTime = LocalTime.of(19, 0),
            endTime = LocalTime.of(21, 0),
            isAllDay = false,
            location = "560 Divisadero St · San Francisco",
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.AMBER_GOLD,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "calendar@account.local",
            attendees = listOf("Calendar Organizer", "Marcus Vance", "Elena Rostova", "Samir Shah"),
            reminderMinutes = 60
        ),
        CalendarEvent(
            id = "bday-jordan",
            title = "Jordan Taylor's Birthday 🎈",
            description = "Synced from Facebook Friends & Google Contacts.",
            date = anchorDate.plusDays(3),
            startTime = LocalTime.of(0, 0),
            endTime = LocalTime.of(23, 59),
            isAllDay = true,
            location = "Facebook Birthday Reminder",
            platform = IntegrationPlatform.BIRTHDAYS,
            color = EventColor.ROSE_BERRY,
            recurrence = RecurrenceRule.YEARLY,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "@jordan.taylor",
            attendees = listOf("Jordan Taylor"),
            reminderMinutes = 60
        ),
        CalendarEvent(
            id = "task-weekly-retro",
            title = "Publish Sprint Retro Notes to Workspace",
            description = "Summarize user feedback on the Golden Calendar mini-month scrubber and widget agenda density.",
            date = anchorDate.minusDays(1),
            startTime = LocalTime.of(16, 0),
            endTime = LocalTime.of(16, 45),
            isAllDay = false,
            location = "Google Docs",
            platform = IntegrationPlatform.TASKS,
            color = EventColor.EMERALD_TEAL,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "Google Tasks",
            attendees = listOf("Calendar Organizer"),
            reminderMinutes = 15,
            isCompleted = true
        ),
        CalendarEvent(
            id = "fb-gallery-night",
            title = "First Thursday Indie Art & Synth Showcase",
            description = "Facebook Event · Live modular synth performance and digital typography exhibition.",
            date = anchorDate.plusDays(4),
            startTime = LocalTime.of(18, 0),
            endTime = LocalTime.of(21, 0),
            isAllDay = false,
            location = "Minnesota Street Project · Dogpatch",
            platform = IntegrationPlatform.FACEBOOK,
            color = EventColor.FACEBOOK_BLUE,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "fb.com/events/indie-art-synth",
            attendees = listOf("Chloe Bennett", "Noah Kim"),
            reminderMinutes = 45
        )
    )

    fun extraSyncedPlatformEvents(anchorDate: LocalDate): List<CalendarEvent> = listOf(
        CalendarEvent(
            id = "threads-live-sync-${anchorDate}",
            title = "Threads Creator Roundtable: Designing for Glanceability",
            description = "Newly synced from @threads.design · Live conversational thread on home screen widgets.",
            date = anchorDate,
            startTime = LocalTime.of(16, 30),
            endTime = LocalTime.of(17, 30),
            isAllDay = false,
            location = "Threads Live · @threads.design",
            platform = IntegrationPlatform.THREADS,
            color = EventColor.THREADS_VIOLET,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.INTERESTED,
            socialHandle = "@threads.design",
            meetingUrl = "threads.net/@threads.design",
            attendees = listOf("@threads.design", "@creator"),
            reminderMinutes = 15
        ),
        CalendarEvent(
            id = "fb-weekend-run-${anchorDate}",
            title = "Marina Sunrise 5K Run & Matcha Meetup",
            description = "Newly synced from Facebook Events · 32 friends marked Going.",
            date = anchorDate.plusDays(1),
            startTime = LocalTime.of(7, 30),
            endTime = LocalTime.of(9, 0),
            isAllDay = false,
            location = "Crissy Field East Beach",
            platform = IntegrationPlatform.FACEBOOK,
            color = EventColor.FACEBOOK_BLUE,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "fb.com/events/sunrise-run-club",
            attendees = listOf("Liam O'Connor", "Maya Lin"),
            reminderMinutes = 30
        )
    )

    fun syncedGoogleContacts(googleEmail: String): List<GoogleContactItem> = listOf(
        GoogleContactItem(
            id = "gcontact-1",
            name = "Elena Rostova",
            email = "elena.rostova@gmail.com",
            birthdayMonthDay = "Nov 11",
            roleOrGroup = "Google Contacts · Product Engineering"
        ),
        GoogleContactItem(
            id = "gcontact-2",
            name = "Marcus Vance",
            email = "marcus.vance@gmail.com",
            birthdayMonthDay = "Nov 18",
            roleOrGroup = "Google Contacts · Design Systems"
        ),
        GoogleContactItem(
            id = "gcontact-3",
            name = "Samir Shah",
            email = "samir.shah@gmail.com",
            birthdayMonthDay = "Dec 04",
            roleOrGroup = "Google Contacts · Android Platform"
        ),
        GoogleContactItem(
            id = "gcontact-4",
            name = "Maya Lin",
            email = "maya.lin@gmail.com",
            birthdayMonthDay = "Nov 10",
            roleOrGroup = "Google Contacts · Starred Friends"
        )
    )

    fun syncedGoogleDriveAttachments(googleEmail: String): List<GoogleDriveAttachment> = listOf(
        GoogleDriveAttachment(
            id = "gdrive-1",
            fileName = "Q4_Sunrise_Product_Roadmap.slides",
            mimeLabel = "Google Slides",
            driveUrl = "drive.google.com/file/d/sunrise-q4-slides",
            linkedEventTitle = "Google Workspace Sync: Quarterly Strategy & Meet"
        ),
        GoogleDriveAttachment(
            id = "gdrive-2",
            fileName = "Google_Sync_Architecture_Spec.pdf",
            mimeLabel = "PDF Document",
            driveUrl = "drive.google.com/file/d/sunrise-arch-spec",
            linkedEventTitle = "Google Workspace Sync: Quarterly Strategy & Meet"
        ),
        GoogleDriveAttachment(
            id = "gdrive-3",
            fileName = "Golden_Calendar_Drive_Backup_${googleEmail.substringBefore("@")}.json",
            mimeLabel = "Google Drive AppData Backup",
            driveUrl = "drive.google.com/drive/appdata/sunrise-backup",
            linkedEventTitle = "Google Drive Sync: Shared Calendar Deck & Cloud Backup"
        ),
        GoogleDriveAttachment(
            id = "gdrive-4",
            fileName = "Shared_Team_OKRs_2026.sheets",
            mimeLabel = "Google Sheets",
            driveUrl = "drive.google.com/spreadsheets/d/team-okrs",
            linkedEventTitle = "Google Drive Sync: Shared Calendar Deck & Cloud Backup"
        )
    )

    fun syncedGoogleEcosystemEvents(
        googleEmail: String,
        anchorDate: LocalDate,
        scopes: Set<GoogleSyncScope>
    ): List<CalendarEvent> {
        val cleanEmail = googleEmail.trim().ifBlank { "calendar@account.local" }
        val results = mutableListOf<CalendarEvent>()

        if (GoogleSyncScope.CALENDAR_EVENTS in scopes) {
            results.add(
                CalendarEvent(
                    id = "google-sync-cal-strategy",
                    title = "Google Workspace Sync: Quarterly Strategy & Meet",
                    description = "Synced from Google Calendar ($cleanEmail) with Google Contacts attendees and Google Drive slide deck attachments.",
                    date = anchorDate,
                    startTime = LocalTime.of(13, 0),
                    endTime = LocalTime.of(14, 0),
                    isAllDay = false,
                    location = "Google Meet · Workspace Room 7A",
                    platform = IntegrationPlatform.GOOGLE_CALENDAR,
                    color = EventColor.GOOGLE_BLUE,
                    recurrence = RecurrenceRule.NONE,
                    rsvpStatus = RsvpStatus.GOING,
                    socialHandle = cleanEmail,
                    meetingUrl = "meet.google.com/gcal-sync-live",
                    attendees = listOf(cleanEmail, "elena.rostova@gmail.com", "marcus.vance@gmail.com"),
                    reminderMinutes = 15,
                    driveAttachments = listOf(
                        "Q4_Sunrise_Product_Roadmap.slides",
                        "Google_Sync_Architecture_Spec.pdf"
                    )
                )
            )
        }

        if (GoogleSyncScope.GOOGLE_DRIVE in scopes) {
            results.add(
                CalendarEvent(
                    id = "google-sync-drive-backup",
                    title = "Google Drive Sync: Shared Calendar Deck & Cloud Backup",
                    description = "Synced from Google Drive ($cleanEmail) · Attached OKR spreadsheet and automated Golden Calendar cloud state snapshot.",
                    date = anchorDate,
                    startTime = LocalTime.of(15, 15),
                    endTime = LocalTime.of(16, 0),
                    isAllDay = false,
                    location = "Google Drive Workspace",
                    platform = IntegrationPlatform.GOOGLE_CALENDAR,
                    color = EventColor.GOOGLE_BLUE,
                    recurrence = RecurrenceRule.NONE,
                    rsvpStatus = RsvpStatus.GOING,
                    socialHandle = cleanEmail,
                    meetingUrl = "drive.google.com/drive/my-drive",
                    attendees = listOf(cleanEmail, "samir.shah@gmail.com"),
                    reminderMinutes = 10,
                    driveAttachments = listOf(
                        "Golden_Calendar_Drive_Backup_${cleanEmail.substringBefore("@")}.json",
                        "Shared_Team_OKRs_2026.sheets"
                    )
                )
            )
        }

        if (GoogleSyncScope.GOOGLE_CONTACTS in scopes) {
            results.add(
                CalendarEvent(
                    id = "google-sync-contact-bday",
                    title = "Elena Rostova's Birthday (Google Contacts) 🎂",
                    description = "Imported automatically from Google Contacts ($cleanEmail) · elena.rostova@gmail.com.",
                    date = anchorDate.plusDays(1),
                    startTime = LocalTime.of(0, 0),
                    endTime = LocalTime.of(23, 59),
                    isAllDay = true,
                    location = "Google Contacts Birthday Sync",
                    platform = IntegrationPlatform.BIRTHDAYS,
                    color = EventColor.SUNRISE_CORAL,
                    recurrence = RecurrenceRule.YEARLY,
                    rsvpStatus = RsvpStatus.GOING,
                    socialHandle = "elena.rostova@gmail.com",
                    attendees = listOf("Elena Rostova"),
                    reminderMinutes = 60
                )
            )
        }

        if (GoogleSyncScope.GMAIL_RESERVATIONS in scopes) {
            results.add(
                CalendarEvent(
                    id = "google-sync-gmail-flight",
                    title = "Flight SFO → JFK (Synced from Gmail)",
                    description = "Auto-imported reservation from Gmail ($cleanEmail) · Confirmation #SUN2026 with boarding pass in Google Wallet.",
                    date = anchorDate.plusDays(2),
                    startTime = LocalTime.of(8, 15),
                    endTime = LocalTime.of(16, 40),
                    isAllDay = false,
                    location = "San Francisco Int'l Airport (SFO) · Terminal 2",
                    platform = IntegrationPlatform.GOOGLE_CALENDAR,
                    color = EventColor.AMBER_GOLD,
                    recurrence = RecurrenceRule.NONE,
                    rsvpStatus = RsvpStatus.GOING,
                    socialHandle = cleanEmail,
                    attendees = listOf(cleanEmail),
                    reminderMinutes = 120
                )
            )
        }

        if (GoogleSyncScope.GOOGLE_TASKS in scopes) {
            results.addAll(
                listOf(
                    CalendarEvent(
                        id = "google-task-sync-1",
                        title = "Verify Google Calendar Tasks two-way sync",
                        description = "Google Calendar Task ($cleanEmail) · Synced from 'Google Workspace Tasks' list.",
                        date = anchorDate,
                        startTime = LocalTime.of(10, 15),
                        endTime = LocalTime.of(10, 45),
                        isAllDay = false,
                        location = "Google Calendar Tasks",
                        platform = IntegrationPlatform.TASKS,
                        color = EventColor.EMERALD_TEAL,
                        recurrence = RecurrenceRule.NONE,
                        rsvpStatus = RsvpStatus.GOING,
                        socialHandle = cleanEmail,
                        attendees = listOf(cleanEmail),
                        reminderMinutes = 15,
                        isCompleted = false,
                        googleTaskListName = "Google Workspace Tasks"
                    ),
                    CalendarEvent(
                        id = "google-task-sync-2",
                        title = "Review Google Drive attachments for Q4 launch",
                        description = "Google Calendar Task ($cleanEmail) · Check slide deck and PDF spec linked from Google Drive.",
                        date = anchorDate,
                        startTime = LocalTime.of(17, 0),
                        endTime = LocalTime.of(17, 30),
                        isAllDay = false,
                        location = "Google Tasks · My Tasks",
                        platform = IntegrationPlatform.TASKS,
                        color = EventColor.EMERALD_TEAL,
                        recurrence = RecurrenceRule.NONE,
                        rsvpStatus = RsvpStatus.GOING,
                        socialHandle = cleanEmail,
                        attendees = listOf(cleanEmail),
                        reminderMinutes = 30,
                        isCompleted = false,
                        driveAttachments = listOf("Q4_Sunrise_Product_Roadmap.slides"),
                        googleTaskListName = "My Tasks"
                    ),
                    CalendarEvent(
                        id = "google-task-sync-3",
                        title = "Confirm Google Contacts birthday & RSVP list",
                        description = "Google Calendar Task ($cleanEmail) · Verify imported Google Contacts emails and birthdays.",
                        date = anchorDate.plusDays(1),
                        startTime = LocalTime.of(11, 0),
                        endTime = LocalTime.of(11, 30),
                        isAllDay = false,
                        location = "Google Tasks · My Tasks",
                        platform = IntegrationPlatform.TASKS,
                        color = EventColor.EMERALD_TEAL,
                        recurrence = RecurrenceRule.NONE,
                        rsvpStatus = RsvpStatus.GOING,
                        socialHandle = cleanEmail,
                        attendees = listOf(cleanEmail),
                        reminderMinutes = 15,
                        isCompleted = false,
                        googleTaskListName = "My Tasks"
                    )
                )
            )
        }

        return results
    }

    fun syncedMicrosoftEcosystemEvents(
        microsoftEmail: String,
        anchorDate: LocalDate
    ): List<CalendarEvent> {
        val cleanEmail = microsoftEmail.trim().ifBlank { "calendar@microsoft365.local" }
        return listOf(
            CalendarEvent(
                id = "msft-sync-teams-exec",
                title = "Microsoft Outlook Sync: Executive Roadmap & Teams Live",
                description = "Synced via Microsoft Identity Platform ($cleanEmail) · Includes Teams video conference & OneDrive specification.",
                date = anchorDate,
                startTime = LocalTime.of(12, 30),
                endTime = LocalTime.of(13, 30),
                isAllDay = false,
                location = "Microsoft Teams · Executive Channel",
                platform = IntegrationPlatform.MICROSOFT,
                color = EventColor.MICROSOFT_BLUE,
                recurrence = RecurrenceRule.NONE,
                rsvpStatus = RsvpStatus.GOING,
                socialHandle = cleanEmail,
                meetingUrl = "teams.microsoft.com/l/meetup-join/exec-sync",
                attendees = listOf(cleanEmail, "marcus.vance@outlook.com"),
                reminderMinutes = 15,
                driveAttachments = listOf(
                    "OneDrive_Q4_Enterprise_Deck.pptx",
                    "SharePoint_Architecture_Notes.docx"
                )
            ),
            CalendarEvent(
                id = "msft-sync-todo-review",
                title = "Microsoft 365 Sprint Planning & Exchange Calendar Review",
                description = "Synced from Microsoft Outlook Calendar ($cleanEmail) · Cross-team schedule alignment.",
                date = anchorDate.plusDays(1),
                startTime = LocalTime.of(14, 0),
                endTime = LocalTime.of(15, 0),
                isAllDay = false,
                location = "Outlook Calendar · Hybrid Room 3C",
                platform = IntegrationPlatform.MICROSOFT,
                color = EventColor.MICROSOFT_BLUE,
                recurrence = RecurrenceRule.WEEKLY,
                rsvpStatus = RsvpStatus.GOING,
                socialHandle = cleanEmail,
                meetingUrl = "teams.microsoft.com/l/meetup-join/sprint-plan",
                attendees = listOf(cleanEmail, "samir.shah@outlook.com"),
                reminderMinutes = 15
            )
        )
    }

    fun syncedFacebookSocialEvents(
        facebookHandle: String,
        anchorDate: LocalDate
    ): List<CalendarEvent> {
        val cleanHandle = facebookHandle.trim().ifBlank { "facebook.com/me" }
        return listOf(
            CalendarEvent(
                id = "fb-social-sync-meetup",
                title = "Facebook Events Sync: Design & Espresso Mixer ($cleanHandle)",
                description = "Synced from Facebook Events Graph feed for $cleanHandle · 42 mutual friends attending.",
                date = anchorDate,
                startTime = LocalTime.of(18, 0),
                endTime = LocalTime.of(19, 30),
                isAllDay = false,
                location = "Mission District Courtyard · San Francisco",
                platform = IntegrationPlatform.FACEBOOK,
                color = EventColor.FACEBOOK_BLUE,
                recurrence = RecurrenceRule.NONE,
                rsvpStatus = RsvpStatus.GOING,
                socialHandle = cleanHandle,
                meetingUrl = "https://www.facebook.com/events",
                attendees = listOf(cleanHandle, "Liam O'Connor", "Sofia Patel"),
                reminderMinutes = 30,
                tags = listOf("Facebook", "Social")
            ),
            CalendarEvent(
                id = "fb-social-sync-concert",
                title = "Facebook Live RSVP: Acoustic Sunset Sessions",
                description = "Synced from Facebook Events ($cleanHandle) · Friend group RSVP notification enabled.",
                date = anchorDate.plusDays(1),
                startTime = LocalTime.of(19, 30),
                endTime = LocalTime.of(21, 30),
                isAllDay = false,
                location = "Dolores Park Amphitheater",
                platform = IntegrationPlatform.FACEBOOK,
                color = EventColor.FACEBOOK_BLUE,
                recurrence = RecurrenceRule.NONE,
                rsvpStatus = RsvpStatus.INTERESTED,
                socialHandle = cleanHandle,
                meetingUrl = "https://www.facebook.com/events",
                attendees = listOf(cleanHandle, "Maya Lin", "Noah Kim"),
                reminderMinutes = 45,
                tags = listOf("Facebook", "Music")
            )
        )
    }

    fun syncedThreadsInstagramSocialEvents(
        threadsHandle: String,
        anchorDate: LocalDate
    ): List<CalendarEvent> {
        val cleanHandle = threadsHandle.trim().ifBlank { "@creator" }
            .let { if (it.startsWith("@") || it.contains("@")) it else "@$it" }
        return listOf(
            CalendarEvent(
                id = "threads-social-sync-live",
                title = "Threads & Instagram Live: Creator AMA ($cleanHandle)",
                description = "Synced from Threads / Instagram account $cleanHandle · Live interactive Q&A and design showcase.",
                date = anchorDate,
                startTime = LocalTime.of(16, 0),
                endTime = LocalTime.of(17, 0),
                isAllDay = false,
                location = "Threads & Instagram Live · $cleanHandle",
                platform = IntegrationPlatform.THREADS,
                color = EventColor.THREADS_VIOLET,
                recurrence = RecurrenceRule.NONE,
                rsvpStatus = RsvpStatus.GOING,
                socialHandle = cleanHandle,
                meetingUrl = "https://www.threads.net/$cleanHandle",
                attendees = listOf(cleanHandle, "@sunrise.design", "@compose.daily"),
                reminderMinutes = 15,
                tags = listOf("Threads", "Instagram", "Live")
            ),
            CalendarEvent(
                id = "threads-social-sync-drop",
                title = "Instagram & Threads Scheduled Creator Drop",
                description = "Scheduled multi-slide carousel and Threads discussion for $cleanHandle.",
                date = anchorDate.plusDays(2),
                startTime = LocalTime.of(12, 0),
                endTime = LocalTime.of(13, 0),
                isAllDay = false,
                location = "Instagram Creator Studio · $cleanHandle",
                platform = IntegrationPlatform.THREADS,
                color = EventColor.THREADS_VIOLET,
                recurrence = RecurrenceRule.WEEKLY,
                rsvpStatus = RsvpStatus.GOING,
                socialHandle = cleanHandle,
                meetingUrl = "https://www.instagram.com/",
                attendees = listOf(cleanHandle, "@motion.craft"),
                reminderMinutes = 15,
                tags = listOf("Threads", "Creator")
            )
        )
    }
}

class InMemoryCalendarDataSource(
    private val anchorDate: LocalDate = LocalDate.now()
) : CalendarDataSource {
    private val events = SunriseSeedData.initialEvents(anchorDate).toMutableList()
    private val accounts = SunriseSeedData.defaultPlatformAccounts().toMutableList()
    private var onboardingDone = false
    private var scalePreset = UiScalePreset.STANDARD_100
    private var layoutOverride = LayoutOverrideMode.AUTO_DETECT
    private var userProfile = SunriseUserProfile()
    private var widgetConfig = WidgetCustomizationConfig()
    private var appConfig = AppCustomizationConfig()
    private var googleSyncSummary = GoogleSyncSummary()
    private var microsoftSyncSummary = MicrosoftSyncSummary()
    private var twoFactorAuthState = TwoFactorAuthState()
    private var passkeyCredentials = emptyList<PasskeyCredential>()
    private var icalImportSummary = ICalImportSummary()

    override fun loadEvents(): List<CalendarEvent> = events.toList()

    override fun upsertEvent(event: CalendarEvent) {
        val index = events.indexOfFirst { it.id == event.id }
        if (index >= 0) {
            events[index] = event
        } else {
            events.add(event)
        }
    }

    override fun deleteEvent(eventId: String) {
        val baseId = eventId.substringBefore("_")
        events.removeAll { it.id == eventId || it.id == baseId }
    }

    override fun loadPlatformAccounts(): List<PlatformAccount> = accounts.toList()

    override fun updatePlatformEnabled(platform: IntegrationPlatform, isEnabled: Boolean) {
        val index = accounts.indexOfFirst { it.platform == platform }
        if (index >= 0) {
            accounts[index] = accounts[index].copy(isEnabled = isEnabled)
        }
    }

    override fun updatePlatformLogin(
        platform: IntegrationPlatform,
        accountHandle: String,
        isEnabled: Boolean
    ) {
        val index = accounts.indexOfFirst { it.platform == platform }
        if (index >= 0) {
            val cleanHandle = accountHandle.trim().ifBlank { platform.defaultAccount }
            accounts[index] = accounts[index].copy(
                accountHandle = cleanHandle,
                isEnabled = isEnabled,
                lastSyncedLabel = "Signed in as $cleanHandle"
            )
        }
    }

    override fun isOnboardingCompleted(): Boolean = onboardingDone

    override fun setOnboardingCompleted(completed: Boolean) {
        onboardingDone = completed
    }

    override fun loadUiScalePreset(): UiScalePreset = scalePreset

    override fun saveUiScalePreset(preset: UiScalePreset) {
        scalePreset = preset
    }

    override fun loadLayoutOverrideMode(): LayoutOverrideMode = layoutOverride

    override fun saveLayoutOverrideMode(mode: LayoutOverrideMode) {
        layoutOverride = mode
    }

    override fun loadUserProfile(): SunriseUserProfile = userProfile

    override fun saveUserProfile(profile: SunriseUserProfile) {
        userProfile = profile
    }

    override fun loadWidgetCustomization(): WidgetCustomizationConfig = widgetConfig

    override fun saveWidgetCustomization(config: WidgetCustomizationConfig) {
        widgetConfig = config
    }

    override fun loadAppCustomization(): AppCustomizationConfig = appConfig

    override fun saveAppCustomization(config: AppCustomizationConfig) {
        appConfig = config
    }

    override fun loadGoogleSyncSummary(): GoogleSyncSummary = googleSyncSummary

    override fun saveGoogleSyncSummary(summary: GoogleSyncSummary) {
        googleSyncSummary = summary
    }

    override fun loadMicrosoftSyncSummary(): MicrosoftSyncSummary = microsoftSyncSummary

    override fun saveMicrosoftSyncSummary(summary: MicrosoftSyncSummary) {
        microsoftSyncSummary = summary
    }

    override fun loadTwoFactorAuthState(): TwoFactorAuthState = twoFactorAuthState

    override fun saveTwoFactorAuthState(state: TwoFactorAuthState) {
        twoFactorAuthState = state
    }

    override fun loadPasskeyCredentials(): List<PasskeyCredential> = passkeyCredentials

    override fun savePasskeyCredentials(credentials: List<PasskeyCredential>) {
        passkeyCredentials = credentials
    }

    override fun loadICalImportSummary(): ICalImportSummary = icalImportSummary

    override fun saveICalImportSummary(summary: ICalImportSummary) {
        icalImportSummary = summary
    }

    private var postgresStatus = PostgresqlDatabaseSyncStatus()
    private val oauthTokens = mutableMapOf<SsoProvider, String>()
    private val oauthRefreshTokens = mutableMapOf<SsoProvider, String>()
    private val customOAuthClientIds = mutableMapOf<SsoProvider, String>()
    private var subscribedIcsUrls = emptyList<String>()
    private val socialSessions = mutableMapOf<SsoProvider, SocialAuthSessionRecord>()
    private val googleSyncJournal = mutableListOf<GoogleCalendarSyncJournalEntry>()
    private val aclEntries = mutableListOf<CalendarAclEntry>()
    private var notifiedKeys = emptySet<String>()
    private var disabledDeviceCalendarIds = emptySet<Long>()
    private var discoveredDeviceCalendars = emptyList<DeviceCalendarInfo>()

    override fun loadDisabledDeviceCalendarIds(): Set<Long> = disabledDeviceCalendarIds
    override fun saveDisabledDeviceCalendarIds(ids: Set<Long>) {
        disabledDeviceCalendarIds = ids
    }
    override fun loadDiscoveredDeviceCalendars(): List<DeviceCalendarInfo> =
        discoveredDeviceCalendars.map { it.copy(isEnabled = it.calendarId !in disabledDeviceCalendarIds) }
    override fun saveDiscoveredDeviceCalendars(calendars: List<DeviceCalendarInfo>) {
        discoveredDeviceCalendars = calendars
    }

    override fun loadCalendarAclEntries(calendarId: String): List<CalendarAclEntry> =
        aclEntries.filter { it.calendarId == calendarId }

    override fun saveCalendarAclEntry(entry: CalendarAclEntry) {
        aclEntries.removeAll {
            it.calendarId == entry.calendarId && it.granteeEmail.equals(entry.granteeEmail, ignoreCase = true)
        }
        aclEntries.add(entry)
    }

    override fun loadPostgresSyncStatus(): PostgresqlDatabaseSyncStatus = postgresStatus
    override fun savePostgresSyncStatus(status: PostgresqlDatabaseSyncStatus) {
        postgresStatus = status
    }
    override fun loadOAuthAccessToken(provider: SsoProvider): String = oauthTokens[provider].orEmpty()
    override fun saveOAuthAccessToken(provider: SsoProvider, token: String) {
        oauthTokens[provider] = token
    }
    override fun loadOAuthRefreshToken(provider: SsoProvider): String = oauthRefreshTokens[provider].orEmpty()
    override fun saveOAuthRefreshToken(provider: SsoProvider, refreshToken: String) {
        oauthRefreshTokens[provider] = refreshToken
    }
    override fun loadCustomOAuthClientId(provider: SsoProvider): String = customOAuthClientIds[provider].orEmpty()
    override fun saveCustomOAuthClientId(provider: SsoProvider, clientId: String) {
        if (clientId.isBlank()) customOAuthClientIds.remove(provider)
        else customOAuthClientIds[provider] = clientId.trim()
    }
    override fun loadSubscribedIcsUrls(): List<String> = subscribedIcsUrls
    override fun saveSubscribedIcsUrls(urls: List<String>) {
        subscribedIcsUrls = urls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }
    override fun loadSocialAuthSessions(): List<SocialAuthSessionRecord> =
        socialSessions.values.sortedBy { it.provider.ordinal }
    override fun saveSocialAuthSession(session: SocialAuthSessionRecord) {
        socialSessions[session.provider] = session
    }
    override fun removeSocialAuthSession(provider: SsoProvider) {
        socialSessions.remove(provider)
        oauthTokens.remove(provider)
        oauthRefreshTokens.remove(provider)
    }
    override fun loadGoogleSyncJournal(): List<GoogleCalendarSyncJournalEntry> =
        googleSyncJournal.toList()
    override fun appendGoogleSyncJournalEntry(entry: GoogleCalendarSyncJournalEntry) {
        googleSyncJournal.removeAll { it.syncId == entry.syncId }
        googleSyncJournal.add(0, entry)
        while (googleSyncJournal.size > 50) {
            googleSyncJournal.removeAt(googleSyncJournal.lastIndex)
        }
    }
    override fun loadNotifiedEventKeys(): Set<String> = notifiedKeys
    override fun saveNotifiedEventKeys(keys: Set<String>) {
        notifiedKeys = keys
    }

    override fun resetToFreshInstallation() {
        postgresStatus = PostgresqlDatabaseSyncStatus()
        oauthTokens.clear()
        oauthRefreshTokens.clear()
        customOAuthClientIds.clear()
        subscribedIcsUrls = emptyList()
        socialSessions.clear()
        googleSyncJournal.clear()
        aclEntries.clear()
        notifiedKeys = emptySet()
        events.clear()
        events.addAll(SunriseSeedData.initialEvents(anchorDate))
        accounts.clear()
        accounts.addAll(SunriseSeedData.defaultPlatformAccounts())
        onboardingDone = false
        scalePreset = UiScalePreset.STANDARD_100
        layoutOverride = LayoutOverrideMode.AUTO_DETECT
        userProfile = SunriseUserProfile()
        widgetConfig = WidgetCustomizationConfig()
        appConfig = AppCustomizationConfig()
        googleSyncSummary = GoogleSyncSummary()
        microsoftSyncSummary = MicrosoftSyncSummary()
        twoFactorAuthState = TwoFactorAuthState()
        passkeyCredentials = emptyList()
        icalImportSummary = ICalImportSummary()
    }
}
