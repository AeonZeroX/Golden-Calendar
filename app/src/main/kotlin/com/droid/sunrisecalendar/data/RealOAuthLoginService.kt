package com.droid.sunrisecalendar.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.provider.CalendarContract
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.SsoProvider
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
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
        SsoProvider.FACEBOOK -> listOf("public_profile", "email", "instagram_basic", "pages_show_list")
        SsoProvider.THREADS -> listOf("threads_basic", "threads_content_publish", "instagram_business_basic")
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

    /**
     * Parses `redirect_uri?code=...&state=...` and validates the anti-CSRF state.
     * Also strips Meta Threads / Instagram trailing `#_` fragments (both literal and URL-encoded `%23_`).
     */
    fun parseAuthorizationRedirect(redirectUri: String, expectedState: String): Result<String> {
        val sanitizedUri = redirectUri.trim().removeSuffix("#_")
        val query = sanitizedUri.substringAfter('?', "").substringBefore('#')
        val params = query.split('&')
            .filter { it.contains('=') }
            .associate {
                URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('='), "UTF-8")
            }
        params["error"]?.let { return Result.failure(IllegalStateException("Provider returned error: $it ${params["error_description"].orEmpty()}".trim())) }
        val state = params["state"].orEmpty().removeSuffix("#_").trim()
        if (state.isBlank() || state != expectedState) {
            return Result.failure(SecurityException("OAuth state mismatch — possible CSRF, login rejected"))
        }
        val code = params["code"].orEmpty().removeSuffix("#_").trim()
        if (code.isBlank()) return Result.failure(IllegalStateException("No authorization code in redirect"))
        return Result.success(code)
    }

    /**
     * Builds the second-stage URL to exchange a short-lived (1-hour) Meta Threads or Facebook token
     * for a 60-day long-lived access token (`th_exchange_token` / `fb_exchange_token`).
     */
    fun buildLongLivedTokenExchangeUrl(
        registration: OAuthClientRegistration,
        shortLivedAccessToken: String
    ): String {
        return when (registration.provider) {
            SsoProvider.THREADS -> {
                "https://graph.threads.net/access_token" +
                    "?grant_type=th_exchange_token" +
                    "&client_secret=${enc(registration.clientSecret)}" +
                    "&access_token=${enc(shortLivedAccessToken)}"
            }
            SsoProvider.FACEBOOK -> {
                "https://graph.facebook.com/v19.0/oauth/access_token" +
                    "?grant_type=fb_exchange_token" +
                    "&client_id=${enc(registration.clientId)}" +
                    "&client_secret=${enc(registration.clientSecret)}" +
                    "&fb_exchange_token=${enc(shortLivedAccessToken)}"
            }
            else -> ""
        }
    }

    /**
     * Builds the URL to refresh a 60-day long-lived Meta Threads token (`th_refresh_token`).
     */
    fun buildThreadsTokenRefreshUrl(longLivedAccessToken: String): String =
        "https://graph.threads.net/refresh_access_token" +
            "?grant_type=th_refresh_token" +
            "&access_token=${enc(longLivedAccessToken)}"

    /**
     * Exchanges a short-lived Threads or Facebook token for a 60-day long-lived token when `clientSecret` is configured.
     * Falls back to returning [shortLivedResult] unchanged if not applicable or if the network call fails.
     */
    fun exchangeForLongLivedToken(
        registration: OAuthClientRegistration,
        shortLivedResult: OAuthTokenResult
    ): OAuthTokenResult {
        if (!shortLivedResult.isSuccess || registration.clientSecret.isBlank()) return shortLivedResult
        val url = buildLongLivedTokenExchangeUrl(registration, shortLivedResult.accessToken)
        if (url.isBlank()) return shortLivedResult
        return runCatching {
            val response = HttpJson.request(url = url, method = "GET")
            val upgraded = parseTokenResponse(response.body)
            if (upgraded.isSuccess) upgraded else shortLivedResult
        }.getOrDefault(shortLivedResult)
    }

    private fun extractJsonString(json: String, key: String): String {
        val match = Regex(""""$key"\s*:\s*"([^"]*)"""").find(json)
        return match?.groupValues?.getOrNull(1).orEmpty()
    }

    /**
     * Parses a connected Instagram Business / Creator account from Facebook Graph `/me/accounts?fields=id,name,instagram_business_account{id,username,name}`.
     */
    fun parseInstagramConnectedProfileResponse(json: String): OAuthAccountProfile = runCatching {
        val root = JSONObject(json)
        val data = root.optJSONArray("data")
        if (data != null) {
            for (i in 0 until data.length()) {
                val page = data.getJSONObject(i)
                val igBiz = page.optJSONObject("instagram_business_account") ?: continue
                val igId = igBiz.optString("id")
                val username = igBiz.optString("username")
                val name = igBiz.optString("name")
                if (igId.isNotBlank() || username.isNotBlank()) {
                    return OAuthAccountProfile(
                        accountId = igId,
                        email = name,
                        displayName = if (username.isNotBlank()) "@${username.removePrefix("@")}" else name
                    )
                }
            }
        }
        val igBlock = json.substringAfter("\"instagram_business_account\"", "")
        if (igBlock.isNotBlank()) {
            val igId = extractJsonString(igBlock, "id")
            val username = extractJsonString(igBlock, "username")
            val name = extractJsonString(igBlock, "name")
            if (igId.isNotBlank() || username.isNotBlank()) {
                return OAuthAccountProfile(
                    accountId = igId,
                    email = name,
                    displayName = if (username.isNotBlank()) "@${username.removePrefix("@")}" else name
                )
            }
        }
        OAuthAccountProfile("", "", "")
    }.getOrElse { OAuthAccountProfile("", "", "") }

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
 * Launches OAuth 2.0 flows inside an in-app Chrome Custom Tab (`android.support.customtabs.extra.*`),
 * as required by Google OAuth 2.0 and Meta Threads / Instagram / Facebook embedded-WebView policies.
 */
object SunriseCustomTabsLauncher {
    const val EXTRA_SESSION = "android.support.customtabs.extra.SESSION"
    const val EXTRA_TOOLBAR_COLOR = "android.support.customtabs.extra.TOOLBAR_COLOR"
    const val EXTRA_TITLE_VISIBILITY_STATE = "android.support.customtabs.extra.TITLE_VISIBILITY"
    const val EXTRA_SHARE_STATE = "androidx.browser.customtabs.extra.SHARE_STATE"
    const val ACTION_CUSTOM_TABS_CONNECTION = "android.support.customtabs.action.CustomTabsService"
    const val SHOW_PAGE_TITLE = 1
    const val SHARE_STATE_OFF = 2
    private const val SUNRISE_CORAL_TOOLBAR_COLOR = 0xFFFF5A36.toInt()

    fun resolveCustomTabsPackage(context: Context): String? = runCatching {
        val pm = context.packageManager ?: return null
        val serviceIntent = Intent(ACTION_CUSTOM_TABS_CONNECTION)
        val resolvedList = pm.queryIntentServices(serviceIntent, 0)
        val packages = resolvedList.mapNotNull { it.serviceInfo?.packageName }
        when {
            "com.android.chrome" in packages -> "com.android.chrome"
            packages.isNotEmpty() -> packages.first()
            else -> null
        }
    }.getOrNull()

    fun buildCustomTabsIntent(
        context: Context,
        url: String,
        toolbarColorInt: Int = SUNRISE_CORAL_TOOLBAR_COLOR
    ): Intent {
        val sessionBundle = Bundle().apply {
            putBinder(EXTRA_SESSION, Binder())
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            putExtras(sessionBundle)
            putExtra(EXTRA_TOOLBAR_COLOR, toolbarColorInt)
            putExtra(EXTRA_TITLE_VISIBILITY_STATE, SHOW_PAGE_TITLE)
            putExtra(EXTRA_SHARE_STATE, SHARE_STATE_OFF)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            resolveCustomTabsPackage(context)?.let { setPackage(it) }
        }
    }

    fun launchOAuthUrl(context: Context, url: String): Boolean {
        val customTabIntent = buildCustomTabsIntent(context, url)
        if (runCatching { context.startActivity(customTabIntent) }.isSuccess) {
            return true
        }
        val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallbackIntent) }.isSuccess
    }
}

