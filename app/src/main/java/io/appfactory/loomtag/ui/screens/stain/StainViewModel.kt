package io.appfactory.loomtag.ui.screens.stain

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareGlossaryCatalog
import io.appfactory.loomtag.domain.care.CareSymbol
import io.appfactory.loomtag.domain.care.CareSymbolCatalog
import io.appfactory.loomtag.domain.care.FabricGuideEntry
import io.appfactory.loomtag.domain.care.Fiber
import io.appfactory.loomtag.domain.stain.ComplexStainAdvice
import io.appfactory.loomtag.domain.stain.ComplexStainAdvisor
import io.appfactory.loomtag.domain.stain.ComplexStainQuery
import io.appfactory.loomtag.domain.stain.FabricType
import io.appfactory.loomtag.domain.stain.StainProtocol
import io.appfactory.loomtag.domain.stain.StainTriageEngine
import io.appfactory.loomtag.domain.stain.StainType
import io.appfactory.loomtag.domain.stain.TrimFlag
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.LaundryTimerNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StainTab { TRIAGE, GLOSSARY }

data class StainUiState(
    val tier: AppTier = AppTier.FREE,
    val activeTab: StainTab = StainTab.TRIAGE,
    val selectedStain: StainType = StainType.RED_WINE,
    val selectedFabric: FabricType = FabricType.COTTON,
    val protocol: StainProtocol = StainTriageEngine.triage(StainType.RED_WINE, FabricType.COTTON),
    val activeTimerStepIndex: Int? = null,
    val glossaryQuery: String = "",
    val glossaryCategory: CareCategory? = null,
    val filteredSymbols: List<CareSymbol> = CareGlossaryCatalog.searchSymbols("", null),
    val filteredFabrics: List<FabricGuideEntry> = CareGlossaryCatalog.searchFabrics(""),
    val secondaryStain: StainType? = null,
    val secondaryFiber: Fiber? = null,
    val selectedTrims: Set<TrimFlag> = emptySet(),
    val complexAdvice: ComplexStainAdvice? = null,
    val byokRemoteResult: String? = null,
    val byokRemoteError: String? = null,
    val isAskingRemote: Boolean = false,
    val supportsByokRemote: Boolean = false,
    val byokKeyPresent: Boolean = false,
    val useFahrenheit: Boolean = false,
)

sealed interface StainAction {
    data class SetTab(val tab: StainTab) : StainAction

    data class SetSecondaryStain(val stain: StainType?) : StainAction

    data class SetSecondaryFiber(val fiber: Fiber?) : StainAction

    data class ToggleTrimFlag(val flag: TrimFlag) : StainAction

    data object RunComplexAdvisor : StainAction
}

class StainViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val localState = MutableStateFlow(restoreStainState(savedStateHandle, container))

    val uiState: StateFlow<StainUiState> =
        combine(
            localState,
            container.entitlementRepository.tier,
            container.preferencesRepository.preferences,
        ) { state, tier, prefs ->
            val timerStep =
                if (prefs.activeStainName == state.selectedStain.name &&
                    prefs.activeFabricName == state.selectedFabric.name
                ) {
                    prefs.activeStainStep
                } else {
                    null
                }
            state.copy(
                tier = tier,
                activeTimerStepIndex = timerStep,
                byokKeyPresent = prefs.byokGeminiKey.isNotBlank(),
                useFahrenheit = prefs.useFahrenheit,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = localState.value,
        )

    fun dispatch(action: StainAction) {
        when (action) {
            is StainAction.SetTab -> {
                savedStateHandle[KEY_TAB] = action.tab.name
                localState.update { it.copy(activeTab = action.tab) }
            }
            is StainAction.SetSecondaryStain -> {
                savedStateHandle[KEY_SECONDARY_STAIN] = action.stain?.name
                localState.update { it.copy(secondaryStain = action.stain) }
            }
            is StainAction.SetSecondaryFiber -> {
                savedStateHandle[KEY_SECONDARY_FIBER] = action.fiber?.name
                localState.update { it.copy(secondaryFiber = action.fiber) }
            }
            is StainAction.ToggleTrimFlag -> toggleTrimFlag(action.flag)
            StainAction.RunComplexAdvisor -> runComplexAdvisor()
        }
    }

    private fun toggleTrimFlag(flag: TrimFlag) {
        localState.update { state ->
            val next = if (flag in state.selectedTrims) state.selectedTrims - flag else state.selectedTrims + flag
            savedStateHandle[KEY_TRIMS] = next.joinToString(",") { it.name }
            state.copy(selectedTrims = next)
        }
    }

    fun selectStain(stain: StainType) {
        savedStateHandle[KEY_STAIN] = stain.name
        savedStateHandle[KEY_TAB] = StainTab.TRIAGE.name
        localState.update { state ->
            state.copy(
                activeTab = StainTab.TRIAGE,
                selectedStain = stain,
                protocol = StainTriageEngine.triage(stain, state.selectedFabric),
                activeTimerStepIndex = null,
            )
        }
    }

    fun selectFabric(fabric: FabricType) {
        savedStateHandle[KEY_FABRIC] = fabric.name
        localState.update { state ->
            state.copy(
                selectedFabric = fabric,
                protocol = StainTriageEngine.triage(state.selectedStain, fabric),
                activeTimerStepIndex = null,
            )
        }
    }

    fun startOrAdvanceNotificationTimer(context: Context, stepIndex: Int) {
        val state = localState.value
        val steps = state.protocol.steps
        if (stepIndex !in steps.indices) return
        val step = steps[stepIndex]
        viewModelScope.launch {
            container.preferencesRepository.setActiveStainTimer(
                stainName = state.selectedStain.name,
                fabricName = state.selectedFabric.name,
                step = stepIndex,
            )
            LaundryTimerNotificationHelper.postStepNotification(
                context = context,
                stain = state.selectedStain,
                fabric = state.selectedFabric,
                stepIndex = stepIndex,
                totalSteps = steps.size,
                stepTitle = step.titleText?.resolve(context) ?: step.title,
                stepDetail = step.detailText?.resolve(context) ?: step.detail,
            )
            localState.update { it.copy(activeTimerStepIndex = stepIndex) }
        }
    }

    fun stopNotificationTimer(context: Context) {
        viewModelScope.launch {
            container.preferencesRepository.clearActiveStainTimer()
            LaundryTimerNotificationHelper.cancel(context)
            localState.update { it.copy(activeTimerStepIndex = null) }
        }
    }

    fun updateGlossarySearch(
        query: String,
        localizedSymbolText: Map<String, String> = emptyMap(),
        localizedFabricText: Map<Fiber, String> = emptyMap(),
    ) {
        localState.update { state ->
            val cleanQuery = query.trim().lowercase()
            val baseSymbols = CareGlossaryCatalog.searchSymbols(query, state.glossaryCategory)
            val symbols =
                if (cleanQuery.isEmpty() || localizedSymbolText.isEmpty()) {
                    baseSymbols
                } else {
                    val baseIds = baseSymbols.mapTo(hashSetOf()) { it.id }
                    val extra =
                        CareSymbolCatalog.all.filter { sym ->
                            sym.id !in baseIds &&
                                (state.glossaryCategory == null || sym.category == state.glossaryCategory) &&
                                localizedSymbolText[sym.id]?.lowercase()?.contains(cleanQuery) == true
                        }
                    baseSymbols + extra
                }
            val baseFabrics = CareGlossaryCatalog.searchFabrics(query)
            val fabrics =
                if (cleanQuery.isEmpty() || localizedFabricText.isEmpty()) {
                    baseFabrics
                } else {
                    val baseFibers = baseFabrics.mapTo(hashSetOf()) { it.fiber }
                    val extra =
                        CareGlossaryCatalog.fabricGuides.filter { guide ->
                            guide.fiber !in baseFibers &&
                                localizedFabricText[guide.fiber]?.lowercase()?.contains(cleanQuery) == true
                        }
                    baseFabrics + extra
                }
            state.copy(
                glossaryQuery = query,
                filteredSymbols = symbols,
                filteredFabrics = fabrics,
            )
        }
    }

    fun selectGlossaryCategory(category: CareCategory?) {
        localState.update { state ->
            val next = if (state.glossaryCategory == category) null else category
            state.copy(
                glossaryCategory = next,
                filteredSymbols = CareGlossaryCatalog.searchSymbols(state.glossaryQuery, next),
            )
        }
    }

    private fun runComplexAdvisor() {
        val s = localState.value
        val query =
            ComplexStainQuery(
                primaryStain = s.selectedStain,
                secondaryStain = s.secondaryStain,
                primaryFabric = s.selectedFabric,
                secondaryFiber = s.secondaryFiber,
                trims = s.selectedTrims,
            )
        val advice = ComplexStainAdvisor.advise(query)
        localState.update { it.copy(complexAdvice = advice, byokRemoteResult = null, byokRemoteError = null) }
    }

    fun askByokGemini() {
        if (container.entitlementRepository.tier.value != AppTier.PRO) return
        val snapshot = localState.value
        val requestQuery =
            ComplexStainQuery(
                primaryStain = snapshot.selectedStain,
                secondaryStain = snapshot.secondaryStain,
                primaryFabric = snapshot.selectedFabric,
                secondaryFiber = snapshot.secondaryFiber,
                trims = snapshot.selectedTrims,
            )
        viewModelScope.launch {
            val prefs = container.preferencesRepository.getSync()
            if (prefs.byokGeminiKey.isBlank()) return@launch
            localState.update { it.copy(isAskingRemote = true) }
            val result =
                container.complexAdvisorClient.askByokGemini(
                    apiKey = prefs.byokGeminiKey,
                    prompt = ComplexStainAdvisor.buildByokPrompt(requestQuery),
                )
            localState.update { current ->
                val matchesSelection =
                    current.selectedStain == snapshot.selectedStain &&
                        current.selectedFabric == snapshot.selectedFabric &&
                        current.secondaryStain == snapshot.secondaryStain &&
                        current.secondaryFiber == snapshot.secondaryFiber &&
                        current.selectedTrims == snapshot.selectedTrims
                if (matchesSelection) {
                    current.copy(
                        isAskingRemote = false,
                        byokRemoteResult = result.getOrNull(),
                        byokRemoteError =
                        if (result.isFailure) {
                            result.exceptionOrNull()?.message.orEmpty()
                        } else {
                            null
                        },
                    )
                } else {
                    current.copy(isAskingRemote = false)
                }
            }
        }
    }

    companion object {
        internal const val KEY_TAB = "stain_tab"
        internal const val KEY_STAIN = "stain_type"
        internal const val KEY_FABRIC = "stain_fabric"
        internal const val KEY_SECONDARY_STAIN = "stain_secondary"
        internal const val KEY_SECONDARY_FIBER = "stain_secondary_fiber"
        internal const val KEY_TRIMS = "stain_trims"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                StainViewModel(container, extras.createSavedStateHandle()) as T
        }
    }
}

