package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class LiveShoppingResult(
    val isConfigured: Boolean,
    val providerName: String,
    val items: List<GiftCandidate>,
    val statusMessage: String,
)

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val label: String,
)

class ExternalApisRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    val isProductApiConfigured: Boolean
        get() = BuildConfig.PRODUCT_SEARCH_API_KEY.isNotBlank()

    val isPlacesApiConfigured: Boolean
        get() = BuildConfig.GOOGLE_PLACES_API_KEY.isNotBlank()

    /**
     * Fetches live product listings via SerpAPI Google Shopping when PRODUCT_SEARCH_API_KEY
     * is configured in AI Studio Secrets. Otherwise returns an honest unconfigured status
     * without fabricating fake merchant prices or inventory.
     */
    suspend fun searchLiveProducts(
        query: String,
        currency: String,
        occasion: String,
        recipientName: String,
    ): LiveShoppingResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.PRODUCT_SEARCH_API_KEY
        if (apiKey.isBlank()) {
            return@withContext LiveShoppingResult(
                isConfigured = false,
                providerName = "SerpAPI Google Shopping",
                items = emptyList(),
                statusMessage = "Set PRODUCT_SEARCH_API_KEY in AI Studio Secrets to fetch live retailer prices, photos, and stock.",
            )
        }
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://serpapi.com/search.json?engine=google_shopping&q=$encoded&api_key=$apiKey&num=10"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext LiveShoppingResult(
                        isConfigured = true,
                        providerName = "SerpAPI Google Shopping",
                        items = emptyList(),
                        statusMessage = "Shopping API returned HTTP ${resp.code}. Verify key or quota.",
                    )
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val results = json.optJSONArray("shopping_results") ?: JSONArray()
                val candidates = mutableListOf<GiftCandidate>()
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val title = obj.optString("title").ifBlank { continue }
                    val priceLabel = obj.optString("price", "Check merchant")
                    val priceValue = obj.optDouble("extracted_price", 0.0)
                    val merchant = obj.optString("source", "Online Merchant")
                    val link = obj.optString("product_link").ifBlank { obj.optString("link") }
                        .ifBlank {
                            "https://www.google.com/search?tbm=shop&q=${URLEncoder.encode(title, "UTF-8")}"
                        }
                    val imageUrl = obj.optString("thumbnail")
                    val rating = obj.optDouble("rating", 0.0)
                    val delivery = obj.optString("delivery", "See retailer checkout")
                    candidates += GiftCandidate(
                        localId = obj.optString("product_id", "live_$i"),
                        title = title,
                        description = obj.optString("snippet", "Verified listing from $merchant."),
                        whyItFits = "Live merchant listing matching \"$query\".",
                        searchKeywords = title,
                        category = "Live Offer",
                        occasion = occasion,
                        recipientName = recipientName,
                        merchant = merchant,
                        priceLabel = priceLabel,
                        priceValue = priceValue,
                        currency = currency,
                        imageUrl = imageUrl,
                        purchaseUrl = link,
                        availability = delivery,
                        priceSource = PriceSource.LIVE_API,
                        rating = rating.coerceIn(0.0, 5.0),
                        personalizable = title.contains("custom", ignoreCase = true) ||
                            title.contains("personalized", ignoreCase = true),
                        personalizationTip = "Verify gift wrapping and custom options at $merchant.",
                        deliveryEstimate = delivery,
                        retailerLinks = listOf(
                            RetailerLink(merchant, link, priceLabel, true)
                        ) + buildRetailerLinks(title, title, "Compare", false).take(2),
                    )
                }
                LiveShoppingResult(
                    isConfigured = true,
                    providerName = "SerpAPI Google Shopping",
                    items = candidates,
                    statusMessage = "Loaded ${candidates.size} live listings.",
                )
            }
        } catch (e: Exception) {
            LiveShoppingResult(
                isConfigured = true,
                providerName = "SerpAPI Google Shopping",
                items = emptyList(),
                statusMessage = e.localizedMessage ?: "Live product search failed.",
            )
        }
    }

    /**
     * Real OpenStreetMap Nominatim geocoding for manual city/neighborhood search (no API key needed).
     */
    suspend fun geocodeLocation(placeQuery: String): GeoPoint? = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(placeQuery.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded")
                .header("User-Agent", "GIFTY-Android-App/1.0 (com.aistudio.gifty.kmpzqx)")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val arr = JSONArray(resp.body?.string().orEmpty())
                if (arr.length() == 0) return@withContext null
                val first = arr.getJSONObject(0)
                GeoPoint(
                    latitude = first.getString("lat").toDouble(),
                    longitude = first.getString("lon").toDouble(),
                    label = first.optString("display_name", placeQuery).split(",").take(2).joinToString(","),
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Queries genuine physical gift shops, florists, bookstores, boutiques, craft stores, and jewelers.
     * Uses Google Places API (New) when GOOGLE_PLACES_API_KEY is configured, otherwise queries
     * multiple OpenStreetMap Overpass mirrors with automatic failover and a Nominatim fallback.
     */
    suspend fun fetchNearbyGiftStores(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 5000,
    ): List<NearbyStore> = withContext(Dispatchers.IO) {
        val placesKey = BuildConfig.GOOGLE_PLACES_API_KEY
        if (placesKey.isNotBlank()) {
            try {
                val googleStores = fetchFromGooglePlaces(latitude, longitude, radiusMeters, placesKey)
                if (googleStores.isNotEmpty()) return@withContext googleStores
            } catch (_: Exception) {
                // Fall through to OpenStreetMap mirrors
            }
        }

        val overpassMirrors = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
        )
        val overpassQuery = """
            [out:json][timeout:15];
            nwr["shop"~"gift|florist|books|jewelry|boutique|craft|stationery|department_store|chocolate|candle|cosmetics|perfumery|toys|art"](around:$radiusMeters,$latitude,$longitude);
            out center 30;
        """.trimIndent()

        var lastError: String? = null
        for (mirrorUrl in overpassMirrors) {
            try {
                val req = Request.Builder()
                    .url(mirrorUrl)
                    .header("User-Agent", "GIFTY-Android-App/1.0 (com.aistudio.gifty.kmpzqx)")
                    .header("Accept", "application/json")
                    .post(overpassQuery.toRequestBody("text/plain".toMediaType()))
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        lastError = "HTTP ${resp.code}"
                        return@use
                    }
                    val body = resp.body?.string().orEmpty()
                    val parsed = parseOverpassStores(body, latitude, longitude)
                    return@withContext parsed
                }
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: e.javaClass.simpleName
            }
        }

        // Fallback to OpenStreetMap Nominatim bounded POI search if all Overpass mirrors are down.
        val nominatimStores = fetchFromNominatimFallback(latitude, longitude, radiusMeters)
        if (nominatimStores.isNotEmpty()) return@withContext nominatimStores

        throw IllegalStateException(
            "Store discovery mirrors are temporarily unavailable (${lastError ?: "network error"}). Please try again shortly."
        )
    }

    private fun fetchFromGooglePlaces(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        apiKey: String,
    ): List<NearbyStore> {
        val payload = JSONObject().apply {
            put(
                "includedTypes",
                JSONArray(listOf("gift_shop", "florist", "book_store", "jewelry_store", "home_goods_store", "clothing_store"))
            )
            put("maxResultCount", 20)
            put(
                "locationRestriction",
                JSONObject().put(
                    "circle",
                    JSONObject()
                        .put("center", JSONObject().put("latitude", latitude).put("longitude", longitude))
                        .put("radius", radiusMeters.coerceIn(500, 50000).toDouble())
                )
            )
        }
        val req = Request.Builder()
            .url("https://places.googleapis.com/v1/places:searchNearby")
            .header("X-Goog-Api-Key", apiKey)
            .header(
                "X-Goog-FieldMask",
                "places.id,places.displayName,places.formattedAddress,places.location,places.primaryTypeDisplayName,places.rating,places.userRatingCount,places.regularOpeningHours.weekdayDescriptions,places.nationalPhoneNumber,places.websiteUri"
            )
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Google Places API returned HTTP ${resp.code}.")
            }
            val json = JSONObject(resp.body?.string().orEmpty())
            val places = json.optJSONArray("places") ?: JSONArray()
            val stores = mutableListOf<NearbyStore>()
            for (i in 0 until places.length()) {
                val p = places.getJSONObject(i)
                val name = p.optJSONObject("displayName")?.optString("text").orEmpty()
                if (name.isBlank()) continue
                val loc = p.optJSONObject("location") ?: continue
                val lat = loc.optDouble("latitude", Double.NaN)
                val lon = loc.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) continue
                val category = p.optJSONObject("primaryTypeDisplayName")?.optString("text")
                    ?.takeIf { it.isNotBlank() } ?: "Gift Shop"
                val hours = p.optJSONObject("regularOpeningHours")
                    ?.optJSONArray("weekdayDescriptions")
                    ?.optString(0)
                    .orEmpty()
                stores += NearbyStore(
                    id = "gp_${p.optString("id", i.toString())}",
                    name = name,
                    category = category,
                    address = p.optString("formattedAddress", "%.4f, %.4f".format(lat, lon)),
                    latitude = lat,
                    longitude = lon,
                    distanceKm = haversineKm(latitude, longitude, lat, lon),
                    openingHours = hours,
                    phone = p.optString("nationalPhoneNumber"),
                    website = p.optString("websiteUri"),
                    source = "Google Places",
                    rating = p.optDouble("rating", 0.0).coerceIn(0.0, 5.0),
                    userRatingCount = p.optInt("userRatingCount", 0).coerceAtLeast(0),
                )
            }
            return stores.sortedBy { it.distanceKm }
        }
    }

    private fun parseOverpassStores(
        body: String,
        originLat: Double,
        originLon: Double,
    ): List<NearbyStore> {
        val json = JSONObject(body)
        val elements = json.optJSONArray("elements") ?: JSONArray()
        val stores = mutableListOf<NearbyStore>()
        for (i in 0 until elements.length()) {
            val el = elements.getJSONObject(i)
            val tags = el.optJSONObject("tags") ?: continue
            val name = tags.optString("name").ifBlank { continue }
            val lat = if (el.has("lat")) el.getDouble("lat") else el.optJSONObject("center")?.optDouble("lat") ?: continue
            val lon = if (el.has("lon")) el.getDouble("lon") else el.optJSONObject("center")?.optDouble("lon") ?: continue
            val rawShop = tags.optString("shop", "gift")
            val category = rawShop.replace('_', ' ').replaceFirstChar { it.uppercase() }
            val street = listOfNotNull(
                tags.optString("addr:housenumber").takeIf { it.isNotBlank() },
                tags.optString("addr:street").takeIf { it.isNotBlank() },
            ).joinToString(" ")
            val city = tags.optString("addr:city")
            val address = listOf(street, city).filter { it.isNotBlank() }.joinToString(", ")
                .ifBlank { "%.4f, %.4f".format(lat, lon) }
            stores += NearbyStore(
                id = "${el.optString("type")}_${el.optLong("id")}",
                name = name,
                category = category,
                address = address,
                latitude = lat,
                longitude = lon,
                distanceKm = haversineKm(originLat, originLon, lat, lon),
                openingHours = tags.optString("opening_hours"),
                phone = tags.optString("phone").ifBlank { tags.optString("contact:phone") },
                website = tags.optString("website").ifBlank { tags.optString("contact:website") },
                source = "OpenStreetMap",
            )
        }
        return stores.sortedBy { it.distanceKm }
    }

    private fun fetchFromNominatimFallback(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
    ): List<NearbyStore> {
        val latDelta = radiusMeters / 111_320.0
        val cosLat = cos(Math.toRadians(latitude)).coerceAtLeast(0.1)
        val lonDelta = radiusMeters / (111_320.0 * cosLat)
        val left = longitude - lonDelta
        val right = longitude + lonDelta
        val top = latitude + latDelta
        val bottom = latitude - latDelta

        val seen = linkedMapOf<String, NearbyStore>()
        val queries = listOf("gift shop" to "Gift", "florist" to "Florist", "bookshop" to "Books")
        for ((term, category) in queries) {
            try {
                val encoded = URLEncoder.encode(term, "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?format=json&limit=10" +
                    "&bounded=1&viewbox=$left,$top,$right,$bottom&q=$encoded"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "GIFTY-Android-App/1.0 (com.aistudio.gifty.kmpzqx)")
                    .header("Accept", "application/json")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val placeId = obj.optString("place_id", "${term}_$i")
                        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                        val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                        val displayName = obj.optString("display_name")
                        val name = obj.optString("name").ifBlank { displayName.substringBefore(",").trim() }
                        if (name.isBlank()) continue
                        val address = displayName.split(",").drop(1).take(3).joinToString(",") { it.trim() }
                            .ifBlank { "%.4f, %.4f".format(lat, lon) }
                        seen.putIfAbsent(
                            "nom_$placeId",
                            NearbyStore(
                                id = "nom_$placeId",
                                name = name,
                                category = category,
                                address = address,
                                latitude = lat,
                                longitude = lon,
                                distanceKm = haversineKm(latitude, longitude, lat, lon),
                                source = "OpenStreetMap",
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                // Try next query term
            }
        }
        return seen.values.sortedBy { it.distanceKm }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
