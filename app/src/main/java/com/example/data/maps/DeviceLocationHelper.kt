package com.example.data.maps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.PakistanData
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface GpsLocationResult {
    data class Success(
        val location: PeshawarLocation,
        val cityName: String = "Peshawar"
    ) : GpsLocationResult
    data object PermissionDenied : GpsLocationResult
    data object GpsDisabled : GpsLocationResult
    data object Unavailable : GpsLocationResult
}

/**
 * Zero-dependency device GPS helper using Android LocationManager + Geocoder covering all of Pakistan.
 * Optimized for low-RAM devices and indoor 3G/4G usage with short timeouts and graceful fallbacks.
 */
object DeviceLocationHelper {
    private const val LOCATION_TIMEOUT_MS = 7_500L
    private const val MAX_LAST_KNOWN_AGE_MS = 5 * 60 * 1000L

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentPickupLocation(context: Context): GpsLocationResult {
        if (!hasLocationPermission(context)) return GpsLocationResult.PermissionDenied
        if (!isLocationEnabled(context)) return GpsLocationResult.GpsDisabled

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return GpsLocationResult.Unavailable

        val bestLastKnown = getRecentBestLastKnown(lm)
        val rawLocation = if (bestLastKnown != null && bestLastKnown.accuracy <= 65f) {
            bestLastKnown
        } else {
            withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                requestSingleFix(lm, context)
            } ?: bestLastKnown ?: getAnyLastKnown(lm)
        } ?: return GpsLocationResult.Unavailable

        val (nameEn, nameUr, landmarkEn, landmarkUr) = resolveAreaNames(
            context = context,
            lat = rawLocation.latitude,
            lon = rawLocation.longitude
        )

        val latTag = (rawLocation.latitude * 10_000.0).roundToInt()
        val lonTag = (rawLocation.longitude * 10_000.0).roundToInt()
        val nearest = findNearestHub(rawLocation.latitude, rawLocation.longitude)
        val detectedCity = PakistanData.detectCityForCoordinates(rawLocation.latitude, rawLocation.longitude)

        return GpsLocationResult.Success(
            location = PeshawarLocation(
                id = "gps_${latTag}_${lonTag}",
                nameEn = nameEn.take(64),
                nameUr = nameUr.take(64),
                mapX = nearest.mapX,
                mapY = nearest.mapY,
                landmarkEn = landmarkEn.take(64),
                landmarkUr = landmarkUr.take(64),
                lat = rawLocation.latitude,
                lon = rawLocation.longitude
            ),
            cityName = detectedCity
        )
    }

    @SuppressLint("MissingPermission")
    private fun getRecentBestLastKnown(lm: LocationManager): Location? {
        val now = System.currentTimeMillis()
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.filter { loc ->
            now - loc.time <= MAX_LAST_KNOWN_AGE_MS
        }.minByOrNull { it.accuracy }
    }

    @SuppressLint("MissingPermission")
    private fun getAnyLastKnown(lm: LocationManager): Location? {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(lm: LocationManager, context: Context): Location? {
        val preferredProvider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return null
        }

        return suspendCancellableCoroutine { cont ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    lm.getCurrentLocation(
                        preferredProvider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        runCatching { lm.removeUpdates(this) }
                        if (cont.isActive) cont.resume(location)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
                runCatching {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(preferredProvider, listener, Looper.getMainLooper())
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    private data class AreaLabel(
        val nameEn: String,
        val nameUr: String,
        val landmarkEn: String,
        val landmarkUr: String
    )

    private suspend fun resolveAreaNames(
        context: Context,
        lat: Double,
        lon: Double
    ): AreaLabel {
        val nearest = findNearestHub(lat, lon)
        val nearestCity = PakistanData.findNearestCityHub(lat, lon)
        val geocoded = reverseGeocodeAddress(context, lat, lon)
        if (geocoded != null) {
            val streetOrArea = listOfNotNull(
                geocoded.thoroughfare?.takeIf { it.isNotBlank() && !it.contains("+") },
                geocoded.subLocality?.takeIf { it.isNotBlank() },
                geocoded.featureName?.takeIf { it.isNotBlank() && !it.contains("+") && it.length > 3 }
            ).firstOrNull()
            val city = geocoded.locality?.takeIf { it.isNotBlank() }
                ?: geocoded.subAdminArea?.takeIf { it.isNotBlank() }
                ?: nearestCity.nameEn
            if (streetOrArea != null) {
                val shortLabel = "$streetOrArea, $city".take(58)
                return AreaLabel(
                    nameEn = shortLabel,
                    nameUr = shortLabel,
                    landmarkEn = "Live GPS • $city",
                    landmarkUr = "لائیو جی پی ایس • $city"
                )
            }
        }
        return AreaLabel(
            nameEn = "Near ${nearest.nameEn}",
            nameUr = "${nearest.nameUr} کے قریب",
            landmarkEn = "Live GPS • ${nearestCity.nameEn}",
            landmarkUr = "لائیو جی پی ایس • ${nearestCity.nameUr}"
        )
    }

    private suspend fun reverseGeocodeAddress(
        context: Context,
        lat: Double,
        lon: Double
    ): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.ENGLISH)
        return withTimeoutOrNull(3_000L) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lon, 1) { addresses ->
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                    }.getOrNull()
                }
            }
        }
    }

    private fun findNearestHub(lat: Double, lon: Double): PeshawarLocation {
        val allLandmarks = PeshawarData.intracityLocations + PakistanData.majorCityHubs.flatMap { it.landmarks }
        return allLandmarks.minByOrNull { hub ->
            haversineKm(lat, lon, hub.lat, hub.lon)
        } ?: PeshawarData.intracityLocations.first()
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

    fun isGpsLocation(loc: PeshawarLocation): Boolean = loc.id.startsWith("gps_")
}
