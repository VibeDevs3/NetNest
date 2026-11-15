package com.vibedevs3.netnest.feature.dashboard.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.core.ui.components.NetNestHeroCard
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardUiState

/**
 * Universal Box identity, live filtering switch, and temporary quick pause control.
 * Server-authoritative: the switch reflects the box's reported state, and a pause
 * carries the expiry the box persisted.
 */
@Composable
fun HomeBoxProtectionStrip(
    boxTitle: String,
    isConnected: Boolean,
    isFilteringEnabled: Boolean,
    isTogglingFiltering: Boolean,
    filteringPausedUntil: String?,
    isPausingFiltering: Boolean,
    onManageBoxProfile: () -> Unit,
    onToggleFiltering: (Boolean) -> Unit,
    onPauseProtection: (Int) -> Unit,
    onResumeProtection: () -> Unit,
    pauseDescription: String = stringResource(R.string.dashboard_pause_desc),
    modifier: Modifier = Modifier
) {
    val isPaused = filteringPausedUntil != null && !isFilteringEnabled
    val pausedUntilLabel = filteringPausedUntil?.let { NetNestTimeFormat.formatIsoClock(it) }

    NetNestHeroCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(38.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                contentDescription = stringResource(R.string.dashboard_home_box_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(width = 64.dp, height = 48.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = boxTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                NetNestStatusPill(
                    level = if (isConnected) NetNestStatusLevel.ONLINE else NetNestStatusLevel.OFFLINE,
                    label = stringResource(
                        if (isConnected) R.string.dashboard_home_status_connected
                        else R.string.dashboard_status_offline
                    )
                )
            }

            IconButton(
                onClick = onManageBoxProfile,
                modifier = Modifier
                    .height(36.dp)
                    .width(30.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.dashboard_home_manage_box),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isFilteringEnabled) {
                                com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                            } else {
                                com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
                            }
                        ),
                        contentDescription = null,
                        tint = if (isFilteringEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_global_filtering_label),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!isFilteringEnabled) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.dashboard_global_filtering_desc_off),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (isTogglingFiltering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    val switchDesc = stringResource(
                        if (isFilteringEnabled) R.string.dashboard_filtering_switch_on
                        else R.string.dashboard_filtering_switch_off
                    )
                    Switch(
                        checked = isFilteringEnabled,
                        onCheckedChange = onToggleFiltering,
                        modifier = Modifier.semantics {
                            contentDescription = switchDesc
                        }
                    )
                }
            }
        }

        // Temporary pause control
        if (isPaused || isFilteringEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 16.dp)
            ) {
                if (isPaused) {
                    Text(
                        text = stringResource(
                            R.string.dashboard_pause_active,
                            pausedUntilLabel ?: ""
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onResumeProtection,
                        enabled = !isPausingFiltering,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isPausingFiltering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.dashboard_quick_pause_resume),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                } else {
                    Text(
                        text = pauseDescription,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val pauseOptions = listOf(
                            15 to R.string.dashboard_quick_pause_15m,
                            30 to R.string.dashboard_quick_pause_30m,
                            60 to R.string.dashboard_quick_pause_1h
                        )
                        pauseOptions.forEach { (minutes, labelRes) ->
                            OutlinedButton(
                                onClick = { onPauseProtection(minutes) },
                                enabled = !isPausingFiltering,
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                        .copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Convenience overload consuming full [DashboardUiState] for NetNest One.
 */
@Composable
fun HomeBoxProtectionStrip(
    uiState: DashboardUiState,
    onManageBoxProfile: () -> Unit,
    onToggleFiltering: (Boolean) -> Unit,
    onPauseProtection: (Int) -> Unit,
    onResumeProtection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val boxTitle = uiState.systemInfo?.boxName?.takeIf { it.isNotBlank() }
        ?: uiState.systemInfo?.boxModel?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.dashboard_home_box_title)

    HomeBoxProtectionStrip(
        boxTitle = boxTitle,
        isConnected = uiState.isBoxReachable,
        isFilteringEnabled = uiState.isFilteringEnabled,
        isTogglingFiltering = uiState.isTogglingFiltering,
        filteringPausedUntil = uiState.filteringPausedUntil,
        isPausingFiltering = uiState.isPausingFiltering,
        onManageBoxProfile = onManageBoxProfile,
        onToggleFiltering = onToggleFiltering,
        onPauseProtection = onPauseProtection,
        onResumeProtection = onResumeProtection,
        modifier = modifier
    )
}
