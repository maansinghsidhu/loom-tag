package io.appfactory.loomtag.ui.screens.stain

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareGlossaryCatalog
import io.appfactory.loomtag.domain.care.CareSymbol
import io.appfactory.loomtag.domain.care.CareSymbolCatalog
import io.appfactory.loomtag.domain.care.FabricGuideEntry
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.stain.FabricType
import io.appfactory.loomtag.domain.stain.StainStep
import io.appfactory.loomtag.domain.stain.StainType
import io.appfactory.loomtag.domain.stain.TrimFlag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.ui.components.CareSymbolGlyph
import io.appfactory.loomtag.ui.components.ProPreviewBanner
import io.appfactory.loomtag.ui.components.RinseDrumSpinner
import io.appfactory.loomtag.ui.components.WovenTwillHeader
import io.appfactory.loomtag.ui.components.localizedCycleAdvice
import io.appfactory.loomtag.ui.components.localizedDescription
import io.appfactory.loomtag.ui.components.localizedDetergentRule
import io.appfactory.loomtag.ui.components.localizedDryIronAdvice
import io.appfactory.loomtag.ui.components.localizedTitle
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularBodyStyle
import kotlin.math.roundToInt

@Composable
fun StainScreen(viewModel: StainViewModel, onOpenPlans: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingStepStart by rememberSaveable { mutableStateOf<Int?>(null) }

    val notifPermLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val step = pendingStepStart
            pendingStepStart = null
            if (granted && step != null) {
                viewModel.startOrAdvanceNotificationTimer(context, step)
            }
        }

    fun triggerTimerStep(stepIndex: Int) {
        val needsPerm =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (needsPerm) {
            pendingStepStart = stepIndex
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startOrAdvanceNotificationTimer(context, stepIndex)
        }
    }

    StainScreenBody(
        state = state,
        viewModel = viewModel,
        onTriggerTimerStep = ::triggerTimerStep,
        onStopTimer = { viewModel.stopNotificationTimer(context) },
        onOpenPlans = onOpenPlans,
        modifier = modifier,
    )
}

@Composable
private fun StainScreenBody(
    state: StainUiState,
    viewModel: StainViewModel,
    onTriggerTimerStep: (Int) -> Unit,
    onStopTimer: () -> Unit,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                WovenTwillHeader(
                    title = stringResource(R.string.stain_title),
                    subtitle = stringResource(R.string.stain_subtitle),
                )
            }
            item {
                StainTabSelector(
                    activeTab = state.activeTab,
                    onSelectTab = { viewModel.dispatch(StainAction.SetTab(it)) },
                )
            }
            if (state.activeTab == StainTab.TRIAGE) {
                item {
                    StainFabricSelector(
                        selectedStain = state.selectedStain,
                        selectedFabric = state.selectedFabric,
                        onSelectStain = viewModel::selectStain,
                        onSelectFabric = viewModel::selectFabric,
                    )
                }
                item { ProtocolSummaryCard(state) }
                itemsIndexed(state.protocol.steps) { idx, step ->
                    StainStepCard(
                        index = idx,
                        step = step,
                        isActive = state.activeTimerStepIndex == idx,
                        onPinAlert = { onTriggerTimerStep(idx) },
                        onStopTimer = onStopTimer,
                    )
                }
                item {
                    ComplexStainAdvisorSection(
                        state = state,
                        onSelectSecondaryStain = { viewModel.dispatch(StainAction.SetSecondaryStain(it)) },
                        onSelectSecondaryFiber = { viewModel.dispatch(StainAction.SetSecondaryFiber(it)) },
                        onToggleTrim = { viewModel.dispatch(StainAction.ToggleTrimFlag(it)) },
                        onRunAdvisor = { viewModel.dispatch(StainAction.RunComplexAdvisor) },
                        onAskByok = viewModel::askByokGemini,
                        onOpenPlans = onOpenPlans,
                    )
                }
            } else {
                glossaryItems(state, viewModel)
            }
        }
    }
}

private fun LazyListScope.glossaryItems(state: StainUiState, viewModel: StainViewModel) {
    item {
        val localizedSymbols =
            CareSymbolCatalog.all.associate { sym ->
                val txt =
                    "${sym.localizedTitle()} ${sym.localizedDescription()} ${stringResource(sym.category.labelRes)}"
                sym.id to txt
            }
        val localizedFabrics =
            CareGlossaryCatalog.fabricGuides.associate { guide ->
                val txt =
                    "${stringResource(guide.fiber.labelRes)} ${guide.localizedCycleAdvice()} " +
                        "${guide.localizedDetergentRule()} ${guide.localizedDryIronAdvice()}"
                guide.fiber to txt
            }
        GlossarySearchHeader(
            query = state.glossaryQuery,
            selectedCategory = state.glossaryCategory,
            onQueryChange = { viewModel.updateGlossarySearch(it, localizedSymbols, localizedFabrics) },
            onSelectCategory = viewModel::selectGlossaryCategory,
        )
    }
    if (state.filteredSymbols.isEmpty() && state.filteredFabrics.isEmpty()) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.stain_glossary_empty_format, state.glossaryQuery),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    } else {
        items(state.filteredSymbols, key = { it.id }) { symbol ->
            GlossarySymbolCard(symbol = symbol)
        }
        items(state.filteredFabrics, key = { it.fiber.name }) { guide ->
            GlossaryFabricCard(guide = guide, useFahrenheit = state.useFahrenheit)
        }
    }
}

