package io.appfactory.loomtag.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun RinseDrumSpinner(
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val drawAngle =
        if (isSpinning) {
            val transition = rememberInfiniteTransition(label = "drumSpin")
            val angle by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 2_400, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "drumAngle",
            )
            angle
        } else {
            0f
        }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val strokePx = (w * 0.085f).coerceAtLeast(1.8f)
        val center = Offset(w / 2f, w / 2f)
        drawCircle(color = tint, radius = w * 0.42f, center = center, style = Stroke(strokePx))
        rotate(degrees = drawAngle, pivot = center) {
            drawCircle(
                color = tint.copy(alpha = 0.65f),
                radius = w * 0.25f,
                center = center,
                style = Stroke(strokePx * 0.8f),
            )
            repeat(3) { idx ->
                rotate(degrees = idx * 120f, pivot = center) {
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.5f, w * 0.25f),
                        end = Offset(w * 0.5f, w * 0.38f),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
