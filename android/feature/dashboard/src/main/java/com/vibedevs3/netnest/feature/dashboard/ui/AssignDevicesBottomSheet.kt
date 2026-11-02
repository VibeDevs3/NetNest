package com.vibedevs3.netnest.feature.dashboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.vibedevs3.netnest.core.ui.theme.NetNestTheme
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.model.AssignableDeviceUiModel

/**
 * Assign Devices view conforming to the consistent full-screen dialog design:
 * - Dialog Top Bar: Circular surface back/close icon buttons with bold title.
 * - Subheader: Dynamic counter and soft Deselect chip when items are selected.
 * - Device Cards: Matching CourseOfferingCard design with grouped corners,
 *   hardware category icon, device name, and two pill badges (Category and IP/Status).
 * - Sticky Bottom CTA: Single full-width primary button matching dialog background.
 */
@Composable
fun AssignDevicesContent(
    devices: List<AssignableDeviceUiModel>,
    onToggleDevice: (Int) -> Unit,
    onSelectAllUnassigned: () -> Unit,
    onClearAll: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    // Show just available (unassigned) devices per user specification
    val availableDevices = remember(devices) {
        devices.filter { it.currentProfileName == null }
    }

    val selectedCount = remember(availableDevices) {
        availableDevices.count { it.isSelected }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // 1. FULL-SCREEN DIALOG TOP APP BAR (Consistent with AddChildProfileDialog & AvatarPicker)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                                contentDescription = stringResource(R.string.dashboard_add_child_cancel),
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

                if (onClose != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(36.dp)
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.dashboard_add_child_cancel),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
            modifier = Modifier.padding(bottom = 6.dp)
        )

        // 2. SUBHEADER (Dynamic Selection Counter + Deselect Action Chip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedCount > 0) {
                    if (selectedCount == 1) "1 Device Selected" else "$selectedCount Devices Selected"
                } else {
                    "Select Your Device"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (selectedCount > 0) {
                DeviceActionChip(
                    text = if (selectedCount == 1) "Deselect" else "Deselect all",
                    icon = Icons.Rounded.Clear,
                    onClick = onClearAll,
                    containerColor = Color(0xFFFF8A80).copy(alpha = 0.35f),
                    contentColor = Color(0xFFD32F2F)
                )
            }
        }

        // 3. SCROLLABLE MIDDLE CONTENT (CourseOfferingCard Pattern)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (availableDevices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.dashboard_add_child_no_devices_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.dashboard_add_child_no_devices_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                        DeviceOfferingCard(
                            device = device,
                            isSelected = device.isSelected,
                            shape = groupedCornerShape(
                                index = index,
                                totalCount = availableDevices.size
                            ),
                            onClick = { onToggleDevice(device.id) }
                        )
                    }
                }
            }
        }

        // 4. FULL-SCREEN DIALOG STICKY BOTTOM CTA CONTAINER
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                )
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = if (selectedCount > 0) {
                                stringResource(R.string.dashboard_assign_devices_cta_with_count, selectedCount)
                            } else {
                                stringResource(R.string.dashboard_assign_devices_cta_none)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Action chip matching CourseActionChip design with rounded pill shape,
 * custom container/content colors and compact icon padding.
 */
@Composable
private fun DeviceActionChip(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        shape = RoundedCornerShape(50),
        colors = AssistChipDefaults.assistChipColors(
            containerColor = containerColor,
            labelColor = contentColor,
            leadingIconContentColor = contentColor
        ),
        border = null,
        elevation = null
    )
}

/**
 * Concrete device card matching CourseOfferingCard reference design:
 * - Grouped corner shape (24dp large outer corners, 6dp small inner corners)
 * - Exact color contrast from course card reference:
 *     - Selected: Deep royal blue (#133A84) container, crisp white text & hardware icon,
 *       vibrant primary blue (#1A56DB) trailing button with white checkmark.
 *     - Unselected: Dark surface (#13151B) container, onSurface text,
 *       dark button (#242831) with grey plus icon.
 * - Hardware device category icon preserved on the left (24dp)
 * - Category pill badge (Blue) and IP / status pill badge (Teal)
 * - Multi-line wrapping with lineHeight = 20.sp (no premature single-line truncation)
 * - Trailing button matching CourseOfferingCard dimensions (36dp height, 30dp width)
 */
@Composable
fun DeviceOfferingCard(
    device: AssignableDeviceUiModel,
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deviceIconRes = when (device.category.lowercase()) {
        "phone", "mobile", "smartphone" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone
        "pc", "laptop", "desktop", "computer" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_pc
        "tv", "smart_tv", "television" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_tv
        "router", "gateway" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_router
        else -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 1.5.dp),
        shape = shape,
        color = if (isSelected) {
            Color(0xFF133A84)
        } else {
            Color(0xFF13151B)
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
                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Category Badge (Blue Pill)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) Color(0xFF1E88E5).copy(alpha = 0.35f) else Color(0xFF1E88E5).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = device.category.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color(0xFF90CAF9) else Color(0xFF1E88E5),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    // IP Address / Available Badge (Teal Pill)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) Color(0xFF26A69A).copy(alpha = 0.35f) else Color(0xFF26A69A).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (device.ipAddress.isNotBlank()) device.ipAddress else "Available",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color(0xFF80CBC4) else Color(0xFF26A69A),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .height(36.dp)
                    .width(30.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (isSelected) Color(0xFF1A56DB) else Color(0xFF242831),
                    contentColor = if (isSelected) Color.White else Color(0xFF969AA4)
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

/**
 * Dedicated modal sheet for assigning devices to a child profile.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignDevicesBottomSheet(
    devices: List<AssignableDeviceUiModel>,
    onToggleDevice: (Int) -> Unit,
    onSelectAllUnassigned: () -> Unit,
    onClearAll: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = modifier
    ) {
        AssignDevicesContent(
            devices = devices,
            onToggleDevice = onToggleDevice,
            onSelectAllUnassigned = onSelectAllUnassigned,
            onClearAll = onClearAll,
            onConfirm = onConfirm,
            onClose = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        )
    }
}

@Preview(name = "Assign Devices Content Preview", showBackground = true)
@Composable
private fun AssignDevicesContentPreview() {
    val sampleDevices = listOf(
        AssignableDeviceUiModel(
            id = 1,
            name = "MacBook Pro M3 Max",
            category = "laptop",
            ipAddress = "192.168.1.105",
            isSelected = true,
            currentProfileName = null
        ),
        AssignableDeviceUiModel(
            id = 2,
            name = "iPhone 15 Pro",
            category = "phone",
            ipAddress = "192.168.1.106",
            isSelected = false,
            currentProfileName = null
        ),
        AssignableDeviceUiModel(
            id = 3,
            name = "Samsung Smart TV",
            category = "tv",
            ipAddress = "192.168.1.107",
            isSelected = false,
            currentProfileName = null
        )
    )

    NetNestTheme(darkTheme = true) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            AssignDevicesContent(
                devices = sampleDevices,
                onToggleDevice = {},
                onSelectAllUnassigned = {},
                onClearAll = {},
                onConfirm = {},
                onClose = {}
            )
        }
    }
}

