package com.droid.sunrisecalendar.ui.sheets

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.droid.sunrisecalendar.data.FacebookEventsCalendarExtractor
import com.droid.sunrisecalendar.data.InstagramWebSessionExtractor
import com.droid.sunrisecalendar.data.SocialSsoPlumbingService
import com.droid.sunrisecalendar.data.ThreadsWebSessionExtractor
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary

/**
 * In-app login & calendar sync modal for Facebook (Facebook Events Calendar) and Microsoft 365 / Outlook.
 *
 * - Intercepts OAuth 2.0 redirects (`com.droid.sunrisecalendar:/oauth2redirect`, `fb*://authorize`) right inside the app.
 * - Intercepts Facebook `webcal://` / `/events/ical/` / `/ical/u.php` export links clicked on Facebook Events Calendar.
 * - Provides a one-tap **Sync My Facebook Events** action that extracts upcoming & RSVP'd events directly from
 *   the authenticated `facebook.com/events/calendar` session into Sunrise Calendar.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppWebViewAuthDialog(
    provider: SsoProvider,
    initialUrl: String,
    onOAuthRedirectCaptured: (String) -> Unit,
    onSubscribeIcsUrlCaptured: (String) -> Unit,
    onFacebookWebPayloadExtracted: (String) -> Unit,
    onThreadsWebPayloadExtracted: (String) -> Unit = {},
    onInstagramWebPayloadExtracted: (String) -> Unit = {},
    onOpenInExternalBrowser: (SsoProvider, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val brandColor = Color(provider.brandColorHex)
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var isLoading by remember { mutableStateOf(true) }
    var webLoadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .testTag("in_app_webview_auth_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar (uses authentic Instagram sunset gradient when logging in with Instagram)
                val instagramGradient = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF515BD4))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (provider == SsoProvider.INSTAGRAM) {
                                Modifier.background(instagramGradient)
                            } else {
                                Modifier.background(brandColor)
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = when (provider) {
                                        SsoProvider.FACEBOOK -> "Facebook Login & FB Events Calendar"
                                        SsoProvider.THREADS -> "Threads SSO Login & Event Sync"
                                        SsoProvider.INSTAGRAM -> "Instagram API Login & Event Sync"
                                        else -> "${provider.providerName} In-App Sign-In"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentUrl,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onOpenInExternalBrowser(provider, currentUrl) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("webview_header_open_browser_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open in Browser",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    webLoadError = null
                                    webViewRef?.reload()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("close_in_app_webview_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }
                }

                // Facebook Events Calendar Action Bar
                if (provider == SsoProvider.FACEBOOK) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = "events/calendar" in currentUrl,
                                    onClick = {
                                        webViewRef?.loadUrl(FacebookEventsCalendarExtractor.FACEBOOK_EVENTS_CALENDAR_URL)
                                    },
                                    label = { Text("Events Calendar", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = "m.facebook.com/events" in currentUrl,
                                    onClick = {
                                        webViewRef?.loadUrl(FacebookEventsCalendarExtractor.FACEBOOK_MOBILE_EVENTS_URL)
                                    },
                                    label = { Text("My Events", fontSize = 11.sp) }
                                )
                            }

                            Button(
                                onClick = {
                                    val wv = webViewRef
                                    if (wv != null) {
                                        wv.evaluateJavascript(FacebookEventsCalendarExtractor.DOM_EXTRACTION_JAVASCRIPT) { jsonResult ->
                                            onFacebookWebPayloadExtracted(jsonResult.orEmpty())
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sync_facebook_events_from_webview_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventAvailable,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sync My Facebook Events",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "Sign into Facebook below, open your Events Calendar (or tap 'Add to Calendar'), then tap 'Sync My Facebook Events'.",
                            fontSize = 11.sp,
                            color = SunriseTextSecondary
                        )
                    }
                    HorizontalDivider(color = SunriseDivider)
                }

                // Threads SSO Action Bar
                if (provider == SsoProvider.THREADS) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = "login" in currentUrl,
                                    onClick = {
                                        webViewRef?.loadUrl(ThreadsWebSessionExtractor.THREADS_LOGIN_URL)
                                    },
                                    label = { Text("Threads Login", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = "threads.net" in currentUrl && "login" !in currentUrl,
                                    onClick = {
                                        webViewRef?.loadUrl(ThreadsWebSessionExtractor.THREADS_HOME_URL)
                                    },
                                    label = { Text("Feed / Profile", fontSize = 11.sp) }
                                )
                            }

                            Button(
                                onClick = {
                                    val wv = webViewRef
                                    if (wv != null) {
                                        wv.evaluateJavascript(ThreadsWebSessionExtractor.DOM_EXTRACTION_JAVASCRIPT) { jsonResult ->
                                            onThreadsWebPayloadExtracted(jsonResult.orEmpty())
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sync_threads_events_from_webview_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventAvailable,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Complete Threads SSO",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "Sign in to Threads below, then tap 'Complete Threads SSO' to link your @handle and Threads events across Sunrise Calendar.",
                            fontSize = 11.sp,
                            color = SunriseTextSecondary
                        )
                    }
                    HorizontalDivider(color = SunriseDivider)
                }

                // Instagram Login & Threads SSO Fallback Action Bar
                if (provider == SsoProvider.INSTAGRAM) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = "instagram.com/accounts/login" in currentUrl,
                                onClick = {
                                    webViewRef?.loadUrl(InstagramWebSessionExtractor.INSTAGRAM_LOGIN_URL)
                                },
                                label = { Text("Instagram Login", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = "threads.net" in currentUrl,
                                onClick = {
                                    webViewRef?.loadUrl(InstagramWebSessionExtractor.THREADS_SSO_FALLBACK_URL)
                                },
                                label = { Text("Threads SSO", fontSize = 11.sp) },
                                modifier = Modifier.testTag("webview_instagram_threads_sso_tab")
                            )
                            FilterChip(
                                selected = "instagram.com" in currentUrl && "login" !in currentUrl,
                                onClick = {
                                    webViewRef?.loadUrl(InstagramWebSessionExtractor.INSTAGRAM_HOME_URL)
                                },
                                label = { Text("Feed / Profile", fontSize = 11.sp) }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(instagramGradient)
                                .clickable {
                                    val wv = webViewRef
                                    if (wv != null) {
                                        wv.evaluateJavascript(InstagramWebSessionExtractor.DOM_EXTRACTION_JAVASCRIPT) { jsonResult ->
                                            onInstagramWebPayloadExtracted(jsonResult.orEmpty())
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("sync_instagram_events_from_webview_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventAvailable,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Complete Instagram Login & Sync Events",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        Text(
                            text = "Sign in with Instagram below (or tap 'Threads SSO' to sign in through Threads using your Instagram account), then tap Complete Instagram Login & Sync Events.",
                            fontSize = 11.sp,
                            color = SunriseTextSecondary
                        )
                    }
                    HorizontalDivider(color = SunriseDivider)
                }

                // Always-visible External Browser Fallback Strip (auto-highlights if the page has an error or blocks WebView entry)
                val hasError = !webLoadError.isNullOrBlank()
                Surface(
                    color = if (hasError) Color(0xFFFFF3E0) else Color(0xFFF8F9FB),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("webview_browser_fallback_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (hasError) Icons.Default.Warning else Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = if (hasError) SunriseCoral else brandColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (hasError) {
                                    "Page entry issue (${webLoadError.orEmpty()}) — push login to your browser instead."
                                } else {
                                    "Page not working or login blocked? Continue in your device browser."
                                },
                                fontSize = 11.sp,
                                fontWeight = if (hasError) FontWeight.Bold else FontWeight.Medium,
                                color = if (hasError) Color(0xFFB71C1C) else SunriseTextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (hasError) {
                            Button(
                                onClick = { onOpenInExternalBrowser(provider, currentUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                modifier = Modifier.testTag("webview_push_to_browser_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Open in Browser", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onOpenInExternalBrowser(provider, currentUrl) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("webview_push_to_browser_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = brandColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Open in Browser",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = brandColor
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = SunriseDivider)

                if (isLoading) {
                    LinearProgressIndicator(
                        color = brandColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }

                // Embedded In-App WebView
                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            runCatching {
                                val cm = CookieManager.getInstance()
                                cm.setAcceptCookie(true)
                                cm.setAcceptThirdPartyCookies(this, true)
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                javaScriptCanOpenWindowsAutomatically = true
                                setSupportMultipleWindows(false)
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                builtInZoomControls = true
                                displayZoomControls = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                // Strip Android WebView '; wv' marker so Instagram & Threads login pages do not block sign-in
                                userAgentString = userAgentString
                                    .replace("; wv", "")
                                    .replace("Version/4.0 ", "")
                            }
                            webViewClient = object : WebViewClient() {
                                private fun interceptUrl(targetUrl: String): Boolean {
                                    val trimmed = targetUrl.trim()
                                    if (SocialSsoPlumbingService.isSupportedSsoCallbackUri(trimmed)) {
                                        onOAuthRedirectCaptured(trimmed)
                                        return true
                                    }
                                    val lower = trimmed.lowercase()
                                    if (lower.startsWith("webcal://") ||
                                        lower.contains("facebook.com/events/ical/") ||
                                        lower.contains("facebook.com/ical/u.php") ||
                                        lower.endsWith(".ics")
                                    ) {
                                        onSubscribeIcsUrlCaptured(trimmed)
                                        return true
                                    }
                                    // Prevent native app deep links (instagram://, barcelona://, intent://, fb://) from breaking WebView login
                                    if (lower.startsWith("instagram://") ||
                                        lower.startsWith("barcelona://") ||
                                        lower.startsWith("intent://") ||
                                        lower.startsWith("fb://")
                                    ) {
                                        return true
                                    }
                                    return false
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val u = request?.url?.toString() ?: return false
                                    return interceptUrl(u)
                                }

                                @Deprecated("Deprecated in Java")
                                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                    val u = url ?: return false
                                    return interceptUrl(u)
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    isLoading = true
                                    webLoadError = null
                                    if (!url.isNullOrBlank()) currentUrl = url
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isLoading = false
                                    if (!url.isNullOrBlank()) currentUrl = url
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        webLoadError = error?.description?.toString()?.ifBlank { "Unable to load sign-in page" }
                                            ?: "Unable to load sign-in page"
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    super.onReceivedHttpError(view, request, errorResponse)
                                    val statusCode = errorResponse?.statusCode ?: 0
                                    if (request?.isForMainFrame == true && statusCode >= 400) {
                                        webLoadError = "HTTP $statusCode"
                                    }
                                }
                            }
                            loadUrl(initialUrl)
                        }
                    }
                )
            }
        }
    }
}
