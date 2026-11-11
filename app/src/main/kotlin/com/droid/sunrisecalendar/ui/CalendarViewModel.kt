package com.droid.sunrisecalendar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CalendarViewMode
import com.droid.sunrisecalendar.model.DailyWeather
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.UiScalePreset
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CalendarUiState(
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val viewMode: CalendarViewMode = CalendarViewMode.AGENDA,
    val isMiniMonthExpanded: Boolean = true,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val visibleEvents: List<CalendarEvent> = emptyList(),
    val eventsByDate: Map<LocalDate, List<CalendarEvent>> = emptyMap(),
    val eventsForSelectedDate: List<CalendarEvent> = emptyList(),
    val widgetEvents: List<CalendarEvent> = emptyList(),
    val platformAccounts: List<PlatformAccount> = emptyList(),
    val selectedDateWeather: DailyWeather = CalendarDateUtils.getWeatherForDate(LocalDate.now()),
    val monthGridDates: List<LocalDate> = CalendarDateUtils.getMonthGridDates(YearMonth.now()),
    val weekDates: List<LocalDate> = CalendarDateUtils.getWeekDates(LocalDate.now()),
    val inspectingEvent: CalendarEvent? = null,
    val editingEvent: CalendarEvent? = null,
    val isEventEditorOpen: Boolean = false,
    val isIntegrationsSheetOpen: Boolean = false,
    val isDisplaySettingsOpen: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val isOnboardingVisible: Boolean = true,
    val loginPromptPlatform: IntegrationPlatform? = null,
    val uiScalePreset: UiScalePreset = UiScalePreset.STANDARD_100,
    val layoutOverrideMode: LayoutOverrideMode = LayoutOverrideMode.AUTO_DETECT,
    val lastSyncStatus: String = "Connected · Google, Facebook & Threads active",
    val widgetShowWeather: Boolean = true,
    val widgetShowSocialBadges: Boolean = true
)

