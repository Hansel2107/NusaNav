package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GeoPoint
import com.example.data.IndoorTarget
import com.example.data.NusantaraPresets
import com.example.data.SearchSuggestion
import com.example.data.remote.NusaNetworkRepository
import com.example.ui.i18n.LocalNusaStrings
import com.example.ui.theme.LocalNusaNavColors
import kotlin.math.roundToInt

@Composable
fun ArIndoorScreen(
    activeDestination: SearchSuggestion?,
    userLocation: GeoPoint?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalNusaNavColors.current
    val s = LocalNusaStrings.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    // Real hardware orientation sensor (Rotation Vector -> Azimuth & Pitch)
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var hasOrientationSensor by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        hasOrientationSensor = rotationSensor != null

        val listener = object : SensorEventListener {
            private val rotMatrix = FloatArray(9)
            private val orientation = FloatArray(3)
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    val az = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                    val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
                    azimuthDeg = az
                    pitchDeg = pitch
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensorManager != null && rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    var selectedTarget by remember { mutableStateOf(NusantaraPresets.indoorVenues.first()) }
    var useMapDestination by remember { mutableStateOf(false) }

    val targetBearing: Float
    val targetDistanceMeters: Int
    val targetTitle: String
    val targetSub: String

    if (useMapDestination && activeDestination != null) {
        val origin = userLocation ?: NusantaraPresets.defaultOrigin
        val destPt = GeoPoint(activeDestination.latitude, activeDestination.longitude)
        targetBearing = NusaNetworkRepository.bearingDegrees(origin, destPt)
        targetDistanceMeters = NusaNetworkRepository.haversineMeters(origin, destPt).roundToInt()
        targetTitle = activeDestination.title
        targetSub = s.mapDestLabel
    } else {
        targetBearing = selectedTarget.bearingDegrees
        targetDistanceMeters = selectedTarget.distanceMeters
        targetTitle = selectedTarget.name
        targetSub = "${selectedTarget.venueName} · ${selectedTarget.floor}"
    }

    // Signed angular delta (-180..+180) between phone heading and target bearing
    val deltaAngle = (((targetBearing - azimuthDeg) + 540f) % 360f) - 180f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF09141C)),
    ) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener(
                        {
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                )
                            }
                        },
                        ContextCompat.getMainExecutor(ctx),
                    )
                    previewView
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Clean dark studio fallback until camera permission is granted
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A1926), Color(0xFF102838), Color(0xFF09141C)),
                    ),
                )
                val step = 48.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = Color(0x1438BDF8),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f,
                    )
                    x += step
                }
            }
        }

        // Top AR Telemetry Header
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color(0xCC09141C),
                border = BorderStroke(1.dp, Color(0x4438BDF8)),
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
                            text = s.arTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = if (hasOrientationSensor) {
                                s.compassActiveFmt.format(azimuthDeg.roundToInt())
                            } else {
                                s.compassFallback
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9FB4C7),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.ecoAccent.copy(alpha = 0.22f),
                    ) {
                        Text(
                            text = s.targetBearingFmt.format(targetBearing.roundToInt()),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.ecoAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Indoor Target Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activeDestination != null) {
                    FilterChip(
                        selected = useMapDestination,
                        onClick = { useMapDestination = true },
                        label = { Text(s.mapDestChipFmt.format(activeDestination.title.take(16))) },
                    )
                }
                NusantaraPresets.indoorVenues.forEach { venue ->
                    val isSelected = !useMapDestination && selectedTarget.id == venue.id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            useMapDestination = false
                            selectedTarget = venue
                        },
                        label = { Text("${venue.name} (${venue.category})") },
                        modifier = Modifier.testTag("ar_target_${venue.id}"),
                    )
                }
            }
        }

        // Center Floating AR Waypoint Marker + Directional Arrow
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset {
                    val horizontalShift = (deltaAngle.coerceIn(-65f, 65f) * 2.2f).dp.roundToPx()
                    val verticalShift = (pitchDeg.coerceIn(-25f, 25f) * 1.4f).dp.roundToPx()
                    IntOffset(horizontalShift, verticalShift)
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color(0xD910202B),
                border = BorderStroke(2.dp, colors.ecoAccent),
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = targetTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = targetSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBAE6FD),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (targetDistanceMeters >= 1000) {
                            s.kmMoreFmt.format(targetDistanceMeters / 1000.0)
                        } else {
                            "$targetDistanceMeters ${s.meterUnit}"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ecoAccent,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color(0xBB09141C)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Navigation,
                    contentDescription = s.arArrowCd,
                    tint = colors.ecoAccent,
                    modifier = Modifier
                        .size(48.dp)
                        .rotate(deltaAngle),
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC09141C),
            ) {
                val turnHint = when {
                    deltaAngle in -15f..15f -> s.arStraightHint
                    deltaAngle > 15f -> s.arRightHintFmt.format(deltaAngle.roundToInt())
                    else -> s.arLeftHintFmt.format((-deltaAngle).roundToInt())
                }
                Text(
                    text = turnHint,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // Bottom Camera Permission CTA if not granted yet
        if (!hasCameraPermission) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = s.arEnableCamTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = s.arEnableCamBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_camera_ar_button"),
                    ) {
                        Icon(imageVector = Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.arGrantCamBtn)
                    }
                }
            }
        }
    }
}
