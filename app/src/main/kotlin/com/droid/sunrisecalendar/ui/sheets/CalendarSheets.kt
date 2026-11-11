package com.droid.sunrisecalendar.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.views.PlatformBadgePill
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventDetailDialog(
    event: CalendarEvent,
    onDismiss: () -> Unit,
    onEdit: (CalendarEvent) -> Unit,
    onDelete: (String) -> Unit,
    onUpdateRsvp: (String, RsvpStatus) -> Unit
) {
    val accentColor = Color(event.color.hex)
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Sunrise Event Color Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentColor)
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = event.platform.displayName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = event.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${event.date.format(dateFormatter)} · ${
                                CalendarDateUtils.formatTimeRange(
                                    event.startTime,
                                    event.endTime,
                                    event.isAllDay
                                )
                            }",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (event.description.isNotBlank()) {
                        Text(
                            text = event.description,
                            fontSize = 14.sp,
                            color = SunriseTextPrimary
                        )
                    }

                    if (event.location.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = event.location,
                                fontSize = 13.sp,
                                color = SunriseTextPrimary
                            )
                        }
                    }

                    if (event.meetingUrl.isNotBlank() || event.socialHandle.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = Color(event.platform.brandColorHex),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = listOf(event.socialHandle, event.meetingUrl)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(event.platform.brandColorHex)
                            )
                        }
                    }

                    if (event.driveAttachments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Google Drive Attachments (${event.driveAttachments.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4285F4)
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                event.driveAttachments.forEach { fileName ->
                                    Surface(
                                        color = Color(0xFFE8F0FE),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "📎 $fileName",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF1967D2),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (event.platform == IntegrationPlatform.TASKS) {
                        Surface(
                            color = Color(0xFFE0F2F1),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Google Calendar Tasks · List: ${event.googleTaskListName} · ${if (event.isCompleted) "Completed ✓" else "Active Task"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00796B),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = SunriseTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = event.recurrence.label,
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = SunriseTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${event.reminderMinutes}m reminder",
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                        }
                    }

                    HorizontalDivider(color = SunriseDivider)

                    // RSVP Status Selector (Google Calendar + Facebook Events style)
                    Text(
                        text = "RSVP & Attendance Status",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RsvpStatus.entries.forEach { status ->
                            FilterChip(
                                selected = event.rsvpStatus == status,
                                onClick = { onUpdateRsvp(event.id, status) },
                                label = { Text(status.label, fontSize = 12.sp) }
                            )
                        }
                    }

                    HorizontalDivider(color = SunriseDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { onDelete(event.id) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F))
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }

                        Button(
                            onClick = { onEdit(event) },
                            colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit Event")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventEditorDialog(
    initialDate: LocalDate,
    editingEvent: CalendarEvent?,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit
) {
    var title by remember { mutableStateOf(editingEvent?.title ?: "") }
    var description by remember { mutableStateOf(editingEvent?.description ?: "") }
    var dateIso by remember { mutableStateOf((editingEvent?.date ?: initialDate).toString()) }
    var startHour by remember { mutableStateOf((editingEvent?.startTime?.hour ?: 10).toString()) }
    var durationMinutes by remember { mutableStateOf("60") }
    var isAllDay by remember { mutableStateOf(editingEvent?.isAllDay ?: false) }
    var location by remember { mutableStateOf(editingEvent?.location ?: "") }
    var socialHandle by remember { mutableStateOf(editingEvent?.socialHandle ?: "@ivy.designs") }
    var meetingUrl by remember { mutableStateOf(editingEvent?.meetingUrl ?: "") }
    var selectedPlatform by remember {
        mutableStateOf(editingEvent?.platform ?: IntegrationPlatform.GOOGLE_CALENDAR)
    }
    var selectedColor by remember {
        mutableStateOf(editingEvent?.color ?: EventColor.SUNRISE_CORAL)
    }
    var selectedRecurrence by remember {
        mutableStateOf(editingEvent?.recurrence ?: RecurrenceRule.NONE)
    }
    var selectedRsvp by remember {
        mutableStateOf(editingEvent?.rsvpStatus ?: RsvpStatus.GOING)
    }

    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingEvent == null) "New Sunrise Event" else "Edit Event",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event Title") },
                    placeholder = { Text("e.g., Threads Creator Sync or Coffee with Maya") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Connected Platform Source",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IntegrationPlatform.entries.forEach { platform ->
                        FilterChip(
                            selected = selectedPlatform == platform,
                            onClick = {
                                selectedPlatform = platform
                                selectedColor = when (platform) {
                                    IntegrationPlatform.GOOGLE_CALENDAR -> EventColor.GOOGLE_BLUE
                                    IntegrationPlatform.MICROSOFT -> EventColor.MICROSOFT_BLUE
                                    IntegrationPlatform.FACEBOOK -> EventColor.FACEBOOK_BLUE
                                    IntegrationPlatform.THREADS -> EventColor.THREADS_VIOLET
                                    IntegrationPlatform.BIRTHDAYS -> EventColor.SUNRISE_CORAL
                                    IntegrationPlatform.TASKS -> EventColor.EMERALD_TEAL
                                }
                            },
                            label = { Text(platform.badgeLabel, fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it },
                        label = { Text("Hour (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.85f)
                    )
                    OutlinedTextField(
                        value = durationMinutes,
                        onValueChange = { durationMinutes = it },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("All-Day Event", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location or Room") },
                    placeholder = { Text("e.g., Ferry Building or Threads Audio Room") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = socialHandle,
                        onValueChange = { socialHandle = it },
                        label = { Text("Social / Account") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = meetingUrl,
                        onValueChange = { meetingUrl = it },
                        label = { Text("Meet / Thread URL") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes & Description") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Sunrise Color Accent",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EventColor.entries.forEach { colorOption ->
                        val isSelected = selectedColor == colorOption
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(colorOption.hex))
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) SunriseTextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorOption }
                        )
                    }
                }

                Text(
                    text = "Repeat Rule",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SunriseTextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RecurrenceRule.entries.forEach { rule ->
                        FilterChip(
                            selected = selectedRecurrence == rule,
                            onClick = { selectedRecurrence = rule },
                            label = { Text(rule.label, fontSize = 11.sp) }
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedDate = runCatching { LocalDate.parse(dateIso.trim()) }
                                .getOrDefault(initialDate)
                            val hourInt = (startHour.toIntOrNull() ?: 10).coerceIn(0, 23)
                            val durMin = (durationMinutes.toIntOrNull() ?: 60).coerceIn(15, 720)
                            val start = LocalTime.of(hourInt, 0)
                            val end = start.plusMinutes(durMin.toLong()).let {
                                if (it.isBefore(start)) LocalTime.of(23, 59) else it
                            }

                            onSave(
                                CalendarEvent(
                                    id = editingEvent?.id ?: "",
                                    title = title.ifBlank { "Untitled Sunrise Event" },
                                    description = description,
                                    date = parsedDate,
                                    startTime = start,
                                    endTime = end,
                                    isAllDay = isAllDay,
                                    location = location,
                                    platform = selectedPlatform,
                                    color = selectedColor,
                                    recurrence = selectedRecurrence,
                                    rsvpStatus = selectedRsvp,
                                    socialHandle = socialHandle,
                                    meetingUrl = meetingUrl,
                                    attendees = editingEvent?.attendees ?: listOf("Ivy Chen"),
                                    reminderMinutes = editingEvent?.reminderMinutes ?: 15,
                                    isCompleted = editingEvent?.isCompleted ?: false
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral)
                    ) {
                        Text("Save Event")
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectedIntegrationsDialog(
    accounts: List<PlatformAccount>,
    lastSyncStatus: String,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    onOpenLoginPrompt: (IntegrationPlatform) -> Unit = {},
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Sunrise Connected Apps",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                        Text(
                            text = lastSyncStatus,
                            fontSize = 11.sp,
                            color = SunriseCoral
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Text(
                    text = "Toggle social & calendar integrations to blend Google Calendar events, Facebook Events, Threads live spaces, birthdays, and tasks into one unified Sunrise stream.",
                    fontSize = 12.sp,
                    color = SunriseTextSecondary
                )

                accounts.forEach { account ->
                    val brandColor = Color(account.platform.brandColorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFAF8F5))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlatformBadgePill(
                                    platform = account.platform,
                                    color = brandColor
                                )
                                Text(
                                    text = account.platform.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SunriseTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${account.accountHandle} · ${account.syncedEventCount} events",
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                            Text(
                                text = account.platform.subtitle,
                                fontSize = 11.sp,
                                color = SunriseTextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = account.platform.loginButtonLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandColor,
                                modifier = Modifier.clickable { onOpenLoginPrompt(account.platform) }
                            )
                        }

                        Switch(
                            checked = account.isEnabled,
                            onCheckedChange = { onTogglePlatform(account.platform) }
                        )
                    }
                }

                Button(
                    onClick = onSyncNow,
                    colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync Connected Platforms Now")
                }
            }
        }
    }
}
