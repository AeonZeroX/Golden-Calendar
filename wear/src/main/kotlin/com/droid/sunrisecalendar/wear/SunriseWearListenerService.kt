package com.droid.sunrisecalendar.wear

import android.content.ComponentName
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

/**
 * Receives real-time schedule & weather snapshots pushed from Golden Calendar on the paired Android phone
 * over Wearable DataClient, persists them offline on the Wear OS watch, and immediately refreshes
 * the Wear OS Tile and Watch Face Complication.
 */
class SunriseWearListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)
        var receivedUpdate = false
        dataEvents.forEach { event ->
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearCalendarStore.PATH_SYNC_SNAPSHOT
            ) {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val payloadJson = dataMap.getString(WearCalendarStore.KEY_PAYLOAD_JSON).orEmpty()
                if (payloadJson.isNotBlank()) {
                    WearCalendarStore.saveSnapshotJson(applicationContext, payloadJson)
                    receivedUpdate = true
                }
            }
        }
        if (receivedUpdate) {
            runCatching {
                TileService.getUpdater(applicationContext)
                    .requestUpdate(SunriseWearTileService::class.java)
            }
            runCatching {
                ComplicationDataSourceUpdateRequester.create(
                    applicationContext,
                    ComponentName(applicationContext, SunriseComplicationDataSourceService::class.java)
                ).requestUpdateAll()
            }
        }
    }
}
