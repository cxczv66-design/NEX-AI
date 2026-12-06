package com.example

import android.app.Application
import android.util.Log
import com.example.ai.configureAppCheck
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

        configureAppCheck(this, null)

        val webClientResId = resources.getIdentifier("default_web_client_id", "string", packageName)
        if (webClientResId == 0 || getString(webClientResId).isBlank()) {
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
