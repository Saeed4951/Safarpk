package com.example

import com.example.model.PeshawarData
import com.example.model.VehicleCategory
import com.example.data.firebase.DriverVerificationDocuments
import com.example.data.maps.NominatimGeocodingClient
import com.example.data.maps.OsrmRouteOption
import com.example.data.maps.OsrmRouteResult
import com.example.ui.BookingDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.osmdroid.util.GeoPoint

class SafarLogicTest {

    @Test
    fun vehicleCategories_followExactRequestedOrder() {
        val order = VehicleCategory.primaryCategories
        assertEquals(
            listOf(
                VehicleCategory.ECONOMY_CAR,
                VehicleCategory.ECONOMY,
                VehicleCategory.AC_RIDE,
                VehicleCategory.CITY_TO_CITY,
                VehicleCategory.MOTO,
                VehicleCategory.RICKSHAW
            ),
            order
        )
        assertEquals(
            listOf("Economy", "Mini", "Comfort A/C", "City to City", "Bike", "Rickshaw"),
            order.map { it.nameEn }
        )
        // Verify fares preserve the intended affordable-to-premium order.
        val bike = VehicleCategory.MOTO.estimateFare(8.0)
        val rickshaw = VehicleCategory.RICKSHAW.estimateFare(8.0)
        val mini = VehicleCategory.ECONOMY.estimateFare(8.0)
        val ac = VehicleCategory.AC_RIDE.estimateFare(8.0)
        assertTrue("Expected Bike ($bike) < Rickshaw ($rickshaw)", bike < rickshaw)
        assertTrue("Expected Rickshaw ($rickshaw) < Mini ($mini)", rickshaw < mini)
        assertTrue("Expected Mini ($mini) < Comfort A/C ($ac)", mini < ac)
        // Legacy COMFORT/PREMIUM_COMFORT records seamlessly match Comfort A/C Car
        assertTrue(VehicleCategory.AC_RIDE.matchesCategoryId("COMFORT"))
        assertTrue(VehicleCategory.AC_RIDE.matchesCategoryId("PREMIUM_COMFORT"))
        assertEquals(VehicleCategory.ECONOMY, VehicleCategory.fromId("ECONOMY"))
        assertEquals(VehicleCategory.ECONOMY_CAR, VehicleCategory.fromId("ECONOMY_CAR"))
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
        assertEquals(0, low.effectiveDiscountPkr)
        assertEquals(200, low.finalOfferPkr)
    }

    @Test
    fun bookingDraft_usesConfiguredVehicleBaseFare() {
        val draft = BookingDraft(
            selectedCategory = VehicleCategory.ECONOMY,
            baseFareOverridesPkr = mapOf("ECONOMY" to 500)
        )

        assertEquals(
            maxOf(
                VehicleCategory.ECONOMY.estimateFare(draft.distanceKm, 500),
                VehicleCategory.ECONOMY.minimumFarePkr()
            ),
            draft.recommendedFarePkr
        )
    }

    @Test
    fun minimumFare_isEnforcedForEachPrimaryVehicleCategory() {
        assertEquals(100, VehicleCategory.MOTO.minimumFarePkr())
        assertEquals(120, VehicleCategory.RICKSHAW.minimumFarePkr())
        assertEquals(200, VehicleCategory.ECONOMY_CAR.minimumFarePkr())
        assertEquals(150, VehicleCategory.ECONOMY.minimumFarePkr())
        assertEquals(280, VehicleCategory.AC_RIDE.minimumFarePkr())
        assertEquals(500, VehicleCategory.CITY_TO_CITY.minimumFarePkr())
        assertEquals(280, VehicleCategory.COMFORT.minimumFarePkr())
        assertEquals(280, VehicleCategory.PREMIUM_COMFORT.minimumFarePkr())

        assertEquals(200, BookingDraft(selectedCategory = VehicleCategory.ECONOMY_CAR, offeredFarePkr = 50).finalOfferPkr)
        assertEquals(150, BookingDraft(selectedCategory = VehicleCategory.ECONOMY, offeredFarePkr = 50).finalOfferPkr)
        assertEquals(100, BookingDraft(selectedCategory = VehicleCategory.MOTO, offeredFarePkr = 50).finalOfferPkr)
        assertEquals(280, BookingDraft(selectedCategory = VehicleCategory.AC_RIDE, offeredFarePkr = 50).finalOfferPkr)
    }

