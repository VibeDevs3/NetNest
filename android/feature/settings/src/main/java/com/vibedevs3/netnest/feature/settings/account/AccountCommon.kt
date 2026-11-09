package com.vibedevs3.netnest.feature.settings.account

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.vibedevs3.netnest.core.ui.theme.NetNestCoral
import com.vibedevs3.netnest.core.ui.theme.NetNestViolet
import com.vibedevs3.netnest.domain.auth.model.FamilyRole

@StringRes
fun FamilyRole.getLabelResId(): Int = when (this) {
    FamilyRole.FATHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_father
    FamilyRole.MOTHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_mother
    FamilyRole.GUARDIAN -> com.vibedevs3.netnest.core.ui.R.string.profile_role_guardian
    FamilyRole.BROTHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_brother
    FamilyRole.SISTER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_sister
    FamilyRole.OTHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_other
}

@Composable
fun InitialsAvatarBadge(
    initials: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(NetNestViolet, NetNestCoral)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = textStyle,
            color = Color.White
        )
    }
}
