package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.HazardType
import com.example.data.ParkingDifficulty
import com.example.data.ParkingSpotDoc
import com.example.data.PoiItem
import com.example.data.PoiReviewDoc
import com.example.data.RoadHazardDoc
import com.example.data.RoadScope
import com.example.data.SavedPlaceDoc
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.UUID

@Entity(tableName = "cached_pois")
data class CachedPoiEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val openingHours: String,
    val phone: String,
    val baseParkingDifficulty: String,
    val parkingNote: String,
    val updatedAtMs: Long,
)

@Entity(tableName = "local_parking_spots")
data class LocalParkingSpotEntity(
    @PrimaryKey val id: String,
    val title: String,
    val floorLabel: String,
    val note: String?,
    val photoUri: String?,
    val latitude: Double,
    val longitude: Double,
    val createdAtMs: Long,
)

@Entity(tableName = "local_saved_places")
data class LocalSavedPlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val createdAtMs: Long,
)

@Entity(tableName = "local_road_hazards")
data class LocalRoadHazardEntity(
    @PrimaryKey val id: String,
    val reporterAlias: String,
    val hazardType: String,
    val title: String,
    val description: String,
    val roadScope: String,
    val severity: Long,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    val createdAtMs: Long,
)

@Entity(tableName = "local_poi_reviews")
data class LocalPoiReviewEntity(
    @PrimaryKey val id: String,
    val poiKey: String,
    val poiName: String,
    val authorAlias: String,
    val rating: Long,
    val comment: String,
    val parkingDifficulty: String,
    val createdAtMs: Long,
)

@Dao
interface CachedPoiDao {
    @Query("SELECT * FROM cached_pois ORDER BY name ASC")
    fun observeAllPois(): Flow<List<CachedPoiEntity>>

    @Query("SELECT COUNT(*) FROM cached_pois")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CachedPoiEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeedIfMissing(items: List<CachedPoiEntity>)
}

@Dao
interface LocalUserStoreDao {
    @Query("SELECT * FROM local_parking_spots ORDER BY createdAtMs DESC")
    fun observeParkingSpots(): Flow<List<LocalParkingSpotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParkingSpot(spot: LocalParkingSpotEntity)

    @Query("DELETE FROM local_parking_spots WHERE id = :id")
    suspend fun deleteParkingSpot(id: String)

    @Query("SELECT * FROM local_saved_places ORDER BY createdAtMs DESC")
    fun observeSavedPlaces(): Flow<List<LocalSavedPlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlace(place: LocalSavedPlaceEntity)

    @Query("DELETE FROM local_saved_places WHERE id = :id")
    suspend fun deleteSavedPlace(id: String)

    @Query("SELECT * FROM local_road_hazards WHERE status = 'ACTIVE' ORDER BY createdAtMs DESC")
    fun observeActiveHazards(): Flow<List<LocalRoadHazardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHazard(hazard: LocalRoadHazardEntity)

    @Query("UPDATE local_road_hazards SET status = 'RESOLVED' WHERE id = :id")
    suspend fun resolveHazard(id: String)

    @Query("SELECT * FROM local_poi_reviews WHERE poiKey = :poiKey ORDER BY createdAtMs DESC")
    fun observeReviews(poiKey: String): Flow<List<LocalPoiReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: LocalPoiReviewEntity)
}

