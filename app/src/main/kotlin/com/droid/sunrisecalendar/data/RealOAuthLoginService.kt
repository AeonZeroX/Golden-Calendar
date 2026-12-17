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
import android.provider.ContactsContract
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.DeviceCalendarInfo
import com.droid.sunrisecalendar.model.EventAvailability
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.EventVisibility
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.OutlookContactItem
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.TaskPriority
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
        SsoProvider.MICROSOFT -> listOf(
            "openid",
            "email",
            "profile",
            "offline_access",
            "User.Read",
            "Calendars.ReadWrite",
            "Tasks.ReadWrite",
            "Contacts.Read"
        )
        SsoProvider.FACEBOOK -> listOf(
            "public_profile",
            "email",
            "user_events",
            "pages_show_list",
            "pages_read_engagement",
            "instagram_basic"
        )
        SsoProvider.THREADS -> listOf("threads_basic", "threads_content_publish", "instagram_business_basic")
        SsoProvider.INSTAGRAM -> listOf("instagram_business_basic", "instagram_business_content_publish", "instagram_business_manage_insights")
    }

    fun authorizationEndpoint(provider: SsoProvider): String = when (provider) {
        SsoProvider.GOOGLE -> "https://accounts.google.com/o/oauth2/v2/auth"
        SsoProvider.MICROSOFT -> "https://login.microsoftonline.com/common/oauth2/v2.0/authorize"
        SsoProvider.FACEBOOK -> "https://www.facebook.com/v19.0/dialog/oauth"
        SsoProvider.THREADS -> "https://threads.net/oauth/authorize"
        SsoProvider.INSTAGRAM -> "https://www.instagram.com/oauth/authorize"
    }

    fun tokenEndpoint(provider: SsoProvider): String = when (provider) {
        SsoProvider.GOOGLE -> "https://oauth2.googleapis.com/token"
        SsoProvider.MICROSOFT -> "https://login.microsoftonline.com/common/oauth2/v2.0/token"
        SsoProvider.FACEBOOK -> "https://graph.facebook.com/v19.0/oauth/access_token"
        SsoProvider.THREADS -> "https://graph.threads.net/oauth/access_token"
        SsoProvider.INSTAGRAM -> "https://api.instagram.com/oauth/access_token"
    }

    fun profileEndpoint(provider: SsoProvider): String = when (provider) {
        SsoProvider.GOOGLE -> "https://openidconnect.googleapis.com/v1/userinfo"
        SsoProvider.MICROSOFT -> "https://graph.microsoft.com/v1.0/me"
        SsoProvider.FACEBOOK -> "https://graph.facebook.com/me?fields=id,name,email"
        SsoProvider.THREADS -> "https://graph.threads.net/v1.0/me?fields=id,username,name"
        SsoProvider.INSTAGRAM -> "https://graph.instagram.com/v21.0/me?fields=id,username,name,account_type"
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
        val scopeSeparator = if (provider == SsoProvider.FACEBOOK || provider == SsoProvider.THREADS || provider == SsoProvider.INSTAGRAM) "," else " "
        val params = linkedMapOf(
            "client_id" to registration.clientId,
            "redirect_uri" to registration.redirectUri,
            "response_type" to "code",
            "scope" to scopesFor(provider).joinToString(scopeSeparator),
            "state" to state
        )
        // Meta Instagram Business Login & Threads OAuth do not use PKCE code_challenge;
        // sending code_challenge can cause Instagram's authorize gateway to reject login.
        if (provider == SsoProvider.INSTAGRAM) {
            params["enable_fb_login"] = "0"
            params["force_authentication"] = "1"
        } else if (provider != SsoProvider.THREADS) {
            params["code_challenge"] = codeChallengeS256(verifier)
            params["code_challenge_method"] = "S256"
        }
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
     * Builds an Instagram login authorization request, automatically falling back to Threads SSO OAuth
     * (which authenticates via Instagram) when Instagram App OAuth is not configured but Threads OAuth is,
     * or falling back cleanly to the real Instagram Login page (`instagram.com/accounts/login/`).
     */
    fun buildInstagramWithThreadsFallbackRequest(
        instagramRegistration: OAuthClientRegistration,
        threadsRegistration: OAuthClientRegistration,
        loginHint: String = ""
    ): PendingOAuthRequest {
        if (instagramRegistration.isConfigured) {
            return buildAuthorizationRequest(instagramRegistration, loginHint)
        }
        if (threadsRegistration.isConfigured) {
            return buildAuthorizationRequest(threadsRegistration, loginHint)
        }
        return PendingOAuthRequest(
            provider = SsoProvider.INSTAGRAM,
            state = generateState(),
            codeVerifier = generateCodeVerifier(),
            redirectUri = instagramRegistration.redirectUri,
            authorizationUrl = InstagramWebSessionExtractor.INSTAGRAM_LOGIN_URL,
            usesRealOAuth = false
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
            SsoProvider.INSTAGRAM -> {
                "https://graph.instagram.com/access_token" +
                    "?grant_type=ig_exchange_token" +
                    "&client_secret=${enc(registration.clientSecret)}" +
                    "&access_token=${enc(shortLivedAccessToken)}"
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
     * Builds the URL to refresh a 60-day long-lived Instagram API token (`ig_refresh_token`).
     */
    fun buildInstagramTokenRefreshUrl(longLivedAccessToken: String): String =
        "https://graph.instagram.com/refresh_access_token" +
            "?grant_type=ig_refresh_token" +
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
            "redirect_uri" to registration.redirectUri
        )
        if (registration.provider != SsoProvider.INSTAGRAM && registration.provider != SsoProvider.THREADS && codeVerifier.isNotBlank()) {
            params["code_verifier"] = codeVerifier
        }
        if (registration.clientSecret.isNotBlank()) params["client_secret"] = registration.clientSecret
        return params.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
    }

    fun parseTokenResponse(json: String): OAuthTokenResult = runCatching {
        val obj = runCatching { JSONObject(json) }.getOrNull()
        val dataFirst = runCatching { obj?.optJSONArray("data")?.optJSONObject(0) }.getOrNull()
        fun str(key: String): String {
            val fromObj = obj?.optString(key).orEmpty()
            if (fromObj.isNotBlank()) return fromObj
            val fromData = dataFirst?.optString(key).orEmpty()
            if (fromData.isNotBlank()) return fromData
            return extractJsonString(json, key)
        }
        val expires = obj?.optLong("expires_in", 0L)?.takeIf { it > 0L }
            ?: dataFirst?.optLong("expires_in", 0L)?.takeIf { it > 0L }
            ?: Regex(""""expires_in"\s*:\s*(\d+)""").find(json)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: 0L
        OAuthTokenResult(
            accessToken = str("access_token"),
            refreshToken = str("refresh_token"),
            idToken = str("id_token"),
            expiresInSeconds = expires,
            error = str("error_description").ifBlank { str("error_message") }.ifBlank { str("error") }
        )
    }.getOrElse { OAuthTokenResult(accessToken = "", error = "Malformed token response") }

    fun buildRefreshTokenRequestBody(
        registration: OAuthClientRegistration,
        refreshToken: String
    ): String {
        val params = linkedMapOf(
            "client_id" to registration.clientId,
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken
        )
        if (registration.provider == SsoProvider.MICROSOFT) {
            params["scope"] = scopesFor(SsoProvider.MICROSOFT).joinToString(" ")
        }
        if (registration.clientSecret.isNotBlank()) {
            params["client_secret"] = registration.clientSecret
        }
        return params.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
    }

    /** Exchanges a stored OAuth 2.0 refresh_token (e.g. Microsoft 365 / Google) for a fresh access_token. */
    fun refreshAccessToken(
        registration: OAuthClientRegistration,
        refreshToken: String
    ): OAuthTokenResult {
        if (!registration.isConfigured || refreshToken.isBlank()) {
            return OAuthTokenResult(accessToken = "", error = "Missing client_id or refresh_token")
        }
        val body = buildRefreshTokenRequestBody(registration, refreshToken)
        return runCatching {
            val response = HttpJson.request(
                url = tokenEndpoint(registration.provider),
                method = "POST",
                body = body,
                contentType = "application/x-www-form-urlencoded"
            )
            val parsed = parseTokenResponse(response.body)
            if (parsed.refreshToken.isBlank()) parsed.copy(refreshToken = refreshToken) else parsed
        }.getOrElse { OAuthTokenResult(accessToken = "", error = it.message ?: "Refresh token exchange failed") }
    }

    fun parseProfileResponse(provider: SsoProvider, json: String): OAuthAccountProfile = runCatching {
        val obj = runCatching { JSONObject(json) }.getOrNull()
        fun str(key: String): String = obj?.optString(key).orEmpty().ifBlank { extractJsonString(json, key) }
        when (provider) {
            SsoProvider.GOOGLE -> OAuthAccountProfile(str("sub"), str("email"), str("name"))
            SsoProvider.MICROSOFT -> OAuthAccountProfile(
                str("id"),
                str("mail").ifBlank { str("userPrincipalName") },
                str("displayName")
            )
            SsoProvider.FACEBOOK -> OAuthAccountProfile(str("id"), str("email"), str("name"))
            SsoProvider.THREADS -> {
                val uname = str("username").removePrefix("@")
                OAuthAccountProfile(str("id"), "", if (uname.isNotBlank()) "@$uname" else "")
            }
            SsoProvider.INSTAGRAM -> {
                val uname = str("username").removePrefix("@")
                val display = if (uname.isNotBlank()) "@$uname" else str("name")
                OAuthAccountProfile(str("id"), "", display)
            }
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

data class MicrosoftDeviceCodeChallenge(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresInSeconds: Int = 900,
    val intervalSeconds: Int = 5,
    val message: String = "",
    val error: String = ""
) {
    val isValid: Boolean get() = deviceCode.isNotBlank() && userCode.isNotBlank() && error.isBlank()
}

/**
 * Microsoft Identity Platform OAuth 2.0 Device Authorization Grant (`devicecode`) for seamless
 * sign-in on Android Laptops & desktops without requiring custom redirect URI registration.
 */
object MicrosoftDeviceCodeAuthService {
    const val DEVICE_CODE_ENDPOINT = "https://login.microsoftonline.com/common/oauth2/v2.0/devicecode"
    const val TOKEN_ENDPOINT = "https://login.microsoftonline.com/common/oauth2/v2.0/token"
    const val DEVICE_CODE_GRANT_TYPE = "urn:ietf:params:oauth:grant-type:device_code"

    fun buildDeviceCodeRequestBody(clientId: String): String {
        val scopes = RealOAuthLoginService.scopesFor(SsoProvider.MICROSOFT).joinToString(" ")
        return "client_id=${URLEncoder.encode(clientId.trim(), "UTF-8")}&scope=${URLEncoder.encode(scopes, "UTF-8")}"
    }

    fun parseDeviceCodeResponse(json: String): MicrosoftDeviceCodeChallenge = runCatching {
        val obj = runCatching { JSONObject(json) }.getOrNull()
        fun str(key: String): String {
            val fromObj = obj?.optString(key).orEmpty()
            if (fromObj.isNotBlank()) return fromObj
            return Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""").find(json)?.groupValues?.getOrNull(1).orEmpty()
        }
        fun num(key: String, defaultVal: Int): Int {
            val fromObj = obj?.optInt(key, -1) ?: -1
            if (fromObj > 0) return fromObj
            return Regex(""""$key"\s*:\s*(\d+)""").find(json)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: defaultVal
        }
        val uri = str("verification_uri").ifBlank { str("verification_url") }.ifBlank { "https://microsoft.com/devicelogin" }
        MicrosoftDeviceCodeChallenge(
            deviceCode = str("device_code"),
            userCode = str("user_code"),
            verificationUri = uri,
            expiresInSeconds = num("expires_in", 900),
            intervalSeconds = num("interval", 5),
            message = str("message"),
            error = str("error_description").ifBlank { str("error") }
        )
    }.getOrElse { MicrosoftDeviceCodeChallenge("", "", "", error = "Invalid device code response") }

    fun requestDeviceCode(clientId: String): MicrosoftDeviceCodeChallenge {
        if (clientId.isBlank()) {
            return MicrosoftDeviceCodeChallenge(
                deviceCode = "",
                userCode = "",
                verificationUri = "https://microsoft.com/devicelogin",
                error = "Enter your Microsoft Entra Application (client) ID first"
            )
        }
        return runCatching {
            val response = HttpJson.request(
                url = DEVICE_CODE_ENDPOINT,
                method = "POST",
                body = buildDeviceCodeRequestBody(clientId),
                contentType = "application/x-www-form-urlencoded"
            )
            parseDeviceCodeResponse(response.body)
        }.getOrElse {
            MicrosoftDeviceCodeChallenge("", "", "", error = it.message ?: "Network error requesting Microsoft device code")
        }
    }

    fun pollTokenOnce(clientId: String, deviceCode: String): OAuthTokenResult {
        val body = listOf(
            "grant_type" to DEVICE_CODE_GRANT_TYPE,
            "client_id" to clientId.trim(),
            "device_code" to deviceCode.trim()
        ).joinToString("&") { "${it.first}=${URLEncoder.encode(it.second, "UTF-8")}" }
        return runCatching {
            val response = HttpJson.request(
                url = TOKEN_ENDPOINT,
                method = "POST",
                body = body,
                contentType = "application/x-www-form-urlencoded"
            )
            RealOAuthLoginService.parseTokenResponse(response.body)
        }.getOrElse { OAuthTokenResult(accessToken = "", error = it.message ?: "Network error polling token") }
    }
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
 * Pulls real events from Google Calendar / Google Tasks, Microsoft 365 Graph, and Facebook Graph Events API
 * (including Facebook Pages linked to Instagram & Threads creator accounts) once a real OAuth token exists.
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

    fun fetchMicrosoftCalendarsList(accessToken: String): List<Pair<String, String>> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val url = "https://graph.microsoft.com/v1.0/me/calendars?\$select=id,name,canEdit,isDefaultCalendar&\$top=50"
        val body = HttpJson.request(url, bearerToken = accessToken).body
        parseMicrosoftCalendarsList(body)
    }.getOrDefault(emptyList())

    fun parseMicrosoftCalendarsList(json: String): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val arr = runCatching { JSONObject(json).optJSONArray("value") }.getOrNull()
        if (arr != null && arr.length() > 0) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name", "Calendar")
                if (id.isNotBlank()) result.add(id to name)
            }
            return result
        }
        val slice = extractJsonArraySlice(json, "value")
        if (slice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(slice).forEach { objStr ->
            val id = extractJsonStringField(objStr, "id")
            val name = extractJsonStringField(objStr, "name").ifBlank { "Calendar" }
            if (id.isNotBlank()) result.add(id to name)
        }
        return result
    }

    fun fetchMicrosoftCalendarEvents(accessToken: String, from: LocalDate, days: Long = 90): List<CalendarEvent> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val start = from.atStartOfDay().toString()
        val end = from.plusDays(days).atStartOfDay().toString()
        val headers = mapOf("Prefer" to "outlook.timezone=\"UTC\"")
        val calendars = fetchMicrosoftCalendarsList(accessToken)
        val collected = mutableListOf<CalendarEvent>()

        fun fetchPagedCalendarView(initialUrl: String, calendarName: String) {
            var nextUrl: String? = initialUrl
            var pages = 0
            while (!nextUrl.isNullOrBlank() && pages < 3) {
                val body = HttpJson.request(nextUrl, bearerToken = accessToken, extraHeaders = headers).body
                collected += parseMicrosoftEvents(body, calendarName = calendarName)
                nextUrl = runCatching { JSONObject(body).optString("@odata.nextLink", "") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                pages++
            }
        }

        if (calendars.isNotEmpty()) {
            calendars.forEach { (calId, calName) ->
                val encId = URLEncoder.encode(calId, "UTF-8")
                val url = "https://graph.microsoft.com/v1.0/me/calendars/$encId/calendarView?startDateTime=$start&endDateTime=$end&\$top=250"
                runCatching { fetchPagedCalendarView(url, calName) }
            }
        }
        if (collected.isEmpty()) {
            val fallbackUrl = "https://graph.microsoft.com/v1.0/me/calendarView?startDateTime=$start&endDateTime=$end&\$top=250"
            fetchPagedCalendarView(fallbackUrl, "Outlook Calendar")
        }
        collected.distinctBy { "${it.id}_${it.date}_${it.startTime}" }
    }.getOrDefault(emptyList())

    private fun mapMicrosoftResponseStatus(raw: String): RsvpStatus = when (raw.lowercase()) {
        "accepted", "organizer" -> RsvpStatus.GOING
        "tentativelyaccepted" -> RsvpStatus.MAYBE
        "declined" -> RsvpStatus.DECLINED
        else -> RsvpStatus.INTERESTED
    }

    fun parseMicrosoftEvents(json: String, calendarName: String = ""): List<CalendarEvent> {
        val result = mutableListOf<CalendarEvent>()
        val items = runCatching { JSONObject(json).optJSONArray("value") }.getOrNull()
        if (items != null && items.length() > 0) {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                if (item.optBoolean("isCancelled", false)) continue
                val startRaw = item.optJSONObject("start")?.optString("dateTime").orEmpty()
                val endRaw = item.optJSONObject("end")?.optString("dateTime").orEmpty()
                if (startRaw.isBlank()) continue
                val startUtc = java.time.LocalDateTime.parse(startRaw.take(19)).atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.systemDefault())
                val endUtc = if (endRaw.isBlank()) startUtc.plusHours(1) else
                    java.time.LocalDateTime.parse(endRaw.take(19)).atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.systemDefault())
                val isAllDay = item.optBoolean("isAllDay", false)
                val joinUrl = item.optJSONObject("onlineMeeting")?.optString("joinUrl").orEmpty()
                    .ifBlank { item.optString("onlineMeetingUrl", "") }
                val rsvpRaw = item.optJSONObject("responseStatus")?.optString("response").orEmpty()
                val showAs = item.optString("showAs", "busy").lowercase()
                val sensitivity = item.optString("sensitivity", "normal").lowercase()
                val organizerEmail = item.optJSONObject("organizer")?.optJSONObject("emailAddress")?.optString("address").orEmpty()
                val attendeesArr = item.optJSONArray("attendees")
                val attendees = mutableListOf<String>()
                if (attendeesArr != null) {
                    for (a in 0 until attendeesArr.length()) {
                        val addr = attendeesArr.optJSONObject(a)?.optJSONObject("emailAddress")?.optString("address").orEmpty()
                        if (addr.isNotBlank()) attendees.add(addr)
                    }
                }
                val categoriesArr = item.optJSONArray("categories")
                val categoryTags = mutableListOf("#outlook", "#microsoft365")
                if (joinUrl.isNotBlank()) categoryTags.add("#teams")
                if (categoriesArr != null) {
                    for (c in 0 until categoriesArr.length()) {
                        val cat = categoriesArr.optString(c).trim().lowercase().replace(" ", "-")
                        if (cat.isNotBlank()) categoryTags.add("#$cat")
                    }
                }
                val rawGraphId = item.optString("id")
                result.add(
                    CalendarEvent(
                        id = "msft-live-${rawGraphId.takeLast(44).replace('_', '-')}",
                        title = item.optString("subject", "(No subject)"),
                        description = item.optString("bodyPreview", ""),
                        date = startUtc.toLocalDate(),
                        startTime = if (isAllDay) LocalTime.MIDNIGHT else startUtc.toLocalTime().withSecond(0).withNano(0),
                        endTime = if (isAllDay) LocalTime.of(23, 59) else endUtc.toLocalTime().withSecond(0).withNano(0),
                        isAllDay = isAllDay,
                        location = item.optJSONObject("location")?.optString("displayName").orEmpty(),
                        platform = IntegrationPlatform.MICROSOFT,
                        color = EventColor.MICROSOFT_BLUE,
                        rsvpStatus = mapMicrosoftResponseStatus(rsvpRaw),
                        meetingUrl = joinUrl,
                        socialHandle = organizerEmail.ifBlank { calendarName },
                        attendees = attendees,
                        reminderMinutes = item.optInt("reminderMinutesBeforeStart", 15).coerceAtLeast(0),
                        icalUid = item.optString("iCalUId", rawGraphId),
                        visibility = when (sensitivity) {
                            "private", "confidential" -> EventVisibility.PRIVATE
                            "public" -> EventVisibility.PUBLIC
                            else -> EventVisibility.DEFAULT
                        },
                        availability = if (showAs == "free") EventAvailability.FREE else EventAvailability.BUSY,
                        tags = categoryTags.distinct()
                    )
                )
            }
            return result
        }

        // Pure-JVM fallback when android.jar stub JSONObject is active in unit tests
        val slice = extractJsonArraySlice(json, "value")
        if (slice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(slice).forEach { objStr ->
            if (Regex(""""isCancelled"\s*:\s*true""").containsMatchIn(objStr)) return@forEach
            val startSlice = extractJsonObjectSlice(objStr, "start")
            val endSlice = extractJsonObjectSlice(objStr, "end")
            val locSlice = extractJsonObjectSlice(objStr, "location")
            val meetingSlice = extractJsonObjectSlice(objStr, "onlineMeeting")
            val respSlice = extractJsonObjectSlice(objStr, "responseStatus")
            val startRaw = extractJsonStringField(startSlice, "dateTime")
            if (startRaw.isBlank()) return@forEach
            val endRaw = extractJsonStringField(endSlice, "dateTime")
            val startUtc = java.time.LocalDateTime.parse(startRaw.take(19)).atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.systemDefault())
            val endUtc = if (endRaw.isBlank()) startUtc.plusHours(1) else
                java.time.LocalDateTime.parse(endRaw.take(19)).atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.systemDefault())
            val isAllDay = Regex(""""isAllDay"\s*:\s*true""").containsMatchIn(objStr)
            val topHeader = objStr.replace(startSlice, "").replace(endSlice, "").replace(locSlice, "").replace(meetingSlice, "")
            val rawGraphId = extractJsonStringField(topHeader, "id")
            val joinUrl = extractJsonStringField(meetingSlice, "joinUrl").ifBlank { extractJsonStringField(topHeader, "onlineMeetingUrl") }
            val tags = mutableListOf("#outlook", "#microsoft365").apply { if (joinUrl.isNotBlank()) add("#teams") }
            result.add(
                CalendarEvent(
                    id = "msft-live-${rawGraphId.takeLast(44).replace('_', '-')}",
                    title = extractJsonStringField(topHeader, "subject").ifBlank { "(No subject)" },
                    description = extractJsonStringField(topHeader, "bodyPreview"),
                    date = startUtc.toLocalDate(),
                    startTime = if (isAllDay) LocalTime.MIDNIGHT else startUtc.toLocalTime().withSecond(0).withNano(0),
                    endTime = if (isAllDay) LocalTime.of(23, 59) else endUtc.toLocalTime().withSecond(0).withNano(0),
                    isAllDay = isAllDay,
                    location = extractJsonStringField(locSlice, "displayName"),
                    platform = IntegrationPlatform.MICROSOFT,
                    color = EventColor.MICROSOFT_BLUE,
                    rsvpStatus = mapMicrosoftResponseStatus(extractJsonStringField(respSlice, "response")),
                    meetingUrl = joinUrl,
                    socialHandle = calendarName,
                    icalUid = extractJsonStringField(topHeader, "iCalUId").ifBlank { rawGraphId },
                    tags = tags
                )
            )
        }
        return result
    }

    /** Pulls Microsoft To Do task lists & tasks via Microsoft Graph `/v1.0/me/todo/lists`. */
    fun fetchMicrosoftToDoTasks(accessToken: String, fallbackDate: LocalDate): List<CalendarEvent> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val listsBody = HttpJson.request("https://graph.microsoft.com/v1.0/me/todo/lists?\$top=20", bearerToken = accessToken).body
        val taskLists = parseMicrosoftCalendarsList(listsBody.replace("\"displayName\"", "\"name\""))
        val tasks = mutableListOf<CalendarEvent>()
        taskLists.take(5).forEach { (listId, listName) ->
            val encId = URLEncoder.encode(listId, "UTF-8")
            val body = HttpJson.request(
                "https://graph.microsoft.com/v1.0/me/todo/lists/$encId/tasks?\$top=100",
                bearerToken = accessToken
            ).body
            tasks += parseMicrosoftToDoTasks(body, fallbackDate, listName)
        }
        tasks
    }.getOrDefault(emptyList())

    fun parseMicrosoftToDoTasks(
        json: String,
        fallbackDate: LocalDate,
        listName: String = "Microsoft To Do"
    ): List<CalendarEvent> {
        val result = mutableListOf<CalendarEvent>()
        val items = runCatching { JSONObject(json).optJSONArray("value") }.getOrNull()
        if (items != null && items.length() > 0) {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val title = item.optString("title", "(Untitled task)")
                val notes = item.optJSONObject("body")?.optString("content").orEmpty()
                val dueRaw = item.optJSONObject("dueDateTime")?.optString("dateTime").orEmpty()
                val date = if (dueRaw.length >= 10) runCatching { LocalDate.parse(dueRaw.take(10)) }.getOrDefault(fallbackDate) else fallbackDate
                val importance = item.optString("importance", "normal").lowercase()
                result.add(
                    CalendarEvent(
                        id = "msft-todo-${id.takeLast(36).replace('_', '-')}",
                        title = title,
                        description = notes,
                        date = date,
                        startTime = LocalTime.of(9, 0),
                        endTime = LocalTime.of(9, 30),
                        platform = IntegrationPlatform.TASKS,
                        color = EventColor.MICROSOFT_BLUE,
                        entryType = CreationEntryType.TASK,
                        isCompleted = item.optString("status") == "completed",
                        googleTaskListName = listName,
                        taskPriority = when (importance) {
                            "high" -> TaskPriority.HIGH
                            "low" -> TaskPriority.LOW
                            else -> TaskPriority.NORMAL
                        },
                        socialHandle = listName,
                        tags = listOf("#task", "#microsoft-todo")
                    )
                )
            }
            return result
        }

        val slice = extractJsonArraySlice(json, "value")
        if (slice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(slice).forEach { objStr ->
            val dueSlice = extractJsonObjectSlice(objStr, "dueDateTime")
            val bodySlice = extractJsonObjectSlice(objStr, "body")
            val top = objStr.replace(dueSlice, "").replace(bodySlice, "")
            val id = extractJsonStringField(top, "id")
            val title = extractJsonStringField(top, "title").ifBlank { "(Untitled task)" }
            val dueRaw = extractJsonStringField(dueSlice, "dateTime")
            val date = if (dueRaw.length >= 10) runCatching { LocalDate.parse(dueRaw.take(10)) }.getOrDefault(fallbackDate) else fallbackDate
            val status = extractJsonStringField(top, "status")
            val importance = extractJsonStringField(top, "importance").lowercase()
            result.add(
                CalendarEvent(
                    id = "msft-todo-${id.takeLast(36).replace('_', '-')}",
                    title = title,
                    description = extractJsonStringField(bodySlice, "content"),
                    date = date,
                    startTime = LocalTime.of(9, 0),
                    endTime = LocalTime.of(9, 30),
                    platform = IntegrationPlatform.TASKS,
                    color = EventColor.MICROSOFT_BLUE,
                    entryType = CreationEntryType.TASK,
                    isCompleted = status == "completed",
                    googleTaskListName = listName,
                    taskPriority = if (importance == "high") TaskPriority.HIGH else TaskPriority.NORMAL,
                    socialHandle = listName,
                    tags = listOf("#task", "#microsoft-todo")
                )
            )
        }
        return result
    }

    fun buildMicrosoftGraphEventJson(event: CalendarEvent): String {
        val zone = runCatching { ZoneId.of(event.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val startUtc = event.date.atTime(event.startTime).atZone(zone).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime().withNano(0)
        val endUtc = event.date.atTime(event.endTime).atZone(zone).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime().withNano(0)
        fun esc(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
        val attendeesJson = event.attendees
            .filter { it.contains("@") }
            .joinToString(",") { email ->
                """{"emailAddress":{"address":"${esc(email.trim())}"},"type":"required"}"""
            }
        return if (event.isAllDay) {
            """{"subject":"${esc(event.title)}","body":{"contentType":"text","content":"${esc(event.description)}"},"isAllDay":true,"start":{"dateTime":"${event.date}T00:00:00","timeZone":"UTC"},"end":{"dateTime":"${event.date.plusDays(1)}T00:00:00","timeZone":"UTC"},"location":{"displayName":"${esc(event.location)}"},"reminderMinutesBeforeStart":${event.reminderMinutes},"attendees":[$attendeesJson]}"""
        } else {
            """{"subject":"${esc(event.title)}","body":{"contentType":"text","content":"${esc(event.description)}"},"isAllDay":false,"start":{"dateTime":"$startUtc","timeZone":"UTC"},"end":{"dateTime":"$endUtc","timeZone":"UTC"},"location":{"displayName":"${esc(event.location)}"},"reminderMinutesBeforeStart":${event.reminderMinutes},"attendees":[$attendeesJson]}"""
        }
    }

    /** Pushes a new or updated Microsoft 365 Outlook event to Microsoft Graph `/v1.0/me/events`. */
    fun pushMicrosoftCalendarEventToCloud(accessToken: String, event: CalendarEvent): Boolean = runCatching {
        if (accessToken.isBlank()) return false
        val body = buildMicrosoftGraphEventJson(event)
        val response = HttpJson.request(
            url = "https://graph.microsoft.com/v1.0/me/events",
            method = "POST",
            body = body,
            bearerToken = accessToken
        )
        response.code in 200..299
    }.getOrDefault(false)

    fun deleteMicrosoftCalendarEventInCloud(accessToken: String, eventId: String): Boolean = runCatching {
        if (accessToken.isBlank()) return false
        val cleanId = eventId.removePrefix("msft-live-")
        if (cleanId.isBlank()) return false
        val response = HttpJson.request(
            url = "https://graph.microsoft.com/v1.0/me/events/${URLEncoder.encode(cleanId, "UTF-8")}",
            method = "DELETE",
            bearerToken = accessToken
        )
        response.code in 200..299 || response.code == 404
    }.getOrDefault(false)

    /** Pulls Outlook / Microsoft 365 Contacts via `GET https://graph.microsoft.com/v1.0/me/contacts` (`Contacts.Read`). */
    fun fetchMicrosoftContacts(accessToken: String): List<OutlookContactItem> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val collected = mutableListOf<OutlookContactItem>()
        var nextUrl: String? =
            "https://graph.microsoft.com/v1.0/me/contacts?\$select=id,displayName,emailAddresses,mobilePhone,businessPhones,birthday,companyName,jobTitle&\$top=200"
        var pages = 0
        while (!nextUrl.isNullOrBlank() && pages < 3) {
            val body = HttpJson.request(nextUrl, bearerToken = accessToken).body
            collected += parseMicrosoftContacts(body)
            nextUrl = runCatching { JSONObject(body).optString("@odata.nextLink", "") }.getOrNull()
                ?.takeIf { it.isNotBlank() }
            pages++
        }
        collected.distinctBy { it.id.ifBlank { "${it.displayName}_${it.email}" } }
    }.getOrDefault(emptyList())

    fun parseMicrosoftContacts(json: String): List<OutlookContactItem> {
        val result = mutableListOf<OutlookContactItem>()
        val items = runCatching { JSONObject(json).optJSONArray("value") }.getOrNull()
        if (items != null && items.length() > 0) {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("displayName").trim()
                val emailsArr = obj.optJSONArray("emailAddresses")
                var primaryEmail = ""
                if (emailsArr != null && emailsArr.length() > 0) {
                    primaryEmail = emailsArr.optJSONObject(0)?.optString("address").orEmpty().trim()
                }
                val mobile = obj.optString("mobilePhone").trim()
                val bizPhone = obj.optJSONArray("businessPhones")?.optString(0).orEmpty().trim()
                val phone = mobile.ifBlank { bizPhone }
                val job = obj.optString("jobTitle").trim()
                val company = obj.optString("companyName").trim()
                val jobCompany = listOf(job, company).filter { it.isNotBlank() }.joinToString(" · ")
                val bdayRaw = obj.optString("birthday").trim().take(10)
                if (name.isBlank() && primaryEmail.isBlank()) continue
                result.add(
                    OutlookContactItem(
                        id = id.ifBlank { "ms-contact-$i" },
                        displayName = name.ifBlank { primaryEmail },
                        email = primaryEmail,
                        phone = phone,
                        jobTitleAndCompany = jobCompany,
                        birthdayIso = if (bdayRaw.length == 10 && !bdayRaw.startsWith("0001")) bdayRaw else ""
                    )
                )
            }
            return result
        }

        // Pure-JVM fallback for unit tests
        val slice = extractJsonArraySlice(json, "value")
        if (slice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(slice).forEachIndexed { idx, objStr ->
            val emailsSlice = extractJsonArraySlice(objStr, "emailAddresses")
            val firstEmailObj = extractTopLevelJsonObjects(emailsSlice).firstOrNull().orEmpty()
            val primaryEmail = extractJsonStringField(firstEmailObj, "address")
            val top = objStr.replace(emailsSlice, "")
            val id = extractJsonStringField(top, "id").ifBlank { "ms-contact-$idx" }
            val name = extractJsonStringField(top, "displayName")
            val mobile = extractJsonStringField(top, "mobilePhone")
            val job = extractJsonStringField(top, "jobTitle")
            val company = extractJsonStringField(top, "companyName")
            val jobCompany = listOf(job, company).filter { it.isNotBlank() }.joinToString(" · ")
            val bdayRaw = extractJsonStringField(top, "birthday").take(10)
            if (name.isBlank() && primaryEmail.isBlank()) return@forEachIndexed
            result.add(
                OutlookContactItem(
                    id = id,
                    displayName = name.ifBlank { primaryEmail },
                    email = primaryEmail,
                    phone = mobile,
                    jobTitleAndCompany = jobCompany,
                    birthdayIso = if (bdayRaw.length == 10 && !bdayRaw.startsWith("0001")) bdayRaw else ""
                )
            )
        }
        return result
    }

    /** Converts synced Outlook contacts that have a birthday into yearly recurring Sunrise Birthday events. */
    fun convertOutlookContactsToBirthdayEvents(
        contacts: List<OutlookContactItem>,
        anchorDate: LocalDate
    ): List<CalendarEvent> {
        return contacts.mapNotNull { contact ->
            val raw = contact.birthdayIso.trim()
            if (raw.length < 5) return@mapNotNull null
            val monthDayPart = if (raw.length >= 10) raw.substring(5, 10) else raw.takeLast(5)
            val parts = monthDayPart.split("-")
            if (parts.size != 2) return@mapNotNull null
            val month = parts[0].toIntOrNull()?.takeIf { it in 1..12 } ?: return@mapNotNull null
            val day = parts[1].toIntOrNull()?.takeIf { it in 1..31 } ?: return@mapNotNull null
            val safeDate = runCatching { LocalDate.of(anchorDate.year, month, day) }
                .getOrElse { runCatching { LocalDate.of(anchorDate.year, month, 28) }.getOrNull() }
                ?: return@mapNotNull null
            CalendarEvent(
                id = "msft-bday-${contact.id.takeLast(32).replace('_', '-')}",
                title = "🎂 ${contact.displayName}'s Birthday",
                description = buildString {
                    append("Synced from Outlook Contacts")
                    if (contact.email.isNotBlank()) append(" · ${contact.email}")
                    if (contact.jobTitleAndCompany.isNotBlank()) append(" (${contact.jobTitleAndCompany})")
                },
                date = safeDate,
                startTime = LocalTime.MIDNIGHT,
                endTime = LocalTime.of(23, 59),
                isAllDay = true,
                platform = IntegrationPlatform.BIRTHDAYS,
                color = EventColor.SUNRISE_CORAL,
                recurrence = RecurrenceRule.YEARLY,
                entryType = CreationEntryType.SERIES,
                socialHandle = contact.email.ifBlank { "Outlook Contacts" },
                attendees = listOfNotNull(contact.email.takeIf { it.isNotBlank() }),
                tags = listOf("#birthday", "#outlook-contacts")
            )
        }
    }

    fun buildMicrosoftToDoTaskJson(task: CalendarEvent): String {
        fun esc(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
        val importance = when (task.taskPriority) {
            TaskPriority.HIGH -> "high"
            TaskPriority.LOW -> "low"
            else -> "normal"
        }
        val status = if (task.isCompleted) "completed" else "notStarted"
        return """{"title":"${esc(task.title)}","status":"$status","importance":"$importance","body":{"contentType":"text","content":"${esc(task.description)}"},"dueDateTime":{"dateTime":"${task.date}T09:00:00","timeZone":"UTC"}}"""
    }

    /** Creates a new task in the user's primary Microsoft To Do list (`POST /v1.0/me/todo/lists/{id}/tasks`). */
    fun pushMicrosoftToDoTaskToCloud(accessToken: String, task: CalendarEvent): Boolean = runCatching {
        if (accessToken.isBlank()) return false
        val listsBody = HttpJson.request("https://graph.microsoft.com/v1.0/me/todo/lists?\$top=10", bearerToken = accessToken).body
        val firstListId = parseMicrosoftCalendarsList(listsBody.replace("\"displayName\"", "\"name\""))
            .firstOrNull()?.first ?: return false
        val encList = URLEncoder.encode(firstListId, "UTF-8")
        val response = HttpJson.request(
            url = "https://graph.microsoft.com/v1.0/me/todo/lists/$encList/tasks",
            method = "POST",
            body = buildMicrosoftToDoTaskJson(task),
            bearerToken = accessToken
        )
        response.code in 200..299
    }.getOrDefault(false)

    /**
     * Fetches a live published `.ics` calendar feed over HTTPS (such as Outlook 365 `reachcalendar.ics`,
     * Facebook Events Calendar `facebook.com/events/ical/upcoming`, or Google Calendar `basic.ics`).
     */
    fun fetchLiveIcsSubscriptionEvents(
        icsUrl: String,
        anchorDate: LocalDate,
        defaultTimeZoneId: String = ZoneId.systemDefault().id
    ): List<CalendarEvent> = runCatching {
        val cleanUrl = icsUrl.trim().replaceFirst(Regex("^webcal://", RegexOption.IGNORE_CASE), "https://")
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) return emptyList()
        val response = HttpJson.request(
            url = cleanUrl,
            method = "GET",
            extraHeaders = mapOf("Accept" to "text/calendar, text/plain, */*")
        )
        if (response.code !in 200..299 || !response.body.contains("BEGIN:VCALENDAR")) return emptyList()
        val parsed = ICalParserAndExporter.parseIcsContent(response.body, anchorDate, defaultTimeZoneId)
        val lower = cleanUrl.lowercase()
        val isFacebookFeed = "facebook.com" in lower || "fb.com" in lower || "fbcdn.net" in lower
        val isMicrosoftFeed = "outlook." in lower || "office365." in lower || "microsoft." in lower || "live.com" in lower
        val isGoogleFeed = "google.com" in lower
        parsed.map { evt ->
            when {
                isFacebookFeed -> {
                    val isBday = evt.title.contains("birthday", ignoreCase = true)
                    evt.copy(
                        id = "fb-ical-${evt.icalUid.ifBlank { evt.id }.takeLast(40).replace(Regex("[^a-zA-Z0-9-]"), "-")}",
                        platform = if (isBday) IntegrationPlatform.BIRTHDAYS else IntegrationPlatform.FACEBOOK,
                        color = if (isBday) EventColor.SUNRISE_CORAL else EventColor.FACEBOOK_BLUE,
                        socialHandle = "Facebook Events Calendar",
                        tags = (evt.tags + listOf("#facebook", "#facebook-events", "#ics-sync")).distinct()
                    )
                }
                isMicrosoftFeed -> evt.copy(
                    platform = IntegrationPlatform.MICROSOFT,
                    color = EventColor.MICROSOFT_BLUE,
                    socialHandle = "Microsoft 365 ICS Feed",
                    tags = (evt.tags + listOf("#outlook", "#microsoft365", "#ics-sync")).distinct()
                )
                isGoogleFeed -> evt.copy(
                    platform = IntegrationPlatform.GOOGLE_CALENDAR,
                    color = EventColor.GOOGLE_BLUE,
                    socialHandle = "Google Calendar ICS Feed",
                    tags = (evt.tags + listOf("#google", "#ics-sync")).distinct()
                )
                else -> evt
            }
        }
    }.getOrDefault(emptyList())

    private fun parseRfc3339(value: String): ZonedDateTime =
        OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())

    /**
     * Normalizes Facebook Graph API timestamps (e.g. `2026-11-25T19:00:00-0500` -> `2026-11-25T19:00:00-05:00`)
     * into a local [ZonedDateTime]. Also supports date-only strings (`2026-11-25`).
     */
    fun parseFacebookTimestamp(value: String): Pair<ZonedDateTime, Boolean>? {
        val raw = value.trim()
        if (raw.isBlank()) return null
        if (raw.length == 10 && raw[4] == '-' && raw[7] == '-') {
            val date = runCatching { LocalDate.parse(raw) }.getOrNull() ?: return null
            return date.atStartOfDay(ZoneId.systemDefault()) to true
        }
        val normalized = raw.replace(Regex("([+-]\\d{2})(\\d{2})$"), "$1:$2")
        val zdt = runCatching {
            OffsetDateTime.parse(normalized).atZoneSameInstant(ZoneId.systemDefault())
        }.getOrElse {
            runCatching {
                java.time.LocalDateTime.parse(raw.take(19)).atZone(ZoneId.systemDefault())
            }.getOrNull()
        } ?: return null
        return zdt to false
    }

    fun buildFacebookEventsUrl(from: LocalDate): String {
        val sinceEpoch = from.atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
        val fields = URLEncoder.encode(
            "id,name,description,start_time,end_time,place,rsvp_status,is_online,ticket_uri,owner",
            "UTF-8"
        )
        return "https://graph.facebook.com/v19.0/me/events?fields=$fields&since=$sinceEpoch&limit=100"
    }

    fun buildFacebookPageEventsUrl(): String {
        val fields = URLEncoder.encode(
            "id,name,instagram_business_account{id,username,name},events.limit(25){id,name,description,start_time,end_time,place,rsvp_status,is_online,ticket_uri,owner}",
            "UTF-8"
        )
        return "https://graph.facebook.com/v19.0/me/accounts?fields=$fields"
    }

    /** Fetches upcoming events from the Facebook Graph `/me/events` API. */
    fun fetchFacebookEvents(accessToken: String, from: LocalDate): List<CalendarEvent> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val body = HttpJson.request(buildFacebookEventsUrl(from), bearerToken = accessToken).body
        parseFacebookEvents(body)
    }.getOrDefault(emptyList())

    /**
     * Fetches events hosted by managed Facebook Pages, including Pages linked to Instagram Business
     * and Threads creator accounts (`/me/accounts?fields=...,instagram_business_account,events`).
     */
    fun fetchFacebookPageAndInstagramEvents(accessToken: String): List<CalendarEvent> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val body = HttpJson.request(buildFacebookPageEventsUrl(), bearerToken = accessToken).body
        parseFacebookPageAndInstagramEvents(body)
    }.getOrDefault(emptyList())

    /** Combines Facebook User Events + linked Facebook Page / Instagram / Threads Events, deduplicated by ID. */
    fun fetchFacebookAndMetaEvents(accessToken: String, from: LocalDate): List<CalendarEvent> {
        val userEvents = fetchFacebookEvents(accessToken, from)
        val pageEvents = fetchFacebookPageAndInstagramEvents(accessToken)
        return (userEvents + pageEvents).distinctBy { it.id }
    }

    /**
     * Fetches the authenticated user's Threads posts via Threads Graph API (`GET /v1.0/me/threads`)
     * and converts event/meetup/live announcements (or posts containing Google Maps / event links)
     * into [IntegrationPlatform.THREADS] calendar events.
     */
    fun fetchThreadsScheduledEvents(accessToken: String, anchorDate: LocalDate): List<CalendarEvent> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val fields = URLEncoder.encode("id,text,timestamp,permalink,username", "UTF-8")
        val body = HttpJson.request(
            url = "https://graph.threads.net/v1.0/me/threads?fields=$fields&limit=25",
            bearerToken = accessToken
        ).body
        parseThreadsPostsAsEvents(body, anchorDate)
    }.getOrDefault(emptyList())

    fun parseThreadsPostsAsEvents(json: String, anchorDate: LocalDate): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()
        val keywords = listOf("event", "live", "meetup", "ama", "workshop", "stream", "hangout", "rsvp", "maps.google", "maps.app.goo.gl", "google.com/maps", "#event", "#live")

        fun buildFromFields(id: String, text: String, timestamp: String, permalink: String, username: String): CalendarEvent? {
            val cleanText = text.trim()
            if (cleanText.isBlank()) return null
            val lower = cleanText.lowercase()
            if (keywords.none { it in lower }) return null

            val parsedTs = parseFacebookTimestamp(timestamp)
            val date = parsedTs?.first?.toLocalDate() ?: anchorDate
            val startTime = parsedTs?.first?.toLocalTime()?.withSecond(0)?.withNano(0) ?: LocalTime.of(18, 0)
            val endTime = startTime.plusHours(1).let { if (it.isBefore(startTime)) LocalTime.of(23, 59) else it }
            val firstLine = cleanText.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            val title = firstLine.take(72).ifBlank { "Threads Live Event" }
            val mapsUrl = Regex("""https?://(?:www\.|m\.)?(?:google\.[a-z.]+/maps[^\s<>")']*|maps\.google\.[a-z.]+/[^\s<>")']*|maps\.app\.goo\.gl/[^\s<>")']*|goo\.gl/maps/[^\s<>")']*)""", RegexOption.IGNORE_CASE)
                .find(cleanText)?.value.orEmpty()
            val handle = username.trim().let { if (it.isBlank()) "@threads" else if (it.startsWith("@")) it else "@$it" }

            return CalendarEvent(
                id = "threads-live-${id.ifBlank { title.hashCode().toString() }}",
                title = title,
                description = cleanText,
                date = date,
                startTime = startTime,
                endTime = endTime,
                location = mapsUrl.ifBlank { "Threads Live ($handle)" },
                platform = IntegrationPlatform.THREADS,
                color = EventColor.THREADS_VIOLET,
                rsvpStatus = RsvpStatus.GOING,
                socialHandle = handle,
                meetingUrl = permalink.ifBlank { "https://www.threads.net/$handle" },
                tags = listOf("#threads", "#social-event")
            )
        }

        val items = runCatching { JSONObject(json).optJSONArray("data") }.getOrNull()
        if (items != null && items.length() > 0) {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                buildFromFields(
                    id = obj.optString("id"),
                    text = obj.optString("text"),
                    timestamp = obj.optString("timestamp"),
                    permalink = obj.optString("permalink"),
                    username = obj.optString("username")
                )?.let { events.add(it) }
            }
            return events.distinctBy { it.id }
        }

        // Pure-JVM fallback for unit tests
        val slice = extractJsonArraySlice(json, "data")
        if (slice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(slice).forEach { objStr ->
            buildFromFields(
                id = extractJsonStringField(objStr, "id"),
                text = extractJsonStringField(objStr, "text"),
                timestamp = extractJsonStringField(objStr, "timestamp"),
                permalink = extractJsonStringField(objStr, "permalink"),
                username = extractJsonStringField(objStr, "username")
            )?.let { events.add(it) }
        }
        return events.distinctBy { it.id }
    }

    /**
     * Fetches the authenticated user's Instagram media via Instagram Graph API (`GET /v21.0/me/media`)
     * and converts event/concert/live/meetup/pop-up captions (including natural-language dates & Google Maps links)
     * into Sunrise calendar events.
     */
    fun fetchInstagramMediaEvents(accessToken: String, anchorDate: LocalDate): List<CalendarEvent> = runCatching {
        if (accessToken.isBlank()) return emptyList()
        val fields = URLEncoder.encode("id,caption,timestamp,permalink,username,media_type", "UTF-8")
        val body = HttpJson.request(
            url = "https://graph.instagram.com/v21.0/me/media?fields=$fields&limit=25",
            bearerToken = accessToken
        ).body
        parseInstagramMediaAsEvents(body, anchorDate)
    }.getOrDefault(emptyList())

    fun parseInstagramMediaAsEvents(json: String, anchorDate: LocalDate): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()
        val keywords = listOf(
            "event", "live", "meetup", "ama", "workshop", "concert", "show", "pop-up", "popup",
            "launch", "rsvp", "tickets", "join us", "save the date", "maps.google",
            "maps.app.goo.gl", "google.com/maps", "#event", "#live", "#meetup"
        )

        fun extractMentionedDate(text: String, fallback: LocalDate): LocalDate {
            val iso = Regex("""\b(20\d{2}-\d{2}-\d{2})\b""").find(text)?.groupValues?.getOrNull(1)
            if (iso != null) {
                runCatching { LocalDate.parse(iso) }.getOrNull()?.let { return it }
            }
            val months = mapOf(
                "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
                "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12
            )
            val lower = text.lowercase()
            for ((abbr, monthNum) in months) {
                val m = Regex("""\b$abbr[a-z]*\.?\s+(\d{1,2})\b""").find(lower)
                if (m != null) {
                    val day = m.groupValues[1].toIntOrNull() ?: continue
                    val candidate = runCatching { LocalDate.of(fallback.year, monthNum, day) }.getOrNull() ?: continue
                    return if (candidate.isBefore(fallback.minusDays(30))) candidate.plusYears(1) else candidate
                }
            }
            return fallback
        }

        fun extractMentionedTime(text: String, fallback: LocalTime): LocalTime {
            val m12 = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE).find(text)
            if (m12 != null) {
                var hr = m12.groupValues[1].toIntOrNull() ?: return fallback
                val min = m12.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
                val ampm = m12.groupValues[3].lowercase()
                if (ampm == "pm" && hr in 1..11) hr += 12
                if (ampm == "am" && hr == 12) hr = 0
                if (hr in 0..23) return LocalTime.of(hr, min)
            }
            return fallback
        }

        fun buildFromFields(id: String, caption: String, timestamp: String, permalink: String, username: String): CalendarEvent? {
            val cleanCaption = caption.trim()
            if (cleanCaption.isBlank()) return null
            val lower = cleanCaption.lowercase()
            if (keywords.none { it in lower }) return null

            val parsedTs = parseFacebookTimestamp(timestamp)
            val fallbackDate = parsedTs?.first?.toLocalDate() ?: anchorDate
            val date = extractMentionedDate(cleanCaption, fallbackDate)
            val fallbackTime = parsedTs?.first?.toLocalTime()?.withSecond(0)?.withNano(0) ?: LocalTime.of(19, 0)
            val startTime = extractMentionedTime(cleanCaption, fallbackTime)
            val endTime = startTime.plusHours(2).let { if (it.isBefore(startTime)) LocalTime.of(23, 59) else it }
            val firstLine = cleanCaption.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            val title = firstLine.take(72).ifBlank { "Instagram Live Event" }
            val mapsUrl = Regex("""https?://(?:www\.|m\.)?(?:google\.[a-z.]+/maps[^\s<>")']*|maps\.google\.[a-z.]+/[^\s<>")']*|maps\.app\.goo\.gl/[^\s<>")']*|goo\.gl/maps/[^\s<>")']*)""", RegexOption.IGNORE_CASE)
                .find(cleanCaption)?.value.orEmpty()
            val handle = username.trim().let { if (it.isBlank()) "@instagram" else if (it.startsWith("@")) it else "@$it" }

            return CalendarEvent(
                id = "ig-live-${id.ifBlank { title.hashCode().toString() }}",
                title = title,
                description = cleanCaption,
                date = date,
                startTime = startTime,
                endTime = endTime,
                location = mapsUrl.ifBlank { "Instagram ($handle)" },
                platform = IntegrationPlatform.THREADS,
                color = EventColor.ROSE_BERRY,
                rsvpStatus = RsvpStatus.GOING,
                socialHandle = handle,
                meetingUrl = permalink.ifBlank { "https://www.instagram.com/${handle.removePrefix("@")}/" },
                tags = listOf("#instagram", "#social-event")
            )
        }

        val items = runCatching { JSONObject(json).optJSONArray("data") }.getOrNull()
        if (items != null && items.length() > 0) {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                buildFromFields(
                    id = obj.optString("id"),
                    caption = obj.optString("caption"),
                    timestamp = obj.optString("timestamp"),
                    permalink = obj.optString("permalink"),
                    username = obj.optString("username")
                )?.let { events.add(it) }
            }
            return events.distinctBy { it.id }
        }

        // Pure-JVM fallback for unit tests
        val slice = extractJsonArraySlice(json, "data")
        if (slice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(slice).forEach { objStr ->
            buildFromFields(
                id = extractJsonStringField(objStr, "id"),
                caption = extractJsonStringField(objStr, "caption"),
                timestamp = extractJsonStringField(objStr, "timestamp"),
                permalink = extractJsonStringField(objStr, "permalink"),
                username = extractJsonStringField(objStr, "username")
            )?.let { events.add(it) }
        }
        return events.distinctBy { it.id }
    }

    private fun mapFacebookRsvpStatus(raw: String): RsvpStatus = when (raw.lowercase()) {
        "attending" -> RsvpStatus.GOING
        "interested" -> RsvpStatus.INTERESTED
        "unsure", "maybe" -> RsvpStatus.MAYBE
        "declined" -> RsvpStatus.DECLINED
        else -> RsvpStatus.INTERESTED
    }

    private fun extractTopLevelJsonObjects(arrayContent: String): List<String> {
        val objects = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var startIdx = -1
        for (i in arrayContent.indices) {
            val ch = arrayContent[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') {
                    if (depth == 0) startIdx = i
                    depth++
                } else if (ch == '}') {
                    depth--
                    if (depth == 0 && startIdx >= 0) {
                        objects.add(arrayContent.substring(startIdx, i + 1))
                        startIdx = -1
                    }
                }
            }
        }
        return objects
    }

    private fun extractJsonArraySlice(json: String, key: String): String {
        val keyMatch = Regex(""""$key"\s*:\s*\[""").find(json) ?: return ""
        var depth = 1
        var inString = false
        var escaped = false
        val start = keyMatch.range.last + 1
        for (i in start until json.length) {
            val ch = json[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '[') depth++
                else if (ch == ']') {
                    depth--
                    if (depth == 0) return json.substring(start, i)
                }
            }
        }
        return ""
    }

    private fun extractJsonObjectSlice(json: String, key: String): String {
        val keyMatch = Regex(""""$key"\s*:\s*\{""").find(json) ?: return ""
        var depth = 1
        var inString = false
        var escaped = false
        val start = keyMatch.range.last
        for (i in (start + 1) until json.length) {
            val ch = json[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') depth++
                else if (ch == '}') {
                    depth--
                    if (depth == 0) return json.substring(start, i + 1)
                }
            }
        }
        return ""
    }

    private fun extractJsonStringField(json: String, key: String): String {
        val match = Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""").find(json) ?: return ""
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\n", "\n")
            .replace("\\/", "/")
    }

    private fun parseSingleFacebookEventFromFields(
        rawId: String,
        name: String,
        description: String,
        startRaw: String,
        endRaw: String,
        placeName: String,
        placeCity: String,
        rsvpRaw: String,
        ticketUri: String,
        ownerName: String,
        linkedSocialHandle: String,
        extraTags: List<String>
    ): CalendarEvent? {
        if (rawId.isBlank() || name.isBlank()) return null
        val (startZdt, isAllDay) = parseFacebookTimestamp(startRaw) ?: return null
        val endZdt = parseFacebookTimestamp(endRaw)?.first ?: startZdt.plusHours(2)
        val location = listOf(placeName, placeCity).filter { it.isNotBlank() }.joinToString(", ")
        val eventLink = ticketUri.ifBlank { "https://www.facebook.com/events/$rawId" }
        val handle = linkedSocialHandle.ifBlank { ownerName }.ifBlank { "Facebook Events" }
        val startTime = if (isAllDay) LocalTime.MIDNIGHT else startZdt.toLocalTime().withSecond(0).withNano(0)
        val rawEndTime = if (isAllDay) LocalTime.of(23, 59) else endZdt.toLocalTime().withSecond(0).withNano(0)
        val safeEndTime = if (rawEndTime.isBefore(startTime)) LocalTime.of(23, 59) else rawEndTime
        val isMetaSocial = extraTags.any { it.contains("instagram") || it.contains("threads") }
        return CalendarEvent(
            id = "fb-live-${rawId.replace('_', '-')}",
            title = name,
            description = description,
            date = startZdt.toLocalDate(),
            startTime = startTime,
            endTime = safeEndTime,
            isAllDay = isAllDay,
            location = location,
            platform = if (isMetaSocial) IntegrationPlatform.THREADS else IntegrationPlatform.FACEBOOK,
            color = if (isMetaSocial) EventColor.THREADS_VIOLET else EventColor.FACEBOOK_BLUE,
            meetingUrl = eventLink,
            socialHandle = handle,
            rsvpStatus = mapFacebookRsvpStatus(rsvpRaw),
            tags = (listOf("#facebook", "#meta-events") + extraTags).distinct()
        )
    }

    /**
     * Parses a Facebook Graph Events API payload (`{"data": [ { "id": ..., "name": ..., "start_time": ... } ]}`).
     */
    fun parseFacebookEvents(
        json: String,
        linkedSocialHandle: String = "",
        extraTags: List<String> = emptyList()
    ): List<CalendarEvent> {
        val result = mutableListOf<CalendarEvent>()
        val dataArray = runCatching { JSONObject(json).optJSONArray("data") }.getOrNull()
        if (dataArray != null && dataArray.length() > 0) {
            for (i in 0 until dataArray.length()) {
                val item = dataArray.optJSONObject(i) ?: continue
                val placeObj = item.optJSONObject("place")
                val placeLoc = placeObj?.optJSONObject("location")
                val parsed = parseSingleFacebookEventFromFields(
                    rawId = item.optString("id"),
                    name = item.optString("name"),
                    description = item.optString("description"),
                    startRaw = item.optString("start_time"),
                    endRaw = item.optString("end_time"),
                    placeName = placeObj?.optString("name").orEmpty(),
                    placeCity = placeLoc?.optString("city").orEmpty(),
                    rsvpRaw = item.optString("rsvp_status"),
                    ticketUri = item.optString("ticket_uri"),
                    ownerName = item.optJSONObject("owner")?.optString("name").orEmpty(),
                    linkedSocialHandle = linkedSocialHandle,
                    extraTags = extraTags
                )
                if (parsed != null) result.add(parsed)
            }
            return result
        }

        // Pure-JVM fallback when android.jar stub JSONObject is active in unit tests
        val arraySlice = extractJsonArraySlice(json, "data")
        if (arraySlice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(arraySlice).forEach { objStr ->
            val eventsSlice = extractJsonObjectSlice(objStr, "events")
            if (eventsSlice.isNotBlank()) return@forEach
            val placeSlice = extractJsonObjectSlice(objStr, "place")
            val ownerSlice = extractJsonObjectSlice(objStr, "owner")
            val locSlice = extractJsonObjectSlice(placeSlice, "location")
            val topLevelWithoutNested = objStr
                .replace(placeSlice, "")
                .replace(ownerSlice, "")
            val parsed = parseSingleFacebookEventFromFields(
                rawId = extractJsonStringField(topLevelWithoutNested, "id"),
                name = extractJsonStringField(topLevelWithoutNested, "name"),
                description = extractJsonStringField(topLevelWithoutNested, "description"),
                startRaw = extractJsonStringField(topLevelWithoutNested, "start_time"),
                endRaw = extractJsonStringField(topLevelWithoutNested, "end_time"),
                placeName = extractJsonStringField(placeSlice.replace(locSlice, ""), "name"),
                placeCity = extractJsonStringField(locSlice, "city"),
                rsvpRaw = extractJsonStringField(topLevelWithoutNested, "rsvp_status"),
                ticketUri = extractJsonStringField(topLevelWithoutNested, "ticket_uri"),
                ownerName = extractJsonStringField(ownerSlice, "name"),
                linkedSocialHandle = linkedSocialHandle,
                extraTags = extraTags
            )
            if (parsed != null) result.add(parsed)
        }
        return result
    }

    /**
     * Parses `/me/accounts?fields=id,name,instagram_business_account{id,username,name},events{...}`
     * to link Facebook Page events and connected Instagram / Threads creator events into Sunrise.
     */
    fun parseFacebookPageAndInstagramEvents(json: String): List<CalendarEvent> {
        val result = mutableListOf<CalendarEvent>()
        val pagesArray = runCatching { JSONObject(json).optJSONArray("data") }.getOrNull()
        if (pagesArray != null && pagesArray.length() > 0) {
            for (i in 0 until pagesArray.length()) {
                val page = pagesArray.optJSONObject(i) ?: continue
                val pageName = page.optString("name")
                val igObj = page.optJSONObject("instagram_business_account")
                val igUsername = igObj?.optString("username").orEmpty()
                val handle = if (igUsername.isNotBlank()) "@${igUsername.removePrefix("@")}" else pageName
                val extraTags = if (igUsername.isNotBlank()) listOf("#instagram", "#threads") else emptyList()
                val eventsObj = page.optJSONObject("events") ?: continue
                result += parseFacebookEvents(
                    json = eventsObj.toString(),
                    linkedSocialHandle = handle,
                    extraTags = extraTags
                )
            }
            return result.distinctBy { it.id }
        }

        val pagesSlice = extractJsonArraySlice(json, "data")
        if (pagesSlice.isBlank()) return emptyList()
        extractTopLevelJsonObjects(pagesSlice).forEach { pageStr ->
            val igSlice = extractJsonObjectSlice(pageStr, "instagram_business_account")
            val eventsSlice = extractJsonObjectSlice(pageStr, "events")
            if (eventsSlice.isBlank()) return@forEach
            val pageHeader = pageStr.replace(igSlice, "").replace(eventsSlice, "")
            val pageName = extractJsonStringField(pageHeader, "name")
            val igUsername = extractJsonStringField(igSlice, "username")
            val handle = if (igUsername.isNotBlank()) "@${igUsername.removePrefix("@")}" else pageName
            val extraTags = if (igUsername.isNotBlank()) listOf("#instagram", "#threads") else emptyList()
            result += parseFacebookEvents(
                json = eventsSlice,
                linkedSocialHandle = handle,
                extraTags = extraTags
            )
        }
        return result.distinctBy { it.id }
    }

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

    fun hasNotificationPermission(context: Context): Boolean = runCatching {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
    }.getOrDefault(true)

    fun resolvePlatformAndColor(
        accountName: String,
        accountType: String,
        calendarDisplayName: String = ""
    ): Pair<IntegrationPlatform, EventColor> {
        val lowerAccount = accountName.lowercase()
        val lowerType = accountType.lowercase()
        val lowerName = calendarDisplayName.lowercase()
        return when {
            "birthday" in lowerName -> IntegrationPlatform.BIRTHDAYS to EventColor.ROSE_BERRY
            "microsoft" in lowerType || "exchange" in lowerType ||
                lowerAccount.endsWith("@outlook.com") || lowerAccount.endsWith("@hotmail.com") ||
                lowerAccount.endsWith("@live.com") ->
                IntegrationPlatform.MICROSOFT to EventColor.MICROSOFT_BLUE
            "facebook" in lowerType || "facebook" in lowerName ->
                IntegrationPlatform.FACEBOOK to EventColor.FACEBOOK_BLUE
            else -> IntegrationPlatform.GOOGLE_CALENDAR to EventColor.GOOGLE_BLUE
        }
    }

    /** Discovers all calendars registered in Android's system CalendarContract (Google, Outlook/Exchange, Samsung, local). */
    fun queryDeviceCalendars(
        context: Context,
        disabledIds: Set<Long> = emptySet()
    ): List<DeviceCalendarInfo> = runCatching {
        if (!hasCalendarPermissions(context)) return emptyList()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR
        )
        val calendars = mutableListOf<DeviceCalendarInfo>()
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            null,
            null,
            "${CalendarContract.Calendars.ACCOUNT_NAME} ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val accName = cursor.getString(1).orEmpty().ifBlank { "Device Calendar" }
                val accType = cursor.getString(2).orEmpty().ifBlank { "LOCAL" }
                val dispName = cursor.getString(3).orEmpty().ifBlank { accName }
                val rawColor = if (!cursor.isNull(4)) cursor.getInt(4) else 0xFF4285F4.toInt()
                val argbLong = (rawColor.toLong() and 0xFFFFFFFFL) or 0xFF000000L
                calendars.add(
                    DeviceCalendarInfo(
                        calendarId = id,
                        accountName = accName,
                        accountType = accType,
                        displayName = dispName,
                        colorHex = argbLong,
                        isEnabled = id !in disabledIds
                    )
                )
            }
        }
        calendars
    }.getOrDefault(emptyList())

    fun queryDeviceCalendarEvents(
        context: Context,
        fromDate: LocalDate,
        days: Long = 60,
        disabledCalendarIds: Set<Long> = emptySet()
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
            CalendarContract.Events.ACCOUNT_NAME,
            CalendarContract.Events.ACCOUNT_TYPE,
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events.CALENDAR_DISPLAY_NAME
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
                val accountName = cursor.getString(7).orEmpty().ifBlank { "Device Calendar" }
                val accountType = cursor.getString(8).orEmpty()
                val calendarId = if (!cursor.isNull(9)) cursor.getLong(9) else 0L
                val calendarName = cursor.getString(10).orEmpty()
                if (calendarId in disabledCalendarIds) continue

                val (platform, eventColor) = resolvePlatformAndColor(accountName, accountType, calendarName)
                val startZdt = Instant.ofEpochMilli(dtStart).atZone(zone)
                val endZdt = Instant.ofEpochMilli(dtEnd).atZone(zone)
                events.add(
                    CalendarEvent(
                        id = "android-cal-$calendarId-$id",
                        title = title,
                        description = desc,
                        date = startZdt.toLocalDate(),
                        startTime = if (allDay) LocalTime.MIDNIGHT else startZdt.toLocalTime().withSecond(0).withNano(0),
                        endTime = if (allDay) LocalTime.of(23, 59) else endZdt.toLocalTime().withSecond(0).withNano(0),
                        isAllDay = allDay,
                        location = location,
                        platform = platform,
                        color = eventColor,
                        socialHandle = calendarName.ifBlank { accountName },
                        tags = listOf("#device-sync")
                    )
                )
            }
        }
        events
    }.getOrDefault(emptyList())

    fun queryDeviceGoogleCalendarEvents(
        context: Context,
        fromDate: LocalDate,
        days: Long = 30
    ): List<CalendarEvent> = queryDeviceCalendarEvents(context, fromDate, days)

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

    fun hasContactsPermission(context: Context): Boolean = runCatching {
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    /**
     * Queries contacts synced to Android's system `ContactsContract` (including Outlook, Exchange,
     * and Google contacts on this device) along with any birthday dates.
     */
    fun queryDeviceOutlookAndSystemContacts(context: Context): List<OutlookContactItem> = runCatching {
        if (!hasContactsPermission(context)) return emptyList()
        val birthdayByContactId = mutableMapOf<Long, String>()
        val bdayProjection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.CommonDataKinds.Event.START_DATE
        )
        val bdaySelection = "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?"
        val bdayArgs = arrayOf(
            ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
        )
        context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            bdayProjection,
            bdaySelection,
            bdayArgs,
            null
        )?.use { bCursor ->
            while (bCursor.moveToNext()) {
                val cid = bCursor.getLong(0)
                val bday = bCursor.getString(1).orEmpty().trim()
                if (bday.isNotBlank()) birthdayByContactId[cid] = bday
            }
        }

        val emailProjection = arrayOf(
            ContactsContract.CommonDataKinds.Email.CONTACT_ID,
            ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Email.ADDRESS
        )
        val contacts = mutableListOf<OutlookContactItem>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            emailProjection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY} ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val cid = cursor.getLong(0)
                val name = cursor.getString(1).orEmpty().trim()
                val email = cursor.getString(2).orEmpty().trim()
                if (name.isBlank() && email.isBlank()) continue
                contacts.add(
                    OutlookContactItem(
                        id = "device-contact-$cid",
                        displayName = name.ifBlank { email },
                        email = email,
                        jobTitleAndCompany = "Device Synced Contact",
                        birthdayIso = birthdayByContactId[cid].orEmpty()
                    )
                )
            }
        }
        contacts.distinctBy { "${it.displayName.lowercase()}_${it.email.lowercase()}" }
    }.getOrDefault(emptyList())
}

/**
 * Extracts Facebook Events Calendar `.ics` export links and structured event items from an authenticated
 * in-app Facebook Events Calendar (`facebook.com/events/calendar`) session.
 */
object FacebookEventsCalendarExtractor {
    const val FACEBOOK_EVENTS_CALENDAR_URL = "https://www.facebook.com/events/calendar"
    const val FACEBOOK_MOBILE_EVENTS_URL = "https://m.facebook.com/events"

    data class ExtractedFacebookCalendarPayload(
        val profileName: String,
        val icsSubscriptionUrls: List<String>,
        val extractedEvents: List<CalendarEvent>
    )

    /** JavaScript snippet evaluated inside the authenticated in-app Facebook Events Calendar WebView. */
    val DOM_EXTRACTION_JAVASCRIPT: String = """
        (function() {
            var icsUrls = [];
            var anchors = document.querySelectorAll('a[href]');
            for (var i = 0; i < anchors.length; i++) {
                var h = anchors[i].getAttribute('href') || '';
                if (h.indexOf('/events/ical/') !== -1 || h.indexOf('/ical/u.php') !== -1 || h.indexOf('webcal://') === 0) {
                    if (h.indexOf('/') === 0) h = 'https://www.facebook.com' + h;
                    icsUrls.push(h);
                }
            }
            var html = document.documentElement ? document.documentElement.innerHTML : '';
            var icalRegex = /(?:webcal|https):\/\/(?:www\.)?facebook\.com\/(?:events\/ical\/upcoming|ical\/u\.php)[^"'\s<>\\]+/gi;
            var m;
            while ((m = icalRegex.exec(html)) !== null) {
                icsUrls.push(m[0].replace(/&amp;/g, '&'));
            }
            var events = [];
            var ldScripts = document.querySelectorAll('script[type="application/ld+json"]');
            for (var j = 0; j < ldScripts.length; j++) {
                try {
                    var parsed = JSON.parse(ldScripts[j].textContent || '{}');
                    var arr = Array.isArray(parsed) ? parsed : [parsed];
                    for (var k = 0; k < arr.length; k++) {
                        var it = arr[k];
                        if (it && (it['@type'] === 'Event' || it['@type'] === 'SocialEvent') && it.name && it.startDate) {
                            events.push({
                                id: String(it.url || it.name).replace(/[^a-zA-Z0-9]/g, '').slice(-28),
                                title: String(it.name),
                                startIso: String(it.startDate),
                                endIso: String(it.endDate || ''),
                                location: (it.location && it.location.name) ? String(it.location.name) : '',
                                url: String(it.url || ''),
                                rsvp: 'GOING'
                            });
                        }
                    }
                } catch (e) {}
            }
            var eventLinks = document.querySelectorAll('a[href*="/events/"]');
            for (var eIdx = 0; eIdx < eventLinks.length && events.length < 60; eIdx++) {
                var el = eventLinks[eIdx];
                var href = el.getAttribute('href') || '';
                var idMatch = href.match(/\/events\/(\d{6,25})/);
                if (!idMatch) continue;
                var evId = idMatch[1];
                var text = (el.innerText || el.textContent || '').trim();
                if (!text || text.length < 3 || text.toLowerCase() === 'events') continue;
                var lines = text.split('\n').map(function(s){ return s.trim(); }).filter(Boolean);
                var titleCandidate = lines.length > 1 ? lines[lines.length - 1] : lines[0];
                if (titleCandidate.length > 2) {
                    events.push({
                        id: evId,
                        title: titleCandidate.slice(0, 120),
                        startIso: lines.length > 1 ? lines[0] : '',
                        endIso: '',
                        location: lines.length > 2 ? lines[1] : '',
                        url: 'https://www.facebook.com/events/' + evId,
                        rsvp: text.toLowerCase().indexOf('interested') !== -1 ? 'INTERESTED' : 'GOING'
                    });
                }
            }
            var profile = '';
            var titleTag = document.title || '';
            var ariaProfile = document.querySelector('[aria-label*="Account"], [aria-label*="Profile"]');
            if (ariaProfile && ariaProfile.getAttribute('aria-label')) {
                profile = ariaProfile.getAttribute('aria-label');
            }
            return JSON.stringify({
                profileName: profile || titleTag || 'Facebook Account',
                icsUrls: icsUrls,
                events: events
            });
        })();
    """.trimIndent()

    /** Extracts `webcal://` or `https://...facebook.com/...ical...` URLs from raw HTML or text. */
    fun extractFacebookIcsUrlsFromHtml(htmlOrText: String): List<String> {
        val unescaped = htmlOrText
            .replace("\\/", "/")
            .replace("&amp;", "&")
        val regex = Regex("""(?:webcal|https)://(?:www\.|m\.)?facebook\.com/(?:events/ical/[^\s"'<>\\]+|ical/u\.php\?[^\s"'<>\\]+)""", RegexOption.IGNORE_CASE)
        return regex.findAll(unescaped)
            .map { it.value.trim().replaceFirst(Regex("^webcal://", RegexOption.IGNORE_CASE), "https://") }
            .distinct()
            .toList()
    }

    /** Parses the JSON bridge payload returned from [DOM_EXTRACTION_JAVASCRIPT] into Sunrise [CalendarEvent]s. */
    fun parseExtractedWebPayload(
        rawBridgeJson: String,
        anchorDate: LocalDate
    ): ExtractedFacebookCalendarPayload {
        val unwrapped = rawBridgeJson.trim().let { raw ->
            if (raw.startsWith("\"") && raw.endsWith("\"") && raw.length >= 2) {
                raw.substring(1, raw.length - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")
            } else raw
        }

        val icsUrls = mutableListOf<String>()
        icsUrls += extractFacebookIcsUrlsFromHtml(unwrapped)

        var profileName = "Facebook Events Calendar"
        val events = mutableListOf<CalendarEvent>()

        val root = runCatching { JSONObject(unwrapped) }.getOrNull()
        if (root != null && (root.has("events") || root.has("icsUrls") || root.has("profileName"))) {
            profileName = root.optString("profileName").ifBlank { profileName }
            val uArr = root.optJSONArray("icsUrls")
            if (uArr != null) {
                for (i in 0 until uArr.length()) {
                    val u = uArr.optString(i).trim()
                    if (u.isNotBlank()) icsUrls.add(u)
                }
            }
            val eArr = root.optJSONArray("events")
            if (eArr != null) {
                for (i in 0 until eArr.length()) {
                    val item = eArr.optJSONObject(i) ?: continue
                    val parsed = buildFacebookWebExtractedEvent(
                        rawId = item.optString("id"),
                        title = item.optString("title"),
                        startRaw = item.optString("startIso"),
                        endRaw = item.optString("endIso"),
                        location = item.optString("location"),
                        url = item.optString("url"),
                        rsvpRaw = item.optString("rsvp"),
                        anchorDate = anchorDate
                    )
                    if (parsed != null) events.add(parsed)
                }
            }
            return ExtractedFacebookCalendarPayload(
                profileName = profileName,
                icsSubscriptionUrls = icsUrls.distinct(),
                extractedEvents = events.distinctBy { it.id }
            )
        }

        // Pure-JVM fallback parser for unit tests
        val pMatch = Regex(""""profileName"\s*:\s*"([^"]*)"""").find(unwrapped)
        if (pMatch != null && pMatch.groupValues[1].isNotBlank()) {
            profileName = pMatch.groupValues[1]
        }
        val eventsSliceMatch = Regex(""""events"\s*:\s*\[(.*)]""", RegexOption.DOT_MATCHES_ALL).find(unwrapped)
        if (eventsSliceMatch != null) {
            val content = eventsSliceMatch.groupValues[1]
            val objRegex = Regex("""\{[^{}]*\}""")
            objRegex.findAll(content).forEach { m ->
                val block = m.value
                fun f(key: String): String =
                    Regex(""""$key"\s*:\s*"([^"]*)"""").find(block)?.groupValues?.getOrNull(1).orEmpty()
                val parsed = buildFacebookWebExtractedEvent(
                    rawId = f("id"),
                    title = f("title"),
                    startRaw = f("startIso"),
                    endRaw = f("endIso"),
                    location = f("location"),
                    url = f("url"),
                    rsvpRaw = f("rsvp"),
                    anchorDate = anchorDate
                )
                if (parsed != null) events.add(parsed)
            }
        }
        return ExtractedFacebookCalendarPayload(
            profileName = profileName,
            icsSubscriptionUrls = icsUrls.distinct(),
            extractedEvents = events.distinctBy { it.id }
        )
    }

    private fun buildFacebookWebExtractedEvent(
        rawId: String,
        title: String,
        startRaw: String,
        endRaw: String,
        location: String,
        url: String,
        rsvpRaw: String,
        anchorDate: LocalDate
    ): CalendarEvent? {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return null
        val safeId = rawId.trim().ifBlank { cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), "-").take(28) }
        val parsedStart = LiveCloudCalendarFetcher.parseFacebookTimestamp(startRaw)
        val date = parsedStart?.first?.toLocalDate() ?: parseHumanFacebookDateHint(startRaw, anchorDate) ?: anchorDate
        val isAllDay = parsedStart?.second ?: false
        val startTime = if (isAllDay) LocalTime.MIDNIGHT else parsedStart?.first?.toLocalTime()?.withSecond(0)?.withNano(0) ?: LocalTime.of(18, 0)
        val parsedEnd = LiveCloudCalendarFetcher.parseFacebookTimestamp(endRaw)?.first?.toLocalTime()?.withSecond(0)?.withNano(0)
        val endTime = if (isAllDay) LocalTime.of(23, 59) else parsedEnd ?: startTime.plusHours(2)
        val rsvp = when (rsvpRaw.uppercase()) {
            "INTERESTED" -> RsvpStatus.INTERESTED
            "MAYBE" -> RsvpStatus.MAYBE
            "DECLINED" -> RsvpStatus.DECLINED
            else -> RsvpStatus.GOING
        }
        return CalendarEvent(
            id = "fb-cal-${safeId.replace('_', '-')}",
            title = cleanTitle,
            description = "Synced from Facebook Events Calendar",
            date = date,
            startTime = startTime,
            endTime = if (endTime.isBefore(startTime)) LocalTime.of(23, 59) else endTime,
            isAllDay = isAllDay,
            location = location.trim(),
            platform = IntegrationPlatform.FACEBOOK,
            color = EventColor.FACEBOOK_BLUE,
            rsvpStatus = rsvp,
            meetingUrl = url.ifBlank { "https://www.facebook.com/events/$safeId" },
            socialHandle = "Facebook Events Calendar",
            tags = listOf("#facebook", "#facebook-events")
        )
    }

    /** Creates a [CalendarEvent] directly from a pasted Facebook Event URL (`facebook.com/events/<id>` or `fb.me/e/<id>`). */
    fun buildEventFromFacebookUrl(
        eventUrl: String,
        titleHint: String = "",
        date: LocalDate = LocalDate.now(),
        startTime: LocalTime = LocalTime.of(19, 0),
        endTime: LocalTime = LocalTime.of(21, 0),
        location: String = "",
        rsvpStatus: RsvpStatus = RsvpStatus.GOING
    ): CalendarEvent {
        val cleanUrl = eventUrl.trim()
        val idMatch = Regex("""(?:facebook\.com/events/|fb\.me/e/)([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE).find(cleanUrl)
        val fbEventId = idMatch?.groupValues?.getOrNull(1).orEmpty().ifBlank { System.currentTimeMillis().toString() }
        val normalizedUrl = if (cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
            cleanUrl
        } else {
            "https://www.facebook.com/events/$fbEventId"
        }
        val cleanTitle = titleHint.trim().ifBlank { "Facebook Event #$fbEventId" }
        return CalendarEvent(
            id = "fb-url-$fbEventId",
            title = cleanTitle,
            description = "Linked from Facebook Events · $normalizedUrl",
            date = date,
            startTime = startTime,
            endTime = if (endTime.isBefore(startTime)) LocalTime.of(23, 59) else endTime,
            location = location.trim().ifBlank { "Facebook Events" },
            platform = IntegrationPlatform.FACEBOOK,
            color = EventColor.FACEBOOK_BLUE,
            rsvpStatus = rsvpStatus,
            meetingUrl = normalizedUrl,
            socialHandle = "Facebook Events",
            tags = listOf("#facebook", "#facebook-events")
        )
    }

    private fun parseHumanFacebookDateHint(hint: String, anchorDate: LocalDate): LocalDate? {
        val lower = hint.trim().lowercase()
        if (lower.isBlank()) return null
        if ("today" in lower) return anchorDate
        if ("tomorrow" in lower) return anchorDate.plusDays(1)
        val months = mapOf(
            "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
            "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12
        )
        for ((abbr, monthNum) in months) {
            val m = Regex("""\b$abbr[a-z]*\s+(\d{1,2})\b""").find(lower)
            if (m != null) {
                val day = m.groupValues[1].toIntOrNull() ?: continue
                val candidate = runCatching { LocalDate.of(anchorDate.year, monthNum, day) }.getOrNull() ?: continue
                return if (candidate.isBefore(anchorDate.minusDays(30))) candidate.plusYears(1) else candidate
            }
        }
        return null
    }
}

data class ExtractedThreadsSessionPayload(
    val username: String,
    val extractedEvents: List<CalendarEvent>
)

/**
 * In-App Threads SSO & Event Post Extractor for `threads.net` embedded WebView login.
 * Extracts the authenticated `@username` and any event/meetup/live Threads posts (including Google Maps links).
 */
object ThreadsWebSessionExtractor {
    const val THREADS_LOGIN_URL = "https://www.threads.net/login"
    const val THREADS_HOME_URL = "https://www.threads.net/"

    val DOM_EXTRACTION_JAVASCRIPT = """
        (function() {
            var username = '';
            var pathMatch = (window.location.pathname || '').match(/^\/@([A-Za-z0-9._]+)/);
            if (pathMatch) { username = '@' + pathMatch[1]; }
            if (!username) {
                var profileLink = document.querySelector('a[href^="/@"]');
                if (profileLink) {
                    var hm = (profileLink.getAttribute('href') || '').match(/^\/@([A-Za-z0-9._]+)/);
                    if (hm) username = '@' + hm[1];
                }
            }
            var posts = [];
            var seen = {};
            var articles = document.querySelectorAll('article, [data-pressable-container="true"]');
            for (var i = 0; i < articles.length && posts.length < 20; i++) {
                var el = articles[i];
                var text = (el.innerText || '').trim();
                if (!text || text.length < 12) continue;
                var lower = text.toLowerCase();
                if (lower.indexOf('event') === -1 && lower.indexOf('live') === -1 &&
                    lower.indexOf('meetup') === -1 && lower.indexOf('ama') === -1 &&
                    lower.indexOf('maps.google') === -1 && lower.indexOf('maps.app.goo.gl') === -1 &&
                    lower.indexOf('google.com/maps') === -1) continue;
                var linkEl = el.querySelector('a[href*="/post/"]');
                var href = linkEl ? (linkEl.href || '') : window.location.href;
                var key = href + '|' + text.slice(0, 40);
                if (seen[key]) continue;
                seen[key] = true;
                var timeEl = el.querySelector('time');
                posts.push({
                    id: 'th-web-' + (i + 1),
                    text: text.slice(0, 280),
                    timestamp: timeEl ? (timeEl.getAttribute('datetime') || '') : '',
                    permalink: href,
                    username: username || '@threads'
                });
            }
            return JSON.stringify({
                username: username || '@threads_user',
                data: posts
            });
        })();
    """.trimIndent()

    fun parseExtractedWebPayload(
        rawBridgeJson: String,
        anchorDate: LocalDate
    ): ExtractedThreadsSessionPayload {
        val unwrapped = rawBridgeJson.trim().let { raw ->
            if (raw.startsWith("\"") && raw.endsWith("\"") && raw.length >= 2) {
                raw.substring(1, raw.length - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")
            } else raw
        }
        val root = runCatching { JSONObject(unwrapped) }.getOrNull()
        val parsedUsername = root?.optString("username")?.trim().orEmpty().ifBlank {
            Regex(""""username"\s*:\s*"([^"]*)"""").find(unwrapped)?.groupValues?.getOrNull(1).orEmpty()
        }.let { raw ->
            val clean = raw.trim()
            when {
                clean.isBlank() -> "@threads_user"
                clean.startsWith("@") -> clean
                else -> "@$clean"
            }
        }
        val events = LiveCloudCalendarFetcher.parseThreadsPostsAsEvents(unwrapped, anchorDate)
        return ExtractedThreadsSessionPayload(
            username = parsedUsername,
            extractedEvents = events
        )
    }
}

data class ExtractedInstagramSessionPayload(
    val username: String,
    val extractedEvents: List<CalendarEvent>,
    val viaThreadsSso: Boolean = false
)

/**
 * In-App Instagram Login & Event Caption Extractor for `instagram.com` and Threads SSO fallback (`threads.net/login`).
 * Extracts the authenticated `@username` and any visible event/live/meetup captions (including Google Maps links).
 */
object InstagramWebSessionExtractor {
    const val INSTAGRAM_LOGIN_URL = "https://www.instagram.com/accounts/login/"
    const val INSTAGRAM_HOME_URL = "https://www.instagram.com/"
    const val THREADS_SSO_FALLBACK_URL = "https://www.threads.net/login"

    val DOM_EXTRACTION_JAVASCRIPT = """
        (function() {
            var host = (window.location.hostname || '').toLowerCase();
            var viaThreads = host.indexOf('threads') !== -1;
            var username = '';
            var path = window.location.pathname || '';
            var threadsMatch = path.match(/^\/@([A-Za-z0-9._]+)/);
            if (threadsMatch) { username = '@' + threadsMatch[1]; }
            var reserved = {accounts:1, explore:1, reels:1, direct:1, stories:1, p:1, login:1, oauth:1, about:1};
            if (!username) {
                var pathMatch = path.match(/^\/([A-Za-z0-9._]+)\/?$/);
                if (pathMatch && !reserved[pathMatch[1].toLowerCase()]) { username = '@' + pathMatch[1]; }
            }
            if (!username) {
                var navLink = document.querySelector('a[href^="/"][role="link"] img[alt*="profile picture"], a[href^="/@"]');
                if (navLink) {
                    var anchor = navLink.tagName === 'A' ? navLink : navLink.closest('a');
                    var hrefAttr = anchor ? (anchor.getAttribute('href') || '') : '';
                    var tm = hrefAttr.match(/^\/@([A-Za-z0-9._]+)/);
                    var im = hrefAttr.match(/^\/([A-Za-z0-9._]+)\/?$/);
                    if (tm) username = '@' + tm[1];
                    else if (im && !reserved[im[1].toLowerCase()]) username = '@' + im[1];
                }
            }
            if (!username) {
                var ogTitle = document.querySelector('meta[property="og:title"], meta[name="twitter:title"]');
                var ogContent = ogTitle ? (ogTitle.getAttribute('content') || '') : '';
                var ogMatch = ogContent.match(/@([A-Za-z0-9._]+)/);
                if (ogMatch) username = '@' + ogMatch[1];
            }
            var posts = [];
            var seen = {};
            var articles = document.querySelectorAll('article, main section, [data-pressable-container="true"]');
            for (var i = 0; i < articles.length && posts.length < 20; i++) {
                var el = articles[i];
                var text = (el.innerText || '').trim();
                if (!text || text.length < 12) continue;
                var lower = text.toLowerCase();
                if (lower.indexOf('event') === -1 && lower.indexOf('live') === -1 &&
                    lower.indexOf('meetup') === -1 && lower.indexOf('concert') === -1 &&
                    lower.indexOf('rsvp') === -1 && lower.indexOf('pop-up') === -1 &&
                    lower.indexOf('ama') === -1 && lower.indexOf('maps.google') === -1 &&
                    lower.indexOf('maps.app.goo.gl') === -1 && lower.indexOf('google.com/maps') === -1) continue;
                var linkEl = el.querySelector('a[href*="/p/"], a[href*="/reel/"], a[href*="/post/"]');
                var href = linkEl ? (linkEl.href || '') : window.location.href;
                var key = href + '|' + text.slice(0, 40);
                if (seen[key]) continue;
                seen[key] = true;
                var timeEl = el.querySelector('time');
                posts.push({
                    id: (viaThreads ? 'ig-th-web-' : 'ig-web-') + (i + 1),
                    caption: text.slice(0, 320),
                    timestamp: timeEl ? (timeEl.getAttribute('datetime') || '') : '',
                    permalink: href,
                    username: username || '@instagram'
                });
            }
            return JSON.stringify({
                username: username || '@instagram_user',
                viaThreadsSso: viaThreads,
                sourceHost: host,
                data: posts
            });
        })();
    """.trimIndent()

    fun parseExtractedWebPayload(
        rawBridgeJson: String,
        anchorDate: LocalDate
    ): ExtractedInstagramSessionPayload {
        val unwrapped = rawBridgeJson.trim().let { raw ->
            if (raw.startsWith("\"") && raw.endsWith("\"") && raw.length >= 2) {
                raw.substring(1, raw.length - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")
            } else raw
        }
        val root = runCatching { JSONObject(unwrapped) }.getOrNull()
        val viaThreads = (root != null && root.has("viaThreadsSso") && root.optBoolean("viaThreadsSso", false)) ||
            Regex(""""viaThreadsSso"\s*:\s*true""").containsMatchIn(unwrapped) ||
            unwrapped.contains("threads.net", ignoreCase = true)
        val parsedUsername = root?.optString("username")?.trim().orEmpty().ifBlank {
            Regex(""""username"\s*:\s*"([^"]*)"""").find(unwrapped)?.groupValues?.getOrNull(1).orEmpty()
        }.let { raw ->
            val clean = raw.trim()
            when {
                clean.isBlank() -> "@instagram_user"
                clean.startsWith("@") -> clean
                else -> "@$clean"
            }
        }
        val events = LiveCloudCalendarFetcher.parseInstagramMediaAsEvents(unwrapped, anchorDate)
        return ExtractedInstagramSessionPayload(
            username = parsedUsername,
            extractedEvents = events,
            viaThreadsSso = viaThreads
        )
    }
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
