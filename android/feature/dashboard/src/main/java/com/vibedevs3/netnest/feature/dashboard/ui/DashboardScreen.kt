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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.theme.netnestExtendedColors
import com.vibedevs3.netnest.feature.dashboard.model.ActiveScheduleUiModel
import com.vibedevs3.netnest.feature.dashboard.model.RecentDnsRequestUiModel
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.core.ui.components.NetNestAttentionBanner
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestChartBar
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestFeedBadge
import com.vibedevs3.netnest.core.ui.components.NetNestFeedRow
import com.vibedevs3.netnest.core.ui.components.NetNestGridCard
import com.vibedevs3.netnest.core.ui.components.NetNestHeroCard
import com.vibedevs3.netnest.core.ui.components.NetNestInfoDialog
import com.vibedevs3.netnest.core.ui.components.NetNestLayerRow
import com.vibedevs3.netnest.core.ui.components.NetNestStat
import com.vibedevs3.netnest.core.ui.components.NetNestStatRow
import com.vibedevs3.netnest.core.ui.components.NetNestTrafficChart
import com.vibedevs3.netnest.core.ui.components.NetNestTrafficChartLegend
import com.vibedevs3.netnest.feature.dashboard.ui.components.ParentUserGuideSheet

import com.vibedevs3.netnest.core.ui.components.NetNestSectionHeader
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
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
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlinx.coroutines.delay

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
    val coroutineScope = rememberCoroutineScope()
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
                    onToggleSchedule = { id, enabled -> viewModel.toggleSchedule(id, enabled) },
                    onAddChildProfile = { viewModel.onOpenAddChildProfile() },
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

        if (uiState.showAddChildProfileSheet) {
            val context = LocalContext.current
            AddChildProfileBottomSheet(
                assignableDevices = uiState.assignableDevices,
                isSubmitting = uiState.isCreatingProfile,
                errorMessage = uiState.errorMessage,
                onToggleDevice = { deviceId -> viewModel.toggleDeviceAssignment(deviceId) },
                onSubmit = { name, ageStage, selectedDeviceIds ->
                    viewModel.createChildProfile(
                        name = name,
                        ageStage = ageStage,
                        selectedDeviceIds = selectedDeviceIds,
                        onSuccess = {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.dashboard_add_child_success, name)
                                )
                            }
                        }
                    )
                },
                onDismiss = { viewModel.onDismissAddChildProfile() }
            )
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
    onNavigateToPolicies: () -> Unit,
    onNavigateToChildren: () -> Unit,
    onNavigateToDevices: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onPauseProtection: (Int) -> Unit,
    onResumeProtection: () -> Unit,
    onToggleSchedule: (Int, Boolean) -> Unit = { _, _ -> },
    onAddChildProfile: () -> Unit = onNavigateToChildren,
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Cloud Profile Sync Banner (Shown only when failed)
            AnimatedVisibility(
                visible = uiState.profileSyncState is ProfileSyncState.Failed,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                NetNestCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_retry_sync),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            when {
                !uiState.isBoxConfigured -> HomeUnpairedCard(onConnectBox = onConnectBox)
                !uiState.isBoxReachable -> NetNestBoxUnreachableCard(
                    displayHost = displayHost,
                    isCheckingReachability = uiState.isCheckingReachability,
                    onRetryConnection = onRetryBoxConnection,
                    onManageBoxProfile = onManageBoxProfile
                )
                else -> {
                    // NetNest Box Status Card (Untouched per constraints)
                    HomeBoxProtectionStrip(
                        uiState = uiState,
                        onManageBoxProfile = onManageBoxProfile,
                        onToggleFiltering = onToggleFiltering,
                        onPauseProtection = onPauseProtection,
                        onResumeProtection = onResumeProtection
                    )

                    // Section 1: Family Profiles
                    HomeFamilyProfilesSection(
                        uiState = uiState,
                        onNavigateToChildren = onNavigateToChildren,
                        onEditRules = onNavigateToPolicies,
                        onAddChildProfile = onAddChildProfile
                    )

                    // Section 2: DNS Traffic Today
                    HomeDnsTrafficHeroCard(
                        uiState = uiState,
                        onNavigateToActivity = onNavigateToActivity
                    )

                    // Section 3: Active Schedules
                    HomeActiveSchedulesSection(
                        uiState = uiState,
                        onNavigateToSchedules = onNavigateToSchedules,
                        onToggleSchedule = onToggleSchedule
                    )

                    // Section 4: Recent DNS Requests
                    HomeRecentDnsRequestsSection(
                        uiState = uiState,
                        onNavigateToActivity = onNavigateToActivity,
                        onNavigateToPolicies = onNavigateToPolicies
                    )

                    // Section 5: DNS Boundary Disclaimer Card
                    HomeDnsBoundaryCard()
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * First-run state: no box paired yet.
 *
 * Rendered card-free on purpose: NetNestEmptyState is the one component that must
 * never sit inside a container, so the illustration leads the screen directly.
 */
@Composable
private fun HomeUnpairedCard(onConnectBox: () -> Unit) {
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

/**
 * Box identity, live filtering switch and the temporary pause control.
 *
 * Everything here is server-authoritative: the switch reflects the box's reported
 * state, and a pause carries the expiry the box persisted. The client never runs
 * its own protection timer.
 */
@Composable
private fun HomeBoxProtectionStrip(
    uiState: DashboardUiState,
    onManageBoxProfile: () -> Unit,
    onToggleFiltering: (Boolean) -> Unit,
    onPauseProtection: (Int) -> Unit,
    onResumeProtection: () -> Unit
) {
    val pausedUntil = uiState.filteringPausedUntil
    val isPaused = pausedUntil != null && !uiState.isFilteringEnabled
    val pausedUntilLabel = pausedUntil?.let { NetNestTimeFormat.formatIsoClock(it) }

    NetNestHeroCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, top = 16.dp, end = 6.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                contentDescription = stringResource(R.string.dashboard_home_box_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(width = 64.dp, height = 48.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dashboard_home_box_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = boxMetaLine(uiState),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NetNestStatusPill(
                        level = NetNestStatusLevel.ONLINE,
                        label = stringResource(R.string.dashboard_home_status_connected)
                    )
                    NetNestStatusPill(
                        level = if (uiState.isFilteringEnabled) {
                            NetNestStatusLevel.PRIMARY
                        } else {
                            NetNestStatusLevel.OFFLINE
                        },
                        label = stringResource(
                            if (uiState.isFilteringEnabled) {
                                R.string.dashboard_home_status_protected_pill
                            } else {
                                R.string.dashboard_home_status_unprotected_pill
                            }
                        )
                    )
                }
            }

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

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        // Global filtering switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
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
                    onCheckedChange = onToggleFiltering
                )
            }
        }

        // Temporary pause control. Only offered while filtering is actually on:
        // pausing something that is already off is meaningless, and the attention
        // banner above already owns the "turn filtering on" action.
        if (isPaused || uiState.isFilteringEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 16.dp)
            ) {
                if (isPaused) {
                    Text(
                        text = stringResource(
                            R.string.dashboard_pause_active,
                            pausedUntilLabel ?: ""
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onResumeProtection,
                        enabled = !uiState.isPausingFiltering,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (uiState.isPausingFiltering) {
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
                    Text(
                        text = stringResource(R.string.dashboard_pause_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val pauseOptions = listOf(
                            15 to R.string.dashboard_quick_pause_15m,
                            30 to R.string.dashboard_quick_pause_30m,
                            60 to R.string.dashboard_quick_pause_1h
                        )
                        pauseOptions.forEach { (minutes, labelRes) ->
                            OutlinedButton(
                                onClick = { onPauseProtection(minutes) },
                                enabled = !uiState.isPausingFiltering,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                        .copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One inline banner for the highest-priority real problem, or nothing at all.
 *
 * Multiple stacked banners were rejected: they push the chart off-screen and make
 * every warning feel equally urgent. Paused protection is intentionally excluded
 * because the strip above already shows it with a resume action.
 */
@Composable
private fun HomeAttentionBanner(
    uiState: DashboardUiState,
    onToggleFiltering: (Boolean) -> Unit,
    onNavigateToDevices: () -> Unit
) {
    if (!uiState.isFilteringEnabled && uiState.filteringPausedUntil == null) {
        NetNestAttentionBanner(
            title = stringResource(R.string.dashboard_attention_filtering_off_title),
            detail = stringResource(R.string.dashboard_attention_filtering_off_desc),
            actionLabel = stringResource(R.string.dashboard_attention_turn_on),
            onAction = { onToggleFiltering(true) },
            level = NetNestStatusLevel.OFFLINE
        )
        return
    }

    if (uiState.unassignedDevicesCount > 0) {
        NetNestAttentionBanner(
            title = stringResource(R.string.dashboard_home_unassigned_devices_alert),
            detail = stringResource(
                R.string.dashboard_home_unassigned_devices_desc,
                uiState.unassignedDevicesCount
            ),
            actionLabel = stringResource(R.string.dashboard_home_assign_devices_cta),
            onAction = onNavigateToDevices,
            level = NetNestStatusLevel.WARNING
        )
    }
}

/**
 * The three protection layers, in the locked NetNest order.
 *
 * Layer 1 = WHAT is blocked (DNS), Layer 2 = WHO it applies to (policy),
 * Layer 3 = WHEN it applies (schedule). This is not a fourth layer.
 */
@Composable
private fun HomeProtectionLayers(
    uiState: DashboardUiState,
    onNavigateToPolicies: () -> Unit,
    onNavigateToSchedules: () -> Unit
) {
    val isPaused = uiState.filteringPausedUntil != null && !uiState.isFilteringEnabled
    val pausedLabel = uiState.filteringPausedUntil?.let { NetNestTimeFormat.formatIsoClock(it) }
    val numberFormatter = remember { NumberFormat.getIntegerInstance() }

    val layerOneDetail = when {
        isPaused -> stringResource(R.string.dashboard_layer1_detail_paused, pausedLabel ?: "")
        !uiState.isFilteringEnabled -> stringResource(R.string.dashboard_layer1_detail_off)
        else -> stringResource(
            R.string.dashboard_layer1_detail_on,
            numberFormatter.format(uiState.blockedQueriesToday)
        )
    }
    val layerOneStatus = when {
        isPaused -> stringResource(R.string.dashboard_layer_status_paused) to NetNestStatusLevel.WARNING
        !uiState.isFilteringEnabled ->
            stringResource(R.string.dashboard_layer_status_off) to NetNestStatusLevel.OFFLINE
        else -> stringResource(R.string.dashboard_layer_status_active) to NetNestStatusLevel.PRIMARY
    }

    val layerTwoDetail = if (uiState.totalPoliciesCount == 0) {
        stringResource(R.string.dashboard_layer2_detail_none)
    } else {
        stringResource(
            R.string.dashboard_layer2_detail_count,
            uiState.activePoliciesCount,
            uiState.totalPoliciesCount
        )
    }
    val layerTwoStatus = when {
        uiState.activePoliciesCount > 0 ->
            stringResource(R.string.dashboard_layer_status_active) to NetNestStatusLevel.PRIMARY
        uiState.totalPoliciesCount > 0 ->
            stringResource(R.string.dashboard_layer_status_off) to NetNestStatusLevel.OFFLINE
        else -> stringResource(R.string.dashboard_layer_status_none) to NetNestStatusLevel.NEUTRAL
    }

    val activeSchedule = uiState.activeSchedules.firstOrNull()
    val layerThreeDetail = if (activeSchedule == null) {
        stringResource(R.string.dashboard_layer3_detail_none)
    } else {
        stringResource(R.string.dashboard_layer3_detail_active, activeSchedule.name, activeSchedule.windowLabel)
    }
    val layerThreeStatus = if (activeSchedule != null) {
        stringResource(R.string.dashboard_layer_status_active) to NetNestStatusLevel.PRIMARY
    } else {
        stringResource(R.string.dashboard_layer_status_none) to NetNestStatusLevel.NEUTRAL
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NetNestSectionHeader(title = stringResource(R.string.dashboard_layers_title))

        NetNestCard(modifier = Modifier.fillMaxWidth()) {
            NetNestLayerRow(
                layerNumber = 1,
                title = stringResource(R.string.dashboard_layer1_title),
                detail = layerOneDetail,
                statusLabel = layerOneStatus.first,
                statusLevel = layerOneStatus.second,
                onClick = onNavigateToPolicies
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(start = 60.dp)
            )
            NetNestLayerRow(
                layerNumber = 2,
                title = stringResource(R.string.dashboard_layer2_title),
                detail = layerTwoDetail,
                statusLabel = layerTwoStatus.first,
                statusLevel = layerTwoStatus.second,
                onClick = onNavigateToPolicies
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(start = 60.dp)
            )
            NetNestLayerRow(
                layerNumber = 3,
                title = stringResource(R.string.dashboard_layer3_title),
                detail = layerThreeDetail,
                statusLabel = layerThreeStatus.first,
                statusLevel = layerThreeStatus.second,
                onClick = onNavigateToSchedules
            )
        }
    }
}

/**
 * Query volume for today, plus the four headline numbers.
 *
 * Cached data is never presented as live: when the snapshot is older than the
 * domain freshness window the label switches to "Cached · as of 3:12 PM".
 */
@Composable
private fun HomeNetworkToday(
    uiState: DashboardUiState,
    onNavigateToActivity: () -> Unit
) {
    val series = uiState.trafficSeries

    // Wall clock ticker so the freshness label flips from live to cached even if
    // no new data arrives. Re-armed whenever the series changes.
    var nowMillis by remember(series) { mutableStateOf(System.currentTimeMillis()) }
    // The ticker only runs while a snapshot exists: an absent chart has no
    // freshness label, so there is nothing to re-evaluate.
    LaunchedEffect(series) {
        if (series == null) return@LaunchedEffect
        while (true) {
            delay(FRESHNESS_TICK_MS)
            nowMillis = System.currentTimeMillis()
        }
    }

    val isStale = series?.isStale(nowMillis) == true
    val totals = series?.totals
    val queriesValue = totals?.total ?: uiState.totalQueriesToday.toInt()
    val blockedValue = totals?.blocked ?: uiState.blockedQueriesToday.toInt()
    val numberFormatter = remember { NumberFormat.getIntegerInstance() }

    val bars = remember(series) {
        series?.chartBuckets(
            groupSize = if (series.range == TrafficRange.TODAY) {
                TrafficSeries.DEFAULT_CHART_GROUP_SIZE
            } else {
                1
            }
        )?.map { bucket ->
            NetNestChartBar(
                label = trafficBarLabel(bucket.startLocal, series.range),
                total = bucket.total,
                blocked = bucket.blocked
            )
        }.orEmpty()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NetNestSectionHeader(
            title = stringResource(R.string.dashboard_network_today_title),
            actionLabel = stringResource(R.string.dashboard_home_view_activity_action),
            onActionClick = onNavigateToActivity
        )

        NetNestCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                NetNestStatRow(
                    stats = listOf(
                        NetNestStat(
                            value = numberFormatter.format(queriesValue),
                            label = stringResource(R.string.dashboard_network_stat_queries)
                        ),
                        NetNestStat(
                            value = numberFormatter.format(blockedValue),
                            label = stringResource(R.string.dashboard_network_stat_blocked)
                        ),
                        NetNestStat(
                            value = numberFormatter.format(uiState.protectedDevicesCount),
                            label = stringResource(R.string.dashboard_network_stat_devices)
                        ),
                        NetNestStat(
                            value = numberFormatter.format(uiState.activeSchedules.size),
                            label = stringResource(R.string.dashboard_network_stat_schedules)
                        )
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (uiState.isLoadingTraffic && series == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                } else {
                    NetNestTrafficChart(
                        bars = bars,
                        emptyLabel = stringResource(R.string.dashboard_network_empty),
                        chartContentDescription = if (series != null) {
                            stringResource(
                                R.string.dashboard_network_chart_desc,
                                queriesValue,
                                blockedValue
                            )
                        } else {
                            null
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NetNestTrafficChartLegend(
                        totalLabel = stringResource(R.string.dashboard_network_legend_total),
                        blockedLabel = stringResource(R.string.dashboard_network_legend_blocked),
                        modifier = Modifier.weight(1f)
                    )

                    if (series != null) {
                        Text(
                            text = if (isStale) {
                                stringResource(
                                    R.string.dashboard_network_cached,
                                    NetNestTimeFormat.formatClock(series.generatedAtMillis)
                                )
                            } else {
                                stringResource(
                                    R.string.dashboard_network_updated,
                                    NetNestTimeFormat.formatClock(series.generatedAtMillis)
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isStale) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFamilyProfilesSection(
    uiState: DashboardUiState,
    onNavigateToChildren: () -> Unit,
    onEditRules: () -> Unit,
    onAddChildProfile: () -> Unit = onNavigateToChildren
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header: Purple Family Icon + "Family Profiles" + Arrow CTA button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(com.vibedevs3.netnest.feature.dashboard.R.drawable.ic_nav_family_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.dashboard_home_family_profiles_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = onNavigateToChildren)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.dashboard_home_view_all_action),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (uiState.familyGlance.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.familyGlance.forEachIndexed { index, member ->
                    val isBedtime = member.isBedtimeActive
                    val avatarBg = if (index % 2 == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    val avatarOnBg = if (index % 2 == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.width(172.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            // Member Header: Avatar on left, Name & Devices on right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = avatarBg,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = member.initials,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = avatarOnBg
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "● ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.netnestExtendedColors.statusOnline
                                        )
                                        Text(
                                            text = when (member.assignedDeviceCount) {
                                                0 -> stringResource(R.string.dashboard_home_child_no_devices)
                                                1 -> stringResource(R.string.dashboard_home_child_devices_count_singular)
                                                else -> stringResource(R.string.dashboard_home_child_devices_count, member.assignedDeviceCount)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Status Pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isBedtime) com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule
                                             else com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
                                        ),
                                        contentDescription = null,
                                        tint = if (isBedtime) MaterialTheme.colorScheme.primary else MaterialTheme.netnestExtendedColors.statusOnline,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = member.statusText ?: if (isBedtime) stringResource(R.string.dashboard_home_schedule_active_tag) else stringResource(R.string.dashboard_home_status_protected),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Edit Rules Tonal Button
                            Button(
                                onClick = onEditRules,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (index % 2 == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = if (index % 2 == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_home_edit_rules_cta),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Add Child Profile Button
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAddChildProfile)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.feature.dashboard.R.drawable.ic_person_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dashboard_home_add_child_profile_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            // Empty Profiles state
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToChildren)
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
                        onClick = onAddChildProfile,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(44.dp)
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
}

@Composable
private fun HomeDnsTrafficHeroCard(
    uiState: DashboardUiState,
    onNavigateToActivity: () -> Unit
) {
    val numberFormatter = remember { NumberFormat.getIntegerInstance() }
    val totalQueries = uiState.totalQueriesToday
    val blockedQueries = uiState.blockedQueriesToday

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onNavigateToActivity)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Upper Header: DNS TRAFFIC TODAY + Blocked Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dashboard_home_dns_traffic_today),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.dashboard_home_blocked_badge, blockedQueries),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Large metric counter: "X queries"
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = numberFormatter.format(totalQueries),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 32.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dashboard_home_queries_label),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sub-stat Split Row (Filtering Efficacy & Peak Protection / Protected Devices)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left Stat Box: Filtering Efficacy
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.dashboard_home_filtering_efficacy),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.filteringEfficacyText,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.dashboard_home_zero_bypasses),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Right Stat Box: Peak Protection / Active Schedule
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.dashboard_home_peak_protection),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.peakProtectionTime ?: if (uiState.totalDevicesCount > 0) "${uiState.protectedDevicesCount} Active" else "—",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.peakProtectionSubtitle ?: if (uiState.totalDevicesCount > 0) "${uiState.protectedDevicesCount} / ${uiState.totalDevicesCount} devices" else stringResource(R.string.dashboard_home_schedule_active_tag),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Real Time Distribution Chart from Room TrafficSeries
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                val chartBuckets = uiState.trafficSeries?.chartBuckets(groupSize = 3).orEmpty()
                if (chartBuckets.isNotEmpty()) {
                    val maxQueries = chartBuckets.maxOfOrNull { it.total }?.coerceAtLeast(1) ?: 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        chartBuckets.forEach { bucket ->
                            val fraction = (bucket.total.toFloat() / maxQueries.toFloat()).coerceIn(0f, 1f)
                            val barHeight = (fraction * 42f).coerceAtLeast(6f).dp
                            val barColor = if (bucket.blocked > 0) {
                                MaterialTheme.colorScheme.error
                            } else if (bucket.total > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = barColor,
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(barHeight)
                                ) {}
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = trafficBarLabel(bucket.startLocal, TrafficRange.TODAY),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_network_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeActiveSchedulesSection(
    uiState: DashboardUiState,
    onNavigateToSchedules: () -> Unit,
    onToggleSchedule: (Int, Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_active_schedules_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = if (uiState.activeSchedules.isNotEmpty()) {
                    stringResource(R.string.dashboard_home_schedules_running, uiState.activeSchedules.size)
                } else {
                    stringResource(R.string.dashboard_active_schedules_manage)
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onNavigateToSchedules)
            )
        }

        if (uiState.activeSchedules.isNotEmpty()) {
            uiState.activeSchedules.forEach { schedule ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Leading Icon Avatar
                        Surface(
                            shape = CircleShape,
                            color = if (schedule.isBedtime) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(
                                        if (schedule.isBedtime) com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule
                                        else com.vibedevs3.netnest.core.ui.R.drawable.ic_menu_book
                                    ),
                                    contentDescription = null,
                                    tint = if (schedule.isBedtime) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = schedule.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${schedule.targetSummary} • ${schedule.windowLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (schedule.isCrossMidnight) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.dashboard_home_crosses_midnight),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.dashboard_home_study_lists_enabled),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = schedule.isEnabled,
                            onCheckedChange = { onToggleSchedule(schedule.id, it) }
                        )
                    }
                }
            }
        } else {
            // Real Empty State when no schedules are active
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToSchedules)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.dashboard_active_schedules_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeRecentDnsRequestsSection(
    uiState: DashboardUiState,
    onNavigateToActivity: () -> Unit,
    onNavigateToPolicies: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_home_recent_requests_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(R.string.dashboard_home_view_live_log),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onNavigateToActivity)
            )
        }

        if (uiState.recentDnsRequests.isNotEmpty()) {
            uiState.recentDnsRequests.take(4).forEach { request ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Leading Icon (Blocked = Error, Allowed = Tertiary)
                        Surface(
                            shape = CircleShape,
                            color = if (request.isBlocked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (request.isBlocked) Icons.Default.Close else Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (request.isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Middle: Domain & Badge row, then Client / Category / Time Subtitle
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = request.domain,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (request.isBlocked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = if (request.isBlocked) stringResource(R.string.dashboard_home_status_blocked) else stringResource(R.string.dashboard_home_status_allowed),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (request.isBlocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "${request.clientOrProfile} • ${request.categoryOrRule} • ${request.formattedTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Trailing Action Pill Button ("Rule" or "Info")
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.clickable(onClick = if (request.isBlocked) onNavigateToPolicies else onNavigateToActivity)
                        ) {
                            Text(
                                text = if (request.isBlocked) stringResource(R.string.dashboard_home_action_rule) else stringResource(R.string.dashboard_home_action_info),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Real Empty State when no recent requests exist
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToActivity)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_activity),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.dashboard_recent_requests_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDnsBoundaryCard() {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.dashboard_dns_boundary_card_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** "LAN 192.168.0.10 · DNS 53 · 6 ms", omitting anything the box did not report. */
@Composable
private fun boxMetaLine(uiState: DashboardUiState): String {
    val info = uiState.systemInfo
    val lanIp = info?.lanIp
    val dnsPort = info?.dnsPort ?: 53
    val base = if (lanIp.isNullOrBlank()) {
        stringResource(R.string.dashboard_home_box_meta_no_ip, dnsPort)
    } else {
        stringResource(R.string.dashboard_home_box_meta, lanIp, dnsPort)
    }
    // Latency is only appended when the box actually measured it.
    return info?.dnsLatencyMs?.let { latency ->
        "$base · ${stringResource(R.string.dashboard_home_latency, latency)}"
    } ?: base
}

/**
 * Chart axis label for the selected window: a 12-hour clock tick ("3 PM") for the
 * 24h view, day-of-month for the 7d view. Both come from the shared formatter, so
 * the axis can never fall back to a 24-hour clock.
 */
private fun trafficBarLabel(startLocal: String, range: TrafficRange): String = try {
    val parsed = OffsetDateTime.parse(startLocal)
    if (range == TrafficRange.TODAY) {
        NetNestTimeFormat.formatHourLabel(parsed.toInstant())
    } else {
        parsed.dayOfMonth.toString()
    }
} catch (_: Exception) {
    ""
}

/** Freshness re-evaluation cadence for the chart label. */
private const val FRESHNESS_TICK_MS = 60_000L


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

