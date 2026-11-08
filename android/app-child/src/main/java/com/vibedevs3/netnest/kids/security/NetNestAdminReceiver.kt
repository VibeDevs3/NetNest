package com.vibedevs3.netnest.kids.security

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class NetNestAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(context, "NetNest Anti-Uninstall Shield Activated", Toast.LENGTH_SHORT).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Warning: Deactivating Device Administrator will disable NetNest Kids protections for this device. Parent authorization is required."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(context, "NetNest Device Admin Deactivated", Toast.LENGTH_SHORT).show()
    }
}
