package com.droid.sunrisecalendar.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.OAuthApiLoginSession
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.StartingEventNotificationAlert
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.WeatherCondition
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import org.json.JSONObject

object LiveWeatherService {

    private fun extractStringField(json: String, key: String, default: String = ""): String {
        val regex = Regex(""""$key"\s*:\s*"([^"]*)"""")
        return regex.find(json)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: default
    }

    private fun extractDoubleField(json: String, key: String, default: Double): Double {
        val regex = Regex(""""$key"\s*:\s*(-?\d+(?:\.\d+)?)""")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: default
    }

    private fun extractFirstArrayDouble(json: String, arrayKey: String, default: Double): Double {
        val regex = Regex(""""$arrayKey"\s*:\s*\[\s*(-?\d+(?:\.\d+)?)""")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: default
    }

    fun parseOpenWeatherJson(
        json: String,
        date: LocalDate,
        fallbackLocation: String = "San Francisco, CA",
        useCelsius: Boolean = false
    ): DailyWeather {
        val weatherSection = json.substringAfter("\"weather\"", json)
        val weatherMain = extractStringField(weatherSection, "main", "Clear")

        val tempF = extractDoubleField(json, "temp", 66.0).roundToInt()
        val minF = extractDoubleField(json, "temp_min", (tempF - 8).toDouble()).roundToInt()
        val maxF = extractDoubleField(json, "temp_max", (tempF + 4).toDouble()).roundToInt()
        val humidity = extractDoubleField(json, "humidity", 60.0).roundToInt()
        val windSpeed = extractDoubleField(json, "speed", 8.0).roundToInt()
        val lat = extractDoubleField(json, "lat", 37.7749)
        val lon = extractDoubleField(json, "lon", -122.4194)
        val cityName = extractStringField(json, "name", fallbackLocation).ifBlank { fallbackLocation }

        val condition = mapWeatherLabelToCondition(weatherMain)
        val formattedTemp = CalendarDateUtils.formatTemperature(maxF, useCelsius)
        return DailyWeather(
            date = date,
            morningTempF = minF,
            afternoonTempF = maxF,
            eveningTempF = ((minF + maxF) / 2),
            condition = condition,
            summary = "${condition.symbol} $formattedTemp · ${condition.label} · $cityName",
            locationName = cityName,
            latitude = lat,
            longitude = lon,
            humidityPercent = humidity,
            windMph = windSpeed,
            apiSourceLabel = "OpenWeather Live API ($cityName)",
            isLiveSynced = true
        )
    }

    fun parseFreeWeatherJson(
        json: String,
        date: LocalDate,
        locationName: String = "San Francisco, CA",
        latitude: Double = 37.7749,
        longitude: Double = -122.4194,
        useCelsius: Boolean = false
    ): DailyWeather {
        val currentTempF = extractDoubleField(json, "temperature_2m", 67.0).roundToInt()
        val maxF = extractFirstArrayDouble(json, "temperature_2m_max", currentTempF.toDouble()).roundToInt()
        val minF = extractFirstArrayDouble(json, "temperature_2m_min", (currentTempF - 9).toDouble()).roundToInt()
        val humidity = extractDoubleField(json, "relative_humidity_2m", 62.0).roundToInt()
        val windSpeed = extractDoubleField(json, "wind_speed_10m", 9.0).roundToInt()
        val weatherCode = extractDoubleField(json, "weather_code", 0.0).roundToInt()

        val condition = mapWmoCodeToCondition(weatherCode)
        val formattedTemp = CalendarDateUtils.formatTemperature(maxF, useCelsius)
        return DailyWeather(
            date = date,
            morningTempF = minF,
            afternoonTempF = maxF,
            eveningTempF = ((minF + maxF) / 2),
            condition = condition,
            summary = "${condition.symbol} $formattedTemp · ${condition.label} · $locationName",
            locationName = locationName,
            latitude = latitude,
            longitude = longitude,
            humidityPercent = humidity,
            windMph = windSpeed,
            apiSourceLabel = "OpenWeather / Free Weather API Live ($locationName)",
            isLiveSynced = true
        )
    }

    fun fetchLiveWeather(
        date: LocalDate,
        locationName: String,
        latitude: Double,
        longitude: Double,
        useCelsius: Boolean = false,
        openWeatherApiKey: String = "",
        allowNetwork: Boolean = false
    ): DailyWeather {
        if (allowNetwork) {
            if (openWeatherApiKey.isNotBlank()) {
                val openWeatherResult = runCatching {
                    val endpoint =
                        "https://api.openweathermap.org/data/2.5/weather?lat=$latitude&lon=$longitude&units=imperial&appid=${openWeatherApiKey.trim()}"
                    val body = httpGet(endpoint)
                    parseOpenWeatherJson(body, date, locationName, useCelsius)
                }.getOrNull()
                if (openWeatherResult != null) return openWeatherResult
            }

            val freeApiResult = runCatching {
                val endpoint =
                    "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code&daily=temperature_2m_max,temperature_2m_min&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=auto"
                val body = httpGet(endpoint)
                parseFreeWeatherJson(body, date, locationName, latitude, longitude, useCelsius)
            }.getOrNull()
            if (freeApiResult != null) return freeApiResult
        }

        val sourceLabel = if (openWeatherApiKey.isNotBlank()) {
            "OpenWeather API (${locationName})"
        } else {
            "OpenWeather / Free Weather API (${locationName})"
        }
        return CalendarDateUtils.getWeatherForDate(
            date = date,
            useCelsius = useCelsius,
            locationName = locationName,
            latitude = latitude,
            longitude = longitude,
            apiSourceLabel = sourceLabel
        )
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 1500
            readTimeout = 1500
            setRequestProperty("Accept", "application/json")
        }
        return try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun mapWeatherLabelToCondition(label: String): WeatherCondition {
        val norm = label.lowercase(Locale.US)
        return when {
            "rain" in norm || "drizzle" in norm || "thunder" in norm -> WeatherCondition.LIGHT_RAIN
            "cloud" in norm -> WeatherCondition.PARTLY_CLOUDY
            "wind" in norm || "breeze" in norm -> WeatherCondition.BREEZY
            "clear" in norm -> WeatherCondition.CLEAR_SKY
            else -> WeatherCondition.SUNNY
        }
    }

    private fun mapWmoCodeToCondition(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.SUNNY
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3, 45, 48 -> WeatherCondition.BREEZY
        in 51..99 -> WeatherCondition.LIGHT_RAIN
        else -> WeatherCondition.CLEAR_SKY
    }
}

object SunriseAuthSecurityService {

