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
}
