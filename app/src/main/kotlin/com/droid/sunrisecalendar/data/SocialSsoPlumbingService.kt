package com.droid.sunrisecalendar.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.droid.sunrisecalendar.model.MetaSocialSsoCapability
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.SsoProvider
import java.net.URLDecoder

/**
 * End-to-end Single Sign-On (SSO) & external browser handoff plumbing for all social media apps
 * (Facebook, Instagram, Threads) as well as Google and Microsoft 365 fallback launches.
 *
 * Responsibilities:
 * 1. Canonical OAuth / SSO deep-link callback parsing (`com.droid.sunrisecalendar:/oauth2redirect`,
 *    `com.droid.sunrisecalendar://sso/<provider>`, `sunrise-sso://callback?provider=<provider>`, `fb*://authorize`).
 * 2. Pushing login cleanly out to the device's real browser when in-app WebView entry fails or stalls.
 * 3. Detecting installed Meta social apps (`Facebook`, `Instagram`, `Threads`) and surfacing simple setup status.
 */
object SocialSsoPlumbingService {
    const val SHORT_SSO_SCHEME = "sunrise-sso"
    const val SHORT_SSO_HOST = "callback"

    val META_SOCIAL_PROVIDERS: List<SsoProvider> = listOf(
        SsoProvider.FACEBOOK,
        SsoProvider.INSTAGRAM,
        SsoProvider.THREADS
    )

    fun nativePackageNameFor(provider: SsoProvider): String = when (provider) {
        SsoProvider.FACEBOOK -> "com.facebook.katana"
        SsoProvider.INSTAGRAM -> "com.instagram.android"
        SsoProvider.THREADS -> "com.instagram.barcelona"
        SsoProvider.GOOGLE -> "com.google.android.calendar"
        SsoProvider.MICROSOFT -> "com.microsoft.office.outlook"
    }

    fun providerCallbackUri(provider: SsoProvider): String =
        "com.droid.sunrisecalendar://sso/${provider.name.lowercase()}"

    fun shortCallbackUri(provider: SsoProvider): String =
        "$SHORT_SSO_SCHEME://$SHORT_SSO_HOST?provider=${provider.name.lowercase()}"

    fun isSupportedSsoCallbackUri(rawUriString: String): Boolean {
        val trimmed = rawUriString.trim()
        if (trimmed.isBlank()) return false
        val lower = trimmed.lowercase()
        return lower.startsWith("com.droid.sunrisecalendar:/oauth2redirect") ||
            lower.startsWith("com.droid.sunrisecalendar://oauth2redirect") ||
            lower.startsWith("com.droid.sunrisecalendar://sso/") ||
            lower.startsWith("$SHORT_SSO_SCHEME://$SHORT_SSO_HOST") ||
            (lower.startsWith("fb") && lower.contains("://authorize"))
    }

