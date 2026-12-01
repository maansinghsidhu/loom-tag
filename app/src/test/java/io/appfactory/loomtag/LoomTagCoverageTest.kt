package io.appfactory.loomtag

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareTextDecoder
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.FiberBlendParser
import io.appfactory.loomtag.domain.care.FiberShare
import io.appfactory.loomtag.domain.stain.CleaningAgent
import io.appfactory.loomtag.domain.stain.FabricType
import io.appfactory.loomtag.domain.stain.StainTriageEngine
import io.appfactory.loomtag.domain.stain.StainType
import io.appfactory.loomtag.domain.vision.Clahe
import io.appfactory.loomtag.domain.vision.GlyphRowDetector
import io.appfactory.loomtag.domain.vision.LumaImage
import io.appfactory.loomtag.domain.vision.SyntheticTagRasterizer
import io.appfactory.loomtag.domain.vision.VisionFusion
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.EntitlementSource
import io.appfactory.loomtag.platform.ImageBitmapUtils
import io.appfactory.loomtag.platform.LocalPreviewEntitlementRepository
import io.appfactory.loomtag.ui.screens.scan.ScanAction
import io.appfactory.loomtag.ui.screens.scan.ScanUiState
import io.appfactory.loomtag.ui.screens.scan.ScanViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.File
import java.io.FileOutputStream

class StainTriageEngineCoverageTest {
    @Test
    fun triage_woolProteinSubstitution_replacesEnzymeAndOxygenBleach() {
        val bloodOnWool = StainTriageEngine.triage(StainType.BLOOD, FabricType.WOOL)
        assertTrue(bloodOnWool.steps.any { it.agent == CleaningAgent.WOOL_SHAMPOO })
        assertFalse(bloodOnWool.steps.any { it.agent == CleaningAgent.ENZYME_DETERGENT })

        val wineOnWool = StainTriageEngine.triage(StainType.RED_WINE, FabricType.WOOL)
        assertTrue(
            wineOnWool.steps.any { step ->
                step.agent == CleaningAgent.WHITE_VINEGAR &&
                    step.detail.contains("instead of bleach", ignoreCase = true)
            },
        )
        assertFalse(wineOnWool.steps.any { it.agent == CleaningAgent.OXYGEN_BLEACH })
    }

    @Test
    fun triage_silkGrease_flagsSeeProfessionalTrue() {
        val protocol = StainTriageEngine.triage(StainType.GREASE, FabricType.SILK)
        assertTrue(protocol.seeProfessional)
    }

    @Test
    fun triage_blood_includesHotWaterNeverDoWarning() {
        val protocol = StainTriageEngine.triage(StainType.BLOOD, FabricType.COTTON)
        assertTrue(protocol.neverDo.any { it.contains("hot water", ignoreCase = true) })
    }
}

class CareTextAndFiberCoverageTest {
    @Test
    fun decode_multilingualCues_detectsGermanTumbleAndHandWash() {
        val germanNoTumble = CareTextDecoder.decode("Nicht im Trockner")
        assertEquals("tumble_no", germanNoTumble.symbols[CareCategory.TUMBLE_DRY])

        val handWash = CareTextDecoder.decode("Hand wash only")
        assertEquals("wash_hand", handWash.symbols[CareCategory.WASH])
    }

    @Test
    fun decode_machineWash30Gentle_mapsToWash30GentleSymbol() {
        val result = CareTextDecoder.decode("MACHINE WASH 30°C GENTLE")
        assertEquals(30, result.detectedTempC)
        assertEquals("wash_30_gentle", result.symbols[CareCategory.WASH])
    }

    @Test
    fun decode_doNotTumbleDry_overridesNormalTumble() {
        val result = CareTextDecoder.decode("TUMBLE DRY — DO NOT TUMBLE DRY")
        assertEquals("tumble_no", result.symbols[CareCategory.TUMBLE_DRY])
    }

    @Test
    fun decode_handWashAndDoNotWashWithTemp_doNotOverwriteWashSymbol() {
        val handWash = CareTextDecoder.decode("Hand wash 30°C")
        assertEquals(30, handWash.detectedTempC)
        assertEquals("wash_hand", handWash.symbols[CareCategory.WASH])

        val doNotWash = CareTextDecoder.decode("Do not wash 30°C")
        assertEquals("wash_no", doNotWash.symbols[CareCategory.WASH])

        val doNotMachineWash = CareTextDecoder.decode("Do not machine wash 30°C")
        assertEquals("wash_no", doNotMachineWash.symbols[CareCategory.WASH])
    }

