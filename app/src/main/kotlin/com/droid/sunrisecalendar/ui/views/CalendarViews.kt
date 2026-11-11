package com.droid.sunrisecalendar.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.ui.theme.SunriseAmber
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SunriseAgendaView(
    selectedDate: LocalDate,
    today: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onToggleTask: (String) -> Unit,
    onCreateEventAtDate: (LocalDate) -> Unit
) {
    val agendaDates = (-2..14).map { offset -> selectedDate.plusDays(offset.toLong()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("agenda_list"),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        items(agendaDates, key = { it.toString() }) { date ->
            val dayEvents = eventsByDate[date].orEmpty()
            val weather = CalendarDateUtils.getWeatherForDate(date)
            val isToday = date == today
            val isSelected = date == selectedDate

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDate(date) }
            ) {
                // Sunrise Sticky-Style Day Header with Weather Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isToday) Color(0xFFFFEFEA)
                            else if (isSelected) Color(0xFFF5F1EB)
                            else Color(0xFFFAF8F5)
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isToday) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(SunriseCoral)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = CalendarDateUtils.formatSunriseDayHeader(date, today),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) SunriseCoral else SunriseTextSecondary,
                            letterSpacing = 0.6.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${weather.condition.symbol} ${weather.morningTempF}° / ${weather.afternoonTempF}°F",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SunriseTextSecondary
                        )
                    }
                }

                if (dayEvents.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .clickable { onCreateEventAtDate(date) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "No events scheduled · Enjoy the open day",
                            fontSize = 13.sp,
                            color = Color(0xFF9AA1AC)
                        )
                        Text(
                            text = "+ Add",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SunriseCoral
                        )
                    }
                } else {
                    dayEvents.forEach { event ->
                        SunriseEventCard(
                            event = event,
                            onClick = { onEventClick(event) },
                            onToggleTask = { onToggleTask(event.id) }
                        )
                        HorizontalDivider(color = SunriseDivider, thickness = 0.6.dp)
                    }
                }
                HorizontalDivider(color = SunriseDivider, thickness = 1.dp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseEventCard(
    event: CalendarEvent,
    onClick: () -> Unit,
    onToggleTask: () -> Unit
) {
    val accentColor = Color(event.color.hex)
    val platformColor = Color(event.platform.brandColorHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Left Time & Duration Column (Sunrise Signature Layout)
        Column(
            modifier = Modifier.width(74.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (event.isAllDay) {
                Text(
                    text = if (event.platform == IntegrationPlatform.BIRTHDAYS) "🎂 ALL DAY" else "ALL DAY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            } else {
                Text(
                    text = CalendarDateUtils.formatTime(event.startTime),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SunriseTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = CalendarDateUtils.formatDuration(event.startTime, event.endTime, false),
                    fontSize = 11.sp,
                    color = SunriseTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Sunrise Vertical Color Pillar
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(62.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accentColor)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Main Event Details Column
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlatformBadgePill(platform = event.platform, color = platformColor)

                if (event.rsvpStatus != RsvpStatus.GOING) {
                    Surface(
                        color = Color(0xFFF3EFEA),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = event.rsvpStatus.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SunriseTextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (event.socialHandle.isNotBlank()) {
                    Text(
                        text = event.socialHandle,
                        fontSize = 11.sp,
                        color = SunriseTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (event.platform == IntegrationPlatform.TASKS) {
                    IconButton(
                        onClick = onToggleTask,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = if (event.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Complete task",
                            tint = if (event.isCompleted) Color(0xFF00BFA5) else SunriseTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Text(
                    text = event.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (event.isCompleted) SunriseTextSecondary else SunriseTextPrimary,
                    textDecoration = if (event.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
            }

            if (event.location.isNotBlank() || event.meetingUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (event.location.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = SunriseTextSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = event.location,
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                        }
                    }

                    if (event.meetingUrl.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = platformColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = event.meetingUrl,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = platformColor
                            )
                        }
                    }
                }
            }

            if (event.attendees.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    event.attendees.take(4).forEachIndexed { idx, person ->
                        val avatarColors = listOf(
                            Color(0xFFFF5A36),
                            Color(0xFF4285F4),
                            Color(0xFF7C4DFF),
                            Color(0xFF00BFA5)
                        )
                        val initials = person.removePrefix("@")
                            .split(" ", ".")
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercase() }
                            .ifBlank { "U" }

                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(avatarColors[idx % avatarColors.size].copy(alpha = 0.16f))
                                .border(1.dp, avatarColors[idx % avatarColors.size], CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = avatarColors[idx % avatarColors.size]
                            )
                        }
                    }
                    if (event.attendees.size > 4) {
                        Text(
                            text = "+${event.attendees.size - 4}",
                            fontSize = 11.sp,
                            color = SunriseTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlatformBadgePill(
    platform: IntegrationPlatform,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = platform.badgeLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SunriseDayView(
    selectedDate: LocalDate,
    today: LocalDate,
    weather: DailyWeather,
    events: List<CalendarEvent>,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onCreateEventOnDate: (LocalDate) -> Unit
) {
    val allDayEvents = events.filter { it.isAllDay }
    val timedEvents = events.filter { !it.isAllDay }
    val scrollState = rememberScrollState()
    val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("day_view")
    ) {
        // Sunrise Daily Header + 3-Part Weather Strip
        Surface(
            color = Color.White,
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onPreviousDay, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous day")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = selectedDate.format(fullDateFormatter),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedDate == today) SunriseCoral else SunriseTextPrimary
                        )
                        Text(
                            text = "${events.size} scheduled items · ${weather.summary}",
                            fontSize = 12.sp,
                            color = SunriseTextSecondary
                        )
                    }
                    IconButton(onClick = onNextDay, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next day")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Sunrise Iconic Morning / Afternoon / Evening Weather Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFF5F0))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    WeatherSlotItem(label = "MORNING", icon = "🌅", tempF = weather.morningTempF)
                    WeatherSlotItem(label = "AFTERNOON", icon = weather.condition.symbol, tempF = weather.afternoonTempF)
                    WeatherSlotItem(label = "EVENING", icon = "🌙", tempF = weather.eveningTempF)
                }

                if (allDayEvents.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        allDayEvents.forEach { event ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(event.color.hex).copy(alpha = 0.14f))
                                    .clickable { onEventClick(event) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ALL DAY · ${event.title}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(event.color.hex)
                                )
                                Text(
                                    text = event.platform.badgeLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(event.color.hex)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 24-Hour Google Calendar + Sunrise Timeline
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 90.dp)
        ) {
            (0..23).forEach { hour ->
                val hourEvents = timedEvents.filter { it.startTime.hour == hour }
                val hourLabel = when {
                    hour == 0 -> "12 AM"
                    hour < 12 -> "$hour AM"
                    hour == 12 -> "12 PM"
                    else -> "${hour - 12} PM"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCreateEventOnDate(selectedDate) }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = hourLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = SunriseTextSecondary,
                        modifier = Modifier
                            .width(52.dp)
                            .padding(top = 6.dp)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .border(width = 0.5.dp, color = SunriseDivider, shape = RoundedCornerShape(4.dp))
                            .background(Color.White)
                            .padding(6.dp)
                    ) {
                        if (hour == 10 && selectedDate == today) {
                            // Sunrise Signature Red/Coral Current-Time Line
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(SunriseCoral)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.5.dp)
                                        .background(SunriseCoral)
                                )
                            }
                        }

                        if (hourEvents.isEmpty()) {
                            Spacer(modifier = Modifier.height(28.dp))
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                hourEvents.forEach { event ->
                                    val eventColor = Color(event.color.hex)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(eventColor.copy(alpha = 0.14f))
                                            .border(1.dp, eventColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                            .clickable { onEventClick(event) }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = CalendarDateUtils.formatTimeRange(
                                                        event.startTime,
                                                        event.endTime,
                                                        false
                                                    ),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = eventColor
                                                )
                                                PlatformBadgePill(
                                                    platform = event.platform,
                                                    color = Color(event.platform.brandColorHex)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = event.title,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SunriseTextPrimary
                                            )
                                            if (event.location.isNotBlank()) {
                                                Text(
                                                    text = event.location,
                                                    fontSize = 11.sp,
                                                    color = SunriseTextSecondary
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
        }
    }
}

@Composable
private fun WeatherSlotItem(label: String, icon: String, tempF: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = icon, fontSize = 14.sp)
        Column {
            Text(text = label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SunriseTextSecondary)
            Text(text = "$tempF°F", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SunriseTextPrimary)
        }
    }
}

@Composable
fun SunriseWeekView(
    weekDates: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (CalendarEvent) -> Unit
) {
    val scrollState = rememberScrollState()
    val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("week_view")
    ) {
        // 7-Day Week Header Row
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    weekDates.forEach { date ->
                        val isToday = date == today
                        val isSelected = date == selectedDate
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> SunriseCoral.copy(alpha = 0.14f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(date) }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = date.format(dayOfWeekFormatter).uppercase(Locale.US),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isToday) SunriseCoral else SunriseTextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) SunriseCoral else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isToday) Color.White else SunriseTextPrimary
                                )
                            }
                        }
                    }
                }

                // All-day Week Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFAF8F5))
                        .padding(start = 48.dp, end = 8.dp, top = 4.dp, bottom = 6.dp)
                ) {
                    weekDates.forEach { date ->
                        val allDay = eventsByDate[date].orEmpty().filter { it.isAllDay }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            allDay.take(2).forEach { event ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(event.color.hex))
                                        .clickable { onEventClick(event) }
                                        .padding(horizontal = 3.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = event.title,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7-Column Hourly Multi-Day Grid
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 90.dp)
        ) {
            (7..22).forEach { hour ->
                val hourLabel = when {
                    hour == 0 -> "12a"
                    hour < 12 -> "${hour}a"
                    hour == 12 -> "12p"
                    else -> "${hour - 12}p"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Text(
                            text = hourLabel,
                            fontSize = 10.sp,
                            color = SunriseTextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    weekDates.forEach { date ->
                        val slotEvents = eventsByDate[date].orEmpty()
                            .filter { !it.isAllDay && it.startTime.hour == hour }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.4.dp, SunriseDivider)
                                .background(
                                    if (date == selectedDate) Color(0xFFFFFAF7) else Color.White
                                )
                                .clickable { onSelectDate(date) }
                                .padding(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            slotEvents.forEach { event ->
                                val color = Color(event.color.hex)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(color.copy(alpha = 0.18f))
                                        .border(0.8.dp, color, RoundedCornerShape(4.dp))
                                        .clickable { onEventClick(event) }
                                        .padding(3.dp)
                                ) {
                                    Text(
                                        text = event.title,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SunriseTextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 10.sp
                                    )
                                    Text(
                                        text = event.platform.badgeLabel,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = color,
                                        maxLines = 1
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

@Composable
fun SunriseMonthView(
    monthGridDates: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onToggleTask: (String) -> Unit
) {
    val activeMonth = YearMonth.from(selectedDate)
    val selectedDayEvents = eventsByDate[selectedDate].orEmpty()
    val dayNames = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("month_view")
    ) {
        // Day-of-Week Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(vertical = 6.dp)
        ) {
            dayNames.forEach { day ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = day,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextSecondary
                    )
                }
            }
        }

        // 6-Week × 7-Day Month Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
        ) {
            monthGridDates.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    week.forEach { date ->
                        val inCurrentMonth = YearMonth.from(date) == activeMonth
                        val isToday = date == today
                        val isSelected = date == selectedDate
                        val dayEvents = eventsByDate[date].orEmpty()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.4.dp, SunriseDivider)
                                .background(
                                    when {
                                        isSelected -> Color(0xFFFFEFEA)
                                        !inCurrentMonth -> Color(0xFFF6F4F0)
                                        else -> Color.White
                                    }
                                )
                                .clickable { onSelectDate(date) }
                                .padding(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) SunriseCoral else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isToday -> Color.White
                                        !inCurrentMonth -> Color(0xFFB0B6BF)
                                        else -> SunriseTextPrimary
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            dayEvents.take(2).forEach { event ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 0.5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(event.color.hex).copy(alpha = 0.85f))
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = event.title,
                                        fontSize = 8.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (dayEvents.size > 2) {
                                Text(
                                    text = "+${dayEvents.size - 2} more",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SunriseCoral
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = SunriseDivider, thickness = 1.dp)

        // Selected Date Agenda Split List below the Month Grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFFF5F0))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = CalendarDateUtils.formatSunriseDayHeader(selectedDate, today),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SunriseCoral
            )
            Text(
                text = CalendarDateUtils.getWeatherForDate(selectedDate).summary,
                fontSize = 12.sp,
                color = SunriseTextSecondary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            if (selectedDayEvents.isEmpty()) {
                item {
                    Text(
                        text = "No events on this date. Tap + to schedule a Google, Facebook, or Threads event.",
                        fontSize = 13.sp,
                        color = SunriseTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(selectedDayEvents, key = { it.id }) { event ->
                    SunriseEventCard(
                        event = event,
                        onClick = { onEventClick(event) },
                        onToggleTask = { onToggleTask(event.id) }
                    )
                    HorizontalDivider(color = SunriseDivider, thickness = 0.6.dp)
                }
            }
        }
    }
}

@Composable
fun SunriseWidgetPreviewView(
    today: LocalDate,
    widgetEvents: List<CalendarEvent>,
    showWeather: Boolean,
    showSocialBadges: Boolean,
    onToggleWeather: () -> Unit,
    onToggleSocialBadges: () -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onQuickAddClick: () -> Unit,
    onRefreshWidget: () -> Unit
) {
    val weather = CalendarDateUtils.getWeatherForDate(today)
    val dayOfWeekText = today.format(DateTimeFormatter.ofPattern("EEEE", Locale.US)).uppercase(Locale.US)
    val monthDayText = today.format(DateTimeFormatter.ofPattern("MMMM d", Locale.US))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("widget_preview_view"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Sunrise Home Screen Widget",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SunriseTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Interactive replica of the classic Sunrise Android translucent agenda widget with live Google Calendar, Facebook Events, and Threads feeds.",
                    fontSize = 13.sp,
                    color = SunriseTextSecondary
                )
            }
        }

        // Simulated Android Home Screen Wallpaper + Sunrise Agenda Widget Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1E293B),
                                Color(0xFF334155),
                                Color(0xFF475569)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xEB181C22))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Iconic Sunrise Widget Header Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(SunriseCoral, SunriseAmber)
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Sunrise Date Tile inside Widget Header
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = today.format(DateTimeFormatter.ofPattern("MMM", Locale.US)).uppercase(Locale.US),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseCoral
                                        )
                                        Text(
                                            text = today.dayOfMonth.toString(),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SunriseTextPrimary
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = dayOfWeekText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.9f),
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = monthDayText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (showWeather) {
                                        Text(
                                            text = "${weather.condition.symbol} ${weather.afternoonTempF}°F · ${weather.condition.label}",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onQuickAddClick,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Quick add from widget",
                                    tint = Color.White
                                )
                            }
                        }

                        // Widget Event Rows
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            widgetEvents.forEach { event ->
                                val barColor = Color(event.color.hex)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEventClick(event) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.5.dp)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(barColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.width(68.dp)) {
                                        Text(
                                            text = if (event.date == today) "TODAY" else event.date.format(
                                                DateTimeFormatter.ofPattern("EEE d", Locale.US)
                                            ).uppercase(Locale.US),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseAmber
                                        )
                                        Text(
                                            text = if (event.isAllDay) "All Day" else CalendarDateUtils.formatTime(
                                                event.startTime
                                            ),
                                            fontSize = 11.sp,
                                            color = Color(0xFFD1D5DB)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = event.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (event.location.isNotBlank()) {
                                            Text(
                                                text = event.location,
                                                fontSize = 11.sp,
                                                color = Color(0xFF9CA3AF),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (showSocialBadges) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = Color(event.platform.brandColorHex).copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = event.platform.badgeLabel,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

        // Sunrise Widget Configuration Controls
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = SunriseCoral
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sunrise Widget Preferences",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Weather Forecast in Header", fontWeight = FontWeight.Medium)
                            Text(
                                "Displays live temperature & sky conditions in the Sunrise widget ribbon",
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                        }
                        Switch(checked = showWeather, onCheckedChange = { onToggleWeather() })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Social & Media Integration Badges", fontWeight = FontWeight.Medium)
                            Text(
                                "Highlights Google Calendar, Facebook, Threads & Birthday tags on each row",
                                fontSize = 12.sp,
                                color = SunriseTextSecondary
                            )
                        }
                        Switch(checked = showSocialBadges, onCheckedChange = { onToggleSocialBadges() })
                    }

                    Button(
                        onClick = onRefreshWidget,
                        colors = ButtonDefaults.buttonColors(containerColor = SunriseCoral),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync & Push to Android Home Screen Widget")
                    }
                }
            }
        }
    }
}
