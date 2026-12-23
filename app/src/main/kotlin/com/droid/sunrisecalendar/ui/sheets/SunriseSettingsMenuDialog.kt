package com.droid.sunrisecalendar.ui.sheets

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.droid.sunrisecalendar.data.FeedbackDiagnostics
import com.droid.sunrisecalendar.data.FeedbackReportType
import com.droid.sunrisecalendar.data.GitHubIssueTrackerService
import com.droid.sunrisecalendar.data.PasskeyCredentialManagerService
import com.droid.sunrisecalendar.data.PasskeyProviderSystem
import com.droid.sunrisecalendar.data.SunriseEventNotificationEngine
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppFontFamily
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.AppThemeMode
import com.droid.sunrisecalendar.model.BackendDatabaseHealthSummary
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.GoogleCalendarSyncJournalEntry
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.HashtagThemePaletteResolver
import com.droid.sunrisecalendar.model.ICalImportSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.MicrosoftSyncSummary
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.PostgresqlDatabaseSyncStatus
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.ThirdPanelPlacement
import com.droid.sunrisecalendar.model.TimeZoneSyncOption
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WeatherLocationPreset
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import com.droid.sunrisecalendar.ui.onboarding.QrCodeCanvasView
import com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.theme.toComposeFontFamily
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseSettingsMenuDialog(
    userProfile: SunriseUserProfile,
    appCustomization: AppCustomizationConfig,
    uiScalePreset: UiScalePreset,
    layoutOverrideMode: LayoutOverrideMode = LayoutOverrideMode.AUTO_DETECT,
    detectedLayoutLabel: String = "",
    platformAccounts: List<PlatformAccount>,
    googleSyncSummary: GoogleSyncSummary,
    googleTasks: List<CalendarEvent>,
    microsoftSyncSummary: MicrosoftSyncSummary = MicrosoftSyncSummary(),
    twoFactorAuthState: TwoFactorAuthState = TwoFactorAuthState(),
    passkeyCredentials: List<PasskeyCredential> = emptyList(),
    icalImportSummary: ICalImportSummary = ICalImportSummary(),
    currentWeather: DailyWeather? = null,
    widgetCustomization: WidgetCustomizationConfig = WidgetCustomizationConfig(),
    onSelectWidgetViewMode: (WidgetViewMode) -> Unit = {},
    onSelectWidgetTheme: (WidgetThemeStyle) -> Unit = {},
    onSelectWidgetMaxVisibleEvents: (Int) -> Unit = {},
    onToggleWidgetWeather: () -> Unit = {},
    onToggleWidgetSocialBadges: () -> Unit = {},
    onToggleWidgetCompactRows: () -> Unit = {},
    onSelectDefaultReminderMinutes: (Int) -> Unit = {},
    onSelectDefaultEventDurationMinutes: (Int) -> Unit = {},
    onSelectFontFamily: (AppFontFamily) -> Unit,
    onSelectThemeAccent: (AppThemeAccent) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onToggleDarkMode: () -> Unit = {},
    onToggleSocialIntegrationPanel: () -> Unit = {},
    onTogglePanelsControlMenu: () -> Unit = {},
    onSelectThirdPanelPlacement: (ThirdPanelPlacement) -> Unit = {},
    onResizeCalendarPanelBy: (Float) -> Unit = {},
    onResizeMainEventsPanelBy: (Float) -> Unit = {},
    onResizeEventDescriptorPanelBy: (Float) -> Unit = {},
    onResizeThirdPanelBottomBy: (Float) -> Unit = {},
    onResetPanelSizes: () -> Unit = {},
    onSelectUiScale: (UiScalePreset) -> Unit,
    onChangeUiScaleFactor: (Float) -> Unit = { onSelectUiScale(UiScalePreset.nearestTo(it)) },
    onSelectLayoutOverride: (LayoutOverrideMode) -> Unit = {},
    onOpenOnboardingAndSso: () -> Unit = {},
    onReplaySplashIntro: () -> Unit = {},
    onToggleUseCelsius: () -> Unit,
    onToggleUse24HourTime: () -> Unit = {},
    onToggleWorkProfile: () -> Unit = {},
    onConnectExchange: (com.droid.sunrisecalendar.model.ExchangeAccountConfig) -> String? = { null },
    onSyncExchange: () -> Unit = {},
    onDisconnectExchange: () -> Unit = {},
    onToggleStartWeekOnMonday: () -> Unit,
    onUpdateUserProfile: (String, String, String, String) -> Unit,
    onUpdateUserProfileDetails: (String, String, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onOpenSsoLogin: (SsoProvider) -> Unit,
    onOpenPlatformLogin: (IntegrationPlatform) -> Unit,
    onLoginWithGoogleLoginApi: (String) -> Unit = {},
    onLoginWithFacebookLoginApi: (String) -> Unit = {},
    onSignInWithPasskey: (SsoProvider) -> Unit = {},
    onRegisterPasskeyForSso: (SsoProvider) -> Unit = {},
    onRegisterPrimaryPasskey: () -> Unit = {},
    onCreateSystemPasskey: (PasskeyProviderSystem) -> Unit = {},
    onSignInSystemPasskey: (PasskeyProviderSystem) -> Unit = {},
    lastPasskeyStatusMessage: String = "",
    onGenerateTwoFactorQr: () -> Unit = {},
    onVerifyTwoFactorCode: (String) -> Unit = {},
    onLoginAndSyncGoogleAccount: (String, String) -> Unit,
    onToggleGoogleSyncScope: (GoogleSyncScope) -> Unit,
    onSyncGoogleTasksWithGoogleAccount: () -> Unit = {},
    onCreateGoogleTask: (String, String, String) -> Unit,
    onToggleTaskCompleted: (String) -> Unit,
    onLoginAndSyncMicrosoftAccount: (String, String) -> Unit = { _, _ -> },
    onSyncDeviceContacts: () -> Unit = {},
    onCreateOutlookTask: (String, String) -> Unit = { _, _ -> },
    onLaunchInAppLogin: (SsoProvider, String) -> Unit = { _, _ -> },
    onSelectWeatherLocationPreset: (WeatherLocationPreset) -> Unit = {},
    onAutoDetectWeatherLocation: () -> Unit = {},
    onSearchWeatherCity: (String) -> Unit = {},
    onOpenNewWindow: () -> Unit = {},
    onPrintSchedulePdf: () -> Unit = {},
    onUpdateCustomWeatherLocation: (String, Double, Double, String) -> Unit = { _, _, _, _ -> },
    onRefreshLiveWeather: () -> Unit = {},
    onToggleSyncDayToDayCalendarWeather: () -> Unit = {},
    isDefaultCalendarApp: Boolean = false,
    onToggleKeepCalendarLinksInApp: () -> Unit = {},
    onLinkContactsBirthdays: () -> Unit = {},
    onImportBirthdaysVcf: (String) -> Unit = {},
    onUnlinkContactsBirthdays: () -> Unit = {},
    birthdayEventsCount: Int = 0,
    holidayEventsCount: Int = 0,
    onToggleShowNationalHolidays: () -> Unit = {},
    onSelectHolidayCountry: (String) -> Unit = {},
    onSetTimeZoneSync: (String) -> Unit = {},
    onToggleAutoSyncTimeZone: () -> Unit = {},
    onImportBuiltInSampleIcs: () -> Unit = {},
    onImportRawIcsContent: (String, String) -> Unit = { _, _ -> },
    onImportPhysicalIcsFile: (File) -> Unit = {},
    onExportPhysicalIcsFile: (File) -> Unit = {},
    postgresSyncStatus: PostgresqlDatabaseSyncStatus = PostgresqlDatabaseSyncStatus(),
    isPostgresSyncInProgress: Boolean = false,
    onConfigurePostgresSync: (String, String) -> Unit = { _, _ -> },
    onSyncPostgresNow: () -> Unit = {},
    socialAuthSessions: List<SocialAuthSessionRecord> = emptyList(),
    googleSyncJournal: List<GoogleCalendarSyncJournalEntry> = emptyList(),
    backendDatabaseHealth: BackendDatabaseHealthSummary = BackendDatabaseHealthSummary(),
    onAuthenticateSocialAccount: (SsoProvider, String) -> Unit = { _, _ -> },
    onDisconnectSocialAccount: (SsoProvider) -> Unit = {},
    onLaunchRealOAuthLogin: (SsoProvider, String) -> Unit = { _, _ -> },
    onStartMicrosoftDeviceCodeFlow: (String) -> Unit = {},
    onSubscribeLiveIcsUrl: (String) -> Unit = {},
    subscribedIcsUrls: List<String> = emptyList(),
    onRemoveSubscribedIcsUrl: (String) -> Unit = {},
    onTestStartingEventToast: () -> Unit = {},
    onPurgeAllConnectedAccounts: () -> Unit = {},
    onResetToFreshInstallation: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accentPrimary = Color(appCustomization.themeAccent.primaryHex)
    val accentSecondary = Color(appCustomization.themeAccent.secondaryHex)
    var showPurgeAccountsVerification by remember { mutableStateOf(false) }
    var purgeVerifyText by remember { mutableStateOf("") }
    var showResetFreshInstallVerification by remember { mutableStateOf(false) }
    var resetVerifyText by remember { mutableStateOf("") }
    var isNonSocialSsoMenuExpanded by remember { mutableStateOf(false) }
    var isLegacyPasskeysExpanded by remember { mutableStateOf(false) }
    var selectedPasskeyProvider by remember { mutableStateOf(PasskeyProviderSystem.GOOGLE_PASSKEY) }
    var showPasskeyFirstTimeGuide by remember { mutableStateOf(true) }
    val passkeyEnvironment = remember(context) {
        PasskeyCredentialManagerService.detectPasskeyEnvironment(context)
    }
    var feedbackReportType by remember { mutableStateOf(FeedbackReportType.BUG_REPORT) }
    var feedbackTitleInput by remember { mutableStateOf("") }
    var feedbackDescriptionInput by remember { mutableStateOf("") }
    var feedbackStepsInput by remember { mutableStateOf("") }
    var feedbackIncludeDiagnostics by remember { mutableStateOf(true) }
    var feedbackStatusBanner by remember { mutableStateOf("") }

    var pgUrlInput by remember(postgresSyncStatus.restBaseUrl) { mutableStateOf(postgresSyncStatus.restBaseUrl) }
    var pgKeyInput by remember(postgresSyncStatus.apiKey) { mutableStateOf(postgresSyncStatus.apiKey) }

    var usernameInput by remember(userProfile.username) { mutableStateOf(userProfile.username) }
    var displayNameInput by remember(userProfile.displayName) { mutableStateOf(userProfile.displayName) }
    var emailInput by remember(userProfile.email) { mutableStateOf(userProfile.email) }
    var bioInput by remember(userProfile.bio) { mutableStateOf(userProfile.bio) }
    var phoneInput by remember(userProfile.phoneNumber) { mutableStateOf(userProfile.phoneNumber) }
    var locationInput by remember(userProfile.location) { mutableStateOf(userProfile.location) }
    var avatarUriInput by remember(userProfile.avatarUri) { mutableStateOf(userProfile.avatarUri) }
    var avatarPresetInput by remember(userProfile.avatarPreset) { mutableStateOf(userProfile.avatarPreset.ifBlank { "GOLDEN_SUN" }) }
    var activeSettingsTab by remember { mutableStateOf("ALL") } // "ALL" | "PROFILE"
    var profileSavedBanner by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    val profilePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val savedPath = runCatching {
                val outFile = File(context.filesDir, "golden_profile_avatar.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                outFile.absolutePath
            }.getOrNull()
            if (!savedPath.isNullOrBlank()) {
                avatarUriInput = savedPath
                profileSavedBanner = "Profile picture selected · tap Save Profile to apply"
            }
        }
    }
    var msftIcsUrlInput by remember { mutableStateOf("") }
    var msftTaskTitleInput by remember { mutableStateOf("") }
    var fbIcsUrlInput by remember { mutableStateOf("") }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSyncDeviceContacts()
        }
    }

    var totpCodeInput by remember { mutableStateOf("482910") }

    var customWeatherCityInput by remember(appCustomization.weatherLocationName) {
        mutableStateOf(appCustomization.weatherLocationName)
    }
    var openWeatherApiKeyInput by remember(appCustomization.openWeatherApiKey) {
        mutableStateOf(appCustomization.openWeatherApiKey)
    }

    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskNotes by remember { mutableStateOf("") }
    var selectedTaskList by remember { mutableStateOf("My Tasks") }

    var rawIcsPasteInput by remember {
        mutableStateOf(
            """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Golden Calendar//EN
            BEGIN:VEVENT
            UID:custom-ical-event@sunriseremix.app
            SUMMARY:Imported Physical iCal (.ics) Strategy Review
            LOCATION:Golden Calendar Studio
            DESCRIPTION:Imported via Golden Calendar RFC 5545 .ics calendar support
            END:VEVENT
            END:VCALENDAR
            """.trimIndent()
        )
    }

    val icsDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(uri)
                val content = inputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (content.isNotBlank()) {
                    val tempPhysicalFile = File(context.cacheDir, "picked_calendar_${System.currentTimeMillis()}.ics")
                    tempPhysicalFile.writeText(content)
                    onImportPhysicalIcsFile(tempPhysicalFile)
                }
            }
        }
    }

    val birthdayContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onLinkContactsBirthdays()
    }

    val vcfDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (content.contains("BEGIN:VCARD", ignoreCase = true)) onImportBirthdaysVcf(content)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("sunrise_settings_menu_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Banner with Active Theme Accent Gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(accentPrimary, accentSecondary)))
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = Color.White,
                                shape = CircleShape,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "GOLDEN CALENDAR · UNIFIED SETTINGS & THEMING",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.9f),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Theme, Display, Foldable Layout, Widgets, Weather, Security & Sync",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_settings_menu_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Settings", tint = Color.White)
                        }
                    }
                }

                // Top-Level Settings Tabs: All Settings vs Dedicated User Profile Tab
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_top_tabs_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allSelected = activeSettingsTab == "ALL"
                        val profileSelected = activeSettingsTab == "PROFILE"
                        Surface(
                            color = if (allSelected) accentPrimary else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeSettingsTab = "ALL" }
                                .testTag("settings_tab_all")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = if (allSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "All Settings",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (allSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            color = if (profileSelected) accentPrimary else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeSettingsTab = "PROFILE" }
                                .testTag("settings_tab_profile")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = if (profileSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Profile",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (profileSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (activeSettingsTab == "PROFILE") {
                    val avatarBitmap = remember(avatarUriInput) {
                        if (avatarUriInput.isNotBlank() && File(avatarUriInput).exists()) {
                            runCatching { BitmapFactory.decodeFile(avatarUriInput)?.asImageBitmap() }.getOrNull()
                        } else null
                    }
                    val avatarPresets = remember {
                        listOf(
                            "GOLDEN_SUN" to Pair("Golden Sun", listOf(Color(0xFFFFE066), Color(0xFFFF9800))),
                            "INITIALS_GOLD" to Pair("Gold Initials", listOf(Color(0xFFF59E0B), Color(0xFFFF6D00))),
                            "INITIALS_BLUE" to Pair("Ocean Blue", listOf(Color(0xFF4285F4), Color(0xFF1D4ED8))),
                            "INITIALS_TEAL" to Pair("Emerald Teal", listOf(Color(0xFF00897B), Color(0xFF0D9488))),
                            "INITIALS_VIOLET" to Pair("Royal Violet", listOf(Color(0xFF7C3AED), Color(0xFFEC4899))),
                            "INITIALS_CORAL" to Pair("Sunrise Coral", listOf(Color(0xFFFF5A36), Color(0xFFFFB340)))
                        )
                    }
                    val selectedGradient = avatarPresets.firstOrNull { it.first == avatarPresetInput }?.second?.second
                        ?: listOf(Color(0xFFFFE066), Color(0xFFFF9800))
                    val previewInitials = remember(displayNameInput, usernameInput, emailInput) {
                        val src = displayNameInput.trim().ifBlank { usernameInput.trim() }.ifBlank { emailInput.substringBefore("@").trim() }
                        val parts = src.split(" ", ".", "_", "-").filter { it.isNotBlank() }
                        when {
                            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                            src.isNotBlank() -> src.take(2).uppercase()
                            else -> "GC"
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .testTag("settings_profile_tab_content"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 1,
                                    categoryLabel = "YOUR GOLDEN CALENDAR PROFILE",
                                    title = "Profile Picture, Email & Account Info",
                                    subtitle = "Customize how your avatar, name, primary email, and contact info appear across Golden Calendar",
                                    icon = Icons.Default.AccountCircle,
                                    accentColor = accentPrimary
                                )

                                // Avatar Preview & Gallery Picker
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(74.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(selectedGradient))
                                            .border(2.dp, accentPrimary.copy(alpha = 0.5f), CircleShape)
                                            .testTag("settings_profile_avatar_preview")
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap,
                                                contentDescription = "User Profile Picture",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else if (avatarPresetInput == "GOLDEN_SUN") {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = "Golden Profile",
                                                tint = Color.White,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        } else {
                                            Text(
                                                text = previewInitials,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = displayNameInput.ifBlank { "Golden Calendar User" },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = emailInput.ifBlank { "Add your primary email below" },
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    runCatching { profilePhotoPickerLauncher.launch("image/*") }
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                                modifier = Modifier.testTag("settings_profile_pick_photo_button")
                                            ) {
                                                Text("Choose Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            if (avatarUriInput.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        avatarUriInput = ""
                                                        profileSavedBanner = "Reverted to avatar preset"
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.testTag("settings_profile_clear_photo_button")
                                                ) {
                                                    Text("Clear", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Avatar Style Presets",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    avatarPresets.forEach { (presetKey, pair) ->
                                        FilterChip(
                                            selected = avatarPresetInput == presetKey && avatarUriInput.isBlank(),
                                            onClick = {
                                                avatarPresetInput = presetKey
                                                avatarUriInput = ""
                                            },
                                            label = { Text(pair.first, fontSize = 11.sp) },
                                            modifier = Modifier.testTag("settings_profile_preset_$presetKey")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = displayNameInput,
                                    onValueChange = { displayNameInput = it },
                                    label = { Text("Display Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_profile_display_name_input")
                                )

                                OutlinedTextField(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    label = { Text("Username / Handle") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_profile_username_input")
                                )

                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    label = { Text("Primary Email (shown in sidebar menu)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_profile_email_input")
                                )

                                OutlinedTextField(
                                    value = bioInput,
                                    onValueChange = { bioInput = it },
                                    label = { Text("Bio / Role / Title") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_profile_bio_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { phoneInput = it },
                                        label = { Text("Phone Number") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_profile_phone_input")
                                    )
                                    OutlinedTextField(
                                        value = locationInput,
                                        onValueChange = { locationInput = it },
                                        label = { Text("Home City / Location") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_profile_location_input")
                                    )
                                }

                                if (profileSavedBanner.isNotBlank()) {
                                    Text(
                                        text = profileSavedBanner,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00897B),
                                        modifier = Modifier.testTag("settings_profile_saved_banner")
                                    )
                                }

                                Button(
                                    onClick = {
                                        onUpdateUserProfileDetails(
                                            displayNameInput,
                                            usernameInput,
                                            emailInput,
                                            bioInput,
                                            phoneInput,
                                            locationInput,
                                            avatarUriInput,
                                            avatarPresetInput
                                        )
                                        profileSavedBanner = "Profile saved & updated across Golden Calendar ✓"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_profile_save_button")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Profile Changes", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                } else {
                val listState = rememberLazyListState()
                val activeJumpIndex by remember(listState) {
                    derivedStateOf { listState.firstVisibleItemIndex }
                }
                val coroutineScope = rememberCoroutineScope()
                val jumpSections = remember {
                    listOf(
                        "1 · Theme",
                        "2 · Weather",
                        "3 · Timezone",
                        "4 · Profile",
                        "5 · Security",
                        "6 · Accounts",
                        "7 · Tasks",
                        "8 · iCal",
                        "9 · Sync",
                        "10 · Feedback",
                        "11 · Purge"
                    )
                }

                // Quick-Jump Settings Section Bar for instant navigation & clear section discoverability
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_section_jump_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isDark = LocalSunriseDarkTheme.current
                        val accentHex = accentPrimary.toArgb().toLong() and 0xFFFFFFFFL
                        val jumpPalette = remember(accentHex, isDark) {
                            HashtagThemePaletteResolver.resolveForDarkFlag(
                                accentHex = accentHex,
                                isDarkTheme = isDark,
                                isSelected = false
                            )
                        }
                        val selectedJumpPalette = remember(accentHex, isDark) {
                            HashtagThemePaletteResolver.resolveForDarkFlag(
                                accentHex = accentHex,
                                isDarkTheme = isDark,
                                isSelected = true
                            )
                        }
                        jumpSections.forEachIndexed { idx, label ->
                            val isActive = activeJumpIndex == idx
                            val chipPalette = if (isActive) selectedJumpPalette else jumpPalette
                            Surface(
                                color = Color(chipPalette.containerHex),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(chipPalette.borderHex)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        coroutineScope.launch { listState.animateScrollToItem(idx) }
                                    }
                                    .testTag("settings_jump_section_${idx + 1}")
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = Color(chipPalette.contentHex),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Scrollable Settings Sections
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("settings_menu_scroll_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // SECTION 1: DARK MODE, APPEARANCE, FONTS & COLORS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 1,
                                    categoryLabel = "APPEARANCE & LAYOUT",
                                    title = "Theme, Display, Fonts & Foldable Layout",
                                    subtitle = if (detectedLayoutLabel.isNotBlank()) {
                                        "Active screen: $detectedLayoutLabel · Unified appearance & display controls"
                                    } else {
                                        "Unified Light / Dark / System theme, typography, accent colors, scaling & foldable posture"
                                    },
                                    icon = Icons.Default.DarkMode,
                                    accentColor = accentPrimary
                                )

                                // Default Android Calendar App + In-App Calendar Links
                                Surface(
                                    color = if (isDefaultCalendarApp) accentPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, accentPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                        .testTag("settings_default_calendar_app_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = if (isDefaultCalendarApp) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Default Calendar App",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = if (isDefaultCalendarApp) {
                                                        "Golden Calendar is your default Android calendar ✓ — calendar links, invites & \"add to calendar\" actions open here."
                                                    } else {
                                                        "Make Golden Calendar your default Android calendar so calendar links, .ics invites, webcal feeds & \"Add to calendar\" from other apps open here."
                                                    },
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }
                                        if (!isDefaultCalendarApp) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = {
                                                        com.droid.sunrisecalendar.data.DefaultCalendarIntentService.openDefaultAppSettings(context)
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("settings_set_default_calendar_button")
                                                ) {
                                                    Text("Set as Default", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        com.droid.sunrisecalendar.data.DefaultCalendarIntentService.launchSystemCalendarPicker(context)
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("settings_choose_calendar_app_button")
                                                ) {
                                                    Text("Choose App…", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Text(
                                                text = "Tip: In \"Open by default\" turn on supported links, or tap \"Choose App…\", pick Golden Calendar and select \"Always\".",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Open Calendar Links Only in Golden Calendar",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Google Calendar / Outlook day links, webcal feeds & .ics files stay in this app. Social & meeting links still open their own apps.",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = appCustomization.keepCalendarLinksInApp,
                                                onCheckedChange = { onToggleKeepCalendarLinksInApp() },
                                                modifier = Modifier.testTag("settings_keep_calendar_links_in_app_switch")
                                            )
                                        }
                                    }
                                }

                                // Dark Mode Switch + Theme Mode Chips
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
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
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DarkMode,
                                                    contentDescription = null,
                                                    tint = accentPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = "Dark Mode",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Active mode: ${appCustomization.themeMode.label}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = appCustomization.themeMode == AppThemeMode.DARK,
                                                onCheckedChange = { enabled ->
                                                    onSelectThemeMode(if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT)
                                                },
                                                modifier = Modifier.testTag("settings_dark_mode_switch")
                                            )
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            AppThemeMode.entries.forEach { mode ->
                                                FilterChip(
                                                    selected = appCustomization.themeMode == mode,
                                                    onClick = { onSelectThemeMode(mode) },
                                                    label = { Text(mode.label, fontSize = 11.sp) },
                                                    modifier = Modifier.testTag("settings_theme_mode_${mode.name}")
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Social Integration Bar",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Auto-hides after onboarding · toggle anytime from header or here",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = appCustomization.showSocialIntegrationPanel,
                                                onCheckedChange = { onToggleSocialIntegrationPanel() },
                                                modifier = Modifier.testTag("settings_show_social_panel_switch")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenNewWindow,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_open_new_window_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("New Window", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = onPrintSchedulePdf,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_print_schedule_button")
                                    ) {
                                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Print PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text(
                                    text = "Font Family (${appCustomization.fontFamily.label})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AppFontFamily.entries.forEach { font ->
                                        val isSelected = appCustomization.fontFamily == font
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onSelectFontFamily(font) },
                                            label = {
                                                Text(
                                                    text = font.label,
                                                    fontSize = 11.sp,
                                                    fontFamily = font.toComposeFontFamily(),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            modifier = Modifier.testTag("settings_font_${font.name}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text(
                                    text = "Theme Color Palette (${appCustomization.themeAccent.label})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AppThemeAccent.entries.forEach { accent ->
                                        val isSelected = appCustomization.themeAccent == accent
                                        val swatchColor = Color(accent.primaryHex)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onSelectThemeAccent(accent) },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor)
                                                )
                                            },
                                            label = { Text(accent.label, fontSize = 11.sp) },
                                            modifier = Modifier.testTag("settings_color_${accent.name}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text(
                                    text = "Form Factor & Foldable Dual-Pane Posture",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LayoutOverrideMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = layoutOverrideMode == mode,
                                            onClick = { onSelectLayoutOverride(mode) },
                                            label = { Text(mode.label, fontSize = 10.sp) },
                                            modifier = Modifier.testTag("settings_layout_mode_${mode.name}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Panels Menu & Smaller Foldable (Pixel Fold) 3rd-Panel Placement Controls
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_panels_section"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Panels View & Pixel Fold 3rd-Panel Layout",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                text = "Expand Panels Resize Bar on Workspace",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Collapse when not in use to keep more calendar space; expand anytime with 1 tap.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = appCustomization.showPanelsControlMenu,
                                            onCheckedChange = { onTogglePanelsControlMenu() },
                                            modifier = Modifier.testTag("settings_show_panels_bar_switch")
                                        )
                                    }

                                    Text(
                                        text = "3rd Panel (Event Descriptor) Position",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = appCustomization.thirdPanelPlacement.description,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ThirdPanelPlacement.entries.forEach { placement ->
                                            FilterChip(
                                                selected = appCustomization.thirdPanelPlacement == placement,
                                                onClick = { onSelectThirdPanelPlacement(placement) },
                                                label = { Text(placement.label, fontSize = 10.sp) },
                                                modifier = Modifier.testTag("settings_third_panel_placement_${placement.name}")
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { onResizeCalendarPanelBy(-28f) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Cal −", fontSize = 10.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onResizeCalendarPanelBy(28f) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Cal + (${appCustomization.calendarPanelWidthDp.toInt()})", fontSize = 10.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onResizeMainEventsPanelBy(-0.15f) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Events −", fontSize = 10.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onResizeMainEventsPanelBy(0.15f) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Events +", fontSize = 10.sp)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val isVerticalDock = appCustomization.thirdPanelPlacement == ThirdPanelPlacement.BOTTOM_DOCK ||
                                            appCustomization.thirdPanelPlacement == ThirdPanelPlacement.LEFT_UNDER_CALENDAR
                                        OutlinedButton(
                                            onClick = {
                                                if (isVerticalDock) onResizeThirdPanelBottomBy(-24f) else onResizeEventDescriptorPanelBy(-28f)
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("3rd Pane −", fontSize = 10.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (isVerticalDock) onResizeThirdPanelBottomBy(24f) else onResizeEventDescriptorPanelBy(28f)
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            val sizeVal = if (isVerticalDock) {
                                                appCustomization.thirdPanelBottomHeightDp.toInt()
                                            } else {
                                                appCustomization.inspectorPanelWidthDp.toInt()
                                            }
                                            Text("3rd Pane + ($sizeVal)", fontSize = 10.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onResetPanelSizes() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_reset_panel_sizes_button")
                                        ) {
                                            Text("Reset Panels", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                val currentScaleFactor = UiScalePreset.clampAndSnap(appCustomization.uiScaleFactor)
                                val currentScalePercent = (currentScaleFactor * 100f).roundToInt()
                                val scaleAccent = MaterialTheme.colorScheme.primary
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Display & Font Scaling · $currentScalePercent%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("settings_ui_scale_readout")
                                    )
                                    Text(
                                        text = "Reset 100%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scaleAccent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onChangeUiScaleFactor(1.00f) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("settings_ui_scale_reset_button")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "75%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onChangeUiScaleFactor(currentScaleFactor - 0.05f) }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .testTag("settings_ui_scale_decrease_button")
                                    )
                                    Slider(
                                        value = currentScaleFactor,
                                        onValueChange = { onChangeUiScaleFactor(it) },
                                        valueRange = UiScalePreset.MIN_SCALE_FACTOR..UiScalePreset.MAX_SCALE_FACTOR,
                                        steps = 12,
                                        colors = SliderDefaults.colors(
                                            thumbColor = scaleAccent,
                                            activeTrackColor = scaleAccent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_ui_scale_slider")
                                    )
                                    Text(
                                        text = "140%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onChangeUiScaleFactor(currentScaleFactor + 0.05f) }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .testTag("settings_ui_scale_increase_button")
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    UiScalePreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = abs(currentScaleFactor - preset.scaleFactor) < 0.015f ||
                                                (uiScalePreset == preset && abs(currentScaleFactor - preset.scaleFactor) < 0.03f),
                                            onClick = { onSelectUiScale(preset) },
                                            label = { Text(preset.label, fontSize = 10.sp) },
                                            modifier = Modifier.testTag("settings_ui_scale_${preset.name}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenOnboardingAndSso()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_reopen_onboarding_button")
                                    ) {
                                        Text("Onboarding & SSO", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onReplaySplashIntro()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_replay_splash_button")
                                    ) {
                                        Text("Splash Intro", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Use Celsius (°C) Weather Units", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Switch(
                                        checked = appCustomization.useCelsius,
                                        onCheckedChange = { onToggleUseCelsius() }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Start Calendar Week on Monday", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Switch(
                                        checked = appCustomization.startWeekOnMonday,
                                        onCheckedChange = { onToggleStartWeekOnMonday() }
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_time_format_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Use 24-Hour Time Format",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            if (appCustomization.use24HourTime) "Showing 14:30 (24-hour)" else "Showing 2:30 PM (12-hour AM/PM)",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        FilterChip(
                                            selected = !appCustomization.use24HourTime,
                                            onClick = { if (appCustomization.use24HourTime) onToggleUse24HourTime() },
                                            label = { Text("12HR", fontSize = 10.sp) },
                                            modifier = Modifier.testTag("settings_time_format_12h")
                                        )
                                        FilterChip(
                                            selected = appCustomization.use24HourTime,
                                            onClick = { if (!appCustomization.use24HourTime) onToggleUse24HourTime() },
                                            label = { Text("24HR", fontSize = 10.sp) },
                                            modifier = Modifier.testTag("settings_time_format_24h")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text(
                                    text = "Default Event Reminder (${if (appCustomization.defaultReminderMinutes == 0) "At start" else "${appCustomization.defaultReminderMinutes} min before"})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0 to "At start", 10 to "10 min", 15 to "15 min", 30 to "30 min", 60 to "1 hr").forEach { (mins, label) ->
                                        FilterChip(
                                            selected = appCustomization.defaultReminderMinutes == mins,
                                            onClick = { onSelectDefaultReminderMinutes(mins) },
                                            label = { Text(label, fontSize = 10.sp) }
                                        )
                                    }
                                }

                                Text(
                                    text = "Default Event Duration (${appCustomization.defaultEventDurationMinutes} min)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(15, 30, 45, 60, 90).forEach { mins ->
                                        FilterChip(
                                            selected = appCustomization.defaultEventDurationMinutes == mins,
                                            onClick = { onSelectDefaultEventDurationMinutes(mins) },
                                            label = { Text("$mins min", fontSize = 10.sp) }
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text(
                                    text = "Home Screen Widget View, Theme & Density",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WidgetViewMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = widgetCustomization.widgetViewMode == mode,
                                            onClick = { onSelectWidgetViewMode(mode) },
                                            label = { Text(mode.label, fontSize = 10.sp) }
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WidgetThemeStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = widgetCustomization.themeStyle == style,
                                            onClick = { onSelectWidgetTheme(style) },
                                            label = { Text(style.label, fontSize = 10.sp) }
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(3, 5, 8).forEach { count ->
                                        FilterChip(
                                            selected = widgetCustomization.maxVisibleEvents == count,
                                            onClick = { onSelectWidgetMaxVisibleEvents(count) },
                                            label = { Text("$count Widget Events", fontSize = 10.sp) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Widget Weather Header", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Switch(checked = widgetCustomization.showWeather, onCheckedChange = { onToggleWidgetWeather() })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Widget Social Badges", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Switch(checked = widgetCustomization.showSocialBadges, onCheckedChange = { onToggleWidgetSocialBadges() })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Widget Compact Rows", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Switch(checked = widgetCustomization.compactRows, onCheckedChange = { onToggleWidgetCompactRows() })
                                }
                            }
                        }
                    }

                    // SECTION 2: LIVE WEATHER LOCATION & OPENWEATHER / FREE WEATHER API
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 2,
                                    categoryLabel = "LIVE WEATHER & CALENDAR SYNC",
                                    title = "ZIP Code / Location & Day-to-Day Calendar Forecast",
                                    subtitle = "Linked Location: ${appCustomization.weatherLocationName}${if (appCustomization.weatherZipCode.isNotBlank()) " · ZIP ${appCustomization.weatherZipCode}" else ""} (${appCustomization.weatherLatitude}, ${appCustomization.weatherLongitude})",
                                    icon = Icons.Default.LocationOn,
                                    accentColor = accentPrimary
                                )

                                // Sync Day-to-Day Calendar Weather Switch (Agenda, Week, Day & Month Views)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Sync Calendar Day-to-Day Weather (7-Day Forecast)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Links daily weather across Agenda, Week, Day & Month views directly to your ZIP code / weather location (up to 7 days ahead).",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = appCustomization.syncDayToDayCalendarWeather,
                                            onCheckedChange = { onToggleSyncDayToDayCalendarWeather() },
                                            modifier = Modifier.testTag("settings_sync_day_to_day_weather_switch")
                                        )
                                    }
                                }

                                if (currentWeather != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${currentWeather.icon} ${currentWeather.locationName} · ${currentWeather.summary}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SunriseTextPrimary
                                            )
                                            Text(
                                                text = "Source: ${currentWeather.apiSourceLabel} · Humidity ${currentWeather.humidityPercent}% · Wind ${currentWeather.windMph} mph",
                                                fontSize = 11.sp,
                                                color = SunriseTextSecondary
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = onAutoDetectWeatherLocation,
                                    colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_auto_detect_location_button")
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Auto-Update Weather to My Current Location", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Text(
                                    text = "Or Search Any City Worldwide / Quick Presets",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextSecondary
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WeatherLocationPreset.entries.forEach { preset ->
                                        val isSelected = appCustomization.weatherLocationName == preset.locationName
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                customWeatherCityInput = preset.locationName
                                                onSelectWeatherLocationPreset(preset)
                                            },
                                            label = { Text(preset.locationName, fontSize = 11.sp) },
                                            modifier = Modifier.testTag("settings_weather_preset_${preset.name}")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = customWeatherCityInput,
                                    onValueChange = { customWeatherCityInput = it },
                                    label = { Text("ZIP Code or Weather City (e.g. 94107, 10001, Austin TX)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_weather_city_input")
                                )

                                OutlinedTextField(
                                    value = openWeatherApiKeyInput,
                                    onValueChange = { openWeatherApiKeyInput = it },
                                    label = { Text("OpenWeather API Key (Optional — Free Weather API active by default)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_openweather_api_key_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onRefreshLiveWeather,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_refresh_live_weather_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Sync 7-Day Forecast", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            if (customWeatherCityInput.isNotBlank() && openWeatherApiKeyInput == appCustomization.openWeatherApiKey) {
                                                onSearchWeatherCity(customWeatherCityInput)
                                            } else {
                                                onUpdateCustomWeatherLocation(
                                                    customWeatherCityInput,
                                                    appCustomization.weatherLatitude,
                                                    appCustomization.weatherLongitude,
                                                    openWeatherApiKeyInput
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_save_weather_location_button")
                                    ) {
                                        Text("Update ZIP / City", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 3: TIMEZONE SYNC IN SETTINGS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 3,
                                    categoryLabel = "TIME & REGION",
                                    title = "Timezone Sync Settings",
                                    subtitle = "Active Timezone: ${appCustomization.timeZoneId} · Auto-Sync: ${if (appCustomization.autoSyncTimeZone) "Enabled" else "Manual"}",
                                    icon = Icons.Default.Public,
                                    accentColor = accentPrimary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Automatically Sync Timezone Across Devices & Cloud Feeds",
                                        fontSize = 12.sp,
                                        color = SunriseTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = appCustomization.autoSyncTimeZone,
                                        onCheckedChange = { onToggleAutoSyncTimeZone() },
                                        modifier = Modifier.testTag("settings_auto_sync_timezone_switch")
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TimeZoneSyncOption.entries.forEach { option ->
                                        val isSelected = appCustomization.timeZoneId == option.zoneId
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onSetTimeZoneSync(option.zoneId) },
                                            label = { Text("${option.displayLabel} (${option.utcOffsetLabel})", fontSize = 10.sp) },
                                            modifier = Modifier.testTag("settings_timezone_${option.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 4: USER NAME & PROFILE SETTINGS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 4,
                                    categoryLabel = "IDENTITY",
                                    title = "User Name & Profile Credentials",
                                    subtitle = "Active user: ${userProfile.displayName} (@${userProfile.username}) · ${userProfile.authMethod.label}",
                                    icon = Icons.Default.AccountCircle,
                                    accentColor = accentPrimary
                                )

                                OutlinedTextField(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    label = { Text("User Name (@handle)") },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = accentPrimary) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_username_input")
                                )

                                OutlinedTextField(
                                    value = displayNameInput,
                                    onValueChange = { displayNameInput = it },
                                    label = { Text("Display Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_display_name_input")
                                )

                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    label = { Text("Primary Email") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_email_input")
                                )

                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = { Text("Password") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = accentPrimary) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_password_input")
                                )

                                Button(
                                    onClick = {
                                        onUpdateUserProfile(
                                            usernameInput,
                                            displayNameInput,
                                            emailInput,
                                            passwordInput
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_save_profile_button")
                                ) {
                                    Text("Save User Name & Profile Settings", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // SECTION 5: 2-STEP LOGIN (2FA QR CODE) & PASSKEY SECURITY FOR ALL SSO OPTIONS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 5,
                                    categoryLabel = "SECURITY & PASSKEYS",
                                    title = "2-Step Login (2FA QR) & Passkeys",
                                    subtitle = "Scan the authenticator QR Code for 2-Step Verification and register FIDO2/WebAuthn Passkeys for all SSO options",
                                    icon = Icons.Default.QrCode2,
                                    accentColor = Color(0xFF00897B)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QrCodeCanvasView(
                                        payload = twoFactorAuthState.qrCodePayload,
                                        sizeDp = 104.dp,
                                        modifier = Modifier.testTag("two_factor_qr_code_canvas")
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Issuer: ${twoFactorAuthState.issuer} (${twoFactorAuthState.accountLabel})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Base32 Secret: ${twoFactorAuthState.secretKeyBase32}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SunriseTextSecondary
                                        )
                                        Text(
                                            text = if (twoFactorAuthState.isVerified) {
                                                "2-Step Verification Active ✓ (Verified code ${twoFactorAuthState.lastVerifiedCode})"
                                            } else {
                                                "Scan QR Code & enter 6-digit TOTP code below"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (twoFactorAuthState.isVerified) Color(0xFF00897B) else accentPrimary
                                        )
                                        OutlinedButton(
                                            onClick = onGenerateTwoFactorQr,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("settings_generate_2fa_qr_button")
                                        ) {
                                            Text("Generate 2FA QR Code", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = totpCodeInput,
                                        onValueChange = { totpCodeInput = it },
                                        label = { Text("6-Digit 2-Step TOTP Code") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_2fa_code_input")
                                    )

                                    Button(
                                        onClick = { onVerifyTwoFactorCode(totpCodeInput) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                                        modifier = Modifier.testTag("settings_verify_2fa_button")
                                    ) {
                                        Text("Verify 2-Step Code", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                HorizontalDivider(color = SunriseDivider)

                                // Production Passkey Ecosystem Hub: Google Passkeys · 1Password · Apple Passkeys (iCloud Keychain)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_passkey_ecosystems_hub")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "System Passkeys (Google · 1Password · Apple)",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Powered by Android Credential Manager (W3C WebAuthn / FIDO2 · RP: ${passkeyEnvironment.defaultRpId})",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                color = Color(0xFF00897B).copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "${passkeyCredentials.size} saved",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF00897B),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        // 3 Passkey Ecosystem Selector Chips
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            PasskeyProviderSystem.entries.forEach { system ->
                                                val isSelected = selectedPasskeyProvider == system
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = { selectedPasskeyProvider = system },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.Fingerprint,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = system.displayName,
                                                            fontSize = 11.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("settings_passkey_provider_${system.name}")
                                                )
                                            }
                                        }

                                        // Selected Provider Readiness & Details
                                        val providerAccent = Color(selectedPasskeyProvider.brandColorHex)
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, providerAccent.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = selectedPasskeyProvider.displayName,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = selectedPasskeyProvider.tagline,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = passkeyEnvironment.readinessLabelFor(selectedPasskeyProvider),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF00897B),
                                                    modifier = Modifier.testTag("settings_passkey_readiness_label")
                                                )
                                                Text(
                                                    text = "Transport: ${selectedPasskeyProvider.transportHint}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = { onCreateSystemPasskey(selectedPasskeyProvider) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = providerAccent),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("settings_create_system_passkey_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Fingerprint,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Create ${selectedPasskeyProvider.shortBadge} Passkey",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }

                                                    OutlinedButton(
                                                        onClick = { onSignInSystemPasskey(selectedPasskeyProvider) },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("settings_signin_system_passkey_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Sign In (${selectedPasskeyProvider.shortBadge})",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // First-Time User Setup Steps (collapsible, open by default for first-time guidance)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { showPasskeyFirstTimeGuide = !showPasskeyFirstTimeGuide }
                                                .testTag("settings_passkey_guide_toggle")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "First-Time Setup Steps · ${selectedPasskeyProvider.displayName}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Icon(
                                                    imageVector = if (showPasskeyFirstTimeGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (showPasskeyFirstTimeGuide) "Hide passkey setup steps" else "Show passkey setup steps",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = showPasskeyFirstTimeGuide) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp)
                                                    .testTag("settings_passkey_first_time_steps")
                                            ) {
                                                selectedPasskeyProvider.firstTimeSteps.forEachIndexed { index, stepText ->
                                                    Row(
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Surface(
                                                            color = providerAccent,
                                                            shape = CircleShape,
                                                            modifier = Modifier.size(18.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = "${index + 1}",
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = Color.White
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = stepText,
                                                            fontSize = 11.sp,
                                                            lineHeight = 15.sp,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }

                                                OutlinedButton(
                                                    onClick = { PasskeyCredentialManagerService.openSystemPasskeySettings(context) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("settings_open_android_passkey_settings_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Settings,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Open Android Passwords & Passkeys Settings",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        if (lastPasskeyStatusMessage.isNotBlank()) {
                                            Text(
                                                text = lastPasskeyStatusMessage,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF00897B),
                                                modifier = Modifier.testTag("settings_passkey_status_message")
                                            )
                                        }

                                        if (passkeyCredentials.isNotEmpty()) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Registered Passkeys",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                passkeyCredentials.take(4).forEach { cred ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                                            Text(
                                                                text = cred.providerOrAccount,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "${cred.createdAtLabel} · RP: ${cred.rpId}",
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Passkeys for Golden Calendar & All SSO Providers (${passkeyCredentials.size} registered)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Primary Passkey: ${if (userProfile.hasPrimaryPasskey) "Active ✓" else "Not yet enrolled"}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onRegisterPrimaryPasskey,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("settings_register_primary_passkey_button")
                                    ) {
                                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add Primary Passkey", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SsoProvider.socialProviders.forEach { provider ->
                                        val hasPasskey = provider in userProfile.passkeyEnabledProviders
                                        FilterChip(
                                            selected = hasPasskey,
                                            onClick = {
                                                onRegisterPasskeyForSso(provider)
                                                onSignInWithPasskey(provider)
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Fingerprint,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (hasPasskey) "${provider.providerName} Passkey ✓" else "Enable ${provider.providerName} Passkey",
                                                    fontSize = 11.sp
                                                )
                                            },
                                            modifier = Modifier.testTag("settings_passkey_sso_${provider.name}")
                                        )
                                    }
                                }

                                // Collapsed Other / Legacy Non-Social SSO Passkeys (Google, Microsoft 365)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { isLegacyPasskeysExpanded = !isLegacyPasskeysExpanded }
                                        .testTag("settings_legacy_passkeys_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Other SSO Passkeys (Google · Microsoft 365)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextSecondary
                                        )
                                        Icon(
                                            imageVector = if (isLegacyPasskeysExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (isLegacyPasskeysExpanded) "Collapse other SSO passkeys" else "Expand other SSO passkeys",
                                            tint = SunriseTextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isLegacyPasskeysExpanded) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.testTag("settings_legacy_passkeys_content")
                                    ) {
                                        SsoProvider.nonSocialLegacyProviders.forEach { provider ->
                                            val hasPasskey = provider in userProfile.passkeyEnabledProviders
                                            FilterChip(
                                                selected = hasPasskey,
                                                onClick = {
                                                    onRegisterPasskeyForSso(provider)
                                                    onSignInWithPasskey(provider)
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Fingerprint,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = if (hasPasskey) "${provider.providerName} Passkey ✓" else "Enable ${provider.providerName} Passkey",
                                                        fontSize = 11.sp
                                                    )
                                                },
                                                modifier = Modifier.testTag("settings_passkey_sso_${provider.name}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 6: CLEAN UNIFIED SIGN-IN & CONNECTED ACCOUNTS (GOOGLE, MICROSOFT 365, META / FACEBOOK EVENTS API)
                    item {
                        val googleBlue = Color(0xFF4285F4)
                        val microsoftBlue = Color(0xFF0078D4)
                        val facebookBlue = Color(0xFF1877F2)
                        val threadsViolet = Color(0xFF7C4DFF)

                        val googleConnected = SsoProvider.GOOGLE in userProfile.connectedSsoProviders || googleSyncSummary.isGoogleLoggedIn
                        val googleSession = socialAuthSessions.firstOrNull { it.provider == SsoProvider.GOOGLE && it.isConnected }
                        val googleHandle = googleSession?.accountHandle
                            ?: googleSyncSummary.googleAccountEmail.takeIf { it.isNotBlank() }
                            ?: SsoProvider.GOOGLE.defaultAccountHandle

                        val msftConnected = SsoProvider.MICROSOFT in userProfile.connectedSsoProviders || microsoftSyncSummary.isMicrosoftLoggedIn
                        val msftSession = socialAuthSessions.firstOrNull { it.provider == SsoProvider.MICROSOFT && it.isConnected }
                        val msftHandle = msftSession?.accountHandle
                            ?: microsoftSyncSummary.microsoftEmail.takeIf { it.isNotBlank() }
                            ?: SsoProvider.MICROSOFT.defaultAccountHandle

                        val fbConnected = SsoProvider.FACEBOOK in userProfile.connectedSsoProviders
                        val fbSession = socialAuthSessions.firstOrNull { it.provider == SsoProvider.FACEBOOK && it.isConnected }
                        val fbHandle = fbSession?.accountHandle ?: SsoProvider.FACEBOOK.defaultAccountHandle

                        val threadsConnected = SsoProvider.THREADS in userProfile.connectedSsoProviders
                        val threadsSession = socialAuthSessions.firstOrNull { it.provider == SsoProvider.THREADS && it.isConnected }
                        val threadsHandle = threadsSession?.accountHandle ?: SsoProvider.THREADS.defaultAccountHandle

                        val igConnected = SsoProvider.INSTAGRAM in userProfile.connectedSsoProviders
                        val igSession = socialAuthSessions.firstOrNull { it.provider == SsoProvider.INSTAGRAM && it.isConnected }
                        val igHandle = igSession?.accountHandle ?: SsoProvider.INSTAGRAM.defaultAccountHandle
                        val instagramPink = Color(0xFFE1306C)

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 6,
                                    categoryLabel = "ACCOUNTS & SOCIAL SSO",
                                    title = "Social Logins & Connected Accounts",
                                    subtitle = "Facebook, Instagram & Threads Events API — with legacy non-social SSO logins tucked below",
                                    icon = Icons.Default.VerifiedUser,
                                    accentColor = facebookBlue
                                )

                                // 1) PRIMARY SOCIAL LOGINS: FACEBOOK, INSTAGRAM & THREADS (EVENTS API) CARD
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = facebookBlue.copy(alpha = 0.07f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, facebookBlue.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                        .testTag("settings_social_logins_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Facebook, Instagram & Threads (Events API)",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SunriseTextPrimary
                                                )
                                                Text(
                                                    text = when {
                                                        fbConnected && threadsConnected ->
                                                            "Facebook ($fbHandle) & Instagram/Threads ($threadsHandle) · Events API linked"
                                                        fbConnected ->
                                                            "Facebook Events API active ($fbHandle) · user_events & Page events linked"
                                                        threadsConnected ->
                                                            "Instagram/Threads connected ($threadsHandle) · link Facebook for Events API"
                                                        else ->
                                                            "Link Facebook Events API (user_events, pages_read_engagement) & connected Instagram/Threads pages into Golden Calendar"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = if (fbConnected || threadsConnected) Color(0xFF00897B) else SunriseTextSecondary
                                                )
                                            }
                                            if (fbConnected || threadsConnected || igConnected) {
                                                TextButton(
                                                    onClick = {
                                                        if (fbConnected) onDisconnectSocialAccount(SsoProvider.FACEBOOK)
                                                        if (threadsConnected) onDisconnectSocialAccount(SsoProvider.THREADS)
                                                        if (igConnected) onDisconnectSocialAccount(SsoProvider.INSTAGRAM)
                                                    },
                                                    modifier = Modifier.testTag("settings_disconnect_facebook_button")
                                                ) {
                                                    Text("Sign Out", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchInAppLogin(SsoProvider.FACEBOOK, fbHandle)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = facebookBlue),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_real_oauth_facebook_button"),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (fbConnected) "Facebook Events ✓" else "Facebook In-App",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchInAppLogin(SsoProvider.THREADS, threadsHandle)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_real_oauth_threads_button"),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = if (threadsConnected) "Threads SSO ✓" else "Threads API",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = threadsViolet
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchInAppLogin(SsoProvider.INSTAGRAM, igHandle)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = instagramPink),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_real_oauth_instagram_button"),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (igConnected) "Instagram API ($igHandle) ✓" else "Instagram API Login & Sync",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchRealOAuthLogin(SsoProvider.FACEBOOK, fbHandle)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_browser_sso_facebook_button"),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                            ) {
                                                Text("FB Browser", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = facebookBlue)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchRealOAuthLogin(SsoProvider.INSTAGRAM, igHandle)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_browser_sso_instagram_button"),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                            ) {
                                                Text("IG Browser", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = instagramPink)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onDismiss()
                                                    onLaunchRealOAuthLogin(SsoProvider.THREADS, threadsHandle)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_browser_sso_threads_button"),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                            ) {
                                                Text("Threads Browser", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = threadsViolet)
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = fbIcsUrlInput,
                                                onValueChange = { fbIcsUrlInput = it },
                                                label = { Text("Facebook Events Calendar .ics / webcal:// URL", fontSize = 10.sp) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_facebook_ics_url_input")
                                            )
                                            Button(
                                                onClick = {
                                                    if (fbIcsUrlInput.isNotBlank()) {
                                                        onSubscribeLiveIcsUrl(fbIcsUrlInput)
                                                        fbIcsUrlInput = ""
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = facebookBlue),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier.testTag("settings_facebook_link_ics_button")
                                            ) {
                                                Text("Link Events", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = { onLoginWithFacebookLoginApi(fbHandle) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_login_facebook_button"),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, tint = facebookBlue, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Sync Facebook & Meta Page Events into Golden Calendar",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = facebookBlue
                                            )
                                        }
                                    }
                                }

                                // 2) COLLAPSIBLE MENU FOR OLD / NON-SOCIAL SSO LOGINS (GOOGLE & MICROSOFT 365)
                                val nonSocialConnectedCount = (if (googleConnected) 1 else 0) + (if (msftConnected) 1 else 0)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { isNonSocialSsoMenuExpanded = !isNonSocialSsoMenuExpanded }
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                                .testTag("settings_non_social_sso_menu_toggle"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = null,
                                                    tint = googleBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Other & Legacy SSO Logins (Non-Social)",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SunriseTextPrimary
                                                    )
                                                    Text(
                                                        text = if (isNonSocialSsoMenuExpanded) {
                                                            "Google Sign-In · Microsoft 365 / Outlook · Tap to collapse"
                                                        } else {
                                                            "Google Sign-In · Microsoft 365 / Outlook · Tap to expand"
                                                        },
                                                        fontSize = 11.sp,
                                                        color = SunriseTextSecondary
                                                    )
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    color = if (nonSocialConnectedCount > 0) {
                                                        Color(0xFF00897B).copy(alpha = 0.16f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    },
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = if (nonSocialConnectedCount > 0) {
                                                            "$nonSocialConnectedCount connected"
                                                        } else {
                                                            "Collapsed"
                                                        },
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (nonSocialConnectedCount > 0) Color(0xFF00897B) else SunriseTextSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (isNonSocialSsoMenuExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (isNonSocialSsoMenuExpanded) "Collapse legacy SSO logins" else "Expand legacy SSO logins",
                                                    tint = SunriseTextSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = isNonSocialSsoMenuExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, end = 10.dp, bottom = 12.dp)
                                                    .testTag("settings_non_social_sso_menu_content"),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                // A) GOOGLE SIGN-IN CARD
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = googleBlue.copy(alpha = 0.07f),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .border(1.dp, googleBlue.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = "Google Sign-In",
                                                                    fontSize = 14.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = SunriseTextPrimary
                                                                )
                                                                Text(
                                                                    text = if (googleConnected) {
                                                                        "$googleHandle · Calendar, Tasks (${googleTasks.size}), Contacts & Drive"
                                                                    } else {
                                                                        "Sign in via Google OAuth 2.0 / Credential Manager to sync Calendar & Tasks"
                                                                    },
                                                                    fontSize = 11.sp,
                                                                    color = if (googleConnected) Color(0xFF00897B) else SunriseTextSecondary
                                                                )
                                                            }
                                                            if (googleConnected) {
                                                                TextButton(
                                                                    onClick = { onDisconnectSocialAccount(SsoProvider.GOOGLE) },
                                                                    modifier = Modifier.testTag("settings_disconnect_google_button")
                                                                ) {
                                                                    Text("Sign Out", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                                                                }
                                                            }
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Button(
                                                                onClick = { onLaunchRealOAuthLogin(SsoProvider.GOOGLE, googleHandle) },
                                                                colors = ButtonDefaults.buttonColors(containerColor = googleBlue),
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .testTag("settings_real_oauth_google_button"),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                                            ) {
                                                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(15.dp))
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text(
                                                                    text = if (googleConnected) "Reconnect Google" else "Sign in with Google",
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                            OutlinedButton(
                                                                onClick = {
                                                                    if (googleConnected) onSyncGoogleTasksWithGoogleAccount()
                                                                    else onLoginWithGoogleLoginApi(googleHandle)
                                                                },
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier.testTag("settings_login_google_button"),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                                            ) {
                                                                Icon(Icons.Default.Refresh, contentDescription = null, tint = googleBlue, modifier = Modifier.size(14.dp))
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = if (googleConnected) "Sync Now" else "Quick Link",
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = googleBlue
                                                                )
                                                            }
                                                        }

                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            GoogleSyncScope.entries.forEach { scope ->
                                                                val enabled = scope in googleSyncSummary.enabledScopes
                                                                FilterChip(
                                                                    selected = enabled,
                                                                    onClick = { onToggleGoogleSyncScope(scope) },
                                                                    label = { Text(scope.label, fontSize = 10.sp) },
                                                                    modifier = Modifier.testTag("google_scope_${scope.name}")
                                                                )
                                                            }
                                                        }

                                                        if (googleSyncSummary.syncedContacts.isNotEmpty() || googleSyncSummary.syncedDriveFiles.isNotEmpty() || googleSyncJournal.isNotEmpty()) {
                                                            Text(
                                                                text = "Synced: ${googleSyncSummary.syncedContacts.size} Contacts · ${googleSyncSummary.syncedDriveFiles.size} Drive Files · ${googleSyncJournal.size} Sync Journal entries",
                                                                fontSize = 10.sp,
                                                                color = SunriseTextSecondary
                                                            )
                                                        }
                                                    }
                                                }

                                                // B) MICROSOFT 365 SIGN-IN, CONTACTS, CALENDAR, EVENTS & TO DO SYNC CARD
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = microsoftBlue.copy(alpha = 0.07f),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .border(1.dp, microsoftBlue.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = "Microsoft 365 / Outlook (Calendar, Events, Contacts & Tasks)",
                                                                    fontSize = 14.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = SunriseTextPrimary
                                                                )
                                                                Text(
                                                                    text = if (msftConnected || microsoftSyncSummary.syncedContactsCount > 0) {
                                                                        "${msftHandle.ifBlank { "Outlook Account" }} · Events (${microsoftSyncSummary.syncedOutlookEventsCount}) · Contacts (${microsoftSyncSummary.syncedContactsCount}) · Teams (${microsoftSyncSummary.syncedTeamsMeetingsCount}) · To Do (${microsoftSyncSummary.syncedToDoTasksCount})"
                                                                    } else {
                                                                        "Sync Outlook Calendar, Events, Contacts, Birthdays & Microsoft To Do Tasks"
                                                                    },
                                                                    fontSize = 11.sp,
                                                                    color = if (msftConnected || microsoftSyncSummary.syncedContactsCount > 0) Color(0xFF00897B) else SunriseTextSecondary
                                                                )
                                                                if (microsoftSyncSummary.syncedCalendars.isNotEmpty()) {
                                                                    Text(
                                                                        text = "Calendars: ${microsoftSyncSummary.syncedCalendars.joinToString(", ")}",
                                                                        fontSize = 10.sp,
                                                                        color = SunriseTextSecondary
                                                                    )
                                                                }
                                                            }
                                                            if (msftConnected) {
                                                                TextButton(
                                                                    onClick = { onDisconnectSocialAccount(SsoProvider.MICROSOFT) },
                                                                    modifier = Modifier.testTag("settings_disconnect_microsoft_button")
                                                                ) {
                                                                    Text("Sign Out", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                                                                }
                                                            }
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Button(
                                                                onClick = { onOpenSsoLogin(SsoProvider.MICROSOFT) },
                                                                colors = ButtonDefaults.buttonColors(containerColor = microsoftBlue),
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .testTag("settings_real_oauth_microsoft_button"),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                                            ) {
                                                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(15.dp))
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text(
                                                                    text = if (msftConnected) "Configure / Reconnect" else "Sign in with Outlook",
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                            OutlinedButton(
                                                                onClick = { onSyncPostgresNow() },
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier.testTag("settings_microsoft_sync_now_button"),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                                            ) {
                                                                Icon(Icons.Default.Refresh, contentDescription = null, tint = microsoftBlue, modifier = Modifier.size(14.dp))
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = "Sync All",
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = microsoftBlue
                                                                )
                                                            }
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            OutlinedButton(
                                                                onClick = {
                                                                    val hasPerm = runCatching {
                                                                        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                                                                            PackageManager.PERMISSION_GRANTED
                                                                    }.getOrDefault(false)
                                                                    if (hasPerm) {
                                                                        onSyncDeviceContacts()
                                                                    } else {
                                                                        runCatching { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                                                                    }
                                                                },
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .testTag("settings_sync_outlook_contacts_button"),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                            ) {
                                                                Icon(Icons.Default.Contacts, contentDescription = null, tint = microsoftBlue, modifier = Modifier.size(14.dp))
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = "Sync Outlook Contacts (${microsoftSyncSummary.syncedContactsCount})",
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = microsoftBlue
                                                                )
                                                            }

                                                            OutlinedButton(
                                                                onClick = {
                                                                    onDismiss()
                                                                    onLaunchInAppLogin(SsoProvider.MICROSOFT, msftHandle)
                                                                },
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier.testTag("settings_in_app_login_microsoft_button"),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                            ) {
                                                                Text(
                                                                    text = "In-App Web",
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = microsoftBlue
                                                                )
                                                            }
                                                        }

                                                        if (microsoftSyncSummary.syncedContacts.isNotEmpty()) {
                                                            Column(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                                    .padding(8.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Text(
                                                                    text = "Synced Outlook Contacts & Birthdays (${microsoftSyncSummary.syncedContactsCount})",
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = microsoftBlue
                                                                )
                                                                microsoftSyncSummary.syncedContacts.take(5).forEach { contact ->
                                                                    val details = listOfNotNull(
                                                                        contact.email.takeIf { it.isNotBlank() },
                                                                        contact.jobTitleAndCompany.takeIf { it.isNotBlank() },
                                                                        contact.birthdayIso.takeIf { it.isNotBlank() }?.let { "🎂 $it" }
                                                                    ).joinToString(" · ")
                                                                    Text(
                                                                        text = "• ${contact.displayName}${if (details.isNotBlank()) " — $details" else ""}",
                                                                        fontSize = 10.sp,
                                                                        color = SunriseTextSecondary,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            OutlinedTextField(
                                                                value = msftTaskTitleInput,
                                                                onValueChange = { msftTaskTitleInput = it },
                                                                label = { Text("Quick Outlook To Do Task", fontSize = 10.sp) },
                                                                singleLine = true,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .testTag("settings_outlook_task_title_input")
                                                            )
                                                            Button(
                                                                onClick = {
                                                                    onCreateOutlookTask(
                                                                        msftTaskTitleInput.ifBlank { "Outlook Follow-Up Task" },
                                                                        "Synced with Microsoft To Do"
                                                                    )
                                                                    msftTaskTitleInput = ""
                                                                },
                                                                colors = ButtonDefaults.buttonColors(containerColor = microsoftBlue),
                                                                shape = RoundedCornerShape(10.dp),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                                modifier = Modifier.testTag("settings_add_outlook_task_button")
                                                            ) {
                                                                Text("Add To Do", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            OutlinedTextField(
                                                                value = msftIcsUrlInput,
                                                                onValueChange = { msftIcsUrlInput = it },
                                                                label = { Text("Outlook 365 / Calendar Live .ics URL", fontSize = 10.sp) },
                                                                singleLine = true,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .testTag("settings_microsoft_ics_url_input")
                                                            )
                                                            Button(
                                                                onClick = {
                                                                    if (msftIcsUrlInput.isNotBlank()) {
                                                                        onSubscribeLiveIcsUrl(msftIcsUrlInput)
                                                                        msftIcsUrlInput = ""
                                                                    }
                                                                },
                                                                colors = ButtonDefaults.buttonColors(containerColor = microsoftBlue),
                                                                shape = RoundedCornerShape(10.dp),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                                            ) {
                                                                Text("Link ICS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }

                                                        if (subscribedIcsUrls.isNotEmpty()) {
                                                            subscribedIcsUrls.forEach { subUrl ->
                                                                Row(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Text(
                                                                        text = subUrl,
                                                                        fontSize = 10.sp,
                                                                        color = SunriseTextSecondary,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f)
                                                                    )
                                                                    TextButton(onClick = { onRemoveSubscribedIcsUrl(subUrl) }) {
                                                                        Text("Remove", fontSize = 10.sp, color = Color(0xFFD32F2F))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 9: GOOGLE CALENDAR TASKS MANAGER
                    item {
                        val taskTeal = Color(0xFF00BFA5)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 7,
                                    categoryLabel = "TASKS MANAGER",
                                    title = "Google Calendar Tasks (${googleTasks.size})",
                                    subtitle = "Create and check off synced Google Calendar Tasks with two-way status updates",
                                    icon = Icons.Default.TaskAlt,
                                    accentColor = taskTeal
                                )

                                OutlinedTextField(
                                    value = newTaskTitle,
                                    onValueChange = { newTaskTitle = it },
                                    label = { Text("New Google Calendar Task Title") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_new_task_title_input")
                                )

                                OutlinedTextField(
                                    value = newTaskNotes,
                                    onValueChange = { newTaskNotes = it },
                                    label = { Text("Task Notes / Details (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("My Tasks", "Google Workspace Tasks").forEach { listName ->
                                        FilterChip(
                                            selected = selectedTaskList == listName,
                                            onClick = { selectedTaskList = listName },
                                            label = { Text(listName, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        onCreateGoogleTask(
                                            newTaskTitle.ifBlank { "Follow up on Google Calendar Sync" },
                                            newTaskNotes,
                                            selectedTaskList
                                        )
                                        newTaskTitle = ""
                                        newTaskNotes = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = taskTeal),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_add_google_task_button")
                                ) {
                                    Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Google Calendar Task", fontWeight = FontWeight.Bold)
                                }

                                HorizontalDivider(color = SunriseDivider)

                                googleTasks.forEach { task ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .clickable { onToggleTaskCompleted(task.id) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("settings_google_task_item_${task.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (task.isCompleted) {
                                                    Icons.Default.CheckCircle
                                                } else {
                                                    Icons.Default.RadioButtonUnchecked
                                                },
                                                contentDescription = "Toggle Google Task",
                                                tint = if (task.isCompleted) taskTeal else SunriseTextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = task.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (task.isCompleted) SunriseTextSecondary else SunriseTextPrimary,
                                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                                Text(
                                                    text = "${task.googleTaskListName} · Due ${task.date} · ${task.socialHandle}",
                                                    fontSize = 10.sp,
                                                    color = SunriseTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 10: ICAL (.ICS) SUPPORT & PHYSICAL CALENDAR IMPORTS / EXPORTS
                    item {
                        val icalIndigo = Color(0xFF5C6BC0)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 8,
                                    categoryLabel = "ICAL (.ICS) FEEDS",
                                    title = "iCal Support & .ics Calendar Imports",
                                    subtitle = "Import physical .ics calendar files into Golden Calendar or export your calendar to an RFC 5545 .ics file",
                                    icon = Icons.Default.FileUpload,
                                    accentColor = icalIndigo
                                )

                                // Contacts Birthdays (Google & Apple) + National Holidays
                                ContactsBirthdaysAndHolidaysSettingsCard(
                                    contactsLinked = appCustomization.contactsBirthdaysLinked,
                                    birthdayEventsCount = birthdayEventsCount,
                                    showHolidays = appCustomization.showNationalHolidays,
                                    holidayCountryCode = appCustomization.holidayCountryCode,
                                    holidayEventsCount = holidayEventsCount,
                                    onLinkContacts = {
                                        if (com.droid.sunrisecalendar.data.ContactBirthdayImportService.hasContactsPermission(context)) {
                                            onLinkContactsBirthdays()
                                        } else {
                                            runCatching { birthdayContactsPermissionLauncher.launch(android.Manifest.permission.READ_CONTACTS) }
                                        }
                                    },
                                    onImportVcf = {
                                        runCatching { vcfDocumentPicker.launch(arrayOf("text/vcard", "text/x-vcard", "text/directory", "*/*")) }
                                    },
                                    onUnlinkContacts = onUnlinkContactsBirthdays,
                                    onToggleHolidays = onToggleShowNationalHolidays,
                                    onSelectCountry = onSelectHolidayCountry
                                )

                                // Corporate Exchange (ActiveSync / EWS / Hybrid M365) & Work Profile
                                ExchangeWorkProfileCard(
                                    exchangeConfig = appCustomization.exchangeConfig,
                                    useWorkProfile = appCustomization.useWorkProfile,
                                    onToggleWorkProfile = onToggleWorkProfile,
                                    onConnectExchange = onConnectExchange,
                                    onSyncExchange = onSyncExchange,
                                    onDisconnectExchange = onDisconnectExchange
                                )

                                Surface(
                                    color = icalIndigo.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Last Imported File: ${icalImportSummary.lastImportedFileName} (${icalImportSummary.importedEventsCount} events)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = icalImportSummary.lastImportStatus,
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                icsDocumentPicker.launch(arrayOf("text/calendar", "*/*"))
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_pick_physical_ics_file_button")
                                    ) {
                                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pick .ics File", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = onImportBuiltInSampleIcs,
                                        colors = ButtonDefaults.buttonColors(containerColor = icalIndigo),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_import_ical_button")
                                    ) {
                                        Text("Import Physical .ics Calendar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedTextField(
                                    value = rawIcsPasteInput,
                                    onValueChange = { rawIcsPasteInput = it },
                                    label = { Text("Raw RFC 5545 iCal (.ics) Payload") },
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_raw_ics_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onImportRawIcsContent(rawIcsPasteInput, "custom_physical_import.ics")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_import_raw_ics_button")
                                    ) {
                                        Text("Import Pasted .ics", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val targetFile = File(context.filesDir, "golden_calendar_export.ics")
                                            onExportPhysicalIcsFile(targetFile)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_export_ical_button")
                                    ) {
                                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Export .ics File", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 11: INTERNAL SQLITE + POSTGRESQL CLOUD SYNC & STARTING-EVENT TOAST ALERTS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 9,
                                    categoryLabel = "CLOUD SYNC & ALERTS",
                                    title = "PostgreSQL Sync & Event Toasts",
                                    subtitle = "On-device state is saved in SQLite (${postgresSyncStatus.localPersistedEventsCount} items) and synced with PostgreSQL (PostgREST / Supabase).",
                                    icon = Icons.Default.CloudSync,
                                    accentColor = accentPrimary
                                )

                                val isDarkDb = LocalSunriseDarkTheme.current
                                Surface(
                                    color = if (isDarkDb) Color(0xFF1B3322) else Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_backend_db_health_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Backend Database v${backendDatabaseHealth.schemaVersion} (WAL: ${if (backendDatabaseHealth.walModeEnabled) "Active" else "Standard"}) · ${backendDatabaseHealth.indexedTablesCount} Indexed Tables",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkDb) Color(0xFFA5D6A7) else Color(0xFF1B5E20)
                                        )
                                        Text(
                                            text = "Events: ${backendDatabaseHealth.totalEventsCount} · Tasks: ${backendDatabaseHealth.totalTasksCount} · Series: ${backendDatabaseHealth.totalSeriesCount} · Social Sessions: ${backendDatabaseHealth.activeSocialSessionsCount} · Sync Journal: ${backendDatabaseHealth.googleSyncJournalEntriesCount}",
                                            fontSize = 10.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                Surface(
                                    color = if (postgresSyncStatus.lastSyncSucceeded) Color(0xFFE0F2F1) else Color(0xFFF5F1EB),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = postgresSyncStatus.lastSyncLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SunriseTextPrimary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                OutlinedTextField(
                                    value = pgUrlInput,
                                    onValueChange = { pgUrlInput = it },
                                    label = { Text("PostgreSQL REST Base URL (e.g. https://xyz.supabase.co/rest/v1)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_postgres_url_input")
                                )

                                OutlinedTextField(
                                    value = pgKeyInput,
                                    onValueChange = { pgKeyInput = it },
                                    label = { Text("PostgreSQL API Key / Bearer Token") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_postgres_key_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onConfigurePostgresSync(pgUrlInput, pgKeyInput) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_save_postgres_config_button")
                                    ) {
                                        Text("Save PostgreSQL URL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            onConfigurePostgresSync(pgUrlInput, pgKeyInput)
                                            onSyncPostgresNow()
                                        },
                                        enabled = !isPostgresSyncInProgress,
                                        colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_sync_postgres_now_button")
                                    ) {
                                        Text(
                                            text = if (isPostgresSyncInProgress) "Syncing..." else "Sync PostgreSQL Now",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                HorizontalDivider(color = SunriseDivider)

                                OutlinedButton(
                                    onClick = onTestStartingEventToast,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_test_starting_toast_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Trigger Android Starting-Event Toast & Notification", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // SECTION 10: BUG REPORTS & FEATURE REQUESTS (GITHUB ISSUE TRACKER)
                    item {
                        val githubPurple = Color(0xFF6E40C9)
                        val diagnostics = remember(
                            appCustomization.themeMode,
                            appCustomization.uiScaleFactor,
                            detectedLayoutLabel
                        ) {
                            FeedbackDiagnostics(
                                appVersion = GitHubIssueTrackerService.resolveAppVersion(context),
                                layoutMode = detectedLayoutLabel.ifBlank { layoutOverrideMode.label },
                                themeMode = appCustomization.themeMode.label,
                                uiScalePercent = (appCustomization.uiScaleFactor * 100f).roundToInt()
                            )
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_github_feedback_section")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 10,
                                    categoryLabel = "FEEDBACK & GITHUB ISSUES",
                                    title = "Bug Reports & Feature Requests",
                                    subtitle = "Submit issues or feature ideas directly to the GitHub Issue Tracker for easy tracking",
                                    icon = Icons.Default.BugReport,
                                    accentColor = githubPurple
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FeedbackReportType.entries.forEach { type ->
                                        val isSelected = feedbackReportType == type
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { feedbackReportType = type },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (type == FeedbackReportType.BUG_REPORT) {
                                                        Icons.Default.BugReport
                                                    } else {
                                                        Icons.Default.Lightbulb
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = type.displayLabel,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_feedback_type_${type.name}")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = feedbackTitleInput,
                                    onValueChange = { feedbackTitleInput = it },
                                    label = {
                                        Text(
                                            text = if (feedbackReportType == FeedbackReportType.BUG_REPORT) {
                                                "Bug Summary Title"
                                            } else {
                                                "Feature Request Title"
                                            },
                                            fontSize = 11.sp
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            text = if (feedbackReportType == FeedbackReportType.BUG_REPORT) {
                                                "e.g. Widget doesn't refresh after changing theme"
                                            } else {
                                                "e.g. Add color coding per calendar tag"
                                            },
                                            fontSize = 11.sp
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_feedback_title_input")
                                )

                                OutlinedTextField(
                                    value = feedbackDescriptionInput,
                                    onValueChange = { feedbackDescriptionInput = it },
                                    label = { Text("Details / Description", fontSize = 11.sp) },
                                    placeholder = { Text(feedbackReportType.descriptionHint, fontSize = 11.sp) },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_feedback_description_input")
                                )

                                OutlinedTextField(
                                    value = feedbackStepsInput,
                                    onValueChange = { feedbackStepsInput = it },
                                    label = { Text(feedbackReportType.detailsLabel, fontSize = 11.sp) },
                                    placeholder = { Text(feedbackReportType.detailsPlaceholder, fontSize = 11.sp) },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_feedback_steps_input")
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Include App & Device Info",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SunriseTextPrimary
                                            )
                                            Text(
                                                text = "Golden Calendar v${diagnostics.appVersion} · ${diagnostics.deviceModel} · ${diagnostics.themeMode} (${diagnostics.uiScalePercent}%). No accounts or private data included.",
                                                fontSize = 10.sp,
                                                color = SunriseTextSecondary,
                                                lineHeight = 14.sp
                                            )
                                        }
                                        Switch(
                                            checked = feedbackIncludeDiagnostics,
                                            onCheckedChange = { feedbackIncludeDiagnostics = it },
                                            modifier = Modifier.testTag("settings_feedback_diagnostics_switch")
                                        )
                                    }
                                }

                                if (feedbackStatusBanner.isNotBlank()) {
                                    Surface(
                                        color = Color(0xFF00897B).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_feedback_status_banner")
                                    ) {
                                        Text(
                                            text = feedbackStatusBanner,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SunriseTextPrimary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        val issueUrl = GitHubIssueTrackerService.buildNewIssueUrl(
                                            type = feedbackReportType,
                                            title = feedbackTitleInput,
                                            description = feedbackDescriptionInput,
                                            extraDetails = feedbackStepsInput,
                                            includeDiagnostics = feedbackIncludeDiagnostics,
                                            diagnostics = diagnostics
                                        )
                                        val opened = GitHubIssueTrackerService.launchUrl(context, issueUrl)
                                        feedbackStatusBanner = if (opened) {
                                            "Opened GitHub Issue Tracker with your pre-filled ${feedbackReportType.displayLabel.lowercase()}!"
                                        } else {
                                            "GitHub Issue link ready: ${GitHubIssueTrackerService.ISSUES_LIST_URL}"
                                        }
                                        SunriseEventNotificationEngine.triggerAndroidCustomToast(context, feedbackStatusBanner)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = githubPurple),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_submit_github_issue_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Submit ${feedbackReportType.displayLabel} on GitHub Issues",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val title = GitHubIssueTrackerService.buildIssueTitle(feedbackReportType, feedbackTitleInput)
                                            val body = GitHubIssueTrackerService.buildIssueBodyMarkdown(
                                                type = feedbackReportType,
                                                description = feedbackDescriptionInput,
                                                extraDetails = feedbackStepsInput,
                                                includeDiagnostics = feedbackIncludeDiagnostics,
                                                diagnostics = diagnostics
                                            )
                                            runCatching {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(
                                                    ClipData.newPlainText(
                                                        "Golden Calendar GitHub Issue",
                                                        "$title\n\n$body"
                                                    )
                                                )
                                            }
                                            feedbackStatusBanner = "Copied formatted ${feedbackReportType.displayLabel.lowercase()} to clipboard!"
                                            SunriseEventNotificationEngine.triggerAndroidCustomToast(context, feedbackStatusBanner)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_copy_github_issue_button"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy Report", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            GitHubIssueTrackerService.launchUrl(context, GitHubIssueTrackerService.ISSUES_LIST_URL)
                                            feedbackStatusBanner = "Opened Golden Calendar GitHub Issue Tracker."
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_view_github_issues_button"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("View Issues", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 11: ACCOUNT PURGE & FRESH INSTALLATION DATA GUARANTEE
                    item {
                        val connectedAccountNames = buildList {
                            if (googleSyncSummary.isGoogleLoggedIn) add("Google (${googleSyncSummary.googleAccountEmail.ifBlank { "Connected" }})")
                            if (microsoftSyncSummary.isMicrosoftLoggedIn) add("Microsoft 365 (${microsoftSyncSummary.microsoftAccountEmail.ifBlank { "Connected" }})")
                            socialAuthSessions.filter { it.isConnected }.forEach { sess ->
                                if (sess.provider != SsoProvider.GOOGLE && sess.provider != SsoProvider.MICROSOFT) {
                                    add("${sess.provider.providerName} (${sess.accountHandle.ifBlank { "Active" }})")
                                }
                            }
                            if (userProfile.isLoggedIn && isEmpty()) {
                                add(userProfile.email.ifBlank { userProfile.username.ifBlank { "Golden Calendar Account" } })
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsSectionHeader(
                                    sectionNumber = 11,
                                    categoryLabel = "ACCOUNT SAFETY & RESET",
                                    title = "Account Purge & Fresh Installation",
                                    subtitle = if (connectedAccountNames.isNotEmpty()) {
                                        "Connected accounts (${connectedAccountNames.size}): ${connectedAccountNames.joinToString(", ")}"
                                    } else {
                                        "Auto-Backup is disabled (allowBackup=false) and destructive actions require typed verification."
                                    },
                                    icon = Icons.Default.Restore,
                                    accentColor = Color(0xFFD32F2F)
                                )

                                OutlinedButton(
                                    onClick = {
                                        purgeVerifyText = ""
                                        showPurgeAccountsVerification = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_purge_all_accounts_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteForever,
                                        contentDescription = null,
                                        tint = Color(0xFFD32F2F),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Purge All Connected Accounts",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFD32F2F)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        resetVerifyText = ""
                                        showResetFreshInstallVerification = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_reset_fresh_install_button")
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reset App Data to Fresh Installation", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                }

                // Bottom Bar
                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Golden Calendar · Created by AeonZeroX",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = SunriseTextSecondary
                        )
                        TextButton(onClick = onDismiss) {
                            Text("Done", fontWeight = FontWeight.Bold, color = accentPrimary)
                        }
                    }
                }
            }
        }
    }

    // Two-Step Typed Verification Dialog: Purge All Connected Accounts
    if (showPurgeAccountsVerification) {
        val activeSessionsList = buildList {
            if (googleSyncSummary.isGoogleLoggedIn) add("• Google (${googleSyncSummary.googleAccountEmail.ifBlank { "Signed in" }})")
            if (microsoftSyncSummary.isMicrosoftLoggedIn) add("• Microsoft 365 (${microsoftSyncSummary.microsoftAccountEmail.ifBlank { "Signed in" }})")
            socialAuthSessions.filter { it.isConnected }.forEach { sess ->
                if (sess.provider != SsoProvider.GOOGLE && sess.provider != SsoProvider.MICROSOFT) {
                    add("• ${sess.provider.providerName} (${sess.accountHandle.ifBlank { "Connected" }})")
                }
            }
            if (userProfile.isLoggedIn && isEmpty()) {
                add("• ${userProfile.email.ifBlank { userProfile.username.ifBlank { "Primary Golden Calendar Profile" } }}")
            }
        }
        val isPurgeConfirmed = purgeVerifyText.trim().equals("PURGE", ignoreCase = true)

        AlertDialog(
            onDismissRequest = {
                showPurgeAccountsVerification = false
                purgeVerifyText = ""
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Warning",
                    tint = Color(0xFFD32F2F)
                )
            },
            title = {
                Text(
                    text = "Verify Account Purge",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This will sign out and remove all connected accounts, OAuth tokens, social SSO sessions, passkeys, and 2FA settings from this device. Your theme & display scale preferences will be kept.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activeSessionsList.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFD32F2F).copy(alpha = 0.10f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activeSessionsList.joinToString("\n"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Text(
                        text = "Type PURGE below to verify:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = purgeVerifyText,
                        onValueChange = { purgeVerifyText = it },
                        placeholder = { Text("Type PURGE") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_purge_verify_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPurgeAccountsVerification = false
                        purgeVerifyText = ""
                        onPurgeAllConnectedAccounts()
                    },
                    enabled = isPurgeConfirmed,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier.testTag("settings_purge_confirm_button")
                ) {
                    Text("Purge Accounts", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPurgeAccountsVerification = false
                        purgeVerifyText = ""
                    },
                    modifier = Modifier.testTag("settings_purge_cancel_button")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("settings_purge_accounts_verification_dialog")
        )
    }

    // Two-Step Typed Verification Dialog: Full Fresh Installation Reset
    if (showResetFreshInstallVerification) {
        val isResetConfirmed = resetVerifyText.trim().equals("RESET", ignoreCase = true)

        AlertDialog(
            onDismissRequest = {
                showResetFreshInstallVerification = false
                resetVerifyText = ""
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Warning",
                    tint = Color(0xFFD32F2F)
                )
            },
            title = {
                Text(
                    text = "Verify Fresh Installation Reset",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This will purge ALL connected accounts, OAuth tokens, local events, tasks, and custom settings back to a brand-new installation.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Type RESET below to verify:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = resetVerifyText,
                        onValueChange = { resetVerifyText = it },
                        placeholder = { Text("Type RESET") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reset_verify_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetFreshInstallVerification = false
                        resetVerifyText = ""
                        onResetToFreshInstallation()
                    },
                    enabled = isResetConfirmed,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier.testTag("settings_reset_confirm_button")
                ) {
                    Text("Reset Everything", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showResetFreshInstallVerification = false
                        resetVerifyText = ""
                    },
                    modifier = Modifier.testTag("settings_reset_cancel_button")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("settings_reset_verification_dialog")
        )
    }
}

/**
 * High-contrast, mode-aware section header banner for Settings sections so every major group
 * stands out clearly with a colored accent pillar, rounded icon badge, uppercase section tag,
 * bold title, and readable subtitle in both Light and Dark modes.
 */
@Composable
private fun SettingsSectionHeader(
    sectionNumber: Int,
    categoryLabel: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color
) {
    val isDark = LocalSunriseDarkTheme.current
    val accentHex = accentColor.toArgb().toLong() and 0xFFFFFFFFL
    val badgePalette = remember(accentHex, isDark) {
        HashtagThemePaletteResolver.resolveForDarkFlag(
            accentHex = accentHex,
            isDarkTheme = isDark,
            isSelected = false
        )
    }
    val bannerBg = if (isDark) {
        Color(badgePalette.containerHex).copy(alpha = 0.85f)
    } else {
        Color(badgePalette.containerHex)
    }
    val badgeLabelColor = Color(badgePalette.contentHex)
    val borderColor = Color(badgePalette.borderHex)
    val numText = sectionNumber.toString().padStart(2, '0')

    Surface(
        color = bannerBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_section_header_$sectionNumber")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Vertical Accent Pillar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor)
            )

            // Icon Badge
            Surface(
                color = accentColor.copy(alpha = if (isDark) 0.28f else 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeLabelColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "SECTION $numText · $categoryLabel",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    color = badgeLabelColor
                )
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
