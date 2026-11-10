package com.vibedevs3.netnest.core.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.core.ui.R

/**
 * The primary top-level navigation destinations of the NetNest application:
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
        labelResId = R.string.nav_tab_home,
        selectedIcon = R.drawable.ic_nav_home_filled,
        unselectedIcon = R.drawable.ic_nav_home_outlined,
        topBarTitleResId = R.string.nav_title_home
    ),
    CHILDREN(
        labelResId = R.string.nav_tab_children,
        selectedIcon = R.drawable.ic_nav_children_filled,
        unselectedIcon = R.drawable.ic_nav_children_outlined,
        topBarTitleResId = R.string.nav_title_children
    ),
    DEVICES(
        labelResId = R.string.nav_tab_devices,
        selectedIcon = R.drawable.ic_nav_devices_filled,
        unselectedIcon = R.drawable.ic_nav_devices_outlined,
        topBarTitleResId = R.string.nav_title_devices
    ),
    ACTIVITY(
        labelResId = R.string.nav_tab_activity,
        selectedIcon = R.drawable.ic_nav_activity_filled,
        unselectedIcon = R.drawable.ic_nav_activity_outlined,
        topBarTitleResId = R.string.nav_title_activity
    ),
    MORE(
        labelResId = R.string.nav_tab_more,
        selectedIcon = R.drawable.ic_nav_more_filled,
        unselectedIcon = R.drawable.ic_nav_more_outlined,
        topBarTitleResId = R.string.nav_title_more
    );

    companion object {
        @Deprecated("Use CHILDREN instead", ReplaceWith("AppTab.CHILDREN"))
        val CHILD: AppTab get() = CHILDREN
    }
}
