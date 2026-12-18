package com.droid.sunrisecalendar.ui.sheets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.droid.sunrisecalendar.data.SunriseCalendarShareService
import com.droid.sunrisecalendar.data.SunriseEventNotificationEngine
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.CalendarEvent
import java.io.File
import java.time.LocalDate

@Composable
fun ShareAppAndCalendarDialog(
    appCustomization: AppCustomizationConfig,
    events: List<CalendarEvent>,
    today: LocalDate,
    subscribedIcsUrls: List<String>,
    onSubscribeLiveIcsUrl: (String) -> Unit,
    onRemoveSubscribedIcsUrl: (String) -> Unit,
    onImportIcsFile: (File) -> Unit,
    onReportStatus: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accentPrimary = Color(appCustomization.themeAccent.primaryHex)
    val accentSecondary = Color(appCustomization.themeAccent.secondaryHex)
    var sharedCalendarUrlInput by remember { mutableStateOf("") }
    var feedbackBanner by remember { mutableStateOf("") }

    val icsFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (content.isNotBlank()) {
                    val tempFile = File(context.cacheDir, "imported_shared_${System.currentTimeMillis()}.ics")
                    tempFile.writeText(content)
                    onImportIcsFile(tempFile)
                    feedbackBanner = "Imported shared .ics calendar into Golden Calendar!"
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f)
                .testTag("share_app_and_calendar_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(accentPrimary, accentSecondary)))
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = Color.White,
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        tint = accentPrimary
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "SHARE GOLDEN CALENDAR & CALENDARS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.9f),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Share App, Google Calendar & iCal Feeds",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_share_dialog_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Share Menu", tint = Color.White)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (feedbackBanner.isNotBlank()) {
                        item {
                            Surface(
                                color = accentPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = feedbackBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentPrimary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    // CARD 1: SHARE SUNRISE CALENDAR APP
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = accentPrimary)
                                    Column {
                                        Text(
                                            text = "1. Share Golden Calendar App",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Send friends the showcase splash page & direct Android APK download link",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Splash Page: ${SunriseCalendarShareService.SPLASH_PAGE_URL}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Direct APK: ${SunriseCalendarShareService.APK_DOWNLOAD_URL}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val message = SunriseCalendarShareService.buildAppShareMessage()
                                            val launched = SunriseCalendarShareService.launchShareTextIntent(
                                                context = context,
                                                subject = "Try Golden Calendar for Android",
                                                text = message
                                            )
                                            feedbackBanner = if (launched) {
                                                "Opened Android Share Sheet with Golden Calendar download link!"
                                            } else {
                                                "Share invite ready: ${SunriseCalendarShareService.SPLASH_PAGE_URL}"
                                            }
                                            onReportStatus(feedbackBanner)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("share_app_invite_button")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share App Link", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(
                                                    ClipData.newPlainText(
                                                        "Golden Calendar Link",
                                                        SunriseCalendarShareService.buildAppShareMessage()
                                                    )
                                                )
                                            }
                                            feedbackBanner = "Copied Golden Calendar splash page & download link!"
                                            onReportStatus(feedbackBanner)
                                            SunriseEventNotificationEngine.triggerAndroidCustomToast(context, feedbackBanner)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("copy_app_link_button")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // CARD 2: SHARE YOUR CALENDAR WITH GOOGLE CALENDAR & ICAL USERS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color(0xFF4285F4))
                                    Column {
                                        Text(
                                            text = "2. Share Your Calendar (Google Calendar & iCal)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Export & send a standard RFC 5545 .ics calendar file or text schedule",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Informational How-It-Works Guide
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("share_how_it_works_guide")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF4285F4), modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "How Calendar Sharing Works",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "• Sharing with Google Calendar users: Tap 'Share Calendar (.ics)' below and send the file via Email, Messages, or Drive. Your recipient opens calendar.google.com → Settings → Import & Export → Import (or taps the .ics attachment on Android) to add your events.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "• Sharing with Apple Calendar / Outlook / iCal users: Tap the shared .ics file on iPhone, Mac, Windows, or Outlook and select 'Add to Calendar'. Standard RFC 5545 format preserves times, locations, Google Maps links, and time zones.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val icsFile = SunriseCalendarShareService.createShareableIcsFile(
                                                context = context,
                                                events = events,
                                                timeZoneId = appCustomization.timeZoneId
                                            )
                                            val launched = SunriseCalendarShareService.launchShareIcsFileIntent(
                                                context = context,
                                                icsFile = icsFile,
                                                subject = "Shared Calendar from Golden Calendar (.ics)",
                                                caption = "Open this .ics file in Google Calendar, Apple Calendar, Outlook, or Golden Calendar.\n\nGet Golden Calendar: ${SunriseCalendarShareService.SPLASH_PAGE_URL}"
                                            )
                                            feedbackBanner = if (launched) {
                                                "Sharing ${events.size} events as golden_calendar_share.ics!"
                                            } else {
                                                "Saved shareable calendar file: ${icsFile.name}"
                                            }
                                            onReportStatus(feedbackBanner)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("share_calendar_ics_button")
                                    ) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share Calendar (.ics)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val text = SunriseCalendarShareService.buildUpcomingScheduleShareText(events, today)
                                            SunriseCalendarShareService.launchShareTextIntent(
                                                context = context,
                                                subject = "My Upcoming Schedule (Golden Calendar)",
                                                text = text
                                            )
                                            feedbackBanner = "Opened Share Sheet with your upcoming schedule text!"
                                            onReportStatus(feedbackBanner)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("share_schedule_text_button")
                                    ) {
                                        Text("Share Text", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // CARD 3: ADD ANOTHER GOOGLE CALENDAR OR ICAL USER'S SHARED CALENDAR
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Link, contentDescription = null, tint = Color(0xFF00897B))
                                    Column {
                                        Text(
                                            text = "3. Subscribe to Friends' Google Calendar or iCal",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Add any public/secret Google Calendar or iCal (.ics / webcal://) URL to sync their schedule",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "What To Do (Step-by-Step):",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "1. Google Calendar user: On calendar.google.com, click ⋮ next to their calendar → Settings and sharing → Integrate calendar → copy 'Public address in iCal format' or 'Secret address in iCal format' (.ics).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "2. Apple iCloud / Outlook / iCal user: Turn on Public Calendar or Publish ICS and copy the webcal:// or https://...ics link.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "3. Paste the link below and tap 'Add & Sync Shared Calendar' — Golden Calendar keeps it updated automatically alongside your own schedule.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = sharedCalendarUrlInput,
                                    onValueChange = { sharedCalendarUrlInput = it },
                                    label = { Text("Google Calendar or iCal URL (.ics / webcal://)", fontSize = 11.sp) },
                                    placeholder = { Text("https://calendar.google.com/calendar/ical/.../basic.ics", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("share_dialog_subscribe_ics_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val normalized = SunriseCalendarShareService.normalizeSharedCalendarUrl(sharedCalendarUrlInput)
                                            if (normalized.isNotBlank()) {
                                                onSubscribeLiveIcsUrl(normalized)
                                                sharedCalendarUrlInput = ""
                                                feedbackBanner = if (SunriseCalendarShareService.isGoogleCalendarIcalUrl(normalized)) {
                                                    "Subscribed to shared Google Calendar feed!"
                                                } else {
                                                    "Subscribed to shared iCal (.ics) feed!"
                                                }
                                            } else {
                                                feedbackBanner = "Enter a valid https:// or webcal:// Google Calendar or .ics URL"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("share_dialog_subscribe_ics_button")
                                    ) {
                                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add & Sync Calendar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            runCatching { icsFilePicker.launch(arrayOf("text/calendar", "*/*")) }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("share_dialog_import_ics_file_button")
                                    ) {
                                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(".ics File", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (subscribedIcsUrls.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = "Active Shared Calendars (${subscribedIcsUrls.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    subscribedIcsUrls.forEach { url ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = url,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { onRemoveSubscribedIcsUrl(url) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Remove shared calendar",
                                                    tint = Color(0xFFD32F2F),
                                                    modifier = Modifier.size(16.dp)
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
