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
        val order = VehicleCategory.primaryCategories
        assertEquals(
            listOf(
                VehicleCategory.ECONOMY,
                VehicleCategory.AC_RIDE,
                VehicleCategory.CITY_TO_CITY,
                VehicleCategory.RICKSHAW,
                VehicleCategory.MOTO
            ),
            order
        )
        assertEquals(
            listOf("Mini Car", "Comfort A/C Car", "City to City", "Rickshaw", "Bike"),
            order.map { it.nameEn }
        )
        // Verify pricing hierarchy on a typical 8 km Peshawar trip: Bike < Rickshaw < Mini Car < Comfort A/C Car
        val bike = VehicleCategory.MOTO.estimateFare(8.0)
        val rickshaw = VehicleCategory.RICKSHAW.estimateFare(8.0)
        val mini = VehicleCategory.ECONOMY.estimateFare(8.0)
        val ac = VehicleCategory.AC_RIDE.estimateFare(8.0)
        assertTrue("Expected Bike ($bike) < Rickshaw ($rickshaw)", bike < rickshaw)
        assertTrue("Expected Rickshaw ($rickshaw) < Mini Car ($mini)", rickshaw < mini)
        assertTrue("Expected Mini Car ($mini) < Comfort A/C Car ($ac)", mini < ac)
        // Legacy COMFORT/PREMIUM_COMFORT records seamlessly match Comfort A/C Car
        assertTrue(VehicleCategory.AC_RIDE.matchesCategoryId("COMFORT"))
        assertTrue(VehicleCategory.AC_RIDE.matchesCategoryId("PREMIUM_COMFORT"))
        assertEquals(VehicleCategory.ECONOMY, VehicleCategory.fromId("MINI_CAR"))
        assertEquals(VehicleCategory.MOTO, VehicleCategory.fromId("BIKE"))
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

    @Test
    fun phoneNormalization_preventsDuplicatePrefix() {
        assertEquals("300 1234567", com.example.model.normalizePkPhoneLocal("+92 300 1234567"))
        assertEquals("300 1234567", com.example.model.normalizePkPhoneLocal("0092 3001234567"))
        assertEquals("300 1234567", com.example.model.normalizePkPhoneLocal("0300-1234567"))
        assertEquals("300 1234567", com.example.model.normalizePkPhoneLocal("923001234567"))
        assertEquals("+92 300 1234567", com.example.model.formatPkPhone("+92 +92 300 1234567"))
        assertEquals("", com.example.model.formatPkPhone("   "))
    }

    @Test
    fun routeCacheKey_usesRoundedCoordinatesForGpsPickups() {
        val dropoff = PeshawarData.intracityLocations[6]
        val gpsA = PeshawarData.intracityLocations[0].copy(id = "gps_1", lat = 34.0011, lon = 71.5011)
        val gpsB = PeshawarData.intracityLocations[0].copy(id = "gps_1", lat = 34.0205, lon = 71.5405)
        val keyA = com.example.data.maps.OsrmRoutingClient.routeCacheKey(gpsA, dropoff)
        val keyB = com.example.data.maps.OsrmRoutingClient.routeCacheKey(gpsB, dropoff)
        assertTrue("Distinct GPS coordinates must not share cache key", keyA != keyB)
    }

    @Test
    fun driverCommissionAndFreeTrialRules_matchLaunchSpec() {
        val rules = com.example.model.DriverCommissionRules
        assertEquals(100, PeshawarData.MIN_DRIVER_WALLET_PKR)
        assertEquals(8, PeshawarData.INTRACITY_COMMISSION_PERCENT)
        assertEquals(4, PeshawarData.CITY_TO_CITY_COMMISSION_PERCENT)
        assertEquals(10, PeshawarData.FREE_INTRACITY_TRIAL_RIDES)
        assertEquals(3, PeshawarData.FREE_CITY_TO_CITY_TRIAL_RIDES)

        // New approved driver at Rs 0 wallet can go online and take both ride types FREE (0%)
        assertTrue(rules.canGoOnline(true, false, walletBalancePkr = 0, freeIntracityLeft = 10, freeCityToCityLeft = 3))
        assertTrue(rules.canAcceptRide(isCityToCity = false, walletBalancePkr = 0, freeIntracityLeft = 10, freeCityToCityLeft = 3))
        assertTrue(rules.canAcceptRide(isCityToCity = true, walletBalancePkr = 0, freeIntracityLeft = 10, freeCityToCityLeft = 3))
        assertEquals(0, rules.calculateCommissionPkr(500, isCityToCity = false, freeIntracityLeft = 1, freeCityToCityLeft = 0))
        assertEquals(0, rules.calculateCommissionPkr(2500, isCityToCity = true, freeIntracityLeft = 0, freeCityToCityLeft = 1))

        // After 10 free Inside-City rides: 8% commission, needs Rs 100 wallet for Inside-City
        assertEquals(8, rules.commissionPercentForRide(isCityToCity = false, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        assertEquals(40, rules.calculateCommissionPkr(500, isCityToCity = false, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        assertTrue(!rules.canAcceptRide(isCityToCity = false, walletBalancePkr = 50, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        // Still allowed to take remaining free City-to-City rides even at Rs 50 wallet
        assertTrue(rules.canAcceptRide(isCityToCity = true, walletBalancePkr = 50, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        assertTrue(rules.canGoOnline(true, false, walletBalancePkr = 50, freeIntracityLeft = 0, freeCityToCityLeft = 2))

        // After 3 free City-to-City rides: 4% commission
        assertEquals(4, rules.commissionPercentForRide(isCityToCity = true, freeIntracityLeft = 0, freeCityToCityLeft = 0))
        assertEquals(100, rules.calculateCommissionPkr(2500, isCityToCity = true, freeIntracityLeft = 0, freeCityToCityLeft = 0))

        // Once ALL free trial rides are exhausted and wallet < Rs 100: blocked from going online
        assertTrue(!rules.canGoOnline(true, false, walletBalancePkr = 99, freeIntracityLeft = 0, freeCityToCityLeft = 0))
        assertTrue(rules.canGoOnline(true, false, walletBalancePkr = 100, freeIntracityLeft = 0, freeCityToCityLeft = 0))
    }

    @Test
    fun tripStartPin_andPeshawarLandmarks_areValid() {
        repeat(20) {
            val pin = com.example.model.DriverCommissionRules.generateTripStartPin()
            assertEquals("PIN must be 4 digits: $pin", 4, pin.length)
            assertTrue("PIN must be numeric: $pin", pin.all { it.isDigit() })
        }

        val ids = PeshawarData.intracityLocations.map { it.id }.toSet()
        listOf(
            "hayatabad_1",
            "hayatabad_2",
            "hayatabad_3",
            "hayatabad_4",
            "hayatabad_5",
            "hayatabad_6",
            "hayatabad_7",
            "university_road",
            "saddar",
            "karkhano",
            "hmc_hospital",
            "airport",
            "haji_camp",
            "charsadda_adda",
            "ring_road",
            "kth_hospital",
            "faisal_movers_adda",
            "uop_campus"
        ).forEach { expectedId ->
            assertTrue("Missing Peshawar landmark: $expectedId", expectedId in ids)
        }

        val hayatabad = PeshawarData.intracityLocations.first { it.id == "hayatabad_1" }
        val saddar = PeshawarData.intracityLocations.first { it.id == "saddar" }
        val km = PeshawarData.roadDistanceKm(hayatabad.lat, hayatabad.lon, saddar.lat, saddar.lon)
        assertTrue("Expected realistic road distance Hayatabad->Saddar, got $km", km in 6.0..18.0)
        assertEquals("saddar", PeshawarData.findNearestLandmark(saddar.lat + 0.0005, saddar.lon - 0.0005).id)

        // Nominatim local Peshawar fallback search
        val kthMatches = com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("kth")
        assertTrue("Expected KTH in local fallback search", kthMatches.any { it.id == "kth_hospital" })
        val urduMatches = com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("کارخانو")
        assertTrue("Expected Karkhano in Urdu fallback search", urduMatches.any { it.id == "karkhano" })
    }
}

