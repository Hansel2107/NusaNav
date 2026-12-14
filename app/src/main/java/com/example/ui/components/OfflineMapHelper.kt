package com.example.ui.components

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.data.GeoPoint
import com.example.data.OfflineRegionSummary
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition

class OfflineMapHelper(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun manager(): OfflineManager? {
        return try {
            MapLibre.getInstance(appContext)
            OfflineManager.getInstance(appContext)
        } catch (_: Throwable) {
            null
        }
    }

    fun listRegions(onResult: (List<OfflineRegionSummary>) -> Unit) {
        val mgr = manager()
        if (mgr == null) {
            mainHandler.post { onResult(emptyList()) }
            return
        }
        try {
            mgr.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val items = offlineRegions.orEmpty().map { region ->
                        val name = decodeRegionName(region.metadata)
                        OfflineRegionSummary(
                            id = region.id,
                            name = name,
                            statusLabel = "Tersimpan Offline",
                            progressPercent = 100,
                            sizeBytes = 0L,
                        )
                    }
                    mainHandler.post { onResult(items) }
                }

                override fun onError(error: String) {
                    mainHandler.post { onResult(emptyList()) }
                }
            })
        } catch (_: Throwable) {
            mainHandler.post { onResult(emptyList()) }
        }
    }

    fun downloadRegion(
        name: String,
        center: GeoPoint,
        radiusDegrees: Double,
        styleUrl: String,
        onProgress: (Int) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val mgr = manager()
        if (mgr == null) {
            mainHandler.post { onError("Offline manager unavailable") }
            return
        }
        try {
            val bounds = LatLngBounds.Builder()
                .include(LatLng(center.latitude + radiusDegrees, center.longitude + radiusDegrees))
                .include(LatLng(center.latitude - radiusDegrees, center.longitude - radiusDegrees))
                .build()

            val pixelRatio = appContext.resources.displayMetrics.density
            val definition = OfflineTilePyramidRegionDefinition(
                styleUrl,
                bounds,
                10.0,
                13.5,
                pixelRatio,
            )

            val metadata = JSONObject().apply {
                put("name", name)
            }.toString().toByteArray(Charsets.UTF_8)

            mgr.createOfflineRegion(
                definition,
                metadata,
                object : OfflineManager.CreateOfflineRegionCallback {
                    override fun onCreate(offlineRegion: OfflineRegion) {
                        offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                            override fun onStatusChanged(status: OfflineRegionStatus) {
                                val pct = if (status.requiredResourceCount > 0) {
                                    ((status.completedResourceCount * 100L) / status.requiredResourceCount).toInt()
                                        .coerceIn(0, 100)
                                } else {
                                    0
                                }
                                mainHandler.post { onProgress(pct) }
                                if (status.isComplete) {
                                    offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                    mainHandler.post { onComplete() }
                                }
                            }

                            override fun onError(error: OfflineRegionError) {
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                mainHandler.post { onError(error.message) }
                            }

                            override fun mapboxTileCountLimitExceeded(limit: Long) {
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                mainHandler.post { onError("Batas tile offline tercapai ($limit)") }
                            }
                        })
                        offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                    }

                    override fun onError(error: String) {
                        mainHandler.post { onError(error) }
                    }
                },
            )
        } catch (t: Throwable) {
            mainHandler.post { onError(t.message ?: "Offline download failed") }
        }
    }

    fun deleteRegion(regionId: Long, onDone: () -> Unit) {
        val mgr = manager()
        if (mgr == null) {
            mainHandler.post(onDone)
            return
        }
        try {
            mgr.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val target = offlineRegions?.firstOrNull { it.id == regionId }
                    if (target == null) {
                        mainHandler.post(onDone)
                        return
                    }
                    target.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                        override fun onDelete() {
                            mainHandler.post(onDone)
                        }

                        override fun onError(error: String) {
                            mainHandler.post(onDone)
                        }
                    })
                }

                override fun onError(error: String) {
                    mainHandler.post(onDone)
                }
            })
        } catch (_: Throwable) {
            mainHandler.post(onDone)
        }
    }

    private fun decodeRegionName(metadata: ByteArray?): String {
        if (metadata == null || metadata.isEmpty()) return "Area Peta Offline"
        return try {
            val json = JSONObject(String(metadata, Charsets.UTF_8))
            json.optString("name", "Area Peta Offline")
        } catch (_: Exception) {
            "Area Peta Offline"
        }
    }
}
