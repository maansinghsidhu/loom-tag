package io.appfactory.loomtag.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.data.preferences.UserPreferences
import io.appfactory.loomtag.data.repository.WardrobeRepository
import io.appfactory.loomtag.domain.wardrobe.WardrobeExportFormatter
import io.appfactory.loomtag.platform.AccountAuthRepository
import io.appfactory.loomtag.platform.AccountState
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.AuthMethod
import io.appfactory.loomtag.platform.BillingPlan
import io.appfactory.loomtag.platform.CloudSyncRepository
import io.appfactory.loomtag.platform.CloudSyncResult
import io.appfactory.loomtag.platform.CloudSyncStatus
import io.appfactory.loomtag.platform.DeleteAccountResult
import io.appfactory.loomtag.platform.EntitlementSource
import io.appfactory.loomtag.platform.ShareExportHelper
import io.appfactory.loomtag.ui.theme.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
}

sealed interface SettingsAction {
    data class ActivatePlan(val plan: BillingPlan) : SettingsAction

    data object RestorePurchases : SettingsAction

    data object DismissReauthChallenge : SettingsAction

    data object ClearStatus : SettingsAction

    data class ImportBackup(val rawJson: String) : SettingsAction

    data class SetTheme(val pref: ThemePreference) : SettingsAction

    data class SetDynamicColor(val enabled: Boolean) : SettingsAction

    data class SetHaptics(val enabled: Boolean) : SettingsAction

    data class SetClahe(val enabled: Boolean) : SettingsAction

    data class SetFahrenheit(val enabled: Boolean) : SettingsAction

    data class SetByokKey(val key: String) : SettingsAction
}

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedPlan: BillingPlan = BillingPlan.YEARLY,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val supportsCloudAccounts: Boolean = false,
    val syncStatus: CloudSyncStatus = CloudSyncStatus(),
    val isCloudSyncSupported: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val garmentCount: Int = 0,
    val supportsByokRemote: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val reauthChallenge: AuthMethod? = null,
    val reauthError: String? = null,
    val statusMessage: String? = null,
)

