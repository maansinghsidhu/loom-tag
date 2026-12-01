package io.appfactory.loomtag.ui.screens.wardrobe

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.data.repository.WardrobeRepository
import io.appfactory.loomtag.domain.care.LoadCompatibilityEngine
import io.appfactory.loomtag.domain.care.LoadCompatibilityReport
import io.appfactory.loomtag.domain.care.LoadGarmentInput
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.LoomTagWidgetUpdater
import io.appfactory.loomtag.platform.ShareExportHelper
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
    val selectedCycleFilter: WashCycleTag? = null,
    val selectedForLoadIds: Set<Long> = emptySet(),
    val loadReport: LoadCompatibilityReport? = null,
    val expandedSeasonalId: Long? = null,
    val statusBanner: String? = null,
)

sealed interface WardrobeAction {
    data class SetTab(val tab: WardrobeTab) : WardrobeAction

    data class UpdateSearch(val query: String) : WardrobeAction

    data class SelectCycleFilter(val tag: WashCycleTag?) : WardrobeAction

    data class ToggleLoadSelection(val id: Long) : WardrobeAction

    data class SelectAllForLoad(val ids: List<Long>) : WardrobeAction

    data class ToggleSeasonalExpanded(val id: Long) : WardrobeAction

    data object ClearBanner : WardrobeAction
}

class WardrobeViewModel(private val container: AppContainer) : ViewModel() {
    private val localState = MutableStateFlow(WardrobeUiState())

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
                            card.tag.fibers.any { it.fiber.label.lowercase().contains(q) }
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
            initialValue = WardrobeUiState(),
        )

    fun dispatch(action: WardrobeAction) {
        when (action) {
            is WardrobeAction.SetTab -> localState.update { it.copy(activeTab = action.tab) }
            is WardrobeAction.UpdateSearch -> localState.update { it.copy(searchQuery = action.query) }
            is WardrobeAction.SelectCycleFilter ->
                localState.update { state ->
                    state.copy(selectedCycleFilter = if (state.selectedCycleFilter == action.tag) null else action.tag)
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
            is WardrobeAction.ToggleSeasonalExpanded ->
                localState.update { state ->
                    state.copy(expandedSeasonalId = if (state.expandedSeasonalId == action.id) null else action.id)
                }
            WardrobeAction.ClearBanner -> localState.update { it.copy(statusBanner = null) }
        }
    }

    fun pinPlannedLoad(context: Context, summary: String) {
        viewModelScope.launch {
            container.preferencesRepository.setPlannedLoadSummary(summary)
            LoomTagWidgetUpdater.refreshAll(context.applicationContext)
            localState.update { it.copy(statusBanner = "Pinned load plan to Home Widget.") }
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

    fun deleteGarment(id: Long) {
        viewModelScope.launch {
            container.wardrobeRepository.delete(id)
        }
    }

    fun seedSampleWardrobe() {
        viewModelScope.launch {
            container.wardrobeRepository.seedStarterPile()
            localState.update { it.copy(statusBanner = "Added 4 sample wardrobe cards.") }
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
                chooserTitle = "Export Wardrobe Care Sheet",
            )?.let { msg -> localState.update { it.copy(statusBanner = msg) } }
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
                chooserTitle = "Export Wardrobe Backup",
            )?.let { msg -> localState.update { it.copy(statusBanner = msg) } }
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            val count = container.wardrobeRepository.importJson(rawJson, container.entitlementRepository.tier.value)
            val msg =
                if (count > 0) {
                    "Imported $count garment care card(s)."
                } else {
                    "No garments imported (invalid JSON or free limit ${WardrobeRepository.FREE_LIMIT} reached)."
                }
            localState.update { it.copy(statusBanner = msg) }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = WardrobeViewModel(container) as T
        }
    }
}

private suspend fun exportAndShare(
    context: Context,
    fileName: String,
    content: String,
    mimeType: String,
    chooserTitle: String,
): String? {
    val file = ShareExportHelper.writeCacheFile(context, fileName, content).getOrNull()
    val launched = file != null && ShareExportHelper.launchFileShare(context, file, mimeType, chooserTitle)
    return when {
        file == null -> "Could not write export file ($fileName)."
        !launched -> "No compatible share target found for $fileName."
        else -> null
    }
}
