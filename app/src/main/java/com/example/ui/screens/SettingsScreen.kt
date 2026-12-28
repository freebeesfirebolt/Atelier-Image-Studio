package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.upscale.OutputFormat
import com.example.core.upscale.UpscaleEngineMode
import com.example.data.local.AtelierSettings
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.EditorialBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.PaletteSwatchButton
import com.example.ui.theme.AccentColorSwatches
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.AtelierThemeTokens
import com.example.ui.theme.InterfaceColorSwatches
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.contrastingTextColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AtelierSettings,
    historyCount: Int,
    engineName: String,
    engineDescription: String,
    onSelectAccentTheme: (AccentThemePreset) -> Unit,
    onToggleDarkCanvas: (Boolean) -> Unit,
    onSetCustomPrimaryColor: (Long) -> Unit,
    onSetCustomSecondaryColor: (Long) -> Unit,
    onSelectDefaultEngine: (UpscaleEngineMode) -> Unit,
    onSelectDefaultFormat: (OutputFormat) -> Unit,
    onChangeDefaultQuality: (Int) -> Unit,
    onSaveFolderChanged: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFolderDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPrimaryPicker by remember { mutableStateOf(false) }
    var showSecondaryPicker by remember { mutableStateOf(false) }

    val activeAccent = MaterialTheme.colorScheme.primary
    val activeOnAccent = MaterialTheme.colorScheme.onPrimary
    val activeInterface = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Masthead
            Column {
                Text(
                    text = "PREFERENCES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = activeAccent
                )
                Text(
                    text = "Studio Settings",
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = PlayfairDisplayFamily),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Color Palette & Custom Theme Card
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Color Palette",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.useCustomColors) "Custom Two-Tone Theme" else settings.accentPreset.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = AtelierThemeTokens.colors.secondaryText
                        )
                    }
                    // Live 2-role swatch preview
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(activeInterface)
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(activeAccent)
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AccentThemePreset.entries.forEach { preset ->
                        PaletteSwatchButton(
                            preset = preset,
                            darkCanvas = settings.darkCanvas,
                            selected = !settings.useCustomColors && settings.accentPreset == preset,
                            onClick = { onSelectAccentTheme(preset) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = AtelierThemeTokens.colors.cardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                // Custom Colors Section
                Text(
                    text = "CUSTOM COLORS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AtelierThemeTokens.colors.secondaryText
                )
                Spacer(modifier = Modifier.height(10.dp))

                CustomColorRow(
                    title = "Primary Color · Interface",
                    subtitle = "Changes the overall canvas, cards, bars, and text contrast.",
                    color = activeInterface,
                    onClick = { showPrimaryPicker = true },
                    testTag = "custom_primary_color_row"
                )

                Spacer(modifier = Modifier.height(10.dp))

                CustomColorRow(
                    title = "Secondary Color · Buttons & Accents",
                    subtitle = "Changes buttons, active switches, sliders, chips, and highlights.",
                    color = activeAccent,
                    onClick = { showSecondaryPicker = true },
                    testTag = "custom_secondary_color_row"
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = AtelierThemeTokens.colors.cardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                // Light / Dark Canvas Toggle for presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDarkCanvas(!settings.darkCanvas) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(activeInterface)
                            .border(1.dp, AtelierThemeTokens.colors.cardBorder, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = if (AtelierThemeTokens.colors.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = contrastingTextColor(activeInterface),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.darkCanvas) "Dark Canvas Mode" else "Light Canvas Mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.useCustomColors) {
                                "Toggle to switch back to preset light/dark palettes."
                            } else {
                                "Pairs your selected preset with a deep or bright canvas."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AtelierThemeTokens.colors.secondaryText
                        )
                    }
                    Switch(
                        checked = settings.darkCanvas,
                        onCheckedChange = onToggleDarkCanvas,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = activeOnAccent,
                            checkedTrackColor = activeAccent
                        ),
                        modifier = Modifier.testTag("dark_canvas_switch")
                    )
                }
            }

            // Studio Defaults Card (Default upscale factor removed per user request)
            EditorialCard {
                Text(
                    text = "Studio Defaults",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "DEFAULT RESTORATION ENGINE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AtelierThemeTokens.colors.secondaryText
                )
                Spacer(modifier = Modifier.height(8.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    UpscaleEngineMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.defaultEngineMode == mode,
                            onClick = { onSelectDefaultEngine(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = UpscaleEngineMode.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = activeAccent,
                                activeContentColor = activeOnAccent,
                                inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                activeBorderColor = activeAccent,
                                inactiveBorderColor = AtelierThemeTokens.colors.cardBorder
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("default_engine_${mode.id}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "DEFAULT OUTPUT FORMAT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AtelierThemeTokens.colors.secondaryText
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutputFormat.entries.forEach { format ->
                        FilterChip(
                            selected = settings.defaultFormat == format,
                            onClick = { onSelectDefaultFormat(format) },
                            label = { Text(format.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = activeAccent,
                                selectedLabelColor = activeOnAccent
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("default_format_${format.extension}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Default Lossy Quality",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${settings.defaultQuality}%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = activeAccent
                    )
                }
                Slider(
                    value = settings.defaultQuality.toFloat(),
                    onValueChange = { onChangeDefaultQuality(it.roundToInt()) },
                    valueRange = 1f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = activeAccent,
                        activeTrackColor = activeAccent
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = AtelierThemeTokens.colors.cardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                // Save Folder Path
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Save Folder Path",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pictures/${settings.saveFolderName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AtelierThemeTokens.colors.secondaryText
                        )
                    }
                    IconButton(
                        onClick = { showFolderDialog = true },
                        modifier = Modifier.testTag("edit_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit save folder name",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Engine & Privacy Card
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = engineName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    EditorialBadge(
                        text = "READY",
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = engineDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = AtelierThemeTokens.colors.secondaryText
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "100% Offline · Zero cloud uploads · Zero API keys · Zero paywalls",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OfflinePin,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Uses Android Photo Picker & MediaStore with zero broad storage permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AtelierThemeTokens.colors.secondaryText
                    )
                }

                if (historyCount > 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clear_archive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Clear Local Archive ($historyCount)",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showPrimaryPicker) {
        ColorPickerDialog(
            title = "Primary Interface Color",
            subtitle = "Sets the overall app background, cards, navigation bar, and automatic high-contrast text.",
            initialColorArgb = activeInterface.toArgbLong(),
            quickSwatches = InterfaceColorSwatches,
            onDismiss = { showPrimaryPicker = false },
            onConfirm = { newArgb ->
                onSetCustomPrimaryColor(newArgb)
                showPrimaryPicker = false
            }
        )
    }

    if (showSecondaryPicker) {
        ColorPickerDialog(
            title = "Secondary Accent Color",
            subtitle = "Sets all buttons, active switches, sliders, chips, progress indicators, and highlights.",
            initialColorArgb = activeAccent.toArgbLong(),
            quickSwatches = AccentColorSwatches,
            onDismiss = { showSecondaryPicker = false },
            onConfirm = { newArgb ->
                onSetCustomSecondaryColor(newArgb)
                showSecondaryPicker = false
            }
        )
    }

    if (showFolderDialog) {
        var folderDraft by remember(settings.saveFolderName) { mutableStateOf(settings.saveFolderName) }
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            containerColor = AtelierThemeTokens.colors.elevatedCard,
            title = { Text("Save Folder Name", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Exports are saved inside your device's Pictures directory.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AtelierThemeTokens.colors.secondaryText
                    )
                    OutlinedTextField(
                        value = folderDraft,
                        onValueChange = { folderDraft = it },
                        label = { Text("Folder inside Pictures/") },
                        prefix = { Text("Pictures/") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveFolderChanged(folderDraft)
                        showFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeAccent,
                        contentColor = activeOnAccent
                    )
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = AtelierThemeTokens.colors.elevatedCard,
            title = { Text("Clear Archive?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Removes all $historyCount cached items from Atelier's Gallery history. Images already exported to your Photos app will remain untouched.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtelierThemeTokens.colors.secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CustomColorRow(
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val hexText = String.format("#%06X", (color.toArgbLong() and 0xFFFFFFL).toInt())
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AtelierThemeTokens.colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Colorize,
                    contentDescription = null,
                    tint = contrastingTextColor(color),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AtelierThemeTokens.colors.secondaryText
                )
            }
            EditorialBadge(
                text = hexText,
                backgroundColor = AtelierThemeTokens.colors.elevatedCard,
                contentColor = MaterialTheme.colorScheme.onSurface,
                borderColor = AtelierThemeTokens.colors.cardBorder
            )
        }
    }
}

private fun Color.toArgbLong(): Long {
    val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
    val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
}
