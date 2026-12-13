package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flood
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GeoPoint
import com.example.data.HazardType
import com.example.data.NavThemePreference
import com.example.data.NusaPreferences
import com.example.data.RoadHazardDoc
import com.example.data.RoadScope
import com.example.data.firebase.GoogleSignInButton
import com.example.ui.UiState
import com.example.ui.i18n.LocalNusaStrings
import com.example.ui.theme.LocalNusaNavColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    displayName: String,
    currentUserId: String,
    currentLocation: GeoPoint,
    preferences: NusaPreferences,
    hazardsState: UiState<List<RoadHazardDoc>>,
    onReportHazard: (HazardType, String, String, RoadScope, Int, GeoPoint) -> Unit,
    onResolveHazard: (String) -> Unit,
    onJumpToHazard: (GeoPoint) -> Unit,
    onToggleVoiceGuidance: (Boolean) -> Unit,
    onToggleTilt3d: (Boolean) -> Unit,
    onSelectThemePreference: (NavThemePreference) -> Unit,
    onSignOut: () -> Unit,
    onAuthError: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current
    var showReportSheet by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Illustrated Banner
            Surface(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_nusanav_compass),
                        contentDescription = stringResource(R.string.cd_compass_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x4409141C), Color(0xDD09141C)),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                    ) {
                        Text(
                            text = s.communityBannerTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                        )
                        Text(
                            text = s.communityBannerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCE6F2),
                        )
                    }
                }
            }

            // Action CTA to report hazard
            Button(
                onClick = { showReportSheet = true },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = colors.alertCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("open_report_hazard_button"),
            ) {
                Icon(imageVector = Icons.Filled.AddAlert, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = s.reportHazardCta,
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            // Active Community Road Hazards Feed
            Text(
                text = s.activeHazardsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            when (hazardsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = hazardsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                is UiState.Success -> {
                    if (hazardsState.data.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.ecoAccent,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = s.noHazardsTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = s.noHazardsSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        hazardsState.data.forEach { hazard ->
                            HazardCard(
                                hazard = hazard,
                                isOwner = hazard.userId == currentUserId,
                                onViewOnMap = { onJumpToHazard(GeoPoint(hazard.latitude, hazard.longitude)) },
                                onResolve = { onResolveHazard(hazard.id) },
                            )
                        }
                    }
                }
            }

            // Navigation & Theme Preferences
            Text(
                text = s.quickNavDisplayTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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
                            Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null)
                            Column {
                                Text(s.voiceGuidanceTitle, style = MaterialTheme.typography.bodyMedium)
                                Text(s.voiceShortSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = preferences.voiceGuidanceEnabled,
                            onCheckedChange = onToggleVoiceGuidance,
                            modifier = Modifier.testTag("toggle_voice_guidance"),
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)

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
                            Icon(Icons.Outlined.Layers, contentDescription = null)
                            Column {
                                Text(s.tilt3dShortTitle, style = MaterialTheme.typography.bodyMedium)
                                Text(s.tilt3dShortSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = preferences.tilt3dEnabled,
                            onCheckedChange = onToggleTilt3d,
                            modifier = Modifier.testTag("toggle_tilt_3d"),
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Brightness4, contentDescription = null)
                        Text(s.darkNightDriveLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NavThemePreference.entries.forEach { pref ->
                            val selected = preferences.themePreference == pref
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectThemePreference(pref) }
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = s.themeShortLabel(pref),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Account Card & Optional Cloud Sync
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (currentUserId.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = s.cloudSyncedLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.signOutLabel)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = s.deviceModeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = s.deviceModeSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        GoogleSignInButton(
                            onAuthSuccess = {},
                            onAuthError = onAuthError,
                            label = s.signInTitle,
                        )
                    }
                }
            }
        }
    }

    if (showReportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReportSheet = false },
            sheetState = sheetState,
        ) {
            ReportHazardSheetContent(
                currentLocation = currentLocation,
                onSubmit = { type, title, desc, scope, sev ->
                    onReportHazard(type, title, desc, scope, sev, currentLocation)
                    showReportSheet = false
                },
            )
        }
    }
}

@Composable
private fun HazardCard(
    hazard: RoadHazardDoc,
    isOwner: Boolean,
    onViewOnMap: () -> Unit,
    onResolve: () -> Unit,
) {
    val s = LocalNusaStrings.current
    val typeEnum = HazardType.entries.firstOrNull { it.name == hazard.hazardType } ?: HazardType.MACET_PADAT
    val scopeEnum = RoadScope.entries.firstOrNull { it.name == hazard.roadScope } ?: RoadScope.SEMUA
    val icon = when (typeEnum) {
        HazardType.BANJIR_ROB -> Icons.Filled.Flood
        HazardType.HAJATAN_PASAR -> Icons.Filled.Storefront
        HazardType.JALAN_RUSAK -> Icons.Filled.ReportProblem
        HazardType.MACET_PADAT -> Icons.Filled.Traffic
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hazard.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = s.hazardByFmt.format(s.hazardLabel(typeEnum), s.roadScopeLabel(scopeEnum), hazard.reporterAlias),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = s.levelFmt.format(hazard.severity.toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (hazard.description.isNotBlank()) {
                Text(
                    text = hazard.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onViewOnMap) {
                    Text(s.viewOnMapBtn)
                }
                if (isOwner) {
                    TextButton(onClick = onResolve) {
                        Text(s.markResolvedBtn)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportHazardSheetContent(
    currentLocation: GeoPoint,
    onSubmit: (HazardType, String, String, RoadScope, Int) -> Unit,
) {
    val s = LocalNusaStrings.current
    var selectedType by remember { mutableStateOf(HazardType.BANJIR_ROB) }
    var selectedScope by remember { mutableStateOf(RoadScope.SEMUA) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var severity by remember { mutableIntStateOf(2) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = s.reportSheetTitle,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = s.reportCoordFmt.format(currentLocation.latitude, currentLocation.longitude),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HazardType.entries.take(2).forEach { t ->
                FilterChip(
                    selected = selectedType == t,
                    onClick = { selectedType = t },
                    label = { Text(s.hazardLabel(t)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HazardType.entries.drop(2).forEach { t ->
                FilterChip(
                    selected = selectedType == t,
                    onClick = { selectedType = t },
                    label = { Text(s.hazardLabel(t)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 100) title = it },
            label = { Text(s.hazardLocationLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hazard_title_input"),
        )

        OutlinedTextField(
            value = description,
            onValueChange = { if (it.length <= 300) description = it },
            label = { Text(s.hazardDescLabel) },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(s.vehicleImpactLabel, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoadScope.entries.forEach { scope ->
                FilterChip(
                    selected = selectedScope == scope,
                    onClick = { selectedScope = scope },
                    label = { Text(s.roadScopeLabel(scope).take(14)) },
                )
            }
        }

        Text(s.hazardSeverityFmt.format(severity), style = MaterialTheme.typography.labelMedium)
        Slider(
            value = severity.toFloat(),
            onValueChange = { severity = it.toInt().coerceIn(1, 3) },
            valueRange = 1f..3f,
            steps = 1,
        )

        Button(
            onClick = {
                val finalTitle = title.trim().ifBlank { s.hazardLabel(selectedType) }
                onSubmit(selectedType, finalTitle, description.trim(), selectedScope, severity)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("submit_hazard_button"),
        ) {
            Text(s.submitHazardBtn)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
