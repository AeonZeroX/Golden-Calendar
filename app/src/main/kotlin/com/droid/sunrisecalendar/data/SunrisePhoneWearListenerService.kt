package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.widget.SunriseWidgetProvider
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import java.time.LocalDate

/**
 * Receives real-time messages sent from the Wear OS companion (`:wear`) app over Google Play Services
 * Wearable MessageClient (wrist RSVPs, task check-offs, quick-add events, snoozes, and sync pings).
 */
class SunrisePhoneWearListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)
        val path = messageEvent.path
        val payload = String(messageEvent.data, Charsets.UTF_8)
        val today = LocalDate.now()
        val dataSource = SqliteCalendarDataSource(applicationContext, anchorDate = today)
        val repository = CalendarRepository(dataSource = dataSource, anchorDate = today)

        if (path != WearOsCompanionSyncService.PATH_ACTION_REQUEST_SYNC) {
            val command = WearOsCompanionSyncService.parseWearActionPayload(path, payload)
            val summary = WearOsCompanionSyncService.applyWearActionToRepository(
                repository = repository,
                command = command,
                today = today
            )
            SunriseEventNotificationEngine.triggerAndroidCustomToast(applicationContext, summary)
            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
            SunriseAlarmScheduler.scheduleUpcomingReminders(applicationContext, repository.rawEvents.value)
        }

        // Push fresh state right back to the watch so Tile, Complication & Watch App stay in sync
        val appConfig = repository.loadAppCustomization()
        val weather = LiveWeatherService.fetchLiveWeather(
            date = today,
            locationName = appConfig.weatherLocationName,
            latitude = appConfig.weatherLatitude,
            longitude = appConfig.weatherLongitude,
            useCelsius = appConfig.useCelsius,
            openWeatherApiKey = appConfig.openWeatherApiKey,
            allowNetwork = false
        )
        WearOsCompanionSyncService.pushSnapshotToWatch(
            context = applicationContext,
            events = repository.rawEvents.value,
            weather = weather,
            appConfig = appConfig,
            today = today
        )
    }
}
