package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.SsoProvider
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.json.JSONObject

/**
 * Per-provider OAuth client registration. Client IDs come from `res/values/oauth_config.xml`
 * and must be registered by the app owner in each provider's developer console.
 */
data class OAuthClientRegistration(
    val provider: SsoProvider,
    val clientId: String,
    val redirectUri: String,
    val clientSecret: String = ""
) {
    val isConfigured: Boolean get() = clientId.isNotBlank()
}

/** An in-flight authorization request (persisted so it survives activity recreation). */
data class PendingOAuthRequest(
    val provider: SsoProvider,
    val state: String,
    val codeVerifier: String,
    val redirectUri: String,
    val authorizationUrl: String,
    val usesRealOAuth: Boolean
)

data class OAuthTokenResult(
    val accessToken: String,
    val refreshToken: String = "",
    val idToken: String = "",
    val expiresInSeconds: Long = 0L,
    val error: String = ""
) {
    val isSuccess: Boolean get() = accessToken.isNotBlank() && error.isBlank()
}

data class OAuthAccountProfile(
    val accountId: String,
    val email: String,
    val displayName: String
)

/**
 * Real OAuth 2.0 Authorization Code + PKCE (RFC 7636) login against the providers' own pages.
 *
 * The app never sees the user's Google / Microsoft / Facebook / Threads password: the user types it
 * into the provider's real sign-in page in the browser, and the provider redirects back with a code.
 */
object RealOAuthLoginService {
    const val DEFAULT_REDIRECT_URI = "com.droid.sunrisecalendar:/oauth2redirect"

    private val secureRandom = SecureRandom()

    fun scopesFor(provider: SsoProvider): List<String> = when (provider) {
        SsoProvider.GOOGLE -> listOf(
            "openid",
            "email",
            "profile",
            "https://www.googleapis.com/auth/calendar",
            "https://www.googleapis.com/auth/tasks"
        )
        SsoProvider.MICROSOFT -> listOf("openid", "email", "profile", "offline_access", "User.Read", "Calendars.ReadWrite", "Tasks.ReadWrite")
        SsoProvider.FACEBOOK -> listOf("public_profile", "email")
        SsoProvider.THREADS -> listOf("threads_basic")
    }

    fun authorizationEndpoint(provider: SsoProvider): String = when (provider) {
        SsoProvider.GOOGLE -> "https://accounts.google.com/o/oauth2/v2/auth"
        SsoProvider.MICROSOFT -> "https://login.microsoftonline.com/common/oauth2/v2.0/authorize"
        SsoProvider.FACEBOOK -> "https://www.facebook.com/v19.0/dialog/oauth"
        SsoProvider.THREADS -> "https://threads.net/oauth/authorize"
    }

    fun tokenEndpoint(provider: SsoProvider): String = when (provider) {
        SsoProvider.GOOGLE -> "https://oauth2.googleapis.com/token"
        SsoProvider.MICROSOFT -> "https://login.microsoftonline.com/common/oauth2/v2.0/token"
        SsoProvider.FACEBOOK -> "https://graph.facebook.com/v19.0/oauth/access_token"
        SsoProvider.THREADS -> "https://graph.threads.net/oauth/access_token"
    }

