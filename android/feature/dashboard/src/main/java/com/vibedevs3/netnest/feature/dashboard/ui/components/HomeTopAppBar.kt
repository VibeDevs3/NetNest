package com.vibedevs3.netnest.feature.dashboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.vibedevs3.netnest.core.ui.theme.NetNestCoral
import com.vibedevs3.netnest.core.ui.theme.NetNestViolet
import com.vibedevs3.netnest.domain.auth.model.FamilyRole
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel

/**
 * Clean, parent-friendly TopAppBar for the primary Home destination.
 * Displays user profile avatar/initials, display name, and family relationship.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopAppBar(
    user: UserUiModel?,
    onAddBox: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val roleLabelResId = remember(user?.role) {
        FamilyRole.fromStorageKey(user?.role)?.let { role ->
            when (role) {
                FamilyRole.FATHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_father
                FamilyRole.MOTHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_mother
                FamilyRole.GUARDIAN -> com.vibedevs3.netnest.core.ui.R.string.profile_role_guardian
                FamilyRole.BROTHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_brother
                FamilyRole.SISTER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_sister
                FamilyRole.OTHER -> com.vibedevs3.netnest.core.ui.R.string.profile_role_other
            }
        }
    }
    val roleText = if (roleLabelResId != null) {
        stringResource(roleLabelResId)
    } else if (!user?.role.isNullOrBlank()) {
        user.role.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    } else {
        null
    }

    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                // User Avatar / Profile Picture
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val avatarUrl = user?.avatarUrl
                    if (!avatarUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = avatarUrl,
                            contentDescription = stringResource(R.string.dashboard_profile_picture_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            loading = {
                                InitialsBadge(initials = user.initials)
                            },
                            error = {
                                InitialsBadge(initials = user.initials)
                            }
                        )
                    } else {
                        InitialsBadge(initials = user?.initials ?: "NN")
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = user?.displayName?.ifBlank { null }
                            ?: stringResource(R.string.dashboard_user_fallback),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (roleText != null) {
                        Text(
                            text = roleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        actions = {
            IconButton(
                onClick = onAddBox,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.dashboard_home_add_box_content_desc),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        ),
        modifier = modifier
    )
}

@Composable
internal fun InitialsBadge(
    initials: String,
    modifier: Modifier = Modifier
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
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}
