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
        nameEn = "Economy Car",
        nameUr = "اکانومی کار",
        tagEn = "White Alto",
        tagUr = "سفید آلٹو",
        seats = 4,
        baseFarePkr = 120,
        perKmPkr = 32,
        etaMin = 4
    ),
    COMFORT(
        id = "COMFORT",
        nameEn = "Comfort Car",
        nameUr = "کمفرٹ کار",
        tagEn = "Silver Sedan",
        tagUr = "سلور سیڈان",
        seats = 4,
        baseFarePkr = 240,
        perKmPkr = 52,
        etaMin = 5
    ),
    CITY_TO_CITY(
        id = "CITY_TO_CITY",
        nameEn = "City to City",
        nameUr = "شہر سے شہر",
        tagEn = "Intercity AC",
        tagUr = "انٹر سٹی اے سی",
        seats = 4,
        baseFarePkr = 1200,
        perKmPkr = 28,
        etaMin = 10,
        isCityToCityOnly = true
    ),
    MOTO(
        id = "MOTO",
        nameEn = "Bike",
        nameUr = "بائیک",
        tagEn = "Fastest",
        tagUr = "تیز ترین",
        seats = 1,
        baseFarePkr = 40,
        perKmPkr = 16,
        etaMin = 2
    ),
    RICKSHAW(
        id = "RICKSHAW",
        nameEn = "Rickshaw",
        nameUr = "رکشہ",
        tagEn = "CNG Classic",
        tagUr = "سی این جی",
        seats = 3,
        baseFarePkr = 70,
        perKmPkr = 24,
        etaMin = 3
    ),
    AC_RIDE(
        id = "AC_RIDE",
        nameEn = "AC Ride",
        nameUr = "اے سی رائیڈ",
        tagEn = "Corolla AC",
        tagUr = "کرولا اے سی",
        seats = 4,
        baseFarePkr = 180,
        perKmPkr = 42,
        etaMin = 5
    ),
    PREMIUM_COMFORT(
        id = "PREMIUM_COMFORT",
        nameEn = "Premium Comfort",
        nameUr = "پریمیم کمفرٹ",
        tagEn = "VIP Fortuner",
        tagUr = "وی آئی پی",
        seats = 4,
        baseFarePkr = 380,
        perKmPkr = 75,
        etaMin = 7
    );

    fun estimateFare(distanceKm: Double): Int {
        val raw = baseFarePkr + (distanceKm * perKmPkr).toInt()
        val step = if (this == CITY_TO_CITY) 100 else 10
        return ((raw + step / 2) / step) * step
    }

    companion object {
        fun fromId(id: String): VehicleCategory =
            entries.firstOrNull { it.id == id } ?: ECONOMY
    }
}

data class PeshawarLocation(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val mapX: Float, // 0f..1f relative on Peshawar canvas map
    val mapY: Float, // 0f..1f relative on Peshawar canvas map
    val landmarkEn: String,
    val landmarkUr: String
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
    val intracityLocations = listOf(
        PeshawarLocation("hayatabad_1", "Hayatabad Phase 1", "حیات آباد فیز 1", 0.14f, 0.72f, "Bab-e-Peshawar Side", "باب پشاور سائیڈ"),
        PeshawarLocation("hayatabad_6", "Hayatabad Phase 6", "حیات آباد فیز 6", 0.10f, 0.50f, "Shalman Park", "شلمان پارک"),
        PeshawarLocation("karkhano", "Karkhano Market", "کارخانو مارکیٹ", 0.22f, 0.28f, "Jamrud Road", "جمرود روڈ"),
        PeshawarLocation("university_road", "University Road", "یونیورسٹی روڈ", 0.37f, 0.45f, "University of Peshawar", "پشاور یونیورسٹی"),
        PeshawarLocation("board_bazar", "Board Bazar", "بورڈ بازار", 0.46f, 0.62f, "BRT Station", "بی آر ٹی اسٹیشن"),
        PeshawarLocation("town", "University Town", "یونیورسٹی ٹاؤن", 0.52f, 0.36f, "Cafes & Clinics", "ٹائون مارکیٹ"),
        PeshawarLocation("saddar", "Saddar Bazar", "صدر بازار", 0.68f, 0.54f, "Deans Trade Centre", "ڈینز ٹریڈ سنٹر"),
        PeshawarLocation("airport", "Peshawar Airport", "پشاور ایئرپورٹ", 0.64f, 0.78f, "Bacha Khan Intl", "باچا خان ایئرپورٹ"),
        PeshawarLocation("qissa_khwani", "Qissa Khwani", "قصہ خوانی بازار", 0.86f, 0.44f, "Historic Old City", "قدیم شہر"),
        PeshawarLocation("ring_road", "Ring Road Interchange", "رنگ روڈ انٹرچینج", 0.82f, 0.24f, "M-1 Access", "موٹروے ایم-1")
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
}
