package com.example.core.upscale

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object BitmapIoHelpers {

    fun decodeSourceBitmap(context: Context, source: SourceImage, maxDecodeEdge: Int = 1600): Bitmap {
        return when (source) {
            is SourceImage.LocalDrawable -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, source.resId, bounds)
                val sampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDecodeEdge)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.resources, source.resId, opts)
                    ?: error("Unable to decode bundled sample image")
            }

            is SourceImage.PickerUri -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(source.uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDecodeEdge)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = context.contentResolver.openInputStream(source.uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: error("Unable to decode selected image")
                correctExifRotationIfNeeded(context, source.uri, decoded)
            }
        }
    }

    private fun correctExifRotationIfNeeded(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
                android.media.ExifInterface(input)
                    .getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )
            } ?: return bitmap

            val degrees = when (orientation) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap

            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }

    fun saveReferenceCopy(source: Bitmap, destFile: File) {
        val maxEdge = 1280
        val scale = min(1f, maxEdge.toFloat() / max(source.width, source.height))
        val targetW = max(1, (source.width * scale).toInt())
        val targetH = max(1, (source.height * scale).toInt())
        val ref = if (targetW != source.width || targetH != source.height) {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } else {
            source
        }
        FileOutputStream(destFile).use { out ->
            ref.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        if (ref !== source) ref.recycle()
    }

    @Suppress("DEPRECATION")
    fun writeBitmap(
        bitmap: Bitmap,
        outputFile: File,
        format: OutputFormat,
        quality: Int,
        includeAlpha: Boolean
    ) {
        FileOutputStream(outputFile).use { out ->
            when (format) {
                OutputFormat.PNG -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                OutputFormat.JPEG -> bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                OutputFormat.WEBP -> {
                    val webpFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        if (includeAlpha) Bitmap.CompressFormat.WEBP_LOSSLESS
                        else Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        Bitmap.CompressFormat.WEBP
                    }
                    bitmap.compress(webpFormat, quality, out)
                }
                OutputFormat.TIFF -> TiffEncoder.encode(bitmap, out, includeAlpha)
            }
        }
    }

    fun computeSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / sample > maxEdge * 1.6f) {
            sample *= 2
        }
        return sample
    }
}
