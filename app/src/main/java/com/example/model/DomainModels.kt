package com.example.model

enum class AppRole {
    PASSENGER,
    DRIVER,
    ADMIN
}

enum class PaymentMethod(val labelEn: String, val labelUr: String) {
    CASH("Cash", "نقد"),
    EASYPAISA("Easypaisa", "ایزی پیسہ"),
    JAZZCASH("JazzCash", "جاز کیش")
}

enum class RideStatus {
    OPEN,
    ACCEPTED,
    ARRIVED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

enum class BidStatus {
    PENDING,
    ACCEPTED,
    DECLINED
}

enum class VehicleCategory(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val tagEn: String,
    val tagUr: String,
    val seats: Int,
    val baseFarePkr: Int,
    val perKmPkr: Int,
    val etaMin: Int,
    val isCityToCityOnly: Boolean = false
) {
    ECONOMY(
        id = "ECONOMY",
        nameEn = "Mini Car",
        nameUr = "منی کار",
        tagEn = "Alto / Cultus",
        tagUr = "آلٹو / کلٹس",
        seats = 4,
        baseFarePkr = 120,
        perKmPkr = 32,
        etaMin = 4
    ),
    AC_RIDE(
        id = "AC_RIDE",
        nameEn = "Comfort A/C Car",
        nameUr = "کمفرٹ اے سی کار",
        tagEn = "Corolla / City A/C",
        tagUr = "کرولا / سٹی اے سی",
        seats = 4,
        baseFarePkr = 180,
        perKmPkr = 42,
        etaMin = 5
    ),
    CITY_TO_CITY(
        id = "CITY_TO_CITY",
        nameEn = "City to City",
        nameUr = "شہر سے شہر",
        tagEn = "Intercity Travel",
        tagUr = "انٹر سٹی سفر",
        seats = 4,
        baseFarePkr = 1200,
        perKmPkr = 28,
        etaMin = 10,
        isCityToCityOnly = true
    ),
    RICKSHAW(
        id = "RICKSHAW",
        nameEn = "Rickshaw",
        nameUr = "رکشہ",
        tagEn = "CNG Auto",
        tagUr = "سی این جی آٹو",
        seats = 3,
        baseFarePkr = 70,
        perKmPkr = 24,
        etaMin = 3
    ),
    MOTO(
        id = "MOTO",
        nameEn = "Bike",
        nameUr = "بائیک",
        tagEn = "Fastest • Lowest Fare",
        tagUr = "تیز اور سستا ترین",
        seats = 1,
        baseFarePkr = 40,
        perKmPkr = 16,
        etaMin = 2
    ),
    // Legacy aliases retained so existing Firestore records remain readable without migration.
    COMFORT(
        id = "COMFORT",
        nameEn = "Comfort A/C Car",
        nameUr = "کمفرٹ اے سی کار",
        tagEn = "Silver Sedan A/C",
        tagUr = "سلور سیڈان اے سی",
        seats = 4,
        baseFarePkr = 180,
        perKmPkr = 42,
        etaMin = 5
    ),
    PREMIUM_COMFORT(
        id = "PREMIUM_COMFORT",
        nameEn = "Comfort A/C Car",
        nameUr = "کمفرٹ اے سی کار",
        tagEn = "VIP Sedan / SUV",
        tagUr = "وی آئی پی اے سی",
        seats = 4,
        baseFarePkr = 280,
        perKmPkr = 58,
        etaMin = 7
    );

    fun estimateFare(distanceKm: Double): Int {
        val raw = baseFarePkr + (distanceKm * perKmPkr).toInt()
        val step = if (this == CITY_TO_CITY) 100 else 10
        return ((raw + step / 2) / step) * step
    }

    /**
     * Maps legacy Firestore category IDs into the 5 primary business categories for ride matching.
     */
    fun canonicalPrimary(): VehicleCategory = when (this) {
        COMFORT, PREMIUM_COMFORT -> AC_RIDE
        else -> this
    }

    fun matchesCategoryId(otherId: String): Boolean =
        this.canonicalPrimary() == fromId(otherId).canonicalPrimary()

    companion object {
        val primaryCategories: List<VehicleCategory> = listOf(
            ECONOMY,      // 1. Mini Car
            AC_RIDE,      // 2. Comfort A/C Car
            CITY_TO_CITY, // 3. City to City
            RICKSHAW,     // 4. Rickshaw
            MOTO          // 5. Bike
        )

        fun fromId(id: String): VehicleCategory = when (id.trim().uppercase()) {
            "MINI_CAR", "MINI" -> ECONOMY
            "COMFORT_AC", "COMFORT_AC_CAR" -> AC_RIDE
            "AUTO", "AUTO_RICKSHAW" -> RICKSHAW
            "BIKE" -> MOTO
            else -> entries.firstOrNull { it.id == id } ?: ECONOMY
        }
    }
}

data class PeshawarLocation(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val mapX: Float, // 0f..1f relative fallback layout coordinate
    val mapY: Float, // 0f..1f relative fallback layout coordinate
    val landmarkEn: String,
    val landmarkUr: String,
    val lat: Double = 34.0151,
    val lon: Double = 71.5249
)

data class CityRoute(
    val id: String,
    val fromEn: String,
    val fromUr: String,
    val toEn: String,
    val toUr: String,
    val distanceKm: Double,
    val durationLabelEn: String,
    val durationLabelUr: String,
    val region: String = "KPK" // KPK, ISLAMABAD, RAWALPINDI, LAHORE, SARGODHA
)

object PeshawarData {
    const val MIN_DRIVER_WALLET_PKR = 100
    const val DEFAULT_COMMISSION_PERCENT = 8
    const val INTRACITY_COMMISSION_PERCENT = 8
    const val CITY_TO_CITY_COMMISSION_PERCENT = 4
    const val FREE_INTRACITY_TRIAL_RIDES = 10
    const val FREE_CITY_TO_CITY_TRIAL_RIDES = 3
    val intracityLocations = listOf(
        PeshawarLocation("hayatabad_1", "Hayatabad Phase 1", "حیات آباد فیز 1", 0.14f, 0.72f, "Bab-e-Peshawar Side", "باب پشاور سائیڈ", lat = 33.9942, lon = 71.4488),
        PeshawarLocation("hayatabad_6", "Hayatabad Phase 6", "حیات آباد فیز 6", 0.10f, 0.50f, "Shalman Park", "شلمان پارک", lat = 33.9803, lon = 71.4190),
        PeshawarLocation("karkhano", "Karkhano Market", "کارخانو مارکیٹ", 0.22f, 0.28f, "Jamrud Road", "جمرود روڈ", lat = 34.0108, lon = 71.4305),
        PeshawarLocation("university_road", "University Road", "یونیورسٹی روڈ", 0.37f, 0.45f, "University of Peshawar", "پشاور یونیورسٹی", lat = 34.0066, lon = 71.4847),
        PeshawarLocation("board_bazar", "Board Bazar", "بورڈ بازار", 0.46f, 0.62f, "BRT Station", "بی آر ٹی اسٹیشن", lat = 33.9988, lon = 71.4979),
        PeshawarLocation("town", "University Town", "یونیورسٹی ٹاؤن", 0.52f, 0.36f, "Cafes & Clinics", "ٹائون مارکیٹ", lat = 34.0005, lon = 71.5030),
        PeshawarLocation("saddar", "Saddar Bazar", "صدر بازار", 0.68f, 0.54f, "Deans Trade Centre", "ڈینز ٹریڈ سنٹر", lat = 34.0017, lon = 71.5453),
        PeshawarLocation("airport", "Peshawar Airport", "پشاور ایئرپورٹ", 0.64f, 0.78f, "Bacha Khan Intl", "باچا خان ایئرپورٹ", lat = 33.9939, lon = 71.5146),
        PeshawarLocation("qissa_khwani", "Qissa Khwani", "قصہ خوانی بازار", 0.86f, 0.44f, "Historic Old City", "قدیم شہر", lat = 34.0110, lon = 71.5735),
        PeshawarLocation("ring_road", "Ring Road Interchange", "رنگ روڈ انٹرچینج", 0.82f, 0.24f, "M-1 Access", "موٹروے ایم-1", lat = 34.0285, lon = 71.5940),
        PeshawarLocation("hayatabad_2", "Hayatabad Phase 2", "حیات آباد فیز 2", 0.13f, 0.65f, "Phase 2 Market", "فیز 2 مارکیٹ", lat = 33.9901, lon = 71.4380),
        PeshawarLocation("hayatabad_3", "Hayatabad Phase 3", "حیات آباد فیز 3", 0.12f, 0.60f, "Phase 3 Chowk", "فیز 3 چوک", lat = 33.9885, lon = 71.4335),
        PeshawarLocation("hayatabad_4", "Hayatabad Phase 4", "حیات آباد فیز 4", 0.11f, 0.56f, "Phase 4 Sector", "فیز 4 سیکٹر", lat = 33.9830, lon = 71.4290),
        PeshawarLocation("hayatabad_5", "Hayatabad Phase 5", "حیات آباد فیز 5", 0.10f, 0.53f, "Phase 5 Hospital Road", "فیز 5 روڈ", lat = 33.9810, lon = 71.4240),
        PeshawarLocation("hayatabad_7", "Hayatabad Phase 7", "حیات آباد فیز 7", 0.08f, 0.46f, "Phase 7 Terminal", "فیز 7 ٹرمینل", lat = 33.9722, lon = 71.4125),
        PeshawarLocation("hmc_hospital", "HMC Hospital", "ایچ ایم سی ہسپتال", 0.13f, 0.57f, "Hayatabad Medical Complex", "حیات آباد میڈیکل کمپلیکس", lat = 33.9866, lon = 71.4326),
        PeshawarLocation("haji_camp", "Haji Camp Adda", "حاجی کیمپ اڈہ", 0.89f, 0.36f, "GT Road Bus Terminal", "جی ٹی روڈ اڈہ", lat = 34.0177, lon = 71.5947),
        PeshawarLocation("charsadda_adda", "Charsadda Adda", "چارسدہ اڈہ", 0.78f, 0.18f, "Charsadda Road Terminal", "چارسدہ روڈ اڈہ", lat = 34.0279, lon = 71.5762),
        PeshawarLocation("kth_hospital", "Khyber Teaching Hospital (KTH)", "خیبر ٹیچنگ ہسپتال (KTH)", 0.42f, 0.56f, "University Road, Near Board", "یونیورسٹی روڈ، نزد بورڈ", lat = 34.0007, lon = 71.4906),
        PeshawarLocation("faisal_movers_adda", "Faisal Movers Adda", "فیصل موورز اڈہ", 0.86f, 0.34f, "GT Road / Ring Road Terminal", "جی ٹی روڈ ٹرمینل", lat = 34.0185, lon = 71.5880),
        PeshawarLocation("uop_campus", "University of Peshawar", "پشاور یونیورسٹی", 0.36f, 0.44f, "Main Campus Gate, Univ. Road", "مین کیمپس گیٹ، یونیورسٹی روڈ", lat = 34.0079, lon = 71.4840)
    )

