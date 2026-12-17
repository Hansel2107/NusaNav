package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.Atm
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRailway
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RoundaboutRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.Tram
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.TurnSharpLeft
import androidx.compose.material.icons.filled.TurnSharpRight
import androidx.compose.material.icons.filled.TurnSlightLeft
import androidx.compose.material.icons.filled.TurnSlightRight
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DistanceUnit
import com.example.data.GeoPoint
import com.example.data.HazardType
import com.example.data.MapVisualMode
import com.example.data.NusaPreferences
import com.example.data.OfflineRegionSummary
import com.example.data.RoadHazardDoc
import com.example.data.RoadScope
import com.example.data.RoadWidthFilter
import com.example.data.RouteOption
import com.example.data.SearchSuggestion
import com.example.data.TrafficLevel
import com.example.data.TransitLeg
import com.example.data.TransitModeType
import com.example.data.VehicleMode
import com.example.ui.NusaNavUiState
import com.example.ui.UiState
import com.example.ui.components.NusaMapStyles
import com.example.ui.components.NusaMapView
import com.example.ui.components.OfflineMapHelper
import com.example.ui.i18n.LocalNusaStrings
import com.example.ui.i18n.NusaStrings
import com.example.ui.theme.LocalNusaNavColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class QuickCategoryItem(
    val key: String,
    val icon: ImageVector,
    val labelProvider: (NusaStrings) -> String,
)