    fun profileEndpoint(provider: SsoProvider): String = when (provider) {
        SsoProvider.GOOGLE -> "https://openidconnect.googleapis.com/v1/userinfo"
        SsoProvider.MICROSOFT -> "https://graph.microsoft.com/v1.0/me"
        SsoProvider.FACEBOOK -> "https://graph.facebook.com/me?fields=id,name,email"
        SsoProvider.THREADS -> "https://graph.threads.net/v1.0/me?fields=id,username,name"
    }

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(48)
        secureRandom.nextBytes(bytes)
        return base64Url(bytes)
    }

    fun generateState(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return base64Url(bytes)
    }

    fun codeChallengeS256(codeVerifier: String): String =
        base64Url(MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray(Charsets.US_ASCII)))

    private fun base64Url(bytes: ByteArray): String =
        java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    /**
     * Builds the authorization request. If the provider has no client ID configured, the request
     * falls back to the provider's regular real sign-in page (the app cannot receive a token then).
     */
    fun buildAuthorizationRequest(
        registration: OAuthClientRegistration,
        loginHint: String = ""
    ): PendingOAuthRequest {
        val provider = registration.provider
        val state = generateState()
        val verifier = generateCodeVerifier()
        if (!registration.isConfigured) {
            return PendingOAuthRequest(
                provider = provider,
                state = state,
                codeVerifier = verifier,
                redirectUri = registration.redirectUri,
                authorizationUrl = provider.realLoginPageUrl,
                usesRealOAuth = false
            )
        }
        val scopeSeparator = if (provider == SsoProvider.FACEBOOK || provider == SsoProvider.THREADS) "," else " "
        val params = linkedMapOf(
            "client_id" to registration.clientId,
            "redirect_uri" to registration.redirectUri,
            "response_type" to "code",
            "scope" to scopesFor(provider).joinToString(scopeSeparator),
            "state" to state,
            "code_challenge" to codeChallengeS256(verifier),
            "code_challenge_method" to "S256"
        )
        if (provider == SsoProvider.GOOGLE) {
            params["access_type"] = "offline"
            params["prompt"] = "consent"
        }
        if (loginHint.contains("@") && !loginHint.startsWith("@") &&
            (provider == SsoProvider.GOOGLE || provider == SsoProvider.MICROSOFT)
        ) {
            params["login_hint"] = loginHint.trim()
        }
        val query = params.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
        return PendingOAuthRequest(
            provider = provider,
            state = state,
            codeVerifier = verifier,
            redirectUri = registration.redirectUri,
            authorizationUrl = "${authorizationEndpoint(provider)}?$query",
            usesRealOAuth = true
        )
    }

    /** Parses `redirect_uri?code=...&state=...` and validates the anti-CSRF state. */
    fun parseAuthorizationRedirect(redirectUri: String, expectedState: String): Result<String> {
        val query = redirectUri.substringAfter('?', "").substringBefore('#')
        val params = query.split('&')
            .filter { it.contains('=') }
            .associate {
                URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('='), "UTF-8")
            }
        params["error"]?.let { return Result.failure(IllegalStateException("Provider returned error: $it ${params["error_description"].orEmpty()}".trim())) }
        val state = params["state"].orEmpty()
        if (state.isBlank() || state != expectedState) {
            return Result.failure(SecurityException("OAuth state mismatch — possible CSRF, login rejected"))
        }
        val code = params["code"].orEmpty()
        if (code.isBlank()) return Result.failure(IllegalStateException("No authorization code in redirect"))
        return Result.success(code)
    }

    fun buildTokenRequestBody(
        registration: OAuthClientRegistration,
        code: String,
        codeVerifier: String
    ): String {
        val params = linkedMapOf(
            "client_id" to registration.clientId,
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to registration.redirectUri,
            "code_verifier" to codeVerifier
        )
        if (registration.clientSecret.isNotBlank()) params["client_secret"] = registration.clientSecret
        return params.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
    }

    fun parseTokenResponse(json: String): OAuthTokenResult = runCatching {
        val obj = JSONObject(json)
        OAuthTokenResult(
            accessToken = obj.optString("access_token", ""),
            refreshToken = obj.optString("refresh_token", ""),
            idToken = obj.optString("id_token", ""),
            expiresInSeconds = obj.optLong("expires_in", 0L),
            error = obj.optString("error_description", obj.optString("error", ""))
        )
    }.getOrElse { OAuthTokenResult(accessToken = "", error = "Malformed token response") }

    fun parseProfileResponse(provider: SsoProvider, json: String): OAuthAccountProfile = runCatching {
        val obj = JSONObject(json)
        when (provider) {
            SsoProvider.GOOGLE -> OAuthAccountProfile(obj.optString("sub"), obj.optString("email"), obj.optString("name"))
            SsoProvider.MICROSOFT -> OAuthAccountProfile(
                obj.optString("id"),
                obj.optString("mail").ifBlank { obj.optString("userPrincipalName") },
                obj.optString("displayName")
            )
            SsoProvider.FACEBOOK -> OAuthAccountProfile(obj.optString("id"), obj.optString("email"), obj.optString("name"))
            SsoProvider.THREADS -> OAuthAccountProfile(obj.optString("id"), "", "@" + obj.optString("username"))
        }
    }.getOrElse { OAuthAccountProfile("", "", "") }

    /** Blocking network call — must run off the main thread. */
    fun exchangeCodeForToken(registration: OAuthClientRegistration, code: String, codeVerifier: String): OAuthTokenResult {
        val body = buildTokenRequestBody(registration, code, codeVerifier)
        return runCatching {
            val response = HttpJson.request(
                url = tokenEndpoint(registration.provider),
                method = "POST",
                body = body,
                contentType = "application/x-www-form-urlencoded"
            )
            parseTokenResponse(response.body)
        }.getOrElse { OAuthTokenResult(accessToken = "", error = it.message ?: "Network error during token exchange") }
    }

    /** Blocking network call — must run off the main thread. */
    fun fetchAccountProfile(provider: SsoProvider, accessToken: String): OAuthAccountProfile = runCatching {
        val response = HttpJson.request(profileEndpoint(provider), bearerToken = accessToken)
        parseProfileResponse(provider, response.body)
    }.getOrElse { OAuthAccountProfile("", "", "") }
}

