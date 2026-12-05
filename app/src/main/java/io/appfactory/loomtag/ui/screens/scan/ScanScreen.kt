package io.appfactory.loomtag.ui.screens.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.wardrobe.DemoCareBenchCatalog
import io.appfactory.loomtag.domain.wardrobe.DemoCareBenchPreset
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.ui.components.LoomCameraPreview
import io.appfactory.loomtag.ui.components.LoomTagTextPreviewCard
import io.appfactory.loomtag.ui.components.ProPreviewBanner
import io.appfactory.loomtag.ui.components.StitchedCareBadge
import io.appfactory.loomtag.ui.components.TumblerCorrectionSheet
import io.appfactory.loomtag.ui.components.WovenTwillHeader
import io.appfactory.loomtag.ui.components.localizedCareWarning
import io.appfactory.loomtag.ui.components.localizedDisplay
import io.appfactory.loomtag.ui.components.localizedTitle
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularBodyStyle
import kotlinx.coroutines.delay

@Composable
fun ScanScreen(viewModel: ScanViewModel, onOpenPlans: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasCameraPerm =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var showPasteDialog by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPerm = granted
            if (granted) viewModel.dispatch(ScanAction.SetDemoBench(false))
        }
    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.analyzeSharedOrPickedImage(context, uri)
        }

    LaunchedEffect(state.tier) {
        viewModel.dispatch(ScanAction.ReevaluateTier)
    }
    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(3_200)
            viewModel.dispatch(ScanAction.ClearStatusBanner)
        }
    }

    ScanScreenContent(
        state = state,
        hasCameraPerm = hasCameraPerm,
        onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        onPickPhoto = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onOpenPaste = { showPasteDialog = true },
        onOpenSave = { showSaveDialog = true },
        onOpenPlans = onOpenPlans,
        viewModel = viewModel,
        modifier = modifier,
    )

    ScanScreenDialogs(
        state = state,
        showPasteDialog = showPasteDialog,
        showSaveDialog = showSaveDialog,
        onDismissPaste = { showPasteDialog = false },
        onDismissSave = { showSaveDialog = false },
        viewModel = viewModel,
    )
}

@Composable
private fun ScanScreenContent(
    state: ScanUiState,
    hasCameraPerm: Boolean,
    onRequestCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenPaste: () -> Unit,
    onOpenSave: () -> Unit,
    onOpenPlans: () -> Unit,
    viewModel: ScanViewModel,
    modifier: Modifier = Modifier,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().imePadding().testTag("scan_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 12.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val engineLabel = state.ocrEngineNameRes?.let { stringResource(it) } ?: state.ocrEngineName
                WovenTwillHeader(
                    title = stringResource(R.string.scan_header_title),
                    subtitle = stringResource(R.string.scan_header_subtitle_format, engineLabel),
                    trailing = {
                        IconButton(onClick = onOpenSave) {
                            Icon(
                                Icons.Outlined.BookmarkAdd,
                                contentDescription = stringResource(R.string.scan_cd_save_card),
                            )
                        }
                    },
                )
            }
            item {
                ScannerBenchCard(
                    state = state,
                    hasCameraPermission = hasCameraPerm,
                    onRequestCamera = onRequestCamera,
                    onSwitchToDemoBench = { viewModel.dispatch(ScanAction.SetDemoBench(true)) },
                    onSwitchToLiveCamera = { viewModel.dispatch(ScanAction.SetDemoBench(false)) },
                    onPickPhoto = onPickPhoto,
                    onOpenPaste = onOpenPaste,
                    viewModel = viewModel,
                )
            }
            if (state.useDemoBench) {
                item {
                    DemoPresetRow(
                        activePresetId = state.activePresetId,
                        onSelectPreset = { viewModel.dispatch(ScanAction.SelectPreset(it)) },
                    )
                }
            }
            item { SafetyVerdictBanner(state.currentTag) }
            item {
                DecodedSlotGrid(
                    state = state,
                    onTapSlot = { viewModel.dispatch(ScanAction.EditSlot(it)) },
                )
            }
            item { FiberAndWarningsSection(state = state, onOpenPlans = onOpenPlans) }
            item { SaveToWardrobeButton(savedCount = state.savedCount, onClick = onOpenSave) }
        }
        val resolvedBanner = state.statusBannerText?.resolve() ?: state.statusBanner
        resolvedBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = MaterialTheme.shapes.small,
                modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .padding(16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(banner, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun SaveToWardrobeButton(savedCount: Int, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.scan_btn_save_wardrobe, savedCount), style = TabularBodyStyle)
    }
}

