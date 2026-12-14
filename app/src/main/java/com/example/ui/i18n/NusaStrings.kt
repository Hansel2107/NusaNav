package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.AppLanguage
import com.example.data.DistanceUnit
import com.example.data.HazardType
import com.example.data.MapVisualMode
import com.example.data.NavThemePreference
import com.example.data.ParkingDifficulty
import com.example.data.RoadScope
import com.example.data.RoadWidthFilter
import com.example.data.TrafficLevel
import com.example.data.VehicleMode
import java.util.Locale

@Immutable
data class NusaExtraStrings(
    val searchActionCd: String,
    val searchNotFoundFmt: String,
    val searchOfflineFmt: String,
    val searchNetworkErrorMsg: String,
    val aboutFooter: String,
    val arTitle: String,
    val compassActiveFmt: String,
    val compassFallback: String,
    val targetBearingFmt: String,
    val mapDestLabel: String,
    val mapDestChipFmt: String,
    val arArrowCd: String,
    val arStraightHint: String,
    val arRightHintFmt: String,
    val arLeftHintFmt: String,
    val arEnableCamTitle: String,
    val arEnableCamBody: String,
    val arGrantCamBtn: String,
    val signInTitle: String,
    val coordTitleFmt: String,
    val hourShort: String,
    val hazardAccident: String,
    val hazardClosure: String,
    val catMinimarket: String,
    val catCoffeeFood: String,
    val catAtm: String,
    val catMosque: String,
    val catWorkshop: String,
    val searchThisAreaBtn: String,
    val recenterBtn: String,
    val recentSearchesTitle: String,
    val clearHistoryBtn: String,
    val etaArrivalFmt: String,
    val endRouteBtn: String,
    val quickReportBtn: String,
    val quickReportSheetTitle: String,
    val quickReportSentMsg: String,
    val foundPinsCountFmt: String,
    val tapPinHint: String,
)

