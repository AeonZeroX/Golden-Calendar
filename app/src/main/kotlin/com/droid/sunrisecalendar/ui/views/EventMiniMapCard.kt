package com.droid.sunrisecalendar.ui.views

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droid.sunrisecalendar.data.GoogleMapsLinkResolver
import com.droid.sunrisecalendar.data.ResolvedMapLocation
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object MiniMapBitmapCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun get(key: String): ImageBitmap? = cache[key]
    fun put(key: String, bitmap: ImageBitmap) {
        if (cache.size > 40) cache.clear()
        cache[key] = bitmap
    }
}

/**
 * Automatically detects any physical location, address, or Google Maps / `geo:` link inside [event]
 * (`location`, `meetingUrl`, `description`, or `customUserNotes`), resolves short links (`maps.app.goo.gl`)
 * and place queries in the background, and renders an interactive Mini Map directly inside the
 * Side Pane Inspector and Event Details dialog.
 *
 * Tapping the card fires a standard Android `geo:` intent so Google Maps or any mapping app
 * installed on the user's device opens automatically (falling back to the browser URL if needed).
 */
@Composable
fun EventMiniMapCard(
    event: CalendarEvent,
    modifier: Modifier = Modifier
) {
    val rawMapQuery = remember(event.id, event.location, event.meetingUrl, event.description, event.customUserNotes) {
        GoogleMapsLinkResolver.extractMapLocationFromEvent(event)
    } ?: return

    val context = LocalContext.current
    var resolvedLocation by remember(rawMapQuery) {
        mutableStateOf(GoogleMapsLinkResolver.parseGoogleMapsUrl(rawMapQuery))
    }
    var isResolving by remember(rawMapQuery) {
        mutableStateOf(
            GoogleMapsLinkResolver.isShortGoogleMapsUrl(rawMapQuery) ||
                resolvedLocation?.hasCoordinates != true
        )
    }
    var tileMosaic by remember(rawMapQuery) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(rawMapQuery) {
        val resolved = withContext(Dispatchers.IO) {
            runCatching { GoogleMapsLinkResolver.resolveGoogleMapsLink(rawMapQuery, allowNetwork = true) }.getOrNull()
        }
        if (resolved != null) {
            resolvedLocation = resolved
        }
        isResolving = false

        val active = resolved ?: resolvedLocation
        if (active != null && active.hasCoordinates) {
            val lat = active.latitude!!
            val lng = active.longitude!!
            val cacheKey = "${active.zoom}:${"%.4f".format(java.util.Locale.US, lat)},${"%.4f".format(java.util.Locale.US, lng)}"
            val cached = MiniMapBitmapCache.get(cacheKey)
            if (cached != null) {
                tileMosaic = cached
            } else {
                val loaded = withContext(Dispatchers.IO) {
                    fetchCenteredOsmTileMosaic(lat, lng, active.zoom)
                }
                if (loaded != null) {
                    MiniMapBitmapCache.put(cacheKey, loaded)
                    tileMosaic = loaded
                }
            }
        }
    }

    val active = resolvedLocation ?: ResolvedMapLocation(
        originalUrl = rawMapQuery,
        resolvedUrl = rawMapQuery,
        placeLabel = rawMapQuery,
        latitude = null,
        longitude = null
    )

    val openInMaps: () -> Unit = {
        val geoUri = GoogleMapsLinkResolver.buildGeoUri(active)
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(geoUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedGeo = runCatching { context.startActivity(geoIntent) }.isSuccess
        if (!openedGeo) {
            val webUrl = GoogleMapsLinkResolver.buildBrowserMapsUrl(active)
            runCatching {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }
        }
    }

    val isDark = com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, SunriseDivider, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = openInMaps)
            .testTag("event_mini_map_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Mini Map Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(Color(0xFFE7F0E6))
            ) {
                // Vector street-grid backdrop (always crisp offline & while tiles stream in)
                StylizedMiniMapCanvas(
                    latitude = active.latitude,
                    longitude = active.longitude,
                    modifier = Modifier.fillMaxSize()
                )

                // Live OpenStreetMap tile mosaic centered on resolved pin
                tileMosaic?.let { mosaic ->
                    Image(
                        bitmap = mosaic,
                        contentDescription = "Mini map for ${active.placeLabel}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Soft top/bottom readability vignette
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.12f)
                                )
                            )
                        )
                )

                // Center Drop Pin with Halo
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(SunriseCoral.copy(alpha = 0.24f))
                    )
                    Surface(
                        color = Color.White,
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Map Pin",
                                tint = SunriseCoral,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Top-left Mini Map Badge
                Surface(
                    color = Color(0xCC1E242B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isResolving) "RESOLVING MAP…" else "MINI MAP",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                // Top-right Coordinates Pill
                if (active.hasCoordinates) {
                    Surface(
                        color = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("event_mini_map_coords")
                    ) {
                        Text(
                            text = active.formattedCoordinates,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunriseTextPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Footer Metadata & Open in Google Maps CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(com.droid.sunrisecalendar.ui.theme.SunriseCardSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = active.placeLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SunriseTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("event_mini_map_label")
                    )
                    Text(
                        text = if (active.wasShortLinkResolved) {
                            "Auto-resolved · tap to open in Maps"
                        } else {
                            "Tap to open in Google Maps or Maps app"
                        },
                        fontSize = 10.sp,
                        color = SunriseTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = if (isDark) Color(0xFF1E3A5F) else Color(0xFFE8F0FE),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Open Map",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1A73E8)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in Google Maps",
                            tint = if (isDark) Color(0xFF93C5FD) else Color(0xFF1A73E8),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StylizedMiniMapCanvas(
    latitude: Double?,
    longitude: Double?,
    modifier: Modifier = Modifier
) {
    val seed = remember(latitude, longitude) {
        (((latitude ?: 37.7749) * 1000).toInt() xor ((longitude ?: -122.4194) * 1000).toInt())
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Soft land & park blocks
        drawRect(color = Color(0xFFE8EFE7))
        val parkShift = ((seed and 7) - 3) * 0.02f
        drawRect(
            color = Color(0xFFCDE5C6),
            topLeft = Offset(w * (0.08f + parkShift), h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.36f)
        )
        drawRect(
            color = Color(0xFFD6ECD0),
            topLeft = Offset(w * (0.64f - parkShift), h * 0.52f),
            size = androidx.compose.ui.geometry.Size(w * 0.26f, h * 0.34f)
        )
        // Water ribbon
        val riverPath = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.3f, h * 0.65f, w * 0.65f, h * 0.92f, w, h * 0.72f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = riverPath, color = Color(0xFFC5DFF8))

        // Secondary street grid
        val gridColor = Color(0xFFFFFFFF).copy(alpha = 0.75f)
        for (i in 1..4) {
            val x = w * i / 5f
            drawLine(color = gridColor, start = Offset(x, 0f), end = Offset(x, h), strokeWidth = 2.5f)
        }
        for (j in 1..3) {
            val y = h * j / 4f
            drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 2.5f)
        }

        // Primary arterial avenues crossing near center
        drawLine(
            color = Color(0xFFFFD580),
            start = Offset(0f, h * 0.48f),
            end = Offset(w, h * 0.54f),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFFFFFF),
            start = Offset(w * 0.46f, 0f),
            end = Offset(w * 0.54f, h),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Downloads a 3x2 grid of OpenStreetMap Slippy Map tiles surrounding `(lat, lng)` and crops a
 * centered 512x256 bitmap with the resolved pin placed dead center.
 */
private fun fetchCenteredOsmTileMosaic(
    latitude: Double,
    longitude: Double,
    zoom: Int
): ImageBitmap? = runCatching {
    val coord = GoogleMapsLinkResolver.latLngToTileXY(latitude, longitude, zoom)
    val tileSize = 256
    val grid = Bitmap.createBitmap(tileSize * 3, tileSize * 3, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(grid)
    var loadedAny = false

    for (dx in -1..1) {
        for (dy in -1..1) {
            val urlStr = GoogleMapsLinkResolver.buildOsmTileUrl(coord.zoom, coord.tileX + dx, coord.tileY + dy)
            val tileBmp = downloadTileBitmap(urlStr)
            if (tileBmp != null) {
                canvas.drawBitmap(tileBmp, ((dx + 1) * tileSize).toFloat(), ((dy + 1) * tileSize).toFloat(), null)
                tileBmp.recycle()
                loadedAny = true
            }
        }
    }
    if (!loadedAny) {
        grid.recycle()
        return null
    }

    val centerX = (tileSize + coord.fracX * tileSize).toInt()
    val centerY = (tileSize + coord.fracY * tileSize).toInt()
    val cropW = 512
    val cropH = 260
    val left = (centerX - cropW / 2).coerceIn(0, grid.width - cropW)
    val top = (centerY - cropH / 2).coerceIn(0, grid.height - cropH)
    val cropped = Bitmap.createBitmap(grid, left, top, cropW, cropH)
    grid.recycle()
    cropped.asImageBitmap()
}.getOrNull()

private fun downloadTileBitmap(urlStr: String): Bitmap? = runCatching {
    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 5000
        readTimeout = 5000
        setRequestProperty("User-Agent", "GoldenCalendar/2.22.0 (Android Calendar MiniMap)")
    }
    try {
        if (conn.responseCode in 200..299) {
            conn.inputStream.use { BitmapFactory.decodeStream(it) }
        } else null
    } finally {
        conn.disconnect()
    }
}.getOrNull()
