package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.GeoPoint
import com.example.data.ParkingDifficulty
import com.example.data.ParkingSpotDoc
import com.example.data.PoiItem
import com.example.data.PoiReviewDoc
import com.example.data.SavedPlaceDoc
import com.example.data.remote.NusaNetworkRepository
import com.example.ui.UiState
import com.example.ui.i18n.LocalNusaStrings
import com.example.ui.theme.LocalNusaNavColors

private val poiCategoryKeys = listOf(
    null,
    "SPBU",
    "Rumah Sakit",
    "Restoran",
    "Parkir",
    "Stasiun",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryScreen(
    currentLocation: GeoPoint,
    pois: List<PoiItem>,
    selectedCategory: String?,
    isFetchingPois: Boolean,
    inspectedPoi: PoiItem?,
    inspectedPoiReviews: UiState<List<PoiReviewDoc>>,
    parkingSpotsState: UiState<List<ParkingSpotDoc>>,
    savedPlacesState: UiState<List<SavedPlaceDoc>>,
    onRefreshPois: (String?) -> Unit,
    onInspectPoi: (PoiItem?) -> Unit,
    onSubmitPoiReview: (PoiItem, Int, String, ParkingDifficulty) -> Unit,
    onSaveParkingSpot: (String, String, String?, String?, GeoPoint) -> Unit,
    onDeleteParkingSpot: (String) -> Unit,
    onDeleteSavedPlace: (String) -> Unit,
    onRouteToPoint: (String, String, GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current
    var showSaveParkingSheet by remember { mutableStateOf(false) }

    val filteredPois = remember(pois, selectedCategory) {
        if (selectedCategory.isNullOrBlank()) {
            pois
        } else {
            pois.filter {
                it.category.contains(selectedCategory, ignoreCase = true) ||
                    it.name.contains(selectedCategory, ignoreCase = true)
            }.ifEmpty { pois }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.directoryTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = s.directorySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { onRefreshPois(selectedCategory) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_pois_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = s.refreshPoisCd,
                    )
                }
            }

            if (isFetchingPois) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Save Parking Spot CTA
            Button(
                onClick = { showSaveParkingSheet = true },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("open_save_parking_button"),
            ) {
                Icon(Icons.Filled.LocalParking, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.saveParkingCta)
            }

            // Saved Parking Spots Section
            Text(
                text = s.savedParkingTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            when (parkingSpotsState) {
                is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                is UiState.Error -> Text(
                    text = parkingSpotsState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                is UiState.Success -> {
                    if (parkingSpotsState.data.isEmpty()) {
                        EmptyHintCard(s.emptyParkingHint)
                    } else {
                        parkingSpotsState.data.forEach { spot ->
                            ParkingSpotCard(
                                spot = spot,
                                onRoute = {
                                    onRouteToPoint(
                                        "${s.catParking}: ${spot.title}",
                                        spot.floorLabel,
                                        GeoPoint(spot.latitude, spot.longitude),
                                    )
                                },
                                onDelete = { onDeleteParkingSpot(spot.id) },
                            )
                        }
                    }
                }
            }

            // Saved Favorite Places
            val savedPlaces = (savedPlacesState as? UiState.Success)?.data.orEmpty()
            if (savedPlaces.isNotEmpty()) {
                Text(
                    text = s.savedFavoritesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                savedPlaces.forEach { place ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(place.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = place.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                            IconButton(
                                onClick = {
                                    onRouteToPoint(
                                        place.name,
                                        place.address,
                                        GeoPoint(place.latitude, place.longitude),
                                    )
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.Directions, contentDescription = s.routeToCdFmt.format(place.name))
                            }
                            IconButton(
                                onClick = { onDeleteSavedPlace(place.id) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = s.deleteCdFmt.format(place.name))
                            }
                        }
                    }
                }
            }

            // POI Directory Category Filter Chips
            Text(
                text = s.nearbyFacilitiesTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                poiCategoryKeys.forEach { key ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { onRefreshPois(key) },
                        label = { Text(s.poiCategoryLabel(key)) },
                    )
                }
            }

            // POI Cards
            filteredPois.forEach { poi ->
                val distKm = NusaNetworkRepository.haversineMeters(
                    currentLocation,
                    GeoPoint(poi.latitude, poi.longitude),
                ) / 1000.0
                PoiDirectoryCard(
                    poi = poi,
                    distanceKm = distKm,
                    parkingColor = when (poi.parkingDifficulty) {
                        ParkingDifficulty.MUDAH -> colors.trafficSmooth
                        ParkingDifficulty.SEDANG -> colors.trafficModerate
                        ParkingDifficulty.PADAT -> colors.trafficHeavy
                    },
                    onInspect = { onInspectPoi(poi) },
                    onRoute = { onRouteToPoint(poi.name, poi.address, GeoPoint(poi.latitude, poi.longitude)) },
                    onCall = {
                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${poi.phone}"))
                        runCatching { context.startActivity(dial) }
                    },
                )
            }
        }
    }

    if (showSaveParkingSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSaveParkingSheet = false },
            sheetState = sheetState,
        ) {
            SaveParkingSheetContent(
                currentLocation = currentLocation,
                onSave = { title, floor, note, photoUri ->
                    onSaveParkingSpot(title, floor, note, photoUri, currentLocation)
                    showSaveParkingSheet = false
                },
            )
        }
    }

    if (inspectedPoi != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onInspectPoi(null) },
            sheetState = sheetState,
        ) {
            PoiDetailSheetContent(
                poi = inspectedPoi,
                reviewsState = inspectedPoiReviews,
                onRoute = {
                    onRouteToPoint(
                        inspectedPoi.name,
                        inspectedPoi.address,
                        GeoPoint(inspectedPoi.latitude, inspectedPoi.longitude),
                    )
                    onInspectPoi(null)
                },
                onSubmitReview = { rating, comment, parking ->
                    onSubmitPoiReview(inspectedPoi, rating, comment, parking)
                },
            )
        }
    }
}

