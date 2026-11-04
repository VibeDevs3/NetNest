package com.vibedevs3.netnest.core.ui.util

import com.vibedevs3.netnest.core.ui.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DeviceIconHelperTest {

    @Test
    fun `resolves phone categories to phone icon`() {
        assertEquals(R.drawable.ic_device_phone, DeviceIconHelper.getDeviceIconRes("phone"))
        assertEquals(R.drawable.ic_device_phone, DeviceIconHelper.getDeviceIconRes("mobile"))
        assertEquals(R.drawable.ic_device_phone, DeviceIconHelper.getDeviceIconRes("smartphone"))
        assertEquals(R.drawable.ic_device_phone, DeviceIconHelper.getDeviceIconRes("  PHONE  "))
    }

    @Test
    fun `resolves computer categories to pc icon`() {
        assertEquals(R.drawable.ic_device_pc, DeviceIconHelper.getDeviceIconRes("pc"))
        assertEquals(R.drawable.ic_device_pc, DeviceIconHelper.getDeviceIconRes("computer"))
        assertEquals(R.drawable.ic_device_pc, DeviceIconHelper.getDeviceIconRes("laptop"))
        assertEquals(R.drawable.ic_device_pc, DeviceIconHelper.getDeviceIconRes("desktop"))
    }

    @Test
    fun `resolves tv categories to tv icon`() {
        assertEquals(R.drawable.ic_device_tv, DeviceIconHelper.getDeviceIconRes("tv"))
        assertEquals(R.drawable.ic_device_tv, DeviceIconHelper.getDeviceIconRes("smart_tv"))
        assertEquals(R.drawable.ic_device_tv, DeviceIconHelper.getDeviceIconRes("television"))
    }

    @Test
    fun `resolves router categories to router icon`() {
        assertEquals(R.drawable.ic_device_router, DeviceIconHelper.getDeviceIconRes("router"))
        assertEquals(R.drawable.ic_device_router, DeviceIconHelper.getDeviceIconRes("gateway"))
        assertEquals(R.drawable.ic_device_router, DeviceIconHelper.getDeviceIconRes("access_point"))
    }

    @Test
    fun `resolves unknown and null categories to generic icon`() {
        assertEquals(R.drawable.ic_device_generic, DeviceIconHelper.getDeviceIconRes(null))
        assertEquals(R.drawable.ic_device_generic, DeviceIconHelper.getDeviceIconRes(""))
        assertEquals(R.drawable.ic_device_generic, DeviceIconHelper.getDeviceIconRes("   "))
        assertEquals(R.drawable.ic_device_generic, DeviceIconHelper.getDeviceIconRes("generic"))
        assertEquals(R.drawable.ic_device_generic, DeviceIconHelper.getDeviceIconRes("smart_fridge"))
    }
}
