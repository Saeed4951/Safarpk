package com.example.data.maps

import android.util.Log
import com.example.model.PakistanData
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.Collections
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

data class GeocodingSearchResult(
    val places: List<PeshawarLocation>,
    val isLiveOsm: Boolean
)

/**
 * Free OpenStreetMap (Nominatim) geocoding client covering all of Pakistan (`countrycodes=pk`)
 * with instant local city fallback landmarks and bounded LRU cache for slow 3G/4G connections.
 */
object NominatimGeocodingClient {
    private const val TAG = "NominatimGeo"
    private const val NOMINATIM_SEARCH = "https://nominatim.openstreetmap.org/search"
    private const val NOMINATIM_REVERSE = "https://nominatim.openstreetmap.org/reverse"
    private const val USER_AGENT = "SafarPK-Android/1.0 (https://safarpk.app)"

    private const val MAX_CACHE_ENTRIES = 30

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    // Bounded LRU cache so memory never grows unbounded during long sessions on low-RAM phones
    private val searchCache: MutableMap<String, GeocodingSearchResult> = Collections.synchronizedMap(
        object : LinkedHashMap<String, GeocodingSearchResult>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, GeocodingSearchResult>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }
    )

    private val knownPakistaniCities = listOf(
        "peshawar", "islamabad", "rawalpindi", "lahore", "karachi", "faisalabad",
        "multan", "quetta", "mardan", "swat", "mingora", "nowshera", "charsadda",
        "kohat", "abbottabad", "mansehra", "bannu", "dik", "d.i. khan", "dera ismail", "swabi",
        "haripur", "parachinar", "kurram", "sadda", "alizai", "shalozan", "zeran",
        "pewar", "tari mangal", "bagan", "tindo", "kirman", "balishkhel", "malana", "dogar",
        "hangu", "thall", "tall", "doaba", "kahi", "togh", "usterzai", "naryab",
        "karak", "dir", "timergara", "chakdara", "samarbagh", "sharingal", "wari", "barawal",
        "chitral", "drosh", "booni", "garam chashma", "buner", "daggar", "pir baba", "sawari", "totalai",
        "malakand", "batkhela", "dargai", "sakhakot", "thana",
        "shangla", "alpuri", "besham", "puran", "chakesar",
        "battagram", "thakot", "allai", "kohistan", "dasu", "pattan", "palas", "torghar", "judba",
        "balakot", "oghi", "naran", "kaghan", "ghazi", "khanpur", "hattar",
        "jamrud", "landi kotal", "bara", "torkham", "mohmand", "ghalanai", "ekkaghund", "yakaghund",
        "bajaur", "khar", "inayat killi", "nawagai", "mamund",
        "orakzai", "kalaya", "ghiljo", "daburi",
        "waziristan", "miranshah", "mir ali", "razmak", "wana", "makeen", "sararogha",
        "lakki", "naurang", "tank", "jandola", "gomal",
        "pabbi", "akora", "tangi", "shabqadar", "topi", "havelian", "domel", "lachi",
        "gujranwala", "sialkot", "sargodha", "sarghodha", "bhalwal", "shahpur", "sillanwali", "kot momin",
        "tarnol", "bhara kahu", "tarlai", "gujar khan", "kahuta", "murree", "raiwind", "shahdara",
        "bahawalpur", "hyderabad", "sukkur",
        "awkum", "sheikh maltoon", "takht bhai", "takht-i-bahi", "par hoti", "bakhshali", "mmc", "bank road",
        "larkana", "gwadar", "muzaffarabad", "gilgit", "skardu", "sahiwal", "okara",
        "jhelum", "attock", "wah", "taxila",
        "village", "killi", "chak", "goth", "basti", "mohallah", "tehsil", "district",
        "kpk", "kp", "khyber", "punjab", "sindh", "balochistan"
    )

    private suspend fun OkHttpClient.awaitCancellable(request: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = newCall(request)
            cont.invokeOnCancellation {
                call.cancel()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) cont.resume(response)
                    else response.close()
                }
            })
        }

    /**
     * Instant zero-network match against built-in landmarks for the selected city (or all Pakistan hubs).
     */
    fun searchLocalLandmarks(query: String, cityName: String = "Peshawar"): List<PeshawarLocation> {
        val cityList = PakistanData.landmarksForCity(cityName)
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return cityList
        val directMatches = cityList.filter { loc ->
            loc.nameEn.lowercase(Locale.ROOT).contains(q) ||
                loc.nameUr.contains(q) ||
                loc.landmarkEn.lowercase(Locale.ROOT).contains(q) ||
                loc.landmarkUr.contains(q)
        }
        val otherCityMatches = if (directMatches.size < 4) {
            (PeshawarData.intracityLocations + PakistanData.majorCityHubs.flatMap { it.landmarks })
                .filter { loc ->
                    loc.nameEn.lowercase(Locale.ROOT).contains(q) ||
                        loc.nameUr.contains(q) ||
                        loc.landmarkEn.lowercase(Locale.ROOT).contains(q)
                }
        } else emptyList()
        return mergeUniquePlaces(directMatches, otherCityMatches)
    }

    /**
     * Live search via OpenStreetMap Nominatim across ALL of Pakistan (`countrycodes=pk`).
     * Biases queries toward `biasCityName` only when the user hasn't typed a city name yet.
     */
    private fun queryGooglePlaces(query: String): List<PeshawarLocation> {
        val key = GoogleDirectionsHelper.apiKey.trim()
        if (key.isEmpty()) return emptyList()
        return try {
            val encodedQuery = URLEncoder.encode("$query, Khyber Pakhtunkhwa, Pakistan", "UTF-8")
            val url = "https://maps.googleapis.com/maps/api/place/textsearch/json?query=$encodedQuery&region=pk&key=$key"
            val req = okhttp3.Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val arr = org.json.JSONObject(resp.body?.string().orEmpty()).optJSONArray("results") ?: return emptyList()
                val out = mutableListOf<PeshawarLocation>()
                for (i in 0 until minOf(arr.length(), 8)) {
                    val item = arr.getJSONObject(i)
                    val name = item.optString("name").ifBlank { continue }
                    val addr = item.optString("formatted_address").ifBlank { "KPK, Pakistan" }
                    val loc = item.optJSONObject("geometry")?.optJSONObject("location") ?: continue
                    out.add(PeshawarLocation("gp_${i}_${name.hashCode()}", name, name, 0.5f, 0.5f, addr, addr, loc.optDouble("lat"), loc.optDouble("lng")))
                }
                out
            }
        } catch (_: Exception) { emptyList() }
    }

    suspend fun searchPakistan(
        rawQuery: String,
        biasCityName: String? = "Peshawar"
    ): GeocodingSearchResult {
        val query = rawQuery.trim()
        val effectiveCity = biasCityName?.takeIf { it.isNotBlank() } ?: "Peshawar"
        val localMatches = searchLocalLandmarks(query, effectiveCity)
        if (query.length < 2) {
            return GeocodingSearchResult(places = localMatches, isLiveOsm = false)
        }

        val lower = query.lowercase(Locale.ROOT)
        val mentionsCity = knownPakistaniCities.any { lower.contains(it) }
        val biasedQuery = if (mentionsCity || biasCityName.isNullOrBlank()) {
            query
        } else {
            "$query, $biasCityName, Khyber Pakhtunkhwa, Pakistan"
        }
        val cacheKey = biasedQuery.lowercase(Locale.ROOT)
        searchCache[cacheKey]?.let { cached ->
            return cached
        }
        LocalMapCache.getSearch(cacheKey)?.let { diskCached ->
            searchCache[cacheKey] = diskCached
            return diskCached
        }

        return withContext(Dispatchers.IO) {
            try {
                // First attempt: biased to current city/district if user didn't name one
                val gp = queryGooglePlaces(biasedQuery); val remotePlaces = if (gp.isNotEmpty()) gp else queryNominatim(biasedQuery).ifEmpty {
                    // Fallback: retry UNBIASED across ALL of Pakistan (villages/hamlets in Kurram, Hangu, KPK, etc.)
                    if (biasedQuery != query) queryNominatim(query) else emptyList()
                }
                val merged = mergeUniquePlaces(searchKpkMaster(query) + localMatches, remotePlaces)
                val result = GeocodingSearchResult(
                    places = merged.ifEmpty { localMatches },
                    isLiveOsm = remotePlaces.isNotEmpty()
                )
                if (remotePlaces.isNotEmpty()) {
                    searchCache[cacheKey] = result
                    LocalMapCache.putSearch(cacheKey, result)
                }
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim search failed: ${e.message}")
                GeocodingSearchResult(localMatches, isLiveOsm = false)
            }
        }
    }

    private suspend fun queryNominatim(queryText: String): List<PeshawarLocation> {
        val encoded = URLEncoder.encode(queryText, "UTF-8")
        // All-Pakistan search including villages, hamlets, tehsils & districts: countrycodes=pk, NO bounded=1
        val url = "$NOMINATIM_SEARCH?format=jsonv2&addressdetails=1&countrycodes=pk&viewbox=69.0,37.5,75.0,31.5&limit=12&q=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()
        return client.awaitCancellable(request).use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "Nominatim HTTP ${response.code} for '$queryText'")
                emptyList()
            } else {
                parseSearchJsonArray(response.body?.string().orEmpty())
            }
        }
    }

    /**
     * Backward-compatible wrapper delegating to nationwide Pakistan search.
     */
    suspend fun searchPeshawarAndKp(rawQuery: String): GeocodingSearchResult =
        searchPakistan(rawQuery, biasCityName = "Peshawar")

    /**
     * Reverse-geocodes a picked map coordinate into a clean readable Pakistan location,
     * falling back immediately to the nearest known city landmark if offline.
     */
    suspend fun reverseGeocodeOrFallback(lat: Double, lon: Double): PeshawarLocation {
        val fallback = PeshawarData.findNearestLandmark(lat, lon)
        val nearestCity = PakistanData.findNearestCityHub(lat, lon)
        return withContext(Dispatchers.IO) {
            try {
                val url = String.format(
                    Locale.US,
                    "%s?format=jsonv2&lat=%.6f&lon=%.6f&zoom=17&addressdetails=1",
                    NOMINATIM_REVERSE,
                    lat,
                    lon
                )
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                client.awaitCancellable(request).use { response ->
                    if (!response.isSuccessful) return@withContext fallback.copy(lat = lat, lon = lon)
                    val obj = JSONObject(response.body?.string().orEmpty())
                    val display = obj.optString("display_name", "")
                    val addr = obj.optJSONObject("address")
                    val villageOrTown = listOf(
                        addr?.optString("hamlet", "").orEmpty(),
                        addr?.optString("village", "").orEmpty(),
                        addr?.optString("suburb", "").orEmpty(),
                        addr?.optString("neighbourhood", "").orEmpty(),
                        addr?.optString("town", "").orEmpty(),
                        addr?.optString("city", "").orEmpty()
                    ).firstOrNull { it.isNotBlank() }.orEmpty()
                    val shortName = obj.optString("name", "")
                        .ifBlank { villageOrTown }
                        .ifBlank { display.substringBefore(",").trim() }
                        .ifBlank { fallback.nameEn }
                    val districtFallback = listOf(
                        addr?.optString("county", "").orEmpty(),
                        addr?.optString("state_district", "").orEmpty(),
                        addr?.optString("state", "").orEmpty()
                    ).filter { it.isNotBlank() }.joinToString(", ")
                    val subtitle = formatSubtitle(display, shortName)
                        .ifBlank { districtFallback }
                        .ifBlank { "${nearestCity.nameEn}, ${nearestCity.province}" }
                    val pinId = String.format(Locale.US, "osm_pin_%.4f_%.4f", lat, lon)
                    PeshawarLocation(
                        id = pinId,
                        nameEn = shortName,
                        nameUr = shortName,
                        mapX = fallback.mapX,
                        mapY = fallback.mapY,
                        landmarkEn = subtitle,
                        landmarkUr = subtitle,
                        lat = lat,
                        lon = lon
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim reverse failed: ${e.message}")
                fallback.copy(lat = lat, lon = lon)
            }
        }
    }

    internal fun parseSearchJsonArray(jsonText: String): List<PeshawarLocation> {
        if (jsonText.isBlank()) return emptyList()
        val arr = runCatching { JSONArray(jsonText) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<PeshawarLocation>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
            val lon = obj.optString("lon").toDoubleOrNull() ?: continue
            val displayName = obj.optString("display_name", "").trim()
            val name = obj.optString("name", "")
                .ifBlank { displayName.substringBefore(",").trim() }
            if (name.isBlank()) continue
            val subtitle = formatSubtitle(displayName, name)
            val placeId = obj.optString("place_id", "${i}_${lat}_${lon}")
            out.add(
                PeshawarLocation(
                    id = "osm_$placeId",
                    nameEn = name,
                    nameUr = name,
                    mapX = 0.5f,
                    mapY = 0.5f,
                    landmarkEn = subtitle.ifBlank { "Pakistan" },
                    landmarkUr = subtitle.ifBlank { "پاکستان" },
                    lat = lat,
                    lon = lon
                )
            )
        }
        return out
    }

    private fun formatSubtitle(displayName: String, title: String): String {
        val parts = displayName.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals(title, ignoreCase = true) && !it.equals("Pakistan", ignoreCase = true) }
        val trimmed = parts.take(3).joinToString(", ")
        return if (trimmed.length > 68) trimmed.take(65) + "..." else trimmed
    }

    private fun mergeUniquePlaces(
        primary: List<PeshawarLocation>,
        secondary: List<PeshawarLocation>
    ): List<PeshawarLocation> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<PeshawarLocation>()
        fun addIfUnique(loc: PeshawarLocation) {
            val coordKey = "${(loc.lat * 1000).roundToInt()}_${(loc.lon * 1000).roundToInt()}_${loc.nameEn.lowercase(Locale.ROOT)}"
            if (seenKeys.add(coordKey)) result.add(loc)
        }
        primary.forEach(::addIfUnique)
        secondary.forEach(::addIfUnique)
        return result
    }
}

    private fun searchKpkMaster(query: String, limit: Int = 10): List<PeshawarLocation> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val master = listOf(
            PeshawarLocation("lrh_hospital", "Lady Reading Hospital (LRH), Peshawar", "لیڈی ریڈنگ ہسپتال پشاور", 0.62f, 0.48f, "G.T. Road / Hashtnagri, Peshawar", "جی ٹی روڈ پشاور", 34.0079, 71.5646),
            PeshawarLocation("kth_hospital", "Khyber Teaching Hospital (KTH), Peshawar", "خیبر ٹیچنگ ہسپتال پشاور", 0.36f, 0.49f, "University Road, Peshawar", "یونیورسٹی روڈ پشاور", 34.0006, 71.4847),
            PeshawarLocation("hmc_hospital", "Hayatabad Medical Complex (HMC), Peshawar", "حیات آباد میڈیکل کمپلیکس پشاور", 0.22f, 0.56f, "Phase 4, Hayatabad, Peshawar", "فیز 4 حیات آباد پشاور", 33.9918, 71.4398),
            PeshawarLocation("rmi_hospital", "Rehman Medical Institute (RMI), Peshawar", "رحمان میڈیکل انسٹیٹیوٹ پشاور", 0.10f, 0.58f, "Phase 5, Hayatabad, Peshawar", "فیز 5 حیات آباد پشاور", 33.9875, 71.4285),
            PeshawarLocation("nwh_hospital", "Northwest General Hospital, Peshawar", "نارتھ ویسٹ جنرل ہسپتال پشاور", 0.21f, 0.57f, "Phase 5, Hayatabad, Peshawar", "فیز 5 حیات آباد پشاور", 33.9892, 71.4321),
            PeshawarLocation("saddar_bazar", "Saddar Bazar, Peshawar Cantt", "صدر بازار پشاور کینٹ", 0.54f, 0.52f, "Peshawar Cantonment", "پشاور چھاؤنی", 34.0012, 71.5365),
            PeshawarLocation("deans_center", "Deans Trade Center, Peshawar", "ڈینز ٹریڈ سینٹر پشاور", 0.52f, 0.51f, "Islamia Road, Saddar, Peshawar", "اسلامیہ روڈ صدر پشاور", 34.0029, 71.5318),
            PeshawarLocation("board_bazar", "Board Bazar, University Road, Peshawar", "بورڈ بازار یونیورسٹی روڈ پشاور", 0.32f, 0.51f, "University Road, Peshawar", "یونیورسٹی روڈ پشاور", 33.9985, 71.4712),
            PeshawarLocation("karkhano_market", "Karkhano Market, Hayatabad, Peshawar", "کارخانو مارکیٹ پشاور", 0.16f, 0.54f, "Jamrud Road, Hayatabad, Peshawar", "جمرود روڈ پشاور", 33.9961, 71.4152),
            PeshawarLocation("university_peshawar", "University of Peshawar", "جامعہ پشاور", 0.35f, 0.48f, "University Road, Peshawar", "یونیورسٹی روڈ پشاور", 34.0086, 71.4878),
            PeshawarLocation("hayatabad_phase1", "Hayatabad Phase 1, Peshawar", "حیات آباد فیز 1 پشاور", 0.26f, 0.53f, "Bagh-e-Naran Chowk, Hayatabad", "باغ ناران چوک حیات آباد", 33.9945, 71.4520),
            PeshawarLocation("hayatabad_phase3", "Hayatabad Phase 3 Chowk, Peshawar", "حیات آباد فیز 3 چوک پشاور", 0.24f, 0.55f, "Phase 3, Hayatabad, Peshawar", "فیز 3 حیات آباد پشاور", 33.9922, 71.4455),
            PeshawarLocation("hayatabad_phase6", "Hayatabad Phase 6, Peshawar", "حیات آباد فیز 6 پشاور", 0.18f, 0.60f, "Phase 6, Hayatabad, Peshawar", "فیز 6 حیات آباد پشاور", 33.9810, 71.4250),
            PeshawarLocation("qissa_khwani", "Qissa Khwani Bazar, Peshawar", "قصہ خوانی بازار پشاور", 0.60f, 0.49f, "Interior City, Peshawar", "اندرون شہر پشاور", 34.0068, 71.5602),
            PeshawarLocation("dabgari_gardens", "Dabgari Gardens, Peshawar", "ڈبگری گارڈنز پشاور", 0.57f, 0.50f, "Near Railway Station, Peshawar", "ریلوے اسٹیشن پشاور", 34.0045, 71.5510),
            PeshawarLocation("gulbahar_peshawar", "Gulbahar, Peshawar", "گلبہار پشاور", 0.65f, 0.51f, "G.T. Road, Peshawar", "جی ٹی روڈ پشاور", 34.0032, 71.5765),
            PeshawarLocation("hashtnagri_peshawar", "Hashtnagri Gate, Peshawar", "ہشت نگری پشاور", 0.63f, 0.48f, "G.T. Road, Peshawar", "جی ٹی روڈ پشاور", 34.0088, 71.5695),
            PeshawarLocation("faqirabad_peshawar", "Faqirabad, Peshawar", "فقیر آباد پشاور", 0.61f, 0.46f, "Dalazak Road, Peshawar", "دلزاک روڈ پشاور", 34.0145, 71.5620),
            PeshawarLocation("tehkal_peshawar", "Tehkal Bala / Payan, Peshawar", "تہکال پشاور", 0.42f, 0.50f, "University Road, Peshawar", "یونیورسٹی روڈ پشاور", 34.0018, 71.5030),
            PeshawarLocation("peshawar_airport", "Bacha Khan International Airport, Peshawar", "باچا خان انٹرنیشنل ایئرپورٹ پشاور", 0.49f, 0.56f, "Airport Road, Peshawar", "ایئرپورٹ روڈ پشاور", 33.9939, 71.5147),
            PeshawarLocation("haji_camp", "Haji Camp Bus Terminal, Peshawar", "حاجی کیمپ اڈہ پشاور", 0.68f, 0.50f, "G.T. Road, Peshawar", "جی ٹی روڈ پشاور", 34.0055, 71.5890),
            PeshawarLocation("ring_road_peshawar", "Ring Road, Peshawar", "رنگ روڈ پشاور", 0.55f, 0.62f, "South Ring Road, Peshawar", "رنگ روڈ پشاور", 33.9780, 71.5420),
            PeshawarLocation("warsak_road", "Warsak Road, Peshawar", "ورسک روڈ پشاور", 0.48f, 0.38f, "Warsak Road, Peshawar", "ورسک روڈ پشاور", 34.0350, 71.5210),
            PeshawarLocation("charsadda_road", "Charsadda Road, Peshawar", "چارسدہ روڈ پشاور", 0.60f, 0.39f, "Charsadda Road, Peshawar", "چارسدہ روڈ پشاور", 34.0310, 71.5610),
            PeshawarLocation("kohat_road", "Kohat Road, Peshawar", "کوہاٹ روڈ پشاور", 0.56f, 0.64f, "Kohat Road, Peshawar", "کوہاٹ روڈ پشاور", 33.9720, 71.5450),
            PeshawarLocation("mardan_city", "Mardan City Center, KPK", "مردان شہر", 0.78f, 0.28f, "Bank Road / College Chowk, Mardan", "بینک روڈ مردان", 34.1986, 72.0404),
            PeshawarLocation("swat_mingora", "Mingora, Swat, KPK", "مینگورہ سوات", 0.85f, 0.12f, "Nishat Chowk, Mingora, Swat", "نشاط چوک مینگورہ سوات", 34.7717, 72.3602),
            PeshawarLocation("abbottabad_city", "Abbottabad City, KPK", "ایبٹ آباد", 0.92f, 0.25f, "Mansehra Road, Abbottabad", "مانسہرہ روڈ ایبٹ آباد", 34.1688, 73.2215),
            PeshawarLocation("nowshera_city", "Nowshera Cantt, KPK", "نوشہرہ کینٹ", 0.74f, 0.46f, "G.T. Road, Nowshera", "جی ٹی روڈ نوشہرہ", 34.0153, 71.9747),
            PeshawarLocation("swabi_city", "Swabi City, KPK", "صوابی", 0.82f, 0.36f, "Mardan-Swabi Road, Swabi", "صوابی", 34.1202, 72.4698),
            PeshawarLocation("mardan_sheikh_maltoon", "Sheikh Maltoon Town, Mardan", "شیخ ملتون ٹاؤن، مردان", 0.5f, 0.5f, "Sheikh Maltoon Town, Mardan", "شیخ ملتون ٹاؤن، مردان", 34.1682, 72.0258),
            PeshawarLocation("mardan_college_chowk", "College Chowk, Mardan", "کالج چوک، مردان", 0.5f, 0.5f, "College Chowk, Mardan", "کالج چوک، مردان", 34.1986, 72.0404),
            PeshawarLocation("mardan_awkum", "Abdul Wali Khan University (AWKUM), Mardan", "عبدالولی خان یونیورسٹی، مردان", 0.5f, 0.5f, "Garden Campus, Mardan", "گارڈن کیمپس، مردان", 34.1932, 72.0945),
            PeshawarLocation("mardan_mmc", "Mardan Medical Complex (MMC)", "مردان میڈیکل کمپلیکس", 0.5f, 0.5f, "Sheikh Maltoon Road, Mardan", "شیخ ملتون روڈ، مردان", 34.1788, 72.0332),
            PeshawarLocation("mardan_takht_bhai", "Takht Bhai Bazar, Mardan", "تخت بھائی بازار، مردان", 0.5f, 0.5f, "Malakand Road, Takht Bhai", "مالاکنڈ روڈ، تخت بھائی", 34.2833, 71.9417),
            PeshawarLocation("mardan_katlang", "Katlang Bazar, Mardan", "کاٹلنگ بازار، مردان", 0.5f, 0.5f, "Katlang Road, Mardan", "کاٹلنگ روڈ، مردان", 34.3547, 72.0711),
            PeshawarLocation("mardan_baghdada", "Baghdada Bazar, Mardan", "بغدادہ بازار، مردان", 0.5f, 0.5f, "Baghdada, Mardan", "بغدادہ، مردان", 34.2055, 72.0315),
            PeshawarLocation("mardan_par_hoti", "Par Hoti, Mardan", "پار ہوتی، مردان", 0.5f, 0.5f, "Par Hoti, Mardan", "پار ہوتی، مردان", 34.1905, 72.0540),
            PeshawarLocation("kpk_swat", "Mingora, Swat", "مینگورہ، سوات", 0.5f, 0.5f, "Nishat Chowk, Mingora, Swat", "نشاط چوک، مینگورہ، سوات", 34.7717, 72.3602),
            PeshawarLocation("kpk_kalam", "Kalam Valley, Swat", "کالام، سوات", 0.5f, 0.5f, "Kalam Bazar, Swat", "کالام بازار، سوات", 35.4902, 72.5796),
            PeshawarLocation("kpk_abbottabad", "Abbottabad City (Supply / Mandian)", "ایبٹ آباد شہر", 0.5f, 0.5f, "Mansehra Road, Abbottabad", "مانسہرہ روڈ، ایبٹ آباد", 34.1688, 73.2215),
            PeshawarLocation("kpk_mansehra", "Mansehra City", "مانسہرہ شہر", 0.5f, 0.5f, "Karakoram Highway, Mansehra", "شاہراہ قراقرم، مانسہرہ", 34.3313, 73.1980),
            PeshawarLocation("kpk_haripur", "Haripur City", "ہری پور شہر", 0.5f, 0.5f, "GT Road, Haripur", "جی ٹی روڈ، ہری پور", 33.9942, 72.9333),
            PeshawarLocation("kpk_nowshera", "Nowshera Cantt & City", "نوشہرہ کینٹ اور شہر", 0.5f, 0.5f, "GT Road, Nowshera", "جی ٹی روڈ، نوشہرہ", 34.0153, 71.9747),
            PeshawarLocation("kpk_charsadda", "Charsadda City (Farooq Azam Chowk)", "چارسدہ شہر", 0.5f, 0.5f, "Mardan Road, Charsadda", "مردان روڈ، چارسدہ", 34.1495, 71.7428),
            PeshawarLocation("kpk_swabi", "Swabi City & Topi (GIKI)", "صوابی اور ٹوپی", 0.5f, 0.5f, "Mardan-Swabi Road, Swabi", "مردان صوابی روڈ، صوابی", 34.1202, 72.4698),
            PeshawarLocation("kpk_dikhan", "Dera Ismail Khan (D.I. Khan)", "ڈیرہ اسماعیل خان", 0.5f, 0.5f, "Circular Road, D.I. Khan", "سرکلر روڈ، ڈیرہ اسماعیل خان", 31.8326, 70.9024),
            PeshawarLocation("kpk_karak", "Karak City", "کرک شہر", 0.5f, 0.5f, "Indus Highway, Karak", "انڈس ہائی وے، کرک", 33.1163, 71.0935),
            PeshawarLocation("kpk_hangu", "Hangu City", "ہنگو شہر", 0.5f, 0.5f, "Kohat-Thall Road, Hangu", "کوہاٹ ٹل روڈ، ہنگو", 33.5319, 71.0595),
            PeshawarLocation("kpk_lakki", "Lakki Marwat City", "لکی مروت شہر", 0.5f, 0.5f, "Tajazai Road, Lakki Marwat", "تاجازئی روڈ، لکی مروت", 32.6079, 70.9114),
            PeshawarLocation("kpk_tank", "Tank City", "ٹانک شہر", 0.5f, 0.5f, "D.I. Khan Road, Tank", "ڈیرہ اسماعیل خان روڈ، ٹانک", 32.2170, 70.3831),
            PeshawarLocation("kpk_timergara", "Timergara, Lower Dir", "تیمرگرہ، لوئر دیر", 0.5f, 0.5f, "Dir Road, Timergara", "دیر روڈ، تیمرگرہ", 34.8265, 71.8442),
            PeshawarLocation("kpk_upper_dir", "Upper Dir City", "اپر دیر شہر", 0.5f, 0.5f, "Chitral Road, Upper Dir", "چترال روڈ، اپر دیر", 35.2074, 71.8768),
            PeshawarLocation("kpk_chitral", "Chitral Town", "چترال شہر", 0.5f, 0.5f, "Shahi Bazar, Chitral", "شاہی بازار، چترال", 35.8518, 71.7864),
            PeshawarLocation("kpk_buner", "Daggar, Buner", "ڈگر، بونیر", 0.5f, 0.5f, "Swat-Buner Road, Daggar", "سوات بونیر روڈ، ڈگر", 34.5111, 72.4840),
            PeshawarLocation("kpk_shangla", "Alpuri, Shangla", "الپوری، شانگلہ", 0.5f, 0.5f, "Bisham-Swat Road, Alpuri", "بشام سوات روڈ، الپوری", 34.9042, 72.6556),
            PeshawarLocation("kpk_batkhela", "Batkhela, Malakand", "بٹ خیلہ، مالاکنڈ", 0.5f, 0.5f, "Main Bazar, Batkhela", "مین بازار، بٹ خیلہ", 34.6178, 71.9725),
            PeshawarLocation("kpk_parachinar", "Parachinar, Kurram", "پاراچنار، کرم", 0.5f, 0.5f, "Main Bazar, Parachinar", "مین بازار، پاراچنار", 33.8992, 70.1008),
            PeshawarLocation("kpk_bajaur", "Khar, Bajaur", "خار، باجوڑ", 0.5f, 0.5f, "Main Bazar, Khar Bajaur", "مین بازار، خار باجوڑ", 34.7372, 71.5194),
            PeshawarLocation("kpk_khyber", "Landi Kotal & Jamrud, Khyber", "لنڈی کوتل اور جمرود، خیبر", 0.5f, 0.5f, "Khyber Road, Jamrud", "خیبر روڈ، جمرود", 34.0005, 71.3728),
            PeshawarLocation("kpk_miranshah", "Miranshah, North Waziristan", "میرانشاہ، شمالی وزیرستان", 0.5f, 0.5f, "Bannu-Miranshah Road", "بنوں میرانشاہ روڈ", 33.0006, 70.0697),
            PeshawarLocation("kpk_wana", "Wana, South Waziristan", "وانا، جنوبی وزیرستان", 0.5f, 0.5f, "Main Bazar, Wana", "مین بازار، وانا", 32.3065, 69.5725),
            PeshawarLocation("kohat_city", "Kohat City, KPK", "کوہاٹ", 0.52f, 0.78f, "Bannu Road, Kohat", "بنوں روڈ کوہاٹ", 33.5889, 71.4414),
            PeshawarLocation("bannu_city", "Bannu City, KPK", "بنوں", 0.45f, 0.88f, "Railway Road, Bannu", "ریلوے روڈ بنوں", 32.9889, 70.6056),
            PeshawarLocation("dikhan_city", "Dera Ismail Khan, KPK", "ڈیرہ اسماعیل خان", 0.38f, 0.96f, "Circular Road, D.I. Khan", "سرکلر روڈ ڈیرہ اسماعیل خان", 31.8626, 70.9019)
        )
        return master.filter {
            q.split(" ").filter { it.length >= 2 }.all { w -> it.nameEn.lowercase().contains(w) || it.landmarkEn.lowercase().contains(w) } || it.nameUr.contains(query.trim())
        }.take(limit)
    }
