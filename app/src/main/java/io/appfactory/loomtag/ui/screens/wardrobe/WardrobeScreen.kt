package io.appfactory.loomtag.ui.screens.wardrobe

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.data.repository.WardrobeRepository
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.LoadCompatibilityReport
import io.appfactory.loomtag.domain.care.LoadConflictSeverity
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.SeasonalChecklistCatalog
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.ui.components.CareSymbolGlyph
import io.appfactory.loomtag.ui.components.ProPreviewBanner
import io.appfactory.loomtag.ui.components.RinseDrumSpinner
import io.appfactory.loomtag.ui.components.WovenTwillHeader
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularBodyStyle
import kotlinx.coroutines.delay

@Composable
fun WardrobeScreen(
    viewModel: WardrobeViewModel,
    onOpenSettings: () -> Unit,
    onNavigateToScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showImportDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(3_000)
            viewModel.dispatch(WardrobeAction.ClearBanner)
        }
    }

    WardrobeScreenContent(
        state = state,
        viewModel = viewModel,
        onOpenSettings = onOpenSettings,
        onNavigateToScan = onNavigateToScan,
        onOpenImport = { showImportDialog = true },
        modifier = modifier,
    )

    if (showImportDialog) {
        ImportBackupDialog(
            onDismiss = { showImportDialog = false },
            onImport = {
                showImportDialog = false
                viewModel.importJsonBackup(it)
            },
        )
    }
}