class CalendarViewModel(
    private val repository: CalendarRepository,
    private val initialDate: LocalDate = LocalDate.now(),
    private val onWidgetChanged: () -> Unit = {}
) : ViewModel() {

    private val initialOnboardingDone = repository.isOnboardingCompleted()
    private val _uiState = MutableStateFlow(
        CalendarUiState(
            today = initialDate,
            selectedDate = initialDate,
            hasCompletedOnboarding = initialOnboardingDone,
            isOnboardingVisible = !initialOnboardingDone,
            uiScalePreset = repository.loadUiScalePreset(),
            layoutOverrideMode = repository.loadLayoutOverrideMode()
        )
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        recomputeState()
    }

    fun selectDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(selectedDate = date)
        recomputeState()
    }

    fun setViewMode(mode: CalendarViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
        recomputeState()
    }

    fun toggleMiniMonthExpanded() {
        _uiState.value = _uiState.value.copy(isMiniMonthExpanded = !_uiState.value.isMiniMonthExpanded)
    }

    fun toggleSearchActive() {
        val nextActive = !_uiState.value.isSearchActive
        _uiState.value = _uiState.value.copy(
            isSearchActive = nextActive,
            searchQuery = if (nextActive) _uiState.value.searchQuery else ""
        )
        recomputeState()
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        recomputeState()
    }

    fun navigatePrevious() {
        val current = _uiState.value.selectedDate
        val nextDate = when (_uiState.value.viewMode) {
            CalendarViewMode.DAY -> current.minusDays(1)
            CalendarViewMode.WEEK -> current.minusWeeks(1)
            CalendarViewMode.MONTH -> current.minusMonths(1)
            CalendarViewMode.AGENDA, CalendarViewMode.WIDGET_PREVIEW -> current.minusDays(7)
        }
        selectDate(nextDate)
    }

    fun navigateNext() {
        val current = _uiState.value.selectedDate
        val nextDate = when (_uiState.value.viewMode) {
            CalendarViewMode.DAY -> current.plusDays(1)
            CalendarViewMode.WEEK -> current.plusWeeks(1)
            CalendarViewMode.MONTH -> current.plusMonths(1)
            CalendarViewMode.AGENDA, CalendarViewMode.WIDGET_PREVIEW -> current.plusDays(7)
        }
        selectDate(nextDate)
    }

    fun jumpToToday() {
        selectDate(initialDate)
    }

    fun togglePlatform(platform: IntegrationPlatform) {
        repository.togglePlatform(platform)
        recomputeState()
        onWidgetChanged()
    }

    fun loginToPlatform(platform: IntegrationPlatform, accountHandle: String) {
        repository.loginToPlatform(platform, accountHandle)
        val cleanHandle = accountHandle.trim().ifBlank { platform.defaultAccount }
        _uiState.value = _uiState.value.copy(
            loginPromptPlatform = null,
            lastSyncStatus = "Signed in to ${platform.displayName} as $cleanHandle"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun openPlatformLoginPrompt(platform: IntegrationPlatform?) {
        _uiState.value = _uiState.value.copy(loginPromptPlatform = platform)
    }

    fun completeOnboarding() {
        repository.setOnboardingCompleted(true)
        _uiState.value = _uiState.value.copy(
            hasCompletedOnboarding = true,
            isOnboardingVisible = false
        )
    }

    fun reopenOnboarding() {
        _uiState.value = _uiState.value.copy(isOnboardingVisible = true)
    }

    fun setUiScalePreset(preset: UiScalePreset) {
        repository.saveUiScalePreset(preset)
        _uiState.value = _uiState.value.copy(uiScalePreset = preset)
    }

    fun setLayoutOverrideMode(mode: LayoutOverrideMode) {
        repository.saveLayoutOverrideMode(mode)
        _uiState.value = _uiState.value.copy(layoutOverrideMode = mode)
    }

    fun setDisplaySettingsOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isDisplaySettingsOpen = open)
    }

    fun syncConnectedPlatforms() {
        val syncedCount = repository.syncConnectedPlatforms()
        _uiState.value = _uiState.value.copy(
            lastSyncStatus = "Synced $syncedCount updates from Google, Facebook & Threads just now"
        )
        recomputeState()
        onWidgetChanged()
    }

    fun openCreateEvent(defaultDate: LocalDate = _uiState.value.selectedDate) {
        _uiState.value = _uiState.value.copy(
            editingEvent = null,
            selectedDate = defaultDate,
            isEventEditorOpen = true,
            inspectingEvent = null
        )
    }

    fun openEditEvent(event: CalendarEvent) {
        _uiState.value = _uiState.value.copy(
            editingEvent = event,
            isEventEditorOpen = true,
            inspectingEvent = null
        )
    }

    fun closeEventEditor() {
        _uiState.value = _uiState.value.copy(
            editingEvent = null,
            isEventEditorOpen = false
        )
    }

    fun inspectEvent(event: CalendarEvent?) {
        _uiState.value = _uiState.value.copy(inspectingEvent = event)
    }

    fun setIntegrationsSheetOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isIntegrationsSheetOpen = open)
    }

    fun saveEvent(event: CalendarEvent) {
        repository.saveEvent(event)
        _uiState.value = _uiState.value.copy(
            editingEvent = null,
            isEventEditorOpen = false,
            inspectingEvent = null
        )
        recomputeState()
        onWidgetChanged()
    }

    fun deleteEvent(eventId: String) {
        repository.deleteEvent(eventId)
        _uiState.value = _uiState.value.copy(
            inspectingEvent = null,
            editingEvent = null,
            isEventEditorOpen = false
        )
        recomputeState()
        onWidgetChanged()
    }

    fun toggleTaskCompleted(eventId: String) {
        repository.toggleTaskCompleted(eventId)
        recomputeState()
        onWidgetChanged()
    }

    fun updateRsvpStatus(eventId: String, status: RsvpStatus) {
        repository.updateRsvpStatus(eventId, status)
        val refreshedInspect = _uiState.value.inspectingEvent?.let { current ->
            if (current.id == eventId || current.id.substringBefore("_") == eventId.substringBefore("_")) {
                current.copy(rsvpStatus = status)
            } else {
                current
            }
        }
        _uiState.value = _uiState.value.copy(inspectingEvent = refreshedInspect)
        recomputeState()
        onWidgetChanged()
    }

    fun toggleWidgetWeather() {
        _uiState.value = _uiState.value.copy(widgetShowWeather = !_uiState.value.widgetShowWeather)
    }

    fun toggleWidgetSocialBadges() {
        _uiState.value = _uiState.value.copy(widgetShowSocialBadges = !_uiState.value.widgetShowSocialBadges)
    }

    private fun recomputeState() {
        val current = _uiState.value
        val selected = current.selectedDate
        val accounts = repository.platformAccounts.value
        val enabledPlatforms = accounts.filter { it.isEnabled }.map { it.platform }.toSet()

        val monthDates = CalendarDateUtils.getMonthGridDates(YearMonth.from(selected))
        val weekDates = CalendarDateUtils.getWeekDates(selected)

        val rangeStart = minOf(monthDates.first(), selected.minusDays(7), current.today.minusDays(7))
        val rangeEnd = maxOf(monthDates.last(), selected.plusDays(21), current.today.plusDays(21))

        val query = current.searchQuery.trim()
        val expanded = repository.rawEvents.value
            .filter { it.platform in enabledPlatforms }
            .flatMap { CalendarDateUtils.expandEventOccurrences(it, rangeStart, rangeEnd) }
            .filter { event ->
                if (query.isEmpty()) {
                    true
                } else {
                    event.title.contains(query, ignoreCase = true) ||
                        event.description.contains(query, ignoreCase = true) ||
                        event.location.contains(query, ignoreCase = true) ||
                        event.socialHandle.contains(query, ignoreCase = true) ||
                        event.platform.displayName.contains(query, ignoreCase = true)
                }
            }
            .sortedWith(
                compareBy<CalendarEvent> { it.date }
                    .thenBy { if (it.isAllDay) 0 else 1 }
                    .thenBy { it.startTime }
            )

        val byDate = expanded.groupBy { it.date }
        val forSelected = byDate[selected].orEmpty()

        _uiState.value = current.copy(
            visibleEvents = expanded,
            eventsByDate = byDate,
            eventsForSelectedDate = forSelected,
            widgetEvents = repository.getUpcomingEventsForWidget(fromDate = current.today, limit = 6),
            platformAccounts = accounts,
            selectedDateWeather = CalendarDateUtils.getWeatherForDate(selected),
            monthGridDates = monthDates,
            weekDates = weekDates
        )
    }

    class Factory(
        private val repository: CalendarRepository,
        private val initialDate: LocalDate = LocalDate.now(),
        private val onWidgetChanged: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarViewModel(repository, initialDate, onWidgetChanged) as T
        }
    }
}
