package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.model.CalendarEvent
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan
import org.json.JSONArray

data class ResolvedMapLocation(
    val originalUrl: String,
    val resolvedUrl: String,
    val placeLabel: String,
    val latitude: Double?,
    val longitude: Double?,
    val zoom: Int = 15,
    val wasShortLinkResolved: Boolean = false
) {
    val hasCoordinates: Boolean get() = latitude != null && longitude != null
    val formattedCoordinates: String
        get() = if (latitude != null && longitude != null) {
            "%.4f, %.4f".format(java.util.Locale.US, latitude, longitude)
        } else {
            ""
        }
}

data class SlippyTileCoord(
    val zoom: Int,
    val tileX: Int,
    val tileY: Int,
    val fracX: Double,
    val fracY: Double
)

/**
 * Automatically detects and resolves Google Maps links inside calendar events
 * (full `google.com/maps/...`, `maps.google.com/...`, `geo:...`, and shortened
 * `maps.app.goo.gl/...` / `goo.gl/maps/...` redirect URLs) into structured coordinates
 * and labels for the Event Details & Side Pane Mini Map.
 */
object GoogleMapsLinkResolver {

    private val resolvedCache = ConcurrentHashMap<String, ResolvedMapLocation>()

    private val MAPS_URL_REGEX = Regex(
        """(?:https?://(?:www\.|m\.)?(?:google\.[a-z.]+/maps[^\s<>")'\]]*|maps\.google\.[a-z.]+/[^\s<>")'\]]*|maps\.app\.goo\.gl/[^\s<>")'\]]*|goo\.gl/maps/[^\s<>")'\]]*|g\.co/maps/[^\s<>")'\]]*)|geo:[-+]?\d+(?:\.\d+)?,[-+]?\d+(?:\.\d+)?[^\s<>")'\]]*)""",
        RegexOption.IGNORE_CASE
    )

