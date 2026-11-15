package com.vibedevs3.netnest.feature.dashboard.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestHeroCard
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeBoxProtectionStrip
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeTopAppBar
import com.vibedevs3.netnest.feature.dashboard.ui.components.LiteBlockedDomainsBottomSheet
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteBlockedDomain
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteDashboardViewModel
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteDeviceFilter
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteDeviceUiModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LiteDashboardScreen(
    onConnectBox: () -> Unit = {},
    onPairAnotherBox: () -> Unit = onConnectBox,
    onManageBoxProfile: () -> Unit = onConnectBox,
    viewModel: LiteDashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissErrorMessage()
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissUserMessage()
        }
    }

    Scaffold(
        topBar = {
            HomeTopAppBar(
                user = uiState.user,
                onAddBox = onPairAnotherBox
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Universal Box Protection Hero Strip (Shared Component)
                HomeBoxProtectionStrip(
                    boxTitle = uiState.boxName,
                    isConnected = uiState.isBoxReachable,
                    isFilteringEnabled = uiState.isFilteringEnabled,
                    isTogglingFiltering = uiState.isTogglingFiltering,
                    filteringPausedUntil = uiState.filteringPausedUntil,
                    isPausingFiltering = uiState.isPausingFiltering,
                    onManageBoxProfile = onManageBoxProfile,
                    onToggleFiltering = { viewModel.toggleGlobalFiltering(it) },
                    onPauseProtection = { viewModel.pauseProtection(it) },
                    onResumeProtection = { viewModel.resumeProtection() }
                )

                // 2. Blocked Domains Card (NetNest One Dashboard Hero Card Pattern)
                LiteBlockedDomainsCard(
                    domains = uiState.blockedDomains,
                    onClick = { viewModel.openBlockedDomainsSheet() }
                )

                // 3. Dedicated Discovered LAN Devices Section
                LiteDevicesSection(
                    devices = uiState.filteredDevices,
                    totalDeviceCount = uiState.devices.size,
                    activeCount = uiState.activeDeviceCount,
                    offlineCount = uiState.offlineDeviceCount,
                    selectedFilter = uiState.deviceFilter,
                    onFilterSelected = { viewModel.setDeviceFilter(it) },
                    onToggleDeviceProtection = { id, enabled -> viewModel.toggleDeviceProtection(id, enabled) },
                    onDeviceClick = { viewModel.openDeviceDetail(it) },
                    onRenameClick = { viewModel.openRenameDialog(it) }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Blocked Domains Bottom Sheet (Design pattern matching features.children AddDomainRuleBottomSheet)
    if (uiState.showBlockedDomainsSheet) {
        LiteBlockedDomainsBottomSheet(
            domains = uiState.blockedDomains,
            domainInput = uiState.newDomainInput,
            isSaving = uiState.isSavingDomain,
            errorMessage = uiState.domainActionError,
            onInputChange = { viewModel.updateNewDomainInput(it) },
            onAddDomain = { viewModel.addBlockedDomain() },
            onDeleteDomain = { viewModel.deleteBlockedDomain(it) },
            onDismiss = { viewModel.dismissBlockedDomainsSheet() }
        )
    }

    // Rename Device Dialog
    uiState.selectedDeviceForRename?.let { device ->
        RenameDeviceDialog(
            currentName = device.name,
            renameInput = uiState.renameInput,
            isSaving = uiState.isRenamingDevice,
            onInputChange = { viewModel.updateRenameInput(it) },
            onConfirm = { viewModel.confirmRenameDevice() },
            onDismiss = { viewModel.dismissRenameDialog() }
        )
    }

    // Device Detail Bottom Sheet
    uiState.selectedDeviceForDetail?.let { device ->
        LiteDeviceDetailBottomSheet(
            device = device,
            onToggleProtection = { enabled ->
                viewModel.toggleDeviceProtection(device.id, enabled)
            },
            onRenameClick = {
                viewModel.dismissDeviceDetail()
                viewModel.openRenameDialog(device)
            },
            onDismiss = { viewModel.dismissDeviceDetail() }
        )
    }
}

/**
 * Dedicated Card for Blocked Domains on NetNest Lite.
 * Styled matching the NetNest One Dashboard Screen Cards pattern:
 * - 32dp rounded hero card container
 * - Left circular surface with themed icon (Icons.Rounded.Block)
 * - Title and NetNestStatusPill badge
 * - Trailing chevron button
 * - HorizontalDivider
 * - Explanatory caption
 * - Built-in & custom domain chips preview with "+N more" badge
 * - Entire card clickable to open the [LiteBlockedDomainsBottomSheet]
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiteBlockedDomainsCard(
    domains: List<LiteBlockedDomain>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NetNestHeroCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Blocked Domains",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                NetNestStatusPill(
                    level = if (domains.isNotEmpty()) NetNestStatusLevel.WARNING else NetNestStatusLevel.NEUTRAL,
                    label = "${domains.size} Active Rules"
                )
            }

            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .height(36.dp)
                    .width(30.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Manage blocked domains",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Hardware DNS filtering blocks these domains across all network clients. Tap to view built-in & custom rules or add new domains.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (domains.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    domains.take(5).forEach { domainItem ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = domainItem.domain,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (domains.size > 5) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "+${domains.size - 5} more",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Section for Discovered LAN Devices on NetNest Lite.
 */
@Composable
private fun LiteDevicesSection(
    devices: List<LiteDeviceUiModel>,
    totalDeviceCount: Int,
    activeCount: Int,
    offlineCount: Int,
    selectedFilter: LiteDeviceFilter,
    onFilterSelected: (LiteDeviceFilter) -> Unit,
    onToggleDeviceProtection: (String, Boolean) -> Unit,
    onDeviceClick: (LiteDeviceUiModel) -> Unit,
    onRenameClick: (LiteDeviceUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Devices,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Connected Devices",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "$totalDeviceCount total",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Filter Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == LiteDeviceFilter.ALL,
                onClick = { onFilterSelected(LiteDeviceFilter.ALL) },
                label = { Text("All ($totalDeviceCount)") },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )

            FilterChip(
                selected = selectedFilter == LiteDeviceFilter.ACTIVE,
                onClick = { onFilterSelected(LiteDeviceFilter.ACTIVE) },
                label = { Text("Active ($activeCount)") },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )

            FilterChip(
                selected = selectedFilter == LiteDeviceFilter.OFFLINE,
                onClick = { onFilterSelected(LiteDeviceFilter.OFFLINE) },
                label = { Text("Offline ($offlineCount)") },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }

        if (devices.isEmpty()) {
            NetNestCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No devices found in this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            devices.forEach { device ->
                LiteDeviceItemCard(
                    device = device,
                    onToggleProtection = { onToggleDeviceProtection(device.id, it) },
                    onClick = { onDeviceClick(device) },
                    onRename = { onRenameClick(device) }
                )
            }
        }
    }
}

/**
 * Individual Device Card with 1-tap Protection Switch and Rename Action.
 */
@Composable
private fun LiteDeviceItemCard(
    device: LiteDeviceUiModel,
    onToggleProtection: (Boolean) -> Unit,
    onClick: () -> Unit,
    onRename: () -> Unit,
    modifier: Modifier = Modifier
) {
    NetNestCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (device.isOnline) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            when {
                                device.name.contains("tv", ignoreCase = true) -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_tv
                                device.name.contains("phone", ignoreCase = true) || device.name.contains("ipad", ignoreCase = true) || device.name.contains("galaxy", ignoreCase = true) -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone
                                device.name.contains("mac", ignoreCase = true) || device.name.contains("pc", ignoreCase = true) || device.name.contains("laptop", ignoreCase = true) -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_pc
                                else -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic
                            }
                        ),
                        contentDescription = null,
                        tint = if (device.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(
                        onClick = onRename,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename ${device.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = device.ip,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NetNestStatusPill(
                        level = if (device.isOnline) NetNestStatusLevel.ONLINE else NetNestStatusLevel.OFFLINE,
                        label = if (device.isOnline) "Active" else "Offline"
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // 1-Tap Protection Switch
            if (device.isToggling) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Switch(
                    checked = !device.isBlocked,
                    onCheckedChange = onToggleProtection
                )
            }
        }
    }
}

/**
 * Rename Client Device Dialog.
 */
@Composable
private fun RenameDeviceDialog(
    currentName: String,
    renameInput: String,
    isSaving: Boolean,
    onInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Rename Device",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Assign a friendly name for this device (e.g. 'Emma's Tablet' or 'Living Room TV').",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = onInputChange,
                    label = { Text("Device Name") },
                    placeholder = { Text(currentName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isSaving && renameInput.isNotBlank(),
                shape = RoundedCornerShape(50)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}

/**
 * Device Details Modal Bottom Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiteDeviceDetailBottomSheet(
    device: LiteDeviceUiModel,
    onToggleProtection: (Boolean) -> Unit,
    onRenameClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    NetNestStatusPill(
                        level = if (device.isOnline) NetNestStatusLevel.ONLINE else NetNestStatusLevel.OFFLINE,
                        label = if (device.isOnline) "Connected to Wi-Fi" else "Offline"
                    )
                }

                OutlinedButton(
                    onClick = onRenameClick,
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rename")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Network info rows
            DetailRow(label = "IP Address", value = device.ip)
            DetailRow(label = "MAC Address", value = device.mac)
            DetailRow(
                label = "DNS Protection",
                value = if (!device.isBlocked) "Protected (Active)" else "Bypassed / Unprotected"
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Filter DNS on this device",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "When active, blocked domains and hardware rules apply to this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = !device.isBlocked,
                        onCheckedChange = onToggleProtection
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontFamily = if (value.contains(":") || value.contains(".")) FontFamily.Monospace else FontFamily.Default
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
