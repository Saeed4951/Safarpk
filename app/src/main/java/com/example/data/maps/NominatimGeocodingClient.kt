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
            "$query, $biasCityName"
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
                val remotePlaces = queryNominatim(biasedQuery).ifEmpty {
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
        val url = "$NOMINATIM_SEARCH?format=jsonv2&addressdetails=1&countrycodes=pk&limit=12&q=$encoded"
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

private fun searchKpkMaster(q: String): List<PeshawarLocation> {
    val k = q.trim().lowercase()
    if (k.length < 2) return emptyList()
    val all = listOf(
        PeshawarLocation("lrh1", "LRH (Lady Reading Hospital)", "لیڈی ریڈنگ ہسپتال پشاور", 34.0083f, 71.5628f, "Peshawar"),
        PeshawarLocation("nmc1", "NMC (Northwest General Hospital)", "نارتھ ویسٹ جنرل ہسپتال", 34.0004f, 71.4456f, "Peshawar"),
        PeshawarLocation("rmi1", "RMI (Rehman Medical Institute)", "رحمان میڈیکل انسٹیٹیوٹ", 33.9944f, 71.4382f, "Peshawar"),
        PeshawarLocation("kth1", "KTH (Khyber Teaching Hospital)", "خیبر ٹیچنگ ہسپتال", 33.9978f, 71.4862f, "Peshawar"),
        PeshawarLocation("hmc1", "HMC (Hayatabad Medical Complex)", "حیات آباد میڈیکل کمپلیکس", 33.9915f, 71.4305f, "Peshawar"),
        PeshawarLocation("skh1", "Shaukat Khanum Hospital Peshawar", "شوکت خانم ہسپتال پشاور", 33.9819f, 71.4268f, "Peshawar"),
        PeshawarLocation("sdd1", "Saddar Bazar / Dean's Trade Center", "صدر بازار پشاور", 33.9989f, 71.5421f, "Peshawar"),
        PeshawarLocation("arp1", "Bacha Khan International Airport", "باچا خان ایئرپورٹ پشاور", 33.9939f, 71.5146f, "Peshawar"),
        PeshawarLocation("krk1", "Karkhano Market / Board Bazar", "کارخانو مارکیٹ / بورڈ بازار", 34.0055f, 71.4187f, "Peshawar"),
        PeshawarLocation("uop1", "University of Peshawar / Town", "یونیورسٹی آف پشاور", 34.0038f, 71.4847f, "Peshawar"),
        PeshawarLocation("hst1", "Hashtnagri / Qissa Khwani Bazar", "ہشت نگری / قصہ خوانی بازار", 34.0105f, 71.5731f, "Peshawar"),
        PeshawarLocation("dwo1", "Daewoo Express Terminal Peshawar", "ڈائیوو ٹرمینل پشاور", 34.0097f, 71.5982f, "Peshawar"),
        PeshawarLocation("mmc1", "MMC (Mardan Medical Complex)", "مردان میڈیکل کمپلیکس", 34.1805f, 72.0335f, "Mardan"),
        PeshawarLocation("dhqm", "DHQ Hospital Mardan / AWKUM", "ڈی ایچ کیو ہسپتال مردان", 34.1989f, 72.0445f, "Mardan"),
        PeshawarLocation("smt1", "Sheikh Maltoon Town / Bank Road Mardan", "شیخ ملتون ٹاؤن مردان", 34.1722f, 72.0228f, "Mardan"),
        PeshawarLocation("tkht1", "Takht-i-Bahi Mardan", "تخت بھائی مردان", 34.2911f, 71.9455f, "Mardan"),
        PeshawarLocation("nsr1", "Nowshera Cantt / City KPK", "نوشہرہ شہر", 34.0153f, 71.9747f, "Nowshera"),
        PeshawarLocation("chr1", "Charsadda City KPK", "چارسدہ شہر", 34.1494f, 71.7408f, "Charsadda"),
        PeshawarLocation("swb1", "Swabi City / GIKI Topi", "صوابی شہر", 34.1201f, 72.4698f, "Swabi"),
        PeshawarLocation("koh1", "Kohat City KPK", "کوہاٹ شہر", 33.5889f, 71.4429f, "Kohat"),
        PeshawarLocation("hgo1", "Hangu City KPK", "ہنگو شہر", 33.5319f, 71.0595f, "Hangu"),
        PeshawarLocation("krk2", "Karak City KPK", "کرک شہر", 33.1163f, 71.0935f, "Karak"),
        PeshawarLocation("bnn1", "Bannu City KPK", "بنوں شہر", 32.9889f, 70.6056f, "Bannu"),
        PeshawarLocation("lki1", "Lakki Marwat City KPK", "لکی مروت", 32.6072f, 70.9125f, "Lakki Marwat"),
        PeshawarLocation("dik1", "Dera Ismail Khan (D.I.Khan)", "ڈیرہ اسماعیل خان", 31.8320f, 70.9019f, "D.I.Khan"),
        PeshawarLocation("tnk1", "Tank City KPK", "ٹانک شہر", 32.2217f, 70.3793f, "Tank"),
        PeshawarLocation("abt1", "Abbottabad / Ayub Medical Complex", "ایبٹ آباد", 34.1688f, 73.2195f, "Abbottabad"),
        PeshawarLocation("mns1", "Mansehra City KPK", "مانسہرہ شہر", 34.3313f, 73.1980f, "Mansehra"),
        PeshawarLocation("hrp1", "Haripur City KPK", "ہری پور شہر", 33.9942f, 72.9333f, "Haripur"),
        PeshawarLocation("btg1", "Battagram KPK", "بٹگرام", 34.6772f, 73.0233f, "Battagram"),
        PeshawarLocation("swt1", "Mingora / Swat (Saidu Sharif)", "مینگورہ سوات", 34.7717f, 72.3602f, "Swat"),
        PeshawarLocation("bnr1", "Buner / Daggar KPK", "بونیر", 34.4943f, 72.4840f, "Buner"),
        PeshawarLocation("shn1", "Shangla / Alpuri KPK", "شانگلہ", 34.8872f, 72.6003f, "Shangla"),
        PeshawarLocation("mlk1", "Malakand / Batkhela KPK", "مالاکنڈ بٹ خیلہ", 34.6178f, 71.9721f, "Malakand"),
        PeshawarLocation("dir1", "Timergara Lower Dir / Upper Dir", "تیمرگرہ دیر", 34.8282f, 71.8417f, "Dir"),
        PeshawarLocation("cht1", "Chitral City KPK", "چترال شہر", 35.8518f, 71.7864f, "Chitral"),
        PeshawarLocation("bjr1", "Khar Bajaur KPK", "خار باجوڑ", 34.7354f, 71.5134f, "Bajaur"),
        PeshawarLocation("mhm1", "Ghalanai Mohmand KPK", "مہمند", 34.3219f, 71.3942f, "Mohmand"),
        PeshawarLocation("khb1", "Jamrud / Landi Kotal Khyber", "جمرود خیبر", 34.0000f, 71.3800f, "Khyber"),
        PeshawarLocation("krm1", "Parachinar Kurram KPK", "پاراچنار کرم", 33.8992f, 70.1008f, "Kurram"),
        PeshawarLocation("wzr1", "Miranshah / Wana Waziristan", "وزیرستان", 32.9972f, 70.0692f, "Waziristan")
    )
    return all.filter { it.nameEn.lowercase().contains(k) || it.nameUr.contains(k) || it.landmarkUr.lowercase().contains(k) }
}
