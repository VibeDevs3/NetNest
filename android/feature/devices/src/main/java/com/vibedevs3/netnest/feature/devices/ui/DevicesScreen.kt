@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.vibedevs3.netnest.feature.devices.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.util.DeviceIconHelper
import com.vibedevs3.netnest.feature.devices.R
import com.vibedevs3.netnest.feature.devices.model.DeviceUiModel
import com.vibedevs3.netnest.feature.devices.model.DevicesEvent
import com.vibedevs3.netnest.feature.devices.model.DevicesUiState
import com.vibedevs3.netnest.feature.devices.ui.components.AssignProfileBottomSheet
import com.vibedevs3.netnest.feature.devices.ui.components.DeviceActionsBottomSheet
import com.vibedevs3.netnest.feature.devices.viewmodel.DevicesViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DevicesScreen(
    onNavigateToConnectBox: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DevicesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pullToRefreshState = rememberPullToRefreshState()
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
            contentAlignment = Alignment.TopCenter,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = uiState.isRefreshing,
                    containerColor = MaterialTheme.colorScheme.primary,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DevicesContent(
                uiState = uiState,
                onRefresh = { viewModel.refreshDevices(isInitial = false) },
                onConnectBox = viewModel::onConnectBoxClicked,
                onDeviceClicked = viewModel::onDeviceClicked,
                onToggleProtection = viewModel::onToggleProtection,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    Scaffold(
        topBar = {
            NetNestTopAppBar(
                title = stringResource(R.string.devices_title)
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        devicesContent(innerPadding)
    }

    // Device Actions Bottom Sheet: "Assign to child" and "Rename device"
    uiState.selectedDeviceForDetail?.let { device ->
        DeviceActionsBottomSheet(
            device = device,
            onAssignToChildClicked = { viewModel.onAssignProfileClicked(device) },
            onRenameClicked = { viewModel.onRenameClicked(device) },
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
    onToggleProtection: (DeviceUiModel, Boolean) -> Unit,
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

        uiState.isLoading && uiState.devices.isEmpty() -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LoadingIndicator(
                        modifier = Modifier.size(48.dp),
                        color = MaterialTheme.colorScheme.primary,
                        polygons = LoadingIndicatorDefaults.IndeterminateIndicatorPolygons
                    )
                    Spacer(modifier = Modifier.height(16.dp))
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (uiState.errorMessage != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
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

                // Filter chips row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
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
                        onToggleProtection = { enabled -> onToggleProtection(device, enabled) }
                    )
                }
            }
        }
    }
}

internal fun getCategoryIconRes(category: String): Int {
    return DeviceIconHelper.getDeviceIconRes(category)
}

@Composable
private fun DeviceCard(
    device: DeviceUiModel,
    isUpdating: Boolean,
    onDeviceClicked: () -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    NetNestCard(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        onClick = onDeviceClicked,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Row 1: Category Icon (without dot) + Device Info + Trailing Right Arrow Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Category Icon Container (Green status dot removed per user requirement)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = getCategoryIconRes(device.deviceCategory)),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Device Details: Headline, Model, IP, MAC (and Child if assigned)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.headline.ifBlank { stringResource(R.string.devices_fallback_name) },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val modelValue = when {
                        !device.brand.isNullOrBlank() && !device.model.isNullOrBlank() -> {
                            if (device.model.startsWith(device.brand, ignoreCase = true)) {
                                device.model
                            } else {
                                "${device.brand} ${device.model}"
                            }
                        }
                        !device.model.isNullOrBlank() -> device.model
                        !device.brand.isNullOrBlank() -> device.brand
                        else -> stringResource(R.string.devices_unknown_value)
                    }
                    Text(
                        text = stringResource(R.string.devices_card_model_line, modelValue),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val ipValue = device.ipAddress ?: stringResource(R.string.devices_ip_pending)
                    Text(
                        text = stringResource(R.string.devices_card_ip_line, ipValue),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val macValue = device.macAddress.ifBlank { stringResource(R.string.devices_unknown_value) }
                    Text(
                        text = stringResource(R.string.devices_card_mac_line, macValue),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (device.assignedProfileName != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.devices_card_child_line, device.assignedProfileName),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Trailing Right Arrow Button (Rename icon button removed per user requirement)
                IconButton(
                    onClick = onDeviceClicked,
                    modifier = Modifier
                        .height(36.dp)
                        .width(30.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.devices_action_more, device.headline),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Anchored DNS Protection Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (device.isProtected) {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                                } else {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
                                }
                            ),
                            contentDescription = null,
                            tint = if (device.isProtected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.devices_dns_protection),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUpdating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            val toggleDesc = stringResource(
                                R.string.devices_toggle_protection_desc,
                                device.headline.ifBlank { stringResource(R.string.devices_fallback_name) }
                            )
                            Switch(
                                checked = device.isProtected,
                                onCheckedChange = onToggleProtection,
                                modifier = Modifier.semantics { contentDescription = toggleDesc }
                            )
                        }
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                )
            }
        },
        shape = RoundedCornerShape(40.dp),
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
