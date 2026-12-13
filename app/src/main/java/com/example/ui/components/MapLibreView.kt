package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GeoPoint
import com.example.data.MapVisualMode
import com.example.data.RoadHazardDoc
import com.example.data.RouteOption
import com.example.data.TrafficLevel
import com.example.data.VehicleMode
import com.example.ui.MapCameraCommand
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

object NusaMapStyles {
    const val VECTOR_LIBERTY = "https://tiles.openfreemap.org/styles/liberty"
    const val VECTOR_DARK = "https://tiles.openfreemap.org/styles/dark"

    private val SATELLITE_JSON = """
        {
          "version": 8,
          "name": "NusaNav Satellite",
          "sources": {
            "esri-sat": {
              "type": "raster",
              "tiles": ["https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"],
              "tileSize": 256,
              "maxzoom": 18
            }
          },
          "layers": [
            {
              "id": "esri-sat-layer",
              "type": "raster",
              "source": "esri-sat"
            }
          ]
        }
    """.trimIndent()

    private val TERRAIN_JSON = """
        {
          "version": 8,
          "name": "NusaNav Terrain",
          "sources": {
            "opentopo": {
              "type": "raster",
              "tiles": ["https://tile.opentopomap.org/{z}/{x}/{y}.png"],
              "tileSize": 256,
              "maxzoom": 17
            }
          },
          "layers": [
            {
              "id": "opentopo-layer",
              "type": "raster",
              "source": "opentopo"
            }
          ]
        }
    """.trimIndent()

    fun applyStyle(map: MapLibreMap, mode: MapVisualMode, autoDark: Boolean, onReady: (Style) -> Unit) {
        val builder = when {
            mode == MapVisualMode.SATELLITE -> Style.Builder().fromJson(SATELLITE_JSON)
            mode == MapVisualMode.TERRAIN -> Style.Builder().fromJson(TERRAIN_JSON)
            mode == MapVisualMode.DARK || (mode == MapVisualMode.VECTOR && autoDark) ->
                Style.Builder().fromUri(VECTOR_DARK)
            else -> Style.Builder().fromUri(VECTOR_LIBERTY)
        }
        map.setStyle(builder) { style ->
            ensureOverlayLayers(style)
            onReady(style)
        }
    }

    fun styleUriForOffline(mode: MapVisualMode, autoDark: Boolean): String {
        return if (mode == MapVisualMode.DARK || autoDark) VECTOR_DARK else VECTOR_LIBERTY
    }