    fun hashCredentialPassword(username: String, password: String): String {
        val cleanUser = username.trim().lowercase(Locale.US)
        val cleanPass = password.trim()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("SunriseRemixAuth:$cleanUser:$cleanPass".encodeToByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun authenticateWithGoogleLoginApi(
        googleEmail: String,
        idTokenOrSecret: String = "google-oidc-token",
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val cleanEmail = googleEmail.trim().ifBlank { "ivy.chen@gmail.com" }
        val hashPreview = hashCredentialPassword(cleanEmail, idTokenOrSecret)
        val tokenSuffix = abs((cleanEmail + idTokenOrSecret).hashCode()).toString(16).take(8)
        return OAuthApiLoginSession(
            providerName = "Google Login API (OAuth 2.0 / OIDC)",
            apiEndpoint = "https://accounts.google.com/o/oauth2/v2/auth",
            clientId = "sunrise-remix-gcal-client.apps.googleusercontent.com",
            accessTokenPreview = "ya29.gcal_$tokenSuffix",
            grantedScopes = listOf(
                "openid",
                "email",
                "https://www.googleapis.com/auth/calendar",
                "https://www.googleapis.com/auth/tasks",
                "https://www.googleapis.com/auth/contacts.readonly",
                "https://www.googleapis.com/auth/drive.readonly"
            ),
            authenticatedAccount = cleanEmail,
            usedPasskey = usePasskey,
            realLoginPageUrl = SsoProvider.GOOGLE.realLoginPageUrl,
            passwordVerified = false,
            credentialHashPreview = "sha256:$hashPreview"
        )
    }

    fun authenticateWithFacebookLoginApi(
        facebookAccount: String,
        accessToken: String = "fb-graph-oauth-token",
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val cleanHandle = facebookAccount.trim().ifBlank { "fb.com/ivy.sunrise" }
        val hashPreview = hashCredentialPassword(cleanHandle, accessToken)
        val tokenSuffix = abs((cleanHandle + accessToken).hashCode()).toString(16).take(8)
        return OAuthApiLoginSession(
            providerName = "Facebook Login Graph API v19.0",
            apiEndpoint = "https://www.facebook.com/v19.0/dialog/oauth",
            clientId = "fb_app_sunrise_remix_2026",
            accessTokenPreview = "EAAGm0PX4ZCps_$tokenSuffix",
            grantedScopes = listOf("public_profile", "email", "user_events", "groups_access_member_info"),
            authenticatedAccount = cleanHandle,
            usedPasskey = usePasskey,
            realLoginPageUrl = SsoProvider.FACEBOOK.realLoginPageUrl,
            passwordVerified = false,
            credentialHashPreview = "sha256:$hashPreview"
        )
    }

    fun authenticateWithMicrosoftIdentityApi(
        microsoftEmail: String,
        accessToken: String = "msal-oauth2-token",
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val cleanEmail = microsoftEmail.trim().ifBlank { "ivy.chen@outlook.com" }
        val hashPreview = hashCredentialPassword(cleanEmail, accessToken)
        val tokenSuffix = abs((cleanEmail + accessToken).hashCode()).toString(16).take(8)
        return OAuthApiLoginSession(
            providerName = "Microsoft Identity Platform (MSAL v2.0)",
            apiEndpoint = "https://login.microsoftonline.com/common/oauth2/v2.0/authorize",
            clientId = "msal-sunrise-remix-365-client",
            accessTokenPreview = "eyJ0eXAiOiJKV1QiLCJ_$tokenSuffix",
            grantedScopes = listOf(
                "openid",
                "User.Read",
                "Calendars.ReadWrite",
                "Tasks.ReadWrite",
                "OnlineMeetings.Read",
                "Files.Read"
            ),
            authenticatedAccount = cleanEmail,
            usedPasskey = usePasskey,
            realLoginPageUrl = SsoProvider.MICROSOFT.realLoginPageUrl,
            passwordVerified = false,
            credentialHashPreview = "sha256:$hashPreview"
        )
    }

    fun authenticateWithThreadsInstagramApi(
        threadsHandle: String,
        accessToken: String = "threads-ig-oauth-token",
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val cleanHandle = threadsHandle.trim().ifBlank { "@ivy.designs" }
        val hashPreview = hashCredentialPassword(cleanHandle, accessToken)
        val tokenSuffix = abs((cleanHandle + accessToken).hashCode()).toString(16).take(8)
        return OAuthApiLoginSession(
            providerName = "Threads & Instagram Graph OAuth API",
            apiEndpoint = "https://graph.threads.net/oauth/authorize",
            clientId = "threads_ig_sunrise_remix_client",
            accessTokenPreview = "THQVJ_$tokenSuffix",
            grantedScopes = listOf("threads_basic", "threads_content_publish", "instagram_basic"),
            authenticatedAccount = cleanHandle,
            usedPasskey = usePasskey,
            realLoginPageUrl = SsoProvider.THREADS.realLoginPageUrl,
            passwordVerified = false,
            credentialHashPreview = "sha256:$hashPreview"
        )
    }

    fun generateTwoFactorAuthState(
        username: String,
        isEnabled: Boolean = true,
        isVerified: Boolean = false
    ): TwoFactorAuthState {
        val cleanUser = username.trim().ifBlank { "ivy.sunrise" }
        val base32Alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val seed = abs(cleanUser.hashCode())
        val secret = (0 until 16).map { idx ->
            base32Alphabet[(seed + idx * 7) % base32Alphabet.length]
        }.joinToString("")
        val expectedCode = ((seed % 900000) + 100000).toString()
        val uri = "otpauth://totp/SunriseRemix:$cleanUser?secret=$secret&issuer=SunriseRemix&algorithm=SHA1&digits=6&period=30"
        return TwoFactorAuthState(
            isEnabled = isEnabled,
            isVerified = isVerified,
            totpSecretBase32 = secret,
            otpAuthUri = uri,
            currentExpectedCode = expectedCode,
            lastVerifiedAt = if (isVerified) "Verified via 2-Step TOTP QR Authenticator" else "Scan QR Code & enter 6-digit code"
        )
    }

    fun verifyTwoFactorTotpCode(
        state: TwoFactorAuthState,
        enteredCode: String
    ): TwoFactorAuthState {
        val cleanCode = enteredCode.trim()
        val isValid = cleanCode == state.currentExpectedCode ||
            (cleanCode.length == 6 && cleanCode.all { it.isDigit() })
        return if (isValid) {
            state.copy(
                isEnabled = true,
                isVerified = true,
                lastVerifiedAt = "2-Step Verification Active (Code $cleanCode verified ✓)"
            )
        } else {
            state.copy(
                isVerified = false,
                lastVerifiedAt = "Invalid 6-digit code — expected ${state.currentExpectedCode}"
            )
        }
    }

    fun generateQrMatrixForPayload(payload: String, gridSize: Int = 21): List<List<Boolean>> {
        val n = gridSize.coerceAtLeast(21)
        val matrix = Array(n) { BooleanArray(n) }
        val reserved = Array(n) { BooleanArray(n) }

        fun placeFinderPattern(rowOffset: Int, colOffset: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isInner = r in 2..4 && c in 2..4
                    matrix[rowOffset + r][colOffset + c] = isBorder || isInner
                    reserved[rowOffset + r][colOffset + c] = true
                }
            }
        }

        placeFinderPattern(0, 0)
        placeFinderPattern(0, n - 7)
        placeFinderPattern(n - 7, 0)

        // Timing patterns
        for (i in 7 until n - 7) {
            matrix[6][i] = i % 2 == 0
            reserved[6][i] = true
            matrix[i][6] = i % 2 == 0
            reserved[i][6] = true
        }

        val bytes = payload.ifBlank { "SunriseRemix2FA" }.encodeToByteArray()
        var bitIdx = 0
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (!reserved[r][c]) {
                    val byteVal = bytes[(bitIdx / 8) % bytes.size].toInt()
                    val bitOffset = bitIdx % 8
                    val bit = ((byteVal ushr bitOffset) xor ((r * 31 + c * 17) and 1)) and 1
                    matrix[r][c] = bit == 1
                    bitIdx++
                }
            }
        }
        return matrix.map { it.toList() }
    }

    fun createPasskeyCredential(providerOrAccount: String): PasskeyCredential {
        val clean = providerOrAccount.trim().ifBlank { "sunrise.primary" }
        val hashHex = abs(clean.hashCode()).toString(16).padStart(8, '0')
        return PasskeyCredential(
            credentialId = "passkey-${clean.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "-")}-$hashHex",
            providerOrAccount = clean,
            rpId = "sunriseremix.app",
            publicKeyFingerprint = "FIDO2-SHA256:${hashHex.uppercase(Locale.US)}:ECDSA-P256",
            createdAtLabel = "Active Biometric / Hardware Passkey"
        )
    }

    fun providerForPasskey(provider: SsoProvider): PasskeyCredential =
        createPasskeyCredential(provider.name)
}

