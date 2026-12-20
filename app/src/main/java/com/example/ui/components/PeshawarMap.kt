package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import com.example.model.VehicleCategory
import com.example.ui.theme.MapLand
import com.example.ui.theme.MapPark
import com.example.ui.theme.MapRoadHighway
import com.example.ui.theme.MapRoadMajor
import com.example.ui.theme.MapRoadMinor
import com.example.ui.theme.MapWater
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import kotlin.math.roundToInt

/**
 * Interactive Peshawar Vector Map optimized for low-RAM devices and 3G/4G networks.
 * Automatically adapts between bright daylight mode and sleek night mode.
 */
@Composable
fun PeshawarInteractiveMap(
    pickup: PeshawarLocation,
    dropoff: PeshawarLocation,
    isUrdu: Boolean,
    isSearchingDrivers: Boolean,
    selectedCategory: VehicleCategory,
    onLocationTap: (PeshawarLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapCd = stringResource(R.string.cd_peshawar_map)
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f

    val landColor = if (isDark) Color(0xFF102016) else MapLand
    val parkColor = if (isDark) Color(0xFF183624) else MapPark
    val waterColor = if (isDark) Color(0xFF17364A) else MapWater
    val minorRoadColor = if (isDark) Color(0xFF1D3125) else MapRoadMinor
    val majorRoadColor = if (isDark) Color(0xFF2B4334) else MapRoadMajor
    val highwayColor = if (isDark) Color(0xFF3E4B22) else MapRoadHighway
    val routeGlowColor = if (isDark) SafarLime.copy(alpha = 0.24f) else SafarEmerald.copy(alpha = 0.22f)
    val routeLineColor = if (isDark) SafarLime else SafarEmeraldVibrant

    val infinite = rememberInfiniteTransition(label = "map_pulse")
    val pulseProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )
    val dashPhase by infinite.animateFloat(
        initialValue = 60f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dash_phase"
    )
    val carDrift by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "car_drift"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(236.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(landColor)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .semantics { contentDescription = mapCd }
    ) {
        val mapWidthPx = constraints.maxWidth.toFloat()
        val mapHeightPx = constraints.maxHeight.toFloat()

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Green parks (Bagh-e-Naran, Garrison Park, Tatara)
            drawCircle(parkColor, radius = h * 0.24f, center = Offset(w * 0.12f, h * 0.56f))
            drawCircle(parkColor, radius = h * 0.16f, center = Offset(w * 0.72f, h * 0.62f))
            drawCircle(parkColor, radius = h * 0.12f, center = Offset(w * 0.42f, h * 0.36f))

            // Canal / Warsak stream accent
            val stream = Path().apply {
                moveTo(0f, h * 0.16f)
                cubicTo(w * 0.30f, h * 0.24f, w * 0.55f, h * 0.08f, w, h * 0.19f)
            }
            drawPath(stream, color = waterColor, style = Stroke(width = 14f, cap = StrokeCap.Round))

            // Minor grid streets
            for (i in 1..7) {
                val x = w * (i / 8f)
                drawLine(minorRoadColor, Offset(x, 0f), Offset(x, h), strokeWidth = 3f)
            }
            for (j in 1..5) {
                val y = h * (j / 6f)
                drawLine(minorRoadColor, Offset(0f, y), Offset(w, y), strokeWidth = 3f)
            }

            // Ring Road & M-1 Highway
            val ringRoad = Path().apply {
                moveTo(w * 0.05f, h * 0.85f)
                quadraticTo(w * 0.48f, h * 0.94f, w * 0.86f, h * 0.64f)
                quadraticTo(w * 0.96f, h * 0.44f, w * 0.82f, h * 0.14f)
            }
            drawPath(ringRoad, color = highwayColor, style = Stroke(width = 18f, cap = StrokeCap.Round))

            // Major Arterial: Jamrud Road -> University Road -> Saddar -> GT Road
            val mainArtery = Path().apply {
                moveTo(w * 0.04f, h * 0.52f)
                cubicTo(w * 0.28f, h * 0.30f, w * 0.54f, h * 0.60f, w * 0.96f, h * 0.40f)
            }
            drawPath(mainArtery, color = majorRoadColor, style = Stroke(width = 22f, cap = StrokeCap.Round))

            // Secondary arterial: Hayatabad <-> Karkhano & Airport
            drawLine(majorRoadColor, Offset(w * 0.14f, h * 0.72f), Offset(w * 0.22f, h * 0.28f), strokeWidth = 14f, cap = StrokeCap.Round)
            drawLine(majorRoadColor, Offset(w * 0.68f, h * 0.54f), Offset(w * 0.64f, h * 0.80f), strokeWidth = 14f, cap = StrokeCap.Round)

            // Active Route Polyline (animated flowing dashed route)
            val p1 = Offset(w * pickup.mapX, h * pickup.mapY)
            val p2 = Offset(w * dropoff.mapX, h * dropoff.mapY)
            val ctrl = Offset((p1.x + p2.x) / 2f, ((p1.y + p2.y) / 2f) - h * 0.16f)
            val routePath = Path().apply {
                moveTo(p1.x, p1.y)
                quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
            }
            drawPath(
                routePath,
                color = routeGlowColor,
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )
            drawPath(
                routePath,
                color = routeLineColor,
                style = Stroke(
                    width = 7f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), dashPhase)
                )
            )

            // Pulsing radar when searching for drivers
            if (isSearchingDrivers) {
                drawCircle(
                    color = routeLineColor.copy(alpha = (1f - pulseProgress) * 0.48f),
                    radius = 22f + pulseProgress * (w * 0.24f),
                    center = p1
                )
                drawCircle(
                    color = routeLineColor.copy(alpha = (1f - pulseProgress) * 0.22f),
                    radius = 12f + pulseProgress * (w * 0.14f),
                    center = p1
                )
            }
        }

        // Animated nearby vehicles moving softly around Peshawar
        val nearbyCoords = listOf(
            Pair(0.28f + carDrift * 0.03f, 0.48f),
            Pair(0.56f - carDrift * 0.025f, 0.40f + carDrift * 0.02f),
            Pair(0.41f + carDrift * 0.02f, 0.68f - carDrift * 0.015f)
        )
        nearbyCoords.forEach { (nx, ny) ->
            Surface(
                modifier = Modifier.offset {
                    IntOffset(
                        (nx * mapWidthPx).roundToInt() - 34,
                        (ny * mapHeightPx).roundToInt() - 22
                    )
                },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 3.dp
            ) {
                VehicleIllustration(
                    category = selectedCategory,
                    width = 40.dp,
                    height = 24.dp,
                    cornerRadius = 6.dp,
                    modifier = Modifier.padding(2.dp)
                )
            }
        }

        // Tappable Peshawar Landmark Pins (48.dp touch target for easy thumb access)
        PeshawarData.intracityLocations.forEach { loc ->
            val isPickup = loc.id == pickup.id
            val isDropoff = loc.id == dropoff.id
            val px = (loc.mapX * mapWidthPx).roundToInt()
            val py = (loc.mapY * mapHeightPx).roundToInt()

            if (isPickup || isDropoff) {
                Column(
                    modifier = Modifier
                        .offset { IntOffset(px - 62, py - 62) }
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLocationTap(loc)
                        }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isPickup) SafarEmerald else SafarRed,
                        shadowElevation = 3.dp
                    ) {
                        Text(
                            text = if (isUrdu) loc.nameUr else loc.nameEn.substringBefore(" "),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isPickup) Icons.Rounded.MyLocation else Icons.Rounded.Place,
                        contentDescription = loc.nameEn,
                        tint = if (isPickup) {
                            if (isDark) SafarLime else SafarEmerald
                        } else SafarRed,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                // Clickable landmark dot with full 48.dp accessible hit target
                Box(
                    modifier = Modifier
                        .offset { IntOffset(px - 48, py - 48) }
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLocationTap(loc)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFFECF4EE) else Color.White)
                            .border(2.dp, if (isDark) SafarLime else SafarEmerald.copy(alpha = 0.7f), CircleShape)
                    )
                }
            }
        }

        // Top overlay badge: Peshawar Live Map + distance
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
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(SafarLime)
                    )
                    Text(
                        text = if (isUrdu) "پشاور لائیو نقشہ" else "Peshawar Live Map",
                        color = SafarLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val dist = PeshawarData.distanceBetween(pickup, dropoff)
            Surface(
                shape = RoundedCornerShape(50),
                color = SafarLime,
                shadowElevation = 2.dp
            ) {
                Text(
                    text = if (isUrdu) "$dist کلومیٹر" else "$dist km",
                    color = SafarLimeInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
