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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.droid.sunrisecalendar.data.HolidayCountry
import com.droid.sunrisecalendar.model.IntegrationPlatform

val BirthdayPink = Color(IntegrationPlatform.BIRTHDAYS.brandColorHex)
val HolidayGreen = Color(IntegrationPlatform.HOLIDAYS.brandColorHex)

/** Small colour-legend dot used in the sidebar & settings to identify Birthdays (pink) and Holidays (green). */
@Composable
fun CalendarColorDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}

/** Onboarding prompt: "Do you want to link your Contacts app?" */
@Composable
fun ContactsBirthdayLinkPromptDialog(
    onLinkContacts: () -> Unit,
    onNotNow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onNotNow,
        icon = { Icon(Icons.Default.Cake, contentDescription = null, tint = BirthdayPink) },
        title = { Text("Link your Contacts app?", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Golden Calendar can import every birthday saved in your Google Contacts or Apple (iCloud) contacts " +
                        "and add them to your calendar as yearly all-day events.",
                    fontSize = 14.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarColorDot(BirthdayPink)
                    Text("Birthdays appear in pink in your sidebar & calendar.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "Only names and birthdays are read — nothing leaves your device.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onLinkContacts,
                colors = ButtonDefaults.buttonColors(containerColor = BirthdayPink),
                modifier = Modifier.testTag("contacts_prompt_link_button")
            ) { Text("Yes, import birthdays", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onNotNow, modifier = Modifier.testTag("contacts_prompt_not_now_button")) {
                Text("Not now")
            }
        },
        modifier = Modifier.testTag("contacts_birthday_link_prompt")
    )
}

/** Country chips for National Holidays. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HolidayCountryChips(
    selectedCode: String,
    enabled: Boolean = true,
    onSelectCountry: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HolidayCountry.entries.forEach { country ->
            FilterChip(
                selected = enabled && country.code.equals(selectedCode, ignoreCase = true),
                onClick = { onSelectCountry(country.code) },
                label = { Text("${country.flag} ${country.displayName}", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HolidayGreen.copy(alpha = 0.18f),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("holiday_country_${country.code}")
            )
        }
    }
}

/** Settings card: link Google / Apple contacts birthdays, import Apple `.vcf`, and National Holidays. */
@Composable
fun ContactsBirthdaysAndHolidaysSettingsCard(
    contactsLinked: Boolean,
    birthdayEventsCount: Int,
    showHolidays: Boolean,
    holidayCountryCode: String,
    holidayEventsCount: Int,
    onLinkContacts: () -> Unit,
    onImportVcf: () -> Unit,
    onUnlinkContacts: () -> Unit,
    onToggleHolidays: () -> Unit,
    onSelectCountry: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("settings_birthdays_holidays_card")
    ) {
        // Birthdays
        Surface(
            color = BirthdayPink.copy(alpha = 0.08f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BirthdayPink.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Cake, contentDescription = null, tint = BirthdayPink, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Contacts Birthdays (Google & Apple)", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (contactsLinked) {
                                "Linked ✓ · $birthdayEventsCount birthdays on your calendar (pink)"
                            } else {
                                "Import every birthday from Google Contacts or Apple iCloud contacts on this phone, or from an Apple Contacts .vcf export."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CalendarColorDot(BirthdayPink)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onLinkContacts,
                        colors = ButtonDefaults.buttonColors(containerColor = BirthdayPink),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_link_contacts_birthdays_button")
                    ) { Text(if (contactsLinked) "Re-sync Birthdays" else "Link Contacts App", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = onImportVcf,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_import_vcf_birthdays_button")
                    ) { Text("Import Apple .vcf", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BirthdayPink) }
                }
                if (contactsLinked) {
                    TextButton(onClick = onUnlinkContacts, modifier = Modifier.testTag("settings_unlink_contacts_birthdays_button")) {
                        Text("Remove imported birthdays", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
                Text(
                    "Tip: Apple iCloud contacts appear automatically if synced to Android (e.g. via DAVx⁵). Otherwise export from iCloud.com → Contacts → Export vCard.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // National Holidays
        Surface(
            color = HolidayGreen.copy(alpha = 0.08f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HolidayGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = HolidayGreen, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("National Holidays", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (showHolidays) {
                                val c = HolidayCountry.fromCode(holidayCountryCode)
                                "${c.flag} ${c.displayName} · $holidayEventsCount holidays shown (green)"
                            } else {
                                "Show public & national holidays for your country."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showHolidays,
                        onCheckedChange = { onToggleHolidays() },
                        colors = SwitchDefaults.colors(checkedTrackColor = HolidayGreen),
                        modifier = Modifier.testTag("settings_show_holidays_switch")
                    )
                }
                HolidayCountryChips(selectedCode = holidayCountryCode, enabled = showHolidays, onSelectCountry = onSelectCountry)
            }
        }
    }
}

/** Collapsible sidebar legend: pink Birthdays & green National Holidays with counts and show/hide toggles. */
@Composable
fun SidebarBirthdaysAndHolidaysLegend(
    accounts: List<com.droid.sunrisecalendar.model.PlatformAccount>,
    onTogglePlatform: (IntegrationPlatform) -> Unit,
    initiallyExpanded: Boolean = false,
    contactsLinked: Boolean = false,
    onSyncContactsBirthdays: (() -> Unit)? = null
) {
    val special = accounts.filter {
        it.platform == IntegrationPlatform.BIRTHDAYS || it.platform == IntegrationPlatform.HOLIDAYS
    }
    if (special.isEmpty()) return
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    androidx.compose.material3.Card(
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sidebar_birthdays_holidays_legend")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 2.dp)
                    .testTag("sidebar_toggle_birthdays_holidays"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "BIRTHDAYS & HOLIDAYS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.6.sp
                    )
                    if (!isExpanded) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            special.forEach { acc ->
                                CalendarColorDot(
                                    if (acc.isEnabled) Color(acc.platform.brandColorHex)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse birthdays and holidays" else "Expand birthdays and holidays",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    special.forEach { account ->
                        val color = Color(account.platform.brandColorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (account.isEnabled) color.copy(alpha = 0.10f) else Color.Transparent)
                                .clickable { onTogglePlatform(account.platform) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("sidebar_legend_${account.platform.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CalendarColorDot(if (account.isEnabled) color else MaterialTheme.colorScheme.outline)
                            Icon(
                                imageVector = if (account.platform == IntegrationPlatform.BIRTHDAYS) Icons.Default.Cake else Icons.Default.Flag,
                                contentDescription = null,
                                tint = if (account.isEnabled) color else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(14.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (account.platform == IntegrationPlatform.BIRTHDAYS) "Birthdays" else "National Holidays",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${account.syncedEventCount} · ${account.accountHandle}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = if (account.isEnabled) "Shown" else "Hidden",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (account.isEnabled) color else MaterialTheme.colorScheme.outline
                            )
                        }
                        if (account.platform == IntegrationPlatform.BIRTHDAYS && onSyncContactsBirthdays != null) {
                            OutlinedButton(
                                onClick = onSyncContactsBirthdays,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .testTag("sidebar_sync_contacts_birthdays_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cake,
                                    contentDescription = null,
                                    tint = BirthdayPink,
                                    modifier = Modifier.size(13.dp)
                                )
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = if (contactsLinked) "Re-sync & Link Contacts" else "Sync Contacts Birthdays",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BirthdayPink
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
