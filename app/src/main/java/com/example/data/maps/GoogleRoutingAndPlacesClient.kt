package com.example.data.maps

import android.content.Context
import com.example.model.PeshawarLocation
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class RoadRouteResult(
    val distanceKm: Double,
    val durationMinutes: Int,
    val polylinePoints: List<LatLng>,
    val source: String
)

object GoogleRoutingAndPlacesClient {

    private fun getApiKey(context: Context?): String = try {
        if (context == null) "" else {
            context.packageManager.getApplicationInfo(context.packageName, 128).metaData?.getString("com.google.android.geo.API_KEY").orEmpty()
        }
    } catch (_: Exception) { "" }

    suspend fun searchPlacesGoogleFirst(context: Context?, query: String, biasCityName: String = "Peshawar"): List<PeshawarLocation> = withContext(Dispatchers.IO) {
        val key = getApiKey(context)
        if (key.isNotBlank() && !key.contains("YOUR_")) {
            val google = fetchGoogleTextSearch(query, biasCityName, key)
            if (google.isNotEmpty()) return@withContext google
        }
        NominatimGeocodingClient.searchPakistan(query, biasCityName = biasCityName)
    }

    private fun fetchGoogleTextSearch(query: String, city: String, key: String): List<PeshawarLocation> = try {
        val q = URLEncoder.encode("$query, $city, Pakistan", "UTF-8")
        val url = URL("https://maps.googleapis.com/maps/api/place/textsearch/json?query=$q&region=pk&key=$key")
        val json = JSONObject((url.openConnection() as HttpURLConnection).inputStream.bufferedReader().use { it.readText() })
        if (json.optString("status") != "OK") return emptyList()
        val arr = json.getJSONArray("results")
        val out = mutableListOf<PeshawarLocation>()
        for (i in 0 until minOf(arr.length(), 8)) {
            val item = arr.getJSONObject(i)
            val name = item.optString("name").ifBlank { continue }
            val addr = item.optString("formatted_address").replace(", Pakistan", "").ifBlank { city }
            val loc = item.getJSONObject("geometry").getJSONObject("location")
            out.add(PeshawarLocation("gp_$i", name, name, 0.5f, 0.5f, addr, addr, loc.getDouble("lat"), loc.getDouble("lng")))
        }
        out
    } catch (_: Exception) { emptyList() }
}
