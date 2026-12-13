package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.CameraMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.TimeOfDayMode
import com.example.game.model.WeatherMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.viceDataStore by preferencesDataStore(name = "vice_horizon_prefs")

data class UserPreferences(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.ULTRA,
    val timeOfDayMode: TimeOfDayMode = TimeOfDayMode.SUNSET,
    val weatherMode: WeatherMode = WeatherMode.CLEAR,
    val cameraMode: CameraMode = CameraMode.CHASE_3D,
    val isPersian: Boolean = true,
    val soundEnabled: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val TIME_OF_DAY = stringPreferencesKey("time_of_day")
        val WEATHER = stringPreferencesKey("weather_mode")
        val CAMERA = stringPreferencesKey("camera_mode")
        val IS_PERSIAN = booleanPreferencesKey("is_persian")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.viceDataStore.data.map { prefs ->
        UserPreferences(
            graphicsQuality = prefs[Keys.GRAPHICS]?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() }
                ?: GraphicsQuality.ULTRA,
            timeOfDayMode = prefs[Keys.TIME_OF_DAY]?.let { runCatching { TimeOfDayMode.valueOf(it) }.getOrNull() }
                ?: TimeOfDayMode.SUNSET,
            weatherMode = prefs[Keys.WEATHER]?.let { runCatching { WeatherMode.valueOf(it) }.getOrNull() }
                ?: WeatherMode.CLEAR,
            cameraMode = prefs[Keys.CAMERA]?.let { runCatching { CameraMode.valueOf(it) }.getOrNull() }
                ?: CameraMode.CHASE_3D,
            isPersian = prefs[Keys.IS_PERSIAN] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        )
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.viceDataStore.edit { it[Keys.GRAPHICS] = quality.name }
    }

    suspend fun setTimeOfDay(mode: TimeOfDayMode) {
        context.viceDataStore.edit { it[Keys.TIME_OF_DAY] = mode.name }
    }

    suspend fun setWeather(mode: WeatherMode) {
        context.viceDataStore.edit { it[Keys.WEATHER] = mode.name }
    }

    suspend fun setCamera(mode: CameraMode) {
        context.viceDataStore.edit { it[Keys.CAMERA] = mode.name }
    }

    suspend fun setIsPersian(isPersian: Boolean) {
        context.viceDataStore.edit { it[Keys.IS_PERSIAN] = isPersian }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.viceDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }
}
