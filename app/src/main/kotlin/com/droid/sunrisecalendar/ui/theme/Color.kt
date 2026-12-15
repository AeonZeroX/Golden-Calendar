package com.droid.sunrisecalendar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SunriseCoral = Color(0xFFFF5A36)
val SunriseCoralDark = Color(0xFFE0411E)
val SunriseAmber = Color(0xFFFFB347)

// Explicit Light baseline constants for Theme.kt
val SunriseLightWarmPaper = Color(0xFFFAF8F5)
val SunriseLightCardSurface = Color(0xFFFFFFFF)
val SunriseLightHeaderSurface = Color(0xFFFFF5F0)
val SunriseLightTextPrimary = Color(0xFF1F242B)
val SunriseLightTextSecondary = Color(0xFF68707C)
val SunriseLightDivider = Color(0xFFEBE6DF)

// Theme-adaptive semantic tokens (automatically adapt to Dark Mode & Light Mode!)
val SunriseWarmPaper: Color
    @Composable get() = MaterialTheme.colorScheme.background

val SunriseCardSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val SunriseHeaderSurface: Color
    @Composable get() = MaterialTheme.colorScheme.primaryContainer

val SunriseTextPrimary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface

val SunriseTextSecondary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

val SunriseDivider: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

val GoogleCalendarBlue = Color(0xFF4285F4)
val FacebookBrandBlue = Color(0xFF1877F2)
val ThreadsBrandViolet = Color(0xFF7C4DFF)
val SunriseTaskTeal = Color(0xFF00BFA5)