private fun restoreStainState(savedStateHandle: SavedStateHandle, container: AppContainer): StainUiState {
    val tab =
        runCatching { StainTab.valueOf(savedStateHandle.get<String>(StainViewModel.KEY_TAB).orEmpty()) }
            .getOrDefault(StainTab.TRIAGE)
    val stain =
        runCatching { StainType.valueOf(savedStateHandle.get<String>(StainViewModel.KEY_STAIN).orEmpty()) }
            .getOrDefault(StainType.RED_WINE)
    val fabric =
        runCatching { FabricType.valueOf(savedStateHandle.get<String>(StainViewModel.KEY_FABRIC).orEmpty()) }
            .getOrDefault(FabricType.COTTON)
    val secStain =
        savedStateHandle.get<String>(StainViewModel.KEY_SECONDARY_STAIN)?.let { name ->
            runCatching { StainType.valueOf(name) }.getOrNull()
        }
    val secFiber =
        savedStateHandle.get<String>(StainViewModel.KEY_SECONDARY_FIBER)?.let { name ->
            runCatching { Fiber.valueOf(name) }.getOrNull()
        }
    val trims =
        savedStateHandle
            .get<String>(StainViewModel.KEY_TRIMS)
            .orEmpty()
            .split(',')
            .mapNotNull { token -> runCatching { TrimFlag.valueOf(token) }.getOrNull() }
            .toSet()
    return StainUiState(
        activeTab = tab,
        selectedStain = stain,
        selectedFabric = fabric,
        protocol = StainTriageEngine.triage(stain, fabric),
        secondaryStain = secStain,
        secondaryFiber = secFiber,
        selectedTrims = trims,
        supportsByokRemote = container.complexAdvisorClient.supportsByokRemote,
    )
}
