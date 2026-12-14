package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CarCrash
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GeoPoint
import com.example.data.HazardType
import com.example.data.MapVisualMode
import com.example.data.NusaPreferences
import com.example.data.NusantaraPresets
import com.example.data.OfflineRegionSummary
import com.example.data.RoadScope
import com.example.ui.components.OfflineMapHelper
import com.example.ui.i18n.LocalNusaStrings

internal data class WazeQuickReportOption(
    val type: HazardType,
    val color: Color,
    val icon: ImageVector,
)

internal val wazeQuickReportOptions = listOf(
    WazeQuickReportOption(HazardType.MACET_PADAT, Color(0xFFEF4444), Icons.Filled.Traffic),
    WazeQuickReportOption(HazardType.KECELAKAAN, Color(0xFFF97316), Icons.Filled.CarCrash),
    WazeQuickReportOption(HazardType.JALAN_RUSAK, Color(0xFFEAB308), Icons.Filled.WarningAmber),
    WazeQuickReportOption(HazardType.BANJIR_ROB, Color(0xFF3B82F6), Icons.Filled.WaterDrop),
    WazeQuickReportOption(HazardType.PENUTUPAN_RAZIA, Color(0xFFA855F7), Icons.Filled.LocalPolice),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapLayersModalSheet(
    preferences: NusaPreferences,
    onSetVisualMode: (MapVisualMode) -> Unit,
    onSetTilt3d: (Boolean) -> Unit,
    onSetTrafficOverlay: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalNusaStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WazeQuickReportSheet(
    targetPoint: GeoPoint,
    onSubmitType: (HazardType) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalNusaStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(s.quickReportSheetTitle, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "%.5f, %.5f".format(targetPoint.latitude, targetPoint.longitude),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            wazeQuickReportOptions.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { opt ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = opt.color.copy(alpha = 0.14f),
                            border = BorderStroke(1.5.dp, opt.color),
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.large)
                                .clickable {
                                    onSubmitType(opt.type)
                                    onDismiss()
                                }
                                .minimumInteractiveComponentSize()
                                .testTag("waze_quick_report_${opt.type.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = opt.color,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = opt.icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = s.hazardLabel(opt.type),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomPinHazardModalSheet(
    point: GeoPoint,
    onSubmit: (HazardType, String, String, RoadScope, Int, GeoPoint) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalNusaStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                    onSubmit(
                        selectedType,
                        title.trim().ifBlank { s.hazardLabel(selectedType) },
                        s.quickHazardMapSource,
                        RoadScope.SEMUA,
                        2,
                        point,
                    )
                    onDismiss()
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

@Composable
internal fun OfflineMapsSheetContent(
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
