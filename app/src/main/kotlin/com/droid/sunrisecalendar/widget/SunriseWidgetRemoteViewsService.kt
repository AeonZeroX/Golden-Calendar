package com.droid.sunrisecalendar.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.droid.sunrisecalendar.R
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Scrollable collection adapter for the Golden Calendar Android home-screen widget.
 * Filters events by both enabled platform accounts AND the user's widget-specific calendar toggles
 * (`WidgetCustomizationConfig.disabledWidgetPlatforms`).
 */
class SunriseWidgetRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return SunriseWidgetEventListFactory(applicationContext)
    }
}

private class SunriseWidgetEventListFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var events: List<CalendarEvent> = emptyList()
    private var widgetConfig: WidgetCustomizationConfig = WidgetCustomizationConfig()
    private var isDark: Boolean = true
    private var accentColorInt: Int = 0xFFFF5A36.toInt()
    private var today: LocalDate = LocalDate.now()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        today = LocalDate.now()
        val dataSource = SqliteCalendarDataSource(context, anchorDate = today)
        val repository = CalendarRepository(dataSource = dataSource, anchorDate = today)
        widgetConfig = repository.loadWidgetCustomization()
        val appConfig = repository.loadAppCustomization()
        CalendarDateUtils.defaultUse24HourTime = appConfig.use24HourTime
        isDark = SunriseWidgetProvider.resolveWidgetIsDark(context, appConfig, widgetConfig)
        accentColorInt = appConfig.themeAccent.primaryHex.toInt()
        val fetchLimit = widgetConfig.maxVisibleEvents.coerceIn(10, 40)
        events = repository.getUpcomingEventsForWidget(
            fromDate = today,
            limit = fetchLimit,
            rangeDays = 45
        )
    }

    override fun onDestroy() {
        events = emptyList()
    }

    override fun getCount(): Int = events.size

    override fun getViewAt(position: Int): RemoteViews? {
        val event = events.getOrNull(position) ?: return null
        val views = RemoteViews(context.packageName, R.layout.widget_sunrise_event_row)

        val dateColor = if (isDark) 0xFFFFB347.toInt() else accentColorInt
        val timeColor = if (isDark) 0xFFCBD5E1.toInt() else 0xFF475569.toInt()
        val titleColor = if (isDark) 0xFFFFFFFF.toInt() else 0xFF1F242B.toInt()
        val metaColor = if (isDark) 0xFF9CA3AF.toInt() else 0xFF636B78.toInt()
        val badgeTextColor = if (isDark) 0xFFFFFFFF.toInt() else 0xFF1F242B.toInt()
        val badgeBgRes = if (isDark) R.drawable.bg_widget_badge else R.drawable.bg_widget_badge_light

        val dateLabel = if (event.date == today) {
            "TODAY"
        } else {
            event.date.format(DateTimeFormatter.ofPattern("EEE d", Locale.US)).uppercase(Locale.US)
        }
        val timeLabel = if (event.isAllDay) {
            "All Day"
        } else {
            CalendarDateUtils.formatTime(event.startTime)
        }

        views.setTextColor(R.id.widget_item_date, dateColor)
        views.setTextViewText(R.id.widget_item_date, dateLabel)
        views.setTextColor(R.id.widget_item_time, timeColor)
        views.setTextViewText(R.id.widget_item_time, timeLabel)
        views.setTextColor(R.id.widget_item_title, titleColor)
        views.setTextViewText(R.id.widget_item_title, event.title)
        views.setTextColor(R.id.widget_item_meta, metaColor)
        views.setTextViewText(
            R.id.widget_item_meta,
            event.location.ifBlank { event.socialHandle.ifBlank { event.platform.displayName } }
        )

        if (widgetConfig.showSocialBadges) {
            views.setViewVisibility(R.id.widget_item_badge, View.VISIBLE)
            views.setInt(R.id.widget_item_badge, "setBackgroundResource", badgeBgRes)
            views.setTextColor(R.id.widget_item_badge, badgeTextColor)
            views.setTextViewText(R.id.widget_item_badge, event.platform.badgeLabel)
        } else {
            views.setViewVisibility(R.id.widget_item_badge, View.GONE)
        }

        val fillInIntent = Intent().apply {
            action = SunriseWidgetProvider.ACTION_WIDGET_OPEN_EVENT
            data = Uri.parse("sunrise://widget/event/${event.id}")
            putExtra(SunriseWidgetProvider.EXTRA_WIDGET_EVENT_ID, event.id)
            putExtra(SunriseWidgetProvider.EXTRA_WIDGET_EVENT_DATE, event.date.toString())
        }
        views.setOnClickFillInIntent(R.id.widget_list_row_root, fillInIntent)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = events.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
