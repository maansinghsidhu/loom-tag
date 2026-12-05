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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.R
import io.appfactory.loomtag.data.repository.WardrobeRepository
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.LoadCompatibilityReport
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.SeasonalChecklistCatalog
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.ui.components.CareSymbolGlyph
import io.appfactory.loomtag.ui.components.ProPreviewBanner
import io.appfactory.loomtag.ui.components.RinseDrumSpinner
import io.appfactory.loomtag.ui.components.WovenTwillHeader
import io.appfactory.loomtag.ui.components.localizedAccessibilityLabel
import io.appfactory.loomtag.ui.components.localizedDisplay
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularBodyStyle
import kotlinx.coroutines.delay

@Composable
fun WardrobeScreen(
    viewModel: WardrobeViewModel,
    onOpenPlans: () -> Unit,
    onNavigateToScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteCard by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(4_000)
            viewModel.dispatch(WardrobeAction.ClearBanner)
        }
    }

    WardrobeScreenContent(
        state = state,
        viewModel = viewModel,
        onOpenPlans = onOpenPlans,
        onNavigateToScan = onNavigateToScan,
        onOpenImport = { showImportDialog = true },
        onRequestDelete = { pendingDeleteCard = it.id },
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

    val cardToDelete = pendingDeleteCard?.let { id -> state.garments.firstOrNull { it.id == id } }
    if (cardToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteCard = null },
            title = { Text(stringResource(R.string.wardrobe_delete_title)) },
            text = { Text(stringResource(R.string.wardrobe_delete_body, cardToDelete.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteCard = null
                        viewModel.deleteGarment(cardToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_remove))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteCard = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun WardrobeScreenContent(
    state: WardrobeUiState,
    viewModel: WardrobeViewModel,
    onOpenPlans: () -> Unit,
    onNavigateToScan: () -> Unit,
    onOpenImport: () -> Unit,
    onRequestDelete: (GarmentCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier =
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .imePadding()
                .testTag("wardrobe_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 12.dp, bottom = 72.dp),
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
                closetItems(state, viewModel, context, onOpenImport, onOpenPlans, onRequestDelete)
            } else {
                item {
                    LoadCompatibilitySection(
                        state = state,
                        onToggleGarment = { viewModel.dispatch(WardrobeAction.ToggleLoadSelection(it)) },
                        onSelectPile = {
                            viewModel.dispatch(WardrobeAction.SelectAllForLoad(state.garments.map { it.id }))
                        },
                        onClearPile = { viewModel.dispatch(WardrobeAction.ClearLoadSelection) },
                        onPinLoad = { summary -> viewModel.pinPlannedLoad(context, summary) },
                        onOpenPlans = onOpenPlans,
                    )
                }
            }
        }

        WardrobeBannerOverlay(
            banner = state.statusBannerText?.resolve() ?: state.statusBanner,
            canUndo = state.lastDeletedGarment != null,
            onUndo = viewModel::undoLastDelete,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.closetItems(
    state: WardrobeUiState,
    viewModel: WardrobeViewModel,
    context: android.content.Context,
    onOpenImport: () -> Unit,
    onOpenPlans: () -> Unit,
    onRequestDelete: (GarmentCard) -> Unit,
) {
    item {
        val fiberLabels = Fiber.entries.associateWith { stringResource(it.labelRes) }
        ClosetFilterControls(
            state = state,
            onSearch = { viewModel.dispatch(WardrobeAction.UpdateSearch(it, fiberLabels)) },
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
                    text = stringResource(R.string.wardrobe_filter_empty),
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
                onDelete = { onRequestDelete(card) },
            )
        }
    }
    if (state.tier == AppTier.FREE) {
        item {
            ProPreviewBanner(
                featureTitle = stringResource(R.string.wardrobe_pro_export_title),
                featureSummary = stringResource(R.string.wardrobe_pro_export_summary),
                onOpenSettings = onOpenPlans,
            )
        }
    }
}

@Composable
private fun WardrobeBannerOverlay(
    banner: String?,
    canUndo: Boolean,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    banner?.let { msg ->
        Surface(
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shape = MaterialTheme.shapes.small,
            modifier =
            modifier
                .imePadding()
                .padding(16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f, fill = false))
                if (canUndo) {
                    TextButton(onClick = onUndo, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_undo), color = MaterialTheme.colorScheme.inversePrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun WardrobeHeaderCard(state: WardrobeUiState) {
    val limitText =
        if (state.tier == AppTier.PRO) {
            stringResource(R.string.wardrobe_subtitle_pro, state.garments.size)
        } else {
            stringResource(R.string.wardrobe_subtitle_free, state.garments.size, WardrobeRepository.FREE_LIMIT)
        }
    WovenTwillHeader(title = stringResource(R.string.wardrobe_title), subtitle = limitText)
}

@Composable
private fun WardrobeTabRow(activeTab: WardrobeTab, onSelectTab: (WardrobeTab) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = activeTab == WardrobeTab.CLOSET,
            onClick = { onSelectTab(WardrobeTab.CLOSET) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(R.string.wardrobe_tab_closet),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SegmentedButton(
            selected = activeTab == WardrobeTab.LOAD_CHECK,
            onClick = { onSelectTab(WardrobeTab.LOAD_CHECK) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(R.string.wardrobe_tab_load_check),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyWardrobeCard(onSeedSample: () -> Unit, onScanTag: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Checkroom, contentDescription = null, modifier = Modifier.size(36.dp))
            Text(stringResource(R.string.wardrobe_empty_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.wardrobe_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onScanTag, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.wardrobe_btn_scan_tag))
                }
                OutlinedButton(onClick = onSeedSample, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.wardrobe_btn_load_samples))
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
            trailingIcon =
            if (state.searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearch("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_clear))
                    }
                }
            } else {
                null
            },
            label = { Text(stringResource(R.string.wardrobe_search_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(WashCycleTag.entries) { cycle ->
                FilterChip(
                    selected = state.selectedCycleFilter == cycle,
                    onClick = { onSelectCycle(cycle) },
                    label = { Text(stringResource(cycle.labelRes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onExportJson, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.wardrobe_btn_export_backup))
            }
            OutlinedButton(onClick = onOpenImport, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.wardrobe_btn_import_backup))
            }
            if (state.tier == AppTier.PRO) {
                OutlinedButton(onClick = onExportMarkdown, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.wardrobe_btn_care_sheet))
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
            GarmentCardHeaderRow(card = card, onTogglePin = onTogglePin, onDelete = onDelete)
            val symbolSummary =
                CareCategory.entries
                    .sortedBy { it.isoOrder }
                    .mapNotNull { card.tag.symbol(it)?.localizedAccessibilityLabel() }
                    .joinToString(", ")
                    .ifEmpty { stringResource(R.string.wardrobe_no_symbols) }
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
                    text = card.tag.fibers.map { it.localizedDisplay() }.joinToString(" · "),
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
private fun GarmentCardHeaderRow(card: GarmentCard, onTogglePin: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(card.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${card.categoryLabel} · ${stringResource(card.cycleTag.labelRes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onTogglePin) {
            Icon(
                imageVector = if (card.isPinnedDelicate) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription =
                if (card.isPinnedDelicate) {
                    stringResource(R.string.wardrobe_cd_unpin_format, card.name)
                } else {
                    stringResource(R.string.wardrobe_cd_pin_format, card.name)
                },
                tint =
                if (card.isPinnedDelicate) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.wardrobe_cd_remove_format, card.name),
            )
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
        Text(
            stringResource(R.string.wardrobe_seasonal_checklist_format, done, total),
            style = TabularBodyStyle,
        )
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
                Text(stringResource(item.titleRes), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoadCompatibilitySection(
    state: WardrobeUiState,
    onToggleGarment: (Long) -> Unit,
    onSelectPile: () -> Unit,
    onClearPile: () -> Unit,
    onPinLoad: (String) -> Unit,
    onOpenPlans: () -> Unit,
) {
    if (state.tier == AppTier.FREE) {
        ProPreviewBanner(
            featureTitle = stringResource(R.string.wardrobe_pro_load_title),
            featureSummary = stringResource(R.string.wardrobe_pro_load_summary),
            onOpenSettings = onOpenPlans,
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
                text = stringResource(R.string.wardrobe_load_select_heading, state.selectedForLoadIds.size),
                style = TabularBodyStyle,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onSelectPile, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.wardrobe_btn_select_all))
                }
                if (state.selectedForLoadIds.isNotEmpty()) {
                    TextButton(onClick = onClearPile, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_clear))
                    }
                }
            }
        }
        state.garments.forEach { card ->
            LoadGarmentSelectionRow(
                card = card,
                checked = card.id in state.selectedForLoadIds,
                onToggle = { onToggleGarment(card.id) },
            )
        }
        if (state.selectedForLoadIds.size < 2) {
            Text(
                text = stringResource(R.string.wardrobe_load_min_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val ctx = LocalContext.current
        state.loadReport?.let { report ->
            val resolvedSummary = report.summaryText?.resolve(ctx) ?: report.summaryLine
            LoadReportCard(report = report, onPinLoad = { onPinLoad(resolvedSummary) })
        }
    }
}

@Composable
private fun LoadGarmentSelectionRow(card: GarmentCard, checked: Boolean, onToggle: () -> Unit) {
    Surface(
        color =
        if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(card.name, style = MaterialTheme.typography.titleSmall)
                Text(stringResource(card.cycleTag.labelRes), style = MaterialTheme.typography.bodySmall)
            }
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
                Text(report.summaryText?.resolve() ?: report.summaryLine, style = MaterialTheme.typography.titleSmall)
            }
            report.alerts.forEach { alert ->
                val alertTitle = alert.titleText?.resolve() ?: alert.title
                val alertDetail = alert.detailText?.resolve() ?: alert.detail
                Text(
                    text = "• $alertTitle: $alertDetail",
                    style = MaterialTheme.typography.bodySmall,
                    color = containerText,
                )
            }
            if (report.recommendedSubLoads.isNotEmpty()) {
                Text(
                    stringResource(R.string.wardrobe_load_suggested_split),
                    style = MaterialTheme.typography.labelLarge,
                )
                report.recommendedSubLoads.forEach { group ->
                    val groupLabel = group.labelText?.resolve() ?: group.label
                    val groupCycle = group.recommendedCycleText?.resolve() ?: group.recommendedCycle
                    Text(
                        text = "$groupLabel ($groupCycle): ${group.garmentNames.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            OutlinedButton(
                onClick = onPinLoad,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = containerText),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.wardrobe_btn_pin_load))
            }
        }
    }
}

@Composable
private fun ImportBackupDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var raw by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wardrobe_import_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it.take(MAX_IMPORT_DIALOG_CHARS) },
                    label = { Text(stringResource(R.string.wardrobe_import_field_label)) },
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
                Text(stringResource(R.string.action_import))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private const val MAX_IMPORT_DIALOG_CHARS = 1_000_000
