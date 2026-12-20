package com.example

import com.example.model.PeshawarData
import com.example.model.VehicleCategory
import com.example.ui.BookingDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafarLogicTest {

    @Test
    fun vehicleCategories_followExactRequestedOrder() {
        val order = VehicleCategory.entries.map { it }
        assertEquals(
            listOf(
                VehicleCategory.ECONOMY,
                VehicleCategory.COMFORT,
                VehicleCategory.CITY_TO_CITY,
                VehicleCategory.MOTO,
                VehicleCategory.RICKSHAW,
                VehicleCategory.AC_RIDE,
                VehicleCategory.PREMIUM_COMFORT
            ),
            order
        )
    }

    @Test
    fun bookingDraft_appliesSafar10PromoProperly() {
        val draft = BookingDraft(
            selectedCategory = VehicleCategory.ECONOMY,
            offeredFarePkr = 400,
            promoCode = "SAFAR10"
        )
        assertEquals(40, draft.effectiveDiscountPkr)
        assertEquals(360, draft.finalOfferPkr)
    }

    @Test
    fun bookingDraft_appliesPew50PromoAndEnforcesMinFare() {
        val normal = BookingDraft(offeredFarePkr = 300, promoCode = "PEW50")
        assertEquals(50, normal.effectiveDiscountPkr)
        assertEquals(250, normal.finalOfferPkr)

        val low = BookingDraft(isCityToCity = false, offeredFarePkr = 70, promoCode = "PEW50")
        assertEquals(20, low.effectiveDiscountPkr)
        assertEquals(50, low.finalOfferPkr)
    }

    @Test
    fun estimateFare_cityToCityRoundsToNearest100() {
        val fare = VehicleCategory.CITY_TO_CITY.estimateFare(185.0)
        assertEquals(0, fare % 100)
        assertTrue(fare >= VehicleCategory.CITY_TO_CITY.baseFarePkr)
    }

    @Test
    fun distanceBetween_sameLocationReturnsDefaultPositive() {
        val loc = PeshawarData.intracityLocations[0]
        assertEquals(2.5, PeshawarData.distanceBetween(loc, loc), 0.001)
    }

    @Test
    fun intercityRoutes_coverAllRequestedRegionsAndCities() {
        val routes = PeshawarData.cityToCityRoutes
        assertTrue(routes.all { it.distanceKm > 0.0 })
        val allCities = routes.flatMap { listOf(it.fromEn, it.toEn) }.toSet()
        listOf(
            "Peshawar",
            "Mardan",
            "Swat (Mingora)",
            "Kohat",
            "Parachinar (Kurram)",
            "Bannu",
            "Dera Ismail Khan",
            "Abbottabad",
            "Mansehra",
            "Chitral",
            "Islamabad",
            "Rawalpindi",
            "Lahore",
            "Sargodha"
        ).forEach { expectedCity ->
            assertTrue("Missing city: $expectedCity", allCities.contains(expectedCity))
        }
    }
}
