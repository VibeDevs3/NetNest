package com.vibedevs3.netnest.feature.dashboard.model

import com.vibedevs3.netnest.feature.dashboard.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppTabTest {

    @Test
    fun `verify exactly five primary destinations exist in locked navigation order`() {
        val tabs = AppTab.entries
        assertEquals(5, tabs.size)
        assertEquals(
            listOf(
                AppTab.HOME,
                AppTab.CHILDREN,
                AppTab.DEVICES,
                AppTab.ACTIVITY,
                AppTab.MORE
            ),
            tabs.toList()
        )
    }

    @Test
    fun `home destination provides profile header title and distinct icon pair`() {
        val home = AppTab.HOME
        assertEquals(R.string.dashboard_title, home.topBarTitleResId)
        assertEquals(R.string.dashboard_tab_home, home.labelResId)
        assertEquals(R.drawable.ic_nav_home_filled, home.selectedIcon)
        assertEquals(R.drawable.ic_nav_home_outlined, home.unselectedIcon)
    }

    @Test
    fun `children destination provides children title and distinct icon pair`() {
        val children = AppTab.CHILDREN
        assertEquals(R.string.dashboard_topbar_child_title, children.topBarTitleResId)
        assertEquals(R.string.dashboard_tab_children, children.labelResId)
        assertEquals(R.drawable.ic_nav_children_filled, children.selectedIcon)
        assertEquals(R.drawable.ic_nav_children_outlined, children.unselectedIcon)
    }

    @Test
    fun `devices destination provides devices title and distinct icon pair`() {
        val devices = AppTab.DEVICES
        assertEquals(R.string.dashboard_topbar_devices_title, devices.topBarTitleResId)
        assertEquals(R.string.dashboard_tab_devices, devices.labelResId)
        assertEquals(R.drawable.ic_nav_devices_filled, devices.selectedIcon)
        assertEquals(R.drawable.ic_nav_devices_outlined, devices.unselectedIcon)
    }

    @Test
    fun `activity destination provides activity title and distinct icon pair`() {
        val activity = AppTab.ACTIVITY
        assertEquals(R.string.dashboard_topbar_activity_title, activity.topBarTitleResId)
        assertEquals(R.string.dashboard_tab_activity, activity.labelResId)
        assertEquals(R.drawable.ic_nav_activity_filled, activity.selectedIcon)
        assertEquals(R.drawable.ic_nav_activity_outlined, activity.unselectedIcon)
    }

    @Test
    fun `more destination defines distinct screen-specific title and icon pair`() {
        val more = AppTab.MORE
        assertEquals(R.string.dashboard_topbar_more_title, more.topBarTitleResId)
        assertEquals(R.string.dashboard_tab_more, more.labelResId)
        assertEquals(R.drawable.ic_nav_more_filled, more.selectedIcon)
        assertEquals(R.drawable.ic_nav_more_outlined, more.unselectedIcon)
    }

    @Test
    fun `all primary destinations have unique titles and icons`() {
        val titles = AppTab.entries.map { it.topBarTitleResId }
        val selectedIcons = AppTab.entries.map { it.selectedIcon }
        val unselectedIcons = AppTab.entries.map { it.unselectedIcon }

        assertEquals(5, titles.toSet().size, "Each tab must have a unique top bar title resource")
        assertEquals(5, selectedIcons.toSet().size, "Each tab must have a unique selected icon")
        assertEquals(5, unselectedIcons.toSet().size, "Each tab must have a unique unselected icon")
    }

    @Test
    fun `every primary destination exposes non-zero label and icon resources`() {
        for (tab in AppTab.entries) {
            assertTrue(tab.labelResId != 0, "Tab $tab must have a valid labelResId")
            assertTrue(tab.selectedIcon != 0, "Tab $tab must have a valid selected icon")
            assertTrue(tab.unselectedIcon != 0, "Tab $tab must have a valid unselected icon")
            assertTrue(tab.topBarTitleResId != 0, "Tab $tab must have a valid top bar title")
        }
    }

    @Test
    fun `legacy CHILD alias resolves to CHILDREN destination`() {
        @Suppress("DEPRECATION")
        assertEquals(AppTab.CHILDREN, AppTab.CHILD)
    }
}