    val cityToCityRoutes = listOf(
        // Major Hubs from Peshawar
        CityRoute("pew_isb", "Peshawar", "پشاور", "Islamabad", "اسلام آباد", 185.0, "2h 15m", "2 گھنٹے 15 منٹ", "ISLAMABAD"),
        CityRoute("pew_rwp", "Peshawar", "پشاور", "Rawalpindi", "راولپنڈی", 175.0, "2h 20m", "2 گھنٹے 20 منٹ", "RAWALPINDI"),
        CityRoute("pew_lhr", "Peshawar", "پشاور", "Lahore", "لاہور", 515.0, "5h 45m", "5 گھنٹے 45 منٹ", "LAHORE"),
        CityRoute("pew_sgd", "Peshawar", "پشاور", "Sargodha", "سرگودھا", 345.0, "4h 30m", "4 گھنٹے 30 منٹ", "SARGODHA"),

        // All Major KPK Routes from Peshawar
        CityRoute("pew_mardan", "Peshawar", "پشاور", "Mardan", "مردان", 62.0, "1h 10m", "1 گھنٹہ 10 منٹ", "KPK"),
        CityRoute("pew_nowshera", "Peshawar", "پشاور", "Nowshera", "نوشہرہ", 46.0, "50m", "50 منٹ", "KPK"),
        CityRoute("pew_charsadda", "Peshawar", "پشاور", "Charsadda", "چارسدہ", 32.0, "45m", "45 منٹ", "KPK"),
        CityRoute("pew_swabi", "Peshawar", "پشاور", "Swabi", "صوابی", 105.0, "1h 35m", "1 گھنٹہ 35 منٹ", "KPK"),
        CityRoute("pew_kohat", "Peshawar", "پشاور", "Kohat", "کوہاٹ", 68.0, "1h 20m", "1 گھنٹہ 20 منٹ", "KPK"),
        CityRoute("pew_hangu", "Peshawar", "پشاور", "Hangu", "ہنگو", 112.0, "2h 10m", "2 گھنٹے 10 منٹ", "KPK"),
        CityRoute("pew_kurram", "Peshawar", "پشاور", "Parachinar (Kurram)", "پاراچنار (کرم)", 228.0, "4h 45m", "4 گھنٹے 45 منٹ", "KPK"),
        CityRoute("pew_karak", "Peshawar", "پشاور", "Karak", "کرک", 126.0, "2h 15m", "2 گھنٹے 15 منٹ", "KPK"),
        CityRoute("pew_bannu", "Peshawar", "پشاور", "Bannu", "بنوں", 198.0, "3h 30m", "3 گھنٹے 30 منٹ", "KPK"),
        CityRoute("pew_lakki", "Peshawar", "پشاور", "Lakki Marwat", "لکی مروت", 235.0, "4h 00m", "4 گھنٹے", "KPK"),
        CityRoute("pew_dik", "Peshawar", "پشاور", "Dera Ismail Khan", "ڈیرہ اسماعیل خان", 312.0, "5h 15m", "5 گھنٹے 15 منٹ", "KPK"),
        CityRoute("pew_tank", "Peshawar", "پشاور", "Tank", "ٹانک", 288.0, "4h 55m", "4 گھنٹے 55 منٹ", "KPK"),
        CityRoute("pew_haripur", "Peshawar", "پشاور", "Haripur", "ہری پور", 182.0, "2h 35m", "2 گھنٹے 35 منٹ", "KPK"),
        CityRoute("pew_abbottabad", "Peshawar", "پشاور", "Abbottabad", "ایبٹ آباد", 210.0, "3h 05m", "3 گھنٹے 5 منٹ", "KPK"),
        CityRoute("pew_mansehra", "Peshawar", "پشاور", "Mansehra", "مانسہرہ", 238.0, "3h 35m", "3 گھنٹے 35 منٹ", "KPK"),
        CityRoute("pew_malakand", "Peshawar", "پشاور", "Malakand", "مالاکنڈ", 115.0, "2h 05m", "2 گھنٹے 5 منٹ", "KPK"),
        CityRoute("pew_swat", "Peshawar", "پشاور", "Swat (Mingora)", "سوات (مینگورہ)", 168.0, "3h 00m", "3 گھنٹے", "KPK"),
        CityRoute("pew_buner", "Peshawar", "پشاور", "Buner", "بونیر", 158.0, "2h 55m", "2 گھنٹے 55 منٹ", "KPK"),
        CityRoute("pew_dir", "Peshawar", "پشاور", "Lower Dir (Timergara)", "دیر لوئر (تیمرگرہ)", 195.0, "3h 40m", "3 گھنٹے 40 منٹ", "KPK"),
        CityRoute("pew_chitral", "Peshawar", "پشاور", "Chitral", "چترال", 358.0, "7h 30m", "7 گھنٹے 30 منٹ", "KPK"),

        // Kurram (Parachinar) Direct Routes
        CityRoute("kurram_isb", "Parachinar (Kurram)", "پاراچنار (کرم)", "Islamabad", "اسلام آباد", 310.0, "5h 30m", "5 گھنٹے 30 منٹ", "ISLAMABAD"),
        CityRoute("kurram_rwp", "Parachinar (Kurram)", "پاراچنار (کرم)", "Rawalpindi", "راولپنڈی", 305.0, "5h 35m", "5 گھنٹے 35 منٹ", "RAWALPINDI"),
        CityRoute("kurram_kohat", "Parachinar (Kurram)", "پاراچنار (کرم)", "Kohat", "کوہاٹ", 162.0, "3h 25m", "3 گھنٹے 25 منٹ", "KPK"),

        // Islamabad Connections
        CityRoute("isb_rwp", "Islamabad", "اسلام آباد", "Rawalpindi", "راولپنڈی", 22.0, "35m", "35 منٹ", "RAWALPINDI"),
        CityRoute("isb_lhr", "Islamabad", "اسلام آباد", "Lahore", "لاہور", 375.0, "4h 15m", "4 گھنٹے 15 منٹ", "LAHORE"),
        CityRoute("isb_sgd", "Islamabad", "اسلام آباد", "Sargodha", "سرگودھا", 240.0, "3h 15m", "3 گھنٹے 15 منٹ", "SARGODHA"),
        CityRoute("isb_abbottabad", "Islamabad", "اسلام آباد", "Abbottabad", "ایبٹ آباد", 120.0, "2h 00m", "2 گھنٹے", "ISLAMABAD"),
        CityRoute("isb_mansehra", "Islamabad", "اسلام آباد", "Mansehra", "مانسہرہ", 152.0, "2h 30m", "2 گھنٹے 30 منٹ", "ISLAMABAD"),
        CityRoute("isb_swat", "Islamabad", "اسلام آباد", "Swat (Mingora)", "سوات (مینگورہ)", 265.0, "4h 05m", "4 گھنٹے 5 منٹ", "ISLAMABAD"),
        CityRoute("isb_mardan", "Islamabad", "اسلام آباد", "Mardan", "مردان", 162.0, "2h 05m", "2 گھنٹے 5 منٹ", "ISLAMABAD"),

        // Rawalpindi Connections
        CityRoute("rwp_lhr", "Rawalpindi", "راولپنڈی", "Lahore", "لاہور", 368.0, "4h 15m", "4 گھنٹے 15 منٹ", "LAHORE"),
        CityRoute("rwp_sgd", "Rawalpindi", "راولپنڈی", "Sargodha", "سرگودھا", 232.0, "3h 10m", "3 گھنٹے 10 منٹ", "SARGODHA"),
        CityRoute("rwp_kohat", "Rawalpindi", "راولپنڈی", "Kohat", "کوہاٹ", 190.0, "2h 55m", "2 گھنٹے 55 منٹ", "RAWALPINDI"),
        CityRoute("rwp_bannu", "Rawalpindi", "راولپنڈی", "Bannu", "بنوں", 312.0, "4h 50m", "4 گھنٹے 50 منٹ", "RAWALPINDI"),

        // Lahore Connections
        CityRoute("lhr_sgd", "Lahore", "لاہور", "Sargodha", "سرگودھا", 188.0, "2h 40m", "2 گھنٹے 40 منٹ", "SARGODHA"),
        CityRoute("lhr_mardan", "Lahore", "لاہور", "Mardan", "مردان", 492.0, "5h 35m", "5 گھنٹے 35 منٹ", "LAHORE"),
        CityRoute("lhr_abbottabad", "Lahore", "لاہور", "Abbottabad", "ایبٹ آباد", 488.0, "5h 40m", "5 گھنٹے 40 منٹ", "LAHORE"),
        CityRoute("lhr_dik", "Lahore", "لاہور", "Dera Ismail Khan", "ڈیرہ اسماعیل خان", 442.0, "6h 15m", "6 گھنٹے 15 منٹ", "LAHORE"),

        // Sargodha Connections
        CityRoute("sgd_dik", "Sargodha", "سرگودھا", "Dera Ismail Khan", "ڈیرہ اسماعیل خان", 245.0, "3h 45m", "3 گھنٹے 45 منٹ", "SARGODHA"),
        CityRoute("sgd_bannu", "Sargodha", "سرگودھا", "Bannu", "بنوں", 268.0, "4h 10m", "4 گھنٹے 10 منٹ", "SARGODHA"),
        CityRoute("sgd_mardan", "Sargodha", "سرگودھا", "Mardan", "مردان", 328.0, "4h 15m", "4 گھنٹے 15 منٹ", "SARGODHA")
    )

