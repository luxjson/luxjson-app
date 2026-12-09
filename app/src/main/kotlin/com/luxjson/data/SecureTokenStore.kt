package com.luxjson.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the API session encrypted with a non-exportable Android Keystore AES key.
 * Session data is excluded from Android backup and device transfer.
 */
class SecureTokenStore(context: Context) {
    private val preferences = context.getSharedPreferences("secure_session", Context.MODE_PRIVATE)
    private val alias = "com.luxjson.session.aes.v1"

    @Synchronized
    fun save(token: String) {
        require(token.length in 16..8192) { "Invalid session token." }
        saveEncrypted("token", token)
    }

    @Synchronized
    fun read(): String? {
        val value = readEncrypted("token")
        if (value == null && preferences.contains("token")) clear()
        return value
    }

    @Synchronized
    fun saveItchApiKey(apiKey: String) {
        val clean = apiKey.trim()
        require(clean.length <= 2048) { "Invalid itch.io API key." }
        if (clean.isBlank()) clearItchApiKey() else saveEncrypted("itch_api_key", clean)
    }

    @Synchronized
    fun readItchApiKey(): String? {
        val value = readEncrypted("itch_api_key")
        if (value == null && preferences.contains("itch_api_key")) clearItchApiKey()
        return value
    }

    @Synchronized
    fun clearItchApiKey() {
        check(preferences.edit().remove("itch_api_key").commit()) {
            "Could not remove the saved itch.io API key."
        }
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove("token").commit()
    }

    private fun saveEncrypted(storageKey: String, value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        check(preferences.edit().putString(storageKey, Base64.encodeToString(packed, Base64.NO_WRAP)).commit()) {
            "Could not persist the encrypted value."
        }
    }

    private fun readEncrypted(storageKey: String): String? {
        val encoded = preferences.getString(storageKey, null) ?: return null
        return try {
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            require(packed.size > 12 + 16)
            val iv = packed.copyOfRange(0, 12)
            val ciphertext = packed.copyOfRange(12, packed.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        } catch (_: Exception) {
            preferences.edit().remove(storageKey).commit()
            null
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
