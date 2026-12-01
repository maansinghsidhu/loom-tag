package io.appfactory.loomtag.domain.vision

import io.appfactory.loomtag.domain.care.Agitation
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareSymbolCatalog
import kotlin.math.max

/** Axis-aligned box in pixel coordinates of the analysed (downscaled) image. */
data class PixelBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left + 1
    val height: Int get() = bottom - top + 1
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun contains(other: PixelBox): Boolean = other.left >= left &&
        other.right <= right &&
        other.top >= top &&
        other.bottom <= bottom
}

/** Shape family recovered from a glyph outline. */
enum class GlyphShape { TUB, TRIANGLE, SQUARE, SQUARE_WITH_CIRCLE, IRON, CIRCLE, UNKNOWN }

data class DetectedGlyph(
    val box: PixelBox,
    val shape: GlyphShape,
    val crossed: Boolean,
    val innerDots: Int,
    val barsBelow: Int,
    val hasInnerHorizontalLine: Boolean,
    val innerDiagonalLines: Int,
)

data class GlyphSlotGuess(
    val category: CareCategory,
    val symbolId: String,
    val glyph: DetectedGlyph,
    val confidence: Float,
)

data class GlyphRowResult(
    val glyphs: List<DetectedGlyph>,
    val slots: List<GlyphSlotGuess>,
    val analysedWidth: Int,
    val analysedHeight: Int,
)

private const val MAX_ANALYSED_EDGE = 720

private data class PolarityCandidate(val glyphs: List<DetectedGlyph>, val slots: List<GlyphSlotGuess>) {
    fun score(): Float {
        val recognized = glyphs.count { it.shape != GlyphShape.UNKNOWN || it.crossed }
        val slotConfidence = slots.fold(0f) { acc, slot -> acc + slot.confidence }
        return recognized.toFloat() + slotConfidence
    }
}

/**
 * Classical on-device care-symbol detector:
 * Adaptive integral-image binarisation -> connected components -> ISO symbol-row grouping ->
 * per-glyph shape/dot/cross features -> slot assignment in mandatory ISO 3758 left-to-right order.
 */
object GlyphRowDetector {
    fun detect(input: LumaImage): GlyphRowResult {
        val img = input.downscaled(MAX_ANALYSED_EDGE)
        val dark = evaluatePolarity(img, lightInk = false)
        val light = evaluatePolarity(img, lightInk = true)
        val chosen = if (light.score() > dark.score()) light else dark
        return GlyphRowResult(chosen.glyphs, chosen.slots, img.width, img.height)
    }

    private fun evaluatePolarity(img: LumaImage, lightInk: Boolean): PolarityCandidate {
        val seg = GlyphSegmenter.segmentPolarity(img, lightInk = lightInk)
        val glyphs =
            seg.row.map { outer ->
                describeGlyph(outer, seg.components, seg.fg, seg.labels, img.width, img.height)
            }
        return PolarityCandidate(glyphs = glyphs, slots = assignSlots(glyphs))
    }

    /** Aligns glyphs to ISO slots: shape matches win; unknown shapes fall to the next free slot in ISO order. */
    internal fun assignSlots(glyphs: List<DetectedGlyph>): List<GlyphSlotGuess> {
        val order = CareCategory.entries.sortedBy { it.isoOrder }
        val result = mutableListOf<GlyphSlotGuess>()
        var cursor = 0
        for ((index, glyph) in glyphs.withIndex()) {
            val remainingGlyphs = glyphs.size - index
            val shapeMatch =
                (cursor until order.size).firstOrNull { glyph.shape in expectedShape(order[it]) }
            val slotIndex =
                when {
                    shapeMatch != null -> shapeMatch
                    cursor < order.size -> positionalSlot(order, cursor, remainingGlyphs, glyphs.size)
                    else -> null
                } ?: continue
            val category = order[slotIndex]
            val confidence = if (shapeMatch != null) 0.85f else 0.55f
            result += GlyphSlotGuess(category, symbolFor(category, glyph), glyph, confidence)
            cursor = slotIndex + 1
        }
        return result
    }

    internal fun symbolFor(category: CareCategory, glyph: DetectedGlyph): String = when (category) {
        CareCategory.WASH -> washSymbol(glyph)
        CareCategory.BLEACH -> bleachSymbol(glyph)
        CareCategory.TUMBLE_DRY -> tumbleSymbol(glyph)
        CareCategory.NATURAL_DRY -> if (glyph.hasInnerHorizontalLine) "dry_flat" else "dry_line"
        CareCategory.IRON -> ironSymbol(glyph)
        CareCategory.DRY_CLEAN -> if (glyph.crossed) "dryclean_no" else "dryclean_p"
    }
}

