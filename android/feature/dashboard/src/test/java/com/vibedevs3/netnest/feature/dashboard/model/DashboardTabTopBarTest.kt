package com.vibedevs3.netnest.feature.dashboard.model

import com.vibedevs3.netnest.feature.dashboard.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DashboardTabTopBarTest {

    @Test
    fun `verify exactly four primary destinations exist in locked navigation order`() {
        val tabs = DashboardTab.entries
        assertEquals(4, tabs.size)
        assertEquals(
            listOf(
                DashboardTab.HOME,
                DashboardTab.CHILD,
                DashboardTab.DEVICES,
                DashboardTab.MORE
            ),
            tabs.toList()
        )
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
    fun `child destination provides child title and distinct icon pair`() {
        val child = DashboardTab.CHILD
        assertEquals(R.string.dashboard_topbar_child_title, child.topBarTitleResId)
        assertNull(child.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_children, child.labelResId)
        assertEquals(R.drawable.ic_nav_children_filled, child.selectedIconResId)
        assertEquals(R.drawable.ic_nav_children_outlined, child.unselectedIconResId)
    }

    @Test
    fun `devices destination provides devices title and distinct icon pair`() {
        val devices = DashboardTab.DEVICES
        assertEquals(R.string.dashboard_topbar_devices_title, devices.topBarTitleResId)
        assertNull(devices.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_devices, devices.labelResId)
        assertEquals(R.drawable.ic_nav_devices_filled, devices.selectedIconResId)
        assertEquals(R.drawable.ic_nav_devices_outlined, devices.unselectedIconResId)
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

        assertEquals(4, titles.toSet().size, "Each tab must have a unique top bar title resource")
        assertEquals(4, selectedIcons.toSet().size, "Each tab must have a unique selected icon")
        assertEquals(4, unselectedIcons.toSet().size, "Each tab must have a unique unselected icon")
    }

    @Test
    fun `every primary destination exposes non-zero label and icon resources`() {
        for (tab in DashboardTab.entries) {
            assertTrue(tab.labelResId != 0, "Tab $tab must have a valid labelResId")
            assertTrue(tab.selectedIconResId != 0, "Tab $tab must have a valid selected icon")
            assertTrue(tab.unselectedIconResId != 0, "Tab $tab must have a valid unselected icon")
            assertTrue(tab.topBarTitleResId != 0, "Tab $tab must have a valid top bar title")
        }
    }
}
