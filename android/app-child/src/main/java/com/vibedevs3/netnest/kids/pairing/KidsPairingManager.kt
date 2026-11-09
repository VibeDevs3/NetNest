package com.vibedevs3.netnest.kids.pairing

import android.content.Context
import android.content.SharedPreferences
import com.vibedevs3.netnest.kids.security.PinSessionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.content.edit

data class PairingInfo(
    val isPaired: Boolean,
    val boxIp: String,
    val profileId: Int,
    val childName: String,
    val parentPin: String,
    val isSetupComplete: Boolean = false
)

@Singleton
class KidsPairingManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pinSessionManager: PinSessionManager
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPaired(): Boolean = prefs.getBoolean(KEY_IS_PAIRED, false)

    fun getPairingInfo(): PairingInfo {
        val isPaired = prefs.getBoolean(KEY_IS_PAIRED, false)
        val isSetupComplete = prefs.getBoolean(KEY_IS_SETUP_COMPLETE, false)
        val boxIp = prefs.getString(KEY_BOX_IP, DEFAULT_BOX_IP) ?: DEFAULT_BOX_IP
        val profileId = prefs.getInt(KEY_PROFILE_ID, 0)
        val childName = prefs.getString(KEY_CHILD_NAME, DEFAULT_CHILD_NAME) ?: DEFAULT_CHILD_NAME
        val pin = pinSessionManager.getStoredPin()

        return PairingInfo(
            isPaired = isPaired,
            boxIp = boxIp,
            profileId = profileId,
            childName = childName,
            parentPin = pin,
            isSetupComplete = isSetupComplete
        )
    }

    fun setSetupComplete(complete: Boolean = true) {
        prefs.edit {
            putBoolean(KEY_IS_SETUP_COMPLETE, complete)
        }
    }

    fun savePairing(
        boxIp: String,
        profileId: Int,
        childName: String,
        parentPin: String
    ) {
        val cleanIp = boxIp.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore(":")
            .trimEnd('/')
            .trimEnd('\\')

        prefs.edit {
            putBoolean(KEY_IS_PAIRED, true)
                .putBoolean(KEY_IS_SETUP_COMPLETE, false)
                .putString(KEY_BOX_IP, cleanIp)
                .putInt(KEY_PROFILE_ID, profileId)
                .putString(KEY_CHILD_NAME, childName.trim())
        }

        if (parentPin.isNotBlank()) {
            pinSessionManager.setPin(parentPin.trim())
        }
    }

    fun clearPairing() {
        prefs.edit {
            putBoolean(KEY_IS_PAIRED, false)
                .putBoolean(KEY_IS_SETUP_COMPLETE, false)
                .remove(KEY_PROFILE_ID)
                .remove(KEY_CHILD_NAME)
        }
    }

    /**
     * Parses a pairing payload string.
     * Supported formats:
     * 1. URI: "netnest://pair?box=192.168.0.171&profile=1&name=Brother&pin=1234"
     * 2. Delimited: "192.168.0.171:1:Brother:1234" or "192.168.0.171:1:1234"
     */
    fun parsePairingPayload(payload: String): PairingInfo? {
        val trimmed = payload.trim()
        if (trimmed.isBlank()) return null

        try {
            // Direct 4-digit numeric code from parent app (e.g. "1234")
            if (trimmed.length == 4 && trimmed.all { it.isDigit() }) {
                return PairingInfo(
                    isPaired = true,
                    boxIp = DEFAULT_BOX_IP,
                    profileId = 1,
                    childName = DEFAULT_CHILD_NAME,
                    parentPin = trimmed
                )
            }

            if (trimmed.startsWith("netnest://pair", ignoreCase = true)) {
                val queryString = trimmed.substringAfter("?", "")
                val params = queryString.split("&").mapNotNull { part ->
                    val kv = part.split("=", limit = 2)
                    if (kv.size == 2) kv[0].lowercase() to kv[1] else null
                }.toMap()

                val box = params["box"]?.trim()?.trimEnd('\\').orEmpty()
                val profileId = params["profile"]?.trim()?.trimEnd('\\')?.toIntOrNull() ?: 0
                val name = params["name"]?.trim()?.trimEnd('\\')?.replace("+", " ").orEmpty()
                val pin = params["pin"]?.trim()?.trimEnd('\\').orEmpty()

                if (box.isNotBlank()) {
                    return PairingInfo(
                        isPaired = true,
                        boxIp = box,
                        profileId = profileId,
                        childName = name.ifBlank { DEFAULT_CHILD_NAME },
                        parentPin = pin.ifBlank { "1234" }
                    )
                }
            }

            // Fallback: colon or hash separated string: box:profile:name:pin or box:profile:pin
            val separator = if (trimmed.contains("#")) "#" else ":"
            val parts = trimmed.split(separator)
            if (parts.size >= 3) {
                val box = parts[0].trim()
                val profileId = parts[1].trim().toIntOrNull() ?: 0
                val (name, pin) = if (parts.size >= 4) {
                    parts[2].trim() to parts[3].trim()
                } else {
                    DEFAULT_CHILD_NAME to parts[2].trim()
                }

                if (box.isNotBlank()) {
                    return PairingInfo(
                        isPaired = true,
                        boxIp = box,
                        profileId = profileId,
                        childName = name,
                        parentPin = pin.ifBlank { "1234" }
                    )
                }
            }
        } catch (_: Exception) {
            return null
        }
        return null
    }

    companion object {
        private const val PREFS_NAME = "netnest_kids_pairing"
        private const val KEY_IS_PAIRED = "is_paired"
        private const val KEY_IS_SETUP_COMPLETE = "is_setup_complete"
        private const val KEY_BOX_IP = "box_ip"
        private const val KEY_PROFILE_ID = "profile_id"
        private const val KEY_CHILD_NAME = "child_name"

        const val DEFAULT_BOX_IP = "192.168.0.171"
        const val DEFAULT_CHILD_NAME = "Child Device"
    }
}
