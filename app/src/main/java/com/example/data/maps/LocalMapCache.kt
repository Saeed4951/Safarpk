package com.example.data.maps

import android.content.Context
import android.content.SharedPreferences
import com.example.model.PeshawarLocation
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint

/**
 * Persistent on-device cache (SharedPreferences + compact JSON) for OpenStreetMap address
 * searches and OSRM route calculations.
 *
 * Cuts duplicate remote API calls dramatically when thousands of users search popular
 * Pakistani landmarks simultaneously, and serves instant results on slow/offline 3G/4G.
 */
object LocalMapCache {
    private const val PREFS_NAME = "safarpk_map_cache_v1"
    private const val KEY_SEARCH_CACHE = "search_entries"
    private const val KEY_ROUTE_CACHE = "route_entries"

    private const val MAX_SEARCH_ENTRIES = 50
    private const val MAX_ROUTE_ENTRIES = 35
    private const val MAX_ROUTE_POINTS_SAVED = 60

    private const val SEARCH_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
    private const val ROUTE_TTL_MS = 30L * 24L * 60L * 60L * 1000L // 30 days

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                }
            }
        }
    }

    fun getSearch(cacheKey: String): GeocodingSearchResult? {
        val sp = prefs ?: return null
        return runCatching {
            val raw = sp.getString(KEY_SEARCH_CACHE, null) ?: return null
            val arr = JSONArray(raw)
            val now = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.optString("k") == cacheKey) {
                    val savedAt = obj.optLong("t", 0L)
                    if (now - savedAt > SEARCH_TTL_MS) return null
                    val placesArr = obj.optJSONArray("p") ?: return null
                    val places = ArrayList<PeshawarLocation>(placesArr.length())
                    for (j in 0 until placesArr.length()) {
                        val p = placesArr.getJSONObject(j)
                        places.add(
                            PeshawarLocation(
                                id = p.optString("id"),
                                nameEn = p.optString("en"),
                                nameUr = p.optString("ur"),
                                mapX = p.optDouble("mx", 0.5).toFloat(),
                                mapY = p.optDouble("my", 0.5).toFloat(),
                                landmarkEn = p.optString("len"),
                                landmarkUr = p.optString("lur"),
                                lat = p.optDouble("lat", 0.0),
                                lon = p.optDouble("lon", 0.0)
                            )
                        )
                    }
                    if (places.isNotEmpty()) {
                        return GeocodingSearchResult(places = places, isLiveOsm = true)
                    }
                }
            }
            null
        }.getOrNull()
    }

    fun putSearch(cacheKey: String, result: GeocodingSearchResult) {
        val sp = prefs ?: return
        if (!result.isLiveOsm || result.places.isEmpty()) return
        runCatching {
            val existing = sp.getString(KEY_SEARCH_CACHE, null)?.let { JSONArray(it) } ?: JSONArray()
            val next = JSONArray()
            val newPlaces = JSONArray()
            result.places.take(8).forEach { loc ->
                newPlaces.put(
                    JSONObject()
                        .put("id", loc.id)
                        .put("en", loc.nameEn)
                        .put("ur", loc.nameUr)
                        .put("mx", loc.mapX.toDouble())
                        .put("my", loc.mapY.toDouble())
                        .put("len", loc.landmarkEn)
                        .put("lur", loc.landmarkUr)
                        .put("lat", loc.lat)
                        .put("lon", loc.lon)
                )
            }
            next.put(
                JSONObject()
                    .put("k", cacheKey)
                    .put("t", System.currentTimeMillis())
                    .put("p", newPlaces)
            )
            val now = System.currentTimeMillis()
            for (i in 0 until existing.length()) {
                if (next.length() >= MAX_SEARCH_ENTRIES) break
                val item = existing.getJSONObject(i)
                if (item.optString("k") != cacheKey && now - item.optLong("t", 0L) <= SEARCH_TTL_MS) {
                    next.put(item)
                }
            }
            sp.edit().putString(KEY_SEARCH_CACHE, next.toString()).apply()
        }
    }

    fun getRoute(cacheKey: String): OsrmRouteResult? {
        val sp = prefs ?: return null
        return runCatching {
            val raw = sp.getString(KEY_ROUTE_CACHE, null) ?: return null
            val arr = JSONArray(raw)
            val now = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.optString("k") == cacheKey) {
                    if (now - obj.optLong("t", 0L) > ROUTE_TTL_MS) return null
                    val ptsArr = obj.optJSONArray("pts") ?: return null
                    val points = ArrayList<GeoPoint>(ptsArr.length())
                    for (j in 0 until ptsArr.length()) {
                        val pair = ptsArr.getJSONArray(j)
                        points.add(GeoPoint(pair.getDouble(0), pair.getDouble(1)))
                    }
                    if (points.size >= 2) {
                        val distanceKm = obj.optDouble("d", 0.0)
                        val durationMinutes = obj.optInt("m", 5)
                        val optionArray = obj.optJSONArray("routes")
                        val options = if (optionArray == null) {
                            listOf(OsrmRouteOption(points, distanceKm, durationMinutes))
                        } else {
                            buildList {
                                for (routeIndex in 0 until optionArray.length()) {
                                    val route = optionArray.getJSONObject(routeIndex)
                                    val routePoints = route.optJSONArray("pts") ?: continue
                                    val decodedPoints = buildList {
                                        for (pointIndex in 0 until routePoints.length()) {
                                            val pair = routePoints.getJSONArray(pointIndex)
                                            add(GeoPoint(pair.getDouble(0), pair.getDouble(1)))
                                        }
                                    }
                                    if (decodedPoints.size >= 2) {
                                        add(
                                            OsrmRouteOption(
                                                decodedPoints,
                                                route.optDouble("d", distanceKm),
                                                route.optInt("m", durationMinutes)
                                            )
                                        )
                                    }
                                }
                            }.ifEmpty { listOf(OsrmRouteOption(points, distanceKm, durationMinutes)) }
                        }
                        return OsrmRouteResult(
                            points = points,
                            distanceKm = distanceKm,
                            durationMinutes = durationMinutes,
                            isLiveRoadRoute = true,
                            routeOptions = options,
                            selectedRouteIndex = obj.optInt("selected", 0).coerceIn(options.indices)
                        )
                    }
                }
            }
            null
        }.getOrNull()
    }

    fun putRoute(cacheKey: String, result: OsrmRouteResult) {
        val sp = prefs ?: return
        if (!result.isLiveRoadRoute || result.points.size < 2) return
        runCatching {
            val existing = sp.getString(KEY_ROUTE_CACHE, null)?.let { JSONArray(it) } ?: JSONArray()
            val next = JSONArray()
            val sampled = downsamplePoints(result.points, MAX_ROUTE_POINTS_SAVED)
            val ptsJson = JSONArray()
            sampled.forEach { gp ->
                ptsJson.put(JSONArray().put(gp.latitude).put(gp.longitude))
            }
            val routesJson = JSONArray()
            result.routeOptions.take(3).forEach { option ->
                val routePoints = JSONArray()
                downsamplePoints(option.points, MAX_ROUTE_POINTS_SAVED).forEach { point ->
                    routePoints.put(JSONArray().put(point.latitude).put(point.longitude))
                }
                routesJson.put(
                    JSONObject()
                        .put("d", option.distanceKm)
                        .put("m", option.durationMinutes)
                        .put("pts", routePoints)
                )
            }
            next.put(
                JSONObject()
                    .put("k", cacheKey)
                    .put("t", System.currentTimeMillis())
                    .put("d", result.distanceKm)
                    .put("m", result.durationMinutes)
                    .put("selected", result.selectedRouteIndex)
                    .put("pts", ptsJson)
                    .put("routes", routesJson)
            )
            val now = System.currentTimeMillis()
            for (i in 0 until existing.length()) {
                if (next.length() >= MAX_ROUTE_ENTRIES) break
                val item = existing.getJSONObject(i)
                if (item.optString("k") != cacheKey && now - item.optLong("t", 0L) <= ROUTE_TTL_MS) {
                    next.put(item)
                }
            }
            sp.edit().putString(KEY_ROUTE_CACHE, next.toString()).apply()
        }
    }

    private fun downsamplePoints(points: List<GeoPoint>, maxPoints: Int): List<GeoPoint> {
        if (points.size <= maxPoints) return points
        val out = ArrayList<GeoPoint>(maxPoints)
        val step = (points.size - 1).toDouble() / (maxPoints - 1).toDouble()
        for (i in 0 until maxPoints - 1) {
            out.add(points[(i * step).toInt()])
        }
        out.add(points.last())
        return out
    }
}
