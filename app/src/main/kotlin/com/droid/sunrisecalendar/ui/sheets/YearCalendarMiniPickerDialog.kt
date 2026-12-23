package com.droid.sunrisecalendar.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Mini Calendar embedded inside a full Year Calendar Picker.
 * Triggered whenever the user clicks a date in a date picker, taps the displayed date/month
 * header, or opens the `goldencalendar://yearpicker/<yyyy-mm-dd>` intent.
 *
 * Always starts weeks on Sunday so every date aligns accurately with its true day of week.
 */
@Composable
fun YearCalendarMiniPickerDialog(
    initialDate: LocalDate,
    today: LocalDate = LocalDate.now(),
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var displayedYear by remember(initialDate) { mutableIntStateOf(initialDate.year) }
    var focusedMonth by remember(initialDate) { mutableStateOf(initialDate.month) }
    var draftSelectedDate by remember(initialDate) { mutableStateOf(initialDate) }

    val activeYearMonth = remember(displayedYear, focusedMonth) { YearMonth.of(displayedYear, focusedMonth) }
    val miniGrid = remember(activeYearMonth) {
        CalendarDateUtils.getMonthGridDates(activeYearMonth, startWeekOnMonday = false)
    }
    val dayHeaders = remember(miniGrid) {
        miniGrid.take(7).map { it.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.US) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp)
                .testTag("year_calendar_mini_picker_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: Year Picker Title + Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = SunriseCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Year & Mini Calendar",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SunriseTextPrimary
                            )
                            Text(
                                text = "Today: ${today.month.getDisplayName(TextStyle.SHORT, Locale.US)} ${today.dayOfMonth}, ${today.year}",
                                fontSize = 11.sp,
                                color = SunriseTextSecondary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                displayedYear = today.year
                                focusedMonth = today.month
                                draftSelectedDate = today
                            },
                            modifier = Modifier.testTag("year_picker_today_button")
                        ) {
                            Text("Today", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SunriseCoral)
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("year_picker_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = SunriseTextPrimary)
                        }
                    }
                }

                // Year Navigation Row (‹ 2026 ›)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { displayedYear -= 1 },
                        modifier = Modifier.testTag("year_picker_prev_year")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Year")
                    }
                    Text(
                        text = displayedYear.toString(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SunriseTextPrimary,
                        modifier = Modifier.testTag("year_picker_year_label")
                    )
                    IconButton(
                        onClick = { displayedYear += 1 },
                        modifier = Modifier.testTag("year_picker_next_year")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Year")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Embedded Focused Mini Calendar (Sunday-first)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SunriseDivider, RoundedCornerShape(14.dp))
                            .padding(10.dp)
                            .testTag("year_picker_mini_calendar")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${focusedMonth.getDisplayName(TextStyle.FULL, Locale.US)} $displayedYear",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SunriseTextPrimary
                                )
                                Text(
                                    text = "Selected: ${draftSelectedDate.month.getDisplayName(TextStyle.SHORT, Locale.US)} ${draftSelectedDate.dayOfMonth}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SunriseCoral
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                dayHeaders.forEachIndexed { idx, label ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (idx == 0) SunriseCoral else SunriseTextSecondary
                                        )
                                    }
                                }
                            }

                            miniGrid.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    week.forEach { date ->
                                        val inMonth = YearMonth.from(date) == activeYearMonth
                                        val isToday = date == today
                                        val isSelected = date == draftSelectedDate
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSelected -> SunriseCoral
                                                        isToday -> SunriseCoral.copy(alpha = 0.16f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable {
                                                    draftSelectedDate = date
                                                    displayedYear = date.year
                                                    focusedMonth = date.month
                                                }
                                                .testTag("year_picker_day_$date"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = date.dayOfMonth.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> Color.White
                                                    isToday -> SunriseCoral
                                                    !inMonth -> SunriseTextSecondary.copy(alpha = 0.4f)
                                                    date.dayOfWeek == DayOfWeek.SUNDAY -> SunriseCoral.copy(alpha = 0.85f)
                                                    else -> SunriseTextPrimary
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 12-Month Year Grid (3 columns × 4 rows)
                    Text(
                        text = "ALL MONTHS IN $displayedYear",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SunriseTextSecondary,
                        letterSpacing = 0.8.sp
                    )
                    val monthRows = Month.entries.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        monthRows.forEach { rowMonths ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowMonths.forEach { month ->
                                    val ym = YearMonth.of(displayedYear, month)
                                    val isFocused = month == focusedMonth
                                    val isCurrentMonth = ym == YearMonth.from(today)
                                    val compactGrid = remember(ym) {
                                        CalendarDateUtils.getMonthGridDates(ym, startWeekOnMonday = false)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isFocused) SunriseCoral.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                width = if (isFocused) 1.5.dp else 0.7.dp,
                                                color = if (isFocused) SunriseCoral else SunriseDivider,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                focusedMonth = month
                                            }
                                            .padding(6.dp)
                                            .testTag("year_picker_month_${displayedYear}_${month.value}")
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = month.getDisplayName(TextStyle.SHORT, Locale.US),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isCurrentMonth || isFocused) SunriseCoral else SunriseTextPrimary
                                            )
                                            compactGrid.chunked(7).take(6).forEach { w ->
                                                Row(modifier = Modifier.fillMaxWidth()) {
                                                    w.forEach { d ->
                                                        val inM = d.month == month
                                                        val isT = d == today
                                                        val isS = d == draftSelectedDate
                                                        Text(
                                                            text = if (inM) d.dayOfMonth.toString() else "",
                                                            fontSize = 6.sp,
                                                            lineHeight = 7.sp,
                                                            textAlign = TextAlign.Center,
                                                            fontWeight = if (isT || isS) FontWeight.ExtraBold else FontWeight.Normal,
                                                            color = when {
                                                                isS -> SunriseCoral
                                                                isT -> Color(0xFF00897B)
                                                                else -> SunriseTextSecondary
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                HorizontalDivider(color = SunriseDivider)

                // Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Button(
                        onClick = {
                            onSelectDate(draftSelectedDate)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                        modifier = Modifier.testTag("year_picker_confirm_button")
                    ) {
                        Text(
                            text = "Use ${draftSelectedDate.month.getDisplayName(TextStyle.SHORT, Locale.US)} ${draftSelectedDate.dayOfMonth}, ${draftSelectedDate.year}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
