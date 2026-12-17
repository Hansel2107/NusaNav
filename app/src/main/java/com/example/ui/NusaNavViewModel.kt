package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.GeoPoint
import com.example.data.HazardType
import com.example.data.MapVisualMode
import com.example.data.NavThemePreference
import com.example.data.NusaPreferences
import com.example.data.NusantaraPresets
import com.example.data.OfflineRegionSummary
import com.example.data.ParkingDifficulty
import com.example.data.ParkingSpotDoc
import com.example.data.PoiItem
import com.example.data.PoiReviewDoc
import com.example.data.RoadHazardDoc
import com.example.data.RoadScope
import com.example.data.RoadWidthFilter
import com.example.data.RouteOption
import com.example.data.RouteTrafficSegment
import com.example.data.SavedPlaceDoc
import com.example.data.SearchSuggestion
import com.example.data.VehicleMode
import com.example.data.PoiLandmark
import com.example.data.firebase.NusaFirestoreRepository
import com.example.data.local.LocalPoiRepository
import com.example.data.local.NusaPreferencesRepository
import com.example.data.remote.NusaNetworkRepository
import com.example.ui.i18n.NusaStrings
import com.example.ui.i18n.nusaStringsFor
import com.example.ui.i18n.resolveEffectiveLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MapCameraCommand(
    val target: GeoPoint,
    val zoom: Double,
    val nonce: Int,
    val bearing: Double? = null,
    val tilt: Double? = null,
)

data class MapBoundsCommand(
    val points: List<GeoPoint>,
    val nonce: Int,
)

data class NusaNavUiState(
    val currentUserId: String = "",
    val displayName: String = "Pengguna NusaNav",
    val mapCenter: GeoPoint = NusantaraPresets.defaultOrigin,
    val userGpsLocation: GeoPoint? = null,
    val previewNavPoint: GeoPoint? = null,
    val userBearingDegrees: Float = 0f,
    val isFollowingCamera: Boolean = true,
    val currentSpeedKmh: Float? = null,
    val hasLocationPermission: Boolean = false,
    val cameraCommand: MapCameraCommand? = null,
    val boundsFitCommand: MapBoundsCommand? = null,
    val searchQuery: String = "",
    val searchSuggestions: List<SearchSuggestion> = emptyList(),
    val searchPinResults: List<SearchSuggestion> = emptyList(),
    val selectedSearchPlace: SearchSuggestion? = null,
    val activeSearchQuery: String? = null,
    val lastSearchCenter: GeoPoint? = null,
    val showSearchThisArea: Boolean = false,
    val isSearching: Boolean = false,
    val searchCompletedEmpty: Boolean = false,
    val searchStatusNotice: String? = null,
    val reversedPoint: GeoPoint? = null,
    val reversedAddress: String? = null,
    val isReversing: Boolean = false,
    val destination: SearchSuggestion? = null,
    val routes: List<RouteOption> = emptyList(),
    val selectedRouteIndex: Int = 0,
    val isCalculatingRoute: Boolean = false,
    val routeError: String? = null,
    val isNavigating: Boolean = false,
    val currentStepIndex: Int = 0,
    val distanceToNextStepMeters: Double = 0.0,
    val voiceNonce: Int = 0,
    val voiceText: String = "",
    val autoRerouteNotice: String? = null,
    val selectedPoiCategory: String? = null,
    val isFetchingPois: Boolean = false,
    val inspectedPoi: PoiItem? = null,
    val offlineRegions: List<OfflineRegionSummary> = emptyList(),
    val offlineDownloadPercent: Int? = null,
    val offlineDownloadName: String? = null,
    val poiLandmarks: List<PoiLandmark> = emptyList(),
    val isFetchingLandmarks: Boolean = false,
    val roadTrafficCorridors: List<RouteTrafficSegment> = emptyList(),
    val statusMessage: String? = null,
)