/**
 * Implements Google's two-step Android Sign-In & Authorization architecture:
 * 1. Authentication via Android Credential Manager (`GetSignInWithGoogleOption` / `GoogleIdTokenCredential` JWT).
 * 2. Incremental Authorization via Google Identity `AuthorizationClient` for Calendar, Tasks, Contacts & Drive scopes.
 */
object SunriseGoogleSignInBridge {
    const val GOOGLE_ID_TOKEN_CREDENTIAL_TYPE =
        "com.google.android.libraries.identity.googleid.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL"
    const val BUNDLE_KEY_SERVER_CLIENT_ID =
        "com.google.android.libraries.identity.googleid.BUNDLE_KEY_SERVER_CLIENT_ID"
    const val BUNDLE_KEY_FILTER_BY_AUTHORIZED_ACCOUNTS =
        "com.google.android.libraries.identity.googleid.BUNDLE_KEY_FILTER_BY_AUTHORIZED_ACCOUNTS"
    const val BUNDLE_KEY_AUTO_SELECT_ENABLED =
        "com.google.android.libraries.identity.googleid.BUNDLE_KEY_AUTO_SELECT_ENABLED"
    const val BUNDLE_KEY_NONCE =
        "com.google.android.libraries.identity.googleid.BUNDLE_KEY_NONCE"

