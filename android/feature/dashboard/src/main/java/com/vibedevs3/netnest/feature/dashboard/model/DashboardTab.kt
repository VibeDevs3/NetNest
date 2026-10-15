package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * The five top-level navigation destinations specified in the NetNest Information Architecture
 * and UX Specifications (UX_SPEC.md, COMPONENT_MATRIX.md).
 *
 * Supports distinct outlined and filled icon drawables for active and inactive navigation states,
 * and screen-specific TopAppBar title and subtitle string resources.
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
    CHILDREN(
        labelResId = R.string.dashboard_tab_children,
        selectedIcon = R.drawable.ic_nav_children_filled,
        unselectedIcon = R.drawable.ic_nav_children_outlined,
        topBarTitleResId = R.string.dashboard_topbar_children_title,
        topBarSubtitleResId = R.string.dashboard_topbar_children_subtitle
    ),
    DEVICES(
        labelResId = R.string.dashboard_tab_devices,
        selectedIcon = R.drawable.ic_nav_devices_filled,
        unselectedIcon = R.drawable.ic_nav_devices_outlined,
        topBarTitleResId = R.string.dashboard_topbar_devices_title,
        topBarSubtitleResId = R.string.dashboard_topbar_devices_subtitle
    ),
    ACTIVITY(
        labelResId = R.string.dashboard_tab_activity,
        selectedIcon = R.drawable.ic_nav_activity_filled,
        unselectedIcon = R.drawable.ic_nav_activity_outlined,
        topBarTitleResId = R.string.dashboard_topbar_activity_title,
        topBarSubtitleResId = R.string.dashboard_topbar_activity_subtitle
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
