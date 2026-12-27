package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core 5-color editorial palette
val PaletteRoyalMaroon = Color(0xFF780000)
val PaletteCrimson = Color(0xFFC1121F)
val PaletteWarmCream = Color(0xFFFDF0D5)
val PaletteDeepNavy = Color(0xFF003049)
val PaletteSteelBlue = Color(0xFF669BBC)

// Elevated surface tones derived cleanly from the base canvases
val LightCanvas = PaletteWarmCream
val LightCardSurface = Color(0xFFFFF8EB)
val LightSurfaceHigh = Color(0xFFF6E6C6)
val LightOutline = Color(0xFFD8C5A3)
val LightOutlineSubtle = Color(0xFFE8D8B9)
val LightSecondaryText = Color(0xFF3E5E72)

val DarkCanvas = PaletteDeepNavy
val DarkCardSurface = Color(0xFF062537)
val DarkSurfaceHigh = Color(0xFF0D3A54)
val DarkOutline = Color(0xFF285570)
val DarkOutlineSubtle = Color(0xFF1A435B)
val DarkSecondaryText = Color(0xFFA9C5D6)

// Transparency checkerboard colors
val CheckerLightA = Color(0xFFFFFFFF)
val CheckerLightB = Color(0xFFE6DEC8)
val CheckerDarkA = Color(0xFF16384C)
val CheckerDarkB = Color(0xFF0A2434)

/**
 * The 5 selectable accent themes anchored in the user's editorial palette.
 */
enum class AccentThemePreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val primary: Color,
    val accent: Color,
    val secondary: Color,
    val isLightPrimary: Boolean = false
) {
    ROYAL_MAROON(
        id = "royal_maroon",
        label = "Royal Maroon",
        shortLabel = "Maroon",
        primary = PaletteRoyalMaroon,
        accent = PaletteCrimson,
        secondary = PaletteSteelBlue
    ),
    CRIMSON_STUDIO(
        id = "crimson_studio",
        label = "Crimson Studio",
        shortLabel = "Crimson",
        primary = PaletteCrimson,
        accent = PaletteRoyalMaroon,
        secondary = PaletteDeepNavy
    ),
    MIDNIGHT_NAVY(
        id = "midnight_navy",
        label = "Midnight Navy",
        shortLabel = "Navy",
        primary = PaletteDeepNavy,
        accent = PaletteSteelBlue,
        secondary = PaletteCrimson
    ),
    STEEL_HORIZON(
        id = "steel_horizon",
        label = "Steel Horizon",
        shortLabel = "Steel",
        primary = PaletteSteelBlue,
        accent = PaletteDeepNavy,
        secondary = PaletteRoyalMaroon
    ),
    WARM_PARCHMENT(
        id = "warm_parchment",
        label = "Warm Parchment",
        shortLabel = "Cream",
        primary = PaletteWarmCream,
        accent = PaletteRoyalMaroon,
        secondary = PaletteDeepNavy,
        isLightPrimary = true
    );

    companion object {
        fun fromId(id: String?): AccentThemePreset =
            entries.firstOrNull { it.id == id } ?: ROYAL_MAROON
    }
}

val BackdropPaletteColors: List<Pair<String, Long>> = listOf(
    "Cream" to 0xFFFDF0D5L,
    "Maroon" to 0xFF780000L,
    "Crimson" to 0xFFC1121FL,
    "Navy" to 0xFF003049L,
    "Steel" to 0xFF669BBCL
)