@Composable
private fun StainTabSelector(activeTab: StainTab, onSelectTab: (StainTab) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = activeTab == StainTab.TRIAGE,
            onClick = { onSelectTab(StainTab.TRIAGE) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(R.string.stain_tab_triage),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SegmentedButton(
            selected = activeTab == StainTab.GLOSSARY,
            onClick = { onSelectTab(StainTab.GLOSSARY) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(R.string.stain_tab_glossary),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StainStepCard(
    index: Int,
    step: StainStep,
    isActive: Boolean,
    onPinAlert: () -> Unit,
    onStopTimer: () -> Unit,
) {
    val borderColor =
        if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    Surface(
        color =
        if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val resolvedStepTitle = step.titleText?.resolve() ?: step.title
                Text(
                    text = stringResource(R.string.stain_step_title_format, index + 1, resolvedStepTitle),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                step.waitMinutes?.let { mins ->
                    Text(
                        text = stringResource(R.string.stain_soak_minutes_format, mins),
                        style = TabularBodyStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(step.detailText?.resolve() ?: step.detail, style = MaterialTheme.typography.bodySmall)
            val resolvedCaution = step.cautionText?.resolve() ?: step.caution
            resolvedCaution?.let { caution ->
                Text(text = caution, style = MaterialTheme.typography.bodySmall, color = LoomTagTheme.semantic.ironRed)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onPinAlert, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (isActive) R.string.stain_btn_active_notif else R.string.stain_btn_pin_alert,
                        ),
                    )
                }
                if (isActive) {
                    OutlinedButton(onClick = onStopTimer, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossarySymbolCard(symbol: CareSymbol) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CareSymbolGlyph(symbol = symbol, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(symbol.localizedTitle(), style = MaterialTheme.typography.titleSmall)
                Text(
                    text =
                    stringResource(
                        R.string.stain_glossary_symbol_subtitle_format,
                        stringResource(symbol.category.labelRes),
                        symbol.localizedDescription(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GlossaryFabricCard(guide: FabricGuideEntry, useFahrenheit: Boolean) {
    val tempLabel =
        if (useFahrenheit) {
            val f = ((guide.maxTempC * 9f / 5f) + 32f).roundToInt()
            stringResource(R.string.stain_glossary_temp_f_format, f, guide.maxTempC)
        } else {
            stringResource(R.string.stain_glossary_temp_c_format, guide.maxTempC)
        }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text =
                stringResource(
                    R.string.stain_glossary_fabric_header_format,
                    stringResource(guide.fiber.labelRes),
                    tempLabel,
                ),
                style = TabularBodyStyle,
            )
            Text(guide.localizedCycleAdvice(), style = MaterialTheme.typography.bodySmall)
            Text(
                text =
                stringResource(
                    R.string.stain_glossary_fabric_footer_format,
                    guide.localizedDetergentRule(),
                    guide.localizedDryIronAdvice(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StainFabricSelector(
    selectedStain: StainType,
    selectedFabric: FabricType,
    onSelectStain: (StainType) -> Unit,
    onSelectFabric: (FabricType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.stain_selector_stain_heading),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StainType.entries) { stain ->
                FilterChip(
                    selected = stain == selectedStain,
                    onClick = { onSelectStain(stain) },
                    label = { Text("${stain.emoji} ${stringResource(stain.labelRes)}") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.stain_selector_fabric_heading),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FabricType.entries.forEach { fabric ->
                FilterChip(
                    selected = fabric == selectedFabric,
                    onClick = { onSelectFabric(fabric) },
                    label = { Text(stringResource(fabric.labelRes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun ProtocolSummaryCard(state: StainUiState) {
    val semantic = LoomTagTheme.semantic
    Surface(
        color = semantic.ironRedContainer.copy(alpha = 0.78f),
        contentColor = semantic.onIronRedContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RinseDrumSpinner(
                    isSpinning = state.activeTimerStepIndex != null,
                    size = 24.dp,
                    tint = semantic.onIronRedContainer,
                )
                Text(
                    state.protocol.titleText?.resolve() ?: state.protocol.title,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                state.protocol.chemistryNoteText?.resolve() ?: state.protocol.chemistryNote,
                style = MaterialTheme.typography.bodySmall,
            )
            val neverRules =
                if (state.protocol.neverDoTexts.isNotEmpty()) {
                    state.protocol.neverDoTexts.map { it.resolve() }
                } else {
                    state.protocol.neverDo
                }
            neverRules.forEach { rule ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = semantic.onIronRedContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(rule, style = MaterialTheme.typography.bodySmall, color = semantic.onIronRedContainer)
                }
            }
            if (state.protocol.seeProfessional) {
                Text(
                    text = stringResource(R.string.stain_silk_warning),
                    style = MaterialTheme.typography.labelLarge,
                    color = semantic.onIronRedContainer,
                )
            }
        }
    }
}

@Composable
private fun ComplexStainAdvisorSection(
    state: StainUiState,
    onSelectSecondaryStain: (StainType?) -> Unit,
    onSelectSecondaryFiber: (Fiber?) -> Unit,
    onToggleTrim: (TrimFlag) -> Unit,
    onRunAdvisor: () -> Unit,
    onAskByok: () -> Unit,
    onOpenPlans: () -> Unit,
) {
    if (state.tier == AppTier.FREE) {
        ProPreviewBanner(
            featureTitle = stringResource(R.string.stain_pro_complex_title),
            featureSummary = stringResource(R.string.stain_pro_complex_summary),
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
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.stain_complex_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
            }
            ComplexAdvisorControls(
                state = state,
                onSelectSecondaryStain = onSelectSecondaryStain,
                onSelectSecondaryFiber = onSelectSecondaryFiber,
                onToggleTrim = onToggleTrim,
                onRunAdvisor = onRunAdvisor,
                onAskByok = onAskByok,
            )
            ComplexAdvisorResults(state = state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComplexAdvisorControls(
    state: StainUiState,
    onSelectSecondaryStain: (StainType?) -> Unit,
    onSelectSecondaryFiber: (Fiber?) -> Unit,
    onToggleTrim: (TrimFlag) -> Unit,
    onRunAdvisor: () -> Unit,
    onAskByok: () -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(TrimFlag.entries) { flag ->
            FilterChip(
                selected = flag in state.selectedTrims,
                onClick = { onToggleTrim(flag) },
                label = { Text(stringResource(flag.labelRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(null, StainType.GREASE, StainType.BLOOD, StainType.INK).forEach { sec ->
            FilterChip(
                selected = state.secondaryStain == sec,
                onClick = { onSelectSecondaryStain(sec) },
                label = {
                    Text(
                        sec?.let {
                            stringResource(R.string.stain_complex_add_stain_format, stringResource(it.labelRes))
                        } ?: stringResource(R.string.stain_complex_single_stain),
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
        listOf(null, Fiber.SILK, Fiber.WOOL, Fiber.ACETATE).forEach { fib ->
            FilterChip(
                selected = state.secondaryFiber == fib,
                onClick = { onSelectSecondaryFiber(fib) },
                label = {
                    Text(
                        fib?.let { stringResource(R.string.stain_complex_blend_format, stringResource(it.labelRes)) }
                            ?: stringResource(R.string.stain_complex_no_second_fiber),
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onRunAdvisor, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.stain_complex_btn_run))
        }
        if (state.supportsByokRemote && state.byokKeyPresent) {
            OutlinedButton(
                onClick = onAskByok,
                enabled = !state.isAskingRemote,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (state.isAskingRemote) {
                            R.string.stain_complex_asking_gemini
                        } else {
                            R.string.stain_complex_btn_ask_gemini
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun ComplexAdvisorResults(state: StainUiState) {
    state.complexAdvice?.let { advice ->
        Text(advice.headlineText?.resolve() ?: advice.headline, style = MaterialTheme.typography.titleSmall)
        val steps =
            if (advice.orderedStepTexts.isNotEmpty()) {
                advice.orderedStepTexts.map { it.resolve() }
            } else {
                advice.orderedSteps
            }
        steps.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        val warnings =
            if (advice.riskWarningTexts.isNotEmpty()) {
                advice.riskWarningTexts.map { it.resolve() }
            } else {
                advice.riskWarnings
            }
        warnings.forEach {
            Text("! $it", style = MaterialTheme.typography.bodySmall, color = LoomTagTheme.semantic.ironRed)
        }
    }
    val remoteText =
        state.byokRemoteResult
            ?: state.byokRemoteError?.let { err ->
                stringResource(
                    R.string.stain_err_gemini_format,
                    err.ifBlank { stringResource(R.string.stain_err_request_failed) },
                )
            }
    remoteText?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun GlossarySearchHeader(
    query: String,
    selectedCategory: CareCategory?,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (CareCategory?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            label = { Text(stringResource(R.string.stain_glossary_search_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CareCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(stringResource(cat.labelRes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}
