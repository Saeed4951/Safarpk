package com.example.model

enum class AppRole {
    PASSENGER,
    DRIVER,
    ADMIN
}

enum class UserRole(val value: String) {
    CUSTOMER("customer"),
    DRIVER("driver"),
    OFFICE_STAFF("office_staff"),
    SUPER_ADMIN("super_admin");

    companion object {
        fun fromValue(value: String): UserRole =
            entries.firstOrNull { it.value == value } ?: CUSTOMER
    }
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
        nameEn = "Mini",
        nameUr = "منی",
        tagEn = "Alto / Cultus / Lancer",
        tagUr = "آلٹو / کلٹس / لانسر",
        seats = 4,
        baseFarePkr = 200,
        perKmPkr = 32,
        etaMin = 4
    ),
    ECONOMY_CAR(
        id = "ECONOMY_CAR",
        nameEn = "Economy",
        nameUr = "اکانومی",
        tagEn = "Affordable city rides",
        tagUr = "کم خرچ شہری سفر",
        seats = 4,
        baseFarePkr = 200,
        perKmPkr = 32,
        etaMin = 4
    ),
    AC_RIDE(
        id = "AC_RIDE",
        nameEn = "Comfort A/C",
        nameUr = "کمفرٹ اے سی",
        tagEn = "Corolla / City A/C",
        tagUr = "کرولا / سٹی اے سی",
        seats = 4,
        baseFarePkr = 280,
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
        baseFarePkr = 120,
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
        baseFarePkr = 60,
        perKmPkr = 16,
        etaMin = 2
    ),
    POOL_SHARE(id = "POOL_SHARE", nameEn = "Pool Share (35% Off)", nameUr = "شیئرڈ رائیڈ (35% بچت)", tagEn = "2-3 Riders • Save 35%", tagUr = "مشترکہ سفر • سستا کرایہ", baseFarePkr = 85, perKmPkr = 22, etaMin = 4, seats = 3),
    // Legacy aliases retained so existing Firestore records remain readable without migration.
    COMFORT(
        id = "COMFORT",
        nameEn = "Comfort A/C Car",
        nameUr = "کمفرٹ اے سی کار",
        tagEn = "Silver Sedan A/C",
        tagUr = "سلور سیڈان اے سی",
        seats = 4,
        baseFarePkr = 280,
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

    fun estimateFare(distanceKm: Double, baseFareOverridePkr: Int? = null): Int {
        val raw = (baseFareOverridePkr ?: baseFarePkr) + (distanceKm * perKmPkr).toInt()
        val step = if (this == CITY_TO_CITY) 100 else 10
        return (((raw + step / 2) / step) * step).coerceAtLeast(minimumFarePkr())
    }

    fun minimumFarePkr(isCityToCity: Boolean = false): Int = when {
        isCityToCity || canonicalPrimary() == CITY_TO_CITY -> 500
        else -> when (canonicalPrimary()) {
            MOTO -> 100
            RICKSHAW -> 120
            POOL_SHARE, ECONOMY -> 150
            ECONOMY_CAR -> 200
            AC_RIDE, COMFORT, PREMIUM_COMFORT -> 280
            CITY_TO_CITY -> 500
        }
    }

    /**
     * Maps legacy Firestore category IDs into the primary business categories for ride matching.
     */
    fun canonicalPrimary(): VehicleCategory = when (this) {
        POOL_SHARE -> ECONOMY
        COMFORT, PREMIUM_COMFORT -> AC_RIDE
        else -> this
    }

    fun matchesCategoryId(otherId: String): Boolean =
        this.canonicalPrimary() == fromId(otherId).canonicalPrimary()

    companion object {
        val primaryCategories: List<VehicleCategory> = listOf(
            ECONOMY_CAR,
            ECONOMY,
            AC_RIDE,
            CITY_TO_CITY,
            MOTO,
            RICKSHAW
        )

        fun fromId(id: String): VehicleCategory = when (id.trim().uppercase()) {
            "MINI_CAR", "MINI" -> ECONOMY
            "COMFORT_AC", "COMFORT_AC_CAR" -> AC_RIDE
            "AUTO", "AUTO_RICKSHAW" -> RICKSHAW
            "BIKE" -> MOTO
            else -> entries.firstOrNull { it.id == id.trim().uppercase() } ?: ECONOMY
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

data class PakistanCityHub(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val province: String,
    val lat: Double,
    val lon: Double,
    val landmarks: List<PeshawarLocation>
)

object PakistanData {
    val majorCityHubs: List<PakistanCityHub> = listOf(
        PakistanCityHub(
            id = "peshawar",
            nameEn = "Peshawar",
            nameUr = "پشاور",
            province = "KPK",
            lat = 34.0151,
            lon = 71.5249,
            landmarks = emptyList() // Resolved directly from PeshawarData.intracityLocations
        ),
        PakistanCityHub(
            id = "islamabad",
            nameEn = "Islamabad",
            nameUr = "اسلام آباد",
            province = "ICT",
            lat = 33.6844,
            lon = 73.0479,
            landmarks = listOf(
                PeshawarLocation("isb_centaurus", "Centaurus Mall", "سینٹورس مال", 0.50f, 0.48f, "Jinnah Avenue, F-8", "جناح ایونیو، ایف-8", 33.7077, 73.0501),
                PeshawarLocation("isb_pims", "PIMS Hospital", "پمز ہسپتال", 0.46f, 0.52f, "G-8/3, Islamabad", "جی-8/3، اسلام آباد", 33.7037, 73.0519),
                PeshawarLocation("isb_f6", "Super Market (F-6)", "سپر مارکیٹ (F-6)", 0.58f, 0.36f, "F-6 Markaz", "ایف-6 مرکز", 33.7295, 73.0757),
                PeshawarLocation("isb_blue_area", "Blue Area", "بلیو ایریا", 0.54f, 0.44f, "Jinnah Avenue Business Hub", "جناح ایونیو بزنس ہب", 33.7136, 73.0630),
                PeshawarLocation("isb_faisal_mosque", "Faisal Mosque", "فیصل مسجد", 0.42f, 0.25f, "Shah Faisal Ave", "شاہ فیصل ایونیو", 33.7297, 73.0372),
                PeshawarLocation("isb_faisal_movers", "Faizabad Bus Adda", "فیض آباد اڈہ", 0.72f, 0.68f, "Faisal Movers / Daewoo", "فیصل موورز / ڈائیوو", 33.6630, 73.0840),
                PeshawarLocation("isb_nust", "NUST University (H-12)", "نسٹ یونیورسٹی (H-12)", 0.28f, 0.74f, "Sector H-12 Campus", "سیکٹر ایچ-12 کیمپس", 33.6425, 72.9905),
                PeshawarLocation("isb_airport", "Islamabad International Airport (ISB)", "اسلام آباد انٹرنیشنل ایئرپورٹ", 0.14f, 0.88f, "International Terminal", "انٹرنیشنل ٹرمینل", 33.5491, 72.8257),
                PeshawarLocation("isb_g9", "Karachi Company (G-9)", "کراچی کمپنی (G-9)", 0.44f, 0.54f, "G-9 Markaz", "جی-9 مرکز", 33.6889, 73.0315),
                PeshawarLocation("isb_tarnol", "Tarnol Town", "ترنول", 0.22f, 0.66f, "GT Road / Sangjani", "جی ٹی روڈ / سنگجانی", 33.6494, 72.9056),
                PeshawarLocation("isb_bhara_kahu", "Bhara Kahu", "بھارہ کہو", 0.82f, 0.28f, "Murree Road", "مری روڈ", 33.7438, 73.1753),
                PeshawarLocation("isb_tarlai", "Tarlai / Lehtrar Rd", "ترلائی / لہتراڑ روڈ", 0.78f, 0.62f, "Rural Islamabad", "اسلام آباد دیہی علاقہ", 33.6350, 73.1490)
            )
        ),
        PakistanCityHub(
            id = "rawalpindi",
            nameEn = "Rawalpindi",
            nameUr = "راولپنڈی",
            province = "Punjab",
            lat = 33.5651,
            lon = 73.0169,
            landmarks = listOf(
                PeshawarLocation("rwp_saddar", "Saddar Rawalpindi", "صدر راولپنڈی", 0.48f, 0.58f, "Kashmir Road / Bank Road", "کشمیر روڈ / بینک روڈ", 33.5975, 73.0537),
                PeshawarLocation("rwp_faizabad", "Faizabad Interchange", "فیض آباد انٹرچینج", 0.68f, 0.26f, "Murree Road Junction", "مری روڈ جنکشن", 33.6631, 73.0843),
                PeshawarLocation("rwp_pirwadhai", "Pirwadhai Bus Stand", "پیرودھائی اڈہ", 0.34f, 0.32f, "Intercity Bus Terminal", "انٹر سٹی بس ٹرمینل", 33.6350, 73.0357),
                PeshawarLocation("rwp_holy_family", "Holy Family Hospital", "ہولی فیملی ہسپتال", 0.58f, 0.38f, "Satellite Town", "سیٹلائٹ ٹاؤن", 33.6393, 73.0715),
                PeshawarLocation("rwp_bahria", "Bahria Town Phase 7", "بحریہ ٹاؤن فیز 7", 0.78f, 0.82f, "GT Road South", "جی ٹی روڈ ساؤتھ", 33.5240, 73.1128),
                PeshawarLocation("rwp_commercial", "Commercial Market", "کمرشل مارکیٹ", 0.60f, 0.36f, "Satellite Town B-Block", "سیٹلائٹ ٹاؤن بی بلاک", 33.6416, 73.0736),
                PeshawarLocation("rwp_station", "Rawalpindi Railway Station", "راولپنڈی ریلوے اسٹیشن", 0.42f, 0.62f, "Station Road", "اسٹیشن روڈ", 33.5882, 73.0445),
                PeshawarLocation("rwp_taxila", "Taxila / Wah Cantt", "ٹیکسلا / واہ کینٹ", 0.14f, 0.18f, "GT Road West", "جی ٹی روڈ", 33.7460, 72.7870),
                PeshawarLocation("rwp_gujar_khan", "Gujar Khan", "گوجر خان", 0.86f, 0.90f, "GT Road Tehsil", "گوجر خان تحصیل", 33.2544, 73.3043),
                PeshawarLocation("rwp_kahuta", "Kahuta Town", "کہوٹہ", 0.88f, 0.58f, "Kahuta Tehsil", "کہوٹہ تحصیل", 33.5918, 73.3874),
                PeshawarLocation("rwp_murree", "Murree Mall Road", "مری مال روڈ", 0.90f, 0.14f, "Hill Station", "مری ہل اسٹیشن", 33.9070, 73.3943)
            )
        ),
        PakistanCityHub(
            id = "lahore",
            nameEn = "Lahore",
            nameUr = "لاہور",
            province = "Punjab",
            lat = 31.5204,
            lon = 74.3587,
            landmarks = listOf(
                PeshawarLocation("lhr_liberty", "Liberty Market (Gulberg)", "لبرٹی مارکیٹ (گلبرگ)", 0.52f, 0.54f, "Gulberg III", "گلبرگ سوم", 31.5110, 74.3435),
                PeshawarLocation("lhr_emporium", "Emporium Mall (Johar Town)", "ایمپوریم مال (جوہر ٹاؤن)", 0.28f, 0.68f, "Abdul Haque Road", "عبدالحق روڈ", 31.4676, 74.2662),
                PeshawarLocation("lhr_jinnah", "Jinnah Hospital", "جناح ہسپتال", 0.36f, 0.60f, "Maulana Shaukat Ali Rd", "مولانا شوکت علی روڈ", 31.4841, 74.2974),
                PeshawarLocation("lhr_thokar", "Thokar Niaz Baig Adda", "ٹھوکر نیاز بیگ اڈہ", 0.16f, 0.72f, "Daewoo / Faisal Movers", "ڈائیوو / فیصل موورز", 31.4718, 74.2421),
                PeshawarLocation("lhr_anarkali", "Anarkali Bazar", "انارکلی بازار", 0.46f, 0.32f, "Mall Road, Old Lahore", "مال روڈ، پرانا لاہور", 31.5681, 74.3106),
                PeshawarLocation("lhr_station", "Lahore Junction Station", "لاہور ریلوے اسٹیشن", 0.58f, 0.24f, "Empress Road", "ایمپریس روڈ", 31.5761, 74.3422),
                PeshawarLocation("lhr_dha", "DHA Phase 5", "ڈی ایچ اے فیز 5", 0.74f, 0.66f, "Ring Road Interchange", "رنگ روڈ انٹرچینج", 31.4618, 74.4079),
                PeshawarLocation("lhr_airport", "Allama Iqbal Airport (LHE)", "علامہ اقبال ایئرپورٹ", 0.80f, 0.54f, "Cantt / Airport Rd", "کینٹ / ایئرپورٹ روڈ", 31.5216, 74.4036),
                PeshawarLocation("lhr_model_town", "Model Town", "ماڈل ٹاؤن", 0.48f, 0.64f, "Ferozepur Road Side", "فیروزپور روڈ", 31.4805, 74.3240),
                PeshawarLocation("lhr_shahdara", "Shahdara Town", "شاہدرہ", 0.42f, 0.14f, "Ravi Bridge / GT Road", "راوی پل / جی ٹی روڈ", 31.6225, 74.2833),
                PeshawarLocation("lhr_raiwind", "Raiwind Town", "رائیونڈ", 0.24f, 0.88f, "Raiwind Road", "رائیونڈ روڈ", 31.2485, 74.2156),
                PeshawarLocation("lhr_bahria", "Bahria Town Lahore", "بحریہ ٹاؤن لاہور", 0.14f, 0.82f, "Canal Bank South", "کینال بینک روڈ", 31.3679, 74.1846)
            )
        ),
        PakistanCityHub(
            id = "karachi",
            nameEn = "Karachi",
            nameUr = "کراچی",
            province = "Sindh",
            lat = 24.8607,
            lon = 67.0011,
            landmarks = listOf(
                PeshawarLocation("khi_clifton", "Clifton Block 2", "کلفٹن بلاک 2", 0.36f, 0.76f, "Seaview / Dolmen Side", "سی ویو / ڈولمین سائیڈ", 24.8138, 67.0299),
                PeshawarLocation("khi_saddar", "Saddar (Empress Market)", "صدر (ایمپریس مارکیٹ)", 0.42f, 0.58f, "Central Karachi", "سنٹرل کراچی", 24.8620, 67.0282),
                PeshawarLocation("khi_aga_khan", "Aga Khan Hospital", "آغا خان ہسپتال", 0.56f, 0.44f, "Stadium Road", "اسٹیڈیم روڈ", 24.8920, 67.0747),
                PeshawarLocation("khi_gulshan", "Gulshan-e-Iqbal", "گلشن اقبال", 0.62f, 0.36f, "University Road", "یونیورسٹی روڈ", 24.9200, 67.0942),
                PeshawarLocation("khi_sohrab_goth", "Sohrab Goth Adda", "سہراب گوٹھ اڈہ", 0.60f, 0.18f, "Super Highway Terminal", "سپر ہائی وے ٹرمینل", 24.9436, 67.0870),
                PeshawarLocation("khi_dha", "DHA Phase 6", "ڈی ایچ اے فیز 6", 0.50f, 0.80f, "Bukhari / Zamzama", "بخاری / زمزمہ", 24.8045, 67.0643),
                PeshawarLocation("khi_cantt", "Cantt Railway Station", "کینٹ ریلوے اسٹیشن", 0.46f, 0.64f, "Dr. Daudpota Road", "ڈاکٹر داؤد پوتہ روڈ", 24.8442, 67.0394),
                PeshawarLocation("khi_airport", "Jinnah Airport (KHI)", "جناح ایئرپورٹ", 0.82f, 0.42f, "Shahrah-e-Faisal", "شاہراہ فیصل", 24.9065, 67.1608)
            )
        ),
        PakistanCityHub(
            id = "mardan",
            nameEn = "Mardan",
            nameUr = "مردان",
            province = "KPK",
            lat = 34.1986,
            lon = 72.0404,
            landmarks = listOf(
                PeshawarLocation("mdn_awkum", "Abdul Wali Khan University Mardan (AWKUM)", "عبدالولی خان یونیورسٹی مردان (AWKUM)", 0.72f, 0.34f, "Garden Campus, Mardan", "گارڈن کیمپس، مردان", 34.2121, 72.0650),
                PeshawarLocation("mdn_sheikh_maltoon", "Sheikh Maltoon Town", "شیخ ملتون ٹاؤن", 0.66f, 0.38f, "Residential Sectors, Mardan", "رہائشی سیکٹرز، مردان", 34.2094, 72.0582),
                PeshawarLocation("mdn_mmc", "Mardan Medical Complex (MMC)", "مردان میڈیکل کمپلیکس (MMC)", 0.64f, 0.42f, "Sheikh Maltoon Road", "شیخ ملتون روڈ", 34.2051, 72.0545),
                PeshawarLocation("mdn_bank_road", "Bank Road Mardan", "بینک روڈ مردان", 0.50f, 0.50f, "Main Mardan City", "مین مردان شہر", 34.1986, 72.0404),
                PeshawarLocation("mdn_par_hoti", "Par Hoti", "پار ہوتی", 0.54f, 0.56f, "Hoti / Mardan East", "ہوتی / مشرقی مردان", 34.1912, 72.0518),
                PeshawarLocation("mdn_takht_bhai", "Takht Bhai", "تخت بھائی", 0.30f, 0.24f, "Malakand Road, Mardan", "مالاکنڈ روڈ، مردان", 34.2946, 71.9396),
                PeshawarLocation("mdn_bakhshali", "Bakhshali", "بخشالی", 0.78f, 0.44f, "Charsadda / Katlang Road", "چارسدہ / کاٹلنگ روڈ", 34.2367, 72.1426),
                PeshawarLocation("mdn_nowshera_road", "Nowshera Road Mardan", "نوشہرہ روڈ مردان", 0.40f, 0.62f, "Main Highway / Mardan Bus Stand", "مین ہائی وے / مردان بس اڈہ", 34.1856, 72.0258),
                PeshawarLocation("mdn_bicket", "Bicket Ganj Bazar", "بکٹ گنج بازار", 0.46f, 0.54f, "Old Bazar, Mardan", "پرانا بازار، مردان", 34.1955, 72.0365)
            )
        ),
        PakistanCityHub(
            id = "faisalabad",
            nameEn = "Faisalabad",
            nameUr = "فیصل آباد",
            province = "Punjab",
            lat = 31.4504,
            lon = 73.1350,
            landmarks = listOf(
                PeshawarLocation("fsd_clock_tower", "Clock Tower (Ghanta Ghar)", "گھنٹہ گھر چوک", 0.50f, 0.48f, "8 Bazars Center", "آٹھ بازار مرکز", 31.4187, 73.0791),
                PeshawarLocation("fsd_dground", "D-Ground (People's Colony)", "ڈی گراؤنڈ", 0.64f, 0.64f, "Commercial Hub", "کمرشل حب", 31.4044, 73.1066),
                PeshawarLocation("fsd_allied", "Allied Hospital", "الائیڈ ہسپتال", 0.36f, 0.34f, "Jail Road", "جیل روڈ", 31.4441, 73.0764),
                PeshawarLocation("fsd_kohinoor", "Kohinoor City", "کوہ نور سٹی", 0.68f, 0.56f, "Jaranwala Road", "جڑانوالہ روڈ", 31.4111, 73.1163),
                PeshawarLocation("fsd_uaf", "Agriculture University (UAF)", "زرعی یونیورسٹی", 0.42f, 0.42f, "Jail Road Campus", "جیل روڈ کیمپس", 31.4293, 73.0725),
                PeshawarLocation("fsd_lory_adda", "General Bus Stand", "جنرل بس اسٹینڈ", 0.44f, 0.60f, "Faisal Movers / Adda", "فیصل موورز / اڈہ", 31.4045, 73.0630)
            )
        ),
        PakistanCityHub(
            id = "multan",
            nameEn = "Multan",
            nameUr = "ملتان",
            province = "Punjab",
            lat = 30.1575,
            lon = 71.5249,
            landmarks = listOf(
                PeshawarLocation("mux_hussain_agahi", "Hussain Agahi Bazar", "حسین آگاہی بازار", 0.48f, 0.54f, "Old City Center", "اندرون شہر", 30.1972, 71.4718),
                PeshawarLocation("mux_nishtar", "Nishtar Hospital", "نشتر ہسپتال", 0.34f, 0.46f, "Nishtar Road", "نشتر روڈ", 30.1007, 71.4449),
                PeshawarLocation("mux_cantt", "Multan Cantt / Mall", "ملتان کینٹ", 0.40f, 0.62f, "Abdali Road", "ابدالی روڈ", 30.1945, 71.4526),
                PeshawarLocation("mux_bzu", "Bahauddin Zakariya Univ.", "بی زیڈ یو یونیورسٹی", 0.66f, 0.22f, "Bosan Road", "بوسن روڈ", 30.2584, 71.5150),
                PeshawarLocation("mux_vehari_chowk", "Vehari Chowk Adda", "وہاڑی چوک اڈہ", 0.72f, 0.74f, "Bus Terminal", "بس ٹرمینل", 30.1650, 71.5162),
                PeshawarLocation("mux_airport", "Multan Airport (MUX)", "ملتان ایئرپورٹ", 0.24f, 0.54f, "Airport Road", "ایئرپورٹ روڈ", 30.1032, 71.4191)
            )
        ),
        PakistanCityHub(
            id = "quetta",
            nameEn = "Quetta",
            nameUr = "کوئٹہ",
            province = "Balochistan",
            lat = 30.1798,
            lon = 66.9750,
            landmarks = listOf(
                PeshawarLocation("uet_jinnah", "Jinnah Road Bazar", "جناح روڈ بازار", 0.50f, 0.50f, "Central Quetta", "مرکز کوئٹہ", 30.1912, 67.0081),
                PeshawarLocation("uet_civil", "Sandeman Civil Hospital", "سول ہسپتال کوئٹہ", 0.54f, 0.46f, "MA Jinnah Road", "ایم اے جناح روڈ", 30.1965, 67.0114),
                PeshawarLocation("uet_liaquat", "Liaquat Bazar", "لیاقت بازار", 0.48f, 0.54f, "Main Shopping Area", "مرکزی مارکیٹ", 30.1869, 67.0063),
                PeshawarLocation("uet_uob", "University of Balochistan", "بلوچستان یونیورسٹی", 0.36f, 0.66f, "Sariab Road", "سریاب روڈ", 30.1642, 66.9896),
                PeshawarLocation("uet_station", "Quetta Railway Station", "کوئٹہ ریلوے اسٹیشن", 0.46f, 0.48f, "Station Road", "اسٹیشن روڈ", 30.1930, 66.9950),
                PeshawarLocation("uet_airport", "Quetta Airport (UET)", "کوئٹہ ایئرپورٹ", 0.26f, 0.22f, "Samungli Road", "سموگلی روڈ", 30.2514, 66.9378)
            )
        ),
        PakistanCityHub(
            id = "swat",
            nameEn = "Swat",
            nameUr = "سوات",
            province = "KPK",
            lat = 34.7717,
            lon = 72.3602,
            landmarks = listOf(
                PeshawarLocation("swt_mingora", "Green Chowk (Mingora)", "گرین چوک (مینگورہ)", 0.50f, 0.52f, "Central Mingora", "مینگورہ بازار", 34.7765, 72.3612),
                PeshawarLocation("swt_saidu_hosp", "Saidu Teaching Hospital", "سیدو ٹیچنگ ہسپتال", 0.44f, 0.66f, "Saidu Sharif", "سیدو شریف", 34.7495, 72.3568),
                PeshawarLocation("swt_adda", "Mingora General Bus Stand", "مینگورہ بس اڈہ", 0.36f, 0.58f, "GT Road Terminal", "جی ٹی روڈ ٹرمینل", 34.7710, 72.3455),
                PeshawarLocation("swt_fiza_ghat", "Fizagat Park", "فضاگٹ پارک", 0.56f, 0.28f, "Swat River View", "دریائے سوات کنارے", 34.8058, 72.3698),
                PeshawarLocation("swt_uop", "University of Swat", "یونیورسٹی آف سوات", 0.66f, 0.36f, "Charbagh Road", "چاربغ روڈ", 34.8231, 72.4106)
            )
        ),
        PakistanCityHub(
            id = "kurram",
            nameEn = "Kurram",
            nameUr = "کرم",
            province = "KPK",
            lat = 33.8992,
            lon = 70.1008,
            landmarks = listOf(
                PeshawarLocation("krm_parachinar", "Parachinar Bazar", "پاراچنار بازار", 0.42f, 0.34f, "Upper Kurram Center", "اپر کرم مرکز", 33.8992, 70.1008),
                PeshawarLocation("krm_sadda", "Sadda Bazar", "صدہ بازار", 0.62f, 0.56f, "Lower Kurram Hub", "لوئر کرم مرکز", 33.7024, 70.3249),
                PeshawarLocation("krm_alizai", "Alizai", "علیزئی", 0.68f, 0.64f, "Lower Kurram Tehsil", "لوئر کرم تحصیل", 33.5416, 70.3547),
                PeshawarLocation("krm_shalozan", "Shalozan Village", "شالوزان گاؤں", 0.38f, 0.26f, "Near Parachinar, Upper Kurram", "نزد پاراچنار، اپر کرم", 33.9438, 70.0680),
                PeshawarLocation("krm_zeran", "Zeran Village", "زیران گاؤں", 0.46f, 0.28f, "Upper Kurram Village", "اپر کرم گاؤں", 33.9308, 70.1445),
                PeshawarLocation("krm_pewar", "Pewar Village", "پیواڑ گاؤں", 0.28f, 0.30f, "Upper Kurram", "اپر کرم", 33.9369, 69.9850),
                PeshawarLocation("krm_tari_mangal", "Tari Mangal", "تری منگل", 0.10f, 0.32f, "Kurram Border Town", "کرم سرحدی قصبہ", 33.9240, 69.9140),
                PeshawarLocation("krm_bagan", "Bagan Village", "بگن گاؤں", 0.72f, 0.68f, "Lower Kurram", "لوئر کرم", 33.5050, 70.3910),
                PeshawarLocation("krm_tindo", "Tindo Village", "ٹنڈو گاؤں", 0.54f, 0.46f, "Central Kurram", "سنٹرل کرم", 33.8020, 70.2190),
                PeshawarLocation("krm_dhq", "DHQ Hospital Parachinar", "ڈی ایچ کیو ہسپتال پاراچنار", 0.43f, 0.36f, "Hospital Road, Parachinar", "ہسپتال روڈ، پاراچنار", 33.8965, 70.0955),
                PeshawarLocation("krm_kirman", "Kirman Village", "کرمان گاؤں", 0.52f, 0.34f, "Upper Kurram Valley", "اپر کرم وادی", 33.9040, 70.1020),
                PeshawarLocation("krm_balishkhel", "Balishkhel", "بالش خیل", 0.58f, 0.50f, "Kurram Main Road", "کرم مین روڈ", 33.7600, 70.2820),
                PeshawarLocation("krm_malana", "Malana Village", "ملانہ گاؤں", 0.40f, 0.40f, "Upper Kurram", "اپر کرم", 33.8680, 70.0720),
                PeshawarLocation("krm_dogar", "Dogar (Central Kurram)", "دوگر (سنٹرل کرم)", 0.66f, 0.48f, "Central Kurram Tehsil", "سنٹرل کرم تحصیل", 33.7880, 70.4220)
            )
        ),
        PakistanCityHub(
            id = "hangu",
            nameEn = "Hangu",
            nameUr = "ہنگو",
            province = "KPK",
            lat = 33.5320,
            lon = 71.0595,
            landmarks = listOf(
                PeshawarLocation("hng_bazar", "Hangu Main Bazar", "ہنگو مین بازار", 0.56f, 0.50f, "District Hangu Center", "ضلع ہنگو مرکز", 33.5320, 71.0595),
                PeshawarLocation("hng_thall", "Thall (Tall) Bazar", "ٹل بازار (ہنگو)", 0.18f, 0.62f, "Kurram Gateway Town", "کرم روڈ جنکشن", 33.3646, 70.5480),
                PeshawarLocation("hng_doaba", "Doaba Village", "دوآبہ گاؤں", 0.34f, 0.56f, "Thall-Hangu Road", "ٹل ہنگو روڈ", 33.4240, 70.7420),
                PeshawarLocation("hng_kahi", "Kahi Village", "کاہی گاؤں", 0.46f, 0.52f, "Hangu District", "ضلع ہنگو", 33.5110, 70.9350),
                PeshawarLocation("hng_togh_sarai", "Togh Sarai", "توغ سرائے", 0.64f, 0.46f, "Near Hangu", "نزد ہنگو", 33.5410, 71.1320),
                PeshawarLocation("hng_usterzai", "Usterzai Village", "استرزئی گاؤں", 0.72f, 0.48f, "Kohat-Hangu Road", "کوہاٹ ہنگو روڈ", 33.5470, 71.2240),
                PeshawarLocation("hng_naryab", "Naryab Village", "نریاب گاؤں", 0.28f, 0.66f, "Hangu Tehsil", "ہنگو تحصیل", 33.3620, 70.6650),
                PeshawarLocation("hng_dhq", "DHQ Hospital Hangu", "ڈی ایچ کیو ہسپتال ہنگو", 0.55f, 0.52f, "Main Road Hangu", "مین روڈ ہنگو", 33.5280, 71.0510),
                PeshawarLocation("hng_adda", "Hangu General Bus Stand", "ہنگو بس اڈہ", 0.58f, 0.54f, "Kohat / Thall Coaches", "کوہاٹ / ٹل کوچ اسٹینڈ", 33.5302, 71.0690)
            )
        ),
        PakistanCityHub(
            id = "kohat",
            nameEn = "Kohat",
            nameUr = "کوہاٹ",
            province = "KPK",
            lat = 33.5889,
            lon = 71.4429,
            landmarks = listOf(
                PeshawarLocation("kht_bazar", "Kohat Main Bazar", "کوہاٹ مین بازار", 0.50f, 0.50f, "Tehsil Gate / City Center", "تحصیل گیٹ / مرکز", 33.5889, 71.4429),
                PeshawarLocation("kht_kda", "KDA Kohat", "کے ڈی اے کوہاٹ", 0.62f, 0.42f, "KDA Teaching Hospital", "کے ڈی اے ہسپتال", 33.5750, 71.4640),
                PeshawarLocation("kht_kust", "KUST University", "کسٹ یونیورسٹی", 0.36f, 0.64f, "Bannu Road Campus", "بنوں روڈ کیمپس", 33.5250, 71.4420),
                PeshawarLocation("kht_adda", "Kohat General Bus Stand", "کوہاٹ بس اڈہ", 0.54f, 0.56f, "Rawalpindi / Hangu / Peshawar", "راولپنڈی / ہنگو / پشاور", 33.5810, 71.4560),
                PeshawarLocation("kht_lachi", "Lachi Town", "لاچی قصبہ", 0.48f, 0.78f, "Indus Highway", "انڈس ہائی وے", 33.3850, 71.3390)
            )
        ),
        PakistanCityHub(
            id = "nowshera",
            nameEn = "Nowshera",
            nameUr = "نوشہرہ",
            province = "KPK",
            lat = 34.0153,
            lon = 71.9747,
            landmarks = listOf(
                PeshawarLocation("nsr_cantt", "Nowshera Cantt", "نوشہرہ کینٹ", 0.50f, 0.50f, "GT Road Center", "جی ٹی روڈ مرکز", 34.0153, 71.9747),
                PeshawarLocation("nsr_pabbi", "Pabbi Bazar", "پبی بازار", 0.28f, 0.52f, "Pabbi Tehsil", "پبی تحصیل", 34.0094, 71.7972),
                PeshawarLocation("nsr_akora", "Akora Khattak", "اکوڑہ خٹک", 0.74f, 0.48f, "GT Road Town", "جی ٹی روڈ قصبہ", 34.0020, 72.1260),
                PeshawarLocation("nsr_jahangira", "Jehangira", "جہانگیرہ", 0.84f, 0.46f, "Swabi / Attock Side", "صوابی / اٹک سائیڈ", 33.9670, 72.2120)
            )
        ),
        PakistanCityHub(
            id = "charsadda",
            nameEn = "Charsadda",
            nameUr = "چارسدہ",
            province = "KPK",
            lat = 34.1495,
            lon = 71.7428,
            landmarks = listOf(
                PeshawarLocation("chd_main", "Charsadda Main Bazar", "چارسدہ مین بازار", 0.50f, 0.50f, "City Center", "شہر مرکز", 34.1495, 71.7428),
                PeshawarLocation("chd_tangi", "Tangi Tehsil", "تنگی تحصیل", 0.44f, 0.26f, "Charsadda District", "ضلع چارسدہ", 34.3005, 71.6525),
                PeshawarLocation("chd_shabqadar", "Shabqadar", "شبقدر", 0.28f, 0.48f, "Shabqadar Bazar", "شبقدر بازار", 34.2160, 71.5640),
                PeshawarLocation("chd_utmanzai", "Utmanzai", "اتمانزئی", 0.56f, 0.44f, "Charsadda Town", "چارسدہ قصبہ", 34.1870, 71.7630)
            )
        ),
        PakistanCityHub(
            id = "abbottabad",
            nameEn = "Abbottabad",
            nameUr = "ایبٹ آباد",
            province = "KPK",
            lat = 34.1688,
            lon = 73.2215,
            landmarks = listOf(
                PeshawarLocation("abt_fawara", "Fawara Chowk", "فوارہ چوک", 0.50f, 0.52f, "Main Bazar Abbottabad", "مین بازار ایبٹ آباد", 34.1494, 73.2192),
                PeshawarLocation("abt_amc", "Ayub Medical Complex", "ایوب میڈیکل کمپلیکس", 0.58f, 0.34f, "Mansehra Road", "مانسہرہ روڈ", 34.1984, 73.2414),
                PeshawarLocation("abt_comsats", "COMSATS University", "کامسیٹس یونیورسٹی", 0.60f, 0.30f, "Tobe Camp Road", "ٹوب کیمپ روڈ", 34.1989, 73.2450),
                PeshawarLocation("abt_havelian", "Havelian Town", "حویلیاں قصبہ", 0.40f, 0.72f, "Hazara Motorway", "ہزارہ موٹروے", 34.0528, 73.1572)
            )
        ),
        PakistanCityHub(
            id = "swabi",
            nameEn = "Swabi",
            nameUr = "صوابی",
            province = "KPK",
            lat = 34.1202,
            lon = 72.4698,
            landmarks = listOf(
                PeshawarLocation("swb_bazar", "Swabi Main Bazar", "صوابی مین بازار", 0.50f, 0.50f, "District Swabi Center", "ضلع صوابی مرکز", 34.1202, 72.4698),
                PeshawarLocation("swb_topi", "Topi / GIKI", "ٹوپی / جی آئی کے آئی", 0.74f, 0.62f, "GIK Institute", "جی آئی کے انسٹیٹیوٹ", 34.0706, 72.6426),
                PeshawarLocation("swb_lahor", "Chota Lahor", "چھوٹا لاہور", 0.34f, 0.58f, "Lahor Tehsil", "لاہور تحصیل", 34.0439, 72.3694),
                PeshawarLocation("swb_razar", "Razar Tehsil", "رزڑ تحصیل", 0.38f, 0.34f, "Shewa Adda", "شیوہ اڈہ", 34.2340, 72.3560)
            )
        ),
        PakistanCityHub(
            id = "bannu",
            nameEn = "Bannu",
            nameUr = "بنوں",
            province = "KPK",
            lat = 32.9889,
            lon = 70.6056,
            landmarks = listOf(
                PeshawarLocation("bnu_chowk", "Bannu Chowk / Bazar", "بنوں چوک / بازار", 0.50f, 0.50f, "City Center", "شہر مرکز", 32.9889, 70.6056),
                PeshawarLocation("bnu_dhq", "DHQ Hospital Bannu", "ڈی ایچ کیو ہسپتال بنوں", 0.46f, 0.56f, "Township Road", "ٹاؤن شپ روڈ", 32.9800, 70.6140),
                PeshawarLocation("bnu_domel", "Domel Village", "ڈومیل گاؤں", 0.38f, 0.44f, "Bannu-Kohat Road", "بنوں کوہاٹ روڈ", 33.0400, 70.5120),
                PeshawarLocation("bnu_lakki", "Lakki Marwat", "لکی مروت", 0.68f, 0.72f, "Indus Highway", "انڈس ہائی وے", 32.6079, 70.9114)
            )
        ),
        PakistanCityHub(
            id = "di_khan",
            nameEn = "D.I. Khan",
            nameUr = "ڈیرہ اسماعیل خان",
            province = "KPK",
            lat = 31.8326,
            lon = 70.9024,
            landmarks = listOf(
                PeshawarLocation("dik_bazar", "Circular Road Bazar", "سرکلر روڈ بازار", 0.50f, 0.50f, "D.I. Khan Center", "ڈیرہ مرکز", 31.8326, 70.9024),
                PeshawarLocation("dik_gomal", "Gomal University", "گومل یونیورسٹی", 0.36f, 0.68f, "Indus Highway", "انڈس ہائی وے", 31.7160, 70.8240),
                PeshawarLocation("dik_tank", "Tank Town", "ٹانک قصبہ", 0.24f, 0.38f, "Tank District", "ضلع ٹانک", 32.2217, 70.3793),
                PeshawarLocation("dik_paharpur", "Paharpur", "پہاڑ پور", 0.64f, 0.28f, "D.I. Khan Tehsil", "ڈیرہ تحصیل", 32.1030, 70.9710)
            )
        ),
        PakistanCityHub(
            id = "karak",
            nameEn = "Karak",
            nameUr = "کرک",
            province = "KPK",
            lat = 33.1163,
            lon = 71.0935,
            landmarks = listOf(
                PeshawarLocation("krk_bazar", "Karak Main Bazar", "کرک مین بازار", 0.50f, 0.50f, "District Karak Center", "ضلع کرک مرکز", 33.1163, 71.0935),
                PeshawarLocation("krk_takht", "Takht-e-Nasrati", "تخت نصرتی", 0.42f, 0.62f, "Karak Tehsil", "کرک تحصیل", 33.0160, 71.0220),
                PeshawarLocation("krk_banda", "Banda Daud Shah", "بانڈہ داؤد شاہ", 0.56f, 0.30f, "Karak-Kohat Road", "کرک کوہاٹ روڈ", 33.2740, 71.1860)
            )
        ),
        PakistanCityHub(
            id = "mansehra",
            nameEn = "Mansehra",
            nameUr = "مانسہرہ",
            province = "KPK",
            lat = 34.3313,
            lon = 73.1980,
            landmarks = listOf(
                PeshawarLocation("mns_bazar", "Mansehra Main Bazar", "مانسہرہ مین بازار", 0.50f, 0.50f, "District Mansehra Center", "ضلع مانسہرہ مرکز", 34.3313, 73.1980),
                PeshawarLocation("mns_balakot", "Balakot Town", "بالاکوٹ", 0.66f, 0.36f, "Kaghan / Naran Road", "کاغان / ناران روڈ", 34.5477, 73.3519),
                PeshawarLocation("mns_oghi", "Oghi Bazar", "اوگی بازار", 0.32f, 0.42f, "Oghi Tehsil", "اوگی تحصیل", 34.5020, 73.0120),
                PeshawarLocation("mns_naran", "Naran / Kaghan", "ناران / کاغان", 0.80f, 0.16f, "Upper Kaghan Valley", "وادی کاغان", 34.9093, 73.6507)
            )
        ),
        PakistanCityHub(
            id = "haripur",
            nameEn = "Haripur",
            nameUr = "ہری پور",
            province = "KPK",
            lat = 33.9942,
            lon = 72.9333,
            landmarks = listOf(
                PeshawarLocation("hrp_bazar", "Haripur Main Bazar", "ہری پور مین بازار", 0.50f, 0.50f, "District Haripur Center", "ضلع ہری پور مرکز", 33.9942, 72.9333),
                PeshawarLocation("hrp_ghazi", "Ghazi / Tarbela", "غازی / تربیلا", 0.24f, 0.48f, "Tarbela Dam Side", "تربیلا ڈیم سائیڈ", 34.0120, 72.6480),
                PeshawarLocation("hrp_khanpur", "Khanpur Town", "خانپور قصبہ", 0.56f, 0.72f, "Khanpur Dam Road", "خانپور ڈیم روڈ", 33.8050, 72.9380),
                PeshawarLocation("hrp_hattar", "Hattar Industrial", "حطار انڈسٹریل", 0.44f, 0.70f, "Hattar / Taxila Road", "حطار / ٹیکسلا روڈ", 33.8540, 72.8520)
            )
        ),
        PakistanCityHub(
            id = "malakand",
            nameEn = "Malakand",
            nameUr = "مالاکنڈ",
            province = "KPK",
            lat = 34.5656,
            lon = 71.9304,
            landmarks = listOf(
                PeshawarLocation("mlk_batkhela", "Batkhela Bazar", "بٹ خیلہ بازار", 0.50f, 0.46f, "Malakand Center", "مالاکنڈ مرکز", 34.6178, 71.9722),
                PeshawarLocation("mlk_dargai", "Dargai Town", "درگئی قصبہ", 0.46f, 0.68f, "Dargai Tehsil", "درگئی تحصیل", 34.5045, 71.8940),
                PeshawarLocation("mlk_thana", "Thana Village", "تھانہ گاؤں", 0.62f, 0.42f, "Near Batkhela", "نزد بٹ خیلہ", 34.6360, 72.0750),
                PeshawarLocation("mlk_sakhakot", "Sakhakot Bazar", "سخاکوٹ بازار", 0.44f, 0.72f, "Malakand Road", "مالاکنڈ روڈ", 34.4320, 71.9080)
            )
        ),
        PakistanCityHub(
            id = "buner",
            nameEn = "Buner",
            nameUr = "بونیر",
            province = "KPK",
            lat = 34.5130,
            lon = 72.4870,
            landmarks = listOf(
                PeshawarLocation("bnr_daggar", "Daggar Bazar", "ڈگر بازار", 0.50f, 0.50f, "District Buner HQ", "ضلع بونیر مرکز", 34.5130, 72.4870),
                PeshawarLocation("bnr_pirbaba", "Pir Baba", "پیر بابا", 0.42f, 0.36f, "Gagra Tehsil", "گاگرہ تحصیل", 34.5520, 72.4410),
                PeshawarLocation("bnr_sawari", "Sawari Bazar", "سواڑی بازار", 0.46f, 0.54f, "Central Buner", "سنٹرل بونیر", 34.4960, 72.4780),
                PeshawarLocation("bnr_totalai", "Totalai / Khudukhel", "ٹوٹالئی / خدوخیل", 0.66f, 0.68f, "Lower Buner", "لوئر بونیر", 34.3310, 72.5210)
            )
        ),
        PakistanCityHub(
            id = "lower_dir",
            nameEn = "Lower Dir",
            nameUr = "لوئر دیر",
            province = "KPK",
            lat = 34.8280,
            lon = 71.8410,
            landmarks = listOf(
                PeshawarLocation("ldr_timergara", "Timergara Bazar", "تیمرگرہ بازار", 0.50f, 0.48f, "Lower Dir HQ", "لوئر دیر مرکز", 34.8280, 71.8410),
                PeshawarLocation("ldr_chakdara", "Chakdara", "چکدرہ", 0.68f, 0.72f, "University of Malakand", "یونیورسٹی آف مالاکنڈ", 34.6510, 72.0250),
                PeshawarLocation("ldr_samarbagh", "Samarbagh", "ثمر باغ", 0.28f, 0.44f, "Samarbagh Tehsil", "ثمر باغ تحصیل", 34.9170, 71.6310),
                PeshawarLocation("ldr_balambat", "Balambat / Khall", "بلامبٹ / خال", 0.44f, 0.42f, "Lower Dir Road", "لوئر دیر روڈ", 34.8420, 71.8050)
            )
        ),
        PakistanCityHub(
            id = "upper_dir",
            nameEn = "Upper Dir",
            nameUr = "اپر دیر",
            province = "KPK",
            lat = 35.2074,
            lon = 71.8768,
            landmarks = listOf(
                PeshawarLocation("udr_dir", "Dir Khas Bazar", "دیر خاص بازار", 0.50f, 0.46f, "Upper Dir HQ", "اپر دیر مرکز", 35.2074, 71.8768),
                PeshawarLocation("udr_sharingal", "Sharingal (SBBU)", "شرینگل یونیورسٹی", 0.66f, 0.36f, "Kumrat Valley Side", "کمراٹ ویلی سائیڈ", 35.2800, 72.0080),
                PeshawarLocation("udr_wari", "Wari Town", "واڑی قصبہ", 0.56f, 0.66f, "Wari Tehsil", "واڑی تحصیل", 34.9960, 72.0430),
                PeshawarLocation("udr_barawal", "Barawal", "براول", 0.28f, 0.52f, "Barawal Bandi", "براول بانڈی", 35.1190, 71.6530)
            )
        ),
        PakistanCityHub(
            id = "chitral",
            nameEn = "Chitral",
            nameUr = "چترال",
            province = "KPK",
            lat = 35.8518,
            lon = 71.7864,
            landmarks = listOf(
                PeshawarLocation("ctl_town", "Chitral Main Bazar", "چترال مین بازار", 0.50f, 0.50f, "Lower Chitral Center", "لوئر چترال مرکز", 35.8518, 71.7864),
                PeshawarLocation("ctl_drosh", "Drosh Town", "دروش قصبہ", 0.42f, 0.72f, "Lowari Tunnel Road", "لواری ٹنل روڈ", 35.5656, 71.8050),
                PeshawarLocation("ctl_booni", "Booni (Upper Chitral)", "بونی (اپر چترال)", 0.72f, 0.28f, "Upper Chitral HQ", "اپر چترال مرکز", 36.2564, 72.2572),
                PeshawarLocation("ctl_garam_chashma", "Garam Chashma", "گرم چشمہ", 0.26f, 0.42f, "Chitral Valley", "وادی چترال", 35.9940, 71.5640)
            )
        ),
        PakistanCityHub(
            id = "shangla",
            nameEn = "Shangla",
            nameUr = "شانگلہ",
            province = "KPK",
            lat = 34.9000,
            lon = 72.6000,
            landmarks = listOf(
                PeshawarLocation("sng_alpuri", "Alpuri Bazar", "الپوری بازار", 0.50f, 0.50f, "District Shangla HQ", "ضلع شانگلہ مرکز", 34.9016, 72.6330),
                PeshawarLocation("sng_besham", "Besham City", "بشام شہر", 0.78f, 0.46f, "KKH / Indus Side", "شاہراہ قراقرم", 34.9295, 72.8758),
                PeshawarLocation("sng_puran", "Puran Tehsil", "پورن تحصیل", 0.34f, 0.62f, "Lower Shangla", "لوئر شانگلہ", 34.7240, 72.6580),
                PeshawarLocation("sng_chakesar", "Chakesar", "چکیسر", 0.62f, 0.64f, "Shangla Village", "شانگلہ گاؤں", 34.7770, 72.7710)
            )
        ),
        PakistanCityHub(
            id = "battagram",
            nameEn = "Battagram",
            nameUr = "بٹگرام",
            province = "KPK",
            lat = 34.6770,
            lon = 73.0250,
            landmarks = listOf(
                PeshawarLocation("btg_bazar", "Battagram Bazar", "بٹگرام بازار", 0.50f, 0.50f, "District Battagram HQ", "ضلع بٹگرام مرکز", 34.6770, 73.0250),
                PeshawarLocation("btg_thakot", "Thakot", "تھاکوٹ", 0.34f, 0.54f, "KKH Bridge", "تھاکوٹ پل", 34.7860, 72.9310),
                PeshawarLocation("btg_allai", "Allai (Banna)", "الائی (بنہ)", 0.44f, 0.30f, "Allai Tehsil", "الائی تحصیل", 34.8190, 73.0630)
            )
        ),
        PakistanCityHub(
            id = "kohistan",
            nameEn = "Kohistan",
            nameUr = "کوہستان",
            province = "KPK",
            lat = 35.2580,
            lon = 73.2370,
            landmarks = listOf(
                PeshawarLocation("khs_dasu", "Dasu (Upper Kohistan)", "داسو (اپر کوہستان)", 0.56f, 0.32f, "KKH / Dasu HQ", "داسو مرکز", 35.2580, 73.2370),
                PeshawarLocation("khs_pattan", "Pattan (Lower Kohistan)", "پتن (لوئر کوہستان)", 0.44f, 0.62f, "Lower Kohistan HQ", "پتن مرکز", 35.1110, 73.0080),
                PeshawarLocation("khs_palas", "Kolai-Palas", "کولئی پالس", 0.62f, 0.68f, "Kolai-Palas District", "ضلع کولئی پالس", 35.0390, 73.1120)
            )
        ),
        PakistanCityHub(
            id = "torghar",
            nameEn = "Torghar",
            nameUr = "تورغر",
            province = "KPK",
            lat = 34.5680,
            lon = 72.8110,
            landmarks = listOf(
                PeshawarLocation("trg_judba", "Judba Bazar", "جدبہ بازار", 0.50f, 0.50f, "District Torghar HQ", "ضلع تورغر مرکز", 34.5680, 72.8110),
                PeshawarLocation("trg_khander", "Khander / Hassanzai", "خندیر / حسن زئی", 0.40f, 0.58f, "Torghar Village", "تورغر گاؤں", 34.5250, 72.7710)
            )
        ),
        PakistanCityHub(
            id = "khyber",
            nameEn = "Khyber",
            nameUr = "ضلع خیبر",
            province = "KPK",
            lat = 34.0000,
            lon = 71.3700,
            landmarks = listOf(
                PeshawarLocation("khy_jamrud", "Jamrud Bazar", "جمرود بازار", 0.72f, 0.48f, "Bab-e-Khyber", "باب خیبر", 34.0000, 71.3700),
                PeshawarLocation("khy_landikotal", "Landi Kotal", "لنڈی کوتل", 0.34f, 0.38f, "Khyber Pass", "درہ خیبر", 34.0980, 71.1450),
                PeshawarLocation("khy_bara", "Bara Bazar", "باڑہ بازار", 0.66f, 0.66f, "Bara Tehsil", "باڑہ تحصیل", 33.9220, 71.4660),
                PeshawarLocation("khy_torkham", "Torkham Border", "طورخم بارڈر", 0.22f, 0.34f, "Landi Kotal / Torkham", "طورخم سرحد", 34.1220, 71.0960)
            )
        ),
        PakistanCityHub(
            id = "mohmand",
            nameEn = "Mohmand",
            nameUr = "مہمند",
            province = "KPK",
            lat = 34.3310,
            lon = 71.3890,
            landmarks = listOf(
                PeshawarLocation("mhm_ghalanai", "Ghalanai Bazar", "غلانئی بازار", 0.50f, 0.50f, "District Mohmand HQ", "ضلع مہمند مرکز", 34.3310, 71.3890),
                PeshawarLocation("mhm_ekka", "Ekkaghund", "اکا خند", 0.64f, 0.66f, "Mohmand Road", "مہمند روڈ", 34.2340, 71.5010),
                PeshawarLocation("mhm_yakaghund", "Yakaghund", "یکہ غنڈ", 0.58f, 0.58f, "Mohmand Tehsil", "مہمند تحصیل", 34.2940, 71.4380)
            )
        ),
        PakistanCityHub(
            id = "bajaur",
            nameEn = "Bajaur",
            nameUr = "باجوڑ",
            province = "KPK",
            lat = 34.7370,
            lon = 71.5070,
            landmarks = listOf(
                PeshawarLocation("bjr_khar", "Khar Bazar", "خار بازار", 0.50f, 0.50f, "District Bajaur HQ", "ضلع باجوڑ مرکز", 34.7370, 71.5070),
                PeshawarLocation("bjr_inayat", "Inayat Killi", "عنایت کلی", 0.44f, 0.44f, "Main Bajaur Market", "مین باجوڑ مارکیٹ", 34.7630, 71.4660),
                PeshawarLocation("bjr_nawagai", "Nawagai", "ناوگئی", 0.36f, 0.62f, "Nawagai Tehsil", "ناوگئی تحصیل", 34.6710, 71.3090),
                PeshawarLocation("bjr_mamund", "Mamund / Loey Mamund", "ماموند", 0.32f, 0.38f, "Bajaur Villages", "باجوڑ گاؤں", 34.8120, 71.3620)
            )
        ),
        PakistanCityHub(
            id = "orakzai",
            nameEn = "Orakzai",
            nameUr = "اورکزئی",
            province = "KPK",
            lat = 33.7190,
            lon = 71.0310,
            landmarks = listOf(
                PeshawarLocation("ork_kalaya", "Kalaya Bazar", "کلایہ بازار", 0.56f, 0.58f, "Lower Orakzai", "لوئر اورکزئی", 33.7020, 71.1320),
                PeshawarLocation("ork_ghiljo", "Ghiljo (Upper Orakzai)", "غلجو (اپر اورکزئی)", 0.42f, 0.40f, "Upper Orakzai HQ", "اپر اورکزئی مرکز", 33.7360, 70.9220),
                PeshawarLocation("ork_daburi", "Daburi / Mamozai", "ڈبوری / ماموزئی", 0.34f, 0.36f, "Central Orakzai", "سنٹرل اورکزئی", 33.7480, 70.7990)
            )
        ),
        PakistanCityHub(
            id = "north_waziristan",
            nameEn = "North Waziristan",
            nameUr = "شمالی وزیرستان",
            province = "KPK",
            lat = 33.0005,
            lon = 70.0680,
            landmarks = listOf(
                PeshawarLocation("nwr_miranshah", "Miranshah Bazar", "میرانشاہ بازار", 0.44f, 0.46f, "North Waziristan HQ", "شمالی وزیرستان مرکز", 33.0005, 70.0680),
                PeshawarLocation("nwr_mirali", "Mir Ali Bazar", "میر علی بازار", 0.64f, 0.52f, "Bannu Road", "بنوں روڈ", 32.9520, 70.2780),
                PeshawarLocation("nwr_razmak", "Razmak", "رزمک", 0.38f, 0.72f, "Razmak Tehsil", "رزمک تحصیل", 32.7240, 69.8450)
            )
        ),
        PakistanCityHub(
            id = "south_waziristan",
            nameEn = "South Waziristan",
            nameUr = "جنوبی وزیرستان",
            province = "KPK",
            lat = 32.2990,
            lon = 69.5750,
            landmarks = listOf(
                PeshawarLocation("swr_wana", "Wana Bazar", "وانا بازار", 0.36f, 0.58f, "Lower South Waziristan", "وانا مرکز", 32.2990, 69.5750),
                PeshawarLocation("swr_makeen", "Makeen / Ladha", "مکین / لدھا", 0.54f, 0.36f, "Upper South Waziristan", "مکین تحصیل", 32.6170, 69.8390),
                PeshawarLocation("swr_sararogha", "Sararogha", "سراروغہ", 0.62f, 0.52f, "Tank-Waziristan Road", "سراروغہ تحصیل", 32.4560, 70.0360)
            )
        ),
        PakistanCityHub(
            id = "lakki_marwat",
            nameEn = "Lakki Marwat",
            nameUr = "لکی مروت",
            province = "KPK",
            lat = 32.6079,
            lon = 70.9114,
            landmarks = listOf(
                PeshawarLocation("lkm_city", "Lakki Marwat Bazar", "لکی مروت بازار", 0.50f, 0.50f, "District HQ", "ضلع لکی مروت مرکز", 32.6079, 70.9114),
                PeshawarLocation("lkm_naurang", "Serai Naurang", "سرائے نورنگ", 0.42f, 0.32f, "Indus Highway", "انڈس ہائی وے", 32.8260, 70.7810),
                PeshawarLocation("lkm_ghaznikhel", "Ghazni Khel", "غزنی خیل", 0.56f, 0.60f, "Lakki Village", "لکی گاؤں", 32.5170, 70.8790)
            )
        ),
        PakistanCityHub(
            id = "tank",
            nameEn = "Tank",
            nameUr = "ٹانک",
            province = "KPK",
            lat = 32.2217,
            lon = 70.3793,
            landmarks = listOf(
                PeshawarLocation("tnk_bazar", "Tank Main Bazar", "ٹانک مین بازار", 0.50f, 0.50f, "District Tank HQ", "ضلع ٹانک مرکز", 32.2217, 70.3793),
                PeshawarLocation("tnk_jandola", "Jandola", "جنڈولہ", 0.34f, 0.34f, "Waziristan Gateway", "جنڈولہ قصبہ", 32.3330, 70.1180),
                PeshawarLocation("tnk_gomal", "Gomal Bazar", "گومل بازار", 0.38f, 0.64f, "Gomal Zam Road", "گومل زام روڈ", 32.0940, 70.1790)
            )
        ),
        PakistanCityHub(
            id = "sargodha",
            nameEn = "Sargodha",
            nameUr = "سرگودھا",
            province = "Punjab",
            lat = 32.0836,
            lon = 72.6711,
            landmarks = listOf(
                PeshawarLocation("sgd_katchery", "Katchery Bazar", "کچہری بازار", 0.50f, 0.50f, "Central Sargodha", "مرکز سرگودھا", 32.0836, 72.6711),
                PeshawarLocation("sgd_uos", "University of Sargodha", "سرگودھا یونیورسٹی", 0.56f, 0.44f, "University Road", "یونیورسٹی روڈ", 32.0715, 72.6815),
                PeshawarLocation("sgd_dhq", "DHQ Teaching Hospital", "ڈی ایچ کیو ہسپتال سرگودھا", 0.44f, 0.46f, "Hospital Road", "ہسپتال روڈ", 32.0804, 72.6650),
                PeshawarLocation("sgd_satellite", "Satellite Town", "سیٹلائٹ ٹاؤن", 0.58f, 0.56f, "Commercial Area", "کمرشل ایریا", 32.0630, 72.6880),
                PeshawarLocation("sgd_adda", "General Bus Stand (Adda)", "جنرل بس اسٹینڈ سرگودھا", 0.42f, 0.58f, "Faisal Movers / Coaches", "فیصل موورز / کوچ اسٹینڈ", 32.0695, 72.6585),
                PeshawarLocation("sgd_bhalwal", "Bhalwal Town", "بھلوال", 0.68f, 0.28f, "Motorway M-2 Interchange", "موٹروے ایم-2", 32.2653, 72.8981),
                PeshawarLocation("sgd_shahpur", "Shahpur Town", "شاہ پور", 0.28f, 0.34f, "Shahpur Tehsil", "شاہ پور تحصیل", 32.2683, 72.4689),
                PeshawarLocation("sgd_sillanwali", "Sillanwali", "سلانوالی", 0.38f, 0.78f, "Sillanwali Tehsil", "سلانوالی تحصیل", 31.8260, 72.5410),
                PeshawarLocation("sgd_kot_momin", "Kot Momin", "کوٹ مومن", 0.80f, 0.46f, "M-2 Motorway", "کوٹ مومن موٹروے", 32.1890, 73.0280)
            )
        )
    )

    val cityNames: List<String> = majorCityHubs.map { it.nameEn }

    fun findNearestCityHub(lat: Double, lon: Double): PakistanCityHub =
        majorCityHubs.minByOrNull { hub ->
            val dLat = hub.lat - lat
            val dLon = hub.lon - lon
            dLat * dLat + dLon * dLon
        } ?: majorCityHubs.first()

    fun findCityHubByName(name: String): PakistanCityHub? {
        val clean = name.trim().lowercase()
        if (clean.isEmpty()) return null
        val alias = when {
            clean.contains("sarghodha") || clean.contains("sargodha") || clean.contains("bhalwal") ||
                clean.contains("shahpur") || clean.contains("sillanwali") || clean.contains("kot momin") -> "sargodha"
            clean.contains("tarnol") || clean.contains("bhara kahu") || clean.contains("tarlai") -> "islamabad"
            clean.contains("gujar khan") || clean.contains("kahuta") || clean.contains("murree") || clean.contains("taxila") || clean.contains("wah") -> "rawalpindi"
            clean.contains("raiwind") || clean.contains("shahdara") -> "lahore"
            clean.contains("mardan") || clean.contains("awkum") || clean.contains("sheikh maltoon") ||
                clean.contains("takht bhai") || clean.contains("takht-i-bahi") || clean.contains("par hoti") ||
                clean.contains("bakhshali") -> "mardan"
            clean.contains("dera ismail") || clean == "dik" -> "di_khan"
            clean.contains("parachinar") || clean.contains("sadda") || clean.contains("alizai") || clean.contains("shalozan") -> "kurram"
            clean.contains("thall") || clean.contains("tall") || clean.contains("doaba") -> "hangu"
            clean.contains("mingora") -> "swat"
            clean.contains("batkhela") || clean.contains("dargai") -> "malakand"
            clean.contains("daggar") -> "buner"
            clean.contains("timergara") || clean.contains("chakdara") -> "lower_dir"
            clean.contains("alpuri") || clean.contains("besham") -> "shangla"
            clean.contains("jamrud") || clean.contains("landikotal") || clean.contains("landi kotal") || clean.contains("bara") -> "khyber"
            clean.contains("miranshah") || clean.contains("mir ali") -> "north_waziristan"
            clean.contains("wana") || clean.contains("makeen") -> "south_waziristan"
            clean.contains("ghalanai") -> "mohmand"
            clean.contains("khar") || clean.contains("inayat killi") -> "bajaur"
            clean.contains("kalaya") || clean.contains("ghiljo") -> "orakzai"
            clean.contains("naurang") -> "lakki_marwat"
            clean.contains("jandola") -> "tank"
            else -> null
        }
        if (alias != null) return majorCityHubs.firstOrNull { it.id == alias }
        return majorCityHubs.firstOrNull { hub ->
            val en = hub.nameEn.lowercase()
            clean == en || clean == hub.id || clean.contains(en) || en.contains(clean) || name.contains(hub.nameUr)
        }
    }

    fun detectCityForCoordinates(lat: Double, lon: Double): String =
        findNearestCityHub(lat, lon).nameEn

    fun landmarksForCity(cityName: String): List<PeshawarLocation> {
        val hub = findCityHubByName(cityName) ?: majorCityHubs.first()
        return if (hub.id == "peshawar") PeshawarData.intracityLocations else hub.landmarks
    }

    fun defaultPickupForCity(cityName: String): PeshawarLocation =
        landmarksForCity(cityName).firstOrNull() ?: PeshawarData.intracityLocations.first()

    fun defaultDropoffForCity(cityName: String): PeshawarLocation {
        val list = landmarksForCity(cityName)
        return if (cityName.equals("Peshawar", ignoreCase = true) && list.size > 6) list[6]
        else list.getOrNull(1) ?: list.firstOrNull() ?: PeshawarData.intracityLocations[6]
    }

    /**
     * City-aware matching: intracity rides match drivers in the same city;
     * City to City rides are visible across all cities in Pakistan.
     */
    fun matchesDriverCity(isCityToCity: Boolean, rideCity: String, driverCity: String): Boolean {
        if (isCityToCity) return true
        val normRide = findCityHubByName(rideCity)?.id ?: rideCity.trim().lowercase()
        val normDriver = findCityHubByName(driverCity)?.id ?: driverCity.trim().lowercase()
        if (normRide.isEmpty() || normDriver.isEmpty()) return true
        return normRide == normDriver
    }
}

object PeshawarData {
    const val MIN_DRIVER_WALLET_PKR = 100
    const val DEFAULT_COMMISSION_PERCENT = 8
    const val INTRACITY_COMMISSION_PERCENT = 10
    const val CITY_TO_CITY_COMMISSION_PERCENT = 10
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
        PeshawarLocation("airport", "Bacha Khan International Airport (PEW)", "باچا خان انٹرنیشنل ایئرپورٹ", 0.64f, 0.78f, "Bacha Khan Airport, Peshawar", "باچا خان ایئرپورٹ، پشاور", lat = 33.9939, lon = 71.5146),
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
        CityRoute("pew_fsd", "Peshawar", "پشاور", "Faisalabad", "فیصل آباد", 418.0, "5h 05m", "5 گھنٹے 5 منٹ", "FAISALABAD"),
        CityRoute("pew_mux", "Peshawar", "پشاور", "Multan", "ملتان", 568.0, "6h 45m", "6 گھنٹے 45 منٹ", "MULTAN"),
        CityRoute("pew_uet", "Peshawar", "پشاور", "Quetta", "کوئٹہ", 890.0, "11h 30m", "11 گھنٹے 30 منٹ", "QUETTA"),
        CityRoute("pew_khi", "Peshawar", "پشاور", "Karachi", "کراچی", 1550.0, "18h 00m", "18 گھنٹے", "KARACHI"),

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

        // Kurram (Parachinar / Sadda / Alizai) & Hangu Direct Routes
        CityRoute("kurram_isb", "Parachinar (Kurram)", "پاراچنار (کرم)", "Islamabad", "اسلام آباد", 310.0, "5h 30m", "5 گھنٹے 30 منٹ", "ISLAMABAD"),
        CityRoute("kurram_rwp", "Parachinar (Kurram)", "پاراچنار (کرم)", "Rawalpindi", "راولپنڈی", 305.0, "5h 35m", "5 گھنٹے 35 منٹ", "RAWALPINDI"),
        CityRoute("kurram_kohat", "Parachinar (Kurram)", "پاراچنار (کرم)", "Kohat", "کوہاٹ", 162.0, "3h 25m", "3 گھنٹے 25 منٹ", "KPK"),
        CityRoute("kurram_hangu", "Parachinar (Kurram)", "پاراچنار (کرم)", "Hangu", "ہنگو", 118.0, "2h 25m", "2 گھنٹے 25 منٹ", "KPK"),
        CityRoute("kurram_thall", "Parachinar (Kurram)", "پاراچنار (کرم)", "Thall (Hangu)", "ٹل (ہنگو)", 78.0, "1h 40m", "1 گھنٹہ 40 منٹ", "KPK"),
        CityRoute("sadda_pew", "Sadda (Kurram)", "صدہ (کرم)", "Peshawar", "پشاور", 196.0, "4h 00m", "4 گھنٹے", "KPK"),
        CityRoute("alizai_pew", "Alizai (Kurram)", "علیزئی (کرم)", "Peshawar", "پشاور", 174.0, "3h 35m", "3 گھنٹے 35 منٹ", "KPK"),
        CityRoute("hangu_kohat", "Hangu", "ہنگو", "Kohat", "کوہاٹ", 42.0, "55m", "55 منٹ", "KPK"),
        CityRoute("hangu_isb", "Hangu", "ہنگو", "Islamabad", "اسلام آباد", 222.0, "3h 40m", "3 گھنٹے 40 منٹ", "ISLAMABAD"),
        CityRoute("thall_pew", "Thall (Hangu)", "ٹل (ہنگو)", "Peshawar", "پشاور", 160.0, "3h 15m", "3 گھنٹے 15 منٹ", "KPK"),
        CityRoute("doaba_hangu", "Doaba (Hangu)", "دوآبہ (ہنگو)", "Kohat", "کوہاٹ", 74.0, "1h 35m", "1 گھنٹہ 35 منٹ", "KPK"),

        // Islamabad Connections
        CityRoute("isb_rwp", "Islamabad", "اسلام آباد", "Rawalpindi", "راولپنڈی", 22.0, "35m", "35 منٹ", "RAWALPINDI"),
        CityRoute("isb_lhr", "Islamabad", "اسلام آباد", "Lahore", "لاہور", 375.0, "4h 15m", "4 گھنٹے 15 منٹ", "LAHORE"),
        CityRoute("isb_fsd", "Islamabad", "اسلام آباد", "Faisalabad", "فیصل آباد", 320.0, "3h 45m", "3 گھنٹے 45 منٹ", "FAISALABAD"),
        CityRoute("isb_mux", "Islamabad", "اسلام آباد", "Multan", "ملتان", 535.0, "6h 15m", "6 گھنٹے 15 منٹ", "MULTAN"),
        CityRoute("isb_sgd", "Islamabad", "اسلام آباد", "Sargodha", "سرگودھا", 240.0, "3h 15m", "3 گھنٹے 15 منٹ", "SARGODHA"),
        CityRoute("isb_abbottabad", "Islamabad", "اسلام آباد", "Abbottabad", "ایبٹ آباد", 120.0, "2h 00m", "2 گھنٹے", "ISLAMABAD"),
        CityRoute("isb_mansehra", "Islamabad", "اسلام آباد", "Mansehra", "مانسہرہ", 152.0, "2h 30m", "2 گھنٹے 30 منٹ", "ISLAMABAD"),
        CityRoute("isb_swat", "Islamabad", "اسلام آباد", "Swat (Mingora)", "سوات (مینگورہ)", 265.0, "4h 05m", "4 گھنٹے 5 منٹ", "ISLAMABAD"),
        CityRoute("isb_mardan", "Islamabad", "اسلام آباد", "Mardan", "مردان", 162.0, "2h 05m", "2 گھنٹے 5 منٹ", "ISLAMABAD"),
        CityRoute("isb_uet", "Islamabad", "اسلام آباد", "Quetta", "کوئٹہ", 910.0, "12h 00m", "12 گھنٹے", "QUETTA"),
        CityRoute("isb_khi", "Islamabad", "اسلام آباد", "Karachi", "کراچی", 1410.0, "16h 30m", "16 گھنٹے 30 منٹ", "KARACHI"),

        // Rawalpindi Connections
        CityRoute("rwp_lhr", "Rawalpindi", "راولپنڈی", "Lahore", "لاہور", 368.0, "4h 15m", "4 گھنٹے 15 منٹ", "LAHORE"),
        CityRoute("rwp_fsd", "Rawalpindi", "راولپنڈی", "Faisalabad", "فیصل آباد", 315.0, "3h 45m", "3 گھنٹے 45 منٹ", "FAISALABAD"),
        CityRoute("rwp_mux", "Rawalpindi", "راولپنڈی", "Multan", "ملتان", 525.0, "6h 10m", "6 گھنٹے 10 منٹ", "MULTAN"),
        CityRoute("rwp_sgd", "Rawalpindi", "راولپنڈی", "Sargodha", "سرگودھا", 232.0, "3h 10m", "3 گھنٹے 10 منٹ", "SARGODHA"),
        CityRoute("rwp_kohat", "Rawalpindi", "راولپنڈی", "Kohat", "کوہاٹ", 190.0, "2h 55m", "2 گھنٹے 55 منٹ", "RAWALPINDI"),
        CityRoute("rwp_bannu", "Rawalpindi", "راولپنڈی", "Bannu", "بنوں", 312.0, "4h 50m", "4 گھنٹے 50 منٹ", "RAWALPINDI"),

        // Lahore Connections
        CityRoute("lhr_fsd", "Lahore", "لاہور", "Faisalabad", "فیصل آباد", 182.0, "2h 25m", "2 گھنٹے 25 منٹ", "FAISALABAD"),
        CityRoute("lhr_mux", "Lahore", "لاہور", "Multan", "ملتان", 345.0, "4h 10m", "4 گھنٹے 10 منٹ", "MULTAN"),
        CityRoute("lhr_khi", "Lahore", "لاہور", "Karachi", "کراچی", 1210.0, "14h 30m", "14 گھنٹے 30 منٹ", "KARACHI"),
        CityRoute("lhr_uet", "Lahore", "لاہور", "Quetta", "کوئٹہ", 965.0, "12h 30m", "12 گھنٹے 30 منٹ", "QUETTA"),
        CityRoute("lhr_sgd", "Lahore", "لاہور", "Sargodha", "سرگودھا", 188.0, "2h 40m", "2 گھنٹے 40 منٹ", "SARGODHA"),
        CityRoute("lhr_mardan", "Lahore", "لاہور", "Mardan", "مردان", 492.0, "5h 35m", "5 گھنٹے 35 منٹ", "LAHORE"),
        CityRoute("lhr_abbottabad", "Lahore", "لاہور", "Abbottabad", "ایبٹ آباد", 488.0, "5h 40m", "5 گھنٹے 40 منٹ", "LAHORE"),
        CityRoute("lhr_dik", "Lahore", "لاہور", "Dera Ismail Khan", "ڈیرہ اسماعیل خان", 442.0, "6h 15m", "6 گھنٹے 15 منٹ", "LAHORE"),

        // Karachi, Faisalabad, Multan, Quetta & Sargodha Nationwide Connections
        CityRoute("khi_mux", "Karachi", "کراچی", "Multan", "ملتان", 885.0, "11h 00m", "11 گھنٹے", "KARACHI"),
        CityRoute("khi_fsd", "Karachi", "کراچی", "Faisalabad", "فیصل آباد", 1110.0, "13h 30m", "13 گھنٹے 30 منٹ", "KARACHI"),
        CityRoute("khi_uet", "Karachi", "کراچی", "Quetta", "کوئٹہ", 695.0, "9h 30m", "9 گھنٹے 30 منٹ", "QUETTA"),
        CityRoute("fsd_mux", "Faisalabad", "فیصل آباد", "Multan", "ملتان", 242.0, "3h 15m", "3 گھنٹے 15 منٹ", "MULTAN"),
        CityRoute("mux_uet", "Multan", "ملتان", "Quetta", "کوئٹہ", 650.0, "8h 45m", "8 گھنٹے 45 منٹ", "QUETTA"),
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
     * multiplied by a 1.25x urban road factor, rounded to 1 decimal place.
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
     * Fast zero-network lookup returning the closest landmark to the given map center across Pakistan.
     */
    fun findNearestLandmark(lat: Double, lon: Double): PeshawarLocation {
        val allLandmarks = intracityLocations + PakistanData.majorCityHubs.flatMap { it.landmarks }
        return allLandmarks.minByOrNull { loc ->
            val dLat = loc.lat - lat
            val dLon = loc.lon - lon
            dLat * dLat + dLon * dLon
        } ?: intracityLocations.first()
    }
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

