package io.appfactory.loomtag.ui.screens.wardrobe

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.R
import io.appfactory.loomtag.data.repository.WardrobeRepository
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.care.LoadCompatibilityEngine
import io.appfactory.loomtag.domain.care.LoadCompatibilityReport
import io.appfactory.loomtag.domain.care.LoadGarmentInput
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.LoomTagWidgetUpdater
import io.appfactory.loomtag.platform.ShareExportHelper
import io.appfactory.loomtag.ui.components.LocalizedText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WardrobeTab { CLOSET, LOAD_CHECK }

data class WardrobeUiState(
    val tier: AppTier = AppTier.FREE,
    val activeTab: WardrobeTab = WardrobeTab.CLOSET,
    val garments: List<GarmentCard> = emptyList(),
    val filteredGarments: List<GarmentCard> = emptyList(),
    val searchQuery: String = "",
    val fiberSearchLabels: Map<Fiber, String> = emptyMap(),
    val selectedCycleFilter: WashCycleTag? = null,
    val selectedForLoadIds: Set<Long> = emptySet(),
    val loadReport: LoadCompatibilityReport? = null,
    val expandedSeasonalId: Long? = null,
    val lastDeletedGarment: GarmentCard? = null,
    val statusBanner: String? = null,
    val statusBannerText: LocalizedText? = null,
)

sealed interface WardrobeAction {
    data class SetTab(val tab: WardrobeTab) : WardrobeAction

    data class UpdateSearch(val query: String, val fiberLabels: Map<Fiber, String> = emptyMap()) : WardrobeAction

    data class SelectCycleFilter(val tag: WashCycleTag?) : WardrobeAction

    data class ToggleLoadSelection(val id: Long) : WardrobeAction

    data class SelectAllForLoad(val ids: List<Long>) : WardrobeAction

    data object ClearLoadSelection : WardrobeAction

    data class ToggleSeasonalExpanded(val id: Long) : WardrobeAction

    data object ClearBanner : WardrobeAction
}

class WardrobeViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val localState = MutableStateFlow(restoreWardrobeState(savedStateHandle))

    val uiState: StateFlow<WardrobeUiState> =
        combine(
            localState,
            container.entitlementRepository.tier,
            container.wardrobeRepository.garments,
        ) { state, tier, garments ->
            val filtered =
                garments.filter { card ->
                    val matchesCycle = state.selectedCycleFilter == null || card.cycleTag == state.selectedCycleFilter
                    val q = state.searchQuery.trim().lowercase()
                    val matchesQuery =
                        q.isEmpty() ||
                            card.name.lowercase().contains(q) ||
                            card.categoryLabel.lowercase().contains(q) ||
                            card.tag.fibers.any { share ->
                                share.fiber.label.lowercase().contains(q) ||
                                    state.fiberSearchLabels[share.fiber]?.lowercase()?.contains(q) == true
                            }
                    matchesCycle && matchesQuery
                }
            val validSelection = state.selectedForLoadIds.intersect(garments.map { it.id }.toSet())
            val selectedItems =
                garments
                    .filter { it.id in validSelection }
                    .map { LoadGarmentInput(it.id, it.name, it.tag) }
            val report =
                if (tier == AppTier.PRO && selectedItems.size >= 2) {
                    LoadCompatibilityEngine.analyze(selectedItems)
                } else {
                    null
                }
            state.copy(
                tier = tier,
                garments = garments,
                filteredGarments = filtered,
                selectedForLoadIds = validSelection,
                loadReport = report,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = localState.value,
        )

    fun dispatch(action: WardrobeAction) {
        when (action) {
            is WardrobeAction.SetTab -> {
                savedStateHandle[KEY_TAB] = action.tab.name
                localState.update { it.copy(activeTab = action.tab) }
            }
            is WardrobeAction.UpdateSearch -> {
                savedStateHandle[KEY_QUERY] = action.query
                localState.update { it.copy(searchQuery = action.query, fiberSearchLabels = action.fiberLabels) }
            }
            is WardrobeAction.SelectCycleFilter ->
                localState.update { state ->
                    val next = if (state.selectedCycleFilter == action.tag) null else action.tag
                    savedStateHandle[KEY_CYCLE] = next?.name
                    state.copy(selectedCycleFilter = next)
                }
            is WardrobeAction.ToggleLoadSelection ->
                localState.update { state ->
                    val next =
                        if (action.id in state.selectedForLoadIds) {
                            state.selectedForLoadIds - action.id
                        } else {
                            state.selectedForLoadIds + action.id
                        }
                    state.copy(selectedForLoadIds = next)
                }
            is WardrobeAction.SelectAllForLoad ->
                localState.update { it.copy(selectedForLoadIds = action.ids.take(6).toSet()) }
            WardrobeAction.ClearLoadSelection ->
                localState.update { it.copy(selectedForLoadIds = emptySet()) }
            is WardrobeAction.ToggleSeasonalExpanded ->
                localState.update { state ->
                    state.copy(expandedSeasonalId = if (state.expandedSeasonalId == action.id) null else action.id)
                }
            WardrobeAction.ClearBanner ->
                localState.update { it.copy(statusBanner = null, statusBannerText = null, lastDeletedGarment = null) }
        }
    }

    fun pinPlannedLoad(context: Context, summary: String) {
        viewModelScope.launch {
            container.preferencesRepository.setPlannedLoadSummary(summary)
            LoomTagWidgetUpdater.refreshAll(context.applicationContext)
            localState.update {
                it.copy(
                    statusBanner = "Pinned load plan to Home Widget.",
                    statusBannerText = LocalizedText(R.string.wardrobe_banner_pinned_widget),
                    lastDeletedGarment = null,
                )
            }
        }
    }

    fun togglePinnedDelicate(card: GarmentCard) {
        viewModelScope.launch {
            container.wardrobeRepository.togglePinned(card.id, !card.isPinnedDelicate)
        }
    }

    fun toggleSeasonalChecklistItem(card: GarmentCard, itemId: String) {
        viewModelScope.launch {
            container.wardrobeRepository.toggleSeasonalStep(card, itemId)
        }
    }

    fun deleteGarment(card: GarmentCard) {
        viewModelScope.launch {
            container.wardrobeRepository.delete(card.id)
            localState.update {
                it.copy(
                    lastDeletedGarment = card.copy(id = 0L),
                    statusBanner = "Removed \"${card.name}\".",
                    statusBannerText = LocalizedText(R.string.wardrobe_banner_removed_format, listOf(card.name)),
                )
            }
        }
    }

    fun undoLastDelete() {
        val card = localState.value.lastDeletedGarment ?: return
        viewModelScope.launch {
            container.wardrobeRepository.save(card, container.entitlementRepository.tier.value)
            localState.update {
                it.copy(
                    lastDeletedGarment = null,
                    statusBanner = "Restored \"${card.name}\".",
                    statusBannerText = LocalizedText(R.string.wardrobe_banner_restored_format, listOf(card.name)),
                )
            }
        }
    }

    fun seedSampleWardrobe() {
        viewModelScope.launch {
            container.wardrobeRepository.seedStarterPile()
            localState.update {
                it.copy(
                    statusBanner = "Added 4 sample wardrobe cards.",
                    statusBannerText = LocalizedText(R.string.wardrobe_banner_seeded),
                    lastDeletedGarment = null,
                )
            }
        }
    }

    fun exportMarkdownCareSheet(context: Context) {
        viewModelScope.launch {
            val md = container.wardrobeRepository.exportMarkdown()
            exportAndShare(
                context = context,
                fileName = "loomtag-wardrobe-care.md",
                content = md,
                mimeType = "text/markdown",
                chooserTitle = context.getString(R.string.wardrobe_chooser_care_sheet),
            )?.let { (msg, text) ->
                localState.update { it.copy(statusBanner = msg, statusBannerText = text, lastDeletedGarment = null) }
            }
        }
    }

    fun exportJsonBackup(context: Context) {
        viewModelScope.launch {
            val json = container.wardrobeRepository.exportJson()
            exportAndShare(
                context = context,
                fileName = "loomtag-wardrobe-backup.json",
                content = json,
                mimeType = "application/json",
                chooserTitle = context.getString(R.string.wardrobe_chooser_backup),
            )?.let { (msg, text) ->
                localState.update { it.copy(statusBanner = msg, statusBannerText = text, lastDeletedGarment = null) }
            }
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            val tier = container.entitlementRepository.tier.value
            val (parsedCount, imported) = container.wardrobeRepository.importJsonDetailed(rawJson, tier)
            val (msg, text) =
                when {
                    imported > 0 && imported < parsedCount ->
                        "Imported $imported of $parsedCount cards (Free limit ${WardrobeRepository.FREE_LIMIT})." to
                            LocalizedText(
                                R.string.wardrobe_import_partial,
                                listOf(imported, parsedCount, WardrobeRepository.FREE_LIMIT),
                            )
                    imported > 0 ->
                        "Imported $imported garment care card(s)." to
                            LocalizedText(R.string.wardrobe_import_success, listOf(imported))
                    parsedCount > 0 ->
                        "Free limit (${WardrobeRepository.FREE_LIMIT} cards) reached. Unlock Pro for unlimited." to
                            LocalizedText(R.string.wardrobe_import_limit, listOf(WardrobeRepository.FREE_LIMIT))
                    else ->
                        "No valid garment care cards found in backup text." to
                            LocalizedText(R.string.wardrobe_import_empty)
                }
            localState.update { it.copy(statusBanner = msg, statusBannerText = text, lastDeletedGarment = null) }
        }
    }

    companion object {
        internal const val KEY_TAB = "wardrobe_tab"
        internal const val KEY_QUERY = "wardrobe_query"
        internal const val KEY_CYCLE = "wardrobe_cycle"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                WardrobeViewModel(container, extras.createSavedStateHandle()) as T
        }
    }
}

private fun restoreWardrobeState(savedStateHandle: SavedStateHandle): WardrobeUiState {
    val tab =
        runCatching { WardrobeTab.valueOf(savedStateHandle.get<String>(WardrobeViewModel.KEY_TAB).orEmpty()) }
            .getOrDefault(WardrobeTab.CLOSET)
    val query = savedStateHandle.get<String>(WardrobeViewModel.KEY_QUERY).orEmpty()
    val cycle =
        savedStateHandle.get<String>(WardrobeViewModel.KEY_CYCLE)?.let { name ->
            runCatching { WashCycleTag.valueOf(name) }.getOrNull()
        }
    return WardrobeUiState(activeTab = tab, searchQuery = query, selectedCycleFilter = cycle)
}

private suspend fun exportAndShare(
    context: Context,
    fileName: String,
    content: String,
    mimeType: String,
    chooserTitle: String,
): Pair<String, LocalizedText>? {
    val file = ShareExportHelper.writeCacheFile(context, fileName, content).getOrNull()
    val launched = file != null && ShareExportHelper.launchFileShare(context, file, mimeType, chooserTitle)
    return when {
        file == null ->
            "Could not write export file ($fileName)." to
                LocalizedText(R.string.wardrobe_err_write_export, listOf(fileName))
        !launched ->
            "No compatible share target found for $fileName." to
                LocalizedText(R.string.wardrobe_err_no_share_target, listOf(fileName))
        else -> null
    }
}
