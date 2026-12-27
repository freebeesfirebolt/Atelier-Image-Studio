package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.upscale.BackdropMode
import com.example.core.upscale.formatFileSize
import com.example.data.local.UpscaleHistoryEntity
import com.example.ui.components.CheckerboardBackground
import com.example.ui.components.EditorialBadge
import com.example.ui.theme.AccentThemePreset
import com.example.ui.theme.AtelierThemeTokens
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteWarmCream
import com.example.ui.theme.PlayfairDisplayFamily
import java.io.File
import kotlin.math.roundToInt

@Composable
fun CompareScreen(
    item: UpscaleHistoryEntity,
    onBack: () -> Unit,
    onSaveToPhotos: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val isParchmentLight = AtelierThemeTokens.colors.preset == AccentThemePreset.WARM_PARCHMENT &&
        !AtelierThemeTokens.colors.isDark
    val accentColor = if (isParchmentLight) AtelierThemeTokens.colors.accentColor else MaterialTheme.colorScheme.primary
    val onAccentColor = if (isParchmentLight) PaletteWarmCream else MaterialTheme.colorScheme.onPrimary

    val isTransparentCutout = item.backgroundRemoved && item.backdropMode == BackdropMode.TRANSPARENT
    val isTiff = item.format.extension == "tiff"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("compare_screen")
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("compare_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = "Before & After",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairDisplayFamily),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${item.sourceWidth}×${item.sourceHeight} → ${item.outputWidth}×${item.outputHeight} · ${formatFileSize(item.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AtelierThemeTokens.colors.secondaryText
                    )
                }
            }
            IconButton(
                onClick = {
                    zoomScale = if (zoomScale > 1.2f) 1f else 2.5f
                    panOffset = Offset.Zero
                },
                modifier = Modifier.testTag("compare_inspect_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomIn,
                    contentDescription = if (zoomScale > 1.2f) "Reset zoom" else "Inspect detail at 2.5x",
                    tint = if (zoomScale > 1.2f) accentColor else MaterialTheme.colorScheme.onBackground
                )
            }
            if (zoomScale > 1.05f) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "%.1f×".format(zoomScale),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Interactive Split-Screen Before & After Stage
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, AtelierThemeTokens.colors.cardBorder, RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            zoomScale = if (zoomScale > 1.2f) 1f else 2.5f
                            panOffset = Offset.Zero
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                        zoomScale = nextScale
                        panOffset = if (nextScale > 1.02f) {
                            Offset(
                                x = (panOffset.x + pan.x).coerceIn(-600f * (nextScale - 1f), 600f * (nextScale - 1f)),
                                y = (panOffset.y + pan.y).coerceIn(-600f * (nextScale - 1f), 600f * (nextScale - 1f))
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                }
        ) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val transformModifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )

            // Layer 1 (Full Right/Enhanced): Checkerboard if transparent + Enhanced image
            Box(modifier = transformModifier) {
                if (isTransparentCutout) {
                    CheckerboardBackground(modifier = Modifier.fillMaxSize(), squareSizeDp = 12.dp)
                }
                AsyncImage(
                    model = if (isTiff) File(item.originalCopyPath) else File(item.outputPath),
                    contentDescription = "Enhanced ${item.factor.badge} result",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Layer 2 (Clipped Left/Original)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * splitFraction) {
                            this@drawWithContent.drawContent()
                        }
                    }
            ) {
                Box(modifier = transformModifier) {
                    AsyncImage(
                        model = File(item.originalCopyPath),
                        contentDescription = "Original image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Draggable Vertical Divider Line + Handle
            val dividerOffsetX = (widthPx * splitFraction).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(dividerOffsetX - 24.dp.roundToPx(), 0) }
                    .width(48.dp)
                    .fillMaxHeight()
                    .pointerInput(widthPx) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            splitFraction = (splitFraction + dragAmount / widthPx.coerceAtLeast(1f))
                                .coerceIn(0.05f, 0.95f)
                        }
                    }
                    .testTag("compare_split_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .background(PaletteWarmCream.copy(alpha = 0.95f))
                )
                Surface(
                    shape = CircleShape,
                    color = PaletteWarmCream,
                    shadowElevation = 6.dp,
                    border = BorderStroke(2.dp, PaletteDeepNavy),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = "Drag to compare original and upscaled",
                            tint = PaletteDeepNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Floating Corner Badges
            EditorialBadge(
                text = "ORIGINAL",
                backgroundColor = PaletteDeepNavy.copy(alpha = 0.80f),
                contentColor = PaletteWarmCream,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            )
            EditorialBadge(
                text = "${item.engineBadge} · ${item.format.label}",
                backgroundColor = PaletteWarmCream.copy(alpha = 0.92f),
                contentColor = PaletteDeepNavy,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
            )

            // Bottom Hint Pill
            Surface(
                shape = CircleShape,
                color = PaletteDeepNavy.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        tint = PaletteWarmCream,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isTiff) {
                            "TIFF master exported · Pinch or double-tap to inspect"
                        } else {
                            "Drag handle · Pinch or double-tap to zoom"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = PaletteWarmCream
                    )
                }
            }
        }

        // Metadata Tag Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorialBadge(text = "%.1fs".format(item.durationMs / 1000f))
            if (item.portraitEnhanced) EditorialBadge(text = "PORTRAIT ENHANCED")
            if (item.backgroundRemoved) EditorialBadge(text = item.backdropMode.label.uppercase())
            if (item.isMemoryCapped) EditorialBadge(text = "MEMORY-SAFE CAP")
        }

        // Bottom Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onSaveToPhotos,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = onAccentColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("compare_save_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save to Photos", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("compare_share_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(52.dp)
                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .testTag("compare_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete from archive",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