    private fun ensureOverlayLayers(style: Style) {
        if (style.getSource("nusanav-route-source") == null) {
            style.addSource(GeoJsonSource("nusanav-route-source", FeatureCollection.fromFeatures(emptyList())))
            style.addLayer(
                LineLayer("nusanav-route-casing", "nusanav-route-source").withProperties(
                    PropertyFactory.lineColor("#0A2540"),
                    PropertyFactory.lineWidth(9f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                ),
            )
            style.addLayer(
                LineLayer("nusanav-route-layer", "nusanav-route-source").withProperties(
                    PropertyFactory.lineColor("#38BDF8"),
                    PropertyFactory.lineWidth(5.5f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                ),
            )
        }

        if (style.getSource("nusanav-hazards-source") == null) {
            style.addSource(GeoJsonSource("nusanav-hazards-source", FeatureCollection.fromFeatures(emptyList())))
            style.addLayer(
                CircleLayer("nusanav-hazards-layer", "nusanav-hazards-source").withProperties(
                    PropertyFactory.circleRadius(9f),
                    PropertyFactory.circleColor("#EF4444"),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(2.5f),
                ),
            )
        }

        if (style.getSource("nusanav-dest-source") == null) {
            style.addSource(GeoJsonSource("nusanav-dest-source", FeatureCollection.fromFeatures(emptyList())))
            style.addLayer(
                CircleLayer("nusanav-dest-layer", "nusanav-dest-source").withProperties(
                    PropertyFactory.circleRadius(10f),
                    PropertyFactory.circleColor("#F59E0B"),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(3f),
                ),
            )
        }

        if (style.getImage("nusanav-puck-car") == null) {
            style.addImage("nusanav-puck-car", createCarNavBitmap())
        }
        if (style.getImage("nusanav-puck-arrow") == null) {
            style.addImage("nusanav-puck-arrow", createArrowNavBitmap())
        }
        if (style.getImage("nusanav-puck-idle") == null) {
            style.addImage("nusanav-puck-idle", createIdleHeadingBitmap())
        }

        if (style.getSource("nusanav-user-source") == null) {
            style.addSource(GeoJsonSource("nusanav-user-source", FeatureCollection.fromFeatures(emptyList())))
            style.addLayer(
                CircleLayer("nusanav-user-halo", "nusanav-user-source").withProperties(
                    PropertyFactory.circleRadius(18f),
                    PropertyFactory.circleColor("#38BDF8"),
                    PropertyFactory.circleOpacity(0.24f),
                ),
            )
            style.addLayer(
                SymbolLayer("nusanav-user-puck", "nusanav-user-source").withProperties(
                    PropertyFactory.iconImage("nusanav-puck-idle"),
                    PropertyFactory.iconSize(0.75f),
                    PropertyFactory.iconRotate(0f),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                    PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                ),
            )
        }
    }

    private fun createCarNavBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        // Forward heading beam pointing North (0 deg)
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - 10f, cx, 4f,
                intArrayOf(0x6638BDF8.toInt(), 0x0038BDF8),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        val beamPath = Path().apply {
            moveTo(cx, cy - 6f)
            lineTo(cx - 26f, 6f)
            lineTo(cx + 26f, 6f)
            close()
        }
        canvas.drawPath(beamPath, beamPaint)

        // Subtle shadow & crisp white navigation disc
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33000000
        }
        canvas.drawCircle(cx, cy + 3f, 34f, shadowPaint)

        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
        }
        canvas.drawCircle(cx, cy, 33f, discPaint)

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            color = 0xFF0284C7.toInt()
        }
        canvas.drawCircle(cx, cy, 31f, rimPaint)

        // Top-down car + directional nose silhouette pointing UP (0 deg)
        val bodyPath = Path().apply {
            moveTo(cx, cy - 23f) // nose tip
            lineTo(cx + 12f, cy - 11f)
            lineTo(cx + 13f, cy + 16f)
            quadTo(cx + 13f, cy + 21f, cx + 8f, cy + 21f)
            lineTo(cx - 8f, cy + 21f)
            quadTo(cx - 13f, cy + 21f, cx - 13f, cy + 16f)
            lineTo(cx - 12f, cy - 11f)
            close()
        }
        val carPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0284C7.toInt()
        }
        canvas.drawPath(bodyPath, carPaint)

        // Windshield
        val glassPath = Path().apply {
            moveTo(cx, cy - 15f)
            lineTo(cx + 8.5f, cy - 6f)
            lineTo(cx + 7.5f, cy + 2f)
            lineTo(cx - 7.5f, cy + 2f)
            lineTo(cx - 8.5f, cy - 6f)
            close()
        }
        val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
        }
        canvas.drawPath(glassPath, glassPaint)

        // Bright roof highlight
        val roofPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF38BDF8.toInt()
        }
        canvas.drawRoundRect(cx - 6.5f, cy + 3f, cx + 6.5f, cy + 15f, 3f, 3f, roofPaint)
        return bmp
    }

    private fun createArrowNavBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        // Forward heading beam pointing North (0 deg)
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - 10f, cx, 4f,
                intArrayOf(0x6610B981.toInt(), 0x0010B981),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        val beamPath = Path().apply {
            moveTo(cx, cy - 6f)
            lineTo(cx - 26f, 6f)
            lineTo(cx + 26f, 6f)
            close()
        }
        canvas.drawPath(beamPath, beamPaint)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
        canvas.drawCircle(cx, cy + 3f, 33f, shadowPaint)

        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawCircle(cx, cy, 32f, discPaint)

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            color = 0xFF0F766E.toInt()
        }
        canvas.drawCircle(cx, cy, 30f, rimPaint)

        // Google Maps style chevron navigation arrow pointing UP (0 deg)
        val leftWing = Path().apply {
            moveTo(cx, cy - 21f)
            lineTo(cx - 17f, cy + 16f)
            lineTo(cx, cy + 8f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(cx, cy - 21f)
            lineTo(cx + 17f, cy + 16f)
            lineTo(cx, cy + 8f)
            close()
        }
        canvas.drawPath(leftWing, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0284C7.toInt() })
        canvas.drawPath(rightWing, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0EA5E9.toInt() })
        return bmp
    }

    private fun createIdleHeadingBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        // Subtle heading cone
        val conePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy, cx, 10f,
                intArrayOf(0x770EA5E9, 0x000EA5E9),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        val conePath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx - 24f, 12f)
            lineTo(cx + 24f, 12f)
            close()
        }
        canvas.drawPath(conePath, conePaint)

        // White border + vivid blue GPS dot
        canvas.drawCircle(cx, cy, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        canvas.drawCircle(cx, cy, 15f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0284C7.toInt() })
        return bmp
    }
}

