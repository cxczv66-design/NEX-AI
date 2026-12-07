package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.ai.AiProviderId
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM vault for storing personal API keys.
 * API keys are encrypted at rest and never written to logs or plain text files.
 */
class ApiKeyVault(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val vaultLock = Any()

    @Volatile
    private var _corruptedProviders: Set<AiProviderId> = emptySet()

    val corruptedProviders: Set<AiProviderId>
        get() = _corruptedProviders

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveApiKey(providerId: AiProviderId, apiKey: String) {
        val sanitized = apiKey.replace("\r", "").replace("\n", "").trim()
        if (sanitized.isEmpty()) {
            removeApiKey(providerId)
            return
        }
        synchronized(vaultLock) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(sanitized.toByteArray(Charsets.UTF_8))
            val encoded = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(encrypted, Base64.NO_WRAP)
            prefs.edit().putString(keyPref(providerId), encoded).commit()
            _corruptedProviders = _corruptedProviders - providerId
        }
    }

    fun getApiKey(providerId: AiProviderId): String {
        val raw = synchronized(vaultLock) { prefs.getString(keyPref(providerId), null) } ?: return ""
        if (raw.isBlank()) return ""
        return try {
            val parts = raw.split(":")
            if (parts.size != 2) {
                markCorrupted(providerId)
                return ""
            }
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherText = Base64.decode(parts[1], Base64.NO_WRAP)
            val decrypted = synchronized(vaultLock) {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
                String(cipher.doFinal(cipherText), Charsets.UTF_8)
            }
            _corruptedProviders = _corruptedProviders - providerId
            decrypted.replace("\r", "").replace("\n", "").trim()
        } catch (_: Exception) {
            // Keystore key invalidated (e.g. restored backup on new device or security reset)
            markCorrupted(providerId)
            ""
        }
    }

    private fun markCorrupted(providerId: AiProviderId) {
        synchronized(vaultLock) {
            _corruptedProviders = _corruptedProviders + providerId
        }
    }

    fun acknowledgeCorruptedKeys() {
        synchronized(vaultLock) {
            _corruptedProviders.forEach { provider ->
                prefs.edit().remove(keyPref(provider)).apply()
            }
            _corruptedProviders = emptySet()
        }
    }

    fun hasApiKey(providerId: AiProviderId): Boolean = getApiKey(providerId).isNotBlank()

    fun removeApiKey(providerId: AiProviderId) {
        synchronized(vaultLock) {
            prefs.edit().remove(keyPref(providerId)).commit()
            _corruptedProviders = _corruptedProviders - providerId
        }
    }

    fun clearAllKeys() {
        synchronized(vaultLock) {
            prefs.edit().clear().commit()
            _corruptedProviders = emptySet()
        }
    }

    private fun keyPref(providerId: AiProviderId) = "enc_key_${providerId.id}"

    companion object {
        private const val PREFS_NAME = "nexai_secure_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "nexai_api_vault_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