@Composable
private fun ScanScreenDialogs(
    state: ScanUiState,
    showPasteDialog: Boolean,
    showSaveDialog: Boolean,
    onDismissPaste: () -> Unit,
    onDismissSave: () -> Unit,
    viewModel: ScanViewModel,
) {
    state.editingCategory?.let { category ->
        TumblerCorrectionSheet(
            category = category,
            currentSymbolId = state.currentTag.symbols[category],
            hapticsEnabled = state.hapticsEnabled,
            onConfirm = { symbolId -> viewModel.dispatch(ScanAction.UpdateSlotSymbol(category, symbolId)) },
            onDismiss = { viewModel.dispatch(ScanAction.EditSlot(null)) },
        )
    }
    if (showPasteDialog) {
        PasteCareTextDialog(
            initialText = state.ocrText,
            onDismiss = onDismissPaste,
            onDecode = {
                onDismissPaste()
                viewModel.decodeManualOrSharedText(it)
            },
        )
    }
    if (showSaveDialog) {
        SaveGarmentDialog(
            onDismiss = onDismissSave,
            onSave = { name, category, cycleTag, pin ->
                onDismissSave()
                viewModel.saveCurrentTagToWardrobe(name, category, cycleTag, pin)
            },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun ScannerBenchCard(
    state: ScanUiState,
    hasCameraPermission: Boolean,
    onRequestCamera: () -> Unit,
    onSwitchToDemoBench: () -> Unit,
    onSwitchToLiveCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenPaste: () -> Unit,
    viewModel: ScanViewModel,
) {
    val showLive = state.isLiveCameraActive(hasCameraPermission)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScannerPreviewBox(
                state = state,
                showLive = showLive,
                onFrameBitmap = viewModel::analyzeCameraBitmap,
                onCameraUnavailable = { viewModel.dispatch(ScanAction.CameraUnavailable) },
            )
            ScannerTelemetryRow(
                state = state,
                showLive = showLive,
                onToggleClahe = { viewModel.dispatch(ScanAction.ToggleClahe) },
                onToggleTorch = { viewModel.dispatch(ScanAction.ToggleTorch) },
                onToggleFrozen = { viewModel.dispatch(ScanAction.ToggleFrozen) },
            )
            ScannerActionRow(
                showLive = showLive,
                hasCameraPermission = hasCameraPermission,
                onRequestCamera = onRequestCamera,
                onSwitchToDemoBench = onSwitchToDemoBench,
                onSwitchToLiveCamera = onSwitchToLiveCamera,
                onPickPhoto = onPickPhoto,
                onOpenPaste = onOpenPaste,
            )
        }
    }
}

@Composable
private fun ScannerPreviewBox(
    state: ScanUiState,
    showLive: Boolean,
    onFrameBitmap: suspend (android.graphics.Bitmap) -> Unit,
    onCameraUnavailable: () -> Unit,
) {
    Box(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 136.dp)
            .clip(RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            showLive -> {
                val viewfinderDesc = stringResource(R.string.scan_cd_live_viewfinder)
                LoomCameraPreview(
                    torchEnabled = state.torchEnabled,
                    isFrozen = state.isFrozen,
                    onFrameBitmap = onFrameBitmap,
                    onCameraUnavailable = onCameraUnavailable,
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .semantics { contentDescription = viewfinderDesc },
                )
            }
            state.previewBitmap != null ->
                Image(
                    bitmap = state.previewBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.scan_cd_label_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(136.dp),
                )
            else -> LoomTagTextPreviewCard(ocrText = state.ocrText)
        }
        if (state.isAnalyzing) {
            LinearProgressIndicator(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth())
        }
    }
}

@Composable
private fun ScannerTelemetryRow(
    state: ScanUiState,
    showLive: Boolean,
    onToggleClahe: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleFrozen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val clarityText =
            if (state.contrastAfter > 0 || state.contrastBefore > 0) {
                stringResource(R.string.scan_clarity_format, state.contrastBefore, state.contrastAfter)
            } else {
                stringResource(R.string.scan_text_decoder_active)
            }
        Text(
            text = clarityText,
            style = TabularBodyStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconToggleButton(checked = state.claheEnabled, onCheckedChange = { onToggleClahe() }) {
                Icon(
                    Icons.Outlined.Contrast,
                    contentDescription =
                    stringResource(
                        if (state.claheEnabled) R.string.scan_cd_clahe_on else R.string.scan_cd_clahe_off,
                    ),
                    tint =
                    if (state.claheEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (showLive) {
                IconToggleButton(checked = state.torchEnabled, onCheckedChange = { onToggleTorch() }) {
                    Icon(
                        if (state.torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                        contentDescription =
                        stringResource(
                            if (state.torchEnabled) R.string.scan_cd_torch_on else R.string.scan_cd_torch_off,
                        ),
                    )
                }
                IconButton(onClick = onToggleFrozen) {
                    Icon(
                        if (state.isFrozen) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription =
                        stringResource(
                            if (state.isFrozen) R.string.scan_cd_resume_scan else R.string.scan_cd_freeze_frame,
                        ),
                    )
                }
            }
        }
    }
}

@Suppress("LongParameterList")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScannerActionRow(
    showLive: Boolean,
    hasCameraPermission: Boolean,
    onRequestCamera: () -> Unit,
    onSwitchToDemoBench: () -> Unit,
    onSwitchToLiveCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenPaste: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = {
                when {
                    !hasCameraPermission -> onRequestCamera()
                    showLive -> onSwitchToDemoBench()
                    else -> onSwitchToLiveCamera()
                }
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(if (showLive) R.string.scan_btn_demo_bench else R.string.scan_btn_macro_camera))
        }
        OutlinedButton(onClick = onPickPhoto, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.scan_btn_photo))
        }
        OutlinedButton(onClick = onOpenPaste, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.scan_btn_tag_text))
        }
    }
}

