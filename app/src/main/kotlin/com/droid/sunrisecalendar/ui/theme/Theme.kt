package com.droid.sunrisecalendar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.droid.sunrisecalendar.model.AppCustomizationConfig

@Composable
fun SunriseCalendarTheme(
    appCustomization: AppCustomizationConfig = AppCustomizationConfig(),
    content: @Composable () -> Unit
) {
    val primaryColor = Color(appCustomization.themeAccent.primaryHex)
    val secondaryColor = Color(appCustomization.themeAccent.secondaryHex)
    val colorScheme = lightColorScheme(
        primary = primaryColor,
        onPrimary = Color.White,
        primaryContainer = SunriseHeaderSurface,
        onPrimaryContainer = primaryColor,
        secondary = secondaryColor,
        onSecondary = Color.White,
        tertiary = ThreadsBrandViolet,
        background = SunriseWarmPaper,
        onBackground = SunriseTextPrimary,
        surface = SunriseCardSurface,
        onSurface = SunriseTextPrimary,
        surfaceVariant = Color(0xFFF3EFEA),
        onSurfaceVariant = SunriseTextSecondary,
        outline = SunriseDivider
    )
    val typography = sunriseTypographyFor(appCustomization.fontFamily)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography
    ) {
        ProvideTextStyle(
            value = TextStyle(fontFamily = appCustomization.fontFamily.toComposeFontFamily()),
            content = content
        )
    }
}
