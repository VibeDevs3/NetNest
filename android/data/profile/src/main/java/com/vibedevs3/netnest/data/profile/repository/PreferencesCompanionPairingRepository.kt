package com.vibedevs3.netnest.data.profile.repository

import android.content.Context
import android.content.SharedPreferences
import com.vibedevs3.netnest.domain.profile.repository.CompanionPairingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesCompanionPairingRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : CompanionPairingRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun isCompanionPaired(profileId: Int): Boolean {
        return prefs.getBoolean(KEY_PREFIX_PAIRED + profileId, false)
    }

    override fun setCompanionPaired(profileId: Int, isPaired: Boolean) {
        prefs.edit().putBoolean(KEY_PREFIX_PAIRED + profileId, isPaired).apply()
    }

    override fun getCompanionPin(profileId: Int): String {
        return prefs.getString(KEY_PREFIX_PIN + profileId, "") ?: ""
    }

    override fun setCompanionPin(profileId: Int, pin: String) {
        prefs.edit().putString(KEY_PREFIX_PIN + profileId, pin).apply()
    }

    override fun getCompanionDeviceName(profileId: Int): String? {
        return prefs.getString(KEY_PREFIX_DEVICE + profileId, null)
    }

    override fun setCompanionDeviceName(profileId: Int, deviceName: String?) {
        if (deviceName != null) {
            prefs.edit().putString(KEY_PREFIX_DEVICE + profileId, deviceName).apply()
        } else {
            prefs.edit().remove(KEY_PREFIX_DEVICE + profileId).apply()
        }
    }

    override fun clearPairing(profileId: Int) {
        prefs.edit()
            .remove(KEY_PREFIX_PAIRED + profileId)
            .remove(KEY_PREFIX_DEVICE + profileId)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "netnest_companion_pairing"
        private const val KEY_PREFIX_PAIRED = "companion_paired_"
        private const val KEY_PREFIX_PIN = "companion_pin_"
        private const val KEY_PREFIX_DEVICE = "companion_device_"
    }
}
