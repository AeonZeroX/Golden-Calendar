package com.droid.sunrisecalendar.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppThemeMode

val LocalSunriseDarkTheme = staticCompositionLocalOf { false }

private val SunriseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SunriseCalendarTheme(
    appCustomization: AppCustomizationConfig = AppCustomizationConfig(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (appCustomization.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val primaryColor = Color(appCustomization.themeAccent.primaryHex)
    val secondaryColor = Color(appCustomization.themeAccent.secondaryHex)

    // Use Material You dynamic tonal surfaces on Android 12+ (Pixel 10 Pro / Googlebook) with Sunrise brand accent
    val dynamicBase = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }.getOrNull()
    } else null

    val colorScheme = if (isDarkTheme) {
        (dynamicBase ?: darkColorScheme()).copy(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = Color(0xFF33211D),
            onPrimaryContainer = Color(0xFFFFEDE8),
            secondary = secondaryColor,
            onSecondary = Color(0xFF1A120A),
            secondaryContainer = Color(0xFF282F3B),
            onSecondaryContainer = Color(0xFFF1F5F9),
            tertiary = Color(0xFFB39DDB),
            background = Color(0xFF101318),
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF171B22),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF232A35),
            onSurfaceVariant = Color(0xFFCBD5E1),
            surfaceContainerLowest = Color(0xFF12161C),
            surfaceContainerLow = Color(0xFF1B212B),
            surfaceContainer = Color(0xFF212834),
            surfaceContainerHigh = Color(0xFF2A3342),
            outline = Color(0xFF4B5563),
            outlineVariant = Color(0xFF333D4D)
        )
    } else {
        (dynamicBase ?: lightColorScheme()).copy(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = SunriseLightHeaderSurface,
            onPrimaryContainer = primaryColor,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = dynamicBase?.secondaryContainer ?: Color(0xFFF3EFEA),
            onSecondaryContainer = dynamicBase?.onSecondaryContainer ?: SunriseLightTextPrimary,
            tertiary = ThreadsBrandViolet,
            background = dynamicBase?.background ?: SunriseLightWarmPaper,
            onBackground = SunriseLightTextPrimary,
            surface = dynamicBase?.surface ?: SunriseLightCardSurface,
            onSurface = SunriseLightTextPrimary,
            surfaceVariant = dynamicBase?.surfaceVariant ?: Color(0xFFF3EFEA),
            onSurfaceVariant = Color(0xFF4B5563),
            surfaceContainerLowest = dynamicBase?.surfaceContainerLowest ?: Color(0xFFFFFFFF),
            surfaceContainerLow = dynamicBase?.surfaceContainerLow ?: Color(0xFFFAF8F5),
            surfaceContainer = dynamicBase?.surfaceContainer ?: Color(0xFFF3EFEA),
            surfaceContainerHigh = dynamicBase?.surfaceContainerHigh ?: Color(0xFFECE6DF),
            outline = dynamicBase?.outline ?: SunriseLightDivider,
            outlineVariant = dynamicBase?.outlineVariant ?: SunriseLightDivider
        )
    }
    val typography = sunriseTypographyFor(appCustomization.fontFamily)

    if (!view.isInEditMode) {
        SideEffect {
            val window = (context as? Activity)?.window
            if (window != null) {
                runCatching {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDarkTheme
                    controller.isAppearanceLightNavigationBars = !isDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalSunriseDarkTheme provides isDarkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SunriseShapes
        ) {
            ProvideTextStyle(
                value = TextStyle(
                    fontFamily = appCustomization.fontFamily.toComposeFontFamily(),
                    color = colorScheme.onSurface
                ),
                content = content
            )
        }
    }
}
