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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.wardrobe.DemoCareBenchCatalog
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.ui.components.LoomCameraPreview
import io.appfactory.loomtag.ui.components.ProPreviewBanner
import io.appfactory.loomtag.ui.components.StitchedCareBadge
import io.appfactory.loomtag.ui.components.TumblerCorrectionSheet
import io.appfactory.loomtag.ui.components.WovenTwillHeader
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularBodyStyle
import kotlinx.coroutines.delay

@Composable
fun ScanScreen(viewModel: ScanViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasCameraPerm by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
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
        onOpenSettings = onOpenSettings,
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
    onOpenSettings: () -> Unit,
    viewModel: ScanViewModel,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().statusBarsPadding().testTag("scan_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                WovenTwillHeader(
                    title = "LoomTag Lab",
                    subtitle = "${state.ocrEngineName} · Offline Care Decoder",
                    trailing = {
                        IconButton(onClick = onOpenSave) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save care card")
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
            item { FiberAndWarningsSection(state = state, onOpenSettings = onOpenSettings) }
            item { SaveToWardrobeButton(savedCount = state.savedCount, onClick = onOpenSave) }
            item { Spacer(Modifier.height(12.dp)) }
        }
        state.statusBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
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
        Text("Save Care Card to Wardrobe ($savedCount)")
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
            .height(136.dp)
            .clip(RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (showLive) {
            LoomCameraPreview(
                torchEnabled = state.torchEnabled,
                isFrozen = state.isFrozen,
                onFrameBitmap = onFrameBitmap,
                onCameraUnavailable = onCameraUnavailable,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (state.previewBitmap != null) {
            Image(
                bitmap = state.previewBitmap.asImageBitmap(),
                contentDescription = "CLAHE contrast-enhanced care label preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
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
        Text(
            text = "Contrast: ${state.contrastBefore} -> ${state.contrastAfter}",
            style = TabularBodyStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onToggleClahe) {
                Icon(
                    Icons.Outlined.Contrast,
                    contentDescription = "Toggle CLAHE high-contrast mode",
                    tint =
                    if (state.claheEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (showLive) {
                IconButton(onClick = onToggleTorch) {
                    Icon(
                        if (state.torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                        contentDescription = "Toggle camera torch",
                    )
                }
                IconButton(onClick = onToggleFrozen) {
                    Icon(
                        if (state.isFrozen) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = if (state.isFrozen) "Resume live scan" else "Freeze frame",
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
            Text(if (showLive) "Demo Bench" else "Macro Camera")
        }
        OutlinedButton(onClick = onPickPhoto, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Photo")
        }
        OutlinedButton(onClick = onOpenPaste, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tag Text")
        }
    }
}

@Composable
private fun DemoPresetRow(
    activePresetId: String,
    onSelectPreset: (io.appfactory.loomtag.domain.wardrobe.DemoCareBenchPreset) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DemoCareBenchCatalog.presets, key = { it.id }) { preset ->
            FilterChip(
                selected = preset.id == activePresetId,
                onClick = { onSelectPreset(preset) },
                label = { Text(preset.title) },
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
            isWarning -> "Caution: " + prohibitions.joinToString(" · ") { it.title }
            hasDecoded -> "Standard care: ${tag.decodedCount} ISO slot(s) decoded. Tap any badge to fine-tune."
            else -> "Ready to decode: point at a care tag, pick a photo, or paste tag text."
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
            Text(text = message, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
    }
}

@Composable
private fun DecodedSlotGrid(state: ScanUiState, onTapSlot: (CareCategory) -> Unit) {
    val categories = CareCategory.entries.sortedBy { it.isoOrder }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.chunked(2).forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEachIndexed { colIdx, cat ->
                    val symbol = state.currentTag.symbol(cat)
                    val source = state.sources[cat]
                    StitchedCareBadge(
                        category = cat,
                        symbol = symbol,
                        source = source,
                        revealOrder = rowIdx * 2 + colIdx,
                        onClick = { onTapSlot(cat) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiberAndWarningsSection(state: ScanUiState, onOpenSettings: () -> Unit) {
    if (state.tier == AppTier.FREE) {
        ProPreviewBanner(
            featureTitle = "Multi-Tag & Fiber-Blend Parser",
            featureSummary = "Extract fiber percentages (e.g. 62% Viscose / 38% Linen) & hidden warnings.",
            onOpenSettings = onOpenSettings,
        )
        return
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Fiber Blend & Tag Warnings (Pro)", style = MaterialTheme.typography.titleSmall)
            if (state.currentTag.fibers.isEmpty() && state.currentTag.warnings.isEmpty()) {
                Text(
                    text = "Scan or paste care text with percentages (e.g. 80% Wool, 20% Nylon) to parse blend.",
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
                                text = share.display,
                                style = TabularBodyStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                state.currentTag.warnings.forEach { warning ->
                    Text(
                        text = "• $warning",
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
    var text by remember(initialText) { mutableStateOf(initialText.take(8_000)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Decode Care Tag Text") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(8_000) },
                label = { Text("Paste printed label text") },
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
                Text("Decode")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}

@Composable
private fun SaveGarmentDialog(onDismiss: () -> Unit, onSave: (String, String, WashCycleTag, Boolean) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Sweater") }
    var selectedCycle by rememberSaveable { mutableStateOf(WashCycleTag.EVERYDAY_40) }
    var pinDelicate by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Care Card") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = { Text("Garment Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(80) },
                    label = { Text("Category (Top, Knit, Coat)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WashCycleTag.entries) { tag ->
                        FilterChip(
                            selected = tag == selectedCycle,
                            onClick = { selectedCycle = tag },
                            label = { Text(tag.label) },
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
                    Text("Pin delicate alert to Widget", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, category, selectedCycle, pinDelicate) },
                enabled = name.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Save Card")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}