    @Test
    fun fiberBlendParser_handlesNoisyOcrAndCapsTotalAbove100() {
        val noisy = FiberBlendParser.parse("62°/o Viscose, 38 % Linen")
        assertEquals(
            listOf(FiberShare(Fiber.VISCOSE, 62), FiberShare(Fiber.LINEN, 38)),
            noisy,
        )

        val capped = FiberBlendParser.parse("80% Cotton 50% Polyester")
        assertTrue(capped.sumOf { it.percent } <= 100)
        assertEquals(listOf(FiberShare(Fiber.COTTON, 80)), capped)
    }

    @Test
    fun decode_fahrenheitAndDoNotHandWashAndPreShrunk_handledSafely() {
        val fortyF = CareTextDecoder.decode("40°F")
        assertNull(fortyF.detectedTempC)

        val eightyFiveF = CareTextDecoder.decode("85°F")
        assertEquals(30, eightyFiveF.detectedTempC)

        val doNotHandWash = CareTextDecoder.decode("Do not hand wash")
        assertEquals("wash_no", doNotHandWash.symbols[CareCategory.WASH])

        val preShrunk = CareTextDecoder.decode("Pre-shrunk cotton")
        assertTrue(preShrunk.warnings.none { it.contains("shrink", ignoreCase = true) })
    }

    @Test
    fun fiberBlendParser_mixedPrefixAndSuffixPercentages_parsesBoth() {
        val parsed = FiberBlendParser.parse("80% Cotton, Elastane 20%")
        assertEquals(
            listOf(FiberShare(Fiber.COTTON, 80), FiberShare(Fiber.ELASTANE, 20)),
            parsed,
        )
    }
}

class VisionEdgeCasesCoverageTest {
    @Test
    fun claheAndDetector_oneByOneImage_doesNotCrashAndReturnsNoGlyphs() {
        val tiny = LumaImage(1, 1, intArrayOf(128))
        val enhanced = Clahe.apply(tiny)
        assertEquals(1, enhanced.width)
        assertEquals(1, enhanced.height)
        val detected = GlyphRowDetector.detect(enhanced)
        assertTrue(detected.glyphs.isEmpty())
    }

    @Test
    fun claheAndDetector_flatZeroContrastImage_returnsZeroGlyphs() {
        val flat = LumaImage(240, 120, IntArray(240 * 120) { 140 })
        assertEquals(0, flat.contrastSpread())
        val detected = GlyphRowDetector.detect(Clahe.apply(flat))
        assertTrue(detected.glyphs.isEmpty())
    }

    @Test
    fun detector_lightOnDarkPolarityTag_decodesCareSymbols() {
        val expectedIds = listOf("wash_40", "bleach_no", "tumble_low", "iron_medium", "dryclean_p")
        val darkOnLight =
            SyntheticTagRasterizer.render(
                expectedIds,
                SyntheticTagRasterizer.Style(inkLevel = 35, fabricLevel = 210, lightFalloff = 0),
            )
        // Invert dark-on-light (35 on 210) to light-on-dark polarity (inkLevel = 220, fabricLevel = 45, falloff = 0).
        val lightOnDark =
            LumaImage(
                darkOnLight.width,
                darkOnLight.height,
                IntArray(darkOnLight.data.size) { 255 - darkOnLight.data[it] },
            )
        val (fusion, _) = VisionFusion.analyze(lightOnDark, ocrText = "", includeFibersAndWarnings = false)
        assertEquals(SyntheticTagRasterizer.expected(expectedIds), fusion.tag.symbols)
    }

    @Test
    fun clahe_outOfRangePixels_clampsWithoutOutOfBounds() {
        val outOfRange =
            LumaImage(
                width = 16,
                height = 16,
                data = IntArray(16 * 16) { idx -> if (idx % 2 == 0) -10 else 300 },
            )
        val enhanced = Clahe.apply(outOfRange)
        assertEquals(16, enhanced.width)
        assertEquals(16, enhanced.height)
        assertTrue(enhanced.data.all { it in 0..255 })
    }
}

@RunWith(RobolectricTestRunner::class)
class EntitlementPersistenceCoverageTest {
    @Test
    fun localPreviewEntitlementRepository_proTierPersistsAcrossReRead() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writerRepo = LocalPreviewEntitlementRepository(context, backgroundScope)
        writerRepo.setPreviewTier(AppTier.PRO)

        assertEquals(AppTier.PRO, writerRepo.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, writerRepo.source.value)

        val readerRepo = LocalPreviewEntitlementRepository(context, backgroundScope)
        readerRepo.refreshEntitlements()

        assertEquals(AppTier.PRO, readerRepo.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, readerRepo.source.value)

        readerRepo.setPreviewTier(AppTier.FREE)
    }
}

