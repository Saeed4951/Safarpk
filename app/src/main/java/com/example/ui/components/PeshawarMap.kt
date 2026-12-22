package com.example.ui.components

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.maps.DeviceLocationHelper
import com.example.data.maps.OsrmRouteResult
import com.example.data.maps.OsrmRoutingClient
import com.example.model.PakistanData
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import com.example.model.VehicleCategory
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import com.example.ui.theme.SafarSky
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File

/**
 * Real interactive OpenStreetMap centered on Peshawar, Pakistan with live OSRM road routing,
 * exact kilometer (km) calculation, dark-mode tile inversion, and tappable location markers.
 * Uses zero API keys and private internal cache storage (no storage permissions required).
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun PeshawarInteractiveMap(
    pickup: PeshawarLocation,
    dropoff: PeshawarLocation,
    isUrdu: Boolean,
    isSearchingDrivers: Boolean,
    selectedCategory: VehicleCategory,
    routeResult: OsrmRouteResult?,
    isLoadingRoute: Boolean,
    onlineDriversCount: Int = 0,
    onLocationTap: (PeshawarLocation) -> Unit,
    modifier: Modifier = Modifier,
    fullBleedMode: Boolean = false,
    centerPickupPinMode: Boolean = false,
    recenterSignal: Int = 0,
    isSuspended: Boolean = false,
    activeRideStatus: String? = null,
    liveDriverLat: Double? = null,
    liveDriverLng: Double? = null,
    onUserPanCenterChanged: ((Double, Double) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val mapCd = stringResource(R.string.cd_peshawar_map)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f

    // Initialize osmdroid once with tight cache limits tuned for low-RAM Android devices
    remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true || (am?.memoryClass ?: 256) <= 256
        val osmdroidBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val osmdroidTiles = File(osmdroidBase, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            userAgentValue = "SafarPK/1.0"
            osmdroidBasePath = osmdroidBase
            osmdroidTileCache = osmdroidTiles
            tileFileSystemCacheMaxBytes = if (isLowRam) 8L * 1024L * 1024L else 16L * 1024L * 1024L
            tileDownloadThreads = if (isLowRam) 1.toShort() else 2.toShort()
            cacheMapTileCount = if (isLowRam) 4.toShort() else 8.toShort()
        }
        true
    }

    val activeRoute = routeResult ?: remember(pickup.id, dropoff.id, pickup.lat, pickup.lon, dropoff.lat, dropoff.lon) {
        OsrmRoutingClient.estimateFallbackRoute(pickup, dropoff)
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var isUserDragging by remember { mutableStateOf(false) }

    val pickupDrawable = remember(context) {
        createPinDrawable(context, SafarEmerald.toArgb(), android.graphics.Color.WHITE, 14f, 4f)
    }
    val gpsPickupDrawable = remember(context) {
        createGpsBlueDotDrawable(context, SafarSky.toArgb())
    }
    val dropoffDrawable = remember(context) {
        createPinDrawable(context, SafarRed.toArgb(), android.graphics.Color.WHITE, 14f, 4f)
    }
    val hubDrawableLight = remember(context) {
        createPinDrawable(context, android.graphics.Color.WHITE, SafarEmerald.toArgb(), 7f, 2.5f)
    }
    val hubDrawableDark = remember(context) {
        createPinDrawable(context, android.graphics.Color.WHITE, SafarLime.toArgb(), 7f, 2.5f)
    }
    val hubDrawable = if (isDark) hubDrawableDark else hubDrawableLight
    val vehicleDrawables = remember(context) {
        listOf(VehicleCategory.ECONOMY, VehicleCategory.RICKSHAW, VehicleCategory.MOTO)
            .associateWith { category ->
                createVehicleDrawable(context, category, SafarLime.toArgb(), SafarEmerald.toArgb())
            }
    }
    val mapVehicleCategory = when (selectedCategory.canonicalPrimary()) {
        VehicleCategory.RICKSHAW -> VehicleCategory.RICKSHAW
        VehicleCategory.MOTO -> VehicleCategory.MOTO
        else -> VehicleCategory.ECONOMY
    }
    val vehicleDrawable = vehicleDrawables.getValue(mapVehicleCategory)

    val showMovingDriver = activeRideStatus != null &&
        activeRideStatus in setOf("ACCEPTED", "ARRIVED", "IN_PROGRESS") &&
        liveDriverLat != null && liveDriverLng != null
    var displayedDriverLat by remember { mutableStateOf(liveDriverLat ?: pickup.lat) }
    var displayedDriverLng by remember { mutableStateOf(liveDriverLng ?: pickup.lon) }
    var liveDriverMarker by remember { mutableStateOf<Marker?>(null) }

    LaunchedEffect(liveDriverLat, liveDriverLng, activeRideStatus) {
        val targetLat = liveDriverLat ?: return@LaunchedEffect
        val targetLng = liveDriverLng ?: return@LaunchedEffect
        val startLat = displayedDriverLat
        val startLng = displayedDriverLng
        repeat(20) { index ->
            val fraction = (index + 1) / 20.0
            displayedDriverLat = startLat + (targetLat - startLat) * fraction
            displayedDriverLng = startLng + (targetLng - startLng) * fraction
            delay(50L)
        }
    }

    LaunchedEffect(displayedDriverLat, displayedDriverLng, liveDriverMarker) {
        liveDriverMarker?.let { marker ->
            marker.position = GeoPoint(displayedDriverLat, displayedDriverLng)
            val target = if (activeRideStatus == "IN_PROGRESS") dropoff else pickup
            marker.rotation = bearingDegrees(
                displayedDriverLat,
                displayedDriverLng,
                target.lat,
                target.lon
            )
        }
        mapViewRef?.invalidate()
    }

    // Recycle all custom pin Bitmaps cleanly only when composable leaves memory
    DisposableEffect(Unit) {
        onDispose {
            cleanupMapView(mapViewRef)
            mapViewRef = null
            listOf(
                pickupDrawable,
                gpsPickupDrawable,
                dropoffDrawable,
                hubDrawableLight,
                hubDrawableDark
            ).plus(vehicleDrawables.values).forEach { d ->
                (d as? BitmapDrawable)?.bitmap?.takeIf { !it.isRecycled }?.recycle()
            }
        }
    }

    // Pause/resume tile downloads & redraws when full-screen modal covers the map
    LaunchedEffect(isSuspended, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        if (isSuspended) map.onPause() else map.onResume()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!isSuspended) mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cleanupMapView(mapViewRef)
            mapViewRef = null
        }
    }

    fun fitRouteBounds(map: MapView, points: List<GeoPoint>) {
        if (points.size == 1) {
            map.controller.animateTo(points.first(), 14.5, 450L)
            return
        }
        var minLat = Double.MAX_VALUE
        var maxLat = -Double.MAX_VALUE
        var minLon = Double.MAX_VALUE
        var maxLon = -Double.MAX_VALUE
        points.forEach { p ->
            if (p.latitude < minLat) minLat = p.latitude
            if (p.latitude > maxLat) maxLat = p.latitude
            if (p.longitude < minLon) minLon = p.longitude
            if (p.longitude > maxLon) maxLon = p.longitude
        }
        val latPad = ((maxLat - minLat) * 0.25).coerceAtLeast(0.006)
        val lonPad = ((maxLon - minLon) * 0.22).coerceAtLeast(0.008)
        val box = BoundingBox(
            maxLat + latPad,
            maxLon + lonPad,
            minLat - latPad,
            minLon - lonPad
        )
        map.post {
            runCatching { map.zoomToBoundingBox(box, true, if (fullBleedMode) 110 else 64) }
        }
    }

    LaunchedEffect(activeRoute.points, mapViewRef, centerPickupPinMode, pickup.lat, pickup.lon) {
        val map = mapViewRef ?: return@LaunchedEffect
        delay(220L) // Debounce map camera animation on weak 3G / rapid taps
        if (centerPickupPinMode && !isUserDragging) {
            map.controller.animateTo(GeoPoint(pickup.lat, pickup.lon), 14.6, 380L)
        } else if (!centerPickupPinMode) {
            fitRouteBounds(map, activeRoute.points)
        }
    }

    LaunchedEffect(recenterSignal) {
        if (recenterSignal > 0) {
            val map = mapViewRef ?: return@LaunchedEffect
            if (centerPickupPinMode) {
                map.controller.animateTo(GeoPoint(pickup.lat, pickup.lon), 15.0, 400L)
            } else {
                fitRouteBounds(map, activeRoute.points)
            }
        }
    }

    val containerModifier = if (fullBleedMode) {
        modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0E1412) else Color(0xFFEAF3EC))
            .semantics { contentDescription = mapCd }
    } else {
        modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (isDark) Color(0xFF102016) else Color(0xFFEAF3EC))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .semantics { contentDescription = mapCd }
    }

    Box(modifier = containerModifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(
                        XYTileSource(
                            "OpenStreetMap",
                            0,
                            19,
                            256,
                            ".png",
                            arrayOf("https://tile.openstreetmap.org/")
                        )
                    )
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    minZoomLevel = 5.5
                    maxZoomLevel = 18.5
                    controller.setZoom(if (centerPickupPinMode) 14.0 else 13.0)
                    controller.setCenter(GeoPoint(pickup.lat, pickup.lon))
                    // Allow smooth map panning inside scrollable parents
                    setOnTouchListener { v, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                isUserDragging = true
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                v.parent?.requestDisallowInterceptTouchEvent(false)
                                if (centerPickupPinMode && onUserPanCenterChanged != null) {
                                    val c = mapCenter
                                    onUserPanCenterChanged(c.latitude, c.longitude)
                                }
                                isUserDragging = false
                            }
                        }
                        false
                    }
                    mapViewRef = this
                }
            },
            onRelease = { map ->
                cleanupMapView(map)
                if (mapViewRef === map) mapViewRef = null
            },
            update = { map ->
                if (isSuspended) return@AndroidView

                // Dark mode tile inversion (only apply when changed)
                val themeTag = if (isDark) "dark" else "light"
                val overlaySignature = "$themeTag|${pickup.id}|${pickup.lat}|${pickup.lon}|" +
                    "${dropoff.id}|${dropoff.lat}|${dropoff.lon}|${activeRoute.points.hashCode()}|" +
                    "${activeRoute.isLiveRoadRoute}|${activeRoute.selectedRouteIndex}|${activeRoute.routeOptions.size}|" +
                    "$onlineDriversCount|$isUrdu|${selectedCategory.id}|" +
                    "${activeRideStatus.orEmpty()}|$showMovingDriver"
                if (map.tag == overlaySignature) return@AndroidView
                map.tag = overlaySignature

                map.overlayManager.tilesOverlay.setColorFilter(
                    if (isDark) TilesOverlay.INVERT_COLORS else null
                )

                map.overlays.clear()
                liveDriverMarker = null

                activeRoute.routeOptions.forEachIndexed { index, option ->
                    if (index != activeRoute.selectedRouteIndex && option.points.size >= 2) {
                        map.overlays.add(
                            Polyline(map).apply {
                                setPoints(option.points)
                                outlinePaint.color = (if (isDark) Color(0xFFB8C5BC) else Color(0xFF718078))
                                    .copy(alpha = 0.62f)
                                    .toArgb()
                                outlinePaint.strokeWidth = 7f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                            }
                        )
                    }
                }

                // Route road glow + crisp polyline
                if (activeRoute.points.size >= 2) {
                    val glow = Polyline(map).apply {
                        setPoints(activeRoute.points)
                        outlinePaint.color = (if (isDark) SafarLime else SafarEmerald).copy(alpha = 0.30f).toArgb()
                        outlinePaint.strokeWidth = 22f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    val line = Polyline(map).apply {
                        setPoints(activeRoute.points)
                        outlinePaint.color = (if (isDark) SafarLime else SafarEmeraldVibrant).toArgb()
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    map.overlays.add(glow)
                    map.overlays.add(line)
                }

                // Show real verified online driver indicators only (zero fake dots when none online)
                val visibleDots = if (activeRideStatus == null || activeRideStatus == "OPEN") {
                    onlineDriversCount.coerceIn(0, 3)
                } else {
                    0
                }
                if (visibleDots > 0) {
                    val nearbyOffsets = listOf(
                        0.0045 to -0.0050,
                        -0.0038 to 0.0062,
                        0.0022 to 0.0085
                    ).take(visibleDots)
                    nearbyOffsets.forEachIndexed { idx, (dLat, dLon) ->
                        val marker = Marker(map).apply {
                            val driverLat = pickup.lat + dLat
                            val driverLon = pickup.lon + dLon
                            position = GeoPoint(driverLat, driverLon)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = vehicleDrawable
                            rotation = bearingDegrees(driverLat, driverLon, pickup.lat, pickup.lon)
                            title = if (isUrdu) "آن لائن ڈرائیور #${idx + 1}" else "Online ${selectedCategory.nameEn} #${idx + 1}"
                        }
                        map.overlays.add(marker)
                    }
                }

                // Render the live assigned-driver position and point the vehicle toward the route target.
                if (showMovingDriver) {
                    val target = if (activeRideStatus == "IN_PROGRESS") dropoff else pickup
                    val driverMarker = Marker(map).apply {
                        position = GeoPoint(displayedDriverLat, displayedDriverLng)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = vehicleDrawable
                        rotation = bearingDegrees(
                            displayedDriverLat,
                            displayedDriverLng,
                            target.lat,
                            target.lon
                        )
                        title = if (isUrdu) {
                            if (activeRideStatus == "ARRIVED") "ڈرائیور پہنچ گیا ہے" else "ڈرائیور راستے میں ہے"
                        } else {
                            if (activeRideStatus == "ARRIVED") "Driver has arrived" else "Driver on the way"
                        }
                    }
                    map.overlays.add(driverMarker)
                    liveDriverMarker = driverMarker
                }

                // Interactive landmark pins for the active Pakistani city
                val activeCity = PakistanData.detectCityForCoordinates(pickup.lat, pickup.lon)
                val cityLandmarks = PakistanData.landmarksForCity(activeCity)
                val hubIds = cityLandmarks.map { it.id }.toSet()
                cityLandmarks.forEach { loc ->
                    val isPickup = loc.id == pickup.id
                    val isDropoff = loc.id == dropoff.id
                    val marker = Marker(map).apply {
                        position = GeoPoint(loc.lat, loc.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = when {
                            isPickup -> pickupDrawable
                            isDropoff -> dropoffDrawable
                            else -> hubDrawable
                        }
                        title = if (isUrdu) loc.nameUr else loc.nameEn
                        snippet = if (isUrdu) loc.landmarkUr else loc.landmarkEn
                        setOnMarkerClickListener { _, _ ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLocationTap(loc)
                            true
                        }
                    }
                    map.overlays.add(marker)
                }

                // Live GPS pickup pin (rendered on top when user selects current GPS location)
                if (DeviceLocationHelper.isGpsLocation(pickup) || pickup.id !in hubIds) {
                    val gpsMarker = Marker(map).apply {
                        position = GeoPoint(pickup.lat, pickup.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = gpsPickupDrawable
                        title = if (isUrdu) "آپ کی موجودہ جگہ (${pickup.nameUr})" else "You are here (${pickup.nameEn})"
                        snippet = if (isUrdu) pickup.landmarkUr else pickup.landmarkEn
                    }
                    map.overlays.add(gpsMarker)
                }
                if ((DeviceLocationHelper.isGpsLocation(dropoff) || dropoff.id !in hubIds) && dropoff.id != pickup.id) {
                    val gpsDropMarker = Marker(map).apply {
                        position = GeoPoint(dropoff.lat, dropoff.lon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = dropoffDrawable
                        title = if (isUrdu) dropoff.nameUr else dropoff.nameEn
                        snippet = if (isUrdu) dropoff.landmarkUr else dropoff.landmarkEn
                    }
                    map.overlays.add(gpsDropMarker)
                }

                map.invalidate()
            }
        )

        // Hide built-in floating chrome when the sleek full-bleed booking home overlays its own
        if (!fullBleedMode) {
            // Top floating badges: Live OSM status + exact km/duration
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SafarEmerald.copy(alpha = 0.92f),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isLoadingRoute) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(10.dp),
                                color = SafarLime,
                                strokeWidth = 1.5.dp
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (activeRoute.isLiveRoadRoute) SafarLime else Color(0xFFFFC107))
                            )
                        }
                        Text(
                            text = when {
                                isSearchingDrivers -> if (isUrdu) "ڈرائیور تلاش جاری..." else "Finding drivers..."
                                activeRoute.isLiveRoadRoute -> if (isUrdu) "اوپن اسٹریٹ میپ لائیو" else "OSM Road Route"
                                else -> if (isUrdu) "پشاور نقشہ" else "Peshawar Map"
                            },
                            color = SafarLime,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = SafarLime,
                    shadowElevation = 3.dp
                ) {
                    val distText = "${activeRoute.distanceKm}"
                    val minText = "${activeRoute.durationMinutes}"
                    Text(
                        text = if (isUrdu) "$distText کلومیٹر • $minText منٹ" else "$distText km • $minText min",
                        color = SafarLimeInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Bottom-right recenter button (48.dp accessible target)
            SmallFloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    mapViewRef?.let { fitRouteBounds(it, activeRoute.points) }
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .testTag("map_recenter_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = if (isUrdu) "نقشہ دوبارہ مرکز میں لائیں" else "Recenter map on route",
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Attribution required by OpenStreetMap usage policy
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = if (fullBleedMode) 30.dp else 8.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
        ) {
            Text(
                text = "© OpenStreetMap contributors",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

private fun cleanupMapView(map: MapView?) {
    if (map == null) return
    runCatching {
        map.tag = null
        map.setOnTouchListener(null)
        map.controller.stopAnimation(false)
        map.controller.stopPanning()
        map.overlays.forEach { overlay ->
            if (overlay is Marker) {
                overlay.setOnMarkerClickListener(null)
                overlay.closeInfoWindow()
            }
        }
        map.overlays.clear()
        map.removeAllViews()
        map.onPause()
        map.tileProvider?.clearTileCache()
        map.onDetach()
    }
}

private fun bearingDegrees(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Float {
    val startLat = Math.toRadians(fromLat)
    val endLat = Math.toRadians(toLat)
    val deltaLon = Math.toRadians(toLon - fromLon)
    val y = kotlin.math.sin(deltaLon) * kotlin.math.cos(endLat)
    val x = kotlin.math.cos(startLat) * kotlin.math.sin(endLat) -
        kotlin.math.sin(startLat) * kotlin.math.cos(endLat) * kotlin.math.cos(deltaLon)
    return ((Math.toDegrees(kotlin.math.atan2(y, x)) + 360.0) % 360.0).toFloat()
}

private fun createVehicleDrawable(
    context: Context,
    category: VehicleCategory,
    bodyColor: Int,
    detailColor: Int
): Drawable {
    val density = context.resources.displayMetrics.density
    val width = (36f * density).toInt().coerceAtLeast(36)
    val height = (48f * density).toInt().coerceAtLeast(48)
    val scale = density
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.save()
    canvas.scale(scale, scale)

    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bodyColor
        style = Paint.Style.FILL
    }
    val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = detailColor
        style = Paint.Style.FILL
    }
    val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.DKGRAY
        style = Paint.Style.FILL
    }
    when (category) {
        VehicleCategory.MOTO -> {
            canvas.drawCircle(18f, 9f, 4f, wheelPaint)
            canvas.drawCircle(18f, 38f, 4f, wheelPaint)
            val bikeFrame = Path().apply {
                moveTo(18f, 9f)
                lineTo(11f, 23f)
                lineTo(25f, 23f)
                lineTo(18f, 38f)
                moveTo(11f, 23f)
                lineTo(8f, 17f)
                moveTo(25f, 23f)
                lineTo(29f, 17f)
            }
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bodyColor
                style = Paint.Style.STROKE
                strokeWidth = 4f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(bikeFrame, framePaint)
            canvas.drawPath(bikeFrame, outlinePaint.apply { strokeWidth = 1.5f })
            canvas.drawCircle(18f, 16f, 2.5f, detailPaint)
        }
        VehicleCategory.RICKSHAW -> {
            val bodyPath = Path().apply {
                moveTo(18f, 4f)
                lineTo(28f, 11f)
                lineTo(31f, 33f)
                quadTo(31f, 39f, 25f, 39f)
                lineTo(11f, 39f)
                quadTo(5f, 39f, 5f, 33f)
                lineTo(8f, 11f)
                close()
            }
            canvas.drawPath(bodyPath, bodyPaint)
            canvas.drawPath(bodyPath, outlinePaint)
            canvas.drawRoundRect(RectF(10f, 12f, 26f, 24f), 4f, 4f, detailPaint)
            canvas.drawRoundRect(RectF(12f, 27f, 24f, 34f), 2f, 2f, detailPaint)
            canvas.drawCircle(18f, 4f, 2f, outlinePaint.apply { style = Paint.Style.FILL })
            canvas.drawRoundRect(RectF(3f, 18f, 7f, 26f), 1.5f, 1.5f, wheelPaint)
            canvas.drawRoundRect(RectF(29f, 18f, 33f, 26f), 1.5f, 1.5f, wheelPaint)
            canvas.drawCircle(18f, 41f, 3.5f, wheelPaint)
        }
        else -> {
            val bodyPath = Path().apply {
                moveTo(18f, 3f)
                lineTo(29f, 11f)
                lineTo(29f, 35f)
                quadTo(29f, 42f, 22f, 42f)
                lineTo(14f, 42f)
                quadTo(7f, 42f, 7f, 35f)
                lineTo(7f, 11f)
                close()
            }
            canvas.drawPath(bodyPath, bodyPaint)
            canvas.drawPath(bodyPath, outlinePaint)
            canvas.drawRoundRect(RectF(11f, 13f, 25f, 22f), 3f, 3f, detailPaint)
            canvas.drawRoundRect(RectF(11f, 26f, 25f, 33f), 2f, 2f, detailPaint)
            canvas.drawCircle(12f, 9f, 1.5f, outlinePaint.apply { style = Paint.Style.FILL })
            canvas.drawCircle(24f, 9f, 1.5f, outlinePaint)
            canvas.drawRoundRect(RectF(4f, 15f, 8f, 22f), 1.5f, 1.5f, wheelPaint)
            canvas.drawRoundRect(RectF(28f, 15f, 32f, 22f), 1.5f, 1.5f, wheelPaint)
            canvas.drawRoundRect(RectF(4f, 30f, 8f, 37f), 1.5f, 1.5f, wheelPaint)
            canvas.drawRoundRect(RectF(28f, 30f, 32f, 37f), 1.5f, 1.5f, wheelPaint)
        }
    }

    canvas.restore()
    return BitmapDrawable(context.resources, bitmap)
}

private fun createPinDrawable(
    context: Context,
    fillColor: Int,
    strokeColor: Int,
    radiusDp: Float,
    strokeDp: Float
): Drawable {
    val density = context.resources.displayMetrics.density
    val r = radiusDp * density
    val s = strokeDp * density
    val size = ((r + s) * 2).toInt().coerceAtLeast(16)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 0, 0, 0)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy + 1.5f * density, r + s * 0.5f, shadowPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, r, fillPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = s
    }
    canvas.drawCircle(cx, cy, r, strokePaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createGpsBlueDotDrawable(
    context: Context,
    blueColor: Int
): Drawable {
    val density = context.resources.displayMetrics.density
    val haloR = 20f * density
    val dotR = 9f * density
    val strokeW = 3.2f * density
    val size = (haloR * 2.1f).toInt().coerceAtLeast(36)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    // Soft translucent accuracy halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(62, android.graphics.Color.red(blueColor), android.graphics.Color.green(blueColor), android.graphics.Color.blue(blueColor))
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, haloR, haloPaint)

    val haloBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(120, android.graphics.Color.red(blueColor), android.graphics.Color.green(blueColor), android.graphics.Color.blue(blueColor))
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    canvas.drawCircle(cx, cy, haloR, haloBorderPaint)

    // Crisp white-bordered blue GPS dot
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = blueColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, dotR, dotPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = strokeW
    }
    canvas.drawCircle(cx, cy, dotR, borderPaint)

    return BitmapDrawable(context.resources, bitmap)
}
