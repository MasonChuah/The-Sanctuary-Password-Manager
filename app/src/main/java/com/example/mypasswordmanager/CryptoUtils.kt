package com.example.mypasswordmanager

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "mypasswordmanager_aes_key"
    private const val AES_MODE = "AES/GCM/NoPadding"
    private const val KEY_ALGORITHM = "AES"
    private const val IV_SIZE = 12
    private const val GCM_TAG_SIZE = 128

    private val legacyKeySpec = SecretKeySpec(
        "MyPwdMgrKey12345".toByteArray(Charsets.UTF_8),
        KEY_ALGORITHM,
    )

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(AES_MODE)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val payload = iv + encrypted
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    fun decrypt(cipherText: String): String {
        return decryptWithKey(cipherText, getOrCreateSecretKey())
    }

    private fun decryptWithKey(cipherText: String, key: java.security.Key): String {
        val payload = Base64.decode(cipherText, Base64.NO_WRAP)
        require(payload.size > IV_SIZE) { "Invalid cipher payload." }
        val iv = payload.copyOfRange(0, IV_SIZE)
        val encrypted = payload.copyOfRange(IV_SIZE, payload.size)
        val cipher = Cipher.getInstance(AES_MODE)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_SIZE, iv))
        val plainBytes = cipher.doFinal(encrypted)
        return plainBytes.toString(Charsets.UTF_8)
    }

    fun decryptSafely(value: String): String {
        return try {
            decrypt(value)
        } catch (_: Exception) {
            try {
                decryptWithKey(value, legacyKeySpec)
            } catch (_: Exception) {
                value
            }
        }
    }

    private fun getOrCreateSecretKey(): java.security.Key {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return keyGenerator.generateKey()
    }
}
