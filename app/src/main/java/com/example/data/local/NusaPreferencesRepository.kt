package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.AppLanguage
import com.example.data.DistanceUnit
import com.example.data.MapVisualMode
import com.example.data.NavThemePreference
import com.example.data.NusaPreferences
import com.example.data.RoadWidthFilter
import com.example.data.SearchSuggestion
import com.example.data.VehicleMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.nusaPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "nusanav_prefs")

class NusaPreferencesRepository(private val context: Context) {

    private object Keys {
        val MAP_MODE = stringPreferencesKey("map_mode")
        val THEME_PREF = stringPreferencesKey("theme_pref")
        val VOICE_GUIDANCE = booleanPreferencesKey("voice_guidance")
        val TILT_3D = booleanPreferencesKey("tilt_3d")
        val TRAFFIC_OVERLAY = booleanPreferencesKey("traffic_overlay")
        val ECO_ROUTING = booleanPreferencesKey("eco_routing")
        val VEHICLE_MODE = stringPreferencesKey("vehicle_mode")
        val ROAD_WIDTH_FILTER = stringPreferencesKey("road_width_filter")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val NORTH_UP_LOCK = booleanPreferencesKey("north_up_lock")
        val AVOID_TOLLS = booleanPreferencesKey("avoid_tolls")
        val AVOID_FERRIES = booleanPreferencesKey("avoid_ferries")
        val AUTO_REROUTE = booleanPreferencesKey("auto_reroute")
        val HAZARD_ALERTS = booleanPreferencesKey("hazard_alerts")
        val SHOW_SPEEDOMETER = booleanPreferencesKey("show_speedometer")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SEARCH_HISTORY = stringPreferencesKey("search_history_json")
    }

    val preferencesFlow: Flow<NusaPreferences> = context.nusaPrefsDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
        NusaPreferences(
            mapVisualMode = enumByName(prefs[Keys.MAP_MODE], MapVisualMode.VECTOR),
            themePreference = enumByName(prefs[Keys.THEME_PREF], NavThemePreference.OTOMATIS_MALAM),
            voiceGuidanceEnabled = prefs[Keys.VOICE_GUIDANCE] ?: true,
            tilt3dEnabled = prefs[Keys.TILT_3D] ?: true,
            showTrafficOverlay = prefs[Keys.TRAFFIC_OVERLAY] ?: true,
            ecoRoutingEnabled = prefs[Keys.ECO_ROUTING] ?: true,
            vehicleMode = enumByName(prefs[Keys.VEHICLE_MODE], VehicleMode.MOBIL),
            roadWidthFilter = enumByName(prefs[Keys.ROAD_WIDTH_FILTER], RoadWidthFilter.SEMUA),
            keepScreenOnEnabled = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            northUpLockEnabled = prefs[Keys.NORTH_UP_LOCK] ?: false,
            avoidTolls = prefs[Keys.AVOID_TOLLS] ?: false,
            avoidFerries = prefs[Keys.AVOID_FERRIES] ?: false,
            autoRerouteEnabled = prefs[Keys.AUTO_REROUTE] ?: true,
            hazardAlertsEnabled = prefs[Keys.HAZARD_ALERTS] ?: true,
            showSpeedometer = prefs[Keys.SHOW_SPEEDOMETER] ?: true,
            distanceUnit = enumByName(prefs[Keys.DISTANCE_UNIT], DistanceUnit.KM),
            language = enumByName(prefs[Keys.APP_LANGUAGE], AppLanguage.ID),
        )
    }

    suspend fun setMapVisualMode(mode: MapVisualMode) {
        context.nusaPrefsDataStore.edit { it[Keys.MAP_MODE] = mode.name }
    }

    suspend fun setThemePreference(pref: NavThemePreference) {
        context.nusaPrefsDataStore.edit { it[Keys.THEME_PREF] = pref.name }
    }

    suspend fun setVoiceGuidanceEnabled(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.VOICE_GUIDANCE] = enabled }
    }

    suspend fun setTilt3dEnabled(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.TILT_3D] = enabled }
    }

    suspend fun setTrafficOverlay(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.TRAFFIC_OVERLAY] = enabled }
    }

    suspend fun setEcoRoutingEnabled(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.ECO_ROUTING] = enabled }
    }

    suspend fun setVehicleMode(mode: VehicleMode) {
        context.nusaPrefsDataStore.edit { it[Keys.VEHICLE_MODE] = mode.name }
    }

    suspend fun setRoadWidthFilter(filter: RoadWidthFilter) {
        context.nusaPrefsDataStore.edit { it[Keys.ROAD_WIDTH_FILTER] = filter.name }
    }

    suspend fun setKeepScreenOnEnabled(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setNorthUpLockEnabled(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.NORTH_UP_LOCK] = enabled }
    }

    suspend fun setAvoidTolls(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.AVOID_TOLLS] = enabled }
    }

    suspend fun setAvoidFerries(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.AVOID_FERRIES] = enabled }
    }

    suspend fun setAutoRerouteEnabled(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.AUTO_REROUTE] = enabled }
    }

    suspend fun setHazardAlertsEnabled(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.HAZARD_ALERTS] = enabled }
    }

    suspend fun setShowSpeedometer(enabled: Boolean) {
        context.nusaPrefsDataStore.edit { it[Keys.SHOW_SPEEDOMETER] = enabled }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.nusaPrefsDataStore.edit { it[Keys.DISTANCE_UNIT] = unit.name }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.nusaPrefsDataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun resetToDefaults() {
        context.nusaPrefsDataStore.edit { it.clear() }
    }

    val searchHistoryFlow: Flow<List<SearchSuggestion>> = context.nusaPrefsDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            parseSearchHistoryJson(prefs[Keys.SEARCH_HISTORY])
        }

    suspend fun addSearchHistory(item: SearchSuggestion) {
        context.nusaPrefsDataStore.edit { prefs ->
            val current = parseSearchHistoryJson(prefs[Keys.SEARCH_HISTORY]).toMutableList()
            current.removeAll { it.title.equals(item.title, ignoreCase = true) }
            current.add(0, item.copy(distanceMeters = null))
            val trimmed = current.take(8)
            val arr = JSONArray()
            trimmed.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("title", s.title)
                        put("subtitle", s.subtitle)
                        put("lat", s.latitude)
                        put("lon", s.longitude)
                        put("cat", s.category)
                    },
                )
            }
            prefs[Keys.SEARCH_HISTORY] = arr.toString()
        }
    }

    suspend fun clearSearchHistory() {
        context.nusaPrefsDataStore.edit { it.remove(Keys.SEARCH_HISTORY) }
    }

    private fun parseSearchHistoryJson(raw: String?): List<SearchSuggestion> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                    add(
                        SearchSuggestion(
                            id = obj.optString("id").ifBlank { "hist_$i" },
                            title = title,
                            subtitle = obj.optString("subtitle"),
                            latitude = obj.optDouble("lat"),
                            longitude = obj.optDouble("lon"),
                            category = obj.optString("cat").ifBlank { "Riwayat" },
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private inline fun <reified T : Enum<T>> enumByName(raw: String?, fallback: T): T {
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}
