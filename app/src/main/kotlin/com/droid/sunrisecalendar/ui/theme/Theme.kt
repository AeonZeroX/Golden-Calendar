package com.droid.sunrisecalendar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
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
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (appCustomization.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val primaryColor = Color(appCustomization.themeAccent.primaryHex)
    val secondaryColor = Color(appCustomization.themeAccent.secondaryHex)
    val colorScheme = if (isDarkTheme) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = Color(0xFF33211D),
            onPrimaryContainer = Color(0xFFFFDAD2),
            secondary = secondaryColor,
            onSecondary = Color(0xFF1A120A),
            secondaryContainer = Color(0xFF282E38),
            onSecondaryContainer = Color(0xFFE2E8F0),
            tertiary = ThreadsBrandViolet,
            background = Color(0xFF101318),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF171B22),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF222832),
            onSurfaceVariant = Color(0xFFA0AEC0),
            surfaceContainerLowest = Color(0xFF13171D),
            surfaceContainerLow = Color(0xFF1A1F27),
            surfaceContainer = Color(0xFF202630),
            surfaceContainerHigh = Color(0xFF28303C),
            outline = Color(0xFF384252),
            outlineVariant = Color(0xFF2B3340)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = SunriseLightHeaderSurface,
            onPrimaryContainer = primaryColor,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF3EFEA),
            onSecondaryContainer = SunriseLightTextPrimary,
            tertiary = ThreadsBrandViolet,
            background = SunriseLightWarmPaper,
            onBackground = SunriseLightTextPrimary,
            surface = SunriseLightCardSurface,
            onSurface = SunriseLightTextPrimary,
            surfaceVariant = Color(0xFFF3EFEA),
            onSurfaceVariant = SunriseLightTextSecondary,
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAF8F5),
            surfaceContainer = Color(0xFFF3EFEA),
            surfaceContainerHigh = Color(0xFFECE6DF),
            outline = SunriseLightDivider,
            outlineVariant = SunriseLightDivider
        )
    }
    val typography = sunriseTypographyFor(appCustomization.fontFamily)

    CompositionLocalProvider(LocalSunriseDarkTheme provides isDarkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SunriseShapes
        ) {
            ProvideTextStyle(
                value = TextStyle(fontFamily = appCustomization.fontFamily.toComposeFontFamily()),
                content = content
            )
        }
    }
}