@Composable
fun NusaMapView(
    initialCenter: GeoPoint,
    visualMode: MapVisualMode,
    autoDark: Boolean,
    tilt3dEnabled: Boolean,
    northUpLockEnabled: Boolean,
    showTrafficOverlay: Boolean,
    activeRoute: RouteOption?,
    hazards: List<RoadHazardDoc>,
    userLocation: GeoPoint?,
    userBearing: Float = 0f,
    isNavigating: Boolean = false,
    userSpeedKmh: Float? = null,
    vehicleMode: VehicleMode = VehicleMode.MOBIL,
    destinationPin: GeoPoint?,
    cameraCommand: MapCameraCommand?,
    resetNorthNonce: Int = 0,
    onBearingChanged: (Float) -> Unit = {},
    onCenterChanged: (GeoPoint) -> Unit,
    onUserGestureMove: () -> Unit = {},
    onMapLongClick: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestLongClick by rememberUpdatedState(onMapLongClick)
    val latestCenterChanged by rememberUpdatedState(onCenterChanged)
    val latestBearingChanged by rememberUpdatedState(onBearingChanged)
    val latestUserGestureMove by rememberUpdatedState(onUserGestureMove)

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var currentStyle by remember { mutableStateOf<Style?>(null) }

    val androidMapView = rememberMapViewWithLifecycle(lifecycleOwner) { view ->
        view.getMapAsync { map ->
            mapLibreMap = map
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(initialCenter.latitude, initialCenter.longitude))
                .zoom(13.2)
                .tilt(if (tilt3dEnabled) 42.0 else 0.0)
                .build()

            map.uiSettings.apply {
                isCompassEnabled = false
                isRotateGesturesEnabled = !northUpLockEnabled
                isTiltGesturesEnabled = true
                isZoomGesturesEnabled = true
                isScrollGesturesEnabled = true
            }

            map.addOnMapLongClickListener { latLng ->
                latestLongClick(GeoPoint(latLng.latitude, latLng.longitude))
                true
            }

            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    latestUserGestureMove()
                }
            }

            map.addOnCameraMoveListener {
                latestBearingChanged(map.cameraPosition.bearing.toFloat())
            }

            map.addOnCameraIdleListener {
                latestBearingChanged(map.cameraPosition.bearing.toFloat())
                val target = map.cameraPosition.target
                if (target != null) {
                    latestCenterChanged(GeoPoint(target.latitude, target.longitude))
                }
            }

            NusaMapStyles.applyStyle(map, visualMode, autoDark) { style ->
                currentStyle = style
            }
        }
    }

    // Update map visual style when visualMode or autoDark changes
    LaunchedEffect(mapLibreMap, visualMode, autoDark) {
        val map = mapLibreMap ?: return@LaunchedEffect
        NusaMapStyles.applyStyle(map, visualMode, autoDark) { style ->
            currentStyle = style
        }
    }

    // Update 3D tilt when toggled
    LaunchedEffect(mapLibreMap, tilt3dEnabled) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val current = map.cameraPosition
        val updated = CameraPosition.Builder(current)
            .tilt(if (tilt3dEnabled) 45.0 else 0.0)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 450)
    }

    // Update North-Up lock when toggled
    LaunchedEffect(mapLibreMap, northUpLockEnabled) {
        val map = mapLibreMap ?: return@LaunchedEffect
        map.uiSettings.isRotateGesturesEnabled = !northUpLockEnabled
        if (northUpLockEnabled) {
            val updated = CameraPosition.Builder(map.cameraPosition)
                .bearing(0.0)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 350)
        }
    }

    // Reset bearing to North (0°) when user taps middle-right North compass button
    LaunchedEffect(mapLibreMap, resetNorthNonce) {
        if (resetNorthNonce <= 0) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val updated = CameraPosition.Builder(map.cameraPosition)
            .bearing(0.0)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 400)
    }

    // Execute explicit camera jump / heading-follow commands
    LaunchedEffect(mapLibreMap, cameraCommand?.nonce) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val cmd = cameraCommand ?: return@LaunchedEffect
        val targetTilt = cmd.tilt ?: if (tilt3dEnabled) 45.0 else 0.0
        val targetBearing = when {
            northUpLockEnabled -> 0.0
            cmd.bearing != null -> cmd.bearing
            else -> map.cameraPosition.bearing
        }
        val pos = CameraPosition.Builder()
            .target(LatLng(cmd.target.latitude, cmd.target.longitude))
            .zoom(cmd.zoom)
            .tilt(targetTilt)
            .bearing(targetBearing)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 550)
    }

    // Sync route, hazards, destination pin, and directional user navigation puck onto MapLibre style layers
    LaunchedEffect(
        currentStyle,
        activeRoute,
        hazards,
        userLocation,
        userBearing,
        isNavigating,
        userSpeedKmh,
        vehicleMode,
        destinationPin,
        showTrafficOverlay,
    ) {
        val style = currentStyle ?: return@LaunchedEffect

        val routeSource = style.getSourceAs<GeoJsonSource>("nusanav-route-source")
        if (routeSource != null) {
            if (activeRoute != null && activeRoute.points.size >= 2) {
                val linePts = activeRoute.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                routeSource.setGeoJson(FeatureCollection.fromFeature(Feature.fromGeometry(LineString.fromLngLats(linePts))))
                val routeColor = if (showTrafficOverlay) {
                    when (activeRoute.trafficSummary) {
                        TrafficLevel.LANCAR -> "#10B981"
                        TrafficLevel.PADAT_MERAYAP -> "#F59E0B"
                        TrafficLevel.MACET -> "#EF4444"
                    }
                } else {
                    "#38BDF8"
                }
                style.getLayerAs<LineLayer>("nusanav-route-layer")?.setProperties(
                    PropertyFactory.lineColor(routeColor),
                )
            } else {
                routeSource.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            }
        }

        val hazardsSource = style.getSourceAs<GeoJsonSource>("nusanav-hazards-source")
        if (hazardsSource != null) {
            val features = if (showTrafficOverlay) {
                hazards.map { h ->
                    Feature.fromGeometry(Point.fromLngLat(h.longitude, h.latitude))
                }
            } else {
                emptyList()
            }
            hazardsSource.setGeoJson(FeatureCollection.fromFeatures(features))
        }

        val destSource = style.getSourceAs<GeoJsonSource>("nusanav-dest-source")
        if (destSource != null) {
            val features = destinationPin?.let {
                listOf(Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)))
            } ?: emptyList()
            destSource.setGeoJson(FeatureCollection.fromFeatures(features))
        }

        val userSource = style.getSourceAs<GeoJsonSource>("nusanav-user-source")
        if (userSource != null) {
            val features = userLocation?.let {
                listOf(Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)))
            } ?: emptyList()
            userSource.setGeoJson(FeatureCollection.fromFeatures(features))
        }

        val isMoving = (userSpeedKmh ?: 0f) >= 2.0f
        val puckImageId = when {
            (isNavigating || isMoving) && (vehicleMode == VehicleMode.MOBIL || vehicleMode == VehicleMode.TRANSIT) ->
                "nusanav-puck-car"
            isNavigating || isMoving ->
                "nusanav-puck-arrow"
            else ->
                "nusanav-puck-idle"
        }
        val normalizedBearing = ((userBearing % 360f) + 360f) % 360f
        style.getLayerAs<SymbolLayer>("nusanav-user-puck")?.setProperties(
            PropertyFactory.iconImage(puckImageId),
            PropertyFactory.iconRotate(normalizedBearing),
        )
    }

    AndroidView(
        factory = { androidMapView },
        modifier = modifier,
    )
}

@Composable
private fun rememberMapViewWithLifecycle(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onMapViewReady: (MapView) -> Unit,
): MapView {
    val context: Context = androidx.compose.ui.platform.LocalContext.current
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(Bundle())
            onMapViewReady(this)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}