class NusaNavViewModel(
    private val firestoreRepo: NusaFirestoreRepository?,
    private val networkRepo: NusaNetworkRepository,
    private val localPoiRepo: LocalPoiRepository,
    private val prefsRepo: NusaPreferencesRepository,
    val currentUserId: String,
    private val userDisplayName: String,
) : ViewModel() {

    private val isCloudAuthenticated: Boolean
        get() = firestoreRepo != null && currentUserId.isNotBlank()

    private val _uiState = MutableStateFlow(
        NusaNavUiState(
            currentUserId = currentUserId,
            displayName = userDisplayName.ifBlank { "Pengguna NusaNav" },
        ),
    )
    val uiState: StateFlow<NusaNavUiState> = _uiState.asStateFlow()

    val preferences: StateFlow<NusaPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NusaPreferences())

    val searchHistory: StateFlow<List<SearchSuggestion>> = prefsRepo.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pois: StateFlow<List<PoiItem>> = localPoiRepo.poisFlow
        .map { list -> list.map { localPoiRepo.toDomain(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val hazardsState: StateFlow<UiState<List<RoadHazardDoc>>> = (
        if (isCloudAuthenticated) {
            combine(
                firestoreRepo!!.observeActiveHazards(),
                firestoreRepo.observeActiveTrafficReports()
                    .map { reports -> reports.map { it.toRoadHazardDoc() } }
                    .catch { emit(emptyList()) },
            ) { hazards, reports ->
                (reports + hazards).distinctBy { it.id }
            }
        } else {
            localPoiRepo.observeLocalHazards()
        }
    )
        .map<List<RoadHazardDoc>, UiState<List<RoadHazardDoc>>> { UiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError("hazards", err)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val parkingSpotsState: StateFlow<UiState<List<ParkingSpotDoc>>> = (
        if (isCloudAuthenticated) {
            firestoreRepo!!.observeParkingSpots(currentUserId)
        } else {
            localPoiRepo.observeLocalParkingSpots()
        }
    )
        .map<List<ParkingSpotDoc>, UiState<List<ParkingSpotDoc>>> { UiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError("parking_spots", err)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val savedPlacesState: StateFlow<UiState<List<SavedPlaceDoc>>> = (
        if (isCloudAuthenticated) {
            firestoreRepo!!.observeSavedPlaces(currentUserId)
        } else {
            localPoiRepo.observeLocalSavedPlaces()
        }
    )
        .map<List<SavedPlaceDoc>, UiState<List<SavedPlaceDoc>>> { UiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError("saved_places", err)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val inspectedPoiKeyFlow = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val inspectedPoiReviews: StateFlow<UiState<List<PoiReviewDoc>>> = inspectedPoiKeyFlow
        .flatMapLatest { key ->
            if (key.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else if (isCloudAuthenticated) {
                firestoreRepo!!.observePoiReviews(key)
                    .map<List<PoiReviewDoc>, UiState<List<PoiReviewDoc>>> { UiState.Success(it) }
                    .catch { err -> emit(unwrapFirestoreError("poi_reviews", err)) }
            } else {
                localPoiRepo.observeLocalReviews(key)
                    .map<List<PoiReviewDoc>, UiState<List<PoiReviewDoc>>> { UiState.Success(it) }
                    .catch { err -> emit(unwrapFirestoreError("poi_reviews", err)) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private var searchJob: Job? = null
    private var lastRerouteMs: Long = 0L
    private var offRouteSinceMs: Long? = null
    private var spoken300mStepIdx: Int = -1
    private var spoken50mStepIdx: Int = -1
    private var spokenArrivalRouteId: String? = null

    private var landmarkLoadJob: Job? = null
    private var lastLandmarkCenter: GeoPoint? = null
    private var trafficLoadJob: Job? = null
    private var lastTrafficCenter: GeoPoint? = null

    init {
        viewModelScope.launch {
            localPoiRepo.ensureSeeded()
            if (isCloudAuthenticated) {
                firestoreRepo!!.ensureUserProfile(
                    userId = currentUserId,
                    displayName = userDisplayName,
                    vehicleMode = preferences.value.vehicleMode,
                    roadWidthFilter = preferences.value.roadWidthFilter,
                    ecoRouting = preferences.value.ecoRoutingEnabled,
                )
            }
        }
        loadNearbyPoiLandmarks(NusantaraPresets.defaultOrigin, force = true)
        loadNearbyRoadTraffic(NusantaraPresets.defaultOrigin, force = true)
    }

    fun loadNearbyPoiLandmarks(center: GeoPoint, force: Boolean = false) {
        val last = lastLandmarkCenter
        if (!force && last != null && NusaNetworkRepository.haversineMeters(last, center) < 1500.0) {
            return
        }
        landmarkLoadJob?.cancel()
        landmarkLoadJob = viewModelScope.launch {
            delay(800L) // debounce
            lastLandmarkCenter = center
            _uiState.update { it.copy(isFetchingLandmarks = true) }
            networkRepo.fetchNearbyPoiLandmarks(center.latitude, center.longitude, 10000)
                .onSuccess { landmarks ->
                    _uiState.update { it.copy(poiLandmarks = landmarks, isFetchingLandmarks = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(isFetchingLandmarks = false) }
                }
        }
    }

    fun loadNearbyRoadTraffic(center: GeoPoint, force: Boolean = false) {
        if (!preferences.value.showTrafficOverlay) return
        val last = lastTrafficCenter
        if (!force && last != null && NusaNetworkRepository.haversineMeters(last, center) < 1400.0) {
            return
        }
        trafficLoadJob?.cancel()
        trafficLoadJob = viewModelScope.launch {
            delay(1150L) // staggered slightly after POI Overpass query
            lastTrafficCenter = center
            val activeHazards = (hazardsState.value as? UiState.Success)?.data.orEmpty()
            networkRepo.fetchNearbyRoadTrafficCorridors(center.latitude, center.longitude, activeHazards)
                .onSuccess { corridors ->
                    _uiState.update { it.copy(roadTrafficCorridors = corridors) }
                }
        }
    }

    private fun effectiveLanguage(): AppLanguage = resolveEffectiveLanguage(preferences.value.language)

    private fun currentStrings(): NusaStrings = nusaStringsFor(effectiveLanguage())

    private fun <T> unwrapFirestoreError(tag: String, error: Throwable): UiState<T> {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        Log.w("NusaNavVM", "Stream error ($tag)", root)
        return UiState.Error(root.message ?: "Error ($tag)")
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun onMapCenterMoved(center: GeoPoint) {
        _uiState.update { state ->
            val movedEnough = state.activeSearchQuery != null &&
                state.lastSearchCenter != null &&
                !state.isNavigating &&
                NusaNetworkRepository.haversineMeters(state.lastSearchCenter, center) > 800.0
            state.copy(
                mapCenter = center,
                showSearchThisArea = if (movedEnough) true else state.showSearchThisArea,
            )
        }
        if (!_uiState.value.isNavigating) {
            loadNearbyPoiLandmarks(center)
            loadNearbyRoadTraffic(center)
        }
    }

    fun setLocationPermission(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
    }

    fun onUserPannedMap() {
        if (_uiState.value.isNavigating && _uiState.value.isFollowingCamera) {
            _uiState.update { it.copy(isFollowingCamera = false) }
        }
    }

    fun recenterNavigationCamera() {
        val state = _uiState.value
        val prefs = preferences.value
        val target = state.userGpsLocation ?: state.previewNavPoint ?: state.mapCenter
        _uiState.update { cur ->
            val followBearing = if (cur.isNavigating && !prefs.northUpLockEnabled) cur.userBearingDegrees.toDouble() else null
            val followTilt = if (cur.isNavigating && prefs.tilt3dEnabled) 45.0 else null
            cur.copy(
                isFollowingCamera = true,
                cameraCommand = MapCameraCommand(
                    target = target,
                    zoom = if (cur.isNavigating) 17.5 else 15.8,
                    nonce = (cur.cameraCommand?.nonce ?: 0) + 1,
                    bearing = followBearing,
                    tilt = followTilt,
                ),
            )
        }
    }

    fun onGpsLocationUpdated(
        location: GeoPoint,
        centerCamera: Boolean = false,
        speedMps: Float? = null,
        bearingDeg: Float? = null,
    ) {
        val prefs = preferences.value
        val wasNull = _uiState.value.userGpsLocation == null
        if (wasNull) {
            loadNearbyPoiLandmarks(location, force = true)
            loadNearbyRoadTraffic(location, force = true)
        }
        _uiState.update { state ->
            val prevLoc = state.userGpsLocation
            val activeRoute = state.routes.getOrNull(state.selectedRouteIndex)
            val movedMeters = prevLoc?.let { NusaNetworkRepository.haversineMeters(it, location) } ?: 0.0
            val nextBearing = when {
                bearingDeg != null && bearingDeg.isFinite() && (speedMps == null || speedMps >= 0.8f) ->
                    ((bearingDeg % 360f) + 360f) % 360f
                prevLoc != null && movedMeters >= 3.0 ->
                    NusaNetworkRepository.bearingDegrees(prevLoc, location)
                state.isNavigating && activeRoute != null ->
                    computeRouteHeadingFrom(location, activeRoute) ?: state.userBearingDegrees
                else -> state.userBearingDegrees
            }

            val nextCam = when {
                state.isNavigating && state.isFollowingCamera -> MapCameraCommand(
                    target = location,
                    zoom = 17.5,
                    nonce = (state.cameraCommand?.nonce ?: 0) + 1,
                    bearing = if (prefs.northUpLockEnabled) 0.0 else nextBearing.toDouble(),
                    tilt = if (prefs.tilt3dEnabled) 45.0 else 0.0,
                )
                centerCamera -> MapCameraCommand(
                    target = location,
                    zoom = 15.5,
                    nonce = (state.cameraCommand?.nonce ?: 0) + 1,
                )
                else -> state.cameraCommand
            }
            val nextSpeed = speedMps?.let { (it * 3.6f).coerceAtLeast(0f) } ?: state.currentSpeedKmh
            state.copy(
                userGpsLocation = location,
                previewNavPoint = null,
                userBearingDegrees = nextBearing,
                currentSpeedKmh = nextSpeed,
                cameraCommand = nextCam,
            )
        }

        val state = _uiState.value
        if (state.isNavigating && state.routes.isNotEmpty()) {
            val activeRoute = state.routes.getOrNull(state.selectedRouteIndex) ?: return
            val distOffRoute = NusaNetworkRepository.distancePointToPolylineMeters(location, activeRoute.points)
            val now = System.currentTimeMillis()
            val offRouteThresholdMeters = if (prefs.vehicleMode == VehicleMode.TRANSIT) 250.0 else 45.0
            if (prefs.autoRerouteEnabled && distOffRoute > offRouteThresholdMeters && state.destination != null) {
                val offStartedAt = offRouteSinceMs ?: now.also { offRouteSinceMs = it }
                if ((now - offStartedAt) >= 3000L && (now - lastRerouteMs) > 8000L) {
                    lastRerouteMs = now
                    offRouteSinceMs = null
                    val str = currentStrings()
                    _uiState.update {
                        it.copy(
                            autoRerouteNotice = str.offRouteNoticeFmt.format(distOffRoute.toInt()),
                            voiceNonce = it.voiceNonce + 1,
                            voiceText = str.offRouteVoice,
                        )
                    }
                    calculateRouteTo(state.destination, customOrigin = location, keepNavigating = true)
                    return
                }
            } else {
                offRouteSinceMs = null
            }

            val destPoint = state.destination?.let { GeoPoint(it.latitude, it.longitude) }
            val distToFinalDest = destPoint?.let { NusaNetworkRepository.haversineMeters(location, it) } ?: Double.MAX_VALUE
            val effLang = effectiveLanguage()
            if (distToFinalDest <= 35.0 && spokenArrivalRouteId != activeRoute.id) {
                spokenArrivalRouteId = activeRoute.id
                val arrivalSpeech = NusaNetworkRepository.translateOsmManeuver(
                    type = "arrive",
                    modifier = "",
                    roadName = state.destination?.title.orEmpty(),
                    exit = null,
                    language = effLang,
                )
                _uiState.update { cur ->
                    cur.copy(
                        currentStepIndex = (activeRoute.steps.lastIndex).coerceAtLeast(0),
                        distanceToNextStepMeters = distToFinalDest,
                        voiceNonce = cur.voiceNonce + 1,
                        voiceText = arrivalSpeech,
                        autoRerouteNotice = null,
                    )
                }
                return
            }

            if (activeRoute.steps.isNotEmpty()) {
                val nearestIdx = activeRoute.steps.indices.minByOrNull { idx ->
                    val s = activeRoute.steps[idx]
                    NusaNetworkRepository.haversineMeters(location, GeoPoint(s.latitude, s.longitude))
                } ?: state.currentStepIndex
                val step = activeRoute.steps[nearestIdx]
                val distToStep = NusaNetworkRepository.haversineMeters(
                    location,
                    GeoPoint(step.latitude, step.longitude),
                )
                val stepChanged = nearestIdx != state.currentStepIndex
                val shouldSpeak300m = distToStep in 140.0..330.0 && spoken300mStepIdx != nearestIdx
                val shouldSpeak50m = distToStep <= 65.0 && spoken50mStepIdx != nearestIdx

                var spokenMessage: String? = null
                if (shouldSpeak50m) {
                    spoken50mStepIdx = nearestIdx
                    spokenMessage = formatSpokenTurn(effLang, distToStep, step.instructionId, immediate = true)
                } else if (shouldSpeak300m) {
                    spoken300mStepIdx = nearestIdx
                    spokenMessage = formatSpokenTurn(effLang, distToStep, step.instructionId, immediate = false)
                } else if (stepChanged) {
                    spokenMessage = step.instructionId
                }

                _uiState.update { cur ->
                    cur.copy(
                        currentStepIndex = nearestIdx,
                        distanceToNextStepMeters = distToStep,
                        voiceNonce = if (spokenMessage != null) cur.voiceNonce + 1 else cur.voiceNonce,
                        voiceText = spokenMessage ?: cur.voiceText,
                        autoRerouteNotice = null,
                    )
                }
            }
        } else {
            offRouteSinceMs = null
        }
    }

    private fun formatSpokenTurn(
        language: AppLanguage,
        distanceMeters: Double,
        instruction: String,
        immediate: Boolean,
    ): String {
        val roundedMeters = ((distanceMeters / 10.0).toInt() * 10).coerceAtLeast(20)
        return if (language == AppLanguage.ID) {
            if (immediate) "$roundedMeters meter lagi, $instruction" else "Dalam $roundedMeters meter, $instruction"
        } else {
            if (immediate) "In $roundedMeters meters, $instruction" else "In $roundedMeters meters, $instruction"
        }
    }

    private fun computeRouteHeadingFrom(origin: GeoPoint, route: RouteOption): Float? {
        if (route.points.size >= 2) {
            val nearestIdx = route.points.indices.minByOrNull { idx ->
                NusaNetworkRepository.haversineMeters(origin, route.points[idx])
            } ?: 0
            for (i in (nearestIdx + 1) until route.points.size) {
                val candidate = route.points[i]
                if (NusaNetworkRepository.haversineMeters(origin, candidate) >= 12.0) {
                    return NusaNetworkRepository.bearingDegrees(origin, candidate)
                }
            }
            val last = route.points.last()
            if (NusaNetworkRepository.haversineMeters(origin, last) >= 2.0) {
                return NusaNetworkRepository.bearingDegrees(origin, last)
            }
        }
        if (route.steps.size >= 2) {
            for (step in route.steps) {
                val pt = GeoPoint(step.latitude, step.longitude)
                if (NusaNetworkRepository.haversineMeters(origin, pt) >= 10.0) {
                    return NusaNetworkRepository.bearingDegrees(origin, pt)
                }
            }
        }
        return null
    }

    fun focusCameraOn(point: GeoPoint, zoom: Double = 15.5) {
        _uiState.update { state ->
            state.copy(
                cameraCommand = MapCameraCommand(
                    target = point,
                    zoom = zoom,
                    nonce = (state.cameraCommand?.nonce ?: 0) + 1,
                ),
            )
        }
    }

    // --- Multi-Point Search, Autocomplete & Reverse Geocoding ---

    fun onSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
            )
        }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update {
                it.copy(
                    searchSuggestions = emptyList(),
                    isSearching = false,
                    searchCompletedEmpty = false,
                    searchStatusNotice = null,
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(400L)
            executeAutocomplete(query)
        }
    }

    fun submitSearch() {
        val trimmed = _uiState.value.searchQuery.trim()
        if (trimmed.length < 2) return
        searchJob?.cancel()
        val center = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
        searchJob = viewModelScope.launch {
            executeMultiPointSearch(
                rawQuery = trimmed,
                searchCenter = center,
                isCategorySearch = false,
                isAreaRequery = false,
            )
        }
    }

    fun searchCategoryOnMap(categoryKey: String) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = categoryKey,
                searchSuggestions = emptyList(),
                searchCompletedEmpty = false,
                searchStatusNotice = null,
            )
        }
        val center = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
        searchJob = viewModelScope.launch {
            executeMultiPointSearch(
                rawQuery = categoryKey,
                searchCenter = center,
                isCategorySearch = true,
                isAreaRequery = false,
            )
        }
    }

    fun searchInCurrentArea() {
        val q = (_uiState.value.activeSearchQuery ?: _uiState.value.searchQuery).trim()
        if (q.length < 2) return
        searchJob?.cancel()
        val center = _uiState.value.mapCenter
        searchJob = viewModelScope.launch {
            executeMultiPointSearch(
                rawQuery = q,
                searchCenter = center,
                isCategorySearch = true,
                isAreaRequery = true,
            )
        }
    }

    private suspend fun executeAutocomplete(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return
        val str = currentStrings()
        val origin = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
        val localMatches = NusaNetworkRepository.matchLocalPois(trimmed, pois.value)
            .map { it.copy(distanceMeters = NusaNetworkRepository.haversineMeters(origin, GeoPoint(it.latitude, it.longitude))) }
        _uiState.update { state ->
            state.copy(
                isSearching = true,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
                searchSuggestions = if (localMatches.isNotEmpty()) localMatches else state.searchSuggestions,
            )
        }
        val remoteResult = networkRepo.searchPlaces(trimmed, origin, effectiveLanguage())
        val remoteList = remoteResult.getOrElse { emptyList() }
        val merged = NusaNetworkRepository.deduplicateByRadius(localMatches + remoteList, origin, minMeters = 15.0)
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
            .take(12)

        if (_uiState.value.searchQuery.trim() != trimmed) {
            _uiState.update { it.copy(isSearching = false) }
            return
        }

        val notice = if (merged.isEmpty()) {
            when {
                !networkRepo.hasInternetConnection() -> str.searchOfflineFmt.format(trimmed)
                remoteResult.isFailure -> str.searchNetworkErrorMsg
                else -> str.searchNotFoundFmt.format(trimmed)
            }
        } else {
            null
        }

        _uiState.update { state ->
            state.copy(
                searchSuggestions = merged,
                isSearching = false,
                searchCompletedEmpty = merged.isEmpty(),
                searchStatusNotice = notice,
            )
        }
    }

    private suspend fun executeMultiPointSearch(
        rawQuery: String,
        searchCenter: GeoPoint,
        isCategorySearch: Boolean,
        isAreaRequery: Boolean,
    ) {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return
        val str = currentStrings()
        val userOrigin = _uiState.value.userGpsLocation ?: searchCenter

        _uiState.update {
            it.copy(
                isSearching = true,
                searchSuggestions = emptyList(),
                searchCompletedEmpty = false,
                searchStatusNotice = null,
                showSearchThisArea = false,
            )
        }

        val localMatches = NusaNetworkRepository.matchLocalPois(trimmed, pois.value)
            .map { it.copy(distanceMeters = NusaNetworkRepository.haversineMeters(userOrigin, GeoPoint(it.latitude, it.longitude))) }

        val remoteResult = networkRepo.searchAllNearby(trimmed, searchCenter, effectiveLanguage())
        val remoteList = remoteResult.getOrElse { emptyList() }
        val merged = NusaNetworkRepository.deduplicateByRadius(localMatches + remoteList, userOrigin, minMeters = 15.0)
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
            .take(60)

        if (merged.isEmpty()) {
            val notice = when {
                !networkRepo.hasInternetConnection() -> str.searchOfflineFmt.format(trimmed)
                remoteResult.isFailure -> str.searchNetworkErrorMsg
                else -> str.searchNotFoundFmt.format(trimmed)
            }
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchPinResults = emptyList(),
                    selectedSearchPlace = null,
                    activeSearchQuery = trimmed,
                    lastSearchCenter = searchCenter,
                    searchCompletedEmpty = true,
                    searchStatusNotice = notice,
                )
            }
            return
        }

        val isExactCoord = NusaNetworkRepository.parseCoordinatesOrNull(trimmed) != null
        val shouldAutoSelectSingle = !isCategorySearch && !isAreaRequery && (merged.size == 1 || isExactCoord)

        if (shouldAutoSelectSingle) {
            val top = merged.first()
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchPinResults = merged,
                    activeSearchQuery = trimmed,
                    lastSearchCenter = searchCenter,
                    showSearchThisArea = false,
                    searchCompletedEmpty = false,
                    searchStatusNotice = null,
                )
            }
            onSelectSearchSuggestion(top)
            return
        }

        val boundsPoints = buildList {
            _uiState.value.userGpsLocation?.let { add(it) }
            merged.take(25).forEach { add(GeoPoint(it.latitude, it.longitude)) }
        }

        _uiState.update { state ->
            state.copy(
                isSearching = false,
                searchSuggestions = emptyList(),
                searchPinResults = merged,
                selectedSearchPlace = null,
                destination = null,
                routes = emptyList(),
                isNavigating = false,
                reversedPoint = null,
                reversedAddress = null,
                activeSearchQuery = trimmed,
                lastSearchCenter = searchCenter,
                showSearchThisArea = false,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
                boundsFitCommand = MapBoundsCommand(
                    points = boundsPoints,
                    nonce = (state.boundsFitCommand?.nonce ?: 0) + 1,
                ),
            )
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchSuggestions = emptyList(),
                searchPinResults = emptyList(),
                selectedSearchPlace = null,
                activeSearchQuery = null,
                lastSearchCenter = null,
                showSearchThisArea = false,
                isSearching = false,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
            )
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { prefsRepo.clearSearchHistory() }
    }

    fun onSelectSearchSuggestion(suggestion: SearchSuggestion) {
        searchJob?.cancel()
        viewModelScope.launch { prefsRepo.addSearchHistory(suggestion) }
        _uiState.update { state ->
            val updatedPins = if (state.searchPinResults.any { it.id == suggestion.id }) {
                state.searchPinResults
            } else {
                listOf(suggestion)
            }
            state.copy(
                searchQuery = suggestion.title,
                searchSuggestions = emptyList(),
                searchPinResults = updatedPins,
                selectedSearchPlace = suggestion,
                activeSearchQuery = state.activeSearchQuery ?: suggestion.title,
                showSearchThisArea = false,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
                destination = suggestion,
                reversedPoint = null,
                reversedAddress = null,
            )
        }
        focusCameraOn(GeoPoint(suggestion.latitude, suggestion.longitude), zoom = 15.8)
        calculateRouteTo(suggestion)
    }

    fun selectPinFromMapOrList(suggestion: SearchSuggestion) {
        searchJob?.cancel()
        viewModelScope.launch { prefsRepo.addSearchHistory(suggestion) }
        _uiState.update { state ->
            val updatedPins = if (state.searchPinResults.any { it.id == suggestion.id }) {
                state.searchPinResults
            } else {
                listOf(suggestion) + state.searchPinResults
            }
            state.copy(
                searchSuggestions = emptyList(),
                searchPinResults = updatedPins,
                selectedSearchPlace = suggestion,
                destination = suggestion,
                reversedPoint = null,
                reversedAddress = null,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
            )
        }
        focusCameraOn(GeoPoint(suggestion.latitude, suggestion.longitude), zoom = 15.8)
        calculateRouteTo(suggestion)
    }

    fun onMapLongClick(point: GeoPoint) {
        _uiState.update { it.copy(reversedPoint = point, reversedAddress = null, isReversing = true) }
        val lang = effectiveLanguage()
        val str = nusaStringsFor(lang)
        viewModelScope.launch {
            networkRepo.reverseGeocode(point, lang)
                .onSuccess { address ->
                    _uiState.update { it.copy(reversedAddress = address, isReversing = false) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            reversedAddress = str.coordTitleFmt.format(point.latitude, point.longitude),
                            isReversing = false,
                        )
                    }
                }
        }
    }

    fun dismissReversePin() {
        _uiState.update { it.copy(reversedPoint = null, reversedAddress = null, isReversing = false) }
    }

    fun routeToPoint(name: String, subtitle: String, point: GeoPoint) {
        val suggestion = SearchSuggestion(
            id = "pin_${point.latitude}_${point.longitude}",
            title = name,
            subtitle = subtitle,
            latitude = point.latitude,
            longitude = point.longitude,
            category = "Tujuan",
        )
        _uiState.update {
            it.copy(
                destination = suggestion,
                selectedSearchPlace = suggestion,
                reversedPoint = null,
                reversedAddress = null,
            )
        }
        calculateRouteTo(suggestion)
    }

    // --- Routing & Turn-by-Turn ---

    private var routeCalcJob: Job? = null

    fun calculateRouteTo(
        dest: SearchSuggestion,
        customOrigin: GeoPoint? = null,
        keepNavigating: Boolean = false,
        overrideLanguage: AppLanguage? = null,
        overrideVehicleMode: VehicleMode? = null,
        overrideWidthFilter: RoadWidthFilter? = null,
        overrideEcoRouting: Boolean? = null,
        overrideAvoidTolls: Boolean? = null,
        overrideAvoidFerries: Boolean? = null,
    ) {
        val destPoint = GeoPoint(dest.latitude, dest.longitude)
        val rawOrigin = customOrigin ?: _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
        val origin = if (customOrigin == null &&
            _uiState.value.userGpsLocation == null &&
            NusaNetworkRepository.haversineMeters(rawOrigin, destPoint) < 30.0
        ) {
            NusantaraPresets.defaultOrigin
        } else {
            rawOrigin
        }
        val prefs = preferences.value
        val vehicleMode = overrideVehicleMode ?: prefs.vehicleMode
        val widthFilter = overrideWidthFilter ?: prefs.roadWidthFilter
        val ecoRouting = overrideEcoRouting ?: prefs.ecoRoutingEnabled
        val avoidTolls = overrideAvoidTolls ?: prefs.avoidTolls
        val avoidFerries = overrideAvoidFerries ?: prefs.avoidFerries
        val lang = resolveEffectiveLanguage(overrideLanguage ?: prefs.language)
        val str = nusaStringsFor(lang)
        val activeHazards = (hazardsState.value as? UiState.Success)?.data.orEmpty()

        routeCalcJob?.cancel()
        routeCalcJob = viewModelScope.launch {
            _uiState.update { it.copy(isCalculatingRoute = true, routeError = null) }
            val originLabel = if (_uiState.value.userGpsLocation != null) {
                if (lang == AppLanguage.ID) "Lokasi Anda" else "Your Location"
            } else {
                if (lang == AppLanguage.ID) "Titik Peta" else "Map Center"
            }
            networkRepo.calculateRoutes(
                origin = origin,
                destination = destPoint,
                vehicleMode = vehicleMode,
                widthFilter = widthFilter,
                ecoRouting = ecoRouting,
                activeHazards = activeHazards,
                avoidTolls = avoidTolls,
                avoidFerries = avoidFerries,
                language = lang,
                originLabel = originLabel,
                destinationLabel = dest.title.ifBlank { if (lang == AppLanguage.ID) "Tujuan" else "Destination" },
            ).onSuccess { routes ->
                val firstStep = routes.firstOrNull()?.steps?.firstOrNull()
                if (!keepNavigating) {
                    offRouteSinceMs = null
                    spoken300mStepIdx = -1
                    spoken50mStepIdx = -1
                    spokenArrivalRouteId = null
                }
                _uiState.update { state ->
                    state.copy(
                        routes = routes,
                        selectedRouteIndex = 0,
                        isCalculatingRoute = false,
                        isNavigating = keepNavigating,
                        currentStepIndex = 0,
                        distanceToNextStepMeters = firstStep?.distanceMeters ?: 0.0,
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) return@onFailure
                _uiState.update {
                    it.copy(
                        isCalculatingRoute = false,
                        routeError = err.localizedMessage ?: str.routeCalcError,
                    )
                }
            }
        }
    }

    fun selectRouteIndex(index: Int) {
        _uiState.update { state ->
            if (index in state.routes.indices) state.copy(selectedRouteIndex = index) else state
        }
    }

    fun startTurnByTurnNavigation() {
        val state = _uiState.value
        val prefs = preferences.value
        val route = state.routes.getOrNull(state.selectedRouteIndex) ?: return
        val firstStep = route.steps.firstOrNull()
        val str = currentStrings()
        val etaMin = (route.trafficAdjustedSeconds / 60).toInt().coerceAtLeast(1)
        val spoken = firstStep?.let {
            str.startNavVoiceFmt.format(it.instructionId, etaMin)
        } ?: str.startNavFallbackVoiceFmt.format(state.destination?.title ?: str.destinationFallback)

        val origin = state.userGpsLocation ?: route.points.firstOrNull() ?: state.mapCenter
        val initialBearing = computeRouteHeadingFrom(origin, route) ?: state.userBearingDegrees
        offRouteSinceMs = null
        spoken300mStepIdx = -1
        spoken50mStepIdx = -1
        spokenArrivalRouteId = null

        _uiState.update {
            it.copy(
                isNavigating = true,
                isFollowingCamera = true,
                userBearingDegrees = initialBearing,
                previewNavPoint = if (it.userGpsLocation == null) origin else null,
                currentStepIndex = 0,
                distanceToNextStepMeters = firstStep?.distanceMeters ?: 0.0,
                voiceNonce = it.voiceNonce + 1,
                voiceText = spoken,
                autoRerouteNotice = null,
                cameraCommand = MapCameraCommand(
                    target = origin,
                    zoom = 17.5,
                    nonce = (it.cameraCommand?.nonce ?: 0) + 1,
                    bearing = if (prefs.northUpLockEnabled) 0.0 else initialBearing.toDouble(),
                    tilt = if (prefs.tilt3dEnabled) 45.0 else 0.0,
                ),
            )
        }
    }

    fun stopTurnByTurnNavigation() {
        offRouteSinceMs = null
        spoken300mStepIdx = -1
        spoken50mStepIdx = -1
        spokenArrivalRouteId = null
        _uiState.update {
            it.copy(
                isNavigating = false,
                previewNavPoint = null,
                isFollowingCamera = true,
                autoRerouteNotice = null,
            )
        }
    }

    fun advanceStepPreview() {
        val state = _uiState.value
        val prefs = preferences.value
        val route = state.routes.getOrNull(state.selectedRouteIndex) ?: return
        if (route.steps.isEmpty()) return
        val next = (state.currentStepIndex + 1).coerceAtMost(route.steps.lastIndex)
        val step = route.steps[next]
        val stepPoint = GeoPoint(step.latitude, step.longitude)
        val nextStep = route.steps.getOrNull(next + 1)
        val nextBearing = when {
            nextStep != null && NusaNetworkRepository.haversineMeters(
                stepPoint,
                GeoPoint(nextStep.latitude, nextStep.longitude),
            ) >= 5.0 -> NusaNetworkRepository.bearingDegrees(stepPoint, GeoPoint(nextStep.latitude, nextStep.longitude))
            else -> computeRouteHeadingFrom(stepPoint, route) ?: state.userBearingDegrees
        }

        _uiState.update {
            it.copy(
                currentStepIndex = next,
                distanceToNextStepMeters = step.distanceMeters,
                userBearingDegrees = nextBearing,
                previewNavPoint = stepPoint,
                isFollowingCamera = true,
                voiceNonce = it.voiceNonce + 1,
                voiceText = step.instructionId,
                cameraCommand = MapCameraCommand(
                    target = stepPoint,
                    zoom = 17.5,
                    nonce = (it.cameraCommand?.nonce ?: 0) + 1,
                    bearing = if (prefs.northUpLockEnabled) 0.0 else nextBearing.toDouble(),
                    tilt = if (prefs.tilt3dEnabled) 45.0 else 0.0,
                ),
            )
        }
    }

    fun clearRoute() {
        offRouteSinceMs = null
        _uiState.update {
            it.copy(
                destination = null,
                selectedSearchPlace = null,
                routes = emptyList(),
                isNavigating = false,
                previewNavPoint = null,
                isFollowingCamera = true,
                routeError = null,
                autoRerouteNotice = null,
            )
        }
    }

    // --- Preferences & Routing Filters ---

    fun setMapVisualMode(mode: MapVisualMode) {
        viewModelScope.launch { prefsRepo.setMapVisualMode(mode) }
    }

    fun setThemePreference(pref: NavThemePreference) {
        viewModelScope.launch { prefsRepo.setThemePreference(pref) }
    }

    fun setVoiceGuidanceEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setVoiceGuidanceEnabled(enabled) }
    }

    fun setTilt3dEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setTilt3dEnabled(enabled) }
    }

    fun setTrafficOverlay(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTrafficOverlay(enabled)
            if (enabled) {
                val center = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
                loadNearbyRoadTraffic(center, force = true)
            }
        }
    }

    fun setEcoRoutingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setEcoRoutingEnabled(enabled)
            _uiState.value.destination?.let {
                calculateRouteTo(it, overrideEcoRouting = enabled)
            }
        }
    }

    fun setVehicleMode(mode: VehicleMode) {
        viewModelScope.launch {
            prefsRepo.setVehicleMode(mode)
            _uiState.value.destination?.let {
                calculateRouteTo(it, overrideVehicleMode = mode)
            }
        }
    }

    fun setRoadWidthFilter(filter: RoadWidthFilter) {
        viewModelScope.launch {
            prefsRepo.setRoadWidthFilter(filter)
            _uiState.value.destination?.let {
                calculateRouteTo(it, overrideWidthFilter = filter)
            }
        }
    }

    fun setKeepScreenOnEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setKeepScreenOnEnabled(enabled) }
    }

    fun setNorthUpLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNorthUpLockEnabled(enabled) }
    }

    fun setAvoidTolls(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAvoidTolls(enabled)
            _uiState.value.destination?.let {
                calculateRouteTo(it, overrideAvoidTolls = enabled)
            }
        }
    }

    fun setAvoidFerries(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAvoidFerries(enabled)
            _uiState.value.destination?.let {
                calculateRouteTo(it, overrideAvoidFerries = enabled)
            }
        }
    }

    fun setAutoRerouteEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoRerouteEnabled(enabled) }
    }

    fun setHazardAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHazardAlertsEnabled(enabled) }
    }

    fun setShowSpeedometer(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowSpeedometer(enabled) }
    }

    fun setDistanceUnit(unit: com.example.data.DistanceUnit) {
        viewModelScope.launch { prefsRepo.setDistanceUnit(unit) }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setAppLanguage(language)
            val state = _uiState.value
            state.destination?.let {
                calculateRouteTo(
                    dest = it,
                    keepNavigating = state.isNavigating,
                    overrideLanguage = language,
                )
            }
        }
    }

    fun resetAllPreferences() {
        viewModelScope.launch {
            prefsRepo.resetToDefaults()
            _uiState.update { it.copy(statusMessage = nusaStringsFor(AppLanguage.ID).prefsResetMsg) }
        }
    }

    // --- POIs & Reviews ---

    fun refreshNearbyPois(category: String?) {
        _uiState.update { it.copy(selectedPoiCategory = category, isFetchingPois = true) }
        val center = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
        val str = currentStrings()
        viewModelScope.launch {
            networkRepo.fetchNearbyPois(center, category)
                .onSuccess { fetched ->
                    localPoiRepo.cacheRemotePois(fetched)
                    _uiState.update {
                        it.copy(
                            isFetchingPois = false,
                            statusMessage = if (fetched.isEmpty()) str.offlineDirMsg else str.osmPoisUpdatedFmt.format(fetched.size),
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isFetchingPois = false,
                            statusMessage = str.offlineSavedDirMsg,
                        )
                    }
                }
        }
    }

    fun inspectPoi(poi: PoiItem?) {
        _uiState.update { it.copy(inspectedPoi = poi) }
        inspectedPoiKeyFlow.value = poi?.id
    }

    fun submitPoiReview(poi: PoiItem, rating: Int, comment: String, parkingDifficulty: ParkingDifficulty) {
        val str = currentStrings()
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.submitPoiReview(
                    poiKey = poi.id,
                    poiName = poi.name,
                    authorAlias = _uiState.value.displayName,
                    rating = rating,
                    comment = comment,
                    parkingDifficulty = parkingDifficulty,
                ).onSuccess {
                    _uiState.update { it.copy(statusMessage = str.reviewPublishedMsg) }
                }.onFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.reviewFailedMsg) }
                }
            } else {
                localPoiRepo.saveLocalReview(
                    poiKey = poi.id,
                    poiName = poi.name,
                    authorAlias = _uiState.value.displayName,
                    rating = rating,
                    comment = comment,
                    parkingDifficulty = parkingDifficulty,
                )
                _uiState.update { it.copy(statusMessage = str.reviewSavedLocalMsg) }
            }
        }
    }

    // --- Community Road Hazards ---

    fun reportHazard(
        type: HazardType,
        title: String,
        description: String,
        roadScope: RoadScope,
        severity: Int,
        point: GeoPoint,
    ) {
        val str = currentStrings()
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.reportRoadHazard(
                    reporterAlias = _uiState.value.displayName,
                    hazardType = type,
                    title = title,
                    description = description,
                    roadScope = roadScope,
                    severity = severity,
                    latitude = point.latitude,
                    longitude = point.longitude,
                ).onSuccess {
                    _uiState.update { it.copy(statusMessage = str.hazardSentCloudMsg) }
                }.onFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.hazardFailedMsg) }
                }
            } else {
                localPoiRepo.saveLocalHazard(
                    reporterAlias = _uiState.value.displayName,
                    hazardType = type,
                    title = title,
                    description = description,
                    roadScope = roadScope,
                    severity = severity,
                    latitude = point.latitude,
                    longitude = point.longitude,
                )
                _uiState.update { it.copy(statusMessage = str.hazardSavedLocalMsg) }
            }
        }
    }

    fun reportQuickTrafficIncident(type: HazardType, point: GeoPoint) {
        val str = currentStrings()
        val label = str.hazardLabel(type)
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.reportTrafficIncident(
                    reporterAlias = _uiState.value.displayName,
                    reportType = type,
                    title = label,
                    description = str.quickHazardMapSource,
                    latitude = point.latitude,
                    longitude = point.longitude,
                ).onSuccess {
                    _uiState.update { it.copy(statusMessage = str.quickReportSentMsg) }
                }.onFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.hazardFailedMsg) }
                }
            } else {
                localPoiRepo.saveLocalHazard(
                    reporterAlias = _uiState.value.displayName,
                    hazardType = type,
                    title = label,
                    description = str.quickHazardMapSource,
                    roadScope = RoadScope.SEMUA,
                    severity = when (type) {
                        HazardType.KECELAKAAN, HazardType.MACET_PADAT, HazardType.BANJIR_ROB -> 3
                        else -> 2
                    },
                    latitude = point.latitude,
                    longitude = point.longitude,
                )
                _uiState.update { it.copy(statusMessage = str.quickReportSentMsg) }
            }
        }
    }

    fun resolveHazard(hazardId: String) {
        val str = currentStrings()
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                if (hazardId.startsWith("tr_")) {
                    repo.resolveTrafficReport(hazardId.removePrefix("tr_"))
                        .onSuccess { _uiState.update { it.copy(statusMessage = str.hazardResolvedMsg) } }
                        .onFailure { err -> _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.hazardResolveFailedMsg) } }
                } else {
                    repo.resolveRoadHazard(hazardId)
                        .onSuccess { _uiState.update { it.copy(statusMessage = str.hazardResolvedMsg) } }
                        .onFailure { err -> _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.hazardResolveFailedMsg) } }
                }
            } else {
                localPoiRepo.resolveLocalHazard(hazardId)
                _uiState.update { it.copy(statusMessage = str.hazardResolvedMsg) }
            }
        }
    }

    // --- Parking Spot & Saved Places ---

    fun saveParkingSpot(
        title: String,
        floorLabel: String,
        note: String?,
        photoUri: String?,
        point: GeoPoint,
    ) {
        val str = currentStrings()
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.saveParkingSpot(
                    title = title,
                    floorLabel = floorLabel,
                    note = note,
                    photoUri = photoUri,
                    latitude = point.latitude,
                    longitude = point.longitude,
                ).onSuccess {
                    _uiState.update { it.copy(statusMessage = str.parkingSavedCloudMsg) }
                }.onFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.parkingFailedMsg) }
                }
            } else {
                localPoiRepo.saveLocalParkingSpot(
                    title = title,
                    floorLabel = floorLabel,
                    note = note,
                    photoUri = photoUri,
                    latitude = point.latitude,
                    longitude = point.longitude,
                )
                _uiState.update { it.copy(statusMessage = str.parkingSavedLocalMsg) }
            }
        }
    }

    fun deleteParkingSpot(spotId: String) {
        val str = currentStrings()
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.deleteParkingSpot(currentUserId, spotId)
                    .onSuccess { _uiState.update { it.copy(statusMessage = str.parkingDeletedMsg) } }
            } else {
                localPoiRepo.deleteLocalParkingSpot(spotId)
                _uiState.update { it.copy(statusMessage = str.parkingDeletedMsg) }
            }
        }
    }

    fun saveFavoritePlace(name: String, address: String, category: String, point: GeoPoint) {
        val str = currentStrings()
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.savePlace(name, address, category, point.latitude, point.longitude)
                    .onSuccess { _uiState.update { it.copy(statusMessage = str.placeSavedCloudMsg) } }
                    .onFailure { err -> _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.placeFailedMsg) } }
            } else {
                localPoiRepo.saveLocalPlace(name, address, category, point.latitude, point.longitude)
                _uiState.update { it.copy(statusMessage = str.placeSavedLocalMsg) }
            }
        }
    }

    fun deleteSavedPlace(placeId: String) {
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.deleteSavedPlace(currentUserId, placeId)
            } else {
                localPoiRepo.deleteLocalSavedPlace(placeId)
            }
        }
    }

    // --- Offline Region State ---

    fun updateOfflineRegions(regions: List<OfflineRegionSummary>) {
        _uiState.update { it.copy(offlineRegions = regions) }
    }

    fun updateOfflineProgress(name: String?, percent: Int?) {
        _uiState.update { it.copy(offlineDownloadName = name, offlineDownloadPercent = percent) }
    }
}
