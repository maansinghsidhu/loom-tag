package io.appfactory.loomtag.ui.screens.auth

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.R
import io.appfactory.loomtag.platform.AccountState
import io.appfactory.loomtag.ui.components.LocalizedText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { SIGN_IN, CREATE_ACCOUNT }

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val supportsCloudAccounts: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val errorMessage: String? = null,
    val errorText: LocalizedText? = null,
    val infoMessage: String? = null,
    val infoText: LocalizedText? = null,
    val authCompleted: Boolean = false,
)

class AuthViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val localState = MutableStateFlow(restoreAuthState(savedStateHandle, container))

    val uiState: StateFlow<AuthUiState> =
        combine(
            localState,
            container.accountAuthRepository.accountState,
        ) { state, account ->
            state.copy(
                accountState = account,
                supportsCloudAccounts = container.accountAuthRepository.supportsCloudAccounts,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = localState.value,
        )

    fun setMode(mode: AuthMode) {
        savedStateHandle[KEY_MODE] = mode.name
        localState.update {
            it.copy(mode = mode, errorMessage = null, errorText = null, infoMessage = null, infoText = null)
        }
    }

    fun updateDisplayName(name: String) {
        val clean = name.take(80)
        savedStateHandle[KEY_NAME] = clean
        localState.update { it.copy(displayName = clean, errorMessage = null, errorText = null) }
    }

    fun updateEmail(email: String) {
        val clean = email.take(120)
        savedStateHandle[KEY_EMAIL] = clean
        localState.update { it.copy(email = clean, errorMessage = null, errorText = null) }
    }

    fun updatePassword(password: String) {
        localState.update { it.copy(password = password.take(128), errorMessage = null, errorText = null) }
    }

    fun togglePasswordVisibility() {
        localState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun continueWithGoogle(activity: Activity?) {
        localState.update {
            it.copy(isSubmitting = true, errorMessage = null, errorText = null, infoMessage = null, infoText = null)
        }
        viewModelScope.launch {
            val result = container.accountAuthRepository.signInWithGoogle(activity)
            result.fold(
                onSuccess = { signedIn ->
                    container.cloudSyncRepository.syncNow(signedIn)
                    localState.update { it.copy(isSubmitting = false, authCompleted = true) }
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Google Sign-In could not complete.",
                            errorText = err.message?.let { null } ?: LocalizedText(R.string.auth_err_google_failed),
                        )
                    }
                },
            )
        }
    }

    fun saveOfflineProfile() {
        val current = localState.value
        localState.update {
            it.copy(isSubmitting = true, errorMessage = null, errorText = null, infoMessage = null, infoText = null)
        }
        viewModelScope.launch {
            val result =
                container.accountAuthRepository.createAccountWithEmail(
                    displayName = current.displayName,
                    email = "",
                    password = "",
                )
            result.fold(
                onSuccess = {
                    localState.update { it.copy(isSubmitting = false, authCompleted = true) }
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Could not save local profile.",
                        )
                    }
                },
            )
        }
    }

    fun submitEmailAuth() {
        val current = localState.value
        val cleanEmail = current.email.trim()
        val validationError = validateCredentials(current.mode, cleanEmail, current.password)
        if (validationError != null) {
            localState.update {
                it.copy(errorMessage = validationError.first, errorText = validationError.second)
            }
            return
        }
        localState.update {
            it.copy(isSubmitting = true, errorMessage = null, errorText = null, infoMessage = null, infoText = null)
        }
        viewModelScope.launch {
            val result =
                if (current.mode == AuthMode.SIGN_IN) {
                    container.accountAuthRepository.signInWithEmail(cleanEmail, current.password)
                } else {
                    container.accountAuthRepository.createAccountWithEmail(
                        displayName = current.displayName,
                        email = cleanEmail,
                        password = current.password,
                    )
                }
            result.fold(
                onSuccess = { signedIn ->
                    container.cloudSyncRepository.syncNow(signedIn)
                    localState.update { it.copy(isSubmitting = false, password = "", authCompleted = true) }
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Authentication could not complete.",
                            errorText = err.message?.let { null } ?: LocalizedText(R.string.auth_err_auth_failed),
                        )
                    }
                },
            )
        }
    }

    fun sendPasswordReset(targetEmail: String) {
        val cleanEmail = targetEmail.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains('@')) {
            localState.update {
                it.copy(
                    errorMessage = "Enter your email address to reset your password.",
                    errorText = LocalizedText(R.string.auth_err_reset_email),
                )
            }
            return
        }
        localState.update {
            it.copy(isSubmitting = true, errorMessage = null, errorText = null, infoMessage = null, infoText = null)
        }
        viewModelScope.launch {
            val result = container.accountAuthRepository.sendPasswordReset(cleanEmail)
            localState.update { state ->
                result.fold(
                    onSuccess = {
                        state.copy(
                            isSubmitting = false,
                            infoMessage = "Password reset link sent to $cleanEmail (check inbox or spam).",
                            infoText = LocalizedText(R.string.auth_info_reset_sent, listOf(cleanEmail)),
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Could not send password reset email.",
                            errorText = err.message?.let { null } ?: LocalizedText(R.string.auth_err_reset_failed),
                        )
                    },
                )
            }
        }
    }

    fun consumeCompletion() {
        localState.update { it.copy(authCompleted = false) }
    }

    private fun validateCredentials(mode: AuthMode, email: String, password: String): Pair<String, LocalizedText>? =
        when {
            email.isEmpty() || !email.contains('@') || !email.substringAfter('@').contains('.') ->
                "Enter a valid email address." to LocalizedText(R.string.auth_err_invalid_email)
            password.isBlank() ->
                "Enter your password." to LocalizedText(R.string.auth_err_empty_password)
            mode == AuthMode.CREATE_ACCOUNT && password.length < 6 ->
                "Choose a password with at least 6 characters." to LocalizedText(R.string.auth_err_short_password)
            else -> null
        }

    companion object {
        internal const val KEY_MODE = "auth_mode"
        internal const val KEY_NAME = "auth_name"
        internal const val KEY_EMAIL = "auth_email"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                AuthViewModel(container, extras.createSavedStateHandle()) as T
        }
    }
}

private fun restoreAuthState(savedStateHandle: SavedStateHandle, container: AppContainer): AuthUiState {
    val mode =
        runCatching { AuthMode.valueOf(savedStateHandle.get<String>(AuthViewModel.KEY_MODE).orEmpty()) }
            .getOrDefault(AuthMode.SIGN_IN)
    return AuthUiState(
        mode = mode,
        displayName = savedStateHandle.get<String>(AuthViewModel.KEY_NAME).orEmpty(),
        email = savedStateHandle.get<String>(AuthViewModel.KEY_EMAIL).orEmpty(),
        supportsCloudAccounts = container.accountAuthRepository.supportsCloudAccounts,
        isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
    )
}
