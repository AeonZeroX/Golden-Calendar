package com.droid.sunrisecalendar.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.SsoProvider
import java.net.URLEncoder
import java.util.Locale

data class ResolvedEventLink(
    val url: String,
    val actionLabel: String,
    val destinationName: String,
    val preferredPackage: String? = null
)

data class ExternalLinkLaunchResult(
    val launched: Boolean,
    val destinationName: String,
    val resolvedUrl: String,
    val usedNativeApp: Boolean = false
)

/**
 * Resolves and launches real external links for calendar & social events so tapping any
 * Facebook, Threads, Instagram, Google Calendar, Microsoft Outlook, or video meeting link
 * opens the native Android app (when installed) or falls back cleanly to the user's browser.
 */
object ExternalEventLinkLauncher {

    /**
     * When true (default), calendar links (Google Calendar / Outlook web calendar day links, webcal feeds,
     * `.ics` files) open inside Golden Calendar only instead of handing off to another calendar app.
     * Social & meeting links (Facebook, Threads, Instagram, Meet, Teams, Zoom) still open their native apps.
     */
    @Volatile
    var keepCalendarLinksInApp: Boolean = true

    /** Rewrites a calendar destination into an in-app Golden Calendar link when [keepCalendarLinksInApp] is on. */
    private fun toInAppIfCalendar(link: ResolvedEventLink, fallbackDate: java.time.LocalDate?, inApp: Boolean): ResolvedEventLink {
        if (!inApp || !DefaultCalendarIntentService.isCalendarLink(link.url)) return link
        val parsed = DefaultCalendarIntentService.parse(
            action = Intent.ACTION_VIEW,
            dataUri = link.url,
            mimeType = null,
            today = fallbackDate ?: java.time.LocalDate.now()
        )
        val inAppUrl = when (parsed) {
            is GoldenCalendarIntentRequest.OpenDate -> DefaultCalendarIntentService.buildDayLink(parsed.date)
            is GoldenCalendarIntentRequest.SubscribeFeed,
            is GoldenCalendarIntentRequest.ImportIcsFile -> link.url
            else -> DefaultCalendarIntentService.buildDayLink(fallbackDate ?: java.time.LocalDate.now())
        }
        return ResolvedEventLink(
            url = inAppUrl,
            actionLabel = "Open in Golden Calendar",
            destinationName = "Golden Calendar",
            preferredPackage = null
        )
    }

    private val embeddedUrlRegex = Regex("""https?://[^\s<>")]+""", RegexOption.IGNORE_CASE)
    private val bareDomainRegex = Regex(
        """\b((?:www\.)?(?:facebook\.com|fb\.com|fb\.me|threads\.net|threads\.com|instagram\.com|instagr\.am|meet\.google\.com|calendar\.google\.com|drive\.google\.com|outlook\.live\.com|outlook\.office\.com|teams\.microsoft\.com|zoom\.us)/[^\s<>")]+)""",
        RegexOption.IGNORE_CASE
    )
    private val fbNumericIdRegex = Regex("""(?:^|[^0-9])(\d{8,20})(?:$|[^0-9])""")

