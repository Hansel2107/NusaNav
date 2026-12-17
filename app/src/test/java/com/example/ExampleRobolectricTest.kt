package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.GeoPoint
import com.example.data.ParkingDifficulty
import com.example.data.PoiItem
import com.example.data.local.LocalPoiRepository
import com.example.data.remote.NusaNetworkRepository
import com.example.ui.i18n.nusaStringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NusaNav", appName)
    }

    @Test
    fun `parse coordinate queries accurately`() {
        val parsed = NusaNetworkRepository.parseCoordinatesOrNull("-6.175392, 106.827153")
        assertNotNull(parsed)
        assertEquals(-6.175392, parsed!!.latitude, 0.0001)
        assertEquals(106.827153, parsed.longitude, 0.0001)

        assertNull(NusaNetworkRepository.parseCoordinatesOrNull("Monas Jakarta"))
        assertNull(NusaNetworkRepository.parseCoordinatesOrNull("120.0, 200.0"))
    }

    @Test
    fun `translate OSRM maneuver into Indonesian and international voice instructions`() {
        val turnLeft = NusaNetworkRepository.translateOsmManeuverToIndonesian(
            type = "turn",
            modifier = "left",
            roadName = "Jl. M.H. Thamrin",
            exit = null,
        )
        assertEquals("Belok kiri ke Jl. M.H. Thamrin", turnLeft)

        val roundabout = NusaNetworkRepository.translateOsmManeuverToIndonesian(
            type = "roundabout",
            modifier = "",
            roadName = "Jl. Sudirman",
            exit = 2,
        )
        assertEquals("Di bundaran, ambil jalur keluar ke-2 ke Jl. Sudirman", roundabout)

        val arrive = NusaNetworkRepository.translateOsmManeuverToIndonesian(
            type = "arrive",
            modifier = "",
            roadName = "",
            exit = null,
        )
        assertEquals("Anda telah tiba di tujuan", arrive)

        val enRight = NusaNetworkRepository.translateOsmManeuver(
            type = "turn",
            modifier = "right",
            roadName = "5th Ave",
            exit = null,
            language = AppLanguage.EN,
        )
        assertEquals("Turn right onto 5th Ave", enRight)

        val jaArrive = NusaNetworkRepository.translateOsmManeuver(
            type = "arrive",
            modifier = "",
            roadName = "",
            exit = null,
            language = AppLanguage.JA,
        )
        assertEquals("目的地に到着しました", jaArrive)

        val arLeft = NusaNetworkRepository.translateOsmManeuver(
            type = "turn",
            modifier = "left",
            roadName = "King Fahd Rd",
            exit = null,
            language = AppLanguage.AR,
        )
        assertTrue(arLeft.contains("King Fahd Rd"))
    }

    @Test
    fun `all supported languages have populated UI string catalogs`() {
        AppLanguage.entries.forEach { lang ->
            val strings = nusaStringsFor(lang)
            assertTrue(strings.navMap.isNotBlank())
            assertTrue(strings.settingsTitle.isNotBlank())
            assertTrue(strings.searchHint.isNotBlank())
            assertTrue(strings.searchActionCd.isNotBlank())
            assertTrue(strings.searchNotFoundFmt.isNotBlank())
            assertTrue(strings.searchOfflineFmt.isNotBlank())
            assertTrue(strings.searchNetworkErrorMsg.isNotBlank())
            assertTrue(strings.startNavigationBtn.isNotBlank())
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = NusaNetworkRepository(context)
        assertNotNull(repo.hasInternetConnection())
        assertTrue(AppLanguage.AR.isRtl)
        val validPhotonLangs = setOf("default", "en", "de", "fr", "it")
        AppLanguage.entries.forEach { lang ->
            assertTrue(lang.photonLang in validPhotonLangs)
        }
    }

    @Test
    fun `search query expansion and local POI matching find Binus Anggrek`() {
        val variants = NusaNetworkRepository.expandIndonesianSearchQueries("binus anggrek")
        assertTrue(variants.any { it.contains("Bina Nusantara", ignoreCase = true) })

        val samplePois = listOf(
            PoiItem(
                id = "seed_monas",
                name = "Monumen Nasional (Monas)",
                category = "Wisata & Landmark",
                address = "Gambir, Jakarta Pusat",
                latitude = -6.175392,
                longitude = 106.827153,
                openingHours = "08:00 - 22:00",
                phone = "-",
                parkingDifficulty = ParkingDifficulty.SEDANG,
                parkingNote = "",
            ),
            PoiItem(
                id = "seed_binus_anggrek",
                name = "BINUS University - Kampus Anggrek",
                category = "Universitas & Kampus",
                address = "Jl. Kebon Jeruk Raya No.27, Kemanggisan, Jakarta Barat",
                latitude = -6.201880,
                longitude = 106.781520,
                openingHours = "07:00 - 21:00",
                phone = "(021) 5345830",
                parkingDifficulty = ParkingDifficulty.PADAT,
                parkingNote = "",
            ),
        )
        val matches = NusaNetworkRepository.matchLocalPois("binus anggrek", samplePois)
        assertEquals(1, matches.size)
        assertTrue(matches.first().title.contains("BINUS", ignoreCase = true))
        assertEquals(-6.201880, matches.first().latitude, 0.001)
    }

    @Test
    fun `bearing degrees returns 180 when heading due south`() {
        val north = GeoPoint(-6.175392, 106.827153)
        val dueSouth = GeoPoint(-6.215392, 106.827153)
        val bearing = NusaNetworkRepository.bearingDegrees(north, dueSouth)
        assertEquals(180f, bearing, 0.5f)
    }

    @Test
    fun `haversine distance and parking prediction behave reasonably`() {
        val monas = GeoPoint(-6.175392, 106.827153)
        val bundaranHi = GeoPoint(-6.194957, 106.823057)
        val meters = NusaNetworkRepository.haversineMeters(monas, bundaranHi)
        assertTrue(meters in 2000.0..2500.0)

        val predicted = LocalPoiRepository.predictParkingDifficulty("SPBU", ParkingDifficulty.MUDAH.name)
        assertNotNull(predicted)
    }

    @Test
    fun `realistic ETA differs properly across vehicle modes even with identical OSRM duration`() {
        val distanceMeters = 22_500.0
        val osrmCarFreeFlowSec = 1_380.0
        val steps = 18

        val motorSec = NusaNetworkRepository.estimateRealisticTravelSeconds(
            distanceMeters = distanceMeters,
            osrmDurationSeconds = osrmCarFreeFlowSec,
            stepCount = steps,
            vehicleMode = com.example.data.VehicleMode.MOTOR,
            widthFilter = com.example.data.RoadWidthFilter.SEMUA,
            hazardsOnRoute = 0,
            avoidTolls = false,
            localHour24 = 12,
        )
        val carSec = NusaNetworkRepository.estimateRealisticTravelSeconds(
            distanceMeters = distanceMeters,
            osrmDurationSeconds = osrmCarFreeFlowSec,
            stepCount = steps,
            vehicleMode = com.example.data.VehicleMode.MOBIL,
            widthFilter = com.example.data.RoadWidthFilter.SEMUA,
            hazardsOnRoute = 0,
            avoidTolls = false,
            localHour24 = 12,
        )
        val transitSec = NusaNetworkRepository.estimateRealisticTravelSeconds(
            distanceMeters = distanceMeters,
            osrmDurationSeconds = osrmCarFreeFlowSec,
            stepCount = steps,
            vehicleMode = com.example.data.VehicleMode.TRANSIT,
            widthFilter = com.example.data.RoadWidthFilter.SEMUA,
            hazardsOnRoute = 0,
            avoidTolls = false,
            localHour24 = 12,
        )
        val walkSec = NusaNetworkRepository.estimateRealisticTravelSeconds(
            distanceMeters = distanceMeters,
            osrmDurationSeconds = osrmCarFreeFlowSec,
            stepCount = steps,
            vehicleMode = com.example.data.VehicleMode.JALAN_KAKI,
            widthFilter = com.example.data.RoadWidthFilter.SEMUA,
            hazardsOnRoute = 0,
            avoidTolls = false,
            localHour24 = 12,
        )

        assertTrue(motorSec < carSec)
        assertTrue(carSec < transitSec)
        assertTrue(transitSec < walkSec)
        assertTrue("Expected walking > 4 hours for 22.5km", walkSec > 14_400.0)
        assertTrue("Expected car >= 35 min in urban corridor", carSec >= 2_100.0)

        val idStrings = nusaStringsFor(AppLanguage.ID)
        assertEquals("45 menit", idStrings.formatEtaDuration(45 * 60.0))
        assertEquals("1 jam 15 mnt", idStrings.formatEtaDuration(75 * 60.0))

        val enStrings = nusaStringsFor(AppLanguage.EN)
        assertEquals("2 hr", enStrings.formatEtaDuration(120 * 60.0))
    }

    @Test
    fun `overpass query builder and 15m deduplication preserve multiple branches`() {
        val regex = NusaNetworkRepository.keywordToOverpassRegex("Minimarket")
        assertTrue(regex.contains("convenience|supermarket", ignoreCase = true))

        val ql = NusaNetworkRepository.buildOverpassPoiQuery(
            keyword = "Indomaret",
            lat = -6.20188,
            lon = 106.78152,
            radiusMeters = 4000,
        )
        assertTrue(ql.contains("out center 60;"))
        assertTrue(ql.contains("""node["name"~"""))
        assertTrue(ql.contains("""way["brand"~"""))
        assertTrue(ql.contains("around:4000,-6.20188,106.78152"))

        val origin = GeoPoint(-6.20188, 106.78152)
        val branchA = com.example.data.SearchSuggestion(
            id = "a",
            title = "Indomaret Kemanggisan",
            subtitle = "Jl. Kebon Jeruk",
            latitude = -6.20200,
            longitude = 106.78200,
            category = "Convenience",
        )
        val branchADup = branchA.copy(id = "a_dup", latitude = -6.20204, longitude = 106.78203)
        val branchB = branchA.copy(
            id = "b",
            title = "Indomaret Rawa Belong",
            latitude = -6.20550,
            longitude = 106.78450,
        )

        val deduped = NusaNetworkRepository.deduplicateByRadius(
            items = listOf(branchA, branchADup, branchB),
            origin = origin,
            minMeters = 15.0,
        )
        assertEquals(2, deduped.size)
        assertNotNull(deduped.first().distanceMeters)
    }

    @Test
    fun `traffic report converts to road hazard doc and walking profile uses walking`() {
        assertEquals("walking", com.example.data.VehicleMode.JALAN_KAKI.osrmProfile)

        val report = com.example.data.TrafficReportDoc(
            id = "rep_123",
            userId = "uid_1",
            reporterAlias = "Budi",
            reportType = com.example.data.HazardType.KECELAKAAN.name,
            title = "Kecelakaan di Tol",
            description = "Lajur kanan padat",
            latitude = -6.21,
            longitude = 106.82,
            status = "ACTIVE",
        )
        val hazard = report.toRoadHazardDoc()
        assertEquals("tr_rep_123", hazard.id)
        assertEquals("uid_1", hazard.userId)
        assertEquals(com.example.data.HazardType.KECELAKAAN.name, hazard.hazardType)
        assertEquals(3L, hazard.severity)
        assertEquals("ACTIVE", hazard.status)
    }

    @Test
    fun `NusaNav core repositories and ViewModel initialize cleanly on startup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roomDb = com.example.data.local.NusaRoomDatabase.getInstance(context)
        val localRepo = LocalPoiRepository(roomDb.cachedPoiDao(), roomDb.localUserStoreDao())
        val prefsRepo = com.example.data.local.NusaPreferencesRepository(context)
        val networkRepo = NusaNetworkRepository(context)

        val vm = com.example.ui.NusaNavViewModel(
            firestoreRepo = null,
            networkRepo = networkRepo,
            localPoiRepo = localRepo,
            prefsRepo = prefsRepo,
            currentUserId = "",
            userDisplayName = "Pengguna",
        )
        assertNotNull(vm.uiState.value)
        assertNotNull(vm.preferences.value)

        vm.onSearchQueryChanged("Binus")
        assertEquals("Binus", vm.uiState.value.searchQuery)
        vm.clearSearch()
        assertEquals("", vm.uiState.value.searchQuery)
    }

    @Test
    fun `transit planner routes Monas to Binus Anggrek, Blok M, Alam Sutera, and Bandung with valid legs`() {
        val monas = GeoPoint(-6.175392, 106.827153)
        val binusAnggrek = GeoPoint(-6.201880, 106.781520)
        val blokM = GeoPoint(-6.2443, 106.7982)
        val binusAlamSutera = GeoPoint(-6.2235, 106.6491)
        val bandung = GeoPoint(-6.9175, 107.6191)

        // 1. Monas -> BINUS Anggrek
        val angrekRoutes = com.example.data.remote.NusaTransitPlanner.buildTransitRoutes(
            origin = monas,
            destination = binusAnggrek,
            originLabel = "Monas",
            destinationLabel = "BINUS Anggrek",
            nearbyOriginOsmStops = emptyList(),
            nearbyDestOsmStops = emptyList(),
            baseAqi = 68,
            basePm25 = 18.0,
            language = AppLanguage.ID,
        )
        assertTrue(angrekRoutes.isNotEmpty())
        angrekRoutes.forEach { route ->
            assertTrue(route.transitLegs.isNotEmpty())
            assertTrue(route.points.size >= 2)
            assertNotNull(route.totalFareRupiah)
            assertTrue(route.totalFareRupiah!! >= 0)
            assertEquals(route.transitLegs.size, route.steps.size)
            route.transitLegs.forEach { leg ->
                assertTrue(leg.lineName.isNotBlank())
                assertTrue(leg.fromStopName.isNotBlank())
                assertTrue(leg.toStopName.isNotBlank())
                assertTrue(leg.points.size >= 2)
                assertTrue(leg.durationSeconds > 0.0)
            }
        }

        // 2. Monas -> Blok M (expects MRT Jakarta or TransJakarta Koridor 1)
        val blokMRoutes = com.example.data.remote.NusaTransitPlanner.buildTransitRoutes(
            origin = monas,
            destination = blokM,
            originLabel = "Monas",
            destinationLabel = "Blok M",
            nearbyOriginOsmStops = emptyList(),
            nearbyDestOsmStops = emptyList(),
            baseAqi = 55,
            basePm25 = 14.0,
            language = AppLanguage.ID,
        )
        assertTrue(blokMRoutes.isNotEmpty())
        val usesMrtOrTj = blokMRoutes.any { opt ->
            opt.transitLegs.any {
                it.mode == com.example.data.TransitModeType.MRT ||
                    it.mode == com.example.data.TransitModeType.TRANSJAKARTA
            }
        }
        assertTrue("Expected MRT or TransJakarta for Monas -> Blok M", usesMrtOrTj)

        // 3. Monas -> BINUS Alam Sutera (expects TJ S11 or KRL)
        val alsutRoutes = com.example.data.remote.NusaTransitPlanner.buildTransitRoutes(
            origin = monas,
            destination = binusAlamSutera,
            originLabel = "Monas",
            destinationLabel = "BINUS Alam Sutera",
            nearbyOriginOsmStops = emptyList(),
            nearbyDestOsmStops = emptyList(),
            baseAqi = 60,
            basePm25 = 16.0,
            language = AppLanguage.ID,
        )
        assertTrue(alsutRoutes.isNotEmpty())
        assertTrue(alsutRoutes.any { opt ->
            opt.transitLegs.any {
                it.mode == com.example.data.TransitModeType.TRANSJAKARTA ||
                    it.mode == com.example.data.TransitModeType.KRL
            }
        })

        // 4. Intercity Jakarta -> Bandung (expects Kereta Api / Whoosh)
        val bandungRoutes = com.example.data.remote.NusaTransitPlanner.buildTransitRoutes(
            origin = monas,
            destination = bandung,
            originLabel = "Jakarta",
            destinationLabel = "Bandung",
            nearbyOriginOsmStops = emptyList(),
            nearbyDestOsmStops = emptyList(),
            baseAqi = 45,
            basePm25 = 11.0,
            language = AppLanguage.ID,
        )
        assertTrue(bandungRoutes.isNotEmpty())
        assertTrue(bandungRoutes.any { opt ->
            opt.transitLegs.any { it.mode == com.example.data.TransitModeType.KERETA }
        })

        // 5. Outside Jabodetabek regional OSM fallback (Yogyakarta)
        val malioboro = GeoPoint(-7.7926, 110.3658)
        val prambanan = GeoPoint(-7.7520, 110.4915)
        val jogjaRoutes = com.example.data.remote.NusaTransitPlanner.buildTransitRoutes(
            origin = malioboro,
            destination = prambanan,
            originLabel = "Malioboro",
            destinationLabel = "Prambanan",
            nearbyOriginOsmStops = listOf(
                com.example.data.remote.OsmTransitStop(
                    name = "Halte TransJogja Malioboro 1",
                    point = GeoPoint(-7.7931, 110.3659),
                    kind = com.example.data.TransitModeType.TRANSJAKARTA,
                ),
            ),
            nearbyDestOsmStops = listOf(
                com.example.data.remote.OsmTransitStop(
                    name = "Halte TransJogja Prambanan",
                    point = GeoPoint(-7.7540, 110.4900),
                    kind = com.example.data.TransitModeType.TRANSJAKARTA,
                ),
            ),
            baseAqi = 42,
            basePm25 = 10.0,
            language = AppLanguage.ID,
        )
        assertTrue(jogjaRoutes.isNotEmpty())
        assertTrue(jogjaRoutes.first().transitLegs.any { it.fromStopName.contains("Malioboro") })
    }

    @Test
    fun `every JakLingko leg includes explicit route number and road segments classify traffic colors`() {
        val monas = GeoPoint(-6.175392, 106.827153)
        val alamSutera = GeoPoint(-6.2235, 106.6491)
        val bandung = GeoPoint(-6.9175, 107.6191)

        val allRoutes = com.example.data.remote.NusaTransitPlanner.buildTransitRoutes(
            origin = monas,
            destination = alamSutera,
            originLabel = "Monas",
            destinationLabel = "Alam Sutera",
            language = AppLanguage.ID,
        ) + com.example.data.remote.NusaTransitPlanner.buildTransitRoutes(
            origin = monas,
            destination = bandung,
            originLabel = "Jakarta",
            destinationLabel = "Bandung",
            language = AppLanguage.ID,
        )

        val jakLegs = allRoutes.flatMap { it.transitLegs }
            .filter { it.mode == com.example.data.TransitModeType.JAKLINGKO }
        assertTrue("Expected at least one JakLingko leg", jakLegs.isNotEmpty())
        val numberedJakRegex = Regex("""^JAK\s+\d+[A-Z]?$""")
        jakLegs.forEach { leg ->
            assertTrue(
                "Expected numbered JAK code like 'JAK 56', got '${leg.lineCode}'",
                numberedJakRegex.matches(leg.lineCode),
            )
        }

        // Verify road traffic segments detect MACET near hazards and LANCAR on fast open road
        val roadPoints = (0..15).map { idx ->
            GeoPoint(-6.18 - idx * 0.002, 106.82 + idx * 0.002)
        }
        val fastStep = com.example.data.remote.OsrmStep(
            distance = 5000.0,
            duration = 360.0, // 50 km/h
            maneuver = com.example.data.remote.OsrmManeuver(location = listOf(106.82, -6.18)),
        )
        val hazardMid = com.example.data.RoadHazardDoc(
            id = "hz_1",
            userId = "u1",
            hazardType = com.example.data.HazardType.MACET_PADAT.name,
            title = "Macet Total",
            latitude = roadPoints[10].latitude,
            longitude = roadPoints[10].longitude,
            severity = 3L,
            status = "ACTIVE",
        )
        val segments = NusaNetworkRepository.buildRouteTrafficSegments(
            geoPoints = roadPoints,
            rawSteps = listOf(fastStep),
            activeHazards = listOf(hazardMid),
            vehicleMode = com.example.data.VehicleMode.MOBIL,
            localHour24 = 12,
        )
        assertTrue(segments.isNotEmpty())
        assertTrue(
            "Expected LANCAR segment on fast stretch",
            segments.any { it.level == com.example.data.TrafficLevel.LANCAR },
        )
        assertTrue(
            "Expected MACET segment near hazard",
            segments.any { it.level == com.example.data.TrafficLevel.MACET },
        )
    }
}