@Composable
private fun EmptyHintCard(text: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun ParkingSpotCard(
    spot: ParkingSpotDoc,
    onRoute: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = LocalNusaStrings.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!spot.photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = spot.photoUri,
                        contentDescription = s.parkingPhotoCdFmt.format(spot.title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialTheme.shapes.small),
                    )
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.LocalParking,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(spot.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = spot.floorLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (!spot.note.isNullOrBlank()) {
                        Text(
                            text = spot.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDelete) {
                    Text(s.deleteBtn)
                }
                TextButton(onClick = onRoute) {
                    Text(s.routeToVehicleBtn)
                }
            }
        }
    }
}

@Composable
private fun PoiDirectoryCard(
    poi: PoiItem,
    distanceKm: Double,
    parkingColor: androidx.compose.ui.graphics.Color,
    onInspect: () -> Unit,
    onRoute: () -> Unit,
    onCall: () -> Unit,
) {
    val s = LocalNusaStrings.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onInspect)
            .testTag("poi_card_${poi.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = poi.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${poi.category} · ${"%.1f".format(distanceKm)} km",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = parkingColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = s.parkingBadgeFmt.format(s.parkingLabel(poi.parkingDifficulty)),
                        style = MaterialTheme.typography.labelSmall,
                        color = parkingColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = poi.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = poi.openingHours,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (poi.phone != "-") {
                    TextButton(onClick = onCall) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(poi.phone)
                    }
                }
                TextButton(onClick = onRoute) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.routeBtn)
                }
            }
        }
    }
}

