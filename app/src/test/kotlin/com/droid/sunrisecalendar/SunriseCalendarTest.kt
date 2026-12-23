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
import org.junit.Assert.assertNull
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

        // 3. SSO Sign-Ons for Google, Microsoft, Facebook, Instagram, and Threads
        viewModel.openSsoPrompt(SsoProvider.GOOGLE)
        assertEquals(SsoProvider.GOOGLE, viewModel.uiState.value.ssoPromptProvider)
        viewModel.signInWithSso(SsoProvider.GOOGLE, "alex.rivera@gmail.com")
        viewModel.signInWithSso(SsoProvider.MICROSOFT, "alex.rivera@outlook.com")
        viewModel.signInWithSso(SsoProvider.FACEBOOK, "fb.com/alex.rivera")
        viewModel.signInWithSso(SsoProvider.INSTAGRAM, "@alex.instagram")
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

        // 5. Verify Reset to Fresh Installation wipes custom state back to clean empty defaults (no demo user)
        viewModel.resetToFreshInstallation()
        assertFalse(viewModel.uiState.value.googleSyncSummary.isGoogleLoggedIn)
        assertEquals("", viewModel.uiState.value.userProfile.username)
        assertEquals("", viewModel.uiState.value.userProfile.displayName)
        assertEquals("", viewModel.uiState.value.userProfile.email)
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
            microsoftEmail = "alex.rivera@outlook.com",
            authToken = "msal-oauth-token-2026",
            usePasskey = true
        )
        assertTrue(msSummary.isMicrosoftLoggedIn)
        assertEquals("alex.rivera@outlook.com", msSummary.microsoftEmail)
        assertTrue(msSummary.syncedOutlookEventsCount >= 3)
        assertTrue(msSummary.syncedTeamsMeetingsCount >= 2)
        assertTrue(msSummary.syncedOneDriveFilesCount >= 3)
        assertTrue(viewModel.uiState.value.visibleEvents.any { it.platform == IntegrationPlatform.MICROSOFT })

        // 3. Google Login API, Facebook Login API & Google Tasks Sync with Google Account Sync
        val googleSession = viewModel.loginWithGoogleLoginApi("alex.rivera@gmail.com", "google-oidc-id-token", usePasskey = true)
        assertTrue(googleSession.apiEndpoint.contains("accounts.google.com"))
        val syncedGoogleTasksSummary = viewModel.syncGoogleTasksWithGoogleAccount()
        assertTrue(GoogleSyncScope.GOOGLE_TASKS in syncedGoogleTasksSummary.enabledScopes)
        assertTrue(syncedGoogleTasksSummary.syncedTasksCount >= 3)

        val fbSession = viewModel.loginWithFacebookLoginApi("fb.com/alex.golden", "fb-graph-oauth-token", usePasskey = true)
        assertTrue(fbSession.apiEndpoint.contains("facebook.com"))

        // 4. 2-Step Login (2FA) with QR Code & Passkey Support across all SSO options
        val qrState = viewModel.enableAndGenerateTwoFactorQr("alex.golden")
        assertTrue(qrState.isEnabled)
        assertTrue(qrState.qrCodePayload.startsWith("otpauth://totp/GoldenCalendar:"))
        val qrMatrix = SunriseAuthSecurityService.generateQrMatrixForPayload(qrState.qrCodePayload, 21)
        assertEquals(21, qrMatrix.size)
        assertEquals(21, qrMatrix.first().size)

        val verified2Fa = viewModel.verifyTwoFactorCode("482910")
        assertTrue(verified2Fa.isVerified)
        assertTrue(viewModel.uiState.value.userProfile.twoFactorVerified)

        val primaryPasskey = viewModel.registerPrimaryPasskey("alex.golden")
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
        assertEquals(5, viewModel.uiState.value.backendDatabaseHealth.schemaVersion)
        assertTrue(viewModel.uiState.value.backendDatabaseHealth.walModeEnabled)
    }

    @Test
    fun recurrenceScopes_thisInstanceThisAndFollowingAllInstances_preserveExceptionsAndSplitCleanly() {
        val dataSource = InMemoryCalendarDataSource(anchorDate = anchorDate)
        val repository = CalendarRepository(dataSource = dataSource, anchorDate = anchorDate)

        // 1. Create a daily recurring series starting on 2026-11-10 for 5 occurrences
        val master = repository.saveEvent(
            CalendarEvent(
                id = "series-daily-standup",
                title = "Engineering Standup",
                date = anchorDate,
                startTime = LocalTime.of(9, 0),
                endTime = LocalTime.of(9, 30),
                recurrence = RecurrenceRule.DAILY,
                entryType = com.droid.sunrisecalendar.model.CreationEntryType.SERIES,
                seriesEndCondition = com.droid.sunrisecalendar.model.SeriesEndCondition.AFTER_OCCURRENCES,
                seriesMaxOccurrences = 5
            )
        )

        val day2 = anchorDate.plusDays(1) // 2026-11-11
        val day3 = anchorDate.plusDays(2) // 2026-11-12
        val day4 = anchorDate.plusDays(3) // 2026-11-13

        // 2. Edit a single occurrence (day2) with THIS_INSTANCE scope -> creates an exception without overwriting master
        val day2VirtualOccurrence = repository.eventsForDate(day2).first { it.id.startsWith("series-daily-standup") }
        repository.saveEventWithScope(
            event = day2VirtualOccurrence.copy(
                title = "Engineering Standup (Moved to 10:30)",
                startTime = LocalTime.of(10, 30),
                endTime = LocalTime.of(11, 0)
            ),
            scope = com.droid.sunrisecalendar.model.RecurrenceEditScope.THIS_INSTANCE
        )

        assertEquals("Engineering Standup", repository.eventsForDate(anchorDate).first { it.title.startsWith("Engineering Standup") }.title)
        val day2Events = repository.eventsForDate(day2).filter { it.title.startsWith("Engineering Standup") }
        assertEquals(1, day2Events.size)
        assertEquals("Engineering Standup (Moved to 10:30)", day2Events.first().title)
        assertEquals(LocalTime.of(10, 30), day2Events.first().startTime)

        // 3. Delete a single occurrence (day3) with THIS_INSTANCE scope -> adds EXDATE instead of wiping whole series
        val day3VirtualOccurrence = repository.eventsForDate(day3).first { it.id.startsWith("series-daily-standup") }
        repository.deleteEventWithScope(
            eventId = day3VirtualOccurrence.id,
            scope = com.droid.sunrisecalendar.model.RecurrenceEditScope.THIS_INSTANCE
        )
        assertTrue(repository.eventsForDate(day3).none { it.title.startsWith("Engineering Standup") })
        assertTrue(repository.eventsForDate(anchorDate).any { it.title == "Engineering Standup" })
        assertTrue(repository.eventsForDate(day4).any { it.title == "Engineering Standup" })

        // 4. Split series on day4 with THIS_AND_FOLLOWING scope
        val day4Occurrence = repository.eventsForDate(day4).first { it.title == "Engineering Standup" }
        val splitMaster = repository.saveEventWithScope(
            event = day4Occurrence.copy(
                title = "Engineering Standup (Afternoon Shift)",
                startTime = LocalTime.of(14, 0),
                endTime = LocalTime.of(14, 30)
            ),
            scope = com.droid.sunrisecalendar.model.RecurrenceEditScope.THIS_AND_FOLLOWING
        )
        assertTrue(master.id != splitMaster.id)
        assertEquals("Engineering Standup", repository.eventsForDate(anchorDate).first { it.title.startsWith("Engineering Standup") }.title)
        assertEquals("Engineering Standup (Moved to 10:30)", repository.eventsForDate(day2).first { it.title.startsWith("Engineering Standup") }.title)
        assertEquals("Engineering Standup (Afternoon Shift)", repository.eventsForDate(day4).first { it.title.startsWith("Engineering Standup") }.title)

        // 5. Shift ALL_INSTANCES of original master by +30m -> rebases unmoved time and increments sequence
        val currentMaster = repository.rawEvents.value.first { it.id == master.id }
        val shiftedMaster = repository.saveEventWithScope(
            event = currentMaster.copy(
                startTime = LocalTime.of(9, 30),
                endTime = LocalTime.of(10, 0)
            ),
            scope = com.droid.sunrisecalendar.model.RecurrenceEditScope.ALL_INSTANCES
        )
        assertTrue(shiftedMaster.sequence > master.sequence)
        assertEquals(LocalTime.of(9, 30), repository.eventsForDate(anchorDate).first { it.id == master.id }.startTime)
    }

    @Test
    fun dstTimeZoneProjection_andICalRoundTrip_handleDstExdateRecurrenceIdAndUtcProperly() {
        // 1. US Spring Forward (2026-03-08) across Daily recurring event in America/New_York viewed in UTC
        val preSpringForward = LocalDate.of(2026, 3, 7) // EST (UTC-5)
        val postSpringForward = LocalDate.of(2026, 3, 9) // EDT (UTC-4)
        val nyEventDay1 = CalendarEvent(
            id = "ny-9am-1",
            title = "NY 9AM Standup",
            date = preSpringForward,
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(9, 30),
            timeZoneId = "America/New_York"
        )
        val nyEventDay2 = nyEventDay1.copy(id = "ny-9am-2", date = postSpringForward)

        val projectedDay1Utc = com.droid.sunrisecalendar.model.CalendarDateUtils.projectEventToTimeZone(nyEventDay1, "UTC")
        val projectedDay2Utc = com.droid.sunrisecalendar.model.CalendarDateUtils.projectEventToTimeZone(nyEventDay2, "UTC")
        // Before DST: 09:00 EST = 14:00 UTC; After DST: 09:00 EDT = 13:00 UTC
        assertEquals(LocalTime.of(14, 0), projectedDay1Utc.startTime)
        assertEquals(LocalTime.of(13, 0), projectedDay2Utc.startTime)

        // 2. ICalParserAndExporter converts UTC 'Z' timestamps and preserves EXDATE, RECURRENCE-ID, SEQUENCE, INTERVAL
        val icsPayload = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Sunrise Calendar//EN
            BEGIN:VEVENT
            UID:arch-sync-1@sunrise.app
            SUMMARY:Global Architecture Sync
            DTSTART:20261110T150000Z
            DTEND:20261110T160000Z
            RRULE:FREQ=WEEKLY;INTERVAL=2;COUNT=4
            EXDATE:20261124T150000Z
            SEQUENCE:3
            TRANSP:OPAQUE
            ATTENDEE;CN=Alex Rivera;PARTSTAT=ACCEPTED:mailto:alex@goldencalendar.app
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val parsedEvents = com.droid.sunrisecalendar.data.ICalParserAndExporter.parseIcsContent(
            icsText = icsPayload,
            defaultDate = anchorDate,
            defaultTimeZoneId = "America/New_York"
        )
        assertEquals(1, parsedEvents.size)
        val parsed = parsedEvents.first()
        // 15:00 UTC in November (EST, UTC-5) -> 10:00 America/New_York
        assertEquals(LocalTime.of(10, 0), parsed.startTime)
        assertEquals(LocalTime.of(11, 0), parsed.endTime)
        assertEquals(RecurrenceRule.BIWEEKLY, parsed.recurrence)
        assertEquals(2, parsed.seriesInterval)
        assertEquals(4, parsed.seriesMaxOccurrences)
        assertEquals(3, parsed.sequence)
        assertTrue(parsed.exdatesIso.contains("2026-11-24"))

        val reExported = com.droid.sunrisecalendar.data.ICalParserAndExporter.exportToIcsContent(parsedEvents, "America/New_York")
        assertTrue(reExported.contains("EXDATE"))
        assertTrue(reExported.contains("SEQUENCE:3"))
    }

    @Test
    fun freeBusyEngine_aclPrivacyRedaction_notificationGuardrails_andCalDavDeltaSyncWorkEndToEnd() {
        // 1. Free/Busy interval clamping and merging (ignores FREE and DECLINED)
        val events = listOf(
            CalendarEvent(
                id = "fb-1",
                title = "Deep Work Block 1",
                date = anchorDate,
                startTime = LocalTime.of(9, 0),
                endTime = LocalTime.of(10, 30),
                availability = com.droid.sunrisecalendar.model.EventAvailability.BUSY,
                rsvpStatus = RsvpStatus.GOING
            ),
            CalendarEvent(
                id = "fb-2",
                title = "Overlapping Review",
                date = anchorDate,
                startTime = LocalTime.of(10, 0),
                endTime = LocalTime.of(11, 0),
                availability = com.droid.sunrisecalendar.model.EventAvailability.BUSY,
                rsvpStatus = RsvpStatus.MAYBE
            ),
            CalendarEvent(
                id = "fb-free",
                title = "FYI Broadcast",
                date = anchorDate,
                startTime = LocalTime.of(10, 30),
                endTime = LocalTime.of(12, 0),
                availability = com.droid.sunrisecalendar.model.EventAvailability.FREE,
                rsvpStatus = RsvpStatus.GOING
            ),
            CalendarEvent(
                id = "fb-declined",
                title = "Declined Meeting",
                date = anchorDate,
                startTime = LocalTime.of(11, 0),
                endTime = LocalTime.of(12, 0),
                availability = com.droid.sunrisecalendar.model.EventAvailability.BUSY,
                rsvpStatus = RsvpStatus.DECLINED
            )
        )

        val mergedSlots = com.droid.sunrisecalendar.data.SunriseFreeBusyEngine.computeMergedBusySlotsForDate(
            events = events,
            date = anchorDate
        )
        assertEquals(1, mergedSlots.size)
        assertEquals(LocalTime.of(9, 0), mergedSlots.first().startTime)
        assertEquals(LocalTime.of(11, 0), mergedSlots.first().endTime)

        val conflicts = com.droid.sunrisecalendar.data.SunriseFreeBusyEngine.findConflictingEvents(
            existingEvents = events,
            candidateDate = anchorDate,
            candidateStart = LocalTime.of(10, 15),
            candidateEnd = LocalTime.of(10, 45)
        )
        assertEquals(2, conflicts.size)

        // 2. ACL & Privacy Redaction
        val privateEvent = CalendarEvent(
            id = "priv-1",
            title = "Confidential Executive Board",
            description = "M&A strategy details",
            location = "Boardroom A",
            date = anchorDate,
            startTime = LocalTime.of(15, 0),
            endTime = LocalTime.of(16, 0),
            visibility = com.droid.sunrisecalendar.model.EventVisibility.PRIVATE,
            attendees = listOf("ceo@sunrise.app"),
            customUserNotes = "Secret note"
        )
        val redactedForReader = com.droid.sunrisecalendar.data.SunriseAclAndPrivacyEngine.redactEventForRole(
            event = privateEvent,
            role = com.droid.sunrisecalendar.model.CalendarAclRole.READER
        )
        assertEquals("Busy", redactedForReader.title)
        assertEquals("", redactedForReader.description)
        assertEquals("", redactedForReader.location)
        assertTrue(redactedForReader.attendees.isEmpty())

        val ownerView = com.droid.sunrisecalendar.data.SunriseAclAndPrivacyEngine.redactEventForRole(
            event = privateEvent,
            role = com.droid.sunrisecalendar.model.CalendarAclRole.OWNER
        )
        assertEquals("Confidential Executive Board", ownerView.title)

        // 3. Notification engine suppresses DECLINED and re-fires when sequence increments
        val notifiedSet = mutableSetOf<String>()
        val declinedAlerts = com.droid.sunrisecalendar.data.SunriseEventNotificationEngine.evaluateStartingSoonEvents(
            events = listOf(events[3]), // DECLINED at 11:00
            referenceDate = anchorDate,
            referenceTime = LocalTime.of(10, 50),
            alreadyNotifiedKeys = notifiedSet
        )
        assertTrue(declinedAlerts.isEmpty())

        val activeEventSeq0 = events[0].copy(sequence = 0)
        val alertsSeq0 = com.droid.sunrisecalendar.data.SunriseEventNotificationEngine.evaluateStartingSoonEvents(
            events = listOf(activeEventSeq0),
            referenceDate = anchorDate,
            referenceTime = LocalTime.of(8, 50),
            alreadyNotifiedKeys = notifiedSet
        )
        assertEquals(1, alertsSeq0.size)

        val activeEventSeq1 = activeEventSeq0.copy(
            startTime = LocalTime.of(9, 15),
            sequence = 1
        )
        val alertsSeq1 = com.droid.sunrisecalendar.data.SunriseEventNotificationEngine.evaluateStartingSoonEvents(
            events = listOf(activeEventSeq1),
            referenceDate = anchorDate,
            referenceTime = LocalTime.of(9, 5),
            alreadyNotifiedKeys = notifiedSet
        )
        assertEquals(1, alertsSeq1.size)

        // 4. CalDAV XML & Sync Token round-trip
        val token = com.droid.sunrisecalendar.data.PostgresqlCloudSync.encodeSyncToken("primary", 42L)
        assertEquals(42L, com.droid.sunrisecalendar.data.PostgresqlCloudSync.decodeSyncToken(token, "primary"))

        val syncCollectionXml = com.droid.sunrisecalendar.data.SunriseCalDavProtocolEngine.buildSyncCollectionResponseXml(
            calendarId = "primary",
            changedEvents = listOf(activeEventSeq1),
            deletedIcalUids = listOf("deleted-1@sunrise.app"),
            nextSyncToken = token
        )
        assertTrue(syncCollectionXml.contains("<D:multistatus"))
        assertTrue(syncCollectionXml.contains("<D:status>HTTP/1.1 404 Not Found</D:status>"))
        assertTrue(syncCollectionXml.contains(token))
    }

    @Test
    fun googleCredentialManagerBridge_customTabsLauncher_andMetaThreadsFacebookLongLivedOAuthWorkEndToEnd() {
        // 1. Google Sign-In Step 1: Credential Manager GetSignInWithGoogleOption config & OIDC ID Token JWT decoding
        val googleSignInConfig = com.droid.sunrisecalendar.data.SunriseGoogleSignInBridge.buildCredentialManagerSignInConfig(
            serverClientId = "123456789-web.apps.googleusercontent.com",
            filterByAuthorizedAccounts = false,
            autoSelectEnabled = true,
            nonce = "nonce-xyz-987"
        )
        assertEquals("com.google.android.libraries.identity.googleid.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL", googleSignInConfig.credentialType)
        assertEquals("123456789-web.apps.googleusercontent.com", googleSignInConfig.serverClientId)
        assertEquals("nonce-xyz-987", googleSignInConfig.nonce)

        val headerB64 = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"RS256","typ":"JWT"}""".toByteArray())
        val payloadB64 = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"google-uid-999","email":"alex.google@goldencalendar.app","name":"Alex Google"}""".toByteArray())
        val sampleJwt = "$headerB64.$payloadB64.signature_bytes"
        val jwtProfile = com.droid.sunrisecalendar.data.SunriseGoogleSignInBridge.parseGoogleIdTokenJwt(sampleJwt)
        assertEquals("google-uid-999", jwtProfile.accountId)
        assertEquals("alex.google@goldencalendar.app", jwtProfile.email)
        assertEquals("Alex Google", jwtProfile.displayName)

        // 2. Google Sign-In Step 2: Decoupled AuthorizationClient scope request for Calendar & Tasks
        val authScopeReq = com.droid.sunrisecalendar.data.SunriseGoogleSignInBridge.buildCalendarAndTasksAuthorizationRequest(
            serverClientId = "123456789-web.apps.googleusercontent.com",
            requestedScopes = setOf(
                com.droid.sunrisecalendar.model.GoogleSyncScope.CALENDAR_EVENTS,
                com.droid.sunrisecalendar.model.GoogleSyncScope.GOOGLE_TASKS
            ),
            requestOfflineAccess = true
        )
        assertTrue(authScopeReq.oauthScopes.contains("https://www.googleapis.com/auth/calendar"))
        assertTrue(authScopeReq.oauthScopes.contains("https://www.googleapis.com/auth/calendar.events"))
        assertTrue(authScopeReq.oauthScopes.contains("https://www.googleapis.com/auth/tasks"))
        assertFalse(authScopeReq.oauthScopes.contains("openid"))
        assertTrue(authScopeReq.requestOfflineAccess)

        // 3. Threads & Instagram '#_' Redirect Sanitization + Two-Stage 60-Day Long-Lived Token Exchange
        val threadsRedirectWithHashUnderscore =
            "com.droid.sunrisecalendar:/oauth2redirect?code=AQD_threads_auth_code_777%23_&state=state-threads-1#_"
        val parsedCode = com.droid.sunrisecalendar.data.RealOAuthLoginService.parseAuthorizationRedirect(
            redirectUri = threadsRedirectWithHashUnderscore,
            expectedState = "state-threads-1"
        )
        assertTrue(parsedCode.isSuccess)
        assertEquals("AQD_threads_auth_code_777", parsedCode.getOrThrow())

        val threadsReg = com.droid.sunrisecalendar.data.OAuthClientRegistration(
            provider = SsoProvider.THREADS,
            clientId = "threads-app-123",
            redirectUri = com.droid.sunrisecalendar.data.RealOAuthLoginService.DEFAULT_REDIRECT_URI,
            clientSecret = "threads-secret-xyz"
        )
        val threadsLongLivedUrl = com.droid.sunrisecalendar.data.RealOAuthLoginService.buildLongLivedTokenExchangeUrl(
            registration = threadsReg,
            shortLivedAccessToken = "TH_SHORT_TOKEN_1H"
        )
        assertTrue(threadsLongLivedUrl.startsWith("https://graph.threads.net/access_token"))
        assertTrue(threadsLongLivedUrl.contains("grant_type=th_exchange_token"))
        assertTrue(threadsLongLivedUrl.contains("access_token=TH_SHORT_TOKEN_1H"))

        val threadsRefreshUrl = com.droid.sunrisecalendar.data.RealOAuthLoginService.buildThreadsTokenRefreshUrl(
            longLivedAccessToken = "TH_LONG_TOKEN_60D"
        )
        assertTrue(threadsRefreshUrl.startsWith("https://graph.threads.net/refresh_access_token"))
        assertTrue(threadsRefreshUrl.contains("grant_type=th_refresh_token"))

        // 4. Facebook Long-Lived Token Exchange & Connected Instagram Business Account Discovery
        val fbReg = com.droid.sunrisecalendar.data.OAuthClientRegistration(
            provider = SsoProvider.FACEBOOK,
            clientId = "fb-app-456",
            redirectUri = "fb456://authorize",
            clientSecret = "fb-secret-abc"
        )
        val fbLongLivedUrl = com.droid.sunrisecalendar.data.RealOAuthLoginService.buildLongLivedTokenExchangeUrl(
            registration = fbReg,
            shortLivedAccessToken = "FB_SHORT_TOKEN"
        )
        assertTrue(fbLongLivedUrl.startsWith("https://graph.facebook.com/v19.0/oauth/access_token"))
        assertTrue(fbLongLivedUrl.contains("grant_type=fb_exchange_token"))
        assertTrue(fbLongLivedUrl.contains("fb_exchange_token=FB_SHORT_TOKEN"))

        val igGraphJson = """
            {
              "data": [
                {
                  "id": "page-1",
                  "name": "Sunrise Design Studio",
                  "instagram_business_account": {
                    "id": "ig-biz-888",
                    "username": "sunrise.studio",
                    "name": "Sunrise Studio Official"
                  }
                }
              ]
            }
        """.trimIndent()
        val igProfile = com.droid.sunrisecalendar.data.RealOAuthLoginService.parseInstagramConnectedProfileResponse(igGraphJson)
        assertEquals("ig-biz-888", igProfile.accountId)
        assertEquals("@sunrise.studio", igProfile.displayName)
    }

    @Test
    fun facebookEventsApi_andInstagramThreadsPageEvents_linkIntoSunriseCalendar() {
        // 1. Verify Facebook OAuth scopes request Facebook Events API & connected Instagram/Page scopes
        val fbScopes = com.droid.sunrisecalendar.data.RealOAuthLoginService.scopesFor(SsoProvider.FACEBOOK)
        assertTrue(fbScopes.contains("user_events"))
        assertTrue(fbScopes.contains("pages_read_engagement"))
        assertTrue(fbScopes.contains("instagram_basic"))

        // 2. Verify Microsoft 365 & Google OAuth authorization endpoints
        val msScopes = com.droid.sunrisecalendar.data.RealOAuthLoginService.scopesFor(SsoProvider.MICROSOFT)
        assertTrue(msScopes.contains("Calendars.ReadWrite"))
        assertEquals(
            "https://login.microsoftonline.com/common/oauth2/v2.0/authorize",
            com.droid.sunrisecalendar.data.RealOAuthLoginService.authorizationEndpoint(SsoProvider.MICROSOFT)
        )

        // 3. Parse Facebook Graph /me/events JSON (including -0500 offset, RSVP status & place)
        val fbEventsJson = """
            {
              "data": [
                {
                  "id": "9876543210",
                  "name": "Sunrise Community Rooftop Jazz",
                  "description": "Live jazz & sunset drinks hosted on Facebook Events",
                  "start_time": "2026-11-28T19:00:00-0500",
                  "end_time": "2026-11-28T22:00:00-0500",
                  "rsvp_status": "attending",
                  "ticket_uri": "https://www.facebook.com/events/9876543210",
                  "place": {
                    "name": "Skyline Lounge",
                    "location": { "city": "San Francisco" }
                  },
                  "owner": { "name": "Sunrise Social Club" }
                },
                {
                  "id": "1122334455",
                  "name": "Weekend Makers Market",
                  "description": "Local artisans & coffee",
                  "start_time": "2026-11-29",
                  "rsvp_status": "unsure"
                }
              ]
            }
        """.trimIndent()

        val parsedFb = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseFacebookEvents(fbEventsJson)
        assertEquals(2, parsedFb.size)
        val jazz = parsedFb.first { it.id == "fb-live-9876543210" }
        assertEquals("Sunrise Community Rooftop Jazz", jazz.title)
        assertEquals("Skyline Lounge, San Francisco", jazz.location)
        assertEquals(RsvpStatus.GOING, jazz.rsvpStatus)
        assertEquals(IntegrationPlatform.FACEBOOK, jazz.platform)
        assertEquals("https://www.facebook.com/events/9876543210", jazz.meetingUrl)
        assertTrue(jazz.tags.contains("#facebook"))

        val market = parsedFb.first { it.id == "fb-live-1122334455" }
        assertTrue(market.isAllDay)
        assertEquals(RsvpStatus.MAYBE, market.rsvpStatus)

        // 4. Parse Facebook Page Events linked to an Instagram / Threads creator account
        val fbPageIgEventsJson = """
            {
              "data": [
                {
                  "id": "page-99",
                  "name": "Design Creators SF",
                  "instagram_business_account": {
                    "id": "ig-777",
                    "username": "design.creators.sf",
                    "name": "Design Creators SF"
                  },
                  "events": {
                    "data": [
                      {
                        "id": "5566778899",
                        "name": "Threads & Instagram Live Q&A",
                        "description": "Creator workflow & calendar tips",
                        "start_time": "2026-11-30T14:00:00-0500",
                        "end_time": "2026-11-30T15:30:00-0500",
                        "rsvp_status": "attending"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsedPageEvents = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseFacebookPageAndInstagramEvents(fbPageIgEventsJson)
        assertEquals(1, parsedPageEvents.size)
        val igLive = parsedPageEvents.first()
        assertEquals("fb-live-5566778899", igLive.id)
        assertEquals("@design.creators.sf", igLive.socialHandle)
        assertEquals(IntegrationPlatform.THREADS, igLive.platform)
        assertTrue(igLive.tags.containsAll(listOf("#facebook", "#instagram", "#threads")))

        // 5. Link both payloads into Sunrise Calendar via CalendarViewModel.importFacebookEventsJson
        val repository = CalendarRepository(
            dataSource = com.droid.sunrisecalendar.data.InMemoryCalendarDataSource(anchorDate),
            anchorDate = anchorDate
        )
        val viewModel = CalendarViewModel(repository, initialDate = anchorDate)
        val importedUserCount = viewModel.importFacebookEventsJson(fbEventsJson)
        val importedPageCount = viewModel.importFacebookEventsJson(fbPageIgEventsJson)
        assertEquals(2, importedUserCount)
        assertEquals(1, importedPageCount)

        val storedIds = repository.rawEvents.value.map { it.id }.toSet()
        assertTrue("fb-live-9876543210" in storedIds)
        assertTrue("fb-live-1122334455" in storedIds)
        assertTrue("fb-live-5566778899" in storedIds)
    }

    @Test
    fun googleOutlookStyleStartup_deviceCalendarToggle_alarmScheduler_andSlotPrefillWorkEndToEnd() {
        val dataSource = com.droid.sunrisecalendar.data.InMemoryCalendarDataSource(anchorDate)
        val repo = CalendarRepository(dataSource = dataSource, anchorDate = anchorDate)

        // 1. First launch starts directly in onboarding without splash gate; completing lands on Today's Agenda
        val vmFirstLaunch = CalendarViewModel.Factory(repo, initialDate = anchorDate)
            .create(CalendarViewModel::class.java)
        assertFalse(vmFirstLaunch.uiState.value.isSplashVisible)
        assertTrue(vmFirstLaunch.uiState.value.isOnboardingVisible)
        vmFirstLaunch.selectDate(anchorDate.plusDays(5))
        vmFirstLaunch.setViewMode(CalendarViewMode.MONTH)
        vmFirstLaunch.completeOnboarding()
        assertFalse(vmFirstLaunch.uiState.value.isOnboardingVisible)
        assertEquals(anchorDate, vmFirstLaunch.uiState.value.selectedDate)
        assertEquals(CalendarViewMode.AGENDA, vmFirstLaunch.uiState.value.viewMode)

        // Returning user turns on immediately into Today's schedule (no splash, no onboarding)
        val vmReturning = CalendarViewModel.Factory(repo, initialDate = anchorDate)
            .create(CalendarViewModel::class.java)
        assertFalse(vmReturning.uiState.value.isSplashVisible)
        assertFalse(vmReturning.uiState.value.isOnboardingVisible)

        // 2. Android CalendarContract account type classification & per-calendar visibility toggle
        val (msPlatform, msColor) = com.droid.sunrisecalendar.data.AndroidSystemCalendarSyncBridge
            .resolvePlatformAndColor("alex@outlook.com", "com.microsoft.office.outlook.USER_ACCOUNT", "Calendar")
        assertEquals(IntegrationPlatform.MICROSOFT, msPlatform)
        assertEquals(EventColor.MICROSOFT_BLUE, msColor)

        val (bdayPlatform, _) = com.droid.sunrisecalendar.data.AndroidSystemCalendarSyncBridge
            .resolvePlatformAndColor("alex@gmail.com", "com.google", "Contacts Birthdays")
        assertEquals(IntegrationPlatform.BIRTHDAYS, bdayPlatform)

        repo.saveDiscoveredDeviceCalendars(
            listOf(
                com.droid.sunrisecalendar.model.DeviceCalendarInfo(
                    calendarId = 42L,
                    accountName = "alex@gmail.com",
                    accountType = "com.google",
                    displayName = "Work Schedule",
                    colorHex = 0xFF4285F4,
                    isEnabled = true
                )
            )
        )
        repo.saveEventWithScope(
            CalendarEvent(
                id = "android-cal-42-9001",
                title = "Synced Phone Standup",
                date = anchorDate,
                startTime = LocalTime.of(13, 0),
                endTime = LocalTime.of(13, 30),
                platform = IntegrationPlatform.GOOGLE_CALENDAR,
                color = EventColor.GOOGLE_BLUE
            )
        )
        vmReturning.refreshFromRepository()
        assertTrue(vmReturning.uiState.value.eventsForSelectedDate.any { it.id == "android-cal-42-9001" })

        // Unchecking device calendar 42 hides its events immediately; re-checking restores them
        vmReturning.toggleDeviceCalendar(42L)
        assertFalse(vmReturning.uiState.value.deviceCalendars.first { it.calendarId == 42L }.isEnabled)
        assertFalse(vmReturning.uiState.value.eventsForSelectedDate.any { it.id == "android-cal-42-9001" })
        vmReturning.toggleDeviceCalendar(42L)
        assertTrue(vmReturning.uiState.value.eventsForSelectedDate.any { it.id == "android-cal-42-9001" })

        // 3. Time-slot tap pre-fills start time & default reminder/duration settings persist
        vmReturning.setDefaultReminderMinutes(30)
        vmReturning.setDefaultEventDurationMinutes(45)
        assertEquals(30, vmReturning.uiState.value.appCustomization.defaultReminderMinutes)
        assertEquals(45, vmReturning.uiState.value.appCustomization.defaultEventDurationMinutes)

        vmReturning.openCreateEvent(
            defaultDate = anchorDate,
            entryType = com.droid.sunrisecalendar.model.CreationEntryType.EVENT,
            startTime = LocalTime.of(14, 0)
        )
        assertTrue(vmReturning.uiState.value.isEventEditorOpen)
        assertEquals(LocalTime.of(14, 0), vmReturning.uiState.value.prefilledEditorStartTime)
        vmReturning.closeEventEditor()
        assertEquals(null, vmReturning.uiState.value.prefilledEditorStartTime)

        // 4. Background AlarmManager scheduler computes upcoming reminders and skips DECLINED events
        val zone = java.time.ZoneId.of("America/Los_Angeles")
        val baseMillis = anchorDate.atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        val activeEvt = CalendarEvent(
            id = "alarm-evt-1",
            title = "Client Architecture Review",
            date = anchorDate,
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(11, 0),
            reminderMinutes = 15,
            timeZoneId = zone.id,
            rsvpStatus = RsvpStatus.GOING
        )
        val declinedEvt = activeEvt.copy(
            id = "alarm-evt-declined",
            title = "Skipped Meeting",
            rsvpStatus = RsvpStatus.DECLINED
        )
        val alarms = com.droid.sunrisecalendar.data.SunriseAlarmScheduler.computeUpcomingReminderAlarms(
            events = listOf(activeEvt, declinedEvt),
            nowMillis = baseMillis,
            zoneId = zone
        )
        assertEquals(1, alarms.size)
        assertEquals("alarm-evt-1", alarms.first().eventId)
        val expectedTrigger = anchorDate.atTime(9, 45).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedTrigger, alarms.first().triggerAtMillis)
    }

    @Test
    fun microsoft365GraphCalendar_toDo_deviceCode_refreshToken_andFreshCleanSlate_workEndToEnd() {
        // 1. Verify fresh profile & sync summaries contain zero pre-filled demo user data
        val freshProfile = com.droid.sunrisecalendar.model.SunriseUserProfile()
        assertEquals("", freshProfile.username)
        assertEquals("", freshProfile.displayName)
        assertEquals("", freshProfile.email)
        assertFalse(freshProfile.isLoggedIn)
        assertEquals("", com.droid.sunrisecalendar.model.GoogleSyncSummary().googleAccountEmail)
        assertEquals("", com.droid.sunrisecalendar.model.MicrosoftSyncSummary().microsoftAccountEmail)
        SsoProvider.entries.forEach { provider ->
            assertEquals("", provider.defaultAccountHandle)
            assertEquals("", provider.defaultEmail)
        }

        // 2. Parse Microsoft 365 Calendars list, Outlook CalendarView (with Teams & RSVP), and Microsoft To Do tasks
        val msCalendarsJson = """
            {
              "value": [
                {"id": "AAMkAG1", "name": "Calendar", "isDefaultCalendar": true},
                {"id": "AAMkAG2", "name": "Engineering Sprint", "isDefaultCalendar": false}
              ]
            }
        """.trimIndent()
        val parsedCals = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseMicrosoftCalendarsList(msCalendarsJson)
        assertEquals(2, parsedCals.size)
        assertEquals("Engineering Sprint", parsedCals[1].second)

        val msEventsJson = """
            {
              "value": [
                {
                  "id": "AAMkAGEvent101",
                  "subject": "Microsoft 365 Architecture Sync",
                  "bodyPreview": "Quarterly Entra & Graph review",
                  "isAllDay": false,
                  "isCancelled": false,
                  "start": {"dateTime": "2026-12-05T15:00:00.0000000", "timeZone": "UTC"},
                  "end": {"dateTime": "2026-12-05T16:00:00.0000000", "timeZone": "UTC"},
                  "location": {"displayName": "Microsoft Teams Room A"},
                  "onlineMeeting": {"joinUrl": "https://teams.microsoft.com/l/meetup-join/19%3ameeting_abc"},
                  "responseStatus": {"response": "accepted"},
                  "iCalUId": "040000008200E000"
                },
                {
                  "id": "AAMkAGEventCancelled",
                  "subject": "Cancelled Sync",
                  "isCancelled": true,
                  "start": {"dateTime": "2026-12-05T18:00:00.0000000", "timeZone": "UTC"},
                  "end": {"dateTime": "2026-12-05T19:00:00.0000000", "timeZone": "UTC"}
                }
              ]
            }
        """.trimIndent()
        val parsedMsEvents = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseMicrosoftEvents(msEventsJson, "Engineering Sprint")
        assertEquals(1, parsedMsEvents.size)
        val msEvt = parsedMsEvents.first()
        assertEquals("Microsoft 365 Architecture Sync", msEvt.title)
        assertEquals(IntegrationPlatform.MICROSOFT, msEvt.platform)
        assertEquals(RsvpStatus.GOING, msEvt.rsvpStatus)
        assertTrue(msEvt.meetingUrl.startsWith("https://teams.microsoft.com/"))
        assertTrue(msEvt.tags.contains("#teams"))

        val msTodoJson = """
            {
              "value": [
                {
                  "id": "todo-ms-501",
                  "title": "Finalize Q1 Budget Deck",
                  "status": "notStarted",
                  "importance": "high",
                  "dueDateTime": {"dateTime": "2026-12-06T00:00:00.0000000", "timeZone": "UTC"},
                  "body": {"content": "Share via OneDrive"}
                }
              ]
            }
        """.trimIndent()
        val parsedTodos = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseMicrosoftToDoTasks(msTodoJson, anchorDate, "Work To Do")
        assertEquals(1, parsedTodos.size)
        assertEquals("Finalize Q1 Budget Deck", parsedTodos.first().title)
        assertEquals(com.droid.sunrisecalendar.model.TaskPriority.HIGH, parsedTodos.first().taskPriority)
        assertTrue(parsedTodos.first().tags.contains("#microsoft-todo"))

        // 3. Verify two-way Microsoft Graph outbound event JSON, OAuth refresh body & Device Code parser
        val outboundJson = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.buildMicrosoftGraphEventJson(msEvt)
        assertTrue(outboundJson.contains("\"subject\":\"Microsoft 365 Architecture Sync\""))
        assertTrue(outboundJson.contains("\"timeZone\":\"UTC\""))

        val msReg = com.droid.sunrisecalendar.data.OAuthClientRegistration(
            provider = SsoProvider.MICROSOFT,
            clientId = "entra-client-id-1234",
            redirectUri = com.droid.sunrisecalendar.data.RealOAuthLoginService.DEFAULT_REDIRECT_URI
        )
        val refreshBody = com.droid.sunrisecalendar.data.RealOAuthLoginService.buildRefreshTokenRequestBody(msReg, "M.R3_BAY_REFRESH")
        assertTrue(refreshBody.contains("grant_type=refresh_token"))
        assertTrue(refreshBody.contains("Calendars.ReadWrite"))

        val deviceCodeJson = """
            {
              "user_code": "F7K9-M2QX",
              "device_code": "DAQABAAEAAAD--DLA3VO7QrddgJg7Wevr",
              "verification_uri": "https://microsoft.com/devicelogin",
              "expires_in": 900,
              "interval": 5,
              "message": "To sign in, open https://microsoft.com/devicelogin and enter F7K9-M2QX"
            }
        """.trimIndent()
        val challenge = com.droid.sunrisecalendar.data.MicrosoftDeviceCodeAuthService.parseDeviceCodeResponse(deviceCodeJson)
        assertTrue(challenge.isValid)
        assertEquals("F7K9-M2QX", challenge.userCode)
        assertEquals("https://microsoft.com/devicelogin", challenge.verificationUri)
    }

    @Test
    fun outlookContactsAndTasksSync_andInAppFacebookEventsCalendarExtractor_workEndToEnd() {
        // 1. Verify Microsoft 365 OAuth scopes request Outlook Contacts, Calendar Events & To Do Tasks
        val msScopes = com.droid.sunrisecalendar.data.RealOAuthLoginService.scopesFor(SsoProvider.MICROSOFT)
        assertTrue(msScopes.contains("Contacts.Read"))
        assertTrue(msScopes.contains("Calendars.ReadWrite"))
        assertTrue(msScopes.contains("Tasks.ReadWrite"))

        // 2. Parse Microsoft Graph /v1.0/me/contacts JSON & project birthdays onto BIRTHDAYS calendar
        val outlookContactsJson = """
            {
              "value": [
                {
                  "id": "AAMkContact01",
                  "displayName": "Alex Rivera",
                  "jobTitle": "Staff Product Lead",
                  "companyName": "Contoso Cloud",
                  "birthday": "1992-12-08T00:00:00Z",
                  "businessPhones": ["+1-415-555-0192"],
                  "emailAddresses": [
                    {"address": "alex.rivera@contoso.com", "name": "Alex Rivera"}
                  ]
                },
                {
                  "id": "AAMkContact02",
                  "displayName": "Samira Patel",
                  "jobTitle": "Engineering Director",
                  "companyName": "Fabrikam",
                  "emailAddresses": [
                    {"address": "samira.patel@fabrikam.com", "name": "Samira Patel"}
                  ]
                }
              ]
            }
        """.trimIndent()
        val contacts = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseMicrosoftContacts(outlookContactsJson)
        assertEquals(2, contacts.size)
        assertEquals("Alex Rivera", contacts[0].displayName)
        assertEquals("alex.rivera@contoso.com", contacts[0].email)
        assertEquals("1992-12-08", contacts[0].birthdayIso)

        val birthdayEvents = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.convertOutlookContactsToBirthdayEvents(
            contacts = contacts,
            anchorDate = anchorDate
        )
        assertEquals(1, birthdayEvents.size)
        assertEquals(IntegrationPlatform.BIRTHDAYS, birthdayEvents.first().platform)
        assertEquals(RecurrenceRule.YEARLY, birthdayEvents.first().recurrence)
        assertTrue(birthdayEvents.first().title.contains("Alex Rivera"))

        // 3. Create Outlook To Do task & verify outbound Microsoft Graph To Do payload
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        val createdTask = vm.createOutlookToDoTask(
            title = "Send Q1 Roadmap to Outlook Contacts",
            notes = "Include Alex & Samira",
            dueDate = anchorDate
        )
        assertEquals(IntegrationPlatform.TASKS, createdTask.platform)
        assertTrue(createdTask.tags.contains("#microsoft-todo"))
        val todoJson = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.buildMicrosoftToDoTaskJson(createdTask)
        assertTrue(todoJson.contains("\"title\":\"Send Q1 Roadmap to Outlook Contacts\""))

        // 4. Verify In-App Facebook Login WebView state & Facebook Events Calendar DOM/JSON-LD extraction
        vm.openInAppWebViewAuth(
            provider = SsoProvider.FACEBOOK,
            url = com.droid.sunrisecalendar.data.FacebookEventsCalendarExtractor.FACEBOOK_EVENTS_CALENDAR_URL
        )
        assertNotNull(vm.uiState.value.inAppWebViewSession)
        assertEquals(SsoProvider.FACEBOOK, vm.uiState.value.inAppWebViewSession!!.first)

        val fbHtmlWithIcs = """
            <html><body>
            <a href="webcal://www.facebook.com/events/ical/upcoming/?uid=10001&amp;key=secretKeyAbc">Export to Calendar</a>
            </body></html>
        """.trimIndent()
        val extractedIcs = com.droid.sunrisecalendar.data.FacebookEventsCalendarExtractor.extractFacebookIcsUrlsFromHtml(fbHtmlWithIcs)
        assertEquals(1, extractedIcs.size)
        assertEquals("https://www.facebook.com/events/ical/upcoming/?uid=10001&key=secretKeyAbc", extractedIcs.first())

        val webPayloadJson = """
            {
              "profileName": "Jordan Taylor",
              "icsUrls": ["https://www.facebook.com/events/ical/upcoming/?uid=10001&key=abc"],
              "events": [
                {
                  "id": "fbcal-88990011",
                  "title": "Winter Night Market & Vinyl Swap",
                  "startIso": "2026-12-10T18:30:00",
                  "endIso": "2026-12-10T21:30:00",
                  "location": "Mission Dolores Park",
                  "url": "https://www.facebook.com/events/88990011",
                  "rsvp": "Going"
                }
              ]
            }
        """.trimIndent()
        val parsedWebPayload = com.droid.sunrisecalendar.data.FacebookEventsCalendarExtractor.parseExtractedWebPayload(
            rawBridgeJson = webPayloadJson,
            anchorDate = anchorDate
        )
        assertEquals("Jordan Taylor", parsedWebPayload.profileName)
        assertEquals(1, parsedWebPayload.extractedEvents.size)
        assertEquals("Winter Night Market & Vinyl Swap", parsedWebPayload.extractedEvents.first().title)
        assertEquals(IntegrationPlatform.FACEBOOK, parsedWebPayload.extractedEvents.first().platform)
        assertEquals(RsvpStatus.GOING, parsedWebPayload.extractedEvents.first().rsvpStatus)

        val syncedFbCount = vm.syncFacebookEventsFromWebPayload(webPayloadJson)
        assertEquals(1, syncedFbCount)
        assertNull(vm.uiState.value.inAppWebViewSession)
        assertTrue(vm.uiState.value.userProfile.connectedSsoProviders.contains(SsoProvider.FACEBOOK))
    }

    @Test
    fun threadsSsoPlumbing_googleMapsMiniMapResolver_andFbEventsQuickAdd_workEndToEnd() {
        // 1. Google Maps link detection & resolution across full place URLs, !3d!4d pins, ?q=, geo:, and short links
        val mapsEvent = CalendarEvent(
            id = "map-evt-1",
            title = "Golden Gate Sunset Walk",
            date = anchorDate,
            startTime = LocalTime.of(17, 30),
            endTime = LocalTime.of(19, 0),
            location = "Meet at https://www.google.com/maps/place/Golden+Gate+Bridge/@37.8199,-122.4783,16z/data=!3m1!4b1!4m6!3m5!1s0x808586deffffffc3:0xcded139783705509!8m2!3d37.8199286!4d-122.4782551",
            platform = IntegrationPlatform.FACEBOOK,
            color = EventColor.FACEBOOK_BLUE
        )
        val extractedUrl = com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.extractGoogleMapsUrlFromEvent(mapsEvent)
        assertNotNull(extractedUrl)
        val parsedPlace = com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.parseGoogleMapsUrl(extractedUrl!!)
        assertNotNull(parsedPlace)
        assertEquals("Golden Gate Bridge", parsedPlace!!.placeLabel)
        assertEquals(37.8199, parsedPlace.latitude!!, 0.001)
        assertEquals(-122.4783, parsedPlace.longitude!!, 0.001)
        assertEquals(16, parsedPlace.zoom)

        // Verify Slippy Map tile projection & OSM tile URL
        val tile = com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.latLngToTileXY(37.8199, -122.4783, 15)
        assertEquals(15, tile.zoom)
        val tileUrl = com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.buildOsmTileUrl(tile.zoom, tile.tileX, tile.tileY)
        assertTrue(tileUrl.startsWith("https://tile.openstreetmap.org/15/"))

        // Verify short Google Maps link detection & geo: URI parsing
        assertTrue(com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.isShortGoogleMapsUrl("https://maps.app.goo.gl/AbCdEf12345"))
        val geoParsed = com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.parseGoogleMapsUrl("geo:40.7128,-74.0060?q=Battery+Park")
        assertNotNull(geoParsed)
        assertEquals("Battery Park", geoParsed!!.placeLabel)
        assertEquals(40.7128, geoParsed.latitude!!, 0.001)

        // 2. Threads SSO live Graph post parser & in-app web session extraction + calendar plumbing
        val threadsPostsJson = """
            {
              "username": "sunrise_creator",
              "data": [
                {
                  "id": "th-901",
                  "text": "Hosting a live Threads community meetup tomorrow at https://maps.google.com/?q=37.7955,-122.3937 #event",
                  "timestamp": "2026-12-08T18:00:00+0000",
                  "permalink": "https://www.threads.net/@sunrise_creator/post/th-901",
                  "username": "sunrise_creator"
                },
                {
                  "id": "th-902",
                  "text": "Just enjoying morning coffee today",
                  "timestamp": "2026-12-08T08:00:00+0000",
                  "username": "sunrise_creator"
                }
              ]
            }
        """.trimIndent()
        val parsedThreadsEvents = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseThreadsPostsAsEvents(threadsPostsJson, anchorDate)
        assertEquals(1, parsedThreadsEvents.size)
        assertEquals(IntegrationPlatform.THREADS, parsedThreadsEvents.first().platform)
        assertEquals("@sunrise_creator", parsedThreadsEvents.first().socialHandle)
        assertNotNull(com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.extractGoogleMapsUrlFromEvent(parsedThreadsEvents.first()))

        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        val syncedThreadsCount = vm.syncThreadsFromWebPayload(threadsPostsJson)
        assertEquals(1, syncedThreadsCount)
        assertTrue(vm.uiState.value.userProfile.connectedSsoProviders.contains(SsoProvider.THREADS))
        assertTrue(vm.uiState.value.socialAuthSessions.any { it.provider == SsoProvider.THREADS && it.accountHandle == "@sunrise_creator" && it.isConnected })

        // 3. Add FB Event directly to Calendar via URL (with Google Maps venue) & verify editor pre-selection
        val addedFb = vm.addFacebookEventFromUrl(
            eventUrl = "https://www.facebook.com/events/5544332211",
            titleHint = "Bay Area Vinyl & Rooftop Night",
            date = anchorDate,
            location = "https://www.google.com/maps/place/Ferry+Building/@37.7955,-122.3937,16z"
        )
        assertEquals(IntegrationPlatform.FACEBOOK, addedFb.platform)
        assertEquals("Bay Area Vinyl & Rooftop Night", addedFb.title)
        assertTrue(addedFb.tags.contains("#facebook-events"))
        assertEquals(addedFb.id, vm.uiState.value.inspectingEvent?.id)
        assertNotNull(com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.extractGoogleMapsUrlFromEvent(addedFb))

        vm.openCreateEvent(anchorDate, CreationEntryType.EVENT, initialPlatform = IntegrationPlatform.FACEBOOK)
        assertEquals(IntegrationPlatform.FACEBOOK, vm.uiState.value.editorInitialPlatform)
    }

    @Test
    fun instagramAndThreadsApiSync_darkMode_andOneClickAutoWeatherLocation_workEndToEnd() {
        // 1. Verify Instagram OAuth endpoints, scopes, 60-day token upgrade & refresh URLs
        val igScopes = RealOAuthLoginService.scopesFor(SsoProvider.INSTAGRAM)
        assertTrue(igScopes.contains("instagram_business_basic"))
        assertEquals("https://www.instagram.com/oauth/authorize", RealOAuthLoginService.authorizationEndpoint(SsoProvider.INSTAGRAM))
        val igReg = OAuthClientRegistration(
            provider = SsoProvider.INSTAGRAM,
            clientId = "ig-app-777",
            redirectUri = RealOAuthLoginService.DEFAULT_REDIRECT_URI,
            clientSecret = "ig-secret-999"
        )
        val igExchangeUrl = RealOAuthLoginService.buildLongLivedTokenExchangeUrl(igReg, "IG_SHORT_TOKEN")
        assertTrue(igExchangeUrl.contains("https://graph.instagram.com/access_token"))
        assertTrue(igExchangeUrl.contains("grant_type=ig_exchange_token"))
        val igRefreshUrl = RealOAuthLoginService.buildInstagramTokenRefreshUrl("IG_LONG_TOKEN")
        assertTrue(igRefreshUrl.contains("grant_type=ig_refresh_token"))

        // 2. Parse Instagram Graph media captions (with natural-language date/time + Google Maps link) into calendar events
        val igMediaJson = """
            {
              "username": "sunset_vinyl_club",
              "data": [
                {
                  "id": "ig-post-441",
                  "caption": "Join us for our Winter Vinyl Pop-Up Concert on Dec 22 at 7:30pm! Map: https://maps.google.com/?q=37.7749,-122.4194 #event",
                  "timestamp": "2026-12-15T14:00:00+0000",
                  "permalink": "https://www.instagram.com/p/ig-post-441/",
                  "username": "sunset_vinyl_club"
                },
                {
                  "id": "ig-post-442",
                  "caption": "Fresh espresso shot this morning",
                  "timestamp": "2026-12-15T09:00:00+0000",
                  "username": "sunset_vinyl_club"
                }
              ]
            }
        """.trimIndent()
        val parsedIgEvents = com.droid.sunrisecalendar.data.LiveCloudCalendarFetcher.parseInstagramMediaAsEvents(igMediaJson, anchorDate)
        assertEquals(1, parsedIgEvents.size)
        val igEvt = parsedIgEvents.first()
        assertEquals(LocalDate.of(2026, 12, 22), igEvt.date)
        assertEquals(LocalTime.of(19, 30), igEvt.startTime)
        assertEquals("@sunset_vinyl_club", igEvt.socialHandle)
        assertTrue(igEvt.tags.contains("#instagram"))
        assertNotNull(com.droid.sunrisecalendar.data.GoogleMapsLinkResolver.extractGoogleMapsUrlFromEvent(igEvt))

        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        val syncedIg = vm.syncInstagramFromWebPayload(igMediaJson)
        assertEquals(1, syncedIg)
        assertTrue(vm.uiState.value.userProfile.connectedSsoProviders.contains(SsoProvider.INSTAGRAM))
        assertTrue(vm.uiState.value.socialAuthSessions.any { it.provider == SsoProvider.INSTAGRAM && it.accountHandle == "@sunset_vinyl_club" })

        // 3. Dark Mode toggle & theme mode persistence in ViewModel/Repository
        assertEquals(com.droid.sunrisecalendar.model.AppThemeMode.SYSTEM, vm.uiState.value.appCustomization.themeMode)
        vm.setAppThemeMode(com.droid.sunrisecalendar.model.AppThemeMode.DARK)
        assertTrue(vm.uiState.value.appCustomization.isDarkModeEnabled)
        vm.toggleDarkMode()
        assertEquals(com.droid.sunrisecalendar.model.AppThemeMode.LIGHT, vm.uiState.value.appCustomization.themeMode)
        assertFalse(vm.uiState.value.appCustomization.isDarkModeEnabled)

        // 4. One-Click Auto Weather Location API parsers (IP geolocation, Nominatim reverse, Open-Meteo city search)
        val ipGeoJson = """{"city":"Austin","region_code":"TX","latitude":30.2672,"longitude":-97.7431,"timezone":{"id":"America/Chicago"}}"""
        val detectedIp = LiveWeatherService.parseIpLocationJson(ipGeoJson)
        assertNotNull(detectedIp)
        assertEquals("Austin, TX", detectedIp!!.locationName)
        assertEquals("America/Chicago", detectedIp.timeZoneId)
        assertEquals(30.2672, detectedIp.latitude, 0.001)

        val citySearchJson = """{"results":[{"name":"Seattle","admin1":"Washington","country_code":"US","latitude":47.6062,"longitude":-122.3321,"timezone":"America/Los_Angeles"}]}"""
        val searchedCity = LiveWeatherService.parseOpenMeteoGeocodingJson(citySearchJson)
        assertNotNull(searchedCity)
        assertEquals("Seattle, Washington", searchedCity!!.locationName)

        val weatherAfterAutoLocate = vm.applyDetectedWeatherLocation(detectedIp, allowNetwork = false)
        assertEquals("Austin, TX", weatherAfterAutoLocate.locationName)
        assertEquals("Austin, TX", vm.uiState.value.appCustomization.weatherLocationName)
        assertEquals("America/Chicago", vm.uiState.value.appCustomization.timeZoneId)
    }

    @Test
    fun pixelTypography_collapsibleSocialPanelAfterOnboarding_andWidgetThemeSizingWorkCorrectly() {
        // 1. Standard Android/Pixel system font mapping & complete Material 3 typography scale
        val pixelType = com.droid.sunrisecalendar.ui.theme.sunriseTypographyFor(AppFontFamily.DEFAULT_SANS)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, pixelType.titleLarge.fontFamily)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, pixelType.bodyMedium.fontFamily)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, pixelType.displayLarge.fontFamily)
        assertEquals("tnum", pixelType.labelMedium.fontFeatureSettings)

        // 2. Social integration panel auto-collapses after onboarding & toggles persistently
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        vm.setSocialIntegrationPanelExpanded(true)
        assertTrue(vm.uiState.value.isSocialIntegrationPanelExpanded)
        assertTrue(vm.uiState.value.appCustomization.showSocialIntegrationPanel)

        vm.completeOnboarding()
        assertFalse(vm.uiState.value.isSocialIntegrationPanelExpanded)
        assertFalse(vm.uiState.value.appCustomization.showSocialIntegrationPanel)
        assertFalse(repo.loadAppCustomization().showSocialIntegrationPanel)

        vm.toggleSocialIntegrationPanel()
        assertTrue(vm.uiState.value.isSocialIntegrationPanelExpanded)
        assertTrue(repo.loadAppCustomization().showSocialIntegrationPanel)

        vm.toggleSocialIntegrationPanel()
        assertFalse(vm.uiState.value.isSocialIntegrationPanelExpanded)

        // 3. Widget responsive row sizing for Pixel 10 Pro / foldables
        assertEquals(1, com.droid.sunrisecalendar.widget.SunriseWidgetProvider.resolveVisibleRowsForHeightDp(110))
        assertEquals(2, com.droid.sunrisecalendar.widget.SunriseWidgetProvider.resolveVisibleRowsForHeightDp(140))
        assertEquals(3, com.droid.sunrisecalendar.widget.SunriseWidgetProvider.resolveVisibleRowsForHeightDp(200))
    }

    @Test
    fun unifiedSettingsAndThemeMenu_andCollapsiblePerPlatformSocialEventsPanelWorkCorrectly() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        // 1. Unified Settings & Theming Menu: calling setDisplaySettingsOpen routes into the single main Settings menu
        vm.setDisplaySettingsOpen(true)
        assertTrue(vm.uiState.value.isSettingsMenuOpen)
        assertFalse(vm.uiState.value.isDisplaySettingsOpen)
        vm.setSettingsMenuOpen(false)
        assertFalse(vm.uiState.value.isSettingsMenuOpen)

        // 2. Per-platform social linking panel opens Facebook -> Threads -> collapses cleanly when not in use
        vm.completeOnboarding()
        assertFalse(vm.uiState.value.isSocialIntegrationPanelExpanded)
        assertNull(vm.uiState.value.activeSocialPanelProvider)

        vm.toggleActiveSocialPanelProvider(SsoProvider.FACEBOOK)
        assertTrue(vm.uiState.value.isSocialIntegrationPanelExpanded)
        assertEquals(SsoProvider.FACEBOOK, vm.uiState.value.activeSocialPanelProvider)

        vm.toggleActiveSocialPanelProvider(SsoProvider.THREADS)
        assertTrue(vm.uiState.value.isSocialIntegrationPanelExpanded)
        assertEquals(SsoProvider.THREADS, vm.uiState.value.activeSocialPanelProvider)

        // Tapping Threads again collapses the Threads detail card while keeping the panel controllable
        vm.toggleActiveSocialPanelProvider(SsoProvider.THREADS)
        assertNull(vm.uiState.value.activeSocialPanelProvider)

        // Collapsing the whole social linking panel also clears any active provider drawer
        vm.selectActiveSocialPanelProvider(SsoProvider.FACEBOOK)
        assertEquals(SsoProvider.FACEBOOK, vm.uiState.value.activeSocialPanelProvider)
        vm.setSocialIntegrationPanelExpanded(false)
        assertFalse(vm.uiState.value.isSocialIntegrationPanelExpanded)
        assertNull(vm.uiState.value.activeSocialPanelProvider)
    }

    @Test
    fun threePanelResizing_andInstagramLoginWithThreadsSsoFallbackWorkEndToEnd() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        // 1. Resize all 3 panels (Calendar View, Main Events View, Event Descriptor) + compact vertical heights & reset
        vm.resizeCalendarPanelBy(60f)
        assertEquals(360f, vm.uiState.value.appCustomization.calendarPanelWidthDp, 0.01f)
        vm.resizeEventDescriptorPanelBy(-45f)
        assertEquals(260f, vm.uiState.value.appCustomization.inspectorPanelWidthDp, 0.01f)
        vm.resizeMainEventsPanelBy(0.35f)
        assertEquals(1.35f, vm.uiState.value.appCustomization.mainEventsPanelWeight, 0.01f)
        vm.resizeCompactCalendarHeightBy(70f)
        assertEquals(270f, vm.uiState.value.appCustomization.compactCalendarHeightDp, 0.01f)
        vm.resizeCompactEventDescriptorBy(0.10f)
        assertEquals(0.88f, vm.uiState.value.appCustomization.compactEventDescriptorHeightFraction, 0.01f)

        // Clamping guards prevent invalid sizes
        vm.resizeCalendarPanelBy(1000f)
        assertEquals(480f, vm.uiState.value.appCustomization.calendarPanelWidthDp, 0.01f)
        vm.resetPanelSizes()
        assertEquals(300f, vm.uiState.value.appCustomization.calendarPanelWidthDp, 0.01f)
        assertEquals(305f, vm.uiState.value.appCustomization.inspectorPanelWidthDp, 0.01f)
        assertEquals(1.0f, vm.uiState.value.appCustomization.mainEventsPanelWeight, 0.01f)

        // 2. Fixed Instagram Business Login OAuth request (no PKCE code_challenge, includes enable_fb_login=0)
        val igReg = OAuthClientRegistration(
            provider = SsoProvider.INSTAGRAM,
            clientId = "ig-client-900",
            redirectUri = RealOAuthLoginService.DEFAULT_REDIRECT_URI,
            clientSecret = "ig-secret-900"
        )
        val igAuthReq = RealOAuthLoginService.buildAuthorizationRequest(igReg)
        assertTrue(igAuthReq.usesRealOAuth)
        assertTrue(igAuthReq.authorizationUrl.startsWith("https://www.instagram.com/oauth/authorize"))
        assertTrue(igAuthReq.authorizationUrl.contains("enable_fb_login=0"))
        assertFalse(igAuthReq.authorizationUrl.contains("code_challenge="))

        val igTokenBody = RealOAuthLoginService.buildTokenRequestBody(igReg, "IG_AUTH_CODE", "ignored-verifier")
        assertFalse(igTokenBody.contains("code_verifier="))
        assertTrue(igTokenBody.contains("client_secret=ig-secret-900"))

        // Supports Meta's nested data[0].access_token response wrapper
        val nestedToken = RealOAuthLoginService.parseTokenResponse(
            """{"data":[{"access_token":"IGQ_NESTED_TOKEN_777","user_id":"17841400001"}]}"""
        )
        assertTrue(nestedToken.isSuccess)
        assertEquals("IGQ_NESTED_TOKEN_777", nestedToken.accessToken)

        // 3. Automatic Threads SSO fallback when Instagram client ID is unconfigured but Threads OAuth is configured
        val unconfiguredIg = OAuthClientRegistration(SsoProvider.INSTAGRAM, "", RealOAuthLoginService.DEFAULT_REDIRECT_URI)
        val configuredThreads = OAuthClientRegistration(SsoProvider.THREADS, "threads-client-555", RealOAuthLoginService.DEFAULT_REDIRECT_URI)
        val fallbackReq = RealOAuthLoginService.buildInstagramWithThreadsFallbackRequest(unconfiguredIg, configuredThreads)
        assertEquals(SsoProvider.THREADS, fallbackReq.provider)
        assertTrue(fallbackReq.usesRealOAuth)
        assertTrue(fallbackReq.authorizationUrl.startsWith("https://threads.net/oauth/authorize"))

        // 4. In-App Instagram Login completed via Threads SSO fallback links BOTH Instagram & Threads sessions
        val igViaThreadsPayload = """
            {
              "username": "@pixel_creator",
              "viaThreadsSso": true,
              "sourceHost": "www.threads.net",
              "data": [
                {
                  "id": "ig-th-web-1",
                  "caption": "Instagram + Threads Live Meetup on Dec 24 at 6:00pm! #event",
                  "timestamp": "2026-12-17T10:00:00+0000",
                  "permalink": "https://www.threads.net/@pixel_creator/post/123",
                  "username": "@pixel_creator"
                }
              ]
            }
        """.trimIndent()
        val importedViaThreads = vm.syncInstagramFromWebPayload(igViaThreadsPayload)
        assertEquals(1, importedViaThreads)
        assertTrue(vm.uiState.value.userProfile.connectedSsoProviders.contains(SsoProvider.INSTAGRAM))
        assertTrue(vm.uiState.value.userProfile.connectedSsoProviders.contains(SsoProvider.THREADS))
        assertTrue(vm.uiState.value.socialAuthSessions.any { it.provider == SsoProvider.INSTAGRAM && it.authModeLabel.contains("Threads SSO") })
        assertTrue(vm.uiState.value.socialAuthSessions.any { it.provider == SsoProvider.THREADS && it.accountHandle == "@pixel_creator" })
    }

    @Test
    fun liveWeatherService_cachesLivePullsForOneHour_andPreservesLiveWeatherAcrossRefresh() {
        LiveWeatherService.clearLiveWeatherCache()
        assertEquals(3_600_000L, LiveWeatherService.HOURLY_REFRESH_INTERVAL_MS)

        val openMeteoJson = """
            {
              "current_units": {"temperature_2m": "°F", "weather_code": "wmo code"},
              "current": {"temperature_2m": 74.2, "relative_humidity_2m": 48, "wind_speed_10m": 6.4, "weather_code": 0},
              "daily": {"temperature_2m_max": [79.0], "temperature_2m_min": [61.0]}
            }
        """.trimIndent()
        val parsed = LiveWeatherService.parseFreeWeatherJson(
            json = openMeteoJson,
            date = anchorDate,
            locationName = "Austin, TX",
            latitude = 30.2672,
            longitude = -97.7431,
            useCelsius = false
        )
        assertTrue(parsed.isLiveSynced)
        assertTrue(parsed.summary.contains("74°F"))
        assertEquals(61, parsed.morningTempF)
        assertEquals(79, parsed.afternoonTempF)
        assertEquals(48, parsed.humidityPercent)

        val t0 = 1_700_000_000_000L
        assertTrue(LiveWeatherService.isWeatherRefreshDue(anchorDate, 30.2672, -97.7431, false, nowMs = t0))
        LiveWeatherService.cacheLiveWeather(parsed, useCelsius = false, fetchedAtEpochMs = t0)

        // Fresh within 1 hour -> refresh NOT due, and offline/recompute lookup returns cached live data
        assertFalse(LiveWeatherService.isWeatherRefreshDue(anchorDate, 30.2672, -97.7431, false, nowMs = t0 + 30L * 60L * 1000L))
        val cachedHit = LiveWeatherService.fetchLiveWeather(
            date = anchorDate,
            locationName = "Austin, TX",
            latitude = 30.2672,
            longitude = -97.7431,
            useCelsius = false,
            allowNetwork = false,
            nowMs = t0 + 30L * 60L * 1000L,
            referenceToday = anchorDate
        )
        assertTrue(cachedHit.isLiveSynced)
        assertTrue(cachedHit.summary.contains("74°F"))

        // After 1 hour -> refresh IS due again
        assertTrue(LiveWeatherService.isWeatherRefreshDue(anchorDate, 30.2672, -97.7431, false, nowMs = t0 + 61L * 60L * 1000L))

        // Applying live weather to ViewModel preserves it even after recomputeState()
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        vm.updateCustomWeatherLocation("Austin, TX", 30.2672, -97.7431, allowNetwork = false)
        vm.applyFetchedLiveWeather(parsed)
        vm.selectDate(anchorDate) // triggers recomputeState()
        assertTrue(vm.uiState.value.selectedDateWeather.isLiveSynced)
        assertTrue(vm.uiState.value.selectedDateWeather.summary.contains("74°F"))
        LiveWeatherService.clearLiveWeatherCache()
    }

    @Test
    fun shareService_buildsAppInviteScheduleTextAndNormalizesGoogleAndIcalUrls() {
        val invite = com.droid.sunrisecalendar.data.SunriseCalendarShareService.buildAppShareMessage("v2.15.0")
        assertTrue(invite.contains("Golden Calendar"))
        assertTrue(invite.contains("https://aeonzerox.github.io/Golden-Calendar/"))
        assertTrue(invite.contains("Golden-Calendar-release.apk"))

        assertEquals(
            "https://calendar.google.com/calendar/ical/team%40gmail.com/public/basic.ics",
            com.droid.sunrisecalendar.data.SunriseCalendarShareService.normalizeSharedCalendarUrl(
                "webcal://calendar.google.com/calendar/ical/team%40gmail.com/public/basic.ics"
            )
        )
        assertTrue(
            com.droid.sunrisecalendar.data.SunriseCalendarShareService.isGoogleCalendarIcalUrl(
                "webcal://calendar.google.com/calendar/ical/team%40gmail.com/public/basic.ics"
            )
        )
        assertEquals(
            "",
            com.droid.sunrisecalendar.data.SunriseCalendarShareService.normalizeSharedCalendarUrl("not a url")
        )

        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        val summaryText = com.droid.sunrisecalendar.data.SunriseCalendarShareService.buildUpcomingScheduleShareText(
            events = vm.uiState.value.visibleEvents,
            fromDate = anchorDate
        )
        assertTrue(summaryText.contains("Golden Calendar"))
        assertTrue(summaryText.contains("https://aeonzerox.github.io/Golden-Calendar/"))

        vm.setShareDialogOpen(true)
        assertTrue(vm.uiState.value.isShareDialogOpen)
        vm.setShareDialogOpen(false)
        assertFalse(vm.uiState.value.isShareDialogOpen)
    }

    @Test
    fun socialSsoPlumbing_browserFallback_loginConfirmation_andUnifiedMetaSsoWorkEndToEnd() {
        // 1. Callback URI validation & provider resolution across Facebook, Instagram, Threads & short scheme
        assertTrue(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.isSupportedSsoCallbackUri("com.droid.sunrisecalendar:/oauth2redirect?code=abc&state=xyz"))
        assertTrue(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.isSupportedSsoCallbackUri("com.droid.sunrisecalendar://sso/facebook?code=abc&state=xyz"))
        assertTrue(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.isSupportedSsoCallbackUri("com.droid.sunrisecalendar://sso/instagram?code=abc"))
        assertTrue(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.isSupportedSsoCallbackUri("com.droid.sunrisecalendar://sso/threads?code=abc"))
        assertTrue(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.isSupportedSsoCallbackUri("sunrise-sso://callback?provider=instagram&handle=@creator"))
        assertTrue(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.isSupportedSsoCallbackUri("fb123456://authorize?code=xyz"))
        assertFalse(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.isSupportedSsoCallbackUri("https://evil.example.com/phish"))

        assertEquals(
            SsoProvider.FACEBOOK,
            com.droid.sunrisecalendar.data.SocialSsoPlumbingService.resolveProviderFromCallbackUri("com.droid.sunrisecalendar://sso/facebook?code=1")
        )
        assertEquals(
            SsoProvider.INSTAGRAM,
            com.droid.sunrisecalendar.data.SocialSsoPlumbingService.resolveProviderFromCallbackUri("sunrise-sso://callback?provider=instagram")
        )
        assertEquals(
            SsoProvider.THREADS,
            com.droid.sunrisecalendar.data.SocialSsoPlumbingService.resolveProviderFromCallbackUri("com.droid.sunrisecalendar://sso/threads?code=1")
        )
        assertEquals(
            SsoProvider.FACEBOOK,
            com.droid.sunrisecalendar.data.SocialSsoPlumbingService.resolveProviderFromCallbackUri("fb998877://authorize?code=1")
        )

        // 2. External browser fallback URL builder (respects real OAuth, safe in-app URL, and rejects untrusted domains)
        val unconfiguredIg = OAuthClientRegistration(SsoProvider.INSTAGRAM, "", RealOAuthLoginService.DEFAULT_REDIRECT_URI)
        val configuredThreads = OAuthClientRegistration(SsoProvider.THREADS, "threads-client-99", RealOAuthLoginService.DEFAULT_REDIRECT_URI)
        val igWithThreadsFallback = com.droid.sunrisecalendar.data.SocialSsoPlumbingService.buildBrowserFallbackRequest(
            provider = SsoProvider.INSTAGRAM,
            registration = unconfiguredIg,
            threadsRegistration = configuredThreads
        )
        assertTrue(igWithThreadsFallback.usesRealOAuth)
        assertTrue(igWithThreadsFallback.authorizationUrl.startsWith("https://threads.net/oauth/authorize"))

        val fbPreservesSafeUrl = com.droid.sunrisecalendar.data.SocialSsoPlumbingService.buildBrowserFallbackRequest(
            provider = SsoProvider.FACEBOOK,
            registration = OAuthClientRegistration(SsoProvider.FACEBOOK, "", RealOAuthLoginService.DEFAULT_REDIRECT_URI),
            currentInAppUrl = "https://m.facebook.com/events"
        )
        assertFalse(fbPreservesSafeUrl.usesRealOAuth)
        assertEquals("https://m.facebook.com/events", fbPreservesSafeUrl.authorizationUrl)

        val fbRejectsUntrustedUrl = com.droid.sunrisecalendar.data.SocialSsoPlumbingService.buildBrowserFallbackRequest(
            provider = SsoProvider.FACEBOOK,
            registration = OAuthClientRegistration(SsoProvider.FACEBOOK, "", RealOAuthLoginService.DEFAULT_REDIRECT_URI),
            currentInAppUrl = "https://untrusted.example.com/login"
        )
        assertEquals(
            com.droid.sunrisecalendar.data.FacebookEventsCalendarExtractor.FACEBOOK_EVENTS_CALENDAR_URL,
            fbRejectsUntrustedUrl.authorizationUrl
        )

        // 3. Browser Handoff -> Login Success Confirmation Dialog state & persistence
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        vm.setPendingBrowserHandoff(
            com.droid.sunrisecalendar.model.BrowserLoginHandoff(
                provider = SsoProvider.INSTAGRAM,
                launchedUrl = "https://www.instagram.com/accounts/login/",
                usesRealOAuth = false,
                suggestedHandle = "@sunrise.creator"
            )
        )
        assertNotNull(vm.uiState.value.pendingBrowserHandoff)
        assertEquals(SsoProvider.INSTAGRAM, vm.uiState.value.pendingBrowserHandoff!!.provider)

        val browserSession = vm.completeBrowserHandoffLogin(SsoProvider.INSTAGRAM, "@sunrise.creator")
        assertTrue(browserSession.isConnected)
        assertEquals("@sunrise.creator", browserSession.accountHandle)
        assertTrue(browserSession.authModeLabel.contains("Browser SSO"))
        assertNull(vm.uiState.value.pendingBrowserHandoff)

        val confirmation = vm.uiState.value.loginSuccessConfirmation
        assertNotNull(confirmation)
        assertEquals(SsoProvider.INSTAGRAM, confirmation!!.provider)
        assertEquals("@sunrise.creator", confirmation.accountHandle)
        assertTrue(confirmation.viaExternalBrowser)

        vm.dismissSocialLoginConfirmation()
        assertNull(vm.uiState.value.loginSuccessConfirmation)

        // 4. Unified 1-Tap Meta Social SSO links Facebook + Instagram + Threads together & emits confirmation
        val metaSessions = vm.linkUnifiedMetaSocialSuite("@meta.sunrise", SsoProvider.FACEBOOK, viaExternalBrowser = false)
        assertEquals(3, metaSessions.size)
        assertTrue(vm.uiState.value.userProfile.connectedSsoProviders.containsAll(com.droid.sunrisecalendar.data.SocialSsoPlumbingService.META_SOCIAL_PROVIDERS))
        val metaConfirmation = vm.uiState.value.loginSuccessConfirmation
        assertNotNull(metaConfirmation)
        assertEquals(3, metaConfirmation!!.linkedProviders.size)
        assertTrue(
            com.droid.sunrisecalendar.data.SocialSsoPlumbingService.metaSocialConnectionSummary(vm.uiState.value.socialAuthSessions)
                .contains("All 3 Meta social apps connected")
        )
    }

    @Test
    fun wearOsCompanionSync_snapshotSerialization_watchActions_complicationsAndSettingsWorkEndToEnd() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        // 1. Serialize snapshot for Wear OS Companion (events + live weather + Wear OS settings)
        val state = vm.uiState.value
        val snapshotJson = com.droid.sunrisecalendar.data.WearOsCompanionSyncService.serializeSyncSnapshotJson(
            events = repo.rawEvents.value,
            weather = state.selectedDateWeather,
            appConfig = state.appCustomization,
            today = anchorDate
        )
        assertTrue(snapshotJson.contains("\"todayIso\":\"$anchorDate\""))
        assertTrue(snapshotJson.contains("\"complicationStyle\":\"WEATHER_AND_NEXT\""))
        assertTrue(snapshotJson.contains("\"events\":["))

        // 2. Complication text across all 3 Wear OS watch face styles
        com.droid.sunrisecalendar.model.WearComplicationStyle.entries.forEach { style ->
            vm.setWearComplicationStyle(style)
            val (shortText, longText) = com.droid.sunrisecalendar.data.WearOsCompanionSyncService.buildWatchFaceComplicationText(
                events = repo.rawEvents.value,
                weather = state.selectedDateWeather,
                appConfig = vm.uiState.value.appCustomization,
                today = anchorDate,
                nowTime = LocalTime.of(8, 0)
            )
            assertTrue(shortText.isNotBlank())
            assertTrue(longText.isNotBlank())
        }

        // 3. Parse & apply watch-originated RSVP, Task Toggle, and Quick-Add Event commands to repository
        val firstEvent = repo.rawEvents.value.first { it.platform != IntegrationPlatform.TASKS }
        val rsvpCmd = com.droid.sunrisecalendar.data.WearOsCompanionSyncService.parseWearActionPayload(
            com.droid.sunrisecalendar.data.WearOsCompanionSyncService.PATH_ACTION_RSVP,
            """{"eventId":"${firstEvent.id}","rsvp":"MAYBE"}"""
        )
        val rsvpMsg = com.droid.sunrisecalendar.data.WearOsCompanionSyncService.applyWearActionToRepository(repo, rsvpCmd, anchorDate)
        assertTrue(rsvpMsg.contains("Maybe"))
        assertEquals(RsvpStatus.MAYBE, repo.rawEvents.value.first { it.id == firstEvent.id }.rsvpStatus)

        val firstTask = repo.rawEvents.value.first { it.platform == IntegrationPlatform.TASKS }
        val wasCompleted = firstTask.isCompleted
        val taskCmd = com.droid.sunrisecalendar.data.WearOsCompanionSyncService.parseWearActionPayload(
            com.droid.sunrisecalendar.data.WearOsCompanionSyncService.PATH_ACTION_TOGGLE_TASK,
            """{"eventId":"${firstTask.id}"}"""
        )
        com.droid.sunrisecalendar.data.WearOsCompanionSyncService.applyWearActionToRepository(repo, taskCmd, anchorDate)
        assertEquals(!wasCompleted, repo.rawEvents.value.first { it.id == firstTask.id }.isCompleted)

        val quickCmd = com.droid.sunrisecalendar.data.WearOsCompanionSyncService.parseWearActionPayload(
            com.droid.sunrisecalendar.data.WearOsCompanionSyncService.PATH_ACTION_QUICK_EVENT,
            """{"title":"Walk the dog","durationMinutes":30}"""
        )
        val quickMsg = com.droid.sunrisecalendar.data.WearOsCompanionSyncService.applyWearActionToRepository(
            repo,
            quickCmd,
            anchorDate,
            LocalTime.of(15, 0)
        )
        assertTrue(quickMsg.contains("Walk the dog"))
        assertTrue(repo.rawEvents.value.any { it.title == "Walk the dog" && "#wearos" in it.tags })

        // 4. Wear OS companion dialog & preference toggles
        vm.setWearOsDialogOpen(true)
        assertTrue(vm.uiState.value.isWearOsDialogOpen)
        vm.toggleWearSyncEnabled()
        assertFalse(vm.uiState.value.appCustomization.wearSyncEnabled)
        vm.toggleWearShowWeatherOnTile()
        assertFalse(vm.uiState.value.appCustomization.wearShowWeatherOnTile)
        vm.toggleWearHapticReminders()
        assertFalse(vm.uiState.value.appCustomization.wearHapticReminders)
        vm.toggleWearQuickActionsEnabled()
        assertFalse(vm.uiState.value.appCustomization.wearQuickActionsEnabled)
        vm.setWearOsDialogOpen(false)
        assertFalse(vm.uiState.value.isWearOsDialogOpen)
    }

    @Test
    fun collapsiblePanelsMenu_andFoldableThirdPanelPlacement_resolveAndPersistCleanly() {
        // 1. Pixel Fold / Smaller Foldable (740dp -> FOLDABLE_DUAL_PANE) can dock 3rd panel anywhere on screen
        assertEquals(
            com.droid.sunrisecalendar.model.ThirdPanelPlacement.HIDDEN,
            CalendarDateUtils.resolveThirdPanelPlacement(
                adaptiveLayoutMode = AdaptiveLayoutMode.FOLDABLE_DUAL_PANE,
                windowWidthDp = 740,
                layoutOverrideMode = com.droid.sunrisecalendar.model.LayoutOverrideMode.AUTO_DETECT,
                requestedPlacement = com.droid.sunrisecalendar.model.ThirdPanelPlacement.AUTO
            )
        )
        assertEquals(
            com.droid.sunrisecalendar.model.ThirdPanelPlacement.BOTTOM_DOCK,
            CalendarDateUtils.resolveThirdPanelPlacement(
                adaptiveLayoutMode = AdaptiveLayoutMode.FOLDABLE_DUAL_PANE,
                windowWidthDp = 740,
                layoutOverrideMode = com.droid.sunrisecalendar.model.LayoutOverrideMode.AUTO_DETECT,
                requestedPlacement = com.droid.sunrisecalendar.model.ThirdPanelPlacement.BOTTOM_DOCK
            )
        )
        assertEquals(
            com.droid.sunrisecalendar.model.ThirdPanelPlacement.LEFT_UNDER_CALENDAR,
            CalendarDateUtils.resolveThirdPanelPlacement(
                adaptiveLayoutMode = AdaptiveLayoutMode.FOLDABLE_DUAL_PANE,
                windowWidthDp = 740,
                layoutOverrideMode = com.droid.sunrisecalendar.model.LayoutOverrideMode.AUTO_DETECT,
                requestedPlacement = com.droid.sunrisecalendar.model.ThirdPanelPlacement.LEFT_UNDER_CALENDAR
            )
        )
        assertEquals(
            com.droid.sunrisecalendar.model.ThirdPanelPlacement.RIGHT_SIDE,
            CalendarDateUtils.resolveThirdPanelPlacement(
                adaptiveLayoutMode = AdaptiveLayoutMode.FOLDABLE_DUAL_PANE,
                windowWidthDp = 740,
                layoutOverrideMode = com.droid.sunrisecalendar.model.LayoutOverrideMode.AUTO_DETECT,
                requestedPlacement = com.droid.sunrisecalendar.model.ThirdPanelPlacement.RIGHT_SIDE
            )
        )
        // Compact phone gracefully adapts RIGHT_SIDE / LEFT_UNDER_CALENDAR to BOTTOM_DOCK
        assertEquals(
            com.droid.sunrisecalendar.model.ThirdPanelPlacement.BOTTOM_DOCK,
            CalendarDateUtils.resolveThirdPanelPlacement(
                adaptiveLayoutMode = AdaptiveLayoutMode.COMPACT,
                windowWidthDp = 412,
                layoutOverrideMode = com.droid.sunrisecalendar.model.LayoutOverrideMode.AUTO_DETECT,
                requestedPlacement = com.droid.sunrisecalendar.model.ThirdPanelPlacement.RIGHT_SIDE
            )
        )

        // 2. Collapsible Panels menu & 3rd panel placement/height state in CalendarViewModel
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        assertFalse(vm.uiState.value.appCustomization.showPanelsControlMenu)
        vm.togglePanelsControlMenu()
        assertTrue(vm.uiState.value.appCustomization.showPanelsControlMenu)
        vm.setThirdPanelPlacement(com.droid.sunrisecalendar.model.ThirdPanelPlacement.BOTTOM_DOCK)
        assertEquals(
            com.droid.sunrisecalendar.model.ThirdPanelPlacement.BOTTOM_DOCK,
            vm.uiState.value.appCustomization.thirdPanelPlacement
        )
        vm.resizeThirdPanelBottomBy(40f)
        assertEquals(260f, vm.uiState.value.appCustomization.thirdPanelBottomHeightDp, 0.01f)
        vm.resetPanelSizes()
        assertEquals(220f, vm.uiState.value.appCustomization.thirdPanelBottomHeightDp, 0.01f)
        vm.setPanelsControlMenuExpanded(false)
        assertFalse(vm.uiState.value.appCustomization.showPanelsControlMenu)
    }

    @Test
    fun externalEventLinkLauncher_resolvesFacebookThreadsInstagramAndMeetingLinksCleanly() {
        val fbBareHandleEvent = CalendarEvent(
            id = "fb-1",
            title = "Sunset Vinyl & Espresso Social",
            date = anchorDate,
            startTime = LocalTime.of(18, 30),
            endTime = LocalTime.of(20, 30),
            platform = IntegrationPlatform.FACEBOOK,
            socialHandle = "fb.com/events/sunset-vinyl"
        )
        val fbLink = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(fbBareHandleEvent)
        assertEquals("https://fb.com/events/sunset-vinyl", fbLink.url)
        assertEquals("Open in Facebook", fbLink.actionLabel)
        assertEquals("com.facebook.katana", fbLink.preferredPackage)

        val fbNumericIdEvent = CalendarEvent(
            id = "fb_evt_99887766",
            title = "Rooftop Concert",
            date = anchorDate,
            startTime = LocalTime.of(19, 0),
            endTime = LocalTime.of(21, 0),
            platform = IntegrationPlatform.FACEBOOK
        )
        val fbIdLink = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(fbNumericIdEvent)
        assertEquals("https://www.facebook.com/events/99887766/", fbIdLink.url)
        assertEquals("Open in Facebook", fbIdLink.actionLabel)

        val threadsEvent = CalendarEvent(
            id = "th-1",
            title = "Threads Live: Mobile Craft",
            date = anchorDate,
            startTime = LocalTime.of(11, 30),
            endTime = LocalTime.of(12, 30),
            platform = IntegrationPlatform.THREADS,
            socialHandle = "@creator",
            meetingUrl = "threads.net/@creator/live"
        )
        val threadsLink = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(threadsEvent)
        assertEquals("https://threads.net/@creator/live", threadsLink.url)
        assertEquals("Open in Threads", threadsLink.actionLabel)
        assertEquals("com.instagram.barcelona", threadsLink.preferredPackage)

        val igEvent = CalendarEvent(
            id = "ig-1",
            title = "Instagram Pop-Up Showcase",
            date = anchorDate,
            startTime = LocalTime.of(16, 0),
            endTime = LocalTime.of(17, 0),
            platform = IntegrationPlatform.THREADS,
            socialHandle = "@maya.creates",
            tags = listOf("#instagram")
        )
        val igLink = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(igEvent)
        assertEquals("https://www.instagram.com/maya.creates/", igLink.url)
        assertEquals("Open in Instagram", igLink.actionLabel)
        assertEquals("com.instagram.android", igLink.preferredPackage)

        val meetEvent = CalendarEvent(
            id = "gc-1",
            title = "Morning Standup",
            date = anchorDate,
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(9, 30),
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            meetingUrl = "meet.google.com/sun-morn-sync"
        )
        val meetLink = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(meetEvent)
        assertEquals("https://meet.google.com/sun-morn-sync", meetLink.url)
        assertEquals("Join Google Meet", meetLink.actionLabel)

        val providerDest = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveProviderDestination(
            provider = SsoProvider.THREADS,
            accountHandle = "@sunrise_dev"
        )
        assertEquals("https://www.threads.net/@sunrise_dev", providerDest.url)
        assertEquals("Open Threads", providerDest.actionLabel)

        // Verify widget '+' flow opens Create Event editor cleanly even if onboarding wasn't dismissed yet
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        val targetDate = anchorDate.plusDays(2)
        vm.openCreateEventFromWidget(targetDate)
        assertTrue(vm.uiState.value.hasCompletedOnboarding)
        assertFalse(vm.uiState.value.isOnboardingVisible)
        assertFalse(vm.uiState.value.isSplashVisible)
        assertTrue(vm.uiState.value.isEventEditorOpen)
        assertEquals(targetDate, vm.uiState.value.selectedDate)

        val firstEvent = repo.rawEvents.value.first()
        vm.openEventFromWidget(firstEvent.id, anchorDate)
        assertFalse(vm.uiState.value.isEventEditorOpen)
        assertEquals(firstEvent.id, vm.uiState.value.inspectingEvent?.id?.substringBefore("_"))
    }

    @Test
    fun hashtagThemePaletteResolver_guaranteesLegibleContrastAcrossAllModesAndColors_andScaleSliderSyncs() {
        val allAccentHexes = com.droid.sunrisecalendar.model.EventColor.entries.map { it.hex } +
            AppThemeAccent.entries.map { it.primaryHex }

        val modeMatrix = listOf(
            Triple(com.droid.sunrisecalendar.model.AppThemeMode.LIGHT, false, false),
            Triple(com.droid.sunrisecalendar.model.AppThemeMode.DARK, false, true),
            Triple(com.droid.sunrisecalendar.model.AppThemeMode.SYSTEM, false, false),
            Triple(com.droid.sunrisecalendar.model.AppThemeMode.SYSTEM, true, true)
        )

        allAccentHexes.forEach { hex ->
            modeMatrix.forEach { (mode, systemDark, expectDarkSurface) ->
                val unselected = com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.resolve(
                    accentHex = hex,
                    themeMode = mode,
                    systemIsDark = systemDark,
                    isSelected = false
                )
                assertEquals(expectDarkSurface, unselected.isDarkSurface)
                assertTrue(
                    "Unselected hashtag contrast too low (${unselected.contrastRatio}) for 0x${hex.toString(16)} in $mode (sysDark=$systemDark)",
                    unselected.contrastRatio >= 5.5
                )
                val containerLum = com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.relativeLuminance(unselected.containerHex)
                if (expectDarkSurface) {
                    assertTrue("Dark mode hashtag container should be dark (lum=$containerLum)", containerLum < 0.25)
                } else {
                    assertTrue("Light mode hashtag container should be light (lum=$containerLum)", containerLum > 0.65)
                }

                val selected = com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.resolve(
                    accentHex = hex,
                    themeMode = mode,
                    systemIsDark = systemDark,
                    isSelected = true
                )
                assertTrue(
                    "Selected hashtag contrast too low (${selected.contrastRatio}) for 0x${hex.toString(16)} in $mode",
                    selected.contrastRatio >= 4.5
                )
            }
        }

        // Verify continuous UI Scale Slider clamping, snapping, and preset sync
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        assertEquals(1.00f, vm.uiState.value.appCustomization.uiScaleFactor, 0.001f)
        vm.setUiScaleFactor(1.18f)
        assertEquals(1.18f, vm.uiState.value.appCustomization.uiScaleFactor, 0.001f)
        vm.setUiScaleFactor(2.50f) // Clamps to MAX_SCALE_FACTOR (1.40f)
        assertEquals(UiScalePreset.MAX_SCALE_FACTOR, vm.uiState.value.appCustomization.uiScaleFactor, 0.001f)
        vm.setUiScaleFactor(0.40f) // Clamps to MIN_SCALE_FACTOR (0.75f)
        assertEquals(UiScalePreset.MIN_SCALE_FACTOR, vm.uiState.value.appCustomization.uiScaleFactor, 0.001f)
        vm.setUiScalePreset(UiScalePreset.COMFORTABLE_110)
        assertEquals(1.10f, vm.uiState.value.appCustomization.uiScaleFactor, 0.001f)
    }

    @Test
    fun purgeAllConnectedAccounts_clearsSessionsTokensAndProfileWhilePreservingDisplaySettings() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        // Connect multiple accounts & set custom display scale/theme
        vm.setAppThemeMode(com.droid.sunrisecalendar.model.AppThemeMode.DARK)
        vm.setUiScaleFactor(1.15f)
        vm.loginAndSyncGoogleAccount("alex@gmail.com", "google-token")
        vm.loginAndSyncMicrosoftAccount("alex@outlook.com", "msft-token")
        vm.authenticateSocialMediaAccount(SsoProvider.FACEBOOK, "alex.fb")
        vm.authenticateSocialMediaAccount(SsoProvider.THREADS, "@alex_threads")
        vm.registerPasskeyForSso(SsoProvider.GOOGLE)

        assertTrue(vm.uiState.value.googleSyncSummary.isGoogleLoggedIn)
        assertTrue(vm.uiState.value.microsoftSyncSummary.isMicrosoftLoggedIn)
        assertTrue(vm.uiState.value.socialAuthSessions.any { it.isConnected })
        assertTrue(vm.uiState.value.passkeyCredentials.isNotEmpty())

        // Execute purge
        vm.purgeAllConnectedAccounts()

        assertFalse(vm.uiState.value.userProfile.isLoggedIn)
        assertTrue(vm.uiState.value.userProfile.connectedSsoProviders.isEmpty())
        assertFalse(vm.uiState.value.googleSyncSummary.isGoogleLoggedIn)
        assertFalse(vm.uiState.value.microsoftSyncSummary.isMicrosoftLoggedIn)
        assertTrue(vm.uiState.value.socialAuthSessions.none { it.isConnected })
        assertTrue(vm.uiState.value.passkeyCredentials.isEmpty())
        // Display scale and Dark Mode preferences stay intact!
        assertEquals(com.droid.sunrisecalendar.model.AppThemeMode.DARK, vm.uiState.value.appCustomization.themeMode)
        assertEquals(1.15f, vm.uiState.value.appCustomization.uiScaleFactor, 0.001f)

        // Verify Dark Mode typography tokens exceed WCAG AAA/AA contrast (>= 7:1 on dark surfaces)
        assertTrue(com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.contrastRatio(0xFFF8FAFCL, 0xFF101318L) >= 15.0)
        assertTrue(com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.contrastRatio(0xFFF8FAFCL, 0xFF171B22L) >= 14.0)
        assertTrue(com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.contrastRatio(0xFFCBD5E1L, 0xFF171B22L) >= 10.0)
        assertTrue(com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.contrastRatio(0xFFCBD5E1L, 0xFF232A35L) >= 8.0)
        assertTrue(com.droid.sunrisecalendar.model.HashtagThemePaletteResolver.contrastRatio(0xFFFFEDE8L, 0xFF33211DL) >= 11.0)
    }

    @Test
    fun ssoProviderCategorization_separatesSocialAndLegacyNonSocialLogins() {
        assertEquals(
            listOf(SsoProvider.FACEBOOK, SsoProvider.INSTAGRAM, SsoProvider.THREADS),
            SsoProvider.socialProviders
        )
        assertEquals(
            listOf(SsoProvider.GOOGLE, SsoProvider.MICROSOFT),
            SsoProvider.nonSocialLegacyProviders
        )
        assertTrue(SsoProvider.FACEBOOK.isSocialLogin)
        assertTrue(SsoProvider.INSTAGRAM.isSocialLogin)
        assertTrue(SsoProvider.THREADS.isSocialLogin)
        assertFalse(SsoProvider.GOOGLE.isSocialLogin)
        assertFalse(SsoProvider.MICROSOFT.isSocialLogin)
        assertEquals(
            SsoProvider.entries.toSet(),
            (SsoProvider.socialProviders + SsoProvider.nonSocialLegacyProviders).toSet()
        )
    }

    @Test
    fun githubIssueTrackerService_buildsPrefilledBugAndFeatureUrlsWithSafeDiagnostics() {
        val diag = com.droid.sunrisecalendar.data.FeedbackDiagnostics(
            appVersion = "2.14.0",
            androidVersion = "Android 16 (API 36)",
            deviceModel = "Google Pixel 10 Pro",
            layoutMode = "Phone (Single Pane)",
            themeMode = "Dark",
            uiScalePercent = 110
        )

        val bugUrl = com.droid.sunrisecalendar.data.GitHubIssueTrackerService.buildNewIssueUrl(
            type = com.droid.sunrisecalendar.data.FeedbackReportType.BUG_REPORT,
            title = "Widget does not refresh after theme switch",
            description = "Switching to Dark Mode left widget header light.",
            extraDetails = "1. Open Settings\n2. Toggle Dark Mode",
            includeDiagnostics = true,
            diagnostics = diag
        )
        assertTrue(bugUrl.startsWith("https://github.com/AeonZeroX/Golden-Calendar/issues/new?"))
        assertTrue(bugUrl.contains("labels=bug"))
        assertTrue(bugUrl.contains("%5BBug%5D%20Widget%20does%20not%20refresh"))
        assertTrue(bugUrl.contains("Steps%20to%20Reproduce"))
        assertTrue(bugUrl.contains("Golden%20Calendar%20v2.14.0"))
        assertTrue(bugUrl.contains("Google%20Pixel%2010%20Pro"))

        val featureBody = com.droid.sunrisecalendar.data.GitHubIssueTrackerService.buildIssueBodyMarkdown(
            type = com.droid.sunrisecalendar.data.FeedbackReportType.FEATURE_REQUEST,
            description = "Add custom per-calendar snooze defaults.",
            extraDetails = "Helpful for work vs personal alerts.",
            includeDiagnostics = false,
            diagnostics = diag
        )
        assertTrue(featureBody.contains("## Feature Request"))
        assertTrue(featureBody.contains("### Use Case & Expected Benefit"))
        assertFalse(featureBody.contains("Environment (Auto-Filled"))

        val featureUrl = com.droid.sunrisecalendar.data.GitHubIssueTrackerService.buildNewIssueUrl(
            type = com.droid.sunrisecalendar.data.FeedbackReportType.FEATURE_REQUEST,
            title = "[Feature] Custom snooze intervals",
            description = "Allow 5m, 15m, 30m snooze presets.",
            includeDiagnostics = false
        )
        assertTrue(featureUrl.contains("labels=enhancement"))
        assertFalse(featureUrl.contains("%5BFeature%5D%20%5BFeature%5D"))
    }

    @Test
    fun jumpToToday_syncsSelectedDateMiniMonthWeekDayAgendaAndIncrementsNavigationNonce() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        // Move far away (different month & week) across all views
        val distantDate = anchorDate.plusMonths(2).withDayOfMonth(10)
        vm.selectDate(distantDate)
        assertEquals(distantDate, vm.uiState.value.selectedDate)
        assertTrue(vm.uiState.value.monthGridDates.contains(distantDate))
        assertFalse(vm.uiState.value.weekDates.contains(anchorDate))
        val nonceBeforeJump = vm.uiState.value.dateNavigationNonce

        // Clicking Today moves selectedDate, mini calendar month grid, week dates, and bumps navigation nonce
        CalendarViewMode.entries.filter { it != CalendarViewMode.WIDGET_PREVIEW }.forEach { mode ->
            vm.setViewMode(mode)
            vm.selectDate(distantDate)
            val beforeNonce = vm.uiState.value.dateNavigationNonce
            vm.jumpToToday()
            assertEquals(anchorDate, vm.uiState.value.selectedDate)
            assertTrue(vm.uiState.value.monthGridDates.contains(anchorDate))
            assertTrue(vm.uiState.value.weekDates.contains(anchorDate))
            assertTrue(vm.uiState.value.dateNavigationNonce > beforeNonce)
        }

        // Clicking Today even when ALREADY on today still increments dateNavigationNonce to re-center scrolled lists
        val nonceOnToday = vm.uiState.value.dateNavigationNonce
        vm.jumpToToday()
        assertEquals(anchorDate, vm.uiState.value.selectedDate)
        assertTrue(vm.uiState.value.dateNavigationNonce > nonceOnToday)
        assertTrue(vm.uiState.value.dateNavigationNonce > nonceBeforeJump)
    }

    @Test
    fun primaryAccountDisplay_prioritizesGoogleGmail_andPasskeyEcosystemsHaveFirstTimeSteps() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        // Fresh install without email shows sign-in prompt
        val initialDisplay = vm.uiState.value.primaryAccountDisplay
        assertFalse(initialDisplay.hasAccount)
        assertEquals("", initialDisplay.email)

        // Connecting Microsoft 365 shows Microsoft email when Google is not yet linked
        vm.loginAndSyncMicrosoftAccount("work.user@outlook.com", "ms-token")
        val msDisplay = vm.uiState.value.primaryAccountDisplay
        assertTrue(msDisplay.hasAccount)
        assertEquals("work.user@outlook.com", msDisplay.email)
        assertEquals("Microsoft 365", msDisplay.providerBadge)
        assertFalse(msDisplay.isGoogleGmail)

        // Connecting Google / Gmail prioritizes the Gmail address under the top sidebar link
        vm.loginAndSyncGoogleAccount("aeon.calendar@gmail.com", "google-token")
        val googleDisplay = vm.uiState.value.primaryAccountDisplay
        assertTrue(googleDisplay.hasAccount)
        assertEquals("aeon.calendar@gmail.com", googleDisplay.email)
        assertEquals("Google · Gmail", googleDisplay.providerBadge)
        assertTrue(googleDisplay.isGoogleGmail)

        // All 3 Passkey ecosystems (Google, 1Password, Apple) expose 4 first-time user steps
        com.droid.sunrisecalendar.data.PasskeyProviderSystem.entries.forEach { system ->
            assertEquals(4, system.firstTimeSteps.size)
            assertTrue(system.tagline.isNotBlank())
            assertTrue(system.transportHint.isNotBlank())
        }

        // Recording a Credential Manager passkey enrollment persists it to state & profile
        val cred = com.droid.sunrisecalendar.model.PasskeyCredential(
            credentialId = "webauthn-google-1234",
            providerOrAccount = "Google Passkeys (aeon.calendar@gmail.com)",
            rpId = com.droid.sunrisecalendar.data.PasskeyCredentialManagerService.DEFAULT_RP_ID,
            publicKeyFingerprint = "WEBAUTHN-GOOGLE:AABBCC:platform",
            createdAtLabel = "Verified via Google Passkeys (Android Credential Manager ✓)"
        )
        vm.recordSystemPasskeyResult(
            com.droid.sunrisecalendar.data.PasskeyOperationResult(
                outcome = com.droid.sunrisecalendar.data.PasskeyOperationOutcome.VERIFIED_SYSTEM_CREDENTIAL_MANAGER,
                providerSystem = com.droid.sunrisecalendar.data.PasskeyProviderSystem.GOOGLE_PASSKEY,
                credential = cred,
                statusMessage = "Google Passkeys created & verified via Android Credential Manager ✓"
            )
        )
        assertTrue(vm.uiState.value.userProfile.hasPrimaryPasskey)
        assertTrue(vm.uiState.value.passkeyCredentials.any { it.credentialId == "webauthn-google-1234" })
        assertTrue(vm.uiState.value.lastPasskeyStatusMessage.contains("Google Passkeys"))
    }

    @Test
    fun sevenDayWeatherForecastWindow_andUserProfileCustomizationWorkAccurately() {
        // 1. Strict 7-day forecast horizon: days 0..6 available, day 7+ and past dates unavailable
        assertTrue(com.droid.sunrisecalendar.data.LiveWeatherService.isWithinSevenDayForecastWindow(anchorDate, anchorDate))
        assertTrue(com.droid.sunrisecalendar.data.LiveWeatherService.isWithinSevenDayForecastWindow(anchorDate.plusDays(6), anchorDate))
        assertFalse(com.droid.sunrisecalendar.data.LiveWeatherService.isWithinSevenDayForecastWindow(anchorDate.plusDays(7), anchorDate))
        assertFalse(com.droid.sunrisecalendar.data.LiveWeatherService.isWithinSevenDayForecastWindow(anchorDate.minusDays(1), anchorDate))

        val beyondWeather = com.droid.sunrisecalendar.data.LiveWeatherService.fetchLiveWeather(
            date = anchorDate.plusDays(12),
            locationName = "San Francisco, CA",
            latitude = 37.7749,
            longitude = -122.4194,
            allowNetwork = false,
            referenceToday = anchorDate
        )
        assertFalse(beyondWeather.isForecastAvailable)
        assertTrue(beyondWeather.summary.contains("7 days"))
        assertTrue(beyondWeather.forecastHorizonNote.contains("7 days"))

        // 2. ViewModel user profile customization updates profile picture preset, bio, phone, location & sidebar email
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        vm.updateUserProfileDetails(
            displayName = "Aeon Zero",
            username = "@aeonzerox",
            email = "aeon.zero@gmail.com",
            bio = "Golden Calendar Architect",
            phoneNumber = "+1-555-0199",
            location = "San Francisco, CA",
            avatarUri = "",
            avatarPreset = "INITIALS_BLUE"
        )
        val profile = vm.uiState.value.userProfile
        assertEquals("Aeon Zero", profile.displayName)
        assertEquals("aeonzerox", profile.username)
        assertEquals("aeon.zero@gmail.com", profile.email)
        assertEquals("Golden Calendar Architect", profile.bio)
        assertEquals("AZ", profile.initials)
        assertEquals("INITIALS_BLUE", profile.avatarPreset)
        assertEquals("aeon.zero@gmail.com", vm.uiState.value.primaryAccountDisplay.email)
        assertTrue(vm.uiState.value.primaryAccountDisplay.isGoogleGmail)

        // Selecting a date beyond 7 days updates selectedDateWeather to unavailable rather than fabricating temps
        vm.selectDate(anchorDate.plusDays(10))
        assertFalse(vm.uiState.value.selectedDateWeather.isForecastAvailable)
        vm.jumpToToday()
        assertTrue(vm.uiState.value.selectedDateWeather.isForecastAvailable)

        // 3. ZIP code lookup parser & day-to-day calendar weather sync toggle
        val zipSample = """{"post code":"78701","country":"United States","places":[{"place name":"Austin","longitude":"-97.7431","state":"Texas","state abbreviation":"TX","latitude":"30.2672"}]}"""
        val parsedZip = com.droid.sunrisecalendar.data.LiveWeatherService.parseZippopotamJson(zipSample, "78701")
        assertNotNull(parsedZip)
        assertEquals("Austin, TX (78701)", parsedZip!!.locationName)
        assertEquals(30.2672, parsedZip.latitude, 0.001)
        assertEquals(-97.7431, parsedZip.longitude, 0.001)

        vm.updateCustomWeatherLocation(parsedZip.locationName, parsedZip.latitude, parsedZip.longitude, allowNetwork = false)
        assertEquals("78701", vm.uiState.value.appCustomization.weatherZipCode)
        assertTrue(vm.uiState.value.appCustomization.syncDayToDayCalendarWeather)
        vm.toggleSyncDayToDayCalendarWeather()
        assertFalse(vm.uiState.value.appCustomization.syncDayToDayCalendarWeather)
        vm.toggleSyncDayToDayCalendarWeather()
        assertTrue(vm.uiState.value.appCustomization.syncDayToDayCalendarWeather)
    }

    @Test
    fun defaultCalendarIntents_parseAndroidCalendarActions_andKeepCalendarLinksInApp() {
        val svc = com.droid.sunrisecalendar.data.DefaultCalendarIntentService
        val utc = java.time.ZoneId.of("UTC")
        val millis = java.time.LocalDateTime.of(2026, 12, 24, 15, 30).atZone(utc).toInstant().toEpochMilli()
        val endMillis = java.time.LocalDateTime.of(2026, 12, 24, 17, 0).atZone(utc).toInstant().toEpochMilli()

        // 1. CATEGORY_APP_CALENDAR launch -> open app
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenApp,
            svc.parse("android.intent.action.MAIN", null, null, setOf("android.intent.category.APP_CALENDAR"), today = anchorDate, zone = utc)
        )

        // 2. content://com.android.calendar/time/<millis> -> open that date
        val timeReq = svc.parse("android.intent.action.VIEW", "content://com.android.calendar/time/$millis", null, today = anchorDate, zone = utc)
        assertEquals(com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenDate(LocalDate.of(2026, 12, 24)), timeReq)

        // 3. ACTION_INSERT with CalendarContract extras -> prefilled new event
        val insertReq = svc.parse(
            action = "android.intent.action.INSERT",
            dataUri = "content://com.android.calendar/events",
            mimeType = "vnd.android.cursor.dir/event",
            extraTitle = "Holiday Dinner",
            extraLocation = "Ferry Building",
            extraBeginMillis = millis,
            extraEndMillis = endMillis,
            today = anchorDate,
            zone = utc
        ) as com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.InsertEvent
        assertEquals("Holiday Dinner", insertReq.prefill.title)
        assertEquals("Ferry Building", insertReq.prefill.location)
        assertEquals(LocalDate.of(2026, 12, 24), insertReq.prefill.date)
        assertEquals(LocalTime.of(15, 30), insertReq.prefill.startTime)
        assertEquals(LocalTime.of(17, 0), insertReq.prefill.endTime)

        // 4. View system event & webcal & .ics & Google/Outlook day links & in-app scheme
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.ViewSystemEvent(42L, anchorDate),
            svc.parse("android.intent.action.VIEW", "content://com.android.calendar/events/42", null, today = anchorDate, zone = utc)
        )
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.SubscribeFeed("https://example.com/team/basic.ics"),
            svc.parse("android.intent.action.VIEW", "webcal://example.com/team/basic.ics", null, today = anchorDate, zone = utc)
        )
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.ImportIcsFile("content://downloads/invite.ics"),
            svc.parse("android.intent.action.VIEW", "content://downloads/invite.ics", "text/calendar", today = anchorDate, zone = utc)
        )
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenDate(LocalDate.of(2026, 12, 31)),
            svc.parse("android.intent.action.VIEW", "https://calendar.google.com/calendar/r/day/2026/12/31", null, today = anchorDate, zone = utc)
        )
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenDate(LocalDate.of(2027, 1, 5)),
            svc.parse("android.intent.action.VIEW", "https://outlook.live.com/calendar/0/view/day/2027-01-05", null, today = anchorDate, zone = utc)
        )
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenDate(LocalDate.of(2026, 12, 20)),
            svc.parse("android.intent.action.VIEW", svc.buildDayLink(LocalDate.of(2026, 12, 20)), null, today = anchorDate, zone = utc)
        )
        val eventLinkReq = svc.parse(
            "android.intent.action.VIEW",
            svc.buildEventLink("ev 1/a", LocalDate.of(2026, 12, 21)),
            null,
            today = anchorDate,
            zone = utc
        )
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenGoldenEvent("ev 1/a", LocalDate.of(2026, 12, 21)),
            eventLinkReq
        )
        // Non-calendar links are ignored (social links still open their native apps)
        assertNull(svc.parse("android.intent.action.VIEW", "https://www.facebook.com/events/123/", null, today = anchorDate, zone = utc))
        assertTrue(svc.isCalendarLink("webcal://x.com/a.ics"))
        assertFalse(svc.isCalendarLink("https://www.threads.net/@sunrise"))

        // 5. Calendar links resolve to Golden Calendar; social links stay external
        val gcalEvent = CalendarEvent(
            id = "gc-in-app",
            title = "Planning",
            date = LocalDate.of(2026, 12, 22),
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(10, 0),
            platform = IntegrationPlatform.GOOGLE_CALENDAR
        )
        val inApp = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(gcalEvent, inApp = true)
        assertEquals("goldencalendar://day/2026-12-22", inApp.url)
        assertEquals("Golden Calendar", inApp.destinationName)
        assertNull(inApp.preferredPackage)
        val external = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(gcalEvent, inApp = false)
        assertTrue(external.url.contains("calendar.google.com"))
        val msftEvent = gcalEvent.copy(id = "ms-in-app", platform = IntegrationPlatform.MICROSOFT)
        assertEquals(
            "goldencalendar://day/2026-12-22",
            com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(msftEvent, inApp = true).url
        )
        val fbEvent = gcalEvent.copy(id = "fb-1", platform = IntegrationPlatform.FACEBOOK, meetingUrl = "https://www.facebook.com/events/987654321/")
        assertTrue(com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.resolveEventLink(fbEvent, inApp = true).url.contains("facebook.com"))

        // 6. ViewModel: prefilled insert, date jump & keep-links toggle
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        vm.openCreateEventFromCalendarIntent(insertReq.prefill)
        assertTrue(vm.uiState.value.isEventEditorOpen)
        assertEquals("Holiday Dinner", vm.uiState.value.editorInsertPrefill?.title)
        assertEquals(LocalDate.of(2026, 12, 24), vm.uiState.value.selectedDate)
        vm.closeEventEditor()
        assertNull(vm.uiState.value.editorInsertPrefill)
        vm.openDateFromCalendarIntent(LocalDate.of(2027, 1, 5))
        assertEquals(LocalDate.of(2027, 1, 5), vm.uiState.value.selectedDate)
        assertTrue(vm.uiState.value.appCustomization.keepCalendarLinksInApp)
        vm.toggleKeepCalendarLinksInApp()
        assertFalse(vm.uiState.value.appCustomization.keepCalendarLinksInApp)
        assertFalse(com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.keepCalendarLinksInApp)
        vm.toggleKeepCalendarLinksInApp()
        assertTrue(com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.keepCalendarLinksInApp)
        vm.setDefaultCalendarAppStatus(true)
        assertTrue(vm.uiState.value.isDefaultCalendarApp)
    }

    @Test
    fun contactBirthdaysAndNationalHolidays_importColorCodeAndToggle() {
        val bdaySvc = com.droid.sunrisecalendar.data.ContactBirthdayImportService
        val holidaySvc = com.droid.sunrisecalendar.data.NationalHolidayService

        // 1. Birthday formats from Google, Apple vCard, Samsung & Exchange
        assertEquals(Triple(4, 12, 1990), bdaySvc.parseBirthday("1990-04-12"))
        assertEquals(Triple(4, 12, null), bdaySvc.parseBirthday("--04-12"))
        assertEquals(Triple(4, 12, null), bdaySvc.parseBirthday("--0412"))
        assertEquals(Triple(4, 12, 1990), bdaySvc.parseBirthday("19900412"))
        assertEquals(Triple(4, 12, 1990), bdaySvc.parseBirthday("04/12/1990"))
        assertEquals(Triple(4, 12, 1990), bdaySvc.parseBirthday("12.04.1990"))
        assertEquals(Triple(4, 12, null), bdaySvc.parseBirthday("1604-04-12")) // Apple "no year" sentinel
        assertNull(bdaySvc.parseBirthday("not a date"))
        assertEquals(
            com.droid.sunrisecalendar.data.ContactBirthdaySource.GOOGLE,
            com.droid.sunrisecalendar.data.ContactBirthdaySource.fromAccountType("com.google")
        )
        assertEquals(
            com.droid.sunrisecalendar.data.ContactBirthdaySource.APPLE,
            com.droid.sunrisecalendar.data.ContactBirthdaySource.fromAccountType("bitfire.at.davdroid")
        )

        // 2. Apple Contacts .vcf export (folded lines, FN + N fallback, BDAY with & without year)
        val vcf = """
            BEGIN:VCARD
            VERSION:3.0
            FN:Ava Johnson
            N:Johnson;Ava;;;
            BDAY:1992-07-04
            END:VCARD
            BEGIN:VCARD
            VERSION:4.0
            N:Lee;Marcus;;;
            BDAY:--1225
            END:VCARD
            BEGIN:VCARD
            VERSION:3.0
            FN:No Birthday Person
            END:VCARD
        """.trimIndent()
        val parsedVcf = bdaySvc.parseVcf(vcf)
        assertEquals(2, parsedVcf.size)
        assertEquals("Ava Johnson", parsedVcf[0].displayName)
        assertEquals(1992, parsedVcf[0].birthYear)
        assertEquals("Marcus Lee", parsedVcf[1].displayName)
        assertEquals(12, parsedVcf[1].month)
        assertEquals(25, parsedVcf[1].day)

        // 3. Birthday events are yearly, all-day, pink & on the BIRTHDAYS calendar
        val events = bdaySvc.toBirthdayEvents(parsedVcf, anchorDate)
        assertEquals(2, events.size)
        events.forEach { ev ->
            assertEquals(IntegrationPlatform.BIRTHDAYS, ev.platform)
            assertEquals(com.droid.sunrisecalendar.model.EventColor.ROSE_BERRY, ev.color)
            assertEquals(com.droid.sunrisecalendar.model.RecurrenceRule.YEARLY, ev.recurrence)
            assertTrue(ev.isAllDay)
            assertTrue(ev.id.startsWith(bdaySvc.ID_PREFIX))
        }
        assertTrue(events[0].title.contains("Ava Johnson"))
        assertEquals(0xFFE91E63, IntegrationPlatform.BIRTHDAYS.brandColorHex)
        assertEquals(0xFF2E7D32, IntegrationPlatform.HOLIDAYS.brandColorHex)

        // 4. National holiday rules (US + Easter-based)
        assertEquals(LocalDate.of(2026, 4, 5), holidaySvc.easterSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 28), holidaySvc.easterSunday(2027))
        val us2026 = holidaySvc.holidaysFor(com.droid.sunrisecalendar.data.HolidayCountry.US, 2026)
        assertEquals(LocalDate.of(2026, 11, 26), us2026.first { it.name == "Thanksgiving Day" }.date)
        assertEquals(LocalDate.of(2026, 5, 25), us2026.first { it.name == "Memorial Day" }.date)
        assertEquals(LocalDate.of(2026, 1, 19), us2026.first { it.name.startsWith("Martin Luther King") }.date)
        val gb2026 = holidaySvc.holidaysFor(com.droid.sunrisecalendar.data.HolidayCountry.GB, 2026)
        assertEquals(LocalDate.of(2026, 4, 6), gb2026.first { it.name == "Easter Monday" }.date)
        val ca2026 = holidaySvc.holidaysFor(com.droid.sunrisecalendar.data.HolidayCountry.CA, 2026)
        assertEquals(LocalDate.of(2026, 5, 18), ca2026.first { it.name == "Victoria Day" }.date)
        val holidayEvents = holidaySvc.buildHolidayEvents("US", 2026..2026)
        assertEquals(us2026.size, holidayEvents.size)
        assertTrue(holidayEvents.all { it.platform == IntegrationPlatform.HOLIDAYS && it.isAllDay && it.reminderMinutes < 0 })
        assertTrue(holidayEvents.all { it.color == com.droid.sunrisecalendar.model.EventColor.HOLIDAY_GREEN })

        // 5. Repository + ViewModel: onboarding prompt, import, holidays toggle & country switch
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        assertFalse(vm.uiState.value.appCustomization.contactsBirthdayPromptAnswered)
        vm.declineContactsBirthdayPrompt()
        assertTrue(vm.uiState.value.appCustomization.contactsBirthdayPromptAnswered)
        assertFalse(vm.uiState.value.appCustomization.contactsBirthdaysLinked)

        val imported = vm.importContactBirthdays(
            listOf(
                com.droid.sunrisecalendar.data.ContactBirthday("g1", "Grace Hopper", 12, 9, 1906, com.droid.sunrisecalendar.data.ContactBirthdaySource.GOOGLE),
                com.droid.sunrisecalendar.data.ContactBirthday("a1", "Steve Woz", 8, 11, null, com.droid.sunrisecalendar.data.ContactBirthdaySource.APPLE)
            ),
            "Google & Apple Contacts"
        )
        assertEquals(2, imported)
        assertTrue(vm.uiState.value.appCustomization.contactsBirthdaysLinked)
        assertEquals(2, repo.rawEvents.value.count { it.id.startsWith(bdaySvc.ID_PREFIX) })
        assertEquals(1, vm.importBirthdaysFromVcf(vcf.substringBefore("BEGIN:VCARD\nVERSION:4.0")))
        val birthdaysAccount = repo.platformAccounts.value.first { it.platform == IntegrationPlatform.BIRTHDAYS }
        assertTrue(birthdaysAccount.syncedEventCount >= 3)

        val usCount = repo.syncNationalHolidays("US", enabled = true)
        assertTrue(usCount > 30)
        assertTrue(repo.rawEvents.value.any { it.platform == IntegrationPlatform.HOLIDAYS && it.title.contains("Thanksgiving") })
        vm.setHolidayCountry("GB")
        assertEquals("GB", vm.uiState.value.appCustomization.holidayCountryCode)
        assertTrue(repo.rawEvents.value.none { it.id.startsWith("holiday-us-") })
        assertTrue(repo.rawEvents.value.any { it.id.startsWith("holiday-gb-") && it.title.contains("Boxing Day") })
        vm.toggleShowNationalHolidays()
        assertFalse(vm.uiState.value.appCustomization.showNationalHolidays)
        assertTrue(repo.rawEvents.value.none { it.platform == IntegrationPlatform.HOLIDAYS })

        vm.unlinkContactsBirthdays()
        assertFalse(vm.uiState.value.appCustomization.contactsBirthdaysLinked)
        assertEquals(0, repo.rawEvents.value.count { it.id.startsWith(bdaySvc.ID_PREFIX) })
    }

    @Test
    fun miniMap_showsForPlainLocations_skipsVirtual_andBuildsGeoIntents() {
        val resolver = com.droid.sunrisecalendar.data.GoogleMapsLinkResolver

        val plainAddressEvent = CalendarEvent(
            id = "loc-plain-1",
            title = "Coffee Meetup",
            date = anchorDate,
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(11, 0),
            location = "Ferry Building, San Francisco, CA"
        )
        val extracted = resolver.extractMapLocationFromEvent(plainAddressEvent)
        assertEquals("Ferry Building, San Francisco, CA", extracted)
        val parsedPlain = resolver.parseGoogleMapsUrl(extracted!!)
        assertNotNull(parsedPlain)
        val geoPlain = resolver.buildGeoUri(parsedPlain!!)
        assertTrue(geoPlain.startsWith("geo:0,0?q="))
        assertTrue(geoPlain.contains("Ferry"))
        assertTrue(resolver.buildBrowserMapsUrl(parsedPlain).contains("google.com/maps/search"))

        val coordsLoc = resolver.parseGoogleMapsUrl("https://www.google.com/maps/@37.7749,-122.4194,15z")!!
        val geoCoords = resolver.buildGeoUri(coordsLoc)
        assertTrue(geoCoords.startsWith("geo:37.7749,-122.4194?q=37.7749,-122.4194("))

        val virtualEvent = plainAddressEvent.copy(id = "loc-virtual-1", location = "Zoom Meeting")
        assertTrue(resolver.isVirtualLocation(virtualEvent.location))
        assertNull(resolver.extractMapLocationFromEvent(virtualEvent))
        val teamsEvent = plainAddressEvent.copy(id = "loc-teams-1", location = "Microsoft Teams")
        assertNull(resolver.extractMapLocationFromEvent(teamsEvent))

        // If an event has a virtual location label PLUS an explicit Maps URL in description, still show the map!
        val hybridEvent = virtualEvent.copy(
            id = "loc-hybrid-1",
            description = "Join in person: https://maps.app.goo.gl/AbCdEf12345"
        )
        assertEquals("https://maps.app.goo.gl/AbCdEf12345", resolver.extractMapLocationFromEvent(hybridEvent))
    }

    @Test
    fun miniCalendar_startsOnSundayAndAlignsEveryDateToItsTrueWeekday() {
        // December 2026: Dec 1 is a Tuesday, Dec 21 is a Monday, Dec 25 is a Friday
        val dec2026 = CalendarDateUtils.getMonthGridDates(YearMonth.of(2026, 12), startWeekOnMonday = false)
        assertEquals(42, dec2026.size)
        assertEquals(DayOfWeek.SUNDAY, dec2026.first().dayOfWeek)
        assertEquals(LocalDate.of(2026, 11, 29), dec2026.first())
        val expectedWeekOrder = listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )
        dec2026.chunked(7).forEach { week ->
            assertEquals(expectedWeekOrder, week.map { it.dayOfWeek })
        }
        // Verify exact column index for Dec 1 (Tuesday -> col 2) and Dec 21 (Monday -> col 1)
        assertEquals(2, dec2026.indexOf(LocalDate.of(2026, 12, 1)) % 7)
        assertEquals(1, dec2026.indexOf(LocalDate.of(2026, 12, 21)) % 7)
        assertEquals(5, dec2026.indexOf(LocalDate.of(2026, 12, 25)) % 7)
        assertEquals(0, dec2026.indexOf(LocalDate.of(2026, 12, 27)) % 7)

        // February 2026: Feb 1 is a Sunday -> cell 0 must be Feb 1
        val feb2026 = CalendarDateUtils.getMonthGridDates(YearMonth.of(2026, 2), startWeekOnMonday = false)
        assertEquals(LocalDate.of(2026, 2, 1), feb2026.first())
        assertEquals(DayOfWeek.SUNDAY, feb2026.first().dayOfWeek)
    }

    @Test
    fun yearCalendarMiniPicker_intentAndViewModelStateWork() {
        val svc = com.droid.sunrisecalendar.data.DefaultCalendarIntentService
        val targetDate = LocalDate.of(2027, 6, 15)
        val link = svc.buildYearPickerLink(targetDate)
        assertEquals("goldencalendar://yearpicker/2027-06-15", link)
        val parsed = svc.parse("android.intent.action.VIEW", link, null, today = anchorDate)
        assertEquals(com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenYearDatePicker(targetDate), parsed)

        val altParsed = svc.parse("android.intent.action.VIEW", "goldencalendar://datepicker/2028-01-10", null, today = anchorDate)
        assertEquals(com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.OpenYearDatePicker(LocalDate.of(2028, 1, 10)), altParsed)

        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        assertFalse(vm.uiState.value.isYearDatePickerOpen)
        vm.openYearDatePicker(targetDate)
        assertTrue(vm.uiState.value.isYearDatePickerOpen)
        assertEquals(targetDate, vm.uiState.value.selectedDate)
        vm.closeYearDatePicker()
        assertFalse(vm.uiState.value.isYearDatePickerOpen)
    }

    @Test
    fun nationalHolidayService_producesExactDatesAcrossYearsAndCountries() {
        val svc = com.droid.sunrisecalendar.data.NationalHolidayService
        // Verify Western Easter Sunday known dates
        assertEquals(LocalDate.of(2024, 3, 31), svc.easterSunday(2024))
        assertEquals(LocalDate.of(2025, 4, 20), svc.easterSunday(2025))
        assertEquals(LocalDate.of(2026, 4, 5), svc.easterSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 28), svc.easterSunday(2027))

        // Verify US 2026 holidays
        val us2026 = svc.holidaysFor(com.droid.sunrisecalendar.data.HolidayCountry.US, 2026)
            .associate { it.name to it.date }
        assertEquals(LocalDate.of(2026, 1, 1), us2026["New Year's Day"])
        assertEquals(LocalDate.of(2026, 1, 19), us2026["Martin Luther King Jr. Day"])
        assertEquals(LocalDate.of(2026, 2, 16), us2026["Presidents' Day"])
        assertEquals(LocalDate.of(2026, 5, 25), us2026["Memorial Day"])
        assertEquals(LocalDate.of(2026, 6, 19), us2026["Juneteenth"])
        assertEquals(LocalDate.of(2026, 7, 4), us2026["Independence Day"])
        assertEquals(LocalDate.of(2026, 9, 7), us2026["Labor Day"])
        assertEquals(LocalDate.of(2026, 10, 12), us2026["Columbus Day / Indigenous Peoples' Day"])
        assertEquals(LocalDate.of(2026, 11, 11), us2026["Veterans Day"])
        assertEquals(LocalDate.of(2026, 11, 26), us2026["Thanksgiving Day"])
        assertEquals(LocalDate.of(2026, 12, 25), us2026["Christmas Day"])

        // Verify all generated events are all-day HOLIDAY_GREEN with no date mismatch
        val events = svc.buildHolidayEvents("US", 2026..2026)
        assertTrue(events.all { it.isAllDay && it.platform == IntegrationPlatform.HOLIDAYS && it.color == EventColor.HOLIDAY_GREEN })
        assertTrue(events.all { it.id.startsWith("holiday-us-2026-") })

        // Verify Canada Victoria Day (Monday on or before May 24)
        val ca2026 = svc.holidaysFor(com.droid.sunrisecalendar.data.HolidayCountry.CA, 2026)
            .associate { it.name to it.date }
        assertEquals(LocalDate.of(2026, 5, 18), ca2026["Victoria Day"])
        assertEquals(LocalDate.of(2026, 4, 3), ca2026["Good Friday"])
        assertEquals(LocalDate.of(2026, 10, 12), ca2026["Thanksgiving Day"])

        // Verify ensureNationalHolidays checks every year in range
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val synced = repo.syncNationalHolidays("US", enabled = true)
        assertTrue(synced > 30)
        assertEquals(0, repo.ensureNationalHolidays())
    }

    @Test
    fun widgetCalendarViewAndSyncedCalendarFiltering_workEndToEnd() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)

        // Calendar view mode is available
        assertTrue(com.droid.sunrisecalendar.model.WidgetViewMode.entries.contains(com.droid.sunrisecalendar.model.WidgetViewMode.CALENDAR))
        vm.setWidgetViewMode(com.droid.sunrisecalendar.model.WidgetViewMode.CALENDAR)
        assertEquals(com.droid.sunrisecalendar.model.WidgetViewMode.CALENDAR, vm.uiState.value.widgetCustomization.widgetViewMode)

        // Add events on two different platforms
        repo.saveEvent(
            CalendarEvent(
                id = "w-test-gcal",
                title = "GCal Widget Test",
                date = anchorDate,
                startTime = LocalTime.of(9, 0),
                endTime = LocalTime.of(10, 0),
                platform = IntegrationPlatform.GOOGLE_CALENDAR,
                color = EventColor.SUNRISE_CORAL
            )
        )
        repo.saveEvent(
            CalendarEvent(
                id = "w-test-fb",
                title = "FB Widget Test",
                date = anchorDate,
                startTime = LocalTime.of(11, 0),
                endTime = LocalTime.of(12, 0),
                platform = IntegrationPlatform.FACEBOOK,
                color = EventColor.FACEBOOK_BLUE
            )
        )
        assertTrue(repo.getUpcomingEventsForWidget(anchorDate, limit = 30).any { it.id == "w-test-gcal" })
        assertTrue(repo.getUpcomingEventsForWidget(anchorDate, limit = 30).any { it.id == "w-test-fb" })

        // Exclude Facebook from the widget -> only GCal should remain
        vm.toggleWidgetPlatform(IntegrationPlatform.FACEBOOK)
        assertFalse(vm.uiState.value.widgetCustomization.isPlatformVisible(IntegrationPlatform.FACEBOOK))
        assertTrue(vm.uiState.value.widgetCustomization.isPlatformVisible(IntegrationPlatform.GOOGLE_CALENDAR))
        val filtered = repo.getUpcomingEventsForWidget(anchorDate, limit = 30)
        assertTrue(filtered.any { it.id == "w-test-gcal" })
        assertFalse(filtered.any { it.id == "w-test-fb" })

        // Re-enable all calendars on the widget
        vm.setWidgetShowAllPlatforms()
        assertTrue(vm.uiState.value.widgetCustomization.disabledWidgetPlatforms.isEmpty())
        assertTrue(repo.getUpcomingEventsForWidget(anchorDate, limit = 30).any { it.id == "w-test-fb" })
    }

    @Test
    fun timeFormat12And24Hour_andFlexibleParser_workAcrossViewModel() {
        val afternoon = LocalTime.of(14, 30)
        val midnight = LocalTime.of(0, 5)
        val noon = LocalTime.of(12, 0)

        assertEquals("2:30 PM", CalendarDateUtils.formatTime(afternoon, use24Hour = false))
        assertEquals("14:30", CalendarDateUtils.formatTime(afternoon, use24Hour = true))
        assertEquals("12:05 AM", CalendarDateUtils.formatTime(midnight, use24Hour = false))
        assertEquals("00:05", CalendarDateUtils.formatTime(midnight, use24Hour = true))
        assertEquals("12:00 PM", CalendarDateUtils.formatTime(noon, use24Hour = false))
        assertEquals("12:00", CalendarDateUtils.formatTime(noon, use24Hour = true))

        assertEquals("2:30 PM – 4:00 PM", CalendarDateUtils.formatTimeRange(afternoon, LocalTime.of(16, 0), false, use24Hour = false))
        assertEquals("14:30 – 16:00", CalendarDateUtils.formatTimeRange(afternoon, LocalTime.of(16, 0), false, use24Hour = true))
        assertEquals("All day", CalendarDateUtils.formatTimeRange(afternoon, LocalTime.of(16, 0), true, use24Hour = true))

        assertEquals(LocalTime.of(14, 30), CalendarDateUtils.parseFlexibleTime("2:30 PM"))
        assertEquals(LocalTime.of(14, 30), CalendarDateUtils.parseFlexibleTime("14:30"))
        assertEquals(LocalTime.of(0, 15), CalendarDateUtils.parseFlexibleTime("12:15 AM"))
        assertEquals(LocalTime.of(12, 0), CalendarDateUtils.parseFlexibleTime("12:00 PM"))

        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        assertFalse(vm.uiState.value.appCustomization.use24HourTime)
        vm.setUse24HourTime(true)
        assertTrue(vm.uiState.value.appCustomization.use24HourTime)
        assertTrue(CalendarDateUtils.defaultUse24HourTime)
        assertEquals("14:30", CalendarDateUtils.formatTime(afternoon))
        vm.toggleUse24HourTime()
        assertFalse(vm.uiState.value.appCustomization.use24HourTime)
        assertFalse(CalendarDateUtils.defaultUse24HourTime)
    }

    @Test
    fun birthdayContactsLinking_linksExistingAndFallsBackToUsualBirthdate() {
        val svc = com.droid.sunrisecalendar.data.ContactBirthdayImportService
        assertEquals("May 14, 1995", svc.formatUsualBirthdate(5, 14, 1995))
        assertEquals("May 14", svc.formatUsualBirthdate(5, 14, null))

        val existing = CalendarEvent(
            id = "custom-bday-alex",
            title = "Alex Rivera Birthday Dinner",
            description = "Family celebration",
            date = LocalDate.of(2026, 5, 14),
            startTime = LocalTime.of(19, 0),
            endTime = LocalTime.of(21, 0),
            platform = IntegrationPlatform.BIRTHDAYS,
            color = EventColor.ROSE_BERRY
        )
        val contacts = listOf(
            com.droid.sunrisecalendar.data.ContactBirthday(
                contactKey = "alex-1",
                displayName = "Alex Rivera",
                month = 5,
                day = 14,
                birthYear = 1995,
                source = com.droid.sunrisecalendar.data.ContactBirthdaySource.GOOGLE
            ),
            com.droid.sunrisecalendar.data.ContactBirthday(
                contactKey = "maya-2",
                displayName = "Maya Chen",
                month = 8,
                day = 22,
                birthYear = null,
                source = com.droid.sunrisecalendar.data.ContactBirthdaySource.APPLE
            )
        )
        val (upserts, linkedCount) = svc.matchAndLinkBirthdayEvents(listOf(existing), contacts, anchorDate)
        assertEquals(1, linkedCount)
        assertEquals(2, upserts.size)

        val linked = upserts.first { it.id == "custom-bday-alex" }
        assertTrue(linked.tags.contains("#contact-linked"))
        assertTrue(linked.description.contains("May 14, 1995"))

        val created = upserts.first { it.id.startsWith(svc.ID_PREFIX) }
        assertTrue(created.description.contains("Birthdate: Aug 22"))
        assertTrue(created.tags.contains("#contact-linked"))

        // Graceful fallback when contacts list is empty (contacts unavailable)
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        assertEquals(0, repo.importContactBirthdays(emptyList(), "Contacts app"))
        val bdayAccount = repo.platformAccounts.value.first { it.platform == IntegrationPlatform.BIRTHDAYS }
        assertTrue(bdayAccount.accountHandle.contains("standard birthdates", ignoreCase = true))
    }

    @Test
    fun corporateExchangeWorkProfileAndPersonAvatars_workEndToEnd() {
        // Person initials helper
        assertEquals("AR", com.droid.sunrisecalendar.ui.components.computePersonInitials("Alex Rivera"))
        assertEquals("PN", com.droid.sunrisecalendar.ui.components.computePersonInitials("priya.nair@corp.example.com"))
        assertEquals("JL", com.droid.sunrisecalendar.ui.components.computePersonInitials("@jordan_lee"))
        assertEquals("U", com.droid.sunrisecalendar.ui.components.computePersonInitials("   "))

        val svc = com.droid.sunrisecalendar.data.ExchangeCorporateService
        // URL normalization & auto-discovery
        assertEquals(svc.DEFAULT_O365_EAS_URL, svc.normalizeServerUrl("", "ActiveSync"))
        assertEquals(svc.DEFAULT_O365_EWS_URL, svc.normalizeServerUrl("", "EWS"))
        assertEquals("https://mail.acme.com/EWS/Exchange.asmx", svc.normalizeServerUrl("http://mail.acme.com/EWS/Exchange.asmx", "EWS"))

        // Validation rejects blank or non-email addresses
        assertTrue(svc.validateConfig(com.droid.sunrisecalendar.model.ExchangeAccountConfig(email = "invalid")) != null)
        assertEquals(null, svc.validateConfig(com.droid.sunrisecalendar.model.ExchangeAccountConfig(email = "alex@acme.com")))

        // Connect, sync, verify Work Profile tags, and disconnect cleanly
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        assertFalse(vm.uiState.value.appCustomization.useWorkProfile)
        val err = vm.connectExchangeAccount(
            com.droid.sunrisecalendar.model.ExchangeAccountConfig(
                email = "alex@acme.com",
                domain = "ACME",
                protocol = "ActiveSync",
                useWorkProfile = true
            )
        )
        assertEquals(null, err)
        assertTrue(vm.uiState.value.appCustomization.exchangeConfig.isConnected)
        assertTrue(vm.uiState.value.appCustomization.useWorkProfile)
        val corpEvents = repo.rawEvents.value.filter { it.id.startsWith(svc.EVENT_ID_PREFIX) }
        assertTrue(corpEvents.isNotEmpty())
        assertTrue(corpEvents.all { it.tags.contains("#exchange") && it.tags.contains("#work") && it.attendees.isNotEmpty() })

        vm.disconnectExchangeAccount()
        assertFalse(vm.uiState.value.appCustomization.exchangeConfig.isConnected)
        assertTrue(repo.rawEvents.value.none { it.id.startsWith(svc.EVENT_ID_PREFIX) })
    }

    @Test
    fun multiCalendarPickerCustomCalendarsAndNewIntents_workEndToEnd() {
        val svc = com.droid.sunrisecalendar.data.DefaultCalendarIntentService
        // New event-in-calendar intent
        val newEventLink = svc.buildNewEventInCalendarLink("MICROSOFT", "Team Sync", LocalDate.of(2027, 3, 10))
        val parsedInsert = svc.parse("android.intent.action.VIEW", newEventLink, null, today = anchorDate)
        assertTrue(parsedInsert is com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.InsertEvent)
        val prefill = (parsedInsert as com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.InsertEvent).prefill
        assertEquals("MICROSOFT", prefill.calendarId)
        assertEquals("Team Sync", prefill.title)
        assertEquals(LocalDate.of(2027, 3, 10), prefill.date)

        // New custom calendar intent
        val newCalLink = svc.buildNewCalendarLink("Sports", 0xFF00BFA5L)
        val parsedCal = svc.parse("android.intent.action.VIEW", newCalLink, null, today = anchorDate)
        assertEquals(
            com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest.CreateCalendar("Sports", 0xFF00BFA5L),
            parsedCal
        )

        // Custom calendar create/delete via ViewModel
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val vm = CalendarViewModel(repo, initialDate = anchorDate)
        val created = vm.addCustomCalendar("Sports", 0xFF00BFA5L)
        assertTrue(vm.uiState.value.appCustomization.customCalendars.any { it.id == created.id && it.name == "Sports" })

        // Multi-calendar tag encoding & color dot resolution
        val tags = com.droid.sunrisecalendar.ui.sheets.encodeCalendarTags(
            baseTags = listOf("#work"),
            additionalCalendarIds = listOf("MICROSOFT", created.id)
        )
        val event = CalendarEvent(
            id = "multi-cal-evt",
            title = "Cross-Calendar Event",
            date = anchorDate,
            startTime = LocalTime.of(15, 0),
            endTime = LocalTime.of(16, 0),
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.GOOGLE_BLUE,
            tags = tags
        )
        val extracted = com.droid.sunrisecalendar.ui.sheets.extractAdditionalCalendarIds(event)
        assertTrue(extracted.contains("MICROSOFT"))
        assertTrue(extracted.contains(created.id))

        val dots = com.droid.sunrisecalendar.ui.sheets.resolveCalendarDotColors(
            event,
            customCalendars = listOf(created)
        )
        assertEquals(3, dots.size)
        assertTrue(dots.any { it.first == "Sports" && it.second == 0xFF00BFA5L })

        vm.deleteCustomCalendar(created.id)
        assertTrue(vm.uiState.value.appCustomization.customCalendars.none { it.id == created.id })
    }
}
