package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.upscale.OutputFormat
import com.example.core.upscale.UpscaleEngineMode
import com.example.ui.theme.AccentThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.atelierDataStore by preferencesDataStore(name = "atelier_settings")

data class AtelierSettings(
    val accentPreset: AccentThemePreset = AccentThemePreset.ROYAL_MAROON,
    val darkCanvas: Boolean = false,
    val useCustomColors: Boolean = false,
    val customPrimaryColor: Long = 0xFFFDF0D5L,   // Overall interface color
    val customSecondaryColor: Long = 0xFF780000L, // Buttons & accents color
    val defaultEngineMode: UpscaleEngineMode = UpscaleEngineMode.LANCZOS_CLARITY,
    val defaultFormat: OutputFormat = OutputFormat.PNG,
    val defaultQuality: Int = 92,
    val saveFolderName: String = "AtelierUpscale"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ACCENT_THEME = stringPreferencesKey("accent_theme_id")
        val DARK_CANVAS = booleanPreferencesKey("dark_canvas")
        val USE_CUSTOM_COLORS = booleanPreferencesKey("use_custom_colors")
        val CUSTOM_PRIMARY_COLOR = longPreferencesKey("custom_primary_color")
        val CUSTOM_SECONDARY_COLOR = longPreferencesKey("custom_secondary_color")
        val DEFAULT_ENGINE = stringPreferencesKey("default_engine_mode")
        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
        val DEFAULT_QUALITY = intPreferencesKey("default_quality")
        val SAVE_FOLDER = stringPreferencesKey("save_folder_name")
    }

    val settingsFlow: Flow<AtelierSettings> = context.atelierDataStore.data.map { prefs ->
        AtelierSettings(
            accentPreset = AccentThemePreset.fromId(prefs[Keys.ACCENT_THEME]),
            darkCanvas = prefs[Keys.DARK_CANVAS] ?: false,
            useCustomColors = prefs[Keys.USE_CUSTOM_COLORS] ?: false,
            customPrimaryColor = prefs[Keys.CUSTOM_PRIMARY_COLOR] ?: 0xFFFDF0D5L,
            customSecondaryColor = prefs[Keys.CUSTOM_SECONDARY_COLOR] ?: 0xFF780000L,
            defaultEngineMode = UpscaleEngineMode.fromId(prefs[Keys.DEFAULT_ENGINE]),
            defaultFormat = OutputFormat.fromLabel(prefs[Keys.DEFAULT_FORMAT] ?: "PNG"),
            defaultQuality = (prefs[Keys.DEFAULT_QUALITY] ?: 92).coerceIn(1, 100),
            saveFolderName = prefs[Keys.SAVE_FOLDER]?.takeIf { it.isNotBlank() } ?: "AtelierUpscale"
        )
    }

    suspend fun setAccentPreset(preset: AccentThemePreset, darkCanvasSnapshot: Boolean) {
        context.atelierDataStore.edit { prefs ->
            prefs[Keys.ACCENT_THEME] = preset.id
            prefs[Keys.USE_CUSTOM_COLORS] = false
            // Keep custom color pickers seeded to the selected preset for easy tweaking
            val iface = if (darkCanvasSnapshot) preset.darkInterface else preset.lightInterface
            val accent = if (darkCanvasSnapshot) preset.darkAccent else preset.lightAccent
            prefs[Keys.CUSTOM_PRIMARY_COLOR] = iface.toArgbLong()
            prefs[Keys.CUSTOM_SECONDARY_COLOR] = accent.toArgbLong()
        }
    }

    suspend fun setDarkCanvas(enabled: Boolean) {
        context.atelierDataStore.edit { prefs ->
            prefs[Keys.DARK_CANVAS] = enabled
            prefs[Keys.USE_CUSTOM_COLORS] = false
        }
    }

    suspend fun setUseCustomColors(enabled: Boolean) {
        context.atelierDataStore.edit { it[Keys.USE_CUSTOM_COLORS] = enabled }
    }

    suspend fun setCustomPrimaryColor(argb: Long) {
        context.atelierDataStore.edit {
            it[Keys.USE_CUSTOM_COLORS] = true
            it[Keys.CUSTOM_PRIMARY_COLOR] = argb or 0xFF000000L
        }
    }

    suspend fun setCustomSecondaryColor(argb: Long) {
        context.atelierDataStore.edit {
            it[Keys.USE_CUSTOM_COLORS] = true
            it[Keys.CUSTOM_SECONDARY_COLOR] = argb or 0xFF000000L
        }
    }

    suspend fun setDefaultEngineMode(mode: UpscaleEngineMode) {
        context.atelierDataStore.edit { it[Keys.DEFAULT_ENGINE] = mode.id }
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

    private fun androidx.compose.ui.graphics.Color.toArgbLong(): Long {
        val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
    }
}