    data class GoogleCredentialManagerSignInConfig(
        val credentialType: String = GOOGLE_ID_TOKEN_CREDENTIAL_TYPE,
        val serverClientId: String,
        val filterByAuthorizedAccounts: Boolean = false,
        val autoSelectEnabled: Boolean = false,
        val nonce: String = RealOAuthLoginService.generateState()
    )

    data class GoogleAuthorizationScopeRequest(
        val serverClientId: String,
        val oauthScopes: List<String>,
        val requestOfflineAccess: Boolean = true
    )

    fun buildCredentialManagerSignInConfig(
        serverClientId: String,
        filterByAuthorizedAccounts: Boolean = false,
        autoSelectEnabled: Boolean = false,
        nonce: String = RealOAuthLoginService.generateState()
    ): GoogleCredentialManagerSignInConfig = GoogleCredentialManagerSignInConfig(
        serverClientId = serverClientId.trim(),
        filterByAuthorizedAccounts = filterByAuthorizedAccounts,
        autoSelectEnabled = autoSelectEnabled,
        nonce = nonce
    )

    fun buildCredentialManagerBundle(config: GoogleCredentialManagerSignInConfig): Bundle =
        Bundle().apply {
            putString(BUNDLE_KEY_SERVER_CLIENT_ID, config.serverClientId)
            putBoolean(BUNDLE_KEY_FILTER_BY_AUTHORIZED_ACCOUNTS, config.filterByAuthorizedAccounts)
            putBoolean(BUNDLE_KEY_AUTO_SELECT_ENABLED, config.autoSelectEnabled)
            putString(BUNDLE_KEY_NONCE, config.nonce)
        }

