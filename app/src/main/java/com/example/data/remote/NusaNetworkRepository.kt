package com.example.data.remote

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.data.AppLanguage
import com.example.data.GeoPoint
import com.example.data.HazardType
import com.example.data.ParkingDifficulty
import com.example.data.PoiItem
import com.example.data.RoadHazardDoc
import com.example.data.RoadWidthFilter
import com.example.data.RouteOption
import com.example.data.RouteStep
import com.example.data.RouteTrafficSegment
import com.example.data.SearchSuggestion
import com.example.data.TrafficLevel
import com.example.data.TransitModeType
import com.example.data.VehicleMode
import com.example.ui.i18n.resolveEffectiveLanguage
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// --- Photon Geocoding DTOs ---
@JsonClass(generateAdapter = true)
data class PhotonResponse(
    val features: List<PhotonFeature> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class PhotonFeature(
    val geometry: PhotonGeometry? = null,
    val properties: PhotonProperties? = null,
)

@JsonClass(generateAdapter = true)
data class PhotonGeometry(
    val coordinates: List<Double> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class PhotonProperties(
    val name: String? = null,
    val street: String? = null,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null,
    val osm_value: String? = null,
)

// --- Nominatim Geocoding DTOs ---
@JsonClass(generateAdapter = true)
data class NominatimReverseResponse(
    val name: String? = null,
    val display_name: String? = null,
)

@JsonClass(generateAdapter = true)
data class NominatimSearchResult(
    val place_id: Long = 0L,
    val lat: String? = null,
    val lon: String? = null,
    val name: String? = null,
    val display_name: String? = null,
    val type: String? = null,
    val category: String? = null,
)

// --- OSRM Routing DTOs ---
@JsonClass(generateAdapter = true)
data class OsrmRouteResponse(
    val code: String? = null,
    val routes: List<OsrmRoute> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OsrmRoute(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val geometry: OsrmGeometry? = null,
    val legs: List<OsrmLeg> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OsrmGeometry(
    val coordinates: List<List<Double>> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OsrmLeg(
    val steps: List<OsrmStep> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OsrmStep(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val name: String? = null,
    val maneuver: OsrmManeuver? = null,
)

@JsonClass(generateAdapter = true)
data class OsrmManeuver(
    val type: String? = null,
    val modifier: String? = null,
    val location: List<Double> = emptyList(),
    val exit: Int? = null,
)

// --- Open-Meteo Air Quality DTOs ---
@JsonClass(generateAdapter = true)
data class AirQualityResponse(
    val current: AirQualityCurrent? = null,
)

@JsonClass(generateAdapter = true)
data class AirQualityCurrent(
    val pm2_5: Double? = null,
    val us_aqi: Int? = null,
)

// --- Overpass POI DTOs ---
@JsonClass(generateAdapter = true)
data class OverpassResponse(
    val elements: List<OverpassElement> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OverpassElement(
    val id: Long = 0L,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenter? = null,
    val geometry: List<OverpassCenter>? = null,
    val tags: Map<String, String>? = null,
)

@JsonClass(generateAdapter = true)
data class OverpassCenter(
    val lat: Double = 0.0,
    val lon: Double = 0.0,
)

private interface PhotonApi {
    @GET("api/")
    suspend fun search(
        @Query("q") query: String,
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("limit") limit: Int = 8,
        @Query("lang") lang: String = "id",
    ): PhotonResponse
}

private interface NominatimApi {
    @GET("reverse")
    suspend fun reverse(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("format") format: String = "jsonv2",
        @Query("accept-language") lang: String = "id",
    ): NominatimReverseResponse

    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("limit") limit: Int = 8,
        @Query("accept-language") lang: String = "id",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("viewbox") viewbox: String? = null,
        @Query("bounded") bounded: Int = 0,
    ): List<NominatimSearchResult>
}

private interface OsrmApi {
    @GET("route/v1/{profile}/{coordinates}")
    suspend fun route(
        @Path("profile") profile: String,
        @Path(value = "coordinates", encoded = true) coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson",
        @Query("steps") steps: Boolean = true,
        @Query("alternatives") alternatives: Boolean = true,
        @Query("exclude") exclude: String? = null,
    ): OsrmRouteResponse
}

private interface AirQualityApi {
    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "pm2_5,us_aqi",
    ): AirQualityResponse
}

private interface OverpassApi {
    @FormUrlEncoded
    @POST("api/interpreter")
    suspend fun queryPois(@Field("data") data: String): OverpassResponse
}

class NusaNetworkRepository(
    private val appContext: Context? = null,
) {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(26, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "NusaNav-Android/1.0 (contact@nusanav.app)")
                .header("Accept", "application/json")
                .build()
            chain.proceed(req)
        }
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private fun buildRetrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    private val photonApi = buildRetrofit("https://photon.komoot.io/").create(PhotonApi::class.java)
    private val nominatimApi = buildRetrofit("https://nominatim.openstreetmap.org/").create(NominatimApi::class.java)
    private val osrmApi = buildRetrofit("https://router.project-osrm.org/").create(OsrmApi::class.java)
    private val airQualityApi = buildRetrofit("https://air-quality-api.open-meteo.com/").create(AirQualityApi::class.java)
    private val overpassApi = buildRetrofit("https://overpass-api.de/").create(OverpassApi::class.java)

    fun hasInternetConnection(): Boolean {
        val ctx = appContext ?: return true
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    suspend fun searchPlaces(
        query: String,
        biasCenter: GeoPoint,
        language: AppLanguage = AppLanguage.ID,
    ): Result<List<SearchSuggestion>> {
        val effLang = resolveEffectiveLanguage(language)
        val parsedCoord = parseCoordinatesOrNull(query)
        if (parsedCoord != null) {
            val coordTitle = when (effLang) {
                AppLanguage.ID -> "Koordinat %.5f, %.5f"
                AppLanguage.JA -> "座標 %.5f, %.5f"
                AppLanguage.ZH -> "坐标 %.5f, %.5f"
                AppLanguage.KO -> "좌표 %.5f, %.5f"
                AppLanguage.AR -> "إحداثيات %.5f, %.5f"
                AppLanguage.ES -> "Coordenadas %.5f, %.5f"
                else -> "Coordinates %.5f, %.5f"
            }.format(parsedCoord.latitude, parsedCoord.longitude)
            val coordSub = when (effLang) {
                AppLanguage.ID -> "Titik koordinat langsung"
                AppLanguage.JA -> "ダイレクト座標"
                AppLanguage.ZH -> "直接坐标点"
                AppLanguage.KO -> "직접 좌표 지점"
                AppLanguage.AR -> "نقطة إحداثيات مباشرة"
                AppLanguage.ES -> "Coordenada directa"
                else -> "Direct coordinate point"
            }
            val coordCat = if (effLang == AppLanguage.ID) "Koordinat" else "GPS"
            return Result.success(
                listOf(
                    SearchSuggestion(
                        id = "coord_${parsedCoord.latitude}_${parsedCoord.longitude}",
                        title = coordTitle,
                        subtitle = coordSub,
                        latitude = parsedCoord.latitude,
                        longitude = parsedCoord.longitude,
                        category = coordCat,
                    ),
                ),
            )
        }

        val trimmedQuery = query.trim()
        val fallbackPrefix = if (effLang == AppLanguage.ID) "Lokasi" else "Place"
        val expandedQueries = expandIndonesianSearchQueries(trimmedQuery)
        val safePhotonLang = when (effLang.photonLang.lowercase()) {
            "en", "de", "fr", "it", "default" -> effLang.photonLang.lowercase()
            else -> "default"
        }

        // Run Photon, Nominatim, and Android Geocoder (Google Play Services) in parallel over the internet
        val (photonRes, nominatimRes, geocoderRes) = coroutineScope {
            val photonDeferred = async(Dispatchers.IO) {
                runCatching {
                    withTimeoutOrNull(7500L) {
                        val response = photonApi.search(
                            query = expandedQueries.first(),
                            lat = biasCenter.latitude,
                            lon = biasCenter.longitude,
                            limit = 8,
                            lang = safePhotonLang,
                        )
                        response.features.mapIndexedNotNull { idx, feature ->
                            val coords = feature.geometry?.coordinates ?: return@mapIndexedNotNull null
                            if (coords.size < 2) return@mapIndexedNotNull null
                            val props = feature.properties
                            val title = props?.name?.takeIf { it.isNotBlank() }
                                ?: props?.street?.takeIf { it.isNotBlank() }
                                ?: "$fallbackPrefix #$idx"
                            val subtitle = listOfNotNull(props?.street, props?.city, props?.state, props?.country)
                                .distinct()
                                .joinToString(", ")
                                .ifBlank { "%.4f, %.4f".format(coords[1], coords[0]) }
                            SearchSuggestion(
                                id = "photon_${idx}_${coords[1]}_${coords[0]}",
                                title = title,
                                subtitle = subtitle,
                                latitude = coords[1],
                                longitude = coords[0],
                                category = props?.osm_value ?: fallbackPrefix,
                            )
                        }
                    } ?: throw IllegalStateException("Photon timeout")
                }
            }

            val nominatimDeferred = async(Dispatchers.IO) {
                runCatching {
                    withTimeoutOrNull(8500L) {
                        val viewbox = "%.4f,%.4f,%.4f,%.4f".format(
                            biasCenter.longitude - 0.8,
                            biasCenter.latitude + 0.8,
                            biasCenter.longitude + 0.8,
                            biasCenter.latitude - 0.8,
                        )
                        val hits = mutableListOf<SearchSuggestion>()
                        for (candidateQuery in expandedQueries) {
                            val nomResults = nominatimApi.search(
                                query = candidateQuery,
                                lang = effLang.nominatimLang,
                                viewbox = viewbox,
                                bounded = 0,
                            )
                            nomResults.forEach { res ->
                                val lat = res.lat?.toDoubleOrNull() ?: return@forEach
                                val lon = res.lon?.toDoubleOrNull() ?: return@forEach
                                val display = res.display_name.orEmpty()
                                val title = res.name?.takeIf { it.isNotBlank() }
                                    ?: display.substringBefore(",").trim().ifBlank { fallbackPrefix }
                                val subtitle = display.substringAfter(",", "").trim()
                                    .ifBlank { "%.4f, %.4f".format(lat, lon) }
                                hits.add(
                                    SearchSuggestion(
                                        id = "nom_${res.place_id}_${lat}_${lon}",
                                        title = title,
                                        subtitle = subtitle,
                                        latitude = lat,
                                        longitude = lon,
                                        category = res.type?.replaceFirstChar { it.uppercase() } ?: fallbackPrefix,
                                    ),
                                )
                            }
                            if (hits.isNotEmpty()) break
                        }
                        hits
                    } ?: throw IllegalStateException("Nominatim timeout")
                }
            }

            val geocoderDeferred = async(Dispatchers.IO) {
                searchWithAndroidGeocoder(
                    query = expandedQueries.last(),
                    biasCenter = biasCenter,
                    language = effLang,
                    fallbackPrefix = fallbackPrefix,
                )
            }

            Triple(
                photonDeferred.await(),
                nominatimDeferred.await(),
                geocoderDeferred.await(),
            )
        }

        val combined = mutableListOf<SearchSuggestion>()
        photonRes.getOrNull()?.let { combined.addAll(it) }
        nominatimRes.getOrNull()?.let { combined.addAll(it) }
        geocoderRes.getOrNull()?.let { combined.addAll(it) }

        val anySuccess = photonRes.isSuccess || nominatimRes.isSuccess || geocoderRes.isSuccess
        val lastError = photonRes.exceptionOrNull()
            ?: nominatimRes.exceptionOrNull()
            ?: geocoderRes.exceptionOrNull()

        val deduped = deduplicateByRadius(combined, biasCenter, minMeters = 15.0)
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
            .take(15)
        return if (deduped.isNotEmpty() || anySuccess) {
            Result.success(deduped)
        } else {
            Result.failure(lastError as? Exception ?: IllegalStateException("Search failed"))
        }
    }

    /**
     * Google Maps-style multi-point search: queries Overpass API within 4,000 m (expanding to
     * 8,000 m when fewer than 3 results match) combined with Photon (limit=15) & Nominatim/Geocoder,
     * removes duplicates within < 15 m, computes Haversine distances, and sorts nearest-first.
     */
    suspend fun searchAllNearby(
        query: String,
        center: GeoPoint,
        language: AppLanguage = AppLanguage.ID,
    ): Result<List<SearchSuggestion>> {
        val effLang = resolveEffectiveLanguage(language)
        val parsedCoord = parseCoordinatesOrNull(query)
        if (parsedCoord != null) {
            val d = haversineMeters(center, parsedCoord)
            val coordTitle = when (effLang) {
                AppLanguage.ID -> "Koordinat %.5f, %.5f"
                AppLanguage.JA -> "座標 %.5f, %.5f"
                AppLanguage.ZH -> "坐标 %.5f, %.5f"
                AppLanguage.KO -> "좌표 %.5f, %.5f"
                AppLanguage.AR -> "إحداثيات %.5f, %.5f"
                AppLanguage.ES -> "Coordenadas %.5f, %.5f"
                else -> "Coordinates %.5f, %.5f"
            }.format(parsedCoord.latitude, parsedCoord.longitude)
            return Result.success(
                listOf(
                    SearchSuggestion(
                        id = "coord_${parsedCoord.latitude}_${parsedCoord.longitude}",
                        title = coordTitle,
                        subtitle = if (effLang == AppLanguage.ID) "Titik koordinat langsung" else "Direct coordinate point",
                        latitude = parsedCoord.latitude,
                        longitude = parsedCoord.longitude,
                        category = if (effLang == AppLanguage.ID) "Koordinat" else "GPS",
                        distanceMeters = d,
                    ),
                ),
            )
        }

        val trimmed = query.trim()
        val fallbackPrefix = if (effLang == AppLanguage.ID) "Lokasi" else "Place"
        val expandedQueries = expandIndonesianSearchQueries(trimmed)
        val safePhotonLang = when (effLang.photonLang.lowercase()) {
            "en", "de", "fr", "it", "default" -> effLang.photonLang.lowercase()
            else -> "default"
        }

        val (overpassRes, photonRes) = coroutineScope {
            val overpassDeferred = async(Dispatchers.IO) {
                runCatching {
                    val primary = queryOverpassKeyword(trimmed, center, radiusMeters = 4000, fallbackPrefix = fallbackPrefix)
                    if (primary.size < 3) {
                        val expanded = queryOverpassKeyword(trimmed, center, radiusMeters = 8000, fallbackPrefix = fallbackPrefix)
                        (primary + expanded)
                    } else {
                        primary
                    }
                }
            }
            val photonDeferred = async(Dispatchers.IO) {
                runCatching {
                    withTimeoutOrNull(8500L) {
                        val response = photonApi.search(
                            query = categoryToPhotonKeyword(expandedQueries.first()),
                            lat = center.latitude,
                            lon = center.longitude,
                            limit = 15,
                            lang = safePhotonLang,
                        )
                        response.features.mapIndexedNotNull { idx, feature ->
                            val coords = feature.geometry?.coordinates ?: return@mapIndexedNotNull null
                            if (coords.size < 2) return@mapIndexedNotNull null
                            val props = feature.properties
                            val title = props?.name?.takeIf { it.isNotBlank() }
                                ?: props?.street?.takeIf { it.isNotBlank() }
                                ?: "$fallbackPrefix #$idx"
                            val subtitle = listOfNotNull(props?.street, props?.city, props?.state, props?.country)
                                .distinct()
                                .joinToString(", ")
                                .ifBlank { "%.4f, %.4f".format(coords[1], coords[0]) }
                            SearchSuggestion(
                                id = "photon_${idx}_${coords[1]}_${coords[0]}",
                                title = title,
                                subtitle = subtitle,
                                latitude = coords[1],
                                longitude = coords[0],
                                category = props?.osm_value ?: fallbackPrefix,
                            )
                        }
                    } ?: emptyList()
                }
            }
            overpassDeferred.await() to photonDeferred.await()
        }

        val combined = mutableListOf<SearchSuggestion>()
        overpassRes.getOrNull()?.let { combined.addAll(it) }
        photonRes.getOrNull()?.let { combined.addAll(it) }

        // If very few results came from Overpass + Photon (e.g. specific campus/landmark far away), run Nominatim + Geocoder
        var extraSuccess = false
        if (combined.size < 3) {
            val fallbackSearch = searchPlaces(trimmed, center, effLang)
            fallbackSearch.getOrNull()?.let {
                combined.addAll(it)
                extraSuccess = true
            }
        }

        val deduped = deduplicateByRadius(combined, center, minMeters = 15.0)
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
            .take(60)

        val anySuccess = overpassRes.isSuccess || photonRes.isSuccess || extraSuccess
        val lastError = overpassRes.exceptionOrNull() ?: photonRes.exceptionOrNull()

        return if (deduped.isNotEmpty() || anySuccess) {
            Result.success(deduped)
        } else {
            Result.failure(lastError as? Exception ?: IllegalStateException("Multi-point search failed"))
        }
    }

    private suspend fun queryOverpassKeyword(
        keyword: String,
        center: GeoPoint,
        radiusMeters: Int,
        fallbackPrefix: String,
    ): List<SearchSuggestion> {
        val ql = buildOverpassPoiQuery(
            keyword = keyword,
            lat = center.latitude,
            lon = center.longitude,
            radiusMeters = radiusMeters,
        )
        val response = withTimeoutOrNull(22_000L) {
            overpassApi.queryPois(ql)
        } ?: return emptyList()

        return response.elements.mapNotNull { el ->
            val tags = el.tags ?: return@mapNotNull null
            val lat = el.lat ?: el.center?.lat ?: return@mapNotNull null
            val lon = el.lon ?: el.center?.lon ?: return@mapNotNull null
            val title = tags["name"]?.takeIf { it.isNotBlank() }
                ?: tags["brand"]?.takeIf { it.isNotBlank() }
                ?: tags["shop"]?.replaceFirstChar { it.uppercase() }
                ?: tags["amenity"]?.replaceFirstChar { it.uppercase() }
                ?: return@mapNotNull null
            val subtitle = listOfNotNull(
                tags["addr:street"]?.let { st ->
                    val num = tags["addr:housenumber"]
                    if (num != null) "$st No. $num" else st
                },
                tags["addr:suburb"] ?: tags["addr:city"],
                tags["brand"]?.takeIf { !title.contains(it, ignoreCase = true) },
            ).distinct().joinToString(", ").ifBlank { "%.4f, %.4f".format(lat, lon) }
            val cat = (tags["amenity"] ?: tags["shop"] ?: fallbackPrefix)
                .replace("_", " ")
                .replaceFirstChar { it.uppercase() }
            SearchSuggestion(
                id = "ovp_${el.id}_${lat}_${lon}",
                title = title,
                subtitle = subtitle,
                latitude = lat,
                longitude = lon,
                category = cat,
                distanceMeters = haversineMeters(center, GeoPoint(lat, lon)),
            )
        }
    }

    private suspend fun searchWithAndroidGeocoder(
        query: String,
        biasCenter: GeoPoint,
        language: AppLanguage,
        fallbackPrefix: String,
    ): Result<List<SearchSuggestion>> {
        val ctx = appContext ?: return Result.failure(IllegalStateException("No context"))
        return try {
            if (!Geocoder.isPresent()) {
                return Result.failure(IllegalStateException("Geocoder unavailable"))
            }
            val locale = Locale.forLanguageTag(language.bcp47Tag)
            val geocoder = Geocoder(ctx, locale)
            val addresses = fetchGeocoderAddresses(geocoder, query)
                .ifEmpty {
                    if (biasCenter.latitude in -11.5..6.5 && biasCenter.longitude in 94.5..141.5 &&
                        !query.contains("indonesia", ignoreCase = true)
                    ) {
                        fetchGeocoderAddresses(geocoder, "$query, Indonesia")
                    } else {
                        emptyList()
                    }
                }
            val mapped = addresses.mapIndexed { idx, addr ->
                val addressLine = (0..addr.maxAddressLineIndex.coerceAtLeast(0))
                    .mapNotNull { i -> addr.getAddressLine(i) }
                    .joinToString(", ")
                val title = addr.featureName?.takeIf { it.isNotBlank() && !it.all { ch -> ch.isDigit() } }
                    ?: addressLine.substringBefore(",").trim().ifBlank { query }
                val subtitle = addressLine.ifBlank {
                    listOfNotNull(addr.thoroughfare, addr.subLocality, addr.locality, addr.adminArea, addr.countryName)
                        .distinct()
                        .joinToString(", ")
                        .ifBlank { "%.4f, %.4f".format(addr.latitude, addr.longitude) }
                }
                SearchSuggestion(
                    id = "geo_${idx}_${addr.latitude}_${addr.longitude}",
                    title = title,
                    subtitle = subtitle,
                    latitude = addr.latitude,
                    longitude = addr.longitude,
                    category = addr.locality ?: addr.subAdminArea ?: fallbackPrefix,
                )
            }
            Result.success(mapped)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchGeocoderAddresses(geocoder: Geocoder, query: String): List<Address> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(4500L) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(
                        query,
                        6,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses)
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(emptyList())
                            }
                        },
                    )
                }
            }.orEmpty()
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 6).orEmpty()
            }
        }
    }

    suspend fun reverseGeocode(
        point: GeoPoint,
        language: AppLanguage = AppLanguage.ID,
    ): Result<String> {
        val effLang = resolveEffectiveLanguage(language)
        try {
            val res = nominatimApi.reverse(
                lat = point.latitude,
                lon = point.longitude,
                lang = effLang.nominatimLang,
            )
            val label = res.display_name?.takeIf { it.isNotBlank() }
                ?: res.name?.takeIf { it.isNotBlank() }
            if (label != null) return Result.success(label)
        } catch (_: Exception) {
            // Fall through to Android Geocoder below
        }

        val ctx = appContext
        if (ctx != null && Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(ctx, Locale.forLanguageTag(effLang.bcp47Tag))
                val addrList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(4000L) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(
                                point.latitude,
                                point.longitude,
                                1,
                                object : Geocoder.GeocodeListener {
                                    override fun onGeocode(addresses: MutableList<Address>) {
                                        if (cont.isActive) cont.resume(addresses)
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (cont.isActive) cont.resume(emptyList())
                                    }
                                },
                            )
                        }
                    }.orEmpty()
                } else {
                    withContext(Dispatchers.IO) {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(point.latitude, point.longitude, 1).orEmpty()
                    }
                }
                val first = addrList.firstOrNull()
                val line = first?.getAddressLine(0)?.takeIf { it.isNotBlank() }
                if (line != null) return Result.success(line)
            } catch (_: Exception) {
                // Fall back to formatted coordinates
            }
        }

        return Result.failure(IllegalStateException("Reverse geocode unavailable"))
    }

    suspend fun fetchAirQuality(point: GeoPoint): Pair<Int?, Double?> {
        return try {
            val res = airQualityApi.getAirQuality(point.latitude, point.longitude)
            res.current?.us_aqi to res.current?.pm2_5
        } catch (_: Exception) {
            null to null
        }
    }

    suspend fun calculateRoutes(
        origin: GeoPoint,
        destination: GeoPoint,
        vehicleMode: VehicleMode,
        widthFilter: RoadWidthFilter,
        ecoRouting: Boolean,
        activeHazards: List<RoadHazardDoc>,
        avoidTolls: Boolean = false,
        avoidFerries: Boolean = false,
        language: AppLanguage = AppLanguage.ID,
        originLabel: String = "Lokasi Anda",
        destinationLabel: String = "Tujuan",
    ): Result<List<RouteOption>> {
        val effLang = resolveEffectiveLanguage(language)
        return try {
            val straightMeters = haversineMeters(origin, destination)
            val isCrossContinentFallback = straightMeters > 1_200_000.0
            val effectiveOrigin = when {
                isCrossContinentFallback -> {
                    val monas = com.example.data.NusantaraPresets.defaultOrigin
                    if (haversineMeters(monas, destination) < 100.0) {
                        GeoPoint(-6.194957, 106.823057) // Bundaran HI
                    } else {
                        monas
                    }
                }
                straightMeters < 15.0 -> {
                    val monas = com.example.data.NusantaraPresets.defaultOrigin
                    if (haversineMeters(monas, destination) < 100.0) {
                        GeoPoint(-6.194957, 106.823057)
                    } else {
                        monas
                    }
                }
                else -> origin
            }

            if (vehicleMode == VehicleMode.TRANSIT) {
                return calculateTransitRoutesInternal(
                    effectiveOrigin = effectiveOrigin,
                    destination = destination,
                    originLabel = originLabel,
                    destinationLabel = destinationLabel,
                    language = effLang,
                )
            }

            val coordParam = "${effectiveOrigin.longitude},${effectiveOrigin.latitude};${destination.longitude},${destination.latitude}"
            val excludeList = buildList {
                if (avoidTolls && vehicleMode.osrmProfile == "driving") add("toll")
                if (avoidFerries && vehicleMode.osrmProfile == "driving") add("ferry")
            }
            val excludeParam = excludeList.takeIf { it.isNotEmpty() }?.joinToString(",")
            val response = try {
                if (excludeParam != null) {
                    try {
                        osrmApi.route(profile = vehicleMode.osrmProfile, coordinates = coordParam, exclude = excludeParam)
                    } catch (_: Exception) {
                        osrmApi.route(profile = vehicleMode.osrmProfile, coordinates = coordParam)
                    }
                } else {
                    osrmApi.route(profile = vehicleMode.osrmProfile, coordinates = coordParam)
                }
            } catch (_: Exception) {
                try {
                    osrmApi.route(
                        profile = vehicleMode.osrmProfile,
                        coordinates = coordParam,
                        alternatives = false,
                    )
                } catch (_: Exception) {
                    try {
                        osrmApi.route(
                            profile = "driving",
                            coordinates = coordParam,
                            alternatives = false,
                        )
                    } catch (_: Exception) {
                        OsrmRouteResponse(
                            code = "Ok",
                            routes = listOf(
                                OsrmRoute(
                                    distance = straightMeters,
                                    duration = straightMeters / 10.0,
                                    geometry = OsrmGeometry(
                                        coordinates = listOf(
                                            listOf(effectiveOrigin.longitude, effectiveOrigin.latitude),
                                            listOf(destination.longitude, destination.latitude),
                                        ),
                                    ),
                                    legs = listOf(
                                        OsrmLeg(
                                            steps = listOf(
                                                OsrmStep(
                                                    distance = straightMeters,
                                                    duration = straightMeters / 10.0,
                                                    name = "Jalur Langsung",
                                                    maneuver = OsrmManeuver(
                                                        type = "depart",
                                                        modifier = "straight",
                                                        location = listOf(effectiveOrigin.longitude, effectiveOrigin.latitude),
                                                    ),
                                                ),
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        )
                    }
                }
            }
            if (response.routes.isEmpty()) {
                val noRouteMsg = when (effLang) {
                    AppLanguage.ID -> "Rute darat tidak ditemukan antara titik awal dan tujuan"
                    AppLanguage.JA -> "出発地と目的地の間に道路ルートが見つかりませんでした"
                    AppLanguage.ZH -> "起点与终点之间未找到可用道路路线"
                    AppLanguage.KO -> "출발지와 목적지 사이의 도로 경로를 찾을 수 없습니다"
                    AppLanguage.AR -> "تعذر العثور على مسار بري بين نقطة البداية والوجهة"
                    AppLanguage.ES -> "No se encontró ruta por carretera entre el origen y el destino"
                    else -> "No road route found between origin and destination"
                }
                return Result.failure(IllegalStateException(noRouteMsg))
            }

            // Sample live AQI at midpoint and destination for Eco/Health cost scoring
            val midPoint = GeoPoint(
                (effectiveOrigin.latitude + destination.latitude) / 2.0,
                (effectiveOrigin.longitude + destination.longitude) / 2.0,
            )
            val (midAqi, midPm25) = fetchAirQuality(midPoint)
            val (destAqi, destPm25) = fetchAirQuality(destination)

            val defaultRoadFallback = when (effLang) {
                AppLanguage.ID -> "Jalan Lokal"
                AppLanguage.JA -> "一般道"
                AppLanguage.ZH -> "本地道路"
                AppLanguage.KO -> "일반 도로"
                AppLanguage.AR -> "طريق محلي"
                AppLanguage.ES -> "Vía local"
                else -> "Local Road"
            }

            val rawOptions = response.routes.take(3).mapIndexed { idx, route ->
                val geoPoints = route.geometry?.coordinates.orEmpty().mapNotNull { pair ->
                    if (pair.size >= 2) GeoPoint(pair[1], pair[0]) else null
                }
                val rawSteps = route.legs.firstOrNull()?.steps.orEmpty()
                val hazardsOnRoute = activeHazards.count { hazard ->
                    val hazardPt = GeoPoint(hazard.latitude, hazard.longitude)
                    distancePointToPolylineMeters(hazardPt, geoPoints) <= 350.0
                }

                // Realistic ETA physics: OSRM public server ignores foot speed & uses free-flow speed limits
                val adjustedSeconds = estimateRealisticTravelSeconds(
                    distanceMeters = route.distance,
                    osrmDurationSeconds = route.duration,
                    stepCount = rawSteps.size,
                    vehicleMode = vehicleMode,
                    widthFilter = widthFilter,
                    hazardsOnRoute = hazardsOnRoute,
                    avoidTolls = avoidTolls,
                )
                val safeRawDuration = route.duration.coerceAtLeast(1.0)
                val stepScale = (adjustedSeconds / safeRawDuration).coerceAtLeast(0.1)

                val steps = rawSteps.map { step ->
                    val loc = step.maneuver?.location.orEmpty()
                    val lon = loc.getOrNull(0) ?: effectiveOrigin.longitude
                    val lat = loc.getOrNull(1) ?: effectiveOrigin.latitude
                    RouteStep(
                        instructionId = translateOsmManeuver(
                            type = step.maneuver?.type.orEmpty(),
                            modifier = step.maneuver?.modifier.orEmpty(),
                            roadName = step.name.orEmpty(),
                            exit = step.maneuver?.exit,
                            language = effLang,
                        ),
                        roadName = step.name?.takeIf { it.isNotBlank() } ?: defaultRoadFallback,
                        distanceMeters = step.distance,
                        durationSeconds = (step.duration * stepScale).coerceAtLeast(5.0),
                        maneuverType = step.maneuver?.type.orEmpty(),
                        maneuverModifier = step.maneuver?.modifier.orEmpty(),
                        latitude = lat,
                        longitude = lon,
                    )
                }

                // Differentiate alternative route AQI slightly if multiple routes exist using midpoint vs destination blend
                val baseAqi = listOfNotNull(midAqi, destAqi).average().takeIf { !it.isNaN() }?.toInt()
                val routeAqi = baseAqi?.let { (it + (idx * -6)).coerceAtLeast(12) }
                val basePm25 = listOfNotNull(midPm25, destPm25).average().takeIf { !it.isNaN() }
                val routePm25 = basePm25?.let { (it - (idx * 1.4)).coerceAtLeast(3.0) }

                val ecoScore = when {
                    routeAqi == null -> 75
                    routeAqi <= 50 -> 92
                    routeAqi <= 100 -> 72
                    else -> 44
                }

                val trafficSegments = buildRouteTrafficSegments(
                    geoPoints = geoPoints,
                    rawSteps = rawSteps,
                    activeHazards = activeHazards,
                    vehicleMode = vehicleMode,
                )

                val macetSegmentCount = trafficSegments.count { it.level == TrafficLevel.MACET }
                val padatSegmentCount = trafficSegments.count { it.level == TrafficLevel.PADAT_MERAYAP }
                val trafficSummary = when {
                    hazardsOnRoute >= 2 || macetSegmentCount >= 2 -> TrafficLevel.MACET
                    hazardsOnRoute == 1 || macetSegmentCount == 1 || padatSegmentCount >= 2 -> TrafficLevel.PADAT_MERAYAP
                    vehicleMode != VehicleMode.JALAN_KAKI && adjustedSeconds > safeRawDuration * 1.95 -> TrafficLevel.PADAT_MERAYAP
                    else -> TrafficLevel.LANCAR
                }

                val widthWarning = when {
                    widthFilter == RoadWidthFilter.SUV_LEBAR && idx == 0 && response.routes.size > 1 -> when (effLang) {
                        AppLanguage.ID -> "Melewati segmen jalan perkotaan padat — alternatif lebih lebar tersedia"
                        AppLanguage.JA -> "狭い市街地区間を通過します — より広い代替ルートあり"
                        AppLanguage.ZH -> "途径城市窄路路段 — 有更宽替代路线"
                        AppLanguage.KO -> "좁은 도심 구간 통과 — 더 넓은 우회 경로 있음"
                        AppLanguage.AR -> "يمر بشوارع مزدحمة — يتوفر بديل أوسع"
                        AppLanguage.ES -> "Pasa por tramos urbanos estrechos — hay alternativa más ancha"
                        else -> "Passes dense urban segments — wider alternative available"
                    }
                    widthFilter == RoadWidthFilter.RODA_DUA_GANG -> when (effLang) {
                        AppLanguage.ID -> "Dioptimalkan untuk akses roda dua & jalan pintas"
                        AppLanguage.JA -> "二輪車・近道ルートに最適化"
                        AppLanguage.ZH -> "已针对两轮车及捷径优化"
                        AppLanguage.KO -> "이륜차 및 지름길에 최적화됨"
                        AppLanguage.AR -> "مُحسَّن للدراجات والطرق المختصرة"
                        AppLanguage.ES -> "Optimizado para motos y atajos"
                        else -> "Optimized for two-wheelers & narrow shortcuts"
                    }
                    else -> null
                }

                RouteOption(
                    id = "osrm_${idx}",
                    label = localizedRouteLabel(effLang, idx, ecoRouting && ecoScore >= 80),
                    points = geoPoints,
                    steps = steps,
                    distanceMeters = route.distance,
                    durationSeconds = route.duration,
                    trafficAdjustedSeconds = adjustedSeconds,
                    aqiValue = routeAqi,
                    pm25 = routePm25,
                    ecoScore = ecoScore,
                    widthWarning = widthWarning,
                    hazardCountOnRoute = hazardsOnRoute,
                    ecoRecommended = idx == response.routes.indices.maxByOrNull { rIdx ->
                        if (rIdx == idx) ecoScore else -1
                    } && ecoRouting,
                    trafficSummary = trafficSummary,
                    trafficSegments = trafficSegments,
                )
            }

            // Re-rank if ecoRouting is enabled to prioritize lower AQI + fewer hazards
            val sorted = if (ecoRouting) {
                rawOptions.sortedWith(
                    compareBy<RouteOption> { it.hazardCountOnRoute }
                        .thenByDescending { it.ecoScore }
                        .thenBy { it.trafficAdjustedSeconds },
                )
            } else {
                rawOptions.sortedWith(
                    compareBy<RouteOption> { it.hazardCountOnRoute }
                        .thenBy { it.trafficAdjustedSeconds },
                )
            }.mapIndexed { idx, opt ->
                opt.copy(
                    ecoRecommended = idx == 0 && ecoRouting,
                )
            }

            Result.success(sorted)
        } catch (e: retrofit2.HttpException) {
            val friendlyMsg = when (effLang) {
                AppLanguage.ID -> "Rute darat tidak tersedia untuk titik ini (kode ${e.code()})"
                AppLanguage.JA -> "この区間の道路ルートは利用できません (コード ${e.code()})"
                AppLanguage.ZH -> "该起点与终点之间暂无可用路线 (代码 ${e.code()})"
                AppLanguage.KO -> "이 구간에 대한 도로 경로를 사용할 수 없습니다 (코드 ${e.code()})"
                AppLanguage.AR -> "المسار البري غير متاح لهذه النقطة (رمز ${e.code()})"
                AppLanguage.ES -> "Ruta por carretera no disponible para este punto (código ${e.code()})"
                else -> "Road route unavailable between these points (code ${e.code()})"
            }
            Result.failure(IllegalStateException(friendlyMsg, e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun calculateTransitRoutesInternal(
        effectiveOrigin: GeoPoint,
        destination: GeoPoint,
        originLabel: String,
        destinationLabel: String,
        language: AppLanguage,
    ): Result<List<RouteOption>> = coroutineScope {
        val originStopsDeferred = async(Dispatchers.IO) { fetchNearbyTransitStops(effectiveOrigin) }
        val destStopsDeferred = async(Dispatchers.IO) { fetchNearbyTransitStops(destination) }
        val midPoint = GeoPoint(
            (effectiveOrigin.latitude + destination.latitude) / 2.0,
            (effectiveOrigin.longitude + destination.longitude) / 2.0,
        )
        val aqiDeferred = async(Dispatchers.IO) { fetchAirQuality(midPoint) }

        val originStops = originStopsDeferred.await()
        val destStops = destStopsDeferred.await()
        val (midAqi, midPm25) = aqiDeferred.await()

        val rawOptions = NusaTransitPlanner.buildTransitRoutes(
            origin = effectiveOrigin,
            destination = destination,
            originLabel = originLabel,
            destinationLabel = destinationLabel,
            nearbyOriginOsmStops = originStops,
            nearbyDestOsmStops = destStops,
            baseAqi = midAqi,
            basePm25 = midPm25,
            language = language,
        )

        // Refine road-based legs (Walk, TransJakarta, JakLingko) of the top option with real OSRM street geometry
        val refinedOptions = rawOptions.mapIndexed { idx, opt ->
            if (idx > 1) return@mapIndexed opt
            val refinedLegs = opt.transitLegs.map { leg ->
                if (leg.points.size >= 2 &&
                    (leg.mode == TransitModeType.WALK ||
                        leg.mode == TransitModeType.TRANSJAKARTA ||
                        leg.mode == TransitModeType.JAKLINGKO)
                ) {
                    val startPt = leg.points.first()
                    val endPt = leg.points.last()
                    val straight = haversineMeters(startPt, endPt)
                    if (straight in 60.0..28_000.0) {
                        val profile = if (leg.mode == TransitModeType.WALK) "walking" else "driving"
                        val coordStr = "${startPt.longitude},${startPt.latitude};${endPt.longitude},${endPt.latitude}"
                        val roadPts = runCatching {
                            withTimeoutOrNull(2800L) {
                                osrmApi.route(
                                    profile = profile,
                                    coordinates = coordStr,
                                    alternatives = false,
                                    steps = false,
                                ).routes.firstOrNull()?.geometry?.coordinates?.mapNotNull { pair ->
                                    if (pair.size >= 2) GeoPoint(pair[1], pair[0]) else null
                                }
                            }
                        }.getOrNull()
                        if (!roadPts.isNullOrEmpty() && roadPts.size >= 2) {
                            leg.copy(points = roadPts)
                        } else {
                            leg
                        }
                    } else {
                        leg
                    }
                } else {
                    leg
                }
            }
            val combinedPoints = mutableListOf<GeoPoint>()
            refinedLegs.forEach { leg ->
                leg.points.forEach { pt ->
                    if (combinedPoints.lastOrNull() != pt) combinedPoints.add(pt)
                }
            }
            opt.copy(
                transitLegs = refinedLegs,
                points = combinedPoints.ifEmpty { opt.points },
            )
        }

        Result.success(refinedOptions)
    }

    private suspend fun fetchNearbyTransitStops(center: GeoPoint): List<OsmTransitStop> {
        return runCatching {
            val ql = """
                [out:json][timeout:6];
                (
                  node["railway"~"station|halt|subway_entrance"](around:2500,${center.latitude},${center.longitude});
                  node["amenity"="bus_station"](around:2000,${center.latitude},${center.longitude});
                  node["highway"="bus_stop"]["name"](around:1500,${center.latitude},${center.longitude});
                );
                out 12;
            """.trimIndent()
            val response = withTimeoutOrNull(3500L) {
                overpassApi.queryPois(ql)
            } ?: return@runCatching emptyList()

            response.elements.mapNotNull { el ->
                val tags = el.tags ?: return@mapNotNull null
                val name = tags["name"]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val lat = el.lat ?: el.center?.lat ?: return@mapNotNull null
                val lon = el.lon ?: el.center?.lon ?: return@mapNotNull null
                val routeRef = tags["route_ref"] ?: tags["ref"]
                val kind = when {
                    tags["station"] == "subway" || name.contains("MRT", ignoreCase = true) -> TransitModeType.MRT
                    tags["station"] == "light_rail" || name.contains("LRT", ignoreCase = true) -> TransitModeType.LRT
                    tags["railway"] != null -> TransitModeType.KRL
                    name.contains("JakLingko", ignoreCase = true) ||
                        name.contains("Mikrotrans", ignoreCase = true) ||
                        routeRef?.contains("JAK", ignoreCase = true) == true -> TransitModeType.JAKLINGKO
                    else -> TransitModeType.TRANSJAKARTA
                }
                OsmTransitStop(name = name, point = GeoPoint(lat, lon), kind = kind, routeRef = routeRef)
            }.sortedBy { haversineMeters(center, it.point) }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchNearbyRoadTrafficCorridors(
        lat: Double,
        lon: Double,
        activeHazards: List<RoadHazardDoc>,
        localHour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    ): Result<List<RouteTrafficSegment>> {
        return try {
            val ql = """
                [out:json][timeout:10];
                way["highway"~"motorway|trunk|primary|secondary"](around:2800,$lat,$lon);
                out geom 48;
            """.trimIndent()
            val response = withTimeoutOrNull(9500L) {
                overpassApi.queryPois(ql)
            }
            val segments = mutableListOf<RouteTrafficSegment>()
            val isPeakHour = localHour24 in 7..9 || localHour24 in 16..20

            response?.elements.orEmpty().forEach { el ->
                val geom = el.geometry ?: return@forEach
                if (geom.size < 2) return@forEach
                val pts = geom.map { GeoPoint(it.lat, it.lon) }
                val highway = el.tags?.get("highway").orEmpty()
                val roadName = el.tags?.get("name").orEmpty()
                val midPt = pts[pts.size / 2]

                val nearbyHazard = activeHazards.firstOrNull { hazard ->
                    distancePointToPolylineMeters(GeoPoint(hazard.latitude, hazard.longitude), pts) <= 450.0
                }
                val level = when {
                    nearbyHazard != null -> classifyHazardTrafficLevel(nearbyHazard)
                    isPeakHour && (highway == "trunk" || highway == "primary") -> {
                        val hash = kotlin.math.abs((el.id xor roadName.hashCode().toLong()).toInt()) % 10
                        when {
                            hash < 2 -> TrafficLevel.MACET
                            hash < 6 -> TrafficLevel.PADAT_MERAYAP
                            else -> TrafficLevel.LANCAR
                        }
                    }
                    isPeakHour && highway == "secondary" -> {
                        val hash = kotlin.math.abs(el.id.toInt()) % 10
                        if (hash < 3) TrafficLevel.PADAT_MERAYAP else TrafficLevel.LANCAR
                    }
                    else -> {
                        val hash = kotlin.math.abs(el.id.toInt()) % 12
                        if (hash == 0 && (highway == "trunk" || highway == "primary")) {
                            TrafficLevel.PADAT_MERAYAP
                        } else {
                            TrafficLevel.LANCAR
                        }
                    }
                }
                segments.add(RouteTrafficSegment(points = pts, level = level))
            }

            // Ensure nearby active hazards always render a traffic highlight even if Overpass didn't include that side street
            val centerPt = GeoPoint(lat, lon)
            activeHazards.forEach { hazard ->
                val hPt = GeoPoint(hazard.latitude, hazard.longitude)
                if (haversineMeters(centerPt, hPt) <= 6000.0) {
                    val delta = 0.0014
                    val fallbackPts = listOf(
                        GeoPoint(hazard.latitude - delta, hazard.longitude - delta * 0.5),
                        hPt,
                        GeoPoint(hazard.latitude + delta, hazard.longitude + delta * 0.5),
                    )
                    segments.add(RouteTrafficSegment(points = fallbackPts, level = classifyHazardTrafficLevel(hazard)))
                }
            }

            Result.success(segments)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchNearbyPois(center: GeoPoint, categoryFilter: String?): Result<List<PoiItem>> {
        return try {
            val amenityExpr = when (categoryFilter) {
                "SPBU" -> """node["amenity"="fuel"](around:2500,${center.latitude},${center.longitude});"""
                "Rumah Sakit" -> """node["amenity"~"hospital|clinic"](around:3000,${center.latitude},${center.longitude});"""
                "Restoran" -> """node["amenity"~"restaurant|cafe"](around:2000,${center.latitude},${center.longitude});"""
                "Parkir" -> """node["amenity"="parking"](around:2500,${center.latitude},${center.longitude});"""
                "Stasiun" -> """node["railway"~"station|halt"](around:3500,${center.latitude},${center.longitude});"""
                else -> """node["amenity"~"fuel|hospital|restaurant|cafe|parking|place_of_worship"](around:2000,${center.latitude},${center.longitude});"""
            }
            val query = "[out:json][timeout:10];($amenityExpr);out center 20;"
            val response = overpassApi.queryPois(query)
            val items = response.elements.mapNotNull { el ->
                val tags = el.tags ?: return@mapNotNull null
                val name = tags["name"]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val lat = el.lat ?: el.center?.lat ?: return@mapNotNull null
                val lon = el.lon ?: el.center?.lon ?: return@mapNotNull null
                val rawCat = tags["amenity"] ?: tags["railway"] ?: tags["tourism"] ?: "Umum"
                val categoryLabel = when (rawCat) {
                    "fuel" -> "SPBU"
                    "hospital", "clinic" -> "Rumah Sakit"
                    "restaurant", "cafe" -> "Restoran & Kafe"
                    "parking" -> "Area Parkir"
                    "station", "halt" -> "Stasiun & Transit"
                    "place_of_worship" -> "Tempat Ibadah"
                    else -> rawCat.replaceFirstChar { it.uppercase() }
                }
                val address = listOfNotNull(tags["addr:street"], tags["addr:city"])
                    .joinToString(", ")
                    .ifBlank { "%.4f, %.4f".format(lat, lon) }

                PoiItem(
                    id = "osm_${el.id}",
                    name = name,
                    category = categoryLabel,
                    address = address,
                    latitude = lat,
                    longitude = lon,
                    openingHours = tags["opening_hours"] ?: "Lihat info lokasi",
                    phone = tags["phone"] ?: tags["contact:phone"] ?: "-",
                    parkingDifficulty = if (rawCat == "parking") ParkingDifficulty.MUDAH else ParkingDifficulty.SEDANG,
                    parkingNote = "Data langsung OpenStreetMap di sekitar titik peta.",
                )
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchNearbyPoiLandmarks(
        lat: Double,
        lon: Double,
        radiusMeters: Int = 10000,
    ): Result<List<com.example.data.PoiLandmark>> {
        return try {
            val ql = """
                [out:json][timeout:25];
                (
                  node["name"](around:$radiusMeters,$lat,$lon);
                  way["name"](around:$radiusMeters,$lat,$lon);
                  relation["name"](around:$radiusMeters,$lat,$lon);
                );
                out center 200;
            """.trimIndent()
            val response = withTimeoutOrNull(25_000L) {
                overpassApi.queryPois(ql)
            } ?: return Result.success(emptyList())

            val centerPt = GeoPoint(lat, lon)
            val landmarks = response.elements.mapNotNull { el ->
                val tags = el.tags ?: return@mapNotNull null
                val latVal = el.lat ?: el.center?.lat ?: return@mapNotNull null
                val lonVal = el.lon ?: el.center?.lon ?: return@mapNotNull null
                val name = tags["name"]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null

                val amenity = tags["amenity"].orEmpty()
                val shop = tags["shop"].orEmpty()
                val tourism = tags["tourism"].orEmpty()
                val leisure = tags["leisure"].orEmpty()
                val healthcare = tags["healthcare"].orEmpty()
                val sport = tags["sport"].orEmpty()
                val natural = tags["natural"].orEmpty()

                val category = when {
                    amenity in listOf("restaurant", "cafe", "fast_food", "pub", "bar", "coffee", "ice_cream", "food_court", "beverage") || shop in listOf("bakery", "confectionery", "coffee") -> com.example.data.PoiCategory.FOOD_DRINK
                    shop.isNotBlank() || amenity in listOf("supermarket", "convenience", "marketplace", "mall", "department_store", "clothes", "electronics", "hardware") -> com.example.data.PoiCategory.SHOPPING
                    amenity in listOf("hospital", "clinic", "doctors", "pharmacy", "dentist", "veterinary") || healthcare.isNotBlank() -> com.example.data.PoiCategory.HEALTH
                    tourism.isNotBlank() || amenity in listOf("hotel", "motel", "hostel", "guest_house", "cinema", "theatre", "arts_centre", "attraction", "museum", "theme_park", "viewpoint") -> com.example.data.PoiCategory.LODGING_ENTERTAINMENT
                    leisure in listOf("park", "pitch", "sports_centre", "stadium", "nature_reserve", "water_park", "golf_course", "garden", "resort") || sport.isNotBlank() || natural in listOf("wood", "water", "beach") -> com.example.data.PoiCategory.PARK_SPORT
                    else -> com.example.data.PoiCategory.EDUCATION_CIVIC
                }

                val subtitle = listOfNotNull(
                    tags["addr:street"] ?: tags["addr:suburb"],
                    tags["addr:city"],
                ).distinct().joinToString(", ").ifBlank { category.label }

                val dist = haversineMeters(centerPt, GeoPoint(latVal, lonVal))
                com.example.data.PoiLandmark(
                    id = "lm_${el.id}_${latVal}_${lonVal}",
                    title = name,
                    subtitle = subtitle,
                    latitude = latVal,
                    longitude = lonVal,
                    category = category,
                    distanceMeters = dist,
                )
            }

            val deduped = deduplicatePoiLandmarks(landmarks, centerPt)
                .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
                .take(180)

            Result.success(deduped)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun deduplicatePoiLandmarks(items: List<com.example.data.PoiLandmark>, origin: GeoPoint): List<com.example.data.PoiLandmark> {
        val result = mutableListOf<com.example.data.PoiLandmark>()
        for (item in items) {
            val itemPt = GeoPoint(item.latitude, item.longitude)
            val duplicate = result.any { existing ->
                val sameTitle = existing.title.equals(item.title, ignoreCase = true)
                val closeBy = haversineMeters(GeoPoint(existing.latitude, existing.longitude), itemPt) < 25.0
                sameTitle || closeBy
            }
            if (!duplicate) {
                result.add(item)
            }
        }
        return result
    }

    companion object {
        fun parseCoordinatesOrNull(input: String): GeoPoint? {
            val cleaned = input.trim()
            val parts = cleaned.split(",", " ").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size != 2) return null
            val lat = parts[0].toDoubleOrNull() ?: return null
            val lon = parts[1].toDoubleOrNull() ?: return null
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            return GeoPoint(lat, lon)
        }

        fun expandIndonesianSearchQueries(rawQuery: String): List<String> {
            val trimmed = rawQuery.trim()
            if (trimmed.isBlank()) return emptyList()
            val variants = linkedSetOf(trimmed)
            val lower = trimmed.lowercase()
            val replacements = listOf(
                Regex("""\bbinus\b""", RegexOption.IGNORE_CASE) to "Bina Nusantara",
                Regex("""\bui\b""", RegexOption.IGNORE_CASE) to "Universitas Indonesia",
                Regex("""\bitb\b""", RegexOption.IGNORE_CASE) to "Institut Teknologi Bandung",
                Regex("""\bugm\b""", RegexOption.IGNORE_CASE) to "Universitas Gadjah Mada",
                Regex("""\brs\b""", RegexOption.IGNORE_CASE) to "Rumah Sakit",
                Regex("""\brsud\b""", RegexOption.IGNORE_CASE) to "Rumah Sakit Umum Daerah",
                Regex("""\bst\.?\b""", RegexOption.IGNORE_CASE) to "Stasiun",
                Regex("""\bgi\b""", RegexOption.IGNORE_CASE) to "Grand Indonesia",
                Regex("""\bpi\b""", RegexOption.IGNORE_CASE) to "Pondok Indah",
                Regex("""\bsoetta\b""", RegexOption.IGNORE_CASE) to "Soekarno Hatta",
            )
            var expanded = trimmed
            for ((regex, full) in replacements) {
                if (regex.containsMatchIn(lower)) {
                    expanded = regex.replace(expanded, full)
                }
            }
            if (!expanded.equals(trimmed, ignoreCase = true)) {
                variants.add(expanded)
            }
            return variants.toList()
        }

        fun matchLocalPois(query: String, pois: List<PoiItem>): List<SearchSuggestion> {
            val tokens = query.trim().lowercase()
                .split(Regex("""[\s,\-./]+"""))
                .filter { it.length >= 2 }
            if (tokens.isEmpty()) return emptyList()

            return pois.mapNotNull { poi ->
                val haystack = "${poi.name} ${poi.address} ${poi.category}".lowercase()
                val matchedAll = tokens.all { token -> haystack.contains(token) }
                if (!matchedAll) return@mapNotNull null
                val titleLower = poi.name.lowercase()
                val score = tokens.count { titleLower.contains(it) } * 2 +
                    if (titleLower.contains(query.trim().lowercase())) 5 else 0
                score to SearchSuggestion(
                    id = "local_${poi.id}",
                    title = poi.name,
                    subtitle = poi.address,
                    latitude = poi.latitude,
                    longitude = poi.longitude,
                    category = poi.category,
                )
            }.sortedByDescending { it.first }
                .map { it.second }
        }

        fun keywordToOverpassRegex(keyword: String): String {
            val clean = keyword.trim()
            return when (clean.lowercase()) {
                "spbu", "bensin" -> "fuel|spbu|pertamina|shell|bp|vivo"
                "minimarket", "toko" -> "convenience|supermarket|indomaret|alfamart|alfamidi|lawson|minimarket"
                "kopi & resto", "kopi", "kafe", "restoran" -> "cafe|coffee|kopi|restaurant|resto|warung|kafe"
                "atm", "bank" -> "atm|bank|bri|bca|mandiri|bni"
                "masjid", "musholla" -> "mosque|masjid|musholla|place_of_worship"
                "rumah sakit", "klinik" -> "hospital|clinic|puskesmas|rumah sakit|rsud"
                "bengkel" -> "car_repair|motorcycle_repair|bengkel|tambal ban"
                else -> clean
                    .replace("\\", "")
                    .replace("\"", "")
                    .replace("[", "")
                    .replace("]", "")
                    .replace("(", "")
                    .replace(")", "")
                    .trim()
            }
        }

        private fun categoryToPhotonKeyword(keyword: String): String = when (keyword.trim().lowercase()) {
            "kopi & resto" -> "cafe"
            "rumah sakit" -> "hospital"
            else -> keyword
        }

        fun buildOverpassPoiQuery(
            keyword: String,
            lat: Double,
            lon: Double,
            radiusMeters: Int,
        ): String {
            val regex = keywordToOverpassRegex(keyword)
            return """
                [out:json][timeout:25];
                (
                  node["name"~"$regex",i](around:$radiusMeters,$lat,$lon);
                  way["name"~"$regex",i](around:$radiusMeters,$lat,$lon);
                  node["brand"~"$regex",i](around:$radiusMeters,$lat,$lon);
                  way["brand"~"$regex",i](around:$radiusMeters,$lat,$lon);
                  node["shop"~"$regex",i](around:$radiusMeters,$lat,$lon);
                  node["amenity"~"$regex",i](around:$radiusMeters,$lat,$lon);
                );
                out center 60;
            """.trimIndent()
        }

        fun deduplicateByRadius(
            items: List<SearchSuggestion>,
            origin: GeoPoint,
            minMeters: Double = 15.0,
        ): List<SearchSuggestion> {
            val result = mutableListOf<SearchSuggestion>()
            for (raw in items) {
                val itemPt = GeoPoint(raw.latitude, raw.longitude)
                val dist = raw.distanceMeters ?: haversineMeters(origin, itemPt)
                val item = raw.copy(distanceMeters = dist)
                val duplicate = result.any { existing ->
                    haversineMeters(GeoPoint(existing.latitude, existing.longitude), itemPt) < minMeters
                }
                if (!duplicate) {
                    result.add(item)
                }
            }
            return result
        }

        fun deduplicateSuggestions(items: List<SearchSuggestion>): List<SearchSuggestion> {
            val result = mutableListOf<SearchSuggestion>()
            for (item in items) {
                val duplicate = result.any { existing ->
                    val sameTitle = existing.title.equals(item.title, ignoreCase = true)
                    val closeBy = haversineMeters(
                        GeoPoint(existing.latitude, existing.longitude),
                        GeoPoint(item.latitude, item.longitude),
                    ) <= 120.0
                    sameTitle || (closeBy && existing.title.lowercase().take(8) == item.title.lowercase().take(8))
                }
                if (!duplicate) {
                    result.add(item)
                }
            }
            return result
        }

        fun haversineMeters(a: GeoPoint, b: GeoPoint): Double {
            val r = 6371000.0
            val dLat = Math.toRadians(b.latitude - a.latitude)
            val dLon = Math.toRadians(b.longitude - a.longitude)
            val lat1 = Math.toRadians(a.latitude)
            val lat2 = Math.toRadians(b.latitude)
            val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
            return 2 * r * asin(sqrt(h))
        }

        fun distancePointToPolylineMeters(point: GeoPoint, line: List<GeoPoint>): Double {
            if (line.isEmpty()) return Double.MAX_VALUE
            var minDist = Double.MAX_VALUE
            for (pt in line) {
                minDist = min(minDist, haversineMeters(point, pt))
            }
            return minDist
        }

        fun estimateRealisticTravelSeconds(
            distanceMeters: Double,
            osrmDurationSeconds: Double,
            stepCount: Int,
            vehicleMode: VehicleMode,
            widthFilter: RoadWidthFilter,
            hazardsOnRoute: Int,
            avoidTolls: Boolean,
            localHour24: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
        ): Double {
            val dist = distanceMeters.coerceAtLeast(10.0)
            val baseOsrm = osrmDurationSeconds.coerceAtLeast(10.0)
            val cappedSteps = stepCount.coerceIn(1, 45)
            val isPeakHour = localHour24 in 7..9 || localHour24 in 16..19
            val isNightHour = localHour24 >= 22 || localHour24 <= 5

            return when (vehicleMode) {
                VehicleMode.MOBIL -> {
                    val urbanFriction = when {
                        avoidTolls -> 1.72
                        widthFilter == RoadWidthFilter.SUV_LEBAR -> 1.66
                        else -> 1.56
                    }
                    val timeOfDayFactor = when {
                        isPeakHour -> 1.20
                        isNightHour -> 0.86
                        else -> 1.05
                    }
                    val signalOverhead = (cappedSteps * 9.0) + if (dist > 300.0) 60.0 else 0.0
                    val maxRealisticSpeedMs = if (avoidTolls || dist < 8_000.0) 13.8 else 18.0
                    val byOsrm = (baseOsrm * urbanFriction * timeOfDayFactor) + signalOverhead
                    val byFloorSpeed = (dist / maxRealisticSpeedMs) + signalOverhead
                    maxOf(byOsrm, byFloorSpeed) + (hazardsOnRoute * 240.0)
                }
                VehicleMode.MOTOR -> {
                    val shortcutFactor = if (widthFilter == RoadWidthFilter.RODA_DUA_GANG) 1.08 else 1.24
                    val timeOfDayFactor = when {
                        isPeakHour -> 1.10
                        isNightHour -> 0.90
                        else -> 1.00
                    }
                    val signalOverhead = (cappedSteps * 6.0) + if (dist > 300.0) 40.0 else 0.0
                    // Motorcycles don't use Indonesian toll highways, cap effective average ~42-45 km/h
                    val maxMotorSpeedMs = if (widthFilter == RoadWidthFilter.RODA_DUA_GANG) 12.5 else 11.7
                    val byOsrm = (baseOsrm * shortcutFactor * timeOfDayFactor) + signalOverhead
                    val byFloorSpeed = (dist / maxMotorSpeedMs) + signalOverhead
                    maxOf(byOsrm, byFloorSpeed) + (hazardsOnRoute * if (widthFilter == RoadWidthFilter.RODA_DUA_GANG) 120.0 else 160.0)
                }
                VehicleMode.JALAN_KAKI -> {
                    // Average walking speed ~4.7 km/h (1.305 m/s) + crosswalk pauses
                    val walkSpeedMs = 1.305
                    val crosswalkDelay = cappedSteps * 5.0
                    (dist / walkSpeedMs) + crosswalkDelay + (hazardsOnRoute * 60.0)
                }
                VehicleMode.TRANSIT -> {
                    // Walk to stop + headway wait + transfer buffer + ~20-23 km/h urban bus/KRL speed
                    val boardingWaitSec = when {
                        dist <= 3_000.0 -> 360.0
                        dist <= 10_000.0 -> 480.0
                        else -> 600.0 + 180.0 // includes transfer buffer on longer corridors
                    }
                    val transitSpeedMs = if (dist > 12_000.0) 6.4 else 5.6
                    val corridorTime = maxOf(dist / transitSpeedMs, baseOsrm * 1.80)
                    val timeOfDayFactor = if (isPeakHour) 1.12 else 1.0
                    (corridorTime * timeOfDayFactor) + boardingWaitSec + (hazardsOnRoute * 180.0)
                }
            }
        }

        fun bearingDegrees(from: GeoPoint, to: GeoPoint): Float {
            val lat1 = Math.toRadians(from.latitude)
            val lat2 = Math.toRadians(to.latitude)
            val dLon = Math.toRadians(to.longitude - from.longitude)
            val y = sin(dLon) * cos(lat2)
            val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
            return (((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0)).toFloat()
        }

        fun localizedRouteLabel(lang: AppLanguage, idx: Int, isFastEco: Boolean): String = when (lang) {
            AppLanguage.ID -> when (idx) {
                0 -> if (isFastEco) "Tercepat & Udara Bersih" else "Rute Utama Tercepat"
                1 -> "Alternatif Ramah Udara"
                else -> "Rute Alternatif ${idx + 1}"
            }
            AppLanguage.JA -> when (idx) {
                0 -> if (isFastEco) "最速・空気クリーン" else "最速メインルート"
                1 -> "エコ代替ルート"
                else -> "代替ルート ${idx + 1}"
            }
            AppLanguage.ZH -> when (idx) {
                0 -> if (isFastEco) "最快且空气清新" else "最快主路线"
                1 -> "环保备选路线"
                else -> "备选路线 ${idx + 1}"
            }
            AppLanguage.KO -> when (idx) {
                0 -> if (isFastEco) "최단 시간 · 맑은 공기" else "최적 주 경로"
                1 -> "친환경 대체 경로"
                else -> "대체 경로 ${idx + 1}"
            }
            AppLanguage.AR -> when (idx) {
                0 -> if (isFastEco) "الأسرع وهواء نقي" else "المسار الرئيسي الأسرع"
                1 -> "بديل صديق للبيئة"
                else -> "مسار بديل ${idx + 1}"
            }
            AppLanguage.ES -> when (idx) {
                0 -> if (isFastEco) "Más rápida y aire limpio" else "Ruta principal más rápida"
                1 -> "Alternativa ecológica"
                else -> "Ruta alternativa ${idx + 1}"
            }
            else -> when (idx) {
                0 -> if (isFastEco) "Fastest & Clean Air" else "Fastest Main Route"
                1 -> "Eco-Friendly Alternative"
                else -> "Alternative Route ${idx + 1}"
            }
        }

        fun translateOsmManeuverToIndonesian(
            type: String,
            modifier: String,
            roadName: String,
            exit: Int?,
        ): String = translateOsmManeuver(
            type = type,
            modifier = modifier,
            roadName = roadName,
            exit = exit,
            language = AppLanguage.ID,
        )

        fun translateOsmManeuver(
            type: String,
            modifier: String,
            roadName: String,
            exit: Int?,
            language: AppLanguage,
        ): String {
            val lang = resolveEffectiveLanguage(language)
            return when (lang) {
                AppLanguage.ID -> {
                    val jalan = if (roadName.isNotBlank()) " ke $roadName" else ""
                    if (type == "arrive") return "Anda telah tiba di tujuan"
                    if (type == "depart") return "Mulai perjalanan$jalan"
                    if (type == "roundabout" || type == "rotary") {
                        val exitStr = exit?.let { "ambil jalur keluar ke-$it" } ?: "keluar bundaran"
                        return "Di bundaran, $exitStr$jalan"
                    }
                    val arah = when (modifier) {
                        "left" -> "Belok kiri"
                        "sharp left" -> "Belok tajam ke kiri"
                        "slight left" -> "Ambil lajur kiri"
                        "right" -> "Belok kanan"
                        "sharp right" -> "Belok tajam ke kanan"
                        "slight right" -> "Ambil lajur kanan"
                        "uturn" -> "Putar balik"
                        else -> "Lurus terus"
                    }
                    "$arah$jalan"
                }
                AppLanguage.JA -> {
                    val roadSuffix = if (roadName.isNotBlank()) "（$roadName 方面）" else ""
                    if (type == "arrive") return "目的地に到着しました"
                    if (type == "depart") return "出発します$roadSuffix"
                    if (type == "roundabout" || type == "rotary") {
                        val exitStr = exit?.let { "${it}番目の出口を出てください" } ?: "ロータリーを出てください"
                        return "ロータリーで$exitStr$roadSuffix"
                    }
                    val dir = when (modifier) {
                        "left" -> "左折してください"
                        "sharp left" -> "大きく左に曲がってください"
                        "slight left" -> "左斜め方向へ進んでください"
                        "right" -> "右折してください"
                        "sharp right" -> "大きく右に曲がってください"
                        "slight right" -> "右斜め方向へ進んでください"
                        "uturn" -> "Uターンしてください"
                        else -> "直進してください"
                    }
                    "$dir$roadSuffix"
                }
                AppLanguage.ZH -> {
                    val onto = if (roadName.isNotBlank()) "，进入 $roadName" else ""
                    if (type == "arrive") return "您已到达目的地"
                    if (type == "depart") return "开始导航$onto"
                    if (type == "roundabout" || type == "rotary") {
                        val exitStr = exit?.let { "从第 $it 出口驶出" } ?: "驶出环岛"
                        return "在环岛处$exitStr$onto"
                    }
                    val dir = when (modifier) {
                        "left" -> "向左转"
                        "sharp left" -> "向左急转"
                        "slight left" -> "靠左行驶"
                        "right" -> "向右转"
                        "sharp right" -> "向右急转"
                        "slight right" -> "靠右行驶"
                        "uturn" -> "掉头"
                        else -> "直行"
                    }
                    "$dir$onto"
                }
                AppLanguage.KO -> {
                    val onto = if (roadName.isNotBlank()) " ($roadName 방면)" else ""
                    if (type == "arrive") return "목적지에 도착했습니다"
                    if (type == "depart") return "안내를 시작합니다$onto"
                    if (type == "roundabout" || type == "rotary") {
                        val exitStr = exit?.let { "${it}번 출구로 진출하세요" } ?: "회전교차로에서 진출하세요"
                        return "회전교차로에서 $exitStr$onto"
                    }
                    val dir = when (modifier) {
                        "left" -> "좌회전하세요"
                        "sharp left" -> "크게 좌회전하세요"
                        "slight left" -> "왼쪽 방향으로 진행하세요"
                        "right" -> "우회전하세요"
                        "sharp right" -> "크게 우회전하세요"
                        "slight right" -> "오른쪽 방향으로 진행하세요"
                        "uturn" -> "유턴하세요"
                        else -> "직진하세요"
                    }
                    "$dir$onto"
                }
                AppLanguage.AR -> {
                    val onto = if (roadName.isNotBlank()) " إلى $roadName" else ""
                    if (type == "arrive") return "لقد وصلت إلى وجهتك"
                    if (type == "depart") return "ابدأ الرحلة$onto"
                    if (type == "roundabout" || type == "rotary") {
                        val exitStr = exit?.let { "اسلك المخرج رقم $it" } ?: "اخرج من الدوار"
                        return "عند الدوار، $exitStr$onto"
                    }
                    val dir = when (modifier) {
                        "left" -> "انعطف يساراً"
                        "sharp left" -> "انعطف بحدة لليسار"
                        "slight left" -> "الزم المسار الأيسر"
                        "right" -> "انعطف يميناً"
                        "sharp right" -> "انعطف بحدة لليمين"
                        "slight right" -> "الزم المسار الأيمن"
                        "uturn" -> "استدر للخلف"
                        else -> "تابع السير للأمام"
                    }
                    "$dir$onto"
                }
                AppLanguage.ES -> {
                    val onto = if (roadName.isNotBlank()) " hacia $roadName" else ""
                    if (type == "arrive") return "Has llegado a tu destino"
                    if (type == "depart") return "Inicia el recorrido$onto"
                    if (type == "roundabout" || type == "rotary") {
                        val exitStr = exit?.let { "toma la salida $it" } ?: "sal de la rotonda"
                        return "En la rotonda, $exitStr$onto"
                    }
                    val dir = when (modifier) {
                        "left" -> "Gira a la izquierda"
                        "sharp left" -> "Gira cerrado a la izquierda"
                        "slight left" -> "Mantente a la izquierda"
                        "right" -> "Gira a la derecha"
                        "sharp right" -> "Gira cerrado a la derecha"
                        "slight right" -> "Mantente a la derecha"
                        "uturn" -> "Da la vuelta en U"
                        else -> "Continúa recto"
                    }
                    "$dir$onto"
                }
                else -> {
                    val onto = if (roadName.isNotBlank()) " onto $roadName" else ""
                    if (type == "arrive") return "You have arrived at your destination"
                    if (type == "depart") return "Start trip$onto"
                    if (type == "roundabout" || type == "rotary") {
                        val exitStr = exit?.let { "take exit $it" } ?: "exit the roundabout"
                        return "At the roundabout, $exitStr$onto"
                    }
                    val dir = when (modifier) {
                        "left" -> "Turn left"
                        "sharp left" -> "Make a sharp left"
                        "slight left" -> "Keep left"
                        "right" -> "Turn right"
                        "sharp right" -> "Make a sharp right"
                        "slight right" -> "Keep right"
                        "uturn" -> "Make a U-turn"
                        else -> "Continue straight"
                    }
                    "$dir$onto"
                }
            }
        }

        fun classifyHazardTrafficLevel(hazard: RoadHazardDoc): TrafficLevel {
            return when {
                hazard.hazardType == HazardType.MACET_PADAT.name ||
                    hazard.hazardType == HazardType.KECELAKAAN.name ||
                    hazard.hazardType == HazardType.BANJIR_ROB.name ||
                    hazard.hazardType == HazardType.PENUTUPAN_RAZIA.name ||
                    hazard.severity >= 3L -> TrafficLevel.MACET
                else -> TrafficLevel.PADAT_MERAYAP
            }
        }

        fun buildRouteTrafficSegments(
            geoPoints: List<GeoPoint>,
            rawSteps: List<OsrmStep>,
            activeHazards: List<RoadHazardDoc>,
            vehicleMode: VehicleMode,
            localHour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        ): List<RouteTrafficSegment> {
            if (geoPoints.size < 2 || vehicleMode == VehicleMode.JALAN_KAKI) return emptyList()

            val targetChunkCount = (geoPoints.size / 6).coerceIn(4, 24)
            val pointsPerChunk = (geoPoints.size / targetChunkCount).coerceAtLeast(2)
            val isPeakHour = localHour24 in 7..9 || localHour24 in 16..20
            val rawSegments = mutableListOf<RouteTrafficSegment>()

            var idx = 0
            while (idx < geoPoints.lastIndex) {
                val endIdx = (idx + pointsPerChunk).coerceAtMost(geoPoints.lastIndex)
                val chunkPts = geoPoints.subList(idx, endIdx + 1)
                val midPt = chunkPts[chunkPts.size / 2]

                val nearbyHazard = activeHazards.firstOrNull { hazard ->
                    distancePointToPolylineMeters(GeoPoint(hazard.latitude, hazard.longitude), chunkPts) <= 420.0
                }

                // Approximate local road speed from nearest OSRM step
                val nearestStep = rawSteps.minByOrNull { step ->
                    val loc = step.maneuver?.location.orEmpty()
                    if (loc.size >= 2) {
                        haversineMeters(midPt, GeoPoint(loc[1], loc[0]))
                    } else {
                        Double.MAX_VALUE
                    }
                }
                val osrmKmh = if (nearestStep != null && nearestStep.duration > 1.0 && nearestStep.distance > 10.0) {
                    (nearestStep.distance / nearestStep.duration) * 3.6
                } else {
                    36.0
                }
                val effectiveKmh = if (isPeakHour) osrmKmh * 0.72 else osrmKmh * 0.92

                val level = when {
                    nearbyHazard != null -> classifyHazardTrafficLevel(nearbyHazard)
                    effectiveKmh < 16.0 -> TrafficLevel.MACET
                    effectiveKmh < 29.0 -> TrafficLevel.PADAT_MERAYAP
                    else -> TrafficLevel.LANCAR
                }

                if (rawSegments.isNotEmpty() && rawSegments.last().level == level) {
                    val prev = rawSegments.removeAt(rawSegments.lastIndex)
                    val merged = prev.points + chunkPts.drop(1)
                    rawSegments.add(RouteTrafficSegment(points = merged, level = level))
                } else {
                    rawSegments.add(RouteTrafficSegment(points = chunkPts, level = level))
                }

                idx = endIdx
            }
            return rawSegments
        }
    }
}
