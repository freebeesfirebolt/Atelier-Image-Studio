package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.core.upscale.UpscaleProgress
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.AtelierThemeTokens
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.contrastingTextColor
import kotlin.math.roundToInt

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AtelierThemeTokens.colors.elevatedCard,
    borderColor: Color = AtelierThemeTokens.colors.cardBorder,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun CheckerboardBackground(
    modifier: Modifier = Modifier,
    squareSizeDp: Dp = 12.dp
) {
    val colorA = AtelierThemeTokens.colors.checkerA
    val colorB = AtelierThemeTokens.colors.checkerB
    Canvas(modifier = modifier) {
        val sq = squareSizeDp.toPx()
        val cols = (size.width / sq).toInt() + 1
        val rows = (size.height / sq).toInt() + 1
        drawRect(color = colorA)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if ((r + c) % 2 == 1) {
                    drawRect(
                        color = colorB,
                        topLeft = Offset(c * sq, r * sq),
                        size = Size(sq, sq)
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    borderColor: Color? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaletteSwatchButton(
    preset: AccentThemePreset,
    darkCanvas: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ifaceColor = if (darkCanvas) preset.darkInterface else preset.lightInterface
    val accentColor = if (darkCanvas) preset.darkAccent else preset.lightAccent
    val ringColor = if (selected) MaterialTheme.colorScheme.primary else AtelierThemeTokens.colors.cardBorder
    val checkColor = contrastingTextColor(accentColor)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .semantics {
                contentDescription = "${preset.label} color theme${if (selected) ", selected" else ""}"
            }
            .testTag("theme_swatch_${preset.id}")
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = ringColor,
                    shape = CircleShape
                )
                .padding(4.dp)
        ) {
            // Outer disc shows Primary (interface) color; inner core shows Secondary (button/accent)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(ifaceColor)
                    .border(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                        shape = CircleShape
                    )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = checkColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = preset.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onBackground else AtelierThemeTokens.colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ProcessingOverlayDialog(
    progress: UpscaleProgress,
    onCancel: () -> Unit
) {
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "upscale_progress"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = AtelierThemeTokens.colors.elevatedCard,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, AtelierThemeTokens.colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("processing_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = if (progress.totalTiles > 1) Icons.Rounded.GridView else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = progress.stageTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairDisplayFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = progress.stageDetail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtelierThemeTokens.colors.secondaryText
                )

                Spacer(modifier = Modifier.height(20.dp))

                LinearProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (progress.totalTiles > 0) {
                            "Tile ${progress.currentTile}/${progress.totalTiles} · Pass ${progress.passIndex}/${progress.totalPasses}"
                        } else {
                            "Pass ${progress.passIndex} of ${progress.totalPasses}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AtelierThemeTokens.colors.secondaryText
                    )
                    Text(
                        text = "${(animatedFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_processing_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun ColorPickerDialog(
    title: String,
    subtitle: String,
    initialColorArgb: Long,
    quickSwatches: List<Pair<String, Long>> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val cleanInitial = initialColorArgb and 0xFFFFFFL
    var red by remember(initialColorArgb) { mutableIntStateOf(((cleanInitial shr 16) and 0xFFL).toInt()) }
    var green by remember(initialColorArgb) { mutableIntStateOf(((cleanInitial shr 8) and 0xFFL).toInt()) }
    var blue by remember(initialColorArgb) { mutableIntStateOf((cleanInitial and 0xFFL).toInt()) }
    var hexInput by remember(initialColorArgb) {
        mutableStateOf(String.format("%06X", cleanInitial.toInt()))
    }

    val currentArgb = (0xFF000000L or (red.toLong() shl 16) or (green.toLong() shl 8) or blue.toLong())
    val currentColor = Color(currentArgb)
    val sanitized = hexInput.trim().removePrefix("#").uppercase()
    val hexValid = sanitized.length == 6 && sanitized.all { it in "0123456789ABCDEF" }

    fun updateFromRgb(r: Int, g: Int, b: Int) {
        red = r.coerceIn(0, 255)
        green = g.coerceIn(0, 255)
        blue = b.coerceIn(0, 255)
        hexInput = String.format("%02X%02X%02X", red, green, blue)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AtelierThemeTokens.colors.elevatedCard,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairDisplayFamily)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AtelierThemeTokens.colors.secondaryText
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(currentColor)
                            .border(1.dp, AtelierThemeTokens.colors.cardBorder, RoundedCornerShape(16.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val next = raw.removePrefix("#").uppercase().take(6)
                            hexInput = next
                            if (next.length == 6 && next.all { it in "0123456789ABCDEF" }) {
                                val value = next.toInt(16)
                                red = (value shr 16) and 0xFF
                                green = (value shr 8) and 0xFF
                                blue = value and 0xFF
                            }
                        },
                        label = { Text("Hex Code") },
                        prefix = { Text("#") },
                        singleLine = true,
                        isError = !hexValid,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_picker_hex_input")
                    )
                }

                if (quickSwatches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickSwatches.forEach { (label, argb) ->
                            val swColor = Color(argb or 0xFF000000L)
                            val isSel = (argb and 0xFFFFFFL) == (currentArgb and 0xFFFFFFL)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swColor)
                                    .border(
                                        width = if (isSel) 2.5.dp else 1.dp,
                                        color = if (isSel) MaterialTheme.colorScheme.onSurface
                                        else AtelierThemeTokens.colors.cardBorder,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        val rgb = (argb and 0xFFFFFFL).toInt()
                                        updateFromRgb((rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF)
                                    }
                                    .semantics { contentDescription = "$label swatch" }
                            ) {
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = contrastingTextColor(swColor),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                RgbChannelSlider(
                    label = "R",
                    value = red,
                    activeColor = Color(0xFFD64545),
                    onValueChange = { updateFromRgb(it, green, blue) }
                )
                RgbChannelSlider(
                    label = "G",
                    value = green,
                    activeColor = Color(0xFF2E8B57),
                    onValueChange = { updateFromRgb(red, it, blue) }
                )
                RgbChannelSlider(
                    label = "B",
                    value = blue,
                    activeColor = Color(0xFF3A7CA5),
                    onValueChange = { updateFromRgb(red, green, it) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentArgb) },
                enabled = hexValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("color_picker_apply_button")
            ) {
                Text("Apply Color")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    activeColor: Color,
    onValueChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(16.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value.toString().padStart(3, ' '),
            style = MaterialTheme.typography.labelSmall,
            color = AtelierThemeTokens.colors.secondaryText,
            modifier = Modifier.width(28.dp)
        )
    }
}

@Composable
fun CustomHexBackdropDialog(
    initialColorArgb: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    ColorPickerDialog(
        title = "Custom Backdrop Color",
        subtitle = "Pick any color using RGB sliders or enter a 6-digit hex code for your cutout backdrop.",
        initialColorArgb = initialColorArgb,
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}
