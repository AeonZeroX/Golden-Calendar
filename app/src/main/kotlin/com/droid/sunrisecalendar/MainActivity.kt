package com.droid.sunrisecalendar

import android.Manifest
import android.app.assist.AssistContent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.droid.sunrisecalendar.data.AndroidSystemCalendarSyncBridge
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.DefaultCalendarIntentService
import com.droid.sunrisecalendar.data.GoldenCalendarIntentRequest
import com.droid.sunrisecalendar.data.FacebookEventsCalendarExtractor
import com.droid.sunrisecalendar.data.InstagramWebSessionExtractor
import com.droid.sunrisecalendar.data.LiveWeatherService
import com.droid.sunrisecalendar.data.MicrosoftDeviceCodeAuthService
import com.droid.sunrisecalendar.data.OAuthClientRegistration
import com.droid.sunrisecalendar.data.PasskeyCredentialManagerService
import com.droid.sunrisecalendar.data.PasskeyProviderSystem
import com.droid.sunrisecalendar.data.PendingOAuthRequest
import com.droid.sunrisecalendar.data.RealOAuthLoginService
import com.droid.sunrisecalendar.data.SocialSsoPlumbingService
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.data.SunriseAlarmScheduler
import com.droid.sunrisecalendar.data.SunriseCustomTabsLauncher
import com.droid.sunrisecalendar.data.SunriseEventNotificationEngine
import com.droid.sunrisecalendar.data.SunriseGoogleSignInBridge
import com.droid.sunrisecalendar.data.ThreadsWebSessionExtractor
import com.droid.sunrisecalendar.data.WearOsCompanionSyncService
import com.droid.sunrisecalendar.model.BrowserLoginHandoff
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.SocialLoginConfirmation
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.ui.CalendarViewModel
import com.droid.sunrisecalendar.ui.SunriseCalendarApp
import com.droid.sunrisecalendar.ui.theme.SunriseCalendarTheme
import com.droid.sunrisecalendar.widget.SunriseWidgetProvider
import java.io.FileOutputStream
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
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null
    private var pendingWidgetIntent: Intent? = null
    private var pendingCalendarRequest: GoldenCalendarIntentRequest? = null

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
            activeViewModel?.let { vm ->
                syncToPixelWatchAsync(repository, vm, showToast = false)
            }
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

                LaunchedEffect(calendarViewModel) {
                    pendingWidgetIntent?.let { pending ->
                        pendingWidgetIntent = null
                        dispatchWidgetIntent(calendarViewModel, pending)
                    }
                    pendingCalendarRequest?.let { pending ->
                        pendingCalendarRequest = null
                        dispatchCalendarRequest(repository, calendarViewModel, pending)
                    }
                    calendarViewModel.setDefaultCalendarAppStatus(
                        DefaultCalendarIntentService.isDefaultCalendarApp(this@MainActivity)
                    )
                    // National Holidays: seed/refresh green holiday events for the chosen country on launch
                    withContext(Dispatchers.IO) { repository.ensureNationalHolidays() }
                    calendarViewModel.refreshFromRepository(null)
                }

                SunriseCalendarApp(
                    viewModel = calendarViewModel,
                    onRefreshSystemWidget = { refreshWidgetsAndScheduleAlarms() },
                    onLaunchRealOAuthLogin = { provider, loginHint ->
                        launchRealProviderLogin(provider, loginHint)
                    },
                    onPushLoginToBrowser = { provider, loginHintOrUrl ->
                        pushLoginToExternalBrowser(calendarViewModel, provider, loginHintOrUrl)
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
                    onExtractInstagramWebPayload = { rawBridgeJson ->
                        syncInstagramFromInAppWebView(repository, calendarViewModel, rawBridgeJson)
                    },
                    onAutoDetectWeatherLocation = {
                        autoDetectCurrentWeatherLocation(calendarViewModel)
                    },
                    onSearchWeatherCity = { query ->
                        searchAndSetWeatherCity(calendarViewModel, query)
                    },
                    onRefreshLiveWeather = {
                        refreshLiveWeatherAsync(calendarViewModel, forceRefresh = true, showToast = true)
                    },
                    onOpenNewWindow = {
                        openAdjacentWindow()
                    },
                    onPrintSchedulePdf = {
                        printCurrentSchedulePdf()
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
                    },
                    onSyncToWearWatch = {
                        syncToPixelWatchAsync(repository, calendarViewModel, showToast = true)
                    },
                    onCreateSystemPasskey = { providerSystem ->
                        launchSystemPasskeyCreation(calendarViewModel, providerSystem)
                    },
                    onSignInSystemPasskey = { providerSystem ->
                        launchSystemPasskeySignIn(calendarViewModel, providerSystem)
                    }
                )
            }
        }

        registerConnectivityMonitor()
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
        startStartingEventToastWatcher(repository)
        startHourlyWeatherRefreshLoop()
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

    override fun onResume() {
        super.onResume()
        activeViewModel?.let { vm ->
            refreshLiveWeatherAsync(vm, forceRefresh = false, showToast = false)
            vm.setDefaultCalendarAppStatus(DefaultCalendarIntentService.isDefaultCalendarApp(this))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onDestroy() {
        connectivityCallback?.let { cb ->
            runCatching {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                cm?.unregisterNetworkCallback(cb)
            }
        }
        connectivityCallback = null
        super.onDestroy()
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>?,
        menu: Menu?,
        deviceId: Int
    ) {
        val navGroup = KeyboardShortcutGroup(
            "Golden Calendar · Desktop & Calendar Shortcuts",
            listOf(
                KeyboardShortcutInfo("New Event", KeyEvent.KEYCODE_N, KeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Jump to Today", KeyEvent.KEYCODE_T, KeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Search Calendar", KeyEvent.KEYCODE_F, KeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Toggle Dark Mode", KeyEvent.KEYCODE_D, KeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Open Settings", KeyEvent.KEYCODE_COMMA, KeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Open Second Window", KeyEvent.KEYCODE_N, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON),
                KeyboardShortcutInfo("Print Schedule (PDF)", KeyEvent.KEYCODE_P, KeyEvent.META_CTRL_ON),
                KeyboardShortcutInfo("Agenda View", KeyEvent.KEYCODE_1, KeyEvent.META_ALT_ON),
                KeyboardShortcutInfo("Day View", KeyEvent.KEYCODE_2, KeyEvent.META_ALT_ON),
                KeyboardShortcutInfo("Week View", KeyEvent.KEYCODE_3, KeyEvent.META_ALT_ON),
                KeyboardShortcutInfo("Month View", KeyEvent.KEYCODE_4, KeyEvent.META_ALT_ON)
            )
        )
        data?.add(navGroup)
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        val state = activeViewModel?.uiState?.value ?: return
        outContent.webUri = Uri.parse("https://calendar.google.com/calendar/r/day/${state.selectedDate.year}/${state.selectedDate.monthValue}/${state.selectedDate.dayOfMonth}")
    }

    private fun registerConnectivityMonitor() {
        runCatching {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val activeNet = cm.activeNetwork
            val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
            val initiallyOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            activeViewModel?.setOfflineStatus(!initiallyOnline)
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    runOnUiThread { activeViewModel?.setOfflineStatus(false) }
                }
                override fun onLost(network: Network) {
                    runOnUiThread { activeViewModel?.setOfflineStatus(true) }
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            connectivityCallback = callback
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == SunriseWidgetProvider.ACTION_WIDGET_ADD_EVENT ||
            intent.action == SunriseWidgetProvider.ACTION_WIDGET_OPEN_EVENT
        ) {
            val vm = activeViewModel
            if (vm != null) {
                dispatchWidgetIntent(vm, intent)
            } else {
                pendingWidgetIntent = Intent(intent)
            }
            return
        }
        val dataUri = intent.data
        val calendarRequest = DefaultCalendarIntentService.parse(intent)
        if (calendarRequest != null && calendarRequest !is GoldenCalendarIntentRequest.ImportIcsFile) {
            val vm = activeViewModel
            val repo = activeRepository
            if (vm != null && repo != null) {
                dispatchCalendarRequest(repo, vm, calendarRequest)
            } else {
                pendingCalendarRequest = calendarRequest
            }
            return
        }
        if (dataUri != null && (calendarRequest is GoldenCalendarIntentRequest.ImportIcsFile ||
                intent.type == "text/calendar" || dataUri.toString().endsWith(".ics", ignoreCase = true))
        ) {
            lifecycleScope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        contentResolver.openInputStream(dataUri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                }
                if (content.contains("BEGIN:VCALENDAR")) {
                    activeViewModel?.importIcsContent(content, dataUri.lastPathSegment ?: "calendar.ics")
                    SunriseEventNotificationEngine.triggerAndroidCustomToast(
                        applicationContext,
                        "Imported .ics calendar file into Golden Calendar"
                    )
                }
            }
            return
        }
        handleOAuthRedirectIntent(intent)
    }

    private fun dispatchCalendarRequest(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        request: GoldenCalendarIntentRequest
    ) {
        when (request) {
            is GoldenCalendarIntentRequest.OpenApp -> Unit
            is GoldenCalendarIntentRequest.OpenDate -> viewModel.openDateFromCalendarIntent(request.date)
            is GoldenCalendarIntentRequest.OpenYearDatePicker -> {
                viewModel.openDateFromCalendarIntent(request.date, "Opened Year Calendar Picker for ${request.date}")
                viewModel.openYearDatePicker(request.date)
            }
            is GoldenCalendarIntentRequest.CreateCalendar -> {
                viewModel.addCustomCalendar(name = request.name, colorHex = request.colorHex)
            }
            is GoldenCalendarIntentRequest.InsertEvent -> viewModel.openCreateEventFromCalendarIntent(request.prefill)
            is GoldenCalendarIntentRequest.OpenGoldenEvent -> viewModel.openEventFromWidget(request.eventId, request.fallbackDate)
            is GoldenCalendarIntentRequest.ViewSystemEvent -> {
                lifecycleScope.launch {
                    val (date, title) = withContext(Dispatchers.IO) {
                        DefaultCalendarIntentService.lookupSystemEventDate(applicationContext, request.systemEventId, request.fallbackDate)
                    }
                    val matched = repository.rawEvents.value.firstOrNull { ev ->
                        ev.date == date && title.isNotBlank() && ev.title.equals(title, ignoreCase = true)
                    }
                    if (matched != null) {
                        viewModel.openEventFromWidget(matched.id, date)
                    } else {
                        viewModel.openDateFromCalendarIntent(
                            date,
                            if (title.isNotBlank()) "Opened \"$title\" ($date) in Golden Calendar" else "Opened $date in Golden Calendar"
                        )
                    }
                }
            }
            is GoldenCalendarIntentRequest.SubscribeFeed -> {
                viewModel.openDateFromCalendarIntent(LocalDate.now(), "Subscribing to calendar feed in Golden Calendar…")
                subscribeAndSyncLiveIcsFeed(repository, viewModel, request.httpsUrl)
            }
            is GoldenCalendarIntentRequest.ImportIcsFile -> Unit
        }
        viewModel.setDefaultCalendarAppStatus(DefaultCalendarIntentService.isDefaultCalendarApp(this))
    }

    private fun dispatchWidgetIntent(viewModel: CalendarViewModel, intent: Intent) {
        val dateExtra = intent.getStringExtra(SunriseWidgetProvider.EXTRA_WIDGET_EVENT_DATE)
        val targetDate = runCatching { LocalDate.parse(dateExtra) }.getOrElse { LocalDate.now() }
        when (intent.action) {
            SunriseWidgetProvider.ACTION_WIDGET_ADD_EVENT -> {
                viewModel.openCreateEventFromWidget(targetDate)
            }
            SunriseWidgetProvider.ACTION_WIDGET_OPEN_EVENT -> {
                val eventId = intent.getStringExtra(SunriseWidgetProvider.EXTRA_WIDGET_EVENT_ID).orEmpty()
                if (eventId.isNotBlank()) {
                    viewModel.openEventFromWidget(eventId, targetDate)
                } else {
                    viewModel.selectDate(targetDate)
                }
            }
        }
        intent.action = null
    }

    private fun openAdjacentWindow() {
        runCatching {
            val windowIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                )
            }
            startActivity(windowIntent)
        }
    }

    /** Prints the active schedule via Android's PrintManager using this Activity Context (Tier 1 Printing Support). */
    private fun printCurrentSchedulePdf() {
        val state = activeViewModel?.uiState?.value ?: return
        runCatching {
            val printManager = getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            val jobName = "Golden Calendar Schedule - ${state.selectedDate}"
            val eventsToPrint = state.visibleEvents.take(40)
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("golden_calendar_schedule_${state.selectedDate}.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val doc = PdfDocument()
                    try {
                        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                        val page = doc.startPage(pageInfo)
                        val canvas = page.canvas
                        val titlePaint = Paint().apply {
                            color = AndroidColor.BLACK
                            textSize = 18f
                            isFakeBoldText = true
                        }
                        val subPaint = Paint().apply {
                            color = AndroidColor.DKGRAY
                            textSize = 11f
                        }
                        val bodyPaint = Paint().apply {
                            color = AndroidColor.BLACK
                            textSize = 11f
                        }
                        canvas.drawText("Golden Calendar · Schedule (${state.selectedDate})", 40f, 52f, titlePaint)
                        canvas.drawText("Weather: ${state.selectedDateWeather.locationName} · ${state.selectedDateWeather.summary}", 40f, 72f, subPaint)
                        var y = 104f
                        if (eventsToPrint.isEmpty()) {
                            canvas.drawText("No scheduled events in current range.", 40f, y, bodyPaint)
                        } else {
                            eventsToPrint.forEach { ev ->
                                if (y > 800f) return@forEach
                                val range = CalendarDateUtils.formatTimeRange(ev.startTime, ev.endTime, ev.isAllDay)
                                canvas.drawText("${ev.date}  $range  ·  ${ev.title} (${ev.platform.badgeLabel})", 40f, y, bodyPaint)
                                y += 18f
                            }
                        }
                        doc.finishPage(page)
                        FileOutputStream(destination.fileDescriptor).use { out -> doc.writeTo(out) }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    } finally {
                        doc.close()
                    }
                }
            }
            printManager.print(jobName, adapter, null)
        }
    }

    /**
     * Automatically pulls fresh live weather on startup (if stale) and every 1 hour while the app is open,
     * keeping both the front-page weather bar and Android home screen widgets up to date.
     */
    private fun startHourlyWeatherRefreshLoop() {
        lifecycleScope.launch {
            delay(600L)
            while (isActive) {
                activeViewModel?.let { vm ->
                    refreshLiveWeatherAsync(vm, forceRefresh = false, showToast = false)
                }
                delay(LiveWeatherService.HOURLY_REFRESH_INTERVAL_MS)
            }
        }
    }

    /**
     * Pulls live weather off the main thread (Dispatchers.IO) when `forceRefresh` is requested or
     * once per hour (`HOURLY_REFRESH_INTERVAL_MS`), caches the result, and updates UI + home screen widgets.
     */
    private fun refreshLiveWeatherAsync(
        viewModel: CalendarViewModel,
        forceRefresh: Boolean = false,
        showToast: Boolean = false
    ) {
        val state = viewModel.uiState.value
        val appConfig = state.appCustomization
        val date = state.selectedDate
        val isDue = LiveWeatherService.isWeatherRefreshDue(
            date = date,
            latitude = appConfig.weatherLatitude,
            longitude = appConfig.weatherLongitude,
            useCelsius = appConfig.useCelsius
        )
        if (!forceRefresh && !isDue) return

        lifecycleScope.launch {
            val liveWeather = withContext(Dispatchers.IO) {
                // Always populate the 7-day window anchored at today first so every day in the upcoming week has accurate data
                val queryDate = if (LiveWeatherService.isWithinSevenDayForecastWindow(date, state.today)) date else state.today
                val fetched = LiveWeatherService.fetchLiveWeather(
                    date = queryDate,
                    locationName = appConfig.weatherLocationName,
                    latitude = appConfig.weatherLatitude,
                    longitude = appConfig.weatherLongitude,
                    useCelsius = appConfig.useCelsius,
                    openWeatherApiKey = appConfig.openWeatherApiKey,
                    allowNetwork = true,
                    forceRefresh = forceRefresh,
                    referenceToday = state.today
                )
                if (queryDate == date) {
                    fetched
                } else {
                    LiveWeatherService.buildBeyondForecastHorizonWeather(
                        date = date,
                        referenceToday = state.today,
                        locationName = appConfig.weatherLocationName,
                        latitude = appConfig.weatherLatitude,
                        longitude = appConfig.weatherLongitude
                    )
                }
            }
            viewModel.applyFetchedLiveWeather(
                liveWeather = liveWeather,
                statusMessage = if (liveWeather.isLiveSynced) {
                    "Live weather updated: ${liveWeather.locationName} · ${liveWeather.summary}"
                } else {
                    "Weather offline fallback for ${liveWeather.locationName}"
                }
            )
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
            if (showToast) {
                SunriseEventNotificationEngine.triggerAndroidCustomToast(
                    applicationContext,
                    if (liveWeather.isLiveSynced) {
                        "Live weather updated: ${liveWeather.summary}"
                    } else {
                        "Unable to reach weather API — showing cached/offline forecast"
                    }
                )
            }
        }
    }

    private fun autoDetectCurrentWeatherLocation(viewModel: CalendarViewModel) {
        lifecycleScope.launch {
            viewModel.setDetectingWeatherLocation(true)
            val detected = withContext(Dispatchers.IO) {
                LiveWeatherService.detectCurrentLocation(applicationContext, allowNetwork = true)
            }
            if (detected != null) {
                val updatedWeather = withContext(Dispatchers.IO) {
                    LiveWeatherService.fetchLiveWeather(
                        date = viewModel.uiState.value.selectedDate,
                        locationName = detected.locationName,
                        latitude = detected.latitude,
                        longitude = detected.longitude,
                        useCelsius = viewModel.uiState.value.appCustomization.useCelsius,
                        openWeatherApiKey = viewModel.uiState.value.appCustomization.openWeatherApiKey,
                        allowNetwork = true,
                        forceRefresh = true
                    )
                }
                viewModel.applyDetectedWeatherLocation(detected, allowNetwork = false)
                viewModel.applyFetchedLiveWeather(
                    liveWeather = updatedWeather,
                    statusMessage = "Weather updated to ${updatedWeather.locationName} (${updatedWeather.summary})"
                )
                SunriseEventNotificationEngine.triggerAndroidCustomToast(
                    applicationContext,
                    "Live weather updated to ${detected.locationName}"
                )
            } else {
                viewModel.setDetectingWeatherLocation(false)
                val msg = "Unable to auto-detect location right now — search any city or grant location permission"
                viewModel.reportStatus(msg)
                SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
            }
        }
    }

    private fun searchAndSetWeatherCity(viewModel: CalendarViewModel, query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        lifecycleScope.launch {
            viewModel.setDetectingWeatherLocation(true)
            val found = withContext(Dispatchers.IO) {
                LiveWeatherService.searchCityLocation(clean, allowNetwork = true)
            }
            if (found != null) {
                val state = viewModel.uiState.value
                val queryDate = if (LiveWeatherService.isWithinSevenDayForecastWindow(state.selectedDate, state.today)) {
                    state.selectedDate
                } else {
                    state.today
                }
                val liveWeather = withContext(Dispatchers.IO) {
                    val fetched = LiveWeatherService.fetchLiveWeather(
                        date = queryDate,
                        locationName = found.locationName,
                        latitude = found.latitude,
                        longitude = found.longitude,
                        useCelsius = state.appCustomization.useCelsius,
                        openWeatherApiKey = state.appCustomization.openWeatherApiKey,
                        allowNetwork = true,
                        forceRefresh = true,
                        referenceToday = state.today
                    )
                    if (queryDate == state.selectedDate) fetched else LiveWeatherService.buildBeyondForecastHorizonWeather(
                        date = state.selectedDate,
                        referenceToday = state.today,
                        locationName = found.locationName,
                        latitude = found.latitude,
                        longitude = found.longitude
                    )
                }
                viewModel.applyDetectedWeatherLocation(found, allowNetwork = false)
                viewModel.applyFetchedLiveWeather(
                    liveWeather = liveWeather,
                    statusMessage = "Linked day-to-day calendar weather to ${found.locationName} (${liveWeather.summary})"
                )
                SunriseEventNotificationEngine.triggerAndroidCustomToast(
                    applicationContext,
                    "7-day calendar weather linked to ${found.locationName}"
                )
            } else {
                viewModel.setDetectingWeatherLocation(false)
                viewModel.updateCustomWeatherLocation(
                    locationName = clean,
                    latitude = viewModel.uiState.value.appCustomization.weatherLatitude,
                    longitude = viewModel.uiState.value.appCustomization.weatherLongitude,
                    allowNetwork = false
                )
                refreshLiveWeatherAsync(viewModel, forceRefresh = true, showToast = false)
            }
        }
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
            SsoProvider.INSTAGRAM -> getString(R.string.instagram_oauth_client_id)
        }.trim()
        val clientId = customClientId.ifBlank { xmlClientId }
        val clientSecret = when (provider) {
            SsoProvider.THREADS -> getString(R.string.threads_oauth_client_secret).trim()
            SsoProvider.INSTAGRAM -> getString(R.string.instagram_oauth_client_secret).trim()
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
        val useThreadsSsoFallback = provider == SsoProvider.INSTAGRAM && loginHint.equals("__threads_sso__", ignoreCase = true)
        val cleanHint = if (useThreadsSsoFallback) "" else loginHint
        val request = if (provider == SsoProvider.INSTAGRAM && !useThreadsSsoFallback) {
            RealOAuthLoginService.buildInstagramWithThreadsFallbackRequest(
                instagramRegistration = registrationFor(SsoProvider.INSTAGRAM),
                threadsRegistration = registrationFor(SsoProvider.THREADS),
                loginHint = cleanHint
            )
        } else {
            val regProvider = if (useThreadsSsoFallback) SsoProvider.THREADS else provider
            RealOAuthLoginService.buildAuthorizationRequest(registrationFor(regProvider), cleanHint)
        }
        savePendingOAuthRequest(request)
        val targetUrl = when {
            useThreadsSsoFallback && request.usesRealOAuth -> request.authorizationUrl
            useThreadsSsoFallback -> InstagramWebSessionExtractor.THREADS_SSO_FALLBACK_URL
            request.usesRealOAuth -> request.authorizationUrl
            provider == SsoProvider.FACEBOOK -> FacebookEventsCalendarExtractor.FACEBOOK_EVENTS_CALENDAR_URL
            provider == SsoProvider.THREADS -> ThreadsWebSessionExtractor.THREADS_LOGIN_URL
            provider == SsoProvider.INSTAGRAM -> InstagramWebSessionExtractor.INSTAGRAM_LOGIN_URL
            provider == SsoProvider.MICROSOFT -> "https://outlook.live.com/calendar/"
            else -> request.authorizationUrl
        }
        viewModel.openInAppWebViewAuth(provider, targetUrl)
    }

    private fun syncInstagramFromInAppWebView(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        rawBridgeJson: String
    ) {
        lifecycleScope.launch {
            viewModel.setPostgresSyncInProgress(true)
            val (handle, imported) = withContext(Dispatchers.IO) {
                val res = repository.syncInstagramFromWebPayload(rawBridgeJson)
                SunriseAlarmScheduler.scheduleUpcomingReminders(applicationContext, repository.rawEvents.value)
                res
            }
            val igSession = repository.loadSocialAuthSessions().firstOrNull { it.provider == SsoProvider.INSTAGRAM }
            val linked = if (igSession?.authModeLabel?.contains("Threads", ignoreCase = true) == true) {
                listOf(SsoProvider.INSTAGRAM, SsoProvider.THREADS)
            } else {
                listOf(SsoProvider.INSTAGRAM)
            }
            viewModel.setPostgresSyncInProgress(false)
            viewModel.closeInAppWebViewAuth()
            val msg = if (imported > 0) {
                "Instagram API connected ($handle) · synced $imported calendar events"
            } else {
                "Instagram API connected ($handle) · ready to sync events"
            }
            viewModel.refreshFromRepository(msg)
            viewModel.showSocialLoginConfirmation(
                SocialLoginConfirmation(
                    provider = SsoProvider.INSTAGRAM,
                    accountHandle = handle,
                    authMethodLabel = igSession?.authModeLabel ?: "Instagram API SSO",
                    syncedEventsCount = igSession?.syncedEventsCount ?: imported,
                    linkedProviders = linked,
                    ssoTokenStatus = if (linked.size > 1) "Instagram + Threads SSO Active" else "Instagram SSO Active"
                )
            )
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
        }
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
            val threadsSession = repository.loadSocialAuthSessions().firstOrNull { it.provider == SsoProvider.THREADS }
            viewModel.setPostgresSyncInProgress(false)
            viewModel.closeInAppWebViewAuth()
            val msg = if (imported > 0) {
                "Threads SSO active ($handle) · synced $imported Threads events"
            } else {
                "Threads SSO active ($handle) · ready across Golden Calendar"
            }
            viewModel.refreshFromRepository(msg)
            viewModel.showSocialLoginConfirmation(
                SocialLoginConfirmation(
                    provider = SsoProvider.THREADS,
                    accountHandle = handle,
                    authMethodLabel = "Threads SSO (In-App)",
                    syncedEventsCount = threadsSession?.syncedEventsCount ?: imported,
                    linkedProviders = listOf(SsoProvider.THREADS),
                    ssoTokenStatus = "Threads SSO Active"
                )
            )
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
            val fbSession = repository.loadSocialAuthSessions().firstOrNull { it.provider == SsoProvider.FACEBOOK }
            val handle = fbSession?.accountHandle?.ifBlank { "Facebook Events Calendar" } ?: "Facebook Events Calendar"
            viewModel.setPostgresSyncInProgress(false)
            viewModel.closeInAppWebViewAuth()
            val msg = if (imported > 0) {
                "Synced $imported events from Facebook Events Calendar"
            } else {
                "Connected to Facebook Events Calendar · tap 'Add to Calendar' or open your Upcoming Events list to import"
            }
            viewModel.refreshFromRepository(msg)
            viewModel.showSocialLoginConfirmation(
                SocialLoginConfirmation(
                    provider = SsoProvider.FACEBOOK,
                    accountHandle = handle,
                    authMethodLabel = "Facebook Events Calendar SSO",
                    syncedEventsCount = fbSession?.syncedEventsCount ?: imported,
                    linkedProviders = listOf(SsoProvider.FACEBOOK),
                    ssoTokenStatus = "Facebook Events Session Active"
                )
            )
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
        }
    }

    /**
     * Pushes a social media login directly out into the user's device browser (never looping back
     * into an embedded WebView), persisting a BrowserLoginHandoff so Sunrise can confirm sign-in on return.
     */
    private fun pushLoginToExternalBrowser(
        viewModel: CalendarViewModel,
        provider: SsoProvider,
        loginHintOrUrl: String
    ) {
        val trimmed = loginHintOrUrl.trim()
        val currentInAppUrl = if (trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
            trimmed
        } else {
            ""
        }
        val loginHint = if (currentInAppUrl.isBlank()) trimmed else ""
        val registration = registrationFor(provider)
        val threadsRegistration = if (provider == SsoProvider.INSTAGRAM) registrationFor(SsoProvider.THREADS) else null
        val request = SocialSsoPlumbingService.buildBrowserFallbackRequest(
            provider = provider,
            registration = registration,
            threadsRegistration = threadsRegistration,
            currentInAppUrl = currentInAppUrl,
            loginHint = loginHint
        )
        savePendingOAuthRequest(request)
        viewModel.setPendingBrowserHandoff(
            BrowserLoginHandoff(
                provider = provider,
                launchedUrl = request.authorizationUrl,
                usesRealOAuth = request.usesRealOAuth,
                suggestedHandle = loginHint
            )
        )
        val launched = SocialSsoPlumbingService.launchInExternalBrowser(this, request.authorizationUrl)
        val msg = if (launched) {
            "Pushed ${provider.providerName} login to your device browser — return here once signed in"
        } else {
            "No external browser found to open ${request.authorizationUrl}"
        }
        viewModel.reportStatus(msg)
        SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
    }

    private fun launchRealProviderLogin(provider: SsoProvider, loginHint: String) {
        val vm = activeViewModel
        if (vm != null) {
            pushLoginToExternalBrowser(vm, provider, loginHint)
            return
        }
        val registration = registrationFor(provider)
        val threadsRegistration = if (provider == SsoProvider.INSTAGRAM) registrationFor(SsoProvider.THREADS) else null
        val request = SocialSsoPlumbingService.buildBrowserFallbackRequest(
            provider = provider,
            registration = registration,
            threadsRegistration = threadsRegistration,
            loginHint = loginHint
        )
        savePendingOAuthRequest(request)
        val launched = SocialSsoPlumbingService.launchInExternalBrowser(this, request.authorizationUrl)
        if (launched) {
            val msg = "Opened ${provider.providerName} login in your browser"
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, msg)
        }
    }

    private fun handleOAuthRedirectIntent(intent: Intent?) {
        val uriStr = intent?.data?.toString() ?: return
        handleOAuthRedirectUriString(uriStr)
    }

    private fun handleOAuthRedirectUriString(rawUriString: String) {
        if (!SocialSsoPlumbingService.isSupportedSsoCallbackUri(rawUriString)) return
        val pending = loadPendingOAuthRequest()
        val resolvedProvider = SocialSsoPlumbingService.resolveProviderFromCallbackUri(
            rawUriString = rawUriString,
            fallbackProvider = pending?.provider
        ) ?: return
        if (pending == null) {
            // Direct SSO callback without prior PKCE state (e.g. sunrise-sso://callback?provider=facebook&handle=...)
            val parsedUri = runCatching { Uri.parse(rawUriString) }.getOrNull()
            val handleParam = parsedUri?.getQueryParameter("handle").orEmpty()
                .ifBlank { parsedUri?.getQueryParameter("username").orEmpty() }
            activeViewModel?.completeBrowserHandoffLogin(resolvedProvider, handleParam)
            return
        }
        clearPendingOAuthRequest()

        val codeResult = RealOAuthLoginService.parseAuthorizationRedirect(rawUriString, pending.state)
        if (codeResult.isFailure) {
            val errMsg = codeResult.exceptionOrNull()?.message ?: "OAuth login cancelled"
            activeViewModel?.setPendingBrowserHandoff(null)
            activeViewModel?.reportStatus(errMsg)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, errMsg)
            return
        }

        val code = codeResult.getOrThrow()
        val registration = registrationFor(resolvedProvider)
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
                val fetchedProfile = RealOAuthLoginService.fetchAccountProfile(resolvedProvider, tokenResult.accessToken)
                val profile = if (
                    resolvedProvider == SsoProvider.GOOGLE &&
                    fetchedProfile.email.isBlank() &&
                    tokenResult.idToken.isNotBlank()
                ) {
                    SunriseGoogleSignInBridge.parseGoogleIdTokenJwt(tokenResult.idToken)
                } else {
                    fetchedProfile
                }
                val handle = profile.email.ifBlank { profile.displayName }.ifBlank { "${resolvedProvider.providerName} Account" }
                withContext(Dispatchers.Main) {
                    activeViewModel?.completeRealOAuthLogin(resolvedProvider, profile, tokenResult, viaExternalBrowser = true)
                }
                val cloudCount = repository.syncLiveCloudCalendars(registrations = allRegistrationsMap())
                if (repository.loadPostgresSyncStatus().isConfigured) {
                    repository.syncWithPostgresql()
                }
                withContext(Dispatchers.Main) {
                    activeViewModel?.showSocialLoginConfirmation(
                        SocialLoginConfirmation(
                            provider = resolvedProvider,
                            accountHandle = handle,
                            authMethodLabel = "${resolvedProvider.providerName} Browser OAuth SSO",
                            syncedEventsCount = cloudCount,
                            linkedProviders = listOf(resolvedProvider),
                            ssoTokenStatus = "OAuth 2.0 Token Active",
                            viaExternalBrowser = true
                        )
                    )
                }
                Result.success("Signed in to ${resolvedProvider.providerName} · synced $cloudCount cloud items")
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
                // Pull fresh live weather on refresh if hourly cache is due (or forced on manual refresh)
                val appCfg = viewModel.uiState.value.appCustomization
                val selDate = viewModel.uiState.value.selectedDate
                if (manualTrigger || LiveWeatherService.isWeatherRefreshDue(selDate, appCfg.weatherLatitude, appCfg.weatherLongitude, appCfg.useCelsius)) {
                    LiveWeatherService.fetchLiveWeather(
                        date = selDate,
                        locationName = appCfg.weatherLocationName,
                        latitude = appCfg.weatherLatitude,
                        longitude = appCfg.weatherLongitude,
                        useCelsius = appCfg.useCelsius,
                        openWeatherApiKey = appCfg.openWeatherApiKey,
                        allowNetwork = true,
                        forceRefresh = manualTrigger
                    )
                }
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

    private fun launchSystemPasskeyCreation(
        viewModel: CalendarViewModel,
        providerSystem: PasskeyProviderSystem
    ) {
        val state = viewModel.uiState.value
        val primary = state.primaryAccountDisplay
        val username = primary.email
            .ifBlank { state.userProfile.email }
            .ifBlank { state.userProfile.username }
            .ifBlank { "golden.user@goldencalendar.app" }
        val displayName = state.userProfile.displayName.ifBlank { username.substringBefore("@").ifBlank { "Golden Calendar User" } }
        lifecycleScope.launch {
            val result = PasskeyCredentialManagerService.createPasskeyWithCredentialManager(
                activity = this@MainActivity,
                username = username,
                displayName = displayName,
                providerSystem = providerSystem
            )
            viewModel.recordSystemPasskeyResult(result)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, result.statusMessage)
        }
    }

    private fun launchSystemPasskeySignIn(
        viewModel: CalendarViewModel,
        providerSystem: PasskeyProviderSystem
    ) {
        val allowedIds = viewModel.uiState.value.passkeyCredentials
            .map { it.credentialId }
            .filter { it.isNotBlank() && !it.startsWith("passkey-") }
        lifecycleScope.launch {
            val result = PasskeyCredentialManagerService.signInWithCredentialManager(
                activity = this@MainActivity,
                providerSystem = providerSystem,
                allowedCredentialIds = allowedIds
            )
            viewModel.recordSystemPasskeyResult(result)
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, result.statusMessage)
        }
    }

    private fun syncToPixelWatchAsync(
        repository: CalendarRepository,
        viewModel: CalendarViewModel,
        showToast: Boolean
    ) {
        val state = viewModel.uiState.value
        val appConfig = state.appCustomization
        if (!appConfig.wearSyncEnabled && !showToast) return
        lifecycleScope.launch {
            if (showToast) {
                viewModel.updateWearWatchSyncStatus(
                    state.wearWatchSyncStatus.copy(syncInProgress = true)
                )
            }
            val resultStatus = withContext(Dispatchers.IO) {
                WearOsCompanionSyncService.pushSnapshotToWatch(
                    context = applicationContext,
                    events = repository.rawEvents.value,
                    weather = state.selectedDateWeather,
                    appConfig = appConfig,
                    today = state.today
                )
            }
            viewModel.updateWearWatchSyncStatus(resultStatus)
            if (showToast) {
                SunriseEventNotificationEngine.triggerAndroidCustomToast(
                    applicationContext,
                    resultStatus.lastSyncedLabel
                )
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
