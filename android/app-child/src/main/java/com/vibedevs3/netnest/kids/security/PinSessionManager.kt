package com.vibedevs3.netnest.kids.security

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PinSessionManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var unlockedUntilTimestampMs: Long = 0L

    fun getStoredPin(): String {
        return prefs.getString(KEY_PIN, DEFAULT_PIN) ?: DEFAULT_PIN
    }

    fun setPin(newPin: String) {
        prefs.edit().putString(KEY_PIN, newPin).apply()
    }

    fun changePin(currentPin: String, newPin: String): Result<Unit> {
        if (currentPin != getStoredPin()) {
            return Result.failure(IllegalArgumentException("Current PIN is incorrect"))
        }
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("New PIN must be exactly 4 digits"))
        }
        setPin(newPin)
        unlockSession()
        return Result.success(Unit)
    }

    fun verifyPin(enteredPin: String): Boolean {
        val matches = enteredPin == getStoredPin()
        if (matches) {
            unlockSession(GRACE_PERIOD_MS)
        }
        return matches
    }

    fun isSessionUnlocked(): Boolean {
        return System.currentTimeMillis() < unlockedUntilTimestampMs
    }

    fun unlockSession(durationMs: Long = GRACE_PERIOD_MS) {
        unlockedUntilTimestampMs = System.currentTimeMillis() + durationMs
    }

    fun lockSession() {
        unlockedUntilTimestampMs = 0L
    }

    companion object {
        private const val PREFS_NAME = "netnest_kids_security"
        private const val KEY_PIN = "parent_pin"
        private const val DEFAULT_PIN = "1234"
        const val GRACE_PERIOD_MS = 60_000L // 1 minute temporary admin session
    }
}
