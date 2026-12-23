package com.droid.sunrisecalendar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.LiveWeatherService
import com.droid.sunrisecalendar.data.PasskeyOperationOutcome
import com.droid.sunrisecalendar.data.PasskeyOperationResult
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.PrimaryAccountDisplay
import com.droid.sunrisecalendar.model.resolvePrimaryAccountDisplay
import com.droid.sunrisecalendar.model.AppFontFamily
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.BackendDatabaseHealthSummary
import com.droid.sunrisecalendar.model.BrowserLoginHandoff
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CalendarViewMode
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.DeviceCalendarInfo
import com.droid.sunrisecalendar.model.GoogleCalendarSyncJournalEntry
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.ICalImportSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.MicrosoftSyncSummary
import com.droid.sunrisecalendar.model.OAuthApiLoginSession
import com.droid.sunrisecalendar.model.OnboardingStep
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.PostgresqlDatabaseSyncStatus
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.SocialLoginConfirmation
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.data.OAuthAccountProfile
import com.droid.sunrisecalendar.data.OAuthTokenResult
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.ThirdPanelPlacement
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WearComplicationStyle
import com.droid.sunrisecalendar.model.WearWatchSyncStatus
import com.droid.sunrisecalendar.model.WeatherLocationPreset
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CalendarUiState(
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val dateNavigationNonce: Long = 0L,
    val viewMode: CalendarViewMode = CalendarViewMode.AGENDA,
    val isMiniMonthExpanded: Boolean = true,
    val isSocialIntegrationPanelExpanded: Boolean = false,
    val activeSocialPanelProvider: SsoProvider? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val visibleEvents: List<CalendarEvent> = emptyList(),
    val eventsByDate: Map<LocalDate, List<CalendarEvent>> = emptyMap(),
    val eventsForSelectedDate: List<CalendarEvent> = emptyList(),
    val widgetEvents: List<CalendarEvent> = emptyList(),
    val googleTasks: List<CalendarEvent> = emptyList(),
    val platformAccounts: List<PlatformAccount> = emptyList(),
    val selectedDateWeather: DailyWeather = CalendarDateUtils.getWeatherForDate(LocalDate.now()),
    val monthGridDates: List<LocalDate> = CalendarDateUtils.getMonthGridDates(YearMonth.now()),
    val weekDates: List<LocalDate> = CalendarDateUtils.getWeekDates(LocalDate.now()),
    val inspectingEvent: CalendarEvent? = null,
    val editingEvent: CalendarEvent? = null,
    val isEventEditorOpen: Boolean = false,
    val isIntegrationsSheetOpen: Boolean = false,
    val isDisplaySettingsOpen: Boolean = false,
    val isSettingsMenuOpen: Boolean = false,
    val isShareDialogOpen: Boolean = false,
    val isWearOsDialogOpen: Boolean = false,
    val wearWatchSyncStatus: WearWatchSyncStatus = WearWatchSyncStatus(),
    val isWeatherLocationDialogOpen: Boolean = false,
    val isSplashVisible: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val isOnboardingVisible: Boolean = true,
    val onboardingStep: OnboardingStep = OnboardingStep.ACCOUNT_LOGIN,
    val userProfile: SunriseUserProfile = SunriseUserProfile(),
    val googleSyncSummary: GoogleSyncSummary = GoogleSyncSummary(),
    val microsoftSyncSummary: MicrosoftSyncSummary = MicrosoftSyncSummary(),
    val twoFactorAuthState: TwoFactorAuthState = TwoFactorAuthState(),
    val passkeyCredentials: List<PasskeyCredential> = emptyList(),
    val icalImportSummary: ICalImportSummary = ICalImportSummary(),
    val activeOAuthSession: OAuthApiLoginSession? = null,
    val ssoPromptProvider: SsoProvider? = null,
    val loginPromptPlatform: IntegrationPlatform? = null,
    val uiScalePreset: UiScalePreset = UiScalePreset.STANDARD_100,
    val layoutOverrideMode: LayoutOverrideMode = LayoutOverrideMode.AUTO_DETECT,
    val widgetCustomization: WidgetCustomizationConfig = WidgetCustomizationConfig(),
    val appCustomization: AppCustomizationConfig = AppCustomizationConfig(),
    val lastSyncStatus: String = "Ready · Add your accounts or phone calendars to sync",
    val widgetShowWeather: Boolean = true,
    val widgetShowSocialBadges: Boolean = true,
    val knownTags: List<String> = CalendarRepository.DEFAULT_TAG_SUGGESTIONS,
    val postgresSyncStatus: PostgresqlDatabaseSyncStatus = PostgresqlDatabaseSyncStatus(),
    val isPostgresSyncInProgress: Boolean = false,
    val isDetectingWeatherLocation: Boolean = false,
    val isOffline: Boolean = false,
    val editorEntryType: CreationEntryType = CreationEntryType.EVENT,
    val editorInitialPlatform: IntegrationPlatform? = null,
    val prefilledEditorStartTime: LocalTime? = null,
    val editorInsertPrefill: com.droid.sunrisecalendar.data.CalendarInsertPrefill? = null,
    val isDefaultCalendarApp: Boolean = false,
    val isYearDatePickerOpen: Boolean = false,
    val deviceCalendars: List<DeviceCalendarInfo> = emptyList(),
    val customOAuthClientIds: Map<SsoProvider, String> = emptyMap(),
    val microsoftDeviceCodeChallenge: com.droid.sunrisecalendar.data.MicrosoftDeviceCodeChallenge? = null,
    val subscribedIcsUrls: List<String> = emptyList(),
    val inAppWebViewSession: Pair<SsoProvider, String>? = null,
    val loginSuccessConfirmation: SocialLoginConfirmation? = null,
    val pendingBrowserHandoff: BrowserLoginHandoff? = null,
    val socialAuthSessions: List<SocialAuthSessionRecord> = emptyList(),
    val googleSyncJournal: List<GoogleCalendarSyncJournalEntry> = emptyList(),
    val backendDatabaseHealth: BackendDatabaseHealthSummary = BackendDatabaseHealthSummary(),
    val lastPasskeyStatusMessage: String = ""
) {
    val primaryAccountDisplay: PrimaryAccountDisplay
        get() = resolvePrimaryAccountDisplay(
            userProfile = userProfile,
            googleSyncSummary = googleSyncSummary,
            microsoftSyncSummary = microsoftSyncSummary,
            socialAuthSessions = socialAuthSessions,
            deviceCalendars = deviceCalendars
        )
}

