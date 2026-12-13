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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DistanceUnit
import com.example.data.GeoPoint
import com.example.data.HazardType
import com.example.data.MapVisualMode
import com.example.data.NusaPreferences
import com.example.data.NusantaraPresets
import com.example.data.OfflineRegionSummary
import com.example.data.RoadHazardDoc
import com.example.data.RoadScope
import com.example.data.RoadWidthFilter
import com.example.data.RouteOption
import com.example.data.SearchSuggestion
import com.example.data.TrafficLevel
import com.example.data.VehicleMode
import com.example.ui.NusaNavUiState
import com.example.ui.UiState
import com.example.ui.components.NusaMapStyles
import com.example.ui.components.NusaMapView
import com.example.ui.components.OfflineMapHelper
import com.example.ui.i18n.LocalNusaStrings
import com.example.ui.theme.LocalNusaNavColors
import kotlin.math.roundToInt

private val quickMapCategoryKeys = listOf(
    "SPBU",
    "Rumah Sakit",
    "Restoran",
    "Parkir",
    "Stasiun",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapExplorerScreen(
    uiState: NusaNavUiState,
    preferences: NusaPreferences,
    hazardsState: UiState<List<RoadHazardDoc>>,
    offlineHelper: OfflineMapHelper,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit = {},
    onClearSearch: () -> Unit,
    onSelectSuggestion: (SearchSuggestion) -> Unit,
    onMapCenterChanged: (GeoPoint) -> Unit,
    onUserGestureMove: () -> Unit = {},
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
    onRefreshCategoryToDirectory: (String) -> Unit,
    onQuickReportHazard: (HazardType, String, String, RoadScope, Int, GeoPoint) -> Unit,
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
    var quickHazardPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var mapBearing by remember { mutableFloatStateOf(0f) }
    var resetNorthNonce by remember { mutableIntStateOf(0) }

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
        // 1. Full-screen Interactive MapLibre GL Map
        NusaMapView(
            initialCenter = uiState.userGpsLocation ?: uiState.mapCenter,
            visualMode = preferences.mapVisualMode,
            autoDark = colors.isDark,
            tilt3dEnabled = preferences.tilt3dEnabled,
            northUpLockEnabled = preferences.northUpLockEnabled,
            showTrafficOverlay = preferences.showTrafficOverlay,
            activeRoute = activeRoute,
            hazards = if (preferences.hazardAlertsEnabled) activeHazards else emptyList(),
            userLocation = displayedUserLocation,
            userBearing = uiState.userBearingDegrees,
            isNavigating = uiState.isNavigating,
            userSpeedKmh = uiState.currentSpeedKmh,
            vehicleMode = preferences.vehicleMode,
            destinationPin = destinationPin,
            cameraCommand = uiState.cameraCommand,
            resetNorthNonce = resetNorthNonce,
            onBearingChanged = { mapBearing = it },
            onCenterChanged = onMapCenterChanged,
            onUserGestureMove = onUserGestureMove,
            onMapLongClick = onMapLongClick,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Top Overlay: Turn-by-Turn HUD or Smart Search Bar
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
                                onClick = onClearSearch,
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

                // Autocomplete Suggestions
                if (uiState.searchSuggestions.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                    ) {
                        LazyColumn {
                            items(uiState.searchSuggestions, key = { it.id }) { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            focusManager.clearFocus()
                                            onSelectSuggestion(suggestion)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Place,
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
                                    Text(
                                        text = suggestion.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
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
                    // Quick Category Chips + Long-press Tip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickMapCategoryKeys.forEach { key ->
                            val label = if (key == "Restoran") s.catFood else s.poiCategoryLabel(key)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onRefreshCategoryToDirectory(key) },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Right Floating Controls (Layers, Offline Maps, My GPS)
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

            // North / Compass Reset Button directly below My Location FAB when map is rotated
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

        // Live GPS Speedometer Pill (Google Maps / Waze style)
        if (preferences.showSpeedometer && (uiState.isNavigating || uiState.currentSpeedKmh != null)) {
            val rawKmh = uiState.currentSpeedKmh ?: 0f
            val speedDisplay = if (preferences.distanceUnit == DistanceUnit.MIL) {
                (rawKmh * 0.621371f).roundToInt()
            } else {
                rawKmh.roundToInt()
            }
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

        // 4. Bottom Overlays: Active Nav Summary, Route Planner, or Reverse-Geocode Pin
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (uiState.isNavigating && activeRoute != null) {
                ActiveNavFooterCard(
                    route = activeRoute,
                    destinationName = uiState.destination?.title ?: s.destinationFallback,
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

    // Map Layers & Mode Sheet
    if (showLayersSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLayersSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(s.mapLayersTitle, style = MaterialTheme.typography.headlineSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MapVisualMode.entries.forEach { mode ->
                        val selected = preferences.mapVisualMode == mode
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSetVisualMode(mode) }
                                .minimumInteractiveComponentSize(),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = s.visualModeLabel(mode),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.tilt3dTitle, style = MaterialTheme.typography.bodyMedium)
                        Text(s.tilt3dSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preferences.tilt3dEnabled, onCheckedChange = onSetTilt3d)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.trafficOverlayTitle, style = MaterialTheme.typography.bodyMedium)
                        Text(s.trafficOverlaySubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preferences.showTrafficOverlay, onCheckedChange = onSetTrafficOverlay)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Offline Map Manager Sheet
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

    // Quick Hazard Report from Map Long-Click Pin
    if (quickHazardPoint != null) {
        val point = quickHazardPoint!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { quickHazardPoint = null },
            sheetState = sheetState,
        ) {
            var selectedType by remember { mutableStateOf(HazardType.BANJIR_ROB) }
            var title by remember { mutableStateOf("") }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(s.quickHazardTitle, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "%.5f, %.5f".format(point.latitude, point.longitude),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HazardType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(s.hazardLabel(t)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text(s.quickHazardInputLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onQuickReportHazard(
                            selectedType,
                            title.trim().ifBlank { s.hazardLabel(selectedType) },
                            s.quickHazardMapSource,
                            RoadScope.SEMUA,
                            2,
                            point,
                        )
                        quickHazardPoint = null
                        onDismissReversePin()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(s.sendToCommunityMapBtn)
                }
                Spacer(modifier = Modifier.height(16.dp))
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
    val s = LocalNusaStrings.current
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
                        shape = MaterialTheme.shapes.small,
                        color = Color(0xFF10B981),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Navigation,
                                contentDescription = null,
                                tint = Color.White,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = formatDistanceMeters(distanceToNextMeters, distanceUnit),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF6EE7B7),
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = step?.instructionId ?: s.followActiveRouteFallback,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        if (!step?.roadName.isNullOrBlank()) {
                            Text(
                                text = step?.roadName.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFBAE6FD),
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
    distanceUnit: DistanceUnit,
    onStop: () -> Unit,
) {
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current
    val etaText = s.formatEtaDuration(route.trafficAdjustedSeconds)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$etaText · ${formatDistanceMeters(route.distanceMeters, distanceUnit)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ecoAccent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = s.headingToFmt.format(destinationName, s.trafficLabel(route.trafficSummary)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(onClick = onStop) {
                Text(s.doneBtn)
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

            // Vehicle Modes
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
                    )
                }
            }

            // Eco/Health AQI & Micro Road Width Filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = preferences.ecoRoutingEnabled,
                    onClick = { onSetEcoRouting(!preferences.ecoRoutingEnabled) },
                    leadingIcon = { Icon(Icons.Filled.Eco, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(s.ecoAqiChip) },
                )
                RoadWidthFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = preferences.roadWidthFilter == filter,
                        onClick = { onSetRoadWidthFilter(filter) },
                        label = { Text(s.widthFilterLabel(filter)) },
                    )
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
                        val trafficColor = when (route.trafficSummary) {
                            TrafficLevel.LANCAR -> colors.trafficSmooth
                            TrafficLevel.PADAT_MERAYAP -> colors.trafficModerate
                            TrafficLevel.MACET -> colors.trafficHeavy
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .width(220.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectRouteIndex(idx) },
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = route.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "$etaText (${formatDistanceMeters(route.distanceMeters, preferences.distanceUnit)})",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = s.trafficLabel(route.trafficSummary),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = trafficColor,
                                    )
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
private fun OfflineMapsSheetContent(
    currentCenter: GeoPoint,
    styleUrl: String,
    offlineRegions: List<OfflineRegionSummary>,
    downloadName: String?,
    downloadPercent: Int?,
    offlineHelper: OfflineMapHelper,
    onProgress: (String?, Int?) -> Unit,
    onRegionsUpdated: (List<OfflineRegionSummary>) -> Unit,
    onFocusCity: (GeoPoint) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val s = LocalNusaStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(s.offlineTitle, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = s.offlineSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (downloadName != null && downloadPercent != null) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.downloadingAreaFmt.format(downloadName, downloadPercent), style = MaterialTheme.typography.labelMedium)
                    LinearProgressIndicator(
                        progress = { (downloadPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Button(
            onClick = {
                val regionTitle = "${s.currentAreaPrefix} (%.2f, %.2f)".format(currentCenter.latitude, currentCenter.longitude)
                onProgress(regionTitle, 0)
                offlineHelper.downloadRegion(
                    name = regionTitle,
                    center = currentCenter,
                    radiusDegrees = 0.04,
                    styleUrl = styleUrl,
                    onProgress = { pct -> onProgress(regionTitle, pct) },
                    onComplete = {
                        onProgress(null, null)
                        offlineHelper.listRegions { onRegionsUpdated(it) }
                        onShowMessage(s.offlineReadyFmt.format(regionTitle))
                    },
                    onError = { err ->
                        onProgress(null, null)
                        onShowMessage(s.offlineFailedFmt.format(err))
                    },
                )
            },
            enabled = downloadName == null,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("download_current_area_button"),
        ) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.downloadCurrentAreaBtn)
        }

        Text(s.popularCitiesTitle, style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NusantaraPresets.offlineCityPresets.forEach { (cityName, center, radius) ->
                OutlinedButton(
                    onClick = {
                        onProgress(cityName, 0)
                        offlineHelper.downloadRegion(
                            name = cityName,
                            center = center,
                            radiusDegrees = radius,
                            styleUrl = styleUrl,
                            onProgress = { pct -> onProgress(cityName, pct) },
                            onComplete = {
                                onProgress(null, null)
                                offlineHelper.listRegions { onRegionsUpdated(it) }
                                onFocusCity(center)
                                onShowMessage(s.cityDownloadedFmt.format(cityName))
                            },
                            onError = { err ->
                                onProgress(null, null)
                                onShowMessage(s.offlineFailedFmt.format(err))
                            },
                        )
                    },
                    enabled = downloadName == null,
                ) {
                    Text(cityName)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(s.savedRegionsTitle, style = MaterialTheme.typography.titleSmall)

        if (offlineRegions.isEmpty()) {
            Text(
                text = s.noOfflineRegions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            offlineRegions.forEach { region ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(region.name, style = MaterialTheme.typography.titleSmall)
                            Text(region.statusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                offlineHelper.deleteRegion(region.id) {
                                    offlineHelper.listRegions { onRegionsUpdated(it) }
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = s.deleteMapCdFmt.format(region.name))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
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
