package com.example.applock

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

class SecurityManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("app_lock_prefs", Context.MODE_PRIVATE)

    companion object {
        const val TYPE_PIN = "PIN"
        const val TYPE_PATTERN = "PATTERN"
        const val TYPE_PASSWORD = "PASSWORD"

        private const val KEY_LOCK_TYPE = "lock_type"
        private const val KEY_SECRET_HASH = "secret_hash"
        private const val KEY_USE_BIOMETRIC = "use_biometric"
        private const val KEY_IS_SETUP_DONE = "is_setup_done"
        private const val KEY_LOCKED_APPS = "locked_apps"
    }

    fun isSetupDone(): Boolean = prefs.getBoolean(KEY_IS_SETUP_DONE, false)

    fun getLockType(): String = prefs.getString(KEY_LOCK_TYPE, TYPE_PIN) ?: TYPE_PIN

    fun isBiometricEnabled(): Boolean = prefs.getBoolean(KEY_USE_BIOMETRIC, false)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_BIOMETRIC, enabled).apply()
    }

    fun saveCredential(lockType: String, rawSecret: String) {
        val hash = sha256(rawSecret.trim())
        prefs.edit()
            .putString(KEY_LOCK_TYPE, lockType)
            .putString(KEY_SECRET_HASH, hash)
            .putBoolean(KEY_IS_SETUP_DONE, true)
            .apply()
    }

    fun verifyCredential(rawSecret: String): Boolean {
        val savedHash = prefs.getString(KEY_SECRET_HASH, null) ?: return false
        return sha256(rawSecret.trim()) == savedHash
    }

    fun getLockedApps(): Set<String> {
        return prefs.getStringSet(KEY_LOCKED_APPS, emptySet())?.toSet() ?: emptySet()
    }

    fun setAppLocked(packageName: String, locked: Boolean) {
        val current = getLockedApps().toMutableSet()
        if (locked) current.add(packageName) else current.remove(packageName)
        prefs.edit().putStringSet(KEY_LOCKED_APPS, current).apply()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
