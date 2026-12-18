package com.droid.sunrisecalendar.wear

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.AppCard
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Golden Calendar Wear OS companion app paired with the main Android Golden Calendar app.
 *
 * Features built specifically for Wear OS users:
 * - True-black OLED round UI with curved TimeText & rotary crown scroll (`ScalingLazyColumn`)
 * - Glanceable "Up Next" countdown card + live ZIP/location-linked weather synced from Android phone
 * - 1-tap Wrist RSVP (Going / Maybe / Decline), +10m Snooze & Google Maps wrist navigation
 * - 1-tap Task Check-off (`ToggleChip`) synced back to paired Android phone
 * - Voice Dictation (`RecognizerIntent`) & 1-tap quick-add presets (+15m Focus, +30m Meeting, Quick Task)
 */
class SunriseWearActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val startInQuickAdd = intent?.getBooleanExtra(EXTRA_QUICK_ADD, false) == true
        setContent {
            MaterialTheme {
                SunriseWearRoot(startInQuickAdd = startInQuickAdd)
            }
        }
    }

    companion object {
        const val EXTRA_QUICK_ADD = "quick_add"
    }
}

@Composable
private fun SunriseWearRoot(startInQuickAdd: Boolean) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf(WearCalendarStore.loadSnapshot(context)) }
    var pairedPhoneName by remember { mutableStateOf("") }
    var selectedEventId by remember { mutableStateOf<String?>(null) }
    var showQuickAdd by remember { mutableStateOf(startInQuickAdd) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty().trim()
            if (spoken.isNotBlank()) {
                snapshot = WearCalendarStore.addQuickEventLocally(context, spoken, durationMinutes = 30)
                statusBanner = "Added \"$spoken\""
                showQuickAdd = false
                scope.launch(Dispatchers.IO) {
                    WearCalendarStore.sendActionToPhone(
                        context = context,
                        path = WearCalendarStore.PATH_ACTION_QUICK_EVENT,
                        payloadJson = WearCalendarStore.buildQuickEventActionJson(spoken, 30)
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val discovered = withContext(Dispatchers.IO) {
            WearCalendarStore.sendActionToPhone(context, WearCalendarStore.PATH_ACTION_REQUEST_SYNC, "{}")
            WearCalendarStore.discoverPairedPhoneName(context)
        }
        pairedPhoneName = discovered
        snapshot = WearCalendarStore.loadSnapshot(context)
    }

    val accent = Color(snapshot.accentHex)
    val selectedEvent = selectedEventId?.let { id -> snapshot.events.firstOrNull { it.id == id } }

    when {
        selectedEvent != null -> {
            WearEventDetailScreen(
                event = selectedEvent,
                accent = accent,
                onUpdateRsvp = { newRsvp ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    snapshot = WearCalendarStore.updateEventRsvpLocally(context, selectedEvent.id, newRsvp)
                    statusBanner = "RSVP: $newRsvp"
                    scope.launch(Dispatchers.IO) {
                        WearCalendarStore.sendActionToPhone(
                            context = context,
                            path = WearCalendarStore.PATH_ACTION_RSVP,
                            payloadJson = WearCalendarStore.buildRsvpActionJson(selectedEvent.id, newRsvp)
                        )
                    }
                },
                onSnooze10Min = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    statusBanner = "Snoozed +10m"
                    scope.launch(Dispatchers.IO) {
                        WearCalendarStore.sendActionToPhone(
                            context = context,
                            path = WearCalendarStore.PATH_ACTION_SNOOZE,
                            payloadJson = WearCalendarStore.buildSnoozeActionJson(selectedEvent.id, 10)
                        )
                    }
                    selectedEventId = null
                },
                onNavigateLocation = { loc ->
                    runCatching {
                        val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(loc)}")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(mapIntent)
                    }
                },
                onBack = { selectedEventId = null }
            )
        }

        showQuickAdd -> {
            WearQuickAddScreen(
                accent = accent,
                onLaunchVoice = {
                    runCatching {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say event or Task: ...")
                        }
                        voiceLauncher.launch(intent)
                    }
                },
                onQuickAddPreset = { title, mins ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    snapshot = WearCalendarStore.addQuickEventLocally(context, title, mins)
                    statusBanner = "Added $title"
                    showQuickAdd = false
                    scope.launch(Dispatchers.IO) {
                        WearCalendarStore.sendActionToPhone(
                            context = context,
                            path = WearCalendarStore.PATH_ACTION_QUICK_EVENT,
                            payloadJson = WearCalendarStore.buildQuickEventActionJson(title, mins)
                        )
                    }
                },
                onBack = { showQuickAdd = false }
            )
        }

        else -> {
            WearAgendaHomeScreen(
                snapshot = snapshot,
                pairedPhoneName = pairedPhoneName,
                accent = accent,
                statusBanner = statusBanner,
                onSelectEvent = { ev -> selectedEventId = ev.id },
                onToggleTask = { ev ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    snapshot = WearCalendarStore.toggleTaskLocally(context, ev.id)
                    statusBanner = if (!ev.isCompleted) "Task done ✓" else "Task reopened"
                    scope.launch(Dispatchers.IO) {
                        WearCalendarStore.sendActionToPhone(
                            context = context,
                            path = WearCalendarStore.PATH_ACTION_TOGGLE_TASK,
                            payloadJson = WearCalendarStore.buildToggleTaskActionJson(ev.id)
                        )
                    }
                },
                onOpenQuickAdd = { showQuickAdd = true },
                onRequestSync = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    statusBanner = "Syncing with phone…"
                    scope.launch {
                        val sent = withContext(Dispatchers.IO) {
                            WearCalendarStore.sendActionToPhone(context, WearCalendarStore.PATH_ACTION_REQUEST_SYNC, "{}")
                        }
                        snapshot = WearCalendarStore.loadSnapshot(context)
                        statusBanner = if (sent) "Synced with phone ✓" else "Offline · using watch cache"
                    }
                }
            )
        }
    }
}

