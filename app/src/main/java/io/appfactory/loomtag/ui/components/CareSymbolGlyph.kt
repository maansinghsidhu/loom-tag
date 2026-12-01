package io.appfactory.loomtag.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.care.CareSymbol
import io.appfactory.loomtag.domain.care.GlyphBase
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun CareSymbolGlyph(
    symbol: CareSymbol?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = LocalContentColor.current,
    prohibitionColor: Color = LoomTagTheme.semantic.ironRed,
) {
    val context = LocalContext.current
    val customTypeface =
        remember(context) {
            runCatching { ResourcesCompat.getFont(context, R.font.bricolage_grotesque_bold) }.getOrNull()
        }
    val textPaint =
        remember(customTypeface) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = customTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val strokePx = (w * 0.068f).coerceAtLeast(2f)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (symbol == null) {
            drawEmptySlotGlyph(w, tint.copy(alpha = 0.45f), stroke)
            return@Canvas
        }
        when (symbol.glyph) {
            GlyphBase.TUB, GlyphBase.HAND_TUB -> drawTubGlyph(symbol, w, tint, stroke, textPaint)
            GlyphBase.TRIANGLE -> drawTriangleGlyph(symbol, w, tint, stroke)
            GlyphBase.SQUARE_CIRCLE -> drawSquareCircleGlyph(symbol, w, tint, stroke)
            GlyphBase.SQUARE -> drawNaturalDryGlyph(symbol, w, tint, stroke)
            GlyphBase.IRON -> drawIronGlyph(symbol, w, tint, stroke)
            GlyphBase.CIRCLE -> drawCircleGlyph(symbol, w, tint, stroke, textPaint)
        }
        if (symbol.crossed) {
            drawProhibitionCross(w, prohibitionColor, strokePx * 1.15f)
        }
    }
}