    @Test
    fun returnDiscount_reducesCityFareWithoutDroppingBelowMinimum() {
        val fullFare = BookingDraft(
            isCityToCity = true,
            selectedCategory = VehicleCategory.CITY_TO_CITY,
            baseFareOverridesPkr = mapOf("CITY_TO_CITY" to 2000),
        )
        val returnFare = fullFare.copy(returnTripDiscount = true)

        assertEquals((fullFare.recommendedFarePkr * 0.9).toInt(), returnFare.recommendedFarePkr)
        assertEquals(
            500,
            BookingDraft(
                isCityToCity = true,
                selectedCategory = VehicleCategory.CITY_TO_CITY,
                cityRoute = PeshawarData.cityToCityRoutes[0].copy(distanceKm = 0.0),
                returnTripDiscount = true,
                baseFareOverridesPkr = mapOf("CITY_TO_CITY" to 500)
            ).recommendedFarePkr
        )
    }

    @Test
    fun driverVerification_requiresAllPhotoDocumentsWithinFirestoreLimit() {
        assertFalse(DriverVerificationDocuments().isComplete)
        assertFalse(DriverVerificationDocuments(driverPhotoBase64 = "photo").isComplete)
        assertTrue(
            DriverVerificationDocuments(
                driverPhotoBase64 = "photo",
                cnicPhotoBase64 = "photo",
                cnicBackPhotoBase64 = "photo",
                licensePhotoBase64 = "photo",
                licenseBackPhotoBase64 = "photo",
                vehiclePhotoBase64 = "photo",
                carRegistrationPhotoBase64 = "photo",
                registrationBackPhotoBase64 = "photo"
            ).isComplete
        )
        assertFalse(
            DriverVerificationDocuments(
                driverPhotoBase64 = "photo",
                cnicPhotoBase64 = "x".repeat(125_001),
                cnicBackPhotoBase64 = "photo",
                licensePhotoBase64 = "photo",
                licenseBackPhotoBase64 = "photo",
                vehiclePhotoBase64 = "photo",
                carRegistrationPhotoBase64 = "photo",
                registrationBackPhotoBase64 = "photo"
            ).isComplete
        )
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
    fun offlinePakistanSearch_findsAirportCoordinatesAcrossCities() {
        val islamabadAirport = NominatimGeocodingClient
            .searchLocalLandmarks("Islamabad International Airport", "Peshawar")
            .firstOrNull { it.id == "isb_airport" }
        assertTrue("Islamabad airport should be available offline nationwide", islamabadAirport != null)
        assertEquals(33.5491, islamabadAirport!!.lat, 0.0001)
        assertEquals(72.8257, islamabadAirport.lon, 0.0001)

        val peshawarAirport = NominatimGeocodingClient
            .searchLocalLandmarks("Bacha Khan Airport", "Karachi")
            .firstOrNull { it.id == "airport" }
        assertTrue("Bacha Khan airport should be searchable offline from another city", peshawarAirport != null)
    }

    @Test
    fun selectingRouteOption_updatesGeometryDistanceAndDuration() {
        val primary = OsrmRouteOption(
            points = listOf(GeoPoint(33.0, 72.0), GeoPoint(34.0, 73.0)),
            distanceKm = 120.0,
            durationMinutes = 90
        )
        val alternate = OsrmRouteOption(
            points = listOf(GeoPoint(33.1, 72.1), GeoPoint(34.1, 73.1)),
            distanceKm = 135.5,
            durationMinutes = 82
        )
        val route = OsrmRouteResult(
            points = primary.points,
            distanceKm = primary.distanceKm,
            durationMinutes = primary.durationMinutes,
            isLiveRoadRoute = true,
            routeOptions = listOf(primary, alternate)
        )

        val selected = route.selectRouteOption(1)
        assertTrue(selected != null)
        assertEquals(1, selected!!.selectedRouteIndex)
        assertEquals(alternate.points, selected.points)
        assertEquals(135.5, selected.distanceKm, 0.0)
        assertEquals(82, selected.durationMinutes)
        assertTrue(route.selectRouteOption(2) == null)
    }

    @Test
    fun driverCommissionAndFreeTrialRules_matchLaunchSpec() {
        val rules = com.example.model.DriverCommissionRules
        assertEquals(100, PeshawarData.MIN_DRIVER_WALLET_PKR)
        assertEquals(10, PeshawarData.INTRACITY_COMMISSION_PERCENT)
        assertEquals(10, PeshawarData.CITY_TO_CITY_COMMISSION_PERCENT)
        assertEquals(10, PeshawarData.FREE_INTRACITY_TRIAL_RIDES)
        assertEquals(3, PeshawarData.FREE_CITY_TO_CITY_TRIAL_RIDES)

        // New approved driver at Rs 0 wallet can go online and take both ride types FREE (0%)
        assertTrue(rules.canGoOnline(true, false, walletBalancePkr = 0, freeIntracityLeft = 10, freeCityToCityLeft = 3))
        assertTrue(rules.canAcceptRide(isCityToCity = false, walletBalancePkr = 0, freeIntracityLeft = 10, freeCityToCityLeft = 3))
        assertTrue(rules.canAcceptRide(isCityToCity = true, walletBalancePkr = 0, freeIntracityLeft = 10, freeCityToCityLeft = 3))
        assertEquals(0, rules.calculateCommissionPkr(500, isCityToCity = false, freeIntracityLeft = 1, freeCityToCityLeft = 0))
        assertEquals(0, rules.calculateCommissionPkr(2500, isCityToCity = true, freeIntracityLeft = 0, freeCityToCityLeft = 1))

        // After free trips: 10% commission, needs Rs 100 wallet for Inside-City
        assertEquals(10, rules.commissionPercentForRide(isCityToCity = false, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        assertEquals(50, rules.calculateCommissionPkr(500, isCityToCity = false, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        assertTrue(!rules.canAcceptRide(isCityToCity = false, walletBalancePkr = 50, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        // Still allowed to take remaining free City-to-City rides even at Rs 50 wallet
        assertTrue(rules.canAcceptRide(isCityToCity = true, walletBalancePkr = 50, freeIntracityLeft = 0, freeCityToCityLeft = 2))
        assertTrue(rules.canGoOnline(true, false, walletBalancePkr = 50, freeIntracityLeft = 0, freeCityToCityLeft = 2))

        // After free City-to-City rides: 10% commission
        assertEquals(10, rules.commissionPercentForRide(isCityToCity = true, freeIntracityLeft = 0, freeCityToCityLeft = 0))
        assertEquals(250, rules.calculateCommissionPkr(2500, isCityToCity = true, freeIntracityLeft = 0, freeCityToCityLeft = 0))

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

    @Test
    fun allPakistanHubs_cityMatching_andPhoneValidation_workCorrectly() {
        val hubNames = com.example.model.PakistanData.majorCityHubs.map { it.nameEn }.toSet()
        listOf(
            "Peshawar", "Islamabad", "Rawalpindi", "Lahore", "Karachi",
            "Faisalabad", "Multan", "Quetta", "Mardan", "Swat"
        ).forEach { expected ->
            assertTrue("Missing Pakistan hub: $expected", hubNames.contains(expected))
        }

        // Coordinate city detection
        assertEquals("Lahore", com.example.model.PakistanData.detectCityForCoordinates(31.5204, 74.3587))
        assertEquals("Karachi", com.example.model.PakistanData.detectCityForCoordinates(24.8607, 67.0011))
        assertEquals("Islamabad", com.example.model.PakistanData.detectCityForCoordinates(33.6844, 73.0479))
        assertEquals("Peshawar", com.example.model.PakistanData.detectCityForCoordinates(34.0151, 71.5249))

        // City-aware matching vs nationwide intercity matching
        assertTrue(com.example.model.PakistanData.matchesDriverCity(isCityToCity = false, rideCity = "Lahore", driverCity = "Lahore"))
        assertTrue(!com.example.model.PakistanData.matchesDriverCity(isCityToCity = false, rideCity = "Peshawar", driverCity = "Lahore"))
        assertTrue(com.example.model.PakistanData.matchesDriverCity(isCityToCity = true, rideCity = "Peshawar", driverCity = "Karachi"))

        // Expanded nationwide intercity routes
        val allCities = PeshawarData.cityToCityRoutes.flatMap { listOf(it.fromEn, it.toEn) }.toSet()
        listOf("Karachi", "Faisalabad", "Multan", "Quetta").forEach { city ->
            assertTrue("Expected intercity coverage for $city", allCities.contains(city))
        }

        // Pakistani 03XX-XXXXXXX mobile validation
        assertTrue(com.example.model.isValidPkMobilePhone("0300-1234567"))
        assertTrue(com.example.model.isValidPkMobilePhone("+92 312 9876543"))
        assertTrue(com.example.model.isValidPkMobilePhone("3451234567"))
        assertTrue(!com.example.model.isValidPkMobilePhone("021-12345678"))
        assertTrue(!com.example.model.isValidPkMobilePhone("0300-123"))
        assertTrue(!com.example.model.isValidPkMobilePhone(""))
    }

    @Test
    fun kurram_hangu_andKpkVillages_areFullySupported() {
        val hubNames = com.example.model.PakistanData.majorCityHubs.map { it.nameEn }.toSet()
        // Verify ALL 32 Khyber Pakhtunkhwa districts (including merged tribal districts)
        listOf(
            "Peshawar", "Mardan", "Swat", "Kurram", "Hangu", "Kohat", "Nowshera",
            "Charsadda", "Abbottabad", "Swabi", "Bannu", "D.I. Khan", "Karak",
            "Mansehra", "Haripur", "Malakand", "Buner", "Lower Dir", "Upper Dir",
            "Chitral", "Shangla", "Battagram", "Kohistan", "Torghar",
            "Khyber", "Mohmand", "Bajaur", "Orakzai",
            "North Waziristan", "South Waziristan", "Lakki Marwat", "Tank"
        ).forEach { expected ->
            assertTrue("Missing KPK district hub: $expected", hubNames.contains(expected))
        }

        // Coordinate detection resolves Kurram, Hangu, Chitral, Shangla, Bajaur, Waziristan accurately
        assertEquals("Kurram", com.example.model.PakistanData.detectCityForCoordinates(33.8992, 70.1008)) // Parachinar
        assertEquals("Kurram", com.example.model.PakistanData.detectCityForCoordinates(33.7024, 70.3249)) // Sadda
        assertEquals("Hangu", com.example.model.PakistanData.detectCityForCoordinates(33.5320, 71.0595))  // Hangu
        assertEquals("Hangu", com.example.model.PakistanData.detectCityForCoordinates(33.4240, 70.7420))  // Doaba
        assertEquals("Chitral", com.example.model.PakistanData.detectCityForCoordinates(35.8518, 71.7864))
        assertEquals("Shangla", com.example.model.PakistanData.detectCityForCoordinates(34.9016, 72.6330))
        assertEquals("Bajaur", com.example.model.PakistanData.detectCityForCoordinates(34.7370, 71.5070))
        assertEquals("South Waziristan", com.example.model.PakistanData.detectCityForCoordinates(32.2990, 69.5750))

        // Village / town alias resolution
        assertEquals("kurram", com.example.model.PakistanData.findCityHubByName("Shalozan")?.id)
        assertEquals("hangu", com.example.model.PakistanData.findCityHubByName("Thall")?.id)
        assertEquals("khyber", com.example.model.PakistanData.findCityHubByName("Jamrud")?.id)
        assertEquals("bajaur", com.example.model.PakistanData.findCityHubByName("Khar")?.id)
        assertEquals("shangla", com.example.model.PakistanData.findCityHubByName("Alpuri")?.id)

        // Local fallback search finds rural villages even when active city is Peshawar
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("shalozan", "Peshawar").any { it.id == "krm_shalozan" })
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("doaba", "Peshawar").any { it.id == "hng_doaba" })
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("thall", "Peshawar").any { it.id == "hng_thall" })
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("alpuri", "Peshawar").any { it.id == "sng_alpuri" })
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("پاراچنار", "Peshawar").any { it.id == "krm_parachinar" })

        // District-aware matching works for Kurram and Hangu
        assertTrue(com.example.model.PakistanData.matchesDriverCity(isCityToCity = false, rideCity = "Kurram", driverCity = "Kurram"))
        assertTrue(!com.example.model.PakistanData.matchesDriverCity(isCityToCity = false, rideCity = "Kurram", driverCity = "Hangu"))
        assertTrue(com.example.model.PakistanData.matchesDriverCity(isCityToCity = true, rideCity = "Kurram", driverCity = "Hangu"))

        // Direct Kurram & Hangu intercity routes present
        val routeIds = PeshawarData.cityToCityRoutes.map { it.id }.toSet()
        listOf("kurram_hangu", "kurram_thall", "sadda_pew", "alizai_pew", "hangu_kohat", "thall_pew", "doaba_hangu")
            .forEach { id -> assertTrue("Missing route: $id", id in routeIds) }

        // Islamabad, Rawalpindi, Lahore & Sargodha (including "sarghodha" spelling)
        assertTrue(hubNames.containsAll(listOf("Islamabad", "Rawalpindi", "Lahore", "Sargodha")))
        assertEquals("Sargodha", com.example.model.PakistanData.detectCityForCoordinates(32.0836, 72.6711))
        assertEquals("sargodha", com.example.model.PakistanData.findCityHubByName("sarghodha")?.id)
        assertEquals("sargodha", com.example.model.PakistanData.findCityHubByName("Bhalwal")?.id)
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("bhalwal", "Sargodha").any { it.id == "sgd_bhalwal" })
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("tarnol", "Islamabad").any { it.id == "isb_tarnol" })
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("murree", "Rawalpindi").any { it.id == "rwp_murree" })
        assertTrue(com.example.data.maps.NominatimGeocodingClient.searchLocalLandmarks("raiwind", "Lahore").any { it.id == "lhr_raiwind" })
    }

