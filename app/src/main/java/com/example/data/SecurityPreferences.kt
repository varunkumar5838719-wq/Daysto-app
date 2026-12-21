package com.example.data

import android.app.KeyguardManager
import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

enum class AutoArchiveOption(val days: Int, val label: String) {
    OFF(0, "Off"),
    ONE_DAY(1, "1d"),
    SEVEN_DAYS(7, "7d"),
    THIRTY_DAYS(30, "30d");

    companion object {
        fun fromDays(days: Int): AutoArchiveOption =
            entries.firstOrNull { it.days == days } ?: OFF
    }
}

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class WrongPin(val remainingAttempts: Int) : PinVerifyResult
    data class LockedOut(val secondsRemaining: Int) : PinVerifyResult
}

class SecurityPreferences(private val appContext: Context) {
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _appLockEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_LOCK_ENABLED, false) && !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
    )
    val appLockEnabled: Flow<Boolean> = _appLockEnabled

    private val _autoArchiveOption = MutableStateFlow(
        AutoArchiveOption.fromDays(prefs.getInt(KEY_AUTO_ARCHIVE_DAYS, 0))
    )
    val autoArchiveOption: Flow<AutoArchiveOption> = _autoArchiveOption

    fun isAppLockEnabled(): Boolean =
        prefs.getBoolean(KEY_LOCK_ENABLED, false) && !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun hasDeviceScreenLock(): Boolean {
        val kg = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return kg?.isDeviceSecure == true
    }

    fun enableWithPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val hashed = AuthUtils.hashPassword(pin)
        prefs.edit()
            .putString(KEY_PIN_HASH, hashed)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        _appLockEnabled.value = true
        return true
    }

    fun disableLock() {
        prefs.edit()
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        _appLockEnabled.value = false
    }

    fun lockoutSecondsRemaining(): Int {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val remainingMs = until - System.currentTimeMillis()
        return if (remainingMs > 0L) ((remainingMs + 999L) / 1000L).toInt() else 0
    }

    fun verifyPin(pin: String): PinVerifyResult {
        val lockSeconds = lockoutSecondsRemaining()
        if (lockSeconds > 0) {
            return PinVerifyResult.LockedOut(lockSeconds)
        }
        val storedHash = prefs.getString(KEY_PIN_HASH, null)
            ?: return PinVerifyResult.Success
        return if (AuthUtils.verifyPassword(pin, storedHash)) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
            PinVerifyResult.Success
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                val lockoutUntil = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
                    .apply()
                PinVerifyResult.LockedOut((LOCKOUT_DURATION_MS / 1000L).toInt())
            } else {
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts).apply()
                PinVerifyResult.WrongPin(MAX_FAILED_ATTEMPTS - attempts)
            }
        }
    }

    fun getAutoArchiveDays(): Int = prefs.getInt(KEY_AUTO_ARCHIVE_DAYS, 0)

    fun setAutoArchiveOption(option: AutoArchiveOption) {
        prefs.edit().putInt(KEY_AUTO_ARCHIVE_DAYS, option.days).apply()
        _autoArchiveOption.value = option
    }

    companion object {
        private const val PREFS_NAME = "daysto_security"
        private const val KEY_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_PIN_HASH = "app_lock_pin_hash"
        private const val KEY_AUTO_ARCHIVE_DAYS = "auto_archive_days"
        private const val KEY_FAILED_ATTEMPTS = "failed_pin_attempts"
        private const val KEY_LOCKOUT_UNTIL = "pin_lockout_until"
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
    }
}
