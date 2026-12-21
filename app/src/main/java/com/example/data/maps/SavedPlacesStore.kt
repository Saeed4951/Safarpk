package com.example.data.maps

import android.content.Context
import com.example.model.PeshawarLocation
import org.json.JSONArray
import org.json.JSONObject

data class SavedPlaceItem(
    val location: PeshawarLocation,
    val tag: String = "FAV" // HOME, WORK, FAV
)

/**
 * Lightweight SharedPreferences store for user-bookmarked Home, Work, and favorite Peshawar stops.
 * Zero extra dependencies, zero memory bloat, works 100% offline on budget phones.
 */
object SavedPlacesStore {
    private const val PREFS_NAME = "safarpk_saved_places"
    private const val KEY_ITEMS = "places_json"
    private const val MAX_SAVED = 20

    fun load(context: Context): List<SavedPlaceItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val nameEn = o.optString("nameEn")
                    if (id.isBlank() || nameEn.isBlank()) continue
                    add(
                        SavedPlaceItem(
                            location = PeshawarLocation(
                                id = id,
                                nameEn = nameEn,
                                nameUr = o.optString("nameUr", nameEn),
                                mapX = o.optDouble("mapX", 0.5).toFloat(),
                                mapY = o.optDouble("mapY", 0.5).toFloat(),
                                landmarkEn = o.optString("landmarkEn", "Peshawar"),
                                landmarkUr = o.optString("landmarkUr", "پشاور"),
                                lat = o.optDouble("lat", 34.0017),
                                lon = o.optDouble("lon", 71.5030)
                            ),
                            tag = o.optString("tag", "FAV")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAll(context: Context, items: List<SavedPlaceItem>) {
        val arr = JSONArray()
        items.take(MAX_SAVED).forEach { item ->
            val l = item.location
            arr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("nameEn", l.nameEn)
                    put("nameUr", l.nameUr)
                    put("mapX", l.mapX.toDouble())
                    put("mapY", l.mapY.toDouble())
                    put("landmarkEn", l.landmarkEn)
                    put("landmarkUr", l.landmarkUr)
                    put("lat", l.lat)
                    put("lon", l.lon)
                    put("tag", item.tag)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, arr.toString())
            .apply()
    }

    fun toggleBookmark(context: Context, location: PeshawarLocation, tag: String = "FAV"): List<SavedPlaceItem> {
        val current = load(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.location.id == location.id }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(0, SavedPlaceItem(location = location, tag = tag))
        }
        saveAll(context, current)
        return current
    }

    fun setTagForPlace(context: Context, location: PeshawarLocation, tag: String): List<SavedPlaceItem> {
        val current = load(context).toMutableList()
        // Allow only one HOME and one WORK slot at a time
        if (tag == "HOME" || tag == "WORK") {
            current.removeAll { it.tag == tag }
        }
        current.removeAll { it.location.id == location.id }
        current.add(0, SavedPlaceItem(location = location, tag = tag))
        saveAll(context, current)
        return current
    }

    fun isSaved(items: List<SavedPlaceItem>, locationId: String): Boolean =
        items.any { it.location.id == locationId }
}
