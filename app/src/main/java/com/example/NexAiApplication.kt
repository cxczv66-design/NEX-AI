package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class NexAiApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        val initializedApp = runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            } else {
                FirebaseApp.getInstance()
            }
        }.onFailure { error ->
            Log.e(TAG, "Firebase initialization threw an exception.", error)
        }.getOrNull()

        if (initializedApp == null) {
            Log.e(
                TAG,
                "Default FirebaseApp was not initialized. Verify app/google-services.json is present " +
                    "for packageName=$packageName and com.google.gms.google-services plugin is applied."
            )
            return
        }

        // App Check (DebugAppCheckProviderFactory in debug / RecaptchaAppCheckProviderFactory in release)
        // is installed in MainActivity.onCreate() via configureAppCheck(this, intent) before UI/ViewModels
        // so launch Intent extras (FIREBASE_APPCHECK_DEBUG_TOKEN) are persisted synchronously first.
        val webClientId = runCatching { getString(R.string.default_web_client_id) }.getOrNull()
        if (webClientId.isNullOrBlank()) {
            Log.w(
                TAG,
                "R.string.default_web_client_id is missing. Ensure a Web (client_type 3) OAuth client " +
                    "is configured in Firebase Console and included in app/google-services.json."
            )
        }
    }

    companion object {
        private const val TAG = "NexAiApplication"
    }
}
