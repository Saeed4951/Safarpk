package com.example.data.maps

import android.util.Log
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
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.io.IOException
import java.util.Collections
import java.util.LinkedHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class OsrmRouteResult(
    val points: List<GeoPoint>,
    val distanceKm: Double,
    val durationMinutes: Int,
    val isLiveRoadRoute: Boolean,
    val routeOptions: List<OsrmRouteOption> = emptyList(),
    val selectedRouteIndex: Int = 0
) {
    fun selectRouteOption(index: Int): OsrmRouteResult? {
        val option = routeOptions.getOrNull(index) ?: return null
        return copy(
            points = option.points,
            distanceKm = option.distanceKm,
            durationMinutes = option.durationMinutes,
            selectedRouteIndex = index
        )
    }
}

data class OsrmRouteOption(
    val points: List<GeoPoint>,
    val distanceKm: Double,
    val durationMinutes: Int
)

/**
 * Free Open Source Routing Machine (OSRM) client with in-memory caching and offline Haversine fallback.
 * Uses OkHttp with tight 3G/4G-friendly timeouts so the UI never hangs on slow networks.
 */
object OsrmRoutingClient {
    private const val TAG = "OsrmRouting"
    private const val OSRM_BASE = "https://router.project-osrm.org/route/v1/driving"

    private const val MAX_CACHE_ENTRIES = 20

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val cache: MutableMap<String, OsrmRouteResult> = Collections.synchronizedMap(
        object : LinkedHashMap<String, OsrmRouteResult>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, OsrmRouteResult>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }
    )

    private suspend fun OkHttpClient.awaitCancellable(request: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = newCall(request)
            cont.invokeOnCancellation { call.cancel() }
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

    internal fun routeCacheKey(a: PeshawarLocation, b: PeshawarLocation): String =
        String.format(java.util.Locale.US, "%.4f,%.4f->%.4f,%.4f", a.lat, a.lon, b.lat, b.lon)

    private fun isSamePoint(a: PeshawarLocation, b: PeshawarLocation): Boolean =
        a.id == b.id ||
            (kotlin.math.abs(a.lat - b.lat) < 0.0001 && kotlin.math.abs(a.lon - b.lon) < 0.0001)

    fun estimateFallbackRoute(pickup: PeshawarLocation, dropoff: PeshawarLocation): OsrmRouteResult {
        val start = GeoPoint(pickup.lat, pickup.lon)
        val end = GeoPoint(dropoff.lat, dropoff.lon)
        if (isSamePoint(pickup, dropoff)) {
            return OsrmRouteResult(
                points = listOf(start),
                distanceKm = 2.5,
                durationMinutes = 8,
                isLiveRoadRoute = false
            )
        }
        val straightKm = haversineKm(pickup.lat, pickup.lon, dropoff.lat, dropoff.lon)
        val roadEstKm = ((straightKm * 1.28) * 10.0).roundToInt().coerceAtLeast(10) / 10.0
        val durationMin = (roadEstKm * 3.0).roundToInt().coerceAtLeast(4)
        return OsrmRouteResult(
            points = listOf(start, end),
            distanceKm = roadEstKm,
            durationMinutes = durationMin,
            isLiveRoadRoute = false
        )
    }

    suspend fun fetchRoute(pickup: PeshawarLocation, dropoff: PeshawarLocation): OsrmRouteResult {
        if (isSamePoint(pickup, dropoff)) return estimateFallbackRoute(pickup, dropoff)
        val key = routeCacheKey(pickup, dropoff)
        cache[key]?.let { return it }
        LocalMapCache.getRoute(key)?.let { diskCached ->
            cache[key] = diskCached
            return diskCached
        }

        return withContext(Dispatchers.IO) {
            val url = "$OSRM_BASE/${pickup.lon},${pickup.lat};${dropoff.lon},${dropoff.lat}?overview=full&geometries=geojson&alternatives=true"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SafarPK-Android/1.0 (https://safarpk.app)")
                .get()
                .build()
            try {
                client.awaitCancellable(request).use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "OSRM HTTP ${response.code}, using fallback distance")
                        return@withContext estimateFallbackRoute(pickup, dropoff)
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val routes = json.optJSONArray("routes")
                    if (routes == null || routes.length() == 0) {
                        return@withContext estimateFallbackRoute(pickup, dropoff)
                    }
                    val routeOptions = buildList {
                        for (index in 0 until minOf(routes.length(), 3)) {
                            val route = routes.getJSONObject(index)
                            val coords = route.optJSONObject("geometry")?.optJSONArray("coordinates")
                            val points = buildList {
                                if (coords != null) {
                                    for (pointIndex in 0 until coords.length()) {
                                        val pair = coords.getJSONArray(pointIndex)
                                        add(GeoPoint(pair.getDouble(1), pair.getDouble(0)))
                                    }
                                }
                            }.ifEmpty {
                                listOf(GeoPoint(pickup.lat, pickup.lon), GeoPoint(dropoff.lat, dropoff.lon))
                            }
                            val distanceKm =
                                (route.optDouble("distance", 0.0) / 1000.0 * 10.0).roundToInt().coerceAtLeast(10) / 10.0
                            val durationMinutes =
                                (route.optDouble("duration", 0.0) / 60.0).roundToInt().coerceAtLeast(3)
                            add(OsrmRouteOption(points, distanceKm, durationMinutes))
                        }
                    }
                    val primaryRoute = routeOptions.first()
                    OsrmRouteResult(
                        points = primaryRoute.points,
                        distanceKm = primaryRoute.distanceKm,
                        durationMinutes = primaryRoute.durationMinutes,
                        isLiveRoadRoute = true,
                        routeOptions = routeOptions
                    ).also {
                        cache[key] = it
                        LocalMapCache.putRoute(key, it)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "OSRM fetch failed: ${e.message}")
                estimateFallbackRoute(pickup, dropoff)
            }
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
