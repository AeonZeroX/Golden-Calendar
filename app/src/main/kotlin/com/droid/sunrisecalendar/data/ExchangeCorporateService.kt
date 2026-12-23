package com.droid.sunrisecalendar.data

import android.content.Context
import android.os.UserManager
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.EventAvailability
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.ExchangeAccountConfig
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.RecurrenceRule
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/**
 * Corporate Exchange (ActiveSync / EWS / Hybrid Microsoft 365) helper service with
 * Android Work Profile (Managed Profile) detection.
 */
object ExchangeCorporateService {

    const val EVENT_ID_PREFIX = "exchange-corp-"
    const val DEFAULT_O365_EWS_URL = "https://outlook.office365.com/EWS/Exchange.asmx"
    const val DEFAULT_O365_EAS_URL = "https://outlook.office365.com/Microsoft-Server-ActiveSync"

    /** Detects whether this Android device has an active managed Work Profile alongside the personal profile. */
    fun hasManagedWorkProfile(context: Context): Boolean = runCatching {
        val um = context.getSystemService(Context.USER_SERVICE) as? UserManager
        (um?.userProfiles?.size ?: 1) > 1
    }.getOrDefault(false)

    /** Normalizes an Exchange Server URL or auto-infers the standard Office 365 / Exchange endpoint. */
    fun normalizeServerUrl(rawUrl: String, protocol: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return when (protocol.lowercase(Locale.US)) {
                "ews" -> DEFAULT_O365_EWS_URL
                else -> DEFAULT_O365_EAS_URL
            }
        }
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) trimmed else "https://$trimmed"
        return withScheme.replace("http://", "https://", ignoreCase = true)
    }

    /** Validates corporate Exchange connection fields; returns a user-friendly error message or null if valid. */
    fun validateConfig(config: ExchangeAccountConfig): String? {
        if (config.email.isBlank() || !config.email.contains("@")) {
            return "Please enter a valid corporate email address (e.g. name@company.com)."
        }
        val normalizedUrl = normalizeServerUrl(config.serverUrl, config.protocol)
        if (!normalizedUrl.startsWith("https://") || normalizedUrl.length < 12) {
            return "Exchange server URL must be a valid HTTPS endpoint."
        }
        return null
    }

    /** Builds representative corporate Exchange meetings linked to [config] for instant verification/onboarding. */
    fun buildSyncedExchangeEvents(
        config: ExchangeAccountConfig,
        anchorDate: LocalDate
    ): List<CalendarEvent> {
        val email = config.email.trim().lowercase(Locale.US)
        val domainLabel = config.domain.trim().ifBlank {
            email.substringAfter("@", "corp").substringBefore(".").uppercase(Locale.US)
        }
        val baseTags = buildList {
            add("#exchange")
            add("#corporate")
            if (config.useWorkProfile) add("#work")
        }
        return listOf(
            CalendarEvent(
                id = "${EVENT_ID_PREFIX}townhall-${anchorDate.year}-${anchorDate.dayOfYear}",
                title = "Corporate All-Hands & Roadmap Review",
                description = "Synced via Exchange (${config.protocol}) · Domain: $domainLabel · Organizer: $email",
                date = anchorDate,
                startTime = LocalTime.of(10, 30),
                endTime = LocalTime.of(11, 30),
                isAllDay = false,
                location = "Microsoft Teams / HQ Conf Room A",
                meetingUrl = "https://teams.microsoft.com/l/meetup-join/golden-exchange",
                platform = IntegrationPlatform.MICROSOFT,
                color = EventColor.MICROSOFT_BLUE,
                recurrence = RecurrenceRule.WEEKLY,
                entryType = CreationEntryType.EVENT,
                socialHandle = email,
                attendees = listOf(email, "Alex Morgan", "Priya Nair", "Jordan Lee"),
                reminderMinutes = 15,
                availability = EventAvailability.BUSY,
                tags = baseTags
            ),
            CalendarEvent(
                id = "${EVENT_ID_PREFIX}sync-${anchorDate.plusDays(1).year}-${anchorDate.plusDays(1).dayOfYear}",
                title = "Security & Compliance Work Sync",
                description = "Managed ${if (config.useWorkProfile) "Work Profile" else "Corporate"} Exchange meeting",
                date = anchorDate.plusDays(1),
                startTime = LocalTime.of(14, 0),
                endTime = LocalTime.of(14, 45),
                isAllDay = false,
                location = "Exchange Room 4B · Floor 12",
                platform = IntegrationPlatform.MICROSOFT,
                color = EventColor.MICROSOFT_BLUE,
                recurrence = RecurrenceRule.NONE,
                entryType = CreationEntryType.EVENT,
                socialHandle = email,
                attendees = listOf(email, "Samira Patel", "IT Security"),
                reminderMinutes = 10,
                availability = EventAvailability.BUSY,
                tags = baseTags
            )
        )
    }
}
