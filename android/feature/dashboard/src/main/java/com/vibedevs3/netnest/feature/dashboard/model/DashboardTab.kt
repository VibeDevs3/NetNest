package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * The five top-level navigation destinations specified in the NetNest Information Architecture
 * and UX Specifications (UX_SPEC.md, COMPONENT_MATRIX.md).
 */
enum class DashboardTab(
    @param:StringRes val labelResId: Int,
    @param:DrawableRes val iconResId: Int
) {
    HOME(R.string.dashboard_tab_home, R.drawable.ic_nav_home),
    CHILDREN(R.string.dashboard_tab_children, R.drawable.ic_nav_children),
    DEVICES(R.string.dashboard_tab_devices, R.drawable.ic_nav_devices),
    ACTIVITY(R.string.dashboard_tab_activity, R.drawable.ic_nav_activity),
    MORE(R.string.dashboard_tab_more, R.drawable.ic_nav_more)
}
