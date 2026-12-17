package com.example

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.GeoPoint
import com.example.data.NusaPreferences
import com.example.data.firebase.NusaFirestoreRepository
import com.example.data.firebase.signOut
import com.example.data.local.LocalPoiRepository
import com.example.data.local.NusaPreferencesRepository
import com.example.data.local.NusaRoomDatabase
import com.example.data.remote.NusaNetworkRepository
import com.example.ui.NusaNavViewModel
import com.example.ui.components.OfflineMapHelper
import com.example.ui.i18n.LocalNusaStrings
import com.example.ui.i18n.nusaStringsFor
import com.example.ui.i18n.resolveEffectiveLanguage
import com.example.ui.screens.ArIndoorScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DeveloperInfoScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.MapExplorerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NusaNavTheme
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale

object NusaRoutes {
    const val PETA = "peta"
    const val DIREKTORI = "direktori"
    const val AR_INDOOR = "ar_indoor"
    const val KOMUNITAS = "komunitas"
    const val PENGATURAN = "pengaturan"
    const val INFO_DEVELOPER = "info_developer"
}

private data class NusaNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            if (com.google.firebase.FirebaseApp.getApps(applicationContext).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(applicationContext)
            }
        }
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { NusaPreferencesRepository(context) }
            val topLevelPrefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = NusaPreferences())
            val firebaseAuth = remember {
                runCatching { Firebase.auth }.getOrNull()
            }
            val currentUser by remember(firebaseAuth) {
                firebaseAuth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null)
            }.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

            val effectiveLang = resolveEffectiveLanguage(topLevelPrefs.language)
            val nusaStrings = remember(effectiveLang) { nusaStringsFor(effectiveLang) }
            val layoutDirection = if (effectiveLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(
                LocalNusaStrings provides nusaStrings,
                LocalLayoutDirection provides layoutDirection,
            ) {
                NusaNavTheme(themePreference = topLevelPrefs.themePreference) {
                    val uid = currentUser?.uid.orEmpty()
                    val displayName = currentUser?.displayName
                        ?: currentUser?.email
                        ?: nusaStrings.defaultUserName
                    androidx.compose.runtime.key(uid.ifBlank { "guest" }) {
                        NusaNavRoot(
                            uid = uid,
                            displayName = displayName,
                            prefsRepo = prefsRepo,
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun NusaNavRoot(
    uid: String,
    displayName: String,
    prefsRepo: NusaPreferencesRepository,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: NusaNavViewModel = viewModel(
        key = uid.ifBlank { "guest" },
        factory = viewModelFactory {
            initializer {
                val roomDb = NusaRoomDatabase.getInstance(appContext)
                val firestoreRepo = if (uid.isNotBlank()) {
                    runCatching {
                        val databaseId = appContext.getString(R.string.firestore_database_id)
                        NusaFirestoreRepository(FirebaseFirestore.getInstance(databaseId))
                    }.getOrNull()
                } else {
                    null
                }
                NusaNavViewModel(
                    firestoreRepo = firestoreRepo,
                    networkRepo = NusaNetworkRepository(appContext),
                    localPoiRepo = LocalPoiRepository(roomDb.cachedPoiDao(), roomDb.localUserStoreDao()),
                    prefsRepo = prefsRepo,
                    currentUserId = uid,
                    userDisplayName = displayName,
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val pois by viewModel.pois.collectAsStateWithLifecycle()
    val hazardsState by viewModel.hazardsState.collectAsStateWithLifecycle()
    val parkingSpotsState by viewModel.parkingSpotsState.collectAsStateWithLifecycle()
    val savedPlacesState by viewModel.savedPlacesState.collectAsStateWithLifecycle()
    val inspectedPoiReviews by viewModel.inspectedPoiReviews.collectAsStateWithLifecycle()

    val offlineHelper = remember(appContext) { OfflineMapHelper(appContext) }
    val fusedLocationClient = remember(appContext) {
        LocationServices.getFusedLocationProviderClient(appContext)
    }

    // Keep screen awake during active Turn-by-Turn navigation if setting enabled
    val shouldKeepAwake = uiState.isNavigating && preferences.keepScreenOnEnabled
    DisposableEffect(view, shouldKeepAwake) {
        view.keepScreenOn = shouldKeepAwake
        onDispose { view.keepScreenOn = false }
    }

    // Multi-language Voice Guidance via Android TextToSpeech
    val effectiveLang = resolveEffectiveLanguage(preferences.language)
    val strings = LocalNusaStrings.current
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    DisposableEffect(appContext) {
        var isTtsDisposed = false
        var engine: TextToSpeech? = null
        engine = runCatching {
            TextToSpeech(appContext) { status ->
                if (!isTtsDisposed && status == TextToSpeech.SUCCESS) {
                    runCatching {
                        val targetLocale = Locale.forLanguageTag(effectiveLang.bcp47Tag)
                        val res = engine?.setLanguage(targetLocale)
                        val supported = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                        if (!supported) {
                            engine?.language = Locale.getDefault()
                        }
                        ttsReady = true
                    }
                }
            }
        }.getOrNull()
        ttsEngine = engine
        onDispose {
            isTtsDisposed = true
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
            ttsEngine = null
            ttsReady = false
        }
    }

    LaunchedEffect(ttsEngine, ttsReady, effectiveLang) {
        val engine = ttsEngine ?: return@LaunchedEffect
        if (ttsReady) {
            runCatching {
                val res = engine.setLanguage(Locale.forLanguageTag(effectiveLang.bcp47Tag))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.language = Locale.getDefault()
                }
            }
        }
    }

    LaunchedEffect(uiState.voiceNonce) {
        if (uiState.voiceNonce > 0 && preferences.voiceGuidanceEnabled && ttsReady && uiState.voiceText.isNotBlank()) {
            runCatching {
                ttsEngine?.speak(uiState.voiceText, TextToSpeech.QUEUE_FLUSH, null, "nusanav_tts_${uiState.voiceNonce}")
            }
        }
    }

    // Live GPS Location Updates via FusedLocationProviderClient
    DisposableEffect(uiState.hasLocationPermission, fusedLocationClient) {
        if (!uiState.hasLocationPermission) {
            onDispose {}
        } else {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
                .setMinUpdateDistanceMeters(8f)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    viewModel.onGpsLocationUpdated(
                        location = GeoPoint(loc.latitude, loc.longitude),
                        speedMps = if (loc.hasSpeed()) loc.speed else null,
                        bearingDeg = if (loc.hasBearing()) loc.bearing else null,
                    )
                }
            }
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        viewModel.onGpsLocationUpdated(
                            location = GeoPoint(loc.latitude, loc.longitude),
                            centerCamera = true,
                            speedMps = if (loc.hasSpeed()) loc.speed else null,
                            bearingDeg = if (loc.hasBearing()) loc.bearing else null,
                        )
                    }
                }
                fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
            onDispose {
                runCatching { fusedLocationClient.removeLocationUpdates(callback) }
            }
        }
    }

    // Status Snackbar
    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val destinations = listOf(
        NusaNavDestination(
            route = NusaRoutes.PETA,
            label = strings.navMap,
            selectedIcon = Icons.Filled.Explore,
            unselectedIcon = Icons.Outlined.Explore,
        ),
        NusaNavDestination(
            route = NusaRoutes.DIREKTORI,
            label = strings.navDirectory,
            selectedIcon = Icons.Filled.Place,
            unselectedIcon = Icons.Outlined.Place,
        ),
        NusaNavDestination(
            route = NusaRoutes.AR_INDOOR,
            label = strings.navAr,
            selectedIcon = Icons.Filled.ViewInAr,
            unselectedIcon = Icons.Outlined.ViewInAr,
        ),
        NusaNavDestination(
            route = NusaRoutes.KOMUNITAS,
            label = strings.navCommunity,
            selectedIcon = Icons.Filled.Groups,
            unselectedIcon = Icons.Outlined.Groups,
        ),
        NusaNavDestination(
            route = NusaRoutes.PENGATURAN,
            label = strings.navSettings,
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
        ),
    )

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                val isSubScreen = currentDestination?.route == NusaRoutes.INFO_DEVELOPER
                if (!useNavRail && !isSubScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        destinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                ),
                                modifier = Modifier.testTag("nav_bar_${item.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        destinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                ),
                                modifier = Modifier.testTag("nav_rail_${item.route}"),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = NusaRoutes.PETA,
                    ) {
                        composable(NusaRoutes.PETA) {
                            MapExplorerScreen(
                                uiState = uiState,
                                preferences = preferences,
                                searchHistory = searchHistory,
                                hazardsState = hazardsState,
                                offlineHelper = offlineHelper,
                                onSearchQueryChange = viewModel::onSearchQueryChanged,
                                onSubmitSearch = viewModel::submitSearch,
                                onClearSearch = viewModel::clearSearch,
                                onClearSearchHistory = viewModel::clearSearchHistory,
                                onSelectSuggestion = viewModel::onSelectSearchSuggestion,
                                onSelectSearchPin = viewModel::selectPinFromMapOrList,
                                onSearchCategory = viewModel::searchCategoryOnMap,
                                onSearchThisArea = viewModel::searchInCurrentArea,
                                onMapCenterChanged = viewModel::onMapCenterMoved,
                                onUserGestureMove = viewModel::onUserPannedMap,
                                onRecenterNavCamera = viewModel::recenterNavigationCamera,
                                onMapLongClick = viewModel::onMapLongClick,
                                onDismissReversePin = viewModel::dismissReversePin,
                                onRouteToPoint = { name, sub, pt ->
                                    viewModel.routeToPoint(name, sub, pt)
                                },
                                onSaveFavoritePlace = viewModel::saveFavoritePlace,
                                onSelectRouteIndex = viewModel::selectRouteIndex,
                                onStartNavigation = viewModel::startTurnByTurnNavigation,
                                onStopNavigation = viewModel::stopTurnByTurnNavigation,
                                onAdvanceStepPreview = viewModel::advanceStepPreview,
                                onClearRoute = viewModel::clearRoute,
                                onSetVehicleMode = viewModel::setVehicleMode,
                                onSetRoadWidthFilter = viewModel::setRoadWidthFilter,
                                onSetEcoRouting = viewModel::setEcoRoutingEnabled,
                                onSetVisualMode = viewModel::setMapVisualMode,
                                onSetTilt3d = viewModel::setTilt3dEnabled,
                                onSetTrafficOverlay = viewModel::setTrafficOverlay,
                                onSetVoiceGuidance = viewModel::setVoiceGuidanceEnabled,
                                onLocationPermissionResult = viewModel::setLocationPermission,
                                onCenterOnUserLocation = {
                                    val known = uiState.userGpsLocation
                                    if (known != null) {
                                        viewModel.recenterNavigationCamera()
                                    } else if (uiState.hasLocationPermission) {
                                        try {
                                            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                                if (loc != null) {
                                                    viewModel.onGpsLocationUpdated(
                                                        location = GeoPoint(loc.latitude, loc.longitude),
                                                        centerCamera = true,
                                                        speedMps = if (loc.hasSpeed()) loc.speed else null,
                                                        bearingDeg = if (loc.hasBearing()) loc.bearing else null,
                                                    )
                                                } else {
                                                    viewModel.setStatusMessage(strings.searchingGpsMsg)
                                                }
                                            }
                                        } catch (_: SecurityException) {
                                            viewModel.setStatusMessage(strings.searchingGpsMsg)
                                        } catch (_: Exception) {
                                            viewModel.setStatusMessage(strings.searchingGpsMsg)
                                        }
                                    }
                                },
                                onQuickReportHazard = viewModel::reportHazard,
                                onQuickTrafficReport = viewModel::reportQuickTrafficIncident,
                                onUpdateOfflineRegions = viewModel::updateOfflineRegions,
                                onUpdateOfflineProgress = viewModel::updateOfflineProgress,
                                onFocusCamera = viewModel::focusCameraOn,
                                onShowMessage = viewModel::setStatusMessage,
                                onOpenSettings = { navigateTo(NusaRoutes.PENGATURAN) },
                            )
                        }

                        composable(NusaRoutes.DIREKTORI) {
                            DirectoryScreen(
                                currentLocation = uiState.userGpsLocation ?: uiState.mapCenter,
                                pois = pois,
                                selectedCategory = uiState.selectedPoiCategory,
                                isFetchingPois = uiState.isFetchingPois,
                                inspectedPoi = uiState.inspectedPoi,
                                inspectedPoiReviews = inspectedPoiReviews,
                                parkingSpotsState = parkingSpotsState,
                                savedPlacesState = savedPlacesState,
                                onRefreshPois = viewModel::refreshNearbyPois,
                                onInspectPoi = viewModel::inspectPoi,
                                onSubmitPoiReview = viewModel::submitPoiReview,
                                onSaveParkingSpot = viewModel::saveParkingSpot,
                                onDeleteParkingSpot = viewModel::deleteParkingSpot,
                                onDeleteSavedPlace = viewModel::deleteSavedPlace,
                                onRouteToPoint = { name, sub, pt ->
                                    viewModel.routeToPoint(name, sub, pt)
                                    viewModel.focusCameraOn(pt, zoom = 15.0)
                                    navigateTo(NusaRoutes.PETA)
                                },
                            )
                        }

                        composable(NusaRoutes.AR_INDOOR) {
                            ArIndoorScreen(
                                activeDestination = uiState.destination,
                                userLocation = uiState.userGpsLocation ?: uiState.mapCenter,
                            )
                        }

                        composable(NusaRoutes.KOMUNITAS) {
                            CommunityScreen(
                                displayName = uiState.displayName,
                                currentUserId = uid,
                                currentLocation = uiState.userGpsLocation ?: uiState.mapCenter,
                                preferences = preferences,
                                hazardsState = hazardsState,
                                onReportHazard = viewModel::reportHazard,
                                onResolveHazard = viewModel::resolveHazard,
                                onJumpToHazard = { pt ->
                                    viewModel.focusCameraOn(pt, zoom = 16.0)
                                    navigateTo(NusaRoutes.PETA)
                                },
                                onToggleVoiceGuidance = viewModel::setVoiceGuidanceEnabled,
                                onToggleTilt3d = viewModel::setTilt3dEnabled,
                                onSelectThemePreference = viewModel::setThemePreference,
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onAuthError = viewModel::setStatusMessage,
                            )
                        }

                        composable(NusaRoutes.PENGATURAN) {
                            SettingsScreen(
                                preferences = preferences,
                                offlineRegionCount = uiState.offlineRegions.size,
                                onSelectLanguage = viewModel::setAppLanguage,
                                onSelectThemePreference = viewModel::setThemePreference,
                                onSelectMapVisualMode = viewModel::setMapVisualMode,
                                onToggleTilt3d = viewModel::setTilt3dEnabled,
                                onToggleNorthUpLock = viewModel::setNorthUpLockEnabled,
                                onToggleKeepScreenOn = viewModel::setKeepScreenOnEnabled,
                                onToggleTrafficOverlay = viewModel::setTrafficOverlay,
                                onSelectVehicleMode = viewModel::setVehicleMode,
                                onSelectRoadWidthFilter = viewModel::setRoadWidthFilter,
                                onToggleEcoRouting = viewModel::setEcoRoutingEnabled,
                                onToggleAvoidTolls = viewModel::setAvoidTolls,
                                onToggleAvoidFerries = viewModel::setAvoidFerries,
                                onToggleAutoReroute = viewModel::setAutoRerouteEnabled,
                                onToggleVoiceGuidance = viewModel::setVoiceGuidanceEnabled,
                                onToggleHazardAlerts = viewModel::setHazardAlertsEnabled,
                                onToggleShowSpeedometer = viewModel::setShowSpeedometer,
                                onSelectDistanceUnit = viewModel::setDistanceUnit,
                                onOpenMapOfflineTab = { navigateTo(NusaRoutes.PETA) },
                                onResetDefaults = viewModel::resetAllPreferences,
                                onOpenDeveloperInfo = { navController.navigate(NusaRoutes.INFO_DEVELOPER) },
                            )
                        }

                        composable(NusaRoutes.INFO_DEVELOPER) {
                            DeveloperInfoScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
