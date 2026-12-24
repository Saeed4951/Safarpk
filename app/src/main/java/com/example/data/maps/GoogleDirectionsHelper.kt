package com.example.data.maps

import com.example.model.PeshawarLocation
import org.osmdroid.util.GeoPoint
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GoogleDirectionsHelper {
    volatile var apiKey: String = ""

    fun tryGoogleRoute(pickup: PeshawarLocation, dropoff: PeshawarLocation): OsrmRouteResult? {
        val k = apiKey
        if (k.isBlank() || k.contains("YOUR_")) return null
        return try {
            val url = URL("https://maps.googleapis.com/maps/api/directions/json?origin=${pickup.lat},${pickup.lon}&destination=${dropoff.lat},${dropoff.lon}&departure_time=now&key=$k")
            val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 4500; readTimeout = 4500 }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            if (json.optString("status") != "OK") return null
            val route = json.getJSONArray("routes").getJSONObject(0)
            val leg = route.getJSONArray("legs").getJSONObject(0)
            val km = leg.getJSONObject("distance").getDouble("value") / 1000.0
            val sec = leg.optJSONObject("duration_in_traffic")?.getInt("value") ?: leg.getJSONObject("duration").getInt("value")
            val pts = decodePoly(route.getJSONObject("overview_polyline").getString("points"))
            OsrmRouteResult(pts, km, maxOf(2, (sec + 59) / 60), true)
        } catch (_: Exception) { null }
    }

    private fun decodePoly(encoded: String): List<GeoPoint> {
        val poly = ArrayList<GeoPoint>()
        var index = 0; var lat = 0; var lng = 0
        while (index < encoded.length) {
            var b: Int; var shift = 0; var result = 0
            do { b = encoded[index++].code - 63; result = result or (b and 0x1f shl shift); shift += 5 } while (b >= 0x20)
            lat += if (result and 1 != 0) (result shr 1).inv() else result shr 1
            shift = 0; result = 0
            do { b = encoded[index++].code - 63; result = result or (b and 0x1f shl shift); shift += 5 } while (b >= 0x20)
            lng += if (result and 1 != 0) (result shr 1).inv() else result shr 1
            poly.add(GeoPoint(lat.toDouble() / 1E5, lng.toDouble() / 1E5))
        }
        return poly
    }
}
