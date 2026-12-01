package io.appfactory.loomtag.ui.screens.settings

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.data.preferences.UserPreferences
import io.appfactory.loomtag.platform.AccountState
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.EntitlementSource
import io.appfactory.loomtag.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val supportsByokRemote: Boolean = false,
    val statusMessage: String? = null,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.accountAuthRepository.accountState,
            container.preferencesRepository.preferences,
            statusMessage,
        ) { tier, source, account, prefs, status ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                isBillingLive = container.entitlementRepository.isBillingLive,
                accountState = account,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                preferences = prefs,
                supportsByokRemote = container.complexAdvisorClient.supportsByokRemote,
                statusMessage = status,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun toggleProPreview(enabled: Boolean) {
        viewModelScope.launch {
            container.entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
        }
    }

    fun signIn(activity: Activity?) {
        viewModelScope.launch {
            val result = container.accountAuthRepository.signIn(activity)
            statusMessage.value =
                result.fold(
                    onSuccess = { "Signed in as ${it.displayName} (${it.provider})." },
                    onFailure = { "Sign-in unavailable: ${it.localizedMessage ?: "error"}" },
                )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            statusMessage.value = "Signed out."
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { container.preferencesRepository.setThemePreference(pref) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setByokKey(key: String) {
        viewModelScope.launch {
            container.preferencesRepository.setByokGeminiKey(key.trim())
            statusMessage.value = if (key.isBlank()) "Cleared BYOK key." else "Saved BYOK Gemini key locally."
        }
    }

    fun clearStatus() {
        statusMessage.update { null }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(container) as T
        }
    }
}