    fun resolveProviderFromCallbackUri(
        rawUriString: String,
        fallbackProvider: SsoProvider? = null
    ): SsoProvider? {
        val trimmed = rawUriString.trim()
        val lower = trimmed.lowercase()
        if (lower.startsWith("fb") && lower.contains("://authorize")) {
            return SsoProvider.FACEBOOK
        }
        val ssoPathMatch = Regex("""com\.droid\.sunrisecalendar://sso/([a-z0-9_-]+)""", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (ssoPathMatch != null) {
            parseProviderToken(ssoPathMatch.groupValues[1])?.let { return it }
        }
        val query = trimmed.substringAfter('?', "").substringBefore('#')
        if (query.isNotBlank()) {
            query.split('&').forEach { pair ->
                if ('=' in pair) {
                    val key = runCatching { URLDecoder.decode(pair.substringBefore('='), "UTF-8") }.getOrDefault("")
                    if (key.equals("provider", ignoreCase = true)) {
                        val value = runCatching { URLDecoder.decode(pair.substringAfter('='), "UTF-8") }.getOrDefault("")
                        parseProviderToken(value)?.let { return it }
                    }
                }
            }
        }
        return fallbackProvider
    }

    private fun parseProviderToken(token: String): SsoProvider? = when (token.trim().lowercase()) {
        "facebook", "fb" -> SsoProvider.FACEBOOK
        "instagram", "ig" -> SsoProvider.INSTAGRAM
        "threads", "th" -> SsoProvider.THREADS
        "google", "gcal" -> SsoProvider.GOOGLE
        "microsoft", "outlook", "msft" -> SsoProvider.MICROSOFT
        else -> null
    }

    fun allowedDomainsFor(provider: SsoProvider): List<String> = when (provider) {
        SsoProvider.FACEBOOK -> listOf("facebook.com", "fb.com")
        SsoProvider.INSTAGRAM -> listOf("instagram.com", "threads.net", "threads.com")
        SsoProvider.THREADS -> listOf("threads.net", "threads.com", "instagram.com")
        SsoProvider.GOOGLE -> listOf("accounts.google.com", "google.com")
        SsoProvider.MICROSOFT -> listOf("login.microsoftonline.com", "login.live.com", "outlook.live.com", "outlook.office.com")
    }

    fun canonicalBrowserLoginUrl(provider: SsoProvider): String = when (provider) {
        SsoProvider.FACEBOOK -> FacebookEventsCalendarExtractor.FACEBOOK_EVENTS_CALENDAR_URL
        SsoProvider.INSTAGRAM -> InstagramWebSessionExtractor.INSTAGRAM_LOGIN_URL
        SsoProvider.THREADS -> ThreadsWebSessionExtractor.THREADS_LOGIN_URL
        SsoProvider.MICROSOFT -> "https://outlook.live.com/calendar/"
        SsoProvider.GOOGLE -> provider.realLoginPageUrl
    }

    /**
     * Builds the external browser SSO request when the user pushes sign-in out to their browser
     * (either from the login splash screen or from inside an embedded WebView that didn't load cleanly).
     */
    fun buildBrowserFallbackRequest(
        provider: SsoProvider,
        registration: OAuthClientRegistration,
        threadsRegistration: OAuthClientRegistration? = null,
        currentInAppUrl: String = "",
        loginHint: String = ""
    ): PendingOAuthRequest {
        val baseRequest = if (provider == SsoProvider.INSTAGRAM && threadsRegistration != null) {
            RealOAuthLoginService.buildInstagramWithThreadsFallbackRequest(
                instagramRegistration = registration,
                threadsRegistration = threadsRegistration,
                loginHint = loginHint
            )
        } else {
            RealOAuthLoginService.buildAuthorizationRequest(registration, loginHint)
        }
        if (baseRequest.usesRealOAuth) {
            return baseRequest
        }
        val cleanInApp = currentInAppUrl.trim()
        val isSafeCurrentUrl = cleanInApp.startsWith("https://", ignoreCase = true) &&
            allowedDomainsFor(provider).any { domain -> cleanInApp.contains(domain, ignoreCase = true) }
        val resolvedUrl = if (isSafeCurrentUrl) cleanInApp else canonicalBrowserLoginUrl(provider)
        return baseRequest.copy(
            provider = provider,
            authorizationUrl = resolvedUrl,
            usesRealOAuth = false
        )
    }

    /**
     * Builds an Intent that opens the login URL directly in the user's device browser (not an embedded WebView),
     * enabling saved browser passwords, passkeys, 2FA autofill, and existing social cookies.
     */
    fun buildExternalBrowserIntent(url: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /**
     * Launches the target login URL out into the device's real browser.
     * Falls back to Chrome Custom Tabs if a direct browsable VIEW intent cannot be resolved.
     */
    fun launchInExternalBrowser(context: Context, url: String): Boolean {
        val browserIntent = buildExternalBrowserIntent(url)
        if (runCatching { context.startActivity(browserIntent) }.isSuccess) {
            return true
        }
        return SunriseCustomTabsLauncher.launchOAuthUrl(context, url)
    }

    fun isNativeSocialAppInstalled(context: Context, provider: SsoProvider): Boolean = runCatching {
        val pkg = nativePackageNameFor(provider)
        context.packageManager?.getPackageInfo(pkg, 0) != null
    }.getOrDefault(false)

    fun inspectMetaSocialSsoCapabilities(
        context: Context?,
        registrations: Map<SsoProvider, OAuthClientRegistration>
    ): List<MetaSocialSsoCapability> = META_SOCIAL_PROVIDERS.map { provider ->
        val reg = registrations[provider] ?: OAuthClientRegistration(
            provider = provider,
            clientId = "",
            redirectUri = RealOAuthLoginService.DEFAULT_REDIRECT_URI
        )
        MetaSocialSsoCapability(
            provider = provider,
            redirectUri = reg.redirectUri,
            providerCallbackUri = providerCallbackUri(provider),
            shortCallbackUri = shortCallbackUri(provider),
            oauthEndpoint = RealOAuthLoginService.authorizationEndpoint(provider),
            browserFallbackUrl = canonicalBrowserLoginUrl(provider),
            nativeAppPackage = nativePackageNameFor(provider),
            isNativeAppInstalled = context != null && isNativeSocialAppInstalled(context, provider),
            isOAuthClientConfigured = reg.isConfigured
        )
    }

    fun isMetaSocialProvider(provider: SsoProvider): Boolean = provider in META_SOCIAL_PROVIDERS

    fun companionMetaProviders(provider: SsoProvider): List<SsoProvider> =
        if (provider in META_SOCIAL_PROVIDERS) META_SOCIAL_PROVIDERS.filter { it != provider } else emptyList()

    fun quickSetupStepsFor(provider: SsoProvider): List<String> = when (provider) {
        SsoProvider.FACEBOOK -> listOf(
            "Tap Log in with Facebook (or Open in Browser if the page doesn't load).",
            "Approve Facebook Events access so Going & Interested events appear in Golden Calendar.",
            "Get instant login confirmation & optional 1-tap linking for Instagram & Threads."
        )
        SsoProvider.INSTAGRAM -> listOf(
            "Tap Log in with Instagram — or use Threads SSO / Open in Browser.",
            "Sign in with your Instagram handle to sync creator Lives & pop-up events.",
            "Confirm connection to sync Instagram & Threads together automatically."
        )
        SsoProvider.THREADS -> listOf(
            "Tap Sign in with Threads SSO (or Open in Browser if page entry stalls).",
            "Sign in using your Threads / Instagram account for unified Meta SSO.",
            "Confirm connection — your @handle & Threads events unlock across Golden Calendar."
        )
        SsoProvider.GOOGLE -> listOf(
            "Sign in with Google or push to your browser to authorize Calendar & Tasks.",
            "Confirm your account to sync meetings, Google Meet links & reminders."
        )
        SsoProvider.MICROSOFT -> listOf(
            "Sign in with Microsoft 365 (in-app, browser, or Laptop Device Code).",
            "Confirm your account to sync Outlook Calendar, Contacts & To Do tasks."
        )
    }

    fun metaSocialConnectionSummary(sessions: List<SocialAuthSessionRecord>): String {
        val connected = META_SOCIAL_PROVIDERS.filter { provider ->
            sessions.any { it.provider == provider && it.isConnected }
        }
        return when (connected.size) {
            0 -> "Connect Facebook, Instagram & Threads in 1 tap (in-app or browser)"
            META_SOCIAL_PROVIDERS.size -> "All 3 Meta social apps connected (Facebook · Instagram · Threads)"
            else -> "${connected.size} of 3 social apps connected (${connected.joinToString(", ") { it.providerName }})"
        }
    }
}
