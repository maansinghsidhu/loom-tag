package io.appfactory.loomtag.domain.vision

import kotlin.math.max
import kotlin.math.min

/** 8-bit luminance raster (0 = black ink, 255 = white). Pure Kotlin so the whole pipeline is JVM-testable. */
class LumaImage(val width: Int, val height: Int, val data: IntArray = IntArray(width * height)) {
    init {
        require(width > 0 && height > 0) { "Image must be non-empty" }
        require(data.size == width * height) { "Data size mismatch" }
    }

    operator fun get(x: Int, y: Int): Int = data[y * width + x]

    operator fun set(x: Int, y: Int, value: Int) {
        data[y * width + x] = value.coerceIn(0, 255)
    }

    fun copy(): LumaImage = LumaImage(width, height, data.copyOf())

    /** Nearest-neighbour downscale so the longest edge is at most [maxEdge]. */
    fun downscaled(maxEdge: Int): LumaImage {
        val longest = max(width, height)
        if (longest <= maxEdge) return this
        val scale = maxEdge.toFloat() / longest
        val w = max(1, (width * scale).toInt())
        val h = max(1, (height * scale).toInt())
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val sy = min(height - 1, (y / scale).toInt())
            for (x in 0 until w) {
                val sx = min(width - 1, (x / scale).toInt())
                out[y * w + x] = data[sy * width + sx]
            }
        }
        return LumaImage(w, h, out)
    }

    /** Michelson-style contrast spread between the 5th and 95th luminance percentiles. */
    fun contrastSpread(): Int {
        val hist = IntArray(256)
        data.forEach { hist[it.coerceIn(0, 255)]++ }
        val total = data.size
        var acc = 0
        var p5 = 0
        var p95 = 255
        var p5Set = false
        for (i in 0..255) {
            acc += hist[i]
            if (!p5Set && acc >= total * 0.05) {
                p5 = i
                p5Set = true
            }
            if (acc >= total * 0.95) {
                p95 = i
                break
            }
        }
        return p95 - p5
    }

    companion object {
        /** Converts ARGB pixels (as returned by `Bitmap.getPixels`) to luminance (Rec.601). */
        fun fromArgb(width: Int, height: Int, argb: IntArray): LumaImage {
            val out = IntArray(width * height)
            for (i in out.indices) {
                val c = argb[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                out[i] = (r * 299 + g * 587 + b * 114) / 1000
            }
            return LumaImage(width, height, out)
        }
    }

    fun toArgb(): IntArray = IntArray(data.size) { i ->
        val v = data[i].coerceIn(0, 255)
        (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
}

/**
 * Contrast Limited Adaptive Histogram Equalization — rescues faded, low-contrast laundry tags.
 * Per-tile clipped histograms + bilinear interpolation between tile LUTs (Zuiderveld 1994).
 */
object Clahe {
    fun apply(src: LumaImage, tilesX: Int = 8, tilesY: Int = 8, clipLimit: Float = 2.5f): LumaImage {
        val tx = tilesX.coerceIn(1, max(1, src.width / 2))
        val ty = tilesY.coerceIn(1, max(1, src.height / 2))
        val tileW = (src.width + tx - 1) / tx
        val tileH = (src.height + ty - 1) / ty
        val luts = Array(ty) { j -> Array(tx) { i -> buildLut(src, i * tileW, j * tileH, tileW, tileH, clipLimit) } }
        val out = IntArray(src.width * src.height)
        for (y in 0 until src.height) {
            interpolateRow(src, out, luts, y, tileW, tileH, tx, ty)
        }
        return LumaImage(src.width, src.height, out)
    }

    @Suppress("LongParameterList")
    private fun interpolateRow(
        src: LumaImage,
        out: IntArray,
        luts: Array<Array<IntArray>>,
        y: Int,
        tileW: Int,
        tileH: Int,
        tx: Int,
        ty: Int,
    ) {
        val gy = (y.toFloat() / tileH) - 0.5f
        val j0 = if (gy < 0f) 0 else gy.toInt().coerceIn(0, ty - 1)
        val j1 = min(j0 + 1, ty - 1)
        val fy = (gy - j0).coerceIn(0f, 1f)
        for (x in 0 until src.width) {
            val gx = (x.toFloat() / tileW) - 0.5f
            val i0 = if (gx < 0f) 0 else gx.toInt().coerceIn(0, tx - 1)
            val i1 = min(i0 + 1, tx - 1)
            val fx = (gx - i0).coerceIn(0f, 1f)
            val v = src.data[y * src.width + x].coerceIn(0, 255)
            val top = luts[j0][i0][v] * (1f - fx) + luts[j0][i1][v] * fx
            val bottom = luts[j1][i0][v] * (1f - fx) + luts[j1][i1][v] * fx
            out[y * src.width + x] = (top * (1f - fy) + bottom * fy).toInt().coerceIn(0, 255)
        }
    }

    @Suppress("LongParameterList")
    private fun buildLut(src: LumaImage, x0: Int, y0: Int, w: Int, h: Int, clipLimit: Float): IntArray {
        val hist = IntArray(256)
        val xEnd = min(src.width, x0 + w)
        val yEnd = min(src.height, y0 + h)
        var count = 0
        var minVal = 255
        var maxVal = 0
        for (y in y0 until yEnd) {
            for (x in x0 until xEnd) {
                val v = src.data[y * src.width + x].coerceIn(0, 255)
                hist[v]++
                count++
                if (v < minVal) minVal = v
                if (v > maxVal) maxVal = v
            }
        }
        if (count == 0) return IntArray(256) { it }
        val limit = max(1, (clipLimit * count / 256f).toInt())
        var excess = 0
        for (i in 0..255) {
            if (hist[i] > limit) {
                excess += hist[i] - limit
                hist[i] = limit
            }
        }
        val perBin = excess / 256
        val remainder = excess % 256
        for (i in 0..255) hist[i] += perBin + if (i < remainder) 1 else 0
        // Suppress wild stretching on nearly flat background fabric tiles so twill noise doesn't turn black.
        val spread = (maxVal - minVal).coerceAtLeast(1)
        val strength = ((spread - 18f) / 28f).coerceIn(0.15f, 1f)
        val lut = IntArray(256)
        var cdf = 0
        for (i in 0..255) {
            cdf += hist[i]
            val equalized = ((cdf.toLong() * 255) / count).toInt().coerceIn(0, 255)
            lut[i] = (i * (1f - strength) + equalized * strength).toInt().coerceIn(0, 255)
        }
        return lut
    }
}