@Suppress("LongParameterList")
private fun describeGlyph(
    outer: ConnectedComponent,
    all: List<ConnectedComponent>,
    fg: BooleanArray,
    labels: IntArray,
    w: Int,
    imgHeight: Int,
): DetectedGlyph {
    val box = outer.box
    val inner = all.filter { it !== outer && box.contains(it.box) }
    val dotMax = max(3, box.height / 6)
    val dotMinPixels = max(4, box.height * box.height / 500)
    val dots =
        inner.count { comp ->
            val aspect = comp.box.width.toFloat() / comp.box.height
            comp.box.width <= dotMax &&
                comp.box.height <= dotMax &&
                aspect in 0.5f..2f &&
                comp.pixels >= dotMinPixels
        }
    val bigInnerCircle =
        inner.any { comp ->
            val aspect = comp.box.width.toFloat() / comp.box.height
            comp.box.width > box.width * 0.45f &&
                comp.box.height > box.height * 0.45f &&
                aspect in 0.7f..1.35f &&
                comp.fill < 0.5f
        }
    val innerHorizontal =
        inner.any { comp ->
            comp.box.width > box.width * 0.4f && comp.box.height <= max(3, box.height / 8)
        }
    val innerDiagonals =
        inner.count { comp ->
            max(comp.box.width, comp.box.height) > dotMax &&
                comp.fill < 0.55f &&
                !bigInnerCircle
        }
    val bars = countBarsBelow(outer, fg, labels, w, imgHeight)
    val crossed = isCrossed(box, fg, labels, outer.label, w)
    val shape = classifyShape(box, fg, labels, outer.label, w, bigInnerCircle, crossed)
    return DetectedGlyph(box, shape, crossed, dots, bars, innerHorizontal, innerDiagonals)
}

@Suppress("LongParameterList")
private fun countBarsBelow(
    outer: ConnectedComponent,
    fg: BooleanArray,
    labels: IntArray,
    w: Int,
    imgHeight: Int,
): Int {
    val box = outer.box
    val yStart = (box.bottom + 2).coerceAtMost(imgHeight - 1)
    val yEnd = (box.bottom + (box.height * 0.48f).toInt()).coerceAtMost(imgHeight - 1)
    if (yEnd <= yStart) return 0
    val minRowHits = max(6, (box.width * 0.35f).toInt())
    var barRuns = 0
    var inRun = false
    for (y in yStart..yEnd) {
        var hits = 0
        for (x in box.left..box.right) {
            val q = y * w + x
            if (fg[q] && labels[q] != outer.label) hits++
        }
        val isBarRow = hits >= minRowHits
        if (isBarRow && !inRun) barRuns++
        inRun = isBarRow
    }
    return barRuns.coerceAtMost(2)
}

private fun isCrossed(box: PixelBox, fg: BooleanArray, labels: IntArray, label: Int, w: Int): Boolean =
    diagonalHit(box, fg, labels, label, w, flip = false) > 0.85f &&
        diagonalHit(box, fg, labels, label, w, flip = true) > 0.85f

@Suppress("LongParameterList")
private fun diagonalHit(box: PixelBox, fg: BooleanArray, labels: IntArray, label: Int, w: Int, flip: Boolean): Float {
    var hits = 0
    val samples = 40
    for (s in 4 until samples - 4) {
        val t = s / samples.toFloat()
        val x = (box.left + t * (box.width - 1)).toInt()
        val y =
            if (flip) {
                (box.bottom - t * (box.height - 1)).toInt()
            } else {
                (box.top + t * (box.height - 1)).toInt()
            }
        if (nearLabel(x, y, box, fg, labels, label, w)) hits++
    }
    return hits / (samples - 8).toFloat()
}

@Suppress("LongParameterList")
private fun nearLabel(x: Int, y: Int, box: PixelBox, fg: BooleanArray, labels: IntArray, label: Int, w: Int): Boolean {
    val r = max(1, box.height / 30)
    for (dy in -r..r) {
        for (dx in -r..r) {
            val nx = (x + dx).coerceIn(box.left, box.right)
            val ny = (y + dy).coerceIn(box.top, box.bottom)
            val q = ny * w + nx
            if (fg[q] && labels[q] == label) return true
        }
    }
    return false
}

