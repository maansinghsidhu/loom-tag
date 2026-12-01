package io.appfactory.loomtag.domain.vision

import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareSymbol
import io.appfactory.loomtag.domain.care.CareSymbolCatalog
import io.appfactory.loomtag.domain.care.GlyphBase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders a realistic *faded* woven care label (uneven lighting, twill texture, low-contrast ink) as a
 * [LumaImage]. Powers the interactive Demo Care-Tag Bench so the real CLAHE + glyph pipeline can be
 * exercised end-to-end without a camera — and makes the vision stack deterministic in JVM tests.
 */
object SyntheticTagRasterizer {
    data class Style(
        val width: Int = 720,
        val height: Int = 300,
        val inkLevel: Int = 150,
        val fabricLevel: Int = 212,
        /** Darkening on the left edge to mimic a dim laundry-room light falloff. */
        val lightFalloff: Int = 70,
        val noiseSeed: Int = 7,
    )

    fun render(symbolIds: List<String>, style: Style = Style()): LumaImage {
        val img = LumaImage(style.width, style.height)
        paintFabric(img, style)
        val symbols = symbolIds.mapNotNull { CareSymbolCatalog.byId(it) }.sortedBy { it.category.isoOrder }
        if (symbols.isEmpty()) return img
        val cell = min(style.height * 0.42f, style.width / (symbols.size * 1.45f + 0.4f))
        val gap = cell * 0.45f
        val rowWidth = symbols.size * cell + (symbols.size - 1) * gap
        var x = (style.width - rowWidth) / 2f
        val y = style.height * 0.22f
        val pen = Pen(img, style.inkLevel, max(2f, cell * 0.05f))
        symbols.forEach { symbol ->
            drawSymbol(pen, symbol, x, y, cell)
            x += cell + gap
        }
        return img
    }

    private fun paintFabric(img: LumaImage, style: Style) {
        var seed = style.noiseSeed * 1103515245 + 12345
        for (yy in 0 until img.height) {
            for (xx in 0 until img.width) {
                seed = seed * 1103515245 + 12345
                val noise = ((seed ushr 16) and 0xF) - 8
                val twill = if ((xx + yy) % 6 < 2) -6 else 0
                val falloff = (style.lightFalloff * (1f - xx.toFloat() / img.width)).toInt()
                img[xx, yy] = style.fabricLevel - falloff + noise + twill
            }
        }
    }

    private class Pen(val img: LumaImage, val ink: Int, val thickness: Float) {
        fun dot(cx: Float, cy: Float, r: Float) {
            val x0 = max(0, (cx - r).toInt())
            val x1 = min(img.width - 1, (cx + r).toInt() + 1)
            val y0 = max(0, (cy - r).toInt())
            val y1 = min(img.height - 1, (cy + r).toInt() + 1)
            for (yy in y0..y1) {
                for (xx in x0..x1) {
                    if (hypot(xx - cx, yy - cy) <= r) {
                        // Ink sits on fabric: keep the darker of fabric & ink, preserving lighting falloff.
                        img[xx, yy] = min(img[xx, yy], ink - (212 - img[xx, yy]) / 2)
                    }
                }
            }
        }

        fun line(ax: Float, ay: Float, bx: Float, by: Float) {
            val len = hypot(bx - ax, by - ay)
            val steps = max(1, (len / (thickness * 0.35f)).toInt())
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                dot(ax + (bx - ax) * t, ay + (by - ay) * t, thickness / 2f)
            }
        }

        fun polyline(vararg pts: Float) {
            for (i in 0 until pts.size - 2 step 2) line(pts[i], pts[i + 1], pts[i + 2], pts[i + 3])
        }

