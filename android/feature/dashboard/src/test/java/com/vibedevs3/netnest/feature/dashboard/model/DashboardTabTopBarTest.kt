package com.vibedevs3.netnest.feature.dashboard.model

import com.vibedevs3.netnest.feature.dashboard.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DashboardTabTopBarTest {

    @Test
    fun `verify exactly five primary destinations exist`() {
        val tabs = DashboardTab.entries
        assertEquals(5, tabs.size)
        assertTrue(tabs.contains(DashboardTab.HOME))
        assertTrue(tabs.contains(DashboardTab.CHILDREN))
        assertTrue(tabs.contains(DashboardTab.DEVICES))
        assertTrue(tabs.contains(DashboardTab.ACTIVITY))
        assertTrue(tabs.contains(DashboardTab.MORE))
    }

    @Test
    fun `home destination provides profile header title and no static subtitle`() {
        val home = DashboardTab.HOME
        assertEquals(R.string.dashboard_title, home.topBarTitleResId)
        assertNull(home.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_home, home.labelResId)
        assertEquals(R.drawable.ic_nav_home_filled, home.selectedIconResId)
        assertEquals(R.drawable.ic_nav_home_outlined, home.unselectedIconResId)
    }

    @Test
    fun `children destination defines distinct screen-specific title and subtitle`() {
        val children = DashboardTab.CHILDREN
        assertEquals(R.string.dashboard_topbar_children_title, children.topBarTitleResId)
        assertEquals(R.string.dashboard_topbar_children_subtitle, children.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_children, children.labelResId)
        assertEquals(R.drawable.ic_nav_children_filled, children.selectedIconResId)
        assertEquals(R.drawable.ic_nav_children_outlined, children.unselectedIconResId)
    }

    @Test
    fun `devices destination defines distinct screen-specific title and subtitle`() {
        val devices = DashboardTab.DEVICES
        assertEquals(R.string.dashboard_topbar_devices_title, devices.topBarTitleResId)
        assertEquals(R.string.dashboard_topbar_devices_subtitle, devices.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_devices, devices.labelResId)
        assertEquals(R.drawable.ic_nav_devices_filled, devices.selectedIconResId)
        assertEquals(R.drawable.ic_nav_devices_outlined, devices.unselectedIconResId)
    }

    @Test
    fun `activity destination defines distinct screen-specific title and subtitle`() {
        val activity = DashboardTab.ACTIVITY
        assertEquals(R.string.dashboard_topbar_activity_title, activity.topBarTitleResId)
        assertEquals(R.string.dashboard_topbar_activity_subtitle, activity.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_activity, activity.labelResId)
        assertEquals(R.drawable.ic_nav_activity_filled, activity.selectedIconResId)
        assertEquals(R.drawable.ic_nav_activity_outlined, activity.unselectedIconResId)
    }

    @Test
    fun `more destination defines distinct screen-specific title and subtitle`() {
        val more = DashboardTab.MORE
        assertEquals(R.string.dashboard_topbar_more_title, more.topBarTitleResId)
        assertEquals(R.string.dashboard_topbar_more_subtitle, more.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_more, more.labelResId)
        assertEquals(R.drawable.ic_nav_more_filled, more.selectedIconResId)
        assertEquals(R.drawable.ic_nav_more_outlined, more.unselectedIconResId)
    }

    @Test
    fun `all primary destinations have unique titles and icons`() {
        val titles = DashboardTab.entries.map { it.topBarTitleResId }
        val selectedIcons = DashboardTab.entries.map { it.selectedIcon }
        val unselectedIcons = DashboardTab.entries.map { it.unselectedIcon }

        assertEquals(5, titles.toSet().size, "Each tab must have a unique top bar title resource")
        assertEquals(5, selectedIcons.toSet().size, "Each tab must have a unique selected icon")
        assertEquals(5, unselectedIcons.toSet().size, "Each tab must have a unique unselected icon")
    }
}
