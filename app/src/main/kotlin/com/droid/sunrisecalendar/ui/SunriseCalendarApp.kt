package com.droid.sunrisecalendar.ui

import android.Manifest
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import java.io.File
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.droid.sunrisecalendar.data.ExternalEventLinkLauncher
import com.droid.sunrisecalendar.data.SunriseEventNotificationEngine
import com.droid.sunrisecalendar.model.AdaptiveLayoutMode
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.data.PasskeyProviderSystem
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CalendarViewMode
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.DeviceCalendarInfo
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.PrimaryAccountDisplay
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.ThirdPanelPlacement
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WeatherLocationPreset
import com.droid.sunrisecalendar.ui.onboarding.PlatformLoginPromptDialog
import com.droid.sunrisecalendar.ui.onboarding.SsoSignOnDialog
import com.droid.sunrisecalendar.ui.onboarding.SunriseOnboardingScreen
import com.droid.sunrisecalendar.ui.onboarding.SunriseSplashScreen
import com.droid.sunrisecalendar.ui.sheets.BrowserHandoffReturnDialog
import com.droid.sunrisecalendar.ui.sheets.ConnectedIntegrationsDialog
import com.droid.sunrisecalendar.ui.sheets.EventDetailDialog
import com.droid.sunrisecalendar.ui.sheets.EventEditorDialog
import com.droid.sunrisecalendar.ui.sheets.InAppWebViewAuthDialog
import com.droid.sunrisecalendar.ui.sheets.ShareAppAndCalendarDialog
import com.droid.sunrisecalendar.ui.sheets.SocialLoginConfirmationDialog
import com.droid.sunrisecalendar.ui.sheets.SunriseSettingsMenuDialog
import com.droid.sunrisecalendar.ui.sheets.WearOsCompanionDialog
import com.droid.sunrisecalendar.ui.theme.SunriseAmber
import com.droid.sunrisecalendar.ui.theme.SunriseCalendarTheme
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseHashtagChip
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.views.EventMiniMapCard
import com.droid.sunrisecalendar.ui.views.PlatformBadgePill
import com.droid.sunrisecalendar.ui.views.SunriseAgendaView
import com.droid.sunrisecalendar.ui.views.SunriseDayView
import com.droid.sunrisecalendar.ui.views.SunriseMonthView
import com.droid.sunrisecalendar.ui.views.SunriseWeekView
import com.droid.sunrisecalendar.ui.views.SunriseWidgetPreviewView
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SunriseCalendarApp(
    viewModel: CalendarViewModel,
    onRefreshSystemWidget: () -> Unit = {},
    onLaunchRealOAuthLogin: (SsoProvider, String) -> Unit = { _, _ -> },
    onPushLoginToBrowser: (SsoProvider, String) -> Unit = onLaunchRealOAuthLogin,
    onLaunchInAppLogin: (SsoProvider, String) -> Unit = { _, _ -> },
    onOAuthRedirectCapturedInApp: (String) -> Unit = {},
    onExtractFacebookWebPayload: (String) -> Unit = {},
    onExtractThreadsWebPayload: (String) -> Unit = {},
    onExtractInstagramWebPayload: (String) -> Unit = {},
    onAutoDetectWeatherLocation: () -> Unit = {},
    onSearchWeatherCity: (String) -> Unit = {},
    onRefreshLiveWeather: () -> Unit = {},
    onOpenNewWindow: () -> Unit = {},
    onPrintSchedulePdf: () -> Unit = {},
    onStartMicrosoftDeviceCodeFlow: (String) -> Unit = {},
    onSubscribeLiveIcsUrl: (String) -> Unit = {},
    onSyncPostgresNow: () -> Unit = {},
    onSyncToWearWatch: () -> Unit = {},
    onCreateSystemPasskey: (PasskeyProviderSystem) -> Unit = {},
    onSignInSystemPasskey: (PasskeyProviderSystem) -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val baseDensity = LocalDensity.current
    val activeScaleFactor = UiScalePreset.clampAndSnap(state.appCustomization.uiScaleFactor)
    val scaledDensity = Density(
        density = baseDensity.density * activeScaleFactor,
        fontScale = baseDensity.fontScale * activeScaleFactor
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val windowWidthDp = maxWidth.value.toInt()
        val adaptiveLayoutMode = CalendarDateUtils.resolveAdaptiveLayoutMode(
            widthDp = windowWidthDp,
            overrideMode = state.layoutOverrideMode
        )

        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            SunriseCalendarTheme(appCustomization = state.appCustomization) {
            if (state.isSplashVisible) {
                SunriseSplashScreen(
                    today = state.today,
                    weather = state.selectedDateWeather,
                    onEnterApp = { viewModel.dismissSplashScreen() }
                )
            } else if (state.isOnboardingVisible) {
                SunriseOnboardingScreen(
                    currentStep = state.onboardingStep,
                    userProfile = state.userProfile,
                    accounts = state.platformAccounts,
                    selectedScale = state.uiScalePreset,
                    selectedLayoutOverride = state.layoutOverrideMode,
                    widgetCustomization = state.widgetCustomization,
                    appCustomization = state.appCustomization,
                    twoFactorAuthState = state.twoFactorAuthState,
                    deviceCalendars = state.deviceCalendars,
                    socialAuthSessions = state.socialAuthSessions,
                    onSelectStep = { viewModel.setOnboardingStep(it) },
                    onNextStep = { viewModel.nextOnboardingStep() },
                    onPreviousStep = { viewModel.previousOnboardingStep() },
                    onLoginWithCredentials = { user, name, email, pass ->
                        viewModel.loginWithUsernamePassword(user, name, email, pass)
                    },
                    onOpenSsoPrompt = { viewModel.openSsoPrompt(it) },
                    onPushLoginToBrowser = onPushLoginToBrowser,
                    onLinkAllMetaSocials = { handle, primaryProvider ->
                        viewModel.linkUnifiedMetaSocialSuite(handle, primaryProvider)
                        onRefreshSystemWidget()
                    },
                    onSignInWithPasskey = { provider ->
                        viewModel.signInWithPasskey(provider)
                        onRefreshSystemWidget()
                    },
                    onCreateSystemPasskey = onCreateSystemPasskey,
                    onSignInSystemPasskey = onSignInSystemPasskey,
                    onGenerateTwoFactorQr = {
                        viewModel.enableAndGenerateTwoFactorQr()
                    },
                    onVerifyTwoFactorCode = { code ->
                        viewModel.verifyTwoFactorCode(code)
                    },
                    onOpenLoginPrompt = { viewModel.openPlatformLoginPrompt(it) },
                    onTogglePlatform = { viewModel.togglePlatform(it) },
                    onSelectScale = { viewModel.setUiScalePreset(it) },
                    onChangeScaleFactor = { viewModel.setUiScaleFactor(it) },
                    onSelectLayoutOverride = { viewModel.setLayoutOverrideMode(it) },
                    onSelectWidgetViewMode = { viewModel.setWidgetViewMode(it) },
                    onSelectWidgetTheme = { viewModel.setWidgetThemeStyle(it) },
                    onToggleWidgetWeather = { viewModel.toggleWidgetWeather() },
                    onToggleWidgetBadges = { viewModel.toggleWidgetSocialBadges() },
                    onSelectAppAccent = { viewModel.setAppThemeAccent(it) },
                    onToggleUseCelsius = { viewModel.toggleUseCelsius() },
                    onToggleStartWeekOnMonday = { viewModel.toggleStartWeekOnMonday() },
                    onSyncDeviceCalendars = {
                        viewModel.syncDeviceCalendarsFromContext(context)
                        onRefreshSystemWidget()
                    },
                    onSyncDeviceContacts = {
                        viewModel.syncDeviceOutlookContactsFromContext(context)
                        onRefreshSystemWidget()
                    },
                    syncedOutlookContactsCount = state.microsoftSyncSummary.syncedContactsCount,
                    onToggleDeviceCalendar = { calendarId ->
                        viewModel.toggleDeviceCalendar(calendarId)
                        onRefreshSystemWidget()
                    },
                    onSelectDefaultReminderMinutes = { mins ->
                        viewModel.setDefaultReminderMinutes(mins)
                    },
                    onLinkContactsBirthdays = {
                        viewModel.linkContactsBirthdaysFromDevice(context)
                        onRefreshSystemWidget()
                    },
                    onDeclineContactsBirthdays = { viewModel.declineContactsBirthdayPrompt() },
                    birthdayEventsCount = state.platformAccounts.firstOrNull { it.platform == IntegrationPlatform.BIRTHDAYS }?.syncedEventCount ?: 0,
                    holidayEventsCount = state.platformAccounts.firstOrNull { it.platform == IntegrationPlatform.HOLIDAYS }?.syncedEventCount ?: 0,
                    onToggleShowNationalHolidays = {
                        viewModel.toggleShowNationalHolidays()
                        onRefreshSystemWidget()
                    },
                    onSelectHolidayCountry = { code ->
                        viewModel.setHolidayCountry(code)
                        onRefreshSystemWidget()
                    },
                    onReplaySplashIntro = { viewModel.replaySplashIntro() },
                    onFinishOnboarding = { viewModel.completeOnboarding() }
                )
            } else {
                SunriseAdaptiveWorkspace(
                    state = state,
                    adaptiveLayoutMode = adaptiveLayoutMode,
                    windowWidthDp = windowWidthDp,
                    viewModel = viewModel,
                    onRefreshSystemWidget = onRefreshSystemWidget,
                    onAutoDetectWeatherLocation = onAutoDetectWeatherLocation,
                    onRefreshLiveWeather = onRefreshLiveWeather,
                    onOpenNewWindow = onOpenNewWindow,
                    onPrintSchedulePdf = onPrintSchedulePdf
                )
            }

            // Single Sign-On (SSO) Prompt Dialog for Google, Microsoft, Facebook & Threads
            state.ssoPromptProvider?.let { ssoProvider ->
                val activeSession = state.socialAuthSessions.firstOrNull { it.provider == ssoProvider && it.isConnected }
                SsoSignOnDialog(
                    provider = ssoProvider,
                    activeSession = activeSession,
                    savedClientId = state.customOAuthClientIds[ssoProvider].orEmpty(),
                    deviceCodeChallenge = state.microsoftDeviceCodeChallenge,
                    onDismiss = {
                        viewModel.setMicrosoftDeviceCodeChallenge(null)
                        viewModel.openSsoPrompt(null)
                    },
                    onConfirmSso = { provider, handle ->
                        viewModel.authenticateSocialMediaAccount(provider, handle)
                        onRefreshSystemWidget()
                    },
                    onConfirmPasskeySso = { provider, handle ->
                        viewModel.authenticateSocialMediaAccount(provider, handle, usePasskey = true)
                        onRefreshSystemWidget()
                    },
                    onDisconnectSso = { provider ->
                        viewModel.disconnectSocialMediaAccount(provider)
                        onRefreshSystemWidget()
                    },
                    onSaveCustomClientId = { provider, cid ->
                        viewModel.saveCustomOAuthClientId(provider, cid)
                    },
                    onStartMicrosoftDeviceCodeFlow = onStartMicrosoftDeviceCodeFlow,
                    onSubscribeLiveIcsUrl = onSubscribeLiveIcsUrl,
                    onAddFacebookEventFromUrl = { url, title, loc ->
                        viewModel.addFacebookEventFromUrl(url, title, state.selectedDate, loc)
                        onRefreshSystemWidget()
                    },
                    onLaunchInAppLogin = onLaunchInAppLogin,
                    onLaunchRealOAuthLogin = onLaunchRealOAuthLogin,
                    onPushLoginToBrowser = onPushLoginToBrowser,
                    onLinkAllMetaSocials = { handle, primaryProvider ->
                        viewModel.linkUnifiedMetaSocialSuite(handle, primaryProvider)
                        onRefreshSystemWidget()
                    }
                )
            }

            // In-App Embedded WebView Login & Facebook Events Calendar / Threads SSO / Instagram API Sync Modal
            state.inAppWebViewSession?.let { (webProvider, webUrl) ->
                InAppWebViewAuthDialog(
                    provider = webProvider,
                    initialUrl = webUrl,
                    onOAuthRedirectCaptured = onOAuthRedirectCapturedInApp,
                    onSubscribeIcsUrlCaptured = onSubscribeLiveIcsUrl,
                    onFacebookWebPayloadExtracted = onExtractFacebookWebPayload,
                    onThreadsWebPayloadExtracted = onExtractThreadsWebPayload,
                    onInstagramWebPayloadExtracted = onExtractInstagramWebPayload,
                    onOpenInExternalBrowser = { provider, currentUrl ->
                        viewModel.closeInAppWebViewAuth()
                        onPushLoginToBrowser(provider, currentUrl)
                    },
                    onDismiss = { viewModel.closeInAppWebViewAuth() }
                )
            }

            // Browser Login Handoff Return Confirmation (when user pushed social sign-in out to Chrome/system browser)
            val browserHandoff = state.pendingBrowserHandoff
            if (browserHandoff != null && state.loginSuccessConfirmation == null) {
                BrowserHandoffReturnDialog(
                    handoff = browserHandoff,
                    onConfirmBrowserLogin = { provider, handle ->
                        viewModel.completeBrowserHandoffLogin(provider, handle)
                        onRefreshSystemWidget()
                    },
                    onReopenInBrowser = { provider, url ->
                        onPushLoginToBrowser(provider, url)
                    },
                    onDismiss = { viewModel.setPendingBrowserHandoff(null) }
                )
            }

            // Proper Social Login Success Confirmation Modal (Facebook, Instagram, Threads, Google, Microsoft)
            state.loginSuccessConfirmation?.let { confirmation ->
                SocialLoginConfirmationDialog(
                    confirmation = confirmation,
                    connectedProviders = state.userProfile.connectedSsoProviders,
                    onLinkAllMetaSocials = { handle, primaryProvider ->
                        viewModel.linkUnifiedMetaSocialSuite(
                            accountHandle = handle,
                            primaryProvider = primaryProvider,
                            viaExternalBrowser = confirmation.viaExternalBrowser
                        )
                        onRefreshSystemWidget()
                    },
                    onDismiss = { viewModel.dismissSocialLoginConfirmation() }
                )
            }

            // Platform Social Sign-In Prompt Dialog (works both during onboarding and from main app)
            state.loginPromptPlatform?.let { platform ->
                val currentHandle = state.platformAccounts
                    .firstOrNull { it.platform == platform }
                    ?.accountHandle
                    ?: platform.defaultAccount
                PlatformLoginPromptDialog(
                    platform = platform,
                    currentHandle = currentHandle,
                    onDismiss = { viewModel.openPlatformLoginPrompt(null) },
                    onConfirmLogin = { p, handle ->
                        viewModel.loginToPlatform(p, handle)
                        onRefreshSystemWidget()
                    }
                )
            }

            // Interactive Weather Location & Live OpenWeather / Free Weather API Dialog
            if (state.isWeatherLocationDialogOpen) {
                WeatherLocationAndForecastDialog(
                    weather = state.selectedDateWeather,
                    activeLocationName = state.appCustomization.weatherLocationName,
                    activeTimeZoneId = state.appCustomization.timeZoneId,
                    isDetectingLocation = state.isDetectingWeatherLocation,
                    onAutoDetectCurrentLocation = onAutoDetectWeatherLocation,
                    onSearchCity = onSearchWeatherCity,
                    onSelectPreset = { preset ->
                        viewModel.selectWeatherLocationPreset(preset, allowNetwork = false)
                        onRefreshLiveWeather()
                        onRefreshSystemWidget()
                    },
                    onRefreshLiveWeather = {
                        onRefreshLiveWeather()
                    },
                    onDismiss = { viewModel.setWeatherLocationDialogOpen(false) }
                )
            }

            // Wear OS Companion App Hub Modal
            if (state.isWearOsDialogOpen) {
                WearOsCompanionDialog(
                    appCustomization = state.appCustomization,
                    events = state.visibleEvents,
                    weather = state.selectedDateWeather,
                    today = state.today,
                    wearSyncStatus = state.wearWatchSyncStatus,
                    onSyncToWatchNow = onSyncToWearWatch,
                    onToggleWearSyncEnabled = { viewModel.toggleWearSyncEnabled() },
                    onToggleWearShowWeather = { viewModel.toggleWearShowWeatherOnTile() },
                    onToggleWearHapticReminders = { viewModel.toggleWearHapticReminders() },
                    onToggleWearQuickActions = { viewModel.toggleWearQuickActionsEnabled() },
                    onSelectWearComplicationStyle = { style -> viewModel.setWearComplicationStyle(style) },
                    onDismiss = { viewModel.setWearOsDialogOpen(false) }
                )
            }

            // Share App & Google Calendar / iCal Sharing Guide Modal
            if (state.isShareDialogOpen) {
                ShareAppAndCalendarDialog(
                    appCustomization = state.appCustomization,
                    events = state.visibleEvents,
                    today = state.today,
                    subscribedIcsUrls = state.subscribedIcsUrls,
                    onSubscribeLiveIcsUrl = { url ->
                        onSubscribeLiveIcsUrl(url)
                    },
                    onRemoveSubscribedIcsUrl = { url ->
                        viewModel.removeSubscribedIcsUrl(url)
                        onRefreshSystemWidget()
                    },
                    onImportIcsFile = { file ->
                        viewModel.importIcsFromPhysicalFile(file)
                        onRefreshSystemWidget()
                    },
                    onReportStatus = { msg -> viewModel.reportStatus(msg) },
                    onDismiss = { viewModel.setShareDialogOpen(false) }
                )
            }

            // ONE Unified Main Settings & Theming Menu (Dark Mode, Fonts, Colors, Foldable Layout, Display Scale, Widgets, Weather, Timezone, 2FA, Passkeys & Sync)
            if (state.isSettingsMenuOpen || state.isDisplaySettingsOpen) {
                SunriseSettingsMenuDialog(
                    userProfile = state.userProfile,
                    appCustomization = state.appCustomization,
                    uiScalePreset = state.uiScalePreset,
                    layoutOverrideMode = state.layoutOverrideMode,
                    detectedLayoutLabel = "${adaptiveLayoutMode.label} (${windowWidthDp}dp)",
                    platformAccounts = state.platformAccounts,
                    googleSyncSummary = state.googleSyncSummary,
                    googleTasks = state.googleTasks,
                    microsoftSyncSummary = state.microsoftSyncSummary,
                    twoFactorAuthState = state.twoFactorAuthState,
                    passkeyCredentials = state.passkeyCredentials,
                    icalImportSummary = state.icalImportSummary,
                    currentWeather = state.selectedDateWeather,
                    widgetCustomization = state.widgetCustomization,
                    onSelectWidgetViewMode = {
                        viewModel.setWidgetViewMode(it)
                        onRefreshSystemWidget()
                    },
                    onSelectWidgetTheme = {
                        viewModel.setWidgetThemeStyle(it)
                        onRefreshSystemWidget()
                    },
                    onSelectWidgetMaxVisibleEvents = {
                        viewModel.setWidgetMaxVisibleEvents(it)
                        onRefreshSystemWidget()
                    },
                    onToggleWidgetWeather = {
                        viewModel.toggleWidgetWeather()
                        onRefreshSystemWidget()
                    },
                    onToggleWidgetSocialBadges = {
                        viewModel.toggleWidgetSocialBadges()
                        onRefreshSystemWidget()
                    },
                    onToggleWidgetCompactRows = {
                        viewModel.toggleWidgetCompactRows()
                        onRefreshSystemWidget()
                    },
                    onSelectDefaultReminderMinutes = {
                        viewModel.setDefaultReminderMinutes(it)
                        onRefreshSystemWidget()
                    },
                    onSelectDefaultEventDurationMinutes = {
                        viewModel.setDefaultEventDurationMinutes(it)
                    },
                    onSelectFontFamily = { viewModel.setAppFontFamily(it) },
                    onSelectThemeAccent = { viewModel.setAppThemeAccent(it) },
                    onSelectThemeMode = { viewModel.setAppThemeMode(it) },
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onToggleSocialIntegrationPanel = { viewModel.toggleSocialIntegrationPanel() },
                    onTogglePanelsControlMenu = { viewModel.togglePanelsControlMenu() },
                    onSelectThirdPanelPlacement = { viewModel.setThirdPanelPlacement(it) },
                    onResizeCalendarPanelBy = { viewModel.resizeCalendarPanelBy(it) },
                    onResizeMainEventsPanelBy = { viewModel.resizeMainEventsPanelBy(it) },
                    onResizeEventDescriptorPanelBy = { viewModel.resizeEventDescriptorPanelBy(it) },
                    onResizeThirdPanelBottomBy = { viewModel.resizeThirdPanelBottomBy(it) },
                    onResetPanelSizes = { viewModel.resetPanelSizes() },
                    onSelectUiScale = { viewModel.setUiScalePreset(it) },
                    onChangeUiScaleFactor = { viewModel.setUiScaleFactor(it) },
                    onSelectLayoutOverride = { viewModel.setLayoutOverrideMode(it) },
                    onOpenOnboardingAndSso = { viewModel.reopenOnboarding() },
                    onReplaySplashIntro = { viewModel.replaySplashIntro() },
                    onToggleUseCelsius = { viewModel.toggleUseCelsius() },
                    onToggleUse24HourTime = { viewModel.toggleUse24HourTime() },
                    onToggleWorkProfile = { viewModel.toggleWorkProfile() },
                    onConnectExchange = { cfg ->
                        val err = viewModel.connectExchangeAccount(cfg)
                        if (err == null) onRefreshSystemWidget()
                        err
                    },
                    onSyncExchange = {
                        viewModel.syncExchangeAccount()
                        onRefreshSystemWidget()
                    },
                    onDisconnectExchange = {
                        viewModel.disconnectExchangeAccount()
                        onRefreshSystemWidget()
                    },
                    onToggleStartWeekOnMonday = { viewModel.toggleStartWeekOnMonday() },
                    onUpdateUserProfile = { user, name, email, pass ->
                        viewModel.loginWithUsernamePassword(user, name, email, pass)
                    },
                    onUpdateUserProfileDetails = { name, user, email, bio, phone, loc, avatarUri, avatarPreset ->
                        viewModel.updateUserProfileDetails(name, user, email, bio, phone, loc, avatarUri, avatarPreset)
                    },
                    onOpenSsoLogin = { provider ->
                        viewModel.setSettingsMenuOpen(false)
                        viewModel.openSsoPrompt(provider)
                    },
                    onOpenPlatformLogin = { platform ->
                        viewModel.setSettingsMenuOpen(false)
                        viewModel.openPlatformLoginPrompt(platform)
                    },
                    onLoginWithGoogleLoginApi = { email ->
                        viewModel.loginWithGoogleLoginApi(email)
                        onRefreshSystemWidget()
                    },
                    onLoginWithFacebookLoginApi = { account ->
                        viewModel.loginWithFacebookLoginApi(account)
                        onRefreshSystemWidget()
                    },
                    onSignInWithPasskey = { provider ->
                        viewModel.signInWithPasskey(provider)
                        onRefreshSystemWidget()
                    },
                    onRegisterPasskeyForSso = { provider ->
                        viewModel.registerPasskeyForSso(provider)
                    },
                    onRegisterPrimaryPasskey = {
                        viewModel.registerPrimaryPasskey()
                    },
                    onCreateSystemPasskey = onCreateSystemPasskey,
                    onSignInSystemPasskey = onSignInSystemPasskey,
                    lastPasskeyStatusMessage = state.lastPasskeyStatusMessage,
                    onGenerateTwoFactorQr = {
                        viewModel.enableAndGenerateTwoFactorQr()
                    },
                    onVerifyTwoFactorCode = { code ->
                        viewModel.verifyTwoFactorCode(code)
                    },
                    onLoginAndSyncGoogleAccount = { email, token ->
                        viewModel.loginAndSyncGoogleAccount(email, token)
                        onRefreshSystemWidget()
                    },
                    onToggleGoogleSyncScope = { scope ->
                        viewModel.toggleGoogleSyncScope(scope)
                        onRefreshSystemWidget()
                    },
                    onSyncGoogleTasksWithGoogleAccount = {
                        viewModel.syncGoogleTasksWithGoogleAccount()
                        onRefreshSystemWidget()
                    },
                    onCreateGoogleTask = { title, notes, listName ->
                        viewModel.createGoogleCalendarTask(
                            title = title,
                            notes = notes,
                            dueDate = state.selectedDate,
                            taskListName = listName
                        )
                        onRefreshSystemWidget()
                    },
                    onToggleTaskCompleted = { taskId ->
                        viewModel.toggleTaskCompleted(taskId)
                        onRefreshSystemWidget()
                    },
                    onLoginAndSyncMicrosoftAccount = { email, token ->
                        viewModel.loginAndSyncMicrosoftAccount(email, token)
                        onRefreshSystemWidget()
                    },
                    onSyncDeviceContacts = {
                        viewModel.syncDeviceOutlookContactsFromContext(context)
                        onRefreshSystemWidget()
                    },
                    onCreateOutlookTask = { title, notes ->
                        viewModel.createOutlookToDoTask(
                            title = title,
                            notes = notes,
                            dueDate = state.selectedDate
                        )
                        onRefreshSystemWidget()
                    },
                    onLaunchInAppLogin = onLaunchInAppLogin,
                    onSelectWeatherLocationPreset = { preset ->
                        viewModel.selectWeatherLocationPreset(preset, allowNetwork = false)
                        onRefreshLiveWeather()
                        onRefreshSystemWidget()
                    },
                    onAutoDetectWeatherLocation = onAutoDetectWeatherLocation,
                    onSearchWeatherCity = onSearchWeatherCity,
                    onOpenNewWindow = onOpenNewWindow,
                    onPrintSchedulePdf = onPrintSchedulePdf,
                    onUpdateCustomWeatherLocation = { city, lat, lon, apiKey ->
                        viewModel.updateCustomWeatherLocation(city, lat, lon, apiKey, allowNetwork = false)
                        onRefreshLiveWeather()
                        onRefreshSystemWidget()
                    },
                    onRefreshLiveWeather = {
                        onRefreshLiveWeather()
                    },
                    onToggleSyncDayToDayCalendarWeather = {
                        viewModel.toggleSyncDayToDayCalendarWeather()
                        onRefreshSystemWidget()
                    },
                    isDefaultCalendarApp = state.isDefaultCalendarApp,
                    onToggleKeepCalendarLinksInApp = {
                        viewModel.toggleKeepCalendarLinksInApp()
                    },
                    onLinkContactsBirthdays = {
                        viewModel.linkContactsBirthdaysFromDevice(context)
                        onRefreshSystemWidget()
                    },
                    onImportBirthdaysVcf = { vcf ->
                        viewModel.importBirthdaysFromVcf(vcf)
                        onRefreshSystemWidget()
                    },
                    onUnlinkContactsBirthdays = {
                        viewModel.unlinkContactsBirthdays()
                        onRefreshSystemWidget()
                    },
                    birthdayEventsCount = state.platformAccounts.firstOrNull { it.platform == IntegrationPlatform.BIRTHDAYS }?.syncedEventCount ?: 0,
                    holidayEventsCount = state.platformAccounts.firstOrNull { it.platform == IntegrationPlatform.HOLIDAYS }?.syncedEventCount ?: 0,
                    onToggleShowNationalHolidays = {
                        viewModel.toggleShowNationalHolidays()
                        onRefreshSystemWidget()
                    },
                    onSelectHolidayCountry = { code ->
                        viewModel.setHolidayCountry(code)
                        onRefreshSystemWidget()
                    },
                    onSetTimeZoneSync = { zoneId ->
                        viewModel.setTimeZoneSync(zoneId)
                        onRefreshSystemWidget()
                    },
                    onToggleAutoSyncTimeZone = {
                        viewModel.toggleAutoSyncTimeZone()
                        onRefreshSystemWidget()
                    },
                    onImportBuiltInSampleIcs = {
                        viewModel.importBuiltInSampleIcsCalendar()
                        onRefreshSystemWidget()
                    },
                    onImportRawIcsContent = { icsText, fileName ->
                        viewModel.importIcsContent(icsText, fileName)
                        onRefreshSystemWidget()
                    },
                    onImportPhysicalIcsFile = { file ->
                        viewModel.importIcsFromPhysicalFile(file)
                        onRefreshSystemWidget()
                    },
                    onExportPhysicalIcsFile = { file ->
                        viewModel.exportEventsToPhysicalIcsFile(file)
                    },
                    postgresSyncStatus = state.postgresSyncStatus,
                    isPostgresSyncInProgress = state.isPostgresSyncInProgress,
                    onConfigurePostgresSync = { url, key ->
                        viewModel.configurePostgresSync(url, key)
                    },
                    onSyncPostgresNow = onSyncPostgresNow,
                    socialAuthSessions = state.socialAuthSessions,
                    googleSyncJournal = state.googleSyncJournal,
                    backendDatabaseHealth = state.backendDatabaseHealth,
                    onAuthenticateSocialAccount = { provider, handle ->
                        viewModel.authenticateSocialMediaAccount(provider, handle)
                        onRefreshSystemWidget()
                    },
                    onDisconnectSocialAccount = { provider ->
                        viewModel.disconnectSocialMediaAccount(provider)
                        onRefreshSystemWidget()
                    },
                    onLaunchRealOAuthLogin = onLaunchRealOAuthLogin,
                    onStartMicrosoftDeviceCodeFlow = onStartMicrosoftDeviceCodeFlow,
                    onSubscribeLiveIcsUrl = onSubscribeLiveIcsUrl,
                    subscribedIcsUrls = state.subscribedIcsUrls,
                    onRemoveSubscribedIcsUrl = { url ->
                        viewModel.removeSubscribedIcsUrl(url)
                        onRefreshSystemWidget()
                    },
                    onTestStartingEventToast = {
                        val targetEvent = state.eventsForSelectedDate.firstOrNull()
                            ?: state.visibleEvents.firstOrNull()
                        if (targetEvent != null) {
                            val alert = SunriseEventNotificationEngine.buildAlertForEvent(targetEvent, minutesUntilStart = 5L)
                            SunriseEventNotificationEngine.triggerAndroidEventStartingToastAndNotification(context, alert)
                            viewModel.reportStatus(alert.toastMessage)
                        }
                    },
                    onPurgeAllConnectedAccounts = {
                        viewModel.purgeAllConnectedAccounts()
                        onRefreshSystemWidget()
                    },
                    onResetToFreshInstallation = {
                        viewModel.resetToFreshInstallation()
                        onRefreshSystemWidget()
                    },
                    onDismiss = { viewModel.setSettingsMenuOpen(false) }
                )
            }
            }
        }
    }
}