        fun circle(cx: Float, cy: Float, r: Float) {
            val steps = max(24, (2 * PI * r / (thickness * 0.35f)).toInt())
            for (i in 0..steps) {
                val a = 2 * PI * i / steps
                dot(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat(), thickness / 2f)
            }
        }
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod")
    private fun drawSymbol(pen: Pen, symbol: CareSymbol, x: Float, y: Float, s: Float) {
        val dotR = s * 0.045f
        when (symbol.glyph) {
            GlyphBase.TUB, GlyphBase.HAND_TUB -> {
                pen.polyline(x, y + 0.2f * s, x + 0.12f * s, y + s, x + 0.88f * s, y + s, x + s, y + 0.2f * s)
                var prevX = x + 0.03f * s
                var prevY = y + 0.38f * s
                for (i in 1..24) {
                    val t = i / 24f
                    val wx = x + (0.03f + 0.94f * t) * s
                    val wy = y + (0.38f + 0.03f * sin(t * 4 * PI).toFloat()) * s
                    pen.line(prevX, prevY, wx, wy)
                    prevX = wx
                    prevY = wy
                }
                if (symbol.glyph == GlyphBase.HAND_TUB) {
                    pen.polyline(
                        x + 0.35f * s,
                        y + 0.62f * s,
                        x + 0.55f * s,
                        y + 0.62f * s,
                        x + 0.62f * s,
                        y + 0.75f * s,
                    )
                }
                drawDotsRow(pen, symbol.dots.coerceAtMost(4), x + 0.5f * s, y + 0.68f * s, s * 0.14f, dotR)
                repeat(symbol.bars) { i ->
                    val by = y + s + (0.13f + 0.12f * i) * s
                    pen.line(x + 0.1f * s, by, x + 0.9f * s, by)
                }
            }
            GlyphBase.TRIANGLE -> {
                pen.polyline(
                    x + 0.5f * s,
                    y + 0.08f * s,
                    x + 0.02f * s,
                    y + 0.92f * s,
                    x + 0.98f * s,
                    y + 0.92f * s,
                    x + 0.5f * s,
                    y + 0.08f * s,
                )
                if (symbol.bars >= 2) {
                    pen.line(x + 0.36f * s, y + 0.8f * s, x + 0.5f * s, y + 0.44f * s)
                    pen.line(x + 0.5f * s, y + 0.8f * s, x + 0.64f * s, y + 0.44f * s)
                }
            }
            GlyphBase.SQUARE_CIRCLE, GlyphBase.SQUARE -> drawSquareVariant(pen, symbol, x, y, s, dotR)
            GlyphBase.IRON -> {
                pen.polyline(
                    x + 0.05f * s,
                    y + 0.85f * s,
                    x + 0.95f * s,
                    y + 0.85f * s,
                    x + 0.9f * s,
                    y + 0.35f * s,
                    x + 0.3f * s,
                    y + 0.35f * s,
                    x + 0.05f * s,
                    y + 0.85f * s,
                )
                pen.polyline(
                    x + 0.35f * s,
                    y + 0.35f * s,
                    x + 0.4f * s,
                    y + 0.15f * s,
                    x + 0.82f * s,
                    y + 0.15f * s,
                    x + 0.82f * s,
                    y + 0.35f * s,
                )
                drawDotsRow(pen, symbol.dots, x + 0.55f * s, y + 0.62f * s, s * 0.15f, dotR)
            }
            GlyphBase.CIRCLE -> {
                pen.circle(x + 0.5f * s, y + 0.5f * s, 0.46f * s)
                when (symbol.glyphText) {
                    "P", "F" -> {
                        pen.line(x + 0.42f * s, y + 0.3f * s, x + 0.42f * s, y + 0.7f * s)
                        pen.polyline(
                            x + 0.42f * s,
                            y + 0.3f * s,
                            x + 0.6f * s,
                            y + 0.3f * s,
                            x + 0.6f * s,
                            y + 0.48f * s,
                            x + 0.42f * s,
                            y + 0.48f * s,
                        )
                    }
                    "W" ->
                        pen.polyline(
                            x + 0.3f * s,
                            y + 0.35f * s,
                            x + 0.4f * s,
                            y + 0.65f * s,
                            x + 0.5f * s,
                            y + 0.45f * s,
                            x + 0.6f * s,
                            y + 0.65f * s,
                            x + 0.7f * s,
                            y + 0.35f * s,
                        )
                    else -> Unit
                }
            }
        }
        if (symbol.crossed) {
            val o = 0.1f * s
            pen.line(x - o, y - o, x + s + o, y + s + o)
            pen.line(x - o, y + s + o, x + s + o, y - o)
        }
    }

    @Suppress("LongParameterList")
    private fun drawSquareVariant(pen: Pen, symbol: CareSymbol, x: Float, y: Float, s: Float, dotR: Float) {
        pen.polyline(x, y, x + s, y, x + s, y + s, x, y + s, x, y)
        if (symbol.glyph == GlyphBase.SQUARE_CIRCLE) {
            pen.circle(x + 0.5f * s, y + 0.5f * s, 0.34f * s)
            drawDotsRow(pen, symbol.dots, x + 0.5f * s, y + 0.5f * s, s * 0.16f, dotR)
            return
        }
        when (symbol.id) {
            "dry_flat" -> pen.line(x + 0.2f * s, y + 0.5f * s, x + 0.8f * s, y + 0.5f * s)
            "dry_drip" -> {
                pen.line(x + 0.35f * s, y + 0.25f * s, x + 0.35f * s, y + 0.75f * s)
                pen.line(x + 0.5f * s, y + 0.25f * s, x + 0.5f * s, y + 0.75f * s)
                pen.line(x + 0.65f * s, y + 0.25f * s, x + 0.65f * s, y + 0.75f * s)
            }
            "dry_shade" -> pen.line(x, y + 0.3f * s, x + 0.3f * s, y)
            else -> {
                var px = x
                var py = y
                for (i in 1..16) {
                    val t = i / 16f
                    val cx = x + t * s
                    val cy = y + (0.3f * sin(t * PI).toFloat()) * s
                    pen.line(px, py, cx, cy)
                    px = cx
                    py = cy
                }
            }
        }
    }

    @Suppress("LongParameterList")
    private fun drawDotsRow(pen: Pen, count: Int, cx: Float, cy: Float, spacing: Float, r: Float) {
        if (count <= 0) return
        val start = cx - spacing * (count - 1) / 2f
        repeat(count) { pen.dot(start + it * spacing, cy, r) }
    }

    /** Ground-truth slot map for a demo tag. */
    fun expected(symbolIds: List<String>): Map<CareCategory, String> =
        symbolIds.mapNotNull { CareSymbolCatalog.byId(it) }.associate { it.category to it.id }
}