    private val AT_COORDS_REGEX = Regex("""@(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)(?:,(\d+(?:\.\d+)?)z)?""")
    private val BANG_3D4D_REGEX = Regex("""!3d(-?\d+(?:\.\d+)?)!4d(-?\d+(?:\.\d+)?)""")
    private val PLACE_PATH_REGEX = Regex("""/maps/(?:place|search)/([^/?#@]+)""", RegexOption.IGNORE_CASE)
    private val LAT_LNG_PAIR_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""")
    private val GEO_URI_REGEX = Regex("""^geo:(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)(?:\?q=(.+))?$""", RegexOption.IGNORE_CASE)

    private val VIRTUAL_LOCATION_KEYWORDS = listOf(
        "zoom.us",
        "meet.google.com",
        "teams.microsoft.com",
        "webex.com",
        "facetime",
        "slack huddle",
        "discord",
        "google meet",
        "microsoft teams",
        "zoom meeting",
        "zoom call",
        "video call",
        "phone call",
        "online only",
        "virtual event",
        "online event",
        "remote"
    )

    /** True when [text] represents a map link (`http(s)` Google Maps URL or `geo:` URI). */
    fun isMapUrl(text: String): Boolean {
        val clean = text.trim()
        if (clean.isBlank()) return false
        return MAPS_URL_REGEX.find(clean)?.value?.length == cleanExtractedUrl(clean).length ||
            clean.startsWith("geo:", ignoreCase = true) ||
            clean.contains("google.com/maps", ignoreCase = true) ||
            clean.contains("maps.google.", ignoreCase = true) ||
            clean.contains("maps.app.goo.gl/", ignoreCase = true) ||
            clean.contains("goo.gl/maps/", ignoreCase = true) ||
            clean.contains("g.co/maps/", ignoreCase = true)
    }

    /** True when [text] looks like a purely virtual/online location with no physical street address. */
    fun isVirtualLocation(text: String): Boolean {
        val lower = text.trim().lowercase()
        if (lower.isBlank()) return false
        if (MAPS_URL_REGEX.containsMatchIn(lower)) return false
        if (lower == "online" || lower == "virtual" || lower == "zoom" || lower == "tbd" || lower == "n/a") {
            return true
        }
        return VIRTUAL_LOCATION_KEYWORDS.any { kw -> kw in lower }
    }

    /**
     * Scans an event for either an explicit Google Maps / `geo:` link OR a plain physical location/address.
     * Returns null only when the event has no location or a virtual-only location (e.g. Zoom / Teams / Online).
     */
    fun extractMapLocationFromEvent(event: CalendarEvent): String? {
        extractGoogleMapsUrlFromEvent(event)?.let { return it }
        val plain = event.location.trim()
        if (plain.isNotBlank() && !isVirtualLocation(plain)) {
            return plain
        }
        return null
    }

    /**
     * Builds a standard Android `geo:` intent URI that automatically opens Google Maps or any other
     * mapping app installed on the user's device (e.g., Waze, OsmAnd, Magic Earth, Organic Maps).
     */
    fun buildGeoUri(location: ResolvedMapLocation): String {
        val label = location.placeLabel.trim().ifBlank { "Event Location" }
        val encodedLabel = runCatching { URLEncoder.encode(label, "UTF-8") }.getOrDefault(label.replace(" ", "+"))
        return if (location.hasCoordinates) {
            val lat = location.latitude!!
            val lng = location.longitude!!
            "geo:$lat,$lng?q=$lat,$lng($encodedLabel)"
        } else {
            "geo:0,0?q=$encodedLabel"
        }
    }

    /** Builds a web fallback Google Maps HTTPS URL when no `geo:` handler app is installed. */
    fun buildBrowserMapsUrl(location: ResolvedMapLocation): String {
        if (location.resolvedUrl.startsWith("https://", ignoreCase = true) ||
            location.resolvedUrl.startsWith("http://", ignoreCase = true)
        ) {
            return location.resolvedUrl
        }
        return if (location.hasCoordinates) {
            "https://www.google.com/maps/search/?api=1&query=${location.latitude},${location.longitude}"
        } else {
            val encoded = runCatching { URLEncoder.encode(location.placeLabel, "UTF-8") }
                .getOrDefault(location.placeLabel.replace(" ", "+"))
            "https://www.google.com/maps/search/?api=1&query=$encoded"
        }
    }

    /** Scans an event's location, meeting URL, description, and custom notes for a Google Maps link. */
    fun extractGoogleMapsUrlFromEvent(event: CalendarEvent): String? {
        val candidates = listOf(
            event.location,
            event.meetingUrl,
            event.description,
            event.customUserNotes
        )
        for (text in candidates) {
            if (text.isBlank()) continue
            val match = MAPS_URL_REGEX.find(text) ?: continue
            return cleanExtractedUrl(match.value)
        }
        return null
    }

    fun isShortGoogleMapsUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.contains("maps.app.goo.gl/") ||
            lower.contains("goo.gl/maps/") ||
            lower.contains("g.co/maps/")
    }

    private fun cleanExtractedUrl(raw: String): String =
        raw.trim().trimEnd('.', ',', ';', ')', ']', '>', '"', '\'')

    /** Synchronous parser that extracts coordinates and place name directly from a Google Maps URL. */
    fun parseGoogleMapsUrl(url: String, originalUrl: String = url): ResolvedMapLocation? {
        val clean = cleanExtractedUrl(url)
        if (clean.isBlank()) return null

        // If this is a plain text address / venue (not a URL), wrap it as a query-based map location
        if (!clean.startsWith("http://", ignoreCase = true) &&
            !clean.startsWith("https://", ignoreCase = true) &&
            !clean.startsWith("geo:", ignoreCase = true)
        ) {
            val encoded = runCatching { URLEncoder.encode(clean, "UTF-8") }.getOrDefault(clean.replace(" ", "+"))
            return ResolvedMapLocation(
                originalUrl = originalUrl,
                resolvedUrl = "https://www.google.com/maps/search/?api=1&query=$encoded",
                placeLabel = clean,
                latitude = null,
                longitude = null,
                zoom = 15,
                wasShortLinkResolved = false
            )
        }

        // Handle geo:lat,lng?q=Label
        val geoMatch = GEO_URI_REGEX.find(clean)
        if (geoMatch != null) {
            val lat = geoMatch.groupValues[1].toDoubleOrNull()
            val lng = geoMatch.groupValues[2].toDoubleOrNull()
            val label = decodeUrlPart(geoMatch.groupValues[3]).ifBlank {
                if (lat != null && lng != null) "%.4f, %.4f".format(java.util.Locale.US, lat, lng) else "Map Pin"
            }
            val openUrl = if (lat != null && lng != null) {
                "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
            } else clean
            return ResolvedMapLocation(
                originalUrl = originalUrl,
                resolvedUrl = openUrl,
                placeLabel = label,
                latitude = lat?.takeIf { it in -85.0..85.0 },
                longitude = lng?.takeIf { it in -180.0..180.0 },
                zoom = 15,
                wasShortLinkResolved = originalUrl != clean
            )
        }

        val queryParams = parseQueryParams(clean)

        // 1. Exact pin coordinates (!3d{lat}!4d{lng}) take precedence over viewport (@lat,lng,zoom)
        var lat: Double? = null
        var lng: Double? = null
        var zoom = 15

        val bangMatch = BANG_3D4D_REGEX.find(clean)
        if (bangMatch != null) {
            lat = bangMatch.groupValues[1].toDoubleOrNull()
            lng = bangMatch.groupValues[2].toDoubleOrNull()
        }

        val atMatch = AT_COORDS_REGEX.find(clean)
        if (atMatch != null) {
            if (lat == null || lng == null) {
                lat = atMatch.groupValues[1].toDoubleOrNull()
                lng = atMatch.groupValues[2].toDoubleOrNull()
            }
            atMatch.groupValues[3].toDoubleOrNull()?.toInt()?.let { z ->
                zoom = z.coerceIn(3, 18)
            }
        }

        // 2. Query parameter coordinates (q=, query=, ll=, center=, destination=, daddr=)
        if (lat == null || lng == null) {
            val coordParamKeys = listOf("q", "query", "ll", "center", "destination", "daddr", "sll")
            for (key in coordParamKeys) {
                val value = queryParams[key].orEmpty()
                val pair = LAT_LNG_PAIR_REGEX.find(value)
                if (pair != null) {
                    lat = pair.groupValues[1].toDoubleOrNull()
                    lng = pair.groupValues[2].toDoubleOrNull()
                    break
                }
            }
        }

        queryParams["z"]?.toIntOrNull()?.let { zoom = it.coerceIn(3, 18) }

        // 3. Human-readable place label
        val pathLabel = PLACE_PATH_REGEX.find(clean)?.groupValues?.getOrNull(1)
            ?.let { decodeUrlPart(it) }
            ?.takeIf { it.isNotBlank() && LAT_LNG_PAIR_REGEX.find(it) == null }

        val queryLabel = listOf("query", "q", "destination", "daddr")
            .firstNotNullOfOrNull { key ->
                queryParams[key]?.takeIf { it.isNotBlank() && LAT_LNG_PAIR_REGEX.find(it) == null }
            }

        val validLat = lat?.takeIf { it in -85.0511..85.0511 }
        val validLng = lng?.takeIf { it in -180.0..180.0 }

        val finalLabel = pathLabel
            ?: queryLabel
            ?: if (validLat != null && validLng != null) {
                "%.4f, %.4f".format(java.util.Locale.US, validLat, validLng)
            } else {
                "Google Maps Location"
            }

        return ResolvedMapLocation(
            originalUrl = originalUrl,
            resolvedUrl = clean,
            placeLabel = finalLabel,
            latitude = validLat,
            longitude = validLng,
            zoom = zoom,
            wasShortLinkResolved = originalUrl != clean
        )
    }

    /**
     * Resolves a Google Maps URL (including following HTTPS redirects on `maps.app.goo.gl` / `goo.gl/maps`
     * short links and geocoding text-only queries when [allowNetwork] is true). Call off the main thread.
     */
    fun resolveGoogleMapsLink(
        rawUrl: String,
        allowNetwork: Boolean = true
    ): ResolvedMapLocation? {
        val clean = cleanExtractedUrl(rawUrl)
        if (clean.isBlank()) return null
        resolvedCache[clean]?.let { cached ->
            if (!allowNetwork || cached.hasCoordinates) return cached
        }

        var workingUrl = clean
        var expanded = false
        if (allowNetwork && isShortGoogleMapsUrl(clean)) {
            val followed = followShortLinkRedirects(clean)
            if (followed != null && followed != clean) {
                workingUrl = followed
                expanded = true
            }
        }

        var parsed = parseGoogleMapsUrl(workingUrl, originalUrl = clean)?.copy(
            wasShortLinkResolved = expanded
        ) ?: return null

        if (allowNetwork && !parsed.hasCoordinates &&
            parsed.placeLabel.isNotBlank() &&
            parsed.placeLabel != "Google Maps Location"
        ) {
            val geocoded = geocodePlaceName(parsed.placeLabel)
            if (geocoded != null) {
                parsed = parsed.copy(
                    latitude = geocoded.first,
                    longitude = geocoded.second
                )
            }
        }

        resolvedCache[clean] = parsed
        return parsed
    }

    /** Follows HTTP 3xx redirects up to 5 hops without loading full page bodies. */
    private fun followShortLinkRedirects(startUrl: String, maxHops: Int = 5): String? = runCatching {
        var current = startUrl
        for (hop in 0 until maxHops) {
            if (!current.startsWith("https://", ignoreCase = true) && !current.startsWith("http://", ignoreCase = true)) {
                break
            }
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "GoldenCalendar/2.22.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (loc.isBlank()) break
                    current = URL(URL(current), loc).toString()
                } else {
                    break
                }
            } finally {
                conn.disconnect()
            }
        }
        current
    }.getOrNull()

    /** Lightweight OpenStreetMap Nominatim lookup for place-name-only Google Maps links. */
    private fun geocodePlaceName(placeName: String): Pair<Double, Double>? = runCatching {
        val encoded = URLEncoder.encode(placeName, "UTF-8")
        val resp = HttpJson.request(
            url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded",
            method = "GET",
            extraHeaders = mapOf("User-Agent" to "GoldenCalendar/2.22.0 (Android Calendar App)"),
            timeoutMs = 7000
        )
        if (resp.code !in 200..299 || resp.body.isBlank()) return null
        val arr = runCatching { JSONArray(resp.body) }.getOrNull()
        if (arr != null && arr.length() > 0) {
            val first = arr.optJSONObject(0)
            val lat = first?.optString("lat")?.toDoubleOrNull()
            val lon = first?.optString("lon")?.toDoubleOrNull()
            if (lat != null && lon != null) return lat to lon
        }
        // Pure-JVM regex fallback
        val lat = Regex(""""lat"\s*:\s*"(-?\d+(?:\.\d+)?)"""").find(resp.body)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val lon = Regex(""""lon"\s*:\s*"(-?\d+(?:\.\d+)?)"""").find(resp.body)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        if (lat != null && lon != null) lat to lon else null
    }.getOrNull()

    /** Converts WGS84 `(lat, lng)` at `zoom` into Web Mercator Slippy Map tile coordinates + fractional offset. */
    fun latLngToTileXY(latitude: Double, longitude: Double, zoom: Int): SlippyTileCoord {
        val z = zoom.coerceIn(1, 18)
        val clampedLat = latitude.coerceIn(-85.0511, 85.0511)
        val n = 2.0.pow(z.toDouble())
        val xFloat = (longitude + 180.0) / 360.0 * n
        val latRad = clampedLat * PI / 180.0
        val yFloat = (1.0 - asinh(tan(latRad)) / PI) / 2.0 * n
        val tileX = floor(xFloat).toInt().coerceIn(0, n.toInt() - 1)
        val tileY = floor(yFloat).toInt().coerceIn(0, n.toInt() - 1)
        return SlippyTileCoord(
            zoom = z,
            tileX = tileX,
            tileY = tileY,
            fracX = (xFloat - tileX).coerceIn(0.0, 1.0),
            fracY = (yFloat - tileY).coerceIn(0.0, 1.0)
        )
    }

    /** Builds an OpenStreetMap tile URL for `(zoom, x, y)`. */
    fun buildOsmTileUrl(zoom: Int, tileX: Int, tileY: Int): String {
        val n = 1 shl zoom.coerceIn(1, 18)
        val wrappedX = ((tileX % n) + n) % n
        val clampedY = tileY.coerceIn(0, n - 1)
        return "https://tile.openstreetmap.org/$zoom/$wrappedX/$clampedY.png"
    }

    private fun parseQueryParams(url: String): Map<String, String> {
        val query = url.substringAfter('?', "").substringBefore('#')
        if (query.isBlank()) return emptyMap()
        return query.split('&')
            .filter { it.contains('=') }
            .associate { pair ->
                val k = decodeUrlPart(pair.substringBefore('=')).lowercase()
                val v = decodeUrlPart(pair.substringAfter('='))
                k to v
            }
    }

    private fun decodeUrlPart(raw: String): String =
        runCatching { URLDecoder.decode(raw.replace('+', ' '), "UTF-8").trim() }.getOrDefault(raw.trim())
}