@Composable
private fun WardrobeScreenContent(
    state: WardrobeUiState,
    viewModel: WardrobeViewModel,
    onOpenSettings: () -> Unit,
    onNavigateToScan: () -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier =
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .testTag("wardrobe_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { WardrobeHeaderCard(state) }
            item {
                WardrobeTabRow(
                    activeTab = state.activeTab,
                    onSelectTab = { viewModel.dispatch(WardrobeAction.SetTab(it)) },
                )
            }
            if (state.garments.isEmpty()) {
                item {
                    EmptyWardrobeCard(
                        onSeedSample = viewModel::seedSampleWardrobe,
                        onScanTag = onNavigateToScan,
                    )
                }
            } else if (state.activeTab == WardrobeTab.CLOSET) {
                closetItems(state, viewModel, context, onOpenImport, onOpenSettings)
            } else {
                item {
                    LoadCompatibilitySection(
                        state = state,
                        onToggleGarment = { viewModel.dispatch(WardrobeAction.ToggleLoadSelection(it)) },
                        onSelectPile = {
                            viewModel.dispatch(WardrobeAction.SelectAllForLoad(state.garments.map { it.id }))
                        },
                        onPinLoad = { summary -> viewModel.pinPlannedLoad(context, summary) },
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }

        WardrobeBannerOverlay(state.statusBanner, Modifier.align(Alignment.BottomCenter))
    }
}

private fun LazyListScope.closetItems(
    state: WardrobeUiState,
    viewModel: WardrobeViewModel,
    context: android.content.Context,
    onOpenImport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    item {
        ClosetFilterControls(
            state = state,
            onSearch = { viewModel.dispatch(WardrobeAction.UpdateSearch(it)) },
            onSelectCycle = { viewModel.dispatch(WardrobeAction.SelectCycleFilter(it)) },
            onExportMarkdown = { viewModel.exportMarkdownCareSheet(context) },
            onExportJson = { viewModel.exportJsonBackup(context) },
            onOpenImport = onOpenImport,
        )
    }
    if (state.filteredGarments.isEmpty()) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No garments match your current search or cycle filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    } else {
        items(state.filteredGarments, key = { it.id }) { card ->
            GarmentCareCardRow(
                card = card,
                tier = state.tier,
                isSeasonalExpanded = state.expandedSeasonalId == card.id,
                onTogglePin = { viewModel.togglePinnedDelicate(card) },
                onToggleSeasonalExpand = { viewModel.dispatch(WardrobeAction.ToggleSeasonalExpanded(card.id)) },
                onToggleChecklistItem = { itemId -> viewModel.toggleSeasonalChecklistItem(card, itemId) },
                onDelete = { viewModel.deleteGarment(card.id) },
            )
        }
    }
    if (state.tier == AppTier.FREE) {
        item {
            ProPreviewBanner(
                featureTitle = "Unlimited Closet + Export",
                featureSummary = "Unlock unlimited care cards, seasonal checklists, and JSON/Markdown backup.",
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
private fun WardrobeBannerOverlay(banner: String?, modifier: Modifier = Modifier) {
    banner?.let { msg ->
        Surface(
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shape = MaterialTheme.shapes.small,
            modifier = modifier.padding(16.dp),
        ) {
            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun WardrobeHeaderCard(state: WardrobeUiState) {
    val limitText =
        if (state.tier == AppTier.PRO) {
            "${state.garments.size} cards · Pro Unlimited"
        } else {
            "${state.garments.size} / ${WardrobeRepository.FREE_LIMIT} free cards"
        }
    WovenTwillHeader(title = "Digital Wardrobe", subtitle = limitText)
}

@Composable
private fun WardrobeTabRow(activeTab: WardrobeTab, onSelectTab: (WardrobeTab) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = activeTab == WardrobeTab.CLOSET,
            onClick = { onSelectTab(WardrobeTab.CLOSET) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) { Text("Closet Cards") }
        SegmentedButton(
            selected = activeTab == WardrobeTab.LOAD_CHECK,
            onClick = { onSelectTab(WardrobeTab.LOAD_CHECK) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) { Text("Load Checker") }
    }
}

@Composable
private fun EmptyWardrobeCard(onSeedSample: () -> Unit, onScanTag: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Checkroom, contentDescription = null, modifier = Modifier.size(36.dp))
            Text("No garments saved yet", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Save decoded care labels here or load 4 sample garments to test the Load Checker.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onScanTag, modifier = Modifier.heightIn(min = 48.dp)) { Text("Scan Tag") }
                OutlinedButton(onClick = onSeedSample, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Load 4 Samples")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClosetFilterControls(
    state: WardrobeUiState,
    onSearch: (String) -> Unit,
    onSelectCycle: (WashCycleTag?) -> Unit,
    onExportMarkdown: () -> Unit,
    onExportJson: () -> Unit,
    onOpenImport: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearch,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            label = { Text("Search garment or fiber") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(WashCycleTag.entries) { cycle ->
                FilterChip(
                    selected = state.selectedCycleFilter == cycle,
                    onClick = { onSelectCycle(cycle) },
                    label = { Text(cycle.label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        if (state.tier == AppTier.PRO) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportMarkdown, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Care Sheet")
                }
                OutlinedButton(onClick = onExportJson, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JSON Backup")
                }
                OutlinedButton(onClick = onOpenImport, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import")
                }
            }
        }
    }
}

@Composable
private fun GarmentCareCardRow(
    card: GarmentCard,
    tier: AppTier,
    isSeasonalExpanded: Boolean,
    onTogglePin: () -> Unit,
    onToggleSeasonalExpand: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(card.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${card.categoryLabel} · ${card.cycleTag.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector =
                        if (card.isPinnedDelicate) {
                            Icons.Outlined.Bookmark
                        } else {
                            Icons.Outlined.BookmarkBorder
                        },
                        contentDescription = if (card.isPinnedDelicate) "Unpin delicate" else "Pin delicate to widget",
                        tint =
                        if (card.isPinnedDelicate) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete garment")
                }
            }
            val symbolSummary =
                CareCategory.entries
                    .sortedBy { it.isoOrder }
                    .mapNotNull { card.tag.symbol(it)?.accessibilityLabel }
                    .joinToString(", ")
                    .ifEmpty { "No care symbols decoded" }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = symbolSummary },
            ) {
                CareCategory.entries.sortedBy { it.isoOrder }.forEach { cat ->
                    card.tag.symbol(cat)?.let { symbol ->
                        CareSymbolGlyph(symbol = symbol, size = 28.dp)
                    }
                }
            }
            if (card.tag.fibers.isNotEmpty()) {
                Text(
                    text = card.tag.fibers.joinToString(" · ") { it.display },
                    style = TabularBodyStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (tier == AppTier.PRO) {
                SeasonalChecklistSection(
                    checkedIds = card.seasonalCheckedIds,
                    isExpanded = isSeasonalExpanded,
                    onToggleExpand = onToggleSeasonalExpand,
                    onToggleChecklistItem = onToggleChecklistItem,
                )
            }
        }
    }
}

@Composable
private fun SeasonalChecklistSection(
    checkedIds: Set<String>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
) {
    TextButton(onClick = onToggleExpand, modifier = Modifier.heightIn(min = 48.dp)) {
        val done = checkedIds.size
        val total = SeasonalChecklistCatalog.defaults.size
        Text("Seasonal Storage Checklist ($done/$total)")
    }
    if (isExpanded) {
        SeasonalChecklistCatalog.defaults.forEach { item ->
            val checked = item.id in checkedIds
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = checked,
                        role = Role.Checkbox,
                        onValueChange = { onToggleChecklistItem(item.id) },
                    ),
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Text(item.title, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun LoadCompatibilitySection(
    state: WardrobeUiState,
    onToggleGarment: (Long) -> Unit,
    onSelectPile: () -> Unit,
    onPinLoad: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (state.tier == AppTier.FREE) {
        ProPreviewBanner(
            featureTitle = "Smart Laundry Load Checker",
            featureSummary = "Select 2-6 garments to catch wool/heat shrink or bleed conflicts before washing.",
            onOpenSettings = onOpenSettings,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Select garments in pile (${state.selectedForLoadIds.size})",
                style = MaterialTheme.typography.titleSmall,
            )
            TextButton(onClick = onSelectPile, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Select Pile")
            }
        }
        state.garments.forEach { card ->
            val checked = card.id in state.selectedForLoadIds
            Surface(
                onClick = { onToggleGarment(card.id) },
                color =
                if (checked) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(card.name, style = MaterialTheme.typography.titleSmall)
                        Text(card.cycleTag.label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (state.selectedForLoadIds.size < 2) {
            Text(
                text = "Select at least 2 garments above to check compatibility.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.loadReport?.let { report ->
            LoadReportCard(report = report, onPinLoad = { onPinLoad(report.summaryLine) })
        }
    }
}

@Composable
private fun LoadReportCard(report: LoadCompatibilityReport, onPinLoad: () -> Unit) {
    val semantic = LoomTagTheme.semantic
    val bg = if (report.isCompatible) semantic.safeMintContainer else semantic.ironRedContainer
    val containerText = if (report.isCompatible) semantic.onSafeMintContainer else semantic.onIronRedContainer
    Surface(
        color = bg,
        contentColor = containerText,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RinseDrumSpinner(isSpinning = true, size = 26.dp, tint = containerText)
                Text(report.summaryLine, style = MaterialTheme.typography.titleSmall)
            }
            report.alerts.forEach { alert ->
                val color =
                    when (alert.severity) {
                        LoadConflictSeverity.CONFLICT -> semantic.onIronRedContainer
                        LoadConflictSeverity.CAUTION -> MaterialTheme.colorScheme.onTertiaryContainer
                        LoadConflictSeverity.SAFE -> semantic.onSafeMintContainer
                    }
                Text("• ${alert.title}: ${alert.detail}", style = MaterialTheme.typography.bodySmall, color = color)
            }
            if (report.recommendedSubLoads.isNotEmpty()) {
                Text("Suggested Split:", style = MaterialTheme.typography.labelLarge)
                report.recommendedSubLoads.forEach { group ->
                    Text(
                        text = "${group.label} (${group.recommendedCycle}): ${group.garmentNames.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            OutlinedButton(
                onClick = onPinLoad,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = containerText),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Pin Load Summary to Widget")
            }
        }
    }
}

@Composable
private fun ImportBackupDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var raw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Wardrobe JSON") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it.take(MAX_IMPORT_DIALOG_CHARS) },
                    label = { Text("Paste exported JSON") },
                    minLines = 4,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(raw) },
                enabled = raw.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}

private const val MAX_IMPORT_DIALOG_CHARS = 40_000
