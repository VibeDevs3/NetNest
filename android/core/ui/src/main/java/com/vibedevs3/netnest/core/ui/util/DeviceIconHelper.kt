package com.vibedevs3.netnest.core.ui.util

import androidx.annotation.DrawableRes
import com.vibedevs3.netnest.core.ui.R

/**
 * Helper utility to resolve device category strings to appropriate vector drawable icon resource IDs.
 */
object DeviceIconHelper {

    @DrawableRes
    fun getDeviceIconRes(category: String?): Int {
        return when (category?.lowercase()?.trim()) {
            "phone", "mobile", "smartphone" -> R.drawable.ic_device_phone
            "pc", "laptop", "desktop", "computer" -> R.drawable.ic_device_pc
            "tv", "smart_tv", "television" -> R.drawable.ic_device_tv
            "router", "gateway", "access_point" -> R.drawable.ic_device_router
            else -> R.drawable.ic_device_generic
        }
    }
}