@Composable
private fun SaveParkingSheetContent(
    currentLocation: GeoPoint,
    onSave: (String, String, String?, String?) -> Unit,
) {
    val context = LocalContext.current
    val s = LocalNusaStrings.current
    var title by remember { mutableStateOf("") }
    var floorLabel by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            selectedPhotoUri = uri
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(s.saveParkingTitle, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = s.gpsCoordFmt.format(currentLocation.latitude, currentLocation.longitude),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 100) title = it },
            label = { Text(s.areaNameLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("parking_title_input"),
        )

        OutlinedTextField(
            value = floorLabel,
            onValueChange = { if (it.length <= 60) floorLabel = it },
            label = { Text(s.floorPillarLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("parking_floor_input"),
        )

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 250) note = it },
            label = { Text(s.extraNoteLabel) },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pick_parking_photo_button"),
        ) {
            Icon(Icons.Filled.AddAPhoto, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (selectedPhotoUri == null) s.pickParkingPhotoBtn else s.changeParkingPhotoBtn)
        }

        if (selectedPhotoUri != null) {
            AsyncImage(
                model = selectedPhotoUri,
                contentDescription = s.previewParkingPhotoCd,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        }

        Button(
            onClick = {
                onSave(
                    title.trim().ifBlank { s.defaultParkingTitle },
                    floorLabel.trim().ifBlank { s.defaultParkingFloor },
                    note.trim().ifBlank { null },
                    selectedPhotoUri?.toString(),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("submit_parking_button"),
        ) {
            Text(s.saveParkingPointBtn)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PoiDetailSheetContent(
    poi: PoiItem,
    reviewsState: UiState<List<PoiReviewDoc>>,
    onRoute: () -> Unit,
    onSubmitReview: (Int, String, ParkingDifficulty) -> Unit,
) {
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var reportedParking by remember { mutableStateOf(poi.parkingDifficulty) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(poi.name, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = s.hoursPrefixFmt.format(poi.category, poi.openingHours),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(poi.address, style = MaterialTheme.typography.bodySmall)
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = s.parkingPredictionFmt.format(s.parkingLabel(poi.parkingDifficulty)),
                    style = MaterialTheme.typography.titleSmall,
                    color = when (poi.parkingDifficulty) {
                        ParkingDifficulty.MUDAH -> colors.trafficSmooth
                        ParkingDifficulty.SEDANG -> colors.trafficModerate
                        ParkingDifficulty.PADAT -> colors.trafficHeavy
                    },
                )
                Text(
                    text = poi.parkingNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Button(
            onClick = onRoute,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Icon(Icons.Filled.Directions, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.navigateHereBtn)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(s.leaveReviewTitle, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..5).forEach { star ->
                IconButton(
                    onClick = { rating = star },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = s.starCdFmt.format(star),
                        tint = if (star <= rating) colors.compassGold else MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ParkingDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = reportedParking == diff,
                    onClick = { reportedParking = diff },
                    label = { Text(s.parkingLabel(diff)) },
                )
            }
        }

        OutlinedTextField(
            value = comment,
            onValueChange = { if (it.length <= 400) comment = it },
            label = { Text(s.reviewInputLabel) },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
            onClick = {
                if (comment.isNotBlank()) {
                    onSubmitReview(rating, comment.trim(), reportedParking)
                    comment = ""
                }
            },
            enabled = comment.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(s.submitReviewBtn)
        }

        Text(s.userReviewsTitle, style = MaterialTheme.typography.titleSmall)
        when (reviewsState) {
            is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
            is UiState.Error -> Text(reviewsState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            is UiState.Success -> {
                if (reviewsState.data.isEmpty()) {
                    Text(
                        text = s.noReviewsYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    reviewsState.data.forEach { rev ->
                        val revDiff = ParkingDifficulty.entries.firstOrNull { it.name == rev.parkingDifficulty }
                        val diffLabel = revDiff?.let { s.parkingLabel(it) } ?: rev.parkingDifficulty
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(rev.authorAlias, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = s.reviewMetaFmt.format(rev.rating.toInt(), diffLabel),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.compassGold,
                                    )
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
