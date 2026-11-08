package com.vibedevs3.netnest.domain.profile.repository

import kotlinx.coroutines.flow.Flow

/**
 * Repository for durable persistence of companion device pairing status,
 * paired PIN, and device metadata across app restarts and navigation.
 */
interface CompanionPairingRepository {
    fun isCompanionPaired(profileId: Int): Boolean
    fun setCompanionPaired(profileId: Int, isPaired: Boolean)
    fun observeCompanionPaired(profileId: Int): Flow<Boolean>
    fun getCompanionPin(profileId: Int): String
    fun setCompanionPin(profileId: Int, pin: String)
    fun observeCompanionPin(profileId: Int): Flow<String>
    fun getCompanionDeviceName(profileId: Int): String?
    fun setCompanionDeviceName(profileId: Int, deviceName: String?)
    fun clearPairing(profileId: Int)
}
