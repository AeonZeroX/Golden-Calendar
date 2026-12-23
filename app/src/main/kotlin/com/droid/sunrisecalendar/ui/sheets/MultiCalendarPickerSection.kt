package com.droid.sunrisecalendar.ui.sheets

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CustomCalendarInfo
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.PlatformAccount
import java.util.Locale

private const val CAL_TAG_PREFIX = "#cal:"

/** Merges additional calendar IDs into event tags cleanly as `#cal:<id>` for zero-migration SQLite persistence. */
fun encodeCalendarTags(baseTags: List<String>, additionalCalendarIds: List<String>): List<String> {
    val cleaned = baseTags.filterNot { it.startsWith(CAL_TAG_PREFIX, ignoreCase = true) }
    val calTags = additionalCalendarIds
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .map { "$CAL_TAG_PREFIX$it" }
    return (cleaned + calTags).distinct()
}

/** Extracts any additional calendar IDs attached to [event] via `additionalCalendarIds` or `#cal:<id>` tags. */
fun extractAdditionalCalendarIds(event: CalendarEvent): List<String> {
    val fromTags = event.tags
        .filter { it.startsWith(CAL_TAG_PREFIX, ignoreCase = true) }
        .map { it.substring(CAL_TAG_PREFIX.length).trim() }
        .filter { it.isNotBlank() }
    return (event.additionalCalendarIds + fromTags).distinct()
}

/** Resolves display labels & color hexes for every calendar an event belongs to (primary + additional). */
fun resolveCalendarDotColors(
    event: CalendarEvent,
    customCalendars: List<CustomCalendarInfo> = emptyList()
): List<Pair<String, Long>> {
    val result = mutableListOf<Pair<String, Long>>()
    result.add(event.platform.badgeLabel to event.platform.brandColorHex)
    extractAdditionalCalendarIds(event).forEach { id ->
        val plat = IntegrationPlatform.entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
        if (plat != null && plat != event.platform) {
            result.add(plat.badgeLabel to plat.brandColorHex)
        } else {
            val custom = customCalendars.firstOrNull { it.id.equals(id, ignoreCase = true) }
            if (custom != null) {
                result.add(custom.name to custom.colorHex)
            } else if (!id.equals(event.platform.name, ignoreCase = true)) {
                result.add(id.removePrefix("custom-").replace("-", " ") to event.color.hex)
            }
        }
    }
    return result.distinctBy { it.first.lowercase(Locale.US) }
}

