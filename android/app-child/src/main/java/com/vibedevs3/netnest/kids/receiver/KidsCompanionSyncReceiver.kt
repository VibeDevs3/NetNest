package com.vibedevs3.netnest.kids.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.vibedevs3.netnest.kids.pairing.KidsPairingManager
import com.vibedevs3.netnest.kids.security.PinSessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Manifest-registered broadcast receiver for NetNest Kids companion synchronization.
 * Handles parent PIN changes, remote unpair commands, and responds to status query requests.
 */
@AndroidEntryPoint
class KidsCompanionSyncReceiver : BroadcastReceiver() {

    @Inject
    lateinit var pinSessionManager: PinSessionManager

    @Inject
    lateinit var kidsPairingManager: KidsPairingManager

    override fun onReceive(context: Context, intent: Intent?) {
        handleIntent(context, intent)
    }

    internal fun handleIntent(context: Context, intent: Intent?) {
        val action = intent?.action ?: return

        when (action) {
            ACTION_COMPANION_PIN_CHANGED -> {
                val newPin = intent.getStringExtra("newPin")
                if (!newPin.isNullOrBlank() && newPin.length == 4 && newPin.all { it.isDigit() }) {
                    pinSessionManager.setPin(newPin)
                }
            }

            ACTION_PARENT_UNPAIRED -> {
                kidsPairingManager.clearPairing()
            }

            ACTION_QUERY_KIDS_STATUS -> {
                val pairingInfo = kidsPairingManager.getPairingInfo()
                if (pairingInfo.isPaired) {
                    val currentPin = pinSessionManager.getStoredPin()
                    try {
                        val responseIntent = Intent("com.vibedevs3.netnest.ACTION_COMPANION_PAIRED").apply {
                            putExtra("profileId", pairingInfo.profileId)
                            putExtra("pin", currentPin)
                            putExtra("deviceName", Build.MODEL)
                            setPackage("com.vibedevs3.netnest")
                        }
                        context.sendBroadcast(responseIntent)
                    } catch (_: Exception) {}
                }
            }
        }
    }

    companion object {
        const val ACTION_COMPANION_PIN_CHANGED = "com.vibedevs3.netnest.kids.ACTION_COMPANION_PIN_CHANGED"
        const val ACTION_PARENT_UNPAIRED = "com.vibedevs3.netnest.kids.ACTION_PARENT_UNPAIRED"
        const val ACTION_QUERY_KIDS_STATUS = "com.vibedevs3.netnest.kids.ACTION_QUERY_KIDS_STATUS"
    }
}