@Composable
private fun DemoPresetRow(activePresetId: String, onSelectPreset: (DemoCareBenchPreset) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DemoCareBenchCatalog.presets, key = { it.id }) { preset ->
            FilterChip(
                selected = preset.id == activePresetId,
                onClick = { onSelectPreset(preset) },
                label = { Text(stringResource(preset.titleRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun SafetyVerdictBanner(tag: CareTag) {
    val prohibitions =
        CareCategory.entries
            .mapNotNull { tag.symbol(it) }
            .filter { it.isProhibition }
    val semantic = LoomTagTheme.semantic
    val isWarning = prohibitions.isNotEmpty()
    val hasDecoded = tag.decodedCount > 0
    val containerColor =
        when {
            isWarning -> semantic.ironRedContainer
            hasDecoded -> semantic.safeMintContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        }
    val contentColor =
        when {
            isWarning -> semantic.onIronRedContainer
            hasDecoded -> semantic.onSafeMintContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val icon = if (isWarning) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle
    val message =
        when {
            isWarning ->
                stringResource(
                    R.string.scan_verdict_caution_format,
                    prohibitions.map { it.localizedTitle() }.joinToString(" · "),
                )
            hasDecoded -> stringResource(R.string.scan_verdict_decoded_format, tag.decodedCount)
            else -> stringResource(R.string.scan_verdict_ready)
        }
    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor)
            Text(text = message, style = TabularBodyStyle, color = contentColor)
        }
    }
}

@Composable
private fun DecodedSlotGrid(state: ScanUiState, onTapSlot: (CareCategory) -> Unit) {
    val categories = CareCategory.entries.sortedBy { it.isoOrder }
    val singleColumn = LocalDensity.current.fontScale >= 1.3f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (singleColumn) {
            categories.forEachIndexed { idx, cat ->
                StitchedCareBadge(
                    category = cat,
                    symbol = state.currentTag.symbol(cat),
                    source = state.sources[cat],
                    revealOrder = idx,
                    onClick = { onTapSlot(cat) },
                )
            }
        } else {
            categories.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEachIndexed { colIdx, cat ->
                        StitchedCareBadge(
                            category = cat,
                            symbol = state.currentTag.symbol(cat),
                            source = state.sources[cat],
                            revealOrder = rowIdx * 2 + colIdx,
                            onClick = { onTapSlot(cat) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiberAndWarningsSection(state: ScanUiState, onOpenPlans: () -> Unit) {
    if (state.tier == AppTier.FREE) {
        ProPreviewBanner(
            featureTitle = stringResource(R.string.scan_pro_fiber_title),
            featureSummary = stringResource(R.string.scan_pro_fiber_summary),
            onOpenSettings = onOpenPlans,
        )
        return
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.scan_fiber_section_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (state.currentTag.fibers.isEmpty() && state.currentTag.warnings.isEmpty()) {
                Text(
                    text = stringResource(R.string.scan_fiber_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.currentTag.fibers.forEach { share ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Text(
                                text = share.localizedDisplay(),
                                style = TabularBodyStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                state.currentTag.warnings.forEach { warning ->
                    Text(
                        text = "• ${localizedCareWarning(warning)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LoomTagTheme.semantic.ironRed,
                    )
                }
            }
        }
    }
}

@Composable
private fun PasteCareTextDialog(initialText: String, onDismiss: () -> Unit, onDecode: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initialText.take(8_000)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scan_paste_dialog_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(8_000) },
                label = { Text(stringResource(R.string.scan_paste_field_label)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onDecode(text) },
                enabled = text.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.scan_paste_btn_decode))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun SaveGarmentDialog(onDismiss: () -> Unit, onSave: (String, String, WashCycleTag, Boolean) -> Unit) {
    val defaultCategory = stringResource(R.string.scan_save_default_category)
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(defaultCategory) }
    var selectedCycle by rememberSaveable { mutableStateOf(WashCycleTag.EVERYDAY_40) }
    var pinDelicate by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scan_save_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = { Text(stringResource(R.string.scan_save_field_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(80) },
                    label = { Text(stringResource(R.string.scan_save_field_category)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WashCycleTag.entries) { tag ->
                        FilterChip(
                            selected = tag == selectedCycle,
                            onClick = { selectedCycle = tag },
                            label = { Text(stringResource(tag.labelRes)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = pinDelicate,
                            role = Role.Checkbox,
                            onValueChange = { pinDelicate = it },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = pinDelicate,
                        onCheckedChange = null,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scan_save_pin_delicate), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, category, selectedCycle, pinDelicate) },
                enabled = name.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.scan_save_btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
