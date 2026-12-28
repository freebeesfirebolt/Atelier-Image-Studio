package com.example.core.upscale

import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.R
import kotlin.math.max
import kotlin.math.roundToInt

enum class UpscaleFactor(
    val multiplier: Int,
    val badge: String,
    val title: String,
    val description: String,
    val passes: Int
) {
    X2(
        multiplier = 2,
        badge = "2×",
        title = "Balanced Detail",
        description = "Fast, crisp sharpening for everyday photos.",
        passes = 1
    ),
    X4(
        multiplier = 4,
        badge = "4×",
        title = "High Definition",
        description = "Multi-stage restoration for social & print.",
        passes = 2
    ),
    X16(
        multiplier = 16,
        badge = "16×",
        title = "Ultra Resolution",
        description = "Memory-safe tiled 4× → 4× studio passes.",
        passes = 2
    );

    companion object {
        fun fromMultiplier(value: Int): UpscaleFactor =
            entries.firstOrNull { it.multiplier == value } ?: X2
    }
}

enum class OutputFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val isLossy: Boolean,
    val supportsTransparency: Boolean,
    val subtitle: String
) {
    PNG(
        label = "PNG",
        extension = "png",
        mimeType = "image/png",
        isLossy = false,
        supportsTransparency = true,
        subtitle = "Lossless · Alpha ready"
    ),
    JPEG(
        label = "JPEG",
        extension = "jpg",
        mimeType = "image/jpeg",
        isLossy = true,
        supportsTransparency = false,
        subtitle = "Universal · Compact"
    ),
    WEBP(
        label = "WebP",
        extension = "webp",
        mimeType = "image/webp",
        isLossy = true,
        supportsTransparency = true,
        subtitle = "Sharp · Small size"
    ),
    TIFF(
        label = "TIFF",
        extension = "tiff",
        mimeType = "image/tiff",
        isLossy = false,
        supportsTransparency = true,
        subtitle = "Uncompressed · Print"
    );

    companion object {
        fun fromLabel(label: String?): OutputFormat =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: PNG
    }
}

enum class BackdropMode(
    val id: String,
    val label: String
) {
    TRANSPARENT("transparent", "Transparent"),
    SOLID_COLOR("solid_color", "Solid Color"),
    SOFT_BLUR("soft_blur", "Soft Blur");

    companion object {
        fun fromId(id: String?): BackdropMode =
            entries.firstOrNull { it.id == id } ?: TRANSPARENT
    }
}

sealed interface SourceImage {
    val label: String
    val width: Int
    val height: Int

    data class LocalDrawable(
        @DrawableRes val resId: Int,
        override val label: String,
        override val width: Int,
        override val height: Int
    ) : SourceImage

    data class PickerUri(
        val uri: Uri,
        override val label: String,
        override val width: Int,
        override val height: Int
    ) : SourceImage
}

data class SamplePhoto(
    val id: String,
    val label: String,
    @DrawableRes val resId: Int,
    val aspectRatio: Float,
    val defaultPortraitEnhance: Boolean = false
)

val BuiltInSamplePhotos: List<SamplePhoto> = listOf(
    SamplePhoto(
        id = "portrait",
        label = "Portrait",
        resId = R.drawable.img_studio_portrait,
        aspectRatio = 3f / 4f,
        defaultPortraitEnhance = true
    ),
    SamplePhoto(
        id = "architecture",
        label = "Colonnade",
        resId = R.drawable.img_sample_architecture,
        aspectRatio = 4f / 3f
    ),
    SamplePhoto(
        id = "botanical",
        label = "Botanical",
        resId = R.drawable.img_sample_botanical,
        aspectRatio = 4f / 3f
    )
)

data class OutputDimensionEstimate(
    val sourceWidth: Int,
    val sourceHeight: Int,
    val targetWidth: Int,
    val targetHeight: Int,
    val logicalWidth: Int,
    val logicalHeight: Int,
    val isMemoryCapped: Boolean,
    val estimatedBytes: Long,
    val estimatedTiles: Int
) {
    val megapixels: Float
        get() = (targetWidth.toLong() * targetHeight.toLong()) / 1_000_000f

    val formattedMegapixels: String
        get() = if (megapixels >= 10f) {
            "%.0f MP".format(megapixels)
        } else {
            "%.1f MP".format(megapixels)
        }

    val formattedEstimatedSize: String
        get() = formatFileSize(estimatedBytes)
}

