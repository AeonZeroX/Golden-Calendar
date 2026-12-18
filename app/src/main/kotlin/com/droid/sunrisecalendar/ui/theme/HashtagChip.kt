package com.droid.sunrisecalendar.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droid.sunrisecalendar.model.HashtagThemePaletteResolver

/**
 * Mode-aware, WCAG-legible hashtag chip that automatically adapts to Light Mode, Dark Mode,
 * and System Mode while guaranteeing high text-to-background contrast regardless of accent color.
 */
@Composable
fun SunriseHashtagChip(
    tag: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    prefix: String = "",
    fontSize: TextUnit = 11.sp,
    cornerRadiusDp: Int = 10,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null
) {
    val isDarkTheme = LocalSunriseDarkTheme.current
    val accentHex = accentColor.toArgb().toLong() and 0xFFFFFFFFL
    val palette = remember(accentHex, isDarkTheme, isSelected) {
        HashtagThemePaletteResolver.resolveForDarkFlag(
            accentHex = accentHex,
            isDarkTheme = isDarkTheme,
            isSelected = isSelected
        )
    }
    val containerColor = Color(palette.containerHex)
    val contentColor = Color(palette.contentHex)
    val borderColor = Color(palette.borderHex)
    val shape = RoundedCornerShape(cornerRadiusDp.dp)

    val clickModifier = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.then(clickModifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (prefix.isNotEmpty()) "$prefix$tag" else tag,
                fontSize = fontSize,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (onRemove != null) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove $tag",
                    tint = contentColor,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable(onClick = onRemove)
                )
            }
        }
    }
}
