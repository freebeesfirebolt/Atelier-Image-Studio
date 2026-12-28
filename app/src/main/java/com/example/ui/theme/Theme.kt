package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

@Immutable
data class AtelierExtendedColors(
    val preset: AccentThemePreset,
    val useCustomColors: Boolean,
    val isDark: Boolean,
    val interfaceColor: Color,
    val buttonAccentColor: Color,
    val elevatedCard: Color,
    val cardBorder: Color,
    val accentColor: Color,
    val onAccentColor: Color,
    val secondaryText: Color,
    val checkerA: Color,
    val checkerB: Color,
    val highContrastButtonBorder: Color?
)

val LocalAtelierColors = staticCompositionLocalOf {
    AtelierExtendedColors(
        preset = AccentThemePreset.ROYAL_MAROON,
        useCustomColors = false,
        isDark = false,
        interfaceColor = PaletteWarmCream,
        buttonAccentColor = PaletteRoyalMaroon,
        elevatedCard = Color(0xFFFFF8EB),
        cardBorder = Color(0xFFE6D6B7),
        accentColor = PaletteRoyalMaroon,
        onAccentColor = InkLight,
        secondaryText = Color(0xFF3E5E72),
        checkerA = CheckerLightA,
        checkerB = CheckerLightB,
        highContrastButtonBorder = null
    )
}

private fun contrastRatio(a: Color, b: Color): Float {
    val l1 = a.luminance()
    val l2 = b.luminance()
    val bright = max(l1, l2)
    val dark = min(l1, l2)
    return (bright + 0.05f) / (dark + 0.05f)
}

fun contrastingTextColor(background: Color): Color {
    return if (contrastRatio(background, InkDark) >= contrastRatio(background, InkLight)) {
        InkDark
    } else {
        InkLight
    }
}

/**
 * Builds the reactive Material 3 color scheme where:
 *  - interfaceColor (Primary) drives the overall app background, cards, bars, and borders.
 *  - buttonAccent (Secondary) drives all primary buttons, switches, sliders, chips, nav indicator, and accents.
 */
