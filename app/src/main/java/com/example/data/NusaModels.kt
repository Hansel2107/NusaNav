package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MapVisualMode(val label: String) {
    VECTOR("Vektor"),
    SATELLITE("Satelit"),
    TERRAIN("Topografi"),
    DARK("Malam"),
}

enum class VehicleMode(val label: String, val osrmProfile: String) {
    MOBIL("Mobil", "driving"),
    MOTOR("Motor", "driving"),
    JALAN_KAKI("Jalan", "walking"),
    TRANSIT("Transit", "driving"),
}

enum class RoadWidthFilter(val label: String, val shortDesc: String) {
    SEMUA("Semua Jalan", "Rute standar tanpa filter lebar"),
    RODA_DUA_GANG("Motor / Gang", "Prioritas jalur tikus & jalan kecil"),
    SUV_LEBAR("Mobil SUV", "Hindari jalan sempit satu lajur"),
}

enum class HazardType(val label: String) {
    BANJIR_ROB("Banjir / Genangan"),
    HAJATAN_PASAR("Hajatan / Pasar Tumpah"),
    JALAN_RUSAK("Jalan Rusak / Lubang"),
    MACET_PADAT("Macet"),
    KECELAKAAN("Kecelakaan"),
    PENUTUPAN_RAZIA("Penutupan Jalan / Razia"),
}

enum class RoadScope(val label: String) {
    SEMUA("Semua Kendaraan"),
    RODA_DUA("Khusus Roda Dua"),
    MOBIL_SUV("Bahaya untuk Mobil/SUV"),
}

enum class ParkingDifficulty(val label: String) {
    MUDAH("Mudah"),
    SEDANG("Sedang"),
    PADAT("Padat"),
}

enum class TrafficLevel(val label: String) {
    LANCAR("Lancar"),
    PADAT_MERAYAP("Padat Merayap"),
    MACET("Macet"),
}

enum class NavThemePreference(val label: String) {
    OTOMATIS_MALAM("Otomatis Malam"),
    SISTEM("Ikuti Sistem"),
    GELAP("Gelap"),
    TERANG("Terang"),
}

enum class DistanceUnit(val label: String, val shortSpeedLabel: String) {
    KM("Kilometer (km)", "km/j"),
    MIL("Mil (mi)", "mph"),
}

enum class AppLanguage(
    val nativeLabel: String,
    val bcp47Tag: String,
    val nominatimLang: String,
    val photonLang: String,
    val isRtl: Boolean = false,
) {
    SYSTEM("Sistem / System", "system", "en", "default"),
    ID("Bahasa Indonesia", "id-ID", "id", "default"),
    EN("English", "en-US", "en", "en"),
    JA("日本語 (Japanese)", "ja-JP", "ja", "en"),
    ZH("中文 (简体)", "zh-CN", "zh", "en"),
    KO("한국어 (Korean)", "ko-KR", "ko", "en"),
    AR("العربية (Arabic)", "ar-SA", "ar", "en", isRtl = true),
    ES("Español (Spanish)", "es-ES", "es", "en"),
}

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

data class SearchSuggestion(
    val id: String,
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val category: String,
    val distanceMeters: Double? = null,
)

enum class TransitModeType(val label: String, val badgeColorHex: String) {
    WALK("Jalan Kaki", "#64748B"),
    KRL("KRL Commuter Line", "#DC2626"),
    MRT("MRT Jakarta", "#0284C7"),
    LRT("LRT Jabodebek", "#D97706"),
    TRANSJAKARTA("TransJakarta", "#1D4ED8"),
    JAKLINGKO("JakLingko / Mikrotrans", "#0D9488"),
    KERETA("Kereta Api", "#7C3AED"),
}

data class TransitLeg(
    val mode: TransitModeType,
    val lineName: String,
    val lineCode: String,
    val lineColorHex: String,
    val directionHeadsign: String,
    val fromStopName: String,
    val toStopName: String,
    val stopCount: Int,
    val intermediateStops: List<String> = emptyList(),
    val durationSeconds: Double,
    val distanceMeters: Double,
    val fareRupiah: Int,
    val departureInfo: String = "Setiap 5–10 menit",
    val points: List<GeoPoint> = emptyList(),
)

data class RouteStep(
    val instructionId: String,
    val roadName: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val maneuverType: String,
    val maneuverModifier: String,
    val latitude: Double,
    val longitude: Double,
)

data class RouteTrafficSegment(
    val points: List<GeoPoint>,
    val level: TrafficLevel,
)

data class RouteOption(
    val id: String,
    val label: String,
    val points: List<GeoPoint>,
    val steps: List<RouteStep>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val trafficAdjustedSeconds: Double,
    val aqiValue: Int?,
    val pm25: Double?,
    val ecoScore: Int,
    val widthWarning: String?,
    val hazardCountOnRoute: Int,
    val ecoRecommended: Boolean,
    val trafficSummary: TrafficLevel,
    val transitLegs: List<TransitLeg> = emptyList(),
    val totalFareRupiah: Int? = null,
    val trafficSegments: List<RouteTrafficSegment> = emptyList(),
)

data class PoiItem(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val openingHours: String,
    val phone: String,
    val parkingDifficulty: ParkingDifficulty,
    val parkingNote: String,
)

data class IndoorTarget(
    val id: String,
    val venueName: String,
    val name: String,
    val floor: String,
    val category: String,
    val bearingDegrees: Float,
    val distanceMeters: Int,
)

