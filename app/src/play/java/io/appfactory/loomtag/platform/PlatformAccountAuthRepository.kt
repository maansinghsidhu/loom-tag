package io.appfactory.loomtag.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import io.appfactory.loomtag.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicLong

/**
 * Play-flavor tenant-isolated Firebase Auth + Credential Manager Google Sign-In repository.
 * Enforces [BuildConfig.FIREBASE_TENANT_ID] (`loom-tag-hk233`) on every Firebase Auth call and
 * falls back cleanly to a Local Preview session when `google-services.json` is absent in CI.
 */
class PlatformAccountAuthRepository(private val context: Context) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val supportsCloudAccounts: Boolean = true

    private val lastAuthEpochMs = AtomicLong(0L)

    private val isRobolectric: Boolean
        get() = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private fun resolveWebClientId(): String {
        val configured = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        val resId =
            if (configured.isNotEmpty()) {
                0
            } else {
                context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            }
        return when {
            configured.isNotEmpty() -> configured
            resId != 0 -> context.getString(resId).trim()
            else -> ""
        }
    }

    override val isFirebaseConfigured: Boolean
        get() = !isRobolectric &&
            BuildConfig.FIREBASE_TENANT_ID.isNotBlank() &&
            FirebaseApp.getApps(context).isNotEmpty()

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        check(configuredTenantId.isNotEmpty()) { "FIREBASE_TENANT_ID must be configured for Play flavor." }
        if (tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    init {
        if (isFirebaseConfigured) {
            runCatching { tenantAuth().currentUser }.getOrNull()?.let { user ->
                _accountState.value = user.toSignedInState()
                user.metadata?.lastSignInTimestamp?.takeIf { it > 0L }?.let { lastAuthEpochMs.set(it) }
            }
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val webClientId = resolveWebClientId()
        return when {
            !isFirebaseConfigured || activity == null ->
                enterPreviewSession(
                    uid = "preview-google-user",
                    displayName = "LoomTag Preview",
                    email = "preview@loomtag.local",
                    provider = "Google Sign-In (Preview)",
                    method = AuthMethod.GOOGLE,
                )
            webClientId.isBlank() ->
                Result.failure(
                    IllegalStateException(
                        "Google Sign-In needs an OAuth client configured. Use Email & Password or Continue Offline.",
                    ),
                )
            else -> performCredentialGoogleSignIn(activity, webClientId)
        }
    }

    private suspend fun performCredentialGoogleSignIn(
        activity: Activity,
        webClientId: String,
    ): Result<AccountState.SignedIn> = try {
        val googleCred = requestGoogleIdCredential(activity, webClientId)
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
        val user = checkNotNull(authResult.user)
        lastAuthEpochMs.set(System.currentTimeMillis())
        val signedIn = user.toSignedInState(fallbackName = googleCred.displayName, fallbackEmail = googleCred.id)
        _accountState.value = signedIn
        Result.success(signedIn)
    } catch (e: GetCredentialException) {
        Log.w(TAG, "Credential Manager sign-in failed", e)
        Result.failure(IllegalStateException(FirebaseErrorMapper.authMessage(e, "Google Sign-In failed.")))
    } catch (e: GoogleIdTokenParsingException) {
        Log.w(TAG, "Google ID token parsing failed", e)
        Result.failure(IllegalStateException("Google Sign-In returned an invalid credential token."))
    } catch (e: FirebaseException) {
        Log.w(TAG, "Firebase Google sign-in failed", e)
        Result.failure(IllegalStateException(FirebaseErrorMapper.authMessage(e, "Google Sign-In failed.")))
    } catch (e: IllegalStateException) {
        Log.w(TAG, "Google sign-in returned no user", e)
        Result.failure(IllegalStateException("Google Sign-In could not complete."))
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val validationError = validateEmailPassword(cleanEmail, password, requireLength = false)
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !isFirebaseConfigured ->
                enterPreviewSession(
                    uid = "preview-email-user",
                    displayName = cleanEmail.substringBefore('@').ifBlank { "LoomTag Member" },
                    email = cleanEmail,
                    provider = "Email & Password (Preview)",
                    method = AuthMethod.EMAIL_PASSWORD,
                )
            else -> performFirebaseEmailSignIn(cleanEmail, password)
        }
    }

    private suspend fun performFirebaseEmailSignIn(email: String, password: String): Result<AccountState.SignedIn> =
        try {
            val authResult = tenantAuth().signInWithEmailAndPassword(email, password).await()
            val user = checkNotNull(authResult.user)
            lastAuthEpochMs.set(System.currentTimeMillis())
            val signedIn = user.toSignedInState(fallbackEmail = email)
            _accountState.value = signedIn
            Result.success(signedIn)
        } catch (e: FirebaseException) {
            Log.w(TAG, "Email sign-in failed", e)
            Result.failure(IllegalStateException(FirebaseErrorMapper.authMessage(e, "Could not sign in.")))
        }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(MAX_DISPLAY_NAME_LEN)
        val validationError = validateEmailPassword(cleanEmail, password, requireLength = true)
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !isFirebaseConfigured ->
                enterPreviewSession(
                    uid = "preview-email-user",
                    displayName = cleanName.ifEmpty { cleanEmail.substringBefore('@') },
                    email = cleanEmail,
                    provider = "Email & Password (Preview)",
                    method = AuthMethod.EMAIL_PASSWORD,
                )
            else -> performFirebaseCreateAccount(cleanName, cleanEmail, password)
        }
    }

    private suspend fun performFirebaseCreateAccount(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = try {
        val authResult = tenantAuth().createUserWithEmailAndPassword(email, password).await()
        val user = checkNotNull(authResult.user)
        if (displayName.isNotEmpty()) {
            val request = UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
            runCatching { user.updateProfile(request).await() }
        }
        lastAuthEpochMs.set(System.currentTimeMillis())
        val signedIn = user.toSignedInState(fallbackName = displayName.ifEmpty { null }, fallbackEmail = email)
        _accountState.value = signedIn
        Result.success(signedIn)
    } catch (e: FirebaseException) {
        Log.w(TAG, "Create account failed", e)
        Result.failure(IllegalStateException(FirebaseErrorMapper.authMessage(e, "Could not create account.")))
    }

    override suspend fun saveLocalProfile(displayName: String): Result<AccountState.SignedIn> {
        val cleanName = displayName.trim().take(MAX_DISPLAY_NAME_LEN).ifEmpty { "Local Profile" }
        return enterPreviewSession(
            uid = "local-profile",
            displayName = cleanName,
            email = "Stored on this device only",
            provider = "Offline Profile",
            method = AuthMethod.LOCAL,
        )
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        return when {
            !isValidEmail(cleanEmail) -> Result.failure(IllegalArgumentException("Enter a valid email address first."))
            !isFirebaseConfigured -> Result.success(Unit)
            else ->
                try {
                    tenantAuth().sendPasswordResetEmail(cleanEmail).await()
                    Result.success(Unit)
                } catch (e: FirebaseException) {
                    Log.w(TAG, "Password reset failed", e)
                    Result.failure(
                        IllegalStateException(FirebaseErrorMapper.authMessage(e, "Could not send reset email.")),
                    )
                }
        }
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        val webClientId = resolveWebClientId()
        return when {
            !isFirebaseConfigured || activity == null -> {
                lastAuthEpochMs.set(System.currentTimeMillis())
                Result.success(Unit)
            }
            user == null -> Result.failure(IllegalStateException("No active account session found."))
            webClientId.isBlank() -> Result.failure(IllegalStateException("Google Sign-In setup is unavailable."))
            else ->
                try {
                    val googleCred = requestGoogleIdCredential(activity, webClientId)
                    reauthenticateUser(user, GoogleAuthProvider.getCredential(googleCred.idToken, null))
                } catch (e: GetCredentialException) {
                    Result.failure(IllegalStateException(FirebaseErrorMapper.authMessage(e, "Verification cancelled.")))
                } catch (_: GoogleIdTokenParsingException) {
                    Result.failure(IllegalStateException("Google verification returned an invalid token."))
                }
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        val email = user?.email.orEmpty()
        return when {
            password.isBlank() -> Result.failure(IllegalArgumentException("Enter your password to verify."))
            !isFirebaseConfigured -> {
                lastAuthEpochMs.set(System.currentTimeMillis())
                Result.success(Unit)
            }
            user == null -> Result.failure(IllegalStateException("No active account session found."))
            email.isBlank() -> Result.failure(IllegalStateException("This account has no email password."))
            else -> reauthenticateUser(user, EmailAuthProvider.getCredential(email, password))
        }
    }

    override suspend fun signOut() {
        if (isFirebaseConfigured) {
            runCatching { tenantAuth().signOut() }
        }
        lastAuthEpochMs.set(0L)
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        val liveUser = if (isFirebaseConfigured) tenantAuth().currentUser else null
        return when {
            current == null -> DeleteAccountResult.Deleted
            current.isPreviewSession || !isFirebaseConfigured ->
                deletePreviewSession(current.uid, onBeforeDeleteAuthUser)
            liveUser == null -> {
                _accountState.value = AccountState.SignedOut
                DeleteAccountResult.Deleted
            }
            else -> deleteLiveFirebaseAccount(liveUser, onBeforeDeleteAuthUser)
        }
    }

    private suspend fun deletePreviewSession(
        uid: String,
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val cleanup = onBeforeDeleteAuthUser(uid)
        return if (cleanup.isFailure) {
            DeleteAccountResult.Failure("Could not clear local backup metadata.")
        } else {
            lastAuthEpochMs.set(0L)
            _accountState.value = AccountState.SignedOut
            DeleteAccountResult.Deleted
        }
    }

    private suspend fun deleteLiveFirebaseAccount(
        user: FirebaseUser,
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val method = user.primaryAuthMethod()
        if (!hasRecentAuthentication(user)) {
            return DeleteAccountResult.RequiresRecentLogin(
                authMethod = method,
                message = "Please verify your ${method.label} sign-in before deleting your account.",
            )
        }
        val cloudCleanup = onBeforeDeleteAuthUser(user.uid)
        return if (cloudCleanup.isFailure) {
            DeleteAccountResult.Failure(
                cloudCleanup.exceptionOrNull()?.message
                    ?: "Could not remove your cloud backups yet. Try again when online.",
            )
        } else {
            finishFirebaseUserDeletion(user, method)
        }
    }

    private suspend fun finishFirebaseUserDeletion(user: FirebaseUser, method: AuthMethod): DeleteAccountResult = try {
        user.delete().await()
        lastAuthEpochMs.set(0L)
        _accountState.value = AccountState.SignedOut
        DeleteAccountResult.Deleted
    } catch (e: FirebaseAuthRecentLoginRequiredException) {
        Log.w(TAG, "Recent login required for user.delete()", e)
        DeleteAccountResult.RequiresRecentLogin(
            authMethod = method,
            message = "Please verify your ${method.label} sign-in to complete account deletion.",
        )
    } catch (e: FirebaseException) {
        Log.w(TAG, "Firebase user deletion failed", e)
        DeleteAccountResult.Failure(FirebaseErrorMapper.authMessage(e, "Could not delete account right now."))
    }

    private suspend fun reauthenticateUser(user: FirebaseUser, credential: AuthCredential): Result<Unit> = try {
        user.reauthenticate(credential).await()
        lastAuthEpochMs.set(System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: FirebaseException) {
        Log.w(TAG, "Reauthentication failed", e)
        Result.failure(IllegalStateException(FirebaseErrorMapper.authMessage(e, "Could not verify your sign-in.")))
    }

    private suspend fun requestGoogleIdCredential(activity: Activity, webClientId: String): GoogleIdTokenCredential {
        val credentialManager = CredentialManager.create(activity)
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val response =
            try {
                credentialManager.getCredential(activity, request)
            } catch (_: NoCredentialException) {
                val fallbackOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                val fallbackRequest = GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
                credentialManager.getCredential(activity, fallbackRequest)
            }
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    private fun hasRecentAuthentication(user: FirebaseUser): Boolean {
        val latest = maxOf(lastAuthEpochMs.get(), user.metadata?.lastSignInTimestamp ?: 0L)
        return latest > 0L && (System.currentTimeMillis() - latest) <= RECENT_AUTH_WINDOW_MS
    }

    private fun enterPreviewSession(
        uid: String,
        displayName: String,
        email: String,
        provider: String,
        method: AuthMethod,
    ): Result<AccountState.SignedIn> {
        lastAuthEpochMs.set(System.currentTimeMillis())
        val preview =
            AccountState.SignedIn(
                uid = uid,
                displayName = displayName,
                email = email,
                provider = provider,
                isPreviewSession = true,
                authMethod = method,
            )
        _accountState.value = preview
        return Result.success(preview)
    }

    private fun FirebaseUser.toSignedInState(
        fallbackName: String? = null,
        fallbackEmail: String? = null,
    ): AccountState.SignedIn {
        val method = primaryAuthMethod()
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: fallbackEmail.orEmpty()
        val resolvedName =
            displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName?.takeIf { it.isNotBlank() }
                ?: resolvedEmail.substringBefore('@').ifBlank { "LoomTag Member" }
        val providerLabel = if (method == AuthMethod.GOOGLE) "Google" else "Email"
        return AccountState.SignedIn(
            uid = uid,
            displayName = resolvedName,
            email = resolvedEmail,
            provider = providerLabel,
            isPreviewSession = false,
            authMethod = method,
        )
    }

    private fun FirebaseUser.primaryAuthMethod(): AuthMethod =
        if (providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) {
            AuthMethod.GOOGLE
        } else {
            AuthMethod.EMAIL_PASSWORD
        }

    private fun validateEmailPassword(email: String, password: String, requireLength: Boolean): String? = when {
        !isValidEmail(email) -> "Enter a valid email address."
        password.isBlank() -> "Enter your password."
        requireLength && password.length < MIN_PASSWORD_LEN -> "Password must be at least 6 characters."
        else -> null
    }

    private fun isValidEmail(email: String): Boolean =
        email.isNotEmpty() && email.contains('@') && email.substringAfter('@').contains('.')

    private companion object {
        const val TAG = "PlatformAccountAuth"
        const val MAX_DISPLAY_NAME_LEN = 80
        const val MIN_PASSWORD_LEN = 6
        const val RECENT_AUTH_WINDOW_MS = 4 * 60 * 1_000L
    }
}