fun buildAtelierColorScheme(
    preset: AccentThemePreset,
    darkTheme: Boolean,
    useCustomColors: Boolean = false,
    customPrimaryColor: Long = 0xFFFDF0D5L,
    customSecondaryColor: Long = 0xFF780000L
): Pair<ColorScheme, AtelierExtendedColors> {
    val interfaceColor = if (useCustomColors) {
        Color(customPrimaryColor or 0xFF000000L)
    } else {
        if (darkTheme) preset.darkInterface else preset.lightInterface
    }

    val buttonAccent = if (useCustomColors) {
        Color(customSecondaryColor or 0xFF000000L)
    } else {
        if (darkTheme) preset.darkAccent else preset.lightAccent
    }

    val isEffectivelyDark = interfaceColor.luminance() < 0.42f
    val onCanvas = contrastingTextColor(interfaceColor)
    val onButton = contrastingTextColor(buttonAccent)

    // Derive cohesive surface hierarchy straight from the chosen interface color
    val elevatedCard = if (isEffectivelyDark) {
        lerp(interfaceColor, Color.White, 0.075f)
    } else {
        lerp(interfaceColor, Color.White, 0.48f)
    }
    val surfaceHigh = if (isEffectivelyDark) {
        lerp(interfaceColor, Color.White, 0.14f)
    } else {
        lerp(interfaceColor, Color.Black, 0.055f)
    }
    val surfaceHighest = if (isEffectivelyDark) {
        lerp(interfaceColor, Color.White, 0.21f)
    } else {
        lerp(interfaceColor, Color.Black, 0.095f)
    }
    val surfaceLowest = if (isEffectivelyDark) {
        lerp(interfaceColor, Color.Black, 0.25f)
    } else {
        lerp(interfaceColor, Color.White, 0.72f)
    }
    val outlineColor = if (isEffectivelyDark) {
        lerp(interfaceColor, Color.White, 0.26f)
    } else {
        lerp(interfaceColor, Color.Black, 0.19f)
    }
    val outlineSubtle = if (isEffectivelyDark) {
        lerp(interfaceColor, Color.White, 0.15f)
    } else {
        lerp(interfaceColor, Color.Black, 0.11f)
    }
    val secondaryText = lerp(onCanvas, interfaceColor, 0.34f)

    // If the user picks an accent that closely matches the interface color, add a subtle button rim
    val buttonBorder = if (contrastRatio(buttonAccent, interfaceColor) < 1.35f) {
        onCanvas.copy(alpha = 0.32f)
    } else {
        null
    }

    val containerAlpha = if (isEffectivelyDark) 0.28f else 0.15f
    val primaryContainer = lerp(interfaceColor, buttonAccent, containerAlpha)
    val onPrimaryContainer = if (contrastRatio(buttonAccent, primaryContainer) >= 3.2f) {
        buttonAccent
    } else {
        onCanvas
    }

    val supportingSecondary = if (useCustomColors) {
        lerp(buttonAccent, onCanvas, 0.20f)
    } else {
        preset.secondaryHighlight
    }
    val onSupportingSecondary = contrastingTextColor(supportingSecondary)
    val errorColor = if (isEffectivelyDark) Color(0xFFFF7A7A) else PaletteCrimson

    val scheme = if (isEffectivelyDark) {
        darkColorScheme(
            primary = buttonAccent,
            onPrimary = onButton,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = supportingSecondary,
            onSecondary = onSupportingSecondary,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = onCanvas,
            tertiary = buttonAccent,
            onTertiary = onButton,
            tertiaryContainer = primaryContainer,
            onTertiaryContainer = onPrimaryContainer,
            background = interfaceColor,
            onBackground = onCanvas,
            surface = interfaceColor,
            onSurface = onCanvas,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = elevatedCard,
            surfaceContainer = elevatedCard,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = outlineColor,
            outlineVariant = outlineSubtle,
            error = errorColor,
            onError = contrastingTextColor(errorColor)
        )
    } else {
        lightColorScheme(
            primary = buttonAccent,
            onPrimary = onButton,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = supportingSecondary,
            onSecondary = onSupportingSecondary,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = onCanvas,
            tertiary = buttonAccent,
            onTertiary = onButton,
            tertiaryContainer = primaryContainer,
            onTertiaryContainer = onPrimaryContainer,
            background = interfaceColor,
            onBackground = onCanvas,
            surface = interfaceColor,
            onSurface = onCanvas,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = elevatedCard,
            surfaceContainer = elevatedCard,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = outlineColor,
            outlineVariant = outlineSubtle,
            error = errorColor,
            onError = contrastingTextColor(errorColor)
        )
    }

    val extended = AtelierExtendedColors(
        preset = preset,
        useCustomColors = useCustomColors,
        isDark = isEffectivelyDark,
        interfaceColor = interfaceColor,
        buttonAccentColor = buttonAccent,
        elevatedCard = elevatedCard,
        cardBorder = outlineSubtle,
        accentColor = buttonAccent,
        onAccentColor = onButton,
        secondaryText = secondaryText,
        checkerA = if (isEffectivelyDark) CheckerDarkA else CheckerLightA,
        checkerB = if (isEffectivelyDark) CheckerDarkB else CheckerLightB,
        highContrastButtonBorder = buttonBorder
    )

    return scheme to extended
}

val AtelierShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AtelierTheme(
    accentPreset: AccentThemePreset = AccentThemePreset.ROYAL_MAROON,
    darkTheme: Boolean = false,
    useCustomColors: Boolean = false,
    customPrimaryColor: Long = 0xFFFDF0D5L,
    customSecondaryColor: Long = 0xFF780000L,
    content: @Composable () -> Unit
) {
    val (colorScheme, extendedColors) = buildAtelierColorScheme(
        preset = accentPreset,
        darkTheme = darkTheme,
        useCustomColors = useCustomColors,
        customPrimaryColor = customPrimaryColor,
        customSecondaryColor = customSecondaryColor
    )

    CompositionLocalProvider(LocalAtelierColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AtelierTypography,
            shapes = AtelierShapes,
            content = content
        )
    }
}

object AtelierThemeTokens {
    val colors: AtelierExtendedColors
        @Composable
        get() = LocalAtelierColors.current
}