private fun DrawScope.drawEmptySlotGlyph(w: Float, color: Color, stroke: Stroke) {
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.18f, w * 0.18f),
        size = Size(w * 0.64f, w * 0.64f),
        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
        style = stroke,
    )
    drawLine(color, Offset(w * 0.5f, w * 0.34f), Offset(w * 0.5f, w * 0.66f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.34f, w * 0.5f), Offset(w * 0.66f, w * 0.5f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawTubGlyph(symbol: CareSymbol, w: Float, color: Color, stroke: Stroke, textPaint: Paint) {
    val tubTop = w * 0.22f
    val tubBottom = w * 0.78f
    val path =
        Path().apply {
            moveTo(w * 0.08f, tubTop)
            lineTo(w * 0.20f, tubBottom)
            lineTo(w * 0.80f, tubBottom)
            lineTo(w * 0.92f, tubTop)
        }
    drawPath(path, color, style = stroke)
    val wave =
        Path().apply {
            moveTo(w * 0.12f, w * 0.38f)
            for (i in 1..18) {
                val t = i / 18f
                val x = w * (0.12f + 0.76f * t)
                val y = w * (0.38f + 0.025f * sin(t * 4f * PI).toFloat())
                lineTo(x, y)
            }
        }
    drawPath(wave, color, style = stroke)
    if (symbol.glyph == GlyphBase.HAND_TUB) {
        val hand =
            Path().apply {
                moveTo(w * 0.38f, w * 0.50f)
                lineTo(w * 0.38f, w * 0.65f)
                lineTo(w * 0.60f, w * 0.65f)
                lineTo(w * 0.66f, w * 0.52f)
            }
        drawPath(hand, color, style = stroke)
    } else if (!symbol.glyphText.isNullOrBlank()) {
        drawCenteredText(symbol.glyphText, w * 0.5f, w * 0.64f, w * 0.25f, color, textPaint)
    }
    repeat(symbol.bars) { idx ->
        val y = tubBottom + w * (0.09f + idx * 0.085f)
        drawLine(color, Offset(w * 0.22f, y), Offset(w * 0.78f, y), stroke.width, StrokeCap.Round)
    }
}

private fun DrawScope.drawTriangleGlyph(symbol: CareSymbol, w: Float, color: Color, stroke: Stroke) {
    val tri =
        Path().apply {
            moveTo(w * 0.50f, w * 0.14f)
            lineTo(w * 0.12f, w * 0.86f)
            lineTo(w * 0.88f, w * 0.86f)
            close()
        }
    drawPath(tri, color, style = stroke)
    if (symbol.bars >= 2) {
        drawLine(color, Offset(w * 0.37f, w * 0.77f), Offset(w * 0.52f, w * 0.44f), stroke.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.52f, w * 0.77f), Offset(w * 0.66f, w * 0.44f), stroke.width, StrokeCap.Round)
    }
}

private fun DrawScope.drawSquareCircleGlyph(symbol: CareSymbol, w: Float, color: Color, stroke: Stroke) {
    drawRect(color, topLeft = Offset(w * 0.14f, w * 0.14f), size = Size(w * 0.72f, w * 0.72f), style = stroke)
    drawCircle(color, radius = w * 0.27f, center = Offset(w * 0.5f, w * 0.5f), style = stroke)
    drawDotRow(symbol.dots, w * 0.5f, w * 0.5f, w * 0.14f, w * 0.045f, color)
}

private fun DrawScope.drawNaturalDryGlyph(symbol: CareSymbol, w: Float, color: Color, stroke: Stroke) {
    drawRect(color, topLeft = Offset(w * 0.14f, w * 0.14f), size = Size(w * 0.72f, w * 0.72f), style = stroke)
    when (symbol.id) {
        "dry_flat" ->
            drawLine(color, Offset(w * 0.28f, w * 0.5f), Offset(w * 0.72f, w * 0.5f), stroke.width, StrokeCap.Round)
        "dry_drip" -> {
            drawLine(color, Offset(w * 0.36f, w * 0.30f), Offset(w * 0.36f, w * 0.70f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.50f, w * 0.30f), Offset(w * 0.50f, w * 0.70f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.64f, w * 0.30f), Offset(w * 0.64f, w * 0.70f), stroke.width, StrokeCap.Round)
        }
        "dry_shade" ->
            drawLine(color, Offset(w * 0.14f, w * 0.42f), Offset(w * 0.42f, w * 0.14f), stroke.width, StrokeCap.Round)
        else -> {
            val arc =
                Path().apply {
                    moveTo(w * 0.16f, w * 0.22f)
                    quadraticTo(w * 0.5f, w * 0.46f, w * 0.84f, w * 0.22f)
                }
            drawPath(arc, color, style = stroke)
        }
    }
}

private fun DrawScope.drawIronGlyph(symbol: CareSymbol, w: Float, color: Color, stroke: Stroke) {
    val body =
        Path().apply {
            moveTo(w * 0.12f, w * 0.78f)
            lineTo(w * 0.88f, w * 0.78f)
            lineTo(w * 0.82f, w * 0.40f)
            lineTo(w * 0.32f, w * 0.40f)
            close()
        }
    val handle =
        Path().apply {
            moveTo(w * 0.36f, w * 0.40f)
            lineTo(w * 0.42f, w * 0.22f)
            lineTo(w * 0.78f, w * 0.22f)
            lineTo(w * 0.78f, w * 0.40f)
        }
    drawPath(body, color, style = stroke)
    drawPath(handle, color, style = stroke)
    drawDotRow(symbol.dots, w * 0.54f, w * 0.60f, w * 0.13f, w * 0.042f, color)
}

private fun DrawScope.drawCircleGlyph(symbol: CareSymbol, w: Float, color: Color, stroke: Stroke, textPaint: Paint) {
    drawCircle(color, radius = w * 0.36f, center = Offset(w * 0.5f, w * 0.5f), style = stroke)
    if (!symbol.glyphText.isNullOrBlank()) {
        drawCenteredText(symbol.glyphText, w * 0.5f, w * 0.59f, w * 0.32f, color, textPaint)
    }
}

private fun DrawScope.drawProhibitionCross(w: Float, color: Color, strokeWidth: Float) {
    drawLine(color, Offset(w * 0.12f, w * 0.12f), Offset(w * 0.88f, w * 0.88f), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(w * 0.12f, w * 0.88f), Offset(w * 0.88f, w * 0.12f), strokeWidth, StrokeCap.Round)
}

@Suppress("LongParameterList")
private fun DrawScope.drawDotRow(count: Int, cx: Float, cy: Float, spacing: Float, radius: Float, color: Color) {
    if (count <= 0) return
    val startX = cx - spacing * (count - 1) / 2f
    repeat(count) { idx ->
        drawCircle(color, radius = radius, center = Offset(startX + idx * spacing, cy))
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawCenteredText(
    text: String,
    cx: Float,
    baselineY: Float,
    textSizePx: Float,
    color: Color,
    paint: Paint,
) {
    paint.color = color.toArgb()
    paint.textSize = textSizePx
    drawContext.canvas.nativeCanvas.drawText(text, cx, baselineY, paint)
}