data class OfflineRegionSummary(
    val id: Long,
    val name: String,
    val statusLabel: String,
    val progressPercent: Int,
    val sizeBytes: Long,
)

data class NusaPreferences(
    val mapVisualMode: MapVisualMode = MapVisualMode.VECTOR,
    val themePreference: NavThemePreference = NavThemePreference.TERANG,
    val voiceGuidanceEnabled: Boolean = true,
    val tilt3dEnabled: Boolean = true,
    val showTrafficOverlay: Boolean = true,
    val ecoRoutingEnabled: Boolean = true,
    val vehicleMode: VehicleMode = VehicleMode.MOBIL,
    val roadWidthFilter: RoadWidthFilter = RoadWidthFilter.SEMUA,
    val keepScreenOnEnabled: Boolean = true,
    val northUpLockEnabled: Boolean = false,
    val avoidTolls: Boolean = false,
    val avoidFerries: Boolean = false,
    val autoRerouteEnabled: Boolean = true,
    val hazardAlertsEnabled: Boolean = true,
    val showSpeedometer: Boolean = true,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val language: AppLanguage = AppLanguage.ID,
)

// --- Firestore Models (Strictly 1:1 with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Pengguna NusaNav",
    val vehicleMode: String = VehicleMode.MOBIL.name,
    val roadWidthFilter: String = RoadWidthFilter.SEMUA.name,
    val ecoRouting: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ParkingSpotDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val floorLabel: String = "",
    val note: String? = null,
    val photoUri: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedPlaceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val address: String = "",
    val category: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoadHazardDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reporterAlias: String = "Warga",
    val hazardType: String = HazardType.BANJIR_ROB.name,
    val title: String = "",
    val description: String = "",
    val roadScope: String = RoadScope.SEMUA.name,
    val severity: Long = 2L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TrafficReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reporterAlias: String = "Warga",
    val reportType: String = HazardType.MACET_PADAT.name,
    val title: String = "",
    val description: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toRoadHazardDoc(): RoadHazardDoc = RoadHazardDoc(
        id = "tr_$id",
        userId = userId,
        reporterAlias = reporterAlias,
        hazardType = reportType,
        title = title,
        description = description,
        roadScope = RoadScope.SEMUA.name,
        severity = when (reportType) {
            HazardType.KECELAKAAN.name, HazardType.MACET_PADAT.name, HazardType.BANJIR_ROB.name -> 3L
            else -> 2L
        },
        latitude = latitude,
        longitude = longitude,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

@Keep
@IgnoreExtraProperties
data class PoiReviewDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val poiKey: String = "",
    val poiName: String = "",
    val authorAlias: String = "Warga",
    val rating: Long = 5L,
    val comment: String = "",
    val parkingDifficulty: String = ParkingDifficulty.SEDANG.name,
    val status: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class PoiCategory(val label: String, val hexColor: String) {
    FOOD_DRINK("Kuliner & Kafe", "#F97316"),
    SHOPPING("Belanja & Minimarket", "#2563EB"),
    HEALTH("Kesehatan", "#EF4444"),
    LODGING_ENTERTAINMENT("Hotel & Wisata", "#D946EF"),
    PARK_SPORT("Taman & Olahraga", "#16A34A"),
    EDUCATION_CIVIC("Pendidikan & Fasilitas", "#64748B"),
}

data class PoiLandmark(
    val id: String,
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val category: PoiCategory,
    val distanceMeters: Double? = null,
)

object NusantaraPresets {
    val defaultOrigin = GeoPoint(-6.175392, 106.827153) // Monas, Jakarta

    val offlineCityPresets = listOf(
        Triple("Jakarta Pusat", GeoPoint(-6.1754, 106.8272), 0.05),
        Triple("Bandung Kota", GeoPoint(-6.9175, 107.6191), 0.05),
        Triple("Yogyakarta", GeoPoint(-7.7956, 10.3695).let { GeoPoint(-7.7956, 110.3695) }, 0.05),
        Triple("Surabaya", GeoPoint(-7.2575, 112.7521), 0.05),
        Triple("Denpasar & Kuta", GeoPoint(-8.6705, 115.2126), 0.06),
    )

    val indoorVenues = listOf(
        IndoorTarget("t3_gate12", "Terminal 3 Soekarno-Hatta", "Gate 12 Domestik", "Lantai 2 Keberangkatan", "Gate", 65f, 140),
        IndoorTarget("t3_bagasi", "Terminal 3 Soekarno-Hatta", "Pengambilan Bagasi 4", "Lantai 1 Kedatangan", "Bagasi", 210f, 85),
        IndoorTarget("gi_eskalator", "Mal Grand Indonesia", "Eskalator West Mall", "Lantai LG -> L1", "Eskalator", 35f, 45),
        IndoorTarget("gi_parkir", "Mal Grand Indonesia", "Lift Lobi Parkir B2", "Lower Ground", "Parkir", 145f, 60),
        IndoorTarget("mrt_bhi", "Stasiun MRT Bundaran HI", "Peron Arah Lebak Bulus", "Bawah Tanah B2", "Peron", 190f, 55),
        IndoorTarget("rscm_igd", "RSUPN Dr. Cipto Mangunkusumo", "Unit Gawat Darurat (IGD)", "Gedung A Lantai 1", "Medis", 295f, 70),
    )
}
