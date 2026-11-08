package com.vibedevs3.netnest.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vibedevs3.netnest.domain.profile.repository.CompanionPairingRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Manifest-registered broadcast receiver for synchronization between NetNest Parent
 * and NetNest Kids Companion apps.
 *
 * Ensures pairing status and PIN updates are captured reliably even when the parent
 * app process is in the background or killed.
 */
@AndroidEntryPoint
class CompanionSyncReceiver : BroadcastReceiver() {

    @Inject
    lateinit var companionPairingRepository: CompanionPairingRepository

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val profileId = intent.getIntExtra("profileId", 1)
        val pin = intent.getStringExtra("pin") ?: intent.getStringExtra("newPin")
        val deviceName = intent.getStringExtra("deviceName")
        handleAction(action, profileId, pin, deviceName)
    }

    internal fun handleAction(action: String, profileId: Int, pin: String?, deviceName: String?) {
        val targetProfileId = if (profileId <= 0) 1 else profileId

        when (action) {
            ACTION_COMPANION_PAIRED -> {
                companionPairingRepository.setCompanionPaired(targetProfileId, true)
                if (!pin.isNullOrBlank()) {
                    companionPairingRepository.setCompanionPin(targetProfileId, pin)
                }
                if (!deviceName.isNullOrBlank()) {
                    companionPairingRepository.setCompanionDeviceName(targetProfileId, deviceName)
                }
            }

            ACTION_COMPANION_PIN_CHANGED -> {
                if (!pin.isNullOrBlank() && pin.length == 4) {
                    companionPairingRepository.setCompanionPaired(targetProfileId, true)
                    companionPairingRepository.setCompanionPin(targetProfileId, pin)
                }
            }

            ACTION_COMPANION_UNPAIRED -> {
                companionPairingRepository.clearPairing(targetProfileId)
            }
        }
    }

    companion object {
        const val ACTION_COMPANION_PAIRED = "com.vibedevs3.netnest.ACTION_COMPANION_PAIRED"
        const val ACTION_COMPANION_PIN_CHANGED = "com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED"
        const val ACTION_COMPANION_UNPAIRED = "com.vibedevs3.netnest.ACTION_COMPANION_UNPAIRED"
        const val ACTION_QUERY_COMPANION_STATUS = "com.vibedevs3.netnest.ACTION_QUERY_COMPANION_STATUS"
    }
}
