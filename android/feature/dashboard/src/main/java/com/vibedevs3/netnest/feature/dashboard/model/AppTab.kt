package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * The five primary top-level navigation destinations of the application:
 * Home | Children | Devices | Activity | More.
 *
 * Supports distinct outlined and filled icon drawables for active
 * and inactive navigation states, and screen-specific TopAppBar title string resources.
 */
enum class AppTab(
    @param:StringRes val labelResId: Int,
    @param:DrawableRes val selectedIcon: Int,
    @param:DrawableRes val unselectedIcon: Int,
    @param:StringRes val topBarTitleResId: Int
) {
    HOME(
        labelResId = R.string.dashboard_tab_home,
        selectedIcon = R.drawable.ic_nav_home_filled,
        unselectedIcon = R.drawable.ic_nav_home_outlined,
        topBarTitleResId = R.string.dashboard_title
    ),
    CHILDREN(
        labelResId = R.string.dashboard_tab_children,
        selectedIcon = R.drawable.ic_nav_children_filled,
        unselectedIcon = R.drawable.ic_nav_children_outlined,
        topBarTitleResId = R.string.dashboard_topbar_child_title
    ),
    DEVICES(
        labelResId = R.string.dashboard_tab_devices,
        selectedIcon = R.drawable.ic_nav_devices_filled,
        unselectedIcon = R.drawable.ic_nav_devices_outlined,
        topBarTitleResId = R.string.dashboard_topbar_devices_title
    ),
    ACTIVITY(
        labelResId = R.string.dashboard_tab_activity,
        selectedIcon = R.drawable.ic_nav_activity_filled,
        unselectedIcon = R.drawable.ic_nav_activity_outlined,
        topBarTitleResId = R.string.dashboard_topbar_activity_title
    ),
    MORE(
        labelResId = R.string.dashboard_tab_more,
        selectedIcon = R.drawable.ic_nav_more_filled,
        unselectedIcon = R.drawable.ic_nav_more_outlined,
        topBarTitleResId = R.string.dashboard_topbar_more_title
    );

    companion object {
        @Deprecated("Use CHILDREN instead", ReplaceWith("AppTab.CHILDREN"))
        val CHILD: AppTab get() = CHILDREN
    }
}

/**
 * Deprecated alias for backwards compatibility during migration.
 */
@Deprecated("Use AppTab instead", ReplaceWith("AppTab"))
typealias DashboardTab = AppTab
