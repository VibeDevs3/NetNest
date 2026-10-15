package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * The five top-level navigation destinations specified in the NetNest Information Architecture
 * and UX Specifications (UX_SPEC.md, COMPONENT_MATRIX.md).
 *
 * Supports distinct outlined and filled icon drawables for active and inactive navigation states.
 */
enum class DashboardTab(
    @param:StringRes val labelResId: Int,
    @param:DrawableRes val selectedIcon: Int,
    @param:DrawableRes val unselectedIcon: Int
) {
    HOME(
        labelResId = R.string.dashboard_tab_home,
        selectedIcon = R.drawable.ic_nav_home_filled,
        unselectedIcon = R.drawable.ic_nav_home_outlined
    ),
    CHILDREN(
        labelResId = R.string.dashboard_tab_children,
        selectedIcon = R.drawable.ic_nav_children_filled,
        unselectedIcon = R.drawable.ic_nav_children_outlined
    ),
    DEVICES(
        labelResId = R.string.dashboard_tab_devices,
        selectedIcon = R.drawable.ic_nav_devices_filled,
        unselectedIcon = R.drawable.ic_nav_devices_outlined
    ),
    ACTIVITY(
        labelResId = R.string.dashboard_tab_activity,
        selectedIcon = R.drawable.ic_nav_activity_filled,
        unselectedIcon = R.drawable.ic_nav_activity_outlined
    ),
    MORE(
        labelResId = R.string.dashboard_tab_more,
        selectedIcon = R.drawable.ic_nav_more_filled,
        unselectedIcon = R.drawable.ic_nav_more_outlined
    );

    @get:DrawableRes
    val iconResId: Int get() = selectedIcon

    @get:DrawableRes
    val selectedIconResId: Int get() = selectedIcon

    @get:DrawableRes
    val unselectedIconResId: Int get() = unselectedIcon
}
