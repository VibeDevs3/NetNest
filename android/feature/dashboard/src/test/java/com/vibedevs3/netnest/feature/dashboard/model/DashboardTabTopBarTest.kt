package com.vibedevs3.netnest.feature.dashboard.model

import com.vibedevs3.netnest.feature.dashboard.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DashboardTabTopBarTest {

    @Test
    fun `verify exactly five primary destinations exist in locked navigation order`() {
        val tabs = DashboardTab.entries
        assertEquals(5, tabs.size)
        assertEquals(
            listOf(
                DashboardTab.HOME,
                DashboardTab.FAMILY,
                DashboardTab.POLICIES,
                DashboardTab.SCHEDULES,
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
    fun `family destination provides family title and distinct icon pair`() {
        val family = DashboardTab.FAMILY
        assertEquals(R.string.dashboard_topbar_family_title, family.topBarTitleResId)
        assertNull(family.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_family, family.labelResId)
        assertEquals(R.drawable.ic_nav_family_filled, family.selectedIconResId)
        assertEquals(R.drawable.ic_nav_family_outlined, family.unselectedIconResId)
    }

    @Test
    fun `policies destination provides policies title and distinct icon pair`() {
        val policies = DashboardTab.POLICIES
        assertEquals(R.string.dashboard_topbar_policies_title, policies.topBarTitleResId)
        assertNull(policies.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_policies, policies.labelResId)
        assertEquals(R.drawable.ic_nav_policies_filled, policies.selectedIconResId)
        assertEquals(R.drawable.ic_nav_policies_outlined, policies.unselectedIconResId)
    }

    @Test
    fun `schedules destination provides schedules title and distinct icon pair`() {
        val schedules = DashboardTab.SCHEDULES
        assertEquals(R.string.dashboard_topbar_schedules_title, schedules.topBarTitleResId)
        assertNull(schedules.topBarSubtitleResId)
        assertEquals(R.string.dashboard_tab_schedules, schedules.labelResId)
        assertEquals(R.drawable.ic_nav_schedules_filled, schedules.selectedIconResId)
        assertEquals(R.drawable.ic_nav_schedules_outlined, schedules.unselectedIconResId)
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
