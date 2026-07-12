package com.yuanyin.children.auth.credentials

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidKeystoreRememberedCredentialsStorage(
    context: Context,
) : RememberedCredentialsStorage {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = false }

    @Synchronized
    override fun read(): RememberedCredentials? {
        val encoded = preferences.getString(CREDENTIALS_KEY, null) ?: return null
        return try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            require(payload.size > IV_SIZE_BYTES)
            val iv = payload.copyOfRange(0, IV_SIZE_BYTES)
            val ciphertext = payload.copyOfRange(IV_SIZE_BYTES, payload.size)
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            json
                .decodeFromString<RememberedCredentials>(cipher.doFinal(ciphertext).decodeToString())
                .takeIf { it.phoneNumber.isNotBlank() && it.password.isNotBlank() }
                ?: error("Empty remembered credentials")
        } catch (_: Exception) {
            clear()
            null
        }
    }

    @Synchronized
    override fun write(credentials: RememberedCredentials): Boolean {
        if (credentials.phoneNumber.isBlank() || credentials.password.isBlank()) {
            clear()
            return false
        }
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val ciphertext = cipher.doFinal(json.encodeToString(credentials).encodeToByteArray())
            val payload = cipher.iv + ciphertext
            preferences.edit(commit = true) {
                putString(CREDENTIALS_KEY, Base64.encodeToString(payload, Base64.NO_WRAP))
            }
            true
        } catch (_: Exception) {
            clear()
            false
        }
    }

    @Synchronized
    override fun clear() {
        preferences.edit(commit = true) { remove(CREDENTIALS_KEY) }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            .apply {
                init(
                    KeyGenParameterSpec
                        .Builder(
                            KEY_ALIAS,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build(),
                )
            }.generateKey()
    }

    internal companion object {
        const val PREFERENCES_NAME = "secure_remembered_credentials_v1"
        const val CREDENTIALS_KEY = "encrypted_credentials"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "yuanyin_remembered_credentials_aes_v1"
        private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_SIZE_BYTES = 12
        private const val GCM_TAG_BITS = 128
    }
}
