package com.droid.sunrisecalendar

import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.ICalParserAndExporter
import com.droid.sunrisecalendar.data.InMemoryCalendarDataSource
import com.droid.sunrisecalendar.data.LiveWeatherService
import com.droid.sunrisecalendar.data.OAuthClientRegistration
import com.droid.sunrisecalendar.data.PostgresqlCloudSync
import com.droid.sunrisecalendar.data.RealOAuthLoginService
import com.droid.sunrisecalendar.data.SunriseAuthSecurityService
import com.droid.sunrisecalendar.model.AdaptiveLayoutMode
import com.droid.sunrisecalendar.model.AppFontFamily
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.AuthMethod
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CalendarViewMode
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.EventAvailability
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.EventVisibility
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.OnboardingStep
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SeriesEndCondition
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.TimeZoneSyncOption
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WeatherLocationPreset
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import com.droid.sunrisecalendar.ui.CalendarViewModel
import java.io.File
import java.nio.file.Files
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SunriseCalendarTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val anchorDate = LocalDate.of(2026, 11, 10)
    private lateinit var dataSource: InMemoryCalendarDataSource
    private lateinit var repository: CalendarRepository
    private lateinit var viewModel: CalendarViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dataSource = InMemoryCalendarDataSource(anchorDate = anchorDate)
        repository = CalendarRepository(dataSource = dataSource, anchorDate = anchorDate)
        viewModel = CalendarViewModel(repository = repository, initialDate = anchorDate)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun monthGridDates_alwaysReturns42DaysStartingOnSundayOrMonday() {
        val gridSunday = CalendarDateUtils.getMonthGridDates(YearMonth.of(2026, 11), startWeekOnMonday = false)
        assertEquals(42, gridSunday.size)
        assertEquals(LocalDate.of(2026, 11, 1), gridSunday.first())
        assertEquals(java.time.DayOfWeek.SUNDAY, gridSunday.first().dayOfWeek)

        val gridMonday = CalendarDateUtils.getMonthGridDates(YearMonth.of(2026, 11), startWeekOnMonday = true)
        assertEquals(42, gridMonday.size)
        assertEquals(java.time.DayOfWeek.MONDAY, gridMonday.first().dayOfWeek)
    }

    @Test
    fun weekDates_returns7DaysStartingOnSundayOrMonday() {
        val week = CalendarDateUtils.getWeekDates(anchorDate, startWeekOnMonday = false)
        assertEquals(7, week.size)
        assertEquals(LocalDate.of(2026, 11, 8), week.first())
        assertEquals(LocalDate.of(2026, 11, 14), week.last())

        val mondayWeek = CalendarDateUtils.getWeekDates(anchorDate, startWeekOnMonday = true)
        assertEquals(7, mondayWeek.size)
        assertEquals(LocalDate.of(2026, 11, 9), mondayWeek.first())
    }

    @Test
    fun formatDuration_formatsMinutesAndHoursSunriseStyle() {
        assertEquals(
            "45m",
            CalendarDateUtils.formatDuration(LocalTime.of(9, 0), LocalTime.of(9, 45), isAllDay = false)
        )
        assertEquals(
            "1h 30m",
            CalendarDateUtils.formatDuration(LocalTime.of(14, 0), LocalTime.of(15, 30), isAllDay = false)
        )
        assertEquals(
            "ALL DAY",
            CalendarDateUtils.formatDuration(LocalTime.of(0, 0), LocalTime.of(23, 59), isAllDay = true)
        )
    }

    @Test
    fun initialSeed_containsGoogleFacebookThreadsBirthdaysAndTasks() {
        val state = viewModel.uiState.value
        val platformsPresent = state.visibleEvents.map { it.platform }.toSet()
        assertTrue(platformsPresent.contains(IntegrationPlatform.GOOGLE_CALENDAR))
        assertTrue(platformsPresent.contains(IntegrationPlatform.FACEBOOK))
        assertTrue(platformsPresent.contains(IntegrationPlatform.THREADS))
        assertTrue(platformsPresent.contains(IntegrationPlatform.BIRTHDAYS))
        assertTrue(platformsPresent.contains(IntegrationPlatform.TASKS))
    }

    @Test
    fun togglePlatformIntegration_filtersVisibleEventsInRealTime() = runTest {
        assertTrue(viewModel.uiState.value.visibleEvents.any { it.platform == IntegrationPlatform.THREADS })

        viewModel.togglePlatform(IntegrationPlatform.THREADS)
        assertFalse(viewModel.uiState.value.visibleEvents.any { it.platform == IntegrationPlatform.THREADS })

        viewModel.togglePlatform(IntegrationPlatform.THREADS)
        assertTrue(viewModel.uiState.value.visibleEvents.any { it.platform == IntegrationPlatform.THREADS })
    }

    @Test
    fun createEditAndDeleteEvent_updatesStateAndWidgetEvents() = runTest {
        val initialCount = viewModel.uiState.value.visibleEvents.size

        val newEvent = CalendarEvent(
            id = "",
            title = "Sunrise Design Critique",
            description = "Reviewing widget iconography and Threads badges",
            date = anchorDate,
            startTime = LocalTime.of(16, 0),
            endTime = LocalTime.of(17, 0),
            isAllDay = false,
            location = "Studio B · San Francisco",
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.SUNRISE_CORAL,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "@sunrise.team",
            meetingUrl = "meet.google.com/sun-rise-cal",
            attendees = listOf("Alex", "Maya", "Jordan"),
            reminderMinutes = 15,
            isCompleted = false
        )

        viewModel.saveEvent(newEvent)
        val afterAdd = viewModel.uiState.value.visibleEvents
        assertEquals(initialCount + 1, afterAdd.size)

        val saved = afterAdd.first { it.title == "Sunrise Design Critique" }
        assertNotNull(saved.id)
        assertTrue(saved.id.isNotBlank())

        val updated = saved.copy(title = "Sunrise Final Launch Review", rsvpStatus = RsvpStatus.INTERESTED)
        viewModel.saveEvent(updated)
        val afterUpdate = viewModel.uiState.value.visibleEvents.first { it.id == saved.id }
        assertEquals("Sunrise Final Launch Review", afterUpdate.title)
        assertEquals(RsvpStatus.INTERESTED, afterUpdate.rsvpStatus)

        viewModel.deleteEvent(saved.id)
        assertFalse(viewModel.uiState.value.visibleEvents.any { it.id == saved.id })
    }

    @Test
    fun viewModeNavigation_advancesDayWeekAndMonthCorrectly() {
        viewModel.setViewMode(CalendarViewMode.DAY)
        viewModel.navigateNext()
        assertEquals(anchorDate.plusDays(1), viewModel.uiState.value.selectedDate)

        viewModel.navigatePrevious()
        assertEquals(anchorDate, viewModel.uiState.value.selectedDate)

        viewModel.setViewMode(CalendarViewMode.WEEK)
        viewModel.navigateNext()
        assertEquals(anchorDate.plusWeeks(1), viewModel.uiState.value.selectedDate)

        viewModel.jumpToToday()
        viewModel.setViewMode(CalendarViewMode.MONTH)
        viewModel.navigateNext()
        assertEquals(anchorDate.plusMonths(1), viewModel.uiState.value.selectedDate)

        viewModel.jumpToToday()
        assertEquals(anchorDate, viewModel.uiState.value.selectedDate)
    }

    @Test
    fun searchFilter_matchesTitleLocationAndSocialHandle() {
        viewModel.updateSearchQuery("Threads")
        val filtered = viewModel.uiState.value.visibleEvents
        assertTrue(filtered.isNotEmpty())
        assertTrue(
            filtered.all {
                it.title.contains("Threads", ignoreCase = true) ||
                    it.description.contains("Threads", ignoreCase = true) ||
                    it.platform == IntegrationPlatform.THREADS
            }
        )

        viewModel.updateSearchQuery("")
        assertTrue(viewModel.uiState.value.visibleEvents.size > filtered.size)
    }

    @Test
    fun recurringEvents_expandAcrossRequestedDateRange() {
        val dailyStandup = CalendarEvent(
            id = "rec-1",
            title = "Daily Sunrise Standup",
            description = "Quick 15m sync",
            date = anchorDate,
            startTime = LocalTime.of(9, 30),
            endTime = LocalTime.of(9, 45),
            isAllDay = false,
            location = "Google Meet",
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.GOOGLE_BLUE,
            recurrence = RecurrenceRule.DAILY,
            rsvpStatus = RsvpStatus.GOING
        )
        val occurrences = CalendarDateUtils.expandEventOccurrences(
            event = dailyStandup,
            rangeStart = anchorDate,
            rangeEnd = anchorDate.plusDays(4)
        )
        assertEquals(5, occurrences.size)
    }

    @Test
    fun syncConnectedPlatforms_addsSyncedFeedEventsAndUpdatesLastSyncLabel() = runTest {
        val beforeSync = viewModel.uiState.value.visibleEvents.size
        viewModel.syncConnectedPlatforms()
        val afterSync = viewModel.uiState.value.visibleEvents.size
        assertTrue(afterSync >= beforeSync)
        assertTrue(viewModel.uiState.value.lastSyncStatus.contains("Synced", ignoreCase = true))
    }

    @Test
    fun adaptiveLayoutMode_resolvesPhoneFoldableAndGooglebookBreakpoints() {
        assertEquals(AdaptiveLayoutMode.COMPACT, CalendarDateUtils.resolveAdaptiveLayoutMode(412))
        assertEquals(AdaptiveLayoutMode.FOLDABLE_DUAL_PANE, CalendarDateUtils.resolveAdaptiveLayoutMode(680))
        assertEquals(AdaptiveLayoutMode.TABLET_GOOGLEBOOK, CalendarDateUtils.resolveAdaptiveLayoutMode(1024))
    }

    @Test
    fun firstLaunchOnboardingAndSocialLogin_persistsAccountHandlesAndCompletion() = runTest {
        assertFalse(viewModel.uiState.value.hasCompletedOnboarding)
        assertTrue(viewModel.uiState.value.isOnboardingVisible)

        viewModel.loginToPlatform(
            platform = IntegrationPlatform.THREADS,
            accountHandle = "@sunrise.foldable"
        )
        val threadsAccount = viewModel.uiState.value.platformAccounts
            .first { it.platform == IntegrationPlatform.THREADS }
        assertEquals("@sunrise.foldable", threadsAccount.accountHandle)
        assertTrue(threadsAccount.isEnabled)

        viewModel.loginToPlatform(
            platform = IntegrationPlatform.FACEBOOK,
            accountHandle = "fb.com/sunrise.creator"
        )
        val fbAccount = viewModel.uiState.value.platformAccounts
            .first { it.platform == IntegrationPlatform.FACEBOOK }
        assertEquals("fb.com/sunrise.creator", fbAccount.accountHandle)
        assertTrue(fbAccount.isEnabled)

        viewModel.setUiScalePreset(UiScalePreset.COMFORTABLE_110)
        assertEquals(UiScalePreset.COMFORTABLE_110, viewModel.uiState.value.uiScalePreset)

        viewModel.completeOnboarding()
        assertTrue(viewModel.uiState.value.hasCompletedOnboarding)
        assertFalse(viewModel.uiState.value.isOnboardingVisible)

        viewModel.reopenOnboarding()
        assertTrue(viewModel.uiState.value.isOnboardingVisible)
    }

    @Test
    fun splashIntroUsernamePasswordSsoAndWidgetAppCustomizations_workEndToEnd() = runTest {
        // 1. Splash screen control
        viewModel.replaySplashIntro()
        assertTrue(viewModel.uiState.value.isSplashVisible)
        viewModel.dismissSplashScreen()
        assertFalse(viewModel.uiState.value.isSplashVisible)

        // 2. Username & Password Login
        viewModel.loginWithUsernamePassword(
            username = "alex.sunrise",
            displayName = "Alex Rivera",
            email = "alex@sunrise.app",
            password = "secretPassword123"
        )
        val profileAfterCredentials = viewModel.uiState.value.userProfile
        assertTrue(profileAfterCredentials.isLoggedIn)
        assertEquals("alex.sunrise", profileAfterCredentials.username)
        assertEquals("Alex Rivera", profileAfterCredentials.displayName)
        assertEquals(AuthMethod.USERNAME_PASSWORD, profileAfterCredentials.authMethod)

        // 3. SSO Sign-Ons for Google, Microsoft, Facebook, and Threads
        viewModel.openSsoPrompt(SsoProvider.GOOGLE)
        assertEquals(SsoProvider.GOOGLE, viewModel.uiState.value.ssoPromptProvider)
        viewModel.signInWithSso(SsoProvider.GOOGLE, "alex.rivera@gmail.com")
        viewModel.signInWithSso(SsoProvider.MICROSOFT, "alex.rivera@outlook.com")
        viewModel.signInWithSso(SsoProvider.FACEBOOK, "fb.com/alex.rivera")
        viewModel.signInWithSso(SsoProvider.THREADS, "@alex.threads")

        val profileAfterSso = viewModel.uiState.value.userProfile
        assertTrue(profileAfterSso.connectedSsoProviders.containsAll(SsoProvider.entries))
        assertEquals(AuthMethod.THREADS_SSO, profileAfterSso.authMethod)

        // 4. Onboarding step progression
        assertEquals(OnboardingStep.ACCOUNT_LOGIN, viewModel.uiState.value.onboardingStep)
        viewModel.nextOnboardingStep()
        assertEquals(OnboardingStep.SOCIAL_INTEGRATIONS, viewModel.uiState.value.onboardingStep)
        viewModel.nextOnboardingStep()
        assertEquals(OnboardingStep.SETUP_CUSTOMIZATION, viewModel.uiState.value.onboardingStep)
        viewModel.previousOnboardingStep()
        assertEquals(OnboardingStep.SOCIAL_INTEGRATIONS, viewModel.uiState.value.onboardingStep)

        // 5. Widget View Modes (Agenda, Day, Week, Month) & Customizations
        WidgetViewMode.entries.forEach { mode ->
            viewModel.setWidgetViewMode(mode)
            assertEquals(mode, viewModel.uiState.value.widgetCustomization.widgetViewMode)
        }
        viewModel.setWidgetThemeStyle(WidgetThemeStyle.WARM_CREAM)
        assertEquals(WidgetThemeStyle.WARM_CREAM, viewModel.uiState.value.widgetCustomization.themeStyle)
        viewModel.setWidgetMaxVisibleEvents(8)
        assertEquals(8, viewModel.uiState.value.widgetCustomization.maxVisibleEvents)
        viewModel.toggleWidgetCompactRows()
        assertTrue(viewModel.uiState.value.widgetCustomization.compactRows)

        // 6. App Customizations
        viewModel.setAppThemeAccent(AppThemeAccent.THREADS_VIOLET)
        assertEquals(AppThemeAccent.THREADS_VIOLET, viewModel.uiState.value.appCustomization.themeAccent)
        viewModel.toggleUseCelsius()
        assertTrue(viewModel.uiState.value.appCustomization.useCelsius)
        assertTrue(viewModel.uiState.value.selectedDateWeather.summary.contains("°C"))
        viewModel.toggleStartWeekOnMonday()
        assertTrue(viewModel.uiState.value.appCustomization.startWeekOnMonday)
    }

    @Test
    fun settingsMenuAndMockGoogleAccountSync_syncsContactsDriveCalendarAndGoogleTasks() = runTest {
        // 1. Open Settings Menu & change Fonts, Colors, User Name, and Facebook / Google / Threads-Instagram Logins
        viewModel.setSettingsMenuOpen(true)
        assertTrue(viewModel.uiState.value.isSettingsMenuOpen)

        AppFontFamily.entries.forEach { font ->
            viewModel.setAppFontFamily(font)
            assertEquals(font, viewModel.uiState.value.appCustomization.fontFamily)
        }
        AppThemeAccent.entries.forEach { accent ->
            viewModel.setAppThemeAccent(accent)
            assertEquals(accent, viewModel.uiState.value.appCustomization.themeAccent)
        }

        viewModel.loginWithUsernamePassword(
            username = "jordan.sunrise",
            displayName = "Jordan Taylor",
            email = "jordan@sunrise.app",
            password = "sunrisePassword99"
        )
        assertEquals("jordan.sunrise", viewModel.uiState.value.userProfile.username)

        viewModel.loginToPlatform(IntegrationPlatform.FACEBOOK, "fb.com/jordan.sunrise")
        viewModel.loginToPlatform(IntegrationPlatform.THREADS, "@jordan.instagram.threads")
        assertEquals(
            "fb.com/jordan.sunrise",
            viewModel.uiState.value.platformAccounts.first { it.platform == IntegrationPlatform.FACEBOOK }.accountHandle
        )
        assertEquals(
            "@jordan.instagram.threads",
            viewModel.uiState.value.platformAccounts.first { it.platform == IntegrationPlatform.THREADS }.accountHandle
        )

        // 2. Active Google Login with a Mock Google Account & verify Contacts, Drive Data, Calendar, Gmail & Tasks sync
        val mockGoogleEmail = "mock.google.user@gmail.com"
        val syncSummary = viewModel.loginAndSyncGoogleAccount(
            googleEmail = mockGoogleEmail,
            passwordOrToken = "mock-oauth2-token-2026",
            scopes = GoogleSyncScope.entries.toSet()
        )

        assertTrue(syncSummary.isGoogleLoggedIn)
        assertEquals(mockGoogleEmail, syncSummary.googleAccountEmail)
        assertEquals(4, syncSummary.syncedContacts.size)
        assertTrue(syncSummary.syncedContacts.any { it.email == "elena.rostova@gmail.com" })
        assertEquals(4, syncSummary.syncedDriveFiles.size)
        assertTrue(syncSummary.syncedDriveFiles.any { it.fileName.contains("Q4_Sunrise_Product_Roadmap.slides") })
        assertTrue(syncSummary.syncedTasksCount >= 3)
        assertTrue(syncSummary.syncedEventsCount >= 3)

        // Verify synced Drive attachments and Google Calendar events appear in visibleEvents
        val visible = viewModel.uiState.value.visibleEvents
        val strategyEvent = visible.first { it.id == "google-sync-cal-strategy" }
        assertTrue(strategyEvent.driveAttachments.contains("Q4_Sunrise_Product_Roadmap.slides"))
        assertTrue(visible.any { it.id == "google-sync-drive-backup" })
        assertTrue(visible.any { it.id == "google-sync-contact-bday" })
        assertTrue(visible.any { it.id == "google-sync-gmail-flight" })

        // 3. Verify Google Calendar Tasks sync, creation, and two-way completion toggle
        val tasksBeforeCreate = viewModel.uiState.value.googleTasks.size
        assertTrue(tasksBeforeCreate >= 3)
        val createdTask = viewModel.createGoogleCalendarTask(
            title = "Validate Mock Google Account Sync Pipeline",
            notes = "Verify Contacts, Drive, Calendar & Google Tasks end-to-end",
            dueDate = anchorDate,
            taskListName = "Google Workspace Tasks"
        )
        assertEquals("Google Workspace Tasks", createdTask.googleTaskListName)
        assertEquals(tasksBeforeCreate + 1, viewModel.uiState.value.googleTasks.size)

        assertFalse(viewModel.uiState.value.googleTasks.first { it.id == createdTask.id }.isCompleted)
        viewModel.toggleTaskCompleted(createdTask.id)
        assertTrue(viewModel.uiState.value.googleTasks.first { it.id == createdTask.id }.isCompleted)

        // 4. Toggle Google Sync Scope
        viewModel.toggleGoogleSyncScope(GoogleSyncScope.GMAIL_RESERVATIONS)
        assertFalse(GoogleSyncScope.GMAIL_RESERVATIONS in viewModel.uiState.value.googleSyncSummary.enabledScopes)

        // 5. Verify Reset to Fresh Installation wipes custom state back to clean defaults
        viewModel.resetToFreshInstallation()
        assertFalse(viewModel.uiState.value.googleSyncSummary.isGoogleLoggedIn)
        assertEquals("ivy.sunrise", viewModel.uiState.value.userProfile.username)
        assertEquals(AppFontFamily.DEFAULT_SANS, viewModel.uiState.value.appCustomization.fontFamily)
    }

    @Test
    fun sunriseRemixFeatures_weatherMicrosoftSyncGoogleFacebookLoginApi2FaQrPasskeysTimezoneAndPhysicalIcs_workEndToEnd() = runTest {
        // 1. Live Weather Location & OpenWeather / Free Weather API Parsing
        val sampleOpenWeatherJson = """
            {
              "name": "New York, NY",
              "weather": [{"main": "Clear", "description": "clear sky"}],
              "main": {"temp": 74.0, "temp_min": 63.0, "temp_max": 76.0, "humidity": 48},
              "wind": {"speed": 11.2}
            }
        """.trimIndent()
        val parsedOpenWeather = LiveWeatherService.parseOpenWeatherJson(
            json = sampleOpenWeatherJson,
            date = anchorDate,
            fallbackLocation = "New York, NY",
            useCelsius = false
        )
        assertNotNull(parsedOpenWeather)
        assertEquals("New York, NY", parsedOpenWeather.locationName)
        assertEquals(76, parsedOpenWeather.afternoonTempF)
        assertEquals(48, parsedOpenWeather.humidityPercent)
        assertTrue(parsedOpenWeather.isLiveSynced)

        val sampleFreeWeatherJson = """
            {
              "current": {"temperature_2m": 68.4, "relative_humidity_2m": 55, "wind_speed_10m": 8.6, "weather_code": 1},
              "daily": {"temperature_2m_max": [72.0], "temperature_2m_min": [58.0]}
            }
        """.trimIndent()
        val parsedFreeWeather = LiveWeatherService.parseFreeWeatherJson(
            json = sampleFreeWeatherJson,
            date = anchorDate,
            locationName = "Tokyo, JP",
            latitude = 35.6762,
            longitude = 139.6503,
            useCelsius = false
        )
        assertNotNull(parsedFreeWeather)
        assertEquals("Tokyo, JP", parsedFreeWeather.locationName)
        assertEquals(72, parsedFreeWeather.afternoonTempF)
        assertTrue(parsedFreeWeather.apiSourceLabel.contains("OpenWeather"))

        viewModel.setWeatherLocationDialogOpen(true)
        assertTrue(viewModel.uiState.value.isWeatherLocationDialogOpen)
        viewModel.selectWeatherLocationPreset(WeatherLocationPreset.TOKYO_JP, allowNetwork = false)
        assertEquals("Tokyo, JP", viewModel.uiState.value.appCustomization.weatherLocationName)
        assertEquals("Tokyo, JP", viewModel.uiState.value.selectedDateWeather.locationName)
        viewModel.updateCustomWeatherLocation("Seattle, WA", 47.6062, -122.3321, "demo-openweather-key", allowNetwork = false)
        assertEquals("Seattle, WA", viewModel.uiState.value.appCustomization.weatherLocationName)
        viewModel.setWeatherLocationDialogOpen(false)

        // 2. Microsoft Outlook & 365 Sync
        val msSummary = viewModel.loginAndSyncMicrosoftAccount(
            microsoftEmail = "ivy.chen@outlook.com",
            authToken = "msal-oauth-token-2026",
            usePasskey = true
        )
        assertTrue(msSummary.isMicrosoftLoggedIn)
        assertEquals("ivy.chen@outlook.com", msSummary.microsoftEmail)
        assertTrue(msSummary.syncedOutlookEventsCount >= 3)
        assertTrue(msSummary.syncedTeamsMeetingsCount >= 2)
        assertTrue(msSummary.syncedOneDriveFilesCount >= 3)
        assertTrue(viewModel.uiState.value.visibleEvents.any { it.platform == IntegrationPlatform.MICROSOFT })

        // 3. Google Login API, Facebook Login API & Google Tasks Sync with Google Account Sync
        val googleSession = viewModel.loginWithGoogleLoginApi("ivy.chen@gmail.com", "google-oidc-id-token", usePasskey = true)
        assertTrue(googleSession.apiEndpoint.contains("accounts.google.com"))
        val syncedGoogleTasksSummary = viewModel.syncGoogleTasksWithGoogleAccount()
        assertTrue(GoogleSyncScope.GOOGLE_TASKS in syncedGoogleTasksSummary.enabledScopes)
        assertTrue(syncedGoogleTasksSummary.syncedTasksCount >= 3)

        val fbSession = viewModel.loginWithFacebookLoginApi("fb.com/ivy.sunrise", "fb-graph-oauth-token", usePasskey = true)
        assertTrue(fbSession.apiEndpoint.contains("facebook.com"))

        // 4. 2-Step Login (2FA) with QR Code & Passkey Support across all SSO options
        val qrState = viewModel.enableAndGenerateTwoFactorQr("ivy.sunrise")
        assertTrue(qrState.isEnabled)
        assertTrue(qrState.qrCodePayload.startsWith("otpauth://totp/SunriseRemix:"))
        val qrMatrix = SunriseAuthSecurityService.generateQrMatrixForPayload(qrState.qrCodePayload, 21)
        assertEquals(21, qrMatrix.size)
        assertEquals(21, qrMatrix.first().size)

        val verified2Fa = viewModel.verifyTwoFactorCode("482910")
        assertTrue(verified2Fa.isVerified)
        assertTrue(viewModel.uiState.value.userProfile.twoFactorVerified)

        val primaryPasskey = viewModel.registerPrimaryPasskey("ivy.sunrise")
        assertTrue(primaryPasskey.credentialId.startsWith("passkey-"))
        assertTrue(viewModel.uiState.value.userProfile.hasPrimaryPasskey)

        SsoProvider.entries.forEach { provider ->
            viewModel.registerPasskeyForSso(provider)
            viewModel.signInWithPasskey(provider, provider.defaultAccountHandle)
        }
        assertTrue(viewModel.uiState.value.userProfile.passkeyEnabledProviders.containsAll(SsoProvider.entries))
        assertEquals(AuthMethod.PASSKEY_WEBAUTHN, viewModel.uiState.value.userProfile.authMethod)

        // 5. Timezone Sync in Settings
        viewModel.setTimeZoneSync(TimeZoneSyncOption.AMERICA_NEW_YORK.zoneId, autoSync = true)
        assertEquals("America/New_York", viewModel.uiState.value.appCustomization.timeZoneId)
        viewModel.toggleAutoSyncTimeZone()
        assertFalse(viewModel.uiState.value.appCustomization.autoSyncTimeZone)

        // 6. Physical iCal (.ics) Calendar Import & Export
        val sampleImported = viewModel.importBuiltInSampleIcsCalendar()
        assertEquals(2, sampleImported.size)
        assertEquals(2, viewModel.uiState.value.icalImportSummary.importedEventsCount)

        val tempDir = Files.createTempDirectory("sunrise_remix_ics_test").toFile()
        val exportedIcsFile = File(tempDir, "exported_sunrise_remix.ics")
        viewModel.exportEventsToPhysicalIcsFile(exportedIcsFile)
        assertTrue(exportedIcsFile.exists())
        assertTrue(exportedIcsFile.readText().contains("BEGIN:VCALENDAR"))

        val customPhysicalIcsFile = File(tempDir, "physical_calendar_import.ics")
        customPhysicalIcsFile.writeText(
            """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Sunrise Remix Physical Test//EN
            BEGIN:VEVENT
            UID:physical-test-uid-999@sunriseremix.app
            DTSTART:20261110T110000
            DTEND:20261110T120000
            SUMMARY:Physical File .ics Imported Keynote
            LOCATION:Moscone West · San Francisco
            DESCRIPTION:Verified physical .ics file import into Sunrise Remix
            END:VEVENT
            END:VCALENDAR
            """.trimIndent()
        )
        val importedFromPhysical = viewModel.importIcsFromPhysicalFile(customPhysicalIcsFile)
        assertEquals(1, importedFromPhysical.size)
        assertEquals("Physical File .ics Imported Keynote", importedFromPhysical.first().title)
        assertTrue(viewModel.uiState.value.visibleEvents.any { it.title == "Physical File .ics Imported Keynote" })
        tempDir.deleteRecursively()
    }

    @Test
    fun `real oauth pkce, tagging, google style series creation, starting alerts and postgresql sync reconciliation work`() {
        val anchorDate = LocalDate.of(2026, 11, 12)
        val repository = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate)
        val viewModel = CalendarViewModel(repository, initialDate = anchorDate)

        // 1. Real OAuth PKCE & real login page URLs for Google, Microsoft, Facebook & Threads
        val googleReq = RealOAuthLoginService.buildAuthorizationRequest(
            OAuthClientRegistration(
                provider = SsoProvider.GOOGLE,
                clientId = "real-google-client-id",
                redirectUri = RealOAuthLoginService.DEFAULT_REDIRECT_URI
            ),
            loginHint = "alice@gmail.com"
        )
        assertTrue(googleReq.usesRealOAuth)
        assertTrue(googleReq.authorizationUrl.startsWith("https://accounts.google.com/o/oauth2/v2/auth"))
        assertTrue(googleReq.authorizationUrl.contains("code_challenge_method=S256"))
        assertTrue(googleReq.authorizationUrl.contains("login_hint=alice%40gmail.com"))

        val parsedCode = RealOAuthLoginService.parseAuthorizationRedirect(
            "com.droid.sunrisecalendar:/oauth2redirect?code=auth_code_123&state=${googleReq.state}",
            expectedState = googleReq.state
        )
        assertTrue(parsedCode.isSuccess)
        assertEquals("auth_code_123", parsedCode.getOrThrow())

        val csrfRejected = RealOAuthLoginService.parseAuthorizationRedirect(
            "com.droid.sunrisecalendar:/oauth2redirect?code=auth_code_123&state=wrong-state",
            expectedState = googleReq.state
        )
        assertTrue(csrfRejected.isFailure)

        val fbFallbackReq = RealOAuthLoginService.buildAuthorizationRequest(
            OAuthClientRegistration(
                provider = SsoProvider.FACEBOOK,
                clientId = "",
                redirectUri = RealOAuthLoginService.DEFAULT_REDIRECT_URI
            )
        )
        assertFalse(fbFallbackReq.usesRealOAuth)
        assertEquals("https://www.facebook.com/login.php", fbFallbackReq.authorizationUrl)

        // 2. Google Calendar-style Recurring Series Creation with specific days & max occurrences
        val seriesEvent = CalendarEvent(
            id = "",
            title = "Team Design Critique Series",
            description = "Recurring design review",
            date = anchorDate,
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(11, 0),
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.GOOGLE_BLUE,
            recurrence = RecurrenceRule.WEEKLY,
            entryType = CreationEntryType.SERIES,
            seriesInterval = 1,
            seriesDaysOfWeek = listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            seriesEndCondition = SeriesEndCondition.AFTER_OCCURRENCES,
            seriesMaxOccurrences = 4,
            tags = listOf("Design", "#Sync"),
            customUserNotes = "Bring Figma links",
            visibility = EventVisibility.PUBLIC,
            availability = EventAvailability.BUSY,
            reminderMinutes = 15
        )
        viewModel.saveEvent(seriesEvent)
        val savedSeries = repository.rawEvents.value.first { it.title == "Team Design Critique Series" }
        assertEquals(listOf("#design", "#sync"), savedSeries.tags)
        assertEquals(CreationEntryType.SERIES, savedSeries.entryType)

        val expandedOccurrences = CalendarDateUtils.expandEventOccurrences(
            savedSeries,
            rangeStart = anchorDate,
            rangeEnd = anchorDate.plusWeeks(4)
        )
        assertEquals(4, expandedOccurrences.size)
        assertTrue(expandedOccurrences.all { it.date.dayOfWeek == DayOfWeek.MONDAY || it.date.dayOfWeek == DayOfWeek.THURSDAY })

        // 3. Tagging, user modifications & tag search
        viewModel.updateEventTagsAndNotes(savedSeries.id, listOf("#design", "#priority"), "Updated private note")
        val updatedSeries = repository.rawEvents.value.first { it.id == savedSeries.id }
        assertTrue(updatedSeries.isModifiedByUser)
        assertEquals("Updated private note", updatedSeries.customUserNotes)
        assertTrue(updatedSeries.tags.contains("#priority"))

        viewModel.searchByTag("#priority")
        assertTrue(viewModel.uiState.value.isSearchActive)
        assertTrue(viewModel.uiState.value.visibleEvents.any { it.id.startsWith(savedSeries.id) })
        viewModel.toggleSearchActive()

        // 4. Starting-Event Notification Engine & deduplication
        val dueAlerts = repository.consumeDueStartingAlerts(anchorDate, LocalTime.of(9, 50))
        assertTrue(dueAlerts.any { it.eventId == savedSeries.id && it.minutesUntilStart == 10L })
        val duplicateAlerts = repository.consumeDueStartingAlerts(anchorDate, LocalTime.of(9, 51))
        assertFalse(duplicateAlerts.any { it.eventId == savedSeries.id })

        // 5. PostgreSQL Cloud Sync user-edit conflict preservation
        val incomingCloudOverwrite = updatedSeries.copy(
            title = "Cloud Overwrite Attempt",
            customUserNotes = "",
            isModifiedByUser = false,
            tags = listOf("#cloud")
        )
        val reconciled = PostgresqlCloudSync.reconcileCloudSyncWithLocal(
            existingLocalEvents = listOf(updatedSeries),
            incomingCloudEvents = listOf(incomingCloudOverwrite)
        )
        val reconciledSeries = reconciled.first { it.id == updatedSeries.id }
        assertEquals("Team Design Critique Series", reconciledSeries.title)
        assertEquals("Updated private note", reconciledSeries.customUserNotes)
        assertTrue(reconciledSeries.tags.contains("#priority"))
        assertTrue(reconciledSeries.tags.contains("#cloud"))
    }

    @Test
    fun v170SocialMediaLoginsTwoWayGoogleSyncAndBackendDatabaseHealthWorkCorrectly() {
        // 1. Functional Social Media Logins for Google, Facebook, Threads/Instagram, and Microsoft
        val fbSession = viewModel.authenticateSocialMediaAccount(
            provider = SsoProvider.FACEBOOK,
            accountHandle = "fb.com/alex.sunrise",
            passwordOrToken = "fb-live-token"
        )
        assertTrue(fbSession.isConnected)
        assertEquals("fb.com/alex.sunrise", fbSession.accountHandle)
        assertTrue(fbSession.syncedEventsCount >= 2)
        assertTrue(repository.rawEvents.value.any { it.id == "fb-social-sync-meetup" && it.socialHandle == "fb.com/alex.sunrise" })

        val threadsSession = viewModel.authenticateSocialMediaAccount(
            provider = SsoProvider.THREADS,
            accountHandle = "alex.creates",
            passwordOrToken = "threads-live-token",
            usePasskey = true
        )
        assertTrue(threadsSession.isConnected)
        assertEquals("@alex.creates", threadsSession.accountHandle)
        assertTrue(repository.rawEvents.value.any { it.id == "threads-social-sync-live" && it.socialHandle == "@alex.creates" })

        val msftSession = viewModel.authenticateSocialMediaAccount(
            provider = SsoProvider.MICROSOFT,
            accountHandle = "alex.rivera@outlook.com"
        )
        assertTrue(msftSession.isConnected)
        assertEquals("alex.rivera@outlook.com", msftSession.accountHandle)

        val googleSession = viewModel.authenticateSocialMediaAccount(
            provider = SsoProvider.GOOGLE,
            accountHandle = "alex.rivera@gmail.com"
        )
        assertTrue(googleSession.isConnected)
        assertEquals("alex.rivera@gmail.com", googleSession.accountHandle)
        assertEquals(4, viewModel.uiState.value.socialAuthSessions.count { it.isConnected })

        // 2. Two-Way Google Calendar Sync & Journal Tracking
        val customGoogleEvent = CalendarEvent(
            id = "",
            title = "Google Calendar v1.7.0 Two-Way Sync Review",
            description = "Synced with Google Calendar v3 & local journal",
            date = anchorDate,
            startTime = LocalTime.of(15, 0),
            endTime = LocalTime.of(16, 0),
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.GOOGLE_BLUE,
            socialHandle = "alex.rivera@gmail.com"
        )
        viewModel.saveEvent(customGoogleEvent)
        val journalAfterCreate = viewModel.uiState.value.googleSyncJournal
        assertTrue(journalAfterCreate.any { it.operation == "CREATE_EVENT" && it.eventTitle == "Google Calendar v1.7.0 Two-Way Sync Review" })

        val outboundJson = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.buildGoogleCalendarEventJson(customGoogleEvent)
        assertTrue(outboundJson.contains("Google Calendar v1.7.0 Two-Way Sync Review"))

        // 3. Disconnect a social media login and verify session state updates
        viewModel.disconnectSocialMediaAccount(SsoProvider.FACEBOOK)
        assertEquals(3, viewModel.uiState.value.socialAuthSessions.count { it.isConnected })
        assertEquals(4, viewModel.uiState.value.backendDatabaseHealth.schemaVersion)
        assertTrue(viewModel.uiState.value.backendDatabaseHealth.walModeEnabled)
    }
}
