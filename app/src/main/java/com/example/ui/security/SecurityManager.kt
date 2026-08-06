package com.example.ui.security

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

class SecurityManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sillpass_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PIN_HASH = "key_pin_hash"
        private const val KEY_IS_PIN_ENABLED = "key_is_pin_enabled"
        private const val DEFAULT_PIN = "1234"
    }

    var isUnlocked: Boolean = false

    fun isPinEnabled(): Boolean {
        return prefs.getBoolean(KEY_IS_PIN_ENABLED, true) // enabled by default with default PIN 1234
    }

    fun hasCustomPin(): Boolean {
        return prefs.contains(KEY_PIN_HASH)
    }

    fun setPin(pin: String) {
        val hash = hashPin(pin)
        prefs.edit()
            .putString(KEY_PIN_HASH, hash)
            .putBoolean(KEY_IS_PIN_ENABLED, true)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val storedHash = prefs.getString(KEY_PIN_HASH, null)
        if (storedHash == null) {
            // Default pin is 1234
            if (pin == DEFAULT_PIN) {
                isUnlocked = true
                return true
            }
            return false
        }
        val match = hashPin(pin) == storedHash
        if (match) isUnlocked = true
        return match
    }

    fun setPinEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IS_PIN_ENABLED, enabled).apply()
        if (!enabled) {
            isUnlocked = true
        }
    }

    private fun hashPin(pin: String): String {
        val bytes = pin.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
