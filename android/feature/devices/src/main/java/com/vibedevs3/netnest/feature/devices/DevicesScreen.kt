package com.vibedevs3.netnest.feature.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.theme.netnestExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    onNavigateToConnectBox: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
    viewModel: DevicesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DevicesEvent.NavigateToConnectBox -> onNavigateToConnectBox()
                is DevicesEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    val devicesContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refreshDevices(isInitial = false) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DevicesContent(
                uiState = uiState,
                onRefresh = { viewModel.refreshDevices(isInitial = false) },
                onConnectBox = viewModel::onConnectBoxClicked,
                onDeviceClicked = viewModel::onDeviceClicked,
                onRenameClicked = viewModel::onRenameClicked,
                onAssignProfileClicked = viewModel::onAssignProfileClicked,
                onAssignPolicyOverrideClicked = viewModel::onAssignPolicyOverrideClicked,
                onToggleProtection = viewModel::onToggleProtection,
                onDeleteClicked = viewModel::onDeleteClicked,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showTopBar) {
        Scaffold(
            topBar = {
                NetNestTopAppBar(
                    title = stringResource(R.string.devices_title),
                    actions = {
                        IconButton(
                            onClick = { viewModel.refreshDevices(isInitial = false) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.devices_refresh)
                            )
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            devicesContent(innerPadding)
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            devicesContent(PaddingValues(0.dp))
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

        // Device Detail Bottom Sheet
        uiState.selectedDeviceForDetail?.let { device ->
            DeviceDetailBottomSheet(
                device = device,
                isUpdating = uiState.updatingDeviceId == device.id,
                onToggleProtection = { enabled -> viewModel.onToggleProtection(device, enabled) },
                onChangeProfileClicked = { viewModel.onAssignProfileClicked(device) },
                onChangeOverrideClicked = { viewModel.onAssignPolicyOverrideClicked(device) },
                onRenameClicked = { viewModel.onRenameClicked(device) },
                onDeleteClicked = { viewModel.onDeleteClicked(device) },
                onDismiss = viewModel::onDismissDetail
            )
        }

        // Rename Device Dialog
        if (uiState.selectedDeviceForRename != null) {
            DeviceRenameDialog(
                currentName = uiState.renameInput,
                isRenaming = uiState.isRenaming,
                onNameChange = viewModel::onRenameInputChanged,
                onConfirm = viewModel::onConfirmRename,
                onDismiss = viewModel::onDismissRename
            )
        }

        // Profile Assignment Bottom Sheet
        uiState.selectedDeviceForProfileAssignment?.let { device ->
            AssignProfileBottomSheet(
                device = device,
                profiles = uiState.profiles,
                isAssigning = uiState.isAssigningProfile,
                onProfileSelected = viewModel::onConfirmAssignProfile,
                onDismiss = viewModel::onDismissAssignProfile
            )
        }

        // Policy Override Bottom Sheet
        uiState.selectedDeviceForPolicyOverride?.let { device ->
            AssignPolicyOverrideBottomSheet(
                device = device,
                policies = uiState.policies,
                isAssigning = uiState.isAssigningPolicyOverride,
                onPolicySelected = viewModel::onConfirmAssignPolicyOverride,
                onDismiss = viewModel::onDismissAssignPolicyOverride
            )
        }

        // Delete Device Dialog
        uiState.selectedDeviceForDelete?.let { device ->
            DeviceDeleteDialog(
                deviceName = device.headline.ifBlank { stringResource(R.string.devices_fallback_name) },
                isDeleting = uiState.isDeleting,
                onConfirm = viewModel::onConfirmDelete,
                onDismiss = viewModel::onDismissDelete
            )
        }
    }

enum class DeviceFilter {
    ALL, UNASSIGNED, ONLINE, PAUSED
}

@Composable
fun DevicesContent(
    uiState: DevicesUiState,
    onRefresh: () -> Unit,
    onConnectBox: () -> Unit,
    onDeviceClicked: (DeviceUiModel) -> Unit,
    onRenameClicked: (DeviceUiModel) -> Unit,
    onAssignProfileClicked: (DeviceUiModel) -> Unit,
    onAssignPolicyOverrideClicked: (DeviceUiModel) -> Unit,
    onToggleProtection: (DeviceUiModel, Boolean) -> Unit,
    onDeleteClicked: (DeviceUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        !uiState.isBoxConnected -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                NetNestEmptyState(
                    illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_box,
                    title = stringResource(R.string.devices_empty_unconnected_title),
                    subtitle = stringResource(R.string.devices_empty_unconnected_desc),
                    action = {
                        Button(onClick = onConnectBox) {
                            Text(stringResource(R.string.devices_empty_unconnected_action))
                        }
                    }
                )
            }
        }

        uiState.isLoading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(40.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.devices_syncing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        uiState.devices.isEmpty() -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                NetNestEmptyState(
                    illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_devices,
                    title = stringResource(R.string.devices_empty_no_devices_title),
                    subtitle = stringResource(R.string.devices_empty_no_devices_desc),
                    action = {
                        OutlinedButton(
                            onClick = onRefresh,
                            enabled = !uiState.isRefreshing
                        ) {
                            if (uiState.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.devices_syncing))
                            } else {
                                Text(stringResource(R.string.devices_empty_no_devices_action))
                            }
                        }
                    }
                )
            }
        }

        else -> {
            var selectedFilter by remember { mutableStateOf(DeviceFilter.ALL) }
            val unassignedCount = remember(uiState.devices) { uiState.devices.count { it.assignedProfileName == null } }
            val onlineCount = remember(uiState.devices) { uiState.devices.count { it.isOnline } }
            val pausedCount = remember(uiState.devices) { uiState.devices.count { !it.isProtected } }

            val filteredDevices = remember(uiState.devices, selectedFilter) {
                when (selectedFilter) {
                    DeviceFilter.ALL -> uiState.devices
                    DeviceFilter.UNASSIGNED -> uiState.devices.filter { it.assignedProfileName == null }
                    DeviceFilter.ONLINE -> uiState.devices.filter { it.isOnline }
                    DeviceFilter.PAUSED -> uiState.devices.filter { !it.isProtected }
                }
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.errorMessage != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uiState.errorMessage.asString(),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // Unassigned devices alert banner (Parents-First reminder)
                if (unassignedCount > 0) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.devices_unassigned_banner_title, unassignedCount),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.devices_unassigned_banner_desc, unassignedCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { selectedFilter = DeviceFilter.UNASSIGNED },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.devices_unassigned_banner_action),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter chips row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == DeviceFilter.ALL,
                            onClick = { selectedFilter = DeviceFilter.ALL },
                            label = { Text(stringResource(R.string.devices_filter_all, uiState.devices.size)) }
                        )
                        FilterChip(
                            selected = selectedFilter == DeviceFilter.UNASSIGNED,
                            onClick = { selectedFilter = DeviceFilter.UNASSIGNED },
                            label = { Text(stringResource(R.string.devices_filter_unassigned, unassignedCount)) }
                        )
                        FilterChip(
                            selected = selectedFilter == DeviceFilter.ONLINE,
                            onClick = { selectedFilter = DeviceFilter.ONLINE },
                            label = { Text(stringResource(R.string.devices_filter_online, onlineCount)) }
                        )
                        FilterChip(
                            selected = selectedFilter == DeviceFilter.PAUSED,
                            onClick = { selectedFilter = DeviceFilter.PAUSED },
                            label = { Text(stringResource(R.string.devices_filter_paused, pausedCount)) }
                        )
                    }
                }

                items(filteredDevices, key = { it.id }) { device ->
                    DeviceCard(
                        device = device,
                        isUpdating = uiState.updatingDeviceId == device.id,
                        onDeviceClicked = { onDeviceClicked(device) },
                        onRenameClicked = { onRenameClicked(device) },
                        onAssignProfileClicked = { onAssignProfileClicked(device) },
                        onAssignPolicyOverrideClicked = { onAssignPolicyOverrideClicked(device) },
                        onToggleProtection = { enabled -> onToggleProtection(device, enabled) },
                        onDeleteClicked = { onDeleteClicked(device) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

internal fun getCategoryIconRes(category: String): Int {
    return when (category.lowercase()) {
        "smart_tv", "tv" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_tv
        "smartphone", "phone" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone
        "computer", "pc", "laptop" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_pc
        "router", "gateway", "access_point" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_router
        else -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic
    }
}

@Composable
private fun DeviceCard(
    device: DeviceUiModel,
    isUpdating: Boolean,
    onDeviceClicked: () -> Unit,
    onRenameClicked: () -> Unit,
    onAssignProfileClicked: () -> Unit,
    onAssignPolicyOverrideClicked: () -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    onDeleteClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    NetNestCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onDeviceClicked)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Icon with status badge in an M3 Expressive container
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = getCategoryIconRes(device.deviceCategory)),
                            contentDescription = null,
                            tint = if (device.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Online status indicator dot with TalkBack semantics
                    val statusDescription = stringResource(
                        if (device.isOnline) R.string.devices_status_online else R.string.devices_status_offline
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                if (device.isOnline) MaterialTheme.netnestExtendedColors.statusOnline else MaterialTheme.colorScheme.outline
                            )
                            .semantics { contentDescription = statusDescription }
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    // Headline: Custom name or detected hardware model
                    Text(
                        text = device.headline.ifBlank { stringResource(R.string.devices_fallback_name) },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Secondary hardware badge (shown if user set custom name)
                    device.secondaryModel?.let { modelName ->
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.devices_model_label, modelName),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    val ipDisplay = device.ipAddress ?: stringResource(R.string.devices_ip_pending)
                    Text(
                        text = stringResource(
                            R.string.devices_ip_mac,
                            ipDisplay,
                            device.macAddress
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val assignedName = device.assignedProfileName
                        if (assignedName != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAssignProfileClicked)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.devices_assigned_to, assignedName),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAssignProfileClicked)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.devices_unassigned),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        val overrideName = device.overridePolicyName
                        if (!overrideName.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAssignPolicyOverrideClicked)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.devices_override_badge, overrideName),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Controls on the right: Protection switch & More options menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Protection switch
                val toggleDesc = stringResource(
                    R.string.devices_toggle_protection_desc,
                    device.headline.ifBlank { stringResource(R.string.devices_fallback_name) }
                )
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Switch(
                        checked = device.isProtected,
                        onCheckedChange = onToggleProtection,
                        enabled = !isUpdating,
                        modifier = Modifier.semantics { contentDescription = toggleDesc }
                    )
                }

                // More Options Menu
                Box {
                    val moreOptionsDesc = stringResource(
                        R.string.devices_action_more,
                        device.headline.ifBlank { stringResource(R.string.devices_fallback_name) }
                    )
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = moreOptionsDesc }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.devices_action_assign_profile)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onAssignProfileClicked()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.devices_action_policy_override)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onAssignPolicyOverrideClicked()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.devices_action_rename)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRenameClicked()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.devices_action_delete),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClicked()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceRenameDialog(
    currentName: String,
    isRenaming: Boolean,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isRenaming) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.devices_rename_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = currentName,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.devices_rename_dialog_label)) },
                    singleLine = true,
                    enabled = !isRenaming,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = currentName.isNotBlank() && !isRenaming,
                shape = RoundedCornerShape(50)
            ) {
                if (isRenaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(stringResource(R.string.devices_rename_dialog_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isRenaming,
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.devices_rename_dialog_cancel))
            }
        }
    )
}

@Composable
private fun DeviceDeleteDialog(
    deviceName: String,
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.devices_delete_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.devices_delete_dialog_desc, deviceName),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(50)
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(stringResource(R.string.devices_delete_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.devices_delete_dialog_cancel))
            }
        }
    )
}