/**
 * Pulls real events from Google Calendar / Google Tasks / Microsoft Graph once a real token exists.
 * Facebook removed the user events API and Threads has no events API, so those logins provide identity only.
 */
object LiveCloudCalendarFetcher {

    fun fetchGoogleCalendarEvents(accessToken: String, from: LocalDate, days: Long = 30): List<CalendarEvent> = runCatching {
        val timeMin = from.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime().toString()
        val timeMax = from.plusDays(days).atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime().toString()
        val url = "https://www.googleapis.com/calendar/v3/calendars/primary/events" +
            "?singleEvents=true&orderBy=startTime&maxResults=250" +
            "&timeMin=${URLEncoder.encode(timeMin, "UTF-8")}&timeMax=${URLEncoder.encode(timeMax, "UTF-8")}"
        parseGoogleCalendarEvents(HttpJson.request(url, bearerToken = accessToken).body)
    }.getOrDefault(emptyList())

    fun parseGoogleCalendarEvents(json: String): List<CalendarEvent> {
        val items = JSONObject(json).optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<CalendarEvent>()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            if (item.optString("status") == "cancelled") continue
            val start = item.optJSONObject("start") ?: continue
            val end = item.optJSONObject("end")
            val allDayDate = start.optString("date", "")
            val isAllDay = allDayDate.isNotBlank()
            val (date, startTime) = if (isAllDay) {
                LocalDate.parse(allDayDate) to LocalTime.MIDNIGHT
            } else {
                val zdt = parseRfc3339(start.optString("dateTime"))
                zdt.toLocalDate() to zdt.toLocalTime().withSecond(0).withNano(0)
            }
            val endTime = if (isAllDay || end == null) LocalTime.of(23, 59) else
                parseRfc3339(end.optString("dateTime")).toLocalTime().withSecond(0).withNano(0)
            result.add(
                CalendarEvent(
                    id = "gcal-live-${item.optString("id").replace('_', '-')}",
                    title = item.optString("summary", "(No title)"),
                    description = item.optString("description", ""),
                    date = date,
                    startTime = startTime,
                    endTime = if (endTime.isBefore(startTime)) LocalTime.of(23, 59) else endTime,
                    isAllDay = isAllDay,
                    location = item.optString("location", ""),
                    platform = IntegrationPlatform.GOOGLE_CALENDAR,
                    color = EventColor.GOOGLE_BLUE,
                    meetingUrl = item.optString("hangoutLink", ""),
                    socialHandle = item.optJSONObject("organizer")?.optString("email").orEmpty(),
                    tags = listOf("#google")
                )
            )
        }
        return result
    }

    fun fetchGoogleTasks(accessToken: String, fallbackDate: LocalDate): List<CalendarEvent> = runCatching {
        val body = HttpJson.request(
            "https://tasks.googleapis.com/tasks/v1/lists/@default/tasks?showCompleted=true&maxResults=100",
            bearerToken = accessToken
        ).body
        parseGoogleTasks(body, fallbackDate)
    }.getOrDefault(emptyList())

    fun parseGoogleTasks(json: String, fallbackDate: LocalDate): List<CalendarEvent> {
        val items = JSONObject(json).optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<CalendarEvent>()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val due = item.optString("due", "")
            val date = if (due.isNotBlank()) runCatching { parseRfc3339(due).toLocalDate() }.getOrDefault(fallbackDate) else fallbackDate
            result.add(
                CalendarEvent(
                    id = "gtask-live-${item.optString("id").replace('_', '-')}",
                    title = item.optString("title", "(Untitled task)"),
                    description = item.optString("notes", ""),
                    date = date,
                    startTime = LocalTime.of(9, 0),
                    endTime = LocalTime.of(9, 30),
                    platform = IntegrationPlatform.TASKS,
                    color = EventColor.EMERALD_TEAL,
                    isCompleted = item.optString("status") == "completed",
                    socialHandle = "Google Tasks",
                    tags = listOf("#task")
                )
            )
        }
        return result
    }

    fun fetchMicrosoftCalendarEvents(accessToken: String, from: LocalDate, days: Long = 30): List<CalendarEvent> = runCatching {
        val start = from.atStartOfDay().toString()
        val end = from.plusDays(days).atStartOfDay().toString()
        val url = "https://graph.microsoft.com/v1.0/me/calendarView?startDateTime=$start&endDateTime=$end&\$top=250"
        parseMicrosoftEvents(HttpJson.request(url, bearerToken = accessToken, extraHeaders = mapOf("Prefer" to "outlook.timezone=\"UTC\"")).body)
    }.getOrDefault(emptyList())

    fun parseMicrosoftEvents(json: String): List<CalendarEvent> {
        val items = JSONObject(json).optJSONArray("value") ?: return emptyList()
        val result = mutableListOf<CalendarEvent>()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val startRaw = item.optJSONObject("start")?.optString("dateTime").orEmpty()
            val endRaw = item.optJSONObject("end")?.optString("dateTime").orEmpty()
            if (startRaw.isBlank()) continue
            val startUtc = java.time.LocalDateTime.parse(startRaw.take(19)).atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.systemDefault())
            val endUtc = if (endRaw.isBlank()) startUtc.plusHours(1) else
                java.time.LocalDateTime.parse(endRaw.take(19)).atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.systemDefault())
            val isAllDay = item.optBoolean("isAllDay", false)
            result.add(
                CalendarEvent(
                    id = "msft-live-${item.optString("id").takeLast(40).replace('_', '-')}",
                    title = item.optString("subject", "(No subject)"),
                    description = item.optString("bodyPreview", ""),
                    date = startUtc.toLocalDate(),
                    startTime = if (isAllDay) LocalTime.MIDNIGHT else startUtc.toLocalTime().withSecond(0).withNano(0),
                    endTime = if (isAllDay) LocalTime.of(23, 59) else endUtc.toLocalTime().withSecond(0).withNano(0),
                    isAllDay = isAllDay,
                    location = item.optJSONObject("location")?.optString("displayName").orEmpty(),
                    platform = IntegrationPlatform.MICROSOFT,
                    color = EventColor.MICROSOFT_BLUE,
                    meetingUrl = item.optJSONObject("onlineMeeting")?.optString("joinUrl").orEmpty(),
                    tags = listOf("#outlook")
                )
            )
        }
        return result
    }

    private fun parseRfc3339(value: String): ZonedDateTime =
        OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())
}

/** Tiny dependency-free HTTP helper. Blocking — call from a background dispatcher. */
object HttpJson {
    data class Response(val code: Int, val body: String)

    fun request(
        url: String,
        method: String = "GET",
        body: String? = null,
        contentType: String = "application/json",
        bearerToken: String = "",
        extraHeaders: Map<String, String> = emptyMap(),
        timeoutMs: Int = 15000
    ): Response {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.setRequestProperty("Accept", "application/json")
            if (bearerToken.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $bearerToken")
            extraHeaders.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", contentType)
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return Response(code, text)
        } finally {
            conn.disconnect()
        }
    }
}
