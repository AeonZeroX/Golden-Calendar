package com.droid.sunrisecalendar.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppFontFamily
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.AppThemeMode
import com.droid.sunrisecalendar.model.AuthMethod
import com.droid.sunrisecalendar.model.BackendDatabaseHealthSummary
import com.droid.sunrisecalendar.model.CalendarAclEntry
import com.droid.sunrisecalendar.model.CalendarAclRole
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.DeviceCalendarInfo
import com.droid.sunrisecalendar.model.EventAvailability
import com.droid.sunrisecalendar.model.EventVisibility
import com.droid.sunrisecalendar.model.GoogleCalendarSyncJournalEntry
import com.droid.sunrisecalendar.model.PostgresqlDatabaseSyncStatus
import com.droid.sunrisecalendar.model.SeriesEndCondition
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.TaskPriority
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.ICalImportSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.MicrosoftSyncSummary
import com.droid.sunrisecalendar.model.OutlookContactItem
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONObject

class SqliteCalendarDataSource(
    context: Context,
    private val anchorDate: LocalDate = LocalDate.now(),
    private val seedSampleEvents: Boolean = false
) : SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION),
    CalendarDataSource {

    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
    }

    init {
        ensureFreshInstallationState()
        if (!seedSampleEvents) {
            purgeLegacyDemoDataOnce()
        }
    }

    private fun resolvePackageInstallTimestamp(): Long =
        runCatching {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).firstInstallTime
        }.getOrDefault(0L)

    private fun ensureFreshInstallationState() {
        val currentInstallTime = resolvePackageInstallTimestamp()
        val storedInstallTime = prefs.getLong(KEY_INSTALL_TIMESTAMP, -1L)
        if (storedInstallTime != -1L && currentInstallTime > 0L && storedInstallTime != currentInstallTime) {
            resetToFreshInstallation()
        } else if (storedInstallTime == -1L) {
            prefs.edit().putLong(KEY_INSTALL_TIMESTAMP, currentInstallTime).commit()
        }
    }

    private fun purgeLegacyDemoDataOnce() {
        if (prefs.getBoolean(KEY_CLEAN_SLATE_V22, false)) return
        val hasAnyRealOAuthToken = SsoProvider.entries.any { loadOAuthAccessToken(it).isNotBlank() }

        runCatching {
            val db = writableDatabase
            val idPlaceholders = SunriseSeedData.LEGACY_DEMO_EVENT_IDS.joinToString(",") { "'$it'" }
            db.execSQL("DELETE FROM $TABLE_EVENTS WHERE id IN ($idPlaceholders)")
            SunriseSeedData.LEGACY_DEMO_EVENT_PREFIXES.forEach { prefix ->
                db.delete(TABLE_EVENTS, "id LIKE ?", arrayOf("$prefix%"))
            }
            if (!hasAnyRealOAuthToken) {
                db.execSQL("DELETE FROM $TABLE_SOCIAL_SESSIONS")
                db.execSQL("DELETE FROM $TABLE_GOOGLE_SYNC_JOURNAL")
                db.execSQL("DELETE FROM $TABLE_PLATFORMS")
                SunriseSeedData.freshPlatformAccounts().forEach { account ->
                    db.insert(TABLE_PLATFORMS, null, account.toContentValues())
                }
            }
        }

        runCatching {
            val fallbackEvents = loadEventsFromPrefsFallback().filterNot { ev ->
                ev.id in SunriseSeedData.LEGACY_DEMO_EVENT_IDS ||
                    SunriseSeedData.LEGACY_DEMO_EVENT_PREFIXES.any { p -> ev.id.startsWith(p) }
            }
            saveEventsToPrefsFallback(fallbackEvents)
        }

        val editor = prefs.edit().putBoolean(KEY_CLEAN_SLATE_V22, true)
        if (!hasAnyRealOAuthToken) {
            editor
                .remove(KEY_PROFILE_USERNAME)
                .remove(KEY_PROFILE_DISPLAY_NAME)
                .remove(KEY_PROFILE_EMAIL)
                .putBoolean(KEY_PROFILE_LOGGED_IN, false)
                .remove(KEY_PROFILE_SSO_CSV)
                .remove(KEY_GOOGLE_SYNC_EMAIL)
                .putBoolean(KEY_GOOGLE_SYNC_LOGGED_IN, false)
                .remove(KEY_GOOGLE_SYNC_TIMESTAMP)
                .remove(KEY_MSFT_SYNC_EMAIL)
                .putBoolean(KEY_MSFT_SYNC_LOGGED_IN, false)
                .remove(KEY_MSFT_SYNC_TIMESTAMP)
                .remove("social_auth_sessions_json")
                .putBoolean(KEY_ONBOARDING_COMPLETED, false)
            savePlatformsToPrefsFallback(SunriseSeedData.freshPlatformAccounts())
        }
        editor.commit()
    }

    override fun resetToFreshInstallation() {
        val currentInstallTime = resolvePackageInstallTimestamp()
        prefs.edit()
            .clear()
            .putLong(KEY_INSTALL_TIMESTAMP, currentInstallTime)
            .putBoolean(KEY_CLEAN_SLATE_V22, true)
            .commit()
        try {
            val db = writableDatabase
            db.execSQL("DROP TABLE IF EXISTS $TABLE_EVENTS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_PLATFORMS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_SOCIAL_SESSIONS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_GOOGLE_SYNC_JOURNAL")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_CALENDAR_ACLS")
            onCreate(db)
        } catch (t: Throwable) {
            saveEventsToPrefsFallback(if (seedSampleEvents) SunriseSeedData.initialEvents(anchorDate) else emptyList())
            savePlatformsToPrefsFallback(SunriseSeedData.freshPlatformAccounts())
        }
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
                is_completed INTEGER NOT NULL,
                drive_attachments_csv TEXT NOT NULL DEFAULT '',
                google_task_list TEXT NOT NULL DEFAULT 'My Tasks',
                tags_csv TEXT NOT NULL DEFAULT '',
                custom_user_notes TEXT NOT NULL DEFAULT '',
                is_modified_by_user INTEGER NOT NULL DEFAULT 0,
                entry_type TEXT NOT NULL DEFAULT 'EVENT',
                series_interval INTEGER NOT NULL DEFAULT 1,
                series_days_csv TEXT NOT NULL DEFAULT '',
                series_end_condition TEXT NOT NULL DEFAULT 'NEVER',
                series_end_date_iso TEXT NOT NULL DEFAULT '',
                series_max_occurrences INTEGER NOT NULL DEFAULT 12,
                visibility TEXT NOT NULL DEFAULT 'DEFAULT',
                availability TEXT NOT NULL DEFAULT 'BUSY',
                task_priority TEXT NOT NULL DEFAULT 'NORMAL',
                ical_uid TEXT NOT NULL DEFAULT '',
                time_zone_id TEXT NOT NULL DEFAULT 'America/Los_Angeles',
                recurring_event_id TEXT NOT NULL DEFAULT '',
                original_date_iso TEXT NOT NULL DEFAULT '',
                exdates_csv TEXT NOT NULL DEFAULT '',
                sequence INTEGER NOT NULL DEFAULT 0,
                etag TEXT NOT NULL DEFAULT '',
                sync_seq INTEGER NOT NULL DEFAULT 0,
                deleted_at_epoch_ms INTEGER NOT NULL DEFAULT 0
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
        createV4BackendTablesAndIndexes(db)
        createV5BackendTablesAndIndexes(db)

        val initialAccounts = if (seedSampleEvents) SunriseSeedData.defaultPlatformAccounts() else SunriseSeedData.freshPlatformAccounts()
        initialAccounts.forEach { account ->
            db.insert(TABLE_PLATFORMS, null, account.toContentValues())
        }
        if (seedSampleEvents) {
            SunriseSeedData.initialEvents(anchorDate).forEach { event ->
                db.insert(TABLE_EVENTS, null, event.toContentValues())
            }
        }
    }

    private fun createV4BackendTablesAndIndexes(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_events_date_platform ON $TABLE_EVENTS (date_iso, platform)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_events_modified ON $TABLE_EVENTS (is_modified_by_user, platform)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SOCIAL_SESSIONS (
                provider TEXT PRIMARY KEY,
                platform TEXT NOT NULL,
                account_handle TEXT NOT NULL,
                email TEXT NOT NULL,
                display_name TEXT NOT NULL,
                access_token_preview TEXT NOT NULL,
                scopes_csv TEXT NOT NULL DEFAULT '',
                is_connected INTEGER NOT NULL DEFAULT 1,
                auth_mode_label TEXT NOT NULL DEFAULT 'OAuth2 PKCE / Social Session',
                authenticated_at_label TEXT NOT NULL DEFAULT 'Authenticated · Active Session',
                synced_events_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_GOOGLE_SYNC_JOURNAL (
                sync_id TEXT PRIMARY KEY,
                operation TEXT NOT NULL,
                event_id TEXT NOT NULL,
                event_title TEXT NOT NULL,
                google_calendar_account TEXT NOT NULL,
                sync_channel TEXT NOT NULL,
                timestamp_label TEXT NOT NULL,
                created_epoch_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_google_sync_journal_epoch ON $TABLE_GOOGLE_SYNC_JOURNAL (created_epoch_ms DESC)"
        )
    }

    private fun createV5BackendTablesAndIndexes(db: SQLiteDatabase) {
        V5_EVENT_COLUMNS.forEach { (column, definition) ->
            runCatching { db.execSQL("ALTER TABLE $TABLE_EVENTS ADD COLUMN $column $definition") }
        }
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_events_recurring_parent ON $TABLE_EVENTS (recurring_event_id, original_date_iso)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_events_sync_seq ON $TABLE_EVENTS (sync_seq)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CALENDAR_ACLS (
                calendar_id TEXT NOT NULL,
                grantee_email TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'READER',
                updated_at_epoch_ms INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (calendar_id, grantee_email)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_EVENTS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_PLATFORMS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_SOCIAL_SESSIONS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_GOOGLE_SYNC_JOURNAL")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_CALENDAR_ACLS")
            onCreate(db)
            return
        }
        if (oldVersion < 3) {
            // Non-destructive migration: keep every existing event and add the v1.6.0 columns.
            V3_EVENT_COLUMNS.forEach { (column, definition) ->
                runCatching { db.execSQL("ALTER TABLE $TABLE_EVENTS ADD COLUMN $column $definition") }
            }
        }
        if (oldVersion < 4) {
            // Non-destructive v1.7.0 backend upgrade: add relational indexes, social_auth_sessions, and google_calendar_sync_journal.
            runCatching { createV4BackendTablesAndIndexes(db) }
        }
        if (oldVersion < 5) {
            // Non-destructive v1.8.0 backend upgrade: add RFC 5545 exception columns, etag, sync_seq, and calendar_acls.
            runCatching { createV5BackendTablesAndIndexes(db) }
        }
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

    override fun upsertEventsBatch(events: List<CalendarEvent>) {
        if (events.isEmpty()) return
        try {
            val db = writableDatabase
            db.beginTransaction()
            try {
                events.forEach { event ->
                    db.insertWithOnConflict(
                        TABLE_EVENTS,
                        null,
                        event.toContentValues(),
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } catch (t: Throwable) {
            events.forEach { upsertEvent(it) }
        }
    }

    override fun deleteEvent(eventId: String) {
        val isExceptionRow = "_exc_" in eventId
        val baseId = if (isExceptionRow) eventId else eventId.substringBefore("_")
        try {
            writableDatabase.delete(
                TABLE_EVENTS,
                "id = ? OR id = ? OR recurring_event_id = ?",
                arrayOf(eventId, baseId, baseId)
            )
        } catch (t: Throwable) {
            val current = loadEventsFromPrefsFallback().filterNot {
                it.id == eventId || it.id == baseId || it.recurringEventId == baseId
            }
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

    override fun loadUserProfile(): SunriseUserProfile {
        val username = prefs.getString(KEY_PROFILE_USERNAME, "") ?: ""
        val displayName = prefs.getString(KEY_PROFILE_DISPLAY_NAME, "") ?: ""
        val email = prefs.getString(KEY_PROFILE_EMAIL, "") ?: ""
        val bio = prefs.getString(KEY_PROFILE_BIO, "") ?: ""
        val phoneNumber = prefs.getString(KEY_PROFILE_PHONE, "") ?: ""
        val location = prefs.getString(KEY_PROFILE_LOCATION, "") ?: ""
        val avatarUri = prefs.getString(KEY_PROFILE_AVATAR_URI, "") ?: ""
        val avatarPreset = prefs.getString(KEY_PROFILE_AVATAR_PRESET, "GOLDEN_SUN") ?: "GOLDEN_SUN"
        val loggedIn = prefs.getBoolean(KEY_PROFILE_LOGGED_IN, false)
        val authRaw = prefs.getString(KEY_PROFILE_AUTH_METHOD, AuthMethod.USERNAME_PASSWORD.name)
        val authMethod = runCatching { AuthMethod.valueOf(authRaw ?: AuthMethod.USERNAME_PASSWORD.name) }
            .getOrDefault(AuthMethod.USERNAME_PASSWORD)
        val ssoCsv = prefs.getString(KEY_PROFILE_SSO_CSV, "") ?: ""
        val ssoProviders = if (ssoCsv.isBlank()) {
            emptySet()
        } else {
            ssoCsv.split("|").mapNotNull { runCatching { SsoProvider.valueOf(it) }.getOrNull() }.toSet()
        }
        val passkeyCsv = prefs.getString(KEY_PROFILE_PASSKEY_CSV, "") ?: ""
        val passkeyProviders = if (passkeyCsv.isBlank()) {
            emptySet()
        } else {
            passkeyCsv.split("|").mapNotNull { runCatching { SsoProvider.valueOf(it) }.getOrNull() }.toSet()
        }
        val twoFactorEnabled = prefs.getBoolean(KEY_PROFILE_2FA_ENABLED, false)
        val twoFactorVerified = prefs.getBoolean(KEY_PROFILE_2FA_VERIFIED, false)
        val hasPrimaryPasskey = prefs.getBoolean(KEY_PROFILE_PRIMARY_PASSKEY, false)
        return SunriseUserProfile(
            username = username,
            displayName = displayName,
            email = email,
            bio = bio,
            phoneNumber = phoneNumber,
            location = location,
            avatarUri = avatarUri,
            avatarPreset = avatarPreset,
            isLoggedIn = loggedIn,
            authMethod = authMethod,
            connectedSsoProviders = ssoProviders,
            twoFactorEnabled = twoFactorEnabled,
            twoFactorVerified = twoFactorVerified,
            passkeyEnabledProviders = passkeyProviders,
            hasPrimaryPasskey = hasPrimaryPasskey
        )
    }

    override fun saveUserProfile(profile: SunriseUserProfile) {
        prefs.edit()
            .putString(KEY_PROFILE_USERNAME, profile.username)
            .putString(KEY_PROFILE_DISPLAY_NAME, profile.displayName)
            .putString(KEY_PROFILE_EMAIL, profile.email)
            .putString(KEY_PROFILE_BIO, profile.bio)
            .putString(KEY_PROFILE_PHONE, profile.phoneNumber)
            .putString(KEY_PROFILE_LOCATION, profile.location)
            .putString(KEY_PROFILE_AVATAR_URI, profile.avatarUri)
            .putString(KEY_PROFILE_AVATAR_PRESET, profile.avatarPreset)
            .putBoolean(KEY_PROFILE_LOGGED_IN, profile.isLoggedIn)
            .putString(KEY_PROFILE_AUTH_METHOD, profile.authMethod.name)
            .putString(KEY_PROFILE_SSO_CSV, profile.connectedSsoProviders.joinToString("|") { it.name })
            .putString(KEY_PROFILE_PASSKEY_CSV, profile.passkeyEnabledProviders.joinToString("|") { it.name })
            .putBoolean(KEY_PROFILE_2FA_ENABLED, profile.twoFactorEnabled)
            .putBoolean(KEY_PROFILE_2FA_VERIFIED, profile.twoFactorVerified)
            .putBoolean(KEY_PROFILE_PRIMARY_PASSKEY, profile.hasPrimaryPasskey)
            .commit()
    }

    override fun loadWidgetCustomization(): WidgetCustomizationConfig {
        val viewModeRaw = prefs.getString(KEY_WIDGET_VIEW_MODE, WidgetViewMode.AGENDA.name)
        val themeRaw = prefs.getString(KEY_WIDGET_THEME_STYLE, WidgetThemeStyle.CLASSIC_MIDNIGHT.name)
        val showWeather = prefs.getBoolean(KEY_WIDGET_SHOW_WEATHER, true)
        val showBadges = prefs.getBoolean(KEY_WIDGET_SHOW_BADGES, true)
        val maxEvents = prefs.getInt(KEY_WIDGET_MAX_EVENTS, 5)
        val compactRows = prefs.getBoolean(KEY_WIDGET_COMPACT_ROWS, false)
        val disabledPlatforms = prefs.getStringSet(KEY_WIDGET_DISABLED_PLATFORMS, emptySet())
            ?.toSet() ?: emptySet()
        return WidgetCustomizationConfig(
            widgetViewMode = runCatching { WidgetViewMode.valueOf(viewModeRaw ?: WidgetViewMode.AGENDA.name) }
                .getOrDefault(WidgetViewMode.AGENDA),
            themeStyle = runCatching { WidgetThemeStyle.valueOf(themeRaw ?: WidgetThemeStyle.CLASSIC_MIDNIGHT.name) }
                .getOrDefault(WidgetThemeStyle.CLASSIC_MIDNIGHT),
            showWeather = showWeather,
            showSocialBadges = showBadges,
            maxVisibleEvents = maxEvents,
            compactRows = compactRows,
            disabledWidgetPlatforms = disabledPlatforms
        )
    }

    override fun saveWidgetCustomization(config: WidgetCustomizationConfig) {
        prefs.edit()
            .putString(KEY_WIDGET_VIEW_MODE, config.widgetViewMode.name)
            .putString(KEY_WIDGET_THEME_STYLE, config.themeStyle.name)
            .putBoolean(KEY_WIDGET_SHOW_WEATHER, config.showWeather)
            .putBoolean(KEY_WIDGET_SHOW_BADGES, config.showSocialBadges)
            .putInt(KEY_WIDGET_MAX_EVENTS, config.maxVisibleEvents)
            .putBoolean(KEY_WIDGET_COMPACT_ROWS, config.compactRows)
            .putStringSet(KEY_WIDGET_DISABLED_PLATFORMS, config.disabledWidgetPlatforms.toSet())
            .commit()
    }

    override fun loadAppCustomization(): AppCustomizationConfig {
        val accentRaw = prefs.getString(KEY_APP_ACCENT, AppThemeAccent.SUNRISE_CORAL.name)
        val fontRaw = prefs.getString(KEY_APP_FONT_FAMILY, AppFontFamily.DEFAULT_SANS.name)
        val themeModeRaw = prefs.getString(KEY_APP_THEME_MODE, AppThemeMode.SYSTEM.name)
        val useCelsius = prefs.getBoolean(KEY_APP_USE_CELSIUS, false)
        val use24HourTime = prefs.getBoolean(KEY_APP_USE_24_HOUR_TIME, false)
        val startMonday = prefs.getBoolean(KEY_APP_START_MONDAY, false)
        val useWorkProfile = prefs.getBoolean(KEY_APP_USE_WORK_PROFILE, false)
        val workProfileLabel = prefs.getString(KEY_APP_WORK_PROFILE_LABEL, "Work") ?: "Work"
        val exchangeConfig = com.droid.sunrisecalendar.model.ExchangeAccountConfig(
            isConnected = prefs.getBoolean(KEY_EXCHANGE_CONNECTED, false),
            email = prefs.getString(KEY_EXCHANGE_EMAIL, "") ?: "",
            username = prefs.getString(KEY_EXCHANGE_USERNAME, "") ?: "",
            domain = prefs.getString(KEY_EXCHANGE_DOMAIN, "") ?: "",
            serverUrl = prefs.getString(KEY_EXCHANGE_SERVER_URL, "") ?: "",
            tenantId = prefs.getString(KEY_EXCHANGE_TENANT_ID, "") ?: "",
            protocol = prefs.getString(KEY_EXCHANGE_PROTOCOL, "ActiveSync") ?: "ActiveSync",
            useModernAuth = prefs.getBoolean(KEY_EXCHANGE_MODERN_AUTH, true),
            useWorkProfile = prefs.getBoolean(KEY_EXCHANGE_WORK_PROFILE, false),
            lastSyncedTimestamp = prefs.getString(KEY_EXCHANGE_LAST_SYNC, "Not connected") ?: "Not connected",
            syncedEventsCount = prefs.getInt(KEY_EXCHANGE_EVENTS_COUNT, 0),
            syncedContactsCount = prefs.getInt(KEY_EXCHANGE_CONTACTS_COUNT, 0)
        )
        val customCalendars = decodeCustomCalendars(prefs.getString(KEY_APP_CUSTOM_CALENDARS, "") ?: "")
        val showBanner = prefs.getBoolean(KEY_APP_SHOW_WEATHER_BANNER, true)
        val timeZoneId = prefs.getString(KEY_APP_TIMEZONE_ID, "America/Los_Angeles") ?: "America/Los_Angeles"
        val autoSyncTz = prefs.getBoolean(KEY_APP_AUTO_SYNC_TIMEZONE, true)
        val weatherLocation = prefs.getString(KEY_APP_WEATHER_LOCATION, "San Francisco, CA") ?: "San Francisco, CA"
        val weatherZipCode = prefs.getString(KEY_APP_WEATHER_ZIP_CODE, "") ?: ""
        val weatherLat = prefs.getString(KEY_APP_WEATHER_LAT, "37.7749")?.toDoubleOrNull() ?: 37.7749
        val weatherLon = prefs.getString(KEY_APP_WEATHER_LON, "-122.4194")?.toDoubleOrNull() ?: -122.4194
        val syncDayToDayWeather = prefs.getBoolean(KEY_APP_SYNC_DAY_TO_DAY_WEATHER, true)
        val keepCalendarLinksInApp = prefs.getBoolean(KEY_APP_KEEP_CALENDAR_LINKS_IN_APP, true)
        val contactsBirthdaysLinked = prefs.getBoolean(KEY_APP_CONTACTS_BIRTHDAYS_LINKED, false)
        val contactsBirthdayPromptAnswered = prefs.getBoolean(KEY_APP_CONTACTS_PROMPT_ANSWERED, false)
        val showNationalHolidays = prefs.getBoolean(KEY_APP_SHOW_NATIONAL_HOLIDAYS, true)
        val holidayCountryCode = prefs.getString(KEY_APP_HOLIDAY_COUNTRY, null)
            ?: NationalHolidayService.defaultCountryCode()
        val openWeatherKey = prefs.getString(KEY_APP_OPENWEATHER_KEY, "") ?: ""
        val defaultReminder = prefs.getInt(KEY_APP_DEFAULT_REMINDER_MINS, 15)
        val defaultDuration = prefs.getInt(KEY_APP_DEFAULT_DURATION_MINS, 60)
        val showSocialPanel = prefs.getBoolean(KEY_APP_SHOW_SOCIAL_PANEL, false)
        val calendarPanelWidthDp = prefs.getFloat(KEY_APP_CALENDAR_PANEL_WIDTH_DP, 300f).coerceIn(200f, 480f)
        val inspectorPanelWidthDp = prefs.getFloat(KEY_APP_INSPECTOR_PANEL_WIDTH_DP, 305f).coerceIn(220f, 480f)
        val mainEventsPanelWeight = prefs.getFloat(KEY_APP_MAIN_PANEL_WEIGHT, 1.0f).coerceIn(0.6f, 2.2f)
        val compactCalendarHeightDp = prefs.getFloat(KEY_APP_COMPACT_CALENDAR_HEIGHT_DP, 200f).coerceIn(110f, 360f)
        val compactDescriptorHeightFraction = prefs.getFloat(KEY_APP_COMPACT_DESCRIPTOR_FRACTION, 0.78f).coerceIn(0.45f, 0.96f)
        val showPanelsControlMenu = prefs.getBoolean(KEY_APP_SHOW_PANELS_MENU, false)
        val thirdPanelPlacementRaw = prefs.getString(
            KEY_APP_THIRD_PANEL_PLACEMENT,
            com.droid.sunrisecalendar.model.ThirdPanelPlacement.AUTO.name
        )
        val thirdPanelBottomHeightDp = prefs.getFloat(KEY_APP_THIRD_PANEL_BOTTOM_HEIGHT_DP, 220f).coerceIn(140f, 420f)
        val fallbackScale = loadUiScalePreset().scaleFactor
        val uiScaleFactor = UiScalePreset.clampAndSnap(prefs.getFloat(KEY_APP_UI_SCALE_FACTOR, fallbackScale))
        val wearSyncEnabled = prefs.getBoolean(KEY_APP_WEAR_SYNC_ENABLED, true)
        val wearShowWeatherOnTile = prefs.getBoolean(KEY_APP_WEAR_SHOW_WEATHER, true)
        val wearHapticReminders = prefs.getBoolean(KEY_APP_WEAR_HAPTIC_REMINDERS, true)
        val wearQuickActionsEnabled = prefs.getBoolean(KEY_APP_WEAR_QUICK_ACTIONS, true)
        val wearComplicationRaw = prefs.getString(KEY_APP_WEAR_COMPLICATION_STYLE, com.droid.sunrisecalendar.model.WearComplicationStyle.WEATHER_AND_NEXT.name)
        return AppCustomizationConfig(
            themeAccent = runCatching { AppThemeAccent.valueOf(accentRaw ?: AppThemeAccent.SUNRISE_CORAL.name) }
                .getOrDefault(AppThemeAccent.SUNRISE_CORAL),
            fontFamily = runCatching { AppFontFamily.valueOf(fontRaw ?: AppFontFamily.DEFAULT_SANS.name) }
                .getOrDefault(AppFontFamily.DEFAULT_SANS),
            themeMode = runCatching { AppThemeMode.valueOf(themeModeRaw ?: AppThemeMode.SYSTEM.name) }
                .getOrDefault(AppThemeMode.SYSTEM),
            useCelsius = useCelsius,
            use24HourTime = use24HourTime,
            startWeekOnMonday = startMonday,
            useWorkProfile = useWorkProfile,
            workProfileLabel = workProfileLabel,
            exchangeConfig = exchangeConfig,
            customCalendars = customCalendars,
            showWeatherBanner = showBanner,
            timeZoneId = timeZoneId,
            autoSyncTimeZone = autoSyncTz,
            weatherLocationName = weatherLocation,
            weatherZipCode = weatherZipCode,
            weatherLatitude = weatherLat,
            weatherLongitude = weatherLon,
            syncDayToDayCalendarWeather = syncDayToDayWeather,
            keepCalendarLinksInApp = keepCalendarLinksInApp,
            contactsBirthdaysLinked = contactsBirthdaysLinked,
            contactsBirthdayPromptAnswered = contactsBirthdayPromptAnswered,
            showNationalHolidays = showNationalHolidays,
            holidayCountryCode = holidayCountryCode,
            openWeatherApiKey = openWeatherKey,
            defaultReminderMinutes = defaultReminder,
            defaultEventDurationMinutes = defaultDuration,
            showSocialIntegrationPanel = showSocialPanel,
            calendarPanelWidthDp = calendarPanelWidthDp,
            inspectorPanelWidthDp = inspectorPanelWidthDp,
            mainEventsPanelWeight = mainEventsPanelWeight,
            compactCalendarHeightDp = compactCalendarHeightDp,
            compactEventDescriptorHeightFraction = compactDescriptorHeightFraction,
            showPanelsControlMenu = showPanelsControlMenu,
            thirdPanelPlacement = runCatching {
                com.droid.sunrisecalendar.model.ThirdPanelPlacement.valueOf(
                    thirdPanelPlacementRaw ?: com.droid.sunrisecalendar.model.ThirdPanelPlacement.AUTO.name
                )
            }.getOrDefault(com.droid.sunrisecalendar.model.ThirdPanelPlacement.AUTO),
            thirdPanelBottomHeightDp = thirdPanelBottomHeightDp,
            uiScaleFactor = uiScaleFactor,
            wearSyncEnabled = wearSyncEnabled,
            wearShowWeatherOnTile = wearShowWeatherOnTile,
            wearHapticReminders = wearHapticReminders,
            wearQuickActionsEnabled = wearQuickActionsEnabled,
            wearComplicationStyle = runCatching {
                com.droid.sunrisecalendar.model.WearComplicationStyle.valueOf(
                    wearComplicationRaw ?: com.droid.sunrisecalendar.model.WearComplicationStyle.WEATHER_AND_NEXT.name
                )
            }.getOrDefault(com.droid.sunrisecalendar.model.WearComplicationStyle.WEATHER_AND_NEXT)
        )
    }

    override fun saveAppCustomization(config: AppCustomizationConfig) {
        prefs.edit()
            .putString(KEY_APP_ACCENT, config.themeAccent.name)
            .putString(KEY_APP_FONT_FAMILY, config.fontFamily.name)
            .putString(KEY_APP_THEME_MODE, config.themeMode.name)
            .putBoolean(KEY_APP_USE_CELSIUS, config.useCelsius)
            .putBoolean(KEY_APP_USE_24_HOUR_TIME, config.use24HourTime)
            .putBoolean(KEY_APP_START_MONDAY, config.startWeekOnMonday)
            .putBoolean(KEY_APP_USE_WORK_PROFILE, config.useWorkProfile)
            .putString(KEY_APP_WORK_PROFILE_LABEL, config.workProfileLabel)
            .putBoolean(KEY_EXCHANGE_CONNECTED, config.exchangeConfig.isConnected)
            .putString(KEY_EXCHANGE_EMAIL, config.exchangeConfig.email)
            .putString(KEY_EXCHANGE_USERNAME, config.exchangeConfig.username)
            .putString(KEY_EXCHANGE_DOMAIN, config.exchangeConfig.domain)
            .putString(KEY_EXCHANGE_SERVER_URL, config.exchangeConfig.serverUrl)
            .putString(KEY_EXCHANGE_TENANT_ID, config.exchangeConfig.tenantId)
            .putString(KEY_EXCHANGE_PROTOCOL, config.exchangeConfig.protocol)
            .putBoolean(KEY_EXCHANGE_MODERN_AUTH, config.exchangeConfig.useModernAuth)
            .putBoolean(KEY_EXCHANGE_WORK_PROFILE, config.exchangeConfig.useWorkProfile)
            .putString(KEY_EXCHANGE_LAST_SYNC, config.exchangeConfig.lastSyncedTimestamp)
            .putInt(KEY_EXCHANGE_EVENTS_COUNT, config.exchangeConfig.syncedEventsCount)
            .putInt(KEY_EXCHANGE_CONTACTS_COUNT, config.exchangeConfig.syncedContactsCount)
            .putString(KEY_APP_CUSTOM_CALENDARS, encodeCustomCalendars(config.customCalendars))
            .putBoolean(KEY_APP_SHOW_WEATHER_BANNER, config.showWeatherBanner)
            .putString(KEY_APP_TIMEZONE_ID, config.timeZoneId)
            .putBoolean(KEY_APP_AUTO_SYNC_TIMEZONE, config.autoSyncTimeZone)
            .putString(KEY_APP_WEATHER_LOCATION, config.weatherLocationName)
            .putString(KEY_APP_WEATHER_ZIP_CODE, config.weatherZipCode)
            .putString(KEY_APP_WEATHER_LAT, config.weatherLatitude.toString())
            .putString(KEY_APP_WEATHER_LON, config.weatherLongitude.toString())
            .putBoolean(KEY_APP_SYNC_DAY_TO_DAY_WEATHER, config.syncDayToDayCalendarWeather)
            .putBoolean(KEY_APP_KEEP_CALENDAR_LINKS_IN_APP, config.keepCalendarLinksInApp)
            .putBoolean(KEY_APP_CONTACTS_BIRTHDAYS_LINKED, config.contactsBirthdaysLinked)
            .putBoolean(KEY_APP_CONTACTS_PROMPT_ANSWERED, config.contactsBirthdayPromptAnswered)
            .putBoolean(KEY_APP_SHOW_NATIONAL_HOLIDAYS, config.showNationalHolidays)
            .putString(KEY_APP_HOLIDAY_COUNTRY, config.holidayCountryCode)
            .putString(KEY_APP_OPENWEATHER_KEY, config.openWeatherApiKey)
            .putInt(KEY_APP_DEFAULT_REMINDER_MINS, config.defaultReminderMinutes)
            .putInt(KEY_APP_DEFAULT_DURATION_MINS, config.defaultEventDurationMinutes)
            .putBoolean(KEY_APP_SHOW_SOCIAL_PANEL, config.showSocialIntegrationPanel)
            .putFloat(KEY_APP_CALENDAR_PANEL_WIDTH_DP, config.calendarPanelWidthDp.coerceIn(200f, 480f))
            .putFloat(KEY_APP_INSPECTOR_PANEL_WIDTH_DP, config.inspectorPanelWidthDp.coerceIn(220f, 480f))
            .putFloat(KEY_APP_MAIN_PANEL_WEIGHT, config.mainEventsPanelWeight.coerceIn(0.6f, 2.2f))
            .putFloat(KEY_APP_COMPACT_CALENDAR_HEIGHT_DP, config.compactCalendarHeightDp.coerceIn(110f, 360f))
            .putFloat(KEY_APP_COMPACT_DESCRIPTOR_FRACTION, config.compactEventDescriptorHeightFraction.coerceIn(0.45f, 0.96f))
            .putBoolean(KEY_APP_SHOW_PANELS_MENU, config.showPanelsControlMenu)
            .putString(KEY_APP_THIRD_PANEL_PLACEMENT, config.thirdPanelPlacement.name)
            .putFloat(KEY_APP_THIRD_PANEL_BOTTOM_HEIGHT_DP, config.thirdPanelBottomHeightDp.coerceIn(140f, 420f))
            .putFloat(KEY_APP_UI_SCALE_FACTOR, UiScalePreset.clampAndSnap(config.uiScaleFactor))
            .putBoolean(KEY_APP_WEAR_SYNC_ENABLED, config.wearSyncEnabled)
            .putBoolean(KEY_APP_WEAR_SHOW_WEATHER, config.wearShowWeatherOnTile)
            .putBoolean(KEY_APP_WEAR_HAPTIC_REMINDERS, config.wearHapticReminders)
            .putBoolean(KEY_APP_WEAR_QUICK_ACTIONS, config.wearQuickActionsEnabled)
            .putString(KEY_APP_WEAR_COMPLICATION_STYLE, config.wearComplicationStyle.name)
            .commit()
    }

    override fun loadMicrosoftSyncSummary(): MicrosoftSyncSummary {
        val email = prefs.getString(KEY_MSFT_SYNC_EMAIL, "") ?: ""
        val loggedIn = prefs.getBoolean(KEY_MSFT_SYNC_LOGGED_IN, false)
        val lastTimestamp = prefs.getString(KEY_MSFT_SYNC_TIMESTAMP, "Not signed in · Connect Microsoft 365 to sync Outlook & To Do")
            ?: "Not signed in · Connect Microsoft 365 to sync Outlook & To Do"
        val outlookCount = prefs.getInt(KEY_MSFT_SYNC_EVENTS_COUNT, 0)
        val teamsCount = prefs.getInt(KEY_MSFT_SYNC_TEAMS_COUNT, 0)
        val todoCount = prefs.getInt(KEY_MSFT_SYNC_TODO_COUNT, 0)
        val calendarsCsv = prefs.getString(KEY_MSFT_SYNC_CALENDARS_CSV, "") ?: ""
        val oneDriveCsv = prefs.getString(KEY_MSFT_SYNC_ONEDRIVE_CSV, "") ?: ""
        val contactsRaw = prefs.getString(KEY_MSFT_SYNC_CONTACTS_JSON, "") ?: ""
        val contacts = if (contactsRaw.isBlank()) {
            emptyList()
        } else {
            runCatching {
                val arr = JSONArray(contactsRaw)
                val list = mutableListOf<OutlookContactItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        OutlookContactItem(
                            id = obj.optString("id", ""),
                            displayName = obj.optString("display_name", ""),
                            email = obj.optString("email", ""),
                            phone = obj.optString("phone", ""),
                            jobTitleAndCompany = obj.optString("job_company", ""),
                            birthdayIso = obj.optString("birthday_iso", "")
                        )
                    )
                }
                list
            }.getOrDefault(emptyList())
        }
        return MicrosoftSyncSummary(
            microsoftAccountEmail = email,
            isMicrosoftLoggedIn = loggedIn,
            lastSyncedTimestamp = lastTimestamp,
            syncedOutlookEventsCount = outlookCount,
            syncedTeamsMeetingsCount = teamsCount,
            syncedToDoTasksCount = todoCount,
            syncedContacts = contacts,
            syncedCalendars = if (calendarsCsv.isBlank()) emptyList() else calendarsCsv.split("|"),
            syncedOneDriveFiles = if (oneDriveCsv.isBlank()) emptyList() else oneDriveCsv.split("|")
        )
    }

    override fun saveMicrosoftSyncSummary(summary: MicrosoftSyncSummary) {
        val contactsArr = JSONArray()
        summary.syncedContacts.take(300).forEach { c ->
            contactsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("display_name", c.displayName)
                    put("email", c.email)
                    put("phone", c.phone)
                    put("job_company", c.jobTitleAndCompany)
                    put("birthday_iso", c.birthdayIso)
                }
            )
        }
        prefs.edit()
            .putString(KEY_MSFT_SYNC_EMAIL, summary.microsoftAccountEmail)
            .putBoolean(KEY_MSFT_SYNC_LOGGED_IN, summary.isMicrosoftLoggedIn)
            .putString(KEY_MSFT_SYNC_TIMESTAMP, summary.lastSyncedTimestamp)
            .putInt(KEY_MSFT_SYNC_EVENTS_COUNT, summary.syncedOutlookEventsCount)
            .putInt(KEY_MSFT_SYNC_TEAMS_COUNT, summary.syncedTeamsMeetingsCount)
            .putInt(KEY_MSFT_SYNC_TODO_COUNT, summary.syncedToDoTasksCount)
            .putString(KEY_MSFT_SYNC_CONTACTS_JSON, contactsArr.toString())
            .putString(KEY_MSFT_SYNC_CALENDARS_CSV, summary.syncedCalendars.joinToString("|"))
            .putString(KEY_MSFT_SYNC_ONEDRIVE_CSV, summary.syncedOneDriveFiles.joinToString("|"))
            .commit()
    }

    override fun loadTwoFactorAuthState(): TwoFactorAuthState {
        val enabled = prefs.getBoolean(KEY_2FA_ENABLED, false)
        val verified = prefs.getBoolean(KEY_2FA_VERIFIED, false)
        val secret = prefs.getString(KEY_2FA_SECRET, "JBSWY3DPEHPK3PXP") ?: "JBSWY3DPEHPK3PXP"
        val uri = prefs.getString(
            KEY_2FA_URI,
            "otpauth://totp/GoldenCalendar:account?secret=$secret&issuer=GoldenCalendar"
        ) ?: "otpauth://totp/GoldenCalendar:account?secret=$secret&issuer=GoldenCalendar"
        val expectedCode = prefs.getString(KEY_2FA_EXPECTED_CODE, "482910") ?: "482910"
        val lastVerifiedAt = prefs.getString(KEY_2FA_LAST_VERIFIED, "Not verified yet") ?: "Not verified yet"
        return TwoFactorAuthState(
            isEnabled = enabled,
            isVerified = verified,
            totpSecretBase32 = secret,
            otpAuthUri = uri,
            currentExpectedCode = expectedCode,
            lastVerifiedAt = lastVerifiedAt
        )
    }

    override fun saveTwoFactorAuthState(state: TwoFactorAuthState) {
        prefs.edit()
            .putBoolean(KEY_2FA_ENABLED, state.isEnabled)
            .putBoolean(KEY_2FA_VERIFIED, state.isVerified)
            .putString(KEY_2FA_SECRET, state.totpSecretBase32)
            .putString(KEY_2FA_URI, state.otpAuthUri)
            .putString(KEY_2FA_EXPECTED_CODE, state.currentExpectedCode)
            .putString(KEY_2FA_LAST_VERIFIED, state.lastVerifiedAt)
            .commit()
    }

    override fun loadPasskeyCredentials(): List<PasskeyCredential> {
        val raw = prefs.getString(KEY_PASSKEYS_JSON, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val list = mutableListOf<PasskeyCredential>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                PasskeyCredential(
                    credentialId = obj.getString("credential_id"),
                    providerOrAccount = obj.getString("provider_or_account"),
                    rpId = obj.optString("rp_id", "goldencalendar.app"),
                    publicKeyFingerprint = obj.getString("public_key_fingerprint"),
                    createdAtLabel = obj.optString("created_at_label", "Active Passkey")
                )
            )
        }
        return list
    }

    override fun savePasskeyCredentials(credentials: List<PasskeyCredential>) {
        val arr = JSONArray()
        credentials.forEach { pk ->
            val obj = JSONObject().apply {
                put("credential_id", pk.credentialId)
                put("provider_or_account", pk.providerOrAccount)
                put("rp_id", pk.rpId)
                put("public_key_fingerprint", pk.publicKeyFingerprint)
                put("created_at_label", pk.createdAtLabel)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_PASSKEYS_JSON, arr.toString()).commit()
    }

    override fun loadICalImportSummary(): ICalImportSummary {
        val lastFile = prefs.getString(KEY_ICAL_LAST_FILE, "None") ?: "None"
        val importedCount = prefs.getInt(KEY_ICAL_IMPORTED_COUNT, 0)
        val lastExport = prefs.getString(KEY_ICAL_LAST_EXPORT, "") ?: ""
        return ICalImportSummary(
            lastImportedFileName = lastFile,
            importedEventsCount = importedCount,
            lastExportedFilePath = lastExport,
            subscribedIcalUrls = loadSubscribedIcsUrls()
        )
    }

    override fun saveICalImportSummary(summary: ICalImportSummary) {
        prefs.edit()
            .putString(KEY_ICAL_LAST_FILE, summary.lastImportedFileName)
            .putInt(KEY_ICAL_IMPORTED_COUNT, summary.importedEventsCount)
            .putString(KEY_ICAL_LAST_EXPORT, summary.lastExportedFilePath)
            .commit()
    }

    override fun loadPostgresSyncStatus(): PostgresqlDatabaseSyncStatus {
        val url = prefs.getString(KEY_PG_REST_URL, "") ?: ""
        val key = prefs.getString(KEY_PG_API_KEY, "") ?: ""
        return PostgresqlDatabaseSyncStatus(
            restBaseUrl = url,
            apiKey = key,
            isConfigured = url.isNotBlank(),
            lastSyncSucceeded = prefs.getBoolean(KEY_PG_LAST_OK, false),
            pushedRecordsCount = prefs.getInt(KEY_PG_PUSHED, 0),
            pulledRecordsCount = prefs.getInt(KEY_PG_PULLED, 0),
            lastSyncLabel = prefs.getString(KEY_PG_LABEL, null)
                ?: if (url.isBlank()) "PostgreSQL sync not configured · data is saved on-device (SQLite)" else "PostgreSQL sync configured · waiting for first sync"
        )
    }

    override fun savePostgresSyncStatus(status: PostgresqlDatabaseSyncStatus) {
        prefs.edit()
            .putString(KEY_PG_REST_URL, status.restBaseUrl)
            .putString(KEY_PG_API_KEY, status.apiKey)
            .putBoolean(KEY_PG_LAST_OK, status.lastSyncSucceeded)
            .putInt(KEY_PG_PUSHED, status.pushedRecordsCount)
            .putInt(KEY_PG_PULLED, status.pulledRecordsCount)
            .putString(KEY_PG_LABEL, status.lastSyncLabel)
            .commit()
    }

    override fun loadOAuthAccessToken(provider: SsoProvider): String =
        prefs.getString("oauth_token_${provider.name}", "") ?: ""

    override fun saveOAuthAccessToken(provider: SsoProvider, token: String) {
        prefs.edit().putString("oauth_token_${provider.name}", token).commit()
    }

    override fun loadOAuthRefreshToken(provider: SsoProvider): String =
        prefs.getString("oauth_refresh_token_${provider.name}", "") ?: ""

    override fun saveOAuthRefreshToken(provider: SsoProvider, refreshToken: String) {
        prefs.edit().putString("oauth_refresh_token_${provider.name}", refreshToken).commit()
    }

    override fun loadCustomOAuthClientId(provider: SsoProvider): String =
        prefs.getString("custom_oauth_client_id_${provider.name}", "") ?: ""

    override fun saveCustomOAuthClientId(provider: SsoProvider, clientId: String) {
        prefs.edit().putString("custom_oauth_client_id_${provider.name}", clientId.trim()).commit()
    }

    override fun loadSubscribedIcsUrls(): List<String> {
        val raw = prefs.getString(KEY_SUBSCRIBED_ICS_URLS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }

    override fun saveSubscribedIcsUrls(urls: List<String>) {
        val clean = urls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        prefs.edit().putString(KEY_SUBSCRIBED_ICS_URLS, clean.joinToString("\n")).commit()
    }

    override fun loadSocialAuthSessions(): List<SocialAuthSessionRecord> {
        val sqliteResult = try {
            val db = writableDatabase
            createV4BackendTablesAndIndexes(db)
            val result = mutableListOf<SocialAuthSessionRecord>()
            db.query(
                TABLE_SOCIAL_SESSIONS,
                null,
                null,
                null,
                null,
                null,
                "provider ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val provider = runCatching {
                        SsoProvider.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("provider")))
                    }.getOrNull() ?: continue
                    val platform = runCatching {
                        IntegrationPlatform.valueOf(cursor.optString("platform", provider.linkedPlatform.name))
                    }.getOrDefault(provider.linkedPlatform)
                    result.add(
                        SocialAuthSessionRecord(
                            provider = provider,
                            platform = platform,
                            accountHandle = cursor.optString("account_handle", provider.defaultAccountHandle),
                            email = cursor.optString("email", provider.defaultEmail),
                            displayName = cursor.optString("display_name", provider.providerName),
                            accessTokenPreview = cursor.optString("access_token_preview", ""),
                            scopes = cursor.optString("scopes_csv", "").splitCsv(),
                            isConnected = cursor.optInt("is_connected", 1) == 1,
                            authModeLabel = cursor.optString("auth_mode_label", "OAuth2 PKCE / Social Session"),
                            authenticatedAtLabel = cursor.optString("authenticated_at_label", "Authenticated · Active Session"),
                            syncedEventsCount = cursor.optInt("synced_events_count", 0)
                        )
                    )
                }
            }
            result.sortedBy { it.provider.ordinal }
        } catch (t: Throwable) {
            emptyList()
        }
        if (sqliteResult.isNotEmpty()) return sqliteResult
        return loadSocialAuthSessionsFromPrefsFallback()
    }

    override fun saveSocialAuthSession(session: SocialAuthSessionRecord) {
        val updatedFallback = loadSocialAuthSessionsFromPrefsFallback()
            .filterNot { it.provider == session.provider } + session
        saveSocialAuthSessionsToPrefsFallback(updatedFallback)
        try {
            val db = writableDatabase
            createV4BackendTablesAndIndexes(db)
            val values = ContentValues().apply {
                put("provider", session.provider.name)
                put("platform", session.platform.name)
                put("account_handle", session.accountHandle)
                put("email", session.email)
                put("display_name", session.displayName)
                put("access_token_preview", session.accessTokenPreview)
                put("scopes_csv", session.scopes.joinToString("|"))
                put("is_connected", if (session.isConnected) 1 else 0)
                put("auth_mode_label", session.authModeLabel)
                put("authenticated_at_label", session.authenticatedAtLabel)
                put("synced_events_count", session.syncedEventsCount)
            }
            db.insertWithOnConflict(
                TABLE_SOCIAL_SESSIONS,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (_: Throwable) {
        }
    }

    override fun removeSocialAuthSession(provider: SsoProvider) {
        prefs.edit()
            .remove("oauth_token_${provider.name}")
            .remove("oauth_refresh_token_${provider.name}")
            .commit()
        val remaining = loadSocialAuthSessionsFromPrefsFallback().filterNot { it.provider == provider }
        saveSocialAuthSessionsToPrefsFallback(remaining)
        try {
            val db = writableDatabase
            createV4BackendTablesAndIndexes(db)
            db.delete(TABLE_SOCIAL_SESSIONS, "provider = ?", arrayOf(provider.name))
        } catch (_: Throwable) {
        }
    }

    override fun loadGoogleSyncJournal(): List<GoogleCalendarSyncJournalEntry> {
        val sqliteList = try {
            val db = writableDatabase
            createV4BackendTablesAndIndexes(db)
            val list = mutableListOf<GoogleCalendarSyncJournalEntry>()
            db.query(
                TABLE_GOOGLE_SYNC_JOURNAL,
                null,
                null,
                null,
                null,
                null,
                "created_epoch_ms DESC",
                "40"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(
                        GoogleCalendarSyncJournalEntry(
                            syncId = cursor.optString("sync_id"),
                            operation = cursor.optString("operation"),
                            eventId = cursor.optString("event_id"),
                            eventTitle = cursor.optString("event_title"),
                            googleCalendarAccount = cursor.optString("google_calendar_account"),
                            syncChannel = cursor.optString("sync_channel"),
                            timestampLabel = cursor.optString("timestamp_label")
                        )
                    )
                }
            }
            list
        } catch (t: Throwable) {
            emptyList()
        }
        if (sqliteList.isNotEmpty()) return sqliteList
        return loadGoogleSyncJournalFromPrefsFallback()
    }

    override fun appendGoogleSyncJournalEntry(entry: GoogleCalendarSyncJournalEntry) {
        val currentFallback = loadGoogleSyncJournalFromPrefsFallback().filterNot { it.syncId == entry.syncId }
        saveGoogleSyncJournalToPrefsFallback((listOf(entry) + currentFallback).take(40))
        try {
            val db = writableDatabase
            createV4BackendTablesAndIndexes(db)
            val values = ContentValues().apply {
                put("sync_id", entry.syncId)
                put("operation", entry.operation)
                put("event_id", entry.eventId)
                put("event_title", entry.eventTitle)
                put("google_calendar_account", entry.googleCalendarAccount)
                put("sync_channel", entry.syncChannel)
                put("timestamp_label", entry.timestampLabel)
                put("created_epoch_ms", System.currentTimeMillis())
            }
            db.insertWithOnConflict(
                TABLE_GOOGLE_SYNC_JOURNAL,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (_: Throwable) {
        }
    }

    private fun loadSocialAuthSessionsFromPrefsFallback(): List<SocialAuthSessionRecord> {
        val raw = prefs.getString("social_auth_sessions_json", null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<SocialAuthSessionRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val provider = SsoProvider.valueOf(obj.getString("provider"))
                val platform = runCatching { IntegrationPlatform.valueOf(obj.optString("platform")) }
                    .getOrDefault(provider.linkedPlatform)
                list.add(
                    SocialAuthSessionRecord(
                        provider = provider,
                        platform = platform,
                        accountHandle = obj.optString("account_handle", provider.defaultAccountHandle),
                        email = obj.optString("email", provider.defaultEmail),
                        displayName = obj.optString("display_name", provider.providerName),
                        accessTokenPreview = obj.optString("access_token_preview", ""),
                        scopes = obj.optString("scopes_csv", "").splitCsv(),
                        isConnected = obj.optBoolean("is_connected", true),
                        authModeLabel = obj.optString("auth_mode_label", "OAuth2 PKCE / Social Session"),
                        authenticatedAtLabel = obj.optString("authenticated_at_label", "Authenticated · Active Session"),
                        syncedEventsCount = obj.optInt("synced_events_count", 0)
                    )
                )
            }
            list.sortedBy { it.provider.ordinal }
        }.getOrDefault(emptyList())
    }

    private fun saveSocialAuthSessionsToPrefsFallback(sessions: List<SocialAuthSessionRecord>) {
        val arr = JSONArray()
        sessions.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("provider", s.provider.name)
                    put("platform", s.platform.name)
                    put("account_handle", s.accountHandle)
                    put("email", s.email)
                    put("display_name", s.displayName)
                    put("access_token_preview", s.accessTokenPreview)
                    put("scopes_csv", s.scopes.joinToString("|"))
                    put("is_connected", s.isConnected)
                    put("auth_mode_label", s.authModeLabel)
                    put("authenticated_at_label", s.authenticatedAtLabel)
                    put("synced_events_count", s.syncedEventsCount)
                }
            )
        }
        prefs.edit().putString("social_auth_sessions_json", arr.toString()).commit()
    }

    private fun loadGoogleSyncJournalFromPrefsFallback(): List<GoogleCalendarSyncJournalEntry> {
        val raw = prefs.getString("google_sync_journal_json", null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<GoogleCalendarSyncJournalEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    GoogleCalendarSyncJournalEntry(
                        syncId = obj.optString("sync_id"),
                        operation = obj.optString("operation"),
                        eventId = obj.optString("event_id"),
                        eventTitle = obj.optString("event_title"),
                        googleCalendarAccount = obj.optString("google_calendar_account"),
                        syncChannel = obj.optString("sync_channel"),
                        timestampLabel = obj.optString("timestamp_label")
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun saveGoogleSyncJournalToPrefsFallback(entries: List<GoogleCalendarSyncJournalEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("sync_id", e.syncId)
                    put("operation", e.operation)
                    put("event_id", e.eventId)
                    put("event_title", e.eventTitle)
                    put("google_calendar_account", e.googleCalendarAccount)
                    put("sync_channel", e.syncChannel)
                    put("timestamp_label", e.timestampLabel)
                }
            )
        }
        prefs.edit().putString("google_sync_journal_json", arr.toString()).commit()
    }

    override fun loadCalendarAclEntries(calendarId: String): List<CalendarAclEntry> {
        val sqliteList = try {
            val db = writableDatabase
            createV5BackendTablesAndIndexes(db)
            val list = mutableListOf<CalendarAclEntry>()
            db.query(
                TABLE_CALENDAR_ACLS,
                null,
                "calendar_id = ?",
                arrayOf(calendarId),
                null,
                null,
                "grantee_email ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(
                        CalendarAclEntry(
                            calendarId = cursor.optString("calendar_id", calendarId),
                            granteeEmail = cursor.optString("grantee_email"),
                            role = enumOr(cursor.optString("role", "READER"), CalendarAclRole.READER),
                            updatedAtEpochMs = cursor.optLong("updated_at_epoch_ms", 0L)
                        )
                    )
                }
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
        if (sqliteList.isNotEmpty()) return sqliteList
        return loadCalendarAclsFromPrefsFallback(calendarId)
    }

    override fun saveCalendarAclEntry(entry: CalendarAclEntry) {
        val currentFallback = loadCalendarAclsFromPrefsFallback(entry.calendarId)
            .filterNot { it.granteeEmail.equals(entry.granteeEmail, ignoreCase = true) }
        saveCalendarAclsToPrefsFallback(entry.calendarId, currentFallback + entry)
        try {
            val db = writableDatabase
            createV5BackendTablesAndIndexes(db)
            val values = ContentValues().apply {
                put("calendar_id", entry.calendarId)
                put("grantee_email", entry.granteeEmail.trim().lowercase())
                put("role", entry.role.name)
                put("updated_at_epoch_ms", entry.updatedAtEpochMs)
            }
            db.insertWithOnConflict(
                TABLE_CALENDAR_ACLS,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (_: Throwable) {
        }
    }

    private fun loadCalendarAclsFromPrefsFallback(calendarId: String): List<CalendarAclEntry> {
        val raw = prefs.getString("calendar_acls_${calendarId}_json", null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                CalendarAclEntry(
                    calendarId = obj.optString("calendar_id", calendarId),
                    granteeEmail = obj.optString("grantee_email"),
                    role = enumOr(obj.optString("role", "READER"), CalendarAclRole.READER),
                    updatedAtEpochMs = obj.optLong("updated_at_epoch_ms", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCalendarAclsToPrefsFallback(calendarId: String, entries: List<CalendarAclEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("calendar_id", e.calendarId)
                    put("grantee_email", e.granteeEmail)
                    put("role", e.role.name)
                    put("updated_at_epoch_ms", e.updatedAtEpochMs)
                }
            )
        }
        prefs.edit().putString("calendar_acls_${calendarId}_json", arr.toString()).commit()
    }

    override fun loadBackendDatabaseHealth(): BackendDatabaseHealthSummary {
        val allEvents = loadEvents()
        val sessions = loadSocialAuthSessions()
        val journal = loadGoogleSyncJournal()
        val walActive = runCatching { writableDatabase.isWriteAheadLoggingEnabled }.getOrDefault(true)
        return BackendDatabaseHealthSummary(
            schemaVersion = DATABASE_VERSION,
            walModeEnabled = walActive,
            indexedTablesCount = 5,
            totalEventsCount = allEvents.size,
            totalTasksCount = allEvents.count { it.platform == IntegrationPlatform.TASKS || it.entryType == CreationEntryType.TASK },
            totalSeriesCount = allEvents.count { it.recurrence != RecurrenceRule.NONE || it.entryType == CreationEntryType.SERIES },
            activeSocialSessionsCount = sessions.count { it.isConnected },
            googleSyncJournalEntriesCount = journal.size,
            pendingDirtyEventsCount = allEvents.count { it.isModifiedByUser },
            lastTransactionLabel = if (journal.isNotEmpty()) {
                "SQLite v$DATABASE_VERSION WAL · Last sync: ${journal.first().operation} (${journal.first().eventTitle})"
            } else {
                "SQLite v$DATABASE_VERSION WAL · 5 Relational Tables + PostgreSQL Ready"
            }
        )
    }

    override fun loadNotifiedEventKeys(): Set<String> =
        prefs.getStringSet(KEY_NOTIFIED_KEYS, emptySet())?.toSet() ?: emptySet()

    override fun saveNotifiedEventKeys(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_NOTIFIED_KEYS, keys.toList().takeLast(300).toSet()).commit()
    }

    override fun loadDisabledDeviceCalendarIds(): Set<Long> {
        val csv = prefs.getString(KEY_DISABLED_DEVICE_CAL_IDS, "") ?: ""
        return csv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
    }

    override fun saveDisabledDeviceCalendarIds(ids: Set<Long>) {
        prefs.edit().putString(KEY_DISABLED_DEVICE_CAL_IDS, ids.sorted().joinToString(",")).commit()
    }

    override fun loadDiscoveredDeviceCalendars(): List<DeviceCalendarInfo> {
        val raw = prefs.getString(KEY_DISCOVERED_DEVICE_CALS_JSON, "") ?: ""
        if (raw.isBlank()) return emptyList()
        val disabled = loadDisabledDeviceCalendarIds()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<DeviceCalendarInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val calId = obj.optLong("id", -1L)
                if (calId < 0L) continue
                list.add(
                    DeviceCalendarInfo(
                        calendarId = calId,
                        accountName = obj.optString("account_name", ""),
                        accountType = obj.optString("account_type", ""),
                        displayName = obj.optString("display_name", "Calendar"),
                        colorHex = obj.optLong("color_hex", 0xFF4285F4),
                        isEnabled = calId !in disabled
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    override fun saveDiscoveredDeviceCalendars(calendars: List<DeviceCalendarInfo>) {
        val arr = JSONArray()
        calendars.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.calendarId)
                    put("account_name", c.accountName)
                    put("account_type", c.accountType)
                    put("display_name", c.displayName)
                    put("color_hex", c.colorHex)
                }
            )
        }
        prefs.edit().putString(KEY_DISCOVERED_DEVICE_CALS_JSON, arr.toString()).commit()
    }

    override fun loadGoogleSyncSummary(): GoogleSyncSummary {
        val email = prefs.getString(KEY_GOOGLE_SYNC_EMAIL, "") ?: ""
        val loggedIn = prefs.getBoolean(KEY_GOOGLE_SYNC_LOGGED_IN, false)
        val lastTimestamp = prefs.getString(KEY_GOOGLE_SYNC_TIMESTAMP, "Not signed in · Connect your Google account to sync")
            ?: "Not signed in · Connect your Google account to sync"
        val scopesCsv = prefs.getString(KEY_GOOGLE_SYNC_SCOPES_CSV, null)
        val scopes = if (scopesCsv == null) {
            GoogleSyncScope.entries.toSet()
        } else if (scopesCsv.isBlank()) {
            emptySet()
        } else {
            scopesCsv.split("|").mapNotNull { runCatching { GoogleSyncScope.valueOf(it) }.getOrNull() }.toSet()
        }
        val tasksCount = prefs.getInt(KEY_GOOGLE_SYNC_TASKS_COUNT, 0)
        val eventsCount = prefs.getInt(KEY_GOOGLE_SYNC_EVENTS_COUNT, 0)
        val contacts = if (seedSampleEvents && loggedIn && GoogleSyncScope.GOOGLE_CONTACTS in scopes) {
            SunriseSeedData.syncedGoogleContacts(email)
        } else {
            emptyList()
        }
        val driveFiles = if (seedSampleEvents && loggedIn && GoogleSyncScope.GOOGLE_DRIVE in scopes) {
            SunriseSeedData.syncedGoogleDriveAttachments(email)
        } else {
            emptyList()
        }
        return GoogleSyncSummary(
            googleAccountEmail = email,
            isGoogleLoggedIn = loggedIn,
            lastSyncedTimestamp = lastTimestamp,
            enabledScopes = scopes,
            syncedContacts = contacts,
            syncedDriveFiles = driveFiles,
            syncedTasksCount = tasksCount,
            syncedEventsCount = eventsCount
        )
    }

    override fun saveGoogleSyncSummary(summary: GoogleSyncSummary) {
        prefs.edit()
            .putString(KEY_GOOGLE_SYNC_EMAIL, summary.googleAccountEmail)
            .putBoolean(KEY_GOOGLE_SYNC_LOGGED_IN, summary.isGoogleLoggedIn)
            .putString(KEY_GOOGLE_SYNC_TIMESTAMP, summary.lastSyncedTimestamp)
            .putString(KEY_GOOGLE_SYNC_SCOPES_CSV, summary.enabledScopes.joinToString("|") { it.name })
            .putInt(KEY_GOOGLE_SYNC_TASKS_COUNT, summary.syncedTasksCount)
            .putInt(KEY_GOOGLE_SYNC_EVENTS_COUNT, summary.syncedEventsCount)
            .commit()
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
                val driveIndex = cursor.getColumnIndex("drive_attachments_csv")
                val driveRaw = if (driveIndex >= 0) cursor.getString(driveIndex) ?: "" else ""
                val taskListIndex = cursor.getColumnIndex("google_task_list")
                val taskListName = if (taskListIndex >= 0) cursor.getString(taskListIndex) ?: "My Tasks" else "My Tasks"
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
                        isCompleted = cursor.getInt(cursor.getColumnIndexOrThrow("is_completed")) == 1,
                        driveAttachments = if (driveRaw.isBlank()) emptyList() else driveRaw.split("|"),
                        googleTaskListName = taskListName.ifBlank { "My Tasks" },
                        tags = cursor.optString("tags_csv").splitCsv(),
                        customUserNotes = cursor.optString("custom_user_notes"),
                        isModifiedByUser = cursor.optInt("is_modified_by_user") == 1,
                        entryType = enumOr(cursor.optString("entry_type"), CreationEntryType.EVENT),
                        seriesInterval = cursor.optInt("series_interval", 1).coerceAtLeast(1),
                        seriesDaysOfWeek = cursor.optString("series_days_csv").splitCsv()
                            .mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() },
                        seriesEndCondition = enumOr(cursor.optString("series_end_condition"), SeriesEndCondition.NEVER),
                        seriesEndDateIso = cursor.optString("series_end_date_iso"),
                        seriesMaxOccurrences = cursor.optInt("series_max_occurrences", 12),
                        visibility = enumOr(cursor.optString("visibility"), EventVisibility.DEFAULT),
                        availability = enumOr(cursor.optString("availability"), EventAvailability.BUSY),
                        taskPriority = enumOr(cursor.optString("task_priority"), TaskPriority.NORMAL),
                        icalUid = cursor.optString("ical_uid"),
                        timeZoneId = cursor.optString("time_zone_id").ifBlank { "America/Los_Angeles" },
                        recurringEventId = cursor.optString("recurring_event_id"),
                        originalDateIso = cursor.optString("original_date_iso"),
                        exdatesIso = cursor.optString("exdates_csv").splitCsv(),
                        sequence = cursor.optInt("sequence", 0),
                        etag = cursor.optString("etag"),
                        syncSeq = cursor.optLong("sync_seq", 0L),
                        deletedAtEpochMs = cursor.optLong("deleted_at_epoch_ms", 0L)
                    )
                )
            }
        }
        return result
    }

    private fun android.database.Cursor.optString(column: String, default: String = ""): String {
        val idx = getColumnIndex(column)
        return if (idx >= 0) getString(idx) ?: default else default
    }

    private fun android.database.Cursor.optInt(column: String, default: Int = 0): Int {
        val idx = getColumnIndex(column)
        return if (idx >= 0) getInt(idx) else default
    }

    private fun android.database.Cursor.optLong(column: String, default: Long = 0L): Long {
        val idx = getColumnIndex(column)
        return if (idx >= 0) getLong(idx) else default
    }

    private fun String.splitCsv(): List<String> =
        if (isBlank()) emptyList() else split("|").map { it.trim() }.filter { it.isNotEmpty() }

    private inline fun <reified T : Enum<T>> enumOr(raw: String, default: T): T =
        runCatching { enumValueOf<T>(raw) }.getOrDefault(default)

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
        // Upgrade path: add rows for platforms introduced in newer versions (e.g. National Holidays)
        if (result.isNotEmpty()) {
            val known = result.map { it.platform }.toSet()
            IntegrationPlatform.entries.filter { it !in known }.forEach { missing ->
                val account = PlatformAccount(
                    platform = missing,
                    accountHandle = missing.defaultAccount,
                    isEnabled = true,
                    syncedEventCount = 0,
                    lastSyncedLabel = "Ready"
                )
                runCatching { writableDatabase.insert(TABLE_PLATFORMS, null, account.toContentValues()) }
                result.add(account)
            }
        }
        return result
    }

    private fun loadEventsFromPrefsFallback(): List<CalendarEvent> {
        val raw = prefs.getString(KEY_EVENTS_JSON, null)
        if (raw.isNullOrBlank()) {
            val seeded = if (seedSampleEvents) SunriseSeedData.initialEvents(anchorDate) else emptyList()
            saveEventsToPrefsFallback(seeded)
            return seeded
        }
        val arr = JSONArray(raw)
        val list = mutableListOf<CalendarEvent>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val attendeesCsv = obj.optString("attendees_csv", "")
            val driveCsv = obj.optString("drive_attachments_csv", "")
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
                    isCompleted = obj.optBoolean("is_completed", false),
                    driveAttachments = if (driveCsv.isBlank()) emptyList() else driveCsv.split("|"),
                    googleTaskListName = obj.optString("google_task_list", "My Tasks").ifBlank { "My Tasks" },
                    tags = obj.optString("tags_csv", "").splitCsv(),
                    customUserNotes = obj.optString("custom_user_notes", ""),
                    isModifiedByUser = obj.optBoolean("is_modified_by_user", false),
                    entryType = enumOr(obj.optString("entry_type", ""), CreationEntryType.EVENT),
                    seriesInterval = obj.optInt("series_interval", 1).coerceAtLeast(1),
                    seriesDaysOfWeek = obj.optString("series_days_csv", "").splitCsv()
                        .mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() },
                    seriesEndCondition = enumOr(obj.optString("series_end_condition", ""), SeriesEndCondition.NEVER),
                    seriesEndDateIso = obj.optString("series_end_date_iso", ""),
                    seriesMaxOccurrences = obj.optInt("series_max_occurrences", 12),
                    visibility = enumOr(obj.optString("visibility", ""), EventVisibility.DEFAULT),
                    availability = enumOr(obj.optString("availability", ""), EventAvailability.BUSY),
                    taskPriority = enumOr(obj.optString("task_priority", ""), TaskPriority.NORMAL),
                    icalUid = obj.optString("ical_uid", ""),
                    timeZoneId = obj.optString("time_zone_id", "America/Los_Angeles").ifBlank { "America/Los_Angeles" },
                    recurringEventId = obj.optString("recurring_event_id", ""),
                    originalDateIso = obj.optString("original_date_iso", ""),
                    exdatesIso = obj.optString("exdates_csv", "").splitCsv(),
                    sequence = obj.optInt("sequence", 0),
                    etag = obj.optString("etag", ""),
                    syncSeq = obj.optLong("sync_seq", 0L),
                    deletedAtEpochMs = obj.optLong("deleted_at_epoch_ms", 0L)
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
                put("drive_attachments_csv", ev.driveAttachments.joinToString("|"))
                put("google_task_list", ev.googleTaskListName)
                put("tags_csv", ev.tags.joinToString("|"))
                put("custom_user_notes", ev.customUserNotes)
                put("is_modified_by_user", ev.isModifiedByUser)
                put("entry_type", ev.entryType.name)
                put("series_interval", ev.seriesInterval)
                put("series_days_csv", ev.seriesDaysOfWeek.joinToString("|") { it.name })
                put("series_end_condition", ev.seriesEndCondition.name)
                put("series_end_date_iso", ev.seriesEndDateIso)
                put("series_max_occurrences", ev.seriesMaxOccurrences)
                put("visibility", ev.visibility.name)
                put("availability", ev.availability.name)
                put("task_priority", ev.taskPriority.name)
                put("ical_uid", ev.icalUid)
                put("time_zone_id", ev.timeZoneId)
                put("recurring_event_id", ev.recurringEventId)
                put("original_date_iso", ev.originalDateIso)
                put("exdates_csv", ev.exdatesIso.joinToString("|"))
                put("sequence", ev.sequence)
                put("etag", ev.etag)
                put("sync_seq", ev.syncSeq)
                put("deleted_at_epoch_ms", ev.deletedAtEpochMs)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_EVENTS_JSON, arr.toString()).commit()
    }

    private fun loadPlatformsFromPrefsFallback(): List<PlatformAccount> {
        val raw = prefs.getString(KEY_PLATFORMS_JSON, null)
        if (raw.isNullOrBlank()) {
            val seeded = if (seedSampleEvents) SunriseSeedData.defaultPlatformAccounts() else SunriseSeedData.freshPlatformAccounts()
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
            put("drive_attachments_csv", driveAttachments.joinToString("|"))
            put("google_task_list", googleTaskListName)
            put("tags_csv", tags.joinToString("|"))
            put("custom_user_notes", customUserNotes)
            put("is_modified_by_user", if (isModifiedByUser) 1 else 0)
            put("entry_type", entryType.name)
            put("series_interval", seriesInterval)
            put("series_days_csv", seriesDaysOfWeek.joinToString("|") { it.name })
            put("series_end_condition", seriesEndCondition.name)
            put("series_end_date_iso", seriesEndDateIso)
            put("series_max_occurrences", seriesMaxOccurrences)
            put("visibility", visibility.name)
            put("availability", availability.name)
            put("task_priority", taskPriority.name)
            put("ical_uid", icalUid)
            put("time_zone_id", timeZoneId)
            put("recurring_event_id", recurringEventId)
            put("original_date_iso", originalDateIso)
            put("exdates_csv", exdatesIso.joinToString("|"))
            put("sequence", sequence)
            put("etag", etag)
            put("sync_seq", syncSeq)
            put("deleted_at_epoch_ms", deletedAtEpochMs)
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
        const val DATABASE_VERSION = 5
        private val V3_EVENT_COLUMNS = listOf(
            "tags_csv" to "TEXT NOT NULL DEFAULT ''",
            "custom_user_notes" to "TEXT NOT NULL DEFAULT ''",
            "is_modified_by_user" to "INTEGER NOT NULL DEFAULT 0",
            "entry_type" to "TEXT NOT NULL DEFAULT 'EVENT'",
            "series_interval" to "INTEGER NOT NULL DEFAULT 1",
            "series_days_csv" to "TEXT NOT NULL DEFAULT ''",
            "series_end_condition" to "TEXT NOT NULL DEFAULT 'NEVER'",
            "series_end_date_iso" to "TEXT NOT NULL DEFAULT ''",
            "series_max_occurrences" to "INTEGER NOT NULL DEFAULT 12",
            "visibility" to "TEXT NOT NULL DEFAULT 'DEFAULT'",
            "availability" to "TEXT NOT NULL DEFAULT 'BUSY'",
            "task_priority" to "TEXT NOT NULL DEFAULT 'NORMAL'",
            "ical_uid" to "TEXT NOT NULL DEFAULT ''",
            "time_zone_id" to "TEXT NOT NULL DEFAULT 'America/Los_Angeles'"
        )
        private val V5_EVENT_COLUMNS = listOf(
            "recurring_event_id" to "TEXT NOT NULL DEFAULT ''",
            "original_date_iso" to "TEXT NOT NULL DEFAULT ''",
            "exdates_csv" to "TEXT NOT NULL DEFAULT ''",
            "sequence" to "INTEGER NOT NULL DEFAULT 0",
            "etag" to "TEXT NOT NULL DEFAULT ''",
            "sync_seq" to "INTEGER NOT NULL DEFAULT 0",
            "deleted_at_epoch_ms" to "INTEGER NOT NULL DEFAULT 0"
        )
        private const val KEY_PG_REST_URL = "pg_rest_url"
        private const val KEY_PG_API_KEY = "pg_api_key"
        private const val KEY_PG_LAST_OK = "pg_last_ok"
        private const val KEY_PG_PUSHED = "pg_pushed"
        private const val KEY_PG_PULLED = "pg_pulled"
        private const val KEY_PG_LABEL = "pg_label"
        private const val KEY_NOTIFIED_KEYS = "notified_event_keys"
        const val PREFS_FALLBACK_NAME = "sunrise_calendar_fallback_store"
        private const val KEY_INSTALL_TIMESTAMP = "package_install_timestamp"
        private const val KEY_EVENTS_JSON = "events_json"
        private const val KEY_PLATFORMS_JSON = "platforms_json"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_UI_SCALE_PRESET = "ui_scale_preset"
        private const val KEY_LAYOUT_OVERRIDE = "layout_override_mode"
        private const val KEY_PROFILE_USERNAME = "profile_username"
        private const val KEY_PROFILE_DISPLAY_NAME = "profile_display_name"
        private const val KEY_PROFILE_EMAIL = "profile_email"
        private const val KEY_PROFILE_BIO = "profile_bio"
        private const val KEY_PROFILE_PHONE = "profile_phone"
        private const val KEY_PROFILE_LOCATION = "profile_location"
        private const val KEY_PROFILE_AVATAR_URI = "profile_avatar_uri"
        private const val KEY_PROFILE_AVATAR_PRESET = "profile_avatar_preset"
        private const val KEY_PROFILE_LOGGED_IN = "profile_logged_in"
        private const val KEY_PROFILE_AUTH_METHOD = "profile_auth_method"
        private const val KEY_PROFILE_SSO_CSV = "profile_sso_csv"
        private const val KEY_WIDGET_VIEW_MODE = "widget_view_mode"
        private const val KEY_WIDGET_THEME_STYLE = "widget_theme_style"
        private const val KEY_WIDGET_SHOW_WEATHER = "widget_show_weather"
        private const val KEY_WIDGET_SHOW_BADGES = "widget_show_badges"
        private const val KEY_WIDGET_MAX_EVENTS = "widget_max_events"
        private const val KEY_WIDGET_COMPACT_ROWS = "widget_compact_rows"
        private const val KEY_WIDGET_DISABLED_PLATFORMS = "widget_disabled_platforms"
        private const val KEY_APP_ACCENT = "app_accent"
        private const val KEY_APP_FONT_FAMILY = "app_font_family"
        private const val KEY_APP_THEME_MODE = "app_theme_mode"
        private const val KEY_APP_USE_CELSIUS = "app_use_celsius"
        private const val KEY_APP_USE_24_HOUR_TIME = "app_use_24_hour_time"
        private const val KEY_APP_START_MONDAY = "app_start_monday"
        private const val KEY_APP_USE_WORK_PROFILE = "app_use_work_profile"
        private const val KEY_APP_WORK_PROFILE_LABEL = "app_work_profile_label"
        private const val KEY_EXCHANGE_CONNECTED = "exchange_connected"
        private const val KEY_EXCHANGE_EMAIL = "exchange_email"
        private const val KEY_EXCHANGE_USERNAME = "exchange_username"
        private const val KEY_EXCHANGE_DOMAIN = "exchange_domain"
        private const val KEY_EXCHANGE_SERVER_URL = "exchange_server_url"
        private const val KEY_EXCHANGE_TENANT_ID = "exchange_tenant_id"
        private const val KEY_EXCHANGE_PROTOCOL = "exchange_protocol"
        private const val KEY_EXCHANGE_MODERN_AUTH = "exchange_modern_auth"
        private const val KEY_EXCHANGE_WORK_PROFILE = "exchange_work_profile"
        private const val KEY_EXCHANGE_LAST_SYNC = "exchange_last_sync"
        private const val KEY_EXCHANGE_EVENTS_COUNT = "exchange_events_count"
        private const val KEY_EXCHANGE_CONTACTS_COUNT = "exchange_contacts_count"
        private const val KEY_APP_CUSTOM_CALENDARS = "app_custom_calendars_v1"

        private fun encodeCustomCalendars(list: List<com.droid.sunrisecalendar.model.CustomCalendarInfo>): String {
            return list.joinToString("\n") { cal ->
                val safeName = cal.name.replace("|", " ").replace("\n", " ").trim()
                val safeDesc = cal.description.replace("|", " ").replace("\n", " ").trim()
                "${cal.id}|$safeName|${cal.colorHex}|$safeDesc|${cal.isEnabled}|${cal.createdAtEpochMs}"
            }
        }

        private fun decodeCustomCalendars(raw: String): List<com.droid.sunrisecalendar.model.CustomCalendarInfo> {
            if (raw.isBlank()) return emptyList()
            return raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split("|")
                    if (parts.size < 3) return@mapNotNull null
                    val id = parts[0].trim()
                    val name = parts[1].trim()
                    if (id.isBlank() || name.isBlank()) return@mapNotNull null
                    com.droid.sunrisecalendar.model.CustomCalendarInfo(
                        id = id,
                        name = name,
                        colorHex = parts[2].toLongOrNull() ?: 0xFFFF5A36L,
                        description = parts.getOrNull(3).orEmpty(),
                        isEnabled = parts.getOrNull(4)?.toBooleanStrictOrNull() ?: true,
                        createdAtEpochMs = parts.getOrNull(5)?.toLongOrNull() ?: 0L
                    )
                }.toList()
        }
        private const val KEY_APP_SHOW_WEATHER_BANNER = "app_show_weather_banner"
        private const val KEY_GOOGLE_SYNC_EMAIL = "google_sync_email"
        private const val KEY_GOOGLE_SYNC_LOGGED_IN = "google_sync_logged_in"
        private const val KEY_GOOGLE_SYNC_TIMESTAMP = "google_sync_timestamp"
        private const val KEY_GOOGLE_SYNC_SCOPES_CSV = "google_sync_scopes_csv"
        private const val KEY_GOOGLE_SYNC_TASKS_COUNT = "google_sync_tasks_count"
        private const val KEY_GOOGLE_SYNC_EVENTS_COUNT = "google_sync_events_count"
        private const val KEY_PROFILE_PASSKEY_CSV = "profile_passkey_csv"
        private const val KEY_PROFILE_2FA_ENABLED = "profile_2fa_enabled"
        private const val KEY_PROFILE_2FA_VERIFIED = "profile_2fa_verified"
        private const val KEY_PROFILE_PRIMARY_PASSKEY = "profile_primary_passkey"
        private const val KEY_APP_TIMEZONE_ID = "app_timezone_id"
        private const val KEY_APP_AUTO_SYNC_TIMEZONE = "app_auto_sync_timezone"
        private const val KEY_APP_WEATHER_LOCATION = "app_weather_location"
        private const val KEY_APP_WEATHER_ZIP_CODE = "app_weather_zip_code"
        private const val KEY_APP_WEATHER_LAT = "app_weather_lat"
        private const val KEY_APP_WEATHER_LON = "app_weather_lon"
        private const val KEY_APP_SYNC_DAY_TO_DAY_WEATHER = "app_sync_day_to_day_weather"
        private const val KEY_APP_KEEP_CALENDAR_LINKS_IN_APP = "app_keep_calendar_links_in_app"
        private const val KEY_APP_CONTACTS_BIRTHDAYS_LINKED = "app_contacts_birthdays_linked"
        private const val KEY_APP_CONTACTS_PROMPT_ANSWERED = "app_contacts_birthday_prompt_answered"
        private const val KEY_APP_SHOW_NATIONAL_HOLIDAYS = "app_show_national_holidays"
        private const val KEY_APP_HOLIDAY_COUNTRY = "app_holiday_country_code"
        private const val KEY_APP_OPENWEATHER_KEY = "app_openweather_key"
        private const val KEY_APP_DEFAULT_REMINDER_MINS = "app_default_reminder_mins"
        private const val KEY_APP_DEFAULT_DURATION_MINS = "app_default_duration_mins"
        private const val KEY_APP_SHOW_SOCIAL_PANEL = "app_show_social_panel"
        private const val KEY_APP_CALENDAR_PANEL_WIDTH_DP = "app_calendar_panel_width_dp"
        private const val KEY_APP_INSPECTOR_PANEL_WIDTH_DP = "app_inspector_panel_width_dp"
        private const val KEY_APP_MAIN_PANEL_WEIGHT = "app_main_panel_weight"
        private const val KEY_APP_COMPACT_CALENDAR_HEIGHT_DP = "app_compact_calendar_height_dp"
        private const val KEY_APP_COMPACT_DESCRIPTOR_FRACTION = "app_compact_descriptor_fraction"
        private const val KEY_APP_SHOW_PANELS_MENU = "app_show_panels_menu"
        private const val KEY_APP_THIRD_PANEL_PLACEMENT = "app_third_panel_placement"
        private const val KEY_APP_THIRD_PANEL_BOTTOM_HEIGHT_DP = "app_third_panel_bottom_height_dp"
        private const val KEY_APP_UI_SCALE_FACTOR = "app_ui_scale_factor"
        private const val KEY_APP_WEAR_SYNC_ENABLED = "app_wear_sync_enabled"
        private const val KEY_APP_WEAR_SHOW_WEATHER = "app_wear_show_weather"
        private const val KEY_APP_WEAR_HAPTIC_REMINDERS = "app_wear_haptic_reminders"
        private const val KEY_APP_WEAR_QUICK_ACTIONS = "app_wear_quick_actions"
        private const val KEY_APP_WEAR_COMPLICATION_STYLE = "app_wear_complication_style"
        private const val KEY_DISABLED_DEVICE_CAL_IDS = "disabled_device_cal_ids"
        private const val KEY_DISCOVERED_DEVICE_CALS_JSON = "discovered_device_cals_json"
        private const val KEY_MSFT_SYNC_EMAIL = "msft_sync_email"
        private const val KEY_MSFT_SYNC_LOGGED_IN = "msft_sync_logged_in"
        private const val KEY_MSFT_SYNC_TIMESTAMP = "msft_sync_timestamp"
        private const val KEY_MSFT_SYNC_EVENTS_COUNT = "msft_sync_events_count"
        private const val KEY_MSFT_SYNC_TEAMS_COUNT = "msft_sync_teams_count"
        private const val KEY_MSFT_SYNC_TODO_COUNT = "msft_sync_todo_count"
        private const val KEY_MSFT_SYNC_CONTACTS_JSON = "msft_sync_contacts_json"
        private const val KEY_MSFT_SYNC_CALENDARS_CSV = "msft_sync_calendars_csv"
        private const val KEY_MSFT_SYNC_ONEDRIVE_CSV = "msft_sync_onedrive_csv"
        private const val KEY_SUBSCRIBED_ICS_URLS = "subscribed_ics_urls_list"
        private const val KEY_CLEAN_SLATE_V22 = "clean_slate_v22_applied"
        private const val KEY_2FA_ENABLED = "two_factor_enabled"
        private const val KEY_2FA_VERIFIED = "two_factor_verified"
        private const val KEY_2FA_SECRET = "two_factor_secret"
        private const val KEY_2FA_URI = "two_factor_uri"
        private const val KEY_2FA_EXPECTED_CODE = "two_factor_expected_code"
        private const val KEY_2FA_LAST_VERIFIED = "two_factor_last_verified"
        private const val KEY_PASSKEYS_JSON = "passkeys_json"
        private const val KEY_ICAL_LAST_FILE = "ical_last_file"
        private const val KEY_ICAL_IMPORTED_COUNT = "ical_imported_count"
        private const val KEY_ICAL_LAST_EXPORT = "ical_last_export"
        private const val TABLE_EVENTS = "calendar_events"
        private const val TABLE_PLATFORMS = "platform_accounts"
        private const val TABLE_SOCIAL_SESSIONS = "social_auth_sessions"
        private const val TABLE_GOOGLE_SYNC_JOURNAL = "google_calendar_sync_journal"
        private const val TABLE_CALENDAR_ACLS = "calendar_acls"
    }
}
