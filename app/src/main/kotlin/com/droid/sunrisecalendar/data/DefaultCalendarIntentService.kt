package com.droid.sunrisecalendar.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

/** Prefilled fields for a new event requested by another app via `ACTION_INSERT` / `ACTION_EDIT`. */
data class CalendarInsertPrefill(
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val date: LocalDate,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val isAllDay: Boolean = false,
    val calendarId: String = ""
)

/** A calendar request routed into Golden Calendar from Android intents or in-app calendar links. */
sealed class GoldenCalendarIntentRequest {
    data class OpenDate(val date: LocalDate) : GoldenCalendarIntentRequest()
    data class OpenYearDatePicker(val date: LocalDate) : GoldenCalendarIntentRequest()
    data class InsertEvent(val prefill: CalendarInsertPrefill) : GoldenCalendarIntentRequest()
    data class CreateCalendar(val name: String, val colorHex: Long = 0xFFFF5A36L) : GoldenCalendarIntentRequest()
    data class ViewSystemEvent(val systemEventId: Long, val fallbackDate: LocalDate) : GoldenCalendarIntentRequest()
    data class OpenGoldenEvent(val eventId: String, val fallbackDate: LocalDate) : GoldenCalendarIntentRequest()
    data class SubscribeFeed(val httpsUrl: String) : GoldenCalendarIntentRequest()
    data class ImportIcsFile(val uri: String) : GoldenCalendarIntentRequest()
    data object OpenApp : GoldenCalendarIntentRequest()
}

/**
 * Makes Golden Calendar a full Android calendar app:
 * - Parses the standard calendar intents other apps send (`CATEGORY_APP_CALENDAR`,
 *   `content://com.android.calendar/time/<millis>`, `content://com.android.calendar/events/<id>`,
 *   `ACTION_INSERT`/`ACTION_EDIT` with `CalendarContract` extras, `webcal://` feeds and `.ics` files).
 * - Keeps calendar links (Google Calendar / Outlook web calendar day links, webcal, .ics) inside Golden Calendar.
 * - Detects whether Golden Calendar is the default calendar app and opens the system "Open by default" settings.
 */
object DefaultCalendarIntentService {
    const val GOLDEN_SCHEME = "goldencalendar"
    const val CALENDAR_AUTHORITY = "com.android.calendar"
    const val MIME_EVENT_ITEM = "vnd.android.cursor.item/event"
    const val MIME_EVENT_DIR = "vnd.android.cursor.dir/event"

    private val calendarGoogleDayRegex = Regex("""calendar\.google\.com/calendar/(?:u/\d+/)?r/(?:day|week|month|agenda)/(\d{4})/(\d{1,2})/(\d{1,2})""", RegexOption.IGNORE_CASE)
    private val outlookDayRegex = Regex("""outlook\.(?:live|office|office365)\.com/calendar/(?:\d+/)?view/(?:day|week|month|workweek)/(\d{4})-(\d{1,2})-(\d{1,2})""", RegexOption.IGNORE_CASE)
    private val isoDateRegex = Regex("""(\d{4})-(\d{2})-(\d{2})""")

    /** Builds an in-app Golden Calendar link to a specific day. */
    fun buildDayLink(date: LocalDate): String = "$GOLDEN_SCHEME://day/$date"

    /** Builds an in-app Golden Calendar link that opens the Mini Calendar inside the Year Calendar Picker. */
    fun buildYearPickerLink(date: LocalDate): String = "$GOLDEN_SCHEME://yearpicker/$date"

    /** Builds an in-app link to create a new event pre-assigned to [calendarId]. */
    fun buildNewEventInCalendarLink(calendarId: String, title: String = "", date: LocalDate? = null): String = buildString {
        append("$GOLDEN_SCHEME://event/new?calendar=")
        append(java.net.URLEncoder.encode(calendarId, "UTF-8"))
        if (title.isNotBlank()) {
            append("&title=")
            append(java.net.URLEncoder.encode(title, "UTF-8"))
        }
        if (date != null) {
            append("&date=$date")
        }
    }

