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
import com.example.data.SavedPlaceDoc
import com.example.data.SearchSuggestion
import com.example.data.VehicleMode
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
    val searchQuery: String = "",
    val searchSuggestions: List<SearchSuggestion> = emptyList(),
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

    val pois: StateFlow<List<PoiItem>> = localPoiRepo.poisFlow
        .map { list -> list.map { localPoiRepo.toDomain(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val hazardsState: StateFlow<UiState<List<RoadHazardDoc>>> = (
        if (isCloudAuthenticated) {
            firestoreRepo!!.observeActiveHazards()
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
        _uiState.update { it.copy(mapCenter = center) }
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
                    zoom = if (cur.isNavigating) 16.5 else 15.8,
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
                    zoom = 16.5,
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
            if (prefs.autoRerouteEnabled && distOffRoute > 45.0 && (now - lastRerouteMs) > 8000L && state.destination != null) {
                lastRerouteMs = now
                val str = currentStrings()
                _uiState.update {
                    it.copy(
                        autoRerouteNotice = str.offRouteNoticeFmt.format(distOffRoute.toInt()),
                        voiceNonce = it.voiceNonce + 1,
                        voiceText = str.offRouteVoice,
                    )
                }
                calculateRouteTo(state.destination, customOrigin = location, keepNavigating = true)
            } else if (activeRoute.steps.isNotEmpty()) {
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
                _uiState.update { cur ->
                    cur.copy(
                        currentStepIndex = nearestIdx,
                        distanceToNextStepMeters = distToStep,
                        voiceNonce = if (stepChanged) cur.voiceNonce + 1 else cur.voiceNonce,
                        voiceText = if (stepChanged) step.instructionId else cur.voiceText,
                        autoRerouteNotice = null,
                    )
                }
            }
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

    // --- Search & Reverse Geocoding ---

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
            delay(280L)
            executeSearch(query, autoSelectTop = false)
        }
    }

    fun submitSearch() {
        val state = _uiState.value
        val trimmed = state.searchQuery.trim()
        if (trimmed.length < 2) return
        if (!state.isSearching && state.searchSuggestions.isNotEmpty()) {
            onSelectSearchSuggestion(state.searchSuggestions.first())
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(trimmed, autoSelectTop = true)
        }
    }

    private suspend fun executeSearch(rawQuery: String, autoSelectTop: Boolean) {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return
        val str = currentStrings()
        val localMatches = NusaNetworkRepository.matchLocalPois(trimmed, pois.value)
        _uiState.update { state ->
            state.copy(
                isSearching = true,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
                searchSuggestions = if (localMatches.isNotEmpty()) localMatches else state.searchSuggestions,
            )
        }
        val bias = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
        val remoteResult = networkRepo.searchPlaces(trimmed, bias, effectiveLanguage())
        val remoteList = remoteResult.getOrElse { emptyList() }
        val merged = NusaNetworkRepository.deduplicateSuggestions(localMatches + remoteList).take(10)

        if (_uiState.value.searchQuery.trim() != trimmed) {
            _uiState.update { it.copy(isSearching = false) }
            return
        }

        if (autoSelectTop && merged.isNotEmpty()) {
            _uiState.update { it.copy(isSearching = false, searchCompletedEmpty = false, searchStatusNotice = null) }
            onSelectSearchSuggestion(merged.first())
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

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchSuggestions = emptyList(),
                isSearching = false,
                searchCompletedEmpty = false,
                searchStatusNotice = null,
            )
        }
    }

    fun onSelectSearchSuggestion(suggestion: SearchSuggestion) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = suggestion.title,
                searchSuggestions = emptyList(),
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
            ).onSuccess { routes ->
                val firstStep = routes.firstOrNull()?.steps?.firstOrNull()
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
                    zoom = 16.5,
                    nonce = (it.cameraCommand?.nonce ?: 0) + 1,
                    bearing = if (prefs.northUpLockEnabled) 0.0 else initialBearing.toDouble(),
                    tilt = if (prefs.tilt3dEnabled) 45.0 else 0.0,
                ),
            )
        }
    }

    fun stopTurnByTurnNavigation() {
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
                    zoom = 16.5,
                    nonce = (it.cameraCommand?.nonce ?: 0) + 1,
                    bearing = if (prefs.northUpLockEnabled) 0.0 else nextBearing.toDouble(),
                    tilt = if (prefs.tilt3dEnabled) 45.0 else 0.0,
                ),
            )
        }
    }

    fun clearRoute() {
        _uiState.update {
            it.copy(
                destination = null,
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
        viewModelScope.launch { prefsRepo.setTrafficOverlay(enabled) }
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

    fun resolveHazard(hazardId: String) {
        val str = currentStrings()
        viewModelScope.launch {
            val repo = firestoreRepo
            if (repo != null && currentUserId.isNotBlank()) {
                repo.resolveRoadHazard(hazardId)
                    .onSuccess { _uiState.update { it.copy(statusMessage = str.hazardResolvedMsg) } }
                    .onFailure { err -> _uiState.update { it.copy(statusMessage = err.localizedMessage ?: str.hazardResolveFailedMsg) } }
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