private val quickMapCategories = listOf(
    QuickCategoryItem("SPBU", Icons.Filled.LocalGasStation) { it.catFuel },
    QuickCategoryItem("Minimarket", Icons.Filled.ShoppingBag) { it.catMinimarket },
    QuickCategoryItem("Kopi & Resto", Icons.Filled.Restaurant) { it.catCoffeeFood },
    QuickCategoryItem("ATM", Icons.Filled.Atm) { it.catAtm },
    QuickCategoryItem("Masjid", Icons.Filled.Mosque) { it.catMosque },
    QuickCategoryItem("Rumah Sakit", Icons.Filled.LocalHospital) { it.catHospital },
    QuickCategoryItem("Bengkel", Icons.Filled.Build) { it.catWorkshop },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapExplorerScreen(
    uiState: NusaNavUiState,
    preferences: NusaPreferences,
    searchHistory: List<SearchSuggestion> = emptyList(),
    hazardsState: UiState<List<RoadHazardDoc>>,
    offlineHelper: OfflineMapHelper,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit = {},
    onClearSearch: () -> Unit,
    onClearSearchHistory: () -> Unit = {},
    onSelectSuggestion: (SearchSuggestion) -> Unit,
    onSelectSearchPin: (SearchSuggestion) -> Unit = onSelectSuggestion,
    onSearchCategory: (String) -> Unit = {},
    onSearchThisArea: () -> Unit = {},
    onMapCenterChanged: (GeoPoint) -> Unit,
    onUserGestureMove: () -> Unit = {},
    onRecenterNavCamera: () -> Unit = {},
    onMapLongClick: (GeoPoint) -> Unit,
    onDismissReversePin: () -> Unit,
    onRouteToPoint: (String, String, GeoPoint) -> Unit,
    onSaveFavoritePlace: (String, String, String, GeoPoint) -> Unit,
    onSelectRouteIndex: (Int) -> Unit,
    onStartNavigation: () -> Unit,
    onStopNavigation: () -> Unit,
    onAdvanceStepPreview: () -> Unit,
    onClearRoute: () -> Unit,
    onSetVehicleMode: (VehicleMode) -> Unit,
    onSetRoadWidthFilter: (RoadWidthFilter) -> Unit,
    onSetEcoRouting: (Boolean) -> Unit,
    onSetVisualMode: (MapVisualMode) -> Unit,
    onSetTilt3d: (Boolean) -> Unit,
    onSetTrafficOverlay: (Boolean) -> Unit,
    onSetVoiceGuidance: (Boolean) -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onCenterOnUserLocation: () -> Unit,
    onQuickReportHazard: (HazardType, String, String, RoadScope, Int, GeoPoint) -> Unit,
    onQuickTrafficReport: (HazardType, GeoPoint) -> Unit = { type, pt ->
        onQuickReportHazard(type, type.label, "NusaNav Waze Report", RoadScope.SEMUA, 2, pt)
    },
    onUpdateOfflineRegions: (List<OfflineRegionSummary>) -> Unit,
    onUpdateOfflineProgress: (String?, Int?) -> Unit,
    onFocusCamera: (GeoPoint, Double) -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current
    val activeHazards = (hazardsState as? UiState.Success)?.data.orEmpty()
    val activeRoute = uiState.routes.getOrNull(uiState.selectedRouteIndex)
    val destinationPin = uiState.destination?.let { GeoPoint(it.latitude, it.longitude) } ?: uiState.reversedPoint
    val displayedUserLocation = uiState.previewNavPoint
        ?: uiState.userGpsLocation
        ?: if (uiState.isNavigating) activeRoute?.points?.firstOrNull() ?: uiState.mapCenter else null

    var showLayersSheet by remember { mutableStateOf(false) }
    var showOfflineSheet by remember { mutableStateOf(false) }
    var showWazeQuickReportSheet by remember { mutableStateOf(false) }
    var quickHazardPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var mapBearing by remember { mutableFloatStateOf(0f) }
    var resetNorthNonce by remember { mutableIntStateOf(0) }
    var isSearchFocused by remember { mutableStateOf(false) }

    val normalizedBearing = ((mapBearing % 360f) + 360f) % 360f
    val isMapRotated = normalizedBearing > 1.5f && normalizedBearing < 358.5f

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
        if (granted) {
            onCenterOnUserLocation()
        } else {
            onShowMessage(s.locationDeniedMsg)
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        onLocationPermissionResult(fine || coarse)
        offlineHelper.listRegions { onUpdateOfflineRegions(it) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Full-screen Interactive MapLibre GL Map (multi-route + multi-pin + Waze hazards)
        NusaMapView(
            initialCenter = uiState.userGpsLocation ?: uiState.mapCenter,
            visualMode = preferences.mapVisualMode,
            autoDark = colors.isDark,
            tilt3dEnabled = preferences.tilt3dEnabled,
            northUpLockEnabled = preferences.northUpLockEnabled,
            showTrafficOverlay = preferences.showTrafficOverlay,
            allRoutes = uiState.routes,
            selectedRouteIndex = uiState.selectedRouteIndex,
            activeRoute = activeRoute,
            hazards = if (preferences.hazardAlertsEnabled) activeHazards else emptyList(),
            searchPins = uiState.searchPinResults,
            selectedSearchPlace = uiState.selectedSearchPlace,
            userLocation = displayedUserLocation,
            userBearing = uiState.userBearingDegrees,
            isNavigating = uiState.isNavigating,
            userSpeedKmh = uiState.currentSpeedKmh,
            vehicleMode = preferences.vehicleMode,
            destinationPin = destinationPin,
            poiLandmarks = uiState.poiLandmarks,
            roadTrafficCorridors = uiState.roadTrafficCorridors,
            cameraCommand = uiState.cameraCommand,
            boundsFitCommand = uiState.boundsFitCommand,
            resetNorthNonce = resetNorthNonce,
            onSelectSearchPin = { pin ->
                focusManager.clearFocus()
                onSelectSearchPin(pin)
            },
            onSelectLandmark = { landmark ->
                focusManager.clearFocus()
                val suggestion = SearchSuggestion(
                    id = landmark.id,
                    title = landmark.title,
                    subtitle = landmark.subtitle,
                    latitude = landmark.latitude,
                    longitude = landmark.longitude,
                    category = landmark.category.label,
                    distanceMeters = landmark.distanceMeters,
                )
                onSelectSearchPin(suggestion)
            },
            onSelectRouteIndex = onSelectRouteIndex,
            onBearingChanged = { mapBearing = it },
            onCenterChanged = onMapCenterChanged,
            onUserGestureMove = onUserGestureMove,
            onMapLongClick = onMapLongClick,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Top Overlay: Turn-by-Turn HUD or Smart Search Bar + History + 7 Category Chips
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (uiState.isNavigating && activeRoute != null) {
                ActiveTurnByTurnBanner(
                    route = activeRoute,
                    stepIndex = uiState.currentStepIndex,
                    distanceToNextMeters = uiState.distanceToNextStepMeters,
                    distanceUnit = preferences.distanceUnit,
                    autoRerouteNotice = uiState.autoRerouteNotice,
                    voiceEnabled = preferences.voiceGuidanceEnabled,
                    onToggleVoice = { onSetVoiceGuidance(!preferences.voiceGuidanceEnabled) },
                    onAdvanceStep = onAdvanceStepPreview,
                    onStop = onStopNavigation,
                )
            } else {
                // Smart Search Bar
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                onSubmitSearch()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_search_submit"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = s.searchActionCd,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        TextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = s.searchHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    onSubmitSearch()
                                },
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isSearchFocused = it.isFocused }
                                .testTag("map_search_input"),
                        )
                        if (uiState.isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp),
                                strokeWidth = 2.dp,
                            )
                        } else if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onClearSearch()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = s.clearSearchCd)
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_settings_shortcut"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = s.openSettingsCd,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Live 400ms Autocomplete Dropdown OR Recent Search History
                if (uiState.searchSuggestions.isNotEmpty()) {
                    SearchDropdownCard(
                        items = uiState.searchSuggestions,
                        distanceUnit = preferences.distanceUnit,
                        isHistory = false,
                        onClearHistory = {},
                        onSelect = { item ->
                            focusManager.clearFocus()
                            onSelectSuggestion(item)
                        },
                    )
                } else if (isSearchFocused && uiState.searchQuery.isBlank() && searchHistory.isNotEmpty()) {
                    SearchDropdownCard(
                        items = searchHistory,
                        distanceUnit = preferences.distanceUnit,
                        isHistory = true,
                        onClearHistory = onClearSearchHistory,
                        onSelect = { item ->
                            focusManager.clearFocus()
                            onSelectSuggestion(item)
                        },
                    )
                } else {
                    if (uiState.searchCompletedEmpty && !uiState.isSearching && uiState.searchQuery.trim().length >= 2) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_empty_notice"),
                        ) {
                            Text(
                                text = uiState.searchStatusNotice ?: s.searchNotFoundFmt.format(uiState.searchQuery.trim()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    // 7 Instant 1-Click Category Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickMapCategories.forEach { cat ->
                            val selected = uiState.activeSearchQuery.equals(cat.key, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        focusManager.clearFocus()
                                        onSearchCategory(cat.key)
                                    }
                                    .testTag("quick_cat_${cat.key.lowercase().replace(" ", "_")}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = cat.labelProvider(s),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Floating "Cari di area ini" pill when panned during an active search
                    AnimatedVisibility(
                        visible = uiState.showSearchThisArea && !uiState.isSearching,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSearchThisArea() }
                                .testTag("search_this_area_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = s.searchThisAreaBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Right Floating Controls (Layers, Offline Maps, My GPS, North Reset below My Location)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SmallFloatingActionButton(
                onClick = { showLayersSheet = true },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("map_layers_button"),
            ) {
                Icon(Icons.Filled.Layers, contentDescription = s.mapLayersCd)
            }

            SmallFloatingActionButton(
                onClick = {
                    offlineHelper.listRegions { onUpdateOfflineRegions(it) }
                    showOfflineSheet = true
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("offline_maps_button"),
            ) {
                Icon(Icons.Filled.CloudDownload, contentDescription = s.offlineMapsCd)
            }

            FloatingActionButton(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                    if (fine || coarse) {
                        onLocationPermissionResult(true)
                        onCenterOnUserLocation()
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("my_location_button"),
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = s.myLocationCd)
            }

            AnimatedVisibility(
                visible = isMapRotated,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                SmallFloatingActionButton(
                    onClick = { resetNorthNonce++ },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape,
                    modifier = Modifier
                        .testTag("reset_north_button")
                        .semantics { contentDescription = s.resetNorthCd },
                ) {
                    CompassNorthNeedle(
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(-mapBearing),
                    )
                }
            }
        }

        // Speedometer pill when cruising freely (integrated into ActiveNavFooterCard during active turn-by-turn)
        if (!uiState.isNavigating && preferences.showSpeedometer && uiState.currentSpeedKmh != null) {
            val speedDisplay = convertSpeed(uiState.currentSpeedKmh, preferences.distanceUnit)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 14.dp)
                    .testTag("gps_speedometer_pill"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "$speedDisplay",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = s.speedUnitLabel(preferences.distanceUnit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // 4. Bottom Overlays: Re-center & Waze Quick Report Row + Active Nav / Route Planner / Multi-Pin Carousel / Reverse Pin
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (uiState.isNavigating && !uiState.isFollowingCamera) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onRecenterNavCamera() }
                            .testTag("recenter_nav_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GpsFixed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = s.recenterBtn,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                } else if (preferences.showTrafficOverlay) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onSetTrafficOverlay(false) }
                            .testTag("traffic_legend_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrafficLegendDot(color = Color(0xFF16A34A), label = s.trafficSmooth)
                            TrafficLegendDot(color = Color(0xFFF59E0B), label = "Padat")
                            TrafficLegendDot(color = Color(0xFFEF4444), label = s.trafficHeavy)
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onSetTrafficOverlay(true) }
                            .testTag("traffic_legend_off_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline),
                            )
                            Text(
                                text = "Info Macet Mati",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Floating Waze-style Quick Hazard Report Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFEA580C),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showWazeQuickReportSheet = true }
                        .testTag("waze_quick_report_fab"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReportProblem,
                            contentDescription = s.quickReportBtn,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = s.quickReportBtn,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (uiState.isNavigating && activeRoute != null) {
                ActiveNavFooterCard(
                    route = activeRoute,
                    destinationName = uiState.destination?.title ?: s.destinationFallback,
                    speedKmh = uiState.currentSpeedKmh,
                    showSpeedometer = preferences.showSpeedometer,
                    distanceUnit = preferences.distanceUnit,
                    onStop = onStopNavigation,
                )
            } else if (uiState.reversedPoint != null) {
                ReverseGeocodeCard(
                    point = uiState.reversedPoint,
                    address = uiState.reversedAddress,
                    isReversing = uiState.isReversing,
                    onRoute = {
                        val title = uiState.reversedAddress?.substringBefore(",") ?: s.mapPinFallback
                        onRouteToPoint(
                            title,
                            uiState.reversedAddress ?: "",
                            uiState.reversedPoint,
                        )
                    },
                    onSave = {
                        val title = uiState.reversedAddress?.substringBefore(",") ?: s.savedPinFallback
                        onSaveFavoritePlace(
                            title,
                            uiState.reversedAddress ?: "%.5f, %.5f".format(uiState.reversedPoint.latitude, uiState.reversedPoint.longitude),
                            s.mapPinFallback,
                            uiState.reversedPoint,
                        )
                        onDismissReversePin()
                    },
                    onReportHazardHere = { quickHazardPoint = uiState.reversedPoint },
                    onDismiss = onDismissReversePin,
                )
            } else if (uiState.destination != null) {
                RoutePlannerSheetCard(
                    uiState = uiState,
                    preferences = preferences,
                    onSelectRouteIndex = onSelectRouteIndex,
                    onSetVehicleMode = onSetVehicleMode,
                    onSetRoadWidthFilter = onSetRoadWidthFilter,
                    onSetEcoRouting = onSetEcoRouting,
                    onStartNavigation = onStartNavigation,
                    onClearRoute = onClearRoute,
                )
            } else if (uiState.searchPinResults.isNotEmpty()) {
                MultiPinResultsCarousel(
                    pins = uiState.searchPinResults,
                    selectedPin = uiState.selectedSearchPlace,
                    distanceUnit = preferences.distanceUnit,
                    onSelectPin = onSelectSearchPin,
                    onClear = onClearSearch,
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "${s.longPressTipPrefix} · ${s.visualModeLabel(preferences.mapVisualMode)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }

    if (showLayersSheet) {
        MapLayersModalSheet(
            preferences = preferences,
            onSetVisualMode = onSetVisualMode,
            onSetTilt3d = onSetTilt3d,
            onSetTrafficOverlay = onSetTrafficOverlay,
            onDismiss = { showLayersSheet = false },
        )
    }

    if (showOfflineSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showOfflineSheet = false },
            sheetState = sheetState,
        ) {
            OfflineMapsSheetContent(
                currentCenter = uiState.mapCenter,
                styleUrl = NusaMapStyles.styleUriForOffline(preferences.mapVisualMode, colors.isDark),
                offlineRegions = uiState.offlineRegions,
                downloadName = uiState.offlineDownloadName,
                downloadPercent = uiState.offlineDownloadPercent,
                offlineHelper = offlineHelper,
                onProgress = onUpdateOfflineProgress,
                onRegionsUpdated = onUpdateOfflineRegions,
                onFocusCity = { center ->
                    onFocusCamera(center, 13.0)
                    showOfflineSheet = false
                },
                onShowMessage = onShowMessage,
            )
        }
    }

    if (showWazeQuickReportSheet) {
        val reportPoint = uiState.userGpsLocation ?: uiState.mapCenter
        WazeQuickReportSheet(
            targetPoint = reportPoint,
            onSubmitType = { type -> onQuickTrafficReport(type, reportPoint) },
            onDismiss = { showWazeQuickReportSheet = false },
        )
    }

    if (quickHazardPoint != null) {
        val point = quickHazardPoint!!
        CustomPinHazardModalSheet(
            point = point,
            onSubmit = { type, title, desc, scope, sev, pt ->
                onQuickReportHazard(type, title, desc, scope, sev, pt)
                onDismissReversePin()
            },
            onDismiss = { quickHazardPoint = null },
        )
    }
}

@Composable
private fun SearchDropdownCard(
    items: List<SearchSuggestion>,
    distanceUnit: DistanceUnit,
    isHistory: Boolean,
    onClearHistory: () -> Unit,
    onSelect: (SearchSuggestion) -> Unit,
) {
    val s = LocalNusaStrings.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp),
    ) {
        Column {
            if (isHistory) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = s.recentSearchesTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onClearHistory) {
                        Text(s.clearHistoryBtn, style = MaterialTheme.typography.labelSmall)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            LazyColumn {
                itemsIndexed(items, key = { index, item -> "${if (isHistory) "hist" else "sug"}_${item.id}_$index" }) { _, suggestion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(suggestion) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isHistory) Icons.Filled.History else Icons.Filled.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = suggestion.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = suggestion.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            suggestion.distanceMeters?.let { dist ->
                                Text(
                                    text = formatDistanceMeters(dist, distanceUnit),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = suggestion.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun MultiPinResultsCarousel(
    pins: List<SearchSuggestion>,
    selectedPin: SearchSuggestion?,
    distanceUnit: DistanceUnit,
    onSelectPin: (SearchSuggestion) -> Unit,
    onClear: () -> Unit,
) {
    val s = LocalNusaStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${s.foundPinsCountFmt.format(pins.size)} · ${s.tapPinHint}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClear, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = s.clearSearchCd, modifier = Modifier.size(18.dp))
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("multi_pin_carousel"),
        ) {
            itemsIndexed(pins, key = { index, pin -> "${pin.id}_$index" }) { _, pin ->
                val isSelected = pin.id == selectedPin?.id
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .width(235.dp)
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onSelectPin(pin) },
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = pin.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            pin.distanceMeters?.let { dist ->
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatDistanceMeters(dist, distanceUnit),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = pin.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = pin.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Directions,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = s.routeBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveTurnByTurnBanner(
    route: RouteOption,
    stepIndex: Int,
    distanceToNextMeters: Double,
    distanceUnit: DistanceUnit,
    autoRerouteNotice: String?,
    voiceEnabled: Boolean,
    onToggleVoice: () -> Unit,
    onAdvanceStep: () -> Unit,
    onStop: () -> Unit,
) {
    val step = route.steps.getOrNull(stepIndex)
    val transitLeg = route.transitLegs.getOrNull(stepIndex)
    val s = LocalNusaStrings.current
    val arrowIcon = if (transitLeg != null) {
        transitModeIcon(transitLeg.mode)
    } else {
        maneuverIcon(
            type = step?.maneuverType.orEmpty(),
            modifier = step?.maneuverModifier.orEmpty(),
        )
    }
    val badgeColor = transitLeg?.let { parseColorHexSafe(it.lineColorHex) } ?: Color(0xFF10B981)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color(0xFF0A2A3B),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, Color(0xFF28728F)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("turn_by_turn_hud"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = badgeColor,
                        modifier = Modifier.size(50.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = arrowIcon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatDistanceMeters(distanceToNextMeters, distanceUnit),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF6EE7B7),
                                fontWeight = FontWeight.Bold,
                            )
                            if (transitLeg != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor,
                                ) {
                                    Text(
                                        text = transitLeg.lineCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = step?.instructionId ?: s.followActiveRouteFallback,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subInfo = if (transitLeg != null && transitLeg.mode != TransitModeType.WALK) {
                            "${transitLeg.fromStopName} → ${transitLeg.toStopName} · ${transitLeg.departureInfo}"
                        } else {
                            step?.roadName.orEmpty()
                        }
                        if (subInfo.isNotBlank()) {
                            Text(
                                text = subInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFBAE6FD),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleVoice,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (voiceEnabled) s.muteVoiceCd else s.unmuteVoiceCd,
                        tint = Color.White,
                    )
                }
            }

            if (autoRerouteNotice != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = Color(0xFFEF4444).copy(alpha = 0.25f),
                ) {
                    Text(
                        text = autoRerouteNotice,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = onAdvanceStep) {
                    Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color(0xFFBAE6FD))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.nextStepFmt.format(stepIndex + 1, route.steps.size.coerceAtLeast(1)), color = Color(0xFFBAE6FD))
                }
                TextButton(onClick = onStop) {
                    Text(s.endNavBtn, color = Color(0xFFFCA5A5))
                }
            }
        }
    }
}

@Composable
private fun ActiveNavFooterCard(
    route: RouteOption,
    destinationName: String,
    speedKmh: Float?,
    showSpeedometer: Boolean,
    distanceUnit: DistanceUnit,
    onStop: () -> Unit,
) {
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current
    val etaText = s.formatEtaDuration(route.trafficAdjustedSeconds)
    val arrivalClock = formatArrivalClock(route.trafficAdjustedSeconds)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_nav_footer"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showSpeedometer) {
                val speedDisplay = convertSpeed(speedKmh ?: 0f, distanceUnit)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("gps_speedometer_pill"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "$speedDisplay",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = s.speedUnitLabel(distanceUnit),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$etaText · ${formatDistanceMeters(route.distanceMeters, distanceUnit)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ecoAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${s.etaArrivalFmt.format(arrivalClock)} · $destinationName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onStop,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier.testTag("end_route_button"),
            ) {
                Text(s.endRouteBtn, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ReverseGeocodeCard(
    point: GeoPoint,
    address: String?,
    isReversing: Boolean,
    onRoute: () -> Unit,
    onSave: () -> Unit,
    onReportHazardHere: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalNusaStrings.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.mapPinTitle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "%.5f, %.5f".format(point.latitude, point.longitude),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = s.closePinCd)
                }
            }

            if (isReversing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                Text(
                    text = address ?: s.addressFoundFallback,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRoute,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.routeBtn)
                }
                OutlinedButton(onClick = onSave) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.saveBtn)
                }
                IconButton(
                    onClick = onReportHazardHere,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReportProblem,
                        contentDescription = s.reportHazardHereCd,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutePlannerSheetCard(
    uiState: NusaNavUiState,
    preferences: NusaPreferences,
    onSelectRouteIndex: (Int) -> Unit,
    onSetVehicleMode: (VehicleMode) -> Unit,
    onSetRoadWidthFilter: (RoadWidthFilter) -> Unit,
    onSetEcoRouting: (Boolean) -> Unit,
    onStartNavigation: () -> Unit,
    onClearRoute: () -> Unit,
) {
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current
    val isTransitMode = preferences.vehicleMode == VehicleMode.TRANSIT
    val selectedRoute = uiState.routes.getOrNull(uiState.selectedRouteIndex)
    var showTransitDetails by remember(selectedRoute?.id) { mutableStateOf(true) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.destination?.title ?: s.destinationFallback,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = uiState.destination?.subtitle.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onClearRoute) {
                    Icon(Icons.Filled.Close, contentDescription = s.closeRoutePlannerCd)
                }
            }

            // Vehicle Modes (Mobil, Motor, Jalan Kaki, Transit)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VehicleMode.entries.forEach { mode ->
                    val icon = when (mode) {
                        VehicleMode.MOBIL -> Icons.Filled.DirectionsCar
                        VehicleMode.MOTOR -> Icons.Filled.TwoWheeler
                        VehicleMode.JALAN_KAKI -> Icons.AutoMirrored.Filled.DirectionsWalk
                        VehicleMode.TRANSIT -> Icons.Filled.DirectionsBus
                    }
                    FilterChip(
                        selected = preferences.vehicleMode == mode,
                        onClick = { onSetVehicleMode(mode) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(s.vehicleLabel(mode)) },
                        modifier = Modifier.testTag("vehicle_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            // Eco/Health AQI & Micro Road Width Filter (or Transit network badge in Transit mode)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = preferences.ecoRoutingEnabled,
                    onClick = { onSetEcoRouting(!preferences.ecoRoutingEnabled) },
                    leadingIcon = { Icon(Icons.Filled.Eco, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(s.ecoAqiChip) },
                )
                if (isTransitMode) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = "KRL · MRT · LRT · TransJakarta · JakLingko · KA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                } else {
                    RoadWidthFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = preferences.roadWidthFilter == filter,
                            onClick = { onSetRoadWidthFilter(filter) },
                            label = { Text(s.widthFilterLabel(filter)) },
                        )
                    }
                }
            }

            if (uiState.isCalculatingRoute) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = s.calculatingRouteMsg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (uiState.routeError != null) {
                Text(
                    text = uiState.routeError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (uiState.routes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    uiState.routes.forEachIndexed { idx, route ->
                        val selected = idx == uiState.selectedRouteIndex
                        val etaText = s.formatEtaDuration(route.trafficAdjustedSeconds)
                        val arrivalClock = formatArrivalClock(route.trafficAdjustedSeconds)
                        val trafficColor = when (route.trafficSummary) {
                            TrafficLevel.LANCAR -> colors.trafficSmooth
                            TrafficLevel.PADAT_MERAYAP -> colors.trafficModerate
                            TrafficLevel.MACET -> colors.trafficHeavy
                        }
                        val hasTransitLegs = route.transitLegs.isNotEmpty()
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .width(if (hasTransitLegs) 272.dp else 230.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectRouteIndex(idx) }
                                .testTag("route_option_card_$idx"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = route.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (route.totalFareRupiah != null) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                        ) {
                                            Text(
                                                text = formatRupiah(route.totalFareRupiah),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }

                                if (hasTransitLegs) {
                                    // Google Maps-style multi-modal leg pill chain
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        route.transitLegs.forEachIndexed { legIdx, leg ->
                                            if (legIdx > 0) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .align(Alignment.CenterVertically),
                                                )
                                            }
                                            if (leg.mode == TransitModeType.WALK) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.align(Alignment.CenterVertically),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = formatShortMinutes(leg.durationSeconds),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            } else {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = parseColorHexSafe(leg.lineColorHex),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = transitModeIcon(leg.mode),
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(12.dp),
                                                        )
                                                        Text(
                                                            text = leg.lineCode,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "$etaText · ${formatDistanceMeters(route.distanceMeters, preferences.distanceUnit)}",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                val firstVehicleLeg = route.transitLegs.firstOrNull { it.mode != TransitModeType.WALK }
                                Text(
                                    text = if (firstVehicleLeg != null) {
                                        "${s.etaArrivalFmt.format(arrivalClock)} · ${firstVehicleLeg.departureInfo}"
                                    } else {
                                        s.etaArrivalFmt.format(arrivalClock)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (hasTransitLegs) {
                                        Text(
                                            text = run {
                                                val transfers = (route.transitLegs.count { it.mode != TransitModeType.WALK } - 1).coerceAtLeast(0)
                                                if (transfers == 0) "Langsung" else "$transfers× transit"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(trafficColor),
                                        )
                                        Text(
                                            text = s.trafficLabel(route.trafficSummary),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = trafficColor,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    if (route.aqiValue != null) {
                                        val aqiColor = when {
                                            route.aqiValue <= 50 -> colors.aqiGood
                                            route.aqiValue <= 100 -> colors.aqiModerate
                                            else -> colors.aqiUnhealthy
                                        }
                                        Text(
                                            text = "· ${s.aqiPrefix} ${route.aqiValue}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = aqiColor,
                                        )
                                    }
                                }
                                if (!hasTransitLegs && route.trafficSegments.isNotEmpty() && preferences.showTrafficOverlay) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        route.trafficSegments.forEach { seg ->
                                            val segWeight = (seg.points.size - 1).coerceAtLeast(1).toFloat()
                                            val segColor = when (seg.level) {
                                                TrafficLevel.LANCAR -> Color(0xFF16A34A)
                                                TrafficLevel.PADAT_MERAYAP -> Color(0xFFF59E0B)
                                                TrafficLevel.MACET -> Color(0xFFEF4444)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(segWeight)
                                                    .height(5.dp)
                                                    .background(segColor),
                                            )
                                        }
                                    }
                                }
                                if (route.widthWarning != null) {
                                    Text(
                                        text = route.widthWarning,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 2,
                                    )
                                }
                            }
                        }
                    }
                }

                // Detailed Google Maps-style Transit Itinerary Timeline
                if (selectedRoute != null && selectedRoute.transitLegs.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transit_itinerary_panel"),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { showTransitDetails = !showTransitDetails }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("toggle_transit_itinerary_button"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Detail Jalur Transit (${selectedRoute.transitLegs.size} tahap · ${formatRupiah(selectedRoute.totalFareRupiah ?: 0)})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (showTransitDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (showTransitDetails) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 210.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    selectedRoute.transitLegs.forEachIndexed { legIdx, leg ->
                                        TransitLegTimelineRow(
                                            leg = leg,
                                            legIndex = legIdx,
                                            distanceUnit = preferences.distanceUnit,
                                        )
                                        if (legIdx < selectedRoute.transitLegs.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onStartNavigation,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_navigation_button"),
                ) {
                    Icon(Icons.Filled.Navigation, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.startNavigationBtn)
                }
            }
        }
    }
}

@Composable
private fun TransitLegTimelineRow(
    leg: TransitLeg,
    legIndex: Int,
    distanceUnit: DistanceUnit,
) {
    var expandedStops by remember(legIndex, leg.fromStopName, leg.toStopName) { mutableStateOf(false) }
    val legColor = parseColorHexSafe(leg.lineColorHex)

    if (leg.mode == TransitModeType.WALK) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .padding(top = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Jalan kaki ke ${leg.toStopName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${formatShortMinutes(leg.durationSeconds)} (${formatDistanceMeters(leg.distanceMeters, distanceUnit)}) · ${leg.departureInfo}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Vertical colored transit track with boarding & alighting nodes
            Column(
                modifier = Modifier
                    .width(24.dp)
                    .padding(top = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(legColor),
                )
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(if (expandedStops) 76.dp else 44.dp)
                        .background(legColor.copy(alpha = 0.85f)),
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(legColor),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = legColor,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = transitModeIcon(leg.mode),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = leg.lineCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                        Text(
                            text = leg.lineName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = if (leg.fareRupiah > 0) formatRupiah(leg.fareRupiah) else "Gratis",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Text(
                    text = "Naik di ${leg.fromStopName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${leg.directionHeadsign} · ${leg.departureInfo}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Clickable stop count pill to reveal intermediate stops
                if (leg.intermediateStops.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { expandedStops = !expandedStops }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("transit_leg_stops_toggle_$legIndex"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (expandedStops) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = legColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${leg.stopCount} pemberhentian (${formatShortMinutes(leg.durationSeconds)})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = legColor,
                        )
                    }
                    if (expandedStops) {
                        Column(
                            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            leg.intermediateStops.forEach { stopName ->
                                Text(
                                    text = "• $stopName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "${leg.stopCount.coerceAtLeast(1)} pemberhentian · ${formatShortMinutes(leg.durationSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = "Turun di ${leg.toStopName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun transitModeIcon(mode: TransitModeType): ImageVector {
    return when (mode) {
        TransitModeType.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
        TransitModeType.KRL, TransitModeType.KERETA -> Icons.Filled.DirectionsRailway
        TransitModeType.MRT -> Icons.Filled.DirectionsSubway
        TransitModeType.LRT -> Icons.Filled.Tram
        TransitModeType.TRANSJAKARTA -> Icons.Filled.DirectionsBus
        TransitModeType.JAKLINGKO -> Icons.Filled.AirportShuttle
    }
}

private fun parseColorHexSafe(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { Color(0xFF1D4ED8) }
}

private fun formatRupiah(amount: Int): String {
    if (amount <= 0) return "Gratis"
    val formatted = "%,d".format(Locale("id", "ID"), amount).replace(',', '.')
    return "Rp $formatted"
}

private fun formatShortMinutes(seconds: Double): String {
    val mins = (seconds / 60.0).roundToInt().coerceAtLeast(1)
    return if (mins >= 60) {
        val h = mins / 60
        val m = mins % 60
        if (m == 0) "${h}j" else "${h}j ${m}m"
    } else {
        "${mins} mnt"
    }
}

@Composable
private fun CompassNorthNeedle(modifier: Modifier = Modifier) {
    val southColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val halfW = size.width * 0.24f

        val northPath = Path().apply {
            moveTo(cx, 0f)
            lineTo(cx + halfW, cy)
            lineTo(cx - halfW, cy)
            close()
        }
        drawPath(northPath, color = Color(0xFFEF4444))

        val southPath = Path().apply {
            moveTo(cx, size.height)
            lineTo(cx + halfW, cy)
            lineTo(cx - halfW, cy)
            close()
        }
        drawPath(southPath, color = southColor)
    }
}

private fun maneuverIcon(type: String, modifier: String): ImageVector {
    val t = type.lowercase()
    val m = modifier.lowercase()
    return when {
        t == "arrive" -> Icons.Filled.Flag
        t == "roundabout" || t == "rotary" -> Icons.Filled.RoundaboutRight
        m.contains("uturn") -> Icons.Filled.UTurnLeft
        m == "sharp left" -> Icons.Filled.TurnSharpLeft
        m == "sharp right" -> Icons.Filled.TurnSharpRight
        m == "slight left" -> Icons.Filled.TurnSlightLeft
        m == "slight right" -> Icons.Filled.TurnSlightRight
        m.contains("left") -> Icons.Filled.TurnLeft
        m.contains("right") -> Icons.Filled.TurnRight
        t == "depart" || t == "continue" || m == "straight" -> Icons.Filled.Straight
        else -> Icons.Filled.Navigation
    }
}

private fun convertSpeed(speedKmh: Float, unit: DistanceUnit): Int {
    return if (unit == DistanceUnit.MIL) {
        (speedKmh * 0.621371f).roundToInt()
    } else {
        speedKmh.roundToInt()
    }
}

private fun formatArrivalClock(durationSeconds: Double): String {
    val arrivalMs = System.currentTimeMillis() + (durationSeconds * 1000.0).toLong().coerceAtLeast(60_000L)
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(arrivalMs))
}

private fun formatDistanceMeters(meters: Double, unit: DistanceUnit): String {
    return if (unit == DistanceUnit.MIL) {
        val miles = meters / 1609.344
        if (miles >= 0.2) {
            "%.1f mi".format(miles)
        } else {
            val feet = (meters * 3.28084).roundToInt().coerceAtLeast(30)
            "$feet ft"
        }
    } else {
        if (meters >= 1000.0) {
            "%.1f km".format(meters / 1000.0)
        } else {
            "${meters.roundToInt().coerceAtLeast(10)} m"
        }
    }
}

@Composable
private fun TrafficLegendDot(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