@RunWith(RobolectricTestRunner::class)
class ScanPreviewModeCoverageTest {
    @Test
    fun scanUiState_photoPreviewIsNotLiveCamera_whileFrozenLiveRemainsLive() {
        val liveState = ScanUiState(useDemoBench = false, isStaticPreview = false, isCameraUnavailable = false)
        assertTrue(liveState.isLiveCameraActive(hasCameraPermission = true))
        assertFalse(liveState.isLiveCameraActive(hasCameraPermission = false))

        val frozenLiveState = liveState.copy(isFrozen = true)
        assertTrue(frozenLiveState.isLiveCameraActive(hasCameraPermission = true))

        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        try {
            val photoPreviewState = liveState.copy(isStaticPreview = true, previewBitmap = bitmap)
            assertFalse(photoPreviewState.isLiveCameraActive(hasCameraPermission = true))
        } finally {
            bitmap.recycle()
        }

        val demoBenchState = ScanUiState(useDemoBench = true, isStaticPreview = false)
        assertFalse(demoBenchState.isLiveCameraActive(hasCameraPermission = true))
    }

    @Test
    fun scanViewModel_pickedPhotoAndManualText_disableLiveCameraUntilMacroCameraResumed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val viewModel = ScanViewModel(container)
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        val tempFile = File(context.cacheDir, "picked-care-tag.png")
        try {
            val synthetic = SyntheticTagRasterizer.render(listOf("wash_40", "bleach_no"))
            val bitmap = ImageBitmapUtils.lumaToBitmap(synthetic)
            FileOutputStream(tempFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            awaitState(viewModel) { !it.currentTag.isEmpty }

            viewModel.dispatch(ScanAction.SetDemoBench(false))
            val live = awaitState(viewModel) { !it.useDemoBench && !it.isStaticPreview }
            assertTrue(live.isLiveCameraActive(hasCameraPermission = true))

            viewModel.dispatch(ScanAction.ToggleFrozen)
            val frozenLive = awaitState(viewModel) { it.isFrozen }
            assertTrue(frozenLive.isLiveCameraActive(hasCameraPermission = true))

            viewModel.analyzeSharedOrPickedImage(context, Uri.fromFile(tempFile))
            val photoState =
                awaitState(viewModel) {
                    !it.isAnalyzing && it.isStaticPreview && it.ocrEngineName != "Care Label Bench"
                }
            assertFalse(photoState.useDemoBench)
            assertFalse(photoState.isLiveCameraActive(hasCameraPermission = true))
            assertNotNull(photoState.previewBitmap)

            // Tapping "Macro Camera" switches cleanly back to live camera.
            viewModel.dispatch(ScanAction.SetDemoBench(false))
            val resumedLive = awaitState(viewModel) { !it.isStaticPreview && !it.isFrozen }
            assertTrue(resumedLive.isLiveCameraActive(hasCameraPermission = true))

            viewModel.decodeManualOrSharedText("Do not wash 30°C")
            val textState =
                awaitState(viewModel) {
                    it.isStaticPreview && it.ocrEngineName == "Care Text Decoder"
                }
            assertFalse(textState.isLiveCameraActive(hasCameraPermission = true))
            assertEquals("wash_no", textState.currentTag.symbols[CareCategory.WASH])

            viewModel.dispatch(ScanAction.SetDemoBench(false))
            val resumedAfterText = awaitState(viewModel) { !it.isStaticPreview && !it.useDemoBench }
            assertTrue(resumedAfterText.isLiveCameraActive(hasCameraPermission = true))
        } finally {
            collectorScope.cancel()
            tempFile.delete()
        }
    }

    @Test
    fun scanViewModel_decodeManualOrSharedText_clearsPreviewBitmapAndContrast() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val viewModel = ScanViewModel(container)
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            val demoState = awaitState(viewModel) { !it.currentTag.isEmpty && it.previewBitmap != null }
            assertNotNull(demoState.previewBitmap)

            viewModel.decodeManualOrSharedText("Machine wash 30°C")
            val textState =
                awaitState(viewModel) {
                    it.isStaticPreview && it.ocrEngineName == "Care Text Decoder"
                }
            assertNull(textState.previewBitmap)
            assertEquals(0, textState.contrastBefore)
            assertEquals(0, textState.contrastAfter)
        } finally {
            collectorScope.cancel()
        }
    }

    private fun awaitState(viewModel: ScanViewModel, predicate: (ScanUiState) -> Boolean): ScanUiState {
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val current = viewModel.uiState.value
            if (predicate(current)) return current
            Thread.sleep(15)
        }
        return viewModel.uiState.value.also {
            assertTrue("Timed out waiting for expected ScanUiState: $it", predicate(it))
        }
    }
}
