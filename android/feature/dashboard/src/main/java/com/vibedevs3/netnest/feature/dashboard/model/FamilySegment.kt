package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * Segments of the Family tab (locked navigation IA, owner-approved 2026-10-17).
 * The Family tab hosts both child profiles and network devices behind a
 * segmented switcher, preserving state per session in DashboardViewModel.
 */
enum class FamilySegment(
    @param:StringRes val labelResId: Int
) {
    CHILDREN(R.string.dashboard_tab_children),
    DEVICES(R.string.dashboard_tab_devices)
}
