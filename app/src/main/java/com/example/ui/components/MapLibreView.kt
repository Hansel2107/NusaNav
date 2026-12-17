package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
import com.example.data.HazardType
import com.example.data.MapVisualMode
import com.example.data.RoadHazardDoc
import com.example.data.RouteOption
import com.example.data.RouteTrafficSegment
import com.example.data.SearchSuggestion
import com.example.data.TrafficLevel
import com.example.data.VehicleMode
import com.example.ui.MapBoundsCommand
import com.example.ui.MapCameraCommand
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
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
          "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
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
          "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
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
        runCatching {
            map.setStyle(builder) { style ->
                if (style.isFullyLoaded) {
                    ensureOverlayLayers(style)
                    onReady(style)
                }
            }
        }
    }

    fun styleUriForOffline(mode: MapVisualMode, autoDark: Boolean): String {
        return if (mode == MapVisualMode.DARK || autoDark) VECTOR_DARK else VECTOR_LIBERTY
    }

    private fun ensureOverlayLayers(style: Style) {
        if (!style.isFullyLoaded) return
        val styleFontStack: Array<String> = runCatching {
            style.layers.filterIsInstance<SymbolLayer>()
                .firstOrNull { !it.textFont.isNull && it.textFont.value?.isNotEmpty() == true }
                ?.textFont?.value
        }.getOrNull() ?: arrayOf("Noto Sans Regular")

        runCatching {
            if (style.getSource("nusanav-traffic-roads-source") == null) {
                style.addSource(GeoJsonSource("nusanav-traffic-roads-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    LineLayer("nusanav-traffic-roads-layer", "nusanav-traffic-roads-source").withProperties(
                        PropertyFactory.lineColor(Expression.get("color")),
                        PropertyFactory.lineWidth(3.8f),
                        PropertyFactory.lineOpacity(0.86f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
            }
        }

        runCatching {
            if (style.getSource("nusanav-alt-routes-source") == null) {
                style.addSource(GeoJsonSource("nusanav-alt-routes-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    LineLayer("nusanav-alt-route-casing", "nusanav-alt-routes-source").withProperties(
                        PropertyFactory.lineColor("#475569"),
                        PropertyFactory.lineWidth(7.5f),
                        PropertyFactory.lineOpacity(0.85f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
                style.addLayer(
                    LineLayer("nusanav-alt-route-layer", "nusanav-alt-routes-source").withProperties(
                        PropertyFactory.lineColor("#94A3B8"),
                        PropertyFactory.lineWidth(5f),
                        PropertyFactory.lineOpacity(0.92f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
            }
        }

        runCatching {
            if (style.getSource("nusanav-route-source") == null) {
                style.addSource(GeoJsonSource("nusanav-route-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    LineLayer("nusanav-route-casing", "nusanav-route-source").withProperties(
                        PropertyFactory.lineColor("#0F172A"),
                        PropertyFactory.lineWidth(10.5f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
                style.addLayer(
                    LineLayer("nusanav-route-layer", "nusanav-route-source").withProperties(
                        PropertyFactory.lineColor(Expression.get("color")),
                        PropertyFactory.lineWidth(6.8f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
            }
        }

        runCatching {
            if (style.getSource("nusanav-transit-walk-source") == null) {
                style.addSource(GeoJsonSource("nusanav-transit-walk-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    LineLayer("nusanav-transit-walk-layer", "nusanav-transit-walk-source").withProperties(
                        PropertyFactory.lineColor("#475569"),
                        PropertyFactory.lineWidth(4.5f),
                        PropertyFactory.lineDasharray(arrayOf(1.2f, 1.6f)),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
            }
        }

        runCatching {
            if (style.getSource("nusanav-transit-legs-source") == null) {
                style.addSource(GeoJsonSource("nusanav-transit-legs-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    LineLayer("nusanav-transit-legs-casing", "nusanav-transit-legs-source").withProperties(
                        PropertyFactory.lineColor("#FFFFFF"),
                        PropertyFactory.lineWidth(10.5f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
                style.addLayer(
                    LineLayer("nusanav-transit-legs-layer", "nusanav-transit-legs-source").withProperties(
                        PropertyFactory.lineColor(Expression.get("color")),
                        PropertyFactory.lineWidth(6.8f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
            }
        }

        runCatching {
            if (style.getSource("nusanav-transit-stops-source") == null) {
                style.addSource(GeoJsonSource("nusanav-transit-stops-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    CircleLayer("nusanav-transit-stops-circle", "nusanav-transit-stops-source").withProperties(
                        PropertyFactory.circleRadius(6.5f),
                        PropertyFactory.circleColor("#FFFFFF"),
                        PropertyFactory.circleStrokeColor(Expression.get("color")),
                        PropertyFactory.circleStrokeWidth(3.0f),
                    ),
                )
                runCatching {
                    style.addLayer(
                        SymbolLayer("nusanav-transit-stops-label", "nusanav-transit-stops-source").withProperties(
                            PropertyFactory.textField(Expression.get("title")),
                            PropertyFactory.textFont(styleFontStack),
                            PropertyFactory.textSize(11.5f),
                            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
                            PropertyFactory.textOffset(arrayOf(1.1f, 0f)),
                            PropertyFactory.textColor("#0F172A"),
                            PropertyFactory.textHaloColor("#FFFFFF"),
                            PropertyFactory.textHaloWidth(2.0f),
                            PropertyFactory.textAllowOverlap(false),
                            PropertyFactory.textOptional(true),
                        ),
                    )
                }
            }
        }

        runCatching {
            if (style.getSource("nusanav-hazards-source") == null) {
                style.addSource(GeoJsonSource("nusanav-hazards-source", FeatureCollection.fromFeatures(emptyList())))
                val hazardColorExpr = Expression.match(
                    Expression.get("hazardType"),
                    Expression.color(0xFFEF4444.toInt()),
                    Expression.stop(HazardType.MACET_PADAT.name, Expression.color(0xFFEF4444.toInt())),
                    Expression.stop(HazardType.KECELAKAAN.name, Expression.color(0xFFF97316.toInt())),
                    Expression.stop(HazardType.JALAN_RUSAK.name, Expression.color(0xFFEAB308.toInt())),
                    Expression.stop(HazardType.BANJIR_ROB.name, Expression.color(0xFF3B82F6.toInt())),
                    Expression.stop(HazardType.PENUTUPAN_RAZIA.name, Expression.color(0xFFA855F7.toInt())),
                    Expression.stop(HazardType.HAJATAN_PASAR.name, Expression.color(0xFFD97706.toInt())),
                )
                style.addLayer(
                    CircleLayer("nusanav-hazards-layer", "nusanav-hazards-source").withProperties(
                        PropertyFactory.circleRadius(10.5f),
                        PropertyFactory.circleColor(hazardColorExpr),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(2.5f),
                    ),
                )
                runCatching {
                    style.addLayer(
                        SymbolLayer("nusanav-hazards-symbol", "nusanav-hazards-source").withProperties(
                            PropertyFactory.textField("!"),
                            PropertyFactory.textFont(styleFontStack),
                            PropertyFactory.textSize(12f),
                            PropertyFactory.textColor("#FFFFFF"),
                            PropertyFactory.textAllowOverlap(true),
                            PropertyFactory.textIgnorePlacement(true),
                        ),
                    )
                }
            }
        }

        runCatching {
            if (style.getSource("nusanav-search-pins-source") == null) {
                style.addSource(GeoJsonSource("nusanav-search-pins-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    CircleLayer("nusanav-search-pins-layer", "nusanav-search-pins-source").withProperties(
                        PropertyFactory.circleRadius(8.5f),
                        PropertyFactory.circleColor("#E11D48"),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(2.5f),
                    ),
                )
                runCatching {
                    val labelLayer = SymbolLayer("nusanav-search-pins-label", "nusanav-search-pins-source").withProperties(
                        PropertyFactory.textField(Expression.get("title")),
                        PropertyFactory.textFont(styleFontStack),
                        PropertyFactory.textSize(11.5f),
                        PropertyFactory.textOffset(arrayOf(0f, 1.35f)),
                        PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                        PropertyFactory.textColor("#1E293B"),
                        PropertyFactory.textHaloColor("#FFFFFF"),
                        PropertyFactory.textHaloWidth(1.6f),
                        PropertyFactory.textMaxWidth(10f),
                        PropertyFactory.textOptional(true),
                    )
                    style.addLayer(labelLayer)
                }
            }
        }

        runCatching {
            if (style.getSource("nusanav-landmarks-source") == null) {
                style.addSource(GeoJsonSource("nusanav-landmarks-source", FeatureCollection.fromFeatures(emptyList())))
                val landmarkColorExpr = Expression.match(
                    Expression.get("category"),
                    Expression.color(0xFF64748B.toInt()),
                    Expression.stop("FOOD_DRINK", Expression.color(0xFFF97316.toInt())),
                    Expression.stop("SHOPPING", Expression.color(0xFF2563EB.toInt())),
                    Expression.stop("HEALTH", Expression.color(0xFFEF4444.toInt())),
                    Expression.stop("LODGING_ENTERTAINMENT", Expression.color(0xFFD946EF.toInt())),
                    Expression.stop("PARK_SPORT", Expression.color(0xFF16A34A.toInt())),
                    Expression.stop("EDUCATION_CIVIC", Expression.color(0xFF64748B.toInt())),
                )
                style.addLayer(
                    CircleLayer("nusanav-landmarks-circle", "nusanav-landmarks-source").withProperties(
                        PropertyFactory.circleRadius(5.5f),
                        PropertyFactory.circleColor(landmarkColorExpr),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(1.5f),
                    ),
                )
                runCatching {
                    style.addLayer(
                        SymbolLayer("nusanav-landmarks-symbol", "nusanav-landmarks-source").withProperties(
                            PropertyFactory.textField(Expression.get("title")),
                            PropertyFactory.textFont(styleFontStack),
                            PropertyFactory.textSize(11f),
                            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
                            PropertyFactory.textOffset(arrayOf(1.1f, 0f)),
                            PropertyFactory.textColor("#1E293B"),
                            PropertyFactory.textHaloColor("#FFFFFF"),
                            PropertyFactory.textHaloWidth(2.0f),
                            PropertyFactory.textAllowOverlap(false),
                            PropertyFactory.iconAllowOverlap(false),
                            PropertyFactory.textOptional(true),
                        ),
                    )
                }
            }
        }

        runCatching {
            if (style.getSource("nusanav-selected-pin-source") == null) {
                style.addSource(GeoJsonSource("nusanav-selected-pin-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    CircleLayer("nusanav-selected-pin-halo", "nusanav-selected-pin-source").withProperties(
                        PropertyFactory.circleRadius(19f),
                        PropertyFactory.circleColor("#2563EB"),
                        PropertyFactory.circleOpacity(0.24f),
                    ),
                )
                style.addLayer(
                    CircleLayer("nusanav-selected-pin-layer", "nusanav-selected-pin-source").withProperties(
                        PropertyFactory.circleRadius(12f),
                        PropertyFactory.circleColor("#F97316"),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(3.2f),
                    ),
                )
                runCatching {
                    val selectedLabel = SymbolLayer("nusanav-selected-pin-label", "nusanav-selected-pin-source").withProperties(
                        PropertyFactory.textField(Expression.get("title")),
                        PropertyFactory.textFont(styleFontStack),
                        PropertyFactory.textSize(13f),
                        PropertyFactory.textOffset(arrayOf(0f, 1.55f)),
                        PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                        PropertyFactory.textColor("#0F172A"),
                        PropertyFactory.textHaloColor("#FFFFFF"),
                        PropertyFactory.textHaloWidth(2f),
                        PropertyFactory.textMaxWidth(12f),
                        PropertyFactory.textAllowOverlap(true),
                        PropertyFactory.textOptional(true),
                    )
                    style.addLayer(selectedLabel)
                }
            }
        }

        runCatching {
            if (style.getSource("nusanav-dest-source") == null) {
                style.addSource(GeoJsonSource("nusanav-dest-source", FeatureCollection.fromFeatures(emptyList())))
                style.addLayer(
                    CircleLayer("nusanav-dest-layer", "nusanav-dest-source").withProperties(
                        PropertyFactory.circleRadius(10f),
                        PropertyFactory.circleColor("#2563EB"),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(3f),
                    ),
                )
            }
        }

        runCatching {
            if (style.getImage("nusanav-puck-car") == null) {
                style.addImage("nusanav-puck-car", createCarNavBitmap())
            }
            if (style.getImage("nusanav-puck-arrow") == null) {
                style.addImage("nusanav-puck-arrow", createArrowNavBitmap())
            }
            if (style.getImage("nusanav-puck-idle") == null) {
                style.addImage("nusanav-puck-idle", createIdleHeadingBitmap())
            }
        }

        runCatching {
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
    allRoutes: List<RouteOption> = emptyList(),
    selectedRouteIndex: Int = 0,
    activeRoute: RouteOption?,
    hazards: List<RoadHazardDoc>,
    searchPins: List<SearchSuggestion> = emptyList(),
    selectedSearchPlace: SearchSuggestion? = null,
    userLocation: GeoPoint?,
    userBearing: Float = 0f,
    isNavigating: Boolean = false,
    userSpeedKmh: Float? = null,
    vehicleMode: VehicleMode = VehicleMode.MOBIL,
    destinationPin: GeoPoint?,
    poiLandmarks: List<com.example.data.PoiLandmark> = emptyList(),
    roadTrafficCorridors: List<RouteTrafficSegment> = emptyList(),
    cameraCommand: MapCameraCommand?,
    boundsFitCommand: MapBoundsCommand? = null,
    resetNorthNonce: Int = 0,
    onSelectSearchPin: (SearchSuggestion) -> Unit = {},
    onSelectLandmark: (com.example.data.PoiLandmark) -> Unit = {},
    onSelectRouteIndex: (Int) -> Unit = {},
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
    val latestSearchPins by rememberUpdatedState(searchPins)
    val latestPoiLandmarks by rememberUpdatedState(poiLandmarks)
    val latestOnSelectSearchPin by rememberUpdatedState(onSelectSearchPin)
    val latestOnSelectLandmark by rememberUpdatedState(onSelectLandmark)
    val latestOnSelectRouteIndex by rememberUpdatedState(onSelectRouteIndex)

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var currentStyle by remember { mutableStateOf<Style?>(null) }
    var isMapDestroyed by remember { mutableStateOf(false) }
    var lastAppliedStyleKey by remember { mutableStateOf<String?>(null) }

    val androidMapView = rememberMapViewWithLifecycle(
        lifecycleOwner = lifecycleOwner,
        onDestroyed = {
            isMapDestroyed = true
            currentStyle = null
            mapLibreMap = null
        },
    ) { view ->
        view.getMapAsync { map ->
            if (isMapDestroyed) return@getMapAsync
            mapLibreMap = map
            runCatching {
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
            }

            map.addOnMapClickListener { latLng ->
                if (isMapDestroyed) return@addOnMapClickListener false
                runCatching {
                    val screenPt = map.projection.toScreenLocation(latLng)
                    val hitRect = RectF(screenPt.x - 32f, screenPt.y - 32f, screenPt.x + 32f, screenPt.y + 32f)

                    val pinFeatures = map.queryRenderedFeatures(
                        hitRect,
                        "nusanav-search-pins-layer",
                        "nusanav-search-pins-label",
                        "nusanav-selected-pin-layer",
                    )
                    val tappedPinId = pinFeatures.firstOrNull()?.getStringProperty("pinId")
                    if (!tappedPinId.isNullOrBlank()) {
                        val matched = latestSearchPins.firstOrNull { it.id == tappedPinId }
                        if (matched != null) {
                            latestOnSelectSearchPin(matched)
                            return@runCatching true
                        }
                    }

                    val landmarkFeatures = map.queryRenderedFeatures(
                        hitRect,
                        "nusanav-landmarks-symbol",
                        "nusanav-landmarks-circle",
                    )
                    val tappedLandmarkId = landmarkFeatures.firstOrNull()?.getStringProperty("landmarkId")
                    if (!tappedLandmarkId.isNullOrBlank()) {
                        val matched = latestPoiLandmarks.firstOrNull { it.id == tappedLandmarkId }
                        if (matched != null) {
                            latestOnSelectLandmark(matched)
                            return@runCatching true
                        }
                    }

                    val routeFeatures = map.queryRenderedFeatures(
                        hitRect,
                        "nusanav-alt-route-layer",
                        "nusanav-alt-route-casing",
                    )
                    val tappedRouteIdx = routeFeatures.firstOrNull()
                        ?.takeIf { it.hasProperty("routeIndex") }
                        ?.getNumberProperty("routeIndex")
                        ?.toInt()
                    if (tappedRouteIdx != null) {
                        latestOnSelectRouteIndex(tappedRouteIdx)
                        return@runCatching true
                    }
                    false
                }.getOrDefault(false)
            }

            map.addOnMapLongClickListener { latLng ->
                if (!isMapDestroyed) {
                    latestLongClick(GeoPoint(latLng.latitude, latLng.longitude))
                }
                true
            }

            map.addOnCameraMoveStartedListener { reason ->
                if (!isMapDestroyed && reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    latestUserGestureMove()
                }
            }

            map.addOnCameraMoveListener {
                if (!isMapDestroyed) {
                    latestBearingChanged(map.cameraPosition.bearing.toFloat())
                }
            }

            map.addOnCameraIdleListener {
                if (isMapDestroyed) return@addOnCameraIdleListener
                latestBearingChanged(map.cameraPosition.bearing.toFloat())
                val target = map.cameraPosition.target
                if (target != null) {
                    latestCenterChanged(GeoPoint(target.latitude, target.longitude))
                }
            }
        }
    }

    // Apply or update map visual style from a single place so concurrent setStyle() never clears an active style mid-sync
    LaunchedEffect(mapLibreMap, visualMode, autoDark) {
        if (isMapDestroyed) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val styleKey = "${visualMode.name}_$autoDark"
        if (styleKey == lastAppliedStyleKey && currentStyle?.isFullyLoaded == true) {
            return@LaunchedEffect
        }
        currentStyle = null
        NusaMapStyles.applyStyle(map, visualMode, autoDark) { style ->
            if (!isMapDestroyed && style.isFullyLoaded) {
                lastAppliedStyleKey = styleKey
                currentStyle = style
            }
        }
    }

    // Update 3D tilt when toggled
    LaunchedEffect(mapLibreMap, tilt3dEnabled) {
        if (isMapDestroyed) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        runCatching {
            val current = map.cameraPosition
            val updated = CameraPosition.Builder(current)
                .tilt(if (tilt3dEnabled) 45.0 else 0.0)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 450)
        }
    }

    // Update North-Up lock when toggled
    LaunchedEffect(mapLibreMap, northUpLockEnabled) {
        if (isMapDestroyed) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        runCatching {
            map.uiSettings.isRotateGesturesEnabled = !northUpLockEnabled
            if (northUpLockEnabled) {
                val updated = CameraPosition.Builder(map.cameraPosition)
                    .bearing(0.0)
                    .build()
                map.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 350)
            }
        }
    }

    // Reset bearing to North (0°) when user taps middle-right North compass button
    LaunchedEffect(mapLibreMap, resetNorthNonce) {
        if (isMapDestroyed || resetNorthNonce <= 0) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        runCatching {
            val updated = CameraPosition.Builder(map.cameraPosition)
                .bearing(0.0)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 400)
        }
    }

    // Execute explicit camera jump / heading-follow commands
    LaunchedEffect(mapLibreMap, cameraCommand?.nonce) {
        if (isMapDestroyed) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val cmd = cameraCommand ?: return@LaunchedEffect
        runCatching {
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
    }

    // Fit camera to LatLngBounds after multi-point search
    LaunchedEffect(mapLibreMap, boundsFitCommand?.nonce) {
        if (isMapDestroyed) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val cmd = boundsFitCommand ?: return@LaunchedEffect
        val pts = cmd.points.distinctBy { "%.5f,%.5f".format(it.latitude, it.longitude) }
        if (pts.isEmpty()) return@LaunchedEffect
        if (pts.size == 1 || androidMapView.width <= 0 || androidMapView.height <= 0) {
            runCatching {
                val pos = CameraPosition.Builder()
                    .target(LatLng(pts.first().latitude, pts.first().longitude))
                    .zoom(15.2)
                    .build()
                map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 550)
            }
            return@LaunchedEffect
        }
        runCatching {
            val builder = LatLngBounds.Builder()
            pts.forEach { builder.include(LatLng(it.latitude, it.longitude)) }
            val bounds = builder.build()
            if (bounds.latitudeSpan < 0.0005 && bounds.longitudeSpan < 0.0005) {
                val center = bounds.center
                val pos = CameraPosition.Builder().target(center).zoom(15.8).build()
                map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 550)
            } else {
                map.animateCamera(
                    CameraUpdateFactory.newLatLngBounds(bounds, 100, 250, 100, 300),
                    650,
                )
            }
        }
    }

    // Sync active & alternative routes, search pins, Waze hazards, destination pin, and user puck
    LaunchedEffect(
        currentStyle,
        allRoutes,
        selectedRouteIndex,
        activeRoute,
        hazards,
        searchPins,
        selectedSearchPlace,
        userLocation,
        userBearing,
        isNavigating,
        userSpeedKmh,
        vehicleMode,
        destinationPin,
        poiLandmarks,
        roadTrafficCorridors,
        showTrafficOverlay,
        autoDark,
        visualMode,
    ) {
        if (isMapDestroyed) return@LaunchedEffect
        val style = currentStyle ?: return@LaunchedEffect
        if (!style.isFullyLoaded) return@LaunchedEffect

        runCatching {
            val trafficSource = style.getSourceAs<GeoJsonSource>("nusanav-traffic-roads-source")
            if (trafficSource != null) {
                val trafficFeatures = if (showTrafficOverlay) {
                    roadTrafficCorridors.mapNotNull { seg ->
                        if (seg.points.size < 2) return@mapNotNull null
                        val linePts = seg.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                        Feature.fromGeometry(LineString.fromLngLats(linePts)).apply {
                            addStringProperty("color", trafficLevelHex(seg.level))
                        }
                    }
                } else {
                    emptyList()
                }
                trafficSource.setGeoJson(FeatureCollection.fromFeatures(trafficFeatures))
            }
        }

        runCatching {
            val altRouteSource = style.getSourceAs<GeoJsonSource>("nusanav-alt-routes-source")
            if (altRouteSource != null) {
                val altFeatures = allRoutes.mapIndexedNotNull { idx, route ->
                    if (idx == selectedRouteIndex || route.points.size < 2) return@mapIndexedNotNull null
                    val linePts = route.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                    Feature.fromGeometry(LineString.fromLngLats(linePts)).apply {
                        addNumberProperty("routeIndex", idx)
                    }
                }
                altRouteSource.setGeoJson(FeatureCollection.fromFeatures(altFeatures))
            }
        }

        runCatching {
            val routeSource = style.getSourceAs<GeoJsonSource>("nusanav-route-source")
            val transitWalkSource = style.getSourceAs<GeoJsonSource>("nusanav-transit-walk-source")
            val transitLegsSource = style.getSourceAs<GeoJsonSource>("nusanav-transit-legs-source")
            val transitStopsSource = style.getSourceAs<GeoJsonSource>("nusanav-transit-stops-source")

            if (activeRoute != null && activeRoute.transitLegs.isNotEmpty()) {
                routeSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))

                val walkFeatures = activeRoute.transitLegs
                    .filter { it.mode == com.example.data.TransitModeType.WALK && it.points.size >= 2 }
                    .map { leg ->
                        val linePts = leg.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                        Feature.fromGeometry(LineString.fromLngLats(linePts))
                    }
                transitWalkSource?.setGeoJson(FeatureCollection.fromFeatures(walkFeatures))

                val vehicleFeatures = activeRoute.transitLegs
                    .filter { it.mode != com.example.data.TransitModeType.WALK && it.points.size >= 2 }
                    .map { leg ->
                        val linePts = leg.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                        Feature.fromGeometry(LineString.fromLngLats(linePts)).apply {
                            addStringProperty("color", leg.lineColorHex)
                            addStringProperty("lineCode", leg.lineCode)
                        }
                    }
                transitLegsSource?.setGeoJson(FeatureCollection.fromFeatures(vehicleFeatures))

                val stopFeatures = mutableListOf<Feature>()
                activeRoute.transitLegs
                    .filter { it.mode != com.example.data.TransitModeType.WALK && it.points.size >= 2 }
                    .forEach { leg ->
                        val firstPt = leg.points.first()
                        val lastPt = leg.points.last()
                        stopFeatures.add(
                            Feature.fromGeometry(Point.fromLngLat(firstPt.longitude, firstPt.latitude)).apply {
                                addStringProperty("title", leg.fromStopName.take(28))
                                addStringProperty("color", leg.lineColorHex)
                            },
                        )
                        stopFeatures.add(
                            Feature.fromGeometry(Point.fromLngLat(lastPt.longitude, lastPt.latitude)).apply {
                                addStringProperty("title", leg.toStopName.take(28))
                                addStringProperty("color", leg.lineColorHex)
                            },
                        )
                    }
                transitStopsSource?.setGeoJson(FeatureCollection.fromFeatures(stopFeatures))
            } else {
                transitWalkSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
                transitLegsSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
                transitStopsSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
                if (routeSource != null) {
                    if (activeRoute != null && activeRoute.points.size >= 2) {
                        val segmentFeatures = if (showTrafficOverlay && activeRoute.trafficSegments.isNotEmpty()) {
                            activeRoute.trafficSegments.mapNotNull { seg ->
                                if (seg.points.size < 2) return@mapNotNull null
                                val linePts = seg.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                                Feature.fromGeometry(LineString.fromLngLats(linePts)).apply {
                                    addStringProperty("color", trafficLevelHex(seg.level))
                                }
                            }
                        } else {
                            val linePts = activeRoute.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                            listOf(
                                Feature.fromGeometry(LineString.fromLngLats(linePts)).apply {
                                    addStringProperty("color", "#2563EB")
                                },
                            )
                        }
                        routeSource.setGeoJson(FeatureCollection.fromFeatures(segmentFeatures))
                    } else {
                        routeSource.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
                    }
                }
            }
        }

        runCatching {
            val hazardsSource = style.getSourceAs<GeoJsonSource>("nusanav-hazards-source")
            if (hazardsSource != null) {
                val features = if (showTrafficOverlay) {
                    hazards.map { h ->
                        Feature.fromGeometry(Point.fromLngLat(h.longitude, h.latitude)).apply {
                            addStringProperty("hazardType", h.hazardType)
                            addStringProperty("title", h.title)
                        }
                    }
                } else {
                    emptyList()
                }
                hazardsSource.setGeoJson(FeatureCollection.fromFeatures(features))
            }
        }

        runCatching {
            val landmarkSource = style.getSourceAs<GeoJsonSource>("nusanav-landmarks-source")
            if (landmarkSource != null) {
                val features = poiLandmarks.map { lm ->
                    Feature.fromGeometry(Point.fromLngLat(lm.longitude, lm.latitude)).apply {
                        addStringProperty("landmarkId", lm.id)
                        addStringProperty("title", lm.title.take(30))
                        addStringProperty("category", lm.category.name)
                    }
                }
                landmarkSource.setGeoJson(FeatureCollection.fromFeatures(features))
            }
        }

        val isDarkLabel = autoDark || visualMode == MapVisualMode.DARK || visualMode == MapVisualMode.SATELLITE
        val labelTextColor = if (isDarkLabel) "#F8FAFC" else "#0F172A"
        val labelHaloColor = if (isDarkLabel) "#0F172A" else "#FFFFFF"

        runCatching {
            style.getLayerAs<SymbolLayer>("nusanav-transit-stops-label")?.setProperties(
                PropertyFactory.textColor(labelTextColor),
                PropertyFactory.textHaloColor(labelHaloColor),
            )
        }

        runCatching {
            val searchPinsSource = style.getSourceAs<GeoJsonSource>("nusanav-search-pins-source")
            if (searchPinsSource != null) {
                val unselectedFeatures = searchPins
                    .filter { it.id != selectedSearchPlace?.id }
                    .map { pin ->
                        Feature.fromGeometry(Point.fromLngLat(pin.longitude, pin.latitude)).apply {
                            addStringProperty("pinId", pin.id)
                            addStringProperty("title", pin.title.take(26))
                        }
                    }
                searchPinsSource.setGeoJson(FeatureCollection.fromFeatures(unselectedFeatures))
                style.getLayerAs<SymbolLayer>("nusanav-search-pins-label")?.setProperties(
                    PropertyFactory.textColor(labelTextColor),
                    PropertyFactory.textHaloColor(labelHaloColor),
                )
            }
        }

        runCatching {
            val selectedPinSource = style.getSourceAs<GeoJsonSource>("nusanav-selected-pin-source")
            if (selectedPinSource != null) {
                val features = selectedSearchPlace?.let { sel ->
                    listOf(
                        Feature.fromGeometry(Point.fromLngLat(sel.longitude, sel.latitude)).apply {
                            addStringProperty("pinId", sel.id)
                            addStringProperty("title", sel.title.take(28))
                        },
                    )
                } ?: emptyList()
                selectedPinSource.setGeoJson(FeatureCollection.fromFeatures(features))
                style.getLayerAs<SymbolLayer>("nusanav-selected-pin-label")?.setProperties(
                    PropertyFactory.textColor(labelTextColor),
                    PropertyFactory.textHaloColor(labelHaloColor),
                )
            }
        }

        runCatching {
            val destSource = style.getSourceAs<GeoJsonSource>("nusanav-dest-source")
            if (destSource != null) {
                val showSimpleDest = destinationPin != null && selectedSearchPlace == null
                val features = if (showSimpleDest) {
                    listOf(Feature.fromGeometry(Point.fromLngLat(destinationPin!!.longitude, destinationPin.latitude)))
                } else {
                    emptyList()
                }
                destSource.setGeoJson(FeatureCollection.fromFeatures(features))
            }
        }

        runCatching {
            val userSource = style.getSourceAs<GeoJsonSource>("nusanav-user-source")
            if (userSource != null) {
                val features = userLocation?.let {
                    listOf(Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)))
                } ?: emptyList()
                userSource.setGeoJson(FeatureCollection.fromFeatures(features))
            }
        }

        runCatching {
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
    }

    AndroidView(
        factory = { androidMapView },
        modifier = modifier,
    )
}

@Composable
private fun rememberMapViewWithLifecycle(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onDestroyed: () -> Unit,
    onMapViewReady: (MapView) -> Unit,
): MapView {
    val context: Context = androidx.compose.ui.platform.LocalContext.current
    val latestOnDestroyed by rememberUpdatedState(onDestroyed)
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(Bundle())
            onMapViewReady(this)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var isStarted = false
        var isResumed = false
        var isDestroyed = false

        fun safeStart() {
            if (!isDestroyed && !isStarted) {
                isStarted = true
                runCatching { mapView.onStart() }
            }
        }

        fun safeResume() {
            if (!isDestroyed) {
                safeStart()
                if (!isResumed) {
                    isResumed = true
                    runCatching { mapView.onResume() }
                }
            }
        }

        fun safePause() {
            if (!isDestroyed && isResumed) {
                isResumed = false
                runCatching { mapView.onPause() }
            }
        }

        fun safeStop() {
            if (!isDestroyed) {
                safePause()
                if (isStarted) {
                    isStarted = false
                    runCatching { mapView.onStop() }
                }
            }
        }

        fun safeDestroy() {
            if (!isDestroyed) {
                safeStop()
                isDestroyed = true
                latestOnDestroyed()
                runCatching { mapView.onDestroy() }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> safeStart()
                Lifecycle.Event.ON_RESUME -> safeResume()
                Lifecycle.Event.ON_PAUSE -> safePause()
                Lifecycle.Event.ON_STOP -> safeStop()
                Lifecycle.Event.ON_DESTROY -> safeDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            safeDestroy()
        }
    }
    return mapView
}

private fun trafficLevelHex(level: TrafficLevel): String {
    return when (level) {
        TrafficLevel.LANCAR -> "#16A34A"
        TrafficLevel.PADAT_MERAYAP -> "#F59E0B"
        TrafficLevel.MACET -> "#EF4444"
    }
}

