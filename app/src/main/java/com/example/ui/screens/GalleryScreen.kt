package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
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

@Composable
fun GalleryScreen(
    items: List<UpscaleHistoryEntity>,
    isWideScreen: Boolean,
    onCompare: (UpscaleHistoryEntity) -> Unit,
    onSaveToPhotos: (UpscaleHistoryEntity) -> Unit,
    onShare: (UpscaleHistoryEntity) -> Unit,
    onDelete: (UpscaleHistoryEntity) -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteItem by remember { mutableStateOf<UpscaleHistoryEntity?>(null) }
    val totalBytes = remember(items) { items.sumOf { it.fileSizeBytes } }
    val isParchmentLight = AtelierThemeTokens.colors.preset == AccentThemePreset.WARM_PARCHMENT &&
        !AtelierThemeTokens.colors.isDark
    val accentColor = if (isParchmentLight) AtelierThemeTokens.colors.accentColor else MaterialTheme.colorScheme.primary
    val onAccentColor = if (isParchmentLight) PaletteWarmCream else MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "ARCHIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor
                    )
                    Text(
                        text = "Saved Gallery",
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = PlayfairDisplayFamily),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (items.isNotEmpty()) {
                    EditorialBadge(
                        text = "${items.size} · ${formatFileSize(totalBytes)}",
                        backgroundColor = AtelierThemeTokens.colors.elevatedCard,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        borderColor = AtelierThemeTokens.colors.cardBorder
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (items.isEmpty()) {
                EmptyGalleryView(
                    accentColor = accentColor,
                    onAccentColor = onAccentColor,
                    onOpenStudio = onOpenStudio,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isWideScreen) 3 else 2),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("gallery_grid")
                ) {
                    items(items, key = { it.id }) { item ->
                        GalleryItemCard(
                            item = item,
                            onCompare = { onCompare(item) },
                            onSave = { onSaveToPhotos(item) },
                            onShare = { onShare(item) },
                            onDelete = { pendingDeleteItem = item }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            containerColor = AtelierThemeTokens.colors.elevatedCard,
            title = { Text("Remove from Archive?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "This deletes \"${item.title}\" (${item.factor.badge} ${item.format.label}) from Atelier's local history. Any copy saved to Photos stays safe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtelierThemeTokens.colors.secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(item)
                        pendingDeleteItem = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GalleryItemCard(
    item: UpscaleHistoryEntity,
    onCompare: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val isTransparentCutout = item.backgroundRemoved && item.backdropMode == BackdropMode.TRANSPARENT

    Surface(
        shape = MaterialTheme.shapes.large,
        color = AtelierThemeTokens.colors.elevatedCard,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, AtelierThemeTokens.colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onCompare)
            .testTag("gallery_item_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (isTransparentCutout) {
                    CheckerboardBackground(modifier = Modifier.fillMaxSize(), squareSizeDp = 10.dp)
                }

                // For TIFF files (which Android BitmapFactory/Coil may not decode), fall back to original copy
                val previewFile = if (item.format.extension == "tiff") {
                    File(item.originalCopyPath)
                } else {
                    File(item.outputPath)
                }
                AsyncImage(
                    model = previewFile,
                    contentDescription = "${item.title} ${item.factor.badge} ${item.format.label}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Engine, Scale & Format badges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    EditorialBadge(
                        text = item.engineBadge,
                        backgroundColor = PaletteDeepNavy.copy(alpha = 0.88f),
                        contentColor = PaletteWarmCream
                    )
                    EditorialBadge(
                        text = item.format.label,
                        backgroundColor = PaletteWarmCream.copy(alpha = 0.92f),
                        contentColor = PaletteDeepNavy
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.outputWidth}×${item.outputHeight} · ${formatFileSize(item.fileSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AtelierThemeTokens.colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action bar with >= 48dp accessible touch targets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCompare) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Compare before and after",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onSave) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Save to Photos",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share image",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete item",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyGalleryView(
    accentColor: androidx.compose.ui.graphics.Color,
    onAccentColor: androidx.compose.ui.graphics.Color,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    val fallbackPainter = if (isPreview) painterResource(R.drawable.img_empty_gallery) else null

    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AsyncImage(
            model = R.drawable.img_empty_gallery,
            contentDescription = "Editorial frames illustration",
            placeholder = fallbackPainter,
            error = fallbackPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(210.dp)
                .clip(RoundedCornerShape(32.dp))
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Your Archive Awaits",
            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = PlayfairDisplayFamily),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Every upscaled portrait, architectural study, and transparent cutout stays privately on your device.",
            style = MaterialTheme.typography.bodyMedium,
            color = AtelierThemeTokens.colors.secondaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(26.dp))
        Button(
            onClick = onOpenStudio,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = onAccentColor
            ),
            modifier = Modifier
                .height(52.dp)
                .testTag("empty_gallery_open_studio_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Studio", style = MaterialTheme.typography.labelLarge)
        }
    }
}
