package com.example.core.upscale

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 100% offline, memory-safe restoration engine supporting two separated studio modes:
 *  - [StudioToolMode.UPSCALE]: Lanczos-3 + 3-Scale Clarity, Iterative Back-Projection (IBP SR),
 *    or Bilateral Pre-Denoise Restore across 2×, 4×, and tiled 16× without OOM.
 *  - [StudioToolMode.REMOVE_BG]: Dedicated full-res subject cutout with Transparent, Solid Color,
 *    or Soft Blur backdrop and tunable edge tolerance.
 */
class OnDeviceUpscaleEngine(
    private val context: Context
) : UpscaleEngine {

    override val engineName: String = "Atelier Offline Engine"
    override val engineDescription: String =
        "100% on-device strip-based restoration with Lanczos-3 sinc resampling, 3-scale High-Pass Clarity, Iterative Back-Projection (IBP SR), and standalone background removal."
    override val isOfflineReady: Boolean = true

    override suspend fun process(
        request: UpscaleRequest,
        onProgress: (UpscaleProgress) -> Unit
    ): UpscaleResult = withContext(Dispatchers.Default) {
        val startTime = System.currentTimeMillis()
        ensureActive()

        onProgress(
            UpscaleProgress(
                fraction = 0.05f,
                stageTitle = "Preparing Source",
                stageDetail = "Decoding pixels privately on device…",
                passIndex = 1,
                totalPasses = if (request.toolMode == StudioToolMode.REMOVE_BG) 1 else request.factor.passes
            )
        )

        val maxDecode = if (request.toolMode == StudioToolMode.REMOVE_BG) 1600 else 1280
        val rawBitmap = BitmapIoHelpers.decodeSourceBitmap(context, request.source, maxDecodeEdge = maxDecode)
        val srcW = rawBitmap.width
        val srcH = rawBitmap.height

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val id = UUID.randomUUID().toString().take(8)
        val timestamp = System.currentTimeMillis()

        val origFile = File(exportsDir, "orig_${timestamp}_$id.jpg")
        BitmapIoHelpers.saveReferenceCopy(rawBitmap, origFile)

        // Dedicated REMOVE BACKGROUND workflow
        if (request.toolMode == StudioToolMode.REMOVE_BG) {
            var cutout: Bitmap? = null
            try {
                onProgress(
                    UpscaleProgress(
                        fraction = 0.25f,
                        stageTitle = "Isolating Subject",
                        stageDetail = "Border-seeded alpha matting (${request.backdropMode.label})…",
                        passIndex = 1,
                        totalPasses = 1
                    )
                )
                cutout = ImageAlgorithms.applyBackgroundRemoval(
                    source = rawBitmap,
                    backdropMode = request.backdropMode,
                    solidColorArgb = request.solidBackdropColor,
                    sensitivity = request.bgSensitivity
                )
                rawBitmap.recycle()

                onProgress(
                    UpscaleProgress(
                        fraction = 0.85f,
                        stageTitle = "Encoding ${request.outputFormat.label}",
                        stageDetail = "Saving clean studio cutout…",
                        passIndex = 1,
                        totalPasses = 1
                    )
                )

                val outputFile = File(
                    exportsDir,
                    "atelier_cutout_${timestamp}_$id.${request.outputFormat.extension}"
                )
                val preserveAlpha = request.backdropMode == BackdropMode.TRANSPARENT &&
                    request.outputFormat.supportsTransparency

                BitmapIoHelpers.writeBitmap(
                    bitmap = cutout,
                    outputFile = outputFile,
                    format = request.outputFormat,
                    quality = request.quality.coerceIn(1, 100),
                    includeAlpha = preserveAlpha
                )

                val outW = cutout.width
                val outH = cutout.height
                onProgress(
                    UpscaleProgress(
                        fraction = 1f,
                        stageTitle = "Complete",
                        stageDetail = "${outW}×${outH} cutout ready",
                        passIndex = 1,
                        totalPasses = 1
                    )
                )

                return@withContext UpscaleResult(
                    outputPath = outputFile.absolutePath,
                    originalCopyPath = origFile.absolutePath,
                    sourceWidth = srcW,
                    sourceHeight = srcH,
                    outputWidth = outW,
                    outputHeight = outH,
                    fileSizeBytes = outputFile.length(),
                    durationMs = max(1L, System.currentTimeMillis() - startTime),
                    scaleFactor = UpscaleFactor.X2,
                    format = request.outputFormat,
                    portraitEnhanced = false,
                    backgroundRemoved = true,
                    backdropMode = request.backdropMode,
                    solidBackdropColor = if (request.backdropMode == BackdropMode.SOLID_COLOR) {
                        request.solidBackdropColor
                    } else null,
                    engineName = engineName,
                    engineBadge = "CUTOUT",
                    isMemoryCapped = false
                )
            } finally {
                if (cutout != null && !cutout.isRecycled) cutout.recycle()
                if (!rawBitmap.isRecycled) rawBitmap.recycle()
            }
        }

        // Dedicated UPSCALE & RESTORE workflow (2×, 4×, tiled 16× — OOM-safe!)
        val safeEdge = computeSafeMaxOutputEdge()
        val estimate = estimateOutputDimensions(
            sourceWidth = srcW,
            sourceHeight = srcH,
            factor = request.factor,
            format = request.outputFormat,
            quality = request.quality,
            maxSafeEdgePx = safeEdge
        )

        val ibpReference: Bitmap? = if (request.engineMode == UpscaleEngineMode.ITERATIVE_BACK_PROJECTION) {
            rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else null

        var working = rawBitmap
        var shouldRecycleWorking = true
        val clarityLevel = request.sharpenLevel.coerceIn(0.20f, 1.0f)

        try {
            if (request.engineMode == UpscaleEngineMode.DENOISE_RESTORE) {
                onProgress(
                    UpscaleProgress(
                        fraction = 0.14f,
                        stageTitle = "De-Artifacting Source",
                        stageDetail = "Scrubbing JPEG noise while keeping edges…",
                        passIndex = 1,
                        totalPasses = request.factor.passes
                    )
                )
                val denoised = ImageAlgorithms.edgePreservingDenoise(working)
                if (shouldRecycleWorking) working.recycle()
                working = denoised
                shouldRecycleWorking = true
            }

            when (request.factor) {
                UpscaleFactor.X2 -> {
                    onProgress(
                        UpscaleProgress(
                            fraction = 0.25f,
                            stageTitle = "Lanczos-3 Upscale 2×",
                            stageDetail = "${srcW}×${srcH} → ${estimate.targetWidth}×${estimate.targetHeight}",
                            passIndex = 1,
                            totalPasses = 1
                        )
                    )
                    val scaled = ImageAlgorithms.lanczosScale(
                        source = working,
                        targetWidth = estimate.targetWidth,
                        targetHeight = estimate.targetHeight
                    ) { frac ->
                        onProgress(
                            UpscaleProgress(
                                fraction = 0.25f + frac * 0.32f,
                                stageTitle = "Lanczos-3 Upscale 2×",
                                stageDetail = "${srcW}×${srcH} → ${estimate.targetWidth}×${estimate.targetHeight}",
                                passIndex = 1,
                                totalPasses = 1
                            )
                        )
                    }
                    if (shouldRecycleWorking && scaled !== working) working.recycle()
                    working = scaled
                    shouldRecycleWorking = true
                }

                UpscaleFactor.X4 -> {
                    val midW = max(srcW, (srcW + estimate.targetWidth) / 2)
                    val midH = max(srcH, (srcH + estimate.targetHeight) / 2)

                    val pass1 = ImageAlgorithms.tiledLanczosPass(
                        source = working,
                        targetWidth = midW,
                        targetHeight = midH,
                        tileCols = 2,
                        tileRows = 2,
                        clarityStrength = clarityLevel * 0.40f
                    ) { cur, tot ->
                        onProgress(
                            UpscaleProgress(
                                fraction = 0.20f + (cur.toFloat() / tot) * 0.22f,
                                stageTitle = "Pass 1 of 2 · Tiled 2×",
                                stageDetail = "Tile $cur of $tot (${midW}×${midH})",
                                passIndex = 1,
                                totalPasses = 2,
                                currentTile = cur,
                                totalTiles = tot
                            )
                        )
                    }
                    if (shouldRecycleWorking) working.recycle()
                    working = pass1
                    shouldRecycleWorking = true

                    val pass2 = ImageAlgorithms.tiledLanczosPass(
                        source = working,
                        targetWidth = estimate.targetWidth,
                        targetHeight = estimate.targetHeight,
                        tileCols = 2,
                        tileRows = 2,
                        clarityStrength = 0f // Final 3-scale clarity runs cleanly below
                    ) { cur, tot ->
                        onProgress(
                            UpscaleProgress(
                                fraction = 0.42f + (cur.toFloat() / tot) * 0.24f,
                                stageTitle = "Pass 2 of 2 · Tiled 4×",
                                stageDetail = "Tile $cur of $tot (${estimate.targetWidth}×${estimate.targetHeight})",
                                passIndex = 2,
                                totalPasses = 2,
                                currentTile = cur,
                                totalTiles = tot
                            )
                        )
                    }
                    if (shouldRecycleWorking) working.recycle()
                    working = pass2
                    shouldRecycleWorking = true
                }

                UpscaleFactor.X16 -> {
                    val midW = max(srcW, sqrt(srcW.toDouble() * estimate.targetWidth).toInt())
                    val midH = max(srcH, sqrt(srcH.toDouble() * estimate.targetHeight).toInt())

                    val pass1 = ImageAlgorithms.tiledLanczosPass(
                        source = working,
                        targetWidth = midW,
                        targetHeight = midH,
                        tileCols = 2,
                        tileRows = 2,
                        clarityStrength = clarityLevel * 0.35f
                    ) { cur, tot ->
                        onProgress(
                            UpscaleProgress(
                                fraction = 0.18f + (cur.toFloat() / tot) * 0.22f,
                                stageTitle = "Pass 1 of 2 · Tiled 4×",
                                stageDetail = "Tile $cur of $tot (${midW}×${midH})",
                                passIndex = 1,
                                totalPasses = 2,
                                currentTile = cur,
                                totalTiles = tot
                            )
                        )
                    }
                    if (shouldRecycleWorking) working.recycle()
                    working = pass1
                    shouldRecycleWorking = true

                    val pass2Cols = if (estimate.targetWidth >= 2200) 3 else 2
                    val pass2Rows = if (estimate.targetHeight >= 2200) 3 else 2
                    val pass2 = ImageAlgorithms.tiledLanczosPass(
                        source = working,
                        targetWidth = estimate.targetWidth,
                        targetHeight = estimate.targetHeight,
                        tileCols = pass2Cols,
                        tileRows = pass2Rows,
                        clarityStrength = clarityLevel * 0.65f
                    ) { cur, tot ->
                        onProgress(
                            UpscaleProgress(
                                fraction = 0.40f + (cur.toFloat() / tot) * 0.28f,
                                stageTitle = "Pass 2 of 2 · Tiled 16×",
                                stageDetail = "Tile $cur of $tot · ${estimate.targetWidth}×${estimate.targetHeight}",
                                passIndex = 2,
                                totalPasses = 2,
                                currentTile = cur,
                                totalTiles = tot
                            )
                        )
                    }
                    if (shouldRecycleWorking) working.recycle()
                    working = pass2
                    shouldRecycleWorking = true
                }
            }

            if (request.engineMode == UpscaleEngineMode.ITERATIVE_BACK_PROJECTION && ibpReference != null) {
                val iterations = if (request.factor == UpscaleFactor.X16) 2 else 3
                val refined = ImageAlgorithms.iterativeBackProjection(
                    lowRes = ibpReference,
                    highRes = working,
                    iterations = iterations,
                    stepSize = 0.72f + clarityLevel * 0.30f
                ) { iter, tot ->
                    onProgress(
                        UpscaleProgress(
                            fraction = 0.66f + (iter.toFloat() / tot) * 0.12f,
                            stageTitle = "Iterative Back-Projection",
                            stageDetail = "Refining sub-pixel error residual (pass $iter/$tot)…",
                            passIndex = request.factor.passes,
                            totalPasses = request.factor.passes
                        )
                    )
                }
                working = refined
                shouldRecycleWorking = true
            }

            onProgress(
                UpscaleProgress(
                    fraction = 0.78f,
                    stageTitle = "3-Scale Clarity",
                    stageDetail = "Micro-edges (r1) · texture (r3) · depth contrast (r8)…",
                    passIndex = request.factor.passes,
                    totalPasses = request.factor.passes
                )
            )
            val clarified = ImageAlgorithms.applyMultiScaleClarity(
                bitmap = working,
                strength = if (request.factor == UpscaleFactor.X16) clarityLevel * 0.78f else clarityLevel,
                recycleInput = shouldRecycleWorking
            )
            working = clarified
            shouldRecycleWorking = true

            if (request.portraitEnhance) {
                onProgress(
                    UpscaleProgress(
                        fraction = 0.87f,
                        stageTitle = "Portrait Enhance",
                        stageDetail = "Bilateral skin smoothing & eye sharpness…",
                        passIndex = request.factor.passes,
                        totalPasses = request.factor.passes
                    )
                )
                val enhanced = ImageAlgorithms.applyPortraitEnhance(working)
                if (shouldRecycleWorking) working.recycle()
                working = enhanced
                shouldRecycleWorking = true
            }

            onProgress(
                UpscaleProgress(
                    fraction = 0.93f,
                    stageTitle = "Encoding ${request.outputFormat.label}",
                    stageDetail = if (request.outputFormat.isLossy) {
                        "Saving at ${request.quality}% quality…"
                    } else {
                        "Writing lossless studio master…"
                    },
                    passIndex = request.factor.passes,
                    totalPasses = request.factor.passes
                )
            )

            val outputFile = File(
                exportsDir,
                "atelier_${request.engineMode.id}_${request.factor.multiplier}x_${timestamp}_$id.${request.outputFormat.extension}"
            )

            BitmapIoHelpers.writeBitmap(
                bitmap = working,
                outputFile = outputFile,
                format = request.outputFormat,
                quality = request.quality.coerceIn(1, 100),
                includeAlpha = false
            )

            val outW = working.width
            val outH = working.height
            onProgress(
                UpscaleProgress(
                    fraction = 1f,
                    stageTitle = "Complete",
                    stageDetail = "${outW}×${outH} ${request.outputFormat.label} ready to inspect",
                    passIndex = request.factor.passes,
                    totalPasses = request.factor.passes
                )
            )

            UpscaleResult(
                outputPath = outputFile.absolutePath,
                originalCopyPath = origFile.absolutePath,
                sourceWidth = srcW,
                sourceHeight = srcH,
                outputWidth = outW,
                outputHeight = outH,
                fileSizeBytes = outputFile.length(),
                durationMs = max(1L, System.currentTimeMillis() - startTime),
                scaleFactor = request.factor,
                format = request.outputFormat,
                portraitEnhanced = request.portraitEnhance,
                backgroundRemoved = false,
                backdropMode = request.backdropMode,
                solidBackdropColor = null,
                engineName = engineName,
                engineBadge = "${request.engineMode.badge} ${request.factor.badge}",
                isMemoryCapped = estimate.isMemoryCapped
            )
        } finally {
            if (shouldRecycleWorking && !working.isRecycled) working.recycle()
            if (ibpReference != null && !ibpReference.isRecycled) ibpReference.recycle()
        }
    }
}
