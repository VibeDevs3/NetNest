package com.vibedevs3.netnest.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.R

/**
 * Compact height for secondary and non-home primary TopAppBars (30% reduction from M3 default 64.dp).
 */
val CompactTopAppBarHeight: Dp = 45.dp

/**
 * Unified action button container size for top app bars to ensure consistent alignment.
 */
val TopBarActionButtonSize: Dp = 40.dp

/**
 * Unified action button icon size for top app bars (Material 3 standard).
 */
val TopBarActionIconSize: Dp = 24.dp

/**
 * Standard primary NetNest TopAppBar with left-aligned title, optional subtitle, and actions.
 * Conforms to Material 3 Expressive guidelines with compact 45.dp height.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetNestTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
        titleContentColor = MaterialTheme.colorScheme.onBackground
    )
) {
    TopAppBar(
        title = {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = title,
                    style = if (subtitle.isNullOrBlank()) {
                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = colors,
        expandedHeight = CompactTopAppBarHeight,
        modifier = modifier
    )
}

/**
 * Secondary / full-screen TopAppBar with centered title, back navigation arrow, and optional actions.
 * Strictly adheres to secondary screen rules: centered title, back arrow on the left, optional
 * action on the right, and NO subtitle beneath the title. Reduced by 30% to 45.dp height.
 * Typography, colors, and action sizing match [NetNestTopAppBar] exactly for complete visual consistency.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetNestSecondaryTopAppBar(
    title: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
        titleContentColor = MaterialTheme.colorScheme.onBackground
    )
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(TopBarActionButtonSize)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.top_bar_back),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(TopBarActionIconSize)
                )
            }
        },
        actions = actions,
        colors = colors,
        expandedHeight = CompactTopAppBarHeight,
        modifier = modifier
    )
}

/**
 * Standardized action button for all NetNest TopAppBars ensuring identical touch target,
 * icon sizing, and colors across all screens.
 */
@Composable
fun NetNestTopBarActionButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(TopBarActionButtonSize)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(TopBarActionIconSize)
        )
    }
}

/**
 * Overload of [NetNestTopBarActionButton] supporting drawable painters with identical dimensions.
 */
@Composable
fun NetNestTopBarActionButton(
    painter: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(TopBarActionButtonSize)
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(TopBarActionIconSize)
        )
    }
}
