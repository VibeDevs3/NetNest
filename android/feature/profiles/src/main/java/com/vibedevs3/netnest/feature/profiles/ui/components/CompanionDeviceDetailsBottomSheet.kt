package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.simpleVerticalScrollbar
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.feature.profiles.R

/**
 * Material 3 Expressive Companion Device Details Bottom Sheet.
 * Displays real-time shield statuses and parental anti-bypass security for a paired child phone.
 * All content groups use Material 3 Expressive groupedCornerShape() styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionDeviceDetailsBottomSheet(
    childName: String,
    deviceName: String = "Child Phone",
    onRePairClick: () -> Unit,
    onUnpairClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()

    NetNestModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            // ==================== FIXED HEADER ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.child_profile_manage_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val statusPillShape = RoundedCornerShape(percent = 50)
                    Surface(
                        shape = statusPillShape,
                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                        contentColor = Color(0xFF047857),
                        modifier = Modifier.clip(statusPillShape)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Text(
                                text = stringResource(R.string.child_profile_manage_status_online),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(
                        R.string.child_profile_manage_sheet_subtitle,
                        childName.ifBlank { "Child" }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // ==================== SCROLLABLE BODY WITH SCROLLBAR ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .simpleVerticalScrollbar(scrollState)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.child_profile_manage_shields_section),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Grouped 4 Shield Items
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CompanionShieldRow(
                        index = 0,
                        totalCount = 4,
                        title = stringResource(R.string.child_profile_manage_shield_admin_title),
                        description = stringResource(R.string.child_profile_manage_shield_admin_desc),
                        badgeLabel = stringResource(R.string.child_profile_manage_badge_protected)
                    )

                    CompanionShieldRow(
                        index = 1,
                        totalCount = 4,
                        title = stringResource(R.string.child_profile_manage_shield_access_title),
                        description = stringResource(R.string.child_profile_manage_shield_access_desc),
                        badgeLabel = stringResource(R.string.child_profile_manage_badge_guarding)
                    )

                    CompanionShieldRow(
                        index = 2,
                        totalCount = 4,
                        title = stringResource(R.string.child_profile_manage_shield_vpn_title),
                        description = stringResource(R.string.child_profile_manage_shield_vpn_desc),
                        badgeLabel = stringResource(R.string.child_profile_manage_badge_active)
                    )

                    CompanionShieldRow(
                        index = 3,
                        totalCount = 4,
                        title = stringResource(R.string.child_profile_manage_shield_battery_title),
                        description = stringResource(R.string.child_profile_manage_shield_battery_desc),
                        badgeLabel = stringResource(R.string.child_profile_manage_badge_always_active)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Re-pair Action Button
                val rePairBtnShape = RoundedCornerShape(percent = 50)
                OutlinedButton(
                    onClick = onRePairClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(rePairBtnShape),
                    shape = rePairBtnShape
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.child_profile_manage_repair_button),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // ==================== FIXED FOOTER ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val closeBtnShape = RoundedCornerShape(percent = 50)
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(closeBtnShape),
                    shape = closeBtnShape
                ) {
                    Text(
                        text = stringResource(R.string.child_profile_manage_close_button),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val unpairBtnShape = RoundedCornerShape(percent = 50)
                Button(
                    onClick = onUnpairClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(unpairBtnShape),
                    shape = unpairBtnShape,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(
                        text = stringResource(R.string.child_profile_manage_unpair_button),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanionShieldRow(
    index: Int,
    totalCount: Int,
    title: String,
    description: String,
    badgeLabel: String
) {
    val cardShape = groupedCornerShape(index = index, totalCount = totalCount)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val checkCircleShape = CircleShape
            Surface(
                shape = checkCircleShape,
                color = Color(0xFF10B981),
                modifier = Modifier
                    .size(32.dp)
                    .clip(checkCircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val pillShape = RoundedCornerShape(percent = 50)
            Surface(
                shape = pillShape,
                color = Color(0xFF10B981).copy(alpha = 0.15f),
                modifier = Modifier.clip(pillShape)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF047857),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
