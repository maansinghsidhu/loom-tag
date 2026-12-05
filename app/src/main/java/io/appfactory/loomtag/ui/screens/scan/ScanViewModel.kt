package io.appfactory.loomtag.ui.screens.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.R
import io.appfactory.loomtag.data.repository.SaveGarmentResult
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.care.CareTextDecoder
import io.appfactory.loomtag.domain.care.FiberBlendParser
import io.appfactory.loomtag.domain.vision.LumaImage
import io.appfactory.loomtag.domain.vision.SlotSource
import io.appfactory.loomtag.domain.vision.SyntheticTagRasterizer
import io.appfactory.loomtag.domain.vision.VisionFusion
import io.appfactory.loomtag.domain.wardrobe.DemoCareBenchCatalog
import io.appfactory.loomtag.domain.wardrobe.DemoCareBenchPreset
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.ImageBitmapUtils
import io.appfactory.loomtag.ui.components.LocalizedText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScanUiState(
    val tier: AppTier = AppTier.FREE,
    val useDemoBench: Boolean = true,
    val isCameraUnavailable: Boolean = false,
    val isStaticPreview: Boolean = false,
    val torchEnabled: Boolean = false,
    val isFrozen: Boolean = false,
    val claheEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val useFahrenheit: Boolean = false,
    val activePresetId: String = DemoCareBenchCatalog.presets.first().id,
    val currentTag: CareTag = CareTag(),
    val sources: Map<CareCategory, SlotSource> = emptyMap(),
    val contrastBefore: Int = 0,
    val contrastAfter: Int = 0,
    val ocrEngineName: String = "Tactile Vision Bench",
    val ocrEngineNameRes: Int? = R.string.scan_engine_vision_bench,
    val ocrText: String = "",
    val previewBitmap: Bitmap? = null,
    val editingCategory: CareCategory? = null,
    val savedCount: Int = 0,
    val statusBanner: String? = null,
    val statusBannerText: LocalizedText? = null,
    val isAnalyzing: Boolean = false,
) {
    /** True only when live camera preview and controls should occupy the bench viewport. */
    fun isLiveCameraActive(hasCameraPermission: Boolean): Boolean =
        hasCameraPermission && !useDemoBench && !isCameraUnavailable && !isStaticPreview
}

sealed interface ScanAction {
    data class SelectPreset(val preset: DemoCareBenchPreset) : ScanAction

    data object ReevaluateTier : ScanAction

    data class SetDemoBench(val useBench: Boolean) : ScanAction

    data object CameraUnavailable : ScanAction

    data object ToggleTorch : ScanAction

    data object ToggleFrozen : ScanAction

    data object ToggleClahe : ScanAction

    data class EditSlot(val category: CareCategory?) : ScanAction

    data class UpdateSlotSymbol(val category: CareCategory, val symbolId: String?) : ScanAction

    data object ClearStatusBanner : ScanAction
}

class ScanViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val localState = MutableStateFlow(restoreScanState(savedStateHandle, container))
    private var activeAnalysisJob: Job? = null

    val uiState: StateFlow<ScanUiState> =
        combine(
            localState,
            container.entitlementRepository.tier,
            container.preferencesRepository.preferences,
            container.wardrobeRepository.garments,
        ) { state, tier, prefs, garments ->
            state.copy(
                tier = tier,
                hapticsEnabled = prefs.hapticsEnabled,
                claheEnabled = prefs.claheEnabled,
                useFahrenheit = prefs.useFahrenheit,
                savedCount = garments.size,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = localState.value,
        )

    init {
        val current = localState.value
        if (current.currentTag.isEmpty) {
            selectDemoPreset(DemoCareBenchCatalog.presets.first())
        } else if (current.useDemoBench && current.previewBitmap == null) {
            val preset =
                DemoCareBenchCatalog.presets.firstOrNull { it.id == current.activePresetId }
                    ?: DemoCareBenchCatalog.presets.first()
            restoreDemoPreviewBitmap(preset)
        }
    }

    fun dispatch(action: ScanAction) {
        when (action) {
            is ScanAction.SelectPreset -> selectDemoPreset(action.preset)
            ScanAction.ReevaluateTier -> reevaluateScanTier(viewModelScope, container, localState, savedStateHandle)
            is ScanAction.SetDemoBench -> setDemoBench(action.useBench)
            ScanAction.CameraUnavailable -> {
                savedStateHandle[KEY_USE_DEMO] = true
                savedStateHandle[KEY_STATIC_PREVIEW] = false
                localState.update {
                    it.copy(isCameraUnavailable = true, useDemoBench = true, isStaticPreview = false)
                }
            }
            ScanAction.ToggleTorch -> localState.update { it.copy(torchEnabled = !it.torchEnabled) }
            ScanAction.ToggleFrozen -> localState.update { it.copy(isFrozen = !it.isFrozen) }
            ScanAction.ToggleClahe ->
                toggleScanClahe(viewModelScope, container, localState) { preset -> restoreDemoPreviewBitmap(preset) }
            is ScanAction.EditSlot -> localState.update { it.copy(editingCategory = action.category) }
            is ScanAction.UpdateSlotSymbol -> updateSlotSymbol(action.category, action.symbolId)
            ScanAction.ClearStatusBanner -> localState.update { it.copy(statusBanner = null, statusBannerText = null) }
        }
    }

    private fun setDemoBench(useBench: Boolean) {
        savedStateHandle[KEY_USE_DEMO] = useBench
        savedStateHandle[KEY_STATIC_PREVIEW] = false
        localState.update {
            if (useBench) {
                it.copy(useDemoBench = true, isStaticPreview = false, isFrozen = false)
            } else {
                it.copy(
                    useDemoBench = false,
                    isCameraUnavailable = false,
                    isStaticPreview = false,
                    isFrozen = false,
                    previewBitmap = null,
                    contrastBefore = 0,
                    contrastAfter = 0,
                )
            }
        }
        if (useBench) {
            val preset =
                DemoCareBenchCatalog.presets.firstOrNull { it.id == localState.value.activePresetId }
                    ?: DemoCareBenchCatalog.presets.first()
            selectDemoPreset(preset)
        }
    }

    private fun restoreDemoPreviewBitmap(preset: DemoCareBenchPreset) {
        activeAnalysisJob?.cancel()
        activeAnalysisJob =
            viewModelScope.launch {
                val clahe = localState.value.claheEnabled
                val (before, after, bitmap) =
                    withContext(Dispatchers.Default) {
                        val frame = SyntheticTagRasterizer.render(preset.symbolIds)
                        val (fusion, enhanced) =
                            VisionFusion.analyze(
                                frame = frame,
                                ocrText = preset.simulatedOcrText,
                                includeFibersAndWarnings = false,
                                applyClahe = clahe,
                            )
                        Triple(fusion.contrastBefore, fusion.contrastAfter, ImageBitmapUtils.lumaToBitmap(enhanced))
                    }
                localState.update {
                    it.copy(
                        contrastBefore = before,
                        contrastAfter = after,
                        ocrEngineName = "Care Label Bench",
                        ocrEngineNameRes = R.string.scan_engine_care_bench,
                        previewBitmap = bitmap,
                    )
                }
            }
    }

    private fun selectDemoPreset(preset: DemoCareBenchPreset) {
        activeAnalysisJob?.cancel()
        activeAnalysisJob =
            viewModelScope.launch {
                val tier = container.entitlementRepository.tier.value
                val clahe = localState.value.claheEnabled
                val analysis =
                    withContext(Dispatchers.Default) {
                        val frame = SyntheticTagRasterizer.render(preset.symbolIds)
                        val (fusion, enhanced) =
                            VisionFusion.analyze(
                                frame = frame,
                                ocrText = preset.simulatedOcrText,
                                includeFibersAndWarnings = tier == AppTier.PRO,
                                applyClahe = clahe,
                            )
                        Triple(fusion, enhanced, ImageBitmapUtils.lumaToBitmap(enhanced))
                    }
                val fusion = analysis.first
                savedStateHandle.saveScanSnapshot(
                    fusion.tag,
                    preset.simulatedOcrText,
                    preset.id,
                    useDemo = true,
                    isStaticPreview = false,
                )
                localState.update {
                    it.copy(
                        useDemoBench = true,
                        isStaticPreview = false,
                        isFrozen = false,
                        activePresetId = preset.id,
                        currentTag = fusion.tag,
                        sources = fusion.sources,
                        contrastBefore = fusion.contrastBefore,
                        contrastAfter = fusion.contrastAfter,
                        ocrEngineName = "Care Label Bench",
                        ocrEngineNameRes = R.string.scan_engine_care_bench,
                        ocrText = preset.simulatedOcrText,
                        previewBitmap = analysis.third,
                    )
                }
            }
    }

    suspend fun analyzeCameraBitmap(bitmap: Bitmap) {
        if (!isLiveFeedState(localState.value)) return
        val luma = withContext(Dispatchers.Default) { ImageBitmapUtils.bitmapToLuma(bitmap) }
        if (luma != null && isLiveFeedState(localState.value)) {
            val ocr = container.ocrEngine.recognizeText(bitmap)
            if (isLiveFeedState(localState.value)) {
                applyVisionFrame(luma, ocr.text, ocr.engineName, isStaticPreview = false)
            }
        }
    }

    fun analyzeSharedOrPickedImage(context: Context, uri: Uri) {
        activeAnalysisJob?.cancel()
        val priorUseDemo = localState.value.useDemoBench
        val priorStatic = localState.value.isStaticPreview
        activeAnalysisJob =
            viewModelScope.launch {
                localState.update { it.copy(isAnalyzing = true) }
                var bitmap: Bitmap? = null
                try {
                    bitmap = ImageBitmapUtils.decodeUprightBitmapFromUri(context, uri)
                    if (bitmap == null) {
                        localState.update {
                            it.copy(
                                useDemoBench = priorUseDemo,
                                isStaticPreview = priorStatic,
                                statusBanner = "Could not decode selected care-tag image.",
                                statusBannerText = LocalizedText(R.string.scan_err_decode_image),
                            )
                        }
                    } else {
                        val luma = withContext(Dispatchers.Default) { ImageBitmapUtils.bitmapToLuma(bitmap) }
                        val ocr = container.ocrEngine.recognizeText(bitmap)
                        if (luma != null) {
                            applyVisionFrame(luma, ocr.text, ocr.engineName, isStaticPreview = true)
                            localState.update { it.copy(useDemoBench = false, isFrozen = true, isStaticPreview = true) }
                        } else {
                            localState.update {
                                it.copy(
                                    useDemoBench = priorUseDemo,
                                    isStaticPreview = priorStatic,
                                    statusBanner = "Could not read pixels from selected image.",
                                    statusBannerText = LocalizedText(R.string.scan_err_read_pixels),
                                )
                            }
                        }
                    }
                } catch (_: OutOfMemoryError) {
                    localState.update {
                        it.copy(
                            useDemoBench = priorUseDemo,
                            isStaticPreview = priorStatic,
                            statusBanner = "Image too large to analyze.",
                            statusBannerText = LocalizedText(R.string.scan_err_image_too_large),
                        )
                    }
                } catch (_: RuntimeException) {
                    localState.update {
                        it.copy(
                            useDemoBench = priorUseDemo,
                            isStaticPreview = priorStatic,
                            statusBanner = "Unable to analyze selected image.",
                            statusBannerText = LocalizedText(R.string.scan_err_analyze_image),
                        )
                    }
                } finally {
                    if (bitmap != null && !bitmap.isRecycled) bitmap.recycle()
                    localState.update { it.copy(isAnalyzing = false) }
                }
            }
    }

    fun decodeManualOrSharedText(rawText: String) {
        if (rawText.isBlank()) return
        val bounded = rawText.trim().take(MAX_MANUAL_TEXT_CHARS)
        activeAnalysisJob?.cancel()
        activeAnalysisJob =
            viewModelScope.launch {
                val tier = container.entitlementRepository.tier.value
                val (tag, sources) =
                    withContext(Dispatchers.Default) {
                        val decoded = CareTextDecoder.decode(bounded)
                        val fibers = if (tier == AppTier.PRO) FiberBlendParser.parse(bounded) else emptyList()
                        val warnings = if (tier == AppTier.PRO) decoded.warnings else emptyList()
                        val slotSources = decoded.symbols.keys.associateWith { SlotSource.TEXT }
                        CareTag(symbols = decoded.symbols, fibers = fibers, warnings = warnings) to slotSources
                    }
                savedStateHandle.saveScanSnapshot(
                    tag,
                    bounded,
                    localState.value.activePresetId,
                    useDemo = false,
                    isStaticPreview = true,
                )
                localState.update {
                    it.copy(
                        useDemoBench = false,
                        isStaticPreview = true,
                        isFrozen = false,
                        previewBitmap = null,
                        contrastBefore = 0,
                        contrastAfter = 0,
                        currentTag = tag,
                        sources = sources,
                        ocrText = bounded,
                        ocrEngineName = "Care Text Decoder",
                        ocrEngineNameRes = R.string.scan_engine_text_decoder,
                        statusBanner = "Decoded ${tag.decodedCount} care cue(s) from text.",
                        statusBannerText = LocalizedText(R.string.scan_banner_decoded_cues, listOf(tag.decodedCount)),
                    )
                }
            }
    }

    private suspend fun applyVisionFrame(
        luma: LumaImage,
        ocrText: String,
        engineName: String,
        isStaticPreview: Boolean,
    ) {
        val tier = container.entitlementRepository.tier.value
        val clahe = localState.value.claheEnabled
        val (fusion, preview) =
            withContext(Dispatchers.Default) {
                val (res, enhanced) =
                    VisionFusion.analyze(
                        frame = luma,
                        ocrText = ocrText,
                        includeFibersAndWarnings = tier == AppTier.PRO,
                        applyClahe = clahe,
                    )
                val previewBmp = if (isStaticPreview) ImageBitmapUtils.lumaToBitmap(enhanced) else null
                res to previewBmp
            }
        savedStateHandle.saveScanSnapshot(
            fusion.tag,
            ocrText,
            localState.value.activePresetId,
            useDemo = false,
            isStaticPreview = isStaticPreview,
        )
        localState.update {
            it.copy(
                useDemoBench = false,
                isStaticPreview = isStaticPreview,
                currentTag = fusion.tag,
                sources = fusion.sources,
                contrastBefore = fusion.contrastBefore,
                contrastAfter = fusion.contrastAfter,
                ocrEngineName = engineName,
                ocrEngineNameRes = null,
                ocrText = ocrText,
                previewBitmap = preview,
            )
        }
    }

    private fun updateSlotSymbol(category: CareCategory, symbolId: String?) {
        localState.update { state ->
            val updatedTag = state.currentTag.withSymbol(category, symbolId)
            val updatedSources =
                if (symbolId == null) {
                    state.sources - category
                } else {
                    state.sources + (category to SlotSource.MANUAL)
                }
            savedStateHandle.saveScanSnapshot(
                updatedTag,
                state.ocrText,
                state.activePresetId,
                state.useDemoBench,
                state.isStaticPreview,
            )
            state.copy(currentTag = updatedTag, sources = updatedSources, editingCategory = null)
        }
    }

    fun saveCurrentTagToWardrobe(name: String, categoryLabel: String, cycleTag: WashCycleTag, pinDelicate: Boolean) {
        val cleanName = name.trim().take(MAX_NAME_LEN)
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val tier = container.entitlementRepository.tier.value
            val card =
                GarmentCard(
                    name = cleanName,
                    categoryLabel = categoryLabel.trim().take(MAX_NAME_LEN).ifBlank { "Garment" },
                    cycleTag = cycleTag,
                    tag = localState.value.currentTag,
                    isPinnedDelicate = pinDelicate,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            val result = container.wardrobeRepository.save(card, tier)
            val (msg, msgText) =
                when (result) {
                    is SaveGarmentResult.Saved ->
                        "Saved \"$cleanName\" to Digital Wardrobe." to
                            LocalizedText(R.string.scan_banner_saved_card, listOf(cleanName))
                    SaveGarmentResult.FreeLimitReached ->
                        "Free wardrobe limit (15 cards) reached. Upgrade to Pro in Settings for unlimited cards." to
                            LocalizedText(R.string.scan_banner_free_limit)
                }
            localState.update { it.copy(statusBanner = msg, statusBannerText = msgText) }
        }
    }

    companion object {
        internal const val KEY_SYMBOLS = "scan_symbols"
        internal const val KEY_OCR_TEXT = "scan_ocr_text"
        internal const val KEY_PRESET_ID = "scan_preset_id"
        internal const val KEY_USE_DEMO = "scan_use_demo"
        internal const val KEY_STATIC_PREVIEW = "scan_static_preview"
        internal const val MAX_MANUAL_TEXT_CHARS = 8_000
        private const val MAX_NAME_LEN = 120

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                ScanViewModel(container, extras.createSavedStateHandle()) as T
        }
    }
}

