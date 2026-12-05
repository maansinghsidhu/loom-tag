package io.appfactory.loomtag.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.loomtag.R
import io.appfactory.loomtag.ui.theme.LoomTagTheme

/**
 * Bespoke woven garment care-label emblem drawn with Compose Canvas,
 * honoring LoomTag's Linen & Indigo Denim tactile craft.
 */
@Composable
fun LoomWovenTagHero(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WovenTagCanvas(modifier = Modifier.size(72.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WovenTagCanvas(modifier: Modifier = Modifier) {
    val semantic = LoomTagTheme.semantic
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val stitchColor = semantic.stitchThread
    val cobalt = semantic.cobalt
    val mint = semantic.safeMint
    val ironRed = semantic.ironRed
    val weaveLine = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val loopW = w * 0.34f
        val loopH = h * 0.14f
        drawRoundRect(
            color = cobalt.copy(alpha = 0.22f),
            topLeft = Offset((w - loopW) / 2f, h * 0.04f),
            size = Size(loopW, loopH + 4f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 2.dp.toPx()),
        )
        val tagTop = h * 0.16f
        val tagHeight = h * 0.80f
        drawRoundRect(
            color = surfaceColor,
            topLeft = Offset(w * 0.10f, tagTop),
            size = Size(w * 0.80f, tagHeight),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        val step = 7.dp.toPx()
        var x = w * 0.12f
        while (x < w * 0.88f) {
            drawLine(
                color = weaveLine,
                start = Offset(x, tagTop + 4f),
                end = Offset((x + 12f).coerceAtMost(w * 0.88f), tagTop + tagHeight - 4f),
                strokeWidth = 1.dp.toPx(),
            )
            x += step
        }
        drawRoundRect(
            color = stitchColor,
            topLeft = Offset(w * 0.16f, tagTop + 5.dp.toPx()),
            size = Size(w * 0.68f, tagHeight - 10.dp.toPx()),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style =
            Stroke(
                width = 1.3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
            ),
        )
        val tubPath =
            Path().apply {
                moveTo(w * 0.28f, h * 0.42f)
                lineTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.66f, h * 0.62f)
                lineTo(w * 0.72f, h * 0.42f)
            }
        drawPath(
            path = tubPath,
            color = cobalt,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            color = mint,
            start = Offset(w * 0.32f, h * 0.48f),
            end = Offset(w * 0.68f, h * 0.48f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = cobalt,
            start = Offset(w * 0.36f, h * 0.70f),
            end = Offset(w * 0.64f, h * 0.70f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(color = ironRed, radius = 2.6.dp.toPx(), center = Offset(w * 0.72f, h * 0.30f))
    }
}

/**
 * Tactile woven-label preview rendered in the Scan bench when decoding pasted or shared text
 * (instead of leaving an empty viewport or stale bitmap).
 */
@Composable
fun LoomTagTextPreviewCard(ocrText: String, modifier: Modifier = Modifier) {
    val fallbackText = stringResource(R.string.text_preview_fallback)
    val excerpt = ocrText.trim().replace(Regex("\\s+"), " ").ifBlank { fallbackText }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().heightIn(min = 136.dp),
    ) {
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 136.dp)
                .padding(12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.text_preview_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Generates clean 1- or 2-letter initials for account avatars.
 */
internal fun initialsFor(displayName: String, email: String): String {
    val source = displayName.trim().ifBlank { email.substringBefore('@') }.trim()
    val parts = source.split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        source.isNotEmpty() -> source.take(2).uppercase()
        else -> "LT"
    }
}
