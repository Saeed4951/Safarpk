package com.example.data.maps
import com.example.model.PeshawarLocation
object GoogleDirectionsHelper {
    @Volatile var apiKey: String = ""
    fun tryGoogleRoute(pickup: PeshawarLocation, dropoff: PeshawarLocation): OsrmRouteResult? = null
}