@Immutable
data class NusaStrings(
    // Navigation tabs & app identity
    val defaultUserName: String,
    val navMap: String,
    val navDirectory: String,
    val navAr: String,
    val navCommunity: String,
    val navSettings: String,

    // Enum labels
    val modeVector: String,
    val modeSatellite: String,
    val modeTerrain: String,
    val modeDark: String,
    val vehicleCar: String,
    val vehicleMotorcycle: String,
    val vehicleWalk: String,
    val vehicleTransit: String,
    val widthAll: String,
    val widthNarrow: String,
    val widthSuv: String,
    val hazardFlood: String,
    val hazardMarket: String,
    val hazardDamaged: String,
    val hazardGridlock: String,
    val scopeAll: String,
    val scopeTwoWheels: String,
    val scopeSuvDanger: String,
    val parkingEasy: String,
    val parkingModerate: String,
    val parkingCrowded: String,
    val trafficSmooth: String,
    val trafficSlow: String,
    val trafficHeavy: String,
    val themeAutoNight: String,
    val themeSystem: String,
    val themeDark: String,
    val themeLight: String,
    val themeAutoShort: String,
    val themeSystemShort: String,
    val unitKmLabel: String,
    val unitMileLabel: String,
    val speedKmh: String,
    val speedMph: String,
    val langSystemOption: String,
    val minuteShort: String,
    val minuteLong: String,
    val meterUnit: String,
    val kmMoreFmt: String,

    // Categories
    val catAll: String,
    val catFuel: String,
    val catHospital: String,
    val catFood: String,
    val catFoodLong: String,
    val catParking: String,
    val catStation: String,

    // MapExplorerScreen
    val searchHint: String,
    val clearSearchCd: String,
    val openSettingsCd: String,
    val mapLayersCd: String,
    val offlineMapsCd: String,
    val myLocationCd: String,
    val resetNorthCd: String,
    val locationDeniedMsg: String,
    val searchingGpsMsg: String,
    val longPressTipPrefix: String,
    val mapLayersTitle: String,
    val tilt3dTitle: String,
    val tilt3dSubtitle: String,
    val trafficOverlayTitle: String,
    val trafficOverlaySubtitle: String,
    val destinationFallback: String,
    val savedPinFallback: String,
    val mapPinFallback: String,
    val mapPinTitle: String,
    val closePinCd: String,
    val addressFoundFallback: String,
    val routeBtn: String,
    val saveBtn: String,
    val reportHazardHereCd: String,
    val closeRoutePlannerCd: String,
    val ecoAqiChip: String,
    val calculatingRouteMsg: String,
    val startNavigationBtn: String,
    val aqiPrefix: String,
    val followActiveRouteFallback: String,
    val muteVoiceCd: String,
    val unmuteVoiceCd: String,
    val nextStepFmt: String,
    val endNavBtn: String,
    val doneBtn: String,
    val headingToFmt: String,
    val offlineTitle: String,
    val offlineSubtitle: String,
    val downloadingAreaFmt: String,
    val downloadCurrentAreaBtn: String,
    val currentAreaPrefix: String,
    val offlineReadyFmt: String,
    val offlineFailedFmt: String,
    val popularCitiesTitle: String,
    val cityDownloadedFmt: String,
    val savedRegionsTitle: String,
    val noOfflineRegions: String,
    val deleteMapCdFmt: String,
    val quickHazardTitle: String,
    val quickHazardInputLabel: String,
    val quickHazardMapSource: String,
    val sendToCommunityMapBtn: String,

    // SettingsScreen
    val settingsTitle: String,
    val settingsSubtitle: String,
    val langSectionTitle: String,
    val langRowTitle: String,
    val langRowSubtitle: String,
    val langMoreBtn: String,
    val langSheetTitle: String,
    val langSheetSubtitle: String,
    val themeSectionTitle: String,
    val appThemeLabel: String,
    val defaultMapTypeLabel: String,
    val northUpTitle: String,
    val northUpSubtitle: String,
    val keepScreenOnTitle: String,
    val keepScreenOnSubtitle: String,
    val trafficLayerSubtitleSettings: String,
    val navRouteSectionTitle: String,
    val defaultVehicleLabel: String,
    val roadWidthFilterLabel: String,
    val ecoRoutingTitle: String,
    val ecoRoutingSubtitle: String,
    val avoidTollsTitle: String,
    val avoidTollsSubtitle: String,
    val avoidFerriesTitle: String,
    val avoidFerriesSubtitle: String,
    val autoRerouteTitle: String,
    val autoRerouteSubtitle: String,
    val voiceUnitSectionTitle: String,
    val voiceGuidanceTitle: String,
    val voiceGuidanceSubtitle: String,
    val hazardAlertsTitle: String,
    val hazardAlertsSubtitle: String,
    val speedometerTitle: String,
    val speedometerSubtitle: String,
    val distanceSpeedUnitLabel: String,
    val offlineDataSectionTitle: String,
    val savedOfflineAreasTitle: String,
    val savedOfflineCountFmt: String,
    val manageBtn: String,
    val resetDefaultsBtn: String,

    // DirectoryScreen
    val directoryTitle: String,
    val directorySubtitle: String,
    val refreshPoisCd: String,
    val saveParkingCta: String,
    val savedParkingTitle: String,
    val emptyParkingHint: String,
    val savedFavoritesTitle: String,
    val routeToCdFmt: String,
    val deleteCdFmt: String,
    val nearbyFacilitiesTitle: String,
    val deleteBtn: String,
    val routeToVehicleBtn: String,
    val parkingBadgeFmt: String,
    val parkingPhotoCdFmt: String,
    val saveParkingTitle: String,
    val gpsCoordFmt: String,
    val areaNameLabel: String,
    val floorPillarLabel: String,
    val extraNoteLabel: String,
    val pickParkingPhotoBtn: String,
    val changeParkingPhotoBtn: String,
    val previewParkingPhotoCd: String,
    val defaultParkingTitle: String,
    val defaultParkingFloor: String,
    val saveParkingPointBtn: String,
    val hoursPrefixFmt: String,
    val parkingPredictionFmt: String,
    val navigateHereBtn: String,
    val leaveReviewTitle: String,
    val starCdFmt: String,
    val reviewInputLabel: String,
    val submitReviewBtn: String,
    val userReviewsTitle: String,
    val noReviewsYet: String,
    val reviewMetaFmt: String,

    // CommunityScreen
    val communityBannerTitle: String,
    val communityBannerSubtitle: String,
    val reportHazardCta: String,
    val activeHazardsTitle: String,
    val noHazardsTitle: String,
    val noHazardsSubtitle: String,
    val quickNavDisplayTitle: String,
    val voiceShortSubtitle: String,
    val tilt3dShortTitle: String,
    val tilt3dShortSubtitle: String,
    val darkNightDriveLabel: String,
    val cloudSyncedLabel: String,
    val signOutLabel: String,
    val deviceModeTitle: String,
    val deviceModeSubtitle: String,
    val hazardByFmt: String,
    val levelFmt: String,
    val viewOnMapBtn: String,
    val markResolvedBtn: String,
    val reportSheetTitle: String,
    val reportCoordFmt: String,
    val hazardLocationLabel: String,
    val hazardDescLabel: String,
    val vehicleImpactLabel: String,
    val hazardSeverityFmt: String,
    val submitHazardBtn: String,

    // ViewModel / Dynamic runtime strings
    val offRouteNoticeFmt: String,
    val offRouteVoice: String,
    val startNavVoiceFmt: String,
    val startNavFallbackVoiceFmt: String,
    val routeCalcError: String,
    val prefsResetMsg: String,
    val offlineDirMsg: String,
    val osmPoisUpdatedFmt: String,
    val offlineSavedDirMsg: String,
    val reviewPublishedMsg: String,
    val reviewFailedMsg: String,
    val reviewSavedLocalMsg: String,
    val hazardSentCloudMsg: String,
    val hazardFailedMsg: String,
    val hazardSavedLocalMsg: String,
    val hazardResolvedMsg: String,
    val hazardResolveFailedMsg: String,
    val parkingSavedCloudMsg: String,
    val parkingFailedMsg: String,
    val parkingSavedLocalMsg: String,
    val parkingDeletedMsg: String,
    val placeSavedCloudMsg: String,
    val placeFailedMsg: String,
    val placeSavedLocalMsg: String,
    val extra: NusaExtraStrings,
) {
    val searchActionCd: String get() = extra.searchActionCd
    val searchNotFoundFmt: String get() = extra.searchNotFoundFmt
    val searchOfflineFmt: String get() = extra.searchOfflineFmt
    val searchNetworkErrorMsg: String get() = extra.searchNetworkErrorMsg
    val aboutFooter: String get() = extra.aboutFooter
    val arTitle: String get() = extra.arTitle
    val compassActiveFmt: String get() = extra.compassActiveFmt
    val compassFallback: String get() = extra.compassFallback
    val targetBearingFmt: String get() = extra.targetBearingFmt
    val mapDestLabel: String get() = extra.mapDestLabel
    val mapDestChipFmt: String get() = extra.mapDestChipFmt
    val arArrowCd: String get() = extra.arArrowCd
    val arStraightHint: String get() = extra.arStraightHint
    val arRightHintFmt: String get() = extra.arRightHintFmt
    val arLeftHintFmt: String get() = extra.arLeftHintFmt
    val arEnableCamTitle: String get() = extra.arEnableCamTitle
    val arEnableCamBody: String get() = extra.arEnableCamBody
    val arGrantCamBtn: String get() = extra.arGrantCamBtn
    val signInTitle: String get() = extra.signInTitle
    val coordTitleFmt: String get() = extra.coordTitleFmt
    val hourShort: String get() = extra.hourShort
    val hazardAccident: String get() = extra.hazardAccident
    val hazardClosure: String get() = extra.hazardClosure
    val catMinimarket: String get() = extra.catMinimarket
    val catCoffeeFood: String get() = extra.catCoffeeFood
    val catAtm: String get() = extra.catAtm
    val catMosque: String get() = extra.catMosque
    val catWorkshop: String get() = extra.catWorkshop
    val searchThisAreaBtn: String get() = extra.searchThisAreaBtn
    val recenterBtn: String get() = extra.recenterBtn
    val recentSearchesTitle: String get() = extra.recentSearchesTitle
    val clearHistoryBtn: String get() = extra.clearHistoryBtn
    val etaArrivalFmt: String get() = extra.etaArrivalFmt
    val endRouteBtn: String get() = extra.endRouteBtn
    val quickReportBtn: String get() = extra.quickReportBtn
    val quickReportSheetTitle: String get() = extra.quickReportSheetTitle
    val quickReportSentMsg: String get() = extra.quickReportSentMsg
    val foundPinsCountFmt: String get() = extra.foundPinsCountFmt
    val tapPinHint: String get() = extra.tapPinHint

    fun formatEtaDuration(totalSeconds: Double): String {
        val totalMinutes = kotlin.math.round(totalSeconds / 60.0).toInt().coerceAtLeast(1)
        if (totalMinutes < 60) {
            return "$totalMinutes $minuteLong"
        }
        val hours = totalMinutes / 60
        val remMins = totalMinutes % 60
        return if (remMins == 0) {
            "$hours $hourShort"
        } else {
            "$hours $hourShort $remMins $minuteShort"
        }
    }

    fun visualModeLabel(mode: MapVisualMode): String = when (mode) {
        MapVisualMode.VECTOR -> modeVector
        MapVisualMode.SATELLITE -> modeSatellite
        MapVisualMode.TERRAIN -> modeTerrain
        MapVisualMode.DARK -> modeDark
    }

    fun vehicleLabel(mode: VehicleMode): String = when (mode) {
        VehicleMode.MOBIL -> vehicleCar
        VehicleMode.MOTOR -> vehicleMotorcycle
        VehicleMode.JALAN_KAKI -> vehicleWalk
        VehicleMode.TRANSIT -> vehicleTransit
    }

    fun widthFilterLabel(filter: RoadWidthFilter): String = when (filter) {
        RoadWidthFilter.SEMUA -> widthAll
        RoadWidthFilter.RODA_DUA_GANG -> widthNarrow
        RoadWidthFilter.SUV_LEBAR -> widthSuv
    }

    fun hazardLabel(type: HazardType): String = when (type) {
        HazardType.BANJIR_ROB -> hazardFlood
        HazardType.HAJATAN_PASAR -> hazardMarket
        HazardType.JALAN_RUSAK -> hazardDamaged
        HazardType.MACET_PADAT -> hazardGridlock
        HazardType.KECELAKAAN -> hazardAccident
        HazardType.PENUTUPAN_RAZIA -> hazardClosure
    }

    fun roadScopeLabel(scope: RoadScope): String = when (scope) {
        RoadScope.SEMUA -> scopeAll
        RoadScope.RODA_DUA -> scopeTwoWheels
        RoadScope.MOBIL_SUV -> scopeSuvDanger
    }

    fun parkingLabel(diff: ParkingDifficulty): String = when (diff) {
        ParkingDifficulty.MUDAH -> parkingEasy
        ParkingDifficulty.SEDANG -> parkingModerate
        ParkingDifficulty.PADAT -> parkingCrowded
    }

    fun trafficLabel(level: TrafficLevel): String = when (level) {
        TrafficLevel.LANCAR -> trafficSmooth
        TrafficLevel.PADAT_MERAYAP -> trafficSlow
        TrafficLevel.MACET -> trafficHeavy
    }

    fun themeLabel(pref: NavThemePreference): String = when (pref) {
        NavThemePreference.OTOMATIS_MALAM -> themeAutoNight
        NavThemePreference.SISTEM -> themeSystem
        NavThemePreference.GELAP -> themeDark
        NavThemePreference.TERANG -> themeLight
    }

    fun themeShortLabel(pref: NavThemePreference): String = when (pref) {
        NavThemePreference.OTOMATIS_MALAM -> themeAutoShort
        NavThemePreference.SISTEM -> themeSystemShort
        NavThemePreference.GELAP -> themeDark
        NavThemePreference.TERANG -> themeLight
    }

    fun distanceUnitLabel(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.KM -> unitKmLabel
        DistanceUnit.MIL -> unitMileLabel
    }

    fun speedUnitLabel(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.KM -> speedKmh
        DistanceUnit.MIL -> speedMph
    }

    fun poiCategoryLabel(key: String?): String = when (key) {
        null -> catAll
        "SPBU" -> catFuel
        "Rumah Sakit" -> catHospital
        "Restoran" -> catFoodLong
        "Parkir" -> catParking
        "Stasiun" -> catStation
        else -> key
    }

    fun appLanguageLabel(lang: AppLanguage): String =
        if (lang == AppLanguage.SYSTEM) langSystemOption else lang.nativeLabel
}

val LocalNusaStrings = staticCompositionLocalOf<NusaStrings> { IndonesianStrings }

fun resolveEffectiveLanguage(pref: AppLanguage): AppLanguage {
    if (pref != AppLanguage.SYSTEM) return pref
    return when (Locale.getDefault().language.lowercase()) {
        "in", "id" -> AppLanguage.ID
        "ja" -> AppLanguage.JA
        "zh" -> AppLanguage.ZH
        "ko" -> AppLanguage.KO
        "ar" -> AppLanguage.AR
        "es" -> AppLanguage.ES
        else -> AppLanguage.EN
    }
}

fun nusaStringsFor(lang: AppLanguage): NusaStrings = when (resolveEffectiveLanguage(lang)) {
    AppLanguage.ID -> IndonesianStrings
    AppLanguage.EN -> EnglishStrings
    AppLanguage.JA -> JapaneseStrings
    AppLanguage.ZH -> ChineseStrings
    AppLanguage.KO -> KoreanStrings
    AppLanguage.AR -> ArabicStrings
    AppLanguage.ES -> SpanishStrings
    AppLanguage.SYSTEM -> EnglishStrings
}