    fun distanceBetween(a: PeshawarLocation, b: PeshawarLocation): Double {
        if (a.id == b.id) return 2.5
        val dx = (a.mapX - b.mapX) * 16.0
        val dy = (a.mapY - b.mapY) * 12.0
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        return (dist * 10).toInt().coerceAtLeast(18) / 10.0
    }

    /**
     * Computes approximate road distance (km) between two GPS coordinates using Haversine formula
     * multiplied by a 1.25x Peshawar urban road factor, rounded to 1 decimal place.
     */
    fun roadDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val sinLat = kotlin.math.sin(dLat / 2.0)
        val sinLon = kotlin.math.sin(dLon / 2.0)
        val a = sinLat * sinLat +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            sinLon * sinLon
        val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt((1.0 - a).coerceAtLeast(0.0)))
        val roadKm = r * c * 1.25
        return kotlin.math.round(roadKm * 10.0) / 10.0
    }

    /**
     * Fast zero-network lookup returning the closest Peshawar landmark to the given map center.
     */
    fun findNearestLandmark(lat: Double, lon: Double): PeshawarLocation =
        intracityLocations.minByOrNull { loc ->
            val dLat = loc.lat - lat
            val dLon = loc.lon - lon
            dLat * dLat + dLon * dLon
        } ?: intracityLocations.first()
}

