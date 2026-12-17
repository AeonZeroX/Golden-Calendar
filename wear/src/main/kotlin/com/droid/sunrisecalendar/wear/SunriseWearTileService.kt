package com.droid.sunrisecalendar.wear

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.ChipColors
import androidx.wear.protolayout.material.CompactChip
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Pixel Watch / Wear OS Glanceable Agenda & Weather Tile.
 * Swipe from the watch face to see your live weather, next 2 upcoming events, and a + Quick Add chip.
 */
class SunriseWearTileService : TileService() {

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val snapshot = WearCalendarStore.loadSnapshot(applicationContext)
        val deviceParams = requestParams.deviceConfiguration
        val layout = buildTileLayout(snapshot, deviceParams)
        val singleTimeline = TimelineBuilders.Timeline.Builder()
            .addTimelineEntry(
                TimelineBuilders.TimelineEntry.Builder()
                    .setLayout(
                        LayoutElementBuilders.Layout.Builder()
                            .setRoot(layout)
                            .build()
                    )
                    .build()
            )
            .build()

        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(15L * 60L * 1000L)
            .setTileTimeline(singleTimeline)
            .build()
        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> {
        val resources = ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES_VERSION)
            .build()
        return Futures.immediateFuture(resources)
    }

    private fun buildTileLayout(
        snapshot: WearCalendarSnapshot,
        deviceParams: DeviceParameters
    ): LayoutElementBuilders.LayoutElement {
        val accentInt = (0xFF000000L or (snapshot.accentHex and 0x00FFFFFFL)).toInt()
        val openAppClickable = ModifiersBuilders.Clickable.Builder()
            .setId("open_sunrise_wear")
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(SunriseWearActivity::class.java.name)
                            .build()
                    )
                    .build()
            )
            .build()

        val quickAddClickable = ModifiersBuilders.Clickable.Builder()
            .setId("quick_add_wear")
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(SunriseWearActivity::class.java.name)
                            .addKeyToExtraMapping(
                                SunriseWearActivity.EXTRA_QUICK_ADD,
                                ActionBuilders.booleanExtra(true)
                            )
                            .build()
                    )
                    .build()
            )
            .build()

        val primaryLabelText = if (snapshot.showWeatherOnTile) {
            "Sunrise · ${snapshot.weather.icon} ${snapshot.weather.tempDisplay}"
        } else {
            "Sunrise Calendar"
        }

        val upcoming = snapshot.events.filter { !it.isCompleted && it.rsvp != "DECLINED" }.take(2)
        val contentColumn = LayoutElementBuilders.Column.Builder()
            .setWidth(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)

        if (upcoming.isEmpty()) {
            contentColumn.addContent(
                Text.Builder(this, "All clear today")
                    .setTypography(Typography.TYPOGRAPHY_BODY1)
                    .setColor(argb(0xFFE2E8F0.toInt()))
                    .build()
            )
        } else {
            upcoming.forEach { ev ->
                contentColumn.addContent(
                    Text.Builder(this, "${ev.timeRange.substringBefore(" –")} · ${ev.title}")
                        .setTypography(Typography.TYPOGRAPHY_BODY2)
                        .setColor(argb(0xFFFFFFFF.toInt()))
                        .setMaxLines(1)
                        .build()
                )
            }
        }

        val contentBox = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(openAppClickable)
                    .build()
            )
            .addContent(contentColumn.build())
            .build()

        val quickAddChip = CompactChip.Builder(this, "+ Quick Add", quickAddClickable, deviceParams)
            .setChipColors(ChipColors(argb(accentInt), argb(0xFFFFFFFF.toInt())))
            .build()

        return PrimaryLayout.Builder(deviceParams)
            .setResponsiveContentInsetEnabled(true)
            .setPrimaryLabelTextContent(
                Text.Builder(this, primaryLabelText)
                    .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                    .setColor(argb(accentInt))
                    .build()
            )
            .setContent(contentBox)
            .setPrimaryChipContent(quickAddChip)
            .build()
    }

    companion object {
        private const val RESOURCES_VERSION = "v2.11.0"
    }
}
