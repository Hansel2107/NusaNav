package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.HazardType
import com.example.data.ParkingDifficulty
import com.example.data.ParkingSpotDoc
import com.example.data.PoiReviewDoc
import com.example.data.RoadHazardDoc
import com.example.data.RoadScope
import com.example.data.RoadWidthFilter
import com.example.data.SavedPlaceDoc
import com.example.data.TrafficReportDoc
import com.example.data.VehicleMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NusaFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        vehicleMode: VehicleMode,
        roadWidthFilter: RoadWidthFilter,
        ecoRouting: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID pengguna tidak cocok." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().take(60).ifBlank { "Pengguna NusaNav" }
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "vehicleMode" to vehicleMode.name,
                        "roadWidthFilter" to roadWidthFilter.name,
                        "ecoRouting" to ecoRouting,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeActiveHazards(): Flow<List<RoadHazardDoc>> = flow {
        val uid = requireUserId()
        val path = "road_hazards"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoadHazardDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun reportRoadHazard(
        reporterAlias: String,
        hazardType: HazardType,
        title: String,
        description: String,
        roadScope: RoadScope,
        severity: Int,
        latitude: Double,
        longitude: Double,
    ): Result<Unit> {
        var docPath = "road_hazards"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.length >= 2) { "Judul laporan minimal 2 karakter." }
            val cleanDesc = description.trim().take(300)
            val cleanAlias = reporterAlias.trim().take(50).ifBlank { "Warga NusaNav" }
            val boundedSeverity = severity.coerceIn(1, 3)

            val docRef = db.collection("road_hazards").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "reporterAlias" to cleanAlias,
                    "hazardType" to hazardType.name,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "roadScope" to roadScope.name,
                    "severity" to boundedSeverity,
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveRoadHazard(hazardId: String): Result<Unit> {
        val docPath = "road_hazards/$hazardId"
        return try {
            requireUserId()
            require(hazardId.isNotBlank())
            db.collection("road_hazards").document(hazardId).update(
                mapOf(
                    "status" to "RESOLVED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeActiveTrafficReports(): Flow<List<TrafficReportDoc>> = flow {
        val uid = requireUserId()
        val path = "traffic_reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TrafficReportDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun reportTrafficIncident(
        reporterAlias: String,
        reportType: HazardType,
        title: String,
        description: String,
        latitude: Double,
        longitude: Double,
    ): Result<Unit> {
        var docPath = "traffic_reports"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.length >= 2) { "Judul laporan minimal 2 karakter." }
            val cleanDesc = description.trim().take(300)
            val cleanAlias = reporterAlias.trim().take(50).ifBlank { "Warga NusaNav" }

            val docRef = db.collection("traffic_reports").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "reporterAlias" to cleanAlias,
                    "reportType" to reportType.name,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveTrafficReport(reportId: String): Result<Unit> {
        val cleanId = reportId.removePrefix("tr_")
        val docPath = "traffic_reports/$cleanId"
        return try {
            requireUserId()
            require(cleanId.isNotBlank())
            db.collection("traffic_reports").document(cleanId).update(
                mapOf(
                    "status" to "RESOLVED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeParkingSpots(userId: String): Flow<List<ParkingSpotDoc>> = flow {
        val path = "users/$userId/parking_spots"
        emitAll(
            db.collection("users").document(userId).collection("parking_spots")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ParkingSpotDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveParkingSpot(
        title: String,
        floorLabel: String,
        note: String?,
        photoUri: String?,
        latitude: Double,
        longitude: Double,
    ): Result<Unit> {
        var docPath = "users/unknown/parking_spots"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80).ifBlank { "Lokasi Parkir Saya" }
            val cleanFloor = floorLabel.trim().take(60).ifBlank { "Area Utama" }
            val cleanNote = note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            val cleanPhoto = photoUri?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            val docRef = db.collection("users").document(uid).collection("parking_spots").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "floorLabel" to cleanFloor,
                "note" to cleanNote,
                "photoUri" to cleanPhoto,
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteParkingSpot(userId: String, spotId: String): Result<Unit> {
        val docPath = "users/$userId/parking_spots/$spotId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("parking_spots").document(spotId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedPlaces(userId: String): Flow<List<SavedPlaceDoc>> = flow {
        val path = "users/$userId/saved_places"
        emitAll(
            db.collection("users").document(userId).collection("saved_places")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedPlaceDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun savePlace(
        name: String,
        address: String,
        category: String,
        latitude: Double,
        longitude: Double,
    ): Result<Unit> {
        var docPath = "users/unknown/saved_places"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("saved_places").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(100).ifBlank { "Pin Peta" },
                    "address" to address.trim().take(200).ifBlank { "%.5f, %.5f".format(latitude, longitude) },
                    "category" to category.trim().take(40).ifBlank { "Lokasi" },
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedPlace(userId: String, placeId: String): Result<Unit> {
        val docPath = "users/$userId/saved_places/$placeId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("saved_places").document(placeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observePoiReviews(poiKey: String): Flow<List<PoiReviewDoc>> = flow {
        val uid = requireUserId()
        val path = "poi_reviews"
        emitAll(
            db.collection(path)
                .whereEqualTo("poiKey", poiKey)
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PoiReviewDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun submitPoiReview(
        poiKey: String,
        poiName: String,
        authorAlias: String,
        rating: Int,
        comment: String,
        parkingDifficulty: ParkingDifficulty,
    ): Result<Unit> {
        var docPath = "poi_reviews"
        return try {
            val uid = requireUserId()
            val cleanComment = comment.trim().take(400)
            require(cleanComment.isNotEmpty()) { "Ulasan tidak boleh kosong." }
            val docRef = db.collection("poi_reviews").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "poiKey" to poiKey.trim().take(120),
                    "poiName" to poiName.trim().take(100),
                    "authorAlias" to authorAlias.trim().take(50).ifBlank { "Warga NusaNav" },
                    "rating" to rating.coerceIn(1, 5),
                    "comment" to cleanComment,
                    "parkingDifficulty" to parkingDifficulty.name,
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