object DriverCommissionRules {
    fun hasAnyFreeTrial(freeIntracityLeft: Int, freeCityToCityLeft: Int): Boolean =
        freeIntracityLeft > 0 || freeCityToCityLeft > 0

    fun isFreeRide(
        isCityToCity: Boolean,
        freeIntracityLeft: Int,
        freeCityToCityLeft: Int
    ): Boolean = if (isCityToCity) freeCityToCityLeft > 0 else freeIntracityLeft > 0

    fun canGoOnline(
        isApproved: Boolean,
        isBlocked: Boolean,
        walletBalancePkr: Int,
        freeIntracityLeft: Int,
        freeCityToCityLeft: Int
    ): Boolean = isApproved && !isBlocked && (
        hasAnyFreeTrial(freeIntracityLeft, freeCityToCityLeft) ||
            walletBalancePkr >= PeshawarData.MIN_DRIVER_WALLET_PKR
        )

    fun canAcceptRide(
        isCityToCity: Boolean,
        walletBalancePkr: Int,
        freeIntracityLeft: Int,
        freeCityToCityLeft: Int
    ): Boolean = isFreeRide(isCityToCity, freeIntracityLeft, freeCityToCityLeft) ||
        walletBalancePkr >= PeshawarData.MIN_DRIVER_WALLET_PKR

