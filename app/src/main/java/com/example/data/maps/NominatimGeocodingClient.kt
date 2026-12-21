package com.example.data.maps

import android.util.Log
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.Collections
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

data class GeocodingSearchResult(
    val places: List<PeshawarLocation>,
    val isLiveOsm: Boolean
)

/**
 * Free OpenStreetMap (Nominatim) geocoding client restricted to Peshawar & Khyber Pakhtunkhwa,
 * Pakistan with instant local Peshawar fallback landmarks and in-memory caching for slow 3G/4G.
 */
object NominatimGeocodingClient {
    private const val TAG = "NominatimGeo"
    private const val NOMINATIM_SEARCH = "https://nominatim.openstreetmap.org/search"
    private const val NOMINATIM_REVERSE = "https://nominatim.openstreetmap.org/reverse"
    private const val USER_AGENT = "SafarPK-Android/1.0 (https://safarpk.app)"

    // Bounding box covering Peshawar & Khyber Pakhtunkhwa (west, north, east, south)
    private const val KP_VIEWBOX = "69.25,36.92,74.15,31.15"

    private const val MAX_CACHE_ENTRIES = 25

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    // Bounded LRU cache so memory never grows unbounded during long sessions on low-RAM phones
    private val searchCache: MutableMap<String, GeocodingSearchResult> = Collections.synchronizedMap(
        object : LinkedHashMap<String, GeocodingSearchResult>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, GeocodingSearchResult>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }
    )

    private suspend fun OkHttpClient.awaitCancellable(request: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = newCall(request)
            cont.invokeOnCancellation {
                call.cancel()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) cont.resume(response)
                    else response.close()
                }
            })
        }

    /**
     * Instant zero-network match against built-in Peshawar landmarks.
     */
    fun searchLocalLandmarks(query: String): List<PeshawarLocation> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return PeshawarData.intracityLocations
        return PeshawarData.intracityLocations.filter { loc ->
            loc.nameEn.lowercase(Locale.ROOT).contains(q) ||
                loc.nameUr.contains(q) ||
                loc.landmarkEn.lowercase(Locale.ROOT).contains(q) ||
                loc.landmarkUr.contains(q)
        }
    }

    /**
     * Live search via OpenStreetMap Nominatim restricted to Peshawar & KP, Pakistan.
     * Always merges/falls back to local Peshawar landmarks so the UI stays responsive on weak 3G/4G.
     */
    suspend fun searchPeshawarAndKp(rawQuery: String): GeocodingSearchResult {
        val query = rawQuery.trim()
        val localMatches = searchLocalLandmarks(query)
        if (query.length < 2) {
            return GeocodingSearchResult(places = localMatches, isLiveOsm = false)
        }

        val cacheKey = query.lowercase(Locale.ROOT)
        searchCache[cacheKey]?.let { cached ->
            return cached
        }

        return withContext(Dispatchers.IO) {
            try {
                // Append Peshawar bias only when user didn't already mention a KP city
                val lower = query.lowercase(Locale.ROOT)
                val kpCities = listOf(
                    "peshawar", "mardan", "nowshera", "charsadda", "swat", "mingora",
                    "kohat", "abbottabad", "mansehra", "bannu", "dik", "dera ismail",
                    "swabi", "haripur", "parachinar", "kurram", "hangu", "karak", "dir",
                    "chitral", "buner", "malakand", "lakki", "tank"
                )
                val biasedQuery = if (kpCities.any { lower.contains(it) }) {
                    query
                } else {
                    "$query, Peshawar"
                }
                val encoded = URLEncoder.encode(biasedQuery, "UTF-8")
                val url = "$NOMINATIM_SEARCH?format=jsonv2&addressdetails=1&countrycodes=pk" +
                    "&viewbox=$KP_VIEWBOX&bounded=1&limit=10&q=$encoded"

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                client.awaitCancellable(request).use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "Nominatim HTTP ${response.code}, using local Peshawar landmarks")
                        return@withContext GeocodingSearchResult(localMatches, isLiveOsm = false)
                    }
                    val body = response.body?.string().orEmpty()
                    val remotePlaces = parseSearchJsonArray(body)
                    val merged = mergeUniquePlaces(localMatches, remotePlaces)
                    val result = GeocodingSearchResult(
                        places = merged.ifEmpty { localMatches },
                        isLiveOsm = remotePlaces.isNotEmpty()
                    )
                    if (remotePlaces.isNotEmpty()) {
                        searchCache[cacheKey] = result
                    }
                    result
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim search failed: ${e.message}")
                GeocodingSearchResult(localMatches, isLiveOsm = false)
            }
        }
    }

    /**
     * Reverse-geocodes a picked map coordinate into a clean readable Peshawar/KP location,
     * falling back immediately to the nearest known Peshawar landmark if offline.
     */
    suspend fun reverseGeocodeOrFallback(lat: Double, lon: Double): PeshawarLocation {
        val fallback = PeshawarData.findNearestLandmark(lat, lon)
        return withContext(Dispatchers.IO) {
            try {
                val url = String.format(
                    Locale.US,
                    "%s?format=jsonv2&lat=%.6f&lon=%.6f&zoom=17&addressdetails=1",
                    NOMINATIM_REVERSE,
                    lat,
                    lon
                )
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                client.awaitCancellable(request).use { response ->
                    if (!response.isSuccessful) return@withContext fallback.copy(lat = lat, lon = lon)
                    val obj = JSONObject(response.body?.string().orEmpty())
                    val display = obj.optString("display_name", "")
                    val shortName = obj.optString("name", "")
                        .ifBlank { display.substringBefore(",").trim() }
                        .ifBlank { fallback.nameEn }
                    val subtitle = formatSubtitle(display, shortName)
                        .ifBlank { fallback.landmarkEn }
                    val pinId = String.format(Locale.US, "osm_pin_%.4f_%.4f", lat, lon)
                    PeshawarLocation(
                        id = pinId,
                        nameEn = shortName,
                        nameUr = shortName,
                        mapX = fallback.mapX,
                        mapY = fallback.mapY,
                        landmarkEn = subtitle,
                        landmarkUr = subtitle,
                        lat = lat,
                        lon = lon
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim reverse failed: ${e.message}")
                fallback.copy(lat = lat, lon = lon)
            }
        }
    }

    internal fun parseSearchJsonArray(jsonText: String): List<PeshawarLocation> {
        if (jsonText.isBlank()) return emptyList()
        val arr = runCatching { JSONArray(jsonText) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<PeshawarLocation>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
            val lon = obj.optString("lon").toDoubleOrNull() ?: continue
            val displayName = obj.optString("display_name", "").trim()
            val name = obj.optString("name", "")
                .ifBlank { displayName.substringBefore(",").trim() }
            if (name.isBlank()) continue
            val subtitle = formatSubtitle(displayName, name)
            val placeId = obj.optString("place_id", "${i}_${lat}_${lon}")
            out.add(
                PeshawarLocation(
                    id = "osm_$placeId",
                    nameEn = name,
                    nameUr = name,
                    mapX = 0.5f,
                    mapY = 0.5f,
                    landmarkEn = subtitle.ifBlank { "Peshawar, KP" },
                    landmarkUr = subtitle.ifBlank { "پشاور، خیبر پختونخوا" },
                    lat = lat,
                    lon = lon
                )
            )
        }
        return out
    }

    private fun formatSubtitle(displayName: String, title: String): String {
        val parts = displayName.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals(title, ignoreCase = true) && !it.equals("Pakistan", ignoreCase = true) }
        val trimmed = parts.take(3).joinToString(", ")
        return if (trimmed.length > 68) trimmed.take(65) + "..." else trimmed
    }

    private fun mergeUniquePlaces(
        primary: List<PeshawarLocation>,
        secondary: List<PeshawarLocation>
    ): List<PeshawarLocation> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<PeshawarLocation>()
        fun addIfUnique(loc: PeshawarLocation) {
            val coordKey = "${(loc.lat * 1000).roundToInt()}_${(loc.lon * 1000).roundToInt()}_${loc.nameEn.lowercase(Locale.ROOT)}"
            if (seenKeys.add(coordKey)) result.add(loc)
        }
        primary.forEach(::addIfUnique)
        secondary.forEach(::addIfUnique)
        return result
    }
}
