package com.droid.sunrisecalendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.droid.sunrisecalendar.MainActivity
import com.droid.sunrisecalendar.R
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.model.CalendarDateUtils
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
    }

    companion object {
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
            appWidgetId: Int
        ) {
            val today = LocalDate.now()
            val dataSource = SqliteCalendarDataSource(context, anchorDate = today)
            val repository = CalendarRepository(dataSource = dataSource, anchorDate = today)
            val widgetConfig = repository.loadWidgetCustomization()
            val appConfig = repository.loadAppCustomization()
            val weather = CalendarDateUtils.getWeatherForDate(today, useCelsius = appConfig.useCelsius)
            val upcoming = repository.getUpcomingEventsForWidget(fromDate = today, limit = 3)

            val views = RemoteViews(context.packageName, R.layout.widget_sunrise_agenda)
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
                    "${weather.summary} · GCal, FB & Threads"
                )
            } else {
                views.setViewVisibility(R.id.widget_weather_subtitle, View.GONE)
            }

            val modeSummaryText = when (widgetConfig.widgetViewMode) {
                WidgetViewMode.AGENDA -> "AGENDA VIEW · ${upcoming.size} UPCOMING EVENTS · ${widgetConfig.themeStyle.label.uppercase(Locale.US)}"
                WidgetViewMode.DAY -> "DAILY TIMELINE · MORNING ${CalendarDateUtils.formatTemperature(weather.morningTempF, appConfig.useCelsius)} / NOON ${CalendarDateUtils.formatTemperature(weather.afternoonTempF, appConfig.useCelsius)} / EVE ${CalendarDateUtils.formatTemperature(weather.eveningTempF, appConfig.useCelsius)}"
                WidgetViewMode.WEEK -> {
                    val weekDates = CalendarDateUtils.getWeekDates(today, appConfig.startWeekOnMonday)
                    val weekShort = weekDates.joinToString("  ") {
                        "${it.format(DateTimeFormatter.ofPattern("EE", Locale.US)).uppercase(Locale.US)} ${it.dayOfMonth}"
                    }
                    "WEEKLY VIEW · $weekShort"
                }
                WidgetViewMode.MONTH -> {
                    val ym = YearMonth.from(today)
                    "MONTHLY VIEW · ${ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)).uppercase(Locale.US)} (${ym.lengthOfMonth()} DAYS)"
                }
            }
            views.setTextViewText(R.id.widget_mode_summary_bar, modeSummaryText)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_add_button, pendingIntent)

            val rowIds = listOf(R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
            val timeIds = listOf(R.id.widget_row_1_time, R.id.widget_row_2_time, R.id.widget_row_3_time)
            val titleIds = listOf(R.id.widget_row_1_title, R.id.widget_row_2_title, R.id.widget_row_3_title)
            val metaIds = listOf(R.id.widget_row_1_meta, R.id.widget_row_2_meta, R.id.widget_row_3_meta)
            val badgeIds = listOf(R.id.widget_row_1_badge, R.id.widget_row_2_badge, R.id.widget_row_3_badge)

            for (i in 0 until 3) {
                val event = upcoming.getOrNull(i)
                if (event == null) {
                    views.setViewVisibility(rowIds[i], View.GONE)
                } else {
                    views.setViewVisibility(rowIds[i], View.VISIBLE)
                    val timeLabel = if (event.isAllDay) {
                        "ALL DAY"
                    } else {
                        CalendarDateUtils.formatTime(event.startTime)
                    }
                    views.setTextViewText(timeIds[i], timeLabel)
                    views.setTextViewText(titleIds[i], event.title)
                    views.setTextViewText(
                        metaIds[i],
                        event.location.ifBlank { event.socialHandle.ifBlank { event.platform.displayName } }
                    )
                    if (widgetConfig.showSocialBadges) {
                        views.setViewVisibility(badgeIds[i], View.VISIBLE)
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
