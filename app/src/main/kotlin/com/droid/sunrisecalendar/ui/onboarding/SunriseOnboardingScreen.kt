package com.droid.sunrisecalendar.ui.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DevicesFold
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LaptopChromebook
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.droid.sunrisecalendar.data.SunriseAuthSecurityService
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.OnboardingStep
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import com.droid.sunrisecalendar.ui.theme.SunriseAmber
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.views.PlatformBadgePill
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseSplashScreen(
    today: LocalDate,
    weather: DailyWeather,
    onEnterApp: () -> Unit
) {
    var hasStartedAnimation by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        hasStartedAnimation = true
    }
    val sunGlowScale by animateFloatAsState(
        targetValue = if (hasStartedAnimation) 1.06f else 0.90f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "sun_glow_scale"
    )
    val sunRiseOffsetDp by animateFloatAsState(
        targetValue = if (hasStartedAnimation) -4f else 10f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "sun_rise_offset"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1F162B),
                        Color(0xFF8C2D38),
                        SunriseCoral,
                        SunriseAmber
                    )
                )
            )
            .testTag("sunrise_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Animated Sunrise Crest & Horizon Disc
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(150.dp)
            ) {
                // Outer Dawn Aura
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(sunGlowScale)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                // Middle Golden Ray Ring
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .scale(sunGlowScale)
                        .clip(CircleShape)
                        .background(SunriseAmber.copy(alpha = 0.35f))
                )
                // Rising Sun Core
                Surface(
                    color = Color.White,
                    shape = CircleShape,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .size(84.dp)
                        .offset(y = sunRiseOffsetDp.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = "Sunrise Crest",
                            tint = SunriseCoral,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }
                // Horizon Ribbon
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.78f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.85f))
                )
            }

            Text(
                text = "EVERY MORNING STARTS WITH",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White.copy(alpha = 0.88f),
                letterSpacing = 2.sp
            )

            Text(
                text = "Sunrise Remix",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Your unified daily, weekly, monthly & agenda companion with Google Calendar & Tasks, Microsoft Outlook 365, Facebook Events, Threads, Passkeys, 2FA QR security, iCal (.ics) & live OpenWeather.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.94f),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            // Morning Weather & Date Pill
            Surface(
                color = Color.Black.copy(alpha = 0.24f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = today.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)).uppercase(Locale.US),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(text = "•", color = SunriseAmber, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${weather.locationName} · ${weather.summary}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Google · Microsoft · Facebook · Threads SSO",
                    "Passkey & 2FA QR Security",
                    "Live OpenWeather & iCal (.ics)"
                ).forEach { badge ->
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onEnterApp,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = SunriseCoral
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(50.dp)
                    .testTag("splash_enter_button")
            ) {
                Text(
                    text = "Enter Sunrise Remix",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseOnboardingScreen(
    currentStep: OnboardingStep,
    userProfile: SunriseUserProfile,
    accounts: List<PlatformAccount>,
    selectedScale: UiScalePreset,
    selectedLayoutOverride: LayoutOverrideMode,
    widgetCustomization: WidgetCustomizationConfig,
    appCustomization: AppCustomizationConfig,
    twoFactorAuthState: TwoFactorAuthState = TwoFactorAuthState(),
    onSelectStep: (OnboardingStep) -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onLoginWithCredentials: (String, String, String, String) -> Unit,
    onOpenSsoPrompt: (SsoProvider) -> Unit,
    onSignInWithPasskey: (SsoProvider) -> Unit = {},
    onGenerateTwoFactorQr: () -> Unit = {},
    onVerifyTwoFactorCode: (String) -> Unit = {},
    onOpenLoginPrompt: (IntegrationPlatform) -> Unit,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onSelectScale: (UiScalePreset) -> Unit,
    onSelectLayoutOverride: (LayoutOverrideMode) -> Unit,
    onSelectWidgetViewMode: (WidgetViewMode) -> Unit,
    onSelectWidgetTheme: (WidgetThemeStyle) -> Unit,
    onToggleWidgetWeather: () -> Unit,
    onToggleWidgetBadges: () -> Unit,
    onSelectAppAccent: (AppThemeAccent) -> Unit,
    onToggleUseCelsius: () -> Unit,
    onToggleStartWeekOnMonday: () -> Unit,
    onReplaySplashIntro: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF8F5))
            .testTag("onboarding_screen")
    ) {
        // Warm Sunrise Hero Welcome Banner + Step Selector
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(appCustomization.themeAccent.primaryHex),
                            Color(appCustomization.themeAccent.secondaryHex)
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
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
                                text = "SUNRISE REMIX ONBOARDING & SETUP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White.copy(alpha = 0.9f),
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = currentStep.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    TextButton(onClick = onReplaySplashIntro) {
                        Text(
                            text = "Replay Intro",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = currentStep.subtitle,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.95f),
                    lineHeight = 17.sp
                )

                // Interactive 3-Step Onboarding Tab Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnboardingStep.entries.forEach { step ->
                        val isSelected = step == currentStep
                        Surface(
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectStep(step) }
                                .testTag("onboarding_step_${step.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "STEP ${step.stepNumber}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) SunriseCoral else Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = when (step) {
                                        OnboardingStep.ACCOUNT_LOGIN -> "Login & SSO"
                                        OnboardingStep.SOCIAL_INTEGRATIONS -> "Social Feeds"
                                        OnboardingStep.SETUP_CUSTOMIZATION -> "App & Widget"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) SunriseTextPrimary else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Onboarding Step Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (currentStep) {
                OnboardingStep.ACCOUNT_LOGIN -> OnboardingAccountAndSsoPage(
                    userProfile = userProfile,
                    twoFactorAuthState = twoFactorAuthState,
                    onLoginWithCredentials = onLoginWithCredentials,
                    onOpenSsoPrompt = onOpenSsoPrompt,
                    onSignInWithPasskey = onSignInWithPasskey,
                    onGenerateTwoFactorQr = onGenerateTwoFactorQr,
                    onVerifyTwoFactorCode = onVerifyTwoFactorCode,
                    onContinueToSocials = { onSelectStep(OnboardingStep.SOCIAL_INTEGRATIONS) }
                )
                OnboardingStep.SOCIAL_INTEGRATIONS -> OnboardingSocialFeedsPage(
                    accounts = accounts,
                    userProfile = userProfile,
                    onOpenLoginPrompt = onOpenLoginPrompt,
                    onTogglePlatform = onTogglePlatform,
                    onOpenSsoPrompt = onOpenSsoPrompt
                )
                OnboardingStep.SETUP_CUSTOMIZATION -> OnboardingCustomizationSetupPage(
                    selectedScale = selectedScale,
                    selectedLayoutOverride = selectedLayoutOverride,
                    widgetCustomization = widgetCustomization,
                    appCustomization = appCustomization,
                    onSelectScale = onSelectScale,
                    onSelectLayoutOverride = onSelectLayoutOverride,
                    onSelectWidgetViewMode = onSelectWidgetViewMode,
                    onSelectWidgetTheme = onSelectWidgetTheme,
                    onToggleWidgetWeather = onToggleWidgetWeather,
                    onToggleWidgetBadges = onToggleWidgetBadges,
                    onSelectAppAccent = onSelectAppAccent,
                    onToggleUseCelsius = onToggleUseCelsius,
                    onToggleStartWeekOnMonday = onToggleStartWeekOnMonday
                )
            }
        }

        // Sticky Bottom Navigation & Launch Bar
        Surface(
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (currentStep != OnboardingStep.ACCOUNT_LOGIN) {
                        OutlinedButton(onClick = onPreviousStep) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back", fontSize = 12.sp)
                        }
                    } else {
                        TextButton(onClick = onFinishOnboarding) {
                            Text("Skip Setup", color = SunriseTextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentStep != OnboardingStep.SETUP_CUSTOMIZATION) {
                        OutlinedButton(
                            onClick = onNextStep,
                            modifier = Modifier.testTag("next_onboarding_step_button")
                        ) {
                            Text("Next Step", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    Button(
                        onClick = onFinishOnboarding,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(appCustomization.themeAccent.primaryHex)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("complete_onboarding_button")
                    ) {
                        Text(
                            text = "Continue to Sunrise Remix",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingAccountAndSsoPage(
    userProfile: SunriseUserProfile,
    twoFactorAuthState: TwoFactorAuthState,
    onLoginWithCredentials: (String, String, String, String) -> Unit,
    onOpenSsoPrompt: (SsoProvider) -> Unit,
    onSignInWithPasskey: (SsoProvider) -> Unit,
    onGenerateTwoFactorQr: () -> Unit,
    onVerifyTwoFactorCode: (String) -> Unit,
    onContinueToSocials: () -> Unit
) {
    var isCreateAccountMode by remember { mutableStateOf(false) }
    var username by remember(userProfile.username) { mutableStateOf(userProfile.username) }
    var displayName by remember(userProfile.displayName) { mutableStateOf(userProfile.displayName) }
    var email by remember(userProfile.email) { mutableStateOf(userProfile.email) }
    var password by remember { mutableStateOf("sunrise•2026") }
    var passwordVisible by remember { mutableStateOf(false) }
    var totpCodeInput by remember { mutableStateOf("482910") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_login_page"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Account Banner if already logged in
        if (userProfile.isLoggedIn) {
            item {
                Surface(
                    color = Color(0xFFE6F9F5),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF00BFA5),
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Signed in as ${userProfile.displayName} (@${userProfile.username})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextPrimary
                                )
                                Text(
                                    text = "${userProfile.email} · Auth: ${userProfile.authMethod.label}",
                                    fontSize = 11.sp,
                                    color = SunriseTextSecondary
                                )
                            }
                        }
                        TextButton(onClick = onContinueToSocials) {
                            Text("Next →", fontWeight = FontWeight.Bold, color = Color(0xFF00897B))
                        }
                    }
                }
            }
        }

        // Card 1: Username & Password Login / Account Creation
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = SunriseCoral
                            )
                            Column {
                                Text(
                                    text = if (isCreateAccountMode) "Create Sunrise Remix Account" else "Sunrise Remix Username & Password Sign-In",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextPrimary
                                )
                                Text(
                                    text = "Back up your calendar preferences, widget layouts, Passkeys & cloud sync",
                                    fontSize = 11.sp,
                                    color = SunriseTextSecondary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isCreateAccountMode,
                            onClick = { isCreateAccountMode = false },
                            label = { Text("Sign In", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = isCreateAccountMode,
                            onClick = { isCreateAccountMode = true },
                            label = { Text("Create New Account", fontSize = 12.sp) }
                        )
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = SunriseCoral) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_username_input")
                    )

                    if (isCreateAccountMode) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null, tint = SunriseCoral) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = SunriseCoral) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SunriseCoral) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_password_input")
                    )

                    Button(
                        onClick = {
                            onLoginWithCredentials(username, displayName, email, password)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_credentials_button")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCreateAccountMode) "Create Sunrise Remix Account & Sign In" else "Sign In with Username & Password",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Card 2: Single Sign-On (SSO) & Passkey Support for Google, Microsoft, Facebook & Threads
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF4285F4)
                        )
                        Column {
                            Text(
                                text = "Single Sign-On (SSO) & Passkey Login",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = "Sign in with Google Login API, Microsoft Outlook 365, Facebook Login API, or Threads SSO — with FIDO2 Passkey support for every provider.",
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                        }
                    }

                    SsoProvider.entries.forEach { provider ->
                        val brandColor = Color(provider.brandColorHex)
                        val isConnected = provider in userProfile.connectedSsoProviders
                        val hasPasskey = provider in userProfile.passkeyEnabledProviders
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = brandColor.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, brandColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable { onOpenSsoPrompt(provider) }
                                .testTag("sso_button_${provider.name}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            color = brandColor,
                                            shape = CircleShape,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = provider.providerName.first().toString(),
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = provider.buttonLabel,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SunriseTextPrimary
                                            )
                                            Text(
                                                text = if (isConnected) {
                                                    "Connected via ${provider.providerName} API · ${provider.defaultAccountHandle}"
                                                } else {
                                                    "OAuth Login API + Passkey sync for ${provider.linkedPlatform.displayName}"
                                                },
                                                fontSize = 11.sp,
                                                color = if (isConnected) Color(0xFF00897B) else SunriseTextSecondary
                                            )
                                        }
                                    }

                                    Surface(
                                        color = if (isConnected) Color(0xFF00BFA5) else brandColor,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (isConnected) "SSO Active ✓" else "SSO Sign-In",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (hasPasskey) "Passkey Active (FIDO2/WebAuthn) ✓" else "Passkey Ready for ${provider.providerName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasPasskey) Color(0xFF00897B) else SunriseTextSecondary
                                    )
                                    OutlinedButton(
                                        onClick = { onSignInWithPasskey(provider) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("sso_passkey_button_${provider.name}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = null,
                                            tint = brandColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (hasPasskey) "Sign In with Passkey ✓" else "Passkey Login & Sync",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = brandColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 3: 2-Step Verification (2FA) with QR Code
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = SunriseCoral
                        )
                        Column {
                            Text(
                                text = "2-Step Login Security (2FA QR Code)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = "Scan the authenticator QR Code and verify a 6-digit TOTP code to protect your Sunrise Remix account.",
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
                            sizeDp = 92.dp,
                            modifier = Modifier.testTag("onboarding_2fa_qr_canvas")
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Secret: ${twoFactorAuthState.secretKeyBase32}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = if (twoFactorAuthState.isVerified) {
                                    "2-Step Login Verified ✓ (Code ${twoFactorAuthState.lastVerifiedCode})"
                                } else {
                                    "Scan QR in Google/Microsoft Authenticator"
                                },
                                fontSize = 11.sp,
                                color = if (twoFactorAuthState.isVerified) Color(0xFF00897B) else SunriseTextSecondary
                            )
                            OutlinedButton(
                                onClick = onGenerateTwoFactorQr,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("onboarding_generate_2fa_qr_button")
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
                            label = { Text("6-Digit 2FA Code") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_2fa_code_input")
                        )
                        Button(
                            onClick = { onVerifyTwoFactorCode(totpCodeInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                            modifier = Modifier.testTag("onboarding_verify_2fa_button")
                        ) {
                            Text("Verify 2FA", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingSocialFeedsPage(
    accounts: List<PlatformAccount>,
    userProfile: SunriseUserProfile,
    onOpenLoginPrompt: (IntegrationPlatform) -> Unit,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onOpenSsoPrompt: (SsoProvider) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_socials_page"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "2. Connect Social Media & Calendar Feeds",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SunriseTextPrimary
            )
            Text(
                text = "Tap any platform below to log in, link via SSO, or toggle which feeds appear in your calendar and Sunrise widget.",
                fontSize = 12.sp,
                color = SunriseTextSecondary
            )
        }

        // Quick SSO strip at top of Social Feeds page
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SsoProvider.entries.forEach { provider ->
                    val connected = provider in userProfile.connectedSsoProviders
                    OutlinedButton(
                        onClick = { onOpenSsoPrompt(provider) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (connected) "${provider.providerName} SSO ✓" else "${provider.providerName} SSO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(provider.brandColorHex)
                        )
                    }
                }
            }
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingCustomizationSetupPage(
    selectedScale: UiScalePreset,
    selectedLayoutOverride: LayoutOverrideMode,
    widgetCustomization: WidgetCustomizationConfig,
    appCustomization: AppCustomizationConfig,
    onSelectScale: (UiScalePreset) -> Unit,
    onSelectLayoutOverride: (LayoutOverrideMode) -> Unit,
    onSelectWidgetViewMode: (WidgetViewMode) -> Unit,
    onSelectWidgetTheme: (WidgetThemeStyle) -> Unit,
    onToggleWidgetWeather: () -> Unit,
    onToggleWidgetBadges: () -> Unit,
    onSelectAppAccent: (AppThemeAccent) -> Unit,
    onToggleUseCelsius: () -> Unit,
    onToggleStartWeekOnMonday: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_setup_page"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card 1: Widget View Modes (Agenda, Day, Week, Month) & Widget Customizations
        item {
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
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = SunriseCoral
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sunrise Home Screen Widget Views & Styling",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                    }

                    Text(
                        text = "Choose which calendar view your Sunrise widget displays on your home screen (Agenda, Daily, Weekly, or Monthly) and customize its theme:",
                        fontSize = 12.sp,
                        color = SunriseTextSecondary
                    )

                    Text(
                        text = "Widget Active View Mode",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetViewMode.entries.forEach { mode ->
                            FilterChip(
                                selected = widgetCustomization.widgetViewMode == mode,
                                onClick = { onSelectWidgetViewMode(mode) },
                                label = { Text(mode.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text(
                        text = "Widget Theme & Surface Style",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetThemeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = widgetCustomization.themeStyle == style,
                                onClick = { onSelectWidgetTheme(style) },
                                label = { Text(style.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Weather Forecast in Widget Header", fontSize = 13.sp, color = SunriseTextPrimary)
                        Switch(checked = widgetCustomization.showWeather, onCheckedChange = { onToggleWidgetWeather() })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Social Platform Badges in Widget", fontSize = 13.sp, color = SunriseTextPrimary)
                        Switch(checked = widgetCustomization.showSocialBadges, onCheckedChange = { onToggleWidgetBadges() })
                    }
                }
            }
        }

        // Card 2: App Theme & Calendar Preferences
        item {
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
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = SunriseCoral
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "App Theme & Calendar Customizations",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                    }

                    Text(
                        text = "App Brand Accent Color",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeAccent.entries.forEach { accent ->
                            FilterChip(
                                selected = appCustomization.themeAccent == accent,
                                onClick = { onSelectAppAccent(accent) },
                                label = { Text(accent.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Use Celsius (°C) for Weather Forecast", fontSize = 13.sp, color = SunriseTextPrimary)
                        Switch(checked = appCustomization.useCelsius, onCheckedChange = { onToggleUseCelsius() })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Start Calendar Week on Monday", fontSize = 13.sp, color = SunriseTextPrimary)
                        Switch(checked = appCustomization.startWeekOnMonday, onCheckedChange = { onToggleStartWeekOnMonday() })
                    }
                }
            }
        }

        // Card 3: Foldable Dual-Pane, Tablet & Googlebook Display Scaling
        item {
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
                            text = "Foldable Dual-Pane, Tablet & Googlebook Display Scaling",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                    }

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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SsoSignOnDialog(
    provider: SsoProvider,
    activeSession: SocialAuthSessionRecord? = null,
    onDismiss: () -> Unit,
    onConfirmSso: (SsoProvider, String) -> Unit,
    onConfirmPasskeySso: (SsoProvider, String) -> Unit = { p, h -> onConfirmSso(p, h) },
    onDisconnectSso: (SsoProvider) -> Unit = {},
    onLaunchRealOAuthLogin: (SsoProvider, String) -> Unit = { _, _ -> }
) {
    var ssoHandle by remember(provider, activeSession) {
        mutableStateOf(activeSession?.accountHandle ?: provider.defaultAccountHandle)
    }
    var ssoPassword by remember(provider) { mutableStateOf("sunrise-oauth-2026") }
    var showPassword by remember { mutableStateOf(false) }
    val brandColor = Color(provider.brandColorHex)
    val apiEndpointName = when (provider) {
        SsoProvider.GOOGLE -> "Google Login API (accounts.google.com/o/oauth2/v2/auth)"
        SsoProvider.MICROSOFT -> "Microsoft Identity Platform (login.microsoftonline.com)"
        SsoProvider.FACEBOOK -> "Facebook Login API (graph.facebook.com/v19.0/oauth)"
        SsoProvider.THREADS -> "Threads / Instagram OAuth API (threads.net/oauth/authorize)"
    }
    val quickAccounts = when (provider) {
        SsoProvider.GOOGLE -> listOf("ivy.chen@gmail.com", "alex.rivera@gmail.com")
        SsoProvider.MICROSOFT -> listOf("ivy.chen@outlook.com", "alex.rivera@outlook.com")
        SsoProvider.FACEBOOK -> listOf("fb.com/ivy.sunrise", "fb.com/alex.rivera")
        SsoProvider.THREADS -> listOf("@ivy.designs", "@sunrise.remix", "@alex.creates")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sso_dialog_${provider.name}")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                                text = "SINGLE SIGN-ON (SSO) & PASSKEY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = provider.buttonLabel,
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeSession != null && activeSession.isConnected) {
                        Surface(
                            color = Color(0xFFE6F9F5),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Active Session: ${activeSession.accountHandle}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00796B)
                                    )
                                    Text(
                                        text = "${activeSession.authModeLabel} · ${activeSession.authenticatedAtLabel}",
                                        fontSize = 10.sp,
                                        color = SunriseTextSecondary
                                    )
                                }
                                TextButton(
                                    onClick = { onDisconnectSso(provider) },
                                    modifier = Modifier.testTag("disconnect_sso_button_${provider.name}")
                                ) {
                                    Text("Sign Out", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                                }
                            }
                        }
                    }

                    Text(
                        text = "Authorize Sunrise Remix via $apiEndpointName and automatically sync ${provider.linkedPlatform.displayName}.",
                        fontSize = 12.sp,
                        color = SunriseTextSecondary,
                        lineHeight = 17.sp
                    )

                    OutlinedTextField(
                        value = ssoHandle,
                        onValueChange = { ssoHandle = it },
                        label = { Text("${provider.providerName} Account / Handle") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = brandColor) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sso_handle_input_${provider.name}")
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickAccounts.forEach { sample ->
                            FilterChip(
                                selected = ssoHandle == sample,
                                onClick = { ssoHandle = sample },
                                label = { Text(sample, fontSize = 10.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ssoPassword,
                        onValueChange = { ssoPassword = it },
                        label = { Text("${provider.providerName} Password / OAuth Token") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = brandColor) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { onLaunchRealOAuthLogin(provider, ssoHandle) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("launch_real_oauth_button_${provider.name}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            tint = brandColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open Live ${provider.providerName} Login Page (${provider.realLoginPageUrl.substringAfter("https://").substringBefore("/")})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = brandColor
                        )
                    }

                    OutlinedButton(
                        onClick = { onConfirmPasskeySso(provider, ssoHandle) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_sso_passkey_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = brandColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sign In & Sync with Passkey (${provider.providerName})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = brandColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onConfirmSso(provider, ssoHandle) },
                            colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                            modifier = Modifier.testTag("confirm_sso_button")
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Authorize ${provider.providerName} SSO")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QrCodeCanvasView(
    payload: String,
    sizeDp: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    val matrix = remember(payload) {
        SunriseAuthSecurityService.generateQrMatrixForPayload(payload = payload, gridSize = 21)
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .size(sizeDp)
            .border(1.dp, SunriseDivider, RoundedCornerShape(10.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val grid = matrix.size.coerceAtLeast(1)
            val cellWidth = size.width / grid
            val cellHeight = size.height / grid
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF1E222A),
                            topLeft = Offset(c * cellWidth, r * cellHeight),
                            size = Size(cellWidth + 0.5f, cellHeight + 0.5f)
                        )
                    }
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
        IntegrationPlatform.MICROSOFT -> listOf("ivy.chen@outlook.com", "team@sunrise.onmicrosoft.com")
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
    appCustomization: AppCustomizationConfig,
    detectedModeLabel: String,
    onSelectScale: (UiScalePreset) -> Unit,
    onSelectLayoutOverride: (LayoutOverrideMode) -> Unit,
    onSelectAppAccent: (AppThemeAccent) -> Unit,
    onToggleUseCelsius: () -> Unit,
    onToggleStartWeekOnMonday: () -> Unit,
    onOpenSocialOnboarding: () -> Unit,
    onReplaySplashIntro: () -> Unit,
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                text = "Display, Theme & Foldable Settings",
                                fontSize = 16.sp,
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
                            label = { Text(mode.label, fontSize = 10.sp) }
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
                            label = { Text(preset.label, fontSize = 10.sp) }
                        )
                    }
                }

                Text(
                    text = "App Theme Accent",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppThemeAccent.entries.forEach { accent ->
                        FilterChip(
                            selected = appCustomization.themeAccent == accent,
                            onClick = { onSelectAppAccent(accent) },
                            label = { Text(accent.label, fontSize = 10.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Celsius (°C)", fontSize = 12.sp, color = SunriseTextPrimary)
                    Switch(checked = appCustomization.useCelsius, onCheckedChange = { onToggleUseCelsius() })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Start Week on Monday", fontSize = 12.sp, color = SunriseTextPrimary)
                    Switch(checked = appCustomization.startWeekOnMonday, onCheckedChange = { onToggleStartWeekOnMonday() })
                }

                HorizontalDivider(color = SunriseDivider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenSocialOnboarding()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Onboarding & SSO", fontSize = 11.sp)
                        }
                        TextButton(
                            onClick = {
                                onDismiss()
                                onReplaySplashIntro()
                            }
                        ) {
                            Text("Splash Intro", fontSize = 11.sp)
                        }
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
