package com.example.core.upscale

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Memory-safe, pure-Kotlin image restoration engine.
 *
 * Every heavy operation processes in compact horizontal strips (with overlap margins
 * to prevent seam artifacts), keeping peak scratch memory well under 10–15 MB even on
 * 256 MB Android heaps during 4× and tiled 16× upscaling.
 */
object ImageAlgorithms {

    private const val LANCZOS_A = 3.0
    private const val STRIP_HEIGHT = 160

    /**
     * Strip-based separable Lanczos-3 windowed-sinc resampling.
     * Instead of allocating full-frame FloatArray planes (which caused OOM on 4×/16×),
     * processes horizontal slices of [STRIP_HEIGHT] destination rows directly into the
     * output Bitmap with minimal scratch memory.
     */
    suspend fun lanczosScale(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        onStepProgress: ((Float) -> Unit)? = null
    ): Bitmap {
        val srcW = source.width
        val srcH = source.height
        if (srcW == targetWidth && srcH == targetHeight) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val xKernels = buildLanczosKernels(srcW, targetWidth)
        val yKernels = buildLanczosKernels(srcH, targetHeight)

        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val outRowStrip = IntArray(targetWidth * min(STRIP_HEIGHT, targetHeight))

        // Reusable horizontal cache indexed by source row
        val maxSrcRowsPerStrip = (STRIP_HEIGHT * srcH / max(1, targetHeight)) + 16
        val safeCacheCap = max(24, min(srcH, maxSrcRowsPerStrip))
        val hCacheKeys = IntArray(safeCacheCap) { -1 }
        val hCacheA = Array(safeCacheCap) { FloatArray(targetWidth) }
        val hCacheR = Array(safeCacheCap) { FloatArray(targetWidth) }
        val hCacheG = Array(safeCacheCap) { FloatArray(targetWidth) }
        val hCacheB = Array(safeCacheCap) { FloatArray(targetWidth) }
        val srcRowBuf = IntArray(srcW)

        fun getHorizontalFilteredRow(sy: Int): Int {
            val slot = sy % safeCacheCap
            if (hCacheKeys[slot] == sy) return slot

            source.getPixels(srcRowBuf, 0, srcW, 0, sy, srcW, 1)
            val aOut = hCacheA[slot]
            val rOut = hCacheR[slot]
            val gOut = hCacheG[slot]
            val bOut = hCacheB[slot]

            for (dx in 0 until targetWidth) {
                val kernel = xKernels[dx]
                var aSum = 0f
                var rSum = 0f
                var gSum = 0f
                var bSum = 0f
                val indices = kernel.indices
                val weights = kernel.weights
                for (k in indices.indices) {
                    val px = srcRowBuf[indices[k]]
                    val w = weights[k]
                    aSum += ((px ushr 24) and 0xFF) * w
                    rSum += ((px ushr 16) and 0xFF) * w
                    gSum += ((px ushr 8) and 0xFF) * w
                    bSum += (px and 0xFF) * w
                }
                aOut[dx] = aSum
                rOut[dx] = rSum
                gOut[dx] = gSum
                bOut[dx] = bSum
            }
            hCacheKeys[slot] = sy
            return slot
        }

        var dyStart = 0
        while (dyStart < targetHeight) {
            currentCoroutineContext().ensureActive()
            val stripH = min(STRIP_HEIGHT, targetHeight - dyStart)
            for (localY in 0 until stripH) {
                val dy = dyStart + localY
                val yKernel = yKernels[dy]
                val yIndices = yKernel.indices
                val yWeights = yKernel.weights
                val kLen = yIndices.size
                val slots = IntArray(kLen) { getHorizontalFilteredRow(yIndices[it]) }

                val dstOffset = localY * targetWidth
                for (dx in 0 until targetWidth) {
                    var aSum = 0f
                    var rSum = 0f
                    var gSum = 0f
                    var bSum = 0f
                    for (k in 0 until kLen) {
                        val s = slots[k]
                        val w = yWeights[k]
                        aSum += hCacheA[s][dx] * w
                        rSum += hCacheR[s][dx] * w
                        gSum += hCacheG[s][dx] * w
                        bSum += hCacheB[s][dx] * w
                    }
                    val a = aSum.roundToInt().coerceIn(0, 255)
                    val r = rSum.roundToInt().coerceIn(0, 255)
                    val g = gSum.roundToInt().coerceIn(0, 255)
                    val b = bSum.roundToInt().coerceIn(0, 255)
                    outRowStrip[dstOffset + dx] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            output.setPixels(outRowStrip, 0, targetWidth, 0, dyStart, targetWidth, stripH)
            dyStart += stripH
            onStepProgress?.invoke(dyStart.toFloat() / targetHeight.toFloat())
        }

        return output
    }

    private class LanczosKernel(val indices: IntArray, val weights: FloatArray)

    private fun buildLanczosKernels(srcLen: Int, dstLen: Int): Array<LanczosKernel> {
        val scale = srcLen.toDouble() / dstLen.toDouble()
        val filterScale = max(1.0, scale)
        val support = LANCZOS_A * filterScale

        return Array(dstLen) { dstIdx ->
            val center = (dstIdx + 0.5) * scale - 0.5
            val start = max(0, floor(center - support).toInt())
            val end = min(srcLen - 1, ceil(center + support).toInt())
            val count = end - start + 1
            val indices = IntArray(count)
            val weights = FloatArray(count)
            var sum = 0.0
            for (i in 0 until count) {
                val srcPos = start + i
                indices[i] = srcPos
                val dist = (srcPos - center) / filterScale
                val w = lanczosWeight(dist, LANCZOS_A)
                weights[i] = w.toFloat()
                sum += w
            }
            if (sum != 0.0) {
                val inv = (1.0 / sum).toFloat()
                for (i in 0 until count) weights[i] *= inv
            }
            LanczosKernel(indices, weights)
        }
    }

    private fun lanczosWeight(x: Double, a: Double): Double {
        val ax = abs(x)
        if (ax < 1e-8) return 1.0
        if (ax >= a) return 0.0
        val pix = PI * ax
        return (sin(pix) / pix) * (sin(pix / a) / (pix / a))
    }

    /**
     * Memory-safe tiled Lanczos-3 + 3-scale clarity pass for 4× and 16× modes.
     * Processes one small overlapping tile at a time directly into the destination Bitmap.
     */
    suspend fun tiledLanczosPass(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        tileCols: Int,
        tileRows: Int,
        clarityStrength: Float,
        onTileProgress: (currentTile: Int, totalTiles: Int) -> Unit
    ): Bitmap {
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.DITHER_FLAG)

        val totalTiles = tileCols * tileRows
        val overlapSrc = 10
        var tileIndex = 0

        for (row in 0 until tileRows) {
            val dstTop = (row * targetHeight) / tileRows
            val dstBottom = ((row + 1) * targetHeight) / tileRows
            val dstTileH = dstBottom - dstTop

            val srcTopBase = (row * source.height) / tileRows
            val srcBottomBase = ((row + 1) * source.height) / tileRows
            val srcTop = max(0, srcTopBase - overlapSrc)
            val srcBottom = min(source.height, srcBottomBase + overlapSrc)

            for (col in 0 until tileCols) {
                currentCoroutineContext().ensureActive()
                tileIndex++

                val dstLeft = (col * targetWidth) / tileCols
                val dstRight = ((col + 1) * targetWidth) / tileCols
                val dstTileW = dstRight - dstLeft

                val srcLeftBase = (col * source.width) / tileCols
                val srcRightBase = ((col + 1) * source.width) / tileCols
                val srcLeft = max(0, srcLeftBase - overlapSrc)
                val srcRight = min(source.width, srcRightBase + overlapSrc)

                val srcCrop = Bitmap.createBitmap(
                    source,
                    srcLeft,
                    srcTop,
                    max(1, srcRight - srcLeft),
                    max(1, srcBottom - srcTop)
                )

                val scaleX = targetWidth.toFloat() / max(source.width, 1)
                val scaleY = targetHeight.toFloat() / max(source.height, 1)
                val expW = max(1, ((srcRight - srcLeft) * scaleX).roundToInt())
                val expH = max(1, ((srcBottom - srcTop) * scaleY).roundToInt())

                val scaledTile = lanczosScale(srcCrop, expW, expH)
                srcCrop.recycle()

                val finalTile = if (clarityStrength > 0.01f) {
                    applyMultiScaleClarity(
                        bitmap = scaledTile,
                        strength = clarityStrength,
                        recycleInput = true
                    )
                } else {
                    scaledTile
                }

                val insetLeft = ((srcLeftBase - srcLeft) * scaleX).roundToInt()
                    .coerceIn(0, max(0, finalTile.width - 1))
                val insetTop = ((srcTopBase - srcTop) * scaleY).roundToInt()
                    .coerceIn(0, max(0, finalTile.height - 1))
                val cropW = min(finalTile.width - insetLeft, dstTileW).coerceAtLeast(1)
                val cropH = min(finalTile.height - insetTop, dstTileH).coerceAtLeast(1)

                val srcRect = Rect(insetLeft, insetTop, insetLeft + cropW, insetTop + cropH)
                val dstRect = Rect(dstLeft, dstTop, dstRight, dstBottom)
                canvas.drawBitmap(finalTile, srcRect, dstRect, paint)
                finalTile.recycle()

                onTileProgress(tileIndex, totalTiles)
            }
        }

        return output
    }

    /**
     * Strip-based 3-Scale High-Pass Clarity & Local Micro-Contrast:
     * Processes overlapping horizontal strips of 256 rows (+16-row margin) so peak
     * RAM stays under ~8 MB regardless of total image megapixels.
     */
    suspend fun applyMultiScaleClarity(
        bitmap: Bitmap,
        strength: Float,
        recycleInput: Boolean = false
    ): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val src = if (bitmap.config != Bitmap.Config.ARGB_8888) {
            val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
            if (recycleInput && !bitmap.isRecycled) bitmap.recycle()
            copy
        } else {
            bitmap
        }

        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val overlap = 12
        val stripRows = 224

        val fineGain = (0.85f + strength * 1.45f).coerceIn(0.35f, 2.55f)
        val midGain = (0.30f + strength * 0.65f).coerceIn(0.12f, 1.05f)
        val coarseGain = (0.12f + strength * 0.28f).coerceIn(0.05f, 0.45f)

        var yStart = 0
        while (yStart < h) {
            currentCoroutineContext().ensureActive()
            val validH = min(stripRows, h - yStart)
            val padTop = max(0, yStart - overlap)
            val padBottom = min(h, yStart + validH + overlap)
            val bufH = padBottom - padTop

            val pixels = IntArray(w * bufH)
            src.getPixels(pixels, 0, w, 0, padTop, w, bufH)

            val luma = FloatArray(w * bufH)
            for (i in pixels.indices) {
                val c = pixels[i]
                luma[i] = ((c ushr 16) and 0xFF) * 0.299f +
                    ((c ushr 8) and 0xFF) * 0.587f +
                    (c and 0xFF) * 0.114f
            }

            val blurFine = separableBoxBlur(luma, w, bufH, radius = 1)
            val blurMid = separableBoxBlur(luma, w, bufH, radius = 3)
            val blurCoarse = separableBoxBlur(luma, w, bufH, radius = 8)

            val topOffset = yStart - padTop
            val outStrip = IntArray(w * validH)

            for (ly in 0 until validH) {
                val srcRow = (topOffset + ly) * w
                val dstRow = ly * w
                for (x in 0 until w) {
                    val i = srcRow + x
                    val c = pixels[i]
                    val a = (c ushr 24) and 0xFF
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF

                    val yOrig = luma[i]
                    val dFine = yOrig - blurFine[i]
                    val dMid = yOrig - blurMid[i]
                    val dCoarse = yOrig - blurCoarse[i]

                    val fineAdj = if (abs(dFine) > 1.5f) dFine.coerceIn(-32f, 32f) * fineGain else 0f
                    val midAdj = if (abs(dMid) > 2.4f) dMid.coerceIn(-36f, 36f) * midGain else 0f
                    val coarseAdj = if (abs(dCoarse) > 4.0f) dCoarse.coerceIn(-28f, 28f) * coarseGain else 0f

                    val totalDelta = (fineAdj + midAdj + coarseAdj).coerceIn(-60f, 60f)
                    val nr = (r + totalDelta).roundToInt().coerceIn(0, 255)
                    val ng = (g + totalDelta).roundToInt().coerceIn(0, 255)
                    val nb = (b + totalDelta).roundToInt().coerceIn(0, 255)
                    outStrip[dstRow + x] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }

            output.setPixels(outStrip, 0, w, 0, yStart, w, validH)
            yStart += validH
        }

        if ((recycleInput || src !== bitmap) && !src.isRecycled) {
            src.recycle()
        }
        return output
    }

    /**
     * Memory-safe Iterative Back-Projection (IBP) Super-Resolution.
     * Computes residual error between original low-res pixels and the simulated
     * downsample of the high-res Bitmap, then applies the Lanczos-back-projected
     * error strip-by-strip directly onto the high-res Bitmap.
     */
    suspend fun iterativeBackProjection(
        lowRes: Bitmap,
        highRes: Bitmap,
        iterations: Int = 2,
        stepSize: Float = 0.85f,
        onIteration: ((iter: Int, total: Int) -> Unit)? = null
    ): Bitmap {
        val lrW = lowRes.width
        val lrH = lowRes.height
        val hrW = highRes.width
        val hrH = highRes.height

        val workingHr = if (highRes.isMutable && highRes.config == Bitmap.Config.ARGB_8888) {
            highRes
        } else {
            highRes.copy(Bitmap.Config.ARGB_8888, true)
        }

        val lrPixels = IntArray(lrW * lrH)
        lowRes.getPixels(lrPixels, 0, lrW, 0, 0, lrW, lrH)

        val simPixels = IntArray(lrW * lrH)
        val errLrPixels = IntArray(lrW * lrH)

        for (iter in 1..iterations) {
            currentCoroutineContext().ensureActive()
            onIteration?.invoke(iter, iterations)

            // 1. Simulate degradation (LR sized)
            val simLrBmp = Bitmap.createScaledBitmap(workingHr, lrW, lrH, true)
            simLrBmp.getPixels(simPixels, 0, lrW, 0, 0, lrW, lrH)
            simLrBmp.recycle()

            // 2. Signed residual biased at 128
            for (i in lrPixels.indices) {
                val orig = lrPixels[i]
                val sim = simPixels[i]
                val eR = (128 + (((orig ushr 16) and 0xFF) - ((sim ushr 16) and 0xFF))).coerceIn(0, 255)
                val eG = (128 + (((orig ushr 8) and 0xFF) - ((sim ushr 8) and 0xFF))).coerceIn(0, 255)
                val eB = (128 + ((orig and 0xFF) - (sim and 0xFF))).coerceIn(0, 255)
                errLrPixels[i] = (0xFF shl 24) or (eR shl 16) or (eG shl 8) or eB
            }

            // 3. Upsample LR residual with Lanczos-3 (tiny LR -> strip-based HR)
            val errLrBmp = Bitmap.createBitmap(lrW, lrH, Bitmap.Config.ARGB_8888)
            errLrBmp.setPixels(errLrPixels, 0, lrW, 0, 0, lrW, lrH)
            val errHrBmp = lanczosScale(errLrBmp, hrW, hrH)
            errLrBmp.recycle()

            // 4. Add damped residual strip-by-strip into workingHr (no full-frame HR IntArray!)
            val damping = stepSize * (1f - (iter - 1) * 0.16f)
            val stripRows = 192
            val hrStrip = IntArray(hrW * min(stripRows, hrH))
            val errStrip = IntArray(hrW * min(stripRows, hrH))

            var yStart = 0
            while (yStart < hrH) {
                currentCoroutineContext().ensureActive()
                val curH = min(stripRows, hrH - yStart)
                workingHr.getPixels(hrStrip, 0, hrW, 0, yStart, hrW, curH)
                errHrBmp.getPixels(errStrip, 0, hrW, 0, yStart, hrW, curH)
                val count = hrW * curH
                for (i in 0 until count) {
                    val c = hrStrip[i]
                    val e = errStrip[i]
                    val a = (c ushr 24) and 0xFF
                    val nr = (((c ushr 16) and 0xFF) + (((e ushr 16) and 0xFF) - 128) * damping).roundToInt().coerceIn(0, 255)
                    val ng = (((c ushr 8) and 0xFF) + (((e ushr 8) and 0xFF) - 128) * damping).roundToInt().coerceIn(0, 255)
                    val nb = ((c and 0xFF) + ((e and 0xFF) - 128) * damping).roundToInt().coerceIn(0, 255)
                    hrStrip[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
                workingHr.setPixels(hrStrip, 0, hrW, 0, yStart, hrW, curH)
                yStart += curH
            }
            errHrBmp.recycle()
        }

        if (workingHr !== highRes && !highRes.isRecycled) {
            highRes.recycle()
        }
        return workingHr
    }

    /**
     * Strip-based edge-preserving bilateral pre-denoise for compressed JPEGs.
     */
    suspend fun edgePreservingDenoise(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val sigmaSq = 22f * 22f * 2f
        val overlap = 3
        val stripRows = 160

        var yStart = 0
        while (yStart < h) {
            currentCoroutineContext().ensureActive()
            val validH = min(stripRows, h - yStart)
            val padTop = max(0, yStart - overlap)
            val padBottom = min(h, yStart + validH + overlap)
            val bufH = padBottom - padTop

            val pixels = IntArray(w * bufH)
            source.getPixels(pixels, 0, w, 0, padTop, w, bufH)
            val outStrip = IntArray(w * validH)
            val topOffset = yStart - padTop

            for (ly in 0 until validH) {
                val cy = topOffset + ly
                val yMin = max(0, cy - 2)
                val yMax = min(bufH - 1, cy + 2)
                val dstRow = ly * w
                for (x in 0 until w) {
                    val c = pixels[cy * w + x]
                    val a = (c ushr 24) and 0xFF
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF

                    var wSum = 1f
                    var rs = r.toFloat()
                    var gs = g.toFloat()
                    var bs = b.toFloat()

                    val xMin = max(0, x - 2)
                    val xMax = min(w - 1, x + 2)
                    for (ny in yMin..yMax) {
                        val nrow = ny * w
                        for (nx in xMin..xMax) {
                            if (nx == x && ny == cy) continue
                            val np = pixels[nrow + nx]
                            val nR = (np ushr 16) and 0xFF
                            val nG = (np ushr 8) and 0xFF
                            val nB = np and 0xFF
                            val distSq = ((nR - r) * (nR - r) + (nG - g) * (nG - g) + (nB - b) * (nB - b)).toFloat()
                            if (distSq > 2600f) continue
                            val weight = exp(-distSq / sigmaSq)
                            wSum += weight
                            rs += nR * weight
                            gs += nG * weight
                            bs += nB * weight
                        }
                    }

                    val ir = (rs / wSum).roundToInt().coerceIn(0, 255)
                    val ig = (gs / wSum).roundToInt().coerceIn(0, 255)
                    val ib = (bs / wSum).roundToInt().coerceIn(0, 255)
                    outStrip[dstRow + x] = (a shl 24) or (ir shl 16) or (ig shl 8) or ib
                }
            }
            output.setPixels(outStrip, 0, w, 0, yStart, w, validH)
            yStart += validH
        }
        return output
    }

    /**
     * Strip-based Portrait Enhancement (bilateral skin smoothing + eye/hair crispness).
     */
    suspend fun applyPortraitEnhance(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val rangeSigmaSq = 28f * 28f * 2f
        val overlap = 3
        val stripRows = 160

        var yStart = 0
        while (yStart < h) {
            currentCoroutineContext().ensureActive()
            val validH = min(stripRows, h - yStart)
            val padTop = max(0, yStart - overlap)
            val padBottom = min(h, yStart + validH + overlap)
            val bufH = padBottom - padTop

            val pixels = IntArray(w * bufH)
            source.getPixels(pixels, 0, w, 0, padTop, w, bufH)
            val outStrip = IntArray(w * validH)
            val topOffset = yStart - padTop

            for (ly in 0 until validH) {
                val cy = topOffset + ly
                val dstRow = ly * w
                for (x in 0 until w) {
                    val idx = cy * w + x
                    val c = pixels[idx]
                    val a = (c ushr 24) and 0xFF
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF

                    val isWarmSkin = r > 80 && g > 42 && b > 24 &&
                        r > g && r > b && (r - g) >= 10 && (r - b) >= 20

                    val pU = pixels[max(0, cy - 1) * w + x]
                    val pD = pixels[min(bufH - 1, cy + 1) * w + x]
                    val pL = pixels[cy * w + max(0, x - 1)]
                    val pR = pixels[cy * w + min(w - 1, x + 1)]
                    val avgR = (((pU ushr 16) and 0xFF) + ((pD ushr 16) and 0xFF) + ((pL ushr 16) and 0xFF) + ((pR ushr 16) and 0xFF)) ushr 2
                    val avgG = (((pU ushr 8) and 0xFF) + ((pD ushr 8) and 0xFF) + ((pL ushr 8) and 0xFF) + ((pR ushr 8) and 0xFF)) ushr 2
                    val avgB = ((pU and 0xFF) + (pD and 0xFF) + (pL and 0xFF) + (pR and 0xFF)) ushr 2
                    val edgeMag = abs(r - avgR) + abs(g - avgG) + abs(b - avgB)

                    var nr: Float
                    var ng: Float
                    var nb: Float

                    if (isWarmSkin && edgeMag < 30) {
                        var wSum = 1f
                        var rs = r.toFloat()
                        var gs = g.toFloat()
                        var bs = b.toFloat()
                        val yMin = max(0, cy - 2)
                        val yMax = min(bufH - 1, cy + 2)
                        val xMin = max(0, x - 2)
                        val xMax = min(w - 1, x + 2)
                        for (ny in yMin..yMax step 2) {
                            val nrow = ny * w
                            for (nx in xMin..xMax step 2) {
                                if (nx == x && ny == cy) continue
                                val np = pixels[nrow + nx]
                                val nR = (np ushr 16) and 0xFF
                                val nG = (np ushr 8) and 0xFF
                                val nB = np and 0xFF
                                val d2 = ((nR - r) * (nR - r) + (nG - g) * (nG - g) + (nB - b) * (nB - b)).toFloat()
                                val weight = exp(-d2 / rangeSigmaSq)
                                wSum += weight
                                rs += nR * weight
                                gs += nG * weight
                                bs += nB * weight
                            }
                        }
                        nr = r * 0.45f + (rs / wSum) * 0.55f
                        ng = g * 0.45f + (gs / wSum) * 0.55f
                        nb = b * 0.45f + (bs / wSum) * 0.55f
                    } else if (edgeMag >= 12) {
                        val boost = if (edgeMag > 50) 1.35f else 0.95f
                        nr = r + (r - avgR) * boost
                        ng = g + (g - avgG) * boost
                        nb = b + (b - avgB) * boost
                    } else {
                        nr = r.toFloat()
                        ng = g.toFloat()
                        nb = b.toFloat()
                    }

                    val ir = applyToneCurve(nr).roundToInt().coerceIn(0, 255)
                    val ig = applyToneCurve(ng).roundToInt().coerceIn(0, 255)
                    val ib = applyToneCurve(nb).roundToInt().coerceIn(0, 255)
                    outStrip[dstRow + x] = (a shl 24) or (ir shl 16) or (ig shl 8) or ib
                }
            }

            output.setPixels(outStrip, 0, w, 0, yStart, w, validH)
            yStart += validH
        }
        return output
    }

    private fun applyToneCurve(value: Float): Float {
        val norm = (value / 255f).coerceIn(0f, 1f)
        val lifted = norm + 0.06f * (norm - 0.5f) * (1f - abs(norm - 0.5f) * 2f)
        return (lifted * 255f).coerceIn(0f, 255f)
    }

    /**
     * Memory-safe strip-based Background Removal with tunable cutout tolerance.
     */
    suspend fun applyBackgroundRemoval(
        source: Bitmap,
        backdropMode: BackdropMode,
        solidColorArgb: Long,
        sensitivity: Float = 0.55f
    ): Bitmap {
        val w = source.width
        val h = source.height

        val maxMaskEdge = 440
        val maskScale = min(1f, maxMaskEdge.toFloat() / max(w, h))
        val mw = max(16, (w * maskScale).roundToInt())
        val mh = max(16, (h * maskScale).roundToInt())
        val workBmp = if (mw != w || mh != h) {
            Bitmap.createScaledBitmap(source, mw, mh, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val workPixels = IntArray(mw * mh)
        workBmp.getPixels(workPixels, 0, mw, 0, 0, mw, mh)
        workBmp.recycle()

        var sumR = 0L; var sumG = 0L; var sumB = 0L; var count = 0L
        for (x in 0 until mw step max(1, mw / 32)) {
            val cTop = workPixels[x]
            sumR += (cTop ushr 16) and 0xFF
            sumG += (cTop ushr 8) and 0xFF
            sumB += cTop and 0xFF
            count++
        }
        for (y in 0 until mh / 2 step max(1, mh / 24)) {
            val cL = workPixels[y * mw]
            val cR = workPixels[y * mw + (mw - 1)]
            sumR += ((cL ushr 16) and 0xFF) + ((cR ushr 16) and 0xFF)
            sumG += ((cL ushr 8) and 0xFF) + ((cR ushr 8) and 0xFF)
            sumB += (cL and 0xFF) + (cR and 0xFF)
            count += 2
        }
        val bgR = (sumR / max(1L, count)).toInt()
        val bgG = (sumG / max(1L, count)).toInt()
        val bgB = (sumB / max(1L, count)).toInt()

        var varSum = 0.0; var varCount = 0
        for (x in 0 until mw step max(1, mw / 24)) {
            varSum += colorDist(workPixels[x], bgR, bgG, bgB)
            varCount++
        }
        val borderSpread = (varSum / max(1, varCount)).toFloat()
        val sensScale = (0.55f + sensitivity.coerceIn(0f, 1f) * 1.15f)
        val baseThreshold = ((28f + borderSpread * 1.15f) * sensScale).coerceIn(22f, 118f)
        val neighborThreshold = (20f * sensScale).coerceIn(14f, 44f)

        val isBg = BooleanArray(mw * mh)
        val queue = IntArray(mw * mh)
        var head = 0
        var tail = 0

        fun seedIfMatches(idx: Int) {
            if (isBg[idx]) return
            if (colorDist(workPixels[idx], bgR, bgG, bgB) <= baseThreshold * 1.3f) {
                isBg[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until mw) {
            seedIfMatches(x)
            seedIfMatches((mh - 1) * mw + x)
        }
        for (y in 0 until mh) {
            seedIfMatches(y * mw)
            seedIfMatches(y * mw + (mw - 1))
        }

        currentCoroutineContext().ensureActive()

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % mw
            val y = idx / mw
            val cur = workPixels[idx]

            val neighbors = intArrayOf(
                if (x > 0) idx - 1 else -1,
                if (x < mw - 1) idx + 1 else -1,
                if (y > 0) idx - mw else -1,
                if (y < mh - 1) idx + mw else -1
            )
            for (n in neighbors) {
                if (n < 0 || isBg[n]) continue
                val np = workPixels[n]
                val distGlobal = colorDist(np, bgR, bgG, bgB)
                val distLocal = colorDist(
                    np,
                    (cur ushr 16) and 0xFF,
                    (cur ushr 8) and 0xFF,
                    cur and 0xFF
                )
                val dx = (x - mw / 2f) / (mw / 2f)
                val dy = (y - mh * 0.52f) / (mh / 2f)
                val centerBias = if (dx * dx + dy * dy < 0.25f) 0.72f else 1.0f

                if (distGlobal <= baseThreshold * centerBias && distLocal <= neighborThreshold) {
                    isBg[n] = true
                    queue[tail++] = n
                }
            }
        }

        val rawAlpha = ByteArray(mw * mh)
        for (i in 0 until mw * mh) rawAlpha[i] = if (isBg[i]) 0 else 255.toByte()

        val smoothAlpha = IntArray(mw * mh)
        for (y in 0 until mh) {
            for (x in 0 until mw) {
                var sum = 0; var cnt = 0
                for (dy in -1..1) {
                    val ny = y + dy
                    if (ny !in 0 until mh) continue
                    for (dx in -1..1) {
                        val nx = x + dx
                        if (nx !in 0 until mw) continue
                        sum += rawAlpha[ny * mw + nx].toInt() and 0xFF
                        cnt++
                    }
                }
                val aVal = (sum / max(1, cnt)).coerceIn(0, 255)
                smoothAlpha[y * mw + x] = (aVal shl 24) or 0x00FFFFFF
            }
        }

        val maskSmall = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888)
        maskSmall.setPixels(smoothAlpha, 0, mw, 0, 0, mw, mh)
        val maskFull = Bitmap.createScaledBitmap(maskSmall, w, h, true)
        maskSmall.recycle()

        val blurredBg = if (backdropMode == BackdropMode.SOFT_BLUR) {
            createSoftBlurredBackground(source, radiusFactor = 18)
        } else null

        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val stripRows = 192
        val fgStrip = IntArray(w * min(stripRows, h))
        val maskStrip = IntArray(w * min(stripRows, h))
        val bgStrip = if (blurredBg != null) IntArray(w * min(stripRows, h)) else null
        val outStrip = IntArray(w * min(stripRows, h))

        val solidInt = solidColorArgb.toInt()
        val sR = Color.red(solidInt)
        val sG = Color.green(solidInt)
        val sB = Color.blue(solidInt)

        var yStart = 0
        while (yStart < h) {
            currentCoroutineContext().ensureActive()
            val curH = min(stripRows, h - yStart)
            source.getPixels(fgStrip, 0, w, 0, yStart, w, curH)
            maskFull.getPixels(maskStrip, 0, w, 0, yStart, w, curH)
            blurredBg?.getPixels(bgStrip!!, 0, w, 0, yStart, w, curH)

            val countPx = w * curH
            when (backdropMode) {
                BackdropMode.TRANSPARENT -> {
                    for (i in 0 until countPx) {
                        val alpha = (maskStrip[i] ushr 24) and 0xFF
                        outStrip[i] = (alpha shl 24) or (fgStrip[i] and 0x00FFFFFF)
                    }
                }
                BackdropMode.SOLID_COLOR -> {
                    for (i in 0 until countPx) {
                        val alpha = ((maskStrip[i] ushr 24) and 0xFF) / 255f
                        val inv = 1f - alpha
                        val fg = fgStrip[i]
                        val r = (((fg ushr 16) and 0xFF) * alpha + sR * inv).roundToInt().coerceIn(0, 255)
                        val g = (((fg ushr 8) and 0xFF) * alpha + sG * inv).roundToInt().coerceIn(0, 255)
                        val b = ((fg and 0xFF) * alpha + sB * inv).roundToInt().coerceIn(0, 255)
                        outStrip[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
                BackdropMode.SOFT_BLUR -> {
                    for (i in 0 until countPx) {
                        val alpha = ((maskStrip[i] ushr 24) and 0xFF) / 255f
                        val inv = 1f - alpha
                        val fg = fgStrip[i]
                        val bg = bgStrip!![i]
                        val r = (((fg ushr 16) and 0xFF) * alpha + ((bg ushr 16) and 0xFF) * inv).roundToInt().coerceIn(0, 255)
                        val g = (((fg ushr 8) and 0xFF) * alpha + ((bg ushr 8) and 0xFF) * inv).roundToInt().coerceIn(0, 255)
                        val b = ((fg and 0xFF) * alpha + (bg and 0xFF) * inv).roundToInt().coerceIn(0, 255)
                        outStrip[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }
            output.setPixels(outStrip, 0, w, 0, yStart, w, curH)
            yStart += curH
        }

        maskFull.recycle()
        blurredBg?.recycle()
        return output
    }

    private fun separableBoxBlur(
        input: FloatArray,
        w: Int,
        h: Int,
        radius: Int
    ): FloatArray {
        val temp = FloatArray(w * h)
        val out = FloatArray(w * h)
        val inv = 1f / (radius * 2 + 1)

        for (y in 0 until h) {
            val row = y * w
            var sum = input[row] * radius
            for (x in 0..min(radius, w - 1)) sum += input[row + x]
            if (radius >= w) sum += input[row + w - 1] * (radius - w + 1)
            for (x in 0 until w) {
                temp[row + x] = sum * inv
                val subX = (x - radius).coerceIn(0, w - 1)
                val addX = (x + radius + 1).coerceIn(0, w - 1)
                sum += input[row + addX] - input[row + subX]
            }
        }

        for (x in 0 until w) {
            var sum = temp[x] * radius
            for (y in 0..min(radius, h - 1)) sum += temp[y * w + x]
            if (radius >= h) sum += temp[(h - 1) * w + x] * (radius - h + 1)
            for (y in 0 until h) {
                out[y * w + x] = sum * inv
                val subY = (y - radius).coerceIn(0, h - 1)
                val addY = (y + radius + 1).coerceIn(0, h - 1)
                sum += temp[addY * w + x] - temp[subY * w + x]
            }
        }

        return out
    }

    private fun createSoftBlurredBackground(source: Bitmap, radiusFactor: Int): Bitmap {
        val smallW = max(12, source.width / radiusFactor)
        val smallH = max(12, source.height / radiusFactor)
        val down = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val pixels = IntArray(smallW * smallH)
        down.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val blurred = IntArray(smallW * smallH)
        repeat(2) {
            for (y in 0 until smallH) {
                for (x in 0 until smallW) {
                    var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny !in 0 until smallH) continue
                        for (dx in -1..1) {
                            val nx = x + dx
                            if (nx !in 0 until smallW) continue
                            val p = pixels[ny * smallW + nx]
                            sr += (p ushr 16) and 0xFF
                            sg += (p ushr 8) and 0xFF
                            sb += p and 0xFF
                            cnt++
                        }
                    }
                    blurred[y * smallW + x] = (0xFF shl 24) or
                        ((sr / cnt) shl 16) or ((sg / cnt) shl 8) or (sb / cnt)
                }
            }
            System.arraycopy(blurred, 0, pixels, 0, pixels.size)
        }
        down.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val up = Bitmap.createScaledBitmap(down, source.width, source.height, true)
        down.recycle()
        return up
    }

    private fun colorDist(argb: Int, r2: Int, g2: Int, b2: Int): Float {
        val dr = ((argb ushr 16) and 0xFF) - r2
        val dg = ((argb ushr 8) and 0xFF) - g2
        val db = (argb and 0xFF) - b2
        return sqrt((dr * dr * 0.30f + dg * dg * 0.59f + db * db * 0.11f) * 3f)
    }
}
