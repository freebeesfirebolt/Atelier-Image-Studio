package com.example.core.upscale

import android.graphics.Bitmap
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Genuine uncompressed baseline TIFF writer (Little-Endian RGB / RGBA).
 * Produces standards-compliant print-ready .tiff files without native codecs.
 */
object TiffEncoder {

    fun encode(bitmap: Bitmap, out: OutputStream, includeAlpha: Boolean) {
        val width = bitmap.width
        val height = bitmap.height
        val samplesPerPixel = if (includeAlpha) 4 else 3
        val numEntries = if (includeAlpha) 12 else 11

        val ifdOffset = 8
        val ifdSize = 2 + (numEntries * 12) + 4
        val bpsOffset = ifdOffset + ifdSize
        val bpsSize = samplesPerPixel * 2
        val xResOffset = bpsOffset + bpsSize
        val yResOffset = xResOffset + 8
        val pixelDataOffset = yResOffset + 8
        val pixelDataSize = width.toLong() * height.toLong() * samplesPerPixel.toLong()

        val header = ByteBuffer.allocate(pixelDataOffset).order(ByteOrder.LITTLE_ENDIAN)
        // TIFF header: 'II' (little-endian), magic 42, offset to first IFD
        header.put('I'.code.toByte())
        header.put('I'.code.toByte())
        header.putShort(42)
        header.putInt(ifdOffset)

        // IFD entry count (must be sorted by tag ID ascending!)
        header.putShort(numEntries.toShort())
        writeEntry(header, tag = 256, type = 4, count = 1, value = width)                 // ImageWidth
        writeEntry(header, tag = 257, type = 4, count = 1, value = height)                // ImageLength
        writeEntry(header, tag = 258, type = 3, count = samplesPerPixel, value = bpsOffset) // BitsPerSample
        writeEntry(header, tag = 259, type = 3, count = 1, value = 1)                     // Compression = None
        writeEntry(header, tag = 262, type = 3, count = 1, value = 2)                     // Photometric = RGB
        writeEntry(header, tag = 273, type = 4, count = 1, value = pixelDataOffset)       // StripOffsets
        writeEntry(header, tag = 277, type = 3, count = 1, value = samplesPerPixel)       // SamplesPerPixel
        writeEntry(header, tag = 278, type = 4, count = 1, value = height)                // RowsPerStrip
        writeEntry(header, tag = 279, type = 4, count = 1, value = pixelDataSize.toInt()) // StripByteCounts
        writeEntry(header, tag = 282, type = 5, count = 1, value = xResOffset)            // XResolution
        writeEntry(header, tag = 283, type = 5, count = 1, value = yResOffset)            // YResolution
        if (includeAlpha) {
            writeEntry(header, tag = 338, type = 3, count = 1, value = 2)                 // ExtraSamples = Unassociated Alpha
        }
        // Next IFD offset = 0
        header.putInt(0)

        // BitsPerSample values (8 bits each)
        repeat(samplesPerPixel) { header.putShort(8) }
        // XResolution = 300/1 DPI, YResolution = 300/1 DPI
        header.putInt(300)
        header.putInt(1)
        header.putInt(300)
        header.putInt(1)

        out.write(header.array())

        // Stream pixel rows to keep peak heap usage low
        val rowPixels = IntArray(width)
        val rowBytes = ByteArray(width * samplesPerPixel)
        for (y in 0 until height) {
            bitmap.getPixels(rowPixels, 0, width, 0, y, width, 1)
            var bi = 0
            for (x in 0 until width) {
                val p = rowPixels[x]
                rowBytes[bi++] = ((p ushr 16) and 0xFF).toByte()
                rowBytes[bi++] = ((p ushr 8) and 0xFF).toByte()
                rowBytes[bi++] = (p and 0xFF).toByte()
                if (includeAlpha) {
                    rowBytes[bi++] = ((p ushr 24) and 0xFF).toByte()
                }
            }
            out.write(rowBytes)
        }
        out.flush()
    }

    private fun writeEntry(
        buf: ByteBuffer,
        tag: Int,
        type: Int,
        count: Int,
        value: Int
    ) {
        buf.putShort(tag.toShort())
        buf.putShort(type.toShort())
        buf.putInt(count)
        if (type == 3 && count == 1) {
            buf.putShort(value.toShort())
            buf.putShort(0)
        } else {
            buf.putInt(value)
        }
    }
}
