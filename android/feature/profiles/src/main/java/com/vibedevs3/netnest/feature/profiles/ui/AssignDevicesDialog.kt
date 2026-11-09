package com.vibedevs3.netnest.feature.profiles.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.core.ui.util.DeviceIconHelper
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.AssignableDeviceUiModel

/**
 * Assign Devices view conforming exactly to the Course Offering Card reference design:
 * - Header: Bold title ("Assign Devices") with vibrant blue close 'X' button (and optional back button).
 * - Subheader: Dynamic counter ("1 Device Selected") and soft coral pink pill ("✕ Deselect").
 * - Device Cards: Matching CourseOfferingCard design with grouped corners,
 *   hardware device category icon, device name, and 3 colored pill badges (IP, MAC, Connected Time).
 *   Selected cards render with vibrant royal blue (#1558D6) and electric blue circular check button.
 *   Unselected cards render with dark surface (#14171F) and dark circular plus button (#252932).
 * - Footer: Two rounded buttons side-by-side: Outlined "Cancel" and Solid Blue "Assign X Devices" (48dp height, 24dp shape).
 */
@Composable
fun AssignDevicesContent(
    devices: List<AssignableDeviceUiModel>,
    inputedChildName: String,
    onToggleDevice: (Int) -> Unit,
    onClearAll: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    isSyncing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    isBoxConfigured: Boolean = true,
    isBoxReachable: Boolean = true,
    onConnectBox: (() -> Unit)? = null
) {
    val isUnpaired = !isBoxConfigured
    val isOffline = isBoxConfigured && !isBoxReachable

    // Room SSOT + Stale-While-Revalidate: All discovered household devices remain visible
    // and assignable even if sleeping or offline.
    // Order: assigned to current profile first, then connected, then alphabetically.
    val availableDevices = remember(devices, isUnpaired) {
        if (isUnpaired) {
            emptyList()
        } else {
            devices.sortedWith(
                compareByDescending<AssignableDeviceUiModel> { it.isAssignedToCurrentProfile }
                    .thenByDescending { it.isConnected }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    val selectedCount = remember(availableDevices) {
        availableDevices.count { it.isSelected }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {
        // 1. HEADER (Title with Blue Close 'X')
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(36.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(com.vibedevs3.netnest.core.ui.R.string.top_bar_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = stringResource(R.string.dashboard_assign_devices_sheet_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        if (isSyncing && availableDevices.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp)
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }



        // 2. SUBHEADER (Dynamic Selection Counter + Deselect Coral Pill)
        if (!isUnpaired && availableDevices.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
            Text(
                text = if (selectedCount > 0) {
                    if (selectedCount == 1) {
                        stringResource(R.string.dashboard_assign_devices_selected_singular)
                    } else {
                        stringResource(R.string.dashboard_assign_devices_selected_plural, selectedCount)
                    }
                } else if (inputedChildName.isNotBlank()) {
                    stringResource(R.string.dashboard_assign_devices_sheet_select_devices_to_user, inputedChildName )
                } else {
                   stringResource(R.string.dashboard_assign_devices_sheet_select_devices_to_no_user)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (selectedCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.errorContainer,
                    onClick = onClearAll,
                    modifier = Modifier.height(32.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedCount == 1) {
                                stringResource(R.string.dashboard_assign_devices_action_deselect)
                            } else {
                                "Deselect all"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
        }

        // Offline Banner: When appliance is temporarily unreachable but Room has cached devices
        if (isOffline && availableDevices.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(id = R.drawable.home_max),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dashboard_assign_devices_offline_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRefresh != null) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.dashboard_assign_devices_retry_button),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. SCROLLABLE MIDDLE CONTENT (CourseOfferingCard Pattern)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (isUnpaired) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.home_max),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.dashboard_assign_devices_unpaired_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.dashboard_assign_devices_unpaired_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (onConnectBox != null) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = onConnectBox,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_connect_box_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            } else if (availableDevices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSyncing) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(40.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.dashboard_assign_devices_syncing_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.dashboard_assign_devices_syncing_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (isOffline) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = ImageVector.vectorResource(id = R.drawable.home_max),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.dashboard_assign_devices_offline_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.dashboard_assign_devices_offline_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (onRefresh != null) {
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = onRefresh,
                                    enabled = !isSyncing,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.dashboard_assign_devices_retry_button),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.dashboard_assign_devices_empty_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.dashboard_assign_devices_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (onRefresh != null) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onRefresh,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.dashboard_assign_devices_refresh_button),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = 8.dp
                    )
                ) {
                    itemsIndexed(
                        items = availableDevices,
                        key = { _, device -> device.id }
                    ) { index, device ->
                        val isManagedByOther = !device.isAssignedToCurrentProfile &&
                            device.currentProfileName != null
                        DeviceOfferingCard(
                            device = device,
                            isSelected = device.isSelected,
                            isSelectable = !isManagedByOther,
                            shape = groupedCornerShape(
                                index = index,
                                totalCount = availableDevices.size,
                                largeCorner = 24.dp,
                                smallCorner = 6.dp
                            ),
                            onClick = {
                                if (!isManagedByOther) onToggleDevice(device.id)
                            }
                        )
                    }
                }
            }
        }

        // 4. FOOTER (Single Rounded Full-Width Blue Button) - shown whenever devices are available
        if (!isUnpaired && availableDevices.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 16.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = when (selectedCount) {
                                0 -> stringResource(R.string.dashboard_assign_devices_cta_none)
                                1 -> stringResource(R.string.dashboard_assign_devices_cta_add_singular)
                                else -> stringResource(R.string.dashboard_assign_devices_cta_add_with_count, selectedCount)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Concrete device card matching CourseOfferingCard reference design:
 * - Grouped corner shape (24dp large outer corners, 6dp small inner corners)
 * - MaterialTheme.colorScheme tokens for selected and unselected states:
 *     - Selected: primaryContainer background, onPrimaryContainer text & icon, primary button.
 *     - Unselected: surfaceContainerLowest background, onSurface text, surfaceContainerHigh button.
 * - Hardware device category icon preserved on the left (24dp)
 * - Device type displayed as a stylized chip (primaryContainer / primary)
 * - Plain text metadata: IP, Mac Address, Connected time
 * - Trailing 36dp x 30dp toggle button matching CourseOfferingCard
 */
@Composable
fun DeviceOfferingCard(
    device: AssignableDeviceUiModel,
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectable: Boolean = true
) {
    val deviceIconRes = DeviceIconHelper.getDeviceIconRes(device.category)

    val deviceTypeLabel = when (device.category.lowercase()) {
        "phone", "mobile", "smartphone" -> stringResource(R.string.dashboard_assign_device_type_phone)
        "pc", "desktop", "computer" -> stringResource(R.string.dashboard_assign_device_type_pc)
        "laptop" -> stringResource(R.string.dashboard_assign_device_type_laptop)
        "tv", "smart_tv", "television" -> stringResource(R.string.dashboard_assign_device_type_tv)
        "router", "gateway" -> stringResource(R.string.dashboard_assign_device_type_router)
        "tablet" -> "Tablet"
        else -> if (device.category.isNotBlank() && device.category.lowercase() != "generic") {
            device.category.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else {
            stringResource(R.string.dashboard_assign_device_type_generic)
        }
    }

    Surface(
        onClick = onClick,
        enabled = isSelectable,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isSelectable) 1f else 0.55f)
            .padding(vertical = 1.5.dp),
        shape = shape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hardware Device Icon
            Icon(
                painter = painterResource(deviceIconRes),
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Device Type Chip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        }
                    ) {
                        Text(
                            text = deviceTypeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Presence Badge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                        } else if (device.isConnected) {
                            Color(0xFF1FB652) // Light green for online
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = if (device.isConnected) {
                                stringResource(R.string.dashboard_assign_device_status_online)
                            } else {
                                stringResource(R.string.dashboard_assign_device_status_offline)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else if (device.isConnected) {
                                Color(0xFF05491A) // Dark green for online
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Metadata plain text: IP, Mac Address, Connected
                val metaTextColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (device.ipAddress.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.dashboard_assign_device_ip_format, device.ipAddress),
                            style = MaterialTheme.typography.bodySmall,
                            color = metaTextColor
                        )
                    }
                    if (device.macAddress.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.dashboard_assign_device_mac_format, device.macAddress),
                            style = MaterialTheme.typography.bodySmall,
                            color = metaTextColor
                        )
                    }
                    val connectedDisplay = if (device.isConnected) {
                        device.connectedTime.ifBlank {
                            stringResource(R.string.dashboard_assign_device_connected)
                        }
                    } else {
                        device.connectedTime.ifBlank {
                            stringResource(R.string.dashboard_assign_device_unknown_time)
                        }
                    }
                    Text(
                        text = if (device.isConnected) {
                            stringResource(R.string.dashboard_assign_device_connected_format, connectedDisplay)
                        } else {
                            stringResource(R.string.dashboard_assign_device_last_seen_format, connectedDisplay)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = metaTextColor
                    )
                    if (!device.isProtectionEnabled) {
                        Text(
                            text = stringResource(R.string.dashboard_assign_device_paused),
                            style = MaterialTheme.typography.bodySmall,
                            color = metaTextColor
                        )
                    }
                    if (!isSelectable && device.currentProfileName != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.dashboard_assign_devices_managed_by,
                                    device.currentProfileName
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Add / Added toggle button (height = 36dp, width = 30dp matching course card reference)
            if (isSelectable) {
                IconButton(
                    onClick = onClick,
                    modifier = Modifier
                        .height(36.dp)
                        .width(30.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = if (isSelected) "Remove from selection" else "Add device",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
