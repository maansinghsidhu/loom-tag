package io.appfactory.loomtag.domain.vision

import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareSymbolCatalog
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.care.CareTextDecoder
import io.appfactory.loomtag.domain.care.FiberBlendParser

/** How a slot value was obtained — shown as a tiny provenance badge on each stitched tile. */
enum class SlotSource { GLYPH, TEXT, FUSED, MANUAL }

data class FusionResult(
    val tag: CareTag,
    val sources: Map<CareCategory, SlotSource>,
    val glyphCount: Int,
    val ocrText: String,
    val contrastBefore: Int,
    val contrastAfter: Int,
    val usedFiberAndWarningFusion: Boolean,
)

/**
 * Fuses classical glyph detection with OCR text cues.
 * - FREE: symbols only (glyph row + temperature/prohibition text hints).
 * - PRO: adds fibre-blend percentages and special text warnings in the same pass ("Multi-Tag Vision Fusion").
 * Explicit text prohibitions ("DO NOT TUMBLE DRY") always override a glyph guess — safer for the garment.
 */
object VisionFusion {
    fun fuse(
        glyphs: GlyphRowResult,
        ocrText: String,
        includeFibersAndWarnings: Boolean,
        contrastBefore: Int = 0,
        contrastAfter: Int = 0,
    ): FusionResult {
        val text = CareTextDecoder.decode(ocrText)
        val symbols = linkedMapOf<CareCategory, String>()
        val sources = linkedMapOf<CareCategory, SlotSource>()
        glyphs.slots.forEach { slot ->
            symbols[slot.category] = slot.symbolId
            sources[slot.category] = SlotSource.GLYPH
        }
        text.symbols.forEach { (category, textId) ->
            val glyphId = symbols[category]
            val textSymbol = CareSymbolCatalog.byId(textId)
            when {
                glyphId == null -> {
                    symbols[category] = textId
                    sources[category] = SlotSource.TEXT
                }
                glyphId == textId -> sources[category] = SlotSource.FUSED
                textSymbol?.crossed == true -> {
                    symbols[category] = textId
                    sources[category] = SlotSource.TEXT
                }
                category == CareCategory.WASH && text.detectedTempC != null -> {
                    // Glyph found the tub & agitation bars, OCR read the printed temperature numeral.
                    val glyphSymbol = CareSymbolCatalog.byId(glyphId)
                    val agitation = glyphSymbol?.agitation
                    val refined = agitation?.let { CareSymbolCatalog.washFor(text.detectedTempC, it) }
                    if (refined != null && glyphSymbol.crossed.not()) {
                        symbols[category] = refined.id
                        sources[category] = SlotSource.FUSED
                    }
                }
            }
        }
        val tag =
            CareTag(
                symbols = symbols,
                fibers = if (includeFibersAndWarnings) FiberBlendParser.parse(ocrText) else emptyList(),
                warnings = if (includeFibersAndWarnings) text.warnings else emptyList(),
            )
        return FusionResult(
            tag = tag,
            sources = sources,
            glyphCount = glyphs.glyphs.size,
            ocrText = ocrText,
            contrastBefore = contrastBefore,
            contrastAfter = contrastAfter,
            usedFiberAndWarningFusion = includeFibersAndWarnings,
        )
    }

    /** Full on-device pipeline over a luminance frame: downscale -> CLAHE -> glyph row -> fusion with OCR text. */
    fun analyze(
        frame: LumaImage,
        ocrText: String,
        includeFibersAndWarnings: Boolean,
        applyClahe: Boolean = true,
    ): Pair<FusionResult, LumaImage> {
        val working = frame.downscaled(MAX_ENHANCE_EDGE)
        val before = working.contrastSpread()
        val enhanced = if (applyClahe) Clahe.apply(working) else working
        val glyphs = GlyphRowDetector.detect(enhanced)
        val result =
            fuse(
                glyphs = glyphs,
                ocrText = ocrText,
                includeFibersAndWarnings = includeFibersAndWarnings,
                contrastBefore = before,
                contrastAfter = enhanced.contrastSpread(),
            )
        return result to enhanced
    }

    private const val MAX_ENHANCE_EDGE = 960
}
