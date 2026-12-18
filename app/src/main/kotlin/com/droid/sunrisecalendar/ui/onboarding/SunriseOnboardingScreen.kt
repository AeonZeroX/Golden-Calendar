package com.droid.sunrisecalendar.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.core.content.ContextCompat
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DevicesFold
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LaptopChromebook
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.droid.sunrisecalendar.data.MicrosoftDeviceCodeChallenge
import com.droid.sunrisecalendar.data.PasskeyCredentialManagerService
import com.droid.sunrisecalendar.data.PasskeyProviderSystem
import com.droid.sunrisecalendar.data.RealOAuthLoginService
import com.droid.sunrisecalendar.data.SocialSsoPlumbingService
import com.droid.sunrisecalendar.data.SunriseAuthSecurityService
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.DeviceCalendarInfo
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
                            contentDescription = "Golden Calendar Crest",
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
                text = "Golden Calendar",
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
                    text = "Enter Golden Calendar",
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
    deviceCalendars: List<DeviceCalendarInfo> = emptyList(),
    socialAuthSessions: List<SocialAuthSessionRecord> = emptyList(),
    onSelectStep: (OnboardingStep) -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onLoginWithCredentials: (String, String, String, String) -> Unit,
    onOpenSsoPrompt: (SsoProvider) -> Unit,
    onPushLoginToBrowser: (SsoProvider, String) -> Unit = { _, _ -> },
    onLinkAllMetaSocials: (String, SsoProvider) -> Unit = { _, _ -> },
    onSignInWithPasskey: (SsoProvider) -> Unit = {},
    onCreateSystemPasskey: (PasskeyProviderSystem) -> Unit = {},
    onSignInSystemPasskey: (PasskeyProviderSystem) -> Unit = {},
    onGenerateTwoFactorQr: () -> Unit = {},
    onVerifyTwoFactorCode: (String) -> Unit = {},
    onOpenLoginPrompt: (IntegrationPlatform) -> Unit,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onSelectScale: (UiScalePreset) -> Unit,
    onChangeScaleFactor: (Float) -> Unit = { onSelectScale(UiScalePreset.nearestTo(it)) },
    onSelectLayoutOverride: (LayoutOverrideMode) -> Unit,
    onSelectWidgetViewMode: (WidgetViewMode) -> Unit,
    onSelectWidgetTheme: (WidgetThemeStyle) -> Unit,
    onToggleWidgetWeather: () -> Unit,
    onToggleWidgetBadges: () -> Unit,
    onSelectAppAccent: (AppThemeAccent) -> Unit,
    onToggleUseCelsius: () -> Unit,
    onToggleStartWeekOnMonday: () -> Unit,
    onSyncDeviceCalendars: () -> Unit = {},
    onSyncDeviceContacts: () -> Unit = {},
    syncedOutlookContactsCount: Int = 0,
    onToggleDeviceCalendar: (Long) -> Unit = {},
    onSelectDefaultReminderMinutes: (Int) -> Unit = {},
    onLinkContactsBirthdays: () -> Unit = {},
    onDeclineContactsBirthdays: () -> Unit = {},
    birthdayEventsCount: Int = 0,
    holidayEventsCount: Int = 0,
    onToggleShowNationalHolidays: () -> Unit = {},
    onSelectHolidayCountry: (String) -> Unit = {},
    onReplaySplashIntro: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val context = LocalContext.current
    var hasCalendarPermission by remember {
        mutableStateOf(
            runCatching {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                    PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        )
    }
    var hasContactsPermission by remember {
        mutableStateOf(
            runCatching {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                    PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        )
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                true
            } else {
                runCatching {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false)
            }
        )
    }

    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.READ_CALENDAR] == true
        hasCalendarPermission = granted
        if (granted) {
            onSyncDeviceCalendars()
        }
    }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (granted) {
            onSyncDeviceContacts()
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    // "Link your Contacts app?" → READ_CONTACTS → import every Google / Apple contact birthday
    val birthdayContactsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (granted) onLinkContactsBirthdays() else onDeclineContactsBirthdays()
    }
    val requestLinkContactsBirthdays: () -> Unit = {
        if (hasContactsPermission) {
            onLinkContactsBirthdays()
        } else {
            runCatching { birthdayContactsLauncher.launch(Manifest.permission.READ_CONTACTS) }
        }
    }
    var contactsPromptDismissed by remember { mutableStateOf(false) }
    if (currentStep == OnboardingStep.SOCIAL_INTEGRATIONS &&
        !appCustomization.contactsBirthdayPromptAnswered &&
        !contactsPromptDismissed
    ) {
        com.droid.sunrisecalendar.ui.sheets.ContactsBirthdayLinkPromptDialog(
            onLinkContacts = {
                contactsPromptDismissed = true
                requestLinkContactsBirthdays()
            },
            onNotNow = {
                contactsPromptDismissed = true
                onDeclineContactsBirthdays()
            }
        )
    }

    val requestOrSyncDeviceCalendars: () -> Unit = {
        if (hasCalendarPermission) {
            onSyncDeviceCalendars()
        } else {
            runCatching {
                calendarPermLauncher.launch(
                    arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                )
            }
        }
    }

    val requestOrSyncDeviceContacts: () -> Unit = {
        if (hasContactsPermission) {
            onSyncDeviceContacts()
        } else {
            runCatching {
                contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            runCatching {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            hasNotificationPermission = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
            .testTag("onboarding_screen")
    ) {
        // Clean Google Calendar / Outlook Header & Progress Steps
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
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = Color(appCustomization.themeAccent.primaryHex),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "GOLDEN CALENDAR · QUICK SETUP",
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

                    TextButton(onClick = onFinishOnboarding) {
                        Text(
                            text = "Skip",
                            color = Color.White,
                            fontSize = 12.sp,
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

                // Clean 3-Step Setup Bar: 1. Accounts -> 2. Access -> 3. Calendars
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
                                        OnboardingStep.ACCOUNT_LOGIN -> "Accounts"
                                        OnboardingStep.SOCIAL_INTEGRATIONS -> "Permissions"
                                        OnboardingStep.SETUP_CUSTOMIZATION -> "Calendars"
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

        // Active Step Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (currentStep) {
                OnboardingStep.ACCOUNT_LOGIN -> OnboardingWelcomeAndAccountsPage(
                    userProfile = userProfile,
                    socialAuthSessions = socialAuthSessions,
                    hasCalendarPermission = hasCalendarPermission,
                    deviceCalendarsCount = deviceCalendars.size,
                    onRequestOrSyncDeviceCalendars = requestOrSyncDeviceCalendars,
                    onOpenSsoPrompt = onOpenSsoPrompt,
                    onPushLoginToBrowser = onPushLoginToBrowser,
                    onLinkAllMetaSocials = onLinkAllMetaSocials,
                    onCreateSystemPasskey = onCreateSystemPasskey,
                    onSignInSystemPasskey = onSignInSystemPasskey,
                    onContinueNext = onNextStep
                )
                OnboardingStep.SOCIAL_INTEGRATIONS -> OnboardingPermissionsAndRemindersPage(
                    hasCalendarPermission = hasCalendarPermission,
                    hasContactsPermission = hasContactsPermission,
                    hasNotificationPermission = hasNotificationPermission,
                    deviceCalendarsCount = deviceCalendars.size,
                    syncedOutlookContactsCount = syncedOutlookContactsCount,
                    defaultReminderMinutes = appCustomization.defaultReminderMinutes,
                    onRequestCalendarPermission = requestOrSyncDeviceCalendars,
                    onRequestContactsPermission = requestOrSyncDeviceContacts,
                    onRequestNotificationPermission = requestNotifications,
                    onSelectDefaultReminderMinutes = onSelectDefaultReminderMinutes,
                    contactsBirthdaysLinked = appCustomization.contactsBirthdaysLinked,
                    birthdayEventsCount = birthdayEventsCount,
                    onLinkContactsBirthdays = requestLinkContactsBirthdays
                )
                OnboardingStep.SETUP_CUSTOMIZATION -> OnboardingChooseCalendarsPage(
                    accounts = accounts,
                    deviceCalendars = deviceCalendars,
                    startWeekOnMonday = appCustomization.startWeekOnMonday,
                    onTogglePlatform = onTogglePlatform,
                    onToggleDeviceCalendar = onToggleDeviceCalendar,
                    onRequestDeviceCalendars = requestOrSyncDeviceCalendars,
                    onToggleStartWeekOnMonday = onToggleStartWeekOnMonday,
                    showHolidays = appCustomization.showNationalHolidays,
                    holidayCountryCode = appCustomization.holidayCountryCode,
                    holidayEventsCount = holidayEventsCount,
                    onToggleShowNationalHolidays = onToggleShowNationalHolidays,
                    onSelectHolidayCountry = onSelectHolidayCountry
                )
            }
        }

        // Bottom Navigation Bar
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
                if (currentStep != OnboardingStep.ACCOUNT_LOGIN) {
                    OutlinedButton(onClick = onPreviousStep) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back", fontSize = 12.sp)
                    }
                } else {
                    TextButton(onClick = onFinishOnboarding) {
                        Text("Not now", color = SunriseTextSecondary, fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentStep != OnboardingStep.SETUP_CUSTOMIZATION) {
                        Button(
                            onClick = onNextStep,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(appCustomization.themeAccent.primaryHex)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("next_onboarding_step_button")
                        ) {
                            Text("Continue", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Button(
                            onClick = onFinishOnboarding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(appCustomization.themeAccent.primaryHex)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("complete_onboarding_button")
                        ) {
                            Text(
                                text = "Open Today's Schedule",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeAndAccountsPage(
    userProfile: SunriseUserProfile,
    socialAuthSessions: List<SocialAuthSessionRecord>,
    hasCalendarPermission: Boolean,
    deviceCalendarsCount: Int,
    onRequestOrSyncDeviceCalendars: () -> Unit,
    onOpenSsoPrompt: (SsoProvider) -> Unit,
    onPushLoginToBrowser: (SsoProvider, String) -> Unit = { _, _ -> },
    onLinkAllMetaSocials: (String, SsoProvider) -> Unit = { _, _ -> },
    onCreateSystemPasskey: (PasskeyProviderSystem) -> Unit = {},
    onSignInSystemPasskey: (PasskeyProviderSystem) -> Unit = {},
    onContinueNext: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_login_page"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card 1: Use Calendars Already on This Phone (Instant Zero-Key Setup like Google Calendar / Outlook)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = SunriseCoral.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = SunriseCoral,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Calendars Already on This Phone",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = if (hasCalendarPermission) {
                                    "Connected · ${if (deviceCalendarsCount > 0) "$deviceCalendarsCount calendar(s) found on device" else "Ready to sync device calendars"}"
                                } else {
                                    "Automatically pull Google, Outlook/Exchange & local calendars already signed in on Android."
                                },
                                fontSize = 12.sp,
                                color = if (hasCalendarPermission) Color(0xFF00897B) else SunriseTextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onRequestOrSyncDeviceCalendars,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasCalendarPermission) Color(0xFF00897B) else SunriseCoral
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_use_device_calendars_button")
                    ) {
                        Icon(
                            imageVector = if (hasCalendarPermission) Icons.Default.CheckCircle else Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasCalendarPermission) "Sync Phone Calendars ✓" else "Import Calendars from This Phone",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Card 2: Connect Cloud & Social Event Accounts
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Add Cloud & Event Accounts",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextPrimary
                    )
                    Text(
                        text = "Sign in to link cloud calendars, tasks, and Facebook / Instagram / Threads events. Tap any app to sign in in-app, or tap the browser icon to sign in via Chrome.",
                        fontSize = 12.sp,
                        color = SunriseTextSecondary
                    )

                    // Easy New-User Meta Social SSO Setup Summary & 1-Tap Quick Link
                    val isDarkOnboarding = com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme.current
                    val metaSummary = SocialSsoPlumbingService.metaSocialConnectionSummary(socialAuthSessions)
                    val allMetaConnected = SocialSsoPlumbingService.META_SOCIAL_PROVIDERS.all { p ->
                        p in userProfile.connectedSsoProviders || socialAuthSessions.any { it.provider == p && it.isConnected }
                    }
                    val metaTextTint = if (isDarkOnboarding) Color(0xFFD1C4E9) else Color(0xFF5E35B1)
                    Surface(
                        color = if (isDarkOnboarding) Color(0xFF281F40) else Color(0xFFF3EEFF),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .testTag("onboarding_meta_sso_summary_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "EASY SOCIAL SSO · FACEBOOK · INSTAGRAM · THREADS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = metaTextTint,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = metaSummary,
                                fontSize = 11.sp,
                                color = SunriseTextPrimary
                            )
                            if (!allMetaConnected) {
                                OutlinedButton(
                                    onClick = {
                                        val suggested = userProfile.username.ifBlank { userProfile.displayName }
                                        onLinkAllMetaSocials(suggested, SsoProvider.FACEBOOK)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_quick_link_meta_socials_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = metaTextTint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Quick Connect All 3 Social Apps (Meta SSO)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = metaTextTint
                                    )
                                }
                            }
                        }
                    }

                    var showOtherNonSocialLogins by remember { mutableStateOf(false) }

                    @Composable
                    fun SsoProviderRowItem(provider: SsoProvider) {
                        val brandColor = Color(provider.brandColorHex)
                        val session = socialAuthSessions.firstOrNull { it.provider == provider && it.isConnected }
                        val isConnected = session != null || provider in userProfile.connectedSsoProviders
                        val connectedAccount = session?.accountHandle.orEmpty()
                        val subtitle = when (provider) {
                            SsoProvider.GOOGLE -> "Google Calendar & Google Tasks"
                            SsoProvider.MICROSOFT -> "Microsoft 365 Outlook, Contacts, Teams & To Do"
                            SsoProvider.FACEBOOK -> "Facebook Events Calendar & Graph API"
                            SsoProvider.THREADS -> "Threads API SSO & creator calendar events"
                            SsoProvider.INSTAGRAM -> "Instagram API login & live event sync"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = brandColor.copy(alpha = 0.07f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, brandColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                .clickable { onOpenSsoPrompt(provider) }
                                .testTag("sso_button_${provider.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (provider == SsoProvider.INSTAGRAM) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = listOf(
                                                            Color(0xFFF58529),
                                                            Color(0xFFDD2A7B),
                                                            Color(0xFF8134AF),
                                                            Color(0xFF515BD4)
                                                        )
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .border(1.8.dp, Color.White, RoundedCornerShape(5.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .border(1.6.dp, Color.White, CircleShape)
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            color = brandColor,
                                            shape = CircleShape,
                                            modifier = Modifier.size(32.dp)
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
                                    }
                                    Column {
                                        Text(
                                            text = provider.buttonLabel,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = if (isConnected && connectedAccount.isNotBlank()) {
                                                "Connected · $connectedAccount"
                                            } else if (isConnected) {
                                                "Connected"
                                            } else {
                                                subtitle
                                            },
                                            fontSize = 11.sp,
                                            color = if (isConnected) Color(0xFF00897B) else SunriseTextSecondary
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!isConnected) {
                                        IconButton(
                                            onClick = { onPushLoginToBrowser(provider, connectedAccount) },
                                            modifier = Modifier
                                                .size(30.dp)
                                                .testTag("onboarding_browser_sso_${provider.name}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Open ${provider.providerName} in Browser",
                                                tint = brandColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = if (isConnected) Color(0xFF00BFA5) else brandColor,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (isConnected) "Added ✓" else "Add",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Primary Social Logins (Facebook, Instagram, Threads)
                    SsoProvider.socialProviders.forEach { provider ->
                        SsoProviderRowItem(provider)
                    }

                    // Collapsed Legacy / Non-Social SSO Logins (Google, Microsoft 365 — also available in Settings)
                    val nonSocialConnectedCount = SsoProvider.nonSocialLegacyProviders.count { p ->
                        p in userProfile.connectedSsoProviders || socialAuthSessions.any { it.provider == p && it.isConnected }
                    }
                    Surface(
                        color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { showOtherNonSocialLogins = !showOtherNonSocialLogins }
                            .testTag("onboarding_other_sso_toggle")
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
                                    text = "Other & Legacy SSO Logins (Google · Microsoft 365)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextPrimary
                                )
                                Text(
                                    text = if (nonSocialConnectedCount > 0) {
                                        "$nonSocialConnectedCount connected · Also available in Settings"
                                    } else {
                                        "Non-social cloud accounts · Tap to expand or manage in Settings"
                                    },
                                    fontSize = 10.sp,
                                    color = SunriseTextSecondary
                                )
                            }
                            Icon(
                                imageVector = if (showOtherNonSocialLogins) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showOtherNonSocialLogins) "Collapse other SSO logins" else "Expand other SSO logins",
                                tint = SunriseTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (showOtherNonSocialLogins) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_other_sso_content")
                        ) {
                            SsoProvider.nonSocialLegacyProviders.forEach { provider ->
                                SsoProviderRowItem(provider)
                            }
                        }
                    }

                    if (userProfile.connectedSsoProviders.isNotEmpty()) {
                        TextButton(
                            onClick = onContinueNext,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Continue to Permissions →", fontWeight = FontWeight.Bold, color = SunriseCoral)
                        }
                    }
                }
            }
        }

        item {
            val onboardingContext = LocalContext.current
            var selectedOnboardingPasskey by remember { mutableStateOf(PasskeyProviderSystem.GOOGLE_PASSKEY) }
            var showOnboardingPasskeySteps by remember { mutableStateOf(true) }
            val providerAccent = Color(selectedOnboardingPasskey.brandColorHex)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_passkey_setup_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
                ),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color(0xFF00897B).copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = Color(0xFF00897B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Passwordless Passkeys (First-Time Guide)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Works with Google Passkeys, 1Password, and Apple iCloud Keychain",
                                fontSize = 11.sp,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PasskeyProviderSystem.entries.forEach { system ->
                            FilterChip(
                                selected = selectedOnboardingPasskey == system,
                                onClick = { selectedOnboardingPasskey = system },
                                label = { Text(system.displayName, fontSize = 11.sp) },
                                modifier = Modifier.testTag("onboarding_passkey_provider_${system.name}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onCreateSystemPasskey(selectedOnboardingPasskey) },
                            colors = ButtonDefaults.buttonColors(containerColor = providerAccent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_create_passkey_button")
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create ${selectedOnboardingPasskey.shortBadge} Passkey", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { onSignInSystemPasskey(selectedOnboardingPasskey) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_signin_passkey_button")
                        ) {
                            Text("Sign In (${selectedOnboardingPasskey.shortBadge})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showOnboardingPasskeySteps = !showOnboardingPasskeySteps }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "First-time steps for ${selectedOnboardingPasskey.displayName}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (showOnboardingPasskeySteps) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (showOnboardingPasskeySteps) {
                                selectedOnboardingPasskey.firstTimeSteps.forEachIndexed { idx, step ->
                                    Text(
                                        text = "${idx + 1}. $step",
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { PasskeyCredentialManagerService.openSystemPasskeySettings(onboardingContext) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Open Android Passwords & Passkeys Settings →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SunriseCoral)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Tip: Passkeys, 2-step QR security, themes, and home screen widget styling can be customized anytime in Settings.",
                fontSize = 11.sp,
                color = SunriseTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingPermissionsAndRemindersPage(
    hasCalendarPermission: Boolean,
    hasContactsPermission: Boolean,
    hasNotificationPermission: Boolean,
    deviceCalendarsCount: Int,
    syncedOutlookContactsCount: Int,
    defaultReminderMinutes: Int,
    onRequestCalendarPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSelectDefaultReminderMinutes: (Int) -> Unit,
    contactsBirthdaysLinked: Boolean = false,
    birthdayEventsCount: Int = 0,
    onLinkContactsBirthdays: () -> Unit = {}
) {
    val reminderChoices = listOf(
        0 to "At start",
        10 to "10 min",
        15 to "15 min",
        30 to "30 min",
        60 to "1 hour"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_socials_page"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card 0: Link Contacts App → import Google & Apple contact birthdays (pink)
        item {
            val pink = com.droid.sunrisecalendar.ui.sheets.BirthdayPink
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_contacts_birthdays_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cake,
                            contentDescription = null,
                            tint = pink,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Link Your Contacts App?",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = if (contactsBirthdaysLinked) {
                                    "Linked ✓ · $birthdayEventsCount birthdays added to your calendar in pink"
                                } else {
                                    "Import every birthday from your Google or Apple (iCloud) contacts as yearly calendar events."
                                },
                                fontSize = 12.sp,
                                color = if (contactsBirthdaysLinked) Color(0xFF00897B) else SunriseTextSecondary
                            )
                        }
                    }
                    Button(
                        onClick = onLinkContactsBirthdays,
                        colors = ButtonDefaults.buttonColors(containerColor = pink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_link_contacts_birthdays_button")
                    ) {
                        Text(
                            text = if (contactsBirthdaysLinked) "Re-sync Contact Birthdays" else "Yes, Import Birthdays",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        // Card 1: Calendar Access
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "On-Device Calendar Access",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = if (hasCalendarPermission) {
                                    "Allowed ✓ · ${if (deviceCalendarsCount > 0) "$deviceCalendarsCount phone calendar(s) synced" else "Ready to read & write events"}"
                                } else {
                                    "Allow Golden Calendar to display and save events to the calendars on your device."
                                },
                                fontSize = 12.sp,
                                color = if (hasCalendarPermission) Color(0xFF00897B) else SunriseTextSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestCalendarPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_grant_calendar_permission_button")
                    ) {
                        Text(
                            text = if (hasCalendarPermission) "Calendar Access Allowed ✓" else "Allow Calendar Access",
                            fontWeight = FontWeight.Bold,
                            color = if (hasCalendarPermission) Color(0xFF00897B) else Color(0xFF4285F4)
                        )
                    }
                }
            }
        }

        // Card 1B: Outlook & Device Contacts + Birthdays Sync
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Contacts,
                            contentDescription = null,
                            tint = Color(0xFF0078D4),
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Outlook & Device Contacts Sync",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = if (hasContactsPermission) {
                                    "Allowed ✓ · ${if (syncedOutlookContactsCount > 0) "$syncedOutlookContactsCount contact(s) & birthdays synced" else "Ready to sync Outlook & phone contacts"}"
                                } else {
                                    "Sync Outlook, Exchange & device contacts for guest autocomplete and automatic contact birthdays."
                                },
                                fontSize = 12.sp,
                                color = if (hasContactsPermission) Color(0xFF00897B) else SunriseTextSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestContactsPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_grant_contacts_permission_button")
                    ) {
                        Text(
                            text = if (hasContactsPermission) "Contacts Synced ✓" else "Allow Outlook & Contacts Sync",
                            fontWeight = FontWeight.Bold,
                            color = if (hasContactsPermission) Color(0xFF00897B) else Color(0xFF0078D4)
                        )
                    }
                }
            }
        }

        // Card 2: Event Notifications & Default Reminder Time
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = SunriseCoral,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Event Reminders & Alerts",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = if (hasNotificationPermission) {
                                    "Notifications active ✓ · Background system alarms fire even when Golden Calendar is closed."
                                } else {
                                    "Get timely reminders before meetings, tasks, and birthdays start."
                                },
                                fontSize = 12.sp,
                                color = if (hasNotificationPermission) Color(0xFF00897B) else SunriseTextSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_grant_notifications_button")
                    ) {
                        Text(
                            text = if (hasNotificationPermission) "Notifications Allowed ✓" else "Allow Notifications",
                            fontWeight = FontWeight.Bold,
                            color = if (hasNotificationPermission) Color(0xFF00897B) else SunriseCoral
                        )
                    }

                    HorizontalDivider(color = SunriseDivider)

                    Text(
                        text = "Default Reminder Before Events",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        reminderChoices.forEach { (mins, label) ->
                            FilterChip(
                                selected = defaultReminderMinutes == mins,
                                onClick = { onSelectDefaultReminderMinutes(mins) },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingChooseCalendarsPage(
    accounts: List<PlatformAccount>,
    deviceCalendars: List<DeviceCalendarInfo>,
    startWeekOnMonday: Boolean,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onToggleDeviceCalendar: (Long) -> Unit,
    onRequestDeviceCalendars: () -> Unit,
    onToggleStartWeekOnMonday: () -> Unit,
    showHolidays: Boolean = true,
    holidayCountryCode: String = "US",
    holidayEventsCount: Int = 0,
    onToggleShowNationalHolidays: () -> Unit = {},
    onSelectHolidayCountry: (String) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_setup_page"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card 0: National Holidays (green)
        item {
            val green = com.droid.sunrisecalendar.ui.sheets.HolidayGreen
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_national_holidays_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, tint = green, modifier = Modifier.size(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("National Holidays", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SunriseTextPrimary)
                            Text(
                                text = if (showHolidays) "$holidayEventsCount holidays added in green · pick your country" else "Add public & national holidays to your calendar",
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                        }
                        Switch(
                            checked = showHolidays,
                            onCheckedChange = { onToggleShowNationalHolidays() },
                            modifier = Modifier.testTag("onboarding_show_holidays_switch")
                        )
                    }
                    com.droid.sunrisecalendar.ui.sheets.HolidayCountryChips(
                        selectedCode = holidayCountryCode,
                        enabled = showHolidays,
                        onSelectCountry = onSelectHolidayCountry
                    )
                }
            }
        }
        // Card 1: On-Device Calendars (grouped like Google Calendar / Outlook)
        if (deviceCalendars.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Calendars on This Phone",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                        deviceCalendars.forEach { cal ->
                            val calColor = Color(cal.colorHex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleDeviceCalendar(cal.calendarId) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(calColor)
                                    )
                                    Column {
                                        Text(
                                            text = cal.displayName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SunriseTextPrimary
                                        )
                                        Text(
                                            text = cal.accountName,
                                            fontSize = 11.sp,
                                            color = SunriseTextSecondary
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = cal.isEnabled,
                                    onCheckedChange = { onToggleDeviceCalendar(cal.calendarId) },
                                    colors = CheckboxDefaults.colors(checkedColor = calColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Connected Cloud & Social Calendars
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calendars & Event Feeds",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = "Uncheck any feed you want hidden from your daily view.",
                                fontSize = 11.sp,
                                color = SunriseTextSecondary
                            )
                        }
                        if (deviceCalendars.isEmpty()) {
                            TextButton(onClick = onRequestDeviceCalendars) {
                                Text("Scan Phone", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SunriseCoral)
                            }
                        }
                    }

                    accounts.forEach { account ->
                        val brandColor = Color(account.platform.brandColorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onTogglePlatform(account.platform) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                PlatformBadgePill(platform = account.platform, color = brandColor)
                                Column {
                                    Text(
                                        text = account.platform.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SunriseTextPrimary
                                    )
                                    Text(
                                        text = "${account.accountHandle} · ${account.syncedEventCount} items",
                                        fontSize = 11.sp,
                                        color = SunriseTextSecondary
                                    )
                                }
                            }
                            Checkbox(
                                checked = account.isEnabled,
                                onCheckedChange = { onTogglePlatform(account.platform) },
                                colors = CheckboxDefaults.colors(checkedColor = brandColor)
                            )
                        }
                    }
                }
            }
        }

        // Card 3: Quick Calendar Week Start Preference
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start Week on Monday",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SunriseTextPrimary
                        )
                        Text(
                            text = "Applies to Week, Month & Mini-Calendar grids",
                            fontSize = 11.sp,
                            color = SunriseTextSecondary
                        )
                    }
                    Switch(
                        checked = startWeekOnMonday,
                        onCheckedChange = { onToggleStartWeekOnMonday() }
                    )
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
    savedClientId: String = "",
    deviceCodeChallenge: MicrosoftDeviceCodeChallenge? = null,
    onDismiss: () -> Unit,
    onConfirmSso: (SsoProvider, String) -> Unit,
    onConfirmPasskeySso: (SsoProvider, String) -> Unit = { p, h -> onConfirmSso(p, h) },
    onDisconnectSso: (SsoProvider) -> Unit = {},
    onSaveCustomClientId: (SsoProvider, String) -> Unit = { _, _ -> },
    onStartMicrosoftDeviceCodeFlow: (String) -> Unit = {},
    onSubscribeLiveIcsUrl: (String) -> Unit = {},
    onAddFacebookEventFromUrl: (String, String, String) -> Unit = { _, _, _ -> },
    onLaunchInAppLogin: (SsoProvider, String) -> Unit = { _, _ -> },
    onLaunchRealOAuthLogin: (SsoProvider, String) -> Unit = { _, _ -> },
    onPushLoginToBrowser: (SsoProvider, String) -> Unit = onLaunchRealOAuthLogin,
    onLinkAllMetaSocials: (String, SsoProvider) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var ssoHandle by remember(provider, activeSession) {
        mutableStateOf(activeSession?.accountHandle.orEmpty())
    }
    var clientIdInput by remember(provider, savedClientId) {
        mutableStateOf(savedClientId)
    }
    var showAdvancedOAuth by remember(provider, savedClientId) {
        mutableStateOf(savedClientId.isNotBlank())
    }
    var copiedRedirectUri by remember(provider) { mutableStateOf(false) }
    var liveIcsUrlInput by remember(provider) {
        mutableStateOf("")
    }
    var fbQuickEventUrl by remember(provider) { mutableStateOf("") }
    var fbQuickEventTitle by remember(provider) { mutableStateOf("") }
    var fbQuickEventLocation by remember(provider) { mutableStateOf("") }
    val brandColor = Color(provider.brandColorHex)
    val isMetaSocial = SocialSsoPlumbingService.isMetaSocialProvider(provider)
    val isNativeAppInstalled = remember(provider) {
        SocialSsoPlumbingService.isNativeSocialAppInstalled(context, provider)
    }
    val apiEndpointName = when (provider) {
        SsoProvider.GOOGLE -> "Google Sign-In (OAuth 2.0 PKCE + Calendar v3)"
        SsoProvider.MICROSOFT -> "Microsoft 365 / Outlook (Calendar, Events, Contacts & To Do Tasks)"
        SsoProvider.FACEBOOK -> "Facebook SSO & Events Calendar (In-App or External Browser)"
        SsoProvider.THREADS -> "Threads SSO (In-App, Browser OAuth & Meta Accounts Center)"
        SsoProvider.INSTAGRAM -> "Instagram SSO (In-App, Threads SSO & External Browser)"
    }
    val placeholderText = when (provider) {
        SsoProvider.GOOGLE -> "you@gmail.com or you@workspace.com"
        SsoProvider.MICROSOFT -> "you@outlook.com or work@company.com"
        SsoProvider.FACEBOOK -> "your Facebook email or profile"
        SsoProvider.THREADS -> "@your_threads_handle"
        SsoProvider.INSTAGRAM -> "@your_instagram_handle"
    }

    val isDarkSso = com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sso_dialog_${provider.name}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (provider == SsoProvider.INSTAGRAM) {
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFF58529),
                                            Color(0xFFDD2A7B),
                                            Color(0xFF8134AF),
                                            Color(0xFF515BD4)
                                        )
                                    )
                                )
                            } else {
                                Modifier.background(brandColor)
                            }
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONNECT ACCOUNT",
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
                            color = if (isDarkSso) Color(0xFF13332F) else Color(0xFFE6F9F5),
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
                                        color = if (isDarkSso) Color(0xFF80CBC4) else Color(0xFF00796B)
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
                        text = "Sign in via $apiEndpointName to sync ${provider.linkedPlatform.displayName} into Golden Calendar.",
                        fontSize = 12.sp,
                        color = SunriseTextSecondary,
                        lineHeight = 17.sp
                    )

                    // Beginner-Friendly 1-2-3 Social SSO Quick Guide
                    Surface(
                        color = brandColor.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, brandColor.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                            .testTag("sso_quick_setup_guide_${provider.name}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "EASY SSO SETUP",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = brandColor,
                                    letterSpacing = 0.7.sp
                                )
                                if (isMetaSocial) {
                                    Text(
                                        text = if (isNativeAppInstalled) "${provider.providerName} app detected ✓" else "Web & Browser SSO ready ✓",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF00897B)
                                    )
                                }
                            }
                            SocialSsoPlumbingService.quickSetupStepsFor(provider).forEachIndexed { idx, stepText ->
                                Text(
                                    text = "${idx + 1}. $stepText",
                                    fontSize = 11.sp,
                                    color = SunriseTextPrimary,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = ssoHandle,
                        onValueChange = { ssoHandle = it },
                        label = { Text("Your ${provider.providerName} Email / Handle") },
                        placeholder = { Text(placeholderText, fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = brandColor) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sso_handle_input_${provider.name}")
                    )

                    if (provider == SsoProvider.INSTAGRAM) {
                        // Branded Instagram Login Button (sunset gradient + Instagram camera mark)
                        val instagramGradient = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFF58529),
                                Color(0xFFDD2A7B),
                                Color(0xFF8134AF),
                                Color(0xFF515BD4)
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(instagramGradient)
                                .clickable {
                                    onSaveCustomClientId(provider, clientIdInput)
                                    onLaunchInAppLogin(SsoProvider.INSTAGRAM, ssoHandle)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("in_app_login_button_INSTAGRAM"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .border(1.8.dp, Color.White, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .border(1.6.dp, Color.White, CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Log in with Instagram",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        // Seamless Threads SSO Fallback Button (authenticates using your Instagram account)
                        OutlinedButton(
                            onClick = {
                                onSaveCustomClientId(provider, clientIdInput)
                                onLaunchInAppLogin(SsoProvider.INSTAGRAM, "__threads_sso__")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("instagram_threads_sso_fallback_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                tint = Color(0xFF7C4DFF),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Continue via Threads SSO (Instagram Account)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C4DFF)
                            )
                        }
                    } else if (provider == SsoProvider.FACEBOOK || provider == SsoProvider.MICROSOFT || provider == SsoProvider.THREADS) {
                        Button(
                            onClick = {
                                onSaveCustomClientId(provider, clientIdInput)
                                onLaunchInAppLogin(provider, ssoHandle)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("in_app_login_button_${provider.name}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (provider) {
                                    SsoProvider.FACEBOOK -> "Log in to Facebook In-App & Sync FB Events"
                                    SsoProvider.THREADS -> "Sign in with Threads SSO (In-App)"
                                    else -> "Sign in to Outlook In-App (Calendar, Contacts & Tasks)"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Prominent Browser Fallback Option right on the Login Splash Screen
                    Surface(
                        color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SunriseCoral.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = SunriseCoral,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Page entry not working? Push sign-in to your browser",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextPrimary
                                )
                            }
                            Text(
                                text = "Opens ${provider.providerName} directly in Chrome or your default browser so saved passwords, cookies & 2FA work seamlessly.",
                                fontSize = 10.sp,
                                color = SunriseTextSecondary,
                                lineHeight = 14.sp
                            )
                            Button(
                                onClick = {
                                    onSaveCustomClientId(provider, clientIdInput)
                                    onPushLoginToBrowser(provider, ssoHandle)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isMetaSocial) SunriseCoral else brandColor
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("push_to_browser_button_${provider.name}")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Open ${provider.providerName} Login in Browser",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Unified 1-Tap Meta Social SSO Shortcut for Facebook, Instagram & Threads
                    if (isMetaSocial) {
                        OutlinedButton(
                            onClick = {
                                onLinkAllMetaSocials(ssoHandle, provider)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_link_all_meta_socials_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF00897B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "1-Tap Connect All Meta Socials (FB · IG · Threads)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00897B)
                            )
                        }
                    }

                    // Collapsible Developer / Custom OAuth App ID & SSO Callback Plumbing (keeps first-time setup simple!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAdvancedOAuth = !showAdvancedOAuth }
                            .padding(vertical = 4.dp)
                            .testTag("toggle_advanced_sso_options_${provider.name}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Advanced SSO & OAuth App ID (Optional)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextSecondary
                        )
                        Icon(
                            imageVector = if (showAdvancedOAuth) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = SunriseTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (showAdvancedOAuth) {
                        OutlinedTextField(
                            value = clientIdInput,
                            onValueChange = {
                                clientIdInput = it
                                onSaveCustomClientId(provider, it)
                            },
                            label = {
                                Text(
                                    when (provider) {
                                        SsoProvider.MICROSOFT -> "Microsoft Entra App (Client) ID (for live Graph OAuth)"
                                        SsoProvider.GOOGLE -> "Google OAuth Client ID (for live Calendar API)"
                                        else -> "${provider.providerName} OAuth App ID (optional)"
                                    },
                                    fontSize = 11.sp
                                )
                            },
                            placeholder = { Text("Paste Client ID or leave blank for web/browser SSO", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = brandColor) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sso_client_id_input_${provider.name}")
                        )

                        Surface(
                            color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "SSO Callback Redirect URI",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SunriseTextSecondary
                                    )
                                    Text(
                                        text = RealOAuthLoginService.DEFAULT_REDIRECT_URI,
                                        fontSize = 10.sp,
                                        color = SunriseTextPrimary
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            cm?.setPrimaryClip(
                                                android.content.ClipData.newPlainText(
                                                    "Golden Calendar SSO Redirect URI",
                                                    RealOAuthLoginService.DEFAULT_REDIRECT_URI
                                                )
                                            )
                                            copiedRedirectUri = true
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(if (copiedRedirectUri) "Copied ✓" else "Copy", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (provider == SsoProvider.MICROSOFT) {
                        OutlinedButton(
                            onClick = {
                                onSaveCustomClientId(SsoProvider.MICROSOFT, clientIdInput)
                                onStartMicrosoftDeviceCodeFlow(clientIdInput)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("microsoft_device_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LaptopChromebook,
                                contentDescription = null,
                                tint = brandColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sign in with Microsoft 365 Device Code (Laptop)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandColor
                            )
                        }

                        if (deviceCodeChallenge != null && deviceCodeChallenge.isValid) {
                            Surface(
                                color = brandColor.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Microsoft 365 Code: ${deviceCodeChallenge.userCode}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = brandColor
                                    )
                                    Text(
                                        text = "Enter this code at ${deviceCodeChallenge.verificationUri} — Golden Calendar will sync your Outlook 365 calendars automatically once approved.",
                                        fontSize = 11.sp,
                                        color = SunriseTextPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (provider == SsoProvider.MICROSOFT || provider == SsoProvider.GOOGLE || provider == SsoProvider.FACEBOOK) {
                        HorizontalDivider(color = SunriseDivider)
                        Text(
                            text = when (provider) {
                                SsoProvider.MICROSOFT -> "Direct Microsoft 365 Calendar ICS Link (No Client ID Needed)"
                                SsoProvider.FACEBOOK -> "Direct Facebook Events Calendar ICS Link (webcal:// or https://)"
                                else -> "Direct Google Calendar Secret ICS Link (No Client ID Needed)"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                        OutlinedTextField(
                            value = liveIcsUrlInput,
                            onValueChange = { liveIcsUrlInput = it },
                            label = {
                                Text(
                                    when (provider) {
                                        SsoProvider.MICROSOFT -> "Outlook 365 ICS URL (outlook.office365.com/.../reachcalendar.ics)"
                                        SsoProvider.FACEBOOK -> "Facebook Events ICS URL (webcal://www.facebook.com/events/ical/upcoming?...)"
                                        else -> "Google Calendar ICS URL (calendar.google.com/calendar/ical/.../basic.ics)"
                                    },
                                    fontSize = 10.sp
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sso_live_ics_url_input_${provider.name}")
                        )
                        if (liveIcsUrlInput.isNotBlank()) {
                            Button(
                                onClick = {
                                    onSubscribeLiveIcsUrl(liveIcsUrlInput)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Subscribe & Sync Calendar Feed Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (provider == SsoProvider.FACEBOOK) {
                        HorizontalDivider(color = SunriseDivider)
                        Text(
                            text = "Add a Facebook Event Directly to Calendar",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                        OutlinedTextField(
                            value = fbQuickEventUrl,
                            onValueChange = { fbQuickEventUrl = it },
                            label = { Text("Facebook Event URL (facebook.com/events/...)", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sso_fb_event_url_input")
                        )
                        OutlinedTextField(
                            value = fbQuickEventTitle,
                            onValueChange = { fbQuickEventTitle = it },
                            label = { Text("Event Name (optional)", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sso_fb_event_title_input")
                        )
                        OutlinedTextField(
                            value = fbQuickEventLocation,
                            onValueChange = { fbQuickEventLocation = it },
                            label = { Text("Venue or Google Maps Link (auto-renders Mini Map)", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sso_fb_event_location_input")
                        )
                        if (fbQuickEventUrl.isNotBlank() || fbQuickEventTitle.isNotBlank()) {
                            Button(
                                onClick = {
                                    onAddFacebookEventFromUrl(fbQuickEventUrl, fbQuickEventTitle, fbQuickEventLocation)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sso_add_fb_event_button")
                            ) {
                                Text("Add FB Event to Calendar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onConfirmPasskeySso(provider, ssoHandle) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_sso_passkey_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = brandColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Passkey",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandColor
                            )
                        }

                        OutlinedButton(
                            onClick = { onConfirmSso(provider, ssoHandle) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_sso_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = brandColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Save Account",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandColor
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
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
    var handleInput by remember(platform, currentHandle) {
        mutableStateOf(if (currentHandle == "Not connected") "" else currentHandle)
    }
    val brandColor = Color(platform.brandColorHex)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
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
    onChangeScaleFactor: (Float) -> Unit = { onSelectScale(UiScalePreset.nearestTo(it)) },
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
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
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

                val currentScaleFactor = UiScalePreset.clampAndSnap(appCustomization.uiScaleFactor)
                val currentScalePercent = (currentScaleFactor * 100f).toInt()
                Text(
                    text = "Display Scale · $currentScalePercent% (Foldables, Tablets & Googlebook)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("75%", fontSize = 11.sp, color = SunriseTextSecondary)
                    Slider(
                        value = currentScaleFactor,
                        onValueChange = { onChangeScaleFactor(it) },
                        valueRange = UiScalePreset.MIN_SCALE_FACTOR..UiScalePreset.MAX_SCALE_FACTOR,
                        steps = 12,
                        colors = SliderDefaults.colors(
                            thumbColor = SunriseCoral,
                            activeTrackColor = SunriseCoral
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_ui_scale_slider")
                    )
                    Text("140%", fontSize = 11.sp, color = SunriseTextSecondary)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UiScalePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = kotlin.math.abs(currentScaleFactor - preset.scaleFactor) < 0.015f ||
                                (selectedScale == preset && kotlin.math.abs(currentScaleFactor - preset.scaleFactor) < 0.03f),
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