    /** Builds an in-app link to create a new custom calendar. */
    fun buildNewCalendarLink(name: String, colorHex: Long = 0xFFFF5A36L): String {
        val hex = String.format(Locale.US, "%06X", colorHex and 0xFFFFFFL)
        return "$GOLDEN_SCHEME://calendar/new?name=${java.net.URLEncoder.encode(name, "UTF-8")}&color=$hex"
    }

    /** Builds an in-app Golden Calendar link to a specific event. */
    fun buildEventLink(eventId: String, date: LocalDate): String =
        "$GOLDEN_SCHEME://event/${java.net.URLEncoder.encode(eventId, "UTF-8")}?date=$date"

    private fun millisToDate(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    private fun millisToTime(millis: Long, zone: ZoneId): LocalTime =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalTime().withSecond(0).withNano(0)

    /** True when [url] is a calendar link Golden Calendar should handle itself rather than an external calendar app. */
    fun isCalendarLink(url: String): Boolean {
        val lower = url.trim().lowercase(Locale.US)
        if (lower.isBlank()) return false
        return lower.startsWith("$GOLDEN_SCHEME://") ||
            lower.startsWith("webcal://") ||
            lower.startsWith("webcals://") ||
            lower.startsWith("content://$CALENDAR_AUTHORITY/") ||
            lower.substringBefore("?").endsWith(".ics") ||
            "calendar.google.com/calendar" in lower ||
            (("outlook.live.com" in lower || "outlook.office.com" in lower || "outlook.office365.com" in lower) && "/calendar" in lower)
    }

    /** Converts a `webcal://` / `webcals://` link into its HTTPS feed URL. */
    fun webcalToHttps(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("webcals://", ignoreCase = true) -> "https://" + trimmed.substring(10)
            trimmed.startsWith("webcal://", ignoreCase = true) -> "https://" + trimmed.substring(9)
            else -> trimmed
        }
    }