    /**
     * Normalizes a raw URL or domain string (e.g. `fb.com/events/sunset-vinyl`,
     * `threads.net/@creator/live`, `meet.google.com/abc-defg-hij`) into a valid launchable URI.
     */
    fun normalizeUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('.', ',', ';', ')', ']')
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("fb://", ignoreCase = true) ||
            trimmed.startsWith("instagram://", ignoreCase = true) ||
            trimmed.startsWith("barcelona://", ignoreCase = true)
        ) {
            return trimmed
        }
        // Bare domain like "fb.com/events/..." or "threads.net/@handle" or "meet.google.com/..."
        if (!trimmed.contains(" ") && !trimmed.contains("@") && trimmed.contains(".")) {
            val hostCandidate = trimmed.substringBefore("/")
            if (hostCandidate.contains(".") && hostCandidate.length >= 4) {
                return "https://$trimmed"
            }
        }
        // Bare domain that contains "/@handle" (e.g. "threads.net/@creator/live")
        if (!trimmed.contains(" ") && trimmed.contains("/")) {
            val hostCandidate = trimmed.substringBefore("/")
            if (hostCandidate.contains(".") && !hostCandidate.contains("@")) {
                return "https://$trimmed"
            }
        }
        return null
    }

    /** Detects whether an event is specifically an Instagram event (stored under THREADS platform). */
    fun isInstagramEvent(event: CalendarEvent): Boolean {
        return event.tags.any { it.equals("#instagram", ignoreCase = true) } ||
            event.meetingUrl.contains("instagram.com", ignoreCase = true) ||
            event.meetingUrl.contains("instagr.am", ignoreCase = true) ||
            event.socialHandle.contains("instagram.com", ignoreCase = true) ||
            event.description.contains("instagram", ignoreCase = true)
    }

    /** Infers the best native Android package for a given URL or integration platform. */
    fun preferredPackageForUrl(url: String, platform: IntegrationPlatform? = null): String? {
        val lower = url.lowercase(Locale.US)
        return when {
            "facebook.com" in lower || "fb.com" in lower || "fb.me" in lower || lower.startsWith("fb://") ->
                SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.FACEBOOK)
            "threads.net" in lower || "threads.com" in lower || lower.startsWith("barcelona://") ->
                SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.THREADS)
            "instagram.com" in lower || "instagr.am" in lower || lower.startsWith("instagram://") ->
                SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.INSTAGRAM)
            "calendar.google.com" in lower ->
                SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.GOOGLE)
            "outlook.live.com" in lower || "outlook.office.com" in lower ->
                SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.MICROSOFT)
            platform == IntegrationPlatform.FACEBOOK ->
                SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.FACEBOOK)
            platform == IntegrationPlatform.THREADS ->
                SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.THREADS)
            else -> null
        }
    }

    private fun extractEmbeddedUrl(text: String): String? {
        if (text.isBlank()) return null
        embeddedUrlRegex.find(text)?.value?.let { found ->
            normalizeUrl(found)?.let { return it }
        }
        bareDomainRegex.find(text)?.groupValues?.getOrNull(1)?.let { bare ->
            normalizeUrl(bare)?.let { return it }
        }
        return null
    }

    private fun extractCleanSocialUsername(rawHandle: String): String {
        val trimmed = rawHandle.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.contains(" ") || trimmed.contains("/") || trimmed.contains(".local")) return ""
        if (trimmed.contains("@") && !trimmed.startsWith("@")) return "" // email address
        val cleaned = trimmed.removePrefix("@").trim()
        return if (cleaned.matches(Regex("[A-Za-z0-9._]{2,40}"))) cleaned else ""
    }

    /**
     * Resolves the canonical destination URL, action label, and native Android package for any
     * [CalendarEvent] — supporting Facebook Events, Threads, Instagram, Google Calendar,
     * Microsoft 365 / Outlook, Google Meet, Microsoft Teams, Zoom, and Tasks.
     */
    fun resolveEventLink(event: CalendarEvent, inApp: Boolean = keepCalendarLinksInApp): ResolvedEventLink =
        toInAppIfCalendar(resolveRawEventLink(event), event.date, inApp)

    private fun resolveRawEventLink(event: CalendarEvent): ResolvedEventLink {
        val explicitUrl = normalizeUrl(event.meetingUrl)
            ?: normalizeUrl(event.socialHandle)
            ?: extractEmbeddedUrl(event.description)
            ?: extractEmbeddedUrl(event.location)

        if (explicitUrl != null) {
            val lower = explicitUrl.lowercase(Locale.US)
            val (label, destName) = when {
                "facebook.com" in lower || "fb.com" in lower || "fb.me" in lower ->
                    "Open in Facebook" to "Facebook"
                "threads.net" in lower || "threads.com" in lower ->
                    "Open in Threads" to "Threads"
                "instagram.com" in lower || "instagr.am" in lower ->
                    "Open in Instagram" to "Instagram"
                "meet.google.com" in lower ->
                    "Join Google Meet" to "Google Meet"
                "teams.microsoft.com" in lower ->
                    "Join Microsoft Teams" to "Microsoft Teams"
                "zoom.us" in lower ->
                    "Join Zoom" to "Zoom"
                "drive.google.com" in lower ->
                    "Open Google Drive" to "Google Drive"
                "calendar.google.com" in lower ->
                    "Open in Google Calendar" to "Google Calendar"
                "outlook.live.com" in lower || "outlook.office.com" in lower ->
                    "Open in Outlook" to "Outlook"
                else ->
                    "Open Event Link" to event.platform.displayName
            }
            return ResolvedEventLink(
                url = explicitUrl,
                actionLabel = label,
                destinationName = destName,
                preferredPackage = preferredPackageForUrl(explicitUrl, event.platform)
            )
        }

        // No explicit URL stored — construct the canonical platform/profile/event destination URL
        val handleUser = extractCleanSocialUsername(event.socialHandle)
        return when {
            event.platform == IntegrationPlatform.FACEBOOK -> {
                val numericId = fbNumericIdRegex.find(event.id)?.groupValues?.getOrNull(1)
                    ?: fbNumericIdRegex.find(event.icalUid)?.groupValues?.getOrNull(1)
                val fbUrl = if (numericId != null) {
                    "https://www.facebook.com/events/$numericId/"
                } else {
                    "https://www.facebook.com/events/"
                }
                ResolvedEventLink(
                    url = fbUrl,
                    actionLabel = "Open in Facebook",
                    destinationName = "Facebook",
                    preferredPackage = SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.FACEBOOK)
                )
            }

            isInstagramEvent(event) -> {
                val igUrl = if (handleUser.isNotBlank()) {
                    "https://www.instagram.com/$handleUser/"
                } else {
                    "https://www.instagram.com/"
                }
                ResolvedEventLink(
                    url = igUrl,
                    actionLabel = "Open in Instagram",
                    destinationName = "Instagram",
                    preferredPackage = SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.INSTAGRAM)
                )
            }

            event.platform == IntegrationPlatform.THREADS -> {
                val threadsUrl = if (handleUser.isNotBlank()) {
                    "https://www.threads.net/@$handleUser"
                } else {
                    "https://www.threads.net/"
                }
                ResolvedEventLink(
                    url = threadsUrl,
                    actionLabel = "Open in Threads",
                    destinationName = "Threads",
                    preferredPackage = SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.THREADS)
                )
            }

            event.platform == IntegrationPlatform.MICROSOFT -> {
                ResolvedEventLink(
                    url = "https://outlook.live.com/calendar/0/view/day/${event.date}",
                    actionLabel = "Open in Outlook",
                    destinationName = "Outlook",
                    preferredPackage = SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.MICROSOFT)
                )
            }

            event.platform == IntegrationPlatform.TASKS -> {
                ResolvedEventLink(
                    url = "https://tasks.google.com/",
                    actionLabel = "Open Google Tasks",
                    destinationName = "Google Tasks",
                    preferredPackage = null
                )
            }

            event.platform == IntegrationPlatform.BIRTHDAYS -> {
                val query = runCatching { URLEncoder.encode(event.title, "UTF-8") }.getOrDefault("")
                ResolvedEventLink(
                    url = if (query.isNotBlank()) "https://contacts.google.com/search/$query" else "https://contacts.google.com/",
                    actionLabel = "Open Contacts",
                    destinationName = "Contacts",
                    preferredPackage = null
                )
            }

            else -> {
                ResolvedEventLink(
                    url = "https://calendar.google.com/calendar/r/day/${event.date.year}/${event.date.monthValue}/${event.date.dayOfMonth}",
                    actionLabel = "Open in Google Calendar",
                    destinationName = "Google Calendar",
                    preferredPackage = SocialSsoPlumbingService.nativePackageNameFor(SsoProvider.GOOGLE)
                )
            }
        }
    }

    /** Resolves the canonical URL + native package for opening a connected provider directly. */
    fun resolveProviderDestination(
        provider: SsoProvider,
        accountHandle: String = "",
        inApp: Boolean = keepCalendarLinksInApp
    ): ResolvedEventLink {
        val handleUser = extractCleanSocialUsername(accountHandle)
        val url = when (provider) {
            SsoProvider.FACEBOOK -> "https://www.facebook.com/events/"
            SsoProvider.THREADS -> if (handleUser.isNotBlank()) "https://www.threads.net/@$handleUser" else "https://www.threads.net/"
            SsoProvider.INSTAGRAM -> if (handleUser.isNotBlank()) "https://www.instagram.com/$handleUser/" else "https://www.instagram.com/"
            SsoProvider.GOOGLE -> "https://calendar.google.com/"
            SsoProvider.MICROSOFT -> "https://outlook.live.com/calendar/"
        }
        return toInAppIfCalendar(
            ResolvedEventLink(
                url = url,
                actionLabel = "Open ${provider.providerName}",
                destinationName = provider.providerName,
                preferredPackage = SocialSsoPlumbingService.nativePackageNameFor(provider)
            ),
            null,
            inApp
        )
    }

    /** Resolves the canonical URL + native package for an [IntegrationPlatform]. */
    fun resolvePlatformDestination(platform: IntegrationPlatform, accountHandle: String = ""): ResolvedEventLink {
        return when (platform) {
            IntegrationPlatform.FACEBOOK -> resolveProviderDestination(SsoProvider.FACEBOOK, accountHandle)
            IntegrationPlatform.THREADS -> resolveProviderDestination(SsoProvider.THREADS, accountHandle)
            IntegrationPlatform.GOOGLE_CALENDAR -> resolveProviderDestination(SsoProvider.GOOGLE, accountHandle)
            IntegrationPlatform.MICROSOFT -> resolveProviderDestination(SsoProvider.MICROSOFT, accountHandle)
            IntegrationPlatform.TASKS -> ResolvedEventLink(
                url = "https://tasks.google.com/",
                actionLabel = "Open Tasks",
                destinationName = "Google Tasks"
            )
            IntegrationPlatform.BIRTHDAYS -> ResolvedEventLink(
                url = "https://contacts.google.com/",
                actionLabel = "Open Contacts",
                destinationName = "Contacts"
            )
            IntegrationPlatform.HOLIDAYS -> ResolvedEventLink(
                url = "https://www.timeanddate.com/holidays/",
                actionLabel = "View Holidays",
                destinationName = "National Holidays"
            )
        }
    }

    fun buildNativeAppIntent(url: String, packageName: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildWebIntent(url: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /**
     * Opens the resolved link — trying the installed native Android app first (e.g. Facebook,
     * Threads, Instagram, Google Calendar, Outlook), then falling back seamlessly to the user's
     * browser / Chrome Custom Tabs so tapping a calendar link ALWAYS works.
     */
    fun launch(context: Context, link: ResolvedEventLink): ExternalLinkLaunchResult {
        // Calendar links stay inside Golden Calendar (explicit package — never another calendar app)
        if (keepCalendarLinksInApp && DefaultCalendarIntentService.isCalendarLink(link.url)) {
            val inAppIntent = DefaultCalendarIntentService.buildInAppIntent(context, link.url)
            if (runCatching { context.startActivity(inAppIntent) }.isSuccess) {
                return ExternalLinkLaunchResult(
                    launched = true,
                    destinationName = "Golden Calendar",
                    resolvedUrl = link.url,
                    usedNativeApp = true
                )
            }
        }
        val pkg = link.preferredPackage
        if (!pkg.isNullOrBlank()) {
            val isInstalled = runCatching {
                context.packageManager?.getPackageInfo(pkg, 0) != null
            }.getOrDefault(false)
            if (isInstalled) {
                val nativeIntent = buildNativeAppIntent(link.url, pkg)
                if (runCatching { context.startActivity(nativeIntent) }.isSuccess) {
                    return ExternalLinkLaunchResult(
                        launched = true,
                        destinationName = link.destinationName,
                        resolvedUrl = link.url,
                        usedNativeApp = true
                    )
                }
            }
        }

        // Standard VIEW intent (triggers Android App Links or user's default browser)
        val webIntent = buildWebIntent(link.url)
        if (runCatching { context.startActivity(webIntent) }.isSuccess) {
            return ExternalLinkLaunchResult(
                launched = true,
                destinationName = link.destinationName,
                resolvedUrl = link.url,
                usedNativeApp = false
            )
        }

        // Secondary fallback: Chrome Custom Tabs
        if (SunriseCustomTabsLauncher.launchOAuthUrl(context, link.url)) {
            return ExternalLinkLaunchResult(
                launched = true,
                destinationName = link.destinationName,
                resolvedUrl = link.url,
                usedNativeApp = false
            )
        }

        // Final fallback: direct native app launcher if installed
        if (!pkg.isNullOrBlank()) {
            val launcherIntent = runCatching { context.packageManager?.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (launcherIntent != null) {
                launcherIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launcherIntent) }.isSuccess) {
                    return ExternalLinkLaunchResult(
                        launched = true,
                        destinationName = link.destinationName,
                        resolvedUrl = link.url,
                        usedNativeApp = true
                    )
                }
            }
        }

        return ExternalLinkLaunchResult(
            launched = false,
            destinationName = link.destinationName,
            resolvedUrl = link.url,
            usedNativeApp = false
        )
    }

    fun launchEvent(context: Context, event: CalendarEvent): ExternalLinkLaunchResult {
        val resolved = resolveEventLink(event)
        val result = launch(context, resolved)
        if (!result.launched) {
            SunriseEventNotificationEngine.triggerAndroidCustomToast(
                context.applicationContext,
                "Could not open ${resolved.destinationName} (${resolved.url})"
            )
        }
        return result
    }

    fun launchProvider(
        context: Context,
        provider: SsoProvider,
        accountHandle: String = ""
    ): ExternalLinkLaunchResult {
        val resolved = resolveProviderDestination(provider, accountHandle)
        val result = launch(context, resolved)
        if (!result.launched) {
            SunriseEventNotificationEngine.triggerAndroidCustomToast(
                context.applicationContext,
                "Could not open ${resolved.destinationName}"
            )
        }
        return result
    }

    fun launchPlatform(
        context: Context,
        platform: IntegrationPlatform,
        accountHandle: String = ""
    ): ExternalLinkLaunchResult {
        val resolved = resolvePlatformDestination(platform, accountHandle)
        val result = launch(context, resolved)
        if (!result.launched) {
            SunriseEventNotificationEngine.triggerAndroidCustomToast(
                context.applicationContext,
                "Could not open ${resolved.destinationName}"
            )
        }
        return result
    }
}
