package ro.pub.cs.systems.eim.trailbuddy.data.settings

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ro.pub.cs.systems.eim.trailbuddy.data.local.Visibility

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val gpsIntervalSeconds: Int = 5,
    val plannedHikeMinutes: Int = 180,
    val defaultVisibility: Visibility = Visibility.FRIENDS,
    val localMode: Boolean = false,
    val returnToStartAlert: Boolean = false,
)

data class CachedWeather(val json: String, val fetchedAt: Long)

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            gpsIntervalSeconds = p[GPS_INTERVAL] ?: 5,
            plannedHikeMinutes = p[PLANNED_MINUTES] ?: 180,
            defaultVisibility = p[DEFAULT_VISIBILITY]?.let { runCatching { Visibility.valueOf(it) }.getOrNull() }
                ?: Visibility.FRIENDS,
            localMode = p[LOCAL_MODE] ?: false,
            returnToStartAlert = p[RETURN_TO_START] ?: false,
        )
    }

    val localMode: Flow<Boolean> = context.dataStore.data.map { it[LOCAL_MODE] ?: false }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_DONE] ?: false }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setGpsInterval(seconds: Int) = edit { it[GPS_INTERVAL] = seconds.coerceIn(2, 30) }
    suspend fun setPlannedHikeMinutes(minutes: Int) = edit { it[PLANNED_MINUTES] = minutes.coerceIn(30, 12 * 60) }
    suspend fun setDefaultVisibility(value: Visibility) = edit { it[DEFAULT_VISIBILITY] = value.name }
    suspend fun setLocalMode(enabled: Boolean) = edit { it[LOCAL_MODE] = enabled }
    suspend fun setReturnToStartAlert(enabled: Boolean) = edit { it[RETURN_TO_START] = enabled }
    suspend fun setOnboardingDone(done: Boolean) = edit { it[ONBOARDING_DONE] = done }

    suspend fun cachedWeather(): CachedWeather? {
        val p = context.dataStore.data.first()
        val json = p[WEATHER_JSON] ?: return null
        return CachedWeather(json, p[WEATHER_AT] ?: 0L)
    }

    suspend fun saveWeather(json: String, fetchedAt: Long) = edit {
        it[WEATHER_JSON] = json
        it[WEATHER_AT] = fetchedAt
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.dataStore.edit { block(it) }
    }

    private companion object {
        val GPS_INTERVAL = intPreferencesKey("gps_interval_seconds")
        val PLANNED_MINUTES = intPreferencesKey("planned_hike_minutes")
        val DEFAULT_VISIBILITY = stringPreferencesKey("default_visibility")
        val LOCAL_MODE = booleanPreferencesKey("local_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val RETURN_TO_START = booleanPreferencesKey("return_to_start_alert")
        val WEATHER_JSON = stringPreferencesKey("weather_cache_json")
        val WEATHER_AT = longPreferencesKey("weather_cache_at")
    }
}
