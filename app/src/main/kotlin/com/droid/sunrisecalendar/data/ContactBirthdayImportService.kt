package com.droid.sunrisecalendar.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.EventAvailability
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.RecurrenceRule
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/** Where a contact's birthday came from. */
enum class ContactBirthdaySource(val label: String, val tag: String) {
    GOOGLE("Google Contacts", "#google-contacts"),
    APPLE("Apple iCloud Contacts", "#apple-contacts"),
    OUTLOOK("Outlook / Exchange Contacts", "#outlook-contacts"),
    SAMSUNG("Samsung Contacts", "#samsung-contacts"),
    DEVICE("Phone Contacts", "#phone-contacts");

    companion object {
        /** Maps an Android `RawContacts.ACCOUNT_TYPE` to a friendly contacts source. */
        fun fromAccountType(accountType: String?): ContactBirthdaySource {
            val t = accountType.orEmpty().lowercase(Locale.US)
            return when {
                "google" in t -> GOOGLE
                "icloud" in t || "apple" in t || "davdroid" in t || "bitfire" in t || "carddav" in t -> APPLE
                "exchange" in t || "outlook" in t || "microsoft" in t || "eas" in t -> OUTLOOK
                "samsung" in t || "sec.android" in t -> SAMSUNG
                else -> DEVICE
            }
        }
    }
}

/** A birthday read from Google / Apple (iCloud) / phone contacts or an Apple Contacts `.vcf` export. */
data class ContactBirthday(
    val contactKey: String,
    val displayName: String,
    val month: Int,
    val day: Int,
    val birthYear: Int? = null,
    val source: ContactBirthdaySource = ContactBirthdaySource.DEVICE
)

/**
 * Imports birthdays from the Contacts app (Google Contacts and Apple iCloud contacts synced to Android via
 * CardDAV, plus Outlook/Samsung/phone contacts) and from Apple Contacts `.vcf` exports, turning each into a
 * yearly, all-day, pink colour-coded [IntegrationPlatform.BIRTHDAYS] calendar event.
 */
object ContactBirthdayImportService {

    const val ID_PREFIX = "contact-bday-"

