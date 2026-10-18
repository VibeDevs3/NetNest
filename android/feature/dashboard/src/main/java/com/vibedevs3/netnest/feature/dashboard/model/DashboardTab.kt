package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * The five top-level navigation destinations of the locked navigation information
 * architecture (owner-approved 2026-10-17): Home | Family | Policies | Schedules | More.
 *
 * Activity is a secondary destination (ActivityRoute), reachable from More, Home recent
 * events, and child/device detail surfaces. Supports distinct outlined and filled icon
 * drawables for active and inactive navigation states, and screen-specific TopAppBar
 * title string resources.
 */
enum class DashboardTab(
    @param:StringRes val labelResId: Int,
    @param:DrawableRes val selectedIcon: Int,
    @param:DrawableRes val unselectedIcon: Int,
    @param:StringRes val topBarTitleResId: Int,
    @param:StringRes val topBarSubtitleResId: Int? = null
) {
    HOME(
        labelResId = R.string.dashboard_tab_home,
        selectedIcon = R.drawable.ic_nav_home_filled,
        unselectedIcon = R.drawable.ic_nav_home_outlined,
        topBarTitleResId = R.string.dashboard_title,
        topBarSubtitleResId = null
    ),
    FAMILY(
        labelResId = R.string.dashboard_tab_family,
        selectedIcon = R.drawable.ic_nav_family_filled,
        unselectedIcon = R.drawable.ic_nav_family_outlined,
        topBarTitleResId = R.string.dashboard_topbar_family_title,
        topBarSubtitleResId = null
    ),
    POLICIES(
        labelResId = R.string.dashboard_tab_policies,
        selectedIcon = R.drawable.ic_nav_policies_filled,
        unselectedIcon = R.drawable.ic_nav_policies_outlined,
        topBarTitleResId = R.string.dashboard_topbar_policies_title,
        topBarSubtitleResId = null
    ),
    SCHEDULES(
        labelResId = R.string.dashboard_tab_schedules,
        selectedIcon = R.drawable.ic_nav_schedules_filled,
        unselectedIcon = R.drawable.ic_nav_schedules_outlined,
        topBarTitleResId = R.string.dashboard_topbar_schedules_title,
        topBarSubtitleResId = null
    ),
    MORE(
        labelResId = R.string.dashboard_tab_more,
        selectedIcon = R.drawable.ic_nav_more_filled,
        unselectedIcon = R.drawable.ic_nav_more_outlined,
        topBarTitleResId = R.string.dashboard_topbar_more_title,
        topBarSubtitleResId = R.string.dashboard_topbar_more_subtitle
    );

    @get:DrawableRes
    val iconResId: Int get() = selectedIcon

    @get:DrawableRes
    val selectedIconResId: Int get() = selectedIcon

    @get:DrawableRes
    val unselectedIconResId: Int get() = unselectedIcon
}
