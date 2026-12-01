package io.appfactory.loomtag

import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.vision.Clahe
import io.appfactory.loomtag.domain.vision.GlyphRowDetector
import io.appfactory.loomtag.domain.vision.SyntheticTagRasterizer
import io.appfactory.loomtag.domain.vision.VisionFusion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisionPipelineTest {
    private fun assertDecodes(ids: List<String>) {
        val frame = SyntheticTagRasterizer.render(ids)
        val (result, _) = VisionFusion.analyze(frame, ocrText = "", includeFibersAndWarnings = false)
        val glyphs = GlyphRowDetector.detect(Clahe.apply(frame)).glyphs
        assertEquals(
            "glyphs=$glyphs",
            SyntheticTagRasterizer.expected(ids),
            result.tag.symbols,
        )
    }

    @Test
    fun cottonTee_fiveSymbols_decodeInIsoOrder() =
        assertDecodes(listOf("wash_40", "bleach_no", "tumble_low", "iron_medium", "dryclean_p"))

    @Test
    fun woolSweater_crossedSymbols_decode() =
        assertDecodes(listOf("wash_30_delicate", "bleach_no", "tumble_no", "iron_low", "dryclean_f".replace("f", "p")))

    @Test
    fun linenShirt_naturalDryFlat_decodes() =
        assertDecodes(listOf("wash_60", "bleach_oxygen", "dry_flat", "iron_high", "dryclean_no"))

    @Test
    fun sixSymbolTag_bothDrySlots_decode() =
        assertDecodes(listOf("wash_30_gentle", "bleach_no", "tumble_no", "dry_line", "iron_low", "dryclean_p"))

    @Test
    fun clahe_increasesContrastOnFadedTag() {
        val frame = SyntheticTagRasterizer.render(listOf("wash_40", "bleach_no"))
        assertTrue(Clahe.apply(frame).contrastSpread() > frame.contrastSpread())
    }

    @Test
    fun textProhibitionOverridesGlyph() {
        val frame =
            SyntheticTagRasterizer.render(
                listOf("wash_40", "bleach_any", "tumble_high", "iron_high", "dryclean_p"),
            )
        val (result, _) =
            VisionFusion.analyze(
                frame = frame,
                ocrText = "DO NOT TUMBLE DRY 62% Viscose, 38% Linen",
                includeFibersAndWarnings = true,
            )
        assertEquals("tumble_no", result.tag.symbols[CareCategory.TUMBLE_DRY])
        assertEquals(2, result.tag.fibers.size)
    }
}
