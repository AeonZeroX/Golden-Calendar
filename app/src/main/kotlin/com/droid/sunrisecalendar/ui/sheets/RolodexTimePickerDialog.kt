package com.droid.sunrisecalendar.ui.sheets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.ui.theme.SunriseAmber
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import java.time.LocalTime
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Tactile Rolodex / Wheel Time Picker dialog for adding or editing Golden Calendar events.
 * Supports both 12-hour (1–12 + 00–59 + AM/PM) and 24-hour (00–23 + 00–59) modes with
 * snap-scrolling wheel drums, tap-to-jump rows, and quick time preset chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RolodexTimePickerDialog(
    title: String = "Select Time",
    initialTime: LocalTime,
    use24HourTime: Boolean = CalendarDateUtils.defaultUse24HourTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    var is24Hour by remember(use24HourTime) { mutableStateOf(use24HourTime) }
    var selectedHour24 by remember(initialTime) { mutableIntStateOf(initialTime.hour) }
    var selectedMinute by remember(initialTime) { mutableIntStateOf(initialTime.minute) }

    val currentLocalTime = LocalTime.of(selectedHour24.coerceIn(0, 23), selectedMinute.coerceIn(0, 59))
    val formattedPreview = CalendarDateUtils.formatTime(currentLocalTime, use24Hour = is24Hour)

    val hours12 = remember { (1..12).toList() }
    val hours24 = remember { (0..23).toList() }
    val minutes = remember { (0..59).toList() }
    val periods = remember { listOf("AM", "PM") }

    val initialHour12Index = remember(selectedHour24) {
        val h12 = when {
            selectedHour24 == 0 -> 12
            selectedHour24 > 12 -> selectedHour24 - 12
            else -> selectedHour24
        }
        h12 - 1
    }
    val initialIsPm = selectedHour24 >= 12

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(horizontal = 8.dp)
                .testTag("rolodex_time_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Title, Active Time Display & 12H/24H Quick Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = SunriseCoral
                        )
                        Column {
                            Text(
                                text = title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formattedPreview,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = SunriseCoral,
                                modifier = Modifier.testTag("rolodex_selected_time_preview")
                            )
                        }
                    }

                    // Toggle between 12HR and 24HR inside the picker
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { is24Hour = !is24Hour }
                            .testTag("rolodex_toggle_24h")
                    ) {
                        Text(
                            text = if (is24Hour) "24HR" else "12HR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SunriseCoral,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Rolodex Wheel Drum Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Center highlight bar for active rolodex slot
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SunriseCoral.copy(alpha = 0.14f))
                            .border(1.dp, SunriseAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (is24Hour) {
                            RolodexWheelColumn(
                                items = hours24.map { it.toString().padStart(2, '0') },
                                initialIndex = selectedHour24.coerceIn(0, 23),
                                onSelectedIndexChanged = { selectedHour24 = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rolodex_wheel_hour24")
                            )
                        } else {
                            RolodexWheelColumn(
                                items = hours12.map { it.toString() },
                                initialIndex = initialHour12Index,
                                onSelectedIndexChanged = { idx ->
                                    val h12 = idx + 1
                                    val pm = selectedHour24 >= 12
                                    selectedHour24 = when {
                                        pm && h12 < 12 -> h12 + 12
                                        !pm && h12 == 12 -> 0
                                        else -> h12
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rolodex_wheel_hour12")
                            )
                        }

                        Text(
                            text = ":",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        RolodexWheelColumn(
                            items = minutes.map { it.toString().padStart(2, '0') },
                            initialIndex = selectedMinute.coerceIn(0, 59),
                            onSelectedIndexChanged = { selectedMinute = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rolodex_wheel_minute")
                        )

                        if (!is24Hour) {
                            Spacer(modifier = Modifier.width(6.dp))
                            RolodexWheelColumn(
                                items = periods,
                                initialIndex = if (initialIsPm) 1 else 0,
                                onSelectedIndexChanged = { periodIdx ->
                                    val wantsPm = periodIdx == 1
                                    if (wantsPm && selectedHour24 < 12) {
                                        selectedHour24 += 12
                                    } else if (!wantsPm && selectedHour24 >= 12) {
                                        selectedHour24 -= 12
                                    }
                                },
                                modifier = Modifier
                                    .width(72.dp)
                                    .testTag("rolodex_wheel_ampm")
                            )
                        }
                    }
                }

                // Quick Preset Time Chips
                val presets = remember {
                    listOf(
                        LocalTime.of(9, 0),
                        LocalTime.of(12, 0),
                        LocalTime.of(14, 0),
                        LocalTime.of(17, 30),
                        LocalTime.of(19, 0)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = currentLocalTime == preset,
                            onClick = {
                                selectedHour24 = preset.hour
                                selectedMinute = preset.minute
                            },
                            label = {
                                Text(
                                    CalendarDateUtils.formatTime(preset, use24Hour = is24Hour),
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("rolodex_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(LocalTime.of(selectedHour24.coerceIn(0, 23), selectedMinute.coerceIn(0, 59)))
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("rolodex_confirm_button")
                    ) {
                        Text("Set Time", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RolodexWheelColumn(
    items: List<String>,
    initialIndex: Int,
    onSelectedIndexChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemHeightDp = 44.dp
    val clampedInitial = initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = clampedInitial)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()

    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index
                ?.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                ?: clampedInitial
        }
    }

    LaunchedEffect(centerIndex) {
        onSelectedIndexChanged(centerIndex)
    }

    LaunchedEffect(clampedInitial) {
        if (centerIndex != clampedInitial) {
            listState.scrollToItem(clampedInitial)
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeightDp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeightDp * 3)
    ) {
        items(items.size) { index ->
            val distance = abs(index - centerIndex)
            val isSelected = distance == 0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeightDp)
                    .clickable {
                        scope.launch { listState.animateScrollToItem(index) }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = items[index],
                    fontSize = if (isSelected) 22.sp else 16.sp,
                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(if (isSelected) 1f else 0.48f)
                )
            }
        }
    }
}