    fun buildCalendarAndTasksAuthorizationRequest(
        serverClientId: String,
        requestedScopes: Set<GoogleSyncScope> = GoogleSyncScope.entries.toSet(),
        requestOfflineAccess: Boolean = true
    ): GoogleAuthorizationScopeRequest {
        val scopes = mutableListOf<String>()
        if (GoogleSyncScope.CALENDAR_EVENTS in requestedScopes) {
            scopes.add("https://www.googleapis.com/auth/calendar")
            scopes.add("https://www.googleapis.com/auth/calendar.events")
        }
        if (GoogleSyncScope.GOOGLE_TASKS in requestedScopes) {
            scopes.add("https://www.googleapis.com/auth/tasks")
        }
        if (GoogleSyncScope.GOOGLE_CONTACTS in requestedScopes) {
            scopes.add("https://www.googleapis.com/auth/contacts.readonly")
        }
        if (GoogleSyncScope.GOOGLE_DRIVE in requestedScopes) {
            scopes.add("https://www.googleapis.com/auth/drive.readonly")
        }
        if (GoogleSyncScope.GMAIL_RESERVATIONS in requestedScopes) {
            scopes.add("https://www.googleapis.com/auth/gmail.readonly")
        }
        return GoogleAuthorizationScopeRequest(
            serverClientId = serverClientId.trim(),
            oauthScopes = scopes.distinct(),
            requestOfflineAccess = requestOfflineAccess
        )
    }

