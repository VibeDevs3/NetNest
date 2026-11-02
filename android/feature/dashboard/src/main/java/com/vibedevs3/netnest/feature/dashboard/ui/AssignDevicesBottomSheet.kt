package com.vibedevs3.netnest.feature.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.theme.NetNestTheme
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.model.AssignableDeviceUiModel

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
    onToggleDevice: (Int) -> Unit,
    onSelectAllUnassigned: () -> Unit,
    onClearAll: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    // Show just available (unassigned) and connected devices per user specification
    val availableDevices = remember(devices) {
        devices.filter { (it.currentProfileName == null || it.isSelected) && it.isConnected }
    }

    val selectedCount = remember(availableDevices) {
        availableDevices.count { it.isSelected }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // 1. HEADER (Title with Blue Close 'X' and optional Back Button)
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
                style = if (onBack != null) {
                    MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                },
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            val effectiveClose = onClose ?: onBack
            if (effectiveClose != null) {
                IconButton(onClick = effectiveClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.dashboard_add_child_cancel),
                        tint = Color(0xFF1A56DB),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        // 2. SUBHEADER (Dynamic Selection Counter + Deselect Coral Pill)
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
                } else {
                    "Select Your Device"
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
                    color = Color(0xFFFF8A80),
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
                            tint = Color(0xFF881337),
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
                            color = Color(0xFF881337)
                        )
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
                                totalCount = availableDevices.size,
                                largeCorner = 24.dp,
                                smallCorner = 6.dp
                            ),
                            onClick = { onToggleDevice(device.id) }
                        )
                    }
                }
            }
        }

        // 4. FOOTER (Two Rounded Buttons: Outlined Cancel & Solid Blue Action)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBack ?: onClose ?: onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_add_child_cancel),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1A56DB),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = when {
                                selectedCount == 0 -> stringResource(R.string.dashboard_assign_devices_cta_none)
                                selectedCount == 1 -> stringResource(R.string.dashboard_assign_devices_cta_add_singular)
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
 * - Exact color contrast from course card reference:
 *     - Selected: Vibrant royal blue (#1558D6) container, crisp white text & hardware icon,
 *       electric blue (#2563EB) circular checkmark button.
 *     - Unselected: Dark surface (#14171F) container, white/onSurface text,
 *       dark circular button (#252932) with grey plus icon (#8C909D).
 * - Hardware device category icon preserved on the left (24dp)
 * - 3 colored pill badges:
 *     - IP Address: Blue pill (#1E88E5)
 *     - MAC Address: Teal pill (#26A69A)
 *     - Connected Time: Green pill (#4CAF50)
 * - Multi-line wrapping with lineHeight = 20.sp (no premature single-line truncation)
 * - Trailing 36dp circular toggle button matching CourseOfferingCard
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
            Color(0xFF1558D6)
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
                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. IP Address Badge (Blue Pill matching Course Card Badge 1)
                    if (device.ipAddress.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(0xFF0D47A1).copy(alpha = 0.55f) else Color(0xFF1E88E5).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = device.ipAddress,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) Color(0xFF90CAF9) else Color(0xFF42A5F5),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // 2. MAC Address Badge (Teal Pill matching Course Card Badge 2)
                    if (device.macAddress.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(0xFF004D40).copy(alpha = 0.55f) else Color(0xFF26A69A).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = device.macAddress,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) Color(0xFF80CBC4) else Color(0xFF4DB6AC),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // 3. Connected Time Badge (Emerald/Green Pill)
                    val timeText = if (device.connectedTime.isNotBlank()) {
                        stringResource(R.string.dashboard_assign_device_connected_at, device.connectedTime)
                    } else {
                        stringResource(R.string.dashboard_assign_device_connected)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) Color(0xFF1B5E20).copy(alpha = 0.55f) else Color(0xFF4CAF50).copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color(0xFFA5D6A7) else Color(0xFF81C784),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Circular Check / Plus Button matching reference design
            Surface(
                shape = CircleShape,
                color = if (isSelected) Color(0xFF2563EB) else Color(0xFF252932),
                modifier = Modifier.size(36.dp),
                onClick = onClick
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = if (isSelected) "Remove from selection" else "Add device",
                        tint = if (isSelected) Color.White else Color(0xFF8C909D),
                        modifier = Modifier.size(20.dp)
                    )
                }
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
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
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
            macAddress = "AA:BB:CC:DD:EE:01",
            connectedTime = "5:30 PM",
            isConnected = true,
            isSelected = true,
            currentProfileName = null
        ),
        AssignableDeviceUiModel(
            id = 2,
            name = "iPhone 15 Pro",
            category = "phone",
            ipAddress = "192.168.1.106",
            macAddress = "AA:BB:CC:DD:EE:02",
            connectedTime = "4:15 PM",
            isConnected = true,
            isSelected = false,
            currentProfileName = null
        ),
        AssignableDeviceUiModel(
            id = 3,
            name = "Samsung Smart TV",
            category = "tv",
            ipAddress = "192.168.1.107",
            macAddress = "AA:BB:CC:DD:EE:03",
            connectedTime = "2:00 PM",
            isConnected = true,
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
