package com.example.data.remote

import com.example.data.AppLanguage
import com.example.data.GeoPoint
import com.example.data.RouteOption
import com.example.data.RouteStep
import com.example.data.TrafficLevel
import com.example.data.TransitLeg
import com.example.data.TransitModeType
import java.util.PriorityQueue
import kotlin.math.roundToInt

data class OsmTransitStop(
    val name: String,
    val point: GeoPoint,
    val kind: TransitModeType,
    val routeRef: String? = null,
)

private data class TransitNode(
    val id: String,
    val name: String,
    val point: GeoPoint,
    val mode: TransitModeType,
)

private data class TransitLineDef(
    val id: String,
    val mode: TransitModeType,
    val lineName: String,
    val lineCode: String,
    val colorHex: String,
    val avgSpeedMs: Double,
    val baseFareRupiah: Int,
    val departureInfo: String,
    val stops: List<TransitNode>,
)

private data class GraphEdge(
    val toNodeId: String,
    val lineId: String?, // null = walking transfer between hubs
    val costSeconds: Double,
    val distanceMeters: Double,
)

private data class PathStep(
    val fromNodeId: String,
    val toNodeId: String,
    val lineId: String?,
    val durationSec: Double,
    val distanceMeters: Double,
)

object NusaTransitPlanner {

    private val krlBogor = TransitLineDef(
        id = "KRL_B",
        mode = TransitModeType.KRL,
        lineName = "KRL Lin Bogor",
        lineCode = "KRL B",
        colorHex = "#DC2626",
        avgSpeedMs = 11.5,
        baseFareRupiah = 3000,
        departureInfo = "Setiap 5–8 menit",
        stops = listOf(
            TransitNode("krl_kota", "Stasiun Jakarta Kota", GeoPoint(-6.1376, 106.8146), TransitModeType.KRL),
            TransitNode("krl_juanda", "Stasiun Juanda", GeoPoint(-6.1669, 106.8304), TransitModeType.KRL),
            TransitNode("krl_gondangdia", "Stasiun Gondangdia", GeoPoint(-6.1859, 106.8325), TransitModeType.KRL),
            TransitNode("krl_cikini", "Stasiun Cikini", GeoPoint(-6.1986, 106.8414), TransitModeType.KRL),
            TransitNode("krl_manggarai", "Stasiun Manggarai", GeoPoint(-6.2099, 106.8502), TransitModeType.KRL),
            TransitNode("krl_tebet", "Stasiun Tebet", GeoPoint(-6.2261, 106.8583), TransitModeType.KRL),
            TransitNode("krl_cawang", "Stasiun Cawang", GeoPoint(-6.2426, 106.8587), TransitModeType.KRL),
            TransitNode("krl_kalibata", "Stasiun Duren Kalibata", GeoPoint(-6.2553, 106.8551), TransitModeType.KRL),
            TransitNode("krl_ps_minggu", "Stasiun Pasar Minggu", GeoPoint(-6.2844, 106.8445), TransitModeType.KRL),
            TransitNode("krl_ui", "Stasiun Universitas Indonesia", GeoPoint(-6.3607, 106.8317), TransitModeType.KRL),
            TransitNode("krl_depok", "Stasiun Depok", GeoPoint(-6.4049, 106.8172), TransitModeType.KRL),
            TransitNode("krl_bogor", "Stasiun Bogor", GeoPoint(-6.5955, 106.7905), TransitModeType.KRL),
        ),
    )

    private val krlCikarang = TransitLineDef(
        id = "KRL_C",
        mode = TransitModeType.KRL,
        lineName = "KRL Lin Cikarang",
        lineCode = "KRL C",
        colorHex = "#0EA5E9",
        avgSpeedMs = 11.2,
        baseFareRupiah = 3000,
        departureInfo = "Setiap 8–12 menit",
        stops = listOf(
            TransitNode("krl_duri", "Stasiun Duri", GeoPoint(-6.1553, 106.8012), TransitModeType.KRL),
            TransitNode("krl_tanah_abang", "Stasiun Tanah Abang", GeoPoint(-6.1859, 106.8109), TransitModeType.KRL),
            TransitNode("krl_karet", "Stasiun Karet", GeoPoint(-6.2007, 106.8159), TransitModeType.KRL),
            TransitNode("krl_sudirman", "Stasiun Sudirman", GeoPoint(-6.2023, 106.8235), TransitModeType.KRL),
            TransitNode("krl_manggarai", "Stasiun Manggarai", GeoPoint(-6.2099, 106.8502), TransitModeType.KRL),
            TransitNode("krl_jatinegara", "Stasiun Jatinegara", GeoPoint(-6.2151, 106.8704), TransitModeType.KRL),
            TransitNode("krl_klender", "Stasiun Klender", GeoPoint(-6.2133, 106.8998), TransitModeType.KRL),
            TransitNode("krl_cakung", "Stasiun Cakung", GeoPoint(-6.2192, 106.9522), TransitModeType.KRL),
            TransitNode("krl_bekasi", "Stasiun Bekasi", GeoPoint(-6.2363, 106.9993), TransitModeType.KRL),
            TransitNode("krl_cikarang", "Stasiun Cikarang", GeoPoint(-6.2554, 107.1453), TransitModeType.KRL),
        ),
    )

    private val krlRangkasbitung = TransitLineDef(
        id = "KRL_R",
        mode = TransitModeType.KRL,
        lineName = "KRL Lin Rangkasbitung",
        lineCode = "KRL R",
        colorHex = "#16A34A",
        avgSpeedMs = 12.2,
        baseFareRupiah = 3000,
        departureInfo = "Setiap 10–15 menit",
        stops = listOf(
            TransitNode("krl_tanah_abang", "Stasiun Tanah Abang", GeoPoint(-6.1859, 106.8109), TransitModeType.KRL),
            TransitNode("krl_palmerah", "Stasiun Palmerah", GeoPoint(-6.2073, 106.7975), TransitModeType.KRL),
            TransitNode("krl_kebayoran", "Stasiun Kebayoran", GeoPoint(-6.2371, 106.7824), TransitModeType.KRL),
            TransitNode("krl_pd_ranji", "Stasiun Pondok Ranji", GeoPoint(-6.2738, 106.7443), TransitModeType.KRL),
            TransitNode("krl_jurangmangu", "Stasiun Jurangmangu", GeoPoint(-6.2886, 106.7289), TransitModeType.KRL),
            TransitNode("krl_sudimara", "Stasiun Sudimara", GeoPoint(-6.2974, 106.7064), TransitModeType.KRL),
            TransitNode("krl_rawa_buntu", "Stasiun Rawa Buntu", GeoPoint(-6.3149, 106.6766), TransitModeType.KRL),
            TransitNode("krl_serpong", "Stasiun Serpong", GeoPoint(-6.3204, 106.6656), TransitModeType.KRL),
            TransitNode("krl_cisauk", "Stasiun Cisauk", GeoPoint(-6.3245, 106.6413), TransitModeType.KRL),
        ),
    )

    private val krlTangerang = TransitLineDef(
        id = "KRL_T",
        mode = TransitModeType.KRL,
        lineName = "KRL Lin Tangerang",
        lineCode = "KRL T",
        colorHex = "#92400E",
        avgSpeedMs = 11.4,
        baseFareRupiah = 3000,
        departureInfo = "Setiap 12–15 menit",
        stops = listOf(
            TransitNode("krl_duri", "Stasiun Duri", GeoPoint(-6.1553, 106.8012), TransitModeType.KRL),
            TransitNode("krl_grogol", "Stasiun Grogol", GeoPoint(-6.1618, 106.7889), TransitModeType.KRL),
            TransitNode("krl_pesing", "Stasiun Pesing", GeoPoint(-6.1611, 106.7717), TransitModeType.KRL),
            TransitNode("krl_rawa_buaya", "Stasiun Rawa Buaya", GeoPoint(-6.1628, 106.7232), TransitModeType.KRL),
            TransitNode("krl_kalideres", "Stasiun Kalideres", GeoPoint(-6.1653, 106.7042), TransitModeType.KRL),
            TransitNode("krl_batu_ceper", "Stasiun Batu Ceper", GeoPoint(-6.1707, 106.6647), TransitModeType.KRL),
            TransitNode("krl_tangerang", "Stasiun Tangerang", GeoPoint(-6.1764, 106.6317), TransitModeType.KRL),
        ),
    )

