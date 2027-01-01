package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AirportShuttle
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VehicleCategory

/**
 * Maps each vehicle category to a bundled, offline-ready, compressed side-profile studio photo
 * (~16-28 KB each, 512x300) so cards load instantaneously even with no internet on weak 3G/4G.
 */
@DrawableRes
fun vehiclePhotoRes(category: VehicleCategory): Int = when (category) {
    VehicleCategory.MOTO -> R.drawable.img_veh_moto_side_1797844967974
    VehicleCategory.RICKSHAW -> R.drawable.img_veh_auto_side_1797844968106
    VehicleCategory.POOL_SHARE,
    VehicleCategory.ECONOMY -> R.drawable.img_veh_mini_side_1797844966535
    VehicleCategory.ECONOMY_CAR -> R.drawable.img_car_comfort_1797688161996
    VehicleCategory.AC_RIDE -> R.drawable.img_veh_ac_sedan_side_1797844969864
    VehicleCategory.COMFORT -> R.drawable.img_car_comfort_1797688161996
    VehicleCategory.CITY_TO_CITY -> R.drawable.img_veh_city_suv_side_1797844969045
    VehicleCategory.PREMIUM_COMFORT -> R.drawable.img_car_premium_1797688177609
}

fun vehicleVectorIcon(category: VehicleCategory): ImageVector = when (category) {
    VehicleCategory.MOTO -> Icons.Rounded.TwoWheeler
    VehicleCategory.RICKSHAW -> Icons.Rounded.ElectricRickshaw
    VehicleCategory.POOL_SHARE,
    VehicleCategory.ECONOMY,
    VehicleCategory.ECONOMY_CAR -> Icons.Rounded.DirectionsCar
    VehicleCategory.AC_RIDE -> Icons.Rounded.LocalTaxi
    VehicleCategory.COMFORT -> Icons.Rounded.DirectionsCar
    VehicleCategory.CITY_TO_CITY -> Icons.Rounded.Commute
    VehicleCategory.PREMIUM_COMFORT -> Icons.Rounded.AirportShuttle
}

fun vehicleCategoryBadgeIcon(category: VehicleCategory): ImageVector? = when (category) {
    VehicleCategory.AC_RIDE -> Icons.Rounded.AcUnit
    VehicleCategory.CITY_TO_CITY -> Icons.Rounded.Luggage
    else -> null
}

/**
 * Lightweight zero-bitmap vector badge used as an offline/error fallback or compact row marker.
 */
@Composable
fun VehicleCategoryIconBadge(
    category: VehicleCategory,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vehicleVectorIcon(category),
            contentDescription = stringResource(R.string.cd_vehicle_icon),
            tint = tint,
            modifier = Modifier.size(size * 0.58f)
        )
    }
}

/**
 * Displays the realistic studio side-profile photograph for each Pakistani ride-hailing category
 * (Pearl-white Suzuki Alto Mini, Red Honda CG 125 Moto, Green-Yellow Pakistani Auto Rickshaw,
 * Pearl-white Toyota Corolla Ride A/C, Silver Honda City Comfort, Metallic Emerald-Silver City-to-City
 * Highway SUV, and Black Toyota Fortuner Premium).
 *
 * Uses ContentScale.Fit on a pure white studio stage so every vehicle silhouette displays crisply
 * without cropping wheels, mirrors, or canopies.
 */
@Composable
fun VehicleIllustration(
    category: VehicleCategory,
    modifier: Modifier = Modifier,
    width: Dp = 98.dp,
    height: Dp = 58.dp,
    cornerRadius: Dp = 12.dp,
    showBorder: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit,
    stageColor: Color = Color.White,
    innerPadding: Dp = 2.dp,
    imageModifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .width(width)
        .height(height)
        .clip(shape)
        .background(stageColor)
    val styledModifier = if (showBorder) {
        baseModifier.border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), shape)
    } else {
        baseModifier
    }
    Box(
        modifier = styledModifier,
        contentAlignment = Alignment.Center
    ) {
        // Offline-safe local bundled resource (zero network dependency on weak 3G/4G)
        Image(
            painter = painterResource(id = vehiclePhotoRes(category)),
            contentDescription = "${category.nameEn} ${stringResource(R.string.cd_vehicle_icon)}",
            contentScale = contentScale,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(imageModifier)
        )
    }
}
