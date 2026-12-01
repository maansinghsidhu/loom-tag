package io.appfactory.loomtag.ui.screens.stain

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareGlossaryCatalog
import io.appfactory.loomtag.domain.care.CareSymbol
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
    val isAskingRemote: Boolean = false,
    val supportsByokRemote: Boolean = false,
    val byokKeyPresent: Boolean = false,
)

sealed interface StainAction {
    data class SetTab(val tab: StainTab) : StainAction

    data class SetSecondaryStain(val stain: StainType?) : StainAction

    data class SetSecondaryFiber(val fiber: Fiber?) : StainAction

    data class ToggleTrimFlag(val flag: TrimFlag) : StainAction

    data object RunComplexAdvisor : StainAction
}

class StainViewModel(private val container: AppContainer) : ViewModel() {
    private val localState =
        MutableStateFlow(
            StainUiState(supportsByokRemote = container.complexAdvisorClient.supportsByokRemote),
        )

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
                    state.activeTimerStepIndex
                }
            state.copy(
                tier = tier,
                activeTimerStepIndex = timerStep,
                byokKeyPresent = prefs.byokGeminiKey.isNotBlank(),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StainUiState(),
        )

    fun dispatch(action: StainAction) {
        when (action) {
            is StainAction.SetTab -> localState.update { it.copy(activeTab = action.tab) }
            is StainAction.SetSecondaryStain -> localState.update { it.copy(secondaryStain = action.stain) }
            is StainAction.SetSecondaryFiber -> localState.update { it.copy(secondaryFiber = action.fiber) }
            is StainAction.ToggleTrimFlag ->
                localState.update { state ->
                    val next =
                        if (action.flag in state.selectedTrims) {
                            state.selectedTrims - action.flag
                        } else {
                            state.selectedTrims + action.flag
                        }
                    state.copy(selectedTrims = next)
                }
            StainAction.RunComplexAdvisor -> runComplexAdvisor()
        }
    }

    fun selectStain(stain: StainType) {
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
                stepTitle = step.title,
                stepDetail = step.detail,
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

    fun updateGlossarySearch(query: String) {
        localState.update { state ->
            state.copy(
                glossaryQuery = query,
                filteredSymbols = CareGlossaryCatalog.searchSymbols(query, state.glossaryCategory),
                filteredFabrics = CareGlossaryCatalog.searchFabrics(query),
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
        localState.update { it.copy(complexAdvice = advice, byokRemoteResult = null) }
    }

    fun askByokGemini() {
        val s = localState.value
        viewModelScope.launch {
            val prefs = container.preferencesRepository.getSync()
            if (prefs.byokGeminiKey.isBlank()) return@launch
            localState.update { it.copy(isAskingRemote = true) }
            val query =
                ComplexStainQuery(
                    primaryStain = s.selectedStain,
                    secondaryStain = s.secondaryStain,
                    primaryFabric = s.selectedFabric,
                    secondaryFiber = s.secondaryFiber,
                    trims = s.selectedTrims,
                )
            val result =
                container.complexAdvisorClient.askByokGemini(
                    apiKey = prefs.byokGeminiKey,
                    prompt = ComplexStainAdvisor.buildByokPrompt(query),
                )
            localState.update {
                it.copy(
                    isAskingRemote = false,
                    byokRemoteResult = result.getOrElse { err -> "BYOK error: ${err.message}" },
                )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = StainViewModel(container) as T
        }
    }
}
