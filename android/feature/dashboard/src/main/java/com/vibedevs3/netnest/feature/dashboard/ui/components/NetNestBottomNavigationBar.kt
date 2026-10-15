package com.vibedevs3.netnest.feature.dashboard.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.feature.dashboard.model.DashboardTab

/**
 * NetNest Material 3 Bottom Navigation Bar following DIUBottomNavigationBar reference design.
 * Features a subtle 0.5dp top outline divider, transparent container with tonal elevation,
 * dynamic filled/outlined icon state switching, bold active typography, and primary-toned
 * selection indicators.
 */
@Composable
fun NetNestBottomNavigationBar(
    selectedTab: DashboardTab,
    onTabSelected: (DashboardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
            thickness = 0.5.dp,
            modifier = Modifier.fillMaxWidth()
        )
        NavigationBar(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            containerColor = Color.Transparent,
            tonalElevation = 3.dp
        ) {
            DashboardTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(tab) },
                    icon = {
                        Box {
                            Icon(
                                painter = painterResource(
                                    id = if (isSelected) tab.selectedIcon else tab.unselectedIcon
                                ),
                                contentDescription = stringResource(id = tab.labelResId),
                                modifier = Modifier.size(
                                    if (isSelected) 24.dp else 22.dp
                                )
                            )
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(id = tab.labelResId),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                )
            }
        }
    }
}
