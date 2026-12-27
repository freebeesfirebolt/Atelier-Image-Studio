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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.luminance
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
import com.example.core.upscale.UpscaleProgress
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.AtelierThemeTokens
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteWarmCream
import com.example.ui.theme.PlayfairDisplayFamily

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
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ringColor = if (selected) MaterialTheme.colorScheme.onBackground else AtelierThemeTokens.colors.cardBorder
    val checkColor = if (preset.primary.luminance() > 0.45f) PaletteDeepNavy else PaletteWarmCream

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
                .size(48.dp)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = ringColor,
                    shape = CircleShape
                )
                .padding(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(preset.primary)
                    .border(
                        width = if (preset == AccentThemePreset.WARM_PARCHMENT) 1.dp else 0.dp,
                        color = if (preset == AccentThemePreset.WARM_PARCHMENT) {
                            PaletteDeepNavy.copy(alpha = 0.25f)
                        } else Color.Transparent,
                        shape = CircleShape
                    )
            ) {
                // Subtle accent corner arc dot representing the secondary accent
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = checkColor,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(preset.accent)
                    )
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
                    color = if (AtelierThemeTokens.colors.preset == AccentThemePreset.WARM_PARCHMENT &&
                        !AtelierThemeTokens.colors.isDark
                    ) {
                        AtelierThemeTokens.colors.accentColor
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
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
fun CustomHexBackdropDialog(
    initialColorArgb: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialHex = remember(initialColorArgb) {
        String.format("%06X", (initialColorArgb and 0xFFFFFFL).toInt())
    }
    var hexInput by remember { mutableStateOf(initialHex) }
    val sanitized = hexInput.trim().removePrefix("#").uppercase()
    val parsedColor = remember(sanitized) {
        if (sanitized.length == 6 && sanitized.all { it in "0123456789ABCDEF" }) {
            (0xFF000000L or sanitized.toLong(16))
        } else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AtelierThemeTokens.colors.elevatedCard,
        title = {
            Text(
                text = "Custom Backdrop Color",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Enter any 6-digit hex code to composite behind your cutout subject.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtelierThemeTokens.colors.secondaryText
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(parsedColor?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, AtelierThemeTokens.colors.cardBorder, RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw.removePrefix("#").take(6)
                        },
                        label = { Text("Hex Color") },
                        prefix = { Text("#") },
                        singleLine = true,
                        isError = parsedColor == null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_hex_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedColor?.let(onConfirm) },
                enabled = parsedColor != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("confirm_hex_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
