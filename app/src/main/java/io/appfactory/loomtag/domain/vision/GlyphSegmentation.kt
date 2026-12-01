package io.appfactory.loomtag.domain.vision

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal class ConnectedComponent(val box: PixelBox, val pixels: Int, val label: Int) {
    val fill: Float get() = pixels.toFloat() / (box.width * box.height)
}

internal data class BinarySegmentation(
    val fg: BooleanArray,
    val labels: IntArray,
    val components: List<ConnectedComponent>,
    val row: List<ConnectedComponent>,
)

private val dxOffsets = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)
private val dyOffsets = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)

internal object GlyphSegmenter {
    fun segmentPolarity(img: LumaImage, lightInk: Boolean): BinarySegmentation {
        val fg = adaptiveThreshold(img, lightInk)
        val labels = IntArray(fg.size)
        val components = labelComponents(fg, labels, img.width, img.height)
        val row = findSymbolRow(components, img.height)
        return BinarySegmentation(fg, labels, components, row)
    }
}

private fun adaptiveThreshold(img: LumaImage, lightInk: Boolean): BooleanArray {
    val w = img.width
    val h = img.height
    val integral = buildIntegralImage(img)
    val radius = max(24, min(w, h) / 6)
    val delta = (img.contrastSpread() * 0.12f).toInt().coerceIn(18, 25)
    val fg = BooleanArray(w * h)
    for (y in 0 until h) {
        val y0 = max(0, y - radius)
        val y1 = min(h - 1, y + radius)
        for (x in 0 until w) {
            val x0 = max(0, x - radius)
            val x1 = min(w - 1, x + radius)
            val count = (x1 - x0 + 1) * (y1 - y0 + 1)
            val mean = (boxSum(integral, w, x0, y0, x1, y1) / count).toInt()
            val v = img.data[y * w + x]
            fg[y * w + x] = if (lightInk) v > mean + delta else v < mean - delta
        }
    }
    return fg
}

private fun buildIntegralImage(img: LumaImage): LongArray {
    val w = img.width
    val h = img.height
    val stride = w + 1
    val integral = LongArray((w + 1) * (h + 1))
    for (y in 1..h) {
        var rowSum = 0L
        for (x in 1..w) {
            rowSum += img.data[(y - 1) * w + (x - 1)]
            integral[y * stride + x] = integral[(y - 1) * stride + x] + rowSum
        }
    }
    return integral
}

@Suppress("LongParameterList")
private fun boxSum(integral: LongArray, width: Int, x0: Int, y0: Int, x1: Int, y1: Int): Long {
    val stride = width + 1
    val bx = x1 + 1
    val by = y1 + 1
    return integral[by * stride + bx] -
        integral[y0 * stride + bx] -
        integral[by * stride + x0] +
        integral[y0 * stride + x0]
}

private fun labelComponents(fg: BooleanArray, labels: IntArray, w: Int, h: Int): List<ConnectedComponent> {
    val out = mutableListOf<ConnectedComponent>()
    val stack = IntArray(fg.size)
    var next = 1
    for (start in fg.indices) {
        if (!fg[start] || labels[start] != 0) continue
        out += floodFillComponent(start, next++, fg, labels, stack, w, h)
    }
    return out
}

@Suppress("LongParameterList")
private fun floodFillComponent(
    start: Int,
    labelId: Int,
    fg: BooleanArray,
    labels: IntArray,
    stack: IntArray,
    w: Int,
    h: Int,
): ConnectedComponent {
    var sp = 0
    stack[sp++] = start
    labels[start] = labelId
    var minX = w
    var minY = h
    var maxX = 0
    var maxY = 0
    var count = 0
    while (sp > 0) {
        val p = stack[--sp]
        val x = p % w
        val y = p / w
        count++
        minX = min(minX, x)
        maxX = max(maxX, x)
        minY = min(minY, y)
        maxY = max(maxY, y)
        sp = enqueueNeighbors(x, y, labelId, fg, labels, stack, sp, w, h)
    }
    return ConnectedComponent(PixelBox(minX, minY, maxX, maxY), count, labelId)
}

@Suppress("LongParameterList")
private fun enqueueNeighbors(
    x: Int,
    y: Int,
    labelId: Int,
    fg: BooleanArray,
    labels: IntArray,
    stack: IntArray,
    startSp: Int,
    w: Int,
    h: Int,
): Int {
    var sp = startSp
    for (i in dxOffsets.indices) {
        val nx = x + dxOffsets[i]
        val ny = y + dyOffsets[i]
        if (nx in 0 until w && ny in 0 until h) {
            val q = ny * w + nx
            if (fg[q] && labels[q] == 0) {
                labels[q] = labelId
                stack[sp++] = q
            }
        }
    }
    return sp
}

private fun findSymbolRow(components: List<ConnectedComponent>, imageHeight: Int): List<ConnectedComponent> {
    val candidates =
        components.filter { comp ->
            val aspect = comp.box.width.toFloat() / comp.box.height
            comp.box.height >= max(10, imageHeight / 15) &&
                comp.box.height <= imageHeight * 0.8f &&
                aspect in 0.55f..2.2f &&
                comp.fill in 0.04f..0.6f
        }
    val outers = candidates.filter { c -> candidates.none { o -> o !== c && o.box.contains(c.box) } }
    var bestRow = emptyList<ConnectedComponent>()
    for (anchor in outers) {
        val row =
            outers.filter { o ->
                abs(o.box.centerY - anchor.box.centerY) < anchor.box.height * 0.45f &&
                    o.box.height.toFloat() / anchor.box.height in 0.6f..1.6f
            }
        if (row.size > bestRow.size) bestRow = row
    }
    return if (bestRow.size >= 2) bestRow.sortedBy { it.box.left }.take(6) else emptyList()
}

internal fun matchOutlineShape(
    top: Float,
    bottom: Float,
    topCorners: Float,
    bottomCorners: Float,
    topCenter: Float,
): GlyphShape {
    val rules: List<Pair<() -> Boolean, GlyphShape>> =
        listOf(
            { top > 0.75f && bottom > 0.75f && topCorners > 0.5f && bottomCorners > 0.5f } to GlyphShape.SQUARE,
            { top > 0.6f && bottom > 0.6f && topCorners < 0.35f && bottomCorners < 0.35f } to GlyphShape.CIRCLE,
            { topCenter > 0.5f && top < 0.55f && bottom > 0.75f && topCorners < 0.3f } to GlyphShape.TRIANGLE,
            { bottom > 0.75f && topCorners > 0.2f && top < 0.6f } to GlyphShape.TUB,
            { bottom > 0.75f && topCorners < 0.4f } to GlyphShape.IRON,
        )
    return rules.firstOrNull { it.first() }?.second ?: GlyphShape.UNKNOWN
}
