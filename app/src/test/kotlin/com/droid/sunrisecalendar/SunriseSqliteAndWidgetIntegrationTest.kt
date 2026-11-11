package com.droid.sunrisecalendar

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.InMemoryCalendarDataSource
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CalendarViewMode
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.ui.CalendarViewModel
import com.droid.sunrisecalendar.ui.SunriseCalendarApp
import com.droid.sunrisecalendar.ui.theme.SunriseCalendarTheme
import com.droid.sunrisecalendar.widget.SunriseWidgetProvider
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun sqliteDataSource_persistsEventsAndPlatformAccountToggles() {
        val dbSource = SqliteCalendarDataSource(context, anchorDate = anchorDate)

        val initialEvents = dbSource.loadEvents()
        assertTrue(initialEvents.isNotEmpty())
        assertTrue(initialEvents.any { it.platform == IntegrationPlatform.FACEBOOK })
        assertTrue(initialEvents.any { it.platform == IntegrationPlatform.THREADS })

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
            attendees = listOf("Ivy Chen", "Maya Lin"),
            reminderMinutes = 15,
            isCompleted = false
        )

        dbSource.upsertEvent(customEvent)
        val afterInsert = dbSource.loadEvents()
        val fetched = afterInsert.first { it.id == "sqlite-test-event" }
        assertEquals("Threads & Facebook Cross-Platform Launch", fetched.title)
        assertEquals(IntegrationPlatform.THREADS, fetched.platform)
        assertEquals(listOf("Ivy Chen", "Maya Lin"), fetched.attendees)

        dbSource.updatePlatformEnabled(IntegrationPlatform.FACEBOOK, false)
        val accounts = dbSource.loadPlatformAccounts()
        val fbAccount = accounts.first { it.platform == IntegrationPlatform.FACEBOOK }
        assertFalse(fbAccount.isEnabled)

        dbSource.updatePlatformLogin(IntegrationPlatform.THREADS, "@foldable.threads", true)
        val updatedThreads = dbSource.loadPlatformAccounts().first { it.platform == IntegrationPlatform.THREADS }
        assertEquals("@foldable.threads", updatedThreads.accountHandle)
        assertTrue(updatedThreads.isEnabled)

        dbSource.setOnboardingCompleted(true)
        assertTrue(dbSource.isOnboardingCompleted())

        dbSource.deleteEvent("sqlite-test-event")
        assertFalse(dbSource.loadEvents().any { it.id == "sqlite-test-event" })
        dbSource.close()
    }

    @Test
    fun sunriseWidgetProvider_updatesAppWidgetWithoutError() {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowWidgetManager = Shadows.shadowOf(appWidgetManager)
        val widgetId = shadowWidgetManager.createWidget(
            SunriseWidgetProvider::class.java,
            R.layout.widget_sunrise_agenda
        )
        SunriseWidgetProvider.updateAppWidget(context, appWidgetManager, widgetId)
        SunriseWidgetProvider.refreshAllWidgets(context)
    }

    @Test
    fun composeApp_rendersOnboardingAndAllCalendarViewsAndFoldableModes() {
        val dataSource = InMemoryCalendarDataSource(anchorDate = anchorDate)
        val repository = CalendarRepository(dataSource = dataSource, anchorDate = anchorDate)
        val viewModel = CalendarViewModel(repository = repository, initialDate = anchorDate)

        composeTestRule.setContent {
            SunriseCalendarTheme {
                SunriseCalendarApp(viewModel = viewModel)
            }
        }

        // First launch shows onboarding & platform login dialog
        composeTestRule.onNodeWithTag("onboarding_screen").assertExists()
        viewModel.openPlatformLoginPrompt(IntegrationPlatform.THREADS)
        composeTestRule.waitForIdle()
        viewModel.loginToPlatform(IntegrationPlatform.THREADS, "@sunrise.live")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("complete_onboarding_button").performClick()

        // Main Agenda view rendered
        composeTestRule.onNodeWithTag("agenda_list").assertExists()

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
        viewModel.toggleWidgetWeather()
        viewModel.toggleWidgetSocialBadges()
        viewModel.toggleMiniMonthExpanded()
        viewModel.toggleMiniMonthExpanded()

        // Switch through Day, Week, Month, and Widget Preview views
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

        // Test Foldable Dual-Pane & Tablet/Googlebook layouts
        viewModel.setViewMode(CalendarViewMode.AGENDA)
        viewModel.setLayoutOverrideMode(LayoutOverrideMode.FORCE_FOLDABLE_DUAL_PANE)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("foldable_dual_pane_workspace").assertExists()

        viewModel.setLayoutOverrideMode(LayoutOverrideMode.FORCE_TABLET_GOOGLEBOOK)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("EVENT INSPECTOR").assertExists()
    }
}