@Database(
    entities = [
        CachedPoiEntity::class,
        LocalParkingSpotEntity::class,
        LocalSavedPlaceEntity::class,
        LocalRoadHazardEntity::class,
        LocalPoiReviewEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class NusaRoomDatabase : RoomDatabase() {
    abstract fun cachedPoiDao(): CachedPoiDao
    abstract fun localUserStoreDao(): LocalUserStoreDao

    companion object {
        @Volatile
        private var INSTANCE: NusaRoomDatabase? = null

        fun getInstance(context: Context): NusaRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NusaRoomDatabase::class.java,
                    "nusanav_local_cache.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class LocalPoiRepository(
    private val dao: CachedPoiDao,
    private val localStoreDao: LocalUserStoreDao? = null,
) {
    val poisFlow: Flow<List<CachedPoiEntity>> = dao.observeAllPois()

    suspend fun ensureSeeded() {
        dao.insertSeedIfMissing(seedIndonesianPois())
    }

    suspend fun cacheRemotePois(items: List<PoiItem>) {
        if (items.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.insertAll(
            items.map { item ->
                CachedPoiEntity(
                    id = item.id,
                    name = item.name,
                    category = item.category,
                    address = item.address,
                    latitude = item.latitude,
                    longitude = item.longitude,
                    openingHours = item.openingHours,
                    phone = item.phone,
                    baseParkingDifficulty = item.parkingDifficulty.name,
                    parkingNote = item.parkingNote,
                    updatedAtMs = now,
                )
            },
        )
    }

    fun observeLocalParkingSpots(): Flow<List<ParkingSpotDoc>> {
        val store = localStoreDao ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return kotlinx.coroutines.flow.flow {
            store.observeParkingSpots().collect { list ->
                emit(
                    list.map {
                        ParkingSpotDoc(
                            id = it.id,
                            userId = "local",
                            title = it.title,
                            floorLabel = it.floorLabel,
                            note = it.note,
                            photoUri = it.photoUri,
                            latitude = it.latitude,
                            longitude = it.longitude,
                        )
                    },
                )
            }
        }
    }

    suspend fun saveLocalParkingSpot(
        title: String,
        floorLabel: String,
        note: String?,
        photoUri: String?,
        latitude: Double,
        longitude: Double,
    ) {
        localStoreDao?.insertParkingSpot(
            LocalParkingSpotEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                floorLabel = floorLabel,
                note = note,
                photoUri = photoUri,
                latitude = latitude,
                longitude = longitude,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteLocalParkingSpot(id: String) {
        localStoreDao?.deleteParkingSpot(id)
    }

    fun observeLocalSavedPlaces(): Flow<List<SavedPlaceDoc>> {
        val store = localStoreDao ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return kotlinx.coroutines.flow.flow {
            store.observeSavedPlaces().collect { list ->
                emit(
                    list.map {
                        SavedPlaceDoc(
                            id = it.id,
                            userId = "local",
                            name = it.name,
                            address = it.address,
                            category = it.category,
                            latitude = it.latitude,
                            longitude = it.longitude,
                        )
                    },
                )
            }
        }
    }

    suspend fun saveLocalPlace(
        name: String,
        address: String,
        category: String,
        latitude: Double,
        longitude: Double,
    ) {
        localStoreDao?.insertSavedPlace(
            LocalSavedPlaceEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                address = address,
                category = category,
                latitude = latitude,
                longitude = longitude,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteLocalSavedPlace(id: String) {
        localStoreDao?.deleteSavedPlace(id)
    }

    fun observeLocalHazards(): Flow<List<RoadHazardDoc>> {
        val store = localStoreDao ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return kotlinx.coroutines.flow.flow {
            store.observeActiveHazards().collect { list ->
                emit(
                    list.map {
                        RoadHazardDoc(
                            id = it.id,
                            userId = "",
                            reporterAlias = it.reporterAlias,
                            hazardType = it.hazardType,
                            title = it.title,
                            description = it.description,
                            roadScope = it.roadScope,
                            severity = it.severity,
                            latitude = it.latitude,
                            longitude = it.longitude,
                            status = it.status,
                        )
                    },
                )
            }
        }
    }

    suspend fun saveLocalHazard(
        reporterAlias: String,
        hazardType: HazardType,
        title: String,
        description: String,
        roadScope: RoadScope,
        severity: Int,
        latitude: Double,
        longitude: Double,
    ) {
        localStoreDao?.insertHazard(
            LocalRoadHazardEntity(
                id = UUID.randomUUID().toString(),
                reporterAlias = reporterAlias,
                hazardType = hazardType.name,
                title = title,
                description = description,
                roadScope = roadScope.name,
                severity = severity.toLong(),
                latitude = latitude,
                longitude = longitude,
                status = "ACTIVE",
                createdAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun resolveLocalHazard(id: String) {
        localStoreDao?.resolveHazard(id)
    }

    fun observeLocalReviews(poiKey: String): Flow<List<PoiReviewDoc>> {
        val store = localStoreDao ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return kotlinx.coroutines.flow.flow {
            store.observeReviews(poiKey).collect { list ->
                emit(
                    list.map {
                        PoiReviewDoc(
                            id = it.id,
                            userId = "",
                            poiKey = it.poiKey,
                            poiName = it.poiName,
                            authorAlias = it.authorAlias,
                            rating = it.rating,
                            comment = it.comment,
                            parkingDifficulty = it.parkingDifficulty,
                            status = "PUBLISHED",
                        )
                    },
                )
            }
        }
    }

    suspend fun saveLocalReview(
        poiKey: String,
        poiName: String,
        authorAlias: String,
        rating: Int,
        comment: String,
        parkingDifficulty: ParkingDifficulty,
    ) {
        localStoreDao?.insertReview(
            LocalPoiReviewEntity(
                id = UUID.randomUUID().toString(),
                poiKey = poiKey,
                poiName = poiName,
                authorAlias = authorAlias,
                rating = rating.toLong(),
                comment = comment,
                parkingDifficulty = parkingDifficulty.name,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
    }

    fun toDomain(entity: CachedPoiEntity): PoiItem {
        val predicted = predictParkingDifficulty(entity.category, entity.baseParkingDifficulty)
        return PoiItem(
            id = entity.id,
            name = entity.name,
            category = entity.category,
            address = entity.address,
            latitude = entity.latitude,
            longitude = entity.longitude,
            openingHours = entity.openingHours,
            phone = entity.phone,
            parkingDifficulty = predicted,
            parkingNote = entity.parkingNote,
        )
    }

    companion object {
        fun predictParkingDifficulty(category: String, fallback: String): ParkingDifficulty {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val isPeakHour = hour in 11..14 || hour in 17..20
            return when {
                isPeakHour && (category.contains("Mal", ignoreCase = true) ||
                    category.contains("Stasiun", ignoreCase = true) ||
                    category.contains("Restoran", ignoreCase = true)) -> ParkingDifficulty.PADAT
                hour in 8..16 && category.contains("Rumah Sakit", ignoreCase = true) -> ParkingDifficulty.PADAT
                hour in 22..23 || hour in 0..6 -> ParkingDifficulty.MUDAH
                else -> ParkingDifficulty.entries.firstOrNull { it.name == fallback } ?: ParkingDifficulty.SEDANG
            }
        }

        private fun seedIndonesianPois(): List<CachedPoiEntity> {
            val now = System.currentTimeMillis()
            return listOf(
                CachedPoiEntity(
                    id = "seed_monas",
                    name = "Monumen Nasional (Monas)",
                    category = "Wisata & Landmark",
                    address = "Gambir, Jakarta Pusat, DKI Jakarta",
                    latitude = -6.175392,
                    longitude = 106.827153,
                    openingHours = "08:00 - 22:00 WIB",
                    phone = "(021) 3822255",
                    baseParkingDifficulty = ParkingDifficulty.SEDANG.name,
                    parkingNote = "Parkir resmi tersedia di Pelataran IRTI (Jalan Medan Merdeka Selatan).",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_gi",
                    name = "Grand Indonesia Shopping Town",
                    category = "Mal & Pusat Belanja",
                    address = "Jl. M.H. Thamrin No.1, Jakarta Pusat",
                    latitude = -6.195079,
                    longitude = 106.820911,
                    openingHours = "10:00 - 22:00 WIB",
                    phone = "(021) 23580001",
                    baseParkingDifficulty = ParkingDifficulty.PADAT.name,
                    parkingNote = "Gunakan akses parkir West Mall B1-B3 untuk antrean lebih singkat.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_gambir",
                    name = "Stasiun Gambir",
                    category = "Stasiun & Transit",
                    address = "Jl. Medan Merdeka Timur No.1, Jakarta Pusat",
                    latitude = -6.176655,
                    longitude = 106.830583,
                    openingHours = "24 Jam",
                    phone = "121",
                    baseParkingDifficulty = ParkingDifficulty.SEDANG.name,
                    parkingNote = "Drop-off Pintu Selatan relatif lebih lancar saat jam keberangkatan malam.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_rscm",
                    name = "RSUPN Dr. Cipto Mangunkusumo",
                    category = "Rumah Sakit",
                    address = "Jl. Pangeran Diponegoro No.71, Jakarta Pusat",
                    latitude = -6.197367,
                    longitude = 106.846888,
                    openingHours = "IGD 24 Jam",
                    phone = "(021) 1500135",
                    baseParkingDifficulty = ParkingDifficulty.PADAT.name,
                    parkingNote = "Gedung parkir bertingkat berada di sisi Jalan Kimia.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_spbu_thamrin",
                    name = "SPBU Pertamina Cikini",
                    category = "SPBU",
                    address = "Jl. Cikini Raya No.78, Menteng, Jakarta Pusat",
                    latitude = -6.191845,
                    longitude = 106.839420,
                    openingHours = "24 Jam",
                    phone = "135",
                    baseParkingDifficulty = ParkingDifficulty.MUDAH.name,
                    parkingNote = "Tersedia jalur khusus motor dan pengisian nitrogen.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_gedung_sate",
                    name = "Gedung Sate Bandung",
                    category = "Wisata & Landmark",
                    address = "Jl. Diponegoro No.22, Citarum, Bandung",
                    latitude = -6.902481,
                    longitude = 107.618810,
                    openingHours = "09:00 - 16:00 WIB",
                    phone = "(022) 4267753",
                    baseParkingDifficulty = ParkingDifficulty.SEDANG.name,
                    parkingNote = "Area parkir luas di sisi Lapangan Gasibu & Jl. Cilamaya.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_malioboro",
                    name = "Kawasan Malioboro Yogyakarta",
                    category = "Wisata & Belanja",
                    address = "Jl. Malioboro, Sosromenduran, Yogyakarta",
                    latitude = -7.792576,
                    longitude = 110.365843,
                    openingHours = "24 Jam",
                    phone = "(0274) 515865",
                    baseParkingDifficulty = ParkingDifficulty.PADAT.name,
                    parkingNote = "Gunakan Taman Parkir Abu Bakar Ali atau Beskalan.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_tunjungan",
                    name = "Tunjungan Plaza Surabaya",
                    category = "Mal & Pusat Belanja",
                    address = "Jl. Jenderal Basuki Rachmat No.8-12, Surabaya",
                    latitude = -7.262426,
                    longitude = 112.739380,
                    openingHours = "10:00 - 22:00 WIB",
                    phone = "(031) 5311088",
                    baseParkingDifficulty = ParkingDifficulty.PADAT.name,
                    parkingNote = "Gedung Parkir TP 5 & TP 6 terhubung langsung dengan lobi utama.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_binus_anggrek",
                    name = "BINUS University - Kampus Anggrek",
                    category = "Universitas & Kampus",
                    address = "Jl. Kebon Jeruk Raya No.27, Kemanggisan, Palmerah, Jakarta Barat",
                    latitude = -6.201880,
                    longitude = 106.781520,
                    openingHours = "07:00 - 21:00 WIB",
                    phone = "(021) 5345830",
                    baseParkingDifficulty = ParkingDifficulty.PADAT.name,
                    parkingNote = "Parkir motor & mobil tersedia di gedung parkir belakang dan area basement Kampus Anggrek.",
                    updatedAtMs = now,
                ),
                CachedPoiEntity(
                    id = "seed_binus_syahdan",
                    name = "BINUS University - Kampus Syahdan",
                    category = "Universitas & Kampus",
                    address = "Jl. K.H. Syahdan No.9, Kemanggisan, Palmerah, Jakarta Barat",
                    latitude = -6.200150,
                    longitude = 106.785480,
                    openingHours = "07:00 - 21:00 WIB",
                    phone = "(021) 5345830",
                    baseParkingDifficulty = ParkingDifficulty.PADAT.name,
                    parkingNote = "Akses jalan dua arah padat saat jam kuliah; parkir motor tersedia di sisi barat kampus.",
                    updatedAtMs = now,
                ),
            )
        }
    }
}