    private val mrtNorthSouth = TransitLineDef(
        id = "MRT_M",
        mode = TransitModeType.MRT,
        lineName = "MRT Jakarta (Lin Utara–Selatan)",
        lineCode = "MRT M",
        colorHex = "#0284C7",
        avgSpeedMs = 13.5,
        baseFareRupiah = 4000,
        departureInfo = "Setiap 5 menit",
        stops = listOf(
            TransitNode("mrt_bundaran_hi", "Stasiun MRT Bundaran HI", GeoPoint(-6.1919, 106.8230), TransitModeType.MRT),
            TransitNode("mrt_dukuh_atas", "Stasiun MRT Dukuh Atas BNI", GeoPoint(-6.2008, 106.8228), TransitModeType.MRT),
            TransitNode("mrt_setiabudi", "Stasiun MRT Setiabudi Astra", GeoPoint(-6.2089, 106.8216), TransitModeType.MRT),
            TransitNode("mrt_benhil", "Stasiun MRT Bendungan Hilir", GeoPoint(-6.2150, 106.8180), TransitModeType.MRT),
            TransitNode("mrt_istora", "Stasiun MRT Istora Mandiri", GeoPoint(-6.2225, 106.8087), TransitModeType.MRT),
            TransitNode("mrt_senayan", "Stasiun MRT Senayan Mastercard", GeoPoint(-6.2266, 106.8024), TransitModeType.MRT),
            TransitNode("mrt_asean", "Stasiun MRT ASEAN", GeoPoint(-6.2389, 106.7985), TransitModeType.MRT),
            TransitNode("mrt_blok_m", "Stasiun MRT Blok M BCA", GeoPoint(-6.2443, 106.7982), TransitModeType.MRT),
            TransitNode("mrt_cipete", "Stasiun MRT Cipete Raya", GeoPoint(-6.2784, 106.7973), TransitModeType.MRT),
            TransitNode("mrt_lebak_bulus", "Stasiun MRT Lebak Bulus Grab", GeoPoint(-6.2895, 106.7749), TransitModeType.MRT),
        ),
    )

    private val lrtJabodebek = TransitLineDef(
        id = "LRT_BK",
        mode = TransitModeType.LRT,
        lineName = "LRT Jabodebek",
        lineCode = "LRT",
        colorHex = "#D97706",
        avgSpeedMs = 13.0,
        baseFareRupiah = 5000,
        departureInfo = "Setiap 8–10 menit",
        stops = listOf(
            TransitNode("lrt_dukuh_atas", "Stasiun LRT Dukuh Atas", GeoPoint(-6.2041, 106.8242), TransitModeType.LRT),
            TransitNode("lrt_rasuna", "Stasiun LRT Rasuna Said", GeoPoint(-6.2219, 106.8325), TransitModeType.LRT),
            TransitNode("lrt_kuningan", "Stasiun LRT Kuningan", GeoPoint(-6.2292, 106.8333), TransitModeType.LRT),
            TransitNode("lrt_pancoran", "Stasiun LRT Pancoran", GeoPoint(-6.2421, 106.8371), TransitModeType.LRT),
            TransitNode("lrt_cawang", "Stasiun LRT Cawang", GeoPoint(-6.2462, 106.8732), TransitModeType.LRT),
            TransitNode("lrt_halim", "Stasiun LRT Halim (Whoosh)", GeoPoint(-6.2454, 106.8858), TransitModeType.LRT),
            TransitNode("lrt_bekasi_barat", "Stasiun LRT Bekasi Barat", GeoPoint(-6.2528, 106.9906), TransitModeType.LRT),
        ),
    )

