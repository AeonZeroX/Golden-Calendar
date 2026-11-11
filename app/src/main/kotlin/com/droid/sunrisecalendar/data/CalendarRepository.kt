package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.UiScalePreset
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CalendarRepository(
    private val dataSource: CalendarDataSource,
    private val anchorDate: LocalDate = LocalDate.now()
) {
    private val _rawEvents = MutableStateFlow(dataSource.loadEvents())
    val rawEvents: StateFlow<List<CalendarEvent>> = _rawEvents.asStateFlow()

    private val _platformAccounts = MutableStateFlow(dataSource.loadPlatformAccounts())
    val platformAccounts: StateFlow<List<PlatformAccount>> = _platformAccounts.asStateFlow()

    fun saveEvent(event: CalendarEvent): CalendarEvent {
        val normalizedId = event.id.ifBlank { "evt-${UUID.randomUUID()}" }.substringBefore("_")
        val toSave = event.copy(id = normalizedId)
        dataSource.upsertEvent(toSave)
        refreshState()
        return toSave
    }

    fun deleteEvent(eventId: String) {
        dataSource.deleteEvent(eventId)
        refreshState()
    }

    fun toggleTaskCompleted(eventId: String) {
        val baseId = eventId.substringBefore("_")
        val existing = _rawEvents.value.firstOrNull { it.id == baseId || it.id == eventId } ?: return
        val updated = existing.copy(isCompleted = !existing.isCompleted)
        dataSource.upsertEvent(updated)
        refreshState()
    }

    fun updateRsvpStatus(eventId: String, status: RsvpStatus) {
        val baseId = eventId.substringBefore("_")
        val existing = _rawEvents.value.firstOrNull { it.id == baseId || it.id == eventId } ?: return
        val updated = existing.copy(rsvpStatus = status)
        dataSource.upsertEvent(updated)
        refreshState()
    }

    fun togglePlatform(platform: IntegrationPlatform) {
        val current = _platformAccounts.value.firstOrNull { it.platform == platform } ?: return
        dataSource.updatePlatformEnabled(platform, !current.isEnabled)
        refreshState()
    }

    fun loginToPlatform(platform: IntegrationPlatform, accountHandle: String) {
        dataSource.updatePlatformLogin(platform, accountHandle, isEnabled = true)
        refreshState()
    }

    fun isOnboardingCompleted(): Boolean = dataSource.isOnboardingCompleted()

    fun setOnboardingCompleted(completed: Boolean) {
        dataSource.setOnboardingCompleted(completed)
    }

    fun loadUiScalePreset(): UiScalePreset = dataSource.loadUiScalePreset()

    fun saveUiScalePreset(preset: UiScalePreset) {
        dataSource.saveUiScalePreset(preset)
    }

    fun loadLayoutOverrideMode(): LayoutOverrideMode = dataSource.loadLayoutOverrideMode()

    fun saveLayoutOverrideMode(mode: LayoutOverrideMode) {
        dataSource.saveLayoutOverrideMode(mode)
    }

    fun syncConnectedPlatforms(): Int {
        val extraEvents = SunriseSeedData.extraSyncedPlatformEvents(anchorDate)
        extraEvents.forEach { dataSource.upsertEvent(it) }
        refreshState()
        return extraEvents.size
    }

    fun getUpcomingEventsForWidget(
        fromDate: LocalDate = anchorDate,
        limit: Int = 6
    ): List<CalendarEvent> {
        val enabledPlatforms = _platformAccounts.value
            .filter { it.isEnabled }
            .map { it.platform }
            .toSet()
        val rangeEnd = fromDate.plusDays(14)
        return _rawEvents.value
            .filter { it.platform in enabledPlatforms }
            .flatMap { CalendarDateUtils.expandEventOccurrences(it, fromDate, rangeEnd) }
            .sortedWith(compareBy<CalendarEvent> { it.date }.thenBy { if (it.isAllDay) 0 else 1 }.thenBy { it.startTime })
            .take(limit)
    }

    private fun refreshState() {
        val events = dataSource.loadEvents()
        _rawEvents.value = events
        val countsByPlatform = events.groupingBy { it.platform }.eachCount()
        _platformAccounts.value = dataSource.loadPlatformAccounts().map { account ->
            account.copy(syncedEventCount = countsByPlatform[account.platform] ?: 0)
        }
    }
}
