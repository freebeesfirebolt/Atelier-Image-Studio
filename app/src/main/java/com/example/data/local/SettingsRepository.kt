package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.upscale.OutputFormat
import com.example.core.upscale.UpscaleEngineMode
import com.example.core.upscale.UpscaleFactor
import com.example.ui.theme.AccentThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.atelierDataStore by preferencesDataStore(name = "atelier_settings")

data class AtelierSettings(
    val accentPreset: AccentThemePreset = AccentThemePreset.ROYAL_MAROON,
    val darkCanvas: Boolean = false,
    val defaultEngineMode: UpscaleEngineMode = UpscaleEngineMode.LANCZOS_CLARITY,
    val defaultFactor: UpscaleFactor = UpscaleFactor.X2,
    val defaultFormat: OutputFormat = OutputFormat.PNG,
    val defaultQuality: Int = 92,
    val saveFolderName: String = "AtelierUpscale"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ACCENT_THEME = stringPreferencesKey("accent_theme_id")
        val DARK_CANVAS = booleanPreferencesKey("dark_canvas")
        val DEFAULT_ENGINE = stringPreferencesKey("default_engine_mode")
        val DEFAULT_FACTOR = intPreferencesKey("default_factor")
        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
        val DEFAULT_QUALITY = intPreferencesKey("default_quality")
        val SAVE_FOLDER = stringPreferencesKey("save_folder_name")
    }

    val settingsFlow: Flow<AtelierSettings> = context.atelierDataStore.data.map { prefs ->
        AtelierSettings(
            accentPreset = AccentThemePreset.fromId(prefs[Keys.ACCENT_THEME]),
            darkCanvas = prefs[Keys.DARK_CANVAS] ?: false,
            defaultEngineMode = UpscaleEngineMode.fromId(prefs[Keys.DEFAULT_ENGINE]),
            defaultFactor = UpscaleFactor.fromMultiplier(prefs[Keys.DEFAULT_FACTOR] ?: 2),
            defaultFormat = OutputFormat.fromLabel(prefs[Keys.DEFAULT_FORMAT] ?: "PNG"),
            defaultQuality = (prefs[Keys.DEFAULT_QUALITY] ?: 92).coerceIn(1, 100),
            saveFolderName = prefs[Keys.SAVE_FOLDER]?.takeIf { it.isNotBlank() } ?: "AtelierUpscale"
        )
    }

    suspend fun setAccentPreset(preset: AccentThemePreset) {
        context.atelierDataStore.edit { it[Keys.ACCENT_THEME] = preset.id }
    }

    suspend fun setDarkCanvas(enabled: Boolean) {
        context.atelierDataStore.edit { it[Keys.DARK_CANVAS] = enabled }
    }

    suspend fun setDefaultEngineMode(mode: UpscaleEngineMode) {
        context.atelierDataStore.edit { it[Keys.DEFAULT_ENGINE] = mode.id }
    }

    suspend fun setDefaultFactor(factor: UpscaleFactor) {
        context.atelierDataStore.edit { it[Keys.DEFAULT_FACTOR] = factor.multiplier }
    }

    suspend fun setDefaultFormat(format: OutputFormat) {
        context.atelierDataStore.edit { it[Keys.DEFAULT_FORMAT] = format.label }
    }

    suspend fun setDefaultQuality(quality: Int) {
        context.atelierDataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.coerceIn(1, 100) }
    }

    suspend fun setSaveFolderName(folder: String) {
        val cleaned = folder
            .replace(Regex("[^a-zA-Z0-9_ -]"), "")
            .trim()
            .ifEmpty { "AtelierUpscale" }
        context.atelierDataStore.edit { it[Keys.SAVE_FOLDER] = cleaned }
    }
}