/**
 * Dropdown Calendar Picker listing all synced calendars inside Golden Calendar (plus custom calendars),
 * inline "+ Add New Calendar" creator, and multi-calendar assignment chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiCalendarPickerSection(
    selectedPlatform: IntegrationPlatform,
    selectedColor: EventColor,
    additionalCalendarIds: Set<String>,
    syncedAccounts: List<PlatformAccount>,
    customCalendars: List<CustomCalendarInfo>,
    onSelectPrimaryPlatform: (IntegrationPlatform) -> Unit,
    onSelectPrimaryColor: (EventColor) -> Unit,
    onToggleAdditionalCalendar: (String) -> Unit,
    onCreateCustomCalendar: (name: String, colorHex: Long) -> CustomCalendarInfo?
) {
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showAddCalendarForm by remember { mutableStateOf(false) }
    var newCalName by remember { mutableStateOf("") }
    var newCalColor by remember { mutableStateOf(EventColor.SUNRISE_CORAL.hex) }

    val availablePlatforms = IntegrationPlatform.entries.filter { it != IntegrationPlatform.TASKS }
    val accountByPlatform = syncedAccounts.associateBy { it.platform }
    val primaryAccountLabel = accountByPlatform[selectedPlatform]?.accountHandle?.takeIf { it.isNotBlank() }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("editor_calendar_picker_section")
    ) {
        // Dropdown Trigger Box
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable { dropdownExpanded = true }
                    .testTag("editor_calendar_dropdown_trigger")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(selectedColor.hex))
                        )
                        Column {
                            Text(
                                text = if (selectedPlatform == IntegrationPlatform.FACEBOOK) "Facebook Events" else selectedPlatform.displayName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = primaryAccountLabel ?: "Synced in Golden Calendar",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Choose calendar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.84f)
            ) {
                availablePlatforms.forEach { platform ->
                    val acct = accountByPlatform[platform]
                    val isSelected = selectedPlatform == platform
                    DropdownMenuItem(
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(Color(platform.brandColorHex))
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    text = if (platform == IntegrationPlatform.FACEBOOK) "Facebook Events" else platform.displayName,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                if (acct != null) {
                                    Text(
                                        text = "${acct.syncedEventCount} events · ${acct.accountHandle.ifBlank { "Synced" }}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        trailingIcon = {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        },
                        onClick = {
                            onSelectPrimaryPlatform(platform)
                            dropdownExpanded = false
                        },
                        modifier = Modifier.testTag("calendar_dropdown_item_${platform.name}")
                    )
                }

                if (customCalendars.isNotEmpty()) {
                    HorizontalDivider()
                    customCalendars.forEach { cal ->
                        val isLinked = cal.id in additionalCalendarIds
                        DropdownMenuItem(
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(Color(cal.colorHex))
                                )
                            },
                            text = {
                                Column {
                                    Text(cal.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        if (isLinked) "Included on this event" else "Custom calendar",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            trailingIcon = {
                                if (isLinked) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            onClick = {
                                onToggleAdditionalCalendar(cal.id)
                                val matchingColor = EventColor.entries.minByOrNull {
                                    kotlin.math.abs((it.hex and 0xFFFFFFL) - (cal.colorHex and 0xFFFFFFL))
                                }
                                if (matchingColor != null && !isLinked) {
                                    onSelectPrimaryColor(matchingColor)
                                }
                                dropdownExpanded = false
                            }
                        )
                    }
                }

                HorizontalDivider()
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Add New Calendar…", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    onClick = {
                        dropdownExpanded = false
                        showAddCalendarForm = true
                    },
                    modifier = Modifier.testTag("calendar_dropdown_add_new")
                )
            }
        }

        // Inline "+ Add New Calendar" creator
        AnimatedVisibility(visible = showAddCalendarForm) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create New Calendar", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    OutlinedTextField(
                        value = newCalName,
                        onValueChange = { newCalName = it },
                        label = { Text("Calendar name (e.g. Sports, Side Project)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_calendar_name_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventColor.entries.forEach { ec ->
                            val picked = newCalColor == ec.hex
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(ec.hex))
                                    .border(
                                        width = if (picked) 2.5.dp else 1.dp,
                                        color = if (picked) MaterialTheme.colorScheme.onSurface else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { newCalColor = ec.hex }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showAddCalendarForm = false; newCalName = "" }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (newCalName.isNotBlank()) {
                                    val created = onCreateCustomCalendar(newCalName.trim(), newCalColor)
                                    if (created != null && created.id !in additionalCalendarIds) {
                                        onToggleAdditionalCalendar(created.id)
                                    }
                                    newCalName = ""
                                    showAddCalendarForm = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(newCalColor)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("new_calendar_create_button")
                        ) {
                            Text("Create & Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Multi-calendar chips: attach event to additional calendars too
        Text(
            text = "Also show in calendars (optional):",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.testTag("editor_additional_calendars_row")
        ) {
            availablePlatforms.filter { it != selectedPlatform }.forEach { platform ->
                val selected = platform.name in additionalCalendarIds
                FilterChip(
                    selected = selected,
                    onClick = { onToggleAdditionalCalendar(platform.name) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(platform.brandColorHex))
                        )
                    },
                    label = {
                        Text(
                            if (platform == IntegrationPlatform.FACEBOOK) "FB Events" else platform.badgeLabel,
                            fontSize = 10.sp
                        )
                    },
                    modifier = Modifier.testTag("additional_cal_chip_${platform.name}")
                )
            }
            customCalendars.forEach { cal ->
                val selected = cal.id in additionalCalendarIds
                FilterChip(
                    selected = selected,
                    onClick = { onToggleAdditionalCalendar(cal.id) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(cal.colorHex))
                        )
                    },
                    label = { Text(cal.name, fontSize = 10.sp) },
                    modifier = Modifier.testTag("additional_cal_chip_${cal.id}")
                )
            }
        }
    }
}
