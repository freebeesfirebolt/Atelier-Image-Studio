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
 * 100% offline, zero-network image restoration engine with three genuine
 * mathematical reconstruction pipelines:
 *  - [UpscaleEngineMode.LANCZOS_CLARITY]: 6-tap separable Lanczos-3 sinc + 3-scale High-Pass Clarity
 *  - [UpscaleEngineMode.ITERATIVE_BACK_PROJECTION]: Iterative Back-Projection (IBP) super-resolution
 *  - [UpscaleEngineMode.DENOISE_RESTORE]: Bilateral pre-denoise + Lanczos-3 + 3-scale Clarity
 */
class OnDeviceUpscaleEngine(
    private val context: Context
) : UpscaleEngine {

    override val engineName: String = "Atelier Offline Engine"
    override val engineDescription: String =
        "100% on-device restoration featuring Lanczos-3 sinc resampling, 3-scale High-Pass Clarity, Iterative Back-Projection (IBP) super-resolution, and bilateral de-artifacting."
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
                totalPasses = request.factor.passes
            )
        )

        val rawBitmap = BitmapIoHelpers.decodeSourceBitmap(context, request.source, maxDecodeEdge = 1600)
        val srcW = rawBitmap.width
        val srcH = rawBitmap.height

        val estimate = estimateOutputDimensions(
            sourceWidth = srcW,
            sourceHeight = srcH,
            factor = request.factor,
            format = request.outputFormat,
            quality = request.quality
        )

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val id = UUID.randomUUID().toString().take(8)
        val timestamp = System.currentTimeMillis()

        val origFile = File(exportsDir, "orig_${timestamp}_$id.jpg")
        BitmapIoHelpers.saveReferenceCopy(rawBitmap, origFile)

        // Keep an immutable low-res reference for Iterative Back-Projection error residual computation
        val ibpReference: Bitmap? = if (request.engineMode == UpscaleEngineMode.ITERATIVE_BACK_PROJECTION) {
            rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else null

        var working = rawBitmap
        var shouldRecycleWorking = true
        val clarityLevel = request.sharpenLevel.coerceIn(0.20f, 1.0f)

        try {
            // Optional bilateral pre-denoise for compressed JPEGs & older photos
            if (request.engineMode == UpscaleEngineMode.DENOISE_RESTORE) {
                onProgress(
                    UpscaleProgress(
                        fraction = 0.12f,
                        stageTitle = "De-Artifacting Source",
                        stageDetail = "Scrubbing JPEG block noise while keeping edges…",
                        passIndex = 1,
                        totalPasses = request.factor.passes
                    )
                )
                val denoised = ImageAlgorithms.edgePreservingDenoise(working)
                if (shouldRecycleWorking) working.recycle()
                working = denoised
                shouldRecycleWorking = true
            }

            // Optional Background Removal
            if (request.removeBackground) {
                onProgress(
                    UpscaleProgress(
                        fraction = 0.18f,
                        stageTitle = "Isolating Subject",
                        stageDetail = "Matting edges (${request.backdropMode.label})…",
                        passIndex = 1,
                        totalPasses = request.factor.passes
                    )
                )
                val cutout = ImageAlgorithms.applyBackgroundRemoval(
                    source = working,
                    backdropMode = request.backdropMode,
                    solidColorArgb = request.solidBackdropColor
                )
                if (shouldRecycleWorking) working.recycle()
                working = cutout
                shouldRecycleWorking = true
            }

            // Core Upscaling Pipeline
            when (request.factor) {
                UpscaleFactor.X2 -> {
                    onProgress(
                        UpscaleProgress(
                            fraction = 0.28f,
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
                                fraction = 0.28f + frac * 0.28f,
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

                    onProgress(
                        UpscaleProgress(
                            fraction = 0.24f,
                            stageTitle = "Pass 1 of 2 · Lanczos-3",
                            stageDetail = "Building crisp base (${midW}×${midH})…",
                            passIndex = 1,
                            totalPasses = 2
                        )
                    )
                    val pass1 = ImageAlgorithms.lanczosScale(working, midW, midH)
                    if (shouldRecycleWorking && pass1 !== working) working.recycle()
                    working = ImageAlgorithms.applyMultiScaleClarity(
                        bitmap = pass1,
                        strength = clarityLevel * 0.45f,
                        recycleInput = true
                    )
                    shouldRecycleWorking = true

                    onProgress(
                        UpscaleProgress(
                            fraction = 0.46f,
                            stageTitle = "Pass 2 of 2 · Lanczos-3 4×",
                            stageDetail = "Reconstructing edges (${estimate.targetWidth}×${estimate.targetHeight})…",
                            passIndex = 2,
                            totalPasses = 2
                        )
                    )
                    val pass2 = ImageAlgorithms.lanczosScale(working, estimate.targetWidth, estimate.targetHeight)
                    if (shouldRecycleWorking && pass2 !== working) working.recycle()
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
                        clarityStrength = clarityLevel * 0.45f
                    ) { cur, tot ->
                        onProgress(
                            UpscaleProgress(
                                fraction = 0.22f + (cur.toFloat() / tot) * 0.22f,
                                stageTitle = "Pass 1 of 2 · Tiled Lanczos",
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

                    val pass2Cols = if (estimate.targetWidth >= 2400) 4 else 3
                    val pass2Rows = if (estimate.targetHeight >= 2400) 4 else 3
                    val pass2 = ImageAlgorithms.tiledLanczosPass(
                        source = working,
                        targetWidth = estimate.targetWidth,
                        targetHeight = estimate.targetHeight,
                        tileCols = pass2Cols,
                        tileRows = pass2Rows,
                        clarityStrength = clarityLevel * 0.72f
                    ) { cur, tot ->
                        onProgress(
                            UpscaleProgress(
                                fraction = 0.44f + (cur.toFloat() / tot) * 0.28f,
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

            // Mathematical Iterative Back-Projection Super-Resolution refinement
            if (request.engineMode == UpscaleEngineMode.ITERATIVE_BACK_PROJECTION && ibpReference != null && !request.removeBackground) {
                val iterations = if (request.factor == UpscaleFactor.X16) 2 else 3
                val refined = ImageAlgorithms.iterativeBackProjection(
                    lowRes = ibpReference,
                    highRes = working,
                    iterations = iterations,
                    stepSize = 0.75f + clarityLevel * 0.35f
                ) { iter, tot ->
                    onProgress(
                        UpscaleProgress(
                            fraction = 0.60f + (iter.toFloat() / tot) * 0.16f,
                            stageTitle = "Iterative Back-Projection",
                            stageDetail = "Refining sub-pixel error residual (pass $iter/$tot)…",
                            passIndex = request.factor.passes,
                            totalPasses = request.factor.passes
                        )
                    )
                }
                if (shouldRecycleWorking) working.recycle()
                working = refined
                shouldRecycleWorking = true
            }

            // 3-Scale High-Pass Clarity & Local Micro-Contrast
            onProgress(
                UpscaleProgress(
                    fraction = 0.78f,
                    stageTitle = "3-Scale Clarity",
                    stageDetail = "Micro-edges (r1) · texture (r3) · depth contrast (r8)…",
                    passIndex = request.factor.passes,
                    totalPasses = request.factor.passes
                )
            )
            working = ImageAlgorithms.applyMultiScaleClarity(
                bitmap = working,
                strength = if (request.factor == UpscaleFactor.X16) clarityLevel * 0.80f else clarityLevel,
                recycleInput = shouldRecycleWorking
            )
            shouldRecycleWorking = true

            // Optional Portrait Enhance
            if (request.portraitEnhance) {
                onProgress(
                    UpscaleProgress(
                        fraction = 0.86f,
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
            val preserveAlpha = request.removeBackground &&
                request.backdropMode == BackdropMode.TRANSPARENT &&
                request.outputFormat.supportsTransparency

            BitmapIoHelpers.writeBitmap(
                bitmap = working,
                outputFile = outputFile,
                format = request.outputFormat,
                quality = request.quality.coerceIn(1, 100),
                includeAlpha = preserveAlpha
            )

            val outW = working.width
            val outH = working.height
            val fileSize = outputFile.length()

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
                fileSizeBytes = fileSize,
                durationMs = max(1L, System.currentTimeMillis() - startTime),
                scaleFactor = request.factor,
                format = request.outputFormat,
                portraitEnhanced = request.portraitEnhance,
                backgroundRemoved = request.removeBackground,
                backdropMode = request.backdropMode,
                solidBackdropColor = if (request.removeBackground && request.backdropMode == BackdropMode.SOLID_COLOR) {
                    request.solidBackdropColor
                } else null,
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
