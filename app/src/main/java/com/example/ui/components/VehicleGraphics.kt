package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VehicleCategory

@DrawableRes
fun vehiclePhotoRes(category: VehicleCategory): Int = when (category) {
    VehicleCategory.MOTO -> R.drawable.img_bike_moto_1797688179183
    VehicleCategory.RICKSHAW -> R.drawable.img_rickshaw_1797688177556
    VehicleCategory.ECONOMY -> R.drawable.img_car_economy_1797688160640
    VehicleCategory.AC_RIDE -> R.drawable.img_car_ac_ride_1797688161587
    VehicleCategory.COMFORT -> R.drawable.img_car_comfort_1797688161996
    VehicleCategory.CITY_TO_CITY -> R.drawable.img_car_city_to_city_1797688162764
    VehicleCategory.PREMIUM_COMFORT -> R.drawable.img_car_premium_1797688177609
}

/**
 * Displays the authentic studio photograph for each Pakistani ride-hailing vehicle category
 * (White Suzuki Alto Economy, White Toyota Corolla AC Ride, Silver Honda City Comfort,
 * Deep Emerald-Silver City-to-City Sedan, Black Fortuner VIP Premium, Red Honda CG 125 Bike,
 * and Green/Yellow Sazgar CNG Auto Rickshaw).
 */
@Composable
fun VehicleIllustration(
    category: VehicleCategory,
    modifier: Modifier = Modifier,
    width: Dp = 96.dp,
    height: Dp = 64.dp,
    cornerRadius: Dp = 10.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    ) {
        Image(
            painter = painterResource(id = vehiclePhotoRes(category)),
            contentDescription = stringResource(R.string.cd_vehicle_icon),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
