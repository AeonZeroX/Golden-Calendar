package com.droid.sunrisecalendar

import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.InMemoryCalendarDataSource
import com.droid.sunrisecalendar.model.AdaptiveLayoutMode
import com.droid.sunrisecalendar.model.AppFontFamily
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.AuthMethod
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CalendarViewMode
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.OnboardingStep
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import com.droid.sunrisecalendar.ui.CalendarViewModel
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

        // 3. SSO Sign-Ons for Google, Facebook, and Threads
        viewModel.openSsoPrompt(SsoProvider.GOOGLE)
        assertEquals(SsoProvider.GOOGLE, viewModel.uiState.value.ssoPromptProvider)
        viewModel.signInWithSso(SsoProvider.GOOGLE, "alex.rivera@gmail.com")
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
}
