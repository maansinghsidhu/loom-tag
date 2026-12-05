package io.appfactory.loomtag.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAccounts: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud sign-in is disabled in the offline FOSS build."))

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        activateLocalProfile(email)

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = activateLocalProfile(displayName.ifBlank { email })

    override suspend fun saveLocalProfile(displayName: String): Result<AccountState.SignedIn> =
        activateLocalProfile(displayName)

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Password reset is not applicable offline."))

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        if (current != null) {
            onBeforeDeleteAuthUser(current.uid)
        }
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Deleted
    }

    private fun activateLocalProfile(label: String): Result<AccountState.SignedIn> {
        val cleanName = label.trim().ifEmpty { "Local Profile" }
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = cleanName,
                email = "Stored on this device only",
                provider = "Offline Profile",
                isPreviewSession = true,
                authMethod = AuthMethod.LOCAL,
            )
        _accountState.value = local
        return Result.success(local)
    }
}