private fun isLiveFeedState(state: ScanUiState): Boolean =
    !state.useDemoBench && !state.isStaticPreview && !state.isFrozen

private fun reevaluateScanTier(
    scope: kotlinx.coroutines.CoroutineScope,
    container: AppContainer,
    localState: MutableStateFlow<ScanUiState>,
    savedStateHandle: SavedStateHandle,
) {
    val current = localState.value
    val tier = container.entitlementRepository.tier.value
    if (current.ocrText.isBlank()) return
    scope.launch {
        val (fibers, warnings) =
            withContext(Dispatchers.Default) {
                val decoded = CareTextDecoder.decode(current.ocrText)
                val parsedFibers = if (tier == AppTier.PRO) FiberBlendParser.parse(current.ocrText) else emptyList()
                val parsedWarnings = if (tier == AppTier.PRO) decoded.warnings else emptyList()
                parsedFibers to parsedWarnings
            }
        localState.update { state ->
            val nextTag = state.currentTag.copy(fibers = fibers, warnings = warnings)
            savedStateHandle.saveScanSnapshot(
                nextTag,
                state.ocrText,
                state.activePresetId,
                state.useDemoBench,
                state.isStaticPreview,
            )
            state.copy(currentTag = nextTag)
        }
    }
}

private fun toggleScanClahe(
    scope: kotlinx.coroutines.CoroutineScope,
    container: AppContainer,
    localState: MutableStateFlow<ScanUiState>,
    onRestoreDemo: (DemoCareBenchPreset) -> Unit,
) {
    scope.launch {
        val next = !localState.value.claheEnabled
        container.preferencesRepository.setClaheEnabled(next)
        localState.update { it.copy(claheEnabled = next) }
        if (localState.value.useDemoBench) {
            val preset =
                DemoCareBenchCatalog.presets.firstOrNull { it.id == localState.value.activePresetId }
                    ?: DemoCareBenchCatalog.presets.first()
            onRestoreDemo(preset)
        }
    }
}

