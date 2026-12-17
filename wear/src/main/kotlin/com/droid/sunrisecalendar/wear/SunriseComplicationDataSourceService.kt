package com.droid.sunrisecalendar.wear

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService

/**
 * Pixel Watch Face Complication Provider for Sunrise Calendar.
 * Supports:
 * - SHORT_TEXT: next event time/countdown or live weather
 * - LONG_TEXT: next event time + title + hourly weather
 * - RANGED_VALUE: daily progress ring (completed vs total events today)
 */
class SunriseComplicationDataSourceService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder("10:00").build(),
                contentDescription = PlainComplicationText.Builder("Sunrise Calendar Next Event").build()
            )
                .setTitle(PlainComplicationText.Builder("☀️ 71°F").build())
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder("10:00 AM · Design Sync").build(),
                contentDescription = PlainComplicationText.Builder("Sunrise Calendar Next Event").build()
            )
                .setTitle(PlainComplicationText.Builder("☀️ 71°F").build())
                .build()

            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = 3f,
                min = 0f,
                max = 6f,
                contentDescription = PlainComplicationText.Builder("Daily Schedule Progress").build()
            )
                .setText(PlainComplicationText.Builder("3/6").build())
                .setTitle(PlainComplicationText.Builder("Sunrise").build())
                .build()

            else -> null
        }
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val snapshot = WearCalendarStore.loadSnapshot(applicationContext)
        val next = WearCalendarStore.nextUpcomingEvent(snapshot)
        val tapIntent = PendingIntent.getActivity(
            applicationContext,
            2110,
            Intent(applicationContext, SunriseWearActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val shortLabel = if (next != null) {
            WearCalendarStore.formatCountdownLabel(next).take(9)
        } else if (snapshot.showWeatherOnTile) {
            "${snapshot.weather.icon}${snapshot.weather.tempDisplay}"
        } else {
            "Clear"
        }

        val longLabel = if (next != null) {
            "${next.timeRange.substringBefore(" –")} · ${next.title}"
        } else {
            "All clear · ${snapshot.weather.summary}"
        }

        val titleLabel = if (snapshot.showWeatherOnTile) {
            "${snapshot.weather.icon} ${snapshot.weather.tempDisplay}"
        } else {
            "Sunrise"
        }

        return when (request.complicationType) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(shortLabel).build(),
                contentDescription = PlainComplicationText.Builder(longLabel).build()
            )
                .setTitle(PlainComplicationText.Builder(titleLabel).build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(longLabel).build(),
                contentDescription = PlainComplicationText.Builder(longLabel).build()
            )
                .setTitle(PlainComplicationText.Builder(titleLabel).build())
                .setTapAction(tapIntent)
                .build()

            ComplicationType.RANGED_VALUE -> {
                val (done, total) = WearCalendarStore.dailyProgressFraction(snapshot)
                val maxVal = total.coerceAtLeast(1).toFloat()
                val curVal = done.coerceIn(0, total.coerceAtLeast(1)).toFloat()
                RangedValueComplicationData.Builder(
                    value = curVal,
                    min = 0f,
                    max = maxVal,
                    contentDescription = PlainComplicationText.Builder("Today's progress $done of $total").build()
                )
                    .setText(PlainComplicationText.Builder("$done/$total").build())
                    .setTitle(PlainComplicationText.Builder(titleLabel).build())
                    .setTapAction(tapIntent)
                    .build()
            }

            else -> null
        }
    }
}