    @Test
    fun mardan_isTopSixQuickCity_withAllRequestedLandmarks() {
        val topSix = com.example.model.PakistanData.majorCityHubs.take(6).map { it.nameEn }
        assertTrue("Expected Mardan in top 6 quick-select cities, got $topSix", topSix.contains("Mardan"))
        assertTrue(topSix.containsAll(listOf("Peshawar", "Islamabad", "Rawalpindi", "Lahore", "Karachi", "Mardan")))

        val names = com.example.model.PakistanData.landmarksForCity("Mardan").map { it.nameEn }
        listOf(
            "Abdul Wali Khan University Mardan (AWKUM)",
            "Sheikh Maltoon Town",
            "Mardan Medical Complex (MMC)",
            "Bank Road Mardan",
            "Par Hoti",
            "Takht Bhai",
            "Bakhshali",
            "Nowshera Road Mardan"
        ).forEach { expected ->
            assertTrue("Missing Mardan landmark: $expected in $names", names.contains(expected))
        }

        assertEquals("mardan", com.example.model.PakistanData.findCityHubByName("AWKUM")?.id)
        assertEquals("mardan", com.example.model.PakistanData.findCityHubByName("Takht Bhai")?.id)
        assertEquals("mardan", com.example.model.PakistanData.findCityHubByName("Bakhshali")?.id)
    }
}


