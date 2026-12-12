package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wave_photo_prefs")

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPG / JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WEBP", "webp", "image/webp")
}

enum class ExportQuality(val label: String, val percent: Int) {
    LOW("Low (60%)", 60),
    MEDIUM("Medium (80%)", 80),
    HIGH("High (92%)", 92),
    MAXIMUM("Maximum (100%)", 100)
}

enum class ExportResolution(val label: String, val maxLongEdge: Int?) {
    ORIGINAL("Original", null),
    RES_4K("4K (3840px)", 3840),
    RES_2K("2K (2560px)", 2560),
    RES_1080P("1080p (1920px)", 1920),
    RES_720P("720p (1280px)", 1280),
    CUSTOM("Custom", null)
}

enum class CameraFlashPreference(val label: String) {
    AUTO("Auto"),
    ON("On"),
    OFF("Off")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultFormat: ExportFormat = ExportFormat.JPEG,
    val defaultQuality: ExportQuality = ExportQuality.HIGH,
    val defaultResolution: ExportResolution = ExportResolution.ORIGINAL,
    val defaultSaveFolder: String = "Pictures/WavePhoto",
    val cameraMirrorSelfie: Boolean = true,
    val cameraGridLines: Boolean = true,
    val cameraTimerSeconds: Int = 0,
    val cameraFlash: CameraFlashPreference = CameraFlashPreference.AUTO,
    val aiConfirmUpload: Boolean = true,
    val aiOutputResolution: String = "1K",
    val lowMemoryOptimization: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_RESOLUTION = stringPreferencesKey("default_resolution")
        val DEFAULT_SAVE_FOLDER = stringPreferencesKey("default_save_folder")
        val CAMERA_MIRROR_SELFIE = booleanPreferencesKey("camera_mirror_selfie")
        val CAMERA_GRID_LINES = booleanPreferencesKey("camera_grid_lines")
        val CAMERA_TIMER_SECONDS = intPreferencesKey("camera_timer_seconds")
        val CAMERA_FLASH = stringPreferencesKey("camera_flash")
        val AI_CONFIRM_UPLOAD = booleanPreferencesKey("ai_confirm_upload")
        val AI_OUTPUT_RESOLUTION = stringPreferencesKey("ai_output_resolution")
        val LOW_MEMORY_OPT = booleanPreferencesKey("low_memory_opt")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            defaultFormat = prefs[Keys.DEFAULT_FORMAT]?.let {
                runCatching { ExportFormat.valueOf(it) }.getOrNull()
            } ?: ExportFormat.JPEG,
            defaultQuality = prefs[Keys.DEFAULT_QUALITY]?.let {
                runCatching { ExportQuality.valueOf(it) }.getOrNull()
            } ?: ExportQuality.HIGH,
            defaultResolution = prefs[Keys.DEFAULT_RESOLUTION]?.let {
                runCatching { ExportResolution.valueOf(it) }.getOrNull()
            } ?: ExportResolution.ORIGINAL,
            defaultSaveFolder = prefs[Keys.DEFAULT_SAVE_FOLDER] ?: "Pictures/WavePhoto",
            cameraMirrorSelfie = prefs[Keys.CAMERA_MIRROR_SELFIE] ?: true,
            cameraGridLines = prefs[Keys.CAMERA_GRID_LINES] ?: true,
            cameraTimerSeconds = prefs[Keys.CAMERA_TIMER_SECONDS] ?: 0,
            cameraFlash = prefs[Keys.CAMERA_FLASH]?.let {
                runCatching { CameraFlashPreference.valueOf(it) }.getOrNull()
            } ?: CameraFlashPreference.AUTO,
            aiConfirmUpload = prefs[Keys.AI_CONFIRM_UPLOAD] ?: true,
            aiOutputResolution = prefs[Keys.AI_OUTPUT_RESOLUTION] ?: "1K",
            lowMemoryOptimization = prefs[Keys.LOW_MEMORY_OPT] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultFormat(format: ExportFormat) {
        context.dataStore.edit { it[Keys.DEFAULT_FORMAT] = format.name }
    }

    suspend fun setDefaultQuality(quality: ExportQuality) {
        context.dataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.name }
    }

    suspend fun setDefaultResolution(res: ExportResolution) {
        context.dataStore.edit { it[Keys.DEFAULT_RESOLUTION] = res.name }
    }

    suspend fun setDefaultSaveFolder(folder: String) {
        context.dataStore.edit { it[Keys.DEFAULT_SAVE_FOLDER] = folder }
    }

    suspend fun setCameraMirrorSelfie(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAMERA_MIRROR_SELFIE] = enabled }
    }

    suspend fun setCameraGridLines(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAMERA_GRID_LINES] = enabled }
    }

    suspend fun setCameraTimerSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.CAMERA_TIMER_SECONDS] = seconds }
    }

    suspend fun setCameraFlash(flash: CameraFlashPreference) {
        context.dataStore.edit { it[Keys.CAMERA_FLASH] = flash.name }
    }

    suspend fun setAiConfirmUpload(confirm: Boolean) {
        context.dataStore.edit { it[Keys.AI_CONFIRM_UPLOAD] = confirm }
    }

    suspend fun setAiOutputResolution(res: String) {
        context.dataStore.edit { it[Keys.AI_OUTPUT_RESOLUTION] = res }
    }

    suspend fun setLowMemoryOptimization(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOW_MEMORY_OPT] = enabled }
    }
}
