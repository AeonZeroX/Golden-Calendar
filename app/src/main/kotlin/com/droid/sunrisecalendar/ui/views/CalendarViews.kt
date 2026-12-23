package com.droid.sunrisecalendar.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droid.sunrisecalendar.data.ExternalEventLinkLauncher
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppThemeAccent
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import com.droid.sunrisecalendar.model.WidgetThemeStyle
import com.droid.sunrisecalendar.model.WidgetViewMode
import com.droid.sunrisecalendar.ui.theme.SunriseAmber
import com.droid.sunrisecalendar.ui.theme.SunriseCardSurface
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseHashtagChip
import com.droid.sunrisecalendar.ui.theme.SunriseHeaderSurface
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import com.droid.sunrisecalendar.ui.theme.SunriseWarmPaper
import java.time.LocalDate
import java.time.LocalTime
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
    onCreateEventAtDate: (LocalDate) -> Unit,
    dateNavigationNonce: Long = 0L,
    appCustomization: AppCustomizationConfig = AppCustomizationConfig()
) {
    val agendaDates = remember(selectedDate) {
        (-2..14).map { offset -> selectedDate.plusDays(offset.toLong()) }
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 2)

    LaunchedEffect(selectedDate, dateNavigationNonce) {
        val targetIndex = agendaDates.indexOf(selectedDate).coerceAtLeast(0)
        listState.animateScrollToItem(targetIndex)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("agenda_list"),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        items(agendaDates, key = { it.toString() }) { date ->
            val dayEvents = eventsByDate[date].orEmpty()
            val weather = if (appCustomization.syncDayToDayCalendarWeather) {
                com.droid.sunrisecalendar.data.LiveWeatherService.fetchLiveWeather(
                    date = date,
                    locationName = appCustomization.weatherLocationName,
                    latitude = appCustomization.weatherLatitude,
                    longitude = appCustomization.weatherLongitude,
                    useCelsius = appCustomization.useCelsius,
                    openWeatherApiKey = appCustomization.openWeatherApiKey,
                    allowNetwork = false,
                    referenceToday = today
                )
            } else null
            val isToday = date == today
            val isSelected = date == selectedDate

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDate(date) }
                    .testTag("agenda_day_section_$date")
            ) {
                // Sunrise Sticky-Style Day Header with Weather Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isToday) SunriseHeaderSurface
                            else if (isSelected) androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                            else SunriseWarmPaper
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("agenda_day_header_$date"),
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

                    if (weather != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val lowStr = CalendarDateUtils.formatTemperature(weather.morningTempF, appCustomization.useCelsius)
                            val highStr = CalendarDateUtils.formatTemperature(weather.afternoonTempF, appCustomization.useCelsius)
                            Text(
                                text = if (weather.isForecastAvailable) {
                                    "${weather.condition.symbol} $lowStr / $highStr"
                                } else {
                                    "📅 Forecast within 7 days"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SunriseTextSecondary,
                                modifier = Modifier.testTag("agenda_weather_$date")
                            )
                        }
                    }
                }

                if (dayEvents.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SunriseCardSurface)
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
    val context = LocalContext.current
    val accentColor = Color(event.color.hex)
    val platformColor = Color(event.platform.brandColorHex)
    val resolvedExternalLink = remember(event) { ExternalEventLinkLauncher.resolveEventLink(event) }
    val isSocialOrExternalLink = event.meetingUrl.isNotBlank() ||
        event.platform == IntegrationPlatform.FACEBOOK ||
        event.platform == IntegrationPlatform.THREADS ||
        ExternalEventLinkLauncher.normalizeUrl(event.socialHandle) != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SunriseCardSurface)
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
                    text = when (event.platform) {
                        IntegrationPlatform.BIRTHDAYS -> "🎂 ALL DAY"
                        IntegrationPlatform.HOLIDAYS -> "🎉 HOLIDAY"
                        else -> "ALL DAY"
                    },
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

        // Additional calendar color dots right next to the pillar when event spans multiple calendars
        val extraCalColors = remember(event.tags, event.additionalCalendarIds) {
            event.tags
                .filter { it.startsWith("#cal:", ignoreCase = true) }
                .map { it.substring(5).trim() }
                .plus(event.additionalCalendarIds)
                .distinct()
                .mapNotNull { cid ->
                    IntegrationPlatform.entries.firstOrNull { it.name.equals(cid, ignoreCase = true) }
                        ?.takeIf { it != event.platform }
                        ?.brandColorHex
                }
        }
        if (extraCalColors.isNotEmpty()) {
            Spacer(modifier = Modifier.width(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                extraCalColors.take(4).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                    )
                }
            }
        }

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
                        color = MaterialTheme.colorScheme.surfaceVariant,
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
                    val handleClickable = isSocialOrExternalLink
                    Text(
                        text = event.socialHandle,
                        fontSize = 11.sp,
                        fontWeight = if (handleClickable) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (handleClickable) platformColor else SunriseTextSecondary,
                        textDecoration = if (handleClickable) TextDecoration.Underline else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (handleClickable) {
                            Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { ExternalEventLinkLauncher.launchEvent(context, event) }
                        } else {
                            Modifier
                        }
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

            if (event.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    event.tags.take(4).forEach { tag ->
                        SunriseHashtagChip(
                            tag = tag,
                            accentColor = accentColor,
                            fontSize = 10.sp,
                            cornerRadiusDp = 7
                        )
                    }
                }
            }

            if (event.location.isNotBlank() || event.meetingUrl.isNotBlank() || isSocialOrExternalLink) {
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

                    if (isSocialOrExternalLink) {
                        val chipLabel = if (event.meetingUrl.isNotBlank()) {
                            event.meetingUrl
                        } else {
                            resolvedExternalLink.actionLabel
                        }
                        Surface(
                            color = platformColor.copy(alpha = 0.11f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { ExternalEventLinkLauncher.launchEvent(context, event) }
                                .testTag("agenda_event_open_link_${event.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.meetingUrl.isNotBlank()) Icons.Default.Videocam else Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = resolvedExternalLink.actionLabel,
                                    tint = platformColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = chipLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = platformColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (event.meetingUrl.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = platformColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (event.attendees.isNotEmpty()) {
                val isCorporateEvent = event.tags.contains("#work") || event.tags.contains("#exchange")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.droid.sunrisecalendar.ui.components.PersonAvatarStack(
                        people = event.attendees,
                        maxVisible = 4,
                        sizeDp = 24,
                        isWorkProfile = isCorporateEvent
                    )
                    if (isCorporateEvent) {
                        Surface(
                            color = Color(0xFF0078D4).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "WORK",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0078D4),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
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
    onCreateEventOnDate: (LocalDate) -> Unit,
    onCreateEventAtTime: (LocalDate, LocalTime) -> Unit = { d, _ -> onCreateEventOnDate(d) },
    dateNavigationNonce: Long = 0L
) {
    val allDayEvents = events.filter { it.isAllDay }
    val timedEvents = events.filter { !it.isAllDay }
    val currentHour = remember { LocalTime.now().hour }
    val scrollState = rememberScrollState()
    val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US)

    LaunchedEffect(selectedDate, dateNavigationNonce) {
        val firstEventHour = timedEvents.minOfOrNull { it.startTime.hour }
        val targetHour = when {
            selectedDate == today -> minOf(currentHour, firstEventHour ?: currentHour).coerceIn(0, 20)
            firstEventHour != null -> (firstEventHour - 1).coerceAtLeast(0)
            else -> 8
        }
        val targetPx = if (scrollState.maxValue > 0) {
            ((targetHour / 23f) * scrollState.maxValue).toInt().coerceIn(0, scrollState.maxValue)
        } else {
            0
        }
        scrollState.animateScrollTo(targetPx)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("day_view")
    ) {
        // Sunrise Daily Header + 3-Part Weather Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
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
                            color = if (selectedDate == today) SunriseCoral else SunriseTextPrimary,
                            modifier = Modifier.testTag("day_view_date_title")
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
                        .background(MaterialTheme.colorScheme.primaryContainer)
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
                        .clickable { onCreateEventAtTime(selectedDate, LocalTime.of(hour, 0)) }
                        .testTag("day_slot_hour_$hour")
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
                            .background(SunriseCardSurface)
                            .padding(6.dp)
                    ) {
                        if (hour == currentHour && selectedDate == today) {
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
    onEventClick: (CalendarEvent) -> Unit,
    onCreateEventAtTime: (LocalDate, LocalTime) -> Unit = { d, _ -> onSelectDate(d) },
    dateNavigationNonce: Long = 0L,
    appCustomization: AppCustomizationConfig = AppCustomizationConfig()
) {
    val scrollState = rememberScrollState()
    val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)

    LaunchedEffect(selectedDate, dateNavigationNonce) {
        val currentHour = LocalTime.now().hour.coerceIn(7, 20)
        val selectedEvents = eventsByDate[selectedDate].orEmpty().filter { !it.isAllDay }
        val firstEventHour = selectedEvents.minOfOrNull { it.startTime.hour }?.coerceIn(7, 20)
        val targetHour = when {
            selectedDate == today -> minOf(currentHour, firstEventHour ?: currentHour)
            firstEventHour != null -> firstEventHour
            else -> 8
        }
        val targetPx = if (scrollState.maxValue > 0) {
            (((targetHour - 7).coerceAtLeast(0) / 15f) * scrollState.maxValue).toInt().coerceIn(0, scrollState.maxValue)
        } else {
            0
        }
        scrollState.animateScrollTo(targetPx)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("week_view")
    ) {
        // 7-Day Week Header Row
        Surface(color = SunriseCardSurface, shadowElevation = 1.dp) {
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
                                .padding(vertical = 6.dp)
                                .testTag("week_day_header_$date"),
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
                            if (appCustomization.syncDayToDayCalendarWeather) {
                                val dayW = com.droid.sunrisecalendar.data.LiveWeatherService.fetchLiveWeather(
                                    date = date,
                                    locationName = appCustomization.weatherLocationName,
                                    latitude = appCustomization.weatherLatitude,
                                    longitude = appCustomization.weatherLongitude,
                                    useCelsius = appCustomization.useCelsius,
                                    openWeatherApiKey = appCustomization.openWeatherApiKey,
                                    allowNetwork = false,
                                    referenceToday = today
                                )
                                Text(
                                    text = if (dayW.isForecastAvailable) {
                                        "${dayW.condition.symbol}${CalendarDateUtils.formatTemperature(dayW.afternoonTempF, appCustomization.useCelsius)}"
                                    } else {
                                        "·"
                                    },
                                    fontSize = 9.sp,
                                    color = SunriseTextSecondary,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("week_weather_$date")
                                )
                            }
                        }
                    }
                }

                // All-day Week Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SunriseWarmPaper)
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
                                    if (date == selectedDate) SunriseHeaderSurface.copy(alpha = 0.55f) else SunriseCardSurface
                                )
                                .clickable { onCreateEventAtTime(date, LocalTime.of(hour, 0)) }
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
    onToggleTask: (String) -> Unit,
    dateNavigationNonce: Long = 0L,
    appCustomization: AppCustomizationConfig = AppCustomizationConfig()
) {
    val activeMonth = YearMonth.from(selectedDate)
    val selectedDayEvents = eventsByDate[selectedDate].orEmpty()
    // Derive column headers directly from the grid dates so every date aligns with its real day of week.
    val resolvedGrid = remember(activeMonth, monthGridDates) {
        if (monthGridDates.size >= 7 && monthGridDates.contains(activeMonth.atDay(1))) {
            monthGridDates
        } else {
            CalendarDateUtils.getMonthGridDates(activeMonth, startWeekOnMonday = false)
        }
    }
    val dayNames = remember(resolvedGrid) {
        resolvedGrid.take(7).map { date ->
            date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.US).uppercase(Locale.US)
        }
    }
    val eventsListState = rememberLazyListState()

    LaunchedEffect(selectedDate, dateNavigationNonce) {
        eventsListState.animateScrollToItem(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("month_view")
    ) {
        // Day-of-Week Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SunriseCardSurface)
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
                .background(SunriseCardSurface)
        ) {
            resolvedGrid.chunked(7).forEach { week ->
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
                                        isSelected -> SunriseHeaderSurface
                                        !inCurrentMonth -> SunriseWarmPaper
                                        else -> SunriseCardSurface
                                    }
                                )
                                .clickable { onSelectDate(date) }
                                .padding(3.dp)
                                .testTag("month_cell_$date"),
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
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = CalendarDateUtils.formatSunriseDayHeader(selectedDate, today),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SunriseCoral,
                modifier = Modifier.testTag("month_selected_day_header")
            )
            if (appCustomization.syncDayToDayCalendarWeather) {
                val monthDayWeather = com.droid.sunrisecalendar.data.LiveWeatherService.fetchLiveWeather(
                    date = selectedDate,
                    locationName = appCustomization.weatherLocationName,
                    latitude = appCustomization.weatherLatitude,
                    longitude = appCustomization.weatherLongitude,
                    useCelsius = appCustomization.useCelsius,
                    openWeatherApiKey = appCustomization.openWeatherApiKey,
                    allowNetwork = false,
                    referenceToday = today
                )
                Text(
                    text = if (monthDayWeather.isForecastAvailable) monthDayWeather.summary else "📅 Forecast updates within 7 days",
                    fontSize = 12.sp,
                    color = SunriseTextSecondary,
                    modifier = Modifier.testTag("month_selected_day_weather")
                )
            }
        }

        LazyColumn(
            state = eventsListState,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SunriseWidgetPreviewView(
    today: LocalDate,
    widgetEvents: List<CalendarEvent>,
    eventsByDate: Map<LocalDate, List<CalendarEvent>> = emptyMap(),
    monthGridDates: List<LocalDate> = CalendarDateUtils.getMonthGridDates(YearMonth.from(today)),
    weekDates: List<LocalDate> = CalendarDateUtils.getWeekDates(today),
    widgetCustomization: WidgetCustomizationConfig = WidgetCustomizationConfig(),
    appCustomization: AppCustomizationConfig = AppCustomizationConfig(),
    platformAccounts: List<PlatformAccount> = emptyList(),
    showWeather: Boolean = widgetCustomization.showWeather,
    showSocialBadges: Boolean = widgetCustomization.showSocialBadges,
    onSelectWidgetViewMode: (WidgetViewMode) -> Unit = {},
    onSelectWidgetTheme: (WidgetThemeStyle) -> Unit = {},
    onSelectMaxVisibleEvents: (Int) -> Unit = {},
    onToggleCompactRows: () -> Unit = {},
    onToggleWeather: () -> Unit = {},
    onToggleSocialBadges: () -> Unit = {},
    onToggleWidgetPlatform: (IntegrationPlatform) -> Unit = {},
    onShowAllWidgetPlatforms: () -> Unit = {},
    onSelectAppAccent: (AppThemeAccent) -> Unit = {},
    onToggleUseCelsius: () -> Unit = {},
    onToggleStartWeekOnMonday: () -> Unit = {},
    onOpenMainSettings: () -> Unit = {},
    onEventClick: (CalendarEvent) -> Unit,
    onQuickAddClick: () -> Unit,
    onRefreshWidget: () -> Unit
) {
    val weather = com.droid.sunrisecalendar.data.LiveWeatherService.fetchLiveWeather(
        date = today,
        locationName = appCustomization.weatherLocationName,
        latitude = appCustomization.weatherLatitude,
        longitude = appCustomization.weatherLongitude,
        useCelsius = appCustomization.useCelsius,
        openWeatherApiKey = appCustomization.openWeatherApiKey,
        allowNetwork = false
    )
    val dayOfWeekText = today.format(DateTimeFormatter.ofPattern("EEEE", Locale.US)).uppercase(Locale.US)
    val monthDayText = today.format(DateTimeFormatter.ofPattern("MMMM d", Locale.US))
    val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val effectiveWidgetDark = when (appCustomization.themeMode) {
        com.droid.sunrisecalendar.model.AppThemeMode.DARK -> true
        com.droid.sunrisecalendar.model.AppThemeMode.LIGHT -> false
        com.droid.sunrisecalendar.model.AppThemeMode.SYSTEM -> isSystemDark
    }
    val themeStyle = widgetCustomization.themeStyle
    val accentStart = Color(appCustomization.themeAccent.primaryHex)
    val accentEnd = Color(appCustomization.themeAccent.secondaryHex)
    val cardBgColor = when {
        appCustomization.themeMode == com.droid.sunrisecalendar.model.AppThemeMode.LIGHT -> Color(0xFFF8FAFC)
        appCustomization.themeMode == com.droid.sunrisecalendar.model.AppThemeMode.DARK -> Color(0xF0171B22)
        effectiveWidgetDark -> Color(0xF0171B22)
        else -> Color(themeStyle.cardBackgroundHex).takeIf { !themeStyle.isDark } ?: Color(0xFFF8FAFC)
    }
    val primaryTextColor = if (effectiveWidgetDark) Color.White else Color(0xFF1F242B)
    val secondaryTextColor = if (effectiveWidgetDark) Color(0xFFCBD5E1) else Color(0xFF636B78)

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
                    text = "Golden Calendar Home Screen Widget & Customizer",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Synced with your ${appCustomization.themeMode.label} theme, ${appCustomization.fontFamily.label} typography, and ${weather.locationName} live weather.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Simulated Android Home Screen Wallpaper + Multi-View Sunrise Widget Card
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
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Iconic Sunrise Widget Header Bar
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(accentStart, accentEnd)
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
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
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accentStart
                                            )
                                            Text(
                                                text = today.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF1F242B)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$dayOfWeekText · ${widgetCustomization.widgetViewMode.shortBadge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = monthDayText,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (showWeather) {
                                            Text(
                                                text = "📍 ${weather.locationName} · ${weather.summary}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.92f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Interactive Widget View Mode Switcher Bar inside the Widget Header (Agenda, Day, Week, Month, Calendar)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WidgetViewMode.entries.forEach { mode ->
                                    val isSelected = widgetCustomization.widgetViewMode == mode
                                    Surface(
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .clickable { onSelectWidgetViewMode(mode) }
                                            .testTag("widget_mode_tab_${mode.name}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = mode.shortBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSelected) accentStart else Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Active Widget View Body (Agenda, Day, Week, Month, or Calendar)
                        val visibleWidgetEvents = remember(widgetEvents, widgetCustomization.disabledWidgetPlatforms) {
                            widgetEvents.filter { widgetCustomization.isPlatformVisible(it.platform) }
                        }
                        val filteredWidgetEventsByDate = remember(eventsByDate, widgetCustomization.disabledWidgetPlatforms) {
                            eventsByDate.mapValues { (_, list) ->
                                list.filter { widgetCustomization.isPlatformVisible(it.platform) }
                            }
                        }
                        when (widgetCustomization.widgetViewMode) {
                            WidgetViewMode.AGENDA -> WidgetAgendaBody(
                                today = today,
                                widgetEvents = visibleWidgetEvents,
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                showSocialBadges = showSocialBadges,
                                compactRows = widgetCustomization.compactRows,
                                onEventClick = onEventClick
                            )
                            WidgetViewMode.DAY -> WidgetDayTimelineBody(
                                today = today,
                                weather = weather,
                                dayEvents = filteredWidgetEventsByDate[today].orEmpty().ifEmpty { visibleWidgetEvents },
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                showSocialBadges = showSocialBadges,
                                useCelsius = appCustomization.useCelsius,
                                onEventClick = onEventClick
                            )
                            WidgetViewMode.WEEK -> WidgetWeekGridBody(
                                today = today,
                                weekDates = weekDates,
                                eventsByDate = filteredWidgetEventsByDate,
                                fallbackEvents = visibleWidgetEvents,
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                showSocialBadges = showSocialBadges,
                                onEventClick = onEventClick
                            )
                            WidgetViewMode.MONTH -> WidgetMonthGridBody(
                                today = today,
                                monthGridDates = monthGridDates,
                                eventsByDate = filteredWidgetEventsByDate,
                                upcomingEvents = visibleWidgetEvents,
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                onEventClick = onEventClick
                            )
                            WidgetViewMode.CALENDAR -> WidgetCalendarViewBody(
                                today = today,
                                monthGridDates = monthGridDates,
                                eventsByDate = filteredWidgetEventsByDate,
                                upcomingEvents = visibleWidgetEvents,
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                showSocialBadges = showSocialBadges,
                                onEventClick = onEventClick
                            )
                        }
                    }
                }
            }
        }

        // Card 1: Sunrise Widget Customization Studio
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = accentStart
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Golden Calendar Widget Preferences & Views",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "Widget Active View Mode (Agenda, Day, Week, Month & Calendar)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetViewMode.entries.forEach { mode ->
                            FilterChip(
                                selected = widgetCustomization.widgetViewMode == mode,
                                onClick = { onSelectWidgetViewMode(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (platformAccounts.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Synced Calendars Shown on Widget",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (widgetCustomization.disabledWidgetPlatforms.isNotEmpty()) {
                                TextButton(onClick = onShowAllWidgetPlatforms) {
                                    Text("Show All", fontSize = 11.sp)
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.testTag("widget_synced_calendars_picker")
                        ) {
                            platformAccounts.filter { it.isEnabled }.forEach { account ->
                                val isShownOnWidget = widgetCustomization.isPlatformVisible(account.platform)
                                val brandColor = Color(account.platform.brandColorHex)
                                FilterChip(
                                    selected = isShownOnWidget,
                                    onClick = { onToggleWidgetPlatform(account.platform) },
                                    label = {
                                        Text(
                                            "${account.platform.badgeLabel} (${account.syncedEventCount})",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (isShownOnWidget) brandColor else MaterialTheme.colorScheme.outline)
                                        )
                                    },
                                    modifier = Modifier.testTag("widget_calendar_chip_${account.platform.name}")
                                )
                            }
                        }
                    }

                    Text(
                        text = "Widget Theme & Background Style",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetThemeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = widgetCustomization.themeStyle == style,
                                onClick = { onSelectWidgetTheme(style) },
                                label = { Text(style.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = "Maximum Events Displayed in Widget",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 8).forEach { count ->
                            FilterChip(
                                selected = widgetCustomization.maxVisibleEvents == count,
                                onClick = { onSelectMaxVisibleEvents(count) },
                                label = { Text("$count Events", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Weather Forecast in Header", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Displays live temperature & sky conditions in the Golden Calendar widget ribbon",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            Text("Show Social & Media Integration Badges", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Highlights Google Calendar, Facebook, Threads & Birthday tags on each row",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = showSocialBadges, onCheckedChange = { onToggleSocialBadges() })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Compact Widget Row Spacing", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Fits more upcoming events into smaller 4×2 home screen widget bounds",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = widgetCustomization.compactRows,
                            onCheckedChange = { onToggleCompactRows() }
                        )
                    }

                    Button(
                        onClick = onRefreshWidget,
                        colors = ButtonDefaults.buttonColors(containerColor = accentStart),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync & Push to Android Home Screen Widget")
                    }
                }
            }
        }

        // Card 2: Unified App Settings & Theme Shortcut (all theme, display & calendar controls live in Main Settings)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = accentStart
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "App Theme & Display Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Active: ${appCustomization.themeMode.label} mode · ${appCustomization.themeAccent.label} · ${appCustomization.fontFamily.label}. All theme, display scaling, foldable layout, and calendar preferences are unified in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenMainSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_open_unified_settings_button")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Unified Settings & Theme Menu", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetAgendaBody(
    today: LocalDate,
    widgetEvents: List<CalendarEvent>,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    showSocialBadges: Boolean,
    compactRows: Boolean,
    onEventClick: (CalendarEvent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .testTag("widget_body_AGENDA")
    ) {
        if (widgetEvents.isEmpty()) {
            Text(
                text = "No upcoming events for the selected widget calendars.",
                fontSize = 12.sp,
                color = secondaryTextColor,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
        widgetEvents.forEach { event ->
            val barColor = Color(event.color.hex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEventClick(event) }
                    .padding(horizontal = 14.dp, vertical = if (compactRows) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(if (compactRows) 26.dp else 34.dp)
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
                        color = secondaryTextColor
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (event.location.isNotBlank()) {
                        Text(
                            text = event.location,
                            fontSize = 11.sp,
                            color = secondaryTextColor,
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
                            color = primaryTextColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetDayTimelineBody(
    today: LocalDate,
    weather: DailyWeather,
    dayEvents: List<CalendarEvent>,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    showSocialBadges: Boolean,
    useCelsius: Boolean,
    onEventClick: (CalendarEvent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .testTag("widget_body_DAY"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sunrise Morning / Afternoon / Evening Weather Bar inside Daily Widget
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(primaryTextColor.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "🌅 Morning ${CalendarDateUtils.formatTemperature(weather.morningTempF, useCelsius)}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = primaryTextColor
            )
            Text(
                text = "${weather.condition.symbol} Noon ${CalendarDateUtils.formatTemperature(weather.afternoonTempF, useCelsius)}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SunriseAmber
            )
            Text(
                text = "🌙 Eve ${CalendarDateUtils.formatTemperature(weather.eveningTempF, useCelsius)}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = primaryTextColor
            )
        }

        Text(
            text = "TODAY'S HOURLY TIMELINE · ${today.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)).uppercase(Locale.US)}",
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = SunriseCoral
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dayEvents.forEach { event ->
            val accentColor = Color(event.color.hex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .clickable { onEventClick(event) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (event.isAllDay) "ALL DAY" else CalendarDateUtils.formatTime(event.startTime),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.width(60.dp)
                    )
                    Column {
                        Text(
                            text = event.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (event.location.isNotBlank()) {
                            Text(
                                text = event.location,
                                fontSize = 10.sp,
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                    if (showSocialBadges) {
                        Text(
                            text = event.platform.badgeLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetWeekGridBody(
    today: LocalDate,
    weekDates: List<LocalDate>,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    fallbackEvents: List<CalendarEvent>,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    showSocialBadges: Boolean,
    onEventClick: (CalendarEvent) -> Unit
) {
    val dayShortFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .testTag("widget_body_WEEK"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 7-Day Week Strip inside Widget
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekDates.forEach { date ->
                val isToday = date == today
                val dayEvents = eventsByDate[date].orEmpty()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isToday) SunriseCoral.copy(alpha = 0.22f)
                            else primaryTextColor.copy(alpha = 0.06f)
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = date.format(dayShortFormatter).uppercase(Locale.US),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday) SunriseCoral else secondaryTextColor
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        dayEvents.take(3).forEach { ev ->
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(ev.color.hex))
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Week Highlights below the 7-day strip
        val weekEvents = weekDates.flatMap { eventsByDate[it].orEmpty() }.ifEmpty { fallbackEvents }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekEvents.forEach { event ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEventClick(event) }
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(event.color.hex))
                    )
                    Text(
                        text = "${event.date.format(dayShortFormatter)} · ${event.title}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                    if (showSocialBadges) {
                        Text(
                            text = event.platform.badgeLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetMonthGridBody(
    today: LocalDate,
    monthGridDates: List<LocalDate>,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    upcomingEvents: List<CalendarEvent>,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onEventClick: (CalendarEvent) -> Unit
) {
    val activeMonth = YearMonth.from(today)
    val sundayAlignedGrid = remember(activeMonth, monthGridDates) {
        if (monthGridDates.size >= 7 && monthGridDates.first().dayOfWeek == java.time.DayOfWeek.SUNDAY) {
            monthGridDates
        } else {
            CalendarDateUtils.getMonthGridDates(activeMonth, startWeekOnMonday = false)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .testTag("widget_body_MONTH"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            sundayAlignedGrid.take(7).forEachIndexed { idx, d ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.US),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 0) SunriseCoral else secondaryTextColor
                    )
                }
            }
        }
        // Month Calendar Grid inside Widget
        sundayAlignedGrid.chunked(7).take(6).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    val isToday = date == today
                    val inMonth = YearMonth.from(date) == activeMonth
                    val hasEvents = eventsByDate[date].orEmpty().isNotEmpty()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isToday) SunriseCoral else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                fontSize = 10.sp,
                                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                color = when {
                                    isToday -> Color.White
                                    inMonth -> primaryTextColor
                                    else -> secondaryTextColor.copy(alpha = 0.4f)
                                }
                            )
                        }
                        if (hasEvents) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(SunriseAmber)
                            )
                        }
                    }
                }
            }
        }

        // Mini scrollable upcoming footer inside Monthly Widget
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 120.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            upcomingEvents.forEach { event ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEventClick(event) }
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "• ${event.title}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = event.platform.badgeLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetCalendarViewBody(
    today: LocalDate,
    monthGridDates: List<LocalDate>,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    upcomingEvents: List<CalendarEvent>,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    showSocialBadges: Boolean,
    onEventClick: (CalendarEvent) -> Unit
) {
    var selectedDate by remember(today) { mutableStateOf(today) }
    val activeMonth = YearMonth.from(today)
    val sundayAlignedGrid = remember(activeMonth, monthGridDates) {
        if (monthGridDates.size >= 7 && monthGridDates.first().dayOfWeek == java.time.DayOfWeek.SUNDAY) {
            monthGridDates
        } else {
            CalendarDateUtils.getMonthGridDates(activeMonth, startWeekOnMonday = false)
        }
    }
    val selectedDayEvents = eventsByDate[selectedDate].orEmpty().ifEmpty { upcomingEvents }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .testTag("widget_body_CALENDAR"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activeMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = primaryTextColor
            )
            Text(
                text = "${selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))} · ${selectedDayEvents.size} events",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SunriseAmber
            )
        }

        // Dynamic Sunday-first weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            sundayAlignedGrid.take(7).forEachIndexed { idx, d ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.US),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 0) SunriseCoral else secondaryTextColor
                    )
                }
            }
        }

        // Interactive Month Calendar Grid
        sundayAlignedGrid.chunked(7).take(6).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    val isToday = date == today
                    val isSelected = date == selectedDate
                    val inMonth = YearMonth.from(date) == activeMonth
                    val dayEvents = eventsByDate[date].orEmpty()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedDate = date }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> SunriseCoral
                                        isToday -> SunriseAmber.copy(alpha = 0.25f)
                                        else -> Color.Transparent
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                fontSize = 10.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                color = when {
                                    isSelected -> Color.White
                                    isToday -> SunriseCoral
                                    inMonth -> primaryTextColor
                                    else -> secondaryTextColor.copy(alpha = 0.4f)
                                }
                            )
                        }
                        if (dayEvents.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                dayEvents.take(3).forEach { ev ->
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(Color(ev.color.hex))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = secondaryTextColor.copy(alpha = 0.18f))

        // Scrollable event list for the selected day / upcoming events
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 150.dp)
                .verticalScroll(rememberScrollState())
                .testTag("widget_calendar_events_scroll"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (selectedDayEvents.isEmpty()) {
                Text(
                    text = "No events scheduled for this selection.",
                    fontSize = 11.sp,
                    color = secondaryTextColor,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                selectedDayEvents.forEach { event ->
                    val barColor = Color(event.color.hex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(barColor.copy(alpha = 0.14f))
                            .clickable { onEventClick(event) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(barColor)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${event.date.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))} · ${if (event.isAllDay) "All Day" else CalendarDateUtils.formatTime(event.startTime)}",
                                fontSize = 9.sp,
                                color = secondaryTextColor
                            )
                        }
                        if (showSocialBadges) {
                            Text(
                                text = event.platform.badgeLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }
                    }
                }
            }
        }
    }
}