    /**
     * Decodes a 3-segment OpenID Connect `id_token` JWT returned by Google Credential Manager or OAuth token endpoint.
     */
    fun parseGoogleIdTokenJwt(idTokenJwt: String): OAuthAccountProfile = runCatching {
        val segments = idTokenJwt.trim().split('.')
        if (segments.size < 2) return OAuthAccountProfile("", "", "")
        val payloadJson = String(java.util.Base64.getUrlDecoder().decode(segments[1]), Charsets.UTF_8)
        val obj = runCatching { JSONObject(payloadJson) }.getOrNull()
        fun field(key: String): String {
            val fromObj = obj?.optString(key).orEmpty()
            if (fromObj.isNotBlank()) return fromObj
            return Regex(""""$key"\s*:\s*"([^"]*)"""").find(payloadJson)?.groupValues?.getOrNull(1).orEmpty()
        }
        val sub = field("sub")
        val email = field("email")
        val name = field("name").ifBlank { field("given_name") }
        OAuthAccountProfile(accountId = sub, email = email, displayName = name)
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

    fun buildGoogleCalendarEventJson(event: CalendarEvent): String {
        val zone = runCatching { ZoneId.of(event.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val startZdt = event.date.atTime(event.startTime).atZone(zone)
        val endZdt = event.date.atTime(event.endTime).atZone(zone)
        val escapedTitle = event.title.replace("\"", "\\\"")
        val escapedDesc = event.description.replace("\"", "\\\"")
        val escapedLoc = event.location.replace("\"", "\\\"")
        return if (event.isAllDay) {
            """{"summary":"$escapedTitle","description":"$escapedDesc","location":"$escapedLoc","start":{"date":"${event.date}"},"end":{"date":"${event.date.plusDays(1)}"}}"""
        } else {
            """{"summary":"$escapedTitle","description":"$escapedDesc","location":"$escapedLoc","start":{"dateTime":"${startZdt.toOffsetDateTime()}","timeZone":"${zone.id}"},"end":{"dateTime":"${endZdt.toOffsetDateTime()}","timeZone":"${zone.id}"}}"""
        }
    }

    fun pushGoogleCalendarEventToCloud(accessToken: String, event: CalendarEvent): Boolean = runCatching {
        if (accessToken.isBlank()) return false
        val body = buildGoogleCalendarEventJson(event)
        val response = HttpJson.request(
            url = "https://www.googleapis.com/calendar/v3/calendars/primary/events",
            method = "POST",
            body = body,
            bearerToken = accessToken
        )
        response.code in 200..299
    }.getOrDefault(false)

    fun deleteGoogleCalendarEventInCloud(accessToken: String, eventId: String): Boolean = runCatching {
        if (accessToken.isBlank()) return false
        val cleanRemoteId = eventId.removePrefix("gcal-live-").replace('-', '_')
        val response = HttpJson.request(
            url = "https://www.googleapis.com/calendar/v3/calendars/primary/events/$cleanRemoteId",
            method = "DELETE",
            bearerToken = accessToken
        )
        response.code in 200..299 || response.code == 404
    }.getOrDefault(false)
}

/**
 * Bridges Sunrise Remix with Android's native `CalendarContract.Events` provider so Google Calendar
 * accounts registered on the Android device can sync bidirectionally when calendar permissions are granted.
 */
object AndroidSystemCalendarSyncBridge {

    fun hasCalendarPermissions(context: Context): Boolean = runCatching {
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun queryDeviceGoogleCalendarEvents(
        context: Context,
        fromDate: LocalDate,
        days: Long = 30
    ): List<CalendarEvent> = runCatching {
        if (!hasCalendarPermissions(context)) return emptyList()
        val zone = ZoneId.systemDefault()
        val startMillis = fromDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = fromDate.plusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.ACCOUNT_NAME
        )
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ? AND ${CalendarContract.Events.DELETED} = 0"
        val selectionArgs = arrayOf(startMillis.toString(), endMillis.toString())
        val events = mutableListOf<CalendarEvent>()
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${CalendarContract.Events.DTSTART} ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val title = cursor.getString(1)?.takeIf { it.isNotBlank() } ?: continue
                val desc = cursor.getString(2).orEmpty()
                val dtStart = cursor.getLong(3)
                val dtEnd = cursor.getLong(4).takeIf { it > dtStart } ?: (dtStart + 3_600_000L)
                val allDay = cursor.getInt(5) == 1
                val location = cursor.getString(6).orEmpty()
                val accountName = cursor.getString(7).orEmpty().ifBlank { "Android CalendarContract" }
                val startZdt = Instant.ofEpochMilli(dtStart).atZone(zone)
                val endZdt = Instant.ofEpochMilli(dtEnd).atZone(zone)
                events.add(
                    CalendarEvent(
                        id = "android-gcal-$id",
                        title = title,
                        description = desc,
                        date = startZdt.toLocalDate(),
                        startTime = if (allDay) LocalTime.MIDNIGHT else startZdt.toLocalTime().withSecond(0).withNano(0),
                        endTime = if (allDay) LocalTime.of(23, 59) else endZdt.toLocalTime().withSecond(0).withNano(0),
                        isAllDay = allDay,
                        location = location,
                        platform = IntegrationPlatform.GOOGLE_CALENDAR,
                        color = EventColor.GOOGLE_BLUE,
                        socialHandle = accountName,
                        tags = listOf("#google", "#device-sync")
                    )
                )
            }
        }
        events
    }.getOrDefault(emptyList())

    fun pushEventToDeviceCalendarIfPermitted(context: Context, event: CalendarEvent): Boolean = runCatching {
        if (context.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val calProjection = arrayOf(CalendarContract.Calendars._ID)
        var calendarId: Long? = null
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            calProjection,
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            null
        )?.use { c ->
            if (c.moveToFirst()) {
                calendarId = c.getLong(0)
            }
        }
        val targetCalId = calendarId ?: return false
        val zone = runCatching { ZoneId.of(event.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val startMillis = event.date.atTime(event.startTime).atZone(zone).toInstant().toEpochMilli()
        val endMillis = event.date.atTime(event.endTime).atZone(zone).toInstant().toEpochMilli()
            .coerceAtLeast(startMillis + 900_000L)
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, targetCalId)
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, event.description)
            put(CalendarContract.Events.EVENT_LOCATION, event.location)
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.DTEND, endMillis)
            put(CalendarContract.Events.ALL_DAY, if (event.isAllDay) 1 else 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
        }
        context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null
    }.getOrDefault(false)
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
