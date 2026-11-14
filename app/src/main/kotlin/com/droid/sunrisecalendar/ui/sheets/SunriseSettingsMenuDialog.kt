package com.droid.sunrisecalendar.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppFontFamily
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.BackendDatabaseHealthSummary
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.GoogleCalendarSyncJournalEntry
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.ICalImportSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.MicrosoftSyncSummary
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.PostgresqlDatabaseSyncStatus
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.TimeZoneSyncOption
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WeatherLocationPreset
import com.droid.sunrisecalendar.ui.onboarding.QrCodeCanvasView
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.theme.toComposeFontFamily
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseSettingsMenuDialog(
    userProfile: SunriseUserProfile,
    appCustomization: AppCustomizationConfig,
    uiScalePreset: UiScalePreset,
    platformAccounts: List<PlatformAccount>,
    googleSyncSummary: GoogleSyncSummary,
    googleTasks: List<CalendarEvent>,
    microsoftSyncSummary: MicrosoftSyncSummary = MicrosoftSyncSummary(),
    twoFactorAuthState: TwoFactorAuthState = TwoFactorAuthState(),
    passkeyCredentials: List<PasskeyCredential> = emptyList(),
    icalImportSummary: ICalImportSummary = ICalImportSummary(),
    currentWeather: DailyWeather? = null,
    onSelectFontFamily: (AppFontFamily) -> Unit,
    onSelectThemeAccent: (AppThemeAccent) -> Unit,
    onSelectUiScale: (UiScalePreset) -> Unit,
    onToggleUseCelsius: () -> Unit,
    onToggleStartWeekOnMonday: () -> Unit,
    onUpdateUserProfile: (String, String, String, String) -> Unit,
    onOpenSsoLogin: (SsoProvider) -> Unit,
    onOpenPlatformLogin: (IntegrationPlatform) -> Unit,
    onLoginWithGoogleLoginApi: (String) -> Unit = {},
    onLoginWithFacebookLoginApi: (String) -> Unit = {},
    onSignInWithPasskey: (SsoProvider) -> Unit = {},
    onRegisterPasskeyForSso: (SsoProvider) -> Unit = {},
    onRegisterPrimaryPasskey: () -> Unit = {},
    onGenerateTwoFactorQr: () -> Unit = {},
    onVerifyTwoFactorCode: (String) -> Unit = {},
    onLoginAndSyncGoogleAccount: (String, String) -> Unit,
    onToggleGoogleSyncScope: (GoogleSyncScope) -> Unit,
    onSyncGoogleTasksWithGoogleAccount: () -> Unit = {},
    onCreateGoogleTask: (String, String, String) -> Unit,
    onToggleTaskCompleted: (String) -> Unit,
    onLoginAndSyncMicrosoftAccount: (String, String) -> Unit = { _, _ -> },
    onSelectWeatherLocationPreset: (WeatherLocationPreset) -> Unit = {},
    onUpdateCustomWeatherLocation: (String, Double, Double, String) -> Unit = { _, _, _, _ -> },
    onRefreshLiveWeather: () -> Unit = {},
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
    onTestStartingEventToast: () -> Unit = {},
    onResetToFreshInstallation: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accentPrimary = Color(appCustomization.themeAccent.primaryHex)
    val accentSecondary = Color(appCustomization.themeAccent.secondaryHex)

    var pgUrlInput by remember(postgresSyncStatus.restBaseUrl) { mutableStateOf(postgresSyncStatus.restBaseUrl) }
    var pgKeyInput by remember(postgresSyncStatus.apiKey) { mutableStateOf(postgresSyncStatus.apiKey) }

    var usernameInput by remember(userProfile.username) { mutableStateOf(userProfile.username) }
    var displayNameInput by remember(userProfile.displayName) { mutableStateOf(userProfile.displayName) }
    var emailInput by remember(userProfile.email) { mutableStateOf(userProfile.email) }
    var passwordInput by remember { mutableStateOf("sunrise•2026") }

    var googleEmailInput by remember(googleSyncSummary.googleAccountEmail) {
        mutableStateOf(googleSyncSummary.googleAccountEmail)
    }
    var googleTokenInput by remember { mutableStateOf("oauth2-google-sync-token") }

    var microsoftEmailInput by remember(microsoftSyncSummary.microsoftEmail) {
        mutableStateOf(microsoftSyncSummary.microsoftEmail)
    }
    var microsoftTokenInput by remember { mutableStateOf("msal-oauth2-microsoft-token") }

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
            PRODID:-//Sunrise Remix//EN
            BEGIN:VEVENT
            UID:custom-ical-event@sunriseremix.app
            SUMMARY:Imported Physical iCal (.ics) Strategy Review
            LOCATION:Sunrise Remix Studio
            DESCRIPTION:Imported via Sunrise Remix RFC 5545 .ics calendar support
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFAF8F5),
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
                                    text = "SUNRISE REMIX SETTINGS & CLOUD SYNC",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.9f),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Fonts, Colors, 2FA QR, Passkeys, Weather, Timezone, iCal & Cloud Sync",
                                    fontSize = 16.sp,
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

                // Scrollable Settings Sections
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("settings_menu_scroll_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // SECTION 1: FONTS & COLORS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.FontDownload,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "1. Fonts & Theme Colors",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Customize Sunrise Remix typography, brand colors, and display scaling",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                Text(
                                    text = "Font Family (${appCustomization.fontFamily.label})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextSecondary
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

                                HorizontalDivider(color = SunriseDivider)

                                Text(
                                    text = "Theme Color Palette (${appCustomization.themeAccent.label})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextSecondary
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

                                HorizontalDivider(color = SunriseDivider)

                                Text(
                                    text = "Display & Font Scaling",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextSecondary
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    UiScalePreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = uiScalePreset == preset,
                                            onClick = { onSelectUiScale(preset) },
                                            label = { Text(preset.label, fontSize = 10.sp) }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Use Celsius (°C) Weather Units", fontSize = 13.sp, color = SunriseTextPrimary)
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
                                    Text("Start Calendar Week on Monday", fontSize = 13.sp, color = SunriseTextPrimary)
                                    Switch(
                                        checked = appCustomization.startWeekOnMonday,
                                        onCheckedChange = { onToggleStartWeekOnMonday() }
                                    )
                                }
                            }
                        }
                    }

                    // SECTION 2: LIVE WEATHER LOCATION & OPENWEATHER / FREE WEATHER API
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "2. Live Weather Location (OpenWeather & Free Weather API)",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Active Location: ${appCustomization.weatherLocationName} (${appCustomization.weatherLatitude}, ${appCustomization.weatherLongitude})",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                if (currentWeather != null) {
                                    Surface(
                                        color = Color(0xFFFFF5EB),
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

                                Text(
                                    text = "Select Weather Location Preset",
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
                                    label = { Text("Custom Weather Location City") },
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
                                        Text("Pull Live Weather", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            onUpdateCustomWeatherLocation(
                                                customWeatherCityInput,
                                                appCustomization.weatherLatitude,
                                                appCustomization.weatherLongitude,
                                                openWeatherApiKeyInput
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_save_weather_location_button")
                                    ) {
                                        Text("Save Location & API", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 3: TIMEZONE SYNC IN SETTINGS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Public,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "3. Timezone Sync Settings",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Active Timezone: ${appCustomization.timeZoneId} · Auto-Sync: ${if (appCustomization.autoSyncTimeZone) "Enabled" else "Manual"}",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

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
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "4. User Name & Profile Credentials",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Active user: ${userProfile.displayName} (@${userProfile.username}) · ${userProfile.authMethod.label}",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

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
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "5. 2-Step Login (2FA QR Code) & Passkey Security",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Scan the authenticator QR Code for 2-Step Verification and register FIDO2/WebAuthn Passkeys for all SSO options",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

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

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Passkeys for Sunrise Remix & All SSO Providers (${passkeyCredentials.size} registered)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Primary Passkey: ${if (userProfile.hasPrimaryPasskey) "Active ✓" else "Not yet enrolled"}",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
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
                                    SsoProvider.entries.forEach { provider ->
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

                    // SECTION 6: GOOGLE LOGIN API, FACEBOOK LOGIN API, MICROSOFT & THREADS SSO
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color(0xFF4285F4)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "6. Google Login API, Facebook Login API, Microsoft & Threads SSO",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Official OAuth Login APIs + FIDO2 Passkey Login & Sync across all SSO providers",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                SsoProvider.entries.forEach { provider ->
                                    val brandColor = Color(provider.brandColorHex)
                                    val isSsoConnected = provider in userProfile.connectedSsoProviders
                                    val hasPasskey = provider in userProfile.passkeyEnabledProviders
                                    val linkedAccount = platformAccounts.firstOrNull { it.platform == provider.linkedPlatform }
                                    val activeSession = socialAuthSessions.firstOrNull { it.provider == provider && it.isConnected }
                                    val currentHandle = activeSession?.accountHandle
                                        ?: linkedAccount?.accountHandle
                                        ?: provider.defaultAccountHandle
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = brandColor.copy(alpha = 0.08f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, brandColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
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
                                                        text = "${provider.providerName} Login API / SSO",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SunriseTextPrimary
                                                    )
                                                    Text(
                                                        text = "Account: $currentHandle · ${
                                                            activeSession?.authenticatedAtLabel ?: if (isSsoConnected) "SSO Connected ✓" else "Ready to Sign In"
                                                        } · ${if (hasPasskey) "Passkey Active ✓" else "Passkey Ready"}",
                                                        fontSize = 11.sp,
                                                        color = SunriseTextSecondary
                                                    )
                                                }
                                                if (isSsoConnected || activeSession != null) {
                                                    TextButton(
                                                        onClick = { onDisconnectSocialAccount(provider) },
                                                        modifier = Modifier.testTag("settings_disconnect_${provider.name.lowercase()}_button")
                                                    ) {
                                                        Text("Disconnect", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        when (provider) {
                                                            SsoProvider.GOOGLE -> onLoginWithGoogleLoginApi(currentHandle)
                                                            SsoProvider.FACEBOOK -> onLoginWithFacebookLoginApi(currentHandle)
                                                            else -> onAuthenticateSocialAccount(provider, currentHandle)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("settings_login_${provider.name.lowercase()}_button"),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                                        contentDescription = null,
                                                        tint = brandColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "${provider.providerName} Login API",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = brandColor
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = {
                                                        onLaunchRealOAuthLogin(provider, currentHandle)
                                                    },
                                                    modifier = Modifier.testTag("settings_real_oauth_${provider.name.lowercase()}_button"),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Public,
                                                        contentDescription = null,
                                                        tint = brandColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Live Page",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = brandColor
                                                    )
                                                }

                                                Button(
                                                    onClick = { onOpenSsoLogin(provider) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("settings_sso_${provider.name}"),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = if (isSsoConnected) "${provider.providerName} SSO ✓" else "${provider.providerName} SSO",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 7: MICROSOFT OUTLOOK & 365 SYNC HUB
                    item {
                        val microsoftBlue = Color(0xFF0078D4)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = microsoftBlue
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "7. Microsoft Outlook & 365 Sync Hub",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Sync Microsoft Outlook Calendar, Microsoft Teams Meetings, OneDrive & To Do",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                Surface(
                                    color = if (microsoftSyncSummary.isMicrosoftLoggedIn) Color(0xFFE5F1FB) else Color(0xFFF3EFEA),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (microsoftSyncSummary.isMicrosoftLoggedIn) {
                                                "Microsoft 365 Active: ${microsoftSyncSummary.microsoftEmail}"
                                            } else {
                                                "Microsoft Account Ready to Sync"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (microsoftSyncSummary.isMicrosoftLoggedIn) microsoftBlue else SunriseTextPrimary
                                        )
                                        Text(
                                            text = "${microsoftSyncSummary.lastSyncedTimestamp} · Outlook Events: ${microsoftSyncSummary.syncedOutlookEventsCount} · Teams: ${microsoftSyncSummary.syncedTeamsMeetingsCount} · OneDrive: ${microsoftSyncSummary.syncedOneDriveFilesCount}",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = microsoftEmailInput,
                                    onValueChange = { microsoftEmailInput = it },
                                    label = { Text("Microsoft Outlook / 365 Email") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_microsoft_sync_email_input")
                                )

                                OutlinedTextField(
                                    value = microsoftTokenInput,
                                    onValueChange = { microsoftTokenInput = it },
                                    label = { Text("Microsoft Identity OAuth / Passkey Token") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            microsoftEmailInput = "mock.microsoft.user@outlook.com"
                                            onLoginAndSyncMicrosoftAccount("mock.microsoft.user@outlook.com", "mock-msal-token")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_use_mock_microsoft_account_button")
                                    ) {
                                        Text("Test Microsoft Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            onLoginAndSyncMicrosoftAccount(microsoftEmailInput, microsoftTokenInput)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = microsoftBlue),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_microsoft_sync_now_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Login & Sync Microsoft", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 8: ACTIVE GOOGLE ACCOUNT ECOSYSTEM SYNC (CONTACTS, DRIVE, CALENDAR, TASKS, GMAIL)
                    item {
                        val googleBlue = Color(0xFF4285F4)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = googleBlue
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "8. Active Google Account & Google Tasks Sync Hub",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Sync Google Contacts, Google Drive Data, Calendar Events, Gmail Reservations & Google Tasks via Google Login API",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                Surface(
                                    color = if (googleSyncSummary.isGoogleLoggedIn) Color(0xFFE8F0FE) else Color(0xFFF3EFEA),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (googleSyncSummary.isGoogleLoggedIn) {
                                                "Google Account Active: ${googleSyncSummary.googleAccountEmail}"
                                            } else {
                                                "Google Account Not Yet Synced"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (googleSyncSummary.isGoogleLoggedIn) googleBlue else SunriseTextPrimary
                                        )
                                        Text(
                                            text = "${googleSyncSummary.lastSyncedTimestamp} · Tasks Synced: ${googleSyncSummary.syncedTasksCount}",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = googleEmailInput,
                                    onValueChange = { googleEmailInput = it },
                                    label = { Text("Google Account Email") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_google_sync_email_input")
                                )

                                OutlinedTextField(
                                    value = googleTokenInput,
                                    onValueChange = { googleTokenInput = it },
                                    label = { Text("Google OAuth Password / Token") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            googleEmailInput = "mock.google.user@gmail.com"
                                            onLoginAndSyncGoogleAccount("mock.google.user@gmail.com", "mock-google-oauth-token")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_use_mock_google_account_button")
                                    ) {
                                        Text("Test Mock Google Account", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            onLoginAndSyncGoogleAccount(googleEmailInput, googleTokenInput)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = googleBlue),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_google_sync_now_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Login & Sync Google", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedButton(
                                    onClick = onSyncGoogleTasksWithGoogleAccount,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_sync_google_tasks_button")
                                ) {
                                    Icon(Icons.Default.TaskAlt, contentDescription = null, tint = Color(0xFF00BFA5), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Sync Google Tasks with Google Account Sync (${googleTasks.size} Tasks)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00897B)
                                    )
                                }

                                Text(
                                    text = "Google Account Sync Scopes",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextSecondary
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GoogleSyncScope.entries.forEach { scope ->
                                        val enabled = scope in googleSyncSummary.enabledScopes
                                        FilterChip(
                                            selected = enabled,
                                            onClick = { onToggleGoogleSyncScope(scope) },
                                            label = { Text(scope.label, fontSize = 11.sp) },
                                            modifier = Modifier.testTag("google_scope_${scope.name}")
                                        )
                                    }
                                }

                                // Synced Google Contacts Preview
                                if (googleSyncSummary.syncedContacts.isNotEmpty()) {
                                    HorizontalDivider(color = SunriseDivider)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Contacts,
                                            contentDescription = null,
                                            tint = googleBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Synced Google Contacts (${googleSyncSummary.syncedContacts.size})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                    }
                                    googleSyncSummary.syncedContacts.forEach { contact ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFFAF8F5))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${contact.name} (${contact.email})",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SunriseTextPrimary
                                                )
                                                Text(
                                                    text = "${contact.roleOrGroup} · Birthday: ${contact.birthdayMonthDay}",
                                                    fontSize = 10.sp,
                                                    color = SunriseTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                // Synced Google Drive Data Preview
                                if (googleSyncSummary.syncedDriveFiles.isNotEmpty()) {
                                    HorizontalDivider(color = SunriseDivider)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = googleBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Synced Google Drive Data & Attachments (${googleSyncSummary.syncedDriveFiles.size})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                    }
                                    googleSyncSummary.syncedDriveFiles.forEach { file ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFFAF8F5))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = file.fileName,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SunriseTextPrimary
                                                )
                                                Text(
                                                    text = "${file.mimeLabel} · Linked: ${file.linkedEventTitle}",
                                                    fontSize = 10.sp,
                                                    color = SunriseTextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                // Google Calendar Two-Way Sync Journal Preview
                                if (googleSyncJournal.isNotEmpty()) {
                                    HorizontalDivider(color = SunriseDivider)
                                    Text(
                                        text = "Google Calendar Two-Way Sync Journal (${googleSyncJournal.size} entries)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SunriseTextPrimary
                                    )
                                    googleSyncJournal.take(4).forEach { entry ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFE8F0FE).copy(alpha = 0.55f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${entry.operation}: ${entry.eventTitle}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SunriseTextPrimary
                                                )
                                                Text(
                                                    text = "${entry.googleCalendarAccount} · ${entry.syncChannel} · ${entry.timestampLabel}",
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

                    // SECTION 9: GOOGLE CALENDAR TASKS MANAGER
                    item {
                        val taskTeal = Color(0xFF00BFA5)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.TaskAlt,
                                        contentDescription = null,
                                        tint = taskTeal
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "9. Google Calendar Tasks (${googleTasks.size})",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Create and check off synced Google Calendar Tasks with two-way status updates",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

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
                                            .background(Color(0xFFFAF8F5))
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
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.FileUpload,
                                        contentDescription = null,
                                        tint = icalIndigo
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "10. iCal Support & Physical .ics Calendar Imports",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Import physical .ics calendar files into Sunrise Remix or export your calendar to an RFC 5545 .ics file",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                Surface(
                                    color = Color(0xFFEDE7F6),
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
                                            val targetFile = File(context.filesDir, "sunrise_remix_export.ics")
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
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "11. PostgreSQL Cloud Sync & Event Starting Toasts",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "On-device state is saved in SQLite (${postgresSyncStatus.localPersistedEventsCount} items) and synced with PostgreSQL (PostgREST / Supabase).",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                Surface(
                                    color = Color(0xFFE8F5E9),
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
                                            color = Color(0xFF1B5E20)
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

                    // SECTION 12: FRESH INSTALLATION DATA GUARANTEE
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "12. Fresh Installation Data State",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Auto-Backup is disabled (allowBackup=false) and package install-timestamp verification ensures every new installation starts with clean data.",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = onResetToFreshInstallation,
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

                // Bottom Bar
                Surface(color = Color.White, shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Done", fontWeight = FontWeight.Bold, color = accentPrimary)
                        }
                    }
                }
            }
        }
    }
}
