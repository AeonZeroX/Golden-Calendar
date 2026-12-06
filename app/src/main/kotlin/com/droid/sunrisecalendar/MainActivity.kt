package com.droid.sunrisecalendar

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.droid.sunrisecalendar.data.AndroidSystemCalendarSyncBridge
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.FacebookEventsCalendarExtractor
import com.droid.sunrisecalendar.data.MicrosoftDeviceCodeAuthService
import com.droid.sunrisecalendar.data.OAuthClientRegistration
import com.droid.sunrisecalendar.data.PendingOAuthRequest
import com.droid.sunrisecalendar.data.RealOAuthLoginService
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.data.SunriseAlarmScheduler
import com.droid.sunrisecalendar.data.SunriseCustomTabsLauncher
import com.droid.sunrisecalendar.data.SunriseEventNotificationEngine
import com.droid.sunrisecalendar.data.SunriseGoogleSignInBridge
import com.droid.sunrisecalendar.data.ThreadsWebSessionExtractor
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.ui.CalendarViewModel
import com.droid.sunrisecalendar.ui.SunriseCalendarApp
import com.droid.sunrisecalendar.ui.theme.SunriseCalendarTheme
import com.droid.sunrisecalendar.widget.SunriseWidgetProvider
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var activeRepository: CalendarRepository? = null
    private var activeViewModel: CalendarViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val today = LocalDate.now()
        val sqliteDataSource = SqliteCalendarDataSource(applicationContext, anchorDate = today)
        val repository = CalendarRepository(dataSource = sqliteDataSource, anchorDate = today)
        activeRepository = repository

        if (repository.isOnboardingCompleted() &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }

        fun refreshWidgetsAndScheduleAlarms() {
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
            SunriseAlarmScheduler.scheduleUpcomingReminders(
                context = applicationContext,
                events = sqliteDataSource.loadEvents(),
                notifiedKeys = sqliteDataSource.loadNotifiedEventKeys()
            )
        }

        setContent {
            SunriseCalendarTheme {
                val calendarViewModel: CalendarViewModel = viewModel(
                    factory = CalendarViewModel.Factory(
                        repository = repository,
                        initialDate = today,
                        onWidgetChanged = { refreshWidgetsAndScheduleAlarms() }
                    )
                )
                activeViewModel = calendarViewModel

                SunriseCalendarApp(
                    viewModel = calendarViewModel,
                    onRefreshSystemWidget = { refreshWidgetsAndScheduleAlarms() },
                    onLaunchRealOAuthLogin = { provider, loginHint ->
                        launchRealProviderLogin(provider, loginHint)
                    },
                    onLaunchInAppLogin = { provider, loginHint ->
                        launchInAppProviderLogin(calendarViewModel, provider, loginHint)
                    },
                    onOAuthRedirectCapturedInApp = { redirectUri ->
                        calendarViewModel.closeInAppWebViewAuth()
                        handleOAuthRedirectUriString(redirectUri)
                    },
                    onExtractFacebookWebPayload = { rawBridgeJson ->
                        syncFacebookEventsFromInAppWebView(repository, calendarViewModel, rawBridgeJson)
                    },
                    onExtractThreadsWebPayload = { rawBridgeJson ->
                        syncThreadsFromInAppWebView(repository, calendarViewModel, rawBridgeJson)
                    },
                    onStartMicrosoftDeviceCodeFlow = { clientIdOverride ->
                        startMicrosoftDeviceCodeLogin(repository, calendarViewModel, clientIdOverride)
                    },
                    onSubscribeLiveIcsUrl = { url ->
                        calendarViewModel.closeInAppWebViewAuth()
                        subscribeAndSyncLiveIcsFeed(repository, calendarViewModel, url)
                    },
                    onSyncPostgresNow = {
                        triggerBackgroundCloudAndPostgresSync(repository, calendarViewModel, manualTrigger = true)
                    }
                )
            }
        }

        handleOAuthRedirectIntent(intent)
        startStartingEventToastWatcher(repository)
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                SunriseAlarmScheduler.scheduleUpcomingReminders(
                    context = applicationContext,
                    events = sqliteDataSource.loadEvents(),
                    notifiedKeys = sqliteDataSource.loadNotifiedEventKeys()
                )
            }
            delay(350)
            activeViewModel?.let { vm ->
                triggerBackgroundCloudAndPostgresSync(repository, vm, manualTrigger = false)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthRedirectIntent(intent)
    }

    private fun startStartingEventToastWatcher(repository: CalendarRepository) {
        lifecycleScope.launch {
            while (isActive) {
                val dueAlerts = withContext(Dispatchers.Default) {
                    repository.consumeDueStartingAlerts(LocalDate.now(), LocalTime.now())
                }
                dueAlerts.forEach { alert ->
                    SunriseEventNotificationEngine.triggerAndroidEventStartingToastAndNotification(
                        applicationContext,
                        alert
                    )
                }
                delay(60_000L)
            }
        }
    }

    private fun registrationFor(provider: SsoProvider): OAuthClientRegistration {
        val customClientId = activeRepository?.loadCustomOAuthClientId(provider).orEmpty().trim()
        val xmlClientId = when (provider) {
            SsoProvider.GOOGLE -> getString(R.string.google_oauth_client_id)
            SsoProvider.MICROSOFT -> getString(R.string.microsoft_oauth_client_id)
            SsoProvider.FACEBOOK -> getString(R.string.facebook_oauth_client_id)
            SsoProvider.THREADS -> getString(R.string.threads_oauth_client_id)
        }.trim()
        val clientId = customClientId.ifBlank { xmlClientId }
        val clientSecret = when (provider) {
            SsoProvider.THREADS -> getString(R.string.threads_oauth_client_secret).trim()
            SsoProvider.FACEBOOK -> getString(R.string.facebook_oauth_client_secret).trim()
            else -> ""
        }
        return OAuthClientRegistration(
            provider = provider,
            clientId = clientId,
            redirectUri = RealOAuthLoginService.DEFAULT_REDIRECT_URI,
            clientSecret = clientSecret
        )
    }

    private fun allRegistrationsMap(): Map<SsoProvider, OAuthClientRegistration> =
        SsoProvider.entries.associateWith { registrationFor(it) }

    private fun startMicrosoftDeviceCodeLogin(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        clientIdOverride: String
    ) {
        val cleanOverride = clientIdOverride.trim()
        if (cleanOverride.isNotBlank()) {
            viewModel.saveCustomOAuthClientId(SsoProvider.MICROSOFT, cleanOverride)
        }
        val activeClientId = registrationFor(SsoProvider.MICROSOFT).clientId
        lifecycleScope.launch {
            val challenge = withContext(Dispatchers.IO) {
                MicrosoftDeviceCodeAuthService.requestDeviceCode(activeClientId)
            }
            viewModel.setMicrosoftDeviceCodeChallenge(challenge)
            if (!challenge.isValid) {
                val err = challenge.error.ifBlank { "Unable to start Microsoft 365 Device Code sign-in" }
                viewModel.reportStatus(err)
                SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, err)
                return@launch
            }
            SunriseCustomTabsLauncher.launchOAuthUrl(this@MainActivity, challenge.verificationUri)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(
                applicationContext,
                "Enter Microsoft 365 code ${challenge.userCode} at microsoft.com/devicelogin"
            )
            val pollIntervalMs = (challenge.intervalSeconds.coerceIn(3, 15)) * 1_000L
            val deadlineMs = System.currentTimeMillis() + (challenge.expiresInSeconds * 1_000L)
            while (isActive && System.currentTimeMillis() < deadlineMs) {
                delay(pollIntervalMs)
                val polled = withContext(Dispatchers.IO) {
                    MicrosoftDeviceCodeAuthService.pollTokenOnce(activeClientId, challenge.deviceCode)
                }
                if (polled.isSuccess) {
                    val syncMsg = withContext(Dispatchers.IO) {
                        val profile = RealOAuthLoginService.fetchAccountProfile(SsoProvider.MICROSOFT, polled.accessToken)
                        withContext(Dispatchers.Main) {
                            viewModel.setMicrosoftDeviceCodeChallenge(null)
                            viewModel.completeRealOAuthLogin(SsoProvider.MICROSOFT, profile, polled)
                        }
                        val count = repository.syncLiveCloudCalendars(registrations = allRegistrationsMap())
                        SunriseAlarmScheduler.scheduleUpcomingReminders(applicationContext, repository.rawEvents.value)
                        "Signed in to Microsoft 365 (${profile.email.ifBlank { profile.displayName }}) · synced $count items"
                    }
                    viewModel.refreshFromRepository(syncMsg)
                    SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, syncMsg)
                    SunriseWidgetProvider.refreshAllWidgets(applicationContext)
                    return@launch
                }
                val errLower = polled.error.lowercase()
                if ("authorization_pending" !in errLower && "slow_down" !in errLower && polled.error.isNotBlank()) {
                    viewModel.setMicrosoftDeviceCodeChallenge(null)
                    viewModel.reportStatus(polled.error)
                    return@launch
                }
            }
        }
    }

    private fun subscribeAndSyncLiveIcsFeed(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        icsUrl: String
    ) {
        val clean = icsUrl.trim()
        if (clean.isBlank()) return
        lifecycleScope.launch {
            viewModel.setPostgresSyncInProgress(true)
            val count = withContext(Dispatchers.IO) {
                val imported = repository.subscribeAndSyncIcsUrl(clean)
                SunriseAlarmScheduler.scheduleUpcomingReminders(applicationContext, repository.rawEvents.value)
                imported
            }
            viewModel.setPostgresSyncInProgress(false)
            val msg = if (count > 0) {
                "Synced $count events from live calendar ICS feed"
            } else {
                "Saved ICS subscription · check URL or network if 0 events appeared"
            }
            viewModel.refreshFromRepository(msg)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
        }
    }

    private fun launchInAppProviderLogin(
        viewModel: CalendarViewModel,
        provider: SsoProvider,
        loginHint: String
    ) {
        val registration = registrationFor(provider)
        val request = RealOAuthLoginService.buildAuthorizationRequest(registration, loginHint)
        savePendingOAuthRequest(request)
        val targetUrl = when {
            request.usesRealOAuth -> request.authorizationUrl
            provider == SsoProvider.FACEBOOK -> FacebookEventsCalendarExtractor.FACEBOOK_EVENTS_CALENDAR_URL
            provider == SsoProvider.THREADS -> ThreadsWebSessionExtractor.THREADS_LOGIN_URL
            provider == SsoProvider.MICROSOFT -> "https://outlook.live.com/calendar/"
            else -> request.authorizationUrl
        }
        viewModel.openInAppWebViewAuth(provider, targetUrl)
    }

    private fun syncThreadsFromInAppWebView(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        rawBridgeJson: String
    ) {
        lifecycleScope.launch {
            viewModel.setPostgresSyncInProgress(true)
            val (handle, imported) = withContext(Dispatchers.IO) {
                val res = repository.syncThreadsFromWebPayload(rawBridgeJson)
                SunriseAlarmScheduler.scheduleUpcomingReminders(applicationContext, repository.rawEvents.value)
                res
            }
            viewModel.setPostgresSyncInProgress(false)
            viewModel.closeInAppWebViewAuth()
            val msg = if (imported > 0) {
                "Threads SSO active ($handle) · synced $imported Threads events"
            } else {
                "Threads SSO active ($handle) · ready across Sunrise Calendar"
            }
            viewModel.refreshFromRepository(msg)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
        }
    }

    private fun syncFacebookEventsFromInAppWebView(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        rawBridgeJson: String
    ) {
        lifecycleScope.launch {
            viewModel.setPostgresSyncInProgress(true)
            val imported = withContext(Dispatchers.IO) {
                val count = repository.syncFacebookEventsCalendarFromWebPayload(rawBridgeJson)
                SunriseAlarmScheduler.scheduleUpcomingReminders(applicationContext, repository.rawEvents.value)
                count
            }
            viewModel.setPostgresSyncInProgress(false)
            viewModel.closeInAppWebViewAuth()
            val msg = if (imported > 0) {
                "Synced $imported events from Facebook Events Calendar"
            } else {
                "Connected to Facebook Events Calendar · tap 'Add to Calendar' or open your Upcoming Events list to import"
            }
            viewModel.refreshFromRepository(msg)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
        }
    }

    private fun launchRealProviderLogin(provider: SsoProvider, loginHint: String) {
        val registration = registrationFor(provider)
        if (provider == SsoProvider.FACEBOOK || (provider == SsoProvider.THREADS && !registration.isConfigured)) {
            activeViewModel?.let { vm ->
                launchInAppProviderLogin(vm, provider, loginHint)
                return
            }
        }
        val request = RealOAuthLoginService.buildAuthorizationRequest(registration, loginHint)
        savePendingOAuthRequest(request)
        val launched = SunriseCustomTabsLauncher.launchOAuthUrl(this, request.authorizationUrl)
        if (launched) {
            val msg = if (request.usesRealOAuth) {
                "Opened ${provider.providerName} OAuth login in Chrome Custom Tab"
            } else {
                "Opened ${provider.providerName} real login page in Chrome Custom Tab (${provider.realLoginPageUrl})"
            }
            activeViewModel?.reportStatus(msg)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
        } else {
            activeViewModel?.reportStatus("No browser found to open ${provider.realLoginPageUrl}")
        }
    }

    private fun handleOAuthRedirectIntent(intent: Intent?) {
        val uriStr = intent?.data?.toString() ?: return
        handleOAuthRedirectUriString(uriStr)
    }

    private fun handleOAuthRedirectUriString(rawUriString: String) {
        val data = runCatching { Uri.parse(rawUriString) }.getOrNull() ?: return
        val isAppRedirect = data.scheme == "com.droid.sunrisecalendar" && data.path == "/oauth2redirect"
        val isFbRedirect = data.scheme?.startsWith("fb") == true && data.host == "authorize"
        if (!isAppRedirect && !isFbRedirect) return
        val pending = loadPendingOAuthRequest() ?: return
        clearPendingOAuthRequest()

        val codeResult = RealOAuthLoginService.parseAuthorizationRedirect(rawUriString, pending.state)
        if (codeResult.isFailure) {
            val errMsg = codeResult.exceptionOrNull()?.message ?: "OAuth login cancelled"
            activeViewModel?.reportStatus(errMsg)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, errMsg)
            return
        }

        val code = codeResult.getOrThrow()
        val registration = registrationFor(pending.provider)
        val repository = activeRepository ?: return

        lifecycleScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                val shortLivedTokenResult = RealOAuthLoginService.exchangeCodeForToken(
                    registration = registration,
                    code = code,
                    codeVerifier = pending.codeVerifier
                )
                if (!shortLivedTokenResult.isSuccess) {
                    return@withContext Result.failure<String>(
                        IllegalStateException(shortLivedTokenResult.error.ifBlank { "Token exchange failed" })
                    )
                }
                val tokenResult = RealOAuthLoginService.exchangeForLongLivedToken(
                    registration = registration,
                    shortLivedResult = shortLivedTokenResult
                )
                val fetchedProfile = RealOAuthLoginService.fetchAccountProfile(pending.provider, tokenResult.accessToken)
                val profile = if (
                    pending.provider == SsoProvider.GOOGLE &&
                    fetchedProfile.email.isBlank() &&
                    tokenResult.idToken.isNotBlank()
                ) {
                    SunriseGoogleSignInBridge.parseGoogleIdTokenJwt(tokenResult.idToken)
                } else {
                    fetchedProfile
                }
                withContext(Dispatchers.Main) {
                    activeViewModel?.completeRealOAuthLogin(pending.provider, profile, tokenResult)
                }
                val cloudCount = repository.syncLiveCloudCalendars(registrations = allRegistrationsMap())
                if (repository.loadPostgresSyncStatus().isConfigured) {
                    repository.syncWithPostgresql()
                }
                Result.success("Signed in to ${pending.provider.providerName} · synced $cloudCount cloud items")
            }
            val msg = outcome.getOrElse { it.message ?: "OAuth sync failed" }
            activeViewModel?.refreshFromRepository(msg)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
        }
    }

    private fun triggerBackgroundCloudAndPostgresSync(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        manualTrigger: Boolean
    ) {
        lifecycleScope.launch {
            val hasDeviceCalendarPerm = AndroidSystemCalendarSyncBridge.hasCalendarPermissions(applicationContext)
            val hasContactsPerm = AndroidSystemCalendarSyncBridge.hasContactsPermission(applicationContext)
            val hasCloudToken = SsoProvider.entries.any { repository.hasRealOAuthToken(it) }
            val hasIcsFeed = repository.hasSubscribedIcsUrls()
            val pgConfigured = repository.loadPostgresSyncStatus().isConfigured
            if (!hasDeviceCalendarPerm && !hasContactsPerm && !hasCloudToken && !hasIcsFeed && !pgConfigured && !manualTrigger) return@launch

            viewModel.setPostgresSyncInProgress(true)
            val statusMessage = withContext(Dispatchers.IO) {
                val deviceSynced = if (hasDeviceCalendarPerm) {
                    repository.discoverAndSyncDeviceCalendars(applicationContext)
                } else 0
                if (hasContactsPerm) {
                    repository.syncDeviceOutlookAndSystemContacts(applicationContext)
                }
                val cloudSynced = if (hasCloudToken || hasIcsFeed) {
                    repository.syncLiveCloudCalendars(registrations = allRegistrationsMap())
                } else 0
                val totalExternal = deviceSynced + cloudSynced
                val pgStatus = if (pgConfigured) repository.syncWithPostgresql() else repository.loadPostgresSyncStatus()
                SunriseAlarmScheduler.scheduleUpcomingReminders(
                    context = applicationContext,
                    events = repository.rawEvents.value
                )
                when {
                    pgConfigured && totalExternal > 0 -> "Synced $totalExternal calendar items & ${pgStatus.lastSyncLabel}"
                    pgConfigured -> pgStatus.lastSyncLabel
                    deviceSynced > 0 && cloudSynced > 0 -> "Synced $deviceSynced device & $cloudSynced cloud calendar events"
                    deviceSynced > 0 -> "Synced $deviceSynced events from calendars on this device"
                    cloudSynced > 0 -> "Synced $cloudSynced real cloud calendar items"
                    else -> "Up to date · Schedule saved on-device"
                }
            }
            viewModel.setPostgresSyncInProgress(false)
            viewModel.refreshFromRepository(statusMessage)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
            if (manualTrigger) {
                SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, statusMessage)
            }
        }
    }

    private fun savePendingOAuthRequest(request: PendingOAuthRequest) {
        getSharedPreferences(OAUTH_PREFS, Context.MODE_PRIVATE).edit()
            .putString("provider", request.provider.name)
            .putString("state", request.state)
            .putString("code_verifier", request.codeVerifier)
            .putString("redirect_uri", request.redirectUri)
            .putString("auth_url", request.authorizationUrl)
            .putBoolean("uses_real_oauth", request.usesRealOAuth)
            .apply()
    }

    private fun loadPendingOAuthRequest(): PendingOAuthRequest? {
        val prefs = getSharedPreferences(OAUTH_PREFS, Context.MODE_PRIVATE)
        val providerName = prefs.getString("provider", null) ?: return null
        val provider = runCatching { SsoProvider.valueOf(providerName) }.getOrNull() ?: return null
        return PendingOAuthRequest(
            provider = provider,
            state = prefs.getString("state", "") ?: "",
            codeVerifier = prefs.getString("code_verifier", "") ?: "",
            redirectUri = prefs.getString("redirect_uri", RealOAuthLoginService.DEFAULT_REDIRECT_URI)
                ?: RealOAuthLoginService.DEFAULT_REDIRECT_URI,
            authorizationUrl = prefs.getString("auth_url", "") ?: "",
            usesRealOAuth = prefs.getBoolean("uses_real_oauth", false)
        )
    }

    private fun clearPendingOAuthRequest() {
        getSharedPreferences(OAUTH_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    companion object {
        private const val OAUTH_PREFS = "sunrise_pending_oauth"
    }
}
