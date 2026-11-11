package com.droid.sunrisecalendar.ui.sheets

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
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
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
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.theme.toComposeFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseSettingsMenuDialog(
    userProfile: SunriseUserProfile,
    appCustomization: AppCustomizationConfig,
    uiScalePreset: UiScalePreset,
    platformAccounts: List<PlatformAccount>,
    googleSyncSummary: GoogleSyncSummary,
    googleTasks: List<CalendarEvent>,
    onSelectFontFamily: (AppFontFamily) -> Unit,
    onSelectThemeAccent: (AppThemeAccent) -> Unit,
    onSelectUiScale: (UiScalePreset) -> Unit,
    onToggleUseCelsius: () -> Unit,
    onToggleStartWeekOnMonday: () -> Unit,
    onUpdateUserProfile: (String, String, String, String) -> Unit,
    onOpenSsoLogin: (SsoProvider) -> Unit,
    onOpenPlatformLogin: (IntegrationPlatform) -> Unit,
    onLoginAndSyncGoogleAccount: (String, String) -> Unit,
    onToggleGoogleSyncScope: (GoogleSyncScope) -> Unit,
    onCreateGoogleTask: (String, String, String) -> Unit,
    onToggleTaskCompleted: (String) -> Unit,
    onResetToFreshInstallation: () -> Unit,
    onDismiss: () -> Unit
) {
    val accentPrimary = Color(appCustomization.themeAccent.primaryHex)
    val accentSecondary = Color(appCustomization.themeAccent.secondaryHex)

    var usernameInput by remember(userProfile.username) { mutableStateOf(userProfile.username) }
    var displayNameInput by remember(userProfile.displayName) { mutableStateOf(userProfile.displayName) }
    var emailInput by remember(userProfile.email) { mutableStateOf(userProfile.email) }
    var passwordInput by remember { mutableStateOf("sunrise•2026") }

    var googleEmailInput by remember(googleSyncSummary.googleAccountEmail) {
        mutableStateOf(googleSyncSummary.googleAccountEmail)
    }
    var googleTokenInput by remember { mutableStateOf("oauth2-google-sync-token") }

    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskNotes by remember { mutableStateOf("") }
    var selectedTaskList by remember { mutableStateOf("My Tasks") }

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
                                    text = "SUNRISE SETTINGS & CLOUD SYNC",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.9f),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Fonts, Colors, Profile, SSO & Google Sync",
                                    fontSize = 18.sp,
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
                                            text = "Customize app typography, brand colors, and display scaling",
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

                    // SECTION 2: USER NAME & PROFILE SETTINGS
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
                                            text = "2. User Name & Profile Credentials",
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

                    // SECTION 3: FACEBOOK, GOOGLE & THREADS / INSTAGRAM LOGINS & SSO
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
                                            text = "3. Logins & SSO: Google, Facebook & Threads / Instagram",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Manage Single Sign-On (SSO) and direct platform account logins",
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }

                                SsoProvider.entries.forEach { provider ->
                                    val brandColor = Color(provider.brandColorHex)
                                    val isSsoConnected = provider in userProfile.connectedSsoProviders
                                    val linkedAccount = platformAccounts.firstOrNull { it.platform == provider.linkedPlatform }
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
                                                        text = "${provider.providerName} Login / SSO",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SunriseTextPrimary
                                                    )
                                                    Text(
                                                        text = "Account: ${linkedAccount?.accountHandle ?: provider.defaultAccountHandle} · ${
                                                            if (isSsoConnected) "SSO Connected ✓" else "Ready to Sign In"
                                                        }",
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
                                                    onClick = { onOpenPlatformLogin(provider.linkedPlatform) },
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
                                                        text = "${provider.providerName} Login",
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

                    // SECTION 4: ACTIVE GOOGLE ACCOUNT ECOSYSTEM SYNC (CONTACTS, DRIVE, CALENDAR, TASKS, GMAIL)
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
                                            text = "4. Active Google Account Sync Hub",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = "Sync Google Contacts, Google Drive Data, Calendar Events, Gmail Reservations & Google Tasks",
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
                                            text = googleSyncSummary.lastSyncedTimestamp,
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
                            }
                        }
                    }

                    // SECTION 5: GOOGLE CALENDAR TASKS MANAGER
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
                                            text = "5. Google Calendar Tasks (${googleTasks.size})",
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

                    // SECTION 6: FRESH INSTALLATION DATA GUARANTEE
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
                                            text = "6. Fresh Installation Data State",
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
