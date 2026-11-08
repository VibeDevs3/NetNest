package com.vibedevs3.netnest.domain.profile.repository

/**
 * Repository for durable persistence of companion device pairing status,
 * paired PIN, and device metadata across app restarts and navigation.
 */
interface CompanionPairingRepository {
    fun isCompanionPaired(profileId: Int): Boolean
    fun setCompanionPaired(profileId: Int, isPaired: Boolean)
    fun getCompanionPin(profileId: Int): String
    fun setCompanionPin(profileId: Int, pin: String)
    fun getCompanionDeviceName(profileId: Int): String?
    fun setCompanionDeviceName(profileId: Int, deviceName: String?)
    fun clearPairing(profileId: Int)
}
