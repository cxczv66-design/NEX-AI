package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object GoogleAuthManager {

    private fun resolveDefaultWebClientId(context: Context): String? =
        runCatching { context.getString(R.string.default_web_client_id) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }

    /**
     * Silent auto sign-in at startup using GetGoogleIdOption (one option per GetCredentialRequest).
     */
    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser?) -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (existing != null) {
            onAuthSuccess(existing)
            return
        }
        val clientId = resolveDefaultWebClientId(context)
        if (clientId == null) {
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(context, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    if (authResult.user != null) {
                        onAuthSuccess(authResult.user)
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    /**
     * Interactive Google Sign-In flow using GetSignInWithGoogleOption (one option per request).
     */
    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser?) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = resolveDefaultWebClientId(context)
        if (clientId == null) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }

        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Unable to launch Google Sign-In outside an Activity context.")
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val signedInUser = authResult.user
                    if (signedInUser != null) {
                        onAuthSuccess(signedInUser)
                    } else {
                        onAuthError("Google Sign-In succeeded but Firebase returned no user.")
                    }
                } else {
                    onAuthError("Unexpected credential type returned by Google Sign-In.")
                }
            } catch (e: GetCredentialCancellationException) {
                val detail = e.errorMessage?.toString().orEmpty()
                Log.w("Auth", "Google Sign-In cancelled (type=${e.type}): $detail", e)
                val isUserDismissal = detail.isBlank() ||
                    detail.contains("cancelled by the user", ignoreCase = true) ||
                    detail.contains("canceled by the user", ignoreCase = true)
                if (isUserDismissal) {
                    onAuthCancelled()
                } else {
                    onAuthError(
                        "Google Sign-In did not complete ($detail). Verify the APK SHA-1/SHA-256 " +
                            "fingerprint is registered in Firebase Console."
                    )
                }
            } catch (e: NoCredentialException) {
                Log.w("Auth", "No Google credentials available on device", e)
                onAuthError("No Google account found on this device. Please add a Google account in Settings and try again.")
            } catch (e: GetCredentialUnsupportedException) {
                Log.e("Auth", "Credential Manager unsupported on this device", e)
                onAuthError("Google Sign-In requires updated Google Play Services on this device.")
            } catch (e: GetCredentialException) {
                val detail = e.errorMessage?.toString().orEmpty()
                Log.e("Auth", "Credential Manager error (type=${e.type}): $detail", e)
                val looksLikeShaMismatch = detail.contains("developer", ignoreCase = true) ||
                    detail.contains("10:") ||
                    detail.contains("16:") ||
                    detail.contains("reauth", ignoreCase = true) ||
                    detail.contains("cannot find a matching", ignoreCase = true)
                val message = if (looksLikeShaMismatch) {
                    "Google Sign-In rejected by Google Play Services ($detail). Check that this APK's " +
                        "SHA-1/SHA-256 fingerprint matches Firebase Console."
                } else {
                    detail.ifBlank { e.localizedMessage ?: "Google Sign-In failed." }
                }
                onAuthError(message)
            } catch (e: FirebaseAuthException) {
                Log.e("Auth", "Firebase signInWithCredential failed (${e.errorCode})", e)
                onAuthError(e.localizedMessage ?: "Firebase Google Sign-In failed (${e.errorCode}).")
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
            }
        }
    }

    /**
     * Sign in with Email & Password using Firebase Authentication.
     */
    fun signInWithEmail(
        email: String,
        password: String,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser?) -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            onAuthError("Please enter a valid email and a password of at least 6 characters.")
            return
        }
        scope.launch {
            try {
                val result = Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
                onAuthSuccess(result.user)
            } catch (e: FirebaseAuthException) {
                onAuthError(mapEmailAuthError(e))
            } catch (e: Exception) {
                onAuthError(e.localizedMessage ?: "Sign-in failed. Please try again.")
            }
        }
    }

    /**
     * Create a new account with Email & Password using Firebase Authentication.
     */
    fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser?) -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            onAuthError("Please enter a valid email and a password of at least 6 characters.")
            return
        }
        scope.launch {
            try {
                val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                val user = result.user
                if (user != null && displayName.isNotBlank()) {
                    runCatching {
                        val profile = com.google.firebase.auth.userProfileChangeRequest {
                            this.displayName = displayName.trim()
                        }
                        user.updateProfile(profile).await()
                    }
                }
                onAuthSuccess(user)
            } catch (e: FirebaseAuthException) {
                onAuthError(mapEmailAuthError(e))
            } catch (e: Exception) {
                onAuthError(e.localizedMessage ?: "Account creation failed. Please try again.")
            }
        }
    }

    /**
     * Send a password reset email via Firebase Authentication.
     */
    fun sendPasswordReset(
        email: String,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            onError("Enter your email address first to receive a password reset link.")
            return
        }
        scope.launch {
            try {
                Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
                onSuccess()
            } catch (e: FirebaseAuthException) {
                onError(mapEmailAuthError(e))
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Could not send password reset email.")
            }
        }
    }

    /**
     * NonCancellable teardown: clear Credential Manager state before signing out of Firebase Auth.
     */
    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onBeforeAuthSignOut: suspend () -> Unit = {},
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    onBeforeAuthSignOut()
                } catch (e: Exception) {
                    Log.w("Auth", "Pre-signout cleanup notice: ${e.message}")
                }
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onSignOutComplete()
                }
            }
        }
    }

    /**
     * Delete authenticated Firebase user (if signed in) and clear credentials.
     */
    fun deleteAccount(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onBeforeDelete: suspend () -> Unit = {},
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    onBeforeDelete()
                    val user = runCatching { Firebase.auth.currentUser }.getOrNull()
                    if (user != null) {
                        user.delete().await()
                    }
                    runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                    onComplete()
                } catch (e: Exception) {
                    onError(e.localizedMessage ?: "Account deletion requires recent authentication. Signed out locally.")
                    runCatching { Firebase.auth.signOut() }
                    onComplete()
                }
            }
        }
    }

    private fun mapEmailAuthError(e: FirebaseAuthException): String = when (e.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/password sign-in is disabled on this project. Use Continue with Google instead."
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password."
        "ERROR_USER_NOT_FOUND" -> "No account found with that email. Try Sign up."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists."
        "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
        else -> e.localizedMessage ?: "Authentication error (${e.errorCode})."
    }
}
