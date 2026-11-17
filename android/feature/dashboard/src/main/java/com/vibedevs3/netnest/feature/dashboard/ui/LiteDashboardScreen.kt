package com.vibedevs3.netnest.feature.dashboard.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.model.LITE_BUILT_IN_CATEGORIES
import com.vibedevs3.netnest.feature.dashboard.model.liteBuiltInCategoryFor
import com.vibedevs3.netnest.feature.dashboard.ui.components.BoxReauthBottomSheet
import com.vibedevs3.netnest.feature.dashboard.ui.components.BoxSessionExpiredBanner
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeBoxProtectionStrip
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeTopAppBar
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeUnpairedCard
import com.vibedevs3.netnest.feature.dashboard.ui.components.LiteBlockedDomainsBottomSheet
import com.vibedevs3.netnest.feature.dashboard.ui.components.NetNestBoxUnreachableCard
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteBlockedDomain
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteDashboardViewModel
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteDeviceFilter
import com.vibedevs3.netnest.feature.dashboard.viewmodel.LiteDeviceUiModel
import com.vibedevs3.netnest.feature.devices.model.DeviceUiModel
import com.vibedevs3.netnest.feature.devices.ui.DeviceCard
import com.vibedevs3.netnest.feature.devices.ui.DeviceFilterPill
import com.vibedevs3.netnest.feature.devices.ui.DeviceRenameDialog
import com.vibedevs3.netnest.feature.devices.ui.components.DeviceDetailsBottomSheet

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
    val pullToRefreshState = rememberPullToRefreshState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResumeRevalidate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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
        if (uiState.isLoading && uiState.user == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator(
                    modifier = Modifier.size(48.dp),
                    color = MaterialTheme.colorScheme.primary,
                    polygons = LoadingIndicatorDefaults.IndeterminateIndicatorPolygons
                )
            }
        } else {
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) },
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
                if (!uiState.isBoxConfigured) {
                    HomeUnpairedCard(onConnectBox = onConnectBox)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        when {
                            !uiState.isBoxReachable -> NetNestBoxUnreachableCard(
                                boxName = uiState.boxName,
                                boxModel = uiState.boxModel,
                                isCheckingReachability = uiState.isCheckingReachability,
                                onRetryConnection = { viewModel.retryBoxConnection() },
                                onManageBoxProfile = onManageBoxProfile
                            )
                            else -> {
                                if (uiState.isBoxSessionExpired) {
                                    BoxSessionExpiredBanner(
                                        onClick = { viewModel.showReauthPasscodeSheet() }
                                    )
                                }

                                HomeBoxProtectionStrip(
                                    boxTitle = uiState.boxTitle,
                                    isConnected = uiState.isBoxReachable,
                                    isFilteringEnabled = uiState.isFilteringEnabled,
                                    isTogglingFiltering = uiState.isTogglingFiltering,
                                    filteringPausedUntil = uiState.filteringPausedUntil,
                                    isPausingFiltering = uiState.isPausingFiltering,
                                    onManageBoxProfile = onManageBoxProfile,
                                    onToggleFiltering = { viewModel.toggleGlobalFiltering(it) },
                                    onPauseProtection = { viewModel.pauseProtection(it) },
                                    onResumeProtection = { viewModel.resumeProtection() },
                                    pauseDescription = stringResource(R.string.dashboard_pause_desc_devices)
                                )

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiteBlockedDomainsCard(domains = uiState.blockedDomains)
                                    AddDomainRow(onClick = { viewModel.openBlockedDomainsSheet() })
                                }

                                // 3. Dedicated Discovered LAN Devices Section
                                LiteDevicesSection(
                                    devices = uiState.filteredDevices,
                                    activeCount = uiState.activeDeviceCount,
                                    offlineCount = uiState.offlineDeviceCount,
                                    selectedFilter = uiState.deviceFilter,
                                    onFilterSelected = { viewModel.setDeviceFilter(it) },
                                    onToggleDeviceProtection = { id, enabled -> viewModel.toggleDeviceProtection(id, enabled) },
                                    onDeviceClick = { viewModel.openDeviceDetail(it) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Box Reauth Passcode Bottom Sheet
    if (uiState.showReauthPasscodeSheet) {
        BoxReauthBottomSheet(
            isSubmitting = uiState.isReauthenticating,
            errorMessage = uiState.reauthError,
            onReauthenticate = viewModel::reauthenticateBox,
            onDismiss = viewModel::dismissReauthPasscodeSheet
        )
    }

    // Blocked Domains Bottom Sheet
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

    val detailDevice = uiState.selectedDeviceForDetail?.let { selected ->
        uiState.devices.find { it.id == selected.id } ?: selected
    }
    detailDevice?.let { device ->
        DeviceDetailsBottomSheet(
            device = device.toDeviceUiModel(),
            onAssignToChildClicked = {},
            onRenameClicked = {
                viewModel.dismissDeviceDetail()
                viewModel.openRenameDialog(device)
            },
            onDismiss = { viewModel.dismissDeviceDetail() },
            showAssignToChild = false
        )
    }

    uiState.selectedDeviceForRename?.let { device ->
        DeviceRenameDialog(
            currentName = uiState.renameInput.ifBlank { device.name },
            isRenaming = uiState.isRenamingDevice,
            onNameChange = { viewModel.updateRenameInput(it) },
            onConfirm = { viewModel.confirmRenameDevice() },
            onDismiss = { viewModel.dismissRenameDialog() }
        )
    }
}

/**
 * Dashboard card for NetNest Lite blocked domains.
 * Built-in protection context only. Add Domain sits below this card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiteBlockedDomainsCard(
    domains: List<LiteBlockedDomain>,
    modifier: Modifier = Modifier
) {
    val extraDomains = domains
        .map { it.domain }
        .filter { it.isNotBlank() && liteBuiltInCategoryFor(it) == null }
        .distinct()
    val contextLabels = LITE_BUILT_IN_CATEGORIES.map { stringResource(it.labelResId) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_block),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.dashboard_lite_blocked_domains_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.dashboard_lite_blocked_domains_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                contextLabels.forEach { label ->
                    DomainContextChip(label)
                }
                extraDomains.forEach { domain ->
                    DomainContextChip(domain)
                }
            }
        }
    }
}

@Composable
private fun AddDomainRow(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.dashboard_lite_blocked_domains_add),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DomainContextChip(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/**
 * Dedicated Section for Discovered LAN Devices on NetNest Lite.
 */
@Composable
private fun LiteDevicesSection(
    devices: List<LiteDeviceUiModel>,
    activeCount: Int,
    offlineCount: Int,
    selectedFilter: LiteDeviceFilter,
    onFilterSelected: (LiteDeviceFilter) -> Unit,
    onToggleDeviceProtection: (String, Boolean) -> Unit,
    onDeviceClick: (LiteDeviceUiModel) -> Unit,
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
            Text(
                text = stringResource(R.string.dashboard_lite_devices_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeviceFilterPill(
                label = stringResource(com.vibedevs3.netnest.feature.devices.R.string.devices_filter_active),
                count = activeCount,
                isSelected = selectedFilter == LiteDeviceFilter.ACTIVE,
                onClick = { onFilterSelected(LiteDeviceFilter.ACTIVE) }
            )
            DeviceFilterPill(
                label = stringResource(com.vibedevs3.netnest.feature.devices.R.string.devices_filter_offline),
                count = offlineCount,
                isSelected = selectedFilter == LiteDeviceFilter.OFFLINE,
                onClick = { onFilterSelected(LiteDeviceFilter.OFFLINE) }
            )
        }

        if (devices.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.dashboard_lite_devices_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        } else {
            devices.forEach { device ->
                DeviceCard(
                    device = device.toDeviceUiModel(),
                    onDeviceClicked = { onDeviceClick(device) },
                    onAssignClicked = {},
                    protectionEnabled = !device.isBlocked,
                    isProtectionToggling = device.isToggling,
                    onProtectionToggle = { enabled -> onToggleDeviceProtection(device.id, enabled) }
                )
            }
        }
    }
}

private fun LiteDeviceUiModel.toDeviceUiModel(): DeviceUiModel {
    return DeviceUiModel(
        id = id.toIntOrNull() ?: 0,
        name = name,
        deviceCategory = deviceCategory,
        ipAddress = ip.takeUnless { it.equals("Unknown IP", ignoreCase = true) },
        macAddress = mac,
        isOnline = isOnline,
        isProtected = !isBlocked,
        isBlocked = isBlocked
    )
}