@Composable
private fun WearAgendaHomeScreen(
    snapshot: WearCalendarSnapshot,
    pairedPhoneName: String,
    accent: Color,
    statusBanner: String?,
    onSelectEvent: (WearCalendarEvent) -> Unit,
    onToggleTask: (WearCalendarEvent) -> Unit,
    onOpenQuickAdd: () -> Unit,
    onRequestSync: () -> Unit
) {
    val listState = rememberScalingLazyListState()
    val nextUp = remember(snapshot) { WearCalendarStore.nextUpcomingEvent(snapshot) }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ListHeader {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "GOLDEN CALENDAR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = if (pairedPhoneName.isNotBlank()) "Wear OS · $pairedPhoneName" else "Wear OS Companion",
                            fontSize = 9.sp,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (snapshot.showWeatherOnTile) {
                            Text(
                                text = "${snapshot.weather.icon} ${snapshot.weather.tempDisplay} · ${snapshot.weather.location.substringBefore(",")}",
                                fontSize = 11.sp,
                                color = Color(0xFFFFB340),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!statusBanner.isNullOrBlank()) {
                item {
                    Text(
                        text = statusBanner,
                        fontSize = 10.sp,
                        color = Color(0xFF4DB6AC),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            if (nextUp != null) {
                item {
                    val countdown = WearCalendarStore.formatCountdownLabel(nextUp)
                    AppCard(
                        onClick = { onSelectEvent(nextUp) },
                        appName = {
                            Text(
                                text = "UP NEXT · $countdown",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                        },
                        time = {
                            Text(
                                text = nextUp.platformLabel,
                                fontSize = 9.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        },
                        title = {
                            Text(
                                text = nextUp.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.fillMaxWidth(0.94f)
                    ) {
                        Text(
                            text = buildString {
                                append(nextUp.timeRange)
                                if (nextUp.location.isNotBlank()) {
                                    append(" · ")
                                    append(nextUp.location)
                                }
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "All clear today ☀️\nOpen Golden Calendar on phone or tap + Quick Add.",
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            items(snapshot.events.filter { it.id != nextUp?.id }.take(12), key = { it.id }) { ev ->
                if (ev.isTask) {
                    ToggleChip(
                        checked = ev.isCompleted,
                        onCheckedChange = { onToggleTask(ev) },
                        label = {
                            Text(
                                text = ev.title,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        secondaryLabel = {
                            Text(
                                text = if (ev.isCompleted) "Completed ✓" else "Task · ${ev.timeRange}",
                                fontSize = 10.sp
                            )
                        },
                        toggleControl = { Switch(checked = ev.isCompleted) },
                        modifier = Modifier.fillMaxWidth(0.94f)
                    )
                } else {
                    AppCard(
                        onClick = { onSelectEvent(ev) },
                        appName = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(ev.colorHex))
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(ev.platformLabel, fontSize = 10.sp, color = Color(0xFFCBD5E1))
                            }
                        },
                        time = {
                            Text(ev.rsvp, fontSize = 9.sp, color = accent)
                        },
                        title = {
                            Text(
                                text = ev.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.fillMaxWidth(0.94f)
                    ) {
                        Text(ev.timeRange, fontSize = 10.sp, color = Color(0xFF94A3B8))
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactChip(
                        onClick = onOpenQuickAdd,
                        label = { Text("Quick Add", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.Add, contentDescription = "Quick Add", modifier = Modifier.size(16.dp)) },
                        colors = ChipDefaults.primaryChipColors(backgroundColor = accent)
                    )
                    CompactChip(
                        onClick = onRequestSync,
                        label = { Text("Sync", fontSize = 11.sp) },
                        icon = { Icon(Icons.Default.Sync, contentDescription = "Sync", modifier = Modifier.size(15.dp)) },
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            }
        }
    }
}

@Composable
private fun WearEventDetailScreen(
    event: WearCalendarEvent,
    accent: Color,
    onUpdateRsvp: (String) -> Unit,
    onSnooze10Min: () -> Unit,
    onNavigateLocation: (String) -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberScalingLazyListState()
    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ListHeader {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = event.platformLabel.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(event.colorHex)
                        )
                        Text(
                            text = event.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = event.timeRange,
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            item {
                Chip(
                    onClick = { onUpdateRsvp("GOING") },
                    label = { Text("RSVP: Going", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    secondaryLabel = { if (event.rsvp == "GOING") Text("Selected ✓", fontSize = 10.sp) },
                    icon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = if (event.rsvp == "GOING") {
                        ChipDefaults.primaryChipColors(backgroundColor = Color(0xFF00897B))
                    } else {
                        ChipDefaults.secondaryChipColors()
                    },
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactChip(
                        onClick = { onUpdateRsvp("MAYBE") },
                        label = { Text("Maybe", fontSize = 11.sp) },
                        colors = if (event.rsvp == "MAYBE") {
                            ChipDefaults.primaryChipColors(backgroundColor = accent)
                        } else {
                            ChipDefaults.secondaryChipColors()
                        }
                    )
                    CompactChip(
                        onClick = { onUpdateRsvp("DECLINED") },
                        label = { Text("Decline", fontSize = 11.sp) },
                        colors = if (event.rsvp == "DECLINED") {
                            ChipDefaults.primaryChipColors(backgroundColor = Color(0xFFD32F2F))
                        } else {
                            ChipDefaults.secondaryChipColors()
                        }
                    )
                }
            }

            item {
                Chip(
                    onClick = onSnooze10Min,
                    label = { Text("Snooze +10 min", fontSize = 12.sp) },
                    icon = { Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            if (event.location.isNotBlank()) {
                item {
                    Chip(
                        onClick = { onNavigateLocation(event.location) },
                        label = { Text("Navigate", fontSize = 12.sp) },
                        secondaryLabel = {
                            Text(event.location, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        icon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = ChipDefaults.secondaryChipColors(),
                        modifier = Modifier.fillMaxWidth(0.92f)
                    )
                }
            }

            item {
                CompactChip(
                    onClick = onBack,
                    label = { Text("Back", fontSize = 11.sp) },
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(15.dp)) },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
    }
}

@Composable
private fun WearQuickAddScreen(
    accent: Color,
    onLaunchVoice: () -> Unit,
    onQuickAddPreset: (String, Int) -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberScalingLazyListState()
    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ListHeader {
                    Text(
                        text = "QUICK ADD ON WATCH",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
            }

            item {
                Chip(
                    onClick = onLaunchVoice,
                    label = { Text("Voice Dictate", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    secondaryLabel = { Text("Speak an event or task", fontSize = 10.sp) },
                    icon = { Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = ChipDefaults.primaryChipColors(backgroundColor = accent),
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            item {
                Chip(
                    onClick = { onQuickAddPreset("Focus Block", 15) },
                    label = { Text("+15m Focus Block", fontSize = 12.sp) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            item {
                Chip(
                    onClick = { onQuickAddPreset("Quick Sync", 30) },
                    label = { Text("+30m Quick Meeting", fontSize = 12.sp) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            item {
                Chip(
                    onClick = { onQuickAddPreset("Task: Follow up from Watch", 15) },
                    label = { Text("+ Quick Wrist Task", fontSize = 12.sp) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                CompactChip(
                    onClick = onBack,
                    label = { Text("Cancel", fontSize = 11.sp) },
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel", modifier = Modifier.size(15.dp)) },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
    }
}
