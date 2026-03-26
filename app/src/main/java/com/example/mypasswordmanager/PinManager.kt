package com.example.mypasswordmanager

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object PinManager {

    private const val PREFS_NAME = "pin_prefs"
    private const val KEY_PIN_HASH = "pin_hash"
    private const val KEY_PIN_SALT = "pin_salt"
    private const val DEFAULT_PIN = "1234"
    const val PIN_LENGTH = 4

    fun ensureInitialized(context: Context) {
        val prefs = prefs(context)
        if (prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)) return
        savePin(context, DEFAULT_PIN)
    }

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length == PIN_LENGTH && pin.all(Char::isDigit)
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        ensureInitialized(context)
        val prefs = prefs(context)
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val storedSalt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        return storedHash == hashPin(pin, storedSalt)
    }

    fun changePin(context: Context, currentPin: String, newPin: String): Boolean {
        if (!verifyPin(context, currentPin)) return false
        savePin(context, newPin)
        return true
    }

    fun savePin(context: Context, pin: String) {
        require(isValidPinFormat(pin)) { "PIN must be exactly 4 digits." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltString = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = hashPin(pin, saltString)
        prefs(context).edit()
            .putString(KEY_PIN_HASH, hash)
            .putString(KEY_PIN_SALT, saltString)
            .apply()
    }

    private fun hashPin(pin: String, saltString: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val salt = Base64.decode(saltString, Base64.NO_WRAP)
        val bytes = digest.digest(salt + pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