    private val isoFull = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})""")
    private val noYear = Regex("""^--(\d{1,2})-?(\d{1,2})""")
    private val compact = Regex("""^(\d{4})(\d{2})(\d{2})$""")
    private val slashUs = Regex("""^(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?$""")
    private val dotEu = Regex("""^(\d{1,2})\.(\d{1,2})\.(\d{4})$""")

    /**
     * Parses the birthday formats stored by Google, Apple (vCard `BDAY`), Samsung and Exchange:
     * `1990-04-12`, `--04-12`, `--0412`, `19900412`, `04/12/1990`, `12.04.1990`, `1990-04-12T00:00:00Z`.
     * Returns (month, day, year?) or null.
     */
    fun parseBirthday(raw: String?): Triple<Int, Int, Int?>? {
        val s = raw?.trim()?.substringBefore("T")?.trim().orEmpty()
        if (s.isBlank()) return null
        fun valid(m: Int, d: Int) = m in 1..12 && d in 1..31
        isoFull.find(s)?.let { r ->
            val (y, m, d) = r.destructured
            val year = y.toInt().takeIf { it in 1801..2200 && it != 1604 }
            return if (valid(m.toInt(), d.toInt())) Triple(m.toInt(), d.toInt(), year) else null
        }
        noYear.find(s)?.let { r ->
            val (m, d) = r.destructured
            return if (valid(m.toInt(), d.toInt())) Triple(m.toInt(), d.toInt(), null) else null
        }
        compact.find(s)?.let { r ->
            val (y, m, d) = r.destructured
            val year = y.toInt().takeIf { it in 1801..2200 && it != 1604 }
            return if (valid(m.toInt(), d.toInt())) Triple(m.toInt(), d.toInt(), year) else null
        }
        slashUs.find(s)?.let { r ->
            val m = r.groupValues[1].toInt()
            val d = r.groupValues[2].toInt()
            val y = r.groupValues[3].toIntOrNull()?.let { if (it < 100) it + 1900 else it }
            return if (valid(m, d)) Triple(m, d, y) else null
        }
        dotEu.find(s)?.let { r ->
            val d = r.groupValues[1].toInt()
            val m = r.groupValues[2].toInt()
            return if (valid(m, d)) Triple(m, d, r.groupValues[3].toInt()) else null
        }
        return null
    }

    /** Parses an Apple Contacts / Google Contacts `.vcf` (vCard 3.0/4.0) export into birthdays. */
    fun parseVcf(vcf: String, source: ContactBirthdaySource = ContactBirthdaySource.APPLE): List<ContactBirthday> {
        // Unfold folded lines (RFC 6350 §3.2)
        val unfolded = vcf.replace("\r\n", "\n").replace(Regex("\n[ \t]"), "")
        val results = mutableListOf<ContactBirthday>()
        var name = ""
        var structuredName = ""
        var bday: String? = null
        var uid = ""
        unfolded.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            val upper = line.uppercase(Locale.US)
            when {
                upper == "BEGIN:VCARD" -> { name = ""; structuredName = ""; bday = null; uid = "" }
                upper.startsWith("FN") && line.contains(":") -> name = line.substringAfter(":").trim()
                upper.startsWith("N:") || upper.startsWith("N;") -> {
                    val parts = line.substringAfter(":").split(";")
                    structuredName = listOfNotNull(parts.getOrNull(1), parts.getOrNull(0))
                        .filter { it.isNotBlank() }.joinToString(" ").trim()
                }
                upper.startsWith("BDAY") && line.contains(":") -> bday = line.substringAfter(":").trim()
                upper.startsWith("UID") && line.contains(":") -> uid = line.substringAfter(":").trim()
                upper == "END:VCARD" -> {
                    val display = name.ifBlank { structuredName }
                    val parsed = parseBirthday(bday)
                    if (display.isNotBlank() && parsed != null) {
                        results.add(
                            ContactBirthday(
                                contactKey = uid.ifBlank { display.lowercase(Locale.US) },
                                displayName = display.replace("\\,", ",").replace("\\;", ";"),
                                month = parsed.first,
                                day = parsed.second,
                                birthYear = parsed.third,
                                source = source
                            )
                        )
                    }
                }
            }
        }
        return results.distinctBy { "${it.displayName.lowercase(Locale.US)}-${it.month}-${it.day}" }
    }

    fun hasContactsPermission(context: Context): Boolean = runCatching {
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    /**
     * Reads every contact birthday from Android's Contacts provider — Google Contacts, Apple iCloud contacts
     * synced via CardDAV (e.g. DAVx⁵), Outlook/Exchange, Samsung and on-device contacts. Requires READ_CONTACTS.
     */
    fun queryDeviceContactBirthdays(context: Context): List<ContactBirthday> = runCatching {
        if (!hasContactsPermission(context)) return emptyList()
        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Event.START_DATE,
            ContactsContract.RawContacts.ACCOUNT_TYPE
        )
        val selection = "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?"
        val args = arrayOf(
            ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
        )
        val out = mutableListOf<ContactBirthday>()
        context.contentResolver.query(ContactsContract.Data.CONTENT_URI, projection, selection, args, null)?.use { c ->
            while (c.moveToNext()) {
                val contactId = c.getLong(0)
                val name = c.getString(1).orEmpty().trim()
                val parsed = parseBirthday(c.getString(2)) ?: continue
                if (name.isBlank()) continue
                out.add(
                    ContactBirthday(
                        contactKey = contactId.toString(),
                        displayName = name,
                        month = parsed.first,
                        day = parsed.second,
                        birthYear = parsed.third,
                        source = ContactBirthdaySource.fromAccountType(c.getString(3))
                    )
                )
            }
        }
        out.distinctBy { "${it.displayName.lowercase(Locale.US)}-${it.month}-${it.day}" }
    }.getOrDefault(emptyList())

    /** Formats the standard human-readable birthdate fallback (e.g. "May 14, 1995" or "May 14"). */
    fun formatUsualBirthdate(month: Int, day: Int, birthYear: Int? = null): String {
        val monthName = runCatching {
            java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.SHORT, Locale.US)
        }.getOrDefault(month.toString())
        return if (birthYear != null) "$monthName $day, $birthYear" else "$monthName $day"
    }

    /**
     * Converts birthdays into yearly, all-day, pink colour-coded Birthday events.
     * Always includes the usual formatted birthdate so events remain informative even if the Contacts app
     * is unavailable or unlinked.
     */
    fun toBirthdayEvents(birthdays: List<ContactBirthday>, anchorDate: LocalDate): List<CalendarEvent> =
        birthdays.mapNotNull { b ->
            val day = if (b.month == 2 && b.day == 29) 28 else b.day
            // Anchor the yearly series at last year so past & upcoming birthdays both appear (birth year kept for age).
            val baseYear = anchorDate.year - 1
            val date = runCatching { LocalDate.of(baseYear, b.month, day) }.getOrNull() ?: return@mapNotNull null
            val keySafe = b.contactKey.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-').take(40)
            val turning = b.birthYear?.let { anchorDate.year - it }?.takeIf { it in 1..130 }
            val usualDate = formatUsualBirthdate(b.month, b.day, b.birthYear)
            CalendarEvent(
                id = "$ID_PREFIX${b.source.name.lowercase(Locale.US)}-$keySafe",
                title = "🎂 ${b.displayName}'s Birthday",
                description = buildString {
                    append("Birthdate: $usualDate · Linked from ${b.source.label}")
                    if (turning != null) append(" · turns $turning in ${anchorDate.year}")
                },
                date = date,
                startTime = LocalTime.MIDNIGHT,
                endTime = LocalTime.of(23, 59),
                isAllDay = true,
                platform = IntegrationPlatform.BIRTHDAYS,
                color = EventColor.ROSE_BERRY,
                recurrence = RecurrenceRule.YEARLY,
                entryType = CreationEntryType.SERIES,
                socialHandle = b.source.label,
                reminderMinutes = -1,
                availability = EventAvailability.FREE,
                tags = listOf("#birthday", "#contact-linked", b.source.tag)
            )
        }

    /**
     * Links contact birthdays to matching existing birthday events (avoiding duplicates) and creates new
     * yearly birthday events for unmatched contacts. Returns `(eventsToUpsert, linkedExistingCount)`.
     */
    fun matchAndLinkBirthdayEvents(
        existingEvents: List<CalendarEvent>,
        birthdays: List<ContactBirthday>,
        anchorDate: LocalDate
    ): Pair<List<CalendarEvent>, Int> {
        val candidateBirthdays = existingEvents.filter {
            it.platform == IntegrationPlatform.BIRTHDAYS || it.title.contains("birthday", ignoreCase = true)
        }
        val upserts = mutableListOf<CalendarEvent>()
        var linkedCount = 0

        birthdays.forEach { contact ->
            val firstToken = contact.displayName.trim().lowercase(Locale.US).substringBefore(" ")
            val usualDate = formatUsualBirthdate(contact.month, contact.day, contact.birthYear)
            val existingMatch = candidateBirthdays.firstOrNull { ev ->
                val sameMonthDay = ev.date.monthValue == contact.month && ev.date.dayOfMonth == contact.day
                val nameHit = ev.title.contains(contact.displayName, ignoreCase = true) ||
                    (firstToken.length >= 3 && ev.title.contains(firstToken, ignoreCase = true))
                sameMonthDay && nameHit && !ev.id.startsWith(ID_PREFIX)
            }
            if (existingMatch != null) {
                linkedCount += 1
                val updatedTags = (existingMatch.tags + listOf("#birthday", "#contact-linked", contact.source.tag)).distinct()
                val linkNote = "Linked contact: ${contact.displayName} (${contact.source.label}) · Birthdate: $usualDate"
                val updatedDesc = if (existingMatch.description.contains("Linked contact:", ignoreCase = true)) {
                    existingMatch.description
                } else {
                    listOf(existingMatch.description.trim(), linkNote).filter { it.isNotBlank() }.joinToString("\n")
                }
                upserts.add(
                    existingMatch.copy(
                        description = updatedDesc,
                        socialHandle = existingMatch.socialHandle.ifBlank { contact.source.label },
                        tags = updatedTags
                    )
                )
            } else {
                upserts.addAll(toBirthdayEvents(listOf(contact), anchorDate))
            }
        }
        return upserts to linkedCount
    }
}