fun estimateOutputDimensions(
    sourceWidth: Int,
    sourceHeight: Int,
    factor: UpscaleFactor,
    format: OutputFormat,
    quality: Int,
    maxSafeEdgePx: Int = MAX_SAFE_OUTPUT_EDGE
): OutputDimensionEstimate {
    val safeSrcW = max(sourceWidth, 1)
    val safeSrcH = max(sourceHeight, 1)
    val logicalW = safeSrcW.toLong() * factor.multiplier
    val logicalH = safeSrcH.toLong() * factor.multiplier

    val maxLogical = max(logicalW, logicalH)
    val capRatio = if (maxLogical > maxSafeEdgePx) {
        maxSafeEdgePx.toDouble() / maxLogical.toDouble()
    } else {
        1.0
    }

    val targetW = max(1, (logicalW * capRatio).roundToInt())
    val targetH = max(1, (logicalH * capRatio).roundToInt())
    val pixels = targetW.toLong() * targetH.toLong()

    val bytesPerPixel = when (format) {
        OutputFormat.PNG -> 1.35
        OutputFormat.JPEG -> 0.08 + (quality / 100.0) * 0.42
        OutputFormat.WEBP -> 0.05 + (quality / 100.0) * 0.30
        OutputFormat.TIFF -> 3.0 // uncompressed RGB baseline estimate
    }
    val estimatedBytes = max(4_096L, (pixels * bytesPerPixel).toLong())

    val tiles = if (factor == UpscaleFactor.X16) {
        val tileEdge = 512
        val cols = (targetW + tileEdge - 1) / tileEdge
        val rows = (targetH + tileEdge - 1) / tileEdge
        max(4, cols * rows)
    } else {
        1
    }

    return OutputDimensionEstimate(
        sourceWidth = safeSrcW,
        sourceHeight = safeSrcH,
        targetWidth = targetW,
        targetHeight = targetH,
        logicalWidth = logicalW.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        logicalHeight = logicalH.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        isMemoryCapped = capRatio < 0.999,
        estimatedBytes = estimatedBytes,
        estimatedTiles = tiles
    )
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
        bytes >= 1_024L -> "%.0f KB".format(bytes / 1_024.0)
        else -> "$bytes B"
    }
}

enum class UpscaleEngineMode(
    val id: String,
    val label: String,
    val badge: String,
    val subtitle: String
) {
    LANCZOS_CLARITY(
        id = "lanczos_clarity",
        label = "Lanczos-3",
        badge = "LANCZOS-3",
        subtitle = "6-tap windowed-sinc resampling + 3-scale High-Pass Clarity & anti-halo control."
    ),
    ITERATIVE_BACK_PROJECTION(
        id = "ibp_sr",
        label = "IBP SR",
        badge = "IBP SR",
        subtitle = "Iterative Back-Projection super-resolution: sharpens sub-pixel detail mathematically."
    ),
    DENOISE_RESTORE(
        id = "denoise_restore",
        label = "Restore",
        badge = "RESTORE",
        subtitle = "Edge-preserving pre-denoise for compressed JPEGs, then Lanczos-3 + 3-scale clarity."
    );

    companion object {
        fun fromId(id: String?): UpscaleEngineMode =
            entries.firstOrNull { it.id == id } ?: LANCZOS_CLARITY
    }
}

enum class StudioToolMode(val id: String, val label: String) {
    UPSCALE("upscale", "Upscale"),
    REMOVE_BG("remove_bg", "Remove BG")
}

fun computeSafeMaxOutputEdge(): Int {
    val maxHeapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
    return when {
        maxHeapMb >= 512L -> 3584
        maxHeapMb >= 384L -> 3072
        else -> 2560
    }
}

val MAX_SAFE_OUTPUT_EDGE: Int
    get() = computeSafeMaxOutputEdge()

data class UpscaleRequest(
    val source: SourceImage,
    val toolMode: StudioToolMode = StudioToolMode.UPSCALE,
    val factor: UpscaleFactor,
    val engineMode: UpscaleEngineMode = UpscaleEngineMode.LANCZOS_CLARITY,
    val sharpenLevel: Float = 0.72f,
    val bgSensitivity: Float = 0.55f,
    val portraitEnhance: Boolean,
    val removeBackground: Boolean,
    val backdropMode: BackdropMode,
    val solidBackdropColor: Long,
    val outputFormat: OutputFormat,
    val quality: Int
)

data class UpscaleProgress(
    val fraction: Float,
    val stageTitle: String,
    val stageDetail: String,
    val passIndex: Int = 1,
    val totalPasses: Int = 1,
    val currentTile: Int = 0,
    val totalTiles: Int = 0
)

data class UpscaleResult(
    val outputPath: String,
    val originalCopyPath: String,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val scaleFactor: UpscaleFactor,
    val format: OutputFormat,
    val portraitEnhanced: Boolean,
    val backgroundRemoved: Boolean,
    val backdropMode: BackdropMode,
    val solidBackdropColor: Long?,
    val engineName: String,
    val engineBadge: String,
    val isMemoryCapped: Boolean
)
