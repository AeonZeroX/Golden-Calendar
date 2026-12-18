package com.droid.sunrisecalendar

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.TextView
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.InMemoryCalendarDataSource
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppFontFamily
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.AuthMethod
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CalendarViewMode
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.OnboardingStep
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import com.droid.sunrisecalendar.ui.CalendarViewModel
import com.droid.sunrisecalendar.ui.SunriseCalendarApp
import com.droid.sunrisecalendar.ui.theme.SunriseCalendarTheme
import com.droid.sunrisecalendar.widget.SunriseWidgetProvider
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class SunriseSqliteAndWidgetIntegrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private val anchorDate = LocalDate.of(2026, 11, 10)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(SqliteCalendarDataSource.DATABASE_NAME)
        context.getSharedPreferences(SqliteCalendarDataSource.PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun sqliteDataSource_persistsEventsProfileSsoAndWidgetAppCustomizations() {
        val dbSource = SqliteCalendarDataSource(context, anchorDate = anchorDate)

        // Fresh install has zero fake/demo events and blank user profile
        val initialEvents = dbSource.loadEvents()
        assertTrue(initialEvents.isEmpty())
        assertEquals("", dbSource.loadUserProfile().username)
        assertEquals("", dbSource.loadUserProfile().displayName)
        assertEquals("", dbSource.loadUserProfile().email)

        val customEvent = CalendarEvent(
            id = "sqlite-test-event",
            title = "Threads & Facebook Cross-Platform Launch",
            description = "Testing real SQLite persistence via Robolectric",
            date = anchorDate,
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(14, 0),
            isAllDay = false,
            location = "Mission District Studio",
            platform = IntegrationPlatform.THREADS,
            color = EventColor.THREADS_VIOLET,
            recurrence = RecurrenceRule.WEEKLY,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = "@sunrise.app",
            meetingUrl = "threads.net/@sunrise.app",
            attendees = listOf("Alex Rivera", "Maya Lin"),
            reminderMinutes = 15,
            isCompleted = false
        )

        dbSource.upsertEvent(customEvent)
        val afterInsert = dbSource.loadEvents()
        val fetched = afterInsert.first { it.id == "sqlite-test-event" }
        assertEquals("Threads & Facebook Cross-Platform Launch", fetched.title)
        assertEquals(IntegrationPlatform.THREADS, fetched.platform)
        assertEquals(listOf("Alex Rivera", "Maya Lin"), fetched.attendees)

        dbSource.updatePlatformEnabled(IntegrationPlatform.FACEBOOK, false)
        val accounts = dbSource.loadPlatformAccounts()
        val fbAccount = accounts.first { it.platform == IntegrationPlatform.FACEBOOK }
        assertFalse(fbAccount.isEnabled)

        dbSource.updatePlatformLogin(IntegrationPlatform.THREADS, "@foldable.threads", true)
        val updatedThreads = dbSource.loadPlatformAccounts().first { it.platform == IntegrationPlatform.THREADS }
        assertEquals("@foldable.threads", updatedThreads.accountHandle)
        assertTrue(updatedThreads.isEnabled)

        // Test UserProfile & SSO persistence
        val profile = SunriseUserProfile(
            username = "alex.golden",
            displayName = "Alex Rivera",
            email = "alex@goldencalendar.app",
            isLoggedIn = true,
            authMethod = AuthMethod.GOOGLE_SSO,
            connectedSsoProviders = setOf(SsoProvider.GOOGLE, SsoProvider.FACEBOOK, SsoProvider.THREADS)
        )
        dbSource.saveUserProfile(profile)
        val loadedProfile = dbSource.loadUserProfile()
        assertTrue(loadedProfile.isLoggedIn)
        assertEquals(AuthMethod.GOOGLE_SSO, loadedProfile.authMethod)
        assertEquals(3, loadedProfile.connectedSsoProviders.size)

        // Test WidgetCustomization persistence
        val widgetConfig = WidgetCustomizationConfig(
            widgetViewMode = WidgetViewMode.MONTH,
            themeStyle = WidgetThemeStyle.WARM_CREAM,
            showWeather = false,
            showSocialBadges = true,
            maxVisibleEvents = 8,
            compactRows = true
        )
        dbSource.saveWidgetCustomization(widgetConfig)
        val loadedWidgetConfig = dbSource.loadWidgetCustomization()
        assertEquals(WidgetViewMode.MONTH, loadedWidgetConfig.widgetViewMode)
        assertEquals(WidgetThemeStyle.WARM_CREAM, loadedWidgetConfig.themeStyle)
        assertFalse(loadedWidgetConfig.showWeather)
        assertTrue(loadedWidgetConfig.compactRows)

        // Test AppCustomization persistence (including Font Family & Colors)
        val appConfig = AppCustomizationConfig(
            themeAccent = AppThemeAccent.EMERALD_FOREST,
            fontFamily = AppFontFamily.EDITORIAL_SERIF,
            useCelsius = true,
            startWeekOnMonday = true,
            showWeatherBanner = true
        )
        dbSource.saveAppCustomization(appConfig)
        val loadedAppConfig = dbSource.loadAppCustomization()
        assertEquals(AppThemeAccent.EMERALD_FOREST, loadedAppConfig.themeAccent)
        assertEquals(AppFontFamily.EDITORIAL_SERIF, loadedAppConfig.fontFamily)
        assertTrue(loadedAppConfig.useCelsius)
        assertTrue(loadedAppConfig.startWeekOnMonday)

        // Test Mock Google Account Sync & Fresh Installation Reset on SQLite
        val repo = CalendarRepository(dataSource = dbSource, anchorDate = anchorDate)
        val syncSummary = repo.loginAndSyncGoogleAccount(
            googleEmail = "mock.google.sqlite@gmail.com",
            passwordOrToken = "sqlite-oauth-token",
            scopes = GoogleSyncScope.entries.toSet()
        )
        assertTrue(syncSummary.isGoogleLoggedIn)
        assertEquals("mock.google.sqlite@gmail.com", dbSource.loadGoogleSyncSummary().googleAccountEmail)
        val createdTask = repo.createGoogleCalendarTask(
            title = "SQLite Persisted Google Task",
            notes = "Check SQLite persistence for Google Tasks",
            dueDate = anchorDate,
            taskListName = "My Tasks"
        )
        assertTrue(dbSource.loadEvents().any { it.id == createdTask.id && it.googleTaskListName == "My Tasks" })

        dbSource.setOnboardingCompleted(true)
        assertTrue(dbSource.isOnboardingCompleted())

        // Test Microsoft Sync, 2FA QR Code, Passkeys & iCal (.ics) SQLite persistence
        val msSummary = repo.loginAndSyncMicrosoftAccount(
            microsoftEmail = "alex.sqlite@outlook.com",
            authToken = "sqlite-msal-token",
            usePasskey = true
        )
        assertTrue(msSummary.isMicrosoftLoggedIn)
        assertEquals("alex.sqlite@outlook.com", dbSource.loadMicrosoftSyncSummary().microsoftEmail)
        val twoFaState = repo.enableAndGenerateTwoFactorQr("alex.golden")
        assertTrue(twoFaState.isEnabled)
        val verifiedTwoFa = repo.verifyTwoFactorCode("482910")
        assertTrue(verifiedTwoFa.isVerified)
        assertTrue(dbSource.loadTwoFactorAuthState().isVerified)
        val importedIcs = repo.importBuiltInSampleIcsCalendar(anchorDate, "America/New_York")
        assertEquals(2, importedIcs.size)
        assertEquals(2, dbSource.loadICalImportSummary().importedEventsCount)

        dbSource.deleteEvent("sqlite-test-event")
        assertFalse(dbSource.loadEvents().any { it.id == "sqlite-test-event" })

        // Verify resetToFreshInstallation restores clean state
        dbSource.resetToFreshInstallation()
        assertFalse(dbSource.isOnboardingCompleted())
        assertFalse(dbSource.loadGoogleSyncSummary().isGoogleLoggedIn)
        assertFalse(dbSource.loadMicrosoftSyncSummary().isMicrosoftLoggedIn)
        dbSource.close()
    }

    @Test
    fun sunriseWidgetProvider_updatesAppWidgetAcrossAllWidgetViewModes() {
        val dbSource = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowWidgetManager = Shadows.shadowOf(appWidgetManager)
        val widgetId = shadowWidgetManager.createWidget(
            SunriseWidgetProvider::class.java,
            R.layout.widget_sunrise_agenda
        )

        WidgetViewMode.entries.forEach { mode ->
            dbSource.saveWidgetCustomization(WidgetCustomizationConfig(widgetViewMode = mode))
            SunriseWidgetProvider.updateAppWidget(context, appWidgetManager, widgetId)
        }
        SunriseWidgetProvider.refreshAllWidgets(context)
        dbSource.close()
    }

    @Test
    fun composeApp_rendersSplashOnboardingSsoAllCalendarViewsAndWidgetCustomizations() {
        val dataSource = InMemoryCalendarDataSource(anchorDate = anchorDate)
        val repository = CalendarRepository(dataSource = dataSource, anchorDate = anchorDate)
        val viewModel = CalendarViewModel(
            repository = repository,
            initialDate = anchorDate,
            showSplashOnLaunch = true
        )

        composeTestRule.setContent {
            SunriseCalendarTheme {
                SunriseCalendarApp(viewModel = viewModel)
            }
        }

        // 1. Sunrise Intro Splash Screen is rendered first
        composeTestRule.onNodeWithTag("sunrise_splash_screen").assertExists()
        composeTestRule.onNodeWithTag("splash_enter_button").assertExists()
        viewModel.dismissSplashScreen()
        composeTestRule.waitForIdle()

        // 2. Onboarding Step 1: Username/Password + SSO Sign-On Page + Easy Meta SSO Setup
        composeTestRule.onNodeWithTag("onboarding_screen").assertExists()
        composeTestRule.onNodeWithTag("onboarding_login_page").assertExists()
        composeTestRule.onNodeWithTag("onboarding_login_page").performScrollToIndex(1)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_meta_sso_summary_card").assertExists()
        composeTestRule.onNodeWithTag("onboarding_quick_link_meta_socials_button").assertExists()
        composeTestRule.onNodeWithTag("onboarding_browser_sso_FACEBOOK").assertExists()
        composeTestRule.onNodeWithTag("onboarding_browser_sso_INSTAGRAM").assertExists()
        composeTestRule.onNodeWithTag("onboarding_browser_sso_THREADS").assertExists()
        viewModel.loginWithUsernamePassword("alex.golden", "Alex Rivera", "alex@goldencalendar.app", "golden2026")
        composeTestRule.waitForIdle()

        // Exercise SSO dialog for Facebook, Threads & Instagram — verify both In-App login AND Push-to-Browser fallback + Easy SSO Guide
        viewModel.openSsoPrompt(SsoProvider.FACEBOOK)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sso_dialog_FACEBOOK").assertExists()
        composeTestRule.onNodeWithTag("in_app_login_button_FACEBOOK").assertExists()
        composeTestRule.onNodeWithTag("push_to_browser_button_FACEBOOK").assertExists()
        composeTestRule.onNodeWithTag("sso_quick_setup_guide_FACEBOOK").assertExists()
        composeTestRule.onNodeWithTag("quick_link_all_meta_socials_button").assertExists()
        viewModel.openSsoPrompt(SsoProvider.THREADS)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sso_dialog_THREADS").assertExists()
        composeTestRule.onNodeWithTag("in_app_login_button_THREADS").assertExists()
        composeTestRule.onNodeWithTag("push_to_browser_button_THREADS").assertExists()
        viewModel.openSsoPrompt(SsoProvider.INSTAGRAM)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sso_dialog_INSTAGRAM").assertExists()
        composeTestRule.onNodeWithTag("in_app_login_button_INSTAGRAM").assertExists()
        composeTestRule.onNodeWithTag("instagram_threads_sso_fallback_button").assertExists()
        composeTestRule.onNodeWithTag("push_to_browser_button_INSTAGRAM").assertExists()

        // Exercise Browser Handoff Return Dialog -> Confirm -> Social Login Confirmation Dialog
        viewModel.setPendingBrowserHandoff(
            com.droid.sunrisecalendar.model.BrowserLoginHandoff(
                provider = SsoProvider.INSTAGRAM,
                launchedUrl = "https://www.instagram.com/accounts/login/",
                suggestedHandle = "@sunrise.ig"
            )
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("browser_handoff_return_dialog").assertExists()
        composeTestRule.onNodeWithTag("confirm_browser_handoff_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_login_confirmation_dialog").assertExists()
        composeTestRule.onNodeWithTag("confirmation_link_all_meta_button").assertExists()
        composeTestRule.onNodeWithTag("social_login_confirmation_done_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_login_confirmation_dialog").assertDoesNotExist()

        viewModel.openSsoPrompt(SsoProvider.GOOGLE)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sso_dialog_GOOGLE").assertExists()
        composeTestRule.onNodeWithTag("confirm_sso_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_login_confirmation_dialog").assertExists()
        composeTestRule.onNodeWithTag("social_login_confirmation_done_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Onboarding Step 2: Social Media & Calendar Feeds Page
        viewModel.setOnboardingStep(OnboardingStep.SOCIAL_INTEGRATIONS)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_socials_page").assertExists()
        viewModel.openPlatformLoginPrompt(IntegrationPlatform.THREADS)
        composeTestRule.waitForIdle()
        viewModel.loginToPlatform(IntegrationPlatform.THREADS, "@sunrise.live")
        composeTestRule.waitForIdle()

        // 4. Onboarding Step 3: App, Foldable & Widget Setup Page
        viewModel.setOnboardingStep(OnboardingStep.SETUP_CUSTOMIZATION)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_setup_page").assertExists()
        viewModel.completeOnboarding()
        composeTestRule.waitForIdle()

        // 5. Main Agenda view rendered + Pixel 10 Pro top bar + collapsible social integration panel (auto-collapsed after onboarding!)
        composeTestRule.onNodeWithTag("agenda_list").assertExists()
        composeTestRule.onNodeWithTag("front_page_auto_locate_weather_button").assertExists()
        composeTestRule.onNodeWithTag("toggle_social_panel_button").assertExists()
        composeTestRule.onNodeWithTag("share_app_and_calendar_button").assertExists()
        composeTestRule.onNodeWithTag("top_bar_overflow_menu_button").assertExists()
        composeTestRule.onNodeWithTag("social_integration_panel").assertDoesNotExist()

        // Verify Share App & Google Calendar / iCal Sharing Guide Dialog opens cleanly from front page
        composeTestRule.onNodeWithTag("share_app_and_calendar_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("share_app_and_calendar_dialog").assertExists()
        composeTestRule.onNodeWithTag("share_app_invite_button").assertExists()
        composeTestRule.onNodeWithTag("share_how_it_works_guide").assertExists()
        composeTestRule.onNodeWithTag("share_calendar_ics_button").assertExists()
        composeTestRule.onNodeWithTag("close_share_dialog_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("share_app_and_calendar_dialog").assertDoesNotExist()
        // Expand social integration panel on demand, open Facebook events & Threads events inline, then collapse completely
        composeTestRule.onNodeWithTag("toggle_social_panel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_integration_panel").assertExists()
        composeTestRule.onNodeWithTag("filter_strip_fb_events_button").assertExists()
        composeTestRule.onNodeWithTag("filter_strip_threads_sso_button").assertExists()
        composeTestRule.onNodeWithTag("filter_strip_instagram_sso_button").assertExists()

        // Open Facebook inside the social linking menu -> shows Facebook Events card
        composeTestRule.onNodeWithTag("filter_strip_fb_events_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_panel_detail_FACEBOOK").assertExists()
        composeTestRule.onNodeWithTag("social_panel_detail_THREADS").assertDoesNotExist()

        // Switch to Threads inside the social linking menu -> shows Threads Events card
        composeTestRule.onNodeWithTag("filter_strip_threads_sso_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_panel_detail_THREADS").assertExists()
        composeTestRule.onNodeWithTag("social_panel_detail_FACEBOOK").assertDoesNotExist()

        // Collapse the entire social linking panel -> hides both the panel and the open Threads detail card
        composeTestRule.onNodeWithTag("collapse_social_panel_chip").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_integration_panel").assertDoesNotExist()
        composeTestRule.onNodeWithTag("social_panel_detail_THREADS").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_create_FB_EVENT").assertExists()
        composeTestRule.onNodeWithTag("open_navigation_drawer_button").assertExists()
        composeTestRule.onNodeWithTag("open_navigation_drawer_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sunrise_navigation_drawer").assertExists()
        composeTestRule.onNodeWithTag("drawer_threads_sso_button").assertExists()
        composeTestRule.onNodeWithTag("drawer_instagram_api_button").assertExists()
        composeTestRule.onNodeWithTag("drawer_fb_events_button").assertExists()
        composeTestRule.onNodeWithTag("drawer_new_window_button").assertExists()
        composeTestRule.onNodeWithTag("drawer_print_schedule_button").assertExists()
        composeTestRule.onNodeWithTag("drawer_wear_os_button").assertExists()

        // Verify Pixel Watch / Wear OS Companion Hub opens cleanly and renders live round preview + controls
        viewModel.setWearOsDialogOpen(true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wear_os_companion_dialog").assertExists()
        composeTestRule.onNodeWithTag("pixel_watch_live_preview").assertExists()
        composeTestRule.onNodeWithTag("wear_preview_tab_WEAR_TILE").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wear_preview_tab_COMPLICATION").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wear_sync_now_button").assertExists()
        composeTestRule.onNodeWithTag("close_wear_os_dialog_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wear_os_companion_dialog").assertDoesNotExist()

        // Exercise EventDetailDialog, EventEditorDialog, ConnectedIntegrationsDialog, DisplayScalingDialog
        val sampleEvent = viewModel.uiState.value.visibleEvents.first()
        viewModel.inspectEvent(sampleEvent)
        composeTestRule.waitForIdle()
        viewModel.updateRsvpStatus(sampleEvent.id, RsvpStatus.INTERESTED)
        composeTestRule.waitForIdle()
        viewModel.openEditEvent(sampleEvent)
        composeTestRule.waitForIdle()
        viewModel.closeEventEditor()
        viewModel.openCreateEvent(anchorDate)
        composeTestRule.waitForIdle()
        viewModel.closeEventEditor()
        viewModel.setIntegrationsSheetOpen(true)
        composeTestRule.waitForIdle()
        viewModel.setIntegrationsSheetOpen(false)
        viewModel.setDisplaySettingsOpen(true)
        composeTestRule.waitForIdle()
        viewModel.setDisplaySettingsOpen(false)
        viewModel.toggleSearchActive()
        viewModel.updateSearchQuery("Standup")
        composeTestRule.waitForIdle()
        viewModel.toggleSearchActive()
        viewModel.toggleTaskCompleted("task-flight-checkin")

        // 6. Switch through Day, Week, Month, and Multi-View Widget Studio
        viewModel.setViewMode(CalendarViewMode.DAY)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("day_view").assertExists()

        viewModel.setViewMode(CalendarViewMode.WEEK)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("week_view").assertExists()

        viewModel.setViewMode(CalendarViewMode.MONTH)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("month_view").assertExists()

        viewModel.setViewMode(CalendarViewMode.WIDGET_PREVIEW)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_preview_view").assertExists()

        // Exercise all 4 Widget Views inside the Widget Preview (Agenda, Day, Week, Month)
        viewModel.setWidgetViewMode(WidgetViewMode.AGENDA)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_body_AGENDA").assertExists()

        viewModel.setWidgetViewMode(WidgetViewMode.DAY)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_body_DAY").assertExists()

        viewModel.setWidgetViewMode(WidgetViewMode.WEEK)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_body_WEEK").assertExists()

        viewModel.setWidgetViewMode(WidgetViewMode.MONTH)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_body_MONTH").assertExists()

        // 7. Test Foldable Dual-Pane (Pixel Fold) collapsible Panels menu + optional 3rd panel placement + Tablet/Googlebook layouts
        viewModel.setViewMode(CalendarViewMode.AGENDA)
        viewModel.setLayoutOverrideMode(LayoutOverrideMode.FORCE_FOLDABLE_DUAL_PANE)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("foldable_dual_pane_workspace").assertExists()
        // Panels menu starts collapsed cleanly to preserve foldable screen real estate
        composeTestRule.onNodeWithTag("toggle_panels_menu_button").assertExists()
        composeTestRule.onNodeWithTag("panel_resize_controls_bar").assertDoesNotExist()
        // Expand Panels menu & dock the 3rd Event Descriptor panel on Pixel Fold (Bottom Dock, then Left Under Calendar)
        viewModel.togglePanelsControlMenu()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("panel_resize_controls_bar").assertExists()
        composeTestRule.onNodeWithTag("panels_menu_placement_BOTTOM_DOCK").assertExists()
        composeTestRule.onNodeWithTag("panels_menu_placement_LEFT_UNDER_CALENDAR").assertExists()
        composeTestRule.onNodeWithTag("collapse_panels_menu_button").assertExists()
        viewModel.setThirdPanelPlacement(com.droid.sunrisecalendar.model.ThirdPanelPlacement.BOTTOM_DOCK)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("third_panel_dock_BOTTOM_DOCK").assertExists()
        composeTestRule.onNodeWithTag("resize_handle_bottom_descriptor").assertExists()
        viewModel.setThirdPanelPlacement(com.droid.sunrisecalendar.model.ThirdPanelPlacement.LEFT_UNDER_CALENDAR)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("third_panel_dock_LEFT_UNDER_CALENDAR").assertExists()
        composeTestRule.onNodeWithTag("resize_handle_left_descriptor").assertExists()
        viewModel.setPanelsControlMenuExpanded(false)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("panel_resize_controls_bar").assertDoesNotExist()
        // Restore AUTO and verify Tablet/Googlebook 3-pane desktop
        viewModel.setThirdPanelPlacement(com.droid.sunrisecalendar.model.ThirdPanelPlacement.AUTO)
        viewModel.setLayoutOverrideMode(LayoutOverrideMode.FORCE_TABLET_GOOGLEBOOK)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("EVENT INSPECTOR").assertExists()
        composeTestRule.onNodeWithTag("resize_handle_calendar_main").assertExists()
        composeTestRule.onNodeWithTag("resize_handle_main_descriptor").assertExists()
        viewModel.setPanelsControlMenuExpanded(true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("panel_resize_controls_bar").assertExists()
        composeTestRule.onNodeWithTag("reset_panel_sizes_button").assertExists()
        viewModel.setPanelsControlMenuExpanded(false)
        composeTestRule.waitForIdle()

        // Verify Side Pane automatically resolves Google Maps links into a live Mini Map for FB Events
        viewModel.addFacebookEventFromUrl(
            eventUrl = "https://www.facebook.com/events/240240240",
            titleHint = "FB Rooftop Concert",
            date = anchorDate,
            location = "https://www.google.com/maps/place/Golden+Gate+Bridge/@37.8199,-122.4783,16z"
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sunrise_side_pane_inspector").assertExists()
        composeTestRule.onNodeWithTag("inspector_open_external_link_button").assertExists()
        composeTestRule.onNodeWithTag("inspector_clickable_event_url").assertExists()
        composeTestRule.onNodeWithTag("event_mini_map_card").assertExists()
        composeTestRule.onNodeWithTag("event_mini_map_label", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("event_mini_map_coords", useUnmergedTree = true).assertExists()

        // Verify collapsible Social Linking drawer shows real "Open Facebook" & per-event "Open ↗" launchers
        viewModel.setSocialIntegrationPanelExpanded(true)
        viewModel.selectActiveSocialPanelProvider(SsoProvider.FACEBOOK)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_panel_open_app_FACEBOOK").assertExists()
        viewModel.setSocialIntegrationPanelExpanded(false)
        composeTestRule.waitForIdle()

        // 8. Exercise Weather Location & One-Click Auto-Detect Live API Dialog
        viewModel.setWeatherLocationDialogOpen(true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("weather_location_dialog").assertExists()
        composeTestRule.onNodeWithTag("dialog_auto_detect_location_button").assertExists()
        composeTestRule.onNodeWithTag("dialog_search_city_input").assertExists()
        viewModel.setWeatherLocationDialogOpen(false)
        composeTestRule.waitForIdle()

        // 9. Open ONE Unified Settings & Theming Menu (also opened by setDisplaySettingsOpen) & verify Dark Mode, Fonts, Colors, Foldable Posture, UI Scale, 2FA QR, Passkeys, Sync & iCal .ics UI
        viewModel.setDisplaySettingsOpen(true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sunrise_settings_menu_dialog").assertExists()
        composeTestRule.onNodeWithTag("settings_section_jump_bar").assertExists()
        composeTestRule.onNodeWithTag("settings_section_header_1").assertExists()
        composeTestRule.onNodeWithTag("settings_jump_section_1").assertExists()
        composeTestRule.onNodeWithTag("settings_jump_section_10").assertExists()
        composeTestRule.onNodeWithTag("settings_dark_mode_switch").assertExists()
        composeTestRule.onNodeWithTag("settings_theme_mode_DARK").assertExists()
        composeTestRule.onNodeWithTag("settings_show_social_panel_switch").assertExists()
        composeTestRule.onNodeWithTag("settings_layout_mode_AUTO_DETECT").assertExists()
        composeTestRule.onNodeWithTag("settings_panels_section").assertExists()
        composeTestRule.onNodeWithTag("settings_show_panels_bar_switch").assertExists()
        composeTestRule.onNodeWithTag("settings_third_panel_placement_BOTTOM_DOCK").assertExists()
        composeTestRule.onNodeWithTag("settings_ui_scale_slider").assertExists()
        composeTestRule.onNodeWithTag("settings_ui_scale_readout").assertExists()
        composeTestRule.onNodeWithTag("settings_ui_scale_reset_button").assertExists()
        composeTestRule.onNodeWithTag("settings_ui_scale_STANDARD_100").assertExists()
        viewModel.setUiScaleFactor(1.15f)
        composeTestRule.waitForIdle()
        assertEquals(1.15f, viewModel.uiState.value.appCustomization.uiScaleFactor, 0.001f)
        viewModel.setUiScaleFactor(1.00f)
        composeTestRule.waitForIdle()
        viewModel.setAppThemeMode(com.droid.sunrisecalendar.model.AppThemeMode.DARK)
        composeTestRule.waitForIdle()
        viewModel.setAppFontFamily(AppFontFamily.TECH_MONO)
        viewModel.setAppThemeAccent(AppThemeAccent.ROSE_BERRY)
        viewModel.enableAndGenerateTwoFactorQr("alex.golden")
        viewModel.verifyTwoFactorCode("482910")
        viewModel.registerPasskeyForSso(SsoProvider.GOOGLE)
        viewModel.registerPasskeyForSso(SsoProvider.MICROSOFT)
        viewModel.loginAndSyncMicrosoftAccount("alex.rivera@outlook.com", "msal-token")
        viewModel.loginAndSyncGoogleAccount("mock.google.user@gmail.com", "mock-token")
        viewModel.syncGoogleTasksWithGoogleAccount()
        viewModel.setTimeZoneSync("America/New_York", autoSync = true)
        viewModel.importBuiltInSampleIcsCalendar()
        viewModel.createGoogleCalendarTask("Compose UI Synced Task", "Notes", anchorDate, "My Tasks")
        composeTestRule.waitForIdle()
        viewModel.setSettingsMenuOpen(false)
        composeTestRule.waitForIdle()

        // 10. Verify Quick-Create (+ Event / + Task / + Series) & Tag Filter Chips + SQLite v3 Persistence
        composeTestRule.onNodeWithTag("quick_create_EVENT").assertExists()
        composeTestRule.onNodeWithTag("quick_create_TASK").assertExists()
        composeTestRule.onNodeWithTag("quick_create_SERIES").assertExists()
        composeTestRule.onNodeWithTag("tag_filter_chip_#work").assertExists()

        viewModel.openCreateEvent(anchorDate, com.droid.sunrisecalendar.model.CreationEntryType.SERIES)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("event_editor_dialog").assertExists()
        viewModel.closeEventEditor()
        composeTestRule.waitForIdle()
    }

    @Test
    fun sqliteV3PersistsTagsUserEditsSeriesAndPostgresConfigAcrossReopen() {
        val anchorDate = LocalDate.of(2026, 11, 12)
        val dataSource1 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val repo1 = CalendarRepository(dataSource1, anchorDate = anchorDate)

        val customSeries = CalendarEvent(
            id = "",
            title = "SQLite v3 Series Event",
            description = "Persisted with tags and series",
            date = anchorDate,
            startTime = LocalTime.of(14, 0),
            endTime = LocalTime.of(15, 0),
            platform = IntegrationPlatform.GOOGLE_CALENDAR,
            color = EventColor.GOOGLE_BLUE,
            recurrence = RecurrenceRule.WEEKLY,
            tags = listOf("#work", "#launch"),
            customUserNotes = "Persisted user note",
            isModifiedByUser = true,
            entryType = com.droid.sunrisecalendar.model.CreationEntryType.SERIES,
            seriesInterval = 2,
            seriesMaxOccurrences = 6
        )
        val saved = repo1.saveEvent(customSeries)
        repo1.configurePostgresSync("https://sunrise.supabase.co/rest/v1", "test-api-key")
        val alerts = repo1.consumeDueStartingAlerts(anchorDate, LocalTime.of(13, 50))
        assertTrue(alerts.any { it.eventId == saved.id })
        val toastText = com.droid.sunrisecalendar.data.SunriseEventNotificationEngine
            .triggerAndroidEventStartingToastAndNotification(context, alerts.first { it.eventId == saved.id })
        assertTrue(toastText.contains("SQLite v3 Series Event"))

        // Reopen SQLite from scratch
        val dataSource2 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val repo2 = CalendarRepository(dataSource2, anchorDate = anchorDate)
        val reloaded = repo2.rawEvents.value.firstOrNull { it.id == saved.id }
        assertNotNull(reloaded)
        assertEquals(listOf("#work", "#launch"), reloaded!!.tags)
        assertEquals("Persisted user note", reloaded.customUserNotes)
        assertTrue(reloaded.isModifiedByUser)
        assertEquals(2, reloaded.seriesInterval)
        assertEquals(6, reloaded.seriesMaxOccurrences)
        assertTrue(repo2.loadPostgresSyncStatus().isConfigured)
        assertEquals("https://sunrise.supabase.co/rest/v1", repo2.loadPostgresSyncStatus().restBaseUrl)

        // Verify PostgreSQL JSON serialization & deserialization round-trip (uses real org.json under Robolectric)
        val pgJson = com.droid.sunrisecalendar.data.PostgresqlCloudSync.eventToJson(reloaded, "alex.rivera@gmail.com")
        val pgRestored = com.droid.sunrisecalendar.data.PostgresqlCloudSync.eventFromJson(pgJson)
        assertNotNull(pgRestored)
        assertEquals(reloaded.tags, pgRestored!!.tags)
        assertEquals("Persisted user note", pgRestored.customUserNotes)
        assertTrue(pgRestored.isModifiedByUser)
        assertEquals(2, pgRestored.seriesInterval)

        // Verify v1.7.0 SQLite v4 Social Auth Sessions, Batch Upsert & Google Sync Journal persistence across reopen
        repo2.authenticateSocialMediaAccount(SsoProvider.GOOGLE, "v170.google@gmail.com")
        repo2.authenticateSocialMediaAccount(SsoProvider.FACEBOOK, "fb.com/v170.user")
        repo2.authenticateSocialMediaAccount(SsoProvider.THREADS, "@v170.threads")

        val dataSource3 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val repo3 = CalendarRepository(dataSource3, anchorDate = anchorDate)
        val sessions = repo3.loadSocialAuthSessions()
        assertEquals(3, sessions.count { it.isConnected })
        assertTrue(sessions.any { it.provider == SsoProvider.THREADS && it.accountHandle == "@v170.threads" })
        val journal = repo3.loadGoogleSyncJournal()
        assertTrue(journal.isNotEmpty())
        val dbHealth = repo3.loadBackendDatabaseHealth()
        assertEquals(5, dbHealth.schemaVersion)
        assertEquals(3, dbHealth.activeSocialSessionsCount)
        assertTrue(dbHealth.googleSyncJournalEntriesCount >= 1)

        // Verify v1.8.0 SQLite v5 Recurrence Exception Scopes, EXDATEs, Sequence, ETag, SyncSeq & ACLs across reopen
        val day2 = anchorDate.plusDays(14)
        val day2Occurrence = repo3.eventsForDate(day2).first { it.id.startsWith(saved.id) }
        val exceptionSaved = repo3.saveEventWithScope(
            event = day2Occurrence.copy(
                title = "SQLite v5 Exception Instance",
                startTime = LocalTime.of(16, 0),
                endTime = LocalTime.of(17, 0)
            ),
            scope = com.droid.sunrisecalendar.model.RecurrenceEditScope.THIS_INSTANCE
        )
        assertEquals(saved.id, exceptionSaved.recurringEventId)
        assertEquals(day2.toString(), exceptionSaved.originalDateIso)

        val day3 = anchorDate.plusDays(28)
        val day3Occurrence = repo3.eventsForDate(day3).first { it.id.startsWith(saved.id) }
        repo3.deleteEventWithScope(
            eventId = day3Occurrence.id,
            scope = com.droid.sunrisecalendar.model.RecurrenceEditScope.THIS_INSTANCE
        )

        repo3.saveCalendarAclEntry(
            com.droid.sunrisecalendar.model.CalendarAclEntry(
                calendarId = "primary",
                granteeEmail = "colleague@sunrise.app",
                role = com.droid.sunrisecalendar.model.CalendarAclRole.WRITER
            )
        )

        val dataSource4 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val repo4 = CalendarRepository(dataSource4, anchorDate = anchorDate)
        val masterReloaded = repo4.rawEvents.value.first { it.id == saved.id }
        assertTrue(masterReloaded.exdatesIso.contains(day3.toString()))
        assertTrue(masterReloaded.etag.isNotBlank())
        assertTrue(masterReloaded.syncSeq > 0L)

        val exceptionReloaded = repo4.rawEvents.value.first { it.id == exceptionSaved.id }
        assertEquals(saved.id, exceptionReloaded.recurringEventId)
        assertEquals(day2.toString(), exceptionReloaded.originalDateIso)

        val pgExceptionJson = com.droid.sunrisecalendar.data.PostgresqlCloudSync.eventToJson(exceptionReloaded, "alex.rivera@gmail.com")
        val pgExceptionRestored = com.droid.sunrisecalendar.data.PostgresqlCloudSync.eventFromJson(pgExceptionJson)
        assertNotNull(pgExceptionRestored)
        assertEquals(saved.id, pgExceptionRestored!!.recurringEventId)
        assertEquals(day2.toString(), pgExceptionRestored.originalDateIso)

        val acls = repo4.loadCalendarAclEntries("primary")
        assertTrue(acls.any { it.granteeEmail == "colleague@sunrise.app" && it.role == com.droid.sunrisecalendar.model.CalendarAclRole.WRITER })

        // Verify v1.9.0 Chrome Custom Tabs Intent builder & Google Credential Manager Bundle on Android Context
        val customTabIntent = com.droid.sunrisecalendar.data.SunriseCustomTabsLauncher.buildCustomTabsIntent(
            context = context,
            url = "https://threads.net/oauth/authorize?client_id=test"
        )
        assertTrue(customTabIntent.hasExtra(com.droid.sunrisecalendar.data.SunriseCustomTabsLauncher.EXTRA_SESSION))
        assertTrue(customTabIntent.hasExtra(com.droid.sunrisecalendar.data.SunriseCustomTabsLauncher.EXTRA_TOOLBAR_COLOR))
        assertEquals(1, customTabIntent.getIntExtra(com.droid.sunrisecalendar.data.SunriseCustomTabsLauncher.EXTRA_TITLE_VISIBILITY_STATE, 0))

        val credSignInConfig = com.droid.sunrisecalendar.data.SunriseGoogleSignInBridge.buildCredentialManagerSignInConfig(
            serverClientId = "987654321-web.apps.googleusercontent.com",
            nonce = "robo-nonce-1"
        )
        val credBundle = com.droid.sunrisecalendar.data.SunriseGoogleSignInBridge.buildCredentialManagerBundle(credSignInConfig)
        assertEquals(
            "987654321-web.apps.googleusercontent.com",
            credBundle.getString("com.google.android.libraries.identity.googleid.BUNDLE_KEY_SERVER_CLIENT_ID")
        )

        // Verify v2.1.0 SQLite DeviceCalendarInfo, disabled IDs, default reminder/duration & AlarmManager scheduling
        dataSource4.saveDiscoveredDeviceCalendars(
            listOf(
                com.droid.sunrisecalendar.model.DeviceCalendarInfo(
                    calendarId = 77L,
                    accountName = "alex@outlook.com",
                    accountType = "com.microsoft.exchange",
                    displayName = "Outlook Calendar",
                    colorHex = 0xFF0078D4
                )
            )
        )
        dataSource4.saveDisabledDeviceCalendarIds(setOf(77L))
        dataSource4.saveAppCustomization(
            dataSource4.loadAppCustomization().copy(
                defaultReminderMinutes = 10,
                defaultEventDurationMinutes = 30
            )
        )
        val reloadedCals = dataSource4.loadDiscoveredDeviceCalendars()
        assertEquals(1, reloadedCals.size)
        assertEquals("Outlook Calendar", reloadedCals.first().displayName)
        assertFalse(reloadedCals.first().isEnabled)
        assertEquals(10, dataSource4.loadAppCustomization().defaultReminderMinutes)
        assertEquals(30, dataSource4.loadAppCustomization().defaultEventDurationMinutes)

        val scheduledCount = com.droid.sunrisecalendar.data.SunriseAlarmScheduler.scheduleUpcomingReminders(
            context = context,
            events = repo4.rawEvents.value
        )
        assertTrue(scheduledCount >= 0)

        // Verify v2.2.0 custom OAuth Client ID, OAuth refresh token & live ICS subscription persistence
        dataSource4.saveCustomOAuthClientId(SsoProvider.MICROSOFT, "entra-laptop-client-999")
        dataSource4.saveOAuthRefreshToken(SsoProvider.MICROSOFT, "msft-refresh-token-xyz")
        dataSource4.saveSubscribedIcsUrls(listOf("https://outlook.office365.com/owa/calendar/me/reachcalendar.ics"))
        assertEquals("entra-laptop-client-999", dataSource4.loadCustomOAuthClientId(SsoProvider.MICROSOFT))
        assertEquals("msft-refresh-token-xyz", dataSource4.loadOAuthRefreshToken(SsoProvider.MICROSOFT))
        assertEquals(1, dataSource4.loadSubscribedIcsUrls().size)

        // Verify v2.3.0 Outlook Contacts persistence in MicrosoftSyncSummary & Facebook Events Calendar sync
        val outlookSummaryWithContacts = dataSource4.loadMicrosoftSyncSummary().copy(
            microsoftAccountEmail = "alex.rivera@outlook.com",
            isMicrosoftLoggedIn = true,
            syncedContacts = listOf(
                com.droid.sunrisecalendar.model.OutlookContactItem(
                    id = "ms-contact-1",
                    displayName = "Alex Rivera",
                    email = "alex.rivera@contoso.com",
                    phone = "+1-415-555-0192",
                    jobTitleAndCompany = "Product Lead · Contoso",
                    birthdayIso = "1992-12-08"
                )
            )
        )
        dataSource4.saveMicrosoftSyncSummary(outlookSummaryWithContacts)
        dataSource4.close()

        val dataSource5 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val reloadedMsSummary = dataSource5.loadMicrosoftSyncSummary()
        assertEquals(1, reloadedMsSummary.syncedContactsCount)
        assertEquals("Alex Rivera", reloadedMsSummary.syncedContacts.first().displayName)
        assertEquals("alex.rivera@contoso.com", reloadedMsSummary.syncedContacts.first().email)
        assertEquals("1992-12-08", reloadedMsSummary.syncedContacts.first().birthdayIso)

        val repo5 = CalendarRepository(dataSource5, anchorDate = anchorDate)
        val fbWebCount = repo5.syncFacebookEventsCalendarFromWebPayload(
            """{"profileName":"Jordan Taylor","events":[{"id":"fbw-1","title":"Facebook Rooftop Meetup","startIso":"2026-11-18T19:00:00","rsvp":"Going"}]}"""
        )
        assertEquals(1, fbWebCount)
        assertTrue(repo5.rawEvents.value.any { it.title == "Facebook Rooftop Meetup" && it.platform == IntegrationPlatform.FACEBOOK })

        // Verify v2.4.0 Threads SSO web session & FB Event URL persistence across SQLite reopen
        val (threadsHandle, threadsCount) = repo5.syncThreadsFromWebPayload(
            """{"username":"@sunrise_dev","data":[{"id":"th-99","text":"Live Threads Q&A event at https://maps.google.com/?q=37.7749,-122.4194","timestamp":"2026-11-19T18:00:00+0000","username":"sunrise_dev"}]}"""
        )
        assertEquals("@sunrise_dev", threadsHandle)
        assertEquals(1, threadsCount)
        repo5.addFacebookEventFromUrl(
            eventUrl = "https://www.facebook.com/events/99887766",
            titleHint = "FB Live Art Night",
            date = anchorDate,
            location = "https://www.google.com/maps/place/Mission+Dolores+Park/@37.7596,-122.4269,16z"
        )
        dataSource5.close()

        val dataSource6 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val repo6 = CalendarRepository(dataSource6, anchorDate = anchorDate)
        assertTrue(repo6.loadSocialAuthSessions().any { it.provider == SsoProvider.THREADS && it.accountHandle == "@sunrise_dev" && it.isConnected })
        assertTrue(repo6.rawEvents.value.any { it.title == "FB Live Art Night" && it.platform == IntegrationPlatform.FACEBOOK })
        // Verify v2.5.0 Dark Mode themeMode & Instagram API session persistence across SQLite reopen
        dataSource6.saveAppCustomization(
            dataSource6.loadAppCustomization().copy(themeMode = com.droid.sunrisecalendar.model.AppThemeMode.DARK)
        )
        val (igHandle, igCount) = repo6.syncInstagramFromWebPayload(
            """{"username":"@sunrise_ig","data":[{"id":"ig-55","caption":"Live Instagram Sunset Show on Dec 20 at 6pm #event","timestamp":"2026-11-20T18:00:00+0000","username":"sunrise_ig"}]}"""
        )
        assertEquals("@sunrise_ig", igHandle)
        assertEquals(1, igCount)
        dataSource6.close()

        val dataSource7 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val repo7 = CalendarRepository(dataSource7, anchorDate = anchorDate)
        assertEquals(com.droid.sunrisecalendar.model.AppThemeMode.DARK, dataSource7.loadAppCustomization().themeMode)
        assertTrue(repo7.loadSocialAuthSessions().any { it.provider == SsoProvider.INSTAGRAM && it.accountHandle == "@sunrise_ig" && it.isConnected })

        // Verify v2.6.0-v2.8.0 collapsible social panel + resizable 3-panel dimensions persistence + widget theme & resized options update
        dataSource7.saveAppCustomization(
            dataSource7.loadAppCustomization().copy(
                themeMode = com.droid.sunrisecalendar.model.AppThemeMode.LIGHT,
                showSocialIntegrationPanel = true,
                weatherLocationName = "Austin, TX",
                weatherLatitude = 30.2672,
                weatherLongitude = -97.7431,
                calendarPanelWidthDp = 356f,
                inspectorPanelWidthDp = 344f,
                mainEventsPanelWeight = 1.45f,
                compactCalendarHeightDp = 250f,
                compactEventDescriptorHeightFraction = 0.85f,
                uiScaleFactor = 1.20f
            )
        )
        dataSource7.close()

        val dataSource8 = SqliteCalendarDataSource(context, anchorDate = anchorDate)
        val reloadedV26Config = dataSource8.loadAppCustomization()
        assertEquals(com.droid.sunrisecalendar.model.AppThemeMode.LIGHT, reloadedV26Config.themeMode)
        assertTrue(reloadedV26Config.showSocialIntegrationPanel)
        assertEquals("Austin, TX", reloadedV26Config.weatherLocationName)
        assertEquals(356f, reloadedV26Config.calendarPanelWidthDp, 0.01f)
        assertEquals(344f, reloadedV26Config.inspectorPanelWidthDp, 0.01f)
        assertEquals(1.45f, reloadedV26Config.mainEventsPanelWeight, 0.01f)
        assertEquals(250f, reloadedV26Config.compactCalendarHeightDp, 0.01f)
        assertEquals(0.85f, reloadedV26Config.compactEventDescriptorHeightFraction, 0.01f)
        assertEquals(1.20f, reloadedV26Config.uiScaleFactor, 0.01f)
        assertFalse(
            SunriseWidgetProvider.resolveWidgetIsDark(
                context = context,
                appConfig = reloadedV26Config,
                widgetConfig = dataSource8.loadWidgetCustomization()
            )
        )
        val widgetManager = AppWidgetManager.getInstance(context)
        val shadowWidgetManager = Shadows.shadowOf(widgetManager)
        val createdWidgetId = shadowWidgetManager.createWidget(
            SunriseWidgetProvider::class.java,
            R.layout.widget_sunrise_agenda
        )
        val compactOptions = android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130)
        }
        SunriseWidgetProvider.updateAppWidget(context, widgetManager, createdWidgetId, compactOptions)
        val renderedView = shadowWidgetManager.getViewFor(createdWidgetId)
        assertNotNull(renderedView)
        val weatherSubtitle = renderedView.findViewById<TextView>(R.id.widget_weather_subtitle)
        assertTrue(weatherSubtitle.text.toString().contains("Austin, TX"))
        val summaryBar = renderedView.findViewById<TextView>(R.id.widget_mode_summary_bar)
        assertTrue(summaryBar.text.toString().contains("LIGHT"))

        // Verify clicking the widget '+' button fires ACTION_WIDGET_ADD_EVENT to open the New Event editor
        val addButton = renderedView.findViewById<android.view.View>(R.id.widget_add_button)
        assertNotNull(addButton)
        addButton.performClick()
        val startedByWidgetAdd = Shadows.shadowOf(context as android.app.Application).nextStartedActivity
        assertNotNull(startedByWidgetAdd)
        assertEquals(SunriseWidgetProvider.ACTION_WIDGET_ADD_EVENT, startedByWidgetAdd.action)
        assertEquals(MainActivity::class.java.name, startedByWidgetAdd.component?.className)

        // Verify ExternalEventLinkLauncher actually fires ACTION_VIEW for Facebook & Threads links
        val fbEvent = com.droid.sunrisecalendar.model.CalendarEvent(
            id = "fb-launch-1",
            title = "Sunset Vinyl Social",
            date = anchorDate,
            startTime = LocalTime.of(18, 0),
            endTime = LocalTime.of(20, 0),
            platform = IntegrationPlatform.FACEBOOK,
            socialHandle = "fb.com/events/sunset-vinyl"
        )
        val launchResult = com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.launchEvent(context, fbEvent)
        assertTrue(launchResult.launched)
        assertEquals("https://fb.com/events/sunset-vinyl", launchResult.resolvedUrl)
        val startedExternal = Shadows.shadowOf(context as android.app.Application).nextStartedActivity
        assertNotNull(startedExternal)
        assertEquals(android.content.Intent.ACTION_VIEW, startedExternal.action)
        assertEquals("https://fb.com/events/sunset-vinyl", startedExternal.dataString)
        dataSource8.close()
    }

    @Test
    fun settingsPurgeAllAccounts_requiresTypedVerificationBeforePurging() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val viewModel = CalendarViewModel(repo, initialDate = anchorDate)
        viewModel.completeOnboarding()
        viewModel.loginAndSyncGoogleAccount("verify.user@gmail.com", "token-g")
        viewModel.authenticateSocialMediaAccount(SsoProvider.FACEBOOK, "verify.fb")
        viewModel.setSettingsMenuOpen(true)

        composeTestRule.setContent {
            SunriseCalendarTheme {
                SunriseCalendarApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Scroll to Section 12 and tap "Purge All Connected Accounts"
        composeTestRule.onNodeWithTag("settings_menu_scroll_list")
            .performScrollToNode(hasTestTag("settings_purge_all_accounts_button"))
        composeTestRule.onNodeWithTag("settings_purge_all_accounts_button").performClick()
        composeTestRule.waitForIdle()

        // Verification dialog must appear and accounts must NOT be purged yet
        composeTestRule.onNodeWithTag("settings_purge_accounts_verification_dialog").assertExists()
        assertTrue(viewModel.uiState.value.googleSyncSummary.isGoogleLoggedIn)
        composeTestRule.onNodeWithTag("settings_purge_confirm_button").assertIsNotEnabled()

        // Typing PURGE unlocks the confirm button and completes the purge
        composeTestRule.onNodeWithTag("settings_purge_verify_input").performTextInput("PURGE")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_purge_confirm_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("settings_purge_confirm_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_purge_accounts_verification_dialog").assertDoesNotExist()
        assertFalse(viewModel.uiState.value.googleSyncSummary.isGoogleLoggedIn)
        assertTrue(viewModel.uiState.value.socialAuthSessions.none { it.isConnected })
    }

    @Test
    fun settingsMenu_collapsesNonSocialSsoLoginsAndProvidesGitHubIssueFeedbackForm() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val viewModel = CalendarViewModel(repo, initialDate = anchorDate)
        viewModel.completeOnboarding()
        viewModel.setSettingsMenuOpen(true)

        composeTestRule.setContent {
            SunriseCalendarTheme {
                SunriseCalendarApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Quick-jump bar exposes Feedback (10) and Purge (11)
        composeTestRule.onNodeWithTag("settings_jump_section_10").assertExists()
        composeTestRule.onNodeWithTag("settings_jump_section_11").assertExists()

        // Scroll to Section 6 (Social Logins + collapsed non-social SSO menu)
        composeTestRule.onNodeWithTag("settings_menu_scroll_list")
            .performScrollToNode(hasTestTag("settings_non_social_sso_menu_toggle"))
        composeTestRule.onNodeWithTag("settings_social_logins_card").assertExists()
        composeTestRule.onNodeWithTag("settings_real_oauth_facebook_button").assertExists()
        composeTestRule.onNodeWithTag("settings_real_oauth_instagram_button").assertExists()
        composeTestRule.onNodeWithTag("settings_real_oauth_threads_button").assertExists()

        // Non-social legacy SSO logins (Google & Microsoft) are collapsed by default
        composeTestRule.onNodeWithTag("settings_non_social_sso_menu_content").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_real_oauth_google_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_real_oauth_microsoft_button").assertDoesNotExist()

        // Tapping the collapsed menu expands Google & Microsoft 365 SSO controls
        composeTestRule.onNodeWithTag("settings_non_social_sso_menu_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_non_social_sso_menu_content").assertExists()
        composeTestRule.onNodeWithTag("settings_real_oauth_google_button").assertExists()
        composeTestRule.onNodeWithTag("settings_real_oauth_microsoft_button").assertExists()

        // Scroll to Section 10: Bug Reports & Feature Requests (GitHub Issue Tracker)
        composeTestRule.onNodeWithTag("settings_menu_scroll_list")
            .performScrollToNode(hasTestTag("settings_github_feedback_section"))
        composeTestRule.onNodeWithTag("settings_feedback_type_BUG_REPORT").assertExists()
        composeTestRule.onNodeWithTag("settings_feedback_type_FEATURE_REQUEST").assertExists()
        composeTestRule.onNodeWithTag("settings_feedback_title_input").assertExists()
        composeTestRule.onNodeWithTag("settings_feedback_description_input").assertExists()
        composeTestRule.onNodeWithTag("settings_feedback_steps_input").assertExists()
        composeTestRule.onNodeWithTag("settings_feedback_diagnostics_switch").assertExists()
        composeTestRule.onNodeWithTag("settings_submit_github_issue_button").assertExists()
        composeTestRule.onNodeWithTag("settings_view_github_issues_button").assertExists()

        // Switch to Feature Request, fill fields, and copy formatted report
        composeTestRule.onNodeWithTag("settings_feedback_type_FEATURE_REQUEST").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_feedback_title_input").performScrollTo().performTextInput("Add weekly weather digest")
        composeTestRule.onNodeWithTag("settings_feedback_description_input").performScrollTo().performTextInput("Show 5-day forecast in Week view.")
        composeTestRule.onNodeWithTag("settings_copy_github_issue_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_feedback_status_banner").assertExists()
    }

    @Test
    fun todayDateButton_movesMiniCalendarAndAgendaDayWeekMonthViewsToToday() {
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val viewModel = CalendarViewModel(repo, initialDate = anchorDate)
        viewModel.completeOnboarding()

        composeTestRule.setContent {
            SunriseCalendarTheme {
                SunriseCalendarApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        val distantDate = anchorDate.plusMonths(2).withDayOfMonth(10)

        // 1. Agenda View + Mini Calendar
        viewModel.setViewMode(CalendarViewMode.AGENDA)
        viewModel.selectDate(distantDate)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_date_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(anchorDate, viewModel.uiState.value.selectedDate)
        composeTestRule.onNodeWithTag("mini_month_selected_$anchorDate").assertExists()
        composeTestRule.onNodeWithTag("agenda_day_section_$anchorDate").assertExists()
        composeTestRule.onNodeWithTag("agenda_day_header_$anchorDate", useUnmergedTree = true).assertExists()

        // 2. Day View + Mini Calendar
        viewModel.setViewMode(CalendarViewMode.DAY)
        viewModel.selectDate(distantDate)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_date_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(anchorDate, viewModel.uiState.value.selectedDate)
        composeTestRule.onNodeWithTag("mini_month_selected_$anchorDate").assertExists()
        composeTestRule.onNodeWithTag("day_view_date_title").assertExists()

        // 3. Week View (7-day strip + hourly grid move to today's week)
        viewModel.setViewMode(CalendarViewMode.WEEK)
        viewModel.selectDate(distantDate)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_date_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(anchorDate, viewModel.uiState.value.selectedDate)
        assertTrue(viewModel.uiState.value.weekDates.contains(anchorDate))
        composeTestRule.onNodeWithTag("week_day_header_$anchorDate").assertExists()

        // 4. Month View (full 6-week grid replaces compact mini-month on phone)
        viewModel.setViewMode(CalendarViewMode.MONTH)
        viewModel.selectDate(distantDate)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_date_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(anchorDate, viewModel.uiState.value.selectedDate)
        assertTrue(viewModel.uiState.value.monthGridDates.contains(anchorDate))
        composeTestRule.onNodeWithTag("month_cell_$anchorDate").assertExists()
        composeTestRule.onNodeWithTag("month_selected_day_header").assertExists()

        // 5. Dual-Pane Foldable/Desktop Mode: persistent left Mini Calendar stays synced alongside Month & Week
        viewModel.setLayoutOverrideMode(LayoutOverrideMode.FORCE_FOLDABLE_DUAL_PANE)
        viewModel.setViewMode(CalendarViewMode.WEEK)
        viewModel.selectDate(distantDate)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_date_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mini_month_selected_$anchorDate").assertExists()
        composeTestRule.onNodeWithTag("week_day_header_$anchorDate").assertExists()
    }

    @Test
    fun passkeyCredentialManagerPayloads_settingsPasskeyHub_andSidebarGoogleGmailEmailWork() {
        // 1. Verify W3C WebAuthn JSON generation for Google, 1Password, and Apple Passkeys
        val googleCreateJson = org.json.JSONObject(
            com.droid.sunrisecalendar.data.PasskeyCredentialManagerService.buildCreatePasskeyRequestJson(
                username = "aeon.user@gmail.com",
                displayName = "AeonZeroX",
                providerSystem = com.droid.sunrisecalendar.data.PasskeyProviderSystem.GOOGLE_PASSKEY
            )
        )
        assertEquals("aeonzerox.github.io", googleCreateJson.getJSONObject("rp").getString("id"))
        assertEquals("Golden Calendar", googleCreateJson.getJSONObject("rp").getString("name"))
        assertEquals("aeon.user@gmail.com", googleCreateJson.getJSONObject("user").getString("name"))
        assertEquals("platform", googleCreateJson.getJSONObject("authenticatorSelection").getString("authenticatorAttachment"))
        assertEquals("required", googleCreateJson.getJSONObject("authenticatorSelection").getString("residentKey"))

        val onePasswordCreateJson = org.json.JSONObject(
            com.droid.sunrisecalendar.data.PasskeyCredentialManagerService.buildCreatePasskeyRequestJson(
                username = "aeon.user@gmail.com",
                displayName = "AeonZeroX",
                providerSystem = com.droid.sunrisecalendar.data.PasskeyProviderSystem.ONE_PASSWORD
            )
        )
        assertFalse(onePasswordCreateJson.getJSONObject("authenticatorSelection").has("authenticatorAttachment"))
        assertEquals("client-device", onePasswordCreateJson.getJSONArray("hints").getString(0))

        val appleCreateJson = org.json.JSONObject(
            com.droid.sunrisecalendar.data.PasskeyCredentialManagerService.buildCreatePasskeyRequestJson(
                username = "aeon.user@gmail.com",
                displayName = "AeonZeroX",
                providerSystem = com.droid.sunrisecalendar.data.PasskeyProviderSystem.APPLE_ICLOUD_PASSKEY
            )
        )
        assertEquals("cross-platform", appleCreateJson.getJSONObject("authenticatorSelection").getString("authenticatorAttachment"))
        assertEquals("hybrid", appleCreateJson.getJSONArray("hints").getString(0))

        val appleGetJson = org.json.JSONObject(
            com.droid.sunrisecalendar.data.PasskeyCredentialManagerService.buildGetPasskeyRequestJson(
                providerSystem = com.droid.sunrisecalendar.data.PasskeyProviderSystem.APPLE_ICLOUD_PASSKEY
            )
        )
        assertEquals("aeonzerox.github.io", appleGetJson.getString("rpId"))
        assertEquals("hybrid", appleGetJson.getJSONArray("hints").getString(0))

        val parsedCred = com.droid.sunrisecalendar.data.PasskeyCredentialManagerService.parseRegistrationResponseToCredential(
            responseJson = """{"id":"cred_1password_abc","rawId":"cred_1password_abc","authenticatorAttachment":"platform"}""",
            accountLabel = "aeon.user@gmail.com",
            providerSystem = com.droid.sunrisecalendar.data.PasskeyProviderSystem.ONE_PASSWORD
        )
        assertNotNull(parsedCred)
        assertEquals("cred_1password_abc", parsedCred!!.credentialId)
        assertTrue(parsedCred.providerOrAccount.contains("1Password Passkeys"))

        // 2. Verify Sidebar Menu (Dual-Pane Sidebar) shows connected Google/Gmail email right under Golden Calendar
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val viewModel = CalendarViewModel(repo, initialDate = anchorDate)
        viewModel.completeOnboarding()
        viewModel.loginAndSyncGoogleAccount("aeon.user@gmail.com", "oauth-token")
        viewModel.setLayoutOverrideMode(LayoutOverrideMode.FORCE_FOLDABLE_DUAL_PANE)

        val triggeredProviders = mutableListOf<com.droid.sunrisecalendar.data.PasskeyProviderSystem>()
        composeTestRule.setContent {
            SunriseCalendarTheme {
                SunriseCalendarApp(
                    viewModel = viewModel,
                    onCreateSystemPasskey = { triggeredProviders.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sidebar_primary_email", useUnmergedTree = true)
            .assertExists()
            .assertTextContains("aeon.user@gmail.com", substring = true)
        composeTestRule.onNodeWithTag("drawer_primary_email", useUnmergedTree = true)
            .assertExists()
            .assertTextContains("aeon.user@gmail.com", substring = true)

        // 3. Verify Settings Section 5 exposes Google, 1Password & Apple Passkeys with First-Time Setup Steps
        viewModel.setSettingsMenuOpen(true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_menu_scroll_list")
            .performScrollToNode(hasTestTag("settings_passkey_ecosystems_hub"))

        composeTestRule.onNodeWithTag("settings_passkey_provider_GOOGLE_PASSKEY").assertExists()
        composeTestRule.onNodeWithTag("settings_passkey_provider_ONE_PASSWORD").assertExists()
        composeTestRule.onNodeWithTag("settings_passkey_provider_APPLE_ICLOUD_PASSKEY").assertExists()
        composeTestRule.onNodeWithTag("settings_passkey_first_time_steps").assertExists()
        composeTestRule.onNodeWithTag("settings_open_android_passkey_settings_button").assertExists()

        // Switch to 1Password & Apple Passkeys and verify Create Passkey dispatches the selected ecosystem
        composeTestRule.onNodeWithTag("settings_passkey_provider_ONE_PASSWORD").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_create_system_passkey_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_passkey_provider_APPLE_ICLOUD_PASSKEY").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_create_system_passkey_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            listOf(
                com.droid.sunrisecalendar.data.PasskeyProviderSystem.ONE_PASSWORD,
                com.droid.sunrisecalendar.data.PasskeyProviderSystem.APPLE_ICLOUD_PASSKEY
            ),
            triggeredProviders
        )
    }

    @Test
    fun settingsProfileTab_customizesUserAccountAndSevenDayOpenMeteoForecastMapsExactDates() {
        // 1. Parse real 7-day Open-Meteo JSON and verify each day in the week gets its exact forecast
        val sampleJson = """
            {
              "current": { "temperature_2m": 67.2, "relative_humidity_2m": 58, "wind_speed_10m": 8.4, "weather_code": 0 },
              "daily": {
                "time": [
                  "$anchorDate",
                  "${anchorDate.plusDays(1)}",
                  "${anchorDate.plusDays(2)}",
                  "${anchorDate.plusDays(3)}",
                  "${anchorDate.plusDays(4)}",
                  "${anchorDate.plusDays(5)}",
                  "${anchorDate.plusDays(6)}"
                ],
                "temperature_2m_max": [70.0, 64.0, 57.0, 61.0, 66.0, 72.0, 75.0],
                "temperature_2m_min": [54.0, 50.0, 47.0, 49.0, 52.0, 55.0, 58.0],
                "weather_code": [0, 2, 61, 3, 1, 0, 0]
              }
            }
        """.trimIndent()
        val parsedMap = com.droid.sunrisecalendar.data.LiveWeatherService.parseSevenDayOpenMeteoForecast(
            json = sampleJson,
            locationName = "San Francisco, CA",
            referenceToday = anchorDate
        )
        assertEquals(7, parsedMap.size)
        val day2 = parsedMap[anchorDate.plusDays(2)]
        assertNotNull(day2)
        assertEquals(57, day2!!.afternoonTempF)
        assertEquals(com.droid.sunrisecalendar.model.WeatherCondition.LIGHT_RAIN, day2.condition)
        assertTrue(day2.isForecastAvailable)

        // 2. Verify Settings Profile Tab UI lets the user customize name, email, bio, preset & persists to state
        val repo = CalendarRepository(InMemoryCalendarDataSource(anchorDate), anchorDate = anchorDate)
        val viewModel = CalendarViewModel(repo, initialDate = anchorDate)
        viewModel.completeOnboarding()
        viewModel.setSettingsMenuOpen(true)

        composeTestRule.setContent {
            SunriseCalendarTheme {
                SunriseCalendarApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_tab_profile").assertExists().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_profile_tab_content").assertExists()
        composeTestRule.onNodeWithTag("settings_profile_pick_photo_button").assertExists()

        composeTestRule.onNodeWithTag("settings_profile_preset_INITIALS_TEAL").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_profile_display_name_input").performScrollTo().performTextInput("AeonZeroX")
        composeTestRule.onNodeWithTag("settings_profile_email_input").performScrollTo().performTextInput("aeon.tab@gmail.com")
        composeTestRule.onNodeWithTag("settings_profile_bio_input").performScrollTo().performTextInput("Lead Mobile Engineer")
        composeTestRule.onNodeWithTag("settings_profile_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_profile_saved_banner").assertExists()
        assertEquals("AeonZeroX", viewModel.uiState.value.userProfile.displayName)
        assertEquals("aeon.tab@gmail.com", viewModel.uiState.value.userProfile.email)
        assertEquals("Lead Mobile Engineer", viewModel.uiState.value.userProfile.bio)
        assertEquals("INITIALS_TEAL", viewModel.uiState.value.userProfile.avatarPreset)
    }
}