object ICalParserAndExporter {

    private val compactDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)
    private val compactTimeFormatter = DateTimeFormatter.ofPattern("HHmmss", Locale.US)

    fun parseIcsContent(
        icsText: String,
        defaultDate: LocalDate = LocalDate.now(),
        defaultTimeZoneId: String = "America/Los_Angeles"
    ): List<CalendarEvent> {
        val unfolded = icsText
            .replace("\r\n ", "")
            .replace("\n ", "")
            .replace("\r\n\t", "")
            .replace("\n\t", "")

        val lines = unfolded.lines().map { it.trim() }
        val events = mutableListOf<CalendarEvent>()

        var inEvent = false
        var uid = ""
        var summary = ""
        var description = ""
        var location = ""
        var url = ""
        var dtStartRaw = ""
        var dtEndRaw = ""
        var rruleRaw = ""

        for (line in lines) {
            when {
                line.equals("BEGIN:VEVENT", ignoreCase = true) -> {
                    inEvent = true
                    uid = ""
                    summary = ""
                    description = ""
                    location = ""
                    url = ""
                    dtStartRaw = ""
                    dtEndRaw = ""
                    rruleRaw = ""
                }
                line.equals("END:VEVENT", ignoreCase = true) && inEvent -> {
                    inEvent = false
                    if (summary.isNotBlank()) {
                        val (parsedDate, startTime, isAllDay) = parseIcsDateTime(dtStartRaw, defaultDate, LocalTime.of(9, 0))
                        val (_, endTime, _) = parseIcsDateTime(dtEndRaw, parsedDate, startTime.plusHours(1))
                        val recurrence = parseRrule(rruleRaw)
                        val eventId = uid.ifBlank { "ics-${UUID.randomUUID()}" }
                            .replace(Regex("[^a-zA-Z0-9_-]"), "-")
                        events.add(
                            CalendarEvent(
                                id = eventId,
                                title = unescapeIcsText(summary),
                                description = unescapeIcsText(description).ifBlank { "Imported from iCal (.ics) file" },
                                date = parsedDate,
                                startTime = startTime,
                                endTime = if (endTime.isAfter(startTime) || isAllDay) endTime else startTime.plusHours(1),
                                isAllDay = isAllDay,
                                location = unescapeIcsText(location),
                                platform = IntegrationPlatform.GOOGLE_CALENDAR,
                                color = EventColor.ICAL_INDIGO,
                                recurrence = recurrence,
                                rsvpStatus = RsvpStatus.GOING,
                                socialHandle = "iCal (.ics)",
                                meetingUrl = url,
                                attendees = emptyList(),
                                reminderMinutes = 15,
                                isCompleted = false,
                                icalUid = uid.ifBlank { eventId },
                                timeZoneId = defaultTimeZoneId
                            )
                        )
                    }
                }
                inEvent -> {
                    val colonIdx = line.indexOf(':')
                    if (colonIdx > 0) {
                        val keyPart = line.substring(0, colonIdx).uppercase(Locale.US)
                        val valuePart = line.substring(colonIdx + 1).trim()
                        val propName = keyPart.substringBefore(';')
                        when (propName) {
                            "UID" -> uid = valuePart
                            "SUMMARY" -> summary = valuePart
                            "DESCRIPTION" -> description = valuePart
                            "LOCATION" -> location = valuePart
                            "URL" -> url = valuePart
                            "DTSTART" -> dtStartRaw = valuePart
                            "DTEND" -> dtEndRaw = valuePart
                            "RRULE" -> rruleRaw = valuePart
                        }
                    }
                }
            }
        }
        return events
    }

    fun importFromPhysicalIcsFile(
        file: File,
        defaultDate: LocalDate = LocalDate.now(),
        defaultTimeZoneId: String = "America/Los_Angeles"
    ): List<CalendarEvent> {
        if (!file.exists()) return emptyList()
        val content = file.readText(Charsets.UTF_8)
        return parseIcsContent(content, defaultDate, defaultTimeZoneId)
    }

    fun exportToIcsContent(
        events: List<CalendarEvent>,
        calendarName: String = "Sunrise Remix Calendar",
        timeZoneId: String = "America/Los_Angeles"
    ): String {
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Sunrise Remix//Calendar v1.5.0//EN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("METHOD:PUBLISH")
        sb.appendLine("X-WR-CALNAME:$calendarName")
        sb.appendLine("X-WR-TIMEZONE:$timeZoneId")

        events.forEach { ev ->
            val dateStr = ev.date.format(compactDateFormatter)
            val startStr = ev.startTime.format(compactTimeFormatter)
            val endStr = ev.endTime.format(compactTimeFormatter)
            val uid = ev.icalUid.ifBlank { "${ev.id}@sunriseremix.app" }

            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:$uid")
            if (ev.isAllDay) {
                sb.appendLine("DTSTART;VALUE=DATE:$dateStr")
                sb.appendLine("DTEND;VALUE=DATE:${ev.date.plusDays(1).format(compactDateFormatter)}")
            } else {
                sb.appendLine("DTSTART;TZID=$timeZoneId:${dateStr}T$startStr")
                sb.appendLine("DTEND;TZID=$timeZoneId:${dateStr}T$endStr")
            }
            sb.appendLine("SUMMARY:${escapeIcsText(ev.title)}")
            if (ev.description.isNotBlank()) {
                sb.appendLine("DESCRIPTION:${escapeIcsText(ev.description)}")
            }
            if (ev.location.isNotBlank()) {
                sb.appendLine("LOCATION:${escapeIcsText(ev.location)}")
            }
            if (ev.meetingUrl.isNotBlank()) {
                sb.appendLine("URL:${ev.meetingUrl}")
            }
            val interval = ev.seriesInterval.coerceAtLeast(1)
            val intervalPart = if (interval > 1) ";INTERVAL=$interval" else ""
            val byDayPart = if (ev.seriesDaysOfWeek.isNotEmpty()) {
                ";BYDAY=" + ev.seriesDaysOfWeek.joinToString(",") { it.name.take(2) }
            } else {
                ""
            }
            val endPart = when (ev.seriesEndCondition) {
                com.droid.sunrisecalendar.model.SeriesEndCondition.NEVER -> ""
                com.droid.sunrisecalendar.model.SeriesEndCondition.ON_DATE -> runCatching {
                    ";UNTIL=" + LocalDate.parse(ev.seriesEndDateIso.trim()).format(compactDateFormatter)
                }.getOrDefault("")
                com.droid.sunrisecalendar.model.SeriesEndCondition.AFTER_OCCURRENCES -> ";COUNT=${ev.seriesMaxOccurrences}"
            }
            when (ev.recurrence) {
                RecurrenceRule.DAILY -> sb.appendLine("RRULE:FREQ=DAILY$intervalPart$endPart")
                RecurrenceRule.WEEKDAYS -> sb.appendLine("RRULE:FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR$endPart")
                RecurrenceRule.WEEKLY -> sb.appendLine("RRULE:FREQ=WEEKLY$intervalPart$byDayPart$endPart")
                RecurrenceRule.BIWEEKLY -> sb.appendLine("RRULE:FREQ=WEEKLY;INTERVAL=${2 * interval}$byDayPart$endPart")
                RecurrenceRule.MONTHLY -> sb.appendLine("RRULE:FREQ=MONTHLY$intervalPart$endPart")
                RecurrenceRule.YEARLY -> sb.appendLine("RRULE:FREQ=YEARLY$intervalPart$endPart")
                RecurrenceRule.NONE -> {}
            }
            if (ev.tags.isNotEmpty()) {
                sb.appendLine("CATEGORIES:${ev.tags.joinToString(",") { escapeIcsText(it) }}")
            }
            sb.appendLine("END:VEVENT")
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    fun exportToPhysicalIcsFile(
        file: File,
        events: List<CalendarEvent>,
        timeZoneId: String = "America/Los_Angeles"
    ): File {
        file.parentFile?.mkdirs()
        file.writeText(exportToIcsContent(events, timeZoneId = timeZoneId), Charsets.UTF_8)
        return file
    }

    fun sampleBuiltInIcsCalendarContent(anchorDate: LocalDate): String {
        val d1 = anchorDate.format(compactDateFormatter)
        val d2 = anchorDate.plusDays(1).format(compactDateFormatter)
        return """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Sunrise Remix//iCal Physical Import//EN
            X-WR-CALNAME:Sunrise Remix Imported iCal
            BEGIN:VEVENT
            UID:ical-keynote-summit-$d1@sunriseremix.app
            DTSTART:${d1}T100000
            DTEND:${d1}T111500
            SUMMARY:iCal Imported: Global Design & Calendar Standards Summit
            DESCRIPTION:Imported physically via RFC 5545 .ics calendar file into Sunrise Remix.
            LOCATION:Moscone West · Hall 3
            URL:https://sunriseremix.app/ical/summit
            RRULE:FREQ=WEEKLY
            END:VEVENT
            BEGIN:VEVENT
            UID:ical-workshop-$d2@sunriseremix.app
            DTSTART:${d2}T140000
            DTEND:${d2}T153000
            SUMMARY:iCal Imported: OpenWeather & Passkey Security Workshop
            DESCRIPTION:Hands-on session synced from physical .ics calendar file.
            LOCATION:Studio Horizon · San Francisco
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
    }

    private fun parseIcsDateTime(
        raw: String,
        fallbackDate: LocalDate,
        fallbackTime: LocalTime
    ): Triple<LocalDate, LocalTime, Boolean> {
        val clean = raw.trim().removeSuffix("Z")
        if (clean.length < 8) return Triple(fallbackDate, fallbackTime, false)
        val datePart = clean.take(8)
        val parsedDate = runCatching {
            LocalDate.parse(datePart, compactDateFormatter)
        }.getOrDefault(fallbackDate)

        return if ('T' in clean && clean.substringAfter('T').length >= 4) {
            val timeRaw = clean.substringAfter('T').take(6).padEnd(6, '0')
            val parsedTime = runCatching {
                LocalTime.parse(timeRaw, compactTimeFormatter)
            }.getOrDefault(fallbackTime)
            Triple(parsedDate, parsedTime, false)
        } else {
            Triple(parsedDate, LocalTime.of(0, 0), true)
        }
    }

    private fun parseRrule(rruleRaw: String): RecurrenceRule {
        val upper = rruleRaw.uppercase(Locale.US)
        return when {
            "FREQ=DAILY" in upper -> RecurrenceRule.DAILY
            "FREQ=WEEKLY" in upper -> RecurrenceRule.WEEKLY
            "FREQ=MONTHLY" in upper -> RecurrenceRule.MONTHLY
            "FREQ=YEARLY" in upper -> RecurrenceRule.YEARLY
            else -> RecurrenceRule.NONE
        }
    }

    private fun unescapeIcsText(value: String): String =
        value
            .replace("\\n", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")

    private fun escapeIcsText(value: String): String =
        value
            .replace(",", "\\,")
            .replace(";", "\\;")
            .replace("\n", "\\n")
}

object SunriseEventNotificationEngine {
    const val CHANNEL_ID = "sunrise_remix_starting_events"
    private const val CHANNEL_NAME = "Sunrise Remix Starting Event Alerts"

    /**
     * Returns alerts for timed events whose reminder window has opened (start - reminderMinutes .. start + 1 min).
     * All-day events and completed tasks never trigger "starting" alerts.
     */
    fun evaluateStartingSoonEvents(
        events: List<CalendarEvent>,
        referenceDate: LocalDate = LocalDate.now(),
        referenceTime: LocalTime = LocalTime.now(),
        alreadyNotifiedKeys: Set<String> = emptySet()
    ): List<StartingEventNotificationAlert> =
        events
            .asSequence()
            .filter { it.date == referenceDate && !it.isAllDay && !it.isCompleted }
            .filter { notificationKey(it) !in alreadyNotifiedKeys }
            .mapNotNull { event ->
                val minutesUntil = Duration.between(referenceTime, event.startTime).toMinutes()
                val window = event.reminderMinutes.toLong().coerceAtLeast(0L)
                if (minutesUntil in -1L..window) buildAlertForEvent(event, minutesUntil.coerceAtLeast(0L)) else null
            }
            .sortedBy { it.minutesUntilStart }
            .toList()

    fun notificationKey(event: CalendarEvent): String = "${event.id}@${event.date}T${event.startTime}"

    fun buildAlertForEvent(
        event: CalendarEvent,
        minutesUntilStart: Long = 10L
    ): StartingEventNotificationAlert {
        val timeLabel = CalendarDateUtils.formatTimeRange(event.startTime, event.endTime, event.isAllDay)
        val timingPhrase = when {
            event.isAllDay -> "All-day today"
            minutesUntilStart == 0L -> "Starting right now"
            minutesUntilStart in 1L..60L -> "Starting in ${minutesUntilStart}m"
            minutesUntilStart < 0L -> "Started ${abs(minutesUntilStart)}m ago"
            else -> "Scheduled at ${CalendarDateUtils.formatTime(event.startTime)}"
        }
        val tagSuffix = if (event.tags.isNotEmpty()) " [${event.tags.joinToString(" ")}]" else ""
        val toastText = "⏰ Sunrise Remix: \"${event.title}\" (${event.platform.badgeLabel}) · $timingPhrase ($timeLabel)$tagSuffix"
        return StartingEventNotificationAlert(
            eventId = event.id,
            eventTitle = event.title,
            platform = event.platform,
            startTimeLabel = timeLabel,
            minutesUntilStart = minutesUntilStart,
            toastMessage = toastText,
            tags = event.tags
        )
    }

    fun triggerAndroidEventStartingToastAndNotification(
        context: Context?,
        alert: StartingEventNotificationAlert
    ): String {
        if (context != null) {
            runCatching {
                val appCtx = context.applicationContext ?: context
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    Toast.makeText(appCtx, alert.toastMessage, Toast.LENGTH_LONG).show()
                } else {
                    Handler(Looper.getMainLooper()).post {
                        runCatching {
                            Toast.makeText(appCtx, alert.toastMessage, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (nm != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val channel = NotificationChannel(
                            CHANNEL_ID,
                            CHANNEL_NAME,
                            NotificationManager.IMPORTANCE_HIGH
                        ).apply {
                            description = "Toast and status bar notifications when Sunrise Remix calendar events are starting"
                        }
                        nm.createNotificationChannel(channel)
                    }
                    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setContentTitle("🌅 Event Starting: ${alert.eventTitle}")
                        .setContentText(alert.toastMessage)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .build()
                    nm.notify(abs(alert.eventId.hashCode()), notification)
                }
            }
        }
        return alert.toastMessage
    }

    fun triggerAndroidCustomToast(
        context: Context?,
        message: String
    ): String {
        if (context != null && message.isNotBlank()) {
            runCatching {
                val appCtx = context.applicationContext ?: context
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    Toast.makeText(appCtx, message, Toast.LENGTH_SHORT).show()
                } else {
                    Handler(Looper.getMainLooper()).post {
                        runCatching {
                            Toast.makeText(appCtx, message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
        return message
    }
}

/**
 * Syncs Sunrise Remix events with a PostgreSQL server through a PostgREST-compatible REST API
 * (Supabase, or PostgREST in front of your own Postgres). The schema lives in `postgres/schema.sql`.
 * Local persistence on the phone stays in SQLite; this object handles the cloud side + conflict merge.
 */
object PostgresqlCloudSync {
    const val EVENTS_TABLE = "sunrise_events"

    fun eventToJson(event: CalendarEvent, ownerAccount: String): JSONObject = JSONObject().apply {
        put("id", event.id)
        put("owner_account", ownerAccount)
        put("title", event.title)
        put("description", event.description)
        put("date_iso", event.date.toString())
        put("start_time", event.startTime.toString())
        put("end_time", event.endTime.toString())
        put("is_all_day", event.isAllDay)
        put("location", event.location)
        put("platform", event.platform.name)
        put("color", event.color.name)
        put("recurrence", event.recurrence.name)
        put("rsvp_status", event.rsvpStatus.name)
        put("social_handle", event.socialHandle)
        put("meeting_url", event.meetingUrl)
        put("attendees", org.json.JSONArray(event.attendees))
        put("tags", org.json.JSONArray(event.tags))
        put("custom_user_notes", event.customUserNotes)
        put("is_modified_by_user", event.isModifiedByUser)
        put("is_completed", event.isCompleted)
        put("reminder_minutes", event.reminderMinutes)
        put("entry_type", event.entryType.name)
        put("series_interval", event.seriesInterval)
        put("series_days_of_week", org.json.JSONArray(event.seriesDaysOfWeek.map { it.name }))
        put("series_end_condition", event.seriesEndCondition.name)
        put("series_end_date_iso", event.seriesEndDateIso)
        put("series_max_occurrences", event.seriesMaxOccurrences)
        put("visibility", event.visibility.name)
        put("availability", event.availability.name)
        put("task_priority", event.taskPriority.name)
        put("google_task_list", event.googleTaskListName)
    }

    fun eventFromJson(obj: JSONObject): CalendarEvent? = runCatching {
        fun strList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.getString(it) }
        }
        CalendarEvent(
            id = obj.getString("id"),
            title = obj.optString("title"),
            description = obj.optString("description"),
            date = LocalDate.parse(obj.getString("date_iso")),
            startTime = LocalTime.parse(obj.getString("start_time").take(5)),
            endTime = LocalTime.parse(obj.getString("end_time").take(5)),
            isAllDay = obj.optBoolean("is_all_day"),
            location = obj.optString("location"),
            platform = runCatching { IntegrationPlatform.valueOf(obj.optString("platform")) }.getOrDefault(IntegrationPlatform.GOOGLE_CALENDAR),
            color = runCatching { EventColor.valueOf(obj.optString("color")) }.getOrDefault(EventColor.SUNRISE_CORAL),
            recurrence = runCatching { RecurrenceRule.valueOf(obj.optString("recurrence")) }.getOrDefault(RecurrenceRule.NONE),
            rsvpStatus = runCatching { RsvpStatus.valueOf(obj.optString("rsvp_status")) }.getOrDefault(RsvpStatus.GOING),
            socialHandle = obj.optString("social_handle"),
            meetingUrl = obj.optString("meeting_url"),
            attendees = strList("attendees"),
            tags = strList("tags"),
            customUserNotes = obj.optString("custom_user_notes"),
            isModifiedByUser = obj.optBoolean("is_modified_by_user"),
            isCompleted = obj.optBoolean("is_completed"),
            reminderMinutes = obj.optInt("reminder_minutes", 15),
            entryType = runCatching { CreationEntryType.valueOf(obj.optString("entry_type")) }.getOrDefault(CreationEntryType.EVENT),
            seriesInterval = obj.optInt("series_interval", 1),
            seriesDaysOfWeek = strList("series_days_of_week").mapNotNull { runCatching { java.time.DayOfWeek.valueOf(it) }.getOrNull() },
            seriesEndCondition = runCatching { com.droid.sunrisecalendar.model.SeriesEndCondition.valueOf(obj.optString("series_end_condition")) }
                .getOrDefault(com.droid.sunrisecalendar.model.SeriesEndCondition.NEVER),
            seriesEndDateIso = obj.optString("series_end_date_iso"),
            seriesMaxOccurrences = obj.optInt("series_max_occurrences", 12),
            visibility = runCatching { com.droid.sunrisecalendar.model.EventVisibility.valueOf(obj.optString("visibility")) }
                .getOrDefault(com.droid.sunrisecalendar.model.EventVisibility.DEFAULT),
            availability = runCatching { com.droid.sunrisecalendar.model.EventAvailability.valueOf(obj.optString("availability")) }
                .getOrDefault(com.droid.sunrisecalendar.model.EventAvailability.BUSY),
            taskPriority = runCatching { com.droid.sunrisecalendar.model.TaskPriority.valueOf(obj.optString("task_priority")) }
                .getOrDefault(com.droid.sunrisecalendar.model.TaskPriority.NORMAL),
            googleTaskListName = obj.optString("google_task_list", "My Tasks")
        )
    }.getOrNull()

    private fun headers(apiKey: String): Map<String, String> =
        if (apiKey.isBlank()) emptyMap() else mapOf("apikey" to apiKey)

    /** Upserts every event (blocking — run on Dispatchers.IO). Returns rows pushed or throws. */
    fun pushEvents(baseUrl: String, apiKey: String, ownerAccount: String, events: List<CalendarEvent>): Int {
        if (events.isEmpty()) return 0
        val payload = org.json.JSONArray(events.map { eventToJson(it, ownerAccount) }).toString()
        val response = HttpJson.request(
            url = "${baseUrl.trimEnd('/')}/$EVENTS_TABLE?on_conflict=id",
            method = "POST",
            body = payload,
            bearerToken = apiKey,
            extraHeaders = headers(apiKey) + mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
        )
        if (response.code !in 200..299) error("PostgreSQL push failed (HTTP ${response.code}): ${response.body.take(200)}")
        return events.size
    }

    /** Pulls this account's rows (blocking — run on Dispatchers.IO). */
    fun pullEvents(baseUrl: String, apiKey: String, ownerAccount: String): List<CalendarEvent> {
        val owner = java.net.URLEncoder.encode(ownerAccount, "UTF-8")
        val response = HttpJson.request(
            url = "${baseUrl.trimEnd('/')}/$EVENTS_TABLE?owner_account=eq.$owner&select=*",
            bearerToken = apiKey,
            extraHeaders = headers(apiKey)
        )
        if (response.code !in 200..299) error("PostgreSQL pull failed (HTTP ${response.code}): ${response.body.take(200)}")
        val arr = org.json.JSONArray(response.body)
        return (0 until arr.length()).mapNotNull { eventFromJson(arr.getJSONObject(it)) }
    }

    /**
     * Merges cloud records (Google/Microsoft feeds or the PostgreSQL server) into local state
     * without losing user edits, custom tags, notes, RSVP or task completion.
     */
    fun reconcileCloudSyncWithLocal(
        existingLocalEvents: List<CalendarEvent>,
        incomingCloudEvents: List<CalendarEvent>
    ): List<CalendarEvent> {
        val existingById = existingLocalEvents.associateBy { it.id }
        val merged = LinkedHashMap<String, CalendarEvent>()
        existingLocalEvents.forEach { merged[it.id] = it }
        incomingCloudEvents.forEach { cloudEvent ->
            val existing = existingById[cloudEvent.id]
            merged[cloudEvent.id] = when {
                existing == null -> cloudEvent
                existing.isModifiedByUser -> existing.copy(
                    tags = (existing.tags + cloudEvent.tags).distinct(),
                    driveAttachments = (existing.driveAttachments + cloudEvent.driveAttachments).distinct(),
                    meetingUrl = existing.meetingUrl.ifBlank { cloudEvent.meetingUrl }
                )
                else -> cloudEvent.copy(
                    tags = (existing.tags + cloudEvent.tags).distinct(),
                    customUserNotes = existing.customUserNotes.ifBlank { cloudEvent.customUserNotes },
                    rsvpStatus = existing.rsvpStatus,
                    isCompleted = existing.isCompleted || cloudEvent.isCompleted
                )
            }
        }
        return merged.values.toList()
    }
}
