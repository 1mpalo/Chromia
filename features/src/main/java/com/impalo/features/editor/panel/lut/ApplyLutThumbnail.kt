package com.impalo.features.editor.panel.lut

import android.graphics.Bitmap
import com.impalo.media.lut.Lut3D
import android.graphics.Color
import kotlin.math.roundToInt


// TODO: добавить предварительную обработку карточки при log
fun applyLutThumbnail(
    source: Bitmap,
    lut: Lut3D,
) : Bitmap {

    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)

    val readableBitmap = if (source.config == Bitmap.Config.HARDWARE) {
        checkNotNull(source.copy(Bitmap.Config.ARGB_8888, false))
    } else {
        source
    }

    try {
        readableBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    } finally {
        if (readableBitmap !== source) {
            readableBitmap.recycle()
        }
    }

    val size = lut.size
    val lastIndex = size - 1
    val values = lut.values

    fun nodeOffset(r: Int, g: Int, b: Int): Int {
        return 3 * (r + size * (g + size * b))
    }

    fun lerp(start: Float, end: Float, t: Float): Float {
        return start + (end - start) * t
    }

    for (index in pixels.indices) {

        val pixel = pixels[index]

        val r = Color.red(pixel) / 255f * lastIndex
        val g = Color.green(pixel) / 255f * lastIndex
        val b = Color.blue(pixel) / 255f * lastIndex

        val r0 = r.toInt()
        val g0 = g.toInt()
        val b0 = b.toInt()

        val r1 = (r0 + 1).coerceAtMost(lastIndex)
        val g1 = (g0 + 1).coerceAtMost(lastIndex)
        val b1 = (b0 + 1).coerceAtMost(lastIndex)

        val tr = r - r0
        val tg = g - g0
        val tb = b - b0

        val i000 = nodeOffset(r0, g0, b0)
        val i100 = nodeOffset(r1, g0, b0)
        val i010 = nodeOffset(r0, g1, b0)
        val i110 = nodeOffset(r1, g1, b0)

        val i001 = nodeOffset(r0, g0, b1)
        val i101 = nodeOffset(r1, g0, b1)
        val i011 = nodeOffset(r0, g1, b1)
        val i111 = nodeOffset(r1, g1, b1)

        fun sampleChannel(channel: Int): Int {

            // Интерполяция по R
            val atG0B0 = lerp(values[i000 + channel], values[i100 + channel], tr)
            val atG1B0 = lerp(values[i010 + channel], values[i110 + channel], tr)
            val atG0B1 = lerp(values[i001 + channel], values[i101 + channel], tr)
            val atG1B1 = lerp(values[i011 + channel], values[i111 + channel], tr)

            // Интерполяция по G
            val atB0 = lerp(atG0B0, atG1B0, tg)
            val atB1 = lerp(atG0B1, atG1B1, tg)

            // Интерполяция по B
            val result = lerp(atB0, atB1, tb)

            return (result.coerceIn(0f, 1f) * 255f).roundToInt()
        }

        pixels[index] = Color.argb(
            Color.alpha(pixel),
            sampleChannel(0),
            sampleChannel(1),
            sampleChannel(2),
        )
    }

    return Bitmap.createBitmap(
        pixels,
        width,
        height,
        Bitmap.Config.ARGB_8888,
    )
}