@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.vibedevs3.netnest.feature.devices.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.util.DeviceIconHelper
import com.vibedevs3.netnest.feature.devices.R
import com.vibedevs3.netnest.feature.devices.model.DeviceUiModel
import com.vibedevs3.netnest.feature.devices.model.DevicesEvent
import com.vibedevs3.netnest.feature.devices.model.DevicesUiState
import com.vibedevs3.netnest.feature.devices.ui.components.AssignProfileBottomSheet
import com.vibedevs3.netnest.feature.devices.ui.components.DeviceDetailsBottomSheet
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

    // The ViewModel performs the first scan when the box URL is observed.
    // Skip the first ON_RESUME so entering the screen does not scan twice.
    var hasSeenFirstResume by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasSeenFirstResume) {
            viewModel.onScreenResumed()
        } else {
            hasSeenFirstResume = true
        }
    }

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
                onDismissError = viewModel::onDismissError,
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

    // Device Details Bottom Sheet: Info (Model, IP, MAC) and Actions (Assign to child, Rename)
    uiState.selectedDeviceForDetail?.let { device ->
        DeviceDetailsBottomSheet(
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
    ACTIVE, OFFLINE, UNASSIGNED, PROTECTED, PAUSED
}

@Composable
fun DevicesContent(
    uiState: DevicesUiState,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onConnectBox: () -> Unit,
    onDeviceClicked: (DeviceUiModel) -> Unit,
    onToggleProtection: (DeviceUiModel, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        !uiState.isBoxConfigured -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                NetNestEmptyState(
                    illustrationResId = R.drawable.no_device_empty_state,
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

        uiState.devices.isEmpty() && !uiState.isBoxReachable -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                NetNestEmptyState(
                    illustrationResId = R.drawable.no_device_empty_state,
                    title = stringResource(R.string.devices_empty_offline_title),
                    subtitle = stringResource(R.string.devices_empty_offline_desc),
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
                                Text(stringResource(R.string.devices_empty_offline_action))
                            }
                        }
                    }
                )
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
            var selectedFilter by remember { mutableStateOf(DeviceFilter.ACTIVE) }
            val activeCount = remember(uiState.devices) { uiState.devices.count { it.isOnline } }
            val offlineCount = remember(uiState.devices) { uiState.devices.count { !it.isOnline } }
            val unassignedCount = remember(uiState.devices) { uiState.devices.count { it.assignedProfileName == null } }
            val protectedCount = remember(uiState.devices) { uiState.devices.count { it.isProtected } }
            val pausedCount = remember(uiState.devices) { uiState.devices.count { !it.isProtected } }

            val filteredDevices = remember(uiState.devices, selectedFilter) {
                when (selectedFilter) {
                    DeviceFilter.ACTIVE -> uiState.devices.filter { it.isOnline }
                    DeviceFilter.OFFLINE -> uiState.devices.filter { !it.isOnline }
                    DeviceFilter.UNASSIGNED -> uiState.devices.filter { it.assignedProfileName == null }
                    DeviceFilter.PROTECTED -> uiState.devices.filter { it.isProtected }
                    DeviceFilter.PAUSED -> uiState.devices.filter { !it.isProtected }
                }
            }

            Column(modifier = modifier.fillMaxSize()) {
                // 1. Redesigned Error Banner: Animated, prominent, with Retry & Dismiss
                AnimatedVisibility(
                    visible = uiState.errorMessage != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    uiState.errorMessage?.let { errorText ->
                        DeviceSyncErrorBanner(
                            message = errorText.asString(),
                            onRetry = onRefresh,
                            onDismiss = onDismissError,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                // 2. Redesigned Filter Row: Pinned, scrollable, custom pill chips with integrated badge counts
                DeviceFilterRow(
                    selectedFilter = selectedFilter,
                    onFilterSelected = { selectedFilter = it },
                    activeCount = activeCount,
                    offlineCount = offlineCount,
                    unassignedCount = unassignedCount,
                    protectedCount = protectedCount,
                    pausedCount = pausedCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                // 3. Filtered Devices List or Dedicated Empty State
                if (filteredDevices.isEmpty()) {
                    DeviceFilterEmptyState(
                        filter = selectedFilter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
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
    }
}

/**
 * Pinned modern horizontal filter pills row with integrated badge counts.
 */
@Composable
private fun DeviceFilterRow(
    selectedFilter: DeviceFilter,
    onFilterSelected: (DeviceFilter) -> Unit,
    activeCount: Int,
    offlineCount: Int,
    unassignedCount: Int,
    protectedCount: Int,
    pausedCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DeviceFilterPill(
            label = stringResource(R.string.devices_filter_active),
            count = activeCount,
            isSelected = selectedFilter == DeviceFilter.ACTIVE,
            onClick = { onFilterSelected(DeviceFilter.ACTIVE) }
        )
        DeviceFilterPill(
            label = stringResource(R.string.devices_filter_offline),
            count = offlineCount,
            isSelected = selectedFilter == DeviceFilter.OFFLINE,
            onClick = { onFilterSelected(DeviceFilter.OFFLINE) }
        )
        DeviceFilterPill(
            label = stringResource(R.string.devices_filter_unassigned),
            count = unassignedCount,
            isSelected = selectedFilter == DeviceFilter.UNASSIGNED,
            onClick = { onFilterSelected(DeviceFilter.UNASSIGNED) }
        )
        DeviceFilterPill(
            label = stringResource(R.string.devices_filter_protected),
            count = protectedCount,
            isSelected = selectedFilter == DeviceFilter.PROTECTED,
            onClick = { onFilterSelected(DeviceFilter.PROTECTED) }
        )
        DeviceFilterPill(
            label = stringResource(R.string.devices_filter_paused),
            count = pausedCount,
            isSelected = selectedFilter == DeviceFilter.PAUSED,
            onClick = { onFilterSelected(DeviceFilter.PAUSED) }
        )
    }
}

/**
 * Modern pill chip with embedded count bubble for filter options.
 */
@Composable
private fun DeviceFilterPill(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

/**
 * Modern error banner with distinct errorContainer background, retry CTA, and dismiss action.
 */
@Composable
private fun DeviceSyncErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.devices_error_sync_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Retry action
            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = stringResource(R.string.devices_error_retry),
                    fontWeight = FontWeight.Bold
                )
            }

            // Dismiss action
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.devices_error_dismiss),
                    tint = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Clean empty state displayed when a filter has 0 matching devices, with a clear filter CTA.
 */
@Composable
private fun DeviceFilterEmptyState(
    filter: DeviceFilter,
    modifier: Modifier = Modifier
) {
    val filterLabel = when (filter) {
        DeviceFilter.ACTIVE -> stringResource(R.string.devices_filter_active)
        DeviceFilter.OFFLINE -> stringResource(R.string.devices_filter_offline)
        DeviceFilter.UNASSIGNED -> stringResource(R.string.devices_filter_unassigned)
        DeviceFilter.PROTECTED -> stringResource(R.string.devices_filter_protected)
        DeviceFilter.PAUSED -> stringResource(R.string.devices_filter_paused)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.devices_filter_empty_title, filterLabel),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.devices_filter_empty_desc, filterLabel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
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
            // Row 1: Category Icon + Device Info + Trailing Right Arrow Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Icon Container (no dot)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(16.dp))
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

                // Device Details: Headline, Connected, and Child if assigned
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.headline.ifBlank { stringResource(R.string.devices_fallback_name) },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val presenceText = when {
                        device.isOnline -> stringResource(R.string.devices_status_connected_now)
                        !device.connectedTime.isNullOrBlank() -> stringResource(
                            R.string.devices_card_last_seen_format,
                            device.connectedTime
                        )
                        else -> stringResource(R.string.devices_status_not_seen)
                    }
                    Text(
                        text = presenceText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (device.assignedProfileName != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val avatarRes = device.assignedProfileAvatarRes
                            ?: device.assignedProfileId?.let { KidAvatarHelper.getAvatarForProfile(it, null).drawableResId }
                            ?: KidAvatarHelper.ALL_AVATARS[0].drawableResId

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Image(
                                    painter = painterResource(avatarRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = device.assignedProfileName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // More icon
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
