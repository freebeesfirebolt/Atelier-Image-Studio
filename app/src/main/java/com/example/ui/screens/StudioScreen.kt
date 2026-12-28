package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.upscale.BackdropMode
import com.example.core.upscale.BuiltInSamplePhotos
import com.example.core.upscale.MAX_SAFE_OUTPUT_EDGE
import com.example.core.upscale.OutputFormat
import com.example.core.upscale.SamplePhoto
import com.example.core.upscale.SourceImage
import com.example.core.upscale.StudioToolMode
import com.example.core.upscale.UpscaleEngineMode
import com.example.core.upscale.UpscaleFactor
import com.example.ui.StudioUiState
import com.example.ui.components.CheckerboardBackground
import com.example.ui.components.CustomHexBackdropDialog
import com.example.ui.components.EditorialBadge
import com.example.ui.components.EditorialCard
import com.example.ui.theme.AtelierThemeTokens
import com.example.ui.theme.BackdropPaletteColors
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteWarmCream
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.contrastingTextColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    uiState: StudioUiState,
    onPickImageUri: (android.net.Uri) -> Unit,
    onSelectSample: (SamplePhoto) -> Unit,
    onToolModeSelected: (StudioToolMode) -> Unit,
    onEngineModeSelected: (UpscaleEngineMode) -> Unit,
    onFactorSelected: (UpscaleFactor) -> Unit,
    onSharpenLevelChanged: (Float) -> Unit,
    onPortraitToggle: (Boolean) -> Unit,
    onBgSensitivityChanged: (Float) -> Unit,
    onBackdropModeSelected: (BackdropMode) -> Unit,
    onSolidBackdropSelected: (Long) -> Unit,
    onFormatSelected: (OutputFormat) -> Unit,
    onQualityChanged: (Int) -> Unit,
    onStartAction: () -> Unit,
    onOpenThemeSettings: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImageUri(uri)
    }

    var showCustomHexDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val ctaAccentColor = MaterialTheme.colorScheme.primary
    val ctaContentColor = MaterialTheme.colorScheme.onPrimary
    val isBgMode = uiState.toolMode == StudioToolMode.REMOVE_BG

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar: Mode Switch Panel (Top-Left) + Quick Theme Pill (Top-Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StudioModeSwitchPanel(
                    activeMode = uiState.toolMode,
                    onModeSelected = onToolModeSelected
                )

                // Quick Theme Pill showing active Interface + Accent pair
                Surface(
                    shape = CircleShape,
                    color = AtelierThemeTokens.colors.elevatedCard,
                    border = BorderStroke(1.dp, AtelierThemeTokens.colors.cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onOpenThemeSettings)
                        .testTag("studio_theme_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(ctaAccentColor)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f),
                                    CircleShape
                                )
                        )
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Change color palette",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Editorial Masthead
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isBgMode) "CUTOUT STUDIO" else "ATELIER",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ctaAccentColor
                )
                Text(
                    text = if (isBgMode) "Remove BG" else "Image Studio",
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = PlayfairDisplayFamily),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OfflinePin,
                        contentDescription = null,
                        tint = ctaAccentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isBgMode) {
                            "100% offline · clean edge matting · transparent, solid, or blur"
                        } else {
                            "100% offline · zero cloud · memory-safe tiled upscaling"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AtelierThemeTokens.colors.secondaryText
                    )
                }
            }

            // Error Banner if any
            AnimatedVisibility(visible = uiState.errorMessage != null) {
                uiState.errorMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.11f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.40f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Dismiss",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onDismissError)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Active Source / Upload Hero Card
            SourcePreviewCard(
                source = uiState.selectedSource,
                isBgMode = isBgMode,
                backdropMode = uiState.backdropMode,
                solidBackdropColor = uiState.solidBackdropColor,
                onChoosePhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )

            // Quick-try Editorial Sample Strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "OR TRY A STUDIO SAMPLE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AtelierThemeTokens.colors.secondaryText
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BuiltInSamplePhotos.forEach { sample ->
                        val isSelected = (uiState.selectedSource as? SourceImage.LocalDrawable)?.resId == sample.resId
                        SampleChipCard(
                            sample = sample,
                            selected = isSelected,
                            onClick = { onSelectSample(sample) }
                        )
                    }
                }
            }

            // Mode-Specific Controls
            AnimatedContent(
                targetState = uiState.toolMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "studio_mode_controls"
            ) { mode ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (mode == StudioToolMode.UPSCALE) {
                        UpscaleModeControls(
                            uiState = uiState,
                            onEngineModeSelected = onEngineModeSelected,
                            onFactorSelected = onFactorSelected,
                            onSharpenLevelChanged = onSharpenLevelChanged,
                            onPortraitToggle = onPortraitToggle
                        )
                    } else {
                        RemoveBgModeControls(
                            uiState = uiState,
                            onBackdropModeSelected = onBackdropModeSelected,
                            onSolidBackdropSelected = onSolidBackdropSelected,
                            onBgSensitivityChanged = onBgSensitivityChanged,
                            onOpenCustomHex = { showCustomHexDialog = true }
                        )
                    }
                }
            }

            // Output Format & Quality Card (shared by both modes)
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Output Format",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = uiState.effectiveFormat.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AtelierThemeTokens.colors.secondaryText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutputFormat.entries.forEach { format ->
                        val isDisabled = uiState.requiresTransparencyFormat && !format.supportsTransparency
                        val isSelected = uiState.effectiveFormat == format
                        FilterChip(
                            selected = isSelected,
                            onClick = { onFormatSelected(format) },
                            enabled = !isDisabled,
                            label = {
                                Text(
                                    text = format.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = if (isDisabled) {
                                { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ctaAccentColor,
                                selectedLabelColor = ctaContentColor,
                                selectedLeadingIconColor = ctaContentColor
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("format_chip_${format.extension}")
                        )
                    }
                }

                if (uiState.requiresTransparencyFormat) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "JPEG is disabled while Transparent cutout is active — use PNG, WebP, or TIFF to preserve alpha.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AtelierThemeTokens.colors.secondaryText
                    )
                }

                AnimatedVisibility(visible = uiState.effectiveFormat.isLossy) {
                    Column(
                        modifier = Modifier.padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Compression Quality",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.quality}%",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = PlayfairDisplayFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ctaAccentColor
                            )
                        }
                        Slider(
                            value = uiState.quality.toFloat(),
                            onValueChange = { onQualityChanged(it.roundToInt()) },
                            valueRange = 1f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = ctaAccentColor,
                                activeTrackColor = ctaAccentColor
                            ),
                            modifier = Modifier.testTag("quality_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Smallest", style = MaterialTheme.typography.labelSmall, color = AtelierThemeTokens.colors.secondaryText)
                            Text("Sharpest", style = MaterialTheme.typography.labelSmall, color = AtelierThemeTokens.colors.secondaryText)
                        }
                    }
                }
            }

            // Primary Action CTA
            Button(
                onClick = onStartAction,
                enabled = uiState.selectedSource != null && !uiState.isProcessing,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ctaAccentColor,
                    contentColor = ctaContentColor
                ),
                border = AtelierThemeTokens.colors.highContrastButtonBorder?.let { BorderStroke(1.dp, it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag(if (isBgMode) "remove_bg_now_button" else "upscale_now_button")
            ) {
                Icon(
                    imageVector = if (isBgMode) Icons.Rounded.AutoFixHigh else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isBgMode) {
                        "Remove Background · ${uiState.effectiveFormat.label}"
                    } else {
                        "Upscale Now · ${uiState.factor.badge} ${uiState.effectiveFormat.label}"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showCustomHexDialog) {
        CustomHexBackdropDialog(
            initialColorArgb = uiState.solidBackdropColor,
            onDismiss = { showCustomHexDialog = false },
            onConfirm = { newArgb ->
                onSolidBackdropSelected(newArgb)
                showCustomHexDialog = false
            }
        )
    }
}

@Composable
private fun StudioModeSwitchPanel(
    activeMode: StudioToolMode,
    onModeSelected: (StudioToolMode) -> Unit
) {
    val activeBg = MaterialTheme.colorScheme.primary
    val activeFg = MaterialTheme.colorScheme.onPrimary

    Surface(
        shape = CircleShape,
        color = AtelierThemeTokens.colors.elevatedCard,
        border = BorderStroke(1.dp, AtelierThemeTokens.colors.cardBorder),
        tonalElevation = 2.dp,
        modifier = Modifier.testTag("studio_mode_switch_panel")
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudioToolMode.entries.forEach { mode ->
                val selected = activeMode == mode
                Surface(
                    shape = CircleShape,
                    color = if (selected) activeBg else Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onModeSelected(mode) }
                        .testTag("mode_tab_${mode.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (mode == StudioToolMode.UPSCALE) Icons.Rounded.AutoAwesome else Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = if (selected) activeFg else AtelierThemeTokens.colors.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) activeFg else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpscaleModeControls(
    uiState: StudioUiState,
    onEngineModeSelected: (UpscaleEngineMode) -> Unit,
    onFactorSelected: (UpscaleFactor) -> Unit,
    onSharpenLevelChanged: (Float) -> Unit,
    onPortraitToggle: (Boolean) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary

    // Restoration Engine Selector
    EditorialCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Restoration Engine",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            EditorialBadge(
                text = uiState.engineMode.badge,
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            UpscaleEngineMode.entries.forEachIndexed { index, mode ->
                val selected = uiState.engineMode == mode
                SegmentedButton(
                    selected = selected,
                    onClick = { onEngineModeSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = UpscaleEngineMode.entries.size
                    ),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = accent,
                        activeContentColor = onAccent,
                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                        activeBorderColor = accent,
                        inactiveBorderColor = AtelierThemeTokens.colors.cardBorder
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("engine_segment_${mode.id}")
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = uiState.engineMode.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AtelierThemeTokens.colors.secondaryText
        )

        Column(modifier = Modifier.padding(top = 14.dp)) {
            val clarityLabel = when {
                uiState.sharpenLevel < 0.40f -> "Subtle"
                uiState.sharpenLevel < 0.65f -> "Balanced"
                uiState.sharpenLevel < 0.85f -> "Crisp"
                else -> "Ultra Sharp"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3-Scale Clarity Strength",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$clarityLabel · ${(uiState.sharpenLevel * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
            Slider(
                value = uiState.sharpenLevel,
                onValueChange = onSharpenLevelChanged,
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent
                ),
                modifier = Modifier.testTag("clarity_strength_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Natural", style = MaterialTheme.typography.labelSmall, color = AtelierThemeTokens.colors.secondaryText)
                Text("Razor Crisp", style = MaterialTheme.typography.labelSmall, color = AtelierThemeTokens.colors.secondaryText)
            }
        }
    }

    // Upscale Factor Segmented Selector + Live Dimension Readout
    EditorialCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Upscale Factor",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            EditorialBadge(
                text = uiState.factor.title.uppercase(),
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            UpscaleFactor.entries.forEachIndexed { index, factor ->
                val selected = uiState.factor == factor
                SegmentedButton(
                    selected = selected,
                    onClick = { onFactorSelected(factor) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = UpscaleFactor.entries.size
                    ),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = accent,
                        activeContentColor = onAccent,
                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                        activeBorderColor = accent,
                        inactiveBorderColor = AtelierThemeTokens.colors.cardBorder
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("factor_segment_${factor.multiplier}x")
                ) {
                    Text(
                        text = factor.badge,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = uiState.factor.description,
            style = MaterialTheme.typography.bodySmall,
            color = AtelierThemeTokens.colors.secondaryText
        )

        uiState.dimensionEstimate?.let { est ->
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AtelierThemeTokens.colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ESTIMATED OUTPUT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AtelierThemeTokens.colors.secondaryText
                        )
                        Text(
                            text = "${est.formattedMegapixels} · ~${est.formattedEstimatedSize}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${est.sourceWidth}×${est.sourceHeight}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlayfairDisplayFamily,
                                color = AtelierThemeTokens.colors.secondaryText
                            )
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "upscaled to",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${est.targetWidth}×${est.targetHeight}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("estimated_dimensions_text")
                        )
                    }

                    if (uiState.factor == UpscaleFactor.X4 || uiState.factor == UpscaleFactor.X16 || est.isMemoryCapped) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (est.isMemoryCapped) {
                                    "Tiled memory-safe pass · capped at ${MAX_SAFE_OUTPUT_EDGE}px max edge for this device's RAM"
                                } else {
                                    "Tiled overlapping passes keep peak memory low while preserving razor-sharp seams"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AtelierThemeTokens.colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }

    // Portrait Enhance Toggle Card
    EnhancementToggleCard(
        icon = Icons.Rounded.FaceRetouchingNatural,
        title = "Portrait Enhance",
        subtitle = "Clarify eyes, restore facial detail, reduce noise, and gently smooth skin naturally.",
        checked = uiState.portraitEnhance,
        onCheckedChange = onPortraitToggle,
        switchTag = "portrait_enhance_switch"
    )
}

@Composable
private fun RemoveBgModeControls(
    uiState: StudioUiState,
    onBackdropModeSelected: (BackdropMode) -> Unit,
    onSolidBackdropSelected: (Long) -> Unit,
    onBgSensitivityChanged: (Float) -> Unit,
    onOpenCustomHex: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary

    EditorialCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Backdrop Style",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            EditorialBadge(
                text = uiState.backdropMode.label.uppercase(),
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackdropMode.entries.forEach { mode ->
                val selected = uiState.backdropMode == mode
                FilterChip(
                    selected = selected,
                    onClick = { onBackdropModeSelected(mode) },
                    label = { Text(mode.label) },
                    leadingIcon = if (mode == BackdropMode.SOFT_BLUR) {
                        { Icon(Icons.Rounded.BlurOn, contentDescription = null, Modifier.size(16.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent,
                        selectedLabelColor = onAccent,
                        selectedLeadingIconColor = onAccent
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("backdrop_mode_${mode.id}")
                )
            }
        }

        AnimatedVisibility(visible = uiState.backdropMode == BackdropMode.SOLID_COLOR) {
            Column(modifier = Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SOLID BACKDROP COLOR",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AtelierThemeTokens.colors.secondaryText
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackdropPaletteColors.forEach { (label, argb) ->
                        val isSel = uiState.solidBackdropColor == argb
                        val col = Color(argb)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (isSel) 2.5.dp else 1.dp,
                                    color = if (isSel) MaterialTheme.colorScheme.onBackground
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable { onSolidBackdropSelected(argb) }
                                .testTag("backdrop_color_$label")
                        ) {
                            if (isSel) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "$label backdrop selected",
                                    tint = contrastingTextColor(col),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenCustomHex,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("custom_hex_button")
                    ) {
                        Icon(Icons.Rounded.Colorize, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Custom", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val tolLabel = when {
            uiState.bgSensitivity < 0.35f -> "Gentle"
            uiState.bgSensitivity < 0.65f -> "Balanced"
            else -> "Aggressive"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Edge Tolerance",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$tolLabel · ${(uiState.bgSensitivity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Slider(
            value = uiState.bgSensitivity,
            onValueChange = onBgSensitivityChanged,
            valueRange = 0.15f..0.95f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            ),
            modifier = Modifier.testTag("bg_sensitivity_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Keep more edge", style = MaterialTheme.typography.labelSmall, color = AtelierThemeTokens.colors.secondaryText)
            Text("Tighter cutout", style = MaterialTheme.typography.labelSmall, color = AtelierThemeTokens.colors.secondaryText)
        }
    }
}

@Composable
private fun SourcePreviewCard(
    source: SourceImage?,
    isBgMode: Boolean,
    backdropMode: BackdropMode,
    solidBackdropColor: Long,
    onChoosePhoto: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = AtelierThemeTokens.colors.elevatedCard,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, AtelierThemeTokens.colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("source_preview_card")
    ) {
        if (source == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onChoosePhoto)
                    .padding(vertical = 44.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "Choose a Photo",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairDisplayFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Select any portrait, print scan, or artwork directly from your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AtelierThemeTokens.colors.secondaryText
                )
            }
        } else {
            val previewRatio = (source.width.toFloat() / source.height.coerceAtLeast(1))
                .coerceIn(0.85f, 1.45f)

            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(previewRatio)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .clickable(onClick = onChoosePhoto)
                ) {
                    if (isBgMode && backdropMode == BackdropMode.TRANSPARENT) {
                        CheckerboardBackground(modifier = Modifier.fillMaxSize())
                    } else if (isBgMode && backdropMode == BackdropMode.SOLID_COLOR) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(solidBackdropColor))
                        )
                    }

                    val model: Any = when (source) {
                        is SourceImage.LocalDrawable -> source.resId
                        is SourceImage.PickerUri -> source.uri
                    }
                    val fallbackPainter = if (isPreview && source is SourceImage.LocalDrawable) {
                        painterResource(source.resId)
                    } else null

                    AsyncImage(
                        model = model,
                        contentDescription = source.label,
                        placeholder = fallbackPainter,
                        error = fallbackPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(84.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, PaletteDeepNavy.copy(alpha = 0.72f))
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorialBadge(
                            text = "${source.width} × ${source.height}",
                            backgroundColor = PaletteDeepNavy.copy(alpha = 0.78f),
                            contentColor = PaletteWarmCream
                        )
                        if (isBgMode) {
                            EditorialBadge(
                                text = backdropMode.label.uppercase(),
                                backgroundColor = PaletteWarmCream.copy(alpha = 0.90f),
                                contentColor = PaletteDeepNavy
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = source.label,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairDisplayFamily),
                                color = PaletteWarmCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap image to pick from your library",
                                style = MaterialTheme.typography.bodySmall,
                                color = PaletteWarmCream.copy(alpha = 0.82f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = CircleShape,
                            color = PaletteWarmCream,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onChoosePhoto)
                                .testTag("choose_photo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = PaletteDeepNavy,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PaletteDeepNavy
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SampleChipCard(
    sample: SamplePhoto,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else AtelierThemeTokens.colors.cardBorder

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AtelierThemeTokens.colors.elevatedCard,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("sample_card_${sample.id}")
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val fallbackPainter = if (isPreview) painterResource(sample.resId) else null
            AsyncImage(
                model = sample.resId,
                contentDescription = sample.label,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.padding(end = 10.dp)) {
                Text(
                    text = sample.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (selected) "Active" else "Sample",
                    style = MaterialTheme.typography.labelSmall,
                    color = AtelierThemeTokens.colors.secondaryText
                )
            }
        }
    }
}

@Composable
private fun EnhancementToggleCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String
) {
    val activeAccent = MaterialTheme.colorScheme.primary
    val activeOnAccent = MaterialTheme.colorScheme.onPrimary

    EditorialCard(
        containerColor = if (checked) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            AtelierThemeTokens.colors.elevatedCard
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (checked) activeAccent else MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) activeOnAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AtelierThemeTokens.colors.secondaryText
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = activeOnAccent,
                    checkedTrackColor = activeAccent
                ),
                modifier = Modifier.testTag(switchTag)
            )
        }
    }
}
