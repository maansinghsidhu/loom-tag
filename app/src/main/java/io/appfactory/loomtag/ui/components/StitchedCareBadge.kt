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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.loomtag.R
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
    val palette = resolveBadgePalette(symbol, semantics)
    val stitchColor =
        if (symbol == null) {
            semantics.stitchThread
        } else {
            palette.accent.copy(alpha = 0.48f)
        }
    val categoryLabel = stringResource(category.labelRes)
    val a11yText = badgeA11yDescription(categoryLabel, symbol)

    Surface(
        color = palette.background,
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
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.badge_adjust_cd, categoryLabel),
                onClick = onClick,
            )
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
                .padding(10.dp),
        ) {
            BadgeTileContent(
                category = category,
                symbol = symbol,
                source = source,
                palette = palette,
            )
        }
    }
}

@Composable
private fun badgeA11yDescription(categoryLabel: String, symbol: CareSymbol?): String = if (symbol != null) {
    stringResource(
        R.string.badge_a11y_assigned,
        categoryLabel,
        symbol.localizedAccessibilityLabel(),
        symbol.localizedDescription(),
    )
} else {
    stringResource(R.string.badge_a11y_unassigned, categoryLabel)
}

private data class BadgePalette(
    val background: Color,
    val accent: Color,
    val categoryText: Color,
    val titleText: Color,
    val bodyText: Color,
)

@Composable
private fun BadgeTileContent(category: CareCategory, symbol: CareSymbol?, source: SlotSource?, palette: BadgePalette) {
    val isLargeFont = LocalDensity.current.fontScale >= 1.3f
    val maxTitleLines = if (isLargeFont) 4 else 3
    val maxBodyLines = if (isLargeFont) 5 else 3
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(category.labelRes).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.categoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (source != null && symbol != null) {
                Text(
                    text = source.displayTag(),
                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    color = palette.bodyText,
                    maxLines = 1,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CareSymbolGlyph(
                symbol = symbol,
                size = 34.dp,
                tint = if (symbol != null) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = symbol?.localizedTitle() ?: stringResource(R.string.badge_tap_to_assign),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    color = palette.titleText,
                    maxLines = maxTitleLines,
                    overflow = TextOverflow.Ellipsis,
                )
                if (symbol != null) {
                    Text(
                        text = symbol.localizedDescription(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.bodyText,
                        maxLines = maxBodyLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SlotSource.displayTag(): String = stringResource(
    when (this) {
        SlotSource.GLYPH -> R.string.slot_source_glyph
        SlotSource.TEXT -> R.string.slot_source_text
        SlotSource.FUSED -> R.string.slot_source_fused
        SlotSource.MANUAL -> R.string.slot_source_manual
    },
)

@Composable
private fun resolveBadgePalette(
    symbol: CareSymbol?,
    semantic: io.appfactory.loomtag.ui.theme.LoomSemanticColors,
): BadgePalette = when (symbol?.severity) {
    CareSeverity.PROHIBITED ->
        BadgePalette(
            background = semantic.ironRedContainer.copy(alpha = 0.78f),
            accent = semantic.ironRed,
            categoryText = semantic.onIronRedContainer,
            titleText = semantic.onIronRedContainer,
            bodyText = semantic.onIronRedContainer.copy(alpha = 0.84f),
        )
    CareSeverity.RELAXED ->
        BadgePalette(
            background = semantic.safeMintContainer.copy(alpha = 0.78f),
            accent = semantic.safeMint,
            categoryText = semantic.onSafeMintContainer,
            titleText = semantic.onSafeMintContainer,
            bodyText = semantic.onSafeMintContainer.copy(alpha = 0.84f),
        )
    CareSeverity.CAUTION ->
        BadgePalette(
            background = MaterialTheme.colorScheme.surfaceContainer,
            accent = semantic.cobalt,
            categoryText = semantic.cobalt,
            titleText = MaterialTheme.colorScheme.onSurface,
            bodyText = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    null ->
        BadgePalette(
            background = MaterialTheme.colorScheme.surfaceContainerLowest,
            accent = MaterialTheme.colorScheme.onSurfaceVariant,
            categoryText = MaterialTheme.colorScheme.onSurfaceVariant,
            titleText = MaterialTheme.colorScheme.onSurface,
            bodyText = MaterialTheme.colorScheme.onSurfaceVariant,
        )
}
