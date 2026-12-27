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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

@Immutable
data class AtelierExtendedColors(
    val preset: AccentThemePreset,
    val isDark: Boolean,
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
        isDark = false,
        elevatedCard = LightCardSurface,
        cardBorder = LightOutlineSubtle,
        accentColor = PaletteCrimson,
        onAccentColor = PaletteWarmCream,
        secondaryText = LightSecondaryText,
        checkerA = CheckerLightA,
        checkerB = CheckerLightB,
        highContrastButtonBorder = null
    )
}

private fun contrastingOnColor(background: Color): Color {
    return if (background.luminance() > 0.45f) PaletteDeepNavy else PaletteWarmCream
}

fun buildAtelierColorScheme(
    preset: AccentThemePreset,
    darkTheme: Boolean
): Pair<ColorScheme, AtelierExtendedColors> {
    // Ensure high contrast when primary blends into canvas (e.g., Warm Parchment on Light, Midnight Navy on Dark)
    val effectivePrimary = when {
        preset == AccentThemePreset.WARM_PARCHMENT && !darkTheme -> PaletteWarmCream
        preset == AccentThemePreset.MIDNIGHT_NAVY && darkTheme -> PaletteSteelBlue
        else -> preset.primary
    }

    val effectiveSecondary = when {
        preset == AccentThemePreset.CRIMSON_STUDIO && darkTheme -> PaletteSteelBlue
        preset == AccentThemePreset.WARM_PARCHMENT && darkTheme -> PaletteSteelBlue
        else -> preset.secondary
    }

    val onPrimary = if (preset == AccentThemePreset.WARM_PARCHMENT) {
        PaletteDeepNavy
    } else {
        contrastingOnColor(effectivePrimary)
    }

    val onSecondary = contrastingOnColor(effectiveSecondary)
    val effectiveAccent = if (preset == AccentThemePreset.STEEL_HORIZON && darkTheme) {
        PaletteCrimson
    } else {
        preset.accent
    }
    val onAccent = contrastingOnColor(effectiveAccent)

    val buttonBorder = when {
        preset == AccentThemePreset.WARM_PARCHMENT && !darkTheme -> PaletteDeepNavy.copy(alpha = 0.28f)
        preset == AccentThemePreset.MIDNIGHT_NAVY && darkTheme -> PaletteWarmCream.copy(alpha = 0.22f)
        else -> null
    }

    val scheme = if (darkTheme) {
        val primaryContainer = effectivePrimary.copy(alpha = 0.26f)
        darkColorScheme(
            primary = effectivePrimary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = PaletteWarmCream,
            secondary = effectiveSecondary,
            onSecondary = onSecondary,
            secondaryContainer = DarkSurfaceHigh,
            onSecondaryContainer = PaletteWarmCream,
            tertiary = effectiveAccent,
            onTertiary = onAccent,
            tertiaryContainer = effectiveAccent.copy(alpha = 0.24f),
            onTertiaryContainer = PaletteWarmCream,
            background = DarkCanvas,
            onBackground = PaletteWarmCream,
            surface = DarkCanvas,
            onSurface = PaletteWarmCream,
            surfaceVariant = DarkSurfaceHigh,
            onSurfaceVariant = DarkSecondaryText,
            surfaceContainerLowest = Color(0xFF041C2A),
            surfaceContainerLow = DarkCardSurface,
            surfaceContainer = DarkCardSurface,
            surfaceContainerHigh = DarkSurfaceHigh,
            surfaceContainerHighest = Color(0xFF144562),
            outline = DarkOutline,
            outlineVariant = DarkOutlineSubtle,
            error = Color(0xFFFF6B6B),
            onError = PaletteDeepNavy
        )
    } else {
        val primaryContainer = when (preset) {
            AccentThemePreset.WARM_PARCHMENT -> Color(0xFFF3E2BE)
            else -> effectivePrimary.copy(alpha = 0.12f)
        }
        val onPrimaryContainer = if (preset == AccentThemePreset.WARM_PARCHMENT) {
            PaletteDeepNavy
        } else {
            effectivePrimary
        }
        lightColorScheme(
            primary = effectivePrimary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = effectiveSecondary,
            onSecondary = onSecondary,
            secondaryContainer = LightSurfaceHigh,
            onSecondaryContainer = PaletteDeepNavy,
            tertiary = effectiveAccent,
            onTertiary = onAccent,
            tertiaryContainer = effectiveAccent.copy(alpha = 0.13f),
            onTertiaryContainer = effectiveAccent,
            background = LightCanvas,
            onBackground = PaletteDeepNavy,
            surface = LightCanvas,
            onSurface = PaletteDeepNavy,
            surfaceVariant = LightSurfaceHigh,
            onSurfaceVariant = LightSecondaryText,
            surfaceContainerLowest = Color(0xFFFFFCF5),
            surfaceContainerLow = LightCardSurface,
            surfaceContainer = LightCardSurface,
            surfaceContainerHigh = LightSurfaceHigh,
            surfaceContainerHighest = Color(0xFFEEDBB8),
            outline = LightOutline,
            outlineVariant = LightOutlineSubtle,
            error = PaletteCrimson,
            onError = PaletteWarmCream
        )
    }

    val extended = AtelierExtendedColors(
        preset = preset,
        isDark = darkTheme,
        elevatedCard = if (darkTheme) DarkCardSurface else LightCardSurface,
        cardBorder = if (darkTheme) DarkOutlineSubtle else LightOutlineSubtle,
        accentColor = effectiveAccent,
        onAccentColor = onAccent,
        secondaryText = if (darkTheme) DarkSecondaryText else LightSecondaryText,
        checkerA = if (darkTheme) CheckerDarkA else CheckerLightA,
        checkerB = if (darkTheme) CheckerDarkB else CheckerLightB,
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
    content: @Composable () -> Unit
) {
    val (colorScheme, extendedColors) = buildAtelierColorScheme(accentPreset, darkTheme)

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
