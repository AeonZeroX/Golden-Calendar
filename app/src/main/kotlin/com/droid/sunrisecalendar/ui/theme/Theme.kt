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
            onPrimaryContainer = Color(0xFFFFDAD2),
            secondary = secondaryColor,
            onSecondary = Color(0xFF1A120A),
            secondaryContainer = dynamicBase?.secondaryContainer ?: Color(0xFF282E38),
            onSecondaryContainer = dynamicBase?.onSecondaryContainer ?: Color(0xFFE2E8F0),
            tertiary = ThreadsBrandViolet,
            background = dynamicBase?.background ?: Color(0xFF101318),
            onBackground = dynamicBase?.onBackground ?: Color(0xFFF1F5F9),
            surface = dynamicBase?.surface ?: Color(0xFF171B22),
            onSurface = dynamicBase?.onSurface ?: Color(0xFFF1F5F9),
            surfaceVariant = dynamicBase?.surfaceVariant ?: Color(0xFF222832),
            onSurfaceVariant = dynamicBase?.onSurfaceVariant ?: Color(0xFFA0AEC0),
            surfaceContainerLowest = dynamicBase?.surfaceContainerLowest ?: Color(0xFF13171D),
            surfaceContainerLow = dynamicBase?.surfaceContainerLow ?: Color(0xFF1A1F27),
            surfaceContainer = dynamicBase?.surfaceContainer ?: Color(0xFF202630),
            surfaceContainerHigh = dynamicBase?.surfaceContainerHigh ?: Color(0xFF28303C),
            outline = dynamicBase?.outline ?: Color(0xFF384252),
            outlineVariant = dynamicBase?.outlineVariant ?: Color(0xFF2B3340)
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
            onBackground = dynamicBase?.onBackground ?: SunriseLightTextPrimary,
            surface = dynamicBase?.surface ?: SunriseLightCardSurface,
            onSurface = dynamicBase?.onSurface ?: SunriseLightTextPrimary,
            surfaceVariant = dynamicBase?.surfaceVariant ?: Color(0xFFF3EFEA),
            onSurfaceVariant = dynamicBase?.onSurfaceVariant ?: SunriseLightTextSecondary,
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
