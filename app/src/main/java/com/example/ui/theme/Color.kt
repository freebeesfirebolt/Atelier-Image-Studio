package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core 5-color editorial palette
val PaletteRoyalMaroon = Color(0xFF780000)
val PaletteCrimson = Color(0xFFC1121F)
val PaletteWarmCream = Color(0xFFFDF0D5)
val PaletteDeepNavy = Color(0xFF003049)
val PaletteSteelBlue = Color(0xFF669BBC)

// High-contrast ink pairs for automatic luminance adaptation
val InkDark = Color(0xFF002438)
val InkLight = Color(0xFFFFF8EB)

// Transparency checkerboard colors
val CheckerLightA = Color(0xFFFFFFFF)
val CheckerLightB = Color(0xFFE6DEC8)
val CheckerDarkA = Color(0xFF1A3A4E)
val CheckerDarkB = Color(0xFF0C2433)

/**
 * The 5 selectable palette presets. Each preset defines both:
 *  - interfaceColor (Primary): drives the overall canvas, cards, bars, and borders
 *  - buttonAccent (Secondary): drives buttons, active controls, switches, sliders, and accents
 */
enum class AccentThemePreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val lightInterface: Color,
    val darkInterface: Color,
    val lightAccent: Color,
    val darkAccent: Color,
    val secondaryHighlight: Color
) {
    ROYAL_MAROON(
        id = "royal_maroon",
        label = "Royal Maroon",
        shortLabel = "Maroon",
        lightInterface = PaletteWarmCream,
        darkInterface = Color(0xFF230A0A),
        lightAccent = PaletteRoyalMaroon,
        darkAccent = Color(0xFFE05A5A),
        secondaryHighlight = PaletteSteelBlue
    ),
    CRIMSON_STUDIO(
        id = "crimson_studio",
        label = "Crimson Studio",
        shortLabel = "Crimson",
        lightInterface = Color(0xFFFBE9E7),
        darkInterface = Color(0xFF2B0B10),
        lightAccent = PaletteCrimson,
        darkAccent = Color(0xFFFF6E6E),
        secondaryHighlight = PaletteDeepNavy
    ),
    MIDNIGHT_NAVY(
        id = "midnight_navy",
        label = "Midnight Navy",
        shortLabel = "Navy",
        lightInterface = Color(0xFFE7EFF5),
        darkInterface = PaletteDeepNavy,
        lightAccent = PaletteDeepNavy,
        darkAccent = PaletteSteelBlue,
        secondaryHighlight = PaletteCrimson
    ),
    STEEL_HORIZON(
        id = "steel_horizon",
        label = "Steel Horizon",
        shortLabel = "Steel",
        lightInterface = Color(0xFFEDF5F9),
        darkInterface = Color(0xFF102A3A),
        lightAccent = PaletteSteelBlue,
        darkAccent = Color(0xFF8EC1E0),
        secondaryHighlight = PaletteRoyalMaroon
    ),
    WARM_PARCHMENT(
        id = "warm_parchment",
        label = "Warm Parchment",
        shortLabel = "Cream",
        lightInterface = Color(0xFFF3E4C5),
        darkInterface = Color(0xFF1E1812),
        lightAccent = Color(0xFF5C3D2E),
        darkAccent = PaletteWarmCream,
        secondaryHighlight = PaletteRoyalMaroon
    );

    val primary: Color get() = lightAccent
    val accent: Color get() = secondaryHighlight
    val swatchInterface: Color get() = lightInterface
    val swatchAccent: Color get() = lightAccent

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

/** Quick swatches for Custom Primary Color (Overall Interface). */
val InterfaceColorSwatches: List<Pair<String, Long>> = listOf(
    "Cream" to 0xFFFDF0D5L,
    "Ivory" to 0xFFF7F7F2L,
    "Mist" to 0xFFE7EFF5L,
    "Blush" to 0xFFFBE9E7L,
    "Sage" to 0xFFE6EFE8L,
    "Navy" to 0xFF003049L,
    "Charcoal" to 0xFF171A1FL,
    "Oxblood" to 0xFF2B0B10L
)

/** Quick swatches for Custom Secondary Color (Buttons & Accents). */
val AccentColorSwatches: List<Pair<String, Long>> = listOf(
    "Maroon" to 0xFF780000L,
    "Crimson" to 0xFFC1121FL,
    "Navy" to 0xFF003049L,
    "Steel" to 0xFF669BBCL,
    "Forest" to 0xFF215E4AL,
    "Amber" to 0xFFB86B14L,
    "Plum" to 0xFF5D2E66L,
    "Coral" to 0xFFD9534FL
)
