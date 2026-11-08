package com.vibedevs3.netnest.kids.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vibedevs3.netnest.kids.vpn.NetNestVpnService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action in listOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED
            )
        ) {
            val pairingPrefs = context.getSharedPreferences("netnest_kids_pairing", Context.MODE_PRIVATE)
            val isPaired = pairingPrefs.getBoolean("is_paired", false)
            if (isPaired) {
                NetNestVpnService.start(context)
            }
        }
    }
}
