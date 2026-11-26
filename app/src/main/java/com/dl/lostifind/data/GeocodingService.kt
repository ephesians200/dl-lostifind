package com.dl.lostifind.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException
import java.net.URLEncoder

/**
 * Best-effort free-text → coordinates lookup using OpenStreetMap's Nominatim
 * search API. No API key or billing account required.
 *
 * Nominatim usage policy (https://operations.osmfoundation.org/policies/nominatim/):
 *  - Max ~1 request/second. Fine here since we only geocode once per report
 *    submission — if this app ever needs bulk/high-volume geocoding, switch to
 *    a paid provider or run a self-hosted Nominatim instance instead of hitting
 *    the public endpoint.
 *  - Every request must identify the app with a real contact (email or app
 *    URL) in the User-Agent header, or requests can be rate-limited/blocked.
 *    ⚠️ Replace the placeholder contact below before shipping to production.
 *
 * Because this works from free-text location descriptions rather than a
 * precise pin the user placed, results can be approximate or occasionally
 * miss for vague inputs (e.g. "near the market") — that's expected; posts
 * that can't be resolved just won't get a map pin.
 */
object GeocodingService {

    private const val USER_AGENT = "DLLostiFind-Android/1.0 (contact: youremail@example.com)"

    /** Returns (latitude, longitude) for [query], or null if it couldn't be resolved. */
    suspend fun geocode(query: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext null
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            val response = NetworkClient.client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext null
            val results = JSONArray(body)
            if (results.length() == 0) return@withContext null

            val first = results.getJSONObject(0)
            val lat = first.optString("lat").toDoubleOrNull() ?: return@withContext null
            val lon = first.optString("lon").toDoubleOrNull() ?: return@withContext null
            lat to lon
        } catch (e: IOException) {
            null   // no network / request failed — non-fatal, post just won't have a pin
        } catch (e: Exception) {
            null   // malformed response, etc. — same, non-fatal
        }
    }

    /**
     * Best-effort geocode for a report's [location] + [area] fields. Free-text
     * room/building-level detail (e.g. "Main Library, 2nd Floor") often doesn't
     * match anything in Nominatim on its own, so this tries the full text first
     * and, if that comes back empty, falls back to just [area] (a city/region
     * name is far more likely to resolve) so most reports still land a pin
     * roughly in the right place even when the precise spot can't be found.
     */
    suspend fun geocodeLocation(location: String, area: String): Pair<Double, Double>? {
        val full = listOf(location, area).filter { it.isNotBlank() }.joinToString(", ")
        geocode(full)?.let { return it }
        if (area.isNotBlank() && area != full) {
            geocode(area)?.let { return it }
        }
        return null
    }
}