    private val tjKoridor1 = TransitLineDef(
        id = "TJ_1",
        mode = TransitModeType.TRANSJAKARTA,
        lineName = "TransJakarta Koridor 1 (Blok M – Kota)",
        lineCode = "TJ 1",
        colorHex = "#1D4ED8",
        avgSpeedMs = 7.2,
        baseFareRupiah = 3500,
        departureInfo = "Setiap 3–6 menit",
        stops = listOf(
            TransitNode("tj_kota", "Halte Kota", GeoPoint(-6.1378, 106.8141), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_harmoni", "Halte Harmoni", GeoPoint(-6.1684, 106.8206), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_monas", "Halte Monas", GeoPoint(-6.1763, 106.8229), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_thamrin", "Halte M.H. Thamrin", GeoPoint(-6.1872, 106.8235), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_bundaran_hi", "Halte Bundaran HI Astra", GeoPoint(-6.1935, 106.8231), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_dukuh_atas", "Halte Dukuh Atas", GeoPoint(-6.2010, 106.8231), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_semanggi", "Halte Karet / Semanggi", GeoPoint(-6.2202, 106.8138), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_gbk", "Halte Gelora Bung Karno", GeoPoint(-6.2240, 106.8054), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_csW", "Halte CSW / ASEAN", GeoPoint(-6.2389, 106.7985), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_blok_m", "Terminal / Halte Blok M", GeoPoint(-6.2435, 106.8012), TransitModeType.TRANSJAKARTA),
        ),
    )

    private val tjKoridor8 = TransitLineDef(
        id = "TJ_8",
        mode = TransitModeType.TRANSJAKARTA,
        lineName = "TransJakarta Koridor 8 (Lebak Bulus – Pasar Baru)",
        lineCode = "TJ 8",
        colorHex = "#1D4ED8",
        avgSpeedMs = 6.9,
        baseFareRupiah = 3500,
        departureInfo = "Setiap 6–10 menit",
        stops = listOf(
            TransitNode("tj_harmoni", "Halte Harmoni", GeoPoint(-6.1684, 106.8206), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_grogol", "Halte Grogol Reformasi", GeoPoint(-6.1666, 106.7902), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_tanjung_duren", "Halte Tanjung Duren", GeoPoint(-6.1748, 106.7907), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_kebon_jeruk", "Halte Kebon Jeruk", GeoPoint(-6.1912, 106.7685), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_pos_pengumben", "Halte Pos Pengumben", GeoPoint(-6.2185, 106.7647), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_kebayoran_lama", "Halte Kebayoran", GeoPoint(-6.2385, 106.7834), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_pondok_indah", "Halte Pondok Indah", GeoPoint(-6.2654, 106.7837), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_lebak_bulus", "Halte Lebak Bulus", GeoPoint(-6.2893, 106.7745), TransitModeType.TRANSJAKARTA),
        ),
    )

    private val tjKoridor9 = TransitLineDef(
        id = "TJ_9",
        mode = TransitModeType.TRANSJAKARTA,
        lineName = "TransJakarta Koridor 9 (Pluit – Pinang Ranti)",
        lineCode = "TJ 9",
        colorHex = "#1D4ED8",
        avgSpeedMs = 7.1,
        baseFareRupiah = 3500,
        departureInfo = "Setiap 5–9 menit",
        stops = listOf(
            TransitNode("tj_pluit", "Halte Pluit", GeoPoint(-6.1243, 106.7924), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_grogol", "Halte Grogol Reformasi", GeoPoint(-6.1666, 106.7902), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_slipi_kemanggisan", "Halte Kemanggisan / Slipi", GeoPoint(-6.1897, 106.7977), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_slipi_petamburan", "Halte Petamburan", GeoPoint(-6.2016, 106.8000), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_semanggi", "Halte Karet / Semanggi", GeoPoint(-6.2202, 106.8138), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_pancoran", "Halte Pancoran", GeoPoint(-6.2432, 106.8371), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_cawang", "Halte Cawang Sentral", GeoPoint(-6.2470, 106.8675), TransitModeType.TRANSJAKARTA),
        ),
    )

    private val tjSerpongS11 = TransitLineDef(
        id = "TJ_S11",
        mode = TransitModeType.TRANSJAKARTA,
        lineName = "TransJakarta S11 (Grogol – Alam Sutera – BSD)",
        lineCode = "TJ S11",
        colorHex = "#1D4ED8",
        avgSpeedMs = 8.4,
        baseFareRupiah = 3500,
        departureInfo = "Setiap 12–18 menit",
        stops = listOf(
            TransitNode("tj_grogol", "Halte Grogol Reformasi", GeoPoint(-6.1666, 106.7902), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_slipi_kemanggisan", "Halte Kemanggisan / Slipi", GeoPoint(-6.1897, 106.7977), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_kebon_jeruk_tol", "Halte Tol Kebon Jeruk", GeoPoint(-6.1912, 106.7536), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_alam_sutera", "Halte Flavor Bliss / Alam Sutera", GeoPoint(-6.2414, 106.6525), TransitModeType.TRANSJAKARTA),
            TransitNode("tj_bsd", "Terminal BSD City / The Breeze", GeoPoint(-6.3016, 106.6536), TransitModeType.TRANSJAKARTA),
        ),
    )

    private val jakLingkoRoutes = listOf(
        TransitLineDef(
            id = "JAK_56",
            mode = TransitModeType.JAKLINGKO,
            lineName = "JakLingko JAK-56 (Grogol – Kemanggisan – Srengseng)",
            lineCode = "JAK 56",
            colorHex = "#0D9488",
            avgSpeedMs = 5.4,
            baseFareRupiah = 0,
            departureInfo = "Setiap 5–8 menit",
            stops = listOf(
                TransitNode("jak_grogol", "Terminal Grogol", GeoPoint(-6.1666, 106.7902), TransitModeType.JAKLINGKO),
                TransitNode("jak_binus_anggrek", "Halte BINUS Kampus Anggrek", GeoPoint(-6.2018, 106.7815), TransitModeType.JAKLINGKO),
                TransitNode("jak_rawa_belong", "Simpang Rawa Belong", GeoPoint(-6.2088, 106.7764), TransitModeType.JAKLINGKO),
                TransitNode("jak_palmerah", "Stasiun Palmerah (Mikrotrans)", GeoPoint(-6.2073, 106.7975), TransitModeType.JAKLINGKO),
            ),
        ),
        TransitLineDef(
            id = "JAK_11",
            mode = TransitModeType.JAKLINGKO,
            lineName = "JakLingko JAK-11 (Tanah Abang – Kebayoran Lama)",
            lineCode = "JAK 11",
            colorHex = "#0D9488",
            avgSpeedMs = 5.2,
            baseFareRupiah = 0,
            departureInfo = "Setiap 5–10 menit",
            stops = listOf(
                TransitNode("jak_tanah_abang", "Stasiun Tanah Abang (JakLingko)", GeoPoint(-6.1859, 106.8109), TransitModeType.JAKLINGKO),
                TransitNode("jak_palmerah", "Stasiun Palmerah (Mikrotrans)", GeoPoint(-6.2073, 106.7975), TransitModeType.JAKLINGKO),
                TransitNode("jak_binus_anggrek", "Halte BINUS Kampus Anggrek", GeoPoint(-6.2018, 106.7815), TransitModeType.JAKLINGKO),
                TransitNode("jak_kebayoran", "Pasar Kebayoran Lama", GeoPoint(-6.2371, 106.7824), TransitModeType.JAKLINGKO),
            ),
        ),
        TransitLineDef(
            id = "JAK_10",
            mode = TransitModeType.JAKLINGKO,
            lineName = "JakLingko JAK-10 (Tanah Abang – Kota via Monas)",
            lineCode = "JAK 10",
            colorHex = "#0D9488",
            avgSpeedMs = 5.3,
            baseFareRupiah = 0,
            departureInfo = "Setiap 6–10 menit",
            stops = listOf(
                TransitNode("jak_tanah_abang", "Stasiun Tanah Abang (JakLingko)", GeoPoint(-6.1859, 106.8109), TransitModeType.JAKLINGKO),
                TransitNode("jak_monas", "Balai Kota / Monas Selatan", GeoPoint(-6.1799, 106.8279), TransitModeType.JAKLINGKO),
                TransitNode("jak_juanda", "Stasiun Juanda (JakLingko)", GeoPoint(-6.1669, 106.8304), TransitModeType.JAKLINGKO),
                TransitNode("jak_kota", "Museum Fatahillah / Kota", GeoPoint(-6.1376, 106.8146), TransitModeType.JAKLINGKO),
            ),
        ),
        TransitLineDef(
            id = "JAK_31",
            mode = TransitModeType.JAKLINGKO,
            lineName = "JakLingko JAK-31 (Blok M – Pondok Labu)",
            lineCode = "JAK 31",
            colorHex = "#0D9488",
            avgSpeedMs = 5.4,
            baseFareRupiah = 0,
            departureInfo = "Setiap 5–9 menit",
            stops = listOf(
                TransitNode("jak_blok_m", "Terminal Blok M (Mikrotrans)", GeoPoint(-6.2435, 106.8012), TransitModeType.JAKLINGKO),
                TransitNode("jak_cipete", "Cipete Raya / Antasari", GeoPoint(-6.2784, 106.7973), TransitModeType.JAKLINGKO),
                TransitNode("jak_lebak_bulus", "Terminal Lebak Bulus (Mikrotrans)", GeoPoint(-6.2893, 106.7745), TransitModeType.JAKLINGKO),
            ),
        ),
        TransitLineDef(
            id = "JAK_43",
            mode = TransitModeType.JAKLINGKO,
            lineName = "JakLingko JAK-43 (Tongtek / Tebet – Cililitan)",
            lineCode = "JAK 43",
            colorHex = "#0D9488",
            avgSpeedMs = 5.2,
            baseFareRupiah = 0,
            departureInfo = "Setiap 6–10 menit",
            stops = listOf(
                TransitNode("jak_tebet", "Stasiun Tebet (Mikrotrans)", GeoPoint(-6.2261, 106.8583), TransitModeType.JAKLINGKO),
                TransitNode("jak_pancoran", "Simpang Pancoran", GeoPoint(-6.2421, 106.8371), TransitModeType.JAKLINGKO),
                TransitNode("jak_cawang", "Cawang Sentral / Halim", GeoPoint(-6.2462, 106.8732), TransitModeType.JAKLINGKO),
            ),
        ),
    )

    private data class JakLingkoCorridorSeed(
        val code: String,
        val title: String,
        val anchors: List<GeoPoint>,
    )

    private val jakLingkoFeederCatalog = listOf(
        JakLingkoCorridorSeed("JAK 08", "JakLingko JAK-08 (Roxy – Bendungan Hilir)", listOf(GeoPoint(-6.1669, 106.8020), GeoPoint(-6.1859, 106.8109), GeoPoint(-6.2150, 106.8180))),
        JakLingkoCorridorSeed("JAK 10", "JakLingko JAK-10 (Tanah Abang – Kota via Monas)", listOf(GeoPoint(-6.1859, 106.8109), GeoPoint(-6.1763, 106.8229), GeoPoint(-6.1669, 106.8304), GeoPoint(-6.1376, 106.8146))),
        JakLingkoCorridorSeed("JAK 11", "JakLingko JAK-11 (Tanah Abang – Kebayoran Lama)", listOf(GeoPoint(-6.1859, 106.8109), GeoPoint(-6.2073, 106.7975), GeoPoint(-6.2018, 106.7815), GeoPoint(-6.2371, 106.7824))),
        JakLingkoCorridorSeed("JAK 12", "JakLingko JAK-12 (Tanah Abang – Pos Pengumben)", listOf(GeoPoint(-6.1859, 106.8109), GeoPoint(-6.2185, 106.7647))),
        JakLingkoCorridorSeed("JAK 14", "JakLingko JAK-14 (Tanah Abang – Meruya)", listOf(GeoPoint(-6.1859, 106.8109), GeoPoint(-6.1897, 106.7977), GeoPoint(-6.1912, 106.7536))),
        JakLingkoCorridorSeed("JAK 30", "JakLingko JAK-30 (Citraland Grogol – Meruya)", listOf(GeoPoint(-6.1666, 106.7902), GeoPoint(-6.1912, 106.7685))),
        JakLingkoCorridorSeed("JAK 31", "JakLingko JAK-31 (Blok M – Pondok Labu)", listOf(GeoPoint(-6.2435, 106.8012), GeoPoint(-6.2784, 106.7973), GeoPoint(-6.2893, 106.7745))),
        JakLingkoCorridorSeed("JAK 43", "JakLingko JAK-43 (Tongtek / Tebet – Cililitan)", listOf(GeoPoint(-6.2261, 106.8583), GeoPoint(-6.2421, 106.8371), GeoPoint(-6.2462, 106.8732))),
        JakLingkoCorridorSeed("JAK 51", "JakLingko JAK-51 (Taman Kota – Budi Luhur)", listOf(GeoPoint(-6.1628, 106.7432), GeoPoint(-6.2185, 106.7647), GeoPoint(-6.2385, 106.7450))),
        JakLingkoCorridorSeed("JAK 53", "JakLingko JAK-53 (Grogol – Pos Pengumben)", listOf(GeoPoint(-6.1666, 106.7902), GeoPoint(-6.2018, 106.7815), GeoPoint(-6.2185, 106.7647))),
        JakLingkoCorridorSeed("JAK 56", "JakLingko JAK-56 (Grogol – Kemanggisan – Srengseng)", listOf(GeoPoint(-6.1666, 106.7902), GeoPoint(-6.2018, 106.7815), GeoPoint(-6.2088, 106.7764), GeoPoint(-6.2073, 106.7975))),
        JakLingkoCorridorSeed("JAK 75", "JakLingko JAK-75 (Cililitan – Kampung Pulo)", listOf(GeoPoint(-6.2462, 106.8732), GeoPoint(-6.2454, 106.8858))),
        JakLingkoCorridorSeed("JAK 85", "JakLingko JAK-85 (Bintara – Cipinang Indah)", listOf(GeoPoint(-6.2363, 106.9993), GeoPoint(-6.2528, 106.9906), GeoPoint(-6.2151, 106.8704))),
        JakLingkoCorridorSeed("JAK 95", "JakLingko JAK-95 (Lebak Bulus – Pasar Minggu)", listOf(GeoPoint(-6.2893, 106.7745), GeoPoint(-6.2844, 106.8445))),
    )

    private fun matchNearestJakLingkoRoute(
        fromPt: GeoPoint,
        toPt: GeoPoint,
        osmStop: OsmTransitStop?,
    ): Pair<String, String> {
        val rawRef = osmStop?.routeRef?.trim().orEmpty()
        if (rawRef.isNotEmpty()) {
            val jakMatch = Regex("""JAK[\s\-_]?(\d{1,3}[A-Z]?)""", RegexOption.IGNORE_CASE).find(rawRef)
            if (jakMatch != null) {
                val num = jakMatch.groupValues[1].uppercase()
                val code = "JAK $num"
                val known = jakLingkoFeederCatalog.firstOrNull { it.code.equals(code, ignoreCase = true) }
                return code to (known?.title ?: "JakLingko JAK-$num (Mikrotrans)")
            }
        }
        val best = jakLingkoFeederCatalog.minByOrNull { seed ->
            val dFrom = seed.anchors.minOf { NusaNetworkRepository.haversineMeters(fromPt, it) }
            val dTo = seed.anchors.minOf { NusaNetworkRepository.haversineMeters(toPt, it) }
            dFrom + dTo
        } ?: jakLingkoFeederCatalog.first()
        return best.code to best.title
    }

    private val allLines: List<TransitLineDef> = listOf(
        krlBogor,
        krlCikarang,
        krlRangkasbitung,
        krlTangerang,
        mrtNorthSouth,
        lrtJabodebek,
        tjKoridor1,
        tjKoridor8,
        tjKoridor9,
        tjSerpongS11,
    ) + jakLingkoRoutes

    private val allNodesById: Map<String, TransitNode> by lazy {
        val map = linkedMapOf<String, TransitNode>()
        allLines.forEach { line ->
            line.stops.forEach { stop ->
                map[stop.id] = stop
            }
        }
        map
    }

    private val linesById: Map<String, TransitLineDef> by lazy {
        allLines.associateBy { it.id }
    }

    fun buildTransitRoutes(
        origin: GeoPoint,
        destination: GeoPoint,
        originLabel: String,
        destinationLabel: String,
        nearbyOriginOsmStops: List<OsmTransitStop> = emptyList(),
        nearbyDestOsmStops: List<OsmTransitStop> = emptyList(),
        baseAqi: Int? = null,
        basePm25: Double? = null,
        language: AppLanguage = AppLanguage.ID,
    ): List<RouteOption> {
        val straightMeters = NusaNetworkRepository.haversineMeters(origin, destination)

        // Intercity (> 38 km) uses Kereta Api / Whoosh + local feeders
        if (straightMeters > 38_000.0) {
            return buildIntercityKeretaRoutes(
                origin = origin,
                destination = destination,
                originLabel = originLabel,
                destinationLabel = destinationLabel,
                straightMeters = straightMeters,
                baseAqi = baseAqi,
                basePm25 = basePm25,
                language = language,
            )
        }

        // Very short distance (< 450 m): Recommend walking directly
        if (straightMeters < 450.0) {
            val walkDur = (straightMeters / 1.30).coerceAtLeast(60.0)
            val leg = TransitLeg(
                mode = TransitModeType.WALK,
                lineName = "Jalan Kaki Langsung",
                lineCode = "Jalan",
                lineColorHex = TransitModeType.WALK.badgeColorHex,
                directionHeadsign = "Menuju $destinationLabel",
                fromStopName = originLabel,
                toStopName = destinationLabel,
                stopCount = 0,
                durationSeconds = walkDur,
                distanceMeters = straightMeters,
                fareRupiah = 0,
                departureInfo = "Berangkat sekarang",
                points = listOf(origin, destination),
            )
            return listOf(
                buildOptionFromLegs(
                    id = "transit_walk_direct",
                    label = "Jalan Kaki Langsung (Terdekat)",
                    legs = listOf(leg),
                    baseAqi = baseAqi,
                    basePm25 = basePm25,
                    ecoRecommended = true,
                    language = language,
                ),
            )
        }

        val options = mutableListOf<RouteOption>()
        val isInJabodetabek = origin.latitude in -6.70..-6.05 &&
            origin.longitude in 106.50..107.25 &&
            destination.latitude in -6.70..-6.05 &&
            destination.longitude in 106.50..107.25

        if (isInJabodetabek) {
            // Option 1: Optimal Multimodal (KRL / MRT / LRT + JakLingko / Walk)
            findBestGraphRoute(
                origin = origin,
                destination = destination,
                originLabel = originLabel,
                destinationLabel = destinationLabel,
                allowedModes = setOf(
                    TransitModeType.KRL,
                    TransitModeType.MRT,
                    TransitModeType.LRT,
                    TransitModeType.TRANSJAKARTA,
                    TransitModeType.JAKLINGKO,
                ),
                modeBias = emptyMap(),
                nearbyOriginOsmStops = nearbyOriginOsmStops,
                nearbyDestOsmStops = nearbyDestOsmStops,
            )?.let { legs ->
                options.add(
                    buildOptionFromLegs(
                        id = "transit_best_mix",
                        label = summarizeOptionHeadline(legs),
                        legs = legs,
                        baseAqi = baseAqi,
                        basePm25 = basePm25,
                        ecoRecommended = true,
                        language = language,
                    ),
                )
            }

            // Option 2: TransJakarta + JakLingko Focus (Ekonomis Rp 3.500)
            findBestGraphRoute(
                origin = origin,
                destination = destination,
                originLabel = originLabel,
                destinationLabel = destinationLabel,
                allowedModes = setOf(
                    TransitModeType.TRANSJAKARTA,
                    TransitModeType.JAKLINGKO,
                ),
                modeBias = mapOf(TransitModeType.TRANSJAKARTA to 0.88),
                nearbyOriginOsmStops = nearbyOriginOsmStops,
                nearbyDestOsmStops = nearbyDestOsmStops,
            )?.let { legs ->
                val signature = legs.filter { it.mode != TransitModeType.WALK }.joinToString("|") { it.lineCode }
                val dup = options.any { opt ->
                    opt.transitLegs.filter { it.mode != TransitModeType.WALK }.joinToString("|") { it.lineCode } == signature
                }
                if (!dup) {
                    options.add(
                        buildOptionFromLegs(
                            id = "transit_tj_only",
                            label = summarizeOptionHeadline(legs),
                            legs = legs,
                            baseAqi = baseAqi,
                            basePm25 = basePm25,
                            ecoRecommended = false,
                            language = language,
                        ),
                    )
                }
            }

            // Option 3: Rail Focus (KRL / MRT / LRT Priority)
            findBestGraphRoute(
                origin = origin,
                destination = destination,
                originLabel = originLabel,
                destinationLabel = destinationLabel,
                allowedModes = setOf(
                    TransitModeType.KRL,
                    TransitModeType.MRT,
                    TransitModeType.LRT,
                    TransitModeType.JAKLINGKO,
                ),
                modeBias = mapOf(
                    TransitModeType.MRT to 0.85,
                    TransitModeType.KRL to 0.88,
                ),
                nearbyOriginOsmStops = nearbyOriginOsmStops,
                nearbyDestOsmStops = nearbyDestOsmStops,
            )?.let { legs ->
                val signature = legs.filter { it.mode != TransitModeType.WALK }.joinToString("|") { it.lineCode }
                val dup = options.any { opt ->
                    opt.transitLegs.filter { it.mode != TransitModeType.WALK }.joinToString("|") { it.lineCode } == signature
                }
                if (!dup) {
                    options.add(
                        buildOptionFromLegs(
                            id = "transit_rail_priority",
                            label = summarizeOptionHeadline(legs),
                            legs = legs,
                            baseAqi = baseAqi,
                            basePm25 = basePm25,
                            ecoRecommended = false,
                            language = language,
                        ),
                    )
                }
            }
        }

        // Fallback / Regional Indonesia Transit using live Overpass OSM station/halte data
        if (options.isEmpty()) {
            options.addAll(
                buildRegionalOsmTransitOptions(
                    origin = origin,
                    destination = destination,
                    originLabel = originLabel,
                    destinationLabel = destinationLabel,
                    nearbyOriginOsmStops = nearbyOriginOsmStops,
                    nearbyDestOsmStops = nearbyDestOsmStops,
                    baseAqi = baseAqi,
                    basePm25 = basePm25,
                    language = language,
                ),
            )
        }

        return options
            .sortedBy { it.trafficAdjustedSeconds }
            .take(3)
    }

    private fun findBestGraphRoute(
        origin: GeoPoint,
        destination: GeoPoint,
        originLabel: String,
        destinationLabel: String,
        allowedModes: Set<TransitModeType>,
        modeBias: Map<TransitModeType, Double>,
        nearbyOriginOsmStops: List<OsmTransitStop>,
        nearbyDestOsmStops: List<OsmTransitStop>,
    ): List<TransitLeg>? {
        val adj = buildGraphAdjacency(allowedModes, modeBias)
        val startNodeId = "__ORIGIN__"
        val endNodeId = "__DEST__"

        // Connect origin to up to 4 nearest allowed transit nodes (walk or feeder)
        val allowedNodes = allNodesById.values.filter { it.mode in allowedModes }
        if (allowedNodes.isEmpty()) return null

        val originCandidates = allowedNodes
            .map { it to NusaNetworkRepository.haversineMeters(origin, it.point) }
            .sortedBy { it.second }
            .take(5)
        val destCandidates = allowedNodes
            .map { it to NusaNetworkRepository.haversineMeters(destination, it.point) }
            .sortedBy { it.second }
            .take(5)

        val fullAdj = adj.toMutableMap()
        fullAdj[startNodeId] = originCandidates.map { (node, dist) ->
            val accessSec = accessTravelSeconds(dist)
            GraphEdge(node.id, null, accessSec, dist)
        }
        destCandidates.forEach { (node, dist) ->
            val egressSec = accessTravelSeconds(dist)
            val list = fullAdj[node.id]?.toMutableList() ?: mutableListOf()
            list.add(GraphEdge(endNodeId, null, egressSec, dist))
            fullAdj[node.id] = list
        }

        // Dijkstra shortest-time transit search
        val distMap = HashMap<String, Double>().apply { put(startNodeId, 0.0) }
        val prevStep = HashMap<String, PathStep>()
        val pq = PriorityQueue<Pair<String, Double>>(compareBy { it.second })
        pq.add(startNodeId to 0.0)

        while (pq.isNotEmpty()) {
            val (u, curCost) = pq.poll() ?: break
            if (u == endNodeId) break
            if (curCost > (distMap[u] ?: Double.MAX_VALUE)) continue

            for (edge in fullAdj[u].orEmpty()) {
                val transferPenalty = if (edge.lineId != null && prevStep[u]?.lineId != edge.lineId) {
                    180.0 // 3 min boarding/transfer wait
                } else {
                    0.0
                }
                val nextCost = curCost + edge.costSeconds + transferPenalty
                if (nextCost < (distMap[edge.toNodeId] ?: Double.MAX_VALUE)) {
                    distMap[edge.toNodeId] = nextCost
                    prevStep[edge.toNodeId] = PathStep(
                        fromNodeId = u,
                        toNodeId = edge.toNodeId,
                        lineId = edge.lineId,
                        durationSec = edge.costSeconds,
                        distanceMeters = edge.distanceMeters,
                    )
                    pq.add(edge.toNodeId to nextCost)
                }
            }
        }

        if (!prevStep.containsKey(endNodeId)) return null

        // Reconstruct PathSteps
        val steps = mutableListOf<PathStep>()
        var cursor = endNodeId
        while (cursor != startNodeId) {
            val step = prevStep[cursor] ?: break
            steps.add(0, step)
            cursor = step.fromNodeId
        }
        if (steps.isEmpty()) return null

        // Group consecutive steps sharing the same lineId into clean TransitLegs
        val legs = mutableListOf<TransitLeg>()
        var idx = 0
        while (idx < steps.size) {
            val first = steps[idx]
            if (first.lineId == null) {
                // Access / Transfer / Egress
                val isOriginAccess = first.fromNodeId == startNodeId
                val isDestEgress = first.toNodeId == endNodeId
                val startPt = if (isOriginAccess) origin else allNodesById[first.fromNodeId]?.point ?: origin
                val endPt = if (isDestEgress) destination else allNodesById[first.toNodeId]?.point ?: destination
                val fromName = if (isOriginAccess) originLabel else allNodesById[first.fromNodeId]?.name ?: "Halte/Stasiun"
                val toName = if (isDestEgress) destinationLabel else allNodesById[first.toNodeId]?.name ?: "Halte/Stasiun"
                val dist = NusaNetworkRepository.haversineMeters(startPt, endPt).coerceAtLeast(30.0)

                if (dist > 1100.0 && (isOriginAccess || isDestEgress)) {
                    // Realistic JakLingko / Mikrotrans feeder leg + short walk!
                    val osmStop = if (isOriginAccess) nearbyOriginOsmStops.firstOrNull() else nearbyDestOsmStops.firstOrNull()
                    val feederPickupPt = GeoPoint(
                        startPt.latitude + (endPt.latitude - startPt.latitude) * 0.14,
                        startPt.longitude + (endPt.longitude - startPt.longitude) * 0.14,
                    )
                    val walkMeters = NusaNetworkRepository.haversineMeters(startPt, feederPickupPt).coerceAtLeast(80.0)
                    val jakMeters = NusaNetworkRepository.haversineMeters(feederPickupPt, endPt).coerceAtLeast(400.0)

                    if (isOriginAccess) {
                        val pickupName = osmStop?.name ?: "Titik Jemput JakLingko"
                        val (jakCode, jakTitle) = matchNearestJakLingkoRoute(feederPickupPt, endPt, osmStop)
                        legs.add(
                            TransitLeg(
                                mode = TransitModeType.WALK,
                                lineName = "Jalan Kaki",
                                lineCode = "Jalan",
                                lineColorHex = TransitModeType.WALK.badgeColorHex,
                                directionHeadsign = "Menuju $pickupName",
                                fromStopName = fromName,
                                toStopName = pickupName,
                                stopCount = 0,
                                durationSeconds = (walkMeters / 1.3).coerceAtLeast(60.0),
                                distanceMeters = walkMeters,
                                fareRupiah = 0,
                                departureInfo = "Berangkat sekarang",
                                points = listOf(startPt, feederPickupPt),
                            ),
                        )
                        legs.add(
                            TransitLeg(
                                mode = TransitModeType.JAKLINGKO,
                                lineName = jakTitle,
                                lineCode = jakCode,
                                lineColorHex = TransitModeType.JAKLINGKO.badgeColorHex,
                                directionHeadsign = "Arah $toName",
                                fromStopName = pickupName,
                                toStopName = toName,
                                stopCount = (jakMeters / 700.0).roundToInt().coerceIn(2, 8),
                                intermediateStops = emptyList(),
                                durationSeconds = (jakMeters / 5.4).coerceAtLeast(180.0) + 180.0,
                                distanceMeters = jakMeters,
                                fareRupiah = 0,
                                departureInfo = "Setiap 5–10 menit (Gratis JakLingko)",
                                points = listOf(feederPickupPt, endPt),
                            ),
                        )
                    } else {
                        val dropName = osmStop?.name ?: "Titik Turun JakLingko"
                        val (jakCode, jakTitle) = matchNearestJakLingkoRoute(startPt, feederPickupPt, osmStop)
                        legs.add(
                            TransitLeg(
                                mode = TransitModeType.JAKLINGKO,
                                lineName = jakTitle,
                                lineCode = jakCode,
                                lineColorHex = TransitModeType.JAKLINGKO.badgeColorHex,
                                directionHeadsign = "Arah $toName",
                                fromStopName = fromName,
                                toStopName = dropName,
                                stopCount = (jakMeters / 700.0).roundToInt().coerceIn(2, 8),
                                intermediateStops = emptyList(),
                                durationSeconds = (jakMeters / 5.4).coerceAtLeast(180.0) + 180.0,
                                distanceMeters = jakMeters,
                                fareRupiah = 0,
                                departureInfo = "Setiap 5–10 menit (Gratis JakLingko)",
                                points = listOf(startPt, feederPickupPt),
                            ),
                        )
                        legs.add(
                            TransitLeg(
                                mode = TransitModeType.WALK,
                                lineName = "Jalan Kaki",
                                lineCode = "Jalan",
                                lineColorHex = TransitModeType.WALK.badgeColorHex,
                                directionHeadsign = "Menuju $toName",
                                fromStopName = dropName,
                                toStopName = toName,
                                stopCount = 0,
                                durationSeconds = (walkMeters / 1.3).coerceAtLeast(60.0),
                                distanceMeters = walkMeters,
                                fareRupiah = 0,
                                departureInfo = "Lanjutkan jalan kaki",
                                points = listOf(feederPickupPt, endPt),
                            ),
                        )
                    }
                } else {
                    legs.add(
                        TransitLeg(
                            mode = TransitModeType.WALK,
                            lineName = if (isOriginAccess || isDestEgress) "Jalan Kaki" else "Jalan Kaki Transfer",
                            lineCode = "Jalan",
                            lineColorHex = TransitModeType.WALK.badgeColorHex,
                            directionHeadsign = "Menuju $toName",
                            fromStopName = fromName,
                            toStopName = toName,
                            stopCount = 0,
                            durationSeconds = (dist / 1.28).coerceAtLeast(60.0),
                            distanceMeters = dist,
                            fareRupiah = 0,
                            departureInfo = if (isOriginAccess) "Berangkat sekarang" else "Pindah peron / halte",
                            points = listOf(startPt, endPt),
                        ),
                    )
                }
                idx++
            } else {
                val lineId = first.lineId
                val lineDef = linesById[lineId]
                val groupSteps = mutableListOf(first)
                idx++
                while (idx < steps.size && steps[idx].lineId == lineId) {
                    groupSteps.add(steps[idx])
                    idx++
                }
                val fromNode = allNodesById[groupSteps.first().fromNodeId]
                val toNode = allNodesById[groupSteps.last().toNodeId]
                if (lineDef != null && fromNode != null && toNode != null) {
                    val stopPts = mutableListOf(fromNode.point)
                    val stopNames = mutableListOf<String>()
                    groupSteps.forEach { gs ->
                        val nextNode = allNodesById[gs.toNodeId]
                        if (nextNode != null) {
                            stopPts.add(nextNode.point)
                            stopNames.add(nextNode.name)
                        }
                    }
                    val totalSegDist = groupSteps.sumOf { it.distanceMeters }
                    val totalSegDur = groupSteps.sumOf { it.durationSec } + 240.0 // includes 4 min waiting
                    val intermediate = if (stopNames.size > 1) stopNames.dropLast(1) else emptyList()
                    val headsign = computeLineHeadsign(lineDef, fromNode.id, toNode.id)
                    val fare = estimateLegFare(lineDef, totalSegDist)

                    legs.add(
                        TransitLeg(
                            mode = lineDef.mode,
                            lineName = lineDef.lineName,
                            lineCode = lineDef.lineCode,
                            lineColorHex = lineDef.colorHex,
                            directionHeadsign = headsign,
                            fromStopName = fromNode.name,
                            toStopName = toNode.name,
                            stopCount = groupSteps.size,
                            intermediateStops = intermediate,
                            durationSeconds = totalSegDur,
                            distanceMeters = totalSegDist,
                            fareRupiah = fare,
                            departureInfo = lineDef.departureInfo,
                            points = stopPts,
                        ),
                    )
                }
            }
        }

        // Ensure at least one actual transit leg exists (if only walk, return null unless short)
        if (legs.none { it.mode != TransitModeType.WALK }) return null
        return legs
    }

    private fun buildGraphAdjacency(
        allowedModes: Set<TransitModeType>,
        modeBias: Map<TransitModeType, Double>,
    ): Map<String, List<GraphEdge>> {
        val adj = HashMap<String, MutableList<GraphEdge>>()
        val allowedLines = allLines.filter { it.mode in allowedModes }

        for (line in allowedLines) {
            val bias = modeBias[line.mode] ?: 1.0
            for (i in 0 until line.stops.lastIndex) {
                val a = line.stops[i]
                val b = line.stops[i + 1]
                val dist = NusaNetworkRepository.haversineMeters(a.point, b.point)
                val dur = ((dist / line.avgSpeedMs) + 35.0) * bias // +35s station dwell
                adj.getOrPut(a.id) { mutableListOf() }.add(GraphEdge(b.id, line.id, dur, dist))
                adj.getOrPut(b.id) { mutableListOf() }.add(GraphEdge(a.id, line.id, dur, dist))
            }
        }

        // Add walking transfer edges between distinct stations/haltes within 650 m
        val nodes = allNodesById.values.filter { it.mode in allowedModes }
        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                val a = nodes[i]
                val b = nodes[j]
                if (a.id == b.id) continue
                val dist = NusaNetworkRepository.haversineMeters(a.point, b.point)
                if (dist <= 650.0) {
                    val walkSec = (dist / 1.25).coerceAtLeast(90.0) + 120.0
                    adj.getOrPut(a.id) { mutableListOf() }.add(GraphEdge(b.id, null, walkSec, dist))
                    adj.getOrPut(b.id) { mutableListOf() }.add(GraphEdge(a.id, null, walkSec, dist))
                }
            }
        }

        return adj
    }

    private fun accessTravelSeconds(distMeters: Double): Double {
        return if (distMeters <= 950.0) {
            (distMeters / 1.28)
        } else {
            // Feeder JakLingko + short walk
            (distMeters / 5.2) + 240.0
        }
    }

    private fun computeLineHeadsign(line: TransitLineDef, fromId: String, toId: String): String {
        val fromIdx = line.stops.indexOfFirst { it.id == fromId }
        val toIdx = line.stops.indexOfFirst { it.id == toId }
        val terminal = if (fromIdx >= 0 && toIdx >= 0 && toIdx < fromIdx) {
            line.stops.first().name
        } else {
            line.stops.last().name
        }
        return "Arah $terminal"
    }

    private fun estimateLegFare(line: TransitLineDef, distanceMeters: Double): Int {
        return when (line.mode) {
            TransitModeType.JAKLINGKO -> 0
            TransitModeType.TRANSJAKARTA -> 3500
            TransitModeType.KRL -> {
                val extraKm = ((distanceMeters - 25_000.0).coerceAtLeast(0.0) / 10_000.0).toInt()
                3000 + (extraKm * 1000)
            }
            TransitModeType.MRT -> {
                val km = (distanceMeters / 1000.0)
                when {
                    km <= 2.5 -> 4000
                    km <= 6.0 -> 7000
                    km <= 11.0 -> 10000
                    else -> 14000
                }
            }
            TransitModeType.LRT -> {
                val km = (distanceMeters / 1000.0)
                (5000 + ((km - 1.0).coerceAtLeast(0.0) * 700.0)).roundToInt().coerceAtMost(20000)
            }
            TransitModeType.KERETA -> 150000
            TransitModeType.WALK -> 0
        }
    }

    private fun buildIntercityKeretaRoutes(
        origin: GeoPoint,
        destination: GeoPoint,
        originLabel: String,
        destinationLabel: String,
        straightMeters: Double,
        baseAqi: Int?,
        basePm25: Double?,
        language: AppLanguage,
    ): List<RouteOption> {
        val gambir = GeoPoint(-6.1767, 106.8306)
        val halim = GeoPoint(-6.2454, 106.8858)
        val destStationPt = GeoPoint(
            destination.latitude - 0.012,
            destination.longitude - 0.012,
        )
        val destStationName = "Stasiun Utama ${destinationLabel.substringBefore(",").take(22)}"
        val accessDist = NusaNetworkRepository.haversineMeters(origin, gambir).coerceAtMost(18_000.0)
        val keretaDist = (straightMeters * 1.18).coerceAtLeast(45_000.0)
        val keretaSpeedMs = 24.5 // ~88 km/h KAI Eksekutif

        val (intercityJakCode, intercityJakTitle) = matchNearestJakLingkoRoute(origin, gambir, null)
        val leg1Walk = TransitLeg(
            mode = TransitModeType.JAKLINGKO,
            lineName = intercityJakTitle,
            lineCode = intercityJakCode,
            lineColorHex = TransitModeType.JAKLINGKO.badgeColorHex,
            directionHeadsign = "Menuju Stasiun Gambir",
            fromStopName = originLabel,
            toStopName = "Stasiun Gambir",
            stopCount = 3,
            durationSeconds = (accessDist / 6.0).coerceIn(300.0, 2400.0),
            distanceMeters = accessDist,
            fareRupiah = 0,
            departureInfo = "Setiap 5–10 menit (Gratis JakLingko)",
            points = listOf(origin, gambir),
        )
        val leg2Kereta = TransitLeg(
            mode = TransitModeType.KERETA,
            lineName = "Kereta Api Antarkota (KAI)",
            lineCode = "KA",
            lineColorHex = TransitModeType.KERETA.badgeColorHex,
            directionHeadsign = "Arah $destStationName",
            fromStopName = "Stasiun Gambir",
            toStopName = destStationName,
            stopCount = 4,
            durationSeconds = (keretaDist / keretaSpeedMs) + 900.0,
            distanceMeters = keretaDist,
            fareRupiah = if (straightMeters > 250_000.0) 350_000 else 150_000,
            departureInfo = "Jadwal KAI Terjadwal",
            points = listOf(gambir, destStationPt),
        )
        val egressDist = NusaNetworkRepository.haversineMeters(destStationPt, destination).coerceAtLeast(400.0)
        val leg3Egress = TransitLeg(
            mode = TransitModeType.WALK,
            lineName = "Jalan Kaki / Angkutan Lokal",
            lineCode = "Jalan",
            lineColorHex = TransitModeType.WALK.badgeColorHex,
            directionHeadsign = "Menuju $destinationLabel",
            fromStopName = destStationName,
            toStopName = destinationLabel,
            stopCount = 0,
            durationSeconds = (egressDist / 1.3).coerceAtLeast(180.0),
            distanceMeters = egressDist,
            fareRupiah = 0,
            departureInfo = "Tiba di stasiun tujuan",
            points = listOf(destStationPt, destination),
        )

        val optKai = buildOptionFromLegs(
            id = "transit_kai_intercity",
            label = "Kereta Api KAI + Feeder",
            legs = listOf(leg1Walk, leg2Kereta, leg3Egress),
            baseAqi = baseAqi,
            basePm25 = basePm25,
            ecoRecommended = true,
            language = language,
        )

        // Alternative: Whoosh / Cepat via Halim if near Jakarta-Bandung corridor (< 180 km)
        if (straightMeters in 45_000.0..180_000.0) {
            val lrtAccessDist = NusaNetworkRepository.haversineMeters(origin, halim).coerceAtMost(20_000.0)
            val whooshLeg = TransitLeg(
                mode = TransitModeType.KERETA,
                lineName = "Kereta Cepat Whoosh / Ekspres",
                lineCode = "WHOOSH",
                lineColorHex = "#B91C1C",
                directionHeadsign = "Arah Stasiun Padalarang / Tegalluar",
                fromStopName = "Stasiun KCIC Halim",
                toStopName = destStationName,
                stopCount = 2,
                durationSeconds = (keretaDist / 68.0) + 720.0,
                distanceMeters = keretaDist,
                fareRupiah = 250_000,
                departureInfo = "Setiap 30–45 menit",
                points = listOf(halim, destStationPt),
            )
            val lrtLeg = TransitLeg(
                mode = TransitModeType.LRT,
                lineName = "LRT Jabodebek",
                lineCode = "LRT",
                lineColorHex = TransitModeType.LRT.badgeColorHex,
                directionHeadsign = "Arah Stasiun Halim",
                fromStopName = originLabel,
                toStopName = "Stasiun LRT Halim",
                stopCount = 4,
                durationSeconds = (lrtAccessDist / 12.0).coerceIn(480.0, 2100.0),
                distanceMeters = lrtAccessDist,
                fareRupiah = 10000,
                departureInfo = "Setiap 8–10 menit",
                points = listOf(origin, halim),
            )
            val optWhoosh = buildOptionFromLegs(
                id = "transit_whoosh",
                label = "LRT + Kereta Cepat",
                legs = listOf(lrtLeg, whooshLeg, leg3Egress),
                baseAqi = baseAqi,
                basePm25 = basePm25,
                ecoRecommended = false,
                language = language,
            )
            return listOf(optWhoosh, optKai)
        }

        return listOf(optKai)
    }

    private fun buildRegionalOsmTransitOptions(
        origin: GeoPoint,
        destination: GeoPoint,
        originLabel: String,
        destinationLabel: String,
        nearbyOriginOsmStops: List<OsmTransitStop>,
        nearbyDestOsmStops: List<OsmTransitStop>,
        baseAqi: Int?,
        basePm25: Double?,
        language: AppLanguage,
    ): List<RouteOption> {
        val straightMeters = NusaNetworkRepository.haversineMeters(origin, destination)
        val firstStop = nearbyOriginOsmStops.firstOrNull()
        val lastStop = nearbyDestOsmStops.firstOrNull()

        val boardPt = firstStop?.point ?: GeoPoint(
            origin.latitude + (destination.latitude - origin.latitude) * 0.12,
            origin.longitude + (destination.longitude - origin.longitude) * 0.12,
        )
        val alightPt = lastStop?.point ?: GeoPoint(
            destination.latitude - (destination.latitude - origin.latitude) * 0.12,
            destination.longitude - (destination.longitude - origin.longitude) * 0.12,
        )
        val boardName = firstStop?.name ?: "Halte / Terminal Terdekat"
        val alightName = lastStop?.name ?: "Halte Tujuan"

        val walk1Dist = NusaNetworkRepository.haversineMeters(origin, boardPt).coerceAtLeast(80.0)
        val transitDist = NusaNetworkRepository.haversineMeters(boardPt, alightPt).coerceAtLeast(500.0)
        val walk2Dist = NusaNetworkRepository.haversineMeters(alightPt, destination).coerceAtLeast(80.0)

        val transitMode = firstStop?.kind ?: if (straightMeters > 10_000.0) TransitModeType.KRL else TransitModeType.TRANSJAKARTA
        val firstRef = firstStop?.routeRef?.split(";", ",")?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        val (lineCode, lineLabel) = when (transitMode) {
            TransitModeType.KRL -> (firstRef ?: "KRL") to "Kereta Komuter Lokal"
            TransitModeType.KERETA -> (firstRef ?: "KA") to "Kereta Api Lokal"
            TransitModeType.TRANSJAKARTA -> (firstRef ?: "BUS") to "Bus Rapid Transit / Bus Kota"
            TransitModeType.JAKLINGKO -> matchNearestJakLingkoRoute(boardPt, alightPt, firstStop)
            else -> (firstRef ?: "ANGKOT") to "Angkutan Umum / Feeder Lokal"
        }

        val legs = listOf(
            TransitLeg(
                mode = TransitModeType.WALK,
                lineName = "Jalan Kaki",
                lineCode = "Jalan",
                lineColorHex = TransitModeType.WALK.badgeColorHex,
                directionHeadsign = "Menuju $boardName",
                fromStopName = originLabel,
                toStopName = boardName,
                stopCount = 0,
                durationSeconds = (walk1Dist / 1.3).coerceAtLeast(60.0),
                distanceMeters = walk1Dist,
                fareRupiah = 0,
                departureInfo = "Berangkat sekarang",
                points = listOf(origin, boardPt),
            ),
            TransitLeg(
                mode = transitMode,
                lineName = lineLabel,
                lineCode = lineCode,
                lineColorHex = transitMode.badgeColorHex,
                directionHeadsign = "Arah $alightName",
                fromStopName = boardName,
                toStopName = alightName,
                stopCount = (transitDist / 850.0).roundToInt().coerceIn(2, 14),
                durationSeconds = (transitDist / 6.2) + 300.0,
                distanceMeters = transitDist,
                fareRupiah = 4000,
                departureInfo = "Setiap 10–15 menit",
                points = listOf(boardPt, alightPt),
            ),
            TransitLeg(
                mode = TransitModeType.WALK,
                lineName = "Jalan Kaki",
                lineCode = "Jalan",
                lineColorHex = TransitModeType.WALK.badgeColorHex,
                directionHeadsign = "Menuju $destinationLabel",
                fromStopName = alightName,
                toStopName = destinationLabel,
                stopCount = 0,
                durationSeconds = (walk2Dist / 1.3).coerceAtLeast(60.0),
                distanceMeters = walk2Dist,
                fareRupiah = 0,
                departureInfo = "Lanjutkan jalan kaki",
                points = listOf(alightPt, destination),
            ),
        )

        return listOf(
            buildOptionFromLegs(
                id = "transit_regional_osm",
                label = "$lineCode · $boardName",
                legs = legs,
                baseAqi = baseAqi,
                basePm25 = basePm25,
                ecoRecommended = true,
                language = language,
            ),
        )
    }

    private fun summarizeOptionHeadline(legs: List<TransitLeg>): String {
        val vehicleLegs = legs.filter { it.mode != TransitModeType.WALK }
        if (vehicleLegs.isEmpty()) return "Jalan Kaki"
        return vehicleLegs.joinToString(" → ") { it.lineCode }
    }

    private fun buildOptionFromLegs(
        id: String,
        label: String,
        legs: List<TransitLeg>,
        baseAqi: Int?,
        basePm25: Double?,
        ecoRecommended: Boolean,
        language: AppLanguage,
    ): RouteOption {
        val allPoints = mutableListOf<GeoPoint>()
        legs.forEach { leg ->
            leg.points.forEach { pt ->
                if (allPoints.lastOrNull() != pt) {
                    allPoints.add(pt)
                }
            }
        }
        val totalDist = legs.sumOf { it.distanceMeters }
        val totalDur = legs.sumOf { it.durationSeconds }
        val totalFare = legs.sumOf { it.fareRupiah }

        val steps = legs.mapIndexed { idx, leg ->
            val startPt = leg.points.firstOrNull() ?: GeoPoint(-6.175392, 106.827153)
            val instruction = when (leg.mode) {
                TransitModeType.WALK -> if (language == AppLanguage.ID) {
                    "Jalan kaki ${leg.distanceMeters.roundToInt()} m ke ${leg.toStopName}"
                } else {
                    "Walk ${leg.distanceMeters.roundToInt()} m to ${leg.toStopName}"
                }
                else -> if (language == AppLanguage.ID) {
                    "Naik ${leg.lineName} (${leg.directionHeadsign}) di ${leg.fromStopName}, turun di ${leg.toStopName} (${leg.stopCount} pemberhentian)"
                } else {
                    "Take ${leg.lineName} (${leg.directionHeadsign}) from ${leg.fromStopName} to ${leg.toStopName} (${leg.stopCount} stops)"
                }
            }
            RouteStep(
                instructionId = instruction,
                roadName = "${leg.fromStopName} → ${leg.toStopName}",
                distanceMeters = leg.distanceMeters,
                durationSeconds = leg.durationSeconds,
                maneuverType = if (idx == legs.lastIndex && leg.mode == TransitModeType.WALK) "arrive" else "continue",
                maneuverModifier = "straight",
                latitude = startPt.latitude,
                longitude = startPt.longitude,
            )
        }

        val ecoScore = when {
            baseAqi == null -> 88
            baseAqi <= 50 -> 96
            baseAqi <= 100 -> 82
            else -> 60
        }

        return RouteOption(
            id = id,
            label = label,
            points = allPoints,
            steps = steps,
            distanceMeters = totalDist,
            durationSeconds = totalDur,
            trafficAdjustedSeconds = totalDur,
            aqiValue = baseAqi,
            pm25 = basePm25,
            ecoScore = ecoScore,
            widthWarning = null,
            hazardCountOnRoute = 0,
            ecoRecommended = ecoRecommended,
            trafficSummary = TrafficLevel.LANCAR,
            transitLegs = legs,
            totalFareRupiah = totalFare,
        )
    }
}
