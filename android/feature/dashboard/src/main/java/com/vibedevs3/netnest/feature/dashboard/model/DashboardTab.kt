package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * The four top-level navigation destinations of the bottom navigation bar
 * (owner-approved 2026-10-29): Home | Child | Devices | More.
 *
 * Policy and Schedule management are per-child and accessed from the child profile
 * detail screen — they are not top-level destinations. Activity is a secondary
 * destination (ActivityRoute) reachable from More, Home recent events, and child
 * detail surfaces. Supports distinct outlined and filled icon drawables for active
 * and inactive navigation states, and screen-specific TopAppBar title string resources.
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
    CHILD(
        labelResId = R.string.dashboard_tab_children,
        selectedIcon = R.drawable.ic_nav_children_filled,
        unselectedIcon = R.drawable.ic_nav_children_outlined,
        topBarTitleResId = R.string.dashboard_topbar_child_title,
        topBarSubtitleResId = null
    ),
    DEVICES(
        labelResId = R.string.dashboard_tab_devices,
        selectedIcon = R.drawable.ic_nav_devices_filled,
        unselectedIcon = R.drawable.ic_nav_devices_outlined,
        topBarTitleResId = R.string.dashboard_topbar_devices_title,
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