    /**
     * Parses an incoming Android calendar intent or calendar link into a [GoldenCalendarIntentRequest].
     * Pure (String-based) so it can be unit-tested without a device. Returns null for non-calendar intents.
     */
    fun parse(
        action: String?,
        dataUri: String?,
        mimeType: String?,
        categories: Set<String> = emptySet(),
        extraTitle: String? = null,
        extraDescription: String? = null,
        extraLocation: String? = null,
        extraBeginMillis: Long = -1L,
        extraEndMillis: Long = -1L,
        extraAllDay: Boolean = false,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): GoldenCalendarIntentRequest? {
        val uri = dataUri?.trim().orEmpty()
        val lowerUri = uri.lowercase(Locale.US)
        val mime = mimeType?.lowercase(Locale.US).orEmpty()

        // 1. Create / edit an event from another app
        if (action == Intent.ACTION_INSERT || (action == Intent.ACTION_EDIT && (mime == MIME_EVENT_ITEM || mime == MIME_EVENT_DIR || lowerUri.contains("/events")))) {
            val date = if (extraBeginMillis > 0) millisToDate(extraBeginMillis, zone) else today
            val start = if (extraBeginMillis > 0 && !extraAllDay) millisToTime(extraBeginMillis, zone) else null
            val end = if (extraEndMillis > 0 && !extraAllDay) millisToTime(extraEndMillis, zone) else null
            return GoldenCalendarIntentRequest.InsertEvent(
                CalendarInsertPrefill(
                    title = extraTitle.orEmpty().trim(),
                    description = extraDescription.orEmpty().trim(),
                    location = extraLocation.orEmpty().trim(),
                    date = date,
                    startTime = start,
                    endTime = end,
                    isAllDay = extraAllDay
                )
            )
        }

        // 2. Default calendar launch (CATEGORY_APP_CALENDAR)
        if (action == Intent.ACTION_MAIN && Intent.CATEGORY_APP_CALENDAR in categories) {
            return GoldenCalendarIntentRequest.OpenApp
        }

        if (action != Intent.ACTION_VIEW || uri.isBlank()) return null

        // 3. Golden Calendar in-app links
        if (lowerUri.startsWith("$GOLDEN_SCHEME://")) {
            val rest = uri.substring(GOLDEN_SCHEME.length + 3)
            val host = rest.substringBefore("/").substringBefore("?").lowercase(Locale.US)
            val path = rest.substringAfter("/", "").substringBefore("?")
            val query = rest.substringAfter("?", "")
            val queryDate = Regex("""(?:^|&)date=(\d{4}-\d{2}-\d{2})""").find(query)?.groupValues?.getOrNull(1)
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            return when (host) {
                "day", "date" -> GoldenCalendarIntentRequest.OpenDate(runCatching { LocalDate.parse(path) }.getOrDefault(today))
                "yearpicker", "datepicker", "year" -> GoldenCalendarIntentRequest.OpenYearDatePicker(
                    runCatching { LocalDate.parse(path) }.getOrDefault(today)
                )
                "event" -> {
                    if (path.equals("new", ignoreCase = true) || path.equals("create", ignoreCase = true)) {
                        val calParam = Regex("""(?:^|&)calendar=([^&]+)""").find(query)?.groupValues?.getOrNull(1)
                            ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }.orEmpty()
                        val titleParam = Regex("""(?:^|&)title=([^&]+)""").find(query)?.groupValues?.getOrNull(1)
                            ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }.orEmpty()
                        GoldenCalendarIntentRequest.InsertEvent(
                            CalendarInsertPrefill(
                                title = titleParam.ifBlank { extraTitle.orEmpty().trim() },
                                description = extraDescription.orEmpty().trim(),
                                location = extraLocation.orEmpty().trim(),
                                date = queryDate ?: today,
                                isAllDay = extraAllDay,
                                calendarId = calParam
                            )
                        )
                    } else {
                        GoldenCalendarIntentRequest.OpenGoldenEvent(
                            runCatching { java.net.URLDecoder.decode(path, "UTF-8") }.getOrDefault(path),
                            queryDate ?: today
                        )
                    }
                }
                "calendar" -> {
                    val nameParam = Regex("""(?:^|&)name=([^&]+)""").find(query)?.groupValues?.getOrNull(1)
                        ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }.orEmpty()
                    val colorHex = Regex("""(?:^|&)color=([0-9a-fA-F]{6,8})""").find(query)?.groupValues?.getOrNull(1)
                        ?.let { raw ->
                            val normalized = if (raw.length == 6) "FF$raw" else raw
                            normalized.toLongOrNull(16)
                        } ?: 0xFFFF5A36L
                    GoldenCalendarIntentRequest.CreateCalendar(
                        name = nameParam.ifBlank { "New Calendar" },
                        colorHex = colorHex
                    )
                }
                "today" -> GoldenCalendarIntentRequest.OpenDate(today)
                else -> GoldenCalendarIntentRequest.OpenApp
            }
        }

        // 4. content://com.android.calendar/time/<millis>
        if (lowerUri.startsWith("content://$CALENDAR_AUTHORITY/time")) {
            val millis = uri.substringAfter("/time", "").trim('/').substringBefore("?").toLongOrNull()
            return GoldenCalendarIntentRequest.OpenDate(if (millis != null && millis > 0) millisToDate(millis, zone) else today)
        }

        // 5. content://com.android.calendar/events/<id>
        if (lowerUri.startsWith("content://$CALENDAR_AUTHORITY/events") || mime == MIME_EVENT_ITEM) {
            val id = uri.substringAfter("/events/", "").substringBefore("?").substringBefore("/").toLongOrNull()
            val fallback = if (extraBeginMillis > 0) millisToDate(extraBeginMillis, zone) else today
            return if (id != null) GoldenCalendarIntentRequest.ViewSystemEvent(id, fallback) else GoldenCalendarIntentRequest.OpenDate(fallback)
        }

        // 6. webcal:// subscription feeds
        if (lowerUri.startsWith("webcal://") || lowerUri.startsWith("webcals://")) {
            return GoldenCalendarIntentRequest.SubscribeFeed(webcalToHttps(uri))
        }

        // 7. Google Calendar / Outlook web calendar day links -> open that day inside Golden Calendar
        calendarGoogleDayRegex.find(uri)?.let { m ->
            val (y, mo, d) = m.destructured
            return GoldenCalendarIntentRequest.OpenDate(runCatching { LocalDate.of(y.toInt(), mo.toInt(), d.toInt()) }.getOrDefault(today))
        }
        outlookDayRegex.find(uri)?.let { m ->
            val (y, mo, d) = m.destructured
            return GoldenCalendarIntentRequest.OpenDate(runCatching { LocalDate.of(y.toInt(), mo.toInt(), d.toInt()) }.getOrDefault(today))
        }

        // 8. .ics files (local file/content) or remote .ics feeds
        val isIcsMime = mime == "text/calendar" || mime == "text/x-vcalendar" || mime == "application/ics"
        val isIcsPath = lowerUri.substringBefore("?").endsWith(".ics")
        if (isIcsMime || isIcsPath) {
            return if (lowerUri.startsWith("https://") || lowerUri.startsWith("http://")) {
                GoldenCalendarIntentRequest.SubscribeFeed(uri)
            } else {
                GoldenCalendarIntentRequest.ImportIcsFile(uri)
            }
        }

        // 9. Generic Google / Outlook calendar web links without a date -> open Golden Calendar
        if (isCalendarLink(uri)) {
            val date = isoDateRegex.find(uri)?.value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            return if (date != null) GoldenCalendarIntentRequest.OpenDate(date) else GoldenCalendarIntentRequest.OpenApp
        }
        return null
    }

    /** Parses a real Android [Intent]. */
    fun parse(intent: Intent?, today: LocalDate = LocalDate.now()): GoldenCalendarIntentRequest? {
        if (intent == null) return null
        return parse(
            action = intent.action,
            dataUri = intent.dataString,
            mimeType = intent.type,
            categories = intent.categories.orEmpty(),
            extraTitle = intent.getStringExtra(CalendarContract.Events.TITLE),
            extraDescription = intent.getStringExtra(CalendarContract.Events.DESCRIPTION),
            extraLocation = intent.getStringExtra(CalendarContract.Events.EVENT_LOCATION),
            extraBeginMillis = intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, -1L),
            extraEndMillis = intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, -1L),
            extraAllDay = intent.getBooleanExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false),
            today = today
        )
    }

    /** Looks up a system CalendarContract event's start date (requires READ_CALENDAR; falls back on failure). */
    fun lookupSystemEventDate(context: Context, systemEventId: Long, fallback: LocalDate): Pair<LocalDate, String> = runCatching {
        val uri = android.content.ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, systemEventId)
        context.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Events.DTSTART, CalendarContract.Events.TITLE),
            null,
            null,
            null
        )?.use { c ->
            if (c.moveToFirst()) {
                val start = c.getLong(0)
                val title = c.getString(1).orEmpty()
                millisToDate(start, ZoneId.systemDefault()) to title
            } else {
                fallback to ""
            }
        } ?: (fallback to "")
    }.getOrDefault(fallback to "")

    /** Builds an intent that opens a calendar link inside Golden Calendar only (never another calendar app). */
    fun buildInAppIntent(context: Context, url: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

    /** True if Android currently resolves the default calendar app (CATEGORY_APP_CALENDAR) to Golden Calendar. */
    fun isDefaultCalendarApp(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        val viewTime = Intent(Intent.ACTION_VIEW, Uri.parse("content://$CALENDAR_AUTHORITY/time/${System.currentTimeMillis()}"))
        val resolvedMain = pm.resolveActivity(selector, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val resolvedView = pm.resolveActivity(viewTime, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        resolvedMain == context.packageName || resolvedView == context.packageName
    }.getOrDefault(false)

    /** Opens Android's "Open by default" / Default apps settings so the user can make Golden Calendar the default calendar. */
    fun openDefaultAppSettings(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, pkgUri))
            }
            add(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
        }
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        return false
    }

    /**
     * Fires a standard "open calendar" intent without a target package so Android shows its app picker;
     * choosing Golden Calendar + "Always" makes it the default calendar app.
     */
    fun launchSystemCalendarPicker(context: Context): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("content://$CALENDAR_AUTHORITY/time/${System.currentTimeMillis()}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
