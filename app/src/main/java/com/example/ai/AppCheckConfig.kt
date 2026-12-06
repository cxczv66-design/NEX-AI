package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var appCheckConfigured = false

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext
        val firebaseApp = if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        } else {
            FirebaseApp.getInstance()
        }
        if (firebaseApp == null) {
            Log.e(TAG, "Cannot configure App Check because FirebaseApp failed to initialize.")
            return
        }

        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
        if (appCheckConfigured && debugToken.isNullOrEmpty()) {
            return
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = firebaseApp.persistenceKey
            val prefs = appContext.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            if (!debugToken.isNullOrEmpty()) {
                // Synchronous commit() ensures the debug secret is persisted before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured from Intent extra.")
            }

            val appCheck = FirebaseAppCheck.getInstance()
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheckConfigured = true

            val currentSecret = prefs.getString(DEBUG_SECRET_KEY, null)
            if (!currentSecret.isNullOrBlank()) {
                Log.i(TAG, "Firebase App Check Debug Token (register in Firebase Console): $currentSecret")
            } else {
                Log.i(
                    TAG,
                    "DebugAppCheckProviderFactory installed. Check Logcat for 'DebugAppCheckProvider' " +
                        "to copy the generated Debug Token into Firebase Console -> App Check."
                )
            }
            appCheck.getAppCheckToken(false)
                .addOnSuccessListener {
                    val resolvedSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                    if (!resolvedSecret.isNullOrBlank()) {
                        Log.i(TAG, "Active App Check Debug Token: $resolvedSecret")
                    }
                }
                .addOnFailureListener { error ->
                    val resolvedSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                    if (!resolvedSecret.isNullOrBlank()) {
                        Log.i(TAG, "Register this App Check Debug Token in Firebase Console: $resolvedSecret")
                    }
                    Log.w(TAG, "App Check debug token validation failed: ${error.message}")
                }
        } else {
            val resId = appContext.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                appContext.packageName
            )
            if (resId != 0) {
                val siteKey = appContext.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckConfigured = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