@Suppress("LongParameterList")
private fun classifyShape(
    box: PixelBox,
    fg: BooleanArray,
    labels: IntArray,
    label: Int,
    w: Int,
    bigInnerCircle: Boolean,
    crossed: Boolean,
): GlyphShape = when {
    bigInnerCircle -> GlyphShape.SQUARE_WITH_CIRCLE
    crossed -> GlyphShape.UNKNOWN
    else -> {
        val top = bandFill(box, fg, labels, label, w, 0.15f, 0.85f, 0f, 0.12f)
        val bottom = bandFill(box, fg, labels, label, w, 0.15f, 0.85f, 0.88f, 1f)
        val leftTop = bandFill(box, fg, labels, label, w, 0f, 0.12f, 0f, 0.12f)
        val rightTop = bandFill(box, fg, labels, label, w, 0.88f, 1f, 0f, 0.12f)
        val leftBot = bandFill(box, fg, labels, label, w, 0f, 0.12f, 0.88f, 1f)
        val rightBot = bandFill(box, fg, labels, label, w, 0.88f, 1f, 0.88f, 1f)
        val topCorners = (leftTop + rightTop) / 2f
        val bottomCorners = (leftBot + rightBot) / 2f
        val topCenter = bandFill(box, fg, labels, label, w, 0.4f, 0.6f, 0f, 0.15f)
        matchOutlineShape(top, bottom, topCorners, bottomCorners, topCenter)
    }
}

@Suppress("LongParameterList")
private fun bandFill(
    box: PixelBox,
    fg: BooleanArray,
    labels: IntArray,
    label: Int,
    w: Int,
    x0: Float,
    x1: Float,
    y0: Float,
    y1: Float,
): Float {
    val xs = (box.left + x0 * box.width).toInt()
    val xe = (box.left + x1 * box.width).toInt().coerceAtMost(box.right)
    val ys = (box.top + y0 * box.height).toInt()
    val ye = (box.top + y1 * box.height).toInt().coerceAtMost(box.bottom)
    var hit = 0
    var cols = 0
    for (x in xs..xe) {
        cols++
        if (columnHasLabel(x, ys, ye, fg, labels, label, w)) hit++
    }
    return if (cols == 0) 0f else hit.toFloat() / cols
}

@Suppress("LongParameterList")
private fun columnHasLabel(x: Int, ys: Int, ye: Int, fg: BooleanArray, labels: IntArray, label: Int, w: Int): Boolean {
    for (y in ys..ye) {
        val q = y * w + x
        if (fg[q] && labels[q] == label) return true
    }
    return false
}

private fun expectedShape(category: CareCategory): Set<GlyphShape> = when (category) {
    CareCategory.WASH -> setOf(GlyphShape.TUB)
    CareCategory.BLEACH -> setOf(GlyphShape.TRIANGLE)
    CareCategory.TUMBLE_DRY -> setOf(GlyphShape.SQUARE_WITH_CIRCLE)
    CareCategory.NATURAL_DRY -> setOf(GlyphShape.SQUARE)
    CareCategory.IRON -> setOf(GlyphShape.IRON)
    CareCategory.DRY_CLEAN -> setOf(GlyphShape.CIRCLE)
}

private fun positionalSlot(order: List<CareCategory>, cursor: Int, remainingGlyphs: Int, total: Int): Int {
    // A 5-symbol label has a single dry slot; skip NATURAL_DRY so iron & professional care stay aligned.
    var slot = cursor
    if (total <= 5 && order[slot] == CareCategory.NATURAL_DRY && order.size - slot > remainingGlyphs) slot++
    return slot.coerceAtMost(order.size - 1)
}

private fun washSymbol(glyph: DetectedGlyph): String {
    if (glyph.crossed) return "wash_no"
    val temp =
        when (glyph.innerDots) {
            1 -> 30
            2 -> 40
            3 -> 50
            4 -> 60
            5 -> 70
            in 6..9 -> 95
            else -> 40
        }
    val agitation =
        when {
            glyph.barsBelow >= 2 -> Agitation.DELICATE
            glyph.barsBelow == 1 -> Agitation.PERMANENT_PRESS
            else -> Agitation.NORMAL
        }
    return CareSymbolCatalog.washFor(temp, agitation)?.id ?: "wash_40"
}

private fun bleachSymbol(glyph: DetectedGlyph): String = when {
    glyph.crossed -> "bleach_no"
    glyph.innerDiagonalLines >= 1 -> "bleach_oxygen"
    else -> "bleach_any"
}

private fun tumbleSymbol(glyph: DetectedGlyph): String = when {
    glyph.crossed -> "tumble_no"
    glyph.innerDots == 1 -> "tumble_low"
    else -> "tumble_high"
}

private fun ironSymbol(glyph: DetectedGlyph): String = when {
    glyph.crossed -> "iron_no"
    glyph.innerDots >= 3 -> "iron_high"
    glyph.innerDots == 2 -> "iron_medium"
    else -> "iron_low"
}