private fun restoreScanState(savedStateHandle: SavedStateHandle, container: AppContainer): ScanUiState {
    val rawSymbols = savedStateHandle.get<String>(ScanViewModel.KEY_SYMBOLS)
    val restoredSymbols = CareTag.decodeSymbols(rawSymbols)
    val restoredOcr = savedStateHandle.get<String>(ScanViewModel.KEY_OCR_TEXT).orEmpty()
    val presetId = savedStateHandle.get<String>(ScanViewModel.KEY_PRESET_ID)
        ?: DemoCareBenchCatalog.presets.first().id
    val useDemo = savedStateHandle.get<Boolean>(ScanViewModel.KEY_USE_DEMO) ?: true
    val isStaticPreview = savedStateHandle.get<Boolean>(ScanViewModel.KEY_STATIC_PREVIEW) ?: false
    return if (restoredSymbols.isEmpty() && restoredOcr.isBlank()) {
        ScanUiState(activePresetId = presetId, useDemoBench = useDemo, isStaticPreview = isStaticPreview)
    } else {
        val tier = container.entitlementRepository.tier.value
        val decoded = CareTextDecoder.decode(restoredOcr)
        val fibers = if (tier == AppTier.PRO) FiberBlendParser.parse(restoredOcr) else emptyList()
        val warnings = if (tier == AppTier.PRO) decoded.warnings else emptyList()
        val engineName = if (isStaticPreview) "Care Text Decoder" else "Tactile Vision Bench"
        val engineRes = if (isStaticPreview) R.string.scan_engine_text_decoder else R.string.scan_engine_vision_bench
        val restoredSources =
            restoredSymbols.keys.associateWith {
                if (isStaticPreview) SlotSource.TEXT else SlotSource.MANUAL
            }
        ScanUiState(
            useDemoBench = useDemo,
            isStaticPreview = isStaticPreview,
            activePresetId = presetId,
            currentTag = CareTag(symbols = restoredSymbols, fibers = fibers, warnings = warnings),
            sources = restoredSources,
            ocrEngineName = engineName,
            ocrEngineNameRes = engineRes,
            ocrText = restoredOcr,
        )
    }
}

private fun SavedStateHandle.saveScanSnapshot(
    tag: CareTag,
    ocrText: String,
    presetId: String,
    useDemo: Boolean,
    isStaticPreview: Boolean,
) {
    this[ScanViewModel.KEY_SYMBOLS] = tag.encodeSymbols()
    this[ScanViewModel.KEY_OCR_TEXT] = ocrText.take(ScanViewModel.MAX_MANUAL_TEXT_CHARS)
    this[ScanViewModel.KEY_PRESET_ID] = presetId
    this[ScanViewModel.KEY_USE_DEMO] = useDemo
    this[ScanViewModel.KEY_STATIC_PREVIEW] = isStaticPreview
}
