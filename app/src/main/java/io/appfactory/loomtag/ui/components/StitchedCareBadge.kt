package io.appfactory.loomtag.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareSeverity
import io.appfactory.loomtag.domain.care.CareSymbol
import io.appfactory.loomtag.domain.vision.SlotSource
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularMetricStyle
import kotlinx.coroutines.delay

@Composable
fun StitchedCareBadge(
    category: CareCategory,
    symbol: CareSymbol?,
    source: SlotSource?,
    revealOrder: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by remember(symbol?.id) { mutableStateOf(false) }
    LaunchedEffect(symbol?.id) {
        delay(revealOrder * 45L)
        revealed = true
    }
    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "stitchScale",
    )
    val semantics = LoomTagTheme.semantic
    val (bgColor, accentColor, labelColor) = resolveBadgeColors(symbol, semantics)
    val stitchColor =
        if (symbol == null) {
            semantics.stitchThread.copy(alpha = 0.65f)
        } else {
            accentColor.copy(alpha = 0.42f)
        }
    val a11yText =
        if (symbol != null) {
            "${symbol.accessibilityLabel}. Tap to adjust."
        } else {
            "${category.label}: Not set. Tap to choose."
        }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = a11yText },
    ) {
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val inset = 5.dp.toPx()
                    val radius = 10.dp.toPx()
                    drawRoundRect(
                        color = stitchColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(radius, radius),
                        style =
                        Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                        ),
                    )
                }
                .padding(12.dp),
        ) {
            BadgeTileContent(
                category = category,
                symbol = symbol,
                source = source,
                glyphColor = accentColor,
                labelColor = labelColor,
            )
        }
    }
}

@Composable
private fun BadgeTileContent(
    category: CareCategory,
    symbol: CareSymbol?,
    source: SlotSource?,
    glyphColor: Color,
    labelColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (source != null && symbol != null) {
                Text(
                    text = source.name,
                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CareSymbolGlyph(
                symbol = symbol,
                size = 42.dp,
                tint = if (symbol != null) glyphColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = symbol?.title ?: "Tap to assign",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (symbol != null) {
                    Text(
                        text = symbol.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveBadgeColors(
    symbol: CareSymbol?,
    semantic: io.appfactory.loomtag.ui.theme.LoomSemanticColors,
): Triple<Color, Color, Color> = when (symbol?.severity) {
    CareSeverity.PROHIBITED ->
        Triple(semantic.ironRedContainer.copy(alpha = 0.72f), semantic.ironRed, semantic.onIronRedContainer)
    CareSeverity.RELAXED ->
        Triple(semantic.safeMintContainer.copy(alpha = 0.72f), semantic.safeMint, semantic.onSafeMintContainer)
    CareSeverity.CAUTION ->
        Triple(MaterialTheme.colorScheme.surfaceContainer, semantic.cobalt, semantic.cobalt)
    null ->
        Triple(
            MaterialTheme.colorScheme.surfaceContainerLowest,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
}