@Composable
private fun SunriseAdaptiveWorkspace(
    state: CalendarUiState,
    adaptiveLayoutMode: AdaptiveLayoutMode,
    windowWidthDp: Int = 412,
    viewModel: CalendarViewModel,
    onRefreshSystemWidget: () -> Unit,
    onAutoDetectWeatherLocation: () -> Unit = {},
    onRefreshLiveWeather: () -> Unit = {},
    onOpenNewWindow: () -> Unit = {},
    onPrintSchedulePdf: () -> Unit = {}
) {
    val context = LocalContext.current
    val monthTitleFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    val isWideLayout = adaptiveLayoutMode != AdaptiveLayoutMode.COMPACT
    val resolvedThirdPanelPlacement = CalendarDateUtils.resolveThirdPanelPlacement(
        adaptiveLayoutMode = adaptiveLayoutMode,
        windowWidthDp = windowWidthDp,
        layoutOverrideMode = state.layoutOverrideMode,
        requestedPlacement = state.appCustomization.thirdPanelPlacement
    )
    val hasInlineThirdPanel = resolvedThirdPanelPlacement != ThirdPanelPlacement.HIDDEN
    val showRightThirdPanel = resolvedThirdPanelPlacement == ThirdPanelPlacement.RIGHT_SIDE
    val showBottomThirdPanel = resolvedThirdPanelPlacement == ThirdPanelPlacement.BOTTOM_DOCK
    val showLeftUnderCalendarThirdPanel = resolvedThirdPanelPlacement == ThirdPanelPlacement.LEFT_UNDER_CALENDAR
    val connectedThreadsOrIgHandle = state.socialAuthSessions
        .firstOrNull { (it.provider == SsoProvider.THREADS || it.provider == SsoProvider.INSTAGRAM) && it.isConnected }
        ?.accountHandle.orEmpty()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var isTextInputFocused by remember { mutableStateOf(false) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.READ_CALENDAR] == true) {
            viewModel.syncDeviceCalendarsFromContext(context)
            onRefreshSystemWidget()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Whether coarse location was granted or denied, auto-detect runs device fix or HTTPS IP geolocation!
        onAutoDetectWeatherLocation()
    }

    val triggerOneClickWeatherLocate: () -> Unit = {
        val hasPerm = runCatching {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (hasPerm) {
            onAutoDetectWeatherLocation()
        } else {
            runCatching { locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                .onFailure { onAutoDetectWeatherLocation() }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = Modifier.onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown || isTextInputFocused) return@onPreviewKeyEvent false
            val ctrl = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
            when {
                ctrl && keyEvent.isShiftPressed && keyEvent.key == Key.N -> {
                    onOpenNewWindow(); true
                }
                ctrl && keyEvent.key == Key.N -> {
                    viewModel.openCreateEvent(state.selectedDate); true
                }
                ctrl && keyEvent.key == Key.T -> {
                    viewModel.jumpToToday(); true
                }
                ctrl && keyEvent.key == Key.F -> {
                    viewModel.toggleSearchActive(); true
                }
                ctrl && keyEvent.key == Key.D -> {
                    viewModel.toggleDarkMode(); true
                }
                ctrl && keyEvent.key == Key.Comma -> {
                    viewModel.setSettingsMenuOpen(true); true
                }
                ctrl && keyEvent.key == Key.P -> {
                    onPrintSchedulePdf(); true
                }
                keyEvent.isAltPressed && keyEvent.key == Key.One -> {
                    viewModel.setViewMode(CalendarViewMode.AGENDA); true
                }
                keyEvent.isAltPressed && keyEvent.key == Key.Two -> {
                    viewModel.setViewMode(CalendarViewMode.DAY); true
                }
                keyEvent.isAltPressed && keyEvent.key == Key.Three -> {
                    viewModel.setViewMode(CalendarViewMode.WEEK); true
                }
                keyEvent.isAltPressed && keyEvent.key == Key.Four -> {
                    viewModel.setViewMode(CalendarViewMode.MONTH); true
                }
                keyEvent.isAltPressed && keyEvent.key == Key.Five -> {
                    viewModel.setViewMode(CalendarViewMode.WIDGET_PREVIEW); true
                }
                else -> false
            }
        },
        drawerContent = {
            SunriseNavigationDrawerSheet(
                state = state,
                onSelectViewMode = { mode ->
                    viewModel.setViewMode(mode)
                    drawerScope.launch { drawerState.close() }
                },
                onTogglePlatform = { platform ->
                    viewModel.togglePlatform(platform)
                    onRefreshSystemWidget()
                },
                onToggleDeviceCalendar = { calId ->
                    viewModel.toggleDeviceCalendar(calId)
                    onRefreshSystemWidget()
                },
                onScanOrSyncDeviceCalendars = {
                    val synced = viewModel.syncDeviceCalendarsFromContext(context)
                    if (synced == 0 && state.deviceCalendars.isEmpty()) {
                        runCatching {
                            calendarPermissionLauncher.launch(
                                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                            )
                        }
                    }
                    onRefreshSystemWidget()
                },
                onSyncAllNow = {
                    viewModel.syncDeviceCalendarsFromContext(context)
                    viewModel.syncConnectedPlatforms()
                    onRefreshLiveWeather()
                    onRefreshSystemWidget()
                    drawerScope.launch { drawerState.close() }
                },
                onAddAccount = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.reopenOnboarding()
                },
                onOpenThreadsSso = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.openSsoPrompt(SsoProvider.THREADS)
                },
                onOpenInstagramSso = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.openSsoPrompt(SsoProvider.INSTAGRAM)
                },
                onOpenFacebookEvents = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.openSsoPrompt(SsoProvider.FACEBOOK)
                },
                onOpenNewWindow = {
                    drawerScope.launch { drawerState.close() }
                    onOpenNewWindow()
                },
                onPrintSchedulePdf = {
                    drawerScope.launch { drawerState.close() }
                    onPrintSchedulePdf()
                },
                onOpenSettings = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.setSettingsMenuOpen(true)
                },
                onOpenShare = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.setShareDialogOpen(true)
                },
                onOpenWearOs = {
                    drawerScope.launch { drawerState.close() }
                    viewModel.setWearOsDialogOpen(true)
                }
            )
        }
    ) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            val activeAccent = Color(state.appCustomization.themeAccent.primaryHex)
            var isTopBarOverflowOpen by remember { mutableStateOf(false) }
            val connectedSocialCount = state.socialAuthSessions.count { it.isConnected }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                // Signature Sunrise Warm Gradient Ribbon
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Brush.horizontalGradient(listOf(activeAccent, Color(state.appCustomization.themeAccent.secondaryHex))))
                )

                // Row 1: Responsive Primary Top Bar (scaled cleanly for Pixel 10 Pro, large phones, foldables & Googlebooks)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isWideLayout) 12.dp else 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Hamburger Drawer Button + Month Title + Mini-Month / Adaptive Mode Indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { drawerScope.launch { drawerState.open() } },
                            modifier = Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("open_navigation_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Calendar Drawer",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.openYearDatePicker(state.selectedDate) }
                                .pointerHoverIcon(PointerIcon.Hand)
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("top_bar_date_year_picker_trigger"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.selectedDate.format(monthTitleFormatter),
                                style = if (isWideLayout) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!isWideLayout) {
                                Icon(
                                    imageVector = if (state.isMiniMonthExpanded) {
                                        Icons.Default.ExpandLess
                                    } else {
                                        Icons.Default.ExpandMore
                                    },
                                    contentDescription = "Toggle Golden Calendar mini calendar",
                                    tint = activeAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = adaptiveLayoutMode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (state.isOffline) {
                                Spacer(modifier = Modifier.width(6.dp))
                                val isDarkBar = com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme.current
                                Surface(
                                    color = if (isDarkBar) Color(0xFF452707) else Color(0xFFFFE0B2),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = if (isDarkBar) Color(0xFFFFCC80) else Color(0xFFE65100), modifier = Modifier.size(11.dp))
                                        Text(
                                            text = "Offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkBar) Color(0xFFFFCC80) else Color(0xFFE65100),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Action Controls: Compact on Pixel 10 Pro / Mobile, Inline Full Controls on Foldable / Tablet / Googlebook
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isWideLayout) 4.dp else 2.dp)
                    ) {
                        Surface(
                            color = if (state.selectedDate == state.today) activeAccent else activeAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.jumpToToday() }
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("today_date_button")
                        ) {
                            Text(
                                text = "TODAY ${state.today.dayOfMonth}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.selectedDate == state.today) Color.White else activeAccent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.toggleSearchActive() },
                            modifier = Modifier
                                .size(if (isWideLayout) 44.dp else 40.dp)
                                .pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search events",
                                tint = if (state.isSearchActive) activeAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (isWideLayout) {
                            IconButton(
                                onClick = { viewModel.setIntegrationsSheetOpen(true) },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Hub,
                                    contentDescription = "Connected Platforms",
                                    tint = activeAccent
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.setSettingsMenuOpen(true) },
                            modifier = Modifier
                                .size(if (isWideLayout) 44.dp else 40.dp)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("open_settings_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings, Theme & Display",
                                tint = activeAccent
                            )
                        }

                        if (!isWideLayout) {
                            Box {
                                IconButton(
                                    onClick = { isTopBarOverflowOpen = true },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("top_bar_overflow_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More calendar actions",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                DropdownMenu(
                                    expanded = isTopBarOverflowOpen,
                                    onDismissRequest = { isTopBarOverflowOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Share App & Calendars") },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = activeAccent) },
                                        onClick = {
                                            isTopBarOverflowOpen = false
                                            viewModel.setShareDialogOpen(true)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings, Theme & Display") },
                                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = activeAccent) },
                                        onClick = {
                                            isTopBarOverflowOpen = false
                                            viewModel.setSettingsMenuOpen(true)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Connected Platforms Hub") },
                                        leadingIcon = { Icon(Icons.Default.Hub, contentDescription = null, tint = activeAccent) },
                                        onClick = {
                                            isTopBarOverflowOpen = false
                                            viewModel.setIntegrationsSheetOpen(true)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (state.isSocialIntegrationPanelExpanded) {
                                                    "Hide Social Linking Menu"
                                                } else {
                                                    "Show Social Linking Menu"
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (state.isSocialIntegrationPanelExpanded) {
                                                    Icons.Default.ExpandLess
                                                } else {
                                                    Icons.Default.ExpandMore
                                                },
                                                contentDescription = null,
                                                tint = activeAccent
                                            )
                                        },
                                        onClick = {
                                            isTopBarOverflowOpen = false
                                            viewModel.toggleSocialIntegrationPanel()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Row 2: Uncramped Live Weather Location Bar + One-Click Auto-Locate + Collapsible Social Panel Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (state.isDetectingWeatherLocation) {
                                    "📍 Updating live location…"
                                } else {
                                    "📍 ${state.selectedDateWeather.locationName} · ${state.selectedDateWeather.summary}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { viewModel.setWeatherLocationDialogOpen(true) }
                                    .padding(vertical = 2.dp)
                                    .testTag("open_weather_location_button")
                            )

                            // Front-Page One-Click Automatic Weather Location Update Button
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(activeAccent.copy(alpha = 0.12f))
                                    .clickable(onClick = triggerOneClickWeatherLocate)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag("front_page_auto_locate_weather_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Auto-update weather to my current location",
                                    tint = activeAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Collapsible Social Integration Panel Toggle Pill (auto-collapses after onboarding)
                    Surface(
                        color = if (state.isSocialIntegrationPanelExpanded) {
                            activeAccent.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = 1.dp,
                                color = if (state.isSocialIntegrationPanelExpanded) {
                                    activeAccent.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { viewModel.toggleSocialIntegrationPanel() }
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("toggle_social_panel_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (connectedSocialCount > 0) "Socials ($connectedSocialCount)" else "Socials",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.isSocialIntegrationPanelExpanded) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = if (state.isSocialIntegrationPanelExpanded) {
                                    Icons.Default.ExpandLess
                                } else {
                                    Icons.Default.ExpandMore
                                },
                                contentDescription = if (state.isSocialIntegrationPanelExpanded) {
                                    "Collapse social integration panel"
                                } else {
                                    "Expand social integration panel"
                                },
                                tint = if (state.isSocialIntegrationPanelExpanded) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Easy-to-Access Share Button (App + Google Calendar / iCal Sharing & Guide)
                    Surface(
                        color = activeAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, activeAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable { viewModel.setShareDialogOpen(true) }
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("share_app_and_calendar_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Golden Calendar and calendars",
                                tint = activeAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = activeAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Expandable Search Bar (tracks text focus for safe Googlebook keyboard shortcuts)
                AnimatedVisibility(visible = state.isSearchActive) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = { Text("Search Google Calendar, Facebook, Threads, Instagram, locations...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .onFocusChanged { isTextInputFocused = it.isFocused }
                    )
                }

                // Collapsible Connected Media & Calendar Platform Filter Strip (auto-hidden after onboarding)
                val activeThreadsHandle = state.socialAuthSessions
                    .firstOrNull { it.provider == SsoProvider.THREADS && it.isConnected }
                    ?.accountHandle.orEmpty()
                val activeInstagramHandle = state.socialAuthSessions
                    .firstOrNull { it.provider == SsoProvider.INSTAGRAM && it.isConnected }
                    ?.accountHandle.orEmpty()
                val activeFacebookHandle = state.socialAuthSessions
                    .firstOrNull { it.provider == SsoProvider.FACEBOOK && it.isConnected }
                    ?.accountHandle.orEmpty()

                AnimatedVisibility(visible = state.isSocialIntegrationPanelExpanded) {
                    Box(modifier = Modifier.testTag("social_integration_panel")) {
                        PlatformIntegrationFilterStrip(
                            accounts = state.platformAccounts,
                            allEvents = state.visibleEvents,
                            socialSessions = state.socialAuthSessions,
                            activeProvider = state.activeSocialPanelProvider,
                            connectedThreadsHandle = activeThreadsHandle,
                            connectedInstagramHandle = activeInstagramHandle,
                            connectedFacebookHandle = activeFacebookHandle,
                            onToggleProviderPanel = { viewModel.toggleActiveSocialPanelProvider(it) },
                            onCloseProviderPanel = { viewModel.selectActiveSocialPanelProvider(null) },
                            onTogglePlatform = { viewModel.togglePlatform(it) },
                            onOpenSsoProvider = { viewModel.openSsoPrompt(it) },
                            onAddFacebookEvent = {
                                viewModel.openCreateEvent(
                                    defaultDate = state.selectedDate,
                                    entryType = CreationEntryType.EVENT,
                                    initialPlatform = IntegrationPlatform.FACEBOOK
                                )
                            },
                            onEventClick = { viewModel.inspectEvent(it) },
                            onOpenHub = { viewModel.setIntegrationsSheetOpen(true) },
                            onOpenSocialSignIn = { viewModel.reopenOnboarding() },
                            onCollapsePanel = { viewModel.setSocialIntegrationPanelExpanded(false) }
                        )
                    }
                }

                // Quick-Create (Event / Task / Series / + FB Event) & Tag Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CreationEntryType.entries.forEach { entryType ->
                        Surface(
                            color = activeAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.openCreateEvent(state.selectedDate, entryType) }
                                .testTag("quick_create_${entryType.name}")
                        ) {
                            Text(
                                text = "+ ${entryType.label}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = activeAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(
                        color = Color(0xFF1877F2).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.openCreateEvent(
                                    defaultDate = state.selectedDate,
                                    entryType = CreationEntryType.EVENT,
                                    initialPlatform = IntegrationPlatform.FACEBOOK
                                )
                            }
                            .testTag("quick_create_FB_EVENT")
                    ) {
                        Text(
                            text = "+ FB Event",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1877F2),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    state.knownTags.take(8).forEach { tag ->
                        val isTagActive = state.isSearchActive && state.searchQuery.equals(tag, ignoreCase = true)
                        SunriseHashtagChip(
                            tag = tag,
                            accentColor = activeAccent,
                            isSelected = isTagActive,
                            fontSize = 11.sp,
                            cornerRadiusDp = 10,
                            onClick = {
                                if (isTagActive) viewModel.toggleSearchActive() else viewModel.searchByTag(tag)
                            },
                            modifier = Modifier.testTag("tag_filter_chip_$tag")
                        )
                    }
                }

                // Compact Phone Mode: User-Resizable Calendar Mini-Month Scrubber in Top Header
                AnimatedVisibility(
                    visible = !isWideLayout &&
                        state.isMiniMonthExpanded &&
                        (state.viewMode == CalendarViewMode.AGENDA || state.viewMode == CalendarViewMode.DAY)
                ) {
                    val compactMiniScroll = rememberScrollState()
                    LaunchedEffect(state.selectedDate, state.dateNavigationNonce) {
                        compactMiniScroll.animateScrollTo(0)
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 110.dp, max = state.appCustomization.compactCalendarHeightDp.dp)
                                .verticalScroll(compactMiniScroll)
                        ) {
                            SunriseMiniMonthScrubber(
                                monthGridDates = state.monthGridDates,
                                selectedDate = state.selectedDate,
                                today = state.today,
                                eventsByDate = state.eventsByDate,
                                showAllSixWeeks = state.appCustomization.compactCalendarHeightDp >= 225f,
                                onSelectDate = { viewModel.selectDate(it) }
                            )
                        }
                        SunriseHorizontalResizeHandle(
                            testTag = "resize_handle_compact_calendar_events",
                            onDragDeltaDp = { deltaDp -> viewModel.resizeCompactCalendarHeightBy(deltaDp) },
                            onReset = { viewModel.resetPanelSizes() }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            }
        },
        floatingActionButton = {
            if (!isWideLayout) {
                FloatingActionButton(
                    onClick = { viewModel.openCreateEvent(state.selectedDate) },
                    containerColor = SunriseCoral,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Event")
                }
            }
        },
        bottomBar = {
            if (!isWideLayout) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    CalendarViewMode.entries.forEach { mode ->
                        val icon = mode.toIcon()
                        NavigationBarItem(
                            selected = state.viewMode == mode,
                            onClick = { viewModel.setViewMode(mode) },
                            icon = { Icon(icon, contentDescription = mode.label) },
                            label = {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = if (state.viewMode == mode) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SunriseCoral,
                                selectedTextColor = SunriseCoral,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!isWideLayout) {
            // COMPACT PHONE / OUTER FOLDABLE VIEW (supports optional Bottom Dock 3rd Panel!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ActiveCalendarViewContent(
                        state = state,
                        viewModel = viewModel,
                        onRefreshSystemWidget = onRefreshSystemWidget
                    )
                }
                if (showBottomThirdPanel) {
                    SunriseHorizontalResizeHandle(
                        testTag = "resize_handle_bottom_descriptor",
                        onDragDeltaDp = { deltaDp -> viewModel.resizeThirdPanelBottomBy(-deltaDp) },
                        onReset = { viewModel.resetPanelSizes() }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(state.appCustomization.thirdPanelBottomHeightDp.dp)
                            .testTag("third_panel_dock_BOTTOM_DOCK")
                    ) {
                        SunriseInlineEventInspector(
                            selectedDate = state.selectedDate,
                            inspectingEvent = state.inspectingEvent ?: state.eventsForSelectedDate.firstOrNull(),
                            connectedThreadsHandle = connectedThreadsOrIgHandle,
                            onEdit = { viewModel.openEditEvent(it) },
                            onDelete = { viewModel.deleteEvent(it) },
                            onUpdateRsvp = { id, status -> viewModel.updateRsvpStatus(id, status) },
                            onCreateNew = { viewModel.openCreateEvent(state.selectedDate) },
                            onCreateFbEvent = {
                                viewModel.openCreateEvent(
                                    defaultDate = state.selectedDate,
                                    entryType = CreationEntryType.EVENT,
                                    initialPlatform = IntegrationPlatform.FACEBOOK
                                )
                            },
                            onOpenThreadsSso = { viewModel.openSsoPrompt(SsoProvider.THREADS) },
                            onOpenFacebookEvents = { viewModel.openSsoPrompt(SsoProvider.FACEBOOK) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        } else {
            // FOLDABLE DUAL-PANE (e.g. Pixel Fold) & TABLET / GOOGLEBOOK MULTI-PANE WORKSPACE
            val effectiveCalendarWidthDp = when {
                showRightThirdPanel && windowWidthDp < 1000 ->
                    state.appCustomization.calendarPanelWidthDp.coerceAtMost((windowWidthDp * 0.28f).coerceAtLeast(180f))
                windowWidthDp in 600..999 ->
                    state.appCustomization.calendarPanelWidthDp.coerceAtMost((windowWidthDp - 310).coerceAtLeast(190).toFloat())
                else -> state.appCustomization.calendarPanelWidthDp
            }
            val effectiveRightDescriptorWidthDp = if (showRightThirdPanel && windowWidthDp < 1000) {
                state.appCustomization.inspectorPanelWidthDp.coerceAtMost((windowWidthDp * 0.30f).coerceAtLeast(180f))
            } else {
                state.appCustomization.inspectorPanelWidthDp
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .testTag("foldable_dual_pane_workspace")
            ) {
                // Left Navigation Rail for Foldables, Tablets & Googlebook (>= 88.dp width, concise 1-word labels)
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.widthIn(min = 88.dp),
                    header = {
                        FloatingActionButton(
                            onClick = { viewModel.openCreateEvent(state.selectedDate) },
                            containerColor = SunriseCoral,
                            contentColor = Color.White,
                            shape = CircleShape,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(46.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Create Event")
                        }
                    }
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CalendarViewMode.entries.forEach { mode ->
                        val icon = mode.toIcon()
                        NavigationRailItem(
                            selected = state.viewMode == mode,
                            onClick = { viewModel.setViewMode(mode) },
                            icon = { Icon(icon, contentDescription = mode.label) },
                            label = {
                                Text(
                                    text = mode.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (state.viewMode == mode) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = SunriseCoral,
                                selectedTextColor = SunriseCoral,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }

                VerticalDivider(color = SunriseDivider, thickness = 1.dp)

                // Left Pane: User-Resizable Calendar View Sidebar (+ optional Stacked 3rd Panel below on Pixel Fold!)
                Column(
                    modifier = Modifier
                        .width(effectiveCalendarWidthDp.dp)
                        .fillMaxHeight()
                        .testTag("resizable_calendar_panel")
                ) {
                    SunriseDualPaneLeftSidebar(
                        userProfile = state.userProfile,
                        primaryAccountDisplay = state.primaryAccountDisplay,
                        monthGridDates = state.monthGridDates,
                        selectedDate = state.selectedDate,
                        today = state.today,
                        weather = state.selectedDateWeather,
                        eventsByDate = state.eventsByDate,
                        accounts = state.platformAccounts,
                        onSelectDate = { viewModel.selectDate(it) },
                        onOpenSettings = { viewModel.setSettingsMenuOpen(true) },
                        onOpenLoginPrompt = { platform ->
                            when (platform) {
                                IntegrationPlatform.GOOGLE_CALENDAR -> viewModel.openSsoPrompt(SsoProvider.GOOGLE)
                                IntegrationPlatform.MICROSOFT -> viewModel.openSsoPrompt(SsoProvider.MICROSOFT)
                                IntegrationPlatform.FACEBOOK -> viewModel.openSsoPrompt(SsoProvider.FACEBOOK)
                                IntegrationPlatform.THREADS -> viewModel.openSsoPrompt(SsoProvider.THREADS)
                                else -> viewModel.openPlatformLoginPrompt(platform)
                            }
                        },
                    onTogglePlatform = { viewModel.togglePlatform(it) },
                        contactsBirthdaysLinked = state.appCustomization.contactsBirthdaysLinked,
                        onSyncContactsBirthdays = {
                            viewModel.linkContactsBirthdaysFromDevice(context)
                            onRefreshSystemWidget()
                        },
                        onCreateEvent = { viewModel.openCreateEvent(state.selectedDate) },
                        dateNavigationNonce = state.dateNavigationNonce,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )

                    if (showLeftUnderCalendarThirdPanel) {
                        SunriseHorizontalResizeHandle(
                            testTag = "resize_handle_left_descriptor",
                            onDragDeltaDp = { deltaDp -> viewModel.resizeThirdPanelBottomBy(-deltaDp) },
                            onReset = { viewModel.resetPanelSizes() }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(state.appCustomization.thirdPanelBottomHeightDp.dp)
                                .testTag("third_panel_dock_LEFT_UNDER_CALENDAR")
                        ) {
                            SunriseInlineEventInspector(
                                selectedDate = state.selectedDate,
                                inspectingEvent = state.inspectingEvent ?: state.eventsForSelectedDate.firstOrNull(),
                                connectedThreadsHandle = connectedThreadsOrIgHandle,
                                onEdit = { viewModel.openEditEvent(it) },
                                onDelete = { viewModel.deleteEvent(it) },
                                onUpdateRsvp = { id, status -> viewModel.updateRsvpStatus(id, status) },
                                onCreateNew = { viewModel.openCreateEvent(state.selectedDate) },
                                onCreateFbEvent = {
                                    viewModel.openCreateEvent(
                                        defaultDate = state.selectedDate,
                                        entryType = CreationEntryType.EVENT,
                                        initialPlatform = IntegrationPlatform.FACEBOOK
                                    )
                                },
                                onOpenThreadsSso = { viewModel.openSsoPrompt(SsoProvider.THREADS) },
                                onOpenFacebookEvents = { viewModel.openSsoPrompt(SsoProvider.FACEBOOK) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Draggable Splitter Handle 1: Calendar View <-> Main Events View
                SunriseVerticalResizeHandle(
                    testTag = "resize_handle_calendar_main",
                    onDragDeltaDp = { deltaDp -> viewModel.resizeCalendarPanelBy(deltaDp) },
                    onReset = { viewModel.resetPanelSizes() }
                )

                // Center Pane: Collapsible Panels Menu + User-Resizable Main Events View (+ optional Bottom Dock 3rd Panel!)
                Column(
                    modifier = Modifier
                        .weight(state.appCustomization.mainEventsPanelWeight)
                        .widthIn(min = 210.dp)
                        .fillMaxHeight()
                        .testTag("resizable_main_events_panel")
                ) {
                    // Collapsible Panels Menu Header Bar (compact 1-tap toggle so workspace stays spacious until needed)
                    val panelsExpanded = state.appCustomization.showPanelsControlMenu
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.togglePanelsControlMenu() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("toggle_panels_menu_button")
                            ) {
                                Text(
                                    text = if (panelsExpanded) "PANELS ▴" else "PANELS ▾",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SunriseCoral
                                )
                                Text(
                                    text = "3rd Pane: ${resolvedThirdPanelPlacement.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (panelsExpanded) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SunriseCoral,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { viewModel.resetPanelSizes() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("reset_panel_sizes_button")
                                    )
                                    Text(
                                        text = "Hide",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { viewModel.setPanelsControlMenuExpanded(false) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("collapse_panels_menu_button")
                                    )
                                }
                            }
                        }

                        if (panelsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 6.dp)
                                    .testTag("panel_resize_controls_bar"),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PanelQuickResizeStepper(
                                        label = "Calendar ${state.appCustomization.calendarPanelWidthDp.toInt()}dp",
                                        onShrink = { viewModel.resizeCalendarPanelBy(-28f) },
                                        onGrow = { viewModel.resizeCalendarPanelBy(28f) }
                                    )
                                    PanelQuickResizeStepper(
                                        label = "Events ${(state.appCustomization.mainEventsPanelWeight * 100).toInt()}%",
                                        onShrink = { viewModel.resizeMainEventsPanelBy(-0.15f) },
                                        onGrow = { viewModel.resizeMainEventsPanelBy(0.15f) }
                                    )
                                    if (showRightThirdPanel) {
                                        PanelQuickResizeStepper(
                                            label = "Descriptor ${state.appCustomization.inspectorPanelWidthDp.toInt()}dp",
                                            onShrink = { viewModel.resizeEventDescriptorPanelBy(-28f) },
                                            onGrow = { viewModel.resizeEventDescriptorPanelBy(28f) }
                                        )
                                    } else if (showBottomThirdPanel || showLeftUnderCalendarThirdPanel) {
                                        PanelQuickResizeStepper(
                                            label = "3rd Pane ${state.appCustomization.thirdPanelBottomHeightDp.toInt()}dp",
                                            onShrink = { viewModel.resizeThirdPanelBottomBy(-24f) },
                                            onGrow = { viewModel.resizeThirdPanelBottomBy(24f) }
                                        )
                                    }
                                }

                                // 3rd Panel Position Selector (lets Pixel Fold / smaller foldable users dock 3rd pane anywhere!)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "3rd Panel:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    ThirdPanelPlacement.entries.forEach { placement ->
                                        val isSelected = state.appCustomization.thirdPanelPlacement == placement
                                        Surface(
                                            color = if (isSelected) SunriseCoral else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { viewModel.setThirdPanelPlacement(placement) }
                                                .testTag("panels_menu_placement_${placement.name}")
                                        ) {
                                            Text(
                                                text = placement.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        ActiveCalendarViewContent(
                            state = state,
                            viewModel = viewModel,
                            onRefreshSystemWidget = onRefreshSystemWidget
                        )
                    }

                    // Bottom Dock 3rd Panel (ideal for Pixel Fold & smaller foldables!)
                    if (showBottomThirdPanel) {
                        SunriseHorizontalResizeHandle(
                            testTag = "resize_handle_bottom_descriptor",
                            onDragDeltaDp = { deltaDp -> viewModel.resizeThirdPanelBottomBy(-deltaDp) },
                            onReset = { viewModel.resetPanelSizes() }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(state.appCustomization.thirdPanelBottomHeightDp.dp)
                                .testTag("third_panel_dock_BOTTOM_DOCK")
                        ) {
                            SunriseInlineEventInspector(
                                selectedDate = state.selectedDate,
                                inspectingEvent = state.inspectingEvent ?: state.eventsForSelectedDate.firstOrNull(),
                                connectedThreadsHandle = connectedThreadsOrIgHandle,
                                onEdit = { viewModel.openEditEvent(it) },
                                onDelete = { viewModel.deleteEvent(it) },
                                onUpdateRsvp = { id, status -> viewModel.updateRsvpStatus(id, status) },
                                onCreateNew = { viewModel.openCreateEvent(state.selectedDate) },
                                onCreateFbEvent = {
                                    viewModel.openCreateEvent(
                                        defaultDate = state.selectedDate,
                                        entryType = CreationEntryType.EVENT,
                                        initialPlatform = IntegrationPlatform.FACEBOOK
                                    )
                                },
                                onOpenThreadsSso = { viewModel.openSsoPrompt(SsoProvider.THREADS) },
                                onOpenFacebookEvents = { viewModel.openSsoPrompt(SsoProvider.FACEBOOK) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Right-Side 3rd Pane: User-Resizable Inline Event Descriptor Dock (Tablets, Googlebook, or Pixel Fold when set to Right!)
                if (showRightThirdPanel) {
                    // Draggable Splitter Handle 2: Main Events View <-> Event Descriptor
                    SunriseVerticalResizeHandle(
                        testTag = "resize_handle_main_descriptor",
                        onDragDeltaDp = { deltaDp -> viewModel.resizeEventDescriptorPanelBy(-deltaDp) },
                        onReset = { viewModel.resetPanelSizes() }
                    )
                    SunriseInlineEventInspector(
                        selectedDate = state.selectedDate,
                        inspectingEvent = state.inspectingEvent ?: state.eventsForSelectedDate.firstOrNull(),
                        connectedThreadsHandle = connectedThreadsOrIgHandle,
                        onEdit = { viewModel.openEditEvent(it) },
                        onDelete = { viewModel.deleteEvent(it) },
                        onUpdateRsvp = { id, status -> viewModel.updateRsvpStatus(id, status) },
                        onCreateNew = { viewModel.openCreateEvent(state.selectedDate) },
                        onCreateFbEvent = {
                            viewModel.openCreateEvent(
                                defaultDate = state.selectedDate,
                                entryType = CreationEntryType.EVENT,
                                initialPlatform = IntegrationPlatform.FACEBOOK
                            )
                        },
                        onOpenThreadsSso = { viewModel.openSsoPrompt(SsoProvider.THREADS) },
                        onOpenFacebookEvents = { viewModel.openSsoPrompt(SsoProvider.FACEBOOK) },
                        modifier = Modifier
                            .width(effectiveRightDescriptorWidthDp.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
    }

    // Event Detail Modal (used when inline 3rd panel is hidden)
    val connectedThreadsHandle = state.socialAuthSessions
        .firstOrNull { it.provider == SsoProvider.THREADS && it.isConnected }
        ?.accountHandle.orEmpty()
    val connectedFacebookHandle = state.socialAuthSessions
        .firstOrNull { it.provider == SsoProvider.FACEBOOK && it.isConnected }
        ?.accountHandle.orEmpty()

    if (!hasInlineThirdPanel) {
        state.inspectingEvent?.let { inspecting ->
            EventDetailDialog(
                event = inspecting,
                onDismiss = { viewModel.inspectEvent(null) },
                onEdit = { viewModel.openEditEvent(it) },
                onDelete = { viewModel.deleteEvent(it) },
                onUpdateRsvp = { id, status -> viewModel.updateRsvpStatus(id, status) },
                onSaveTagsAndNotes = { id, tags, notes ->
                    viewModel.updateEventTagsAndNotes(id, tags, notes)
                    onRefreshSystemWidget()
                },
                onTagClick = { tag -> viewModel.searchByTag(tag) },
                knownTags = state.knownTags,
                connectedThreadsHandle = connectedThreadsHandle,
                onOpenThreadsSso = {
                    viewModel.inspectEvent(null)
                    viewModel.openSsoPrompt(SsoProvider.THREADS)
                },
                heightFraction = state.appCustomization.compactEventDescriptorHeightFraction,
                onResizeByDeltaFraction = { delta -> viewModel.resizeCompactEventDescriptorBy(delta) },
                onResetHeight = { viewModel.resetPanelSizes() }
            )
        }
    }

    // Create / Edit Event Modal
    if (state.isYearDatePickerOpen) {
        com.droid.sunrisecalendar.ui.sheets.YearCalendarMiniPickerDialog(
            initialDate = state.selectedDate,
            today = state.today,
            onSelectDate = { picked ->
                viewModel.selectDate(picked)
                viewModel.closeYearDatePicker()
            },
            onDismiss = { viewModel.closeYearDatePicker() }
        )
    }

    if (state.isEventEditorOpen) {
        val suggestedContacts = (
            state.microsoftSyncSummary.syncedContacts.mapNotNull { c ->
                c.email.trim().ifBlank { c.displayName.trim() }.takeIf { it.isNotBlank() }
            } + state.googleSyncSummary.syncedContacts.mapNotNull { c ->
                c.email.trim().ifBlank { c.name.trim() }.takeIf { it.isNotBlank() }
            }
        ).distinct()
        EventEditorDialog(
            initialDate = state.selectedDate,
            editingEvent = state.editingEvent,
            onDismiss = { viewModel.closeEventEditor() },
            onSave = {
                viewModel.saveEvent(it)
                onRefreshSystemWidget()
            },
            initialEntryType = state.editorEntryType,
            initialPlatform = state.editorInitialPlatform,
            initialStartTime = state.prefilledEditorStartTime,
            defaultDurationMinutes = state.appCustomization.defaultEventDurationMinutes,
            defaultReminderMinutes = state.appCustomization.defaultReminderMinutes,
            knownTags = state.knownTags,
            suggestedContacts = suggestedContacts,
            connectedThreadsHandle = connectedThreadsHandle,
            connectedFacebookHandle = connectedFacebookHandle,
            onOpenThreadsSso = {
                viewModel.closeEventEditor()
                viewModel.openSsoPrompt(SsoProvider.THREADS)
            },
            onOpenFacebookEventsSync = {
                viewModel.closeEventEditor()
                viewModel.openSsoPrompt(SsoProvider.FACEBOOK)
            },
            syncedAccounts = state.platformAccounts,
            customCalendars = state.appCustomization.customCalendars,
            onCreateCustomCalendar = { name, colorHex ->
                viewModel.addCustomCalendar(name = name, colorHex = colorHex)
            },
            prefill = state.editorInsertPrefill
        )
    }

    // Connected Media & Platforms Hub Modal
    if (state.isIntegrationsSheetOpen) {
        ConnectedIntegrationsDialog(
            accounts = state.platformAccounts,
            lastSyncStatus = state.lastSyncStatus,
            onTogglePlatform = { viewModel.togglePlatform(it) },
            onOpenLoginPrompt = {
                viewModel.setIntegrationsSheetOpen(false)
                viewModel.openPlatformLoginPrompt(it)
            },
            onSyncNow = {
                viewModel.syncConnectedPlatforms()
                onRefreshSystemWidget()
            },
            onDismiss = { viewModel.setIntegrationsSheetOpen(false) }
        )
    }
}

@Composable
private fun ActiveCalendarViewContent(
    state: CalendarUiState,
    viewModel: CalendarViewModel,
    onRefreshSystemWidget: () -> Unit
) {
    when (state.viewMode) {
        CalendarViewMode.AGENDA -> SunriseAgendaView(
            selectedDate = state.selectedDate,
            today = state.today,
            eventsByDate = state.eventsByDate,
            onSelectDate = { viewModel.selectDate(it) },
            onEventClick = { viewModel.inspectEvent(it) },
            onToggleTask = { viewModel.toggleTaskCompleted(it) },
            onCreateEventAtDate = { viewModel.openCreateEvent(it) },
            dateNavigationNonce = state.dateNavigationNonce,
            appCustomization = state.appCustomization
        )

        CalendarViewMode.DAY -> SunriseDayView(
            selectedDate = state.selectedDate,
            today = state.today,
            weather = state.selectedDateWeather,
            events = state.eventsForSelectedDate,
            onPreviousDay = { viewModel.navigatePrevious() },
            onNextDay = { viewModel.navigateNext() },
            onEventClick = { viewModel.inspectEvent(it) },
            onCreateEventOnDate = { viewModel.openCreateEvent(it) },
            onCreateEventAtTime = { date, time -> viewModel.openCreateEvent(date, CreationEntryType.EVENT, time) },
            dateNavigationNonce = state.dateNavigationNonce
        )

        CalendarViewMode.WEEK -> SunriseWeekView(
            weekDates = state.weekDates,
            selectedDate = state.selectedDate,
            today = state.today,
            eventsByDate = state.eventsByDate,
            onSelectDate = { viewModel.selectDate(it) },
            onEventClick = { viewModel.inspectEvent(it) },
            onCreateEventAtTime = { date, time -> viewModel.openCreateEvent(date, CreationEntryType.EVENT, time) },
            dateNavigationNonce = state.dateNavigationNonce,
            appCustomization = state.appCustomization
        )

        CalendarViewMode.MONTH -> SunriseMonthView(
            monthGridDates = state.monthGridDates,
            selectedDate = state.selectedDate,
            today = state.today,
            eventsByDate = state.eventsByDate,
            onSelectDate = { viewModel.selectDate(it) },
            onEventClick = { viewModel.inspectEvent(it) },
            onToggleTask = { viewModel.toggleTaskCompleted(it) },
            dateNavigationNonce = state.dateNavigationNonce,
            appCustomization = state.appCustomization
        )

        CalendarViewMode.WIDGET_PREVIEW -> SunriseWidgetPreviewView(
            today = state.today,
            widgetEvents = state.widgetEvents,
            eventsByDate = state.eventsByDate,
            monthGridDates = state.monthGridDates,
            weekDates = state.weekDates,
            widgetCustomization = state.widgetCustomization,
            appCustomization = state.appCustomization,
            platformAccounts = state.platformAccounts,
            showWeather = state.widgetShowWeather,
            showSocialBadges = state.widgetShowSocialBadges,
            onSelectWidgetViewMode = { viewModel.setWidgetViewMode(it) },
            onSelectWidgetTheme = { viewModel.setWidgetThemeStyle(it) },
            onSelectMaxVisibleEvents = { viewModel.setWidgetMaxVisibleEvents(it) },
            onToggleCompactRows = { viewModel.toggleWidgetCompactRows() },
            onToggleWeather = { viewModel.toggleWidgetWeather() },
            onToggleSocialBadges = { viewModel.toggleWidgetSocialBadges() },
            onToggleWidgetPlatform = { viewModel.toggleWidgetPlatform(it) },
            onShowAllWidgetPlatforms = { viewModel.setWidgetShowAllPlatforms() },
            onSelectAppAccent = { viewModel.setAppThemeAccent(it) },
            onToggleUseCelsius = { viewModel.toggleUseCelsius() },
            onToggleStartWeekOnMonday = { viewModel.toggleStartWeekOnMonday() },
            onOpenMainSettings = { viewModel.setSettingsMenuOpen(true) },
            onEventClick = { viewModel.inspectEvent(it) },
            onQuickAddClick = { viewModel.openCreateEvent(state.today) },
            onRefreshWidget = {
                viewModel.syncConnectedPlatforms()
                onRefreshSystemWidget()
            }
        )
    }
}

@Composable
private fun GoldenUserAvatarBadge(
    userProfile: com.droid.sunrisecalendar.model.SunriseUserProfile,
    sizeDp: Int = 34
) {
    val avatarBitmap = remember(userProfile.avatarUri) {
        if (userProfile.avatarUri.isNotBlank() && File(userProfile.avatarUri).exists()) {
            runCatching { BitmapFactory.decodeFile(userProfile.avatarUri)?.asImageBitmap() }.getOrNull()
        } else null
    }
    val gradientColors = when (userProfile.avatarPreset) {
        "INITIALS_BLUE" -> listOf(Color(0xFF4285F4), Color(0xFF1D4ED8))
        "INITIALS_TEAL" -> listOf(Color(0xFF00897B), Color(0xFF0D9488))
        "INITIALS_VIOLET" -> listOf(Color(0xFF7C3AED), Color(0xFFEC4899))
        "INITIALS_CORAL" -> listOf(Color(0xFFFF5A36), Color(0xFFFFB340))
        "INITIALS_GOLD" -> listOf(Color(0xFFF59E0B), Color(0xFFFF6D00))
        else -> listOf(Color(0xFFFFE066), Color(0xFFFFB300), Color(0xFFFF6D00))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(gradientColors))
            .testTag("sidebar_user_avatar_badge")
    ) {
        if (avatarBitmap != null) {
            Image(
                bitmap = avatarBitmap,
                contentDescription = "User Profile Picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (userProfile.avatarPreset != "GOLDEN_SUN") {
            Text(
                text = userProfile.initials,
                fontSize = (sizeDp * 0.4f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        } else {
            Icon(
                imageVector = Icons.Default.WbSunny,
                contentDescription = "Golden Calendar",
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.56f).dp)
            )
        }
    }
}

@Composable
private fun SunriseDualPaneLeftSidebar(
    userProfile: com.droid.sunrisecalendar.model.SunriseUserProfile = com.droid.sunrisecalendar.model.SunriseUserProfile(),
    primaryAccountDisplay: PrimaryAccountDisplay,
    monthGridDates: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    weather: DailyWeather,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    accounts: List<PlatformAccount>,
    onSelectDate: (LocalDate) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenLoginPrompt: (IntegrationPlatform) -> Unit,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    contactsBirthdaysLinked: Boolean = false,
    onSyncContactsBirthdays: (() -> Unit)? = null,
    onCreateEvent: () -> Unit,
    dateNavigationNonce: Long = 0L,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    LaunchedEffect(selectedDate, dateNavigationNonce) {
        scrollState.animateScrollTo(0)
    }
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(scrollState)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Primary Account / Google Gmail Header under top Golden Calendar sidebar link
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onOpenSettings() }
                .testTag("sidebar_primary_email_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoldenUserAvatarBadge(userProfile = userProfile, sizeDp = 30)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile.displayName.ifBlank { "Golden Calendar" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = primaryAccountDisplay.email.ifBlank { primaryAccountDisplay.providerBadge },
                        fontSize = 11.sp,
                        fontWeight = if (primaryAccountDisplay.hasAccount) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (primaryAccountDisplay.isGoogleGmail) Color(0xFF4285F4) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("sidebar_primary_email")
                    )
                }
                if (primaryAccountDisplay.hasAccount) {
                    Surface(
                        color = if (primaryAccountDisplay.isGoogleGmail) Color(0xFF4285F4).copy(alpha = 0.14f) else SunriseAmber.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (primaryAccountDisplay.isGoogleGmail) "Gmail" else primaryAccountDisplay.providerBadge.substringBefore(" "),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (primaryAccountDisplay.isGoogleGmail) Color(0xFF4285F4) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Full 6-Week Interactive Mini-Month Calendar
        SunriseMiniMonthScrubber(
            monthGridDates = monthGridDates,
            selectedDate = selectedDate,
            today = today,
            eventsByDate = eventsByDate,
            showAllSixWeeks = true,
            onSelectDate = onSelectDate
        )

        // Sunrise 3-Part Weather Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "LIVE WEATHER FORECAST",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseCoral,
                    letterSpacing = 0.6.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = weather.summary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (weather.isForecastAvailable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🌅 Morn ${weather.morningTempF}°", fontSize = 11.sp, color = SunriseTextSecondary)
                        Text("☀️ Noon ${weather.afternoonTempF}°", fontSize = 11.sp, color = SunriseTextSecondary)
                        Text("🌙 Eve ${weather.eveningTempF}°", fontSize = 11.sp, color = SunriseTextSecondary)
                    }
                } else {
                    Text(
                        text = weather.forecastHorizonNote.ifBlank { "Weather predictions cover up to 7 days ahead and update automatically." },
                        fontSize = 11.sp,
                        color = SunriseTextSecondary,
                        modifier = Modifier.testTag("sidebar_weather_horizon_note")
                    )
                }
            }
        }

        // Colour-coded Birthdays (pink) & National Holidays (green) calendars — collapsible
        com.droid.sunrisecalendar.ui.sheets.SidebarBirthdaysAndHolidaysLegend(
            accounts = accounts,
            onTogglePlatform = onTogglePlatform,
            contactsLinked = contactsBirthdaysLinked,
            onSyncContactsBirthdays = onSyncContactsBirthdays
        )

        // Collapsible Connected Social Accounts Sidebar Card (collapses when not in use)
        var isSidebarSocialsExpanded by remember { mutableStateOf(false) }
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { isSidebarSocialsExpanded = !isSidebarSocialsExpanded }
                        .padding(vertical = 2.dp)
                        .testTag("sidebar_toggle_social_accounts"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONNECTED SOCIAL ACCOUNTS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.6.sp
                    )
                    Icon(
                        imageVector = if (isSidebarSocialsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isSidebarSocialsExpanded) "Collapse connected social accounts" else "Expand connected social accounts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(visible = isSidebarSocialsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        accounts.forEach { account ->
                            val brandColor = Color(account.platform.brandColorHex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onTogglePlatform(account.platform) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (account.isEnabled) brandColor else MaterialTheme.colorScheme.outline)
                                        )
                                        Text(
                                            text = account.platform.displayName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "${account.accountHandle} · ${account.syncedEventCount} events",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Open ↗",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = brandColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(brandColor.copy(alpha = 0.12f))
                                            .clickable {
                                                ExternalEventLinkLauncher.launchPlatform(
                                                    context = context,
                                                    platform = account.platform,
                                                    accountHandle = account.accountHandle
                                                )
                                            }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                            .testTag("sidebar_open_platform_${account.platform.name}")
                                    )
                                    Text(
                                        text = "Link",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = brandColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onOpenLoginPrompt(account.platform) }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = onCreateEvent,
            colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("New Event")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SunriseInlineEventInspector(
    selectedDate: LocalDate,
    inspectingEvent: CalendarEvent?,
    connectedThreadsHandle: String = "",
    onEdit: (CalendarEvent) -> Unit,
    onDelete: (String) -> Unit,
    onUpdateRsvp: (String, RsvpStatus) -> Unit,
    onCreateNew: () -> Unit,
    onCreateFbEvent: () -> Unit = {},
    onOpenThreadsSso: () -> Unit = {},
    onOpenFacebookEvents: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("sunrise_side_pane_inspector"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "EVENT INSPECTOR",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = SunriseTextSecondary,
            letterSpacing = 0.8.sp
        )

        if (inspectingEvent == null) {
            Text(
                text = "Select any event on the calendar to inspect details, view auto-resolved Google Maps mini maps, RSVP on Facebook Events, or connect Threads SSO.",
                fontSize = 13.sp,
                color = SunriseTextSecondary
            )
            OutlinedButton(onClick = onCreateNew, modifier = Modifier.fillMaxWidth()) {
                Text("+ Schedule on $selectedDate")
            }
            OutlinedButton(
                onClick = onCreateFbEvent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspector_add_fb_event_button")
            ) {
                Text("+ Add FB Event", color = Color(0xFF1877F2), fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenThreadsSso,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspector_threads_sso_button")
            ) {
                Text(
                    text = if (connectedThreadsHandle.isNotBlank()) {
                        "Threads SSO · $connectedThreadsHandle ✓"
                    } else {
                        "Sign in with Threads SSO"
                    },
                    color = Color(0xFF7C4DFF),
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            val accentColor = Color(inspectingEvent.color.hex)
            PlatformBadgePill(
                platform = inspectingEvent.platform,
                color = Color(inspectingEvent.platform.brandColorHex)
            )
            Text(
                text = inspectingEvent.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SunriseTextPrimary
            )
            Text(
                text = "${inspectingEvent.date} · ${
                    CalendarDateUtils.formatTimeRange(
                        inspectingEvent.startTime,
                        inspectingEvent.endTime,
                        inspectingEvent.isAllDay
                    )
                }",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )

            if (inspectingEvent.location.isNotBlank()) {
                Text(
                    text = "📍 ${inspectingEvent.location}",
                    fontSize = 12.sp,
                    color = SunriseTextPrimary
                )
            }

            // Auto-magically resolves any Google Maps link (full or maps.app.goo.gl) into a live Mini Map!
            EventMiniMapCard(event = inspectingEvent)

            val resolvedExternalLink = remember(inspectingEvent) {
                ExternalEventLinkLauncher.resolveEventLink(inspectingEvent)
            }
            val platformBrandColor = Color(inspectingEvent.platform.brandColorHex)

            if (inspectingEvent.socialHandle.isNotBlank() || inspectingEvent.meetingUrl.isNotBlank()) {
                Surface(
                    color = platformBrandColor.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { ExternalEventLinkLauncher.launchEvent(context, inspectingEvent) }
                        .testTag("inspector_clickable_event_url")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "🔗 ${listOf(inspectingEvent.socialHandle, inspectingEvent.meetingUrl).filter { it.isNotBlank() }.joinToString(" · ")}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = platformBrandColor,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = resolvedExternalLink.actionLabel,
                            tint = platformBrandColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            if (inspectingEvent.description.isNotBlank()) {
                Text(
                    text = inspectingEvent.description,
                    fontSize = 13.sp,
                    color = SunriseTextSecondary
                )
            }
            if (inspectingEvent.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    inspectingEvent.tags.forEach { tag ->
                        SunriseHashtagChip(
                            tag = tag,
                            accentColor = accentColor,
                            fontSize = 10.sp,
                            cornerRadiusDp = 8
                        )
                    }
                }
            }
            if (inspectingEvent.driveAttachments.isNotEmpty()) {
                Text(
                    text = "📎 Google Drive: ${inspectingEvent.driveAttachments.joinToString(", ")}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF4285F4)
                )
            }

            // Primary Direct Platform Launch Button (opens Facebook / Threads / Instagram / Meet / Teams / Calendar)
            Button(
                onClick = { ExternalEventLinkLauncher.launchEvent(context, inspectingEvent) },
                colors = ButtonDefaults.buttonColors(containerColor = platformBrandColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspector_open_external_link_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = resolvedExternalLink.actionLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Threads SSO & FB Events Quick Actions directly inside the Side Pane
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (connectedThreadsHandle.isBlank()) {
                            onOpenThreadsSso()
                        } else {
                            runCatching {
                                val text = java.net.URLEncoder.encode(
                                    "${inspectingEvent.title} (${inspectingEvent.date}) ${inspectingEvent.location}".trim(),
                                    "UTF-8"
                                )
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://www.threads.net/intent/post?text=$text")
                                ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
                                context.startActivity(intent)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inspector_threads_sso_button")
                ) {
                    Text(
                        text = if (connectedThreadsHandle.isBlank()) "Threads SSO" else "Post to Threads",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF7C4DFF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (inspectingEvent.platform == IntegrationPlatform.FACEBOOK) {
                    OutlinedButton(
                        onClick = onOpenFacebookEvents,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inspector_sync_fb_events_button")
                    ) {
                        Text(
                            text = "FB Events",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1877F2),
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = SunriseDivider)

            Text(
                text = "Quick RSVP",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SunriseTextSecondary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RsvpStatus.entries.forEach { status ->
                    FilterChip(
                        selected = inspectingEvent.rsvpStatus == status,
                        onClick = { onUpdateRsvp(inspectingEvent.id, status) },
                        label = { Text(status.label, fontSize = 11.sp) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onDelete(inspectingEvent.id) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", fontSize = 12.sp)
                }
                Button(
                    onClick = { onEdit(inspectingEvent) },
                    colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PlatformIntegrationFilterStrip(
    accounts: List<PlatformAccount>,
    allEvents: List<CalendarEvent> = emptyList(),
    socialSessions: List<com.droid.sunrisecalendar.model.SocialAuthSessionRecord> = emptyList(),
    activeProvider: SsoProvider? = null,
    connectedThreadsHandle: String = "",
    connectedInstagramHandle: String = "",
    connectedFacebookHandle: String = "",
    onToggleProviderPanel: (SsoProvider) -> Unit = {},
    onCloseProviderPanel: () -> Unit = {},
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onOpenSsoProvider: (SsoProvider) -> Unit = {},
    onAddFacebookEvent: () -> Unit = {},
    onEventClick: (CalendarEvent) -> Unit = {},
    onOpenHub: () -> Unit,
    onOpenSocialSignIn: () -> Unit,
    onCollapsePanel: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US) }

    fun eventsForProvider(provider: SsoProvider): List<CalendarEvent> {
        return when (provider) {
            SsoProvider.FACEBOOK -> allEvents.filter { it.platform == IntegrationPlatform.FACEBOOK }
            SsoProvider.INSTAGRAM -> allEvents.filter { evt ->
                evt.tags.any { it.equals("#instagram", ignoreCase = true) } ||
                    evt.meetingUrl.contains("instagram.com", ignoreCase = true) ||
                    evt.description.contains("instagram", ignoreCase = true)
            }
            SsoProvider.THREADS -> allEvents.filter { evt ->
                evt.platform == IntegrationPlatform.THREADS &&
                    !evt.tags.any { it.equals("#instagram", ignoreCase = true) }
            }
            SsoProvider.GOOGLE -> allEvents.filter { it.platform == IntegrationPlatform.GOOGLE_CALENDAR }
            SsoProvider.MICROSOFT -> allEvents.filter { it.platform == IntegrationPlatform.MICROSOFT }
        }
    }

    val fbEventsCount = eventsForProvider(SsoProvider.FACEBOOK).size
    val threadsEventsCount = eventsForProvider(SsoProvider.THREADS).size
    val instagramEventsCount = eventsForProvider(SsoProvider.INSTAGRAM).size
    val googleEventsCount = eventsForProvider(SsoProvider.GOOGLE).size
    val msEventsCount = eventsForProvider(SsoProvider.MICROSOFT).size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        // Collapsible Connected Social Linking Chip Bar — tap any social network to inspect its live events & status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Facebook Events Pill (opens Facebook events detail drawer when tapped)
            val isFbSelected = activeProvider == SsoProvider.FACEBOOK
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isFbSelected) Color(0xFF1877F2) else Color(0xFF1877F2).copy(alpha = 0.13f))
                    .border(1.dp, Color(0xFF1877F2).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable { onToggleProviderPanel(SsoProvider.FACEBOOK) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("filter_strip_fb_events_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (connectedFacebookHandle.isNotBlank()) {
                        "Facebook ($fbEventsCount) ✓"
                    } else {
                        "Facebook ($fbEventsCount)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isFbSelected) Color.White else Color(0xFF1877F2)
                )
                Icon(
                    imageVector = if (isFbSelected) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = if (isFbSelected) Color.White else Color(0xFF1877F2),
                    modifier = Modifier.size(14.dp)
                )
            }

            // Threads Pill (opens Threads events detail drawer when tapped)
            val isThreadsSelected = activeProvider == SsoProvider.THREADS
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isThreadsSelected) Color(0xFF7C4DFF) else Color(0xFF7C4DFF).copy(alpha = 0.13f))
                    .border(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable { onToggleProviderPanel(SsoProvider.THREADS) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("filter_strip_threads_sso_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (connectedThreadsHandle.isNotBlank()) {
                        "Threads ($threadsEventsCount) ✓"
                    } else {
                        "Threads ($threadsEventsCount)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isThreadsSelected) Color.White else Color(0xFF7C4DFF)
                )
                Icon(
                    imageVector = if (isThreadsSelected) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = if (isThreadsSelected) Color.White else Color(0xFF7C4DFF),
                    modifier = Modifier.size(14.dp)
                )
            }

            // Instagram Pill (opens Instagram events detail drawer when tapped)
            val isIgSelected = activeProvider == SsoProvider.INSTAGRAM
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isIgSelected) Color(0xFFE1306C) else Color(0xFFE1306C).copy(alpha = 0.13f))
                    .border(1.dp, Color(0xFFE1306C).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable { onToggleProviderPanel(SsoProvider.INSTAGRAM) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("filter_strip_instagram_sso_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (connectedInstagramHandle.isNotBlank()) {
                        "Instagram ($instagramEventsCount) ✓"
                    } else {
                        "Instagram ($instagramEventsCount)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isIgSelected) Color.White else Color(0xFFE1306C)
                )
                Icon(
                    imageVector = if (isIgSelected) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = if (isIgSelected) Color.White else Color(0xFFE1306C),
                    modifier = Modifier.size(14.dp)
                )
            }

            // Google Calendar Pill
            val isGoogleSelected = activeProvider == SsoProvider.GOOGLE
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isGoogleSelected) Color(0xFF4285F4) else Color(0xFF4285F4).copy(alpha = 0.13f))
                    .border(1.dp, Color(0xFF4285F4).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable { onToggleProviderPanel(SsoProvider.GOOGLE) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("filter_strip_google_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Google ($googleEventsCount)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isGoogleSelected) Color.White else Color(0xFF4285F4)
                )
            }

            // Microsoft 365 / Outlook Pill
            val isMsSelected = activeProvider == SsoProvider.MICROSOFT
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isMsSelected) Color(0xFF0078D4) else Color(0xFF0078D4).copy(alpha = 0.13f))
                    .border(1.dp, Color(0xFF0078D4).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable { onToggleProviderPanel(SsoProvider.MICROSOFT) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("filter_strip_microsoft_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Outlook ($msEventsCount)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isMsSelected) Color.White else Color(0xFF0078D4)
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenSocialSignIn)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Login,
                    contentDescription = null,
                    tint = SunriseCoral,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Link Account",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SunriseCoral
                )
            }

            Text(
                text = "All Feeds",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenHub)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onCollapsePanel)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("collapse_social_panel_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandLess,
                    contentDescription = "Hide social bar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Hide",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Context-Aware Related Social Media Info & Events Drawer (only visible when a social network is opened)
        AnimatedVisibility(visible = activeProvider != null) {
            activeProvider?.let { provider ->
                val brandColor = Color(provider.brandColorHex)
                val relatedEvents = eventsForProvider(provider)
                val session = socialSessions.firstOrNull { it.provider == provider && it.isConnected }
                val linkedPlatform = provider.linkedPlatform
                val platformAccount = accounts.firstOrNull { it.platform == linkedPlatform }
                val accountStatusLabel = when {
                    session != null -> "Connected as ${session.accountHandle.ifBlank { session.email.ifBlank { provider.providerName } }}"
                    platformAccount != null && platformAccount.accountHandle != "Not connected" && platformAccount.accountHandle.isNotBlank() ->
                        "Linked: ${platformAccount.accountHandle}"
                    else -> "Not signed in yet · tap Sign In & Sync to connect"
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .border(1.dp, brandColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .testTag("social_panel_detail_${provider.name}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${provider.providerName} Events (${relatedEvents.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brandColor
                                )
                                Text(
                                    text = accountStatusLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onCloseProviderPanel,
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("close_social_panel_detail_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Collapse ${provider.providerName} events",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Action Controls: Sign In / Sync, Toggle Visibility on Calendar, Quick Add FB Event
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = brandColor,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenSsoProvider(provider) }
                                    .testTag("social_panel_signin_${provider.name}")
                            ) {
                                Text(
                                    text = if (session != null) "Manage / Re-sync" else "Sign In & Sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                color = brandColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        ExternalEventLinkLauncher.launchProvider(
                                            context = context,
                                            provider = provider,
                                            accountHandle = session?.accountHandle.orEmpty()
                                        )
                                    }
                                    .testTag("social_panel_open_app_${provider.name}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "Open ${provider.providerName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = brandColor
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open ${provider.providerName}",
                                        tint = brandColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            if (provider == SsoProvider.FACEBOOK) {
                                Surface(
                                    color = brandColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onAddFacebookEvent)
                                ) {
                                    Text(
                                        text = "+ Add FB Event",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = brandColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (platformAccount != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onTogglePlatform(linkedPlatform) }
                                ) {
                                    Text(
                                        text = if (platformAccount.isEnabled) "Shown on Calendar ✓" else "Hidden on Calendar",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (relatedEvents.isEmpty()) {
                            Text(
                                text = "No ${provider.providerName} events synced yet. Tap Sign In & Sync to pull your ${provider.providerName} schedule.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            relatedEvents.take(4).forEach { evt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(brandColor.copy(alpha = 0.08f))
                                        .clickable { onEventClick(evt) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("social_panel_event_${evt.id}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = evt.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val metaLine = buildString {
                                            append(evt.date.format(dateFormatter))
                                            append(" · ")
                                            append(if (evt.isAllDay) "All day" else CalendarDateUtils.formatTime(evt.startTime))
                                            if (evt.location.isNotBlank()) {
                                                append(" · ")
                                                append(evt.location)
                                            }
                                        }
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = brandColor,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { ExternalEventLinkLauncher.launchEvent(context, evt) }
                                                .testTag("social_panel_open_event_${evt.id}")
                                        ) {
                                            Text(
                                                text = "Open ↗",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            color = brandColor.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = evt.rsvpStatus.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = brandColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (relatedEvents.size > 4) {
                                Text(
                                    text = "+ ${relatedEvents.size - 4} more ${provider.providerName} events in your calendar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SunriseMiniMonthScrubber(
    monthGridDates: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    showAllSixWeeks: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val activeMonth = YearMonth.from(selectedDate)
    // Always align the mini calendar grid to start on Sunday so every date sits under its true day of week.
    val sundayAlignedGrid = remember(activeMonth, monthGridDates) {
        if (monthGridDates.size >= 7 &&
            monthGridDates.first().dayOfWeek == java.time.DayOfWeek.SUNDAY &&
            monthGridDates.contains(activeMonth.atDay(1))
        ) {
            monthGridDates
        } else {
            CalendarDateUtils.getMonthGridDates(activeMonth, startWeekOnMonday = false)
        }
    }
    val dayHeaders = remember(sundayAlignedGrid) {
        sundayAlignedGrid.take(7).map { date ->
            date.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.US)
        }
    }

    val weeks = sundayAlignedGrid.chunked(7)
    val visibleWeeks = if (showAllSixWeeks) {
        weeks
    } else {
        val selectedWeekIndex = weeks.indexOfFirst { selectedDate in it }.coerceAtLeast(0)
        weeks.drop((selectedWeekIndex - 1).coerceAtLeast(0)).take(3)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("mini_month_calendar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_month_weekday_headers")
        ) {
            dayHeaders.forEachIndexed { index, d ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = d,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (index == 0) SunriseCoral else SunriseTextSecondary,
                        modifier = Modifier.testTag("mini_month_header_$index")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        visibleWeeks.forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                week.forEach { date ->
                    val isToday = date == today
                    val isSelected = date == selectedDate
                    val inMonth = YearMonth.from(date) == activeMonth
                    val dots = eventsByDate[date].orEmpty().take(3)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDate(date) }
                            .padding(vertical = 3.dp)
                            .testTag(if (isSelected) "mini_month_selected_$date" else "mini_month_cell_$date"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> SunriseCoral
                                        isToday -> SunriseCoral.copy(alpha = 0.16f)
                                        else -> Color.Transparent
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> Color.White
                                    isToday -> SunriseCoral
                                    !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    else -> SunriseTextPrimary
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.height(5.dp)
                        ) {
                            dots.forEach { ev ->
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(Color(ev.color.hex))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SunriseVerticalResizeHandle(
    testTag: String,
    onDragDeltaDp: (Float) -> Unit,
    onReset: () -> Unit
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .width(10.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(testTag) {
                detectTapGestures(onDoubleTap = { onReset() })
            }
            .pointerInput(testTag) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDeltaDp(dragAmount / density.density)
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun SunriseHorizontalResizeHandle(
    testTag: String,
    onDragDeltaDp: (Float) -> Unit,
    onReset: () -> Unit
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .background(MaterialTheme.colorScheme.surface)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(testTag) {
                detectTapGestures(onDoubleTap = { onReset() })
            }
            .pointerInput(testTag) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDeltaDp(dragAmount / density.density)
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        )
    }
}

@Composable
private fun PanelQuickResizeStepper(
    label: String,
    onShrink: () -> Unit,
    onGrow: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "−",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onShrink)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "+",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onGrow)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

private fun CalendarViewMode.toIcon() = when (this) {
    CalendarViewMode.AGENDA -> Icons.Default.ViewAgenda
    CalendarViewMode.DAY -> Icons.Default.CalendarViewDay
    CalendarViewMode.WEEK -> Icons.Default.CalendarViewWeek
    CalendarViewMode.MONTH -> Icons.Default.CalendarMonth
    CalendarViewMode.WIDGET_PREVIEW -> Icons.Default.Widgets
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherLocationAndForecastDialog(
    weather: DailyWeather,
    activeLocationName: String,
    activeTimeZoneId: String,
    isDetectingLocation: Boolean = false,
    onAutoDetectCurrentLocation: () -> Unit = {},
    onSearchCity: (String) -> Unit = {},
    onSelectPreset: (WeatherLocationPreset) -> Unit,
    onRefreshLiveWeather: () -> Unit,
    onDismiss: () -> Unit
) {
    var citySearchQuery by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("weather_location_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = SunriseCoral
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Live Weather & Auto-Location",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${weather.locationName} (${"%.2f, %.2f".format(Locale.US, weather.latitude, weather.longitude)}) · $activeTimeZoneId",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                // One-Click Automatic Current Location Update CTA
                Button(
                    onClick = onAutoDetectCurrentLocation,
                    colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_auto_detect_location_button")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDetectingLocation) "Detecting Current Location…" else "Use My Current Location (One-Click)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Worldwide City Search Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = citySearchQuery,
                        onValueChange = { citySearchQuery = it },
                        label = { Text("Search any city worldwide (e.g. Austin, Paris, Seoul)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_search_city_input")
                    )
                    Button(
                        onClick = {
                            if (citySearchQuery.isNotBlank()) {
                                onSearchCity(citySearchQuery)
                                citySearchQuery = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("dialog_search_city_button")
                    ) {
                        Text("Set", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${weather.icon} ${weather.locationName} · ${weather.summary}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("🌅 Morn ${weather.morningTempF}°", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("☀️ Noon ${weather.afternoonTempF}°", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("🌙 Eve ${weather.eveningTempF}°", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            text = "Source: ${weather.apiSourceLabel} · Humidity ${weather.humidityPercent}% · Wind ${weather.windMph} mph",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Quick City Shortcuts",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeatherLocationPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = activeLocationName == preset.locationName,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.locationName, fontSize = 11.sp) },
                            modifier = Modifier.testTag("dialog_weather_preset_${preset.name}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onRefreshLiveWeather,
                        modifier = Modifier.testTag("dialog_refresh_live_weather_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pull Live Weather", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun SunriseNavigationDrawerSheet(
    state: CalendarUiState,
    onSelectViewMode: (CalendarViewMode) -> Unit,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onToggleDeviceCalendar: (Long) -> Unit,
    onScanOrSyncDeviceCalendars: () -> Unit,
    onSyncAllNow: () -> Unit,
    onAddAccount: () -> Unit,
    onOpenThreadsSso: () -> Unit = {},
    onOpenInstagramSso: () -> Unit = {},
    onOpenFacebookEvents: () -> Unit = {},
    onOpenNewWindow: () -> Unit = {},
    onPrintSchedulePdf: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenShare: () -> Unit = {},
    onOpenWearOs: () -> Unit = {}
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(305.dp)
            .testTag("sunrise_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            // Drawer Brand Header with Primary Email (Google / Gmail prioritized)
            val primaryAccount = state.primaryAccountDisplay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSettings() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .testTag("drawer_brand_header"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldenUserAvatarBadge(userProfile = state.userProfile, sizeDp = 38)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.userProfile.displayName.ifBlank { "Golden Calendar" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (primaryAccount.hasAccount && primaryAccount.email.isNotBlank()) {
                            Text(
                                text = primaryAccount.email,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (primaryAccount.isGoogleGmail) Color(0xFF4285F4) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("drawer_primary_email")
                            )
                        } else {
                            Text(
                                text = primaryAccount.providerBadge,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("drawer_primary_email")
                            )
                        }
                    }
                }
                if (primaryAccount.hasAccount) {
                    Surface(
                        color = if (primaryAccount.isGoogleGmail) {
                            Color(0xFF4285F4).copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("drawer_primary_email_badge")
                    ) {
                        Text(
                            text = "${primaryAccount.providerBadge} · Primary Account",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (primaryAccount.isGoogleGmail) Color(0xFF4285F4) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = SunriseDivider, modifier = Modifier.padding(vertical = 6.dp))

            // Google Calendar / Outlook View Switcher
            CalendarViewMode.entries.forEach { mode ->
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = if (mode == CalendarViewMode.AGENDA) "Schedule" else mode.label,
                            fontSize = 13.sp,
                            fontWeight = if (state.viewMode == mode) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    icon = { Icon(mode.toIcon(), contentDescription = mode.label) },
                    selected = state.viewMode == mode,
                    onClick = { onSelectViewMode(mode) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 1.dp)
                        .height(44.dp)
                        .testTag("drawer_view_${mode.name}")
                )
            }

            HorizontalDivider(color = SunriseDivider, modifier = Modifier.padding(vertical = 8.dp))

            // On-Device Calendars Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ON THIS PHONE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SunriseTextSecondary,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = if (state.deviceCalendars.isEmpty()) "Import" else "Sync",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseCoral,
                    modifier = Modifier
                        .clickable { onScanOrSyncDeviceCalendars() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("drawer_scan_device_calendars_button")
                )
            }

            if (state.deviceCalendars.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onScanOrSyncDeviceCalendars() }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = SunriseCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Show calendars already on this phone",
                        fontSize = 12.sp,
                        color = SunriseTextSecondary
                    )
                }
            } else {
                state.deviceCalendars.forEach { cal ->
                    val calColor = Color(cal.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleDeviceCalendar(cal.calendarId) }
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .testTag("drawer_device_cal_${cal.calendarId}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = cal.isEnabled,
                            onCheckedChange = { onToggleDeviceCalendar(cal.calendarId) },
                            colors = CheckboxDefaults.colors(checkedColor = calColor)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cal.displayName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = SunriseTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cal.accountName,
                                fontSize = 10.sp,
                                color = SunriseTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SunriseDivider, modifier = Modifier.padding(vertical = 8.dp))

            // Connected Accounts & Calendars Section
            Text(
                text = "MY CALENDARS & ACCOUNTS",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SunriseTextSecondary,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            state.platformAccounts.forEach { account ->
                val brandColor = Color(account.platform.brandColorHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTogglePlatform(account.platform) }
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .testTag("drawer_platform_${account.platform.name}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = account.isEnabled,
                        onCheckedChange = { onTogglePlatform(account.platform) },
                        colors = CheckboxDefaults.colors(checkedColor = brandColor)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.platform.displayName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SunriseTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${account.accountHandle} · ${account.syncedEventCount}",
                            fontSize = 10.sp,
                            color = SunriseTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = SunriseDivider, modifier = Modifier.padding(vertical = 8.dp))

            // Social SSO & FB Events Quick-Access Section
            val threadsSession = state.socialAuthSessions.firstOrNull { it.provider == SsoProvider.THREADS && it.isConnected }
            val instagramSession = state.socialAuthSessions.firstOrNull { it.provider == SsoProvider.INSTAGRAM && it.isConnected }
            val fbSession = state.socialAuthSessions.firstOrNull { it.provider == SsoProvider.FACEBOOK && it.isConnected }
            Text(
                text = "SOCIAL API SYNC & FB EVENTS",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = if (threadsSession != null) "Threads · ${threadsSession.accountHandle}" else "Sign in with Threads API",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF7C4DFF)
                    )
                },
                icon = { Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = Color(0xFF7C4DFF)) },
                selected = false,
                onClick = onOpenThreadsSso,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_threads_sso_button")
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = if (instagramSession != null) "Instagram · ${instagramSession.accountHandle}" else "Sign in with Instagram API",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE1306C)
                    )
                },
                icon = { Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = Color(0xFFE1306C)) },
                selected = false,
                onClick = onOpenInstagramSso,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_instagram_api_button")
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = if (fbSession != null) "FB Events · ${fbSession.accountHandle}" else "Add / Sync FB Events",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1877F2)
                    )
                },
                icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color(0xFF1877F2)) },
                selected = false,
                onClick = onOpenFacebookEvents,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_fb_events_button")
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))

            // Footer Actions: Refresh, New Window, Print PDF, Add Account, Settings
            NavigationDrawerItem(
                label = { Text("Refresh & Sync", fontSize = 13.sp) },
                icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                selected = false,
                onClick = onSyncAllNow,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text("Open New Window", fontSize = 13.sp) },
                icon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                selected = false,
                onClick = onOpenNewWindow,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_new_window_button")
            )
            NavigationDrawerItem(
                label = { Text("Print Schedule (PDF)", fontSize = 13.sp) },
                icon = { Icon(Icons.Default.Print, contentDescription = null) },
                selected = false,
                onClick = onPrintSchedulePdf,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_print_schedule_button")
            )
            NavigationDrawerItem(
                label = { Text("Add Account", fontSize = 13.sp) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                selected = false,
                onClick = onAddAccount,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text("Wear OS Companion", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF00897B)) },
                icon = { Icon(Icons.Default.Watch, contentDescription = null, tint = Color(0xFF00897B)) },
                selected = false,
                onClick = onOpenWearOs,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_wear_os_button")
            )
            NavigationDrawerItem(
                label = { Text("Share App & Calendars", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SunriseCoral) },
                icon = { Icon(Icons.Default.Share, contentDescription = null, tint = SunriseCoral) },
                selected = false,
                onClick = onOpenShare,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_share_button")
            )
            NavigationDrawerItem(
                label = { Text("Settings, Theme & Display", fontSize = 13.sp) },
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                selected = false,
                onClick = onOpenSettings,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .height(48.dp)
                    .testTag("drawer_open_settings_button")
            )
        }
    }
}
