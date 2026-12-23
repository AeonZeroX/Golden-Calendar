package com.droid.sunrisecalendar.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale
import kotlin.math.abs

private val AVATAR_PALETTE = listOf(
    Color(0xFFFF5A36),
    Color(0xFF4285F4),
    Color(0xFF0078D4),
    Color(0xFF7C4DFF),
    Color(0xFF00BFA5),
    Color(0xFFE91E63),
    Color(0xFFF59E0B),
    Color(0xFF2E7D32)
)

/** Computes 1–2 uppercase initials from a display name, @handle, or email address. */
fun computePersonInitials(nameOrEmail: String): String {
    val clean = nameOrEmail.trim().removePrefix("@").substringBefore("@")
    val tokens = clean.split(Regex("[\\s._-]+")).filter { it.isNotBlank() }
    return when {
        tokens.isEmpty() -> "U"
        tokens.size == 1 -> tokens[0].take(2).uppercase(Locale.US)
        else -> "${tokens[0].first()}${tokens[1].first()}".uppercase(Locale.US)
    }
}

/** Deterministic vibrant avatar background color for a given person key. */
fun personColorForKey(key: String): Color {
    val idx = abs(key.trim().lowercase(Locale.US).hashCode()) % AVATAR_PALETTE.size
    return AVATAR_PALETTE[idx]
}

/**
 * Reusable profile icon/picture badge for added users, attendees, and meeting participants.
 * Renders the user's photo when [avatarUri] points to an existing local file, otherwise falls back
 * to a deterministic color-coded initials circle. Optionally overlays a compact corporate briefcase badge
 * when [isWorkProfile] is true.
 */
@Composable
fun PersonAvatarBadge(
    name: String,
    modifier: Modifier = Modifier,
    avatarUri: String = "",
    sizeDp: Int = 24,
    isWorkProfile: Boolean = false,
    borderColor: Color = Color.White
) {
    val bitmap = remember(avatarUri) {
        if (avatarUri.isNotBlank() && File(avatarUri).exists()) {
            runCatching { BitmapFactory.decodeFile(avatarUri)?.asImageBitmap() }.getOrNull()
        } else null
    }
    val tint = remember(name) { personColorForKey(name) }
    val initials = remember(name) { computePersonInitials(name) }

    Box(modifier = modifier.size(sizeDp.dp)) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
                    .border(1.2.dp, borderColor, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.20f))
                    .border(1.2.dp, tint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    fontSize = (sizeDp * 0.39f).coerceAtLeast(8f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tint,
                    maxLines = 1
                )
            }
        }
        if (isWorkProfile) {
            val badgeSize = (sizeDp * 0.44f).coerceAtLeast(10f)
            Box(
                modifier = Modifier
                    .size(badgeSize.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0078D4))
                    .border(1.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Work,
                    contentDescription = "Work profile",
                    tint = Color.White,
                    modifier = Modifier.size((badgeSize * 0.62f).dp)
                )
            }
        }
    }
}

/** Overlapping horizontal avatar stack for event cards and meeting lists. */
@Composable
fun PersonAvatarStack(
    people: List<String>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 4,
    sizeDp: Int = 22,
    isWorkProfile: Boolean = false
) {
    if (people.isEmpty()) return
    Row(
        modifier = modifier.testTag("person_avatar_stack"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        people.take(maxVisible).forEach { person ->
            PersonAvatarBadge(
                name = person,
                sizeDp = sizeDp,
                isWorkProfile = isWorkProfile
            )
        }
        if (people.size > maxVisible) {
            Text(
                text = "+${people.size - maxVisible}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B)
            )
        }
    }
}
