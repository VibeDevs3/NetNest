package com.vibedevs3.netnest.feature.auth.model

import androidx.annotation.StringRes
import com.vibedevs3.netnest.core.ui.R
import com.vibedevs3.netnest.domain.auth.model.FamilyRole

/**
 * Returns the localized string resource ID corresponding to this [FamilyRole].
 */
@StringRes
fun FamilyRole.getLabelResId(): Int = when (this) {
    FamilyRole.FATHER -> R.string.profile_role_father
    FamilyRole.MOTHER -> R.string.profile_role_mother
    FamilyRole.GUARDIAN -> R.string.profile_role_guardian
    FamilyRole.BROTHER -> R.string.profile_role_brother
    FamilyRole.SISTER -> R.string.profile_role_sister
    FamilyRole.OTHER -> R.string.profile_role_other
}

