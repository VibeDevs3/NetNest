package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * Represents the DNS protection / filtering status of the NetNest Box.
 *
 * Status semantics:
 * - [PROTECTED]: Authoritatively confirmed that DNS filtering and network protection are active.
 * - [NOT_PROTECTED]: Authoritatively confirmed that DNS filtering / protection is disabled or paused.
 * - [UNAVAILABLE]: Protection state cannot be verified (e.g. backend /health probe only verifies
 *   process reachability without exposing DNS filtering toggle, or Box is unreachable).
 */
enum class BoxProtectionStatus(
    @param:StringRes val labelResId: Int,
    @param:DrawableRes val iconResId: Int
) {
    PROTECTED(
        labelResId = R.string.dashboard_home_status_protected,
        iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
    ),
    NOT_PROTECTED(
        labelResId = R.string.dashboard_home_status_not_protected,
        iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
    ),
    UNAVAILABLE(
        labelResId = R.string.dashboard_home_status_protection_unavailable,
        iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
    )
}
