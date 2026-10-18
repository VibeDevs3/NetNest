package com.vibedevs3.netnest.feature.dashboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestGridCard
import com.vibedevs3.netnest.core.ui.components.NetNestHeroCard
import com.vibedevs3.netnest.core.ui.components.NetNestInfoDialog
import com.vibedevs3.netnest.feature.dashboard.ui.components.ParentUserGuideSheet

import com.vibedevs3.netnest.core.ui.components.NetNestSectionHeader
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.feature.dashboard.model.DashboardTab
import com.vibedevs3.netnest.feature.dashboard.model.FamilySegment
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeTopAppBar
import com.vibedevs3.netnest.feature.dashboard.ui.components.NetNestBottomNavigationBar
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardNavigationEvent
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardUiState
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardViewModel

private const val TERMS_OF_SERVICE_URL = "https://vibedevs3.github.io/NetNest-Legal/terms.html"
private const val PRIVACY_POLICY_URL = "https://vibedevs3.github.io/NetNest-Legal/privacy.html"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onSignOut: () -> Unit,
    onConnectBox: () -> Unit = {},
    onManageBoxProfile: () -> Unit = onConnectBox,
    devicesTabContent: (@Composable () -> Unit)? = null,
    childrenTabContent: (@Composable () -> Unit)? = null,
    policiesTabContent: (@Composable () -> Unit)? = null,
    schedulesTabContent: (@Composable () -> Unit)? = null,
    onNavigateToActivity: () -> Unit = {},
    onNavigateToDiagnostics: () -> Unit = {},
    onNavigateToRouterGuide: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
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

    LaunchedEffect(Unit) {
        viewModel.navigationEvents.collect { event ->
            when (event) {
                DashboardNavigationEvent.NavigateToAuth -> onSignOut()
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissError()
        }
    }

    Scaffold(
        topBar = {
            when (uiState.selectedTab) {
                DashboardTab.HOME -> HomeTopAppBar(
                    user = uiState.user,
                    onAddBox = onConnectBox
                )
                DashboardTab.FAMILY -> NetNestTopAppBar(
                    title = stringResource(DashboardTab.FAMILY.topBarTitleResId)
                )
                DashboardTab.POLICIES -> if (policiesTabContent == null) {
                    NetNestTopAppBar(
                        title = stringResource(DashboardTab.POLICIES.topBarTitleResId)
                    )
                }
                DashboardTab.SCHEDULES -> if (schedulesTabContent == null) {
                    NetNestTopAppBar(
                        title = stringResource(DashboardTab.SCHEDULES.topBarTitleResId)
                    )
                }
                DashboardTab.MORE -> NetNestTopAppBar(
                    title = stringResource(DashboardTab.MORE.topBarTitleResId)
                )
            }
        },
        bottomBar = {
            NetNestBottomNavigationBar(
                selectedTab = uiState.selectedTab,
                onTabSelected = { tab -> viewModel.selectTab(tab) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (uiState.isLoading && uiState.user == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            when (uiState.selectedTab) {
                DashboardTab.HOME -> HomeTabContent(
                    uiState = uiState,
                    onRetrySync = { viewModel.retryProfileSync() },
                    onConnectBox = onConnectBox,
                    onManageBoxProfile = onManageBoxProfile,
                    onToggleFiltering = { enabled -> viewModel.toggleGlobalFiltering(enabled) },
                    onRetryBoxConnection = { viewModel.retryBoxConnection() },
                    onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) },
                    onNavigateToSchedules = { viewModel.selectTab(DashboardTab.SCHEDULES) },
                    onNavigateToPolicies = { viewModel.selectTab(DashboardTab.POLICIES) },
                    onNavigateToChildren = {
                        viewModel.selectFamilySegment(FamilySegment.CHILDREN)
                        viewModel.selectTab(DashboardTab.FAMILY)
                    },
                    onNavigateToDevices = {
                        viewModel.selectFamilySegment(FamilySegment.DEVICES)
                        viewModel.selectTab(DashboardTab.FAMILY)
                    },
                    onNavigateToActivity = onNavigateToActivity,
                    onPauseProtection = { minutes -> viewModel.pauseProtection(minutes) },
                    onResumeProtection = { viewModel.resumeProtection() },
                    modifier = Modifier.padding(innerPadding)
                )
                DashboardTab.FAMILY -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    FamilySegmentSwitcher(
                        selectedSegment = uiState.familySegment,
                        onSegmentSelected = { segment -> viewModel.selectFamilySegment(segment) }
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        when (uiState.familySegment) {
                            FamilySegment.CHILDREN -> if (childrenTabContent != null) {
                                childrenTabContent()
                            } else {
                                ChildrenTabContent(
                                    uiState = uiState,
                                    onConnectBox = onConnectBox,
                                    onRetryBoxConnection = { viewModel.retryBoxConnection() },
                                    onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            FamilySegment.DEVICES -> if (devicesTabContent != null) {
                                devicesTabContent()
                            } else {
                                NetNestEmptyState(
                                    illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_devices,
                                    title = stringResource(R.string.dashboard_devices_title),
                                    subtitle = stringResource(R.string.dashboard_devices_unconnected_desc),
                                    action = {
                                        Button(onClick = onConnectBox) {
                                            Text(stringResource(R.string.dashboard_connect_box_button))
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
                DashboardTab.POLICIES -> if (policiesTabContent != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        policiesTabContent()
                    }
                }
                DashboardTab.SCHEDULES -> if (schedulesTabContent != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        schedulesTabContent()
                    }
                }
                DashboardTab.MORE -> MoreTabContent(
                    isLoading = uiState.isLoading,
                    onSignOut = { viewModel.signOut() },
                    onManageBoxProfile = onManageBoxProfile,
                    onNavigateToPolicies = { viewModel.selectTab(DashboardTab.POLICIES) },
                    onNavigateToSchedules = { viewModel.selectTab(DashboardTab.SCHEDULES) },
                    onNavigateToActivity = onNavigateToActivity,
                    onNavigateToDiagnostics = onNavigateToDiagnostics,
                    onNavigateToRouterGuide = onNavigateToRouterGuide,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FamilySegmentSwitcher(
    selectedSegment: FamilySegment,
    onSegmentSelected: (FamilySegment) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        FamilySegment.entries.forEachIndexed { index, segment ->
            SegmentedButton(
                selected = selectedSegment == segment,
                onClick = { onSegmentSelected(segment) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = FamilySegment.entries.size
                )
            ) {
                Text(text = stringResource(segment.labelResId))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTabContent(
    uiState: DashboardUiState,
    onRetrySync: () -> Unit,
    onConnectBox: () -> Unit,
    onManageBoxProfile: () -> Unit,
    onToggleFiltering: (Boolean) -> Unit,
    onRetryBoxConnection: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateToSchedules: () -> Unit,
    onNavigateToPolicies: () -> Unit = {},
    onNavigateToChildren: () -> Unit = {},
    onNavigateToDevices: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onPauseProtection: (Int) -> Unit = {},
    onResumeProtection: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        val displayHost = remember(uiState.configuredBoxUrl) {
            uiState.configuredBoxUrl
                ?.removePrefix("http://")
                ?.removePrefix("https://")
                ?.trimEnd('/') ?: ""
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cloud Profile Sync Banner (Shown only when failed)
            AnimatedVisibility(
                visible = uiState.profileSyncState is ProfileSyncState.Failed,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.dashboard_sync_pending),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onRetrySync,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_retry_sync),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            if (!uiState.isBoxConfigured) {
                // State: Unpaired Box (Flat Card with zero shadow and zero elevation)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    NetNestEmptyState(
                        illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box,
                        title = stringResource(R.string.dashboard_home_unpaired_headline),
                        subtitle = stringResource(R.string.dashboard_home_unpaired_description),
                        illustrationModifier = Modifier
                            .size(width = 200.dp, height = 135.dp)
                            .padding(bottom = 12.dp),
                        action = {
                            Button(
                                onClick = onConnectBox,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_home_pair_box_button),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (uiState.isBoxReachable) {
                // State: Connected & Reachable Hardware Hero Card (0dp elevation, M3 Expressive)
                Card(
                    onClick = onManageBoxProfile,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: 3D Hardware Appliance Render
                            Image(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                                contentDescription = stringResource(R.string.dashboard_home_box_title),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(width = 64.dp, height = 48.dp)
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            // Middle: Box Identity & Status Pills
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_home_box_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Status Pill 1: Connectivity (Online/Connected)
                                    NetNestStatusPill(
                                        level = NetNestStatusLevel.ONLINE,
                                        label = stringResource(R.string.dashboard_home_status_connected)
                                    )

                                    // Status Pill 2: Protection (House Protected vs Inactive)
                                    NetNestStatusPill(
                                        level = if (uiState.isFilteringEnabled) NetNestStatusLevel.PRIMARY else NetNestStatusLevel.OFFLINE,
                                        label = stringResource(
                                            if (uiState.isFilteringEnabled) R.string.dashboard_home_status_protected_pill
                                            else R.string.dashboard_home_status_unprotected_pill
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Right: Chevron to Manage Box Profile
                            IconButton(
                                onClick = onManageBoxProfile,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.dashboard_home_manage_box),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Global Filtering Control Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dashboard_global_filtering_label),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(
                                        if (uiState.isFilteringEnabled) {
                                            R.string.dashboard_global_filtering_desc_on
                                        } else {
                                            R.string.dashboard_global_filtering_desc_off
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.isFilteringEnabled) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            if (uiState.isTogglingFiltering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Switch(
                                    checked = uiState.isFilteringEnabled,
                                    onCheckedChange = onToggleFiltering,
                                    modifier = Modifier.size(width = 52.dp, height = 48.dp)
                                )
                            }
                        }
                    }
                }

                // Attention Alert: Unassigned Devices Callout
                if (uiState.unassignedDevicesCount > 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dashboard_home_unassigned_devices_alert),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_home_unassigned_devices_desc, uiState.unassignedDevicesCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onNavigateToDevices,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_home_assign_devices_cta),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                // Family Overview / Children Glance Section (WHO & WHAT)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NetNestSectionHeader(
                        title = stringResource(R.string.dashboard_home_family_glance_title),
                        actionLabel = stringResource(R.string.dashboard_home_view_all_action),
                        onActionClick = onNavigateToChildren
                    )

                    if (uiState.familyGlance.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            uiState.familyGlance.forEach { member ->
                                Card(
                                    onClick = onNavigateToChildren,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    modifier = Modifier.width(160.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = member.initials,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }

                                            NetNestStatusPill(
                                                level = if (member.isProtected) NetNestStatusLevel.PRIMARY else NetNestStatusLevel.NEUTRAL,
                                                label = stringResource(
                                                    if (member.isProtected) R.string.dashboard_home_status_protected
                                                    else R.string.dashboard_home_status_not_protected
                                                )
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Text(
                                            text = member.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        val devicesText = when (member.assignedDeviceCount) {
                                            0 -> stringResource(R.string.dashboard_home_child_no_devices)
                                            1 -> stringResource(R.string.dashboard_home_child_devices_count_singular)
                                            else -> stringResource(R.string.dashboard_home_child_devices_count, member.assignedDeviceCount)
                                        }
                                        Text(
                                            text = devicesText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Card(
                            onClick = onNavigateToChildren,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.feature.dashboard.R.drawable.ic_nav_children_outlined),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.dashboard_home_no_profiles_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.dashboard_home_no_profiles_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = onNavigateToChildren,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_home_add_profile_cta),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Layer 3 Family Downtime & Quick Pause Control Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dashboard_quick_pause_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (uiState.isSchedulePaused) {
                                        stringResource(
                                            R.string.dashboard_quick_pause_active_status,
                                            uiState.schedulePausedUntil ?: ""
                                        )
                                    } else {
                                        stringResource(R.string.dashboard_quick_pause_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.isSchedulePaused) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (uiState.isSchedulePaused) {
                            Button(
                                onClick = onResumeProtection,
                                enabled = !uiState.isPausingSchedule,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                if (uiState.isPausingSchedule) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val pauseOptions = listOf(
                                    15 to R.string.dashboard_quick_pause_15m,
                                    30 to R.string.dashboard_quick_pause_30m,
                                    60 to R.string.dashboard_quick_pause_1h
                                )
                                pauseOptions.forEach { (mins, labelRes) ->
                                    OutlinedButton(
                                        onClick = { onPauseProtection(mins) },
                                        enabled = !uiState.isPausingSchedule,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Blocked Security Threats Section (Layer 1 WHAT & Activity)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NetNestSectionHeader(
                        title = stringResource(R.string.dashboard_home_recent_threats_title),
                        actionLabel = stringResource(R.string.dashboard_home_view_activity_action),
                        onActionClick = onNavigateToActivity
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        if (uiState.recentBlockedThreats.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                uiState.recentBlockedThreats.forEachIndexed { index, threat ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = threat.domain,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!threat.category.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = threat.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = threat.formattedTime,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onNavigateToActivity)
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_home_view_full_activity),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.dashboard_home_no_threats_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.dashboard_home_no_threats_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Protection & Network Telemetry Metrics (Layer 1 WHAT)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_protection_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Metric 1: Total Queries Today
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_dns),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = java.text.NumberFormat.getIntegerInstance().format(uiState.totalQueriesToday),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_metrics_queries_title),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Metric 2: Blocked Threats Today
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = java.text.NumberFormat.getIntegerInstance().format(uiState.blockedQueriesToday),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(
                                        R.string.dashboard_metrics_blocked_subtitle,
                                        uiState.blockedQueriesToday,
                                        uiState.blockRatePercentage
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Metric 3: Protected Devices
                    Card(
                        onClick = onNavigateToDevices,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dashboard_metrics_devices_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(
                                        R.string.dashboard_metrics_devices_subtitle,
                                        uiState.protectedDevicesCount,
                                        uiState.totalDevicesCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${uiState.protectedDevicesCount}/${uiState.totalDevicesCount}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                // State: Box Configured but Unreachable (Dedicated Appliance Card)
                NetNestBoxUnreachableCard(
                    displayHost = displayHost,
                    isCheckingReachability = uiState.isCheckingReachability,
                    onRetryConnection = onRetryBoxConnection,
                    onManageBoxProfile = onManageBoxProfile
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreTabContent(
    isLoading: Boolean,
    onSignOut: () -> Unit,
    onManageBoxProfile: () -> Unit,
    onNavigateToPolicies: () -> Unit,
    onNavigateToSchedules: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    onNavigateToRouterGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    var showUserGuideSheet by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }

    if (showUserGuideSheet) {
        ParentUserGuideSheet(
            onDismiss = { showUserGuideSheet = false }
        )
    }

    if (showSignOutConfirmDialog) {
        SignOutConfirmDialog(
            onConfirm = onSignOut,
            onDismiss = { showSignOutConfirmDialog = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Section 1: Secondary Feature Hub Grid (2 columns + full-width Parent Guide)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.dashboard_more_features_section),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    NetNestGridCard(
                        title = stringResource(R.string.dashboard_more_activity_title),
                        description = stringResource(R.string.dashboard_more_activity_desc),
                        icon = painterResource(R.drawable.ic_nav_insights_filled),
                        onClick = onNavigateToActivity
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    NetNestGridCard(
                        title = stringResource(R.string.dashboard_more_box_profile_title),
                        description = stringResource(R.string.dashboard_more_box_profile_desc),
                        icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_router),
                        onClick = onManageBoxProfile
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    NetNestGridCard(
                        title = stringResource(R.string.dashboard_more_system_status_title),
                        description = stringResource(R.string.dashboard_more_system_status_desc),
                        icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_health),
                        onClick = onNavigateToDiagnostics
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    NetNestGridCard(
                        title = stringResource(R.string.dashboard_more_router_setup_title),
                        description = stringResource(R.string.dashboard_more_router_setup_desc),
                        icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_dns),
                        onClick = onNavigateToRouterGuide
                    )
                }
            }

            NetNestGridCard(
                title = stringResource(R.string.dashboard_more_user_guide_title),
                description = stringResource(R.string.dashboard_more_user_guide_desc),
                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_menu_book),
                onClick = { showUserGuideSheet = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 2: Legal & Privacy
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.dashboard_more_legal_section),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )

            NetNestCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { uriHandler.openUri(TERMS_OF_SERVICE_URL) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_more_terms),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { uriHandler.openUri(PRIVACY_POLICY_URL) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_more_privacy),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Section 3: About NetNest
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.dashboard_more_about_section),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )

            NetNestCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_more_version_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.dashboard_more_version_value),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_more_architecture_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.dashboard_more_architecture_value),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Section 4: Account & Session
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.dashboard_more_account_section),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )

            OutlinedButton(
                onClick = { showSignOutConfirmDialog = true },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.error,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = stringResource(R.string.dashboard_sign_out_button),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dashboard_sign_out_button),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SignOutConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dashboard_sign_out_confirm_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.dashboard_sign_out_confirm_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_sign_out_confirm_action),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_sign_out_cancel_action),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp
    )
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChildrenTabContent(
    uiState: DashboardUiState,
    onConnectBox: () -> Unit,
    onRetryBoxConnection: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        val displayHost = remember(uiState.configuredBoxUrl) {
            uiState.configuredBoxUrl
                ?.removePrefix("http://")
                ?.removePrefix("https://")
                ?.trimEnd('/') ?: ""
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            when {
                !uiState.isBoxConfigured -> {
                    NetNestEmptyState(
                        illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_children,
                        title = stringResource(R.string.dashboard_children_title),
                        subtitle = stringResource(R.string.dashboard_children_unconnected_desc),
                        action = {
                            Button(
                                onClick = onConnectBox,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_connect_box_button),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                !uiState.isBoxReachable -> {
                    NetNestEmptyState(
                        illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_children,
                        title = stringResource(R.string.dashboard_children_unreachable_title),
                        subtitle = stringResource(R.string.dashboard_children_unreachable_desc, displayHost),
                        action = {
                            Button(
                                onClick = onRetryBoxConnection,
                                enabled = !uiState.isCheckingReachability,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (uiState.isCheckingReachability) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = stringResource(R.string.dashboard_home_retry_connection),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    // Box Connected & Reachable: Ready to configure profiles
                    NetNestEmptyState(
                        illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_children,
                        title = stringResource(R.string.dashboard_children_connected_empty_title),
                        subtitle = stringResource(R.string.dashboard_children_connected_empty_desc),
                        action = {
                            Button(
                                onClick = { /* Workstream 5: opens child profile creation sheet */ },
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_children_create_profile_button),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * Dedicated Material 3 Expressive Card for NetNest Box when configured but unreachable.
 * Replaces the generic error message with a dedicated appliance status hero surface
 * featuring hardware branding, offline badge, local DNS reassurance, diagnostic checklist,
 * and high-priority action controls (>=48dp touch targets).
 */
@Composable
private fun NetNestBoxUnreachableCard(
    displayHost: String,
    isCheckingReachability: Boolean,
    onRetryConnection: () -> Unit,
    onManageBoxProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Appliance Image + Box Identity & Status + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 3D Hardware Appliance Visual (Unplugged/Offline Box Render)
                Image(
                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box),
                    contentDescription = stringResource(R.string.dashboard_home_box_title),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width = 68.dp, height = 52.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_home_box_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (displayHost.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayHost,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NetNestStatusPill(
                            level = NetNestStatusLevel.OFFLINE,
                            label = stringResource(R.string.dashboard_status_offline)
                        )
                        NetNestStatusPill(
                            level = NetNestStatusLevel.NEUTRAL,
                            label = stringResource(R.string.dashboard_home_status_dns_cached_pill)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onManageBoxProfile,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.dashboard_home_manage_box),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            // Reassurance Container: Local DNS Protection Active
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(22.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dashboard_home_unreachable_dns_active_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.dashboard_home_box_unreachable_reassurance),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Diagnostic Checklist
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_home_unreachable_checklist_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                DashboardChecklistItem(
                    iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_power,
                    text = stringResource(R.string.dashboard_home_unreachable_check_power)
                )
                DashboardChecklistItem(
                    iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_ethernet,
                    text = stringResource(R.string.dashboard_home_unreachable_check_cable)
                )
                DashboardChecklistItem(
                    iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi,
                    text = stringResource(R.string.dashboard_home_unreachable_check_wifi)
                )
            }

            // Action Buttons Row (min 48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRetryConnection,
                    enabled = !isCheckingReachability,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (isCheckingReachability) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dashboard_home_checking_connection),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dashboard_home_retry_connection),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onManageBoxProfile,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_router),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.dashboard_home_manage_box),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardChecklistItem(
    iconRes: Int,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

