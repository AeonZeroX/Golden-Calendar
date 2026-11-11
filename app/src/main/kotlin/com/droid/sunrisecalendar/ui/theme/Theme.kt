package com.droid.sunrisecalendar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SunriseColorScheme = lightColorScheme(
    primary = SunriseCoral,
    onPrimary = Color.White,
    primaryContainer = SunriseHeaderSurface,
    onPrimaryContainer = SunriseCoralDark,
    secondary = GoogleCalendarBlue,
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

@Composable
fun SunriseCalendarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SunriseColorScheme,
        typography = Typography,
        content = content
    )
}
