package com.droid.sunrisecalendar.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.droid.sunrisecalendar.data.ExternalEventLinkLauncher
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.EventAvailability
import com.droid.sunrisecalendar.model.EventVisibility
import com.droid.sunrisecalendar.model.SeriesEndCondition
import com.droid.sunrisecalendar.model.TaskPriority
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseHashtagChip
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.views.EventMiniMapCard
import com.droid.sunrisecalendar.ui.views.PlatformBadgePill
import java.time.DayOfWeek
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
    onUpdateRsvp: (String, RsvpStatus) -> Unit,
    onSaveTagsAndNotes: (String, List<String>, String) -> Unit = { _, _, _ -> },
    onTagClick: (String) -> Unit = {},
    knownTags: List<String> = emptyList(),
    connectedThreadsHandle: String = "",
    onOpenThreadsSso: () -> Unit = {},
    heightFraction: Float = 0.78f,
    onResizeByDeltaFraction: (Float) -> Unit = {},
    onResetHeight: () -> Unit = {}
) {
    val context = LocalContext.current
    val accentColor = Color(event.color.hex)
    var editableTags by remember(event.id, event.tags) { mutableStateOf(event.tags) }
    var editableNotes by remember(event.id, event.customUserNotes) { mutableStateOf(event.customUserNotes) }
    var newTagText by remember(event.id) { mutableStateOf("") }
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(heightFraction.coerceIn(0.45f, 0.96f))
                .testTag("event_detail_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Draggable Top Resize Handle for Event Descriptor Panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentColor)
                        .pointerInput(event.id) {
                            detectTapGestures(onDoubleTap = { onResetHeight() })
                        }
                        .pointerInput(event.id) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                // Dragging upward expands the descriptor; dragging downward shrinks it
                                onResizeByDeltaFraction(-dragAmount / 900f)
                            }
                        }
                        .padding(top = 8.dp, bottom = 4.dp)
                        .testTag("resize_handle_event_descriptor_sheet"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.65f))
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                // Sunrise Event Color Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentColor)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onResizeByDeltaFraction(-0.08f) }
                                ) {
                                    Text("−", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onResizeByDeltaFraction(0.08f) }
                                ) {
                                    Text("+", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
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

                    // Auto-magically resolves any Google Maps link in the event into a live Mini Map
                    EventMiniMapCard(event = event)

                    // Show every calendar color pill this event belongs to
                    val assignedCalendars = remember(event.platform, event.tags, event.additionalCalendarIds) {
                        resolveCalendarDotColors(event)
                    }
                    if (assignedCalendars.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CALENDARS (${assignedCalendars.size})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextSecondary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                assignedCalendars.forEach { (label, hex) ->
                                    Surface(
                                        color = Color(hex).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                            )
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(hex)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (event.attendees.isNotEmpty()) {
                        val isWorkEvent = event.tags.contains("#work") || event.tags.contains("#exchange")
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "PEOPLE & ATTENDEES (${event.attendees.size})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SunriseTextSecondary
                            )
                            event.attendees.forEach { person ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    com.droid.sunrisecalendar.ui.components.PersonAvatarBadge(
                                        name = person,
                                        sizeDp = 30,
                                        isWorkProfile = isWorkEvent
                                    )
                                    Text(
                                        text = person,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SunriseTextPrimary
                                    )
                                }
                            }
                        }
                    }

                    val resolvedExternalLink = remember(event) {
                        ExternalEventLinkLauncher.resolveEventLink(event)
                    }
                    val platformAccentColor = Color(event.platform.brandColorHex)

                    if (event.meetingUrl.isNotBlank() || event.socialHandle.isNotBlank()) {
                        Surface(
                            color = platformAccentColor.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ExternalEventLinkLauncher.launchEvent(context, event) }
                                .testTag("detail_clickable_event_url")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = platformAccentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = listOf(event.socialHandle, event.meetingUrl)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = platformAccentColor,
                                    textDecoration = TextDecoration.Underline,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = resolvedExternalLink.actionLabel,
                                    tint = platformAccentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Direct External Platform & Threads SSO Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { ExternalEventLinkLauncher.launchEvent(context, event) },
                            colors = ButtonDefaults.buttonColors(containerColor = platformAccentColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_open_external_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = resolvedExternalLink.actionLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (connectedThreadsHandle.isBlank()) {
                                    onOpenThreadsSso()
                                } else {
                                    runCatching {
                                        val encoded = java.net.URLEncoder.encode(
                                            "${event.title} · ${event.date} ${event.location}".trim(),
                                            "UTF-8"
                                        )
                                        val intent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://www.threads.net/intent/post?text=$encoded")
                                        ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
                                        context.startActivity(intent)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_threads_sso_button")
                        ) {
                            Text(
                                text = if (connectedThreadsHandle.isBlank()) "Threads SSO" else "Share on Threads",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C4DFF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val isDarkDetail = com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme.current
                    if (event.driveAttachments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Google Drive Attachments (${event.driveAttachments.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkDetail) Color(0xFF93C5FD) else Color(0xFF1967D2)
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                event.driveAttachments.forEach { fileName ->
                                    Surface(
                                        color = if (isDarkDetail) Color(0xFF1E3A5F) else Color(0xFFE8F0FE),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "📎 $fileName",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDarkDetail) Color(0xFFBFDBFE) else Color(0xFF1967D2),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (event.platform == IntegrationPlatform.TASKS) {
                        Surface(
                            color = if (isDarkDetail) Color(0xFF133B37) else Color(0xFFE0F2F1),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Google Calendar Tasks · List: ${event.googleTaskListName} · ${if (event.isCompleted) "Completed ✓" else "Active Task"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkDetail) Color(0xFF80CBC4) else Color(0xFF00796B),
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

                    // Tags & personal notes (user modifications, preserved across cloud syncs)
                    Text(
                        text = "Tags & My Notes" + if (event.isModifiedByUser) " · edited by you" else "",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        editableTags.forEach { tag ->
                            SunriseHashtagChip(
                                tag = tag,
                                accentColor = accentColor,
                                isSelected = true,
                                fontSize = 11.sp,
                                cornerRadiusDp = 10,
                                onClick = { onTagClick(tag) },
                                onRemove = { editableTags = editableTags - tag }
                            )
                        }
                        knownTags.filter { it !in editableTags }.take(6).forEach { tag ->
                            SunriseHashtagChip(
                                tag = tag,
                                accentColor = accentColor,
                                isSelected = false,
                                prefix = "+ ",
                                fontSize = 11.sp,
                                cornerRadiusDp = 10,
                                onClick = { editableTags = editableTags + tag }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTagText,
                            onValueChange = { newTagText = it },
                            label = { Text("New tag") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("detail_tag_input")
                        )
                        TextButton(onClick = {
                            val t = newTagText.trim().lowercase(Locale.US)
                            if (t.isNotEmpty()) editableTags = (editableTags + if (t.startsWith("#")) t else "#$t").distinct()
                            newTagText = ""
                        }) { Text("Add") }
                    }
                    OutlinedTextField(
                        value = editableNotes,
                        onValueChange = { editableNotes = it },
                        label = { Text("My notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (editableTags != event.tags || editableNotes != event.customUserNotes || newTagText.isNotBlank()) {
                        Button(
                            onClick = {
                                val pending = newTagText.trim().lowercase(Locale.US)
                                val finalTags = if (pending.isEmpty()) editableTags else (editableTags + if (pending.startsWith("#")) pending else "#$pending").distinct()
                                onSaveTagsAndNotes(event.id, finalTags, editableNotes)
                                newTagText = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                            modifier = Modifier.testTag("detail_save_tags_button")
                        ) { Text("Save tags & notes") }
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventEditorDialog(
    initialDate: LocalDate,
    editingEvent: CalendarEvent?,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit,
    initialEntryType: CreationEntryType = CreationEntryType.EVENT,
    initialPlatform: IntegrationPlatform? = null,
    initialStartTime: LocalTime? = null,
    defaultDurationMinutes: Int = 60,
    defaultReminderMinutes: Int = 15,
    knownTags: List<String> = emptyList(),
    suggestedContacts: List<String> = emptyList(),
    connectedThreadsHandle: String = "",
    connectedFacebookHandle: String = "",
    onOpenThreadsSso: () -> Unit = {},
    onOpenFacebookEventsSync: () -> Unit = {},
    syncedAccounts: List<com.droid.sunrisecalendar.model.PlatformAccount> = emptyList(),
    customCalendars: List<com.droid.sunrisecalendar.model.CustomCalendarInfo> = emptyList(),
    onCreateCustomCalendar: (name: String, colorHex: Long) -> com.droid.sunrisecalendar.model.CustomCalendarInfo? = { _, _ -> null },
    prefill: com.droid.sunrisecalendar.data.CalendarInsertPrefill? = null
) {
    val computedStart = editingEvent?.startTime ?: prefill?.startTime ?: initialStartTime ?: LocalTime.of(10, 0)
    val computedEnd = editingEvent?.endTime ?: prefill?.endTime?.takeIf { it.isAfter(computedStart) } ?: run {
        val candidate = computedStart.plusMinutes(defaultDurationMinutes.toLong())
        if (candidate.isBefore(computedStart)) LocalTime.of(23, 59) else candidate
    }
    val resolvedPlatform = editingEvent?.platform
        ?: initialPlatform
        ?: if (initialEntryType == CreationEntryType.TASK) IntegrationPlatform.TASKS else IntegrationPlatform.GOOGLE_CALENDAR
    val resolvedColor = editingEvent?.color ?: when (resolvedPlatform) {
        IntegrationPlatform.GOOGLE_CALENDAR -> EventColor.GOOGLE_BLUE
        IntegrationPlatform.MICROSOFT -> EventColor.MICROSOFT_BLUE
        IntegrationPlatform.FACEBOOK -> EventColor.FACEBOOK_BLUE
        IntegrationPlatform.THREADS -> EventColor.THREADS_VIOLET
        IntegrationPlatform.BIRTHDAYS -> EventColor.ROSE_BERRY
        IntegrationPlatform.HOLIDAYS -> EventColor.HOLIDAY_GREEN
        IntegrationPlatform.TASKS -> EventColor.EMERALD_TEAL
    }
    var entryType by remember { mutableStateOf(editingEvent?.entryType ?: initialEntryType) }
    var title by remember { mutableStateOf(editingEvent?.title ?: prefill?.title ?: "") }
    var description by remember { mutableStateOf(editingEvent?.description ?: prefill?.description ?: "") }
    var dateIso by remember { mutableStateOf((editingEvent?.date ?: prefill?.date ?: initialDate).toString()) }
    var startText by remember { mutableStateOf(computedStart.toString()) }
    var endText by remember { mutableStateOf(computedEnd.toString()) }
    var isAllDay by remember { mutableStateOf(editingEvent?.isAllDay ?: prefill?.isAllDay ?: false) }
    var location by remember { mutableStateOf(editingEvent?.location ?: prefill?.location ?: "") }
    var guestsText by remember { mutableStateOf(editingEvent?.attendees?.joinToString(", ") ?: "") }
    var meetingUrl by remember { mutableStateOf(editingEvent?.meetingUrl ?: "") }
    var socialHandle by remember {
        mutableStateOf(
            editingEvent?.socialHandle ?: when (resolvedPlatform) {
                IntegrationPlatform.THREADS -> connectedThreadsHandle
                IntegrationPlatform.FACEBOOK -> connectedFacebookHandle
                else -> ""
            }
        )
    }
    var reminderMinutes by remember { mutableStateOf(editingEvent?.reminderMinutes ?: defaultReminderMinutes) }
    var selectedPlatform by remember {
        val prefillPlat = prefill?.calendarId?.takeIf { it.isNotBlank() }?.let { cid ->
            IntegrationPlatform.entries.firstOrNull { it.name.equals(cid, ignoreCase = true) }
        }
        mutableStateOf(prefillPlat ?: resolvedPlatform)
    }
    var selectedColor by remember { mutableStateOf(resolvedColor) }
    var additionalCalendarIds by remember {
        val initial = editingEvent?.let { extractAdditionalCalendarIds(it) }.orEmpty().toMutableSet()
        val prefillCal = prefill?.calendarId?.takeIf { it.isNotBlank() }
        if (prefillCal != null && IntegrationPlatform.entries.none { it.name.equals(prefillCal, ignoreCase = true) }) {
            initial.add(prefillCal)
        }
        mutableStateOf(initial.toSet())
    }
    var selectedRecurrence by remember {
        mutableStateOf(editingEvent?.recurrence ?: if (initialEntryType == CreationEntryType.SERIES) RecurrenceRule.WEEKLY else RecurrenceRule.NONE)
    }
    var seriesInterval by remember { mutableStateOf((editingEvent?.seriesInterval ?: 1).toString()) }
    var seriesDays by remember { mutableStateOf(editingEvent?.seriesDaysOfWeek?.toSet() ?: emptySet()) }
    var seriesEnd by remember { mutableStateOf(editingEvent?.seriesEndCondition ?: SeriesEndCondition.NEVER) }
    var seriesEndDate by remember { mutableStateOf(editingEvent?.seriesEndDateIso ?: initialDate.plusMonths(3).toString()) }
    var seriesCount by remember { mutableStateOf((editingEvent?.seriesMaxOccurrences ?: 10).toString()) }
    var visibility by remember { mutableStateOf(editingEvent?.visibility ?: EventVisibility.DEFAULT) }
    var availability by remember { mutableStateOf(editingEvent?.availability ?: EventAvailability.BUSY) }
    var taskList by remember { mutableStateOf(editingEvent?.googleTaskListName ?: "My Tasks") }
    var taskPriority by remember { mutableStateOf(editingEvent?.taskPriority ?: TaskPriority.NORMAL) }
    var tags by remember {
        mutableStateOf(
            editingEvent?.tags ?: when (resolvedPlatform) {
                IntegrationPlatform.FACEBOOK -> listOf("#facebook-events")
                IntegrationPlatform.THREADS -> listOf("#threads")
                else -> emptyList()
            }
        )
    }
    var tagInput by remember { mutableStateOf("") }
    var customNotes by remember { mutableStateOf(editingEvent?.customUserNotes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun parseTime(text: String): LocalTime? = CalendarDateUtils.parseFlexibleTime(text)

    fun addTag(raw: String) {
        val cleaned = raw.split(",", " ").map { it.trim() }.filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it.lowercase(Locale.US) else "#${it.lowercase(Locale.US)}" }
        tags = (tags + cleaned).distinct()
        tagInput = ""
    }

    val scrollState = rememberScrollState()
    val isTask = entryType == CreationEntryType.TASK
    val isSeries = entryType == CreationEntryType.SERIES

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = com.droid.sunrisecalendar.ui.theme.SunriseCardSurface,
            modifier = Modifier.fillMaxWidth().testTag("event_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingEvent == null) "New ${entryType.label}" else "Edit ${entryType.label}",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Event / Task / Recurring Series switcher (Google Calendar style)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CreationEntryType.entries.forEach { type ->
                        FilterChip(
                            selected = entryType == type,
                            onClick = {
                                entryType = type
                                when (type) {
                                    CreationEntryType.TASK -> {
                                        selectedPlatform = IntegrationPlatform.TASKS
                                        selectedColor = EventColor.EMERALD_TEAL
                                    }
                                    CreationEntryType.SERIES -> {
                                        if (selectedRecurrence == RecurrenceRule.NONE) selectedRecurrence = RecurrenceRule.WEEKLY
                                        if (selectedPlatform == IntegrationPlatform.TASKS) selectedPlatform = IntegrationPlatform.GOOGLE_CALENDAR
                                    }
                                    CreationEntryType.EVENT -> {
                                        if (selectedPlatform == IntegrationPlatform.TASKS) selectedPlatform = IntegrationPlatform.GOOGLE_CALENDAR
                                    }
                                }
                            },
                            label = { Text(type.label, fontSize = 12.sp) },
                            modifier = Modifier.testTag("entry_type_${type.name}")
                        )
                    }
                }
                Text(entryType.subtitle, fontSize = 11.sp, color = SunriseTextSecondary)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text(if (isTask) "Task title" else "Add title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
                )

                if (!isTask) {
                    EditorSectionLabel("Calendar & Multi-Calendar Sync")
                    MultiCalendarPickerSection(
                        selectedPlatform = selectedPlatform,
                        selectedColor = selectedColor,
                        additionalCalendarIds = additionalCalendarIds,
                        syncedAccounts = syncedAccounts,
                        customCalendars = customCalendars,
                        onSelectPrimaryPlatform = { platform ->
                            selectedPlatform = platform
                            selectedColor = when (platform) {
                                IntegrationPlatform.GOOGLE_CALENDAR -> EventColor.GOOGLE_BLUE
                                IntegrationPlatform.MICROSOFT -> EventColor.MICROSOFT_BLUE
                                IntegrationPlatform.FACEBOOK -> EventColor.FACEBOOK_BLUE
                                IntegrationPlatform.THREADS -> EventColor.THREADS_VIOLET
                                IntegrationPlatform.BIRTHDAYS -> EventColor.ROSE_BERRY
                                IntegrationPlatform.HOLIDAYS -> EventColor.HOLIDAY_GREEN
                                IntegrationPlatform.TASKS -> EventColor.EMERALD_TEAL
                            }
                            if (platform == IntegrationPlatform.THREADS && socialHandle.isBlank() && connectedThreadsHandle.isNotBlank()) {
                                socialHandle = connectedThreadsHandle
                            } else if (platform == IntegrationPlatform.FACEBOOK && socialHandle.isBlank() && connectedFacebookHandle.isNotBlank()) {
                                socialHandle = connectedFacebookHandle
                            }
                        },
                        onSelectPrimaryColor = { selectedColor = it },
                        onToggleAdditionalCalendar = { calId ->
                            additionalCalendarIds = if (calId in additionalCalendarIds) {
                                additionalCalendarIds - calId
                            } else {
                                additionalCalendarIds + calId
                            }
                        },
                        onCreateCustomCalendar = onCreateCustomCalendar
                    )

                    // Contextual Threads SSO / FB Events plumbing right inside the Event Editor
                    val isDarkEditor = com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme.current
                    if (selectedPlatform == IntegrationPlatform.THREADS) {
                        Surface(
                            color = if (isDarkEditor) Color(0xFF2B2145) else Color(0xFFF3EEFF),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (connectedThreadsHandle.isNotBlank()) {
                                        "Threads SSO Active · $connectedThreadsHandle"
                                    } else {
                                        "Sign in with Threads SSO to link your @handle"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkEditor) Color(0xFFD1C4E9) else Color(0xFF5E35B1),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onOpenThreadsSso,
                                    modifier = Modifier.testTag("editor_connect_threads_sso_button")
                                ) {
                                    Text(
                                        text = if (connectedThreadsHandle.isNotBlank()) "Manage" else "Threads SSO",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkEditor) Color(0xFFB388FF) else Color(0xFF7C4DFF)
                                    )
                                }
                            }
                        }
                    } else if (selectedPlatform == IntegrationPlatform.FACEBOOK) {
                        Surface(
                            color = if (isDarkEditor) Color(0xFF1A2F4F) else Color(0xFFE7F0FE),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (connectedFacebookHandle.isNotBlank()) {
                                        "FB Events Linked · $connectedFacebookHandle"
                                    } else {
                                        "Log into Facebook in-app to sync your FB Events Calendar"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkEditor) Color(0xFF93C5FD) else Color(0xFF1565C0),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onOpenFacebookEventsSync,
                                    modifier = Modifier.testTag("editor_connect_fb_events_button")
                                ) {
                                    Text(
                                        text = "Sync FB Events",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1877F2)
                                    )
                                }
                            }
                        }
                    }
                }

                // Date & time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isTask) "All day (no due time)" else "All day", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
                }
                var showYearDatePicker by remember { mutableStateOf(false) }
                var showStartRolodex by remember { mutableStateOf(false) }
                var showEndRolodex by remember { mutableStateOf(false) }
                if (showYearDatePicker) {
                    val parsedInitial = runCatching { LocalDate.parse(dateIso.trim()) }.getOrElse { initialDate }
                    YearCalendarMiniPickerDialog(
                        initialDate = parsedInitial,
                        today = LocalDate.now(),
                        onSelectDate = { picked ->
                            dateIso = picked.toString()
                            validationError = null
                        },
                        onDismiss = { showYearDatePicker = false }
                    )
                }
                if (showStartRolodex) {
                    val initial = parseTime(startText) ?: LocalTime.of(10, 0)
                    RolodexTimePickerDialog(
                        title = if (isTask) "Select Due Time" else "Select Start Time",
                        initialTime = initial,
                        use24HourTime = CalendarDateUtils.defaultUse24HourTime,
                        onConfirm = { picked ->
                            val previousStart = parseTime(startText)
                            val previousEnd = parseTime(endText)
                            startText = String.format(Locale.US, "%02d:%02d", picked.hour, picked.minute)
                            if (!isTask && previousStart != null && previousEnd != null && previousEnd.isAfter(previousStart)) {
                                val durationMins = java.time.Duration.between(previousStart, previousEnd).toMinutes().coerceAtLeast(15L)
                                val newEnd = picked.plusMinutes(durationMins).let { if (it.isBefore(picked)) LocalTime.of(23, 59) else it }
                                endText = String.format(Locale.US, "%02d:%02d", newEnd.hour, newEnd.minute)
                            }
                            validationError = null
                        },
                        onDismiss = { showStartRolodex = false }
                    )
                }
                if (showEndRolodex) {
                    val initial = parseTime(endText) ?: (parseTime(startText)?.plusHours(1) ?: LocalTime.of(11, 0))
                    RolodexTimePickerDialog(
                        title = "Select End Time",
                        initialTime = initial,
                        use24HourTime = CalendarDateUtils.defaultUse24HourTime,
                        onConfirm = { picked ->
                            endText = String.format(Locale.US, "%02d:%02d", picked.hour, picked.minute)
                            validationError = null
                        },
                        onDismiss = { showEndRolodex = false }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it; validationError = null },
                        label = { Text(if (isTask) "Due date" else "Date (YYYY-MM-DD)") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { showYearDatePicker = true },
                                modifier = Modifier.testTag("editor_open_year_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Open Mini Calendar & Year Picker",
                                    tint = SunriseCoral
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .clickable { showYearDatePicker = true }
                            .testTag("editor_date_input")
                    )
                    if (!isAllDay) {
                        val displayStart = parseTime(startText)?.let { CalendarDateUtils.formatTime(it) } ?: startText
                        OutlinedTextField(
                            value = displayStart,
                            onValueChange = { startText = it; validationError = null },
                            label = { Text(if (isTask) "Due" else "Start") },
                            singleLine = true,
                            readOnly = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = { showStartRolodex = true },
                                    modifier = Modifier.testTag("editor_open_start_rolodex")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = "Open Rolodex time picker for start time",
                                        tint = SunriseCoral
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showStartRolodex = true }
                                .testTag("editor_start_input")
                        )
                        if (!isTask) {
                            val displayEnd = parseTime(endText)?.let { CalendarDateUtils.formatTime(it) } ?: endText
                            OutlinedTextField(
                                value = displayEnd,
                                onValueChange = { endText = it; validationError = null },
                                label = { Text("End") },
                                singleLine = true,
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showEndRolodex = true },
                                        modifier = Modifier.testTag("editor_open_end_rolodex")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = "Open Rolodex time picker for end time",
                                            tint = SunriseCoral
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showEndRolodex = true }
                                    .testTag("editor_end_input")
                            )
                        }
                    }
                }

                // Recurrence / series
                EditorSectionLabel(if (isSeries) "Series repeat rule" else "Repeat")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RecurrenceRule.entries.filter { !isSeries || it != RecurrenceRule.NONE }.forEach { rule ->
                        FilterChip(
                            selected = selectedRecurrence == rule,
                            onClick = {
                                selectedRecurrence = rule
                                if (rule != RecurrenceRule.NONE && entryType == CreationEntryType.EVENT) entryType = CreationEntryType.SERIES
                            },
                            label = { Text(rule.label, fontSize = 11.sp) }
                        )
                    }
                }
                if (selectedRecurrence != RecurrenceRule.NONE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = seriesInterval,
                            onValueChange = { seriesInterval = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Every N") },
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                        Text("interval for the series (1 = every period)", fontSize = 11.sp, color = SunriseTextSecondary)
                    }
                    if (selectedRecurrence == RecurrenceRule.WEEKLY || selectedRecurrence == RecurrenceRule.BIWEEKLY) {
                        Text("Repeat on", fontSize = 11.sp, color = SunriseTextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            DayOfWeek.entries.forEach { dow ->
                                FilterChip(
                                    selected = dow in seriesDays,
                                    onClick = { seriesDays = if (dow in seriesDays) seriesDays - dow else seriesDays + dow },
                                    label = { Text(dow.getDisplayName(java.time.format.TextStyle.SHORT, Locale.US), fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                    Text("Series ends", fontSize = 11.sp, color = SunriseTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SeriesEndCondition.entries.forEach { cond ->
                            FilterChip(
                                selected = seriesEnd == cond,
                                onClick = { seriesEnd = cond },
                                label = { Text(cond.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    when (seriesEnd) {
                        SeriesEndCondition.ON_DATE -> OutlinedTextField(
                            value = seriesEndDate,
                            onValueChange = { seriesEndDate = it },
                            label = { Text("End date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SeriesEndCondition.AFTER_OCCURRENCES -> OutlinedTextField(
                            value = seriesCount,
                            onValueChange = { seriesCount = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Number of occurrences") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SeriesEndCondition.NEVER -> {}
                    }
                }

                if (isTask) {
                    OutlinedTextField(
                        value = taskList,
                        onValueChange = { taskList = it },
                        label = { Text("Task list") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    EditorSectionLabel("Priority")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(selected = taskPriority == p, onClick = { taskPriority = p }, label = { Text(p.label, fontSize = 11.sp) })
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = guestsText,
                        onValueChange = { guestsText = it },
                        label = { Text("Guests (comma-separated emails or names)") },
                        modifier = Modifier.fillMaxWidth().testTag("editor_guests_input")
                    )
                    val currentGuests = guestsText.split(",").map { it.trim().lowercase(Locale.US) }.filter { it.isNotEmpty() }.toSet()
                    val addedGuestItems = guestsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (addedGuestItems.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            addedGuestItems.forEach { guest ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        val remaining = addedGuestItems.filterNot { it.equals(guest, ignoreCase = true) }
                                        guestsText = remaining.joinToString(", ")
                                    },
                                    leadingIcon = {
                                        com.droid.sunrisecalendar.ui.components.PersonAvatarBadge(
                                            name = guest,
                                            sizeDp = 22,
                                            isWorkProfile = tags.contains("#work") || tags.contains("#exchange")
                                        )
                                    },
                                    label = { Text("$guest ×", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                    val availableContacts = suggestedContacts.filter { it.trim().lowercase(Locale.US) !in currentGuests }.take(8)
                    if (availableContacts.isNotEmpty()) {
                        Text(
                            text = "Synced Outlook & Google Contacts (tap to invite)",
                            fontSize = 10.sp,
                            color = SunriseTextSecondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableContacts.forEach { contact ->
                                AssistChip(
                                    onClick = {
                                        guestsText = if (guestsText.isBlank()) contact else "${guestsText.trim().trimEnd(',')}, $contact"
                                    },
                                    label = { Text("+ $contact", fontSize = 10.sp) },
                                    modifier = Modifier.testTag("editor_contact_chip_$contact")
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location or Google Maps link (auto-renders mini map)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("editor_location_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = meetingUrl,
                            onValueChange = { meetingUrl = it },
                            label = { Text("Video conferencing link") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = socialHandle,
                            onValueChange = { socialHandle = it },
                            label = { Text("Organizer / account") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    EditorSectionLabel("Show as")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventAvailability.entries.forEach { a ->
                            FilterChip(selected = availability == a, onClick = { availability = a }, label = { Text(a.label, fontSize = 11.sp) })
                        }
                    }
                    EditorSectionLabel("Visibility")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventVisibility.entries.forEach { v ->
                            FilterChip(selected = visibility == v, onClick = { visibility = v }, label = { Text(v.label, fontSize = 11.sp) })
                        }
                    }
                }

                EditorSectionLabel("Notification (toast + status bar alert)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 10, 15, 30, 60, 1440).forEach { mins ->
                        FilterChip(
                            selected = reminderMinutes == mins,
                            onClick = { reminderMinutes = mins },
                            label = {
                                Text(
                                    when (mins) { 0 -> "At start"; 60 -> "1 hour"; 1440 -> "1 day"; else -> "$mins min" } + " before",
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                // Tags
                EditorSectionLabel("Tags")
                val editorTagAccent = Color(if (isTask) EventColor.EMERALD_TEAL.hex else selectedColor.hex)
                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tags.forEach { tag ->
                            SunriseHashtagChip(
                                tag = tag,
                                accentColor = editorTagAccent,
                                isSelected = true,
                                fontSize = 11.sp,
                                cornerRadiusDp = 10,
                                onClick = { tags = tags - tag },
                                onRemove = { tags = tags - tag }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        label = { Text("Add tag (e.g. #work)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("editor_tag_input")
                    )
                    TextButton(onClick = { if (tagInput.isNotBlank()) addTag(tagInput) }, modifier = Modifier.testTag("editor_add_tag_button")) {
                        Text("Add")
                    }
                }
                val suggestions = knownTags.filter { it !in tags }.take(10)
                if (suggestions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.forEach { tag ->
                            SunriseHashtagChip(
                                tag = tag,
                                accentColor = editorTagAccent,
                                isSelected = false,
                                prefix = "+ ",
                                fontSize = 11.sp,
                                cornerRadiusDp = 10,
                                onClick = { addTag(tag) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customNotes,
                    onValueChange = { customNotes = it },
                    label = { Text("My private notes (kept across cloud syncs)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isTask) {
                    EditorSectionLabel("Color")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                }

                validationError?.let {
                    Text(it, fontSize = 12.sp, color = Color(0xFFD32F2F), modifier = Modifier.testTag("editor_validation_error"))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (tagInput.isNotBlank()) addTag(tagInput)
                            val parsedDate = runCatching { LocalDate.parse(dateIso.trim()) }.getOrNull()
                            val start = if (isAllDay) LocalTime.MIDNIGHT else parseTime(startText)
                            val end = when {
                                isAllDay -> LocalTime.of(23, 59)
                                isTask -> start?.plusMinutes(30)?.let { if (it.isBefore(start)) LocalTime.of(23, 59) else it }
                                else -> parseTime(endText)
                            }
                            validationError = when {
                                title.isBlank() -> "Please add a title"
                                parsedDate == null -> "Date must be YYYY-MM-DD"
                                start == null || end == null -> "Times must be HH:MM (24-hour)"
                                !isAllDay && !isTask && !end.isAfter(start) -> "End time must be after start time"
                                else -> null
                            }
                            if (validationError != null) return@Button
                            val recurrence = selectedRecurrence
                            onSave(
                                (editingEvent ?: CalendarEvent(
                                    id = "", title = "", description = "", date = parsedDate!!,
                                    startTime = start!!, endTime = end!!
                                )).copy(
                                    id = editingEvent?.id?.substringBefore("_") ?: "",
                                    title = title.trim(),
                                    description = description.trim(),
                                    date = parsedDate!!,
                                    startTime = start!!,
                                    endTime = end!!,
                                    isAllDay = isAllDay,
                                    location = if (isTask) "Google Tasks · ${taskList.trim().ifBlank { "My Tasks" }}" else location.trim(),
                                    platform = if (isTask) IntegrationPlatform.TASKS else selectedPlatform,
                                    color = if (isTask) EventColor.EMERALD_TEAL else selectedColor,
                                    recurrence = recurrence,
                                    socialHandle = socialHandle.trim(),
                                    meetingUrl = meetingUrl.trim(),
                                    attendees = guestsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                    reminderMinutes = reminderMinutes,
                                    googleTaskListName = taskList.trim().ifBlank { "My Tasks" },
                                    tags = encodeCalendarTags(tags, additionalCalendarIds.toList()),
                                    additionalCalendarIds = additionalCalendarIds.toList(),
                                    customUserNotes = customNotes.trim(),
                                    entryType = if (!isTask && recurrence != RecurrenceRule.NONE) CreationEntryType.SERIES else entryType,
                                    seriesInterval = seriesInterval.toIntOrNull()?.coerceIn(1, 99) ?: 1,
                                    seriesDaysOfWeek = seriesDays.sortedBy { it.value },
                                    seriesEndCondition = seriesEnd,
                                    seriesEndDateIso = if (seriesEnd == SeriesEndCondition.ON_DATE) seriesEndDate.trim() else "",
                                    seriesMaxOccurrences = seriesCount.toIntOrNull()?.coerceIn(1, 400) ?: 10,
                                    visibility = visibility,
                                    availability = availability,
                                    taskPriority = taskPriority
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                        modifier = Modifier.testTag("editor_save_button")
                    ) {
                        Text("Save ${entryType.label}")
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSectionLabel(text: String) {
    Text(text = text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SunriseTextSecondary)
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
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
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
                            text = "Golden Calendar Connected Apps",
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
                    text = "Toggle social & calendar integrations to blend Google Calendar events, Facebook Events, Threads live spaces, birthdays, and tasks into one unified Golden Calendar stream.",
                    fontSize = 12.sp,
                    color = SunriseTextSecondary
                )

                accounts.forEach { account ->
                    val brandColor = Color(account.platform.brandColorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow)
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
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = account.platform.loginButtonLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = brandColor,
                                    modifier = Modifier.clickable { onOpenLoginPrompt(account.platform) }
                                )
                                Surface(
                                    color = brandColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            ExternalEventLinkLauncher.launchPlatform(
                                                context = context,
                                                platform = account.platform,
                                                accountHandle = account.accountHandle
                                            )
                                        }
                                        .testTag("connected_hub_open_${account.platform.name}")
                                ) {
                                    Text(
                                        text = "Open ↗",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = brandColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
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
