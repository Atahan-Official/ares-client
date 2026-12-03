package com.ares.client.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aresDataStore by preferencesDataStore(name = "ares_settings")

data class AresPreferences(
    val selectedProfileId: String = "default",
    val ramMb: Int = 2048,
    val resolutionScale: Float = 0.75f,
    val renderDistance: Int = 8,
    val showFpsOverlay: Boolean = true,
    val batterySaverMode: Boolean = false,
    val touchSensitivity: Float = 1.0f,
    val selectedJavaVersion: Int = 0 // 0 = auto
)

class AresSettingsRepository(private val context: Context) {
    private object Keys {
        val SELECTED_PROFILE = stringPreferencesKey("selected_profile_id")
        val RAM_MB = intPreferencesKey("ram_mb")
        val RESOLUTION_SCALE = floatPreferencesKey("resolution_scale")
        val RENDER_DISTANCE = intPreferencesKey("render_distance")
        val SHOW_FPS = booleanPreferencesKey("show_fps_overlay")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver_mode")
        val TOUCH_SENSITIVITY = floatPreferencesKey("touch_sensitivity")
        val JAVA_VERSION = intPreferencesKey("selected_java_version")
    }

    val preferences: Flow<AresPreferences> = context.aresDataStore.data.map { prefs ->
        AresPreferences(
            selectedProfileId = prefs[Keys.SELECTED_PROFILE] ?: "default",
            ramMb = prefs[Keys.RAM_MB] ?: 2048,
            resolutionScale = prefs[Keys.RESOLUTION_SCALE] ?: 0.75f,
            renderDistance = prefs[Keys.RENDER_DISTANCE] ?: 8,
            showFpsOverlay = prefs[Keys.SHOW_FPS] ?: true,
            batterySaverMode = prefs[Keys.BATTERY_SAVER] ?: false,
            touchSensitivity = prefs[Keys.TOUCH_SENSITIVITY] ?: 1.0f,
            selectedJavaVersion = prefs[Keys.JAVA_VERSION] ?: 0
        )
    }

    suspend fun updateRamMb(ramMb: Int) {
        context.aresDataStore.edit { it[Keys.RAM_MB] = ramMb.coerceIn(512, 6144) }
    }

    suspend fun updateResolutionScale(scale: Float) {
        context.aresDataStore.edit { it[Keys.RESOLUTION_SCALE] = scale.coerceIn(0.5f, 1.0f) }
    }

    suspend fun updateRenderDistance(chunks: Int) {
        context.aresDataStore.edit { it[Keys.RENDER_DISTANCE] = chunks.coerceIn(2, 24) }
    }

    suspend fun updateShowFps(show: Boolean) {
        context.aresDataStore.edit { it[Keys.SHOW_FPS] = show }
    }

    suspend fun updateBatterySaver(enabled: Boolean) {
        context.aresDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun updateSelectedProfile(profileId: String) {
        context.aresDataStore.edit { it[Keys.SELECTED_PROFILE] = profileId }
    }

    suspend fun updateTouchSensitivity(sensitivity: Float) {
        context.aresDataStore.edit { it[Keys.TOUCH_SENSITIVITY] = sensitivity.coerceIn(0.25f, 3.0f) }
    }

    suspend fun updateJavaVersion(major: Int) {
        context.aresDataStore.edit { it[Keys.JAVA_VERSION] = major }
    }
}
