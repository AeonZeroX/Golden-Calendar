package com.droid.sunrisecalendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.droid.sunrisecalendar.MainActivity
import com.droid.sunrisecalendar.R
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.LiveWeatherService
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AppThemeMode
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import com.droid.sunrisecalendar.model.WidgetViewMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class SunriseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateAppWidget(context, appWidgetManager, widgetId)
        }
        // If hourly live weather cache is stale, pull fresh live weather off the main thread and re-update widgets
        val appContext = context.applicationContext
        val today = LocalDate.now()
        val appConfig = SqliteCalendarDataSource(appContext, anchorDate = today).loadAppCustomization()
        if (LiveWeatherService.isWeatherRefreshDue(today, appConfig.weatherLatitude, appConfig.weatherLongitude, appConfig.useCelsius)) {
            Thread {
                val fetched = runCatching {
                    LiveWeatherService.fetchLiveWeather(
                        date = today,
                        locationName = appConfig.weatherLocationName,
                        latitude = appConfig.weatherLatitude,
                        longitude = appConfig.weatherLongitude,
                        useCelsius = appConfig.useCelsius,
                        openWeatherApiKey = appConfig.openWeatherApiKey,
                        allowNetwork = true,
                        forceRefresh = false
                    )
                }.getOrNull()
                if (fetched?.isLiveSynced == true) {
                    appWidgetIds.forEach { widgetId ->
                        updateAppWidget(appContext, appWidgetManager, widgetId)
                    }
                }
            }.start()
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    companion object {
        const val ACTION_WIDGET_ADD_EVENT = "com.droid.sunrisecalendar.ACTION_WIDGET_ADD_EVENT"
        const val ACTION_WIDGET_OPEN_EVENT = "com.droid.sunrisecalendar.ACTION_WIDGET_OPEN_EVENT"
        const val EXTRA_WIDGET_EVENT_DATE = "extra_widget_event_date"
        const val EXTRA_WIDGET_EVENT_ID = "extra_widget_event_id"

        fun buildOpenAppIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }

        fun buildAddEventIntent(context: Context, date: LocalDate = LocalDate.now()): Intent =
            Intent(context, MainActivity::class.java).apply {
                action = ACTION_WIDGET_ADD_EVENT
                putExtra(EXTRA_WIDGET_EVENT_DATE, date.toString())
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }

        fun buildOpenEventIntent(context: Context, eventId: String, date: LocalDate): Intent =
            Intent(context, MainActivity::class.java).apply {
                action = ACTION_WIDGET_OPEN_EVENT
                data = Uri.parse("sunrise://widget/event/$eventId")
                putExtra(EXTRA_WIDGET_EVENT_ID, eventId)
                putExtra(EXTRA_WIDGET_EVENT_DATE, date.toString())
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }

        fun resolveWidgetIsDark(
            context: Context,
            appConfig: AppCustomizationConfig,
            widgetConfig: WidgetCustomizationConfig
        ): Boolean {
            return when (appConfig.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> {
                    val nightModeFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                    when (nightModeFlags) {
                        Configuration.UI_MODE_NIGHT_YES -> true
                        Configuration.UI_MODE_NIGHT_NO -> false
                        else -> widgetConfig.themeStyle.isDark
                    }
                }
            }
        }

        fun resolveVisibleRowsForHeightDp(minHeightDp: Int): Int {
            return when {
                minHeightDp <= 0 -> 3
                minHeightDp < 120 -> 1
                minHeightDp < 165 -> 2
                else -> 3
            }
        }

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, SunriseWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(componentName)
            ids.forEach { id ->
                updateAppWidget(context, manager, id)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            optionsOverride: Bundle? = null
        ) {
            val today = LocalDate.now()
            val dataSource = SqliteCalendarDataSource(context, anchorDate = today)
            val repository = CalendarRepository(dataSource = dataSource, anchorDate = today)
            val widgetConfig = repository.loadWidgetCustomization()
            val appConfig = repository.loadAppCustomization()
            val isDark = resolveWidgetIsDark(context, appConfig, widgetConfig)
            val options = optionsOverride ?: runCatching { appWidgetManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
            val maxRowsForSize = resolveVisibleRowsForHeightDp(minHeightDp)
                .coerceAtMost(widgetConfig.maxVisibleEvents.coerceIn(1, 3))

            val weather = LiveWeatherService.fetchLiveWeather(
                date = today,
                locationName = appConfig.weatherLocationName,
                latitude = appConfig.weatherLatitude,
                longitude = appConfig.weatherLongitude,
                useCelsius = appConfig.useCelsius,
                openWeatherApiKey = appConfig.openWeatherApiKey,
                allowNetwork = false
            )
            val upcoming = repository.getUpcomingEventsForWidget(fromDate = today, limit = maxRowsForSize)

            val accentColorInt = appConfig.themeAccent.primaryHex.toInt()
            val timeTextColor = if (isDark) 0xFFFFB347.toInt() else accentColorInt
            val titleTextColor = if (isDark) 0xFFFFFFFF.toInt() else 0xFF1F242B.toInt()
            val metaTextColor = if (isDark) 0xFFCBD5E1.toInt() else 0xFF636B78.toInt()
            val summaryBgColor = if (isDark) 0x26FFFFFF else 0x121F242B
            val summaryTextColor = if (isDark) 0xFFFFB347.toInt() else accentColorInt
            val badgeTextColor = if (isDark) 0xFFFFFFFF.toInt() else 0xFF1F242B.toInt()
            val badgeBgRes = if (isDark) R.drawable.bg_widget_badge else R.drawable.bg_widget_badge_light

            val views = RemoteViews(context.packageName, R.layout.widget_sunrise_agenda)
            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (isDark) R.drawable.bg_widget_card else R.drawable.bg_widget_card_light
            )
            views.setTextColor(R.id.widget_month_short, accentColorInt)
            views.setTextViewText(
                R.id.widget_month_short,
                today.format(DateTimeFormatter.ofPattern("MMM", Locale.US)).uppercase(Locale.US)
            )
            views.setTextViewText(R.id.widget_day_number, today.dayOfMonth.toString())
            views.setTextViewText(
                R.id.widget_day_title,
                "${today.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)).uppercase(Locale.US)} · ${widgetConfig.widgetViewMode.shortBadge}"
            )

            if (widgetConfig.showWeather) {
                views.setViewVisibility(R.id.widget_weather_subtitle, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_weather_subtitle,
                    "📍 ${weather.locationName} · ${weather.summary}"
                )
            } else {
                views.setViewVisibility(R.id.widget_weather_subtitle, View.GONE)
            }

            val themeModeBadge = if (isDark) "DARK" else "LIGHT"
            val modeSummaryText = when (widgetConfig.widgetViewMode) {
                WidgetViewMode.AGENDA -> "AGENDA · ${upcoming.size} UPCOMING · $themeModeBadge"
                WidgetViewMode.DAY -> "DAILY · AM ${CalendarDateUtils.formatTemperature(weather.morningTempF, appConfig.useCelsius)} · PM ${CalendarDateUtils.formatTemperature(weather.afternoonTempF, appConfig.useCelsius)} · EVE ${CalendarDateUtils.formatTemperature(weather.eveningTempF, appConfig.useCelsius)}"
                WidgetViewMode.WEEK -> {
                    val weekDates = CalendarDateUtils.getWeekDates(today, appConfig.startWeekOnMonday)
                    val weekShort = weekDates.joinToString("  ") {
                        "${it.format(DateTimeFormatter.ofPattern("EE", Locale.US)).uppercase(Locale.US)} ${it.dayOfMonth}"
                    }
                    "WEEK · $weekShort"
                }
                WidgetViewMode.MONTH -> {
                    val ym = YearMonth.from(today)
                    "MONTH · ${ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)).uppercase(Locale.US)} (${ym.lengthOfMonth()} DAYS)"
                }
            }
            views.setInt(R.id.widget_mode_summary_bar, "setBackgroundColor", summaryBgColor)
            views.setTextColor(R.id.widget_mode_summary_bar, summaryTextColor)
            views.setTextViewText(R.id.widget_mode_summary_bar, modeSummaryText)

            val openAppIntent = buildOpenAppIntent(context)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 10,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val addEventIntent = buildAddEventIntent(context, today)
            val addEventPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 1,
                addEventIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_add_button, addEventPendingIntent)

            val rowIds = listOf(R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
            val timeIds = listOf(R.id.widget_row_1_time, R.id.widget_row_2_time, R.id.widget_row_3_time)
            val titleIds = listOf(R.id.widget_row_1_title, R.id.widget_row_2_title, R.id.widget_row_3_title)
            val metaIds = listOf(R.id.widget_row_1_meta, R.id.widget_row_2_meta, R.id.widget_row_3_meta)
            val badgeIds = listOf(R.id.widget_row_1_badge, R.id.widget_row_2_badge, R.id.widget_row_3_badge)

            for (i in 0 until 3) {
                val event = if (i < maxRowsForSize) upcoming.getOrNull(i) else null
                if (event == null) {
                    views.setViewVisibility(rowIds[i], View.GONE)
                } else {
                    views.setViewVisibility(rowIds[i], View.VISIBLE)
                    val openEventPendingIntent = PendingIntent.getActivity(
                        context,
                        appWidgetId * 10 + 2 + i,
                        buildOpenEventIntent(context, event.id, event.date),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(rowIds[i], openEventPendingIntent)
                    val timeLabel = if (event.isAllDay) {
                        "ALL DAY"
                    } else {
                        CalendarDateUtils.formatTime(event.startTime)
                    }
                    views.setTextColor(timeIds[i], timeTextColor)
                    views.setTextViewText(timeIds[i], timeLabel)
                    views.setTextColor(titleIds[i], titleTextColor)
                    views.setTextViewText(titleIds[i], event.title)
                    views.setTextColor(metaIds[i], metaTextColor)
                    views.setTextViewText(
                        metaIds[i],
                        event.location.ifBlank { event.socialHandle.ifBlank { event.platform.displayName } }
                    )
                    if (widgetConfig.showSocialBadges) {
                        views.setViewVisibility(badgeIds[i], View.VISIBLE)
                        views.setInt(badgeIds[i], "setBackgroundResource", badgeBgRes)
                        views.setTextColor(badgeIds[i], badgeTextColor)
                        views.setTextViewText(badgeIds[i], event.platform.badgeLabel)
                    } else {
                        views.setViewVisibility(badgeIds[i], View.GONE)
                    }
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
