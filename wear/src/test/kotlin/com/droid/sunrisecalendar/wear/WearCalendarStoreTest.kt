package com.droid.sunrisecalendar.wear

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class WearCalendarStoreTest {

    private lateinit var context: Context
    private val today = LocalDate.of(2026, 12, 17)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(WearCalendarStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun parseSaveAndMutateWearSnapshot_supportsRsvpTaskToggleQuickAddAndCountdown() {
        val phoneJson = """
            {
              "version": 1,
              "updatedAtMs": 1797537600000,
              "todayIso": "2026-12-17",
              "accentHex": 4294924854,
              "showWeatherOnTile": true,
              "hapticReminders": true,
              "quickActionsEnabled": true,
              "complicationStyle": "WEATHER_AND_NEXT",
              "weather": {
                "location": "San Francisco, CA",
                "tempDisplay": "71°F",
                "icon": "☀️",
                "condition": "Sunny",
                "summary": "71°F · Sunny"
              },
              "events": [
                {
                  "id": "ev-1",
                  "title": "Pixel Watch Design Review",
                  "date": "2026-12-17",
                  "startTime": "10:00",
                  "endTime": "10:45",
                  "timeRange": "10:00 AM – 10:45 AM",
                  "isAllDay": false,
                  "location": "Studio 4B",
                  "platform": "GOOGLE_CALENDAR",
                  "platformLabel": "GCal",
                  "colorHex": 4282549748,
                  "rsvp": "GOING",
                  "isTask": false,
                  "isCompleted": false
                },
                {
                  "id": "task-1",
                  "title": "Charge Pixel Watch",
                  "date": "2026-12-17",
                  "startTime": "18:00",
                  "endTime": "18:30",
                  "timeRange": "6:00 PM – 6:30 PM",
                  "isAllDay": false,
                  "location": "",
                  "platform": "TASKS",
                  "platformLabel": "Task",
                  "colorHex": 4278239141,
                  "rsvp": "GOING",
                  "isTask": true,
                  "isCompleted": false
                }
              ]
            }
        """.trimIndent()

        WearCalendarStore.saveSnapshotJson(context, phoneJson)
        val loaded = WearCalendarStore.loadSnapshot(context)
        assertEquals(2, loaded.events.size)
        assertEquals("71°F", loaded.weather.tempDisplay)
        assertEquals("San Francisco, CA", loaded.weather.location)

        val next = WearCalendarStore.nextUpcomingEvent(loaded, today = today, nowTime = LocalTime.of(9, 40))
        assertNotNull(next)
        assertEquals("ev-1", next!!.id)
        assertEquals("In 20 min", WearCalendarStore.formatCountdownLabel(next, today = today, nowTime = LocalTime.of(9, 40)))

        // 1-tap RSVP from watch persists offline
        val afterRsvp = WearCalendarStore.updateEventRsvpLocally(context, "ev-1", "MAYBE")
        assertEquals("MAYBE", afterRsvp.events.first { it.id == "ev-1" }.rsvp)

        // 1-tap Task completion updates daily progress ring for watch face complication
        val afterTask = WearCalendarStore.toggleTaskLocally(context, "task-1")
        assertTrue(afterTask.events.first { it.id == "task-1" }.isCompleted)
        val (done, total) = WearCalendarStore.dailyProgressFraction(afterTask, today = today)
        assertEquals(1, done)
        assertEquals(2, total)

        // Quick-add on watch persists & adds to top of agenda
        val afterQuick = WearCalendarStore.addQuickEventLocally(
            context = context,
            title = "Focus Sprint",
            durationMinutes = 15,
            today = today,
            nowTime = LocalTime.of(11, 0)
        )
        assertEquals(3, afterQuick.events.size)
        assertEquals("Focus Sprint", afterQuick.events.first().title)

        // Verify action JSON builders
        assertTrue(WearCalendarStore.buildRsvpActionJson("ev-1", "GOING").contains("\"rsvp\":\"GOING\""))
        assertTrue(WearCalendarStore.buildToggleTaskActionJson("task-1").contains("\"eventId\":\"task-1\""))
        assertTrue(WearCalendarStore.buildQuickEventActionJson("Coffee", 30).contains("\"durationMinutes\":30"))
        assertTrue(WearCalendarStore.buildSnoozeActionJson("ev-1", 10).contains("\"snoozeMinutes\":10"))
    }
}