class CalendarViewModel(
    private val repository: CalendarRepository,
    private val initialDate: LocalDate = LocalDate.now(),
    private val onWidgetChanged: () -> Unit = {},
    showSplashOnLaunch: Boolean = false
) : ViewModel() {

    private val initialOnboardingDone = repository.isOnboardingCompleted()
    private val initialWidgetConfig = repository.loadWidgetCustomization()
    private val initialAppConfig = repository.loadAppCustomization()
    private val _uiState = MutableStateFlow(
        CalendarUiState(
            today = initialDate,
            selectedDate = initialDate,
            isSplashVisible = showSplashOnLaunch,
            hasCompletedOnboarding = initialOnboardingDone,
            isOnboardingVisible = !initialOnboardingDone,
            onboardingStep = OnboardingStep.ACCOUNT_LOGIN,
            userProfile = repository.loadUserProfile(),
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            twoFactorAuthState = repository.loadTwoFactorAuthState(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            icalImportSummary = repository.loadICalImportSummary(),
            uiScalePreset = repository.loadUiScalePreset(),
            layoutOverrideMode = repository.loadLayoutOverrideMode(),
            widgetCustomization = initialWidgetConfig,
            appCustomization = initialAppConfig,
            isSocialIntegrationPanelExpanded = initialAppConfig.showSocialIntegrationPanel,
            widgetShowWeather = initialWidgetConfig.showWeather,
            widgetShowSocialBadges = initialWidgetConfig.showSocialBadges
        )
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.keepCalendarLinksInApp = initialAppConfig.keepCalendarLinksInApp
        CalendarDateUtils.defaultUse24HourTime = initialAppConfig.use24HourTime
        recomputeState()
    }

    fun dismissSplashScreen() {
        _uiState.value = _uiState.value.copy(isSplashVisible = false)
    }

    fun replaySplashIntro() {
        _uiState.value = _uiState.value.copy(isSplashVisible = true)
    }

    fun setOnboardingStep(step: OnboardingStep) {
        _uiState.value = _uiState.value.copy(onboardingStep = step)
    }

    fun nextOnboardingStep() {
        val current = _uiState.value.onboardingStep
        val next = when (current) {
            OnboardingStep.ACCOUNT_LOGIN -> OnboardingStep.SOCIAL_INTEGRATIONS
            OnboardingStep.SOCIAL_INTEGRATIONS -> OnboardingStep.SETUP_CUSTOMIZATION
            OnboardingStep.SETUP_CUSTOMIZATION -> {
                completeOnboarding()
                return
            }
        }
        _uiState.value = _uiState.value.copy(onboardingStep = next)
    }

    fun previousOnboardingStep() {
        val current = _uiState.value.onboardingStep
        val prev = when (current) {
            OnboardingStep.ACCOUNT_LOGIN -> OnboardingStep.ACCOUNT_LOGIN
            OnboardingStep.SOCIAL_INTEGRATIONS -> OnboardingStep.ACCOUNT_LOGIN
            OnboardingStep.SETUP_CUSTOMIZATION -> OnboardingStep.SOCIAL_INTEGRATIONS
        }
        _uiState.value = _uiState.value.copy(onboardingStep = prev)
    }

    fun loginWithUsernamePassword(
        username: String,
        displayName: String,
        email: String,
        password: String
    ) {
        val updatedProfile = repository.loginWithUsernamePassword(
            username = username,
            displayName = displayName,
            email = email,
            password = password
        )
        _uiState.value = _uiState.value.copy(
            userProfile = updatedProfile,
            lastSyncStatus = "Signed in as ${updatedProfile.displayName} (@${updatedProfile.username})"
        )
        recomputeState()
    }

    fun updateUserProfileDetails(
        displayName: String,
        username: String,
        email: String,
        bio: String,
        phoneNumber: String,
        location: String,
        avatarUri: String,
        avatarPreset: String
    ) {
        val updatedProfile = repository.updateUserProfileDetails(
            displayName = displayName,
            username = username,
            email = email,
            bio = bio,
            phoneNumber = phoneNumber,
            location = location,
            avatarUri = avatarUri,
            avatarPreset = avatarPreset
        )
        _uiState.value = _uiState.value.copy(
            userProfile = updatedProfile,
            lastSyncStatus = "Updated profile${updatedProfile.displayName.takeIf { it.isNotBlank() }?.let { " for $it" }.orEmpty()} ✓"
        )
        recomputeState()
    }

    fun openSsoPrompt(provider: SsoProvider?) {
        _uiState.value = _uiState.value.copy(
            ssoPromptProvider = provider,
            loginSuccessConfirmation = if (provider != null) null else _uiState.value.loginSuccessConfirmation
        )
    }

    fun showSocialLoginConfirmation(confirmation: SocialLoginConfirmation) {
        _uiState.value = _uiState.value.copy(
            loginSuccessConfirmation = confirmation,
            ssoPromptProvider = null,
            loginPromptPlatform = null,
            inAppWebViewSession = null,
            pendingBrowserHandoff = null
        )
    }

    fun dismissSocialLoginConfirmation() {
        _uiState.value = _uiState.value.copy(loginSuccessConfirmation = null)
    }

    fun setPendingBrowserHandoff(handoff: BrowserLoginHandoff?) {
        _uiState.value = _uiState.value.copy(
            pendingBrowserHandoff = handoff,
            ssoPromptProvider = if (handoff != null) null else _uiState.value.ssoPromptProvider,
            inAppWebViewSession = if (handoff != null) null else _uiState.value.inAppWebViewSession
        )
    }

    fun completeBrowserHandoffLogin(
        provider: SsoProvider,
        accountHandle: String
    ): SocialAuthSessionRecord {
        val record = repository.completeBrowserHandoffLogin(provider, accountHandle)
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            pendingBrowserHandoff = null,
            ssoPromptProvider = null,
            inAppWebViewSession = null,
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = provider,
                accountHandle = record.accountHandle,
                authMethodLabel = record.authModeLabel,
                syncedEventsCount = record.syncedEventsCount,
                linkedProviders = listOf(provider),
                ssoTokenStatus = "Browser SSO Verified",
                viaExternalBrowser = true
            ),
            lastSyncStatus = "Signed in to ${provider.providerName} via Browser (${record.accountHandle})"
        )
        recomputeState()
        onWidgetChanged()
        return record
    }

    fun linkUnifiedMetaSocialSuite(
        accountHandle: String,
        primaryProvider: SsoProvider = SsoProvider.FACEBOOK,
        viaExternalBrowser: Boolean = false
    ): List<SocialAuthSessionRecord> {
        val records = repository.linkUnifiedMetaSocialSuite(
            accountHandle = accountHandle,
            primaryProvider = primaryProvider,
            viaExternalBrowser = viaExternalBrowser
        )
        val primary = records.firstOrNull { it.provider == primaryProvider } ?: records.first()
        val totalSynced = records.sumOf { it.syncedEventsCount }
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            pendingBrowserHandoff = null,
            ssoPromptProvider = null,
            inAppWebViewSession = null,
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = primaryProvider,
                accountHandle = primary.accountHandle,
                authMethodLabel = primary.authModeLabel,
                syncedEventsCount = totalSynced,
                linkedProviders = records.map { it.provider },
                ssoTokenStatus = "Meta Shared SSO Active (FB · IG · Threads)",
                viaExternalBrowser = viaExternalBrowser
            ),
            lastSyncStatus = "Linked Facebook, Instagram & Threads SSO (${primary.accountHandle})"
        )
        recomputeState()
        onWidgetChanged()
        return records
    }

    fun signInWithSso(
        provider: SsoProvider,
        customHandle: String = provider.defaultAccountHandle
    ) {
        val updatedProfile = repository.signInWithSso(provider, customHandle)
        val resolvedHandle = customHandle.ifBlank { provider.defaultAccountHandle.ifBlank { "${provider.providerName} Account" } }
        _uiState.value = _uiState.value.copy(
            userProfile = updatedProfile,
            ssoPromptProvider = null,
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = provider,
                accountHandle = resolvedHandle,
                authMethodLabel = "${provider.providerName} SSO",
                syncedEventsCount = repository.rawEvents.value.count { it.platform == provider.linkedPlatform },
                linkedProviders = listOf(provider),
                ssoTokenStatus = "SSO Session Active"
            ),
            lastSyncStatus = "Authenticated via ${provider.providerName} SSO (${customHandle.ifBlank { provider.defaultAccountHandle }})"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun selectDate(date: LocalDate) {
        val current = _uiState.value
        _uiState.value = current.copy(
            selectedDate = date,
            dateNavigationNonce = current.dateNavigationNonce + 1L
        )
        recomputeState()
    }

    fun setViewMode(mode: CalendarViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
        recomputeState()
    }

    fun toggleMiniMonthExpanded() {
        _uiState.value = _uiState.value.copy(isMiniMonthExpanded = !_uiState.value.isMiniMonthExpanded)
    }

    fun openYearDatePicker(date: LocalDate? = null) {
        if (date != null) {
            selectDate(date)
        }
        _uiState.value = _uiState.value.copy(
            isSplashVisible = false,
            isYearDatePickerOpen = true
        )
    }

    fun closeYearDatePicker() {
        _uiState.value = _uiState.value.copy(isYearDatePickerOpen = false)
    }

    fun toggleSearchActive() {
        val nextActive = !_uiState.value.isSearchActive
        _uiState.value = _uiState.value.copy(
            isSearchActive = nextActive,
            searchQuery = if (nextActive) _uiState.value.searchQuery else ""
        )
        recomputeState()
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        recomputeState()
    }

    fun navigatePrevious() {
        val current = _uiState.value.selectedDate
        val nextDate = when (_uiState.value.viewMode) {
            CalendarViewMode.DAY -> current.minusDays(1)
            CalendarViewMode.WEEK -> current.minusWeeks(1)
            CalendarViewMode.MONTH -> current.minusMonths(1)
            CalendarViewMode.AGENDA, CalendarViewMode.WIDGET_PREVIEW -> current.minusDays(7)
        }
        selectDate(nextDate)
    }

    fun navigateNext() {
        val current = _uiState.value.selectedDate
        val nextDate = when (_uiState.value.viewMode) {
            CalendarViewMode.DAY -> current.plusDays(1)
            CalendarViewMode.WEEK -> current.plusWeeks(1)
            CalendarViewMode.MONTH -> current.plusMonths(1)
            CalendarViewMode.AGENDA, CalendarViewMode.WIDGET_PREVIEW -> current.plusDays(7)
        }
        selectDate(nextDate)
    }

    fun jumpToToday() {
        val current = _uiState.value
        val targetToday = current.today
        _uiState.value = current.copy(
            selectedDate = targetToday,
            dateNavigationNonce = current.dateNavigationNonce + 1L,
            inspectingEvent = current.inspectingEvent?.takeIf { it.date == targetToday }
        )
        recomputeState()
    }

    fun togglePlatform(platform: IntegrationPlatform) {
        repository.togglePlatform(platform)
        recomputeState()
        onWidgetChanged()
    }

    fun loginToPlatform(platform: IntegrationPlatform, accountHandle: String) {
        repository.loginToPlatform(platform, accountHandle)
        val cleanHandle = accountHandle.trim().ifBlank { platform.defaultAccount }
        _uiState.value = _uiState.value.copy(
            loginPromptPlatform = null,
            lastSyncStatus = "Signed in to ${platform.displayName} as $cleanHandle"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun openPlatformLoginPrompt(platform: IntegrationPlatform?) {
        _uiState.value = _uiState.value.copy(loginPromptPlatform = platform)
    }

    fun completeOnboarding() {
        repository.setOnboardingCompleted(true)
        val collapsedConfig = _uiState.value.appCustomization.copy(showSocialIntegrationPanel = false)
        repository.saveAppCustomization(collapsedConfig)
        _uiState.value = _uiState.value.copy(
            hasCompletedOnboarding = true,
            isOnboardingVisible = false,
            appCustomization = collapsedConfig,
            isSocialIntegrationPanelExpanded = false,
            activeSocialPanelProvider = null,
            loginSuccessConfirmation = null,
            pendingBrowserHandoff = null,
            selectedDate = _uiState.value.today,
            viewMode = CalendarViewMode.AGENDA
        )
        recomputeState()
        onWidgetChanged()
    }

    fun setSocialIntegrationPanelExpanded(expanded: Boolean) {
        val updated = _uiState.value.appCustomization.copy(showSocialIntegrationPanel = expanded)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            isSocialIntegrationPanelExpanded = expanded,
            activeSocialPanelProvider = if (expanded) _uiState.value.activeSocialPanelProvider else null,
            lastSyncStatus = if (expanded) {
                "Expanded connected social linking menu"
            } else {
                "Collapsed connected social linking menu"
            }
        )
        onWidgetChanged()
    }

    fun toggleSocialIntegrationPanel() {
        setSocialIntegrationPanelExpanded(!_uiState.value.isSocialIntegrationPanelExpanded)
    }

    fun selectActiveSocialPanelProvider(provider: SsoProvider?) {
        if (provider == null) {
            _uiState.value = _uiState.value.copy(activeSocialPanelProvider = null)
            return
        }
        val updated = _uiState.value.appCustomization.copy(showSocialIntegrationPanel = true)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            isSocialIntegrationPanelExpanded = true,
            activeSocialPanelProvider = provider,
            lastSyncStatus = "Viewing ${provider.providerName} events & account linking"
        )
    }

    fun toggleActiveSocialPanelProvider(provider: SsoProvider) {
        val current = _uiState.value
        if (current.isSocialIntegrationPanelExpanded && current.activeSocialPanelProvider == provider) {
            _uiState.value = current.copy(activeSocialPanelProvider = null)
        } else {
            selectActiveSocialPanelProvider(provider)
        }
    }

    fun reopenOnboarding(step: OnboardingStep = OnboardingStep.ACCOUNT_LOGIN) {
        _uiState.value = _uiState.value.copy(
            isOnboardingVisible = true,
            onboardingStep = step
        )
    }

    fun setUiScalePreset(preset: UiScalePreset) {
        repository.saveUiScalePreset(preset)
        val updatedConfig = _uiState.value.appCustomization.copy(uiScaleFactor = preset.scaleFactor)
        repository.saveAppCustomization(updatedConfig)
        _uiState.value = _uiState.value.copy(
            uiScalePreset = preset,
            appCustomization = updatedConfig
        )
    }

    fun setUiScaleFactor(scaleFactor: Float) {
        val snapped = UiScalePreset.clampAndSnap(scaleFactor)
        val nearestPreset = UiScalePreset.nearestTo(snapped)
        repository.saveUiScalePreset(nearestPreset)
        val updatedConfig = _uiState.value.appCustomization.copy(uiScaleFactor = snapped)
        repository.saveAppCustomization(updatedConfig)
        _uiState.value = _uiState.value.copy(
            uiScalePreset = nearestPreset,
            appCustomization = updatedConfig
        )
    }

    fun setLayoutOverrideMode(mode: LayoutOverrideMode) {
        repository.saveLayoutOverrideMode(mode)
        _uiState.value = _uiState.value.copy(layoutOverrideMode = mode)
    }

    fun resizeCalendarPanelBy(deltaDp: Float) {
        val current = _uiState.value.appCustomization
        val nextWidth = (current.calendarPanelWidthDp + deltaDp).coerceIn(200f, 480f)
        val updated = current.copy(calendarPanelWidthDp = nextWidth)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
    }

    fun resizeEventDescriptorPanelBy(deltaDp: Float) {
        val current = _uiState.value.appCustomization
        val nextWidth = (current.inspectorPanelWidthDp + deltaDp).coerceIn(220f, 480f)
        val updated = current.copy(inspectorPanelWidthDp = nextWidth)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
    }

    fun resizeMainEventsPanelBy(deltaWeight: Float) {
        val current = _uiState.value.appCustomization
        val nextWeight = (current.mainEventsPanelWeight + deltaWeight).coerceIn(0.6f, 2.2f)
        val updated = current.copy(mainEventsPanelWeight = nextWeight)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
    }

    fun resizeCompactCalendarHeightBy(deltaDp: Float) {
        val current = _uiState.value.appCustomization
        val nextHeight = (current.compactCalendarHeightDp + deltaDp).coerceIn(110f, 360f)
        val updated = current.copy(compactCalendarHeightDp = nextHeight)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
    }

    fun resizeCompactEventDescriptorBy(deltaFraction: Float) {
        val current = _uiState.value.appCustomization
        val nextFraction = (current.compactEventDescriptorHeightFraction + deltaFraction).coerceIn(0.45f, 0.96f)
        val updated = current.copy(compactEventDescriptorHeightFraction = nextFraction)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
    }

    fun resizeThirdPanelBottomBy(deltaDp: Float) {
        val current = _uiState.value.appCustomization
        val nextHeight = (current.thirdPanelBottomHeightDp + deltaDp).coerceIn(140f, 420f)
        val updated = current.copy(thirdPanelBottomHeightDp = nextHeight)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
    }

    fun setPanelsControlMenuExpanded(expanded: Boolean) {
        val updated = _uiState.value.appCustomization.copy(showPanelsControlMenu = expanded)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = if (expanded) "Expanded Panels resize & layout menu" else "Collapsed Panels menu"
        )
    }

    fun togglePanelsControlMenu() {
        setPanelsControlMenuExpanded(!_uiState.value.appCustomization.showPanelsControlMenu)
    }

    fun setThirdPanelPlacement(placement: ThirdPanelPlacement) {
        val updated = _uiState.value.appCustomization.copy(thirdPanelPlacement = placement)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "3rd Event Descriptor panel set to ${placement.label}"
        )
    }

    fun resetPanelSizes() {
        val updated = _uiState.value.appCustomization.copy(
            calendarPanelWidthDp = 300f,
            inspectorPanelWidthDp = 305f,
            mainEventsPanelWeight = 1.0f,
            compactCalendarHeightDp = 200f,
            compactEventDescriptorHeightFraction = 0.78f,
            thirdPanelBottomHeightDp = 220f
        )
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "Reset Calendar, Main Events & Event Descriptor panel sizes to default"
        )
    }

    fun setDisplaySettingsOpen(open: Boolean) {
        // Unified into the single main Settings & Theme menu
        _uiState.value = _uiState.value.copy(
            isDisplaySettingsOpen = false,
            isSettingsMenuOpen = open
        )
    }

    fun setSettingsMenuOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(
            isSettingsMenuOpen = open,
            isDisplaySettingsOpen = false
        )
    }

    fun setShareDialogOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isShareDialogOpen = open)
    }

    fun setWearOsDialogOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isWearOsDialogOpen = open)
    }

    fun updateWearWatchSyncStatus(status: WearWatchSyncStatus) {
        _uiState.value = _uiState.value.copy(
            wearWatchSyncStatus = status,
            lastSyncStatus = status.lastSyncedLabel
        )
    }

    fun toggleWearSyncEnabled() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(wearSyncEnabled = !current.wearSyncEnabled)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = if (updated.wearSyncEnabled) "Wear OS companion sync enabled" else "Wear OS companion sync paused"
        )
        onWidgetChanged()
    }

    fun toggleWearShowWeatherOnTile() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(wearShowWeatherOnTile = !current.wearShowWeatherOnTile)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
        onWidgetChanged()
    }

    fun toggleWearHapticReminders() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(wearHapticReminders = !current.wearHapticReminders)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
        onWidgetChanged()
    }

    fun toggleWearQuickActionsEnabled() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(wearQuickActionsEnabled = !current.wearQuickActionsEnabled)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
        onWidgetChanged()
    }

    fun setWearComplicationStyle(style: WearComplicationStyle) {
        val current = _uiState.value.appCustomization
        val updated = current.copy(wearComplicationStyle = style)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "Wear OS complication set to ${style.label}"
        )
        onWidgetChanged()
    }

    fun setWeatherLocationDialogOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isWeatherLocationDialogOpen = open)
    }

    fun selectWeatherLocationPreset(
        preset: WeatherLocationPreset,
        allowNetwork: Boolean = false
    ) {
        val updated = _uiState.value.appCustomization.copy(
            weatherLocationName = preset.locationName,
            weatherLatitude = preset.latitude,
            weatherLongitude = preset.longitude
        )
        repository.saveAppCustomization(updated)
        val liveWeather = LiveWeatherService.fetchLiveWeather(
            date = _uiState.value.selectedDate,
            locationName = updated.weatherLocationName,
            latitude = updated.weatherLatitude,
            longitude = updated.weatherLongitude,
            useCelsius = updated.useCelsius,
            openWeatherApiKey = updated.openWeatherApiKey,
            allowNetwork = allowNetwork
        )
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            selectedDateWeather = liveWeather,
            lastSyncStatus = "Live Weather location set to ${preset.locationName} (${liveWeather.apiSourceLabel})"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun toggleSyncDayToDayCalendarWeather() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(syncDayToDayCalendarWeather = !current.syncDayToDayCalendarWeather)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = if (updated.syncDayToDayCalendarWeather) {
                "Linked day-to-day calendar weather to ${updated.weatherLocationName} (7-day window)"
            } else {
                "Hidden day-to-day weather badges on calendar dates"
            }
        )
        recomputeState()
        onWidgetChanged()
    }

    fun updateCustomWeatherLocation(
        locationName: String,
        latitude: Double,
        longitude: Double,
        openWeatherApiKey: String = _uiState.value.appCustomization.openWeatherApiKey,
        allowNetwork: Boolean = false
    ) {
        val cleanName = locationName.trim().ifBlank { "Custom Location" }
        val extractedZip = Regex("""\b\d{5}\b""").find(cleanName)?.value
            ?: _uiState.value.appCustomization.weatherZipCode
        val updated = _uiState.value.appCustomization.copy(
            weatherLocationName = cleanName,
            weatherZipCode = extractedZip,
            weatherLatitude = latitude,
            weatherLongitude = longitude,
            openWeatherApiKey = openWeatherApiKey.trim()
        )
        repository.saveAppCustomization(updated)
        val liveWeather = LiveWeatherService.fetchLiveWeather(
            date = _uiState.value.selectedDate,
            locationName = updated.weatherLocationName,
            latitude = updated.weatherLatitude,
            longitude = updated.weatherLongitude,
            useCelsius = updated.useCelsius,
            openWeatherApiKey = updated.openWeatherApiKey,
            allowNetwork = allowNetwork,
            referenceToday = _uiState.value.today
        )
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            selectedDateWeather = liveWeather,
            lastSyncStatus = "Linked day-to-day weather to $cleanName (${liveWeather.apiSourceLabel})"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun refreshLiveWeatherFromApi(
        allowNetwork: Boolean = false,
        forceRefresh: Boolean = true
    ): DailyWeather {
        val appConfig = _uiState.value.appCustomization
        val liveWeather = LiveWeatherService.fetchLiveWeather(
            date = _uiState.value.selectedDate,
            locationName = appConfig.weatherLocationName,
            latitude = appConfig.weatherLatitude,
            longitude = appConfig.weatherLongitude,
            useCelsius = appConfig.useCelsius,
            openWeatherApiKey = appConfig.openWeatherApiKey,
            allowNetwork = allowNetwork,
            forceRefresh = forceRefresh
        )
        _uiState.value = _uiState.value.copy(
            selectedDateWeather = liveWeather,
            lastSyncStatus = "Live Weather refreshed from ${liveWeather.apiSourceLabel} for ${liveWeather.locationName}"
        )
        onWidgetChanged()
        return liveWeather
    }

    fun applyFetchedLiveWeather(
        liveWeather: DailyWeather,
        statusMessage: String? = null
    ) {
        val appConfig = _uiState.value.appCustomization
        if (liveWeather.isLiveSynced) {
            LiveWeatherService.cacheLiveWeather(liveWeather, appConfig.useCelsius)
        }
        _uiState.value = _uiState.value.copy(
            selectedDateWeather = liveWeather,
            isDetectingWeatherLocation = false,
            lastSyncStatus = statusMessage
                ?: "Live weather synced for ${liveWeather.locationName} (${liveWeather.apiSourceLabel})"
        )
        onWidgetChanged()
    }

    fun setTimeZoneSync(
        timeZoneId: String,
        autoSync: Boolean = _uiState.value.appCustomization.autoSyncTimeZone
    ) {
        val cleanZone = timeZoneId.trim().ifBlank { "America/Los_Angeles" }
        val updated = _uiState.value.appCustomization.copy(
            timeZoneId = cleanZone,
            autoSyncTimeZone = autoSync
        )
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "Timezone sync updated to $cleanZone (Auto-Sync: ${if (autoSync) "ON" else "OFF"})"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun toggleAutoSyncTimeZone() {
        val current = _uiState.value.appCustomization
        val nextAuto = !current.autoSyncTimeZone
        setTimeZoneSync(timeZoneId = current.timeZoneId, autoSync = nextAuto)
    }

    fun loginAndSyncMicrosoftAccount(
        microsoftEmail: String,
        authToken: String = "msal-oauth2-token",
        usePasskey: Boolean = false
    ): MicrosoftSyncSummary {
        val summary = repository.loginAndSyncMicrosoftAccount(
            microsoftEmail = microsoftEmail,
            authToken = authToken,
            usePasskey = usePasskey
        )
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            microsoftSyncSummary = summary,
            passkeyCredentials = repository.loadPasskeyCredentials(),
            lastSyncStatus = summary.lastSyncedTimestamp
        )
        recomputeState()
        onWidgetChanged()
        return _uiState.value.microsoftSyncSummary
    }

    fun loginWithGoogleLoginApi(
        googleEmail: String,
        idToken: String = "google-oidc-token",
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val session = repository.loginWithGoogleLoginApi(
            googleEmail = googleEmail,
            idToken = idToken,
            usePasskey = usePasskey
        )
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            activeOAuthSession = session,
            ssoPromptProvider = null,
            lastSyncStatus = "Authenticated via ${session.apiEndpoint} (${session.accountIdentifier})"
        )
        recomputeState()
        onWidgetChanged()
        return session
    }

    fun loginWithFacebookLoginApi(
        facebookAccount: String,
        accessToken: String = "fb-graph-token",
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val session = repository.loginWithFacebookLoginApi(
            facebookAccount = facebookAccount,
            accessToken = accessToken,
            usePasskey = usePasskey
        )
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            activeOAuthSession = session,
            ssoPromptProvider = null,
            lastSyncStatus = "Authenticated via ${session.apiEndpoint} (${session.accountIdentifier})"
        )
        recomputeState()
        onWidgetChanged()
        return session
    }

    fun signInWithPasskey(
        provider: SsoProvider,
        customHandle: String = provider.defaultAccountHandle
    ) {
        val updatedProfile = repository.signInWithPasskey(provider, customHandle)
        _uiState.value = _uiState.value.copy(
            userProfile = updatedProfile,
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            ssoPromptProvider = null,
            lastSyncStatus = "Signed in with Passkey (FIDO2/WebAuthn) for ${provider.providerName}"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun authenticateSocialMediaAccount(
        provider: SsoProvider,
        accountHandle: String,
        passwordOrToken: String = "verified-social-session",
        usePasskey: Boolean = false
    ): SocialAuthSessionRecord {
        val sessionRecord = repository.authenticateSocialMediaAccount(
            provider = provider,
            accountHandle = accountHandle,
            passwordOrToken = passwordOrToken,
            usePasskey = usePasskey
        )
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            ssoPromptProvider = null,
            loginPromptPlatform = null,
            pendingBrowserHandoff = null,
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = provider,
                accountHandle = sessionRecord.accountHandle,
                authMethodLabel = sessionRecord.authModeLabel,
                syncedEventsCount = sessionRecord.syncedEventsCount,
                linkedProviders = listOf(provider),
                ssoTokenStatus = if (usePasskey) "Passkey SSO Verified" else "Active SSO Session"
            ),
            lastSyncStatus = "${sessionRecord.authenticatedAtLabel} (${sessionRecord.accountHandle})"
        )
        recomputeState()
        onWidgetChanged()
        return sessionRecord
    }

    fun disconnectSocialMediaAccount(provider: SsoProvider) {
        val updatedProfile = repository.disconnectSocialMediaAccount(provider)
        _uiState.value = _uiState.value.copy(
            userProfile = updatedProfile,
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            ssoPromptProvider = null,
            loginPromptPlatform = null,
            lastSyncStatus = "Disconnected ${provider.providerName} session"
        )
        recomputeState()
        onWidgetChanged()
    }

    /**
     * Purges all connected Google, Microsoft 365, Facebook, Instagram, and Threads accounts,
     * OAuth tokens, passkeys, and active sessions (called after Settings verification).
     */
    fun purgeAllConnectedAccounts() {
        val clearedProfile = repository.purgeAllConnectedAccounts()
        _uiState.value = _uiState.value.copy(
            userProfile = clearedProfile,
            socialAuthSessions = repository.loadSocialAuthSessions(),
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            twoFactorAuthState = repository.loadTwoFactorAuthState(),
            activeOAuthSession = null,
            activeSocialPanelProvider = null,
            pendingBrowserHandoff = null,
            loginSuccessConfirmation = null,
            microsoftDeviceCodeChallenge = null,
            ssoPromptProvider = null,
            loginPromptPlatform = null,
            lastSyncStatus = "Purged all connected accounts & active sessions"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun registerPasskeyForSso(provider: SsoProvider): PasskeyCredential {
        val credential = repository.registerPasskeyForSso(provider)
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            lastSyncStatus = "Registered Passkey (${credential.credentialId}) for ${provider.providerName}"
        )
        recomputeState()
        return credential
    }

    fun registerPrimaryPasskey(username: String = _uiState.value.userProfile.username): PasskeyCredential {
        val credential = repository.registerPrimaryPasskey(username)
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            lastPasskeyStatusMessage = "Registered Primary Account Passkey (${credential.credentialId})",
            lastSyncStatus = "Registered Primary Account Passkey (${credential.credentialId})"
        )
        recomputeState()
        return credential
    }

    fun recordSystemPasskeyResult(result: PasskeyOperationResult) {
        if (result.credential != null &&
            (result.outcome == PasskeyOperationOutcome.VERIFIED_SYSTEM_CREDENTIAL_MANAGER ||
                result.outcome == PasskeyOperationOutcome.REGISTERED_LOCAL_FALLBACK ||
                result.outcome == PasskeyOperationOutcome.NEEDS_PROVIDER_SETUP)
        ) {
            repository.saveSystemPasskeyCredential(
                credential = result.credential,
                markSignedIn = result.outcome == PasskeyOperationOutcome.VERIFIED_SYSTEM_CREDENTIAL_MANAGER ||
                    result.outcome == PasskeyOperationOutcome.REGISTERED_LOCAL_FALLBACK
            )
        }
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            lastPasskeyStatusMessage = result.statusMessage,
            lastSyncStatus = result.statusMessage
        )
        recomputeState()
        onWidgetChanged()
    }

    fun enableAndGenerateTwoFactorQr(
        username: String = _uiState.value.userProfile.username
    ): TwoFactorAuthState {
        val state = repository.enableAndGenerateTwoFactorQr(username)
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            twoFactorAuthState = state,
            lastSyncStatus = "Generated 2-Step Verification QR Code (Secret: ${state.secretKeyBase32})"
        )
        recomputeState()
        return state
    }

    fun verifyTwoFactorCode(enteredCode: String): TwoFactorAuthState {
        val state = repository.verifyTwoFactorCode(enteredCode)
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            twoFactorAuthState = state,
            lastSyncStatus = if (state.isVerified) {
                "2-Step Verification (2FA) verified with code ${state.lastVerifiedCode}"
            } else {
                "Invalid 2-Step Verification code. Expected 6-digit TOTP."
            }
        )
        recomputeState()
        return state
    }

    fun importIcsContent(
        icsText: String,
        sourceFileName: String = "imported_calendar.ics"
    ): List<CalendarEvent> {
        val imported = repository.importIcsContent(
            icsText = icsText,
            sourceFileName = sourceFileName,
            fallbackDate = _uiState.value.selectedDate,
            defaultTimeZoneId = _uiState.value.appCustomization.timeZoneId
        )
        _uiState.value = _uiState.value.copy(
            icalImportSummary = repository.loadICalImportSummary(),
            lastSyncStatus = "Imported ${imported.size} iCal events from $sourceFileName"
        )
        recomputeState()
        onWidgetChanged()
        return imported
    }

    fun importBuiltInSampleIcsCalendar(): List<CalendarEvent> {
        val imported = repository.importBuiltInSampleIcsCalendar(
            baseDate = _uiState.value.selectedDate,
            timeZoneId = _uiState.value.appCustomization.timeZoneId
        )
        _uiState.value = _uiState.value.copy(
            icalImportSummary = repository.loadICalImportSummary(),
            lastSyncStatus = "Imported ${imported.size} events from golden_calendar_import.ics"
        )
        recomputeState()
        onWidgetChanged()
        return imported
    }

    fun importIcsFromPhysicalFile(file: File): List<CalendarEvent> {
        val imported = repository.importIcsFromPhysicalFile(
            file = file,
            fallbackDate = _uiState.value.selectedDate,
            defaultTimeZoneId = _uiState.value.appCustomization.timeZoneId
        )
        _uiState.value = _uiState.value.copy(
            icalImportSummary = repository.loadICalImportSummary(),
            lastSyncStatus = "Imported ${imported.size} iCal events from physical file ${file.name}"
        )
        recomputeState()
        onWidgetChanged()
        return imported
    }

    fun exportEventsToPhysicalIcsFile(file: File): File {
        val exported = repository.exportEventsToPhysicalIcsFile(
            file = file,
            timeZoneId = _uiState.value.appCustomization.timeZoneId
        )
        _uiState.value = _uiState.value.copy(
            lastSyncStatus = "Exported calendar to physical iCal file ${exported.name}"
        )
        return exported
    }

    fun syncGoogleTasksWithGoogleAccount(): GoogleSyncSummary {
        val currentSummary = _uiState.value.googleSyncSummary
        val targetEmail = currentSummary.googleAccountEmail.ifBlank { "calendar@account.local" }
        val updatedScopes = currentSummary.enabledScopes + GoogleSyncScope.GOOGLE_TASKS
        return loginAndSyncGoogleAccount(
            googleEmail = targetEmail,
            scopes = updatedScopes
        )
    }

    fun setAppFontFamily(fontFamily: AppFontFamily) {
        val updated = _uiState.value.appCustomization.copy(fontFamily = fontFamily)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "Typography changed to ${fontFamily.label}"
        )
        onWidgetChanged()
    }

    fun loginAndSyncGoogleAccount(
        googleEmail: String,
        passwordOrToken: String = "google-oauth-active-token",
        scopes: Set<GoogleSyncScope> = _uiState.value.googleSyncSummary.enabledScopes.ifEmpty {
            GoogleSyncScope.entries.toSet()
        }
    ): GoogleSyncSummary {
        val summary = repository.loginAndSyncGoogleAccount(
            googleEmail = googleEmail,
            passwordOrToken = passwordOrToken,
            scopes = scopes
        )
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            googleSyncSummary = summary,
            lastSyncStatus = summary.lastSyncedTimestamp
        )
        recomputeState()
        onWidgetChanged()
        return _uiState.value.googleSyncSummary
    }

    fun toggleGoogleSyncScope(scope: GoogleSyncScope) {
        val currentSummary = _uiState.value.googleSyncSummary
        val currentScopes = currentSummary.enabledScopes
        val nextScopes = if (scope in currentScopes) {
            currentScopes - scope
        } else {
            currentScopes + scope
        }
        val updatedSummary = currentSummary.copy(enabledScopes = nextScopes)
        repository.saveGoogleSyncSummary(updatedSummary)
        _uiState.value = _uiState.value.copy(googleSyncSummary = updatedSummary)
        if (currentSummary.isGoogleLoggedIn) {
            loginAndSyncGoogleAccount(
                googleEmail = currentSummary.googleAccountEmail,
                scopes = nextScopes
            )
        }
    }

    fun createGoogleCalendarTask(
        title: String,
        notes: String = "",
        dueDate: LocalDate = _uiState.value.selectedDate,
        taskListName: String = "My Tasks"
    ): CalendarEvent {
        val task = repository.createGoogleCalendarTask(
            title = title,
            notes = notes,
            dueDate = dueDate,
            taskListName = taskListName
        )
        _uiState.value = _uiState.value.copy(
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            lastSyncStatus = "Created Google Calendar Task: ${task.title}"
        )
        recomputeState()
        onWidgetChanged()
        return task
    }

    fun resetToFreshInstallation() {
        repository.resetToFreshInstallation()
        val freshWidgetConfig = repository.loadWidgetCustomization()
        val freshAppConfig = repository.loadAppCustomization()
        _uiState.value = _uiState.value.copy(
            selectedDate = initialDate,
            userProfile = repository.loadUserProfile(),
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            twoFactorAuthState = repository.loadTwoFactorAuthState(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            icalImportSummary = repository.loadICalImportSummary(),
            activeOAuthSession = null,
            uiScalePreset = repository.loadUiScalePreset(),
            layoutOverrideMode = repository.loadLayoutOverrideMode(),
            widgetCustomization = freshWidgetConfig,
            appCustomization = freshAppConfig,
            isSocialIntegrationPanelExpanded = freshAppConfig.showSocialIntegrationPanel,
            activeSocialPanelProvider = null,
            widgetShowWeather = freshWidgetConfig.showWeather,
            widgetShowSocialBadges = freshWidgetConfig.showSocialBadges,
            hasCompletedOnboarding = repository.isOnboardingCompleted(),
            isSettingsMenuOpen = false,
            lastSyncStatus = "App reset to fresh installation state"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun setWidgetViewMode(mode: WidgetViewMode) {
        val updated = _uiState.value.widgetCustomization.copy(widgetViewMode = mode)
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(widgetCustomization = updated)
        recomputeState()
        onWidgetChanged()
    }

    fun setWidgetThemeStyle(style: WidgetThemeStyle) {
        val updated = _uiState.value.widgetCustomization.copy(themeStyle = style)
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(widgetCustomization = updated)
        onWidgetChanged()
    }

    fun setWidgetMaxVisibleEvents(maxEvents: Int) {
        val clamped = maxEvents.coerceIn(2, 10)
        val updated = _uiState.value.widgetCustomization.copy(maxVisibleEvents = clamped)
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(widgetCustomization = updated)
        recomputeState()
        onWidgetChanged()
    }

    fun toggleWidgetCompactRows() {
        val current = _uiState.value.widgetCustomization
        val updated = current.copy(compactRows = !current.compactRows)
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(widgetCustomization = updated)
        onWidgetChanged()
    }

    fun toggleWidgetWeather() {
        val current = _uiState.value.widgetCustomization
        val nextShow = !current.showWeather
        val updated = current.copy(showWeather = nextShow)
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(
            widgetCustomization = updated,
            widgetShowWeather = nextShow
        )
        onWidgetChanged()
    }

    fun toggleWidgetSocialBadges() {
        val current = _uiState.value.widgetCustomization
        val nextShow = !current.showSocialBadges
        val updated = current.copy(showSocialBadges = nextShow)
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(
            widgetCustomization = updated,
            widgetShowSocialBadges = nextShow
        )
        onWidgetChanged()
    }

    fun toggleWidgetPlatform(platform: IntegrationPlatform) {
        val current = _uiState.value.widgetCustomization
        val nextDisabled = current.disabledWidgetPlatforms.toMutableSet().apply {
            if (!add(platform.name)) remove(platform.name)
        }
        val updated = current.copy(disabledWidgetPlatforms = nextDisabled)
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(widgetCustomization = updated)
        recomputeState()
        onWidgetChanged()
    }

    fun setWidgetShowAllPlatforms() {
        val updated = _uiState.value.widgetCustomization.copy(disabledWidgetPlatforms = emptySet())
        repository.saveWidgetCustomization(updated)
        _uiState.value = _uiState.value.copy(widgetCustomization = updated)
        recomputeState()
        onWidgetChanged()
    }

    fun setAppThemeAccent(accent: AppThemeAccent) {
        val updated = _uiState.value.appCustomization.copy(themeAccent = accent)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
        onWidgetChanged()
    }

    fun setAppThemeMode(mode: com.droid.sunrisecalendar.model.AppThemeMode) {
        val updated = _uiState.value.appCustomization.copy(themeMode = mode)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "Theme switched to ${mode.label} mode"
        )
        onWidgetChanged()
    }

    fun toggleDarkMode() {
        val currentMode = _uiState.value.appCustomization.themeMode
        val next = if (currentMode == com.droid.sunrisecalendar.model.AppThemeMode.DARK) {
            com.droid.sunrisecalendar.model.AppThemeMode.LIGHT
        } else {
            com.droid.sunrisecalendar.model.AppThemeMode.DARK
        }
        setAppThemeMode(next)
    }

    fun setDetectingWeatherLocation(detecting: Boolean) {
        _uiState.value = _uiState.value.copy(isDetectingWeatherLocation = detecting)
    }

    fun setOfflineStatus(offline: Boolean) {
        _uiState.value = _uiState.value.copy(isOffline = offline)
    }

    fun applyDetectedWeatherLocation(
        detected: com.droid.sunrisecalendar.data.DetectedWeatherLocation,
        allowNetwork: Boolean = false
    ): DailyWeather {
        val currentConfig = _uiState.value.appCustomization
        val resolvedZone = if (currentConfig.autoSyncTimeZone && detected.timeZoneId.isNotBlank()) {
            detected.timeZoneId
        } else {
            currentConfig.timeZoneId
        }
        val updated = currentConfig.copy(
            weatherLocationName = detected.locationName,
            weatherLatitude = detected.latitude,
            weatherLongitude = detected.longitude,
            timeZoneId = resolvedZone
        )
        repository.saveAppCustomization(updated)
        val liveWeather = LiveWeatherService.fetchLiveWeather(
            date = _uiState.value.selectedDate,
            locationName = updated.weatherLocationName,
            latitude = updated.weatherLatitude,
            longitude = updated.weatherLongitude,
            useCelsius = updated.useCelsius,
            openWeatherApiKey = updated.openWeatherApiKey,
            allowNetwork = allowNetwork
        )
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            selectedDateWeather = liveWeather,
            isDetectingWeatherLocation = false,
            lastSyncStatus = "Updated live weather to ${detected.locationName} (${detected.sourceLabel})"
        )
        recomputeState()
        onWidgetChanged()
        return liveWeather
    }

    fun toggleUseCelsius() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(useCelsius = !current.useCelsius)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
        recomputeState()
        onWidgetChanged()
    }

    fun setDefaultReminderMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(0, 1440)
        val updated = _uiState.value.appCustomization.copy(defaultReminderMinutes = clamped)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "Default event reminder set to ${if (clamped == 0) "At time of event" else "$clamped min before"}"
        )
    }

    fun setDefaultEventDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(15, 480)
        val updated = _uiState.value.appCustomization.copy(defaultEventDurationMinutes = clamped)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = "Default event duration set to $clamped min"
        )
    }

    fun toggleDeviceCalendar(calendarId: Long) {
        val updatedCalendars = repository.toggleDeviceCalendar(calendarId)
        _uiState.value = _uiState.value.copy(deviceCalendars = updatedCalendars)
        recomputeState()
        onWidgetChanged()
    }

    fun syncDeviceCalendarsFromContext(context: android.content.Context): Int {
        val count = repository.discoverAndSyncDeviceCalendars(context)
        val discovered = repository.loadDeviceCalendars()
        _uiState.value = _uiState.value.copy(
            deviceCalendars = discovered,
            lastSyncStatus = if (discovered.isNotEmpty()) {
                "Connected ${discovered.size} device calendar(s) · $count events synced"
            } else {
                "Calendar access active · ready to sync on-device calendars"
            }
        )
        recomputeState()
        onWidgetChanged()
        return count
    }

    fun toggleStartWeekOnMonday() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(startWeekOnMonday = !current.startWeekOnMonday)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
        recomputeState()
        onWidgetChanged()
    }

    fun setUse24HourTime(use24Hour: Boolean) {
        val current = _uiState.value.appCustomization
        val updated = current.copy(use24HourTime = use24Hour)
        CalendarDateUtils.defaultUse24HourTime = use24Hour
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = if (use24Hour) "Time format switched to 24-hour clock (HH:mm)" else "Time format switched to 12-hour clock (AM/PM)"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun toggleUse24HourTime() {
        setUse24HourTime(!_uiState.value.appCustomization.use24HourTime)
    }

    fun toggleWorkProfile() {
        val current = _uiState.value.appCustomization
        val next = !current.useWorkProfile
        val updated = current.copy(
            useWorkProfile = next,
            exchangeConfig = current.exchangeConfig.copy(useWorkProfile = next)
        )
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = if (next) "Work Profile mode enabled (corporate badge active)" else "Switched back to Personal Profile mode"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun connectExchangeAccount(config: com.droid.sunrisecalendar.model.ExchangeAccountConfig): String? {
        val error = com.droid.sunrisecalendar.data.ExchangeCorporateService.validateConfig(config)
        if (error != null) return error
        val saved = repository.connectAndSyncExchangeAccount(config)
        val refreshedApp = repository.loadAppCustomization()
        _uiState.value = _uiState.value.copy(
            appCustomization = refreshedApp,
            lastSyncStatus = "Exchange (${saved.protocol}) connected for ${saved.email} · ${saved.syncedEventsCount} corporate events synced"
        )
        recomputeState()
        onWidgetChanged()
        return null
    }

    fun syncExchangeAccount() {
        val count = repository.syncExchangeAccount()
        val refreshedApp = repository.loadAppCustomization()
        _uiState.value = _uiState.value.copy(
            appCustomization = refreshedApp,
            lastSyncStatus = "Exchange re-synced · $count corporate events up to date"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun disconnectExchangeAccount() {
        repository.disconnectExchangeAccount()
        val refreshedApp = repository.loadAppCustomization()
        _uiState.value = _uiState.value.copy(
            appCustomization = refreshedApp,
            lastSyncStatus = "Corporate Exchange account disconnected"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun addCustomCalendar(
        name: String,
        colorHex: Long = 0xFFFF5A36L,
        description: String = ""
    ): com.droid.sunrisecalendar.model.CustomCalendarInfo {
        val created = repository.upsertCustomCalendar(name = name, colorHex = colorHex, description = description)
        val refreshedApp = repository.loadAppCustomization()
        _uiState.value = _uiState.value.copy(
            appCustomization = refreshedApp,
            lastSyncStatus = "Added new calendar \"${created.name}\""
        )
        recomputeState()
        onWidgetChanged()
        return created
    }

    fun deleteCustomCalendar(calendarId: String) {
        repository.deleteCustomCalendar(calendarId)
        val refreshedApp = repository.loadAppCustomization()
        _uiState.value = _uiState.value.copy(
            appCustomization = refreshedApp,
            lastSyncStatus = "Removed custom calendar"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun toggleShowWeatherBanner() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(showWeatherBanner = !current.showWeatherBanner)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
    }

    fun syncConnectedPlatforms() {
        val syncedCount = repository.syncConnectedPlatforms()
        _uiState.value = _uiState.value.copy(
            lastSyncStatus = "Synced $syncedCount updates from Google, Facebook & Threads just now"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun openCreateEvent(
        defaultDate: LocalDate = _uiState.value.selectedDate,
        entryType: CreationEntryType = CreationEntryType.EVENT,
        startTime: LocalTime? = null,
        initialPlatform: IntegrationPlatform? = null
    ) {
        _uiState.value = _uiState.value.copy(
            editingEvent = null,
            selectedDate = defaultDate,
            isEventEditorOpen = true,
            inspectingEvent = null,
            editorEntryType = entryType,
            editorInitialPlatform = initialPlatform,
            prefilledEditorStartTime = startTime
        )
    }

    /**
     * Opens the Create Event editor directly when the user taps the '+' button on the
     * Android home screen widget (dismissing splash/onboarding if needed so the editor appears immediately).
     */
    fun openCreateEventFromWidget(date: LocalDate = _uiState.value.today) {
        if (!_uiState.value.hasCompletedOnboarding) {
            repository.setOnboardingCompleted(true)
        }
        _uiState.value = _uiState.value.copy(
            isSplashVisible = false,
            hasCompletedOnboarding = true,
            isOnboardingVisible = false,
            editingEvent = null,
            selectedDate = date,
            isEventEditorOpen = true,
            inspectingEvent = null,
            editorEntryType = CreationEntryType.EVENT,
            editorInitialPlatform = null,
            prefilledEditorStartTime = null,
            lastSyncStatus = "Add new event from Golden Calendar widget"
        )
        recomputeState()
    }

    /**
     * Opens a specific event directly when the user taps an event row on the Android home screen widget.
     */
    fun openEventFromWidget(eventId: String, fallbackDate: LocalDate = _uiState.value.today) {
        if (!_uiState.value.hasCompletedOnboarding) {
            repository.setOnboardingCompleted(true)
        }
        val matched = _uiState.value.visibleEvents.firstOrNull {
            it.id == eventId || it.id.substringBefore("_") == eventId.substringBefore("_")
        } ?: repository.rawEvents.value.firstOrNull {
            it.id == eventId || it.id == eventId.substringBefore("_")
        }
        val targetDate = matched?.date ?: fallbackDate
        _uiState.value = _uiState.value.copy(
            isSplashVisible = false,
            hasCompletedOnboarding = true,
            isOnboardingVisible = false,
            selectedDate = targetDate,
            isEventEditorOpen = false,
            inspectingEvent = matched
        )
        recomputeState()
    }

    fun openEditEvent(event: CalendarEvent) {
        // Editing an occurrence of a series edits the whole series (base event), like "All events" in Google Calendar.
        val baseEvent = repository.rawEvents.value.firstOrNull { it.id == event.id.substringBefore("_") } ?: event
        _uiState.value = _uiState.value.copy(
            editingEvent = baseEvent,
            editorEntryType = baseEvent.entryType,
            editorInitialPlatform = baseEvent.platform,
            prefilledEditorStartTime = null,
            isEventEditorOpen = true,
            inspectingEvent = null
        )
    }

    fun closeEventEditor() {
        _uiState.value = _uiState.value.copy(
            editingEvent = null,
            editorInitialPlatform = null,
            prefilledEditorStartTime = null,
            editorInsertPrefill = null,
            isEventEditorOpen = false
        )
    }

    private fun dismissIntroForIntent() {
        if (!_uiState.value.hasCompletedOnboarding) {
            repository.setOnboardingCompleted(true)
        }
    }

    /** Opens the Create Event editor prefilled from another app's Android `ACTION_INSERT` / `ACTION_EDIT` calendar intent. */
    fun openCreateEventFromCalendarIntent(prefill: com.droid.sunrisecalendar.data.CalendarInsertPrefill) {
        dismissIntroForIntent()
        _uiState.value = _uiState.value.copy(
            isSplashVisible = false,
            hasCompletedOnboarding = true,
            isOnboardingVisible = false,
            editingEvent = null,
            selectedDate = prefill.date,
            isEventEditorOpen = true,
            inspectingEvent = null,
            editorEntryType = CreationEntryType.EVENT,
            editorInitialPlatform = null,
            prefilledEditorStartTime = prefill.startTime,
            editorInsertPrefill = prefill,
            lastSyncStatus = if (prefill.title.isNotBlank()) {
                "New event \"${prefill.title}\" from another app — review & save in Golden Calendar"
            } else {
                "New event from another app — review & save in Golden Calendar"
            }
        )
        recomputeState()
    }

    /** Jumps every view (mini calendar, Day/Week/Month/Agenda) to [date] for Android calendar intents & in-app calendar links. */
    fun openDateFromCalendarIntent(date: LocalDate, statusMessage: String = "Opened $date in Golden Calendar") {
        dismissIntroForIntent()
        _uiState.value = _uiState.value.copy(
            isSplashVisible = false,
            hasCompletedOnboarding = true,
            isOnboardingVisible = false,
            lastSyncStatus = statusMessage
        )
        selectDate(date)
    }

    fun setDefaultCalendarAppStatus(isDefault: Boolean) {
        if (_uiState.value.isDefaultCalendarApp != isDefault) {
            _uiState.value = _uiState.value.copy(isDefaultCalendarApp = isDefault)
        }
    }

    fun toggleKeepCalendarLinksInApp() {
        val current = _uiState.value.appCustomization
        val updated = current.copy(keepCalendarLinksInApp = !current.keepCalendarLinksInApp)
        repository.saveAppCustomization(updated)
        com.droid.sunrisecalendar.data.ExternalEventLinkLauncher.keepCalendarLinksInApp = updated.keepCalendarLinksInApp
        _uiState.value = _uiState.value.copy(
            appCustomization = updated,
            lastSyncStatus = if (updated.keepCalendarLinksInApp) {
                "Calendar links now open only inside Golden Calendar"
            } else {
                "Calendar links may open Google Calendar / Outlook apps"
            }
        )
    }

    fun inspectEvent(event: CalendarEvent?) {
        _uiState.value = _uiState.value.copy(inspectingEvent = event)
    }

    fun setIntegrationsSheetOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isIntegrationsSheetOpen = open)
    }

    fun saveEvent(
        event: CalendarEvent,
        scope: com.droid.sunrisecalendar.model.RecurrenceEditScope = com.droid.sunrisecalendar.model.RecurrenceEditScope.ALL_INSTANCES
    ) {
        val isEdit = event.id.isNotBlank()
        val normalized = event.copy(
            tags = event.tags.map { CalendarRepository.normalizeTag(it) }.filter { it.length > 1 }.distinct(),
            isModifiedByUser = event.isModifiedByUser || isEdit
        )
        val saved = repository.saveEventWithScope(normalized, scope)
        val hasCloudPushTarget = (saved.platform == IntegrationPlatform.MICROSOFT && repository.hasRealOAuthToken(SsoProvider.MICROSOFT)) ||
            (saved.platform == IntegrationPlatform.GOOGLE_CALENDAR && repository.hasRealOAuthToken(SsoProvider.GOOGLE))
        if (hasCloudPushTarget) {
            Thread {
                runCatching { repository.pushEventToConnectedCloudIfAvailable(saved) }
            }.start()
        }
        _uiState.value = _uiState.value.copy(
            editingEvent = null,
            isEventEditorOpen = false,
            inspectingEvent = null,
            lastSyncStatus = "${if (isEdit) "Updated" else "Created"} ${saved.entryType.label.lowercase()} \"${saved.title}\""
        )
        recomputeState()
        onWidgetChanged()
    }

    fun updateEventTagsAndNotes(eventId: String, tags: List<String>, customNotes: String) {
        val updated = repository.updateEventTagsAndNotes(eventId, tags, customNotes)
        val inspecting = _uiState.value.inspectingEvent
        _uiState.value = _uiState.value.copy(
            inspectingEvent = if (updated != null && inspecting != null) {
                inspecting.copy(tags = updated.tags, customUserNotes = updated.customUserNotes, isModifiedByUser = true)
            } else {
                inspecting
            },
            lastSyncStatus = "Saved tags & notes${updated?.let { " for \"${it.title}\"" }.orEmpty()}"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun searchByTag(tag: String) {
        _uiState.value = _uiState.value.copy(
            isSearchActive = true,
            searchQuery = CalendarRepository.normalizeTag(tag),
            inspectingEvent = null
        )
        recomputeState()
    }

    /** Completes a real provider login after the OAuth redirect + token exchange succeeded. */
    fun completeRealOAuthLogin(
        provider: SsoProvider,
        profile: OAuthAccountProfile,
        token: OAuthTokenResult,
        viaExternalBrowser: Boolean = true
    ) {
        val updatedProfile = repository.completeRealOAuthLogin(provider, profile, token)
        val handle = profile.email.ifBlank { profile.displayName }.ifBlank { "${provider.providerName} Account" }
        val syncedCount = repository.rawEvents.value.count { it.platform == provider.linkedPlatform }
        _uiState.value = _uiState.value.copy(
            userProfile = updatedProfile,
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            ssoPromptProvider = null,
            loginPromptPlatform = null,
            inAppWebViewSession = null,
            pendingBrowserHandoff = null,
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = provider,
                accountHandle = handle,
                authMethodLabel = if (viaExternalBrowser) "${provider.providerName} Browser OAuth SSO" else "${provider.providerName} OAuth 2.0 SSO",
                syncedEventsCount = syncedCount,
                linkedProviders = listOf(provider),
                ssoTokenStatus = "OAuth 2.0 Token Active",
                viaExternalBrowser = viaExternalBrowser
            ),
            activeOAuthSession = OAuthApiLoginSession(
                providerName = provider.providerName,
                apiEndpoint = provider.oauthAuthorizeUrl,
                clientId = "",
                accessTokenPreview = token.accessToken.take(6) + "…",
                grantedScopes = com.droid.sunrisecalendar.data.RealOAuthLoginService.scopesFor(provider),
                authenticatedAccount = handle,
                realLoginPageUrl = provider.realLoginPageUrl,
                passwordVerified = true
            ),
            lastSyncStatus = "Signed in to ${provider.providerName} as $handle (verified by ${provider.providerName})"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun reportStatus(message: String) {
        _uiState.value = _uiState.value.copy(lastSyncStatus = message, ssoPromptProvider = null, loginPromptPlatform = null)
    }

    /** Links events from a Facebook Graph Events API JSON response (including Page/Instagram/Threads events). */
    fun importFacebookEventsJson(json: String): Int {
        val count = repository.importFacebookEventsJson(json)
        if (count > 0) {
            _uiState.value = _uiState.value.copy(
                lastSyncStatus = "Linked $count Facebook / Meta events into Golden Calendar"
            )
            recomputeState()
            onWidgetChanged()
        }
        return count
    }

    /** Re-reads repository state after background work (cloud / PostgreSQL sync). */
    fun refreshFromRepository(statusMessage: String? = null) {
        _uiState.value = _uiState.value.copy(
            userProfile = repository.loadUserProfile(),
            googleSyncSummary = repository.loadGoogleSyncSummary(),
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            lastSyncStatus = statusMessage ?: _uiState.value.lastSyncStatus
        )
        recomputeState()
        onWidgetChanged()
    }

    fun configurePostgresSync(restBaseUrl: String, apiKey: String) {
        val status = repository.configurePostgresSync(restBaseUrl, apiKey)
        _uiState.value = _uiState.value.copy(postgresSyncStatus = status, lastSyncStatus = status.lastSyncLabel)
    }

    fun setPostgresSyncInProgress(inProgress: Boolean) {
        _uiState.value = _uiState.value.copy(isPostgresSyncInProgress = inProgress)
    }

    fun saveCustomOAuthClientId(provider: SsoProvider, clientId: String) {
        repository.saveCustomOAuthClientId(provider, clientId)
        recomputeState()
    }

    fun setMicrosoftDeviceCodeChallenge(challenge: com.droid.sunrisecalendar.data.MicrosoftDeviceCodeChallenge?) {
        _uiState.value = _uiState.value.copy(microsoftDeviceCodeChallenge = challenge)
    }

    fun removeSubscribedIcsUrl(url: String) {
        repository.removeSubscribedIcsUrl(url)
        recomputeState()
        onWidgetChanged()
    }

    fun openInAppWebViewAuth(provider: SsoProvider, url: String) {
        _uiState.value = _uiState.value.copy(
            inAppWebViewSession = provider to url,
            ssoPromptProvider = null,
            loginPromptPlatform = null,
            loginSuccessConfirmation = null,
            pendingBrowserHandoff = null
        )
    }

    fun closeInAppWebViewAuth() {
        _uiState.value = _uiState.value.copy(inAppWebViewSession = null)
    }

    // ---------------------------------------------------------------------------------------------
    // v2.21.0: Contacts Birthdays (Google & Apple) + National Holidays
    // ---------------------------------------------------------------------------------------------

    private fun updateAppConfig(transform: (AppCustomizationConfig) -> AppCustomizationConfig): AppCustomizationConfig {
        val updated = transform(_uiState.value.appCustomization)
        repository.saveAppCustomization(updated)
        _uiState.value = _uiState.value.copy(appCustomization = updated)
        return updated
    }

    /** User declined the onboarding "Link your Contacts app?" prompt. */
    fun declineContactsBirthdayPrompt() {
        updateAppConfig { it.copy(contactsBirthdayPromptAnswered = true, contactsBirthdaysLinked = false) }
        _uiState.value = _uiState.value.copy(lastSyncStatus = "Contacts not linked · you can link birthdays anytime in Settings")
    }

    private fun onBirthdaysImported(count: Int, sourceLabel: String) {
        updateAppConfig { it.copy(contactsBirthdayPromptAnswered = true, contactsBirthdaysLinked = true) }
        _uiState.value = _uiState.value.copy(
            lastSyncStatus = if (count > 0) {
                "🎂 Imported $count birthdays from $sourceLabel"
            } else {
                "Contacts linked · no birthdays found in $sourceLabel yet"
            }
        )
        recomputeState()
        onWidgetChanged()
    }

    /** User accepted the prompt & granted READ_CONTACTS: import every birthday from the Contacts app. */
    fun linkContactsBirthdaysFromDevice(context: android.content.Context): Int {
        val count = repository.importContactBirthdaysFromDevice(context)
        onBirthdaysImported(count, "your Contacts app")
        return count
    }

    /** Imports birthdays from Google/Apple contact rows (used by tests & non-device sources). */
    fun importContactBirthdays(birthdays: List<com.droid.sunrisecalendar.data.ContactBirthday>, sourceLabel: String): Int {
        val count = repository.importContactBirthdays(birthdays, sourceLabel)
        onBirthdaysImported(count, sourceLabel)
        return count
    }

    /** Imports birthdays from an Apple Contacts / iCloud `.vcf` export. */
    fun importBirthdaysFromVcf(vcfContent: String): Int {
        val count = repository.importContactBirthdaysFromVcf(vcfContent)
        onBirthdaysImported(count, "Apple Contacts (.vcf)")
        return count
    }

    fun unlinkContactsBirthdays() {
        val removed = repository.removeContactBirthdays()
        updateAppConfig { it.copy(contactsBirthdaysLinked = false) }
        _uiState.value = _uiState.value.copy(lastSyncStatus = "Removed $removed contact birthdays")
        recomputeState()
        onWidgetChanged()
    }

    fun toggleShowNationalHolidays() {
        val updated = updateAppConfig { it.copy(showNationalHolidays = !it.showNationalHolidays) }
        val count = repository.syncNationalHolidays(updated.holidayCountryCode, updated.showNationalHolidays)
        val country = com.droid.sunrisecalendar.data.HolidayCountry.fromCode(updated.holidayCountryCode)
        _uiState.value = _uiState.value.copy(
            lastSyncStatus = if (updated.showNationalHolidays) {
                "Showing $count ${country.displayName} national holidays"
            } else {
                "National holidays hidden"
            }
        )
        recomputeState()
        onWidgetChanged()
    }

    fun setHolidayCountry(countryCode: String) {
        val country = com.droid.sunrisecalendar.data.HolidayCountry.fromCode(countryCode)
        val updated = updateAppConfig { it.copy(holidayCountryCode = country.code, showNationalHolidays = true) }
        val count = repository.syncNationalHolidays(updated.holidayCountryCode, enabled = true)
        _uiState.value = _uiState.value.copy(
            lastSyncStatus = "${country.flag} Showing $count ${country.displayName} national holidays"
        )
        recomputeState()
        onWidgetChanged()
    }

    /** Called from MainActivity at launch: makes sure holiday events exist for the chosen country. */
    fun ensureNationalHolidays() {
        if (repository.ensureNationalHolidays() > 0) {
            recomputeState()
            onWidgetChanged()
        }
    }

    fun syncDeviceOutlookContactsFromContext(context: android.content.Context): Int {
        val count = repository.syncDeviceOutlookAndSystemContacts(context)
        _uiState.value = _uiState.value.copy(
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            lastSyncStatus = if (count > 0) {
                "Synced $count Outlook & device contacts (birthdays added to calendar)"
            } else {
                "Contacts access active · 0 device contacts found"
            }
        )
        recomputeState()
        onWidgetChanged()
        return count
    }

    fun createOutlookToDoTask(
        title: String,
        notes: String = "",
        dueDate: LocalDate = _uiState.value.selectedDate,
        listName: String = "Microsoft To Do"
    ): CalendarEvent {
        val created = repository.createOutlookToDoTask(title, notes, dueDate, listName)
        if (repository.hasRealOAuthToken(SsoProvider.MICROSOFT)) {
            Thread {
                runCatching { repository.pushEventToConnectedCloudIfAvailable(created) }
            }.start()
        }
        _uiState.value = _uiState.value.copy(
            microsoftSyncSummary = repository.loadMicrosoftSyncSummary(),
            lastSyncStatus = "Created Outlook To Do task \"${created.title}\""
        )
        recomputeState()
        onWidgetChanged()
        return created
    }

    fun syncFacebookEventsFromWebPayload(rawBridgeJson: String): Int {
        val imported = repository.syncFacebookEventsCalendarFromWebPayload(rawBridgeJson)
        val fbSession = repository.loadSocialAuthSessions().firstOrNull { it.provider == SsoProvider.FACEBOOK }
        val handle = fbSession?.accountHandle?.ifBlank { "Facebook Events Calendar" } ?: "Facebook Events Calendar"
        _uiState.value = _uiState.value.copy(
            inAppWebViewSession = null,
            pendingBrowserHandoff = null,
            userProfile = repository.loadUserProfile(),
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = SsoProvider.FACEBOOK,
                accountHandle = handle,
                authMethodLabel = "Facebook Events Calendar SSO",
                syncedEventsCount = fbSession?.syncedEventsCount ?: imported,
                linkedProviders = listOf(SsoProvider.FACEBOOK),
                ssoTokenStatus = "Facebook Events Session Active"
            ),
            lastSyncStatus = if (imported > 0) {
                "Synced $imported events from Facebook Events Calendar"
            } else {
                "Connected to Facebook Events Calendar · open an event or click 'Add to Calendar' to import"
            }
        )
        recomputeState()
        onWidgetChanged()
        return imported
    }

    fun syncThreadsFromWebPayload(rawBridgeJson: String): Int {
        val (handle, imported) = repository.syncThreadsFromWebPayload(rawBridgeJson)
        val threadsSession = repository.loadSocialAuthSessions().firstOrNull { it.provider == SsoProvider.THREADS }
        _uiState.value = _uiState.value.copy(
            inAppWebViewSession = null,
            pendingBrowserHandoff = null,
            userProfile = repository.loadUserProfile(),
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = SsoProvider.THREADS,
                accountHandle = handle,
                authMethodLabel = "Threads SSO (In-App)",
                syncedEventsCount = threadsSession?.syncedEventsCount ?: imported,
                linkedProviders = listOf(SsoProvider.THREADS),
                ssoTokenStatus = "Threads SSO Active"
            ),
            lastSyncStatus = if (imported > 0) {
                "Signed in with Threads SSO ($handle) · synced $imported Threads events"
            } else {
                "Signed in with Threads SSO ($handle) · accessible across Golden Calendar"
            }
        )
        recomputeState()
        onWidgetChanged()
        return imported
    }

    fun syncInstagramFromWebPayload(rawBridgeJson: String): Int {
        val (handle, imported) = repository.syncInstagramFromWebPayload(rawBridgeJson)
        val igSession = repository.loadSocialAuthSessions().firstOrNull { it.provider == SsoProvider.INSTAGRAM }
        val linked = if (igSession?.authModeLabel?.contains("Threads", ignoreCase = true) == true) {
            listOf(SsoProvider.INSTAGRAM, SsoProvider.THREADS)
        } else {
            listOf(SsoProvider.INSTAGRAM)
        }
        _uiState.value = _uiState.value.copy(
            inAppWebViewSession = null,
            pendingBrowserHandoff = null,
            userProfile = repository.loadUserProfile(),
            loginSuccessConfirmation = SocialLoginConfirmation(
                provider = SsoProvider.INSTAGRAM,
                accountHandle = handle,
                authMethodLabel = igSession?.authModeLabel ?: "Instagram API SSO",
                syncedEventsCount = igSession?.syncedEventsCount ?: imported,
                linkedProviders = linked,
                ssoTokenStatus = if (linked.size > 1) "Instagram + Threads SSO Active" else "Instagram SSO Active"
            ),
            lastSyncStatus = if (imported > 0) {
                "Signed in with Instagram API ($handle) · synced $imported calendar events"
            } else {
                "Signed in with Instagram API ($handle) · ready to sync events"
            }
        )
        recomputeState()
        onWidgetChanged()
        return imported
    }

    fun addFacebookEventFromUrl(
        eventUrl: String,
        titleHint: String = "",
        date: LocalDate = _uiState.value.selectedDate,
        location: String = ""
    ): CalendarEvent {
        val added = repository.addFacebookEventFromUrl(
            eventUrl = eventUrl,
            titleHint = titleHint,
            date = date,
            location = location
        )
        _uiState.value = _uiState.value.copy(
            ssoPromptProvider = null,
            inspectingEvent = added,
            selectedDate = added.date,
            lastSyncStatus = "Added FB Event \"${added.title}\" to calendar"
        )
        recomputeState()
        onWidgetChanged()
        return added
    }

    fun deleteEvent(
        eventId: String,
        scope: com.droid.sunrisecalendar.model.RecurrenceEditScope = com.droid.sunrisecalendar.model.RecurrenceEditScope.ALL_INSTANCES
    ) {
        if ((eventId.startsWith("msft-live-") && repository.hasRealOAuthToken(SsoProvider.MICROSOFT)) ||
            (eventId.startsWith("gcal-live-") && repository.hasRealOAuthToken(SsoProvider.GOOGLE))
        ) {
            Thread {
                runCatching { repository.deleteEventFromConnectedCloudIfAvailable(eventId) }
            }.start()
        }
        repository.deleteEventWithScope(eventId, scope)
        _uiState.value = _uiState.value.copy(
            inspectingEvent = null,
            editingEvent = null,
            isEventEditorOpen = false
        )
        recomputeState()
        onWidgetChanged()
    }

    fun toggleTaskCompleted(eventId: String) {
        repository.toggleTaskCompleted(eventId)
        recomputeState()
        onWidgetChanged()
    }

    fun updateRsvpStatus(eventId: String, status: RsvpStatus) {
        repository.updateRsvpStatus(eventId, status)
        val refreshedInspect = _uiState.value.inspectingEvent?.let { current ->
            if (current.id == eventId || current.id.substringBefore("_") == eventId.substringBefore("_")) {
                current.copy(rsvpStatus = status)
            } else {
                current
            }
        }
        _uiState.value = _uiState.value.copy(inspectingEvent = refreshedInspect)
        recomputeState()
        onWidgetChanged()
    }

    private fun recomputeState() {
        val current = _uiState.value
        val selected = current.selectedDate
        val accounts = repository.platformAccounts.value
        val enabledPlatforms = accounts.filter { it.isEnabled }.map { it.platform }.toSet()
        val appConfig = current.appCustomization
        val widgetConfig = current.widgetCustomization

        val monthDates = CalendarDateUtils.getMonthGridDates(
            yearMonth = YearMonth.from(selected),
            startWeekOnMonday = appConfig.startWeekOnMonday
        )
        val weekDates = CalendarDateUtils.getWeekDates(
            date = selected,
            startWeekOnMonday = appConfig.startWeekOnMonday
        )

        val rangeStart = minOf(monthDates.first(), selected.minusDays(7), current.today.minusDays(7))
        val rangeEnd = maxOf(monthDates.last(), selected.plusDays(21), current.today.plusDays(21))

        val disabledDeviceIds = repository.loadDisabledDeviceCalendarIds()
        val disabledPrefixes = disabledDeviceIds.map { "android-cal-$it-" }
        val query = current.searchQuery.trim()
        val expanded = CalendarDateUtils.expandSeriesWithExceptions(
            events = repository.rawEvents.value.filter { evt ->
                evt.platform in enabledPlatforms &&
                    disabledPrefixes.none { prefix -> evt.id.startsWith(prefix) }
            },
            rangeStart = rangeStart,
            rangeEnd = rangeEnd
        )
            .filter { event ->
                if (query.isEmpty()) {
                    true
                } else {
                    event.tags.any { it.contains(query, ignoreCase = true) } ||
                        event.customUserNotes.contains(query, ignoreCase = true) ||
                        event.title.contains(query, ignoreCase = true) ||
                        event.description.contains(query, ignoreCase = true) ||
                        event.location.contains(query, ignoreCase = true) ||
                        event.socialHandle.contains(query, ignoreCase = true) ||
                        event.platform.displayName.contains(query, ignoreCase = true)
                }
            }
            .sortedWith(
                compareBy<CalendarEvent> { it.date }
                    .thenBy { if (it.isAllDay) 0 else 1 }
                    .thenBy { it.startTime }
            )

        val byDate = expanded.groupBy { it.date }
        val forSelected = byDate[selected].orEmpty()
        val allRawEvents = repository.rawEvents.value
        val googleTasksList = allRawEvents
            .filter { it.platform == IntegrationPlatform.TASKS }
            .sortedWith(compareBy<CalendarEvent> { it.isCompleted }.thenBy { it.date }.thenBy { it.startTime })
        val currentGoogleSummary = repository.loadGoogleSyncSummary()
        val currentMicrosoftSummary = repository.loadMicrosoftSyncSummary()

        _uiState.value = current.copy(
            visibleEvents = expanded,
            eventsByDate = byDate,
            eventsForSelectedDate = forSelected,
            widgetEvents = repository.getUpcomingEventsForWidget(
                fromDate = current.today,
                limit = widgetConfig.maxVisibleEvents.coerceIn(10, 40),
                rangeDays = 45
            ),
            googleTasks = googleTasksList,
            googleSyncSummary = currentGoogleSummary.copy(
                syncedTasksCount = googleTasksList.size,
                syncedEventsCount = allRawEvents.count { it.platform == IntegrationPlatform.GOOGLE_CALENDAR }
            ),
            microsoftSyncSummary = currentMicrosoftSummary.copy(
                syncedOutlookEventsCount = allRawEvents.count { it.platform == IntegrationPlatform.MICROSOFT }
            ),
            twoFactorAuthState = repository.loadTwoFactorAuthState(),
            passkeyCredentials = repository.loadPasskeyCredentials(),
            icalImportSummary = repository.loadICalImportSummary(),
            knownTags = repository.allKnownTags(),
            deviceCalendars = repository.loadDeviceCalendars(),
            customOAuthClientIds = SsoProvider.entries.associateWith { repository.loadCustomOAuthClientId(it) },
            subscribedIcsUrls = repository.loadSubscribedIcsUrls(),
            postgresSyncStatus = repository.loadPostgresSyncStatus(),
            socialAuthSessions = repository.loadSocialAuthSessions(),
            googleSyncJournal = repository.loadGoogleSyncJournal(),
            backendDatabaseHealth = repository.loadBackendDatabaseHealth(),
            platformAccounts = accounts,
            selectedDateWeather = LiveWeatherService.fetchLiveWeather(
                date = selected,
                locationName = appConfig.weatherLocationName,
                latitude = appConfig.weatherLatitude,
                longitude = appConfig.weatherLongitude,
                useCelsius = appConfig.useCelsius,
                openWeatherApiKey = appConfig.openWeatherApiKey,
                allowNetwork = false,
                referenceToday = current.today
            ),
            monthGridDates = monthDates,
            weekDates = weekDates
        )
    }

    class Factory(
        private val repository: CalendarRepository,
        private val initialDate: LocalDate = LocalDate.now(),
        private val onWidgetChanged: () -> Unit = {},
        private val showSplashOnLaunch: Boolean = false
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarViewModel(repository, initialDate, onWidgetChanged, showSplashOnLaunch) as T
        }
    }
}
