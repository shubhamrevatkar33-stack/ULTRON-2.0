package com.ultron.ai.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureKeyStore(context: Context) {

    private val appContext = context.applicationContext

    private val preferences = appContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "ultron_api_key_aes_gcm_v1"

        private const val PREFS_NAME = "ultron_secure_storage"
        private const val PREF_CIPHERTEXT = "api_key_ciphertext"
        private const val PREF_IV = "api_key_iv"

        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private const val KEY_SIZE = 256
    }

    @Synchronized
    fun saveApiKey(apiKey: String): Boolean {
        if (apiKey.isBlank()) return false

        return try {
            val key = getOrCreateSecretKey()

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)

            val encrypted = cipher.doFinal(
                apiKey.trim().toByteArray(StandardCharsets.UTF_8)
            )

            val encryptedText = Base64.encodeToString(
                encrypted,
                Base64.NO_WRAP
            )

            val ivText = Base64.encodeToString(
                cipher.iv,
                Base64.NO_WRAP
            )

            preferences.edit()
                .putString(PREF_CIPHERTEXT, encryptedText)
                .putString(PREF_IV, ivText)
                .commit()

        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun getApiKey(): String? {
        return try {
            val encryptedText = preferences.getString(
                PREF_CIPHERTEXT,
                null
            ) ?: return null

            val ivText = preferences.getString(
                PREF_IV,
                null
            ) ?: return null

            val encrypted = Base64.decode(
                encryptedText,
                Base64.NO_WRAP
            )

            val iv = Base64.decode(
                ivText,
                Base64.NO_WRAP
            )

            val cipher = Cipher.getInstance(TRANSFORMATION)

            val parameters = GCMParameterSpec(
                GCM_TAG_LENGTH,
                iv
            )

            cipher.init(
                Cipher.DECRYPT_MODE,
                getExistingSecretKey(),
                parameters
            )

            val decrypted = cipher.doFinal(encrypted)

            String(decrypted, StandardCharsets.UTF_8)

        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun hasApiKey(): Boolean {
        return preferences.contains(PREF_CIPHERTEXT) &&
            preferences.contains(PREF_IV)
    }

    @Synchronized
    fun clearApiKey(): Boolean {
        return try {
            val cleared = preferences.edit()
                .remove(PREF_CIPHERTEXT)
                .remove(PREF_IV)
                .commit()

            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)

            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }

            cleared
        } catch (_: Exception) {
            false
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)

        val existingKey = keyStore.getKey(
            KEY_ALIAS,
            null
        )

        if (existingKey is SecretKey) {
            return existingKey
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )

        val specification = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(KEY_SIZE)
            .setRandomizedEncryptionRequired(true)
            .build()

        generator.init(specification)

        return generator.generateKey()
    }

    private fun getExistingSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)

        return keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey ?: throw IllegalStateException(
            "Secure storage key unavailable"
        )
    }
}
