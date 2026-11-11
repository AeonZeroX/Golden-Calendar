package com.droid.sunrisecalendar.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.UiScalePreset
import java.time.LocalDate
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONObject

class SqliteCalendarDataSource(
    context: Context,
    private val anchorDate: LocalDate = LocalDate.now()
) : SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION),
    CalendarDataSource {

    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_EVENTS (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                date_iso TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                is_all_day INTEGER NOT NULL,
                location TEXT NOT NULL,
                platform TEXT NOT NULL,
                color TEXT NOT NULL,
                recurrence TEXT NOT NULL,
                rsvp_status TEXT NOT NULL,
                social_handle TEXT NOT NULL,
                meeting_url TEXT NOT NULL,
                attendees_csv TEXT NOT NULL,
                reminder_minutes INTEGER NOT NULL,
                is_completed INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_PLATFORMS (
                platform TEXT PRIMARY KEY,
                account_handle TEXT NOT NULL,
                is_enabled INTEGER NOT NULL,
                synced_count INTEGER NOT NULL,
                last_synced_label TEXT NOT NULL
            )
            """.trimIndent()
        )

        SunriseSeedData.defaultPlatformAccounts().forEach { account ->
            db.insert(TABLE_PLATFORMS, null, account.toContentValues())
        }
        SunriseSeedData.initialEvents(anchorDate).forEach { event ->
            db.insert(TABLE_EVENTS, null, event.toContentValues())
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_EVENTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PLATFORMS")
        onCreate(db)
    }

    override fun loadEvents(): List<CalendarEvent> =
        try {
            loadEventsFromSqlite()
        } catch (t: Throwable) {
            loadEventsFromPrefsFallback()
        }

    override fun upsertEvent(event: CalendarEvent) {
        try {
            writableDatabase.insertWithOnConflict(
                TABLE_EVENTS,
                null,
                event.toContentValues(),
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (t: Throwable) {
            val current = loadEventsFromPrefsFallback().toMutableList()
            val idx = current.indexOfFirst { it.id == event.id }
            if (idx >= 0) current[idx] = event else current.add(event)
            saveEventsToPrefsFallback(current)
        }
    }

    override fun deleteEvent(eventId: String) {
        val baseId = eventId.substringBefore("_")
        try {
            writableDatabase.delete(
                TABLE_EVENTS,
                "id = ? OR id = ?",
                arrayOf(eventId, baseId)
            )
        } catch (t: Throwable) {
            val current = loadEventsFromPrefsFallback().filterNot { it.id == eventId || it.id == baseId }
            saveEventsToPrefsFallback(current)
        }
    }

    override fun loadPlatformAccounts(): List<PlatformAccount> =
        try {
            loadPlatformsFromSqlite()
        } catch (t: Throwable) {
            loadPlatformsFromPrefsFallback()
        }

    override fun updatePlatformEnabled(platform: IntegrationPlatform, isEnabled: Boolean) {
        try {
            val values = ContentValues().apply {
                put("is_enabled", if (isEnabled) 1 else 0)
            }
            writableDatabase.update(
                TABLE_PLATFORMS,
                values,
                "platform = ?",
                arrayOf(platform.name)
            )
        } catch (t: Throwable) {
            val current = loadPlatformsFromPrefsFallback().map {
                if (it.platform == platform) it.copy(isEnabled = isEnabled) else it
            }
            savePlatformsToPrefsFallback(current)
        }
    }

    override fun updatePlatformLogin(
        platform: IntegrationPlatform,
        accountHandle: String,
        isEnabled: Boolean
    ) {
        val cleanHandle = accountHandle.trim().ifBlank { platform.defaultAccount }
        val statusLabel = "Signed in as $cleanHandle"
        try {
            val values = ContentValues().apply {
                put("account_handle", cleanHandle)
                put("is_enabled", if (isEnabled) 1 else 0)
                put("last_synced_label", statusLabel)
            }
            writableDatabase.update(
                TABLE_PLATFORMS,
                values,
                "platform = ?",
                arrayOf(platform.name)
            )
        } catch (t: Throwable) {
            val current = loadPlatformsFromPrefsFallback().map {
                if (it.platform == platform) {
                    it.copy(
                        accountHandle = cleanHandle,
                        isEnabled = isEnabled,
                        lastSyncedLabel = statusLabel
                    )
                } else {
                    it
                }
            }
            savePlatformsToPrefsFallback(current)
        }
    }

    override fun isOnboardingCompleted(): Boolean =
        prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    override fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).commit()
    }

    override fun loadUiScalePreset(): UiScalePreset {
        val raw = prefs.getString(KEY_UI_SCALE_PRESET, UiScalePreset.STANDARD_100.name)
        return runCatching { UiScalePreset.valueOf(raw ?: UiScalePreset.STANDARD_100.name) }
            .getOrDefault(UiScalePreset.STANDARD_100)
    }

    override fun saveUiScalePreset(preset: UiScalePreset) {
        prefs.edit().putString(KEY_UI_SCALE_PRESET, preset.name).commit()
    }

    override fun loadLayoutOverrideMode(): LayoutOverrideMode {
        val raw = prefs.getString(KEY_LAYOUT_OVERRIDE, LayoutOverrideMode.AUTO_DETECT.name)
        return runCatching { LayoutOverrideMode.valueOf(raw ?: LayoutOverrideMode.AUTO_DETECT.name) }
            .getOrDefault(LayoutOverrideMode.AUTO_DETECT)
    }

    override fun saveLayoutOverrideMode(mode: LayoutOverrideMode) {
        prefs.edit().putString(KEY_LAYOUT_OVERRIDE, mode.name).commit()
    }

    private fun loadEventsFromSqlite(): List<CalendarEvent> {
        val result = mutableListOf<CalendarEvent>()
        readableDatabase.query(
            TABLE_EVENTS,
            null,
            null,
            null,
            null,
            null,
            "date_iso ASC, start_time ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val attendeesRaw = cursor.getString(cursor.getColumnIndexOrThrow("attendees_csv"))
                result.add(
                    CalendarEvent(
                        id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                        title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                        description = cursor.getString(cursor.getColumnIndexOrThrow("description")),
                        date = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow("date_iso"))),
                        startTime = LocalTime.parse(cursor.getString(cursor.getColumnIndexOrThrow("start_time"))),
                        endTime = LocalTime.parse(cursor.getString(cursor.getColumnIndexOrThrow("end_time"))),
                        isAllDay = cursor.getInt(cursor.getColumnIndexOrThrow("is_all_day")) == 1,
                        location = cursor.getString(cursor.getColumnIndexOrThrow("location")),
                        platform = runCatching {
                            IntegrationPlatform.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("platform")))
                        }.getOrDefault(IntegrationPlatform.GOOGLE_CALENDAR),
                        color = runCatching {
                            EventColor.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("color")))
                        }.getOrDefault(EventColor.SUNRISE_CORAL),
                        recurrence = runCatching {
                            RecurrenceRule.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("recurrence")))
                        }.getOrDefault(RecurrenceRule.NONE),
                        rsvpStatus = runCatching {
                            RsvpStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("rsvp_status")))
                        }.getOrDefault(RsvpStatus.GOING),
                        socialHandle = cursor.getString(cursor.getColumnIndexOrThrow("social_handle")),
                        meetingUrl = cursor.getString(cursor.getColumnIndexOrThrow("meeting_url")),
                        attendees = if (attendeesRaw.isBlank()) emptyList() else attendeesRaw.split("|"),
                        reminderMinutes = cursor.getInt(cursor.getColumnIndexOrThrow("reminder_minutes")),
                        isCompleted = cursor.getInt(cursor.getColumnIndexOrThrow("is_completed")) == 1
                    )
                )
            }
        }
        return result
    }

    private fun loadPlatformsFromSqlite(): List<PlatformAccount> {
        val result = mutableListOf<PlatformAccount>()
        readableDatabase.query(
            TABLE_PLATFORMS,
            null,
            null,
            null,
            null,
            null,
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val platformName = cursor.getString(cursor.getColumnIndexOrThrow("platform"))
                val platform = runCatching { IntegrationPlatform.valueOf(platformName) }.getOrNull() ?: continue
                result.add(
                    PlatformAccount(
                        platform = platform,
                        accountHandle = cursor.getString(cursor.getColumnIndexOrThrow("account_handle")),
                        isEnabled = cursor.getInt(cursor.getColumnIndexOrThrow("is_enabled")) == 1,
                        syncedEventCount = cursor.getInt(cursor.getColumnIndexOrThrow("synced_count")),
                        lastSyncedLabel = cursor.getString(cursor.getColumnIndexOrThrow("last_synced_label"))
                    )
                )
            }
        }
        return result
    }

    private fun loadEventsFromPrefsFallback(): List<CalendarEvent> {
        val raw = prefs.getString(KEY_EVENTS_JSON, null)
        if (raw.isNullOrBlank()) {
            val seeded = SunriseSeedData.initialEvents(anchorDate)
            saveEventsToPrefsFallback(seeded)
            return seeded
        }
        val arr = JSONArray(raw)
        val list = mutableListOf<CalendarEvent>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val attendeesCsv = obj.optString("attendees_csv", "")
            list.add(
                CalendarEvent(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    description = obj.optString("description", ""),
                    date = LocalDate.parse(obj.getString("date_iso")),
                    startTime = LocalTime.parse(obj.getString("start_time")),
                    endTime = LocalTime.parse(obj.getString("end_time")),
                    isAllDay = obj.optBoolean("is_all_day", false),
                    location = obj.optString("location", ""),
                    platform = IntegrationPlatform.valueOf(obj.getString("platform")),
                    color = EventColor.valueOf(obj.getString("color")),
                    recurrence = RecurrenceRule.valueOf(obj.getString("recurrence")),
                    rsvpStatus = RsvpStatus.valueOf(obj.getString("rsvp_status")),
                    socialHandle = obj.optString("social_handle", ""),
                    meetingUrl = obj.optString("meeting_url", ""),
                    attendees = if (attendeesCsv.isBlank()) emptyList() else attendeesCsv.split("|"),
                    reminderMinutes = obj.optInt("reminder_minutes", 15),
                    isCompleted = obj.optBoolean("is_completed", false)
                )
            )
        }
        return list
    }

    private fun saveEventsToPrefsFallback(events: List<CalendarEvent>) {
        val arr = JSONArray()
        events.forEach { ev ->
            val obj = JSONObject().apply {
                put("id", ev.id)
                put("title", ev.title)
                put("description", ev.description)
                put("date_iso", ev.date.toString())
                put("start_time", ev.startTime.toString())
                put("end_time", ev.endTime.toString())
                put("is_all_day", ev.isAllDay)
                put("location", ev.location)
                put("platform", ev.platform.name)
                put("color", ev.color.name)
                put("recurrence", ev.recurrence.name)
                put("rsvp_status", ev.rsvpStatus.name)
                put("social_handle", ev.socialHandle)
                put("meeting_url", ev.meetingUrl)
                put("attendees_csv", ev.attendees.joinToString("|"))
                put("reminder_minutes", ev.reminderMinutes)
                put("is_completed", ev.isCompleted)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_EVENTS_JSON, arr.toString()).commit()
    }

    private fun loadPlatformsFromPrefsFallback(): List<PlatformAccount> {
        val raw = prefs.getString(KEY_PLATFORMS_JSON, null)
        if (raw.isNullOrBlank()) {
            val seeded = SunriseSeedData.defaultPlatformAccounts()
            savePlatformsToPrefsFallback(seeded)
            return seeded
        }
        val arr = JSONArray(raw)
        val list = mutableListOf<PlatformAccount>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                PlatformAccount(
                    platform = IntegrationPlatform.valueOf(obj.getString("platform")),
                    accountHandle = obj.getString("account_handle"),
                    isEnabled = obj.getBoolean("is_enabled"),
                    syncedEventCount = obj.getInt("synced_count"),
                    lastSyncedLabel = obj.getString("last_synced_label")
                )
            )
        }
        return list
    }

    private fun savePlatformsToPrefsFallback(accounts: List<PlatformAccount>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            val obj = JSONObject().apply {
                put("platform", acc.platform.name)
                put("account_handle", acc.accountHandle)
                put("is_enabled", acc.isEnabled)
                put("synced_count", acc.syncedEventCount)
                put("last_synced_label", acc.lastSyncedLabel)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_PLATFORMS_JSON, arr.toString()).commit()
    }

    private fun CalendarEvent.toContentValues(): ContentValues =
        ContentValues().apply {
            put("id", id)
            put("title", title)
            put("description", description)
            put("date_iso", date.toString())
            put("start_time", startTime.toString())
            put("end_time", endTime.toString())
            put("is_all_day", if (isAllDay) 1 else 0)
            put("location", location)
            put("platform", platform.name)
            put("color", color.name)
            put("recurrence", recurrence.name)
            put("rsvp_status", rsvpStatus.name)
            put("social_handle", socialHandle)
            put("meeting_url", meetingUrl)
            put("attendees_csv", attendees.joinToString("|"))
            put("reminder_minutes", reminderMinutes)
            put("is_completed", if (isCompleted) 1 else 0)
        }

    private fun PlatformAccount.toContentValues(): ContentValues =
        ContentValues().apply {
            put("platform", platform.name)
            put("account_handle", accountHandle)
            put("is_enabled", if (isEnabled) 1 else 0)
            put("synced_count", syncedEventCount)
            put("last_synced_label", lastSyncedLabel)
        }

    companion object {
        const val DATABASE_NAME = "sunrise_calendar.db"
        const val DATABASE_VERSION = 1
        const val PREFS_FALLBACK_NAME = "sunrise_calendar_fallback_store"
        private const val KEY_EVENTS_JSON = "events_json"
        private const val KEY_PLATFORMS_JSON = "platforms_json"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_UI_SCALE_PRESET = "ui_scale_preset"
        private const val KEY_LAYOUT_OVERRIDE = "layout_override_mode"
        private const val TABLE_EVENTS = "calendar_events"
        private const val TABLE_PLATFORMS = "platform_accounts"
    }
}