private data class SettingsInternalStatus(
    val isDeleting: Boolean = false,
    val reauthChallenge: AuthMethod? = null,
    val reauthError: String? = null,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val container: AppContainer,
    private val authRepo: AccountAuthRepository = container.accountAuthRepository,
    private val syncRepo: CloudSyncRepository = container.cloudSyncRepository,
) : ViewModel() {
    private val internalState = MutableStateFlow(SettingsInternalStatus())

    private val accountAndSyncFlow =
        combine(
            authRepo.accountState,
            syncRepo.syncStatus,
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.entitlementRepository.selectedPlan,
        ) { account, sync, tier, source, plan ->
            SettingsBaseSnapshot(account, sync, tier, source, plan)
        }

    val uiState: StateFlow<SettingsUiState> =
        combine(
            accountAndSyncFlow,
            container.preferencesRepository.preferences,
            container.wardrobeRepository.garments,
            internalState,
        ) { base, prefs, garments, internal ->
            SettingsUiState(
                tier = base.tier,
                entitlementSource = base.source,
                selectedPlan = base.plan,
                isBillingLive = container.entitlementRepository.isBillingLive,
                accountState = base.account,
                isFirebaseConfigured = authRepo.isFirebaseConfigured,
                supportsCloudAccounts = authRepo.supportsCloudAccounts,
                syncStatus = base.sync,
                isCloudSyncSupported = syncRepo.isCloudSyncSupported,
                preferences = prefs,
                garmentCount = garments.size,
                supportsByokRemote = container.complexAdvisorClient.supportsByokRemote,
                isDeletingAccount = internal.isDeleting,
                reauthChallenge = internal.reauthChallenge,
                reauthError = internal.reauthError,
                statusMessage = internal.statusMessage,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun dispatch(action: SettingsAction) {
        when (action) {
            is SettingsAction.ActivatePlan ->
                viewModelScope.launch {
                    val message = container.entitlementRepository.activatePlanPreview(action.plan)
                    internalState.update { it.copy(statusMessage = message) }
                }
            SettingsAction.RestorePurchases ->
                viewModelScope.launch {
                    val message = container.entitlementRepository.restorePurchases()
                    internalState.update { it.copy(statusMessage = message) }
                }
            SettingsAction.DismissReauthChallenge ->
                internalState.update { it.copy(reauthChallenge = null, reauthError = null, isDeleting = false) }
            SettingsAction.ClearStatus -> internalState.update { it.copy(statusMessage = null) }
            is SettingsAction.ImportBackup ->
                importWardrobeBackup(viewModelScope, container, internalState, action.rawJson)
            is SettingsAction.SetTheme ->
                viewModelScope.launch { container.preferencesRepository.setThemePreference(action.pref) }
            is SettingsAction.SetDynamicColor ->
                viewModelScope.launch { container.preferencesRepository.setUseDynamicColor(action.enabled) }
            is SettingsAction.SetHaptics ->
                viewModelScope.launch { container.preferencesRepository.setHapticsEnabled(action.enabled) }
            is SettingsAction.SetClahe ->
                viewModelScope.launch { container.preferencesRepository.setClaheEnabled(action.enabled) }
            is SettingsAction.SetFahrenheit ->
                viewModelScope.launch { container.preferencesRepository.setUseFahrenheit(action.enabled) }
            is SettingsAction.SetByokKey -> saveLocalByokKey(viewModelScope, container, internalState, action.key)
        }
    }

    fun toggleProPreview(enabled: Boolean) {
        viewModelScope.launch {
            container.entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
        }
    }

    fun syncNow() {
        val account = authRepo.accountState.value as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            val message =
                when (val result = syncRepo.syncNow(account)) {
                    is CloudSyncResult.Success ->
                        if (result.restoredCount > 0) {
                            "Synced ${result.uploadedCount} cards and restored ${result.restoredCount} from cloud."
                        } else {
                            "Cloud backup updated (${result.uploadedCount} care cards)."
                        }
                    is CloudSyncResult.Failure -> result.message
                }
            internalState.update { it.copy(statusMessage = message) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepo.signOut()
            syncRepo.clearLocalSyncMetadata()
            internalState.update {
                it.copy(
                    reauthChallenge = null,
                    reauthError = null,
                    statusMessage = "Signed out. Your local wardrobe stays safe on this device.",
                )
            }
        }
    }

    fun deleteAccount() {
        val signedIn = authRepo.accountState.value as? AccountState.SignedIn ?: return
        internalState.update { it.copy(isDeleting = true, reauthError = null) }
        viewModelScope.launch {
            val result = authRepo.deleteAccount { syncRepo.deleteAllUserData(signedIn) }
            applyDeleteOutcome(result, syncRepo, internalState)
        }
    }

    fun reauthenticateAndDeleteWithGoogle(activity: Activity?) {
        performReauthAndDelete { authRepo.reauthenticateWithGoogle(activity) }
    }

    fun reauthenticateAndDeleteWithEmail(password: String) {
        performReauthAndDelete { authRepo.reauthenticateWithEmail(password) }
    }

    private fun performReauthAndDelete(reauthBlock: suspend () -> Result<Unit>) {
        internalState.update { it.copy(isDeleting = true, reauthError = null) }
        viewModelScope.launch {
            val reauth = reauthBlock()
            if (reauth.isFailure) {
                internalState.update {
                    it.copy(
                        isDeleting = false,
                        reauthError = reauth.exceptionOrNull()?.message ?: "Sign-in verification failed.",
                    )
                }
            } else {
                val signedIn = authRepo.accountState.value as? AccountState.SignedIn
                val result =
                    if (signedIn == null) {
                        DeleteAccountResult.Deleted
                    } else {
                        authRepo.deleteAccount { syncRepo.deleteAllUserData(signedIn) }
                    }
                applyDeleteOutcome(result, syncRepo, internalState)
            }
        }
    }

    fun exportWardrobeBackup(context: Context) {
        viewModelScope.launch {
            val json = container.wardrobeRepository.exportJson()
            val file = ShareExportHelper.writeCacheFile(context, "loomtag-wardrobe-backup.json", json).getOrNull()
            val launched =
                file != null &&
                    ShareExportHelper.launchFileShare(
                        context = context,
                        file = file,
                        mimeType = "application/json",
                        chooserTitle = "Export LoomTag Wardrobe Backup",
                    )
            val msg =
                when {
                    file == null -> "Could not write backup file."
                    !launched -> "Backup written to cache, but no share app was found."
                    else -> "Opened share sheet for wardrobe JSON backup."
                }
            internalState.update { it.copy(statusMessage = msg) }
        }
    }

    fun clearLocalCache(context: Context) {
        viewModelScope.launch {
            val clearedBytes =
                withContext(Dispatchers.IO) {
                    val exportDir = File(context.cacheDir, "exports")
                    val bytes = folderSizeBytes(exportDir)
                    exportDir.deleteRecursively()
                    bytes
                }
            val kb = (clearedBytes / 1024L).coerceAtLeast(1L)
            val msg =
                if (clearedBytes > 0L) {
                    "Cleared temporary export cache (~$kb KB). Saved wardrobe intact."
                } else {
                    "Cache is already clean. Saved wardrobe intact."
                }
            internalState.update { it.copy(statusMessage = msg) }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(container) as T
        }
    }
}

private data class SettingsBaseSnapshot(
    val account: AccountState,
    val sync: CloudSyncStatus,
    val tier: AppTier,
    val source: EntitlementSource,
    val plan: BillingPlan,
)

private suspend fun applyDeleteOutcome(
    result: DeleteAccountResult,
    syncRepo: CloudSyncRepository,
    internalState: MutableStateFlow<SettingsInternalStatus>,
) {
    when (result) {
        DeleteAccountResult.Deleted -> {
            syncRepo.clearLocalSyncMetadata()
            internalState.update {
                it.copy(
                    isDeleting = false,
                    reauthChallenge = null,
                    reauthError = null,
                    statusMessage = "Account & cloud backups permanently deleted. Returned to offline mode.",
                )
            }
        }
        is DeleteAccountResult.RequiresRecentLogin ->
            internalState.update {
                it.copy(
                    isDeleting = false,
                    reauthChallenge = result.authMethod,
                    reauthError = null,
                    statusMessage = result.message,
                )
            }
        is DeleteAccountResult.Failure ->
            internalState.update {
                it.copy(
                    isDeleting = false,
                    reauthError = result.message,
                    statusMessage = result.message,
                )
            }
    }
}

private fun importWardrobeBackup(
    scope: kotlinx.coroutines.CoroutineScope,
    container: AppContainer,
    internalState: MutableStateFlow<SettingsInternalStatus>,
    rawJson: String,
) {
    scope.launch {
        val tier = container.entitlementRepository.tier.value
        val parsedCount = WardrobeExportFormatter.fromJson(rawJson).size
        val imported = container.wardrobeRepository.importJson(rawJson, tier)
        val msg =
            when {
                imported > 0 && imported < parsedCount ->
                    "Imported $imported of $parsedCount cards (Free limit ${WardrobeRepository.FREE_LIMIT})."
                imported > 0 -> "Imported $imported garment care card(s)."
                parsedCount > 0 ->
                    "Free limit (${WardrobeRepository.FREE_LIMIT} cards) reached. Unlock Pro for unlimited."
                else -> "No valid garment care cards found in backup text."
            }
        internalState.update { it.copy(statusMessage = msg) }
    }
}

private fun saveLocalByokKey(
    scope: kotlinx.coroutines.CoroutineScope,
    container: AppContainer,
    internalState: MutableStateFlow<SettingsInternalStatus>,
    key: String,
) {
    scope.launch {
        container.preferencesRepository.setByokGeminiKey(key.trim())
        val msg =
            if (key.isBlank()) {
                "Removed personal Gemini key from this device."
            } else {
                "Saved personal Gemini key on this device."
            }
        internalState.update { it.copy(statusMessage = msg) }
    }
}

private fun folderSizeBytes(dir: File): Long =
    if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
