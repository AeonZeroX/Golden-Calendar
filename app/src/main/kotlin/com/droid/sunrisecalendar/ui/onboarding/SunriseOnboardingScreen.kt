package com.droid.sunrisecalendar.ui.onboarding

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DevicesFold
import androidx.compose.material.icons.filled.LaptopChromebook
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.ui.theme.SunriseAmber
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.views.PlatformBadgePill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseOnboardingScreen(
    accounts: List<PlatformAccount>,
    selectedScale: UiScalePreset,
    selectedLayoutOverride: LayoutOverrideMode,
    onOpenLoginPrompt: (IntegrationPlatform) -> Unit,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onSelectScale: (UiScalePreset) -> Unit,
    onSelectLayoutOverride: (LayoutOverrideMode) -> Unit,
    onFinishOnboarding: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF8F5))
            .testTag("onboarding_screen")
    ) {
        // Warm Sunrise Hero Welcome Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(SunriseCoral, SunriseAmber)
                    )
                )
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "🌅", fontSize = 20.sp)
                        }
                    }
                    Column {
                        Text(
                            text = "WELCOME TO SUNRISE CALENDAR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White.copy(alpha = 0.9f),
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Connect Your Socials & Schedule",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Step 1: Sign in to Google Calendar, Facebook Events, and Threads below with easy 1-step prompts.\nStep 2: Pick your display scale for Phone, Foldable Dual-Pane, Tablet, or Googlebook.",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.95f),
                    lineHeight = 18.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "1. Log In to Social Media & Calendar Accounts",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextPrimary
                )
                Text(
                    text = "Tap any platform below to sign in with your account or customize which feeds appear in your calendar and Sunrise widget.",
                    fontSize = 12.sp,
                    color = SunriseTextSecondary
                )
            }

            items(accounts, key = { it.platform.name }) { account ->
                val brandColor = Color(account.platform.brandColorHex)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlatformBadgePill(platform = account.platform, color = brandColor)
                                Text(
                                    text = account.platform.displayName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextPrimary
                                )
                            }

                            Switch(
                                checked = account.isEnabled,
                                onCheckedChange = { onTogglePlatform(account.platform) }
                            )
                        }

                        // Plain-English explanation prompt for the user
                        Text(
                            text = account.platform.onboardingPrompt,
                            fontSize = 13.sp,
                            color = SunriseTextSecondary,
                            lineHeight = 18.sp
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFAF8F5))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (account.isEnabled) Color(0xFF00BFA5) else Color(0xFF9EA5B0),
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = if (account.isEnabled) "Active Account: ${account.accountHandle}" else "Feed Paused",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SunriseTextPrimary
                                    )
                                    Text(
                                        text = "${account.syncedEventCount} events ready · ${account.lastSyncedLabel}",
                                        fontSize = 11.sp,
                                        color = SunriseTextSecondary
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onOpenLoginPrompt(account.platform) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = brandColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = account.platform.loginButtonLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DevicesFold,
                                contentDescription = null,
                                tint = SunriseCoral
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "2. Foldable Dual-Pane, Tablet & Googlebook Display Scaling",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                        }

                        Text(
                            text = "Sunrise automatically adapts to Android Foldables (dual-pane split view), Tablets, and Googlebook laptops. You can also lock a preferred view mode or adjust UI scale below:",
                            fontSize = 12.sp,
                            color = SunriseTextSecondary
                        )

                        Text(
                            text = "Window Layout Posture",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextSecondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LayoutOverrideMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = selectedLayoutOverride == mode,
                                    onClick = { onSelectLayoutOverride(mode) },
                                    label = { Text(mode.label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text(
                            text = "Display & Typography Scale",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextSecondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UiScalePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedScale == preset,
                                    onClick = { onSelectScale(preset) },
                                    label = { Text(preset.label, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Launch Bar
        Surface(
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onFinishOnboarding) {
                    Text("Skip for Now", color = SunriseTextSecondary)
                }

                Button(
                    onClick = onFinishOnboarding,
                    colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("complete_onboarding_button")
                ) {
                    Text(
                        text = "Continue to Sunrise Calendar",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlatformLoginPromptDialog(
    platform: IntegrationPlatform,
    currentHandle: String,
    onDismiss: () -> Unit,
    onConfirmLogin: (IntegrationPlatform, String) -> Unit
) {
    var handleInput by remember(platform) { mutableStateOf(currentHandle) }
    var passwordInput by remember(platform) { mutableStateOf("••••••••••••") }
    val brandColor = Color(platform.brandColorHex)

    val quickSuggestions = when (platform) {
        IntegrationPlatform.GOOGLE_CALENDAR -> listOf("ivy.chen@gmail.com", "team@sunrise.studio")
        IntegrationPlatform.FACEBOOK -> listOf("fb.com/ivy.sunrise", "fb.com/bayarea.events")
        IntegrationPlatform.THREADS -> listOf("@ivy.designs", "@sunrise.calendar", "@motion.craft")
        IntegrationPlatform.BIRTHDAYS -> listOf("Google Contacts & Facebook Birthdays")
        IntegrationPlatform.TASKS -> listOf("Google Tasks · Personal & Work")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Branded Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brandColor)
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONNECT TO ${platform.badgeLabel.uppercase()}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = platform.loginButtonLabel,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Easy-to-understand explanation prompt
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(brandColor.copy(alpha = 0.08f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = brandColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = platform.onboardingPrompt,
                            fontSize = 12.sp,
                            color = SunriseTextPrimary,
                            lineHeight = 17.sp
                        )
                    }

                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text(platform.inputLabel) },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = brandColor)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password / OAuth App Token") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = brandColor)
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Quick-fill account:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickSuggestions.forEach { suggestion ->
                            FilterChip(
                                selected = handleInput == suggestion,
                                onClick = { handleInput = suggestion },
                                label = { Text(suggestion, fontSize = 11.sp) }
                            )
                        }
                    }

                    HorizontalDivider(color = SunriseDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onConfirmLogin(platform, handleInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = brandColor)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign In & Sync")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplayScalingAndFoldableDialog(
    selectedScale: UiScalePreset,
    selectedLayoutOverride: LayoutOverrideMode,
    detectedModeLabel: String,
    onSelectScale: (UiScalePreset) -> Unit,
    onSelectLayoutOverride: (LayoutOverrideMode) -> Unit,
    onOpenSocialOnboarding: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LaptopChromebook,
                            contentDescription = null,
                            tint = SunriseCoral
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Display Scaling & Foldable Mode",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = "Active layout: $detectedModeLabel",
                                fontSize = 11.sp,
                                color = SunriseCoral
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Text(
                    text = "Form Factor & Dual-Pane Posture",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LayoutOverrideMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedLayoutOverride == mode,
                            onClick = { onSelectLayoutOverride(mode) },
                            label = { Text(mode.label, fontSize = 11.sp) }
                        )
                    }
                }

                Text(
                    text = "Display Scale (Foldables, Tablets & Googlebook)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UiScalePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedScale == preset,
                            onClick = { onSelectScale(preset) },
                            label = { Text(preset.label, fontSize = 11.sp) }
                        )
                    }
                }

                HorizontalDivider(color = SunriseDivider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = {
                        onDismiss()
                        onOpenSocialOnboarding()
                    }) {
                        Text("Social Sign-In Wizard", fontSize = 12.sp)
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
