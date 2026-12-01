package io.appfactory.loomtag.platform

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * Translates Firebase Auth, Firestore, and Credential Manager failures into plain-English
 * messages with zero raw class names or stack details.
 */
internal object FirebaseErrorMapper {
    fun authMessage(error: Throwable, fallback: String): String = when (error) {
        is GetCredentialCancellationException -> "Sign-in was cancelled."
        is NoCredentialException -> "No Google account is ready on this device. Try Email & Password instead."
        is GetCredentialException -> "Google Sign-In could not complete. Check your device account and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in before continuing."
        is FirebaseAuthWeakPasswordException -> "Choose a stronger password with at least 6 characters."
        is FirebaseAuthInvalidCredentialsException -> "That email or password does not match our records."
        is FirebaseAuthInvalidUserException -> "No account matches that email address."
        is FirebaseAuthUserCollisionException -> "An account already exists with this email. Try signing in instead."
        is FirebaseNetworkException -> "You appear to be offline. Connect to the internet and try again."
        is FirebaseAuthException -> mapAuthErrorCode(error.errorCode, fallback)
        else -> error.message?.takeIf { it.isNotBlank() && !it.contains("Exception") } ?: fallback
    }

    fun firestoreMessage(error: Throwable, fallback: String): String = when (error) {
        is FirebaseFirestoreException ->
            when (error.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                -> "Cloud sync is unreachable right now. Your local wardrobe stays safe."
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
                FirebaseFirestoreException.Code.UNAUTHENTICATED,
                -> "Your session needs to sign in again before syncing with the cloud."
                else -> fallback
            }
        is FirebaseNetworkException -> "You appear to be offline. Your local wardrobe stays safe."
        else -> fallback
    }

    private fun mapAuthErrorCode(code: String, fallback: String): String = when (code) {
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait a moment and try again."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method is not enabled yet."
        "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
        else -> fallback
    }
}
