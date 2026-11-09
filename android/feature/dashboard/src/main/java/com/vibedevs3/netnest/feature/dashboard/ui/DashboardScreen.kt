package com.vibedevs3.netnest.feature.dashboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import coil.compose.SubcomposeAsyncImage
import com.vibedevs3.netnest.core.ui.components.NetNestHeroCard
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.core.ui.theme.netnestExtendedColors
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.model.AppTab
import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeTopAppBar
import com.vibedevs3.netnest.feature.dashboard.ui.components.InitialsBadge
import com.vibedevs3.netnest.feature.dashboard.ui.components.NetNestBottomNavigationBar
import com.vibedevs3.netnest.domain.health.model.DnsShieldStatus
import com.vibedevs3.netnest.domain.health.model.DnsLeakType
import android.content.Intent
import com.vibedevs3.netnest.feature.dashboard.ui.components.RouterAssistantBottomSheet

import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardNavigationEvent
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardUiState
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.OffsetDateTime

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
    activityTabContent: (@Composable () -> Unit)? = null,
    onNavigateToChildDetail: (Int) -> Unit = {},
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

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissUserMessage()
        }
    }

    Scaffold(
        topBar = {
            when (uiState.selectedTab) {
                AppTab.HOME -> HomeTopAppBar(
                    user = uiState.user,
                    onAddBox = onConnectBox
                )
                AppTab.CHILDREN -> if (childrenTabContent == null) {
                    NetNestTopAppBar(
                        title = stringResource(AppTab.CHILDREN.topBarTitleResId)
                    )
                }
                AppTab.DEVICES -> if (devicesTabContent == null) {
                    NetNestTopAppBar(
                        title = stringResource(AppTab.DEVICES.topBarTitleResId)
                    )
                }
                AppTab.ACTIVITY -> if (activityTabContent == null) {
                    NetNestTopAppBar(
                        title = stringResource(AppTab.ACTIVITY.topBarTitleResId)
                    )
                }
                AppTab.MORE -> NetNestTopAppBar(
                    title = stringResource(AppTab.MORE.topBarTitleResId)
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
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            when (uiState.selectedTab) {
                AppTab.HOME -> HomeTabContent(
                    uiState = uiState,
                    onRetrySync = { viewModel.retryProfileSync() },
                    onConnectBox = onConnectBox,
                    onManageBoxProfile = onManageBoxProfile,
                    onToggleFiltering = { enabled -> viewModel.toggleGlobalFiltering(enabled) },
                    onRetryBoxConnection = { viewModel.retryBoxConnection() },
                    onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) },
                    onNavigateToChildren = { viewModel.selectTab(AppTab.CHILDREN) },
                    onNavigateToChildDetail = onNavigateToChildDetail,
                    onNavigateToActivity = { viewModel.selectTab(AppTab.ACTIVITY) },
                    onPauseProtection = { minutes -> viewModel.pauseProtection(minutes) },
                    onResumeProtection = { viewModel.resumeProtection() },
                    onToggleSchedule = { id, enabled -> viewModel.toggleSchedule(id, enabled) },
                    onAddChildProfile = { viewModel.selectTab(AppTab.CHILDREN) },
                    onFixDnsLeak = { viewModel.openRouterAssistant() },
                    onRecheckDns = { viewModel.checkDnsDiagnostics(userTriggered = true) },
                    modifier = Modifier.padding(innerPadding)
                )
                AppTab.CHILDREN -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (childrenTabContent != null) {
                                Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                            } else {
                                Modifier.padding(innerPadding)
                            }
                        )
                ) {
                    if (childrenTabContent != null) {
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
                }
                AppTab.DEVICES -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (devicesTabContent != null) {
                                Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                            } else {
                                Modifier.padding(innerPadding)
                            }
                        )
                ) {
                    if (devicesTabContent != null) {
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
                AppTab.ACTIVITY -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    activityTabContent?.invoke()
                }
                AppTab.MORE -> MoreTabContent(
                    user = uiState.user,
                    isLoading = uiState.isLoading,
                    onSignOut = { viewModel.signOut() },
                    onNavigateToRouterGuide = onNavigateToRouterGuide,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    if (uiState.showRouterAssistantSheet) {
        RouterAssistantBottomSheet(
            report = uiState.dnsDiagnosticReport,
            onDismiss = { viewModel.dismissRouterAssistant() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTabContent(
    modifier: Modifier = Modifier,
    uiState: DashboardUiState,
    onRetrySync: () -> Unit,
    onConnectBox: () -> Unit,
    onManageBoxProfile: () -> Unit,
    onToggleFiltering: (Boolean) -> Unit,
    onRetryBoxConnection: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateToChildren: () -> Unit,
    onNavigateToChildDetail: (Int) -> Unit = {},
    onNavigateToActivity: () -> Unit,
    onPauseProtection: (Int) -> Unit,
    onResumeProtection: () -> Unit,
    onToggleSchedule: (Int, Boolean) -> Unit = { _, _ -> },
    onAddChildProfile: () -> Unit = onNavigateToChildren,
    onFixDnsLeak: () -> Unit = {},
    onRecheckDns: () -> Unit = {}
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
                    // DNS Health Diagnostic Card (Shield vs Leak Alert)
                    DnsHealthCard(
                        report = uiState.dnsDiagnosticReport,
                        onFixLeak = onFixDnsLeak,
                        onRecheck = onRecheckDns
                    )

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
                        onNavigateToChildDetail = onNavigateToChildDetail,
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
                        onNavigateToSchedules = onNavigateToChildren,
                        onToggleSchedule = onToggleSchedule
                    )

                    // Section 4: Recent DNS Requests
                    HomeRecentDnsRequestsSection(
                        uiState = uiState,
                        onNavigateToActivity = onNavigateToActivity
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
                val activeSubtitle = if (uiState.protectedDevicesCount > 0) {
                    val protectedChildren = uiState.familyGlance.filter { it.isProtected && it.assignedDeviceCount > 0 }
                    if (protectedChildren.isNotEmpty()) {
                        val names = protectedChildren.joinToString(", ") { it.name }
                        stringResource(
                            R.string.dashboard_global_filtering_desc_on_children,
                            names,
                            uiState.protectedDevicesCount
                        )
                    } else {
                        stringResource(
                            R.string.dashboard_global_filtering_desc_on_devices,
                            uiState.protectedDevicesCount
                        )
                    }
                } else {
                    stringResource(R.string.dashboard_global_filtering_desc_on_ready)
                }

                Text(
                    text = if (uiState.isFilteringEnabled) activeSubtitle else stringResource(R.string.dashboard_global_filtering_desc_off),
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

@Composable
private fun HomeFamilyProfilesSection(
    uiState: DashboardUiState,
    onNavigateToChildren: () -> Unit,
    onNavigateToChildDetail: (Int) -> Unit = {},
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
                    painter = painterResource(R.drawable.ic_nav_family_filled),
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

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .width(172.dp)
                            .clickable { onNavigateToChildDetail(member.id) }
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
                                val memberAvatar = KidAvatarHelper.getAvatarForProfile(member.id, member.avatarUrl)
                                Image(
                                    painter = painterResource(memberAvatar.drawableResId),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                )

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
                                onClick = { onNavigateToChildDetail(member.id) },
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
                        painter = painterResource(R.drawable.ic_person_add),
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
                        painter = painterResource(R.drawable.ic_nav_children_outlined),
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
    onNavigateToActivity: () -> Unit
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
                            modifier = Modifier.clickable(onClick = onNavigateToActivity)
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreTabContent(
    user: UserUiModel?,
    isLoading: Boolean,
    onSignOut: () -> Unit,
    onNavigateToRouterGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    var showSignOutBottomSheet by remember { mutableStateOf(false) }

    if (showSignOutBottomSheet) {
        SignOutBottomSheet(
            isLoading = isLoading,
            onConfirm = {
                showSignOutBottomSheet = false
                onSignOut()
            },
            onDismiss = { showSignOutBottomSheet = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Parent Profile / Account Card
        ParentProfileCard(user = user)

        // 2. Router DNS Setup Guide
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.dashboard_more_hardware_section),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )

            RouterDnsGuideCard(
                onClick = onNavigateToRouterGuide
            )
        }

        // 3. Legal & Privacy (Grouped Corner Shapes)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(R.string.dashboard_more_legal_section),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            // Terms of Service (Item 0 of 2)
            Surface(
                shape = groupedCornerShape(index = 0, totalCount = 2),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedCornerShape(index = 0, totalCount = 2))
                    .clickable { uriHandler.openUri(TERMS_OF_SERVICE_URL) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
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
            }

            // Privacy Policy (Item 1 of 2)
            Surface(
                shape = groupedCornerShape(index = 1, totalCount = 2),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedCornerShape(index = 1, totalCount = 2))
                    .clickable { uriHandler.openUri(PRIVACY_POLICY_URL) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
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

        // 4. About NetNest (Grouped Corner Shapes)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(R.string.dashboard_more_about_section),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            // Version (Item 0 of 2)
            Surface(
                shape = groupedCornerShape(index = 0, totalCount = 2),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
            }

            // Architecture (Item 1 of 2)
            Surface(
                shape = groupedCornerShape(index = 1, totalCount = 2),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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

        // 5. Sign Out Button
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { showSignOutBottomSheet = true },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(50),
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

/**
 * Parent Account Card displayed at the top of the More screen.
 * Displays profile picture (avatar or remote image or initials gradient badge),
 * parent display name, email address, and a non-clickable right chevron icon.
 */
@Composable
private fun ParentProfileCard(
    user: UserUiModel?,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile Picture / Avatar (52dp circular)
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val avatarUrl = user?.avatarUrl
                val kidAvatar = remember(avatarUrl) {
                    if (avatarUrl != null && (avatarUrl.startsWith("avatar:") || avatarUrl.toIntOrNull() != null)) {
                        KidAvatarHelper.getAvatarByKey(avatarUrl)
                    } else null
                }

                when {
                    kidAvatar != null -> {
                        Image(
                            painter = painterResource(kidAvatar.drawableResId),
                            contentDescription = stringResource(R.string.dashboard_profile_picture_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    !avatarUrl.isNullOrBlank() && (avatarUrl.startsWith("http://") || avatarUrl.startsWith("https://")) -> {
                        SubcomposeAsyncImage(
                            model = avatarUrl,
                            contentDescription = stringResource(R.string.dashboard_profile_picture_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            loading = {
                                InitialsBadge(initials = user?.initials ?: "P")
                            },
                            error = {
                                InitialsBadge(initials = user?.initials ?: "P")
                            }
                        )
                    }
                    else -> {
                        InitialsBadge(initials = user?.initials ?: "P")
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // User Name & Email
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = user?.displayName?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.dashboard_user_fallback),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = user?.email?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.dashboard_more_default_email),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Non-clickable right chevron icon
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Router DNS Setup Guide Card.
 * Clean, flat surface card navigating to the step-by-step router configuration guide.
 */
@Composable
private fun RouterDnsGuideCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_dns),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.dashboard_more_router_setup_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.dashboard_more_router_setup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * NetNest Bottom Sheet for confirming parent sign out.
 * Replaces standard AlertDialog with the unified NetNestModalBottomSheet pattern.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignOutBottomSheet(
    isLoading: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    NetNestModalBottomSheet(
        onDismissRequest = { if (!isLoading) onDismiss() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.dashboard_sign_out_confirm_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.dashboard_sign_out_confirm_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onConfirm,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onError,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.dashboard_sign_out_confirm_action),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                enabled = !isLoading,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                Text(
                    text = stringResource(R.string.dashboard_sign_out_cancel_action),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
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



/**
 * M3 Expressive DNS Health Card:
 * Displays an emerald shield when 100% of DNS traffic flows through NetNest Box,
 * or an amber/error alert card when an unfiltered router secondary DNS is detected.
 */
private data class DnsLeakCardData(
    val title: String,
    val desc: String,
    val cta: String,
    val action: () -> Unit
)

@Composable
private fun DnsHealthCard(
    report: com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport?,
    onFixLeak: () -> Unit,
    onRecheck: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (report == null || report.status == DnsShieldStatus.UNKNOWN || report.status == DnsShieldStatus.OFF_WIFI || report.status == DnsShieldStatus.SHIELDED) {
        return
    }

    val context = LocalContext.current

    if (report.status == DnsShieldStatus.LEAK_DETECTED) {
        val leakingIp = report.leakingDnsServers.firstOrNull() ?: report.activeDnsServers.firstOrNull().orEmpty()
        val config = when (report.leakType) {
            DnsLeakType.PRIVATE_DNS_OVERRIDE -> {
                val serverName = report.privateDnsServerName ?: "DoT"
                DnsLeakCardData(
                    title = stringResource(R.string.dashboard_dns_health_private_dns_title),
                    desc = stringResource(R.string.dashboard_dns_health_private_dns_desc, serverName),
                    cta = stringResource(R.string.dashboard_dns_health_private_dns_cta),
                    action = {
                        try {
                            val intent = Intent(android.provider.Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            try {
                                val intent = Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                onFixLeak()
                            }
                        }
                    }
                )
            }
            DnsLeakType.IPV6_UNPROTECTED -> {
                DnsLeakCardData(
                    title = stringResource(R.string.dashboard_dns_health_ipv6_title),
                    desc = stringResource(R.string.dashboard_dns_health_ipv6_desc, leakingIp),
                    cta = stringResource(R.string.dashboard_dns_health_leak_cta),
                    action = onFixLeak
                )
            }
            DnsLeakType.NETNEST_NOT_CONFIGURED -> {
                DnsLeakCardData(
                    title = stringResource(R.string.dashboard_dns_health_not_configured_title),
                    desc = stringResource(R.string.dashboard_dns_health_not_configured_desc, leakingIp.ifBlank { "ISP" }),
                    cta = stringResource(R.string.dashboard_dns_health_not_configured_cta),
                    action = onFixLeak
                )
            }
            DnsLeakType.NETNEST_UNREACHABLE -> {
                val boxHost = report.expectedBoxIp ?: "NetNest"
                DnsLeakCardData(
                    title = stringResource(R.string.dashboard_dns_health_unreachable_title),
                    desc = stringResource(R.string.dashboard_dns_health_unreachable_desc, boxHost),
                    cta = stringResource(R.string.dashboard_dns_health_unreachable_cta),
                    action = onFixLeak
                )
            }
            else -> {
                DnsLeakCardData(
                    title = stringResource(R.string.dashboard_dns_health_leak_title),
                    desc = stringResource(R.string.dashboard_dns_health_leak_desc, leakingIp.ifBlank { "Secondary" }),
                    cta = stringResource(R.string.dashboard_dns_health_leak_cta),
                    action = onFixLeak
                )
            }
        }

        NetNestCard(
            modifier = modifier
                .fillMaxWidth()
                .clickable { config.action() },
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = config.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = config.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = config.action,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = config.cta,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    TextButton(
                        onClick = onRecheck,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-check",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Check",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}