    fun commissionPercentForRide(
        isCityToCity: Boolean,
        freeIntracityLeft: Int,
        freeCityToCityLeft: Int,
        intracityPostTrialPercent: Int = PeshawarData.INTRACITY_COMMISSION_PERCENT,
        cityToCityPostTrialPercent: Int = PeshawarData.CITY_TO_CITY_COMMISSION_PERCENT
    ): Int {
        if (isFreeRide(isCityToCity, freeIntracityLeft, freeCityToCityLeft)) return 0
        return if (isCityToCity) cityToCityPostTrialPercent else intracityPostTrialPercent
    }

    fun calculateCommissionPkr(
        farePkr: Int,
        isCityToCity: Boolean,
        freeIntracityLeft: Int,
        freeCityToCityLeft: Int,
        intracityPostTrialPercent: Int = PeshawarData.INTRACITY_COMMISSION_PERCENT,
        cityToCityPostTrialPercent: Int = PeshawarData.CITY_TO_CITY_COMMISSION_PERCENT
    ): Int {
        val pct = commissionPercentForRide(
            isCityToCity = isCityToCity,
            freeIntracityLeft = freeIntracityLeft,
            freeCityToCityLeft = freeCityToCityLeft,
            intracityPostTrialPercent = intracityPostTrialPercent,
            cityToCityPostTrialPercent = cityToCityPostTrialPercent
        )
        return ((farePkr * pct) / 100.0).toInt().coerceAtLeast(0)
    }

    fun generateTripStartPin(): String = (1000..9999).random().toString()
}

