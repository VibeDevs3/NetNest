package com.vibedevs3.netnest.feature.dashboard.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.vibedevs3.netnest.core.ui.components.NetNestHeroCard
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.health.model.DnsLeakType
import com.vibedevs3.netnest.domain.health.model.DnsShieldStatus
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.ui.components.HomeTopAppBar
import com.vibedevs3.netnest.feature.dashboard.ui.components.RouterAssistantBottomSheet
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardNavigationEvent
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardUiState
import com.vibedevs3.netnest.feature.dashboard.viewmodel.DashboardViewModel
import java.text.NumberFormat
import java.time.OffsetDateTime


@Composable
fun DashboardScreen(
    onSignOut: () -> Unit,
    onConnectBox: () -> Unit = {},
    onManageBoxProfile: () -> Unit = onConnectBox,
    onNavigateToChildDetail: (Int) -> Unit = {},
    onNavigateToChildren: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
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
                onAddBox = onConnectBox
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
            HomeTabContent(
                uiState = uiState,
                onRetrySync = { viewModel.retryProfileSync() },
                onConnectBox = onConnectBox,
                onManageBoxProfile = onManageBoxProfile,
                onToggleFiltering = { enabled -> viewModel.toggleGlobalFiltering(enabled) },
                onRetryBoxConnection = { viewModel.retryBoxConnection() },
                onRefresh = { viewModel.refreshDashboard(isPullToRefresh = true) },
                onNavigateToChildren = onNavigateToChildren,
                onNavigateToChildDetail = onNavigateToChildDetail,
                onNavigateToActivity = onNavigateToActivity,
                onPauseProtection = { minutes -> viewModel.pauseProtection(minutes) },
                onResumeProtection = { viewModel.resumeProtection() },
                onGrantBonusTime = { id, minutes -> viewModel.grantBonusTime(id, minutes) },
                onResumeSchedule = { id -> viewModel.resumeScheduleProtection(id) },
                onAddChildProfile = onNavigateToChildren,
                onFixDnsLeak = { viewModel.openRouterAssistant() },
                onRecheckDns = { viewModel.checkDnsDiagnostics(userTriggered = true) },
                onSelectTrafficRange = { range -> viewModel.selectTrafficRange(range) },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (uiState.showRouterAssistantSheet) {
        RouterAssistantBottomSheet(
            report = uiState.dnsDiagnosticReport,
            onDismiss = { viewModel.dismissRouterAssistant() }
        )
    }
}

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
    onGrantBonusTime: (Int, Int) -> Unit = { _, _ -> },
    onResumeSchedule: (Int) -> Unit = {},
    onAddChildProfile: () -> Unit,
    onFixDnsLeak: () -> Unit = {},
    onRecheckDns: () -> Unit = {},
    onSelectTrafficRange: (TrafficRange) -> Unit = {}
) {
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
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
                    boxName = uiState.systemInfo?.boxName,
                    boxModel = uiState.systemInfo?.boxModel,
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

                    // Section 2: Active Schedules (child-specific, placed right after profiles)
                    HomeActiveSchedulesSection(
                        uiState = uiState,
                        onNavigateToSchedules = onNavigateToChildren,
                        onGrantBonusTime = onGrantBonusTime,
                        onResumeSchedule = onResumeSchedule
                    )

                    // Section 3: DNS Traffic Today
                    HomeDnsTrafficHeroCard(
                        uiState = uiState,
                        onNavigateToActivity = onNavigateToActivity,
                        onSelectTrafficRange = onSelectTrafficRange
                    )

                    // Section 4: Recent DNS Requests
                    HomeRecentDnsRequestsSection(
                        uiState = uiState,
                        onNavigateToActivity = onNavigateToActivity
                    )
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

    NetNestHeroCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(38.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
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
                val boxModel = uiState.systemInfo?.boxModel?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.dashboard_home_box_title)
                Text(
                    text = boxModel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                NetNestStatusPill(
                    level = NetNestStatusLevel.ONLINE,
                    label = stringResource(R.string.dashboard_home_status_connected )
                )
            }

            IconButton(
                onClick = onManageBoxProfile,
                modifier = Modifier
                    .height(36.dp)
                    .width(30.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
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

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (uiState.isFilteringEnabled) {
                                com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                            } else {
                                com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
                            }
                        ),
                        contentDescription = null,
                        tint = if (uiState.isFilteringEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_global_filtering_label),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if( !uiState.isFilteringEnabled ){
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.dashboard_global_filtering_desc_off),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                    }

                }

                if (uiState.isTogglingFiltering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    val switchDesc = stringResource(
                        if (uiState.isFilteringEnabled) R.string.dashboard_filtering_switch_on
                        else R.string.dashboard_filtering_switch_off
                    )
                    Switch(
                        checked = uiState.isFilteringEnabled,
                        onCheckedChange = onToggleFiltering,
                        modifier = Modifier.semantics {
                            contentDescription = switchDesc
                        }
                    )
                }
            }
        }

        // Temporary pause control. Only offered while filtering is actually on:
        // pausing something that is already off is meaningless, and the attention
        // banner above already owns the "turn filtering on" action.
        if (isPaused || uiState.isFilteringEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 16.dp)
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
                        shape = RoundedCornerShape(50),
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
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(50))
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
    onAddChildProfile: () -> Unit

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
            Text(
                text = stringResource(R.string.dashboard_home_family_profiles_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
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
                uiState.familyGlance.forEachIndexed { _, member ->

                    val memberDesc = stringResource(
                        R.string.dashboard_family_card_desc,
                        member.name,
                        member.assignedDeviceCount
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .width(172.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onNavigateToChildDetail(member.id) }
                            .semantics(mergeDescendants = true) {
                                contentDescription = memberDesc
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            // Avatar + Name row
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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Protection ON / OFF status pill (Item 3)
                            val isOn = member.isProtected
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOn) MaterialTheme.colorScheme.tertiaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isOn) com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                                            else com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
                                        ),
                                        contentDescription = null,
                                        tint = if (isOn) MaterialTheme.colorScheme.onTertiaryContainer
                                               else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = member.statusText ?: if (isOn) "Protection ON" else "Protection OFF",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isOn) MaterialTheme.colorScheme.onTertiaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Manage button
                            Button(
                                onClick = { onNavigateToChildDetail(member.id) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = "Manage",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Add Child Profile Button
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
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
                color = MaterialTheme.colorScheme.surface,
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
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_nav_children_outlined),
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
                        shape = RoundedCornerShape(50),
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
    onNavigateToActivity: () -> Unit,
    onSelectTrafficRange: (TrafficRange) -> Unit = {}
) {
    val numberFormatter = remember { NumberFormat.getIntegerInstance() }
    val is7d = uiState.trafficRange == TrafficRange.SEVEN_DAYS
    val totalQueries = if (is7d) {
        uiState.trafficSeries?.totals?.total ?: uiState.totalQueriesToday
    } else {
        uiState.totalQueriesToday
    }
    val blockedQueries = if (is7d) {
        uiState.trafficSeries?.totals?.blocked ?: uiState.blockedQueriesToday
    } else {
        uiState.blockedQueriesToday
    }

    val summaryDesc = stringResource(
        if (is7d) R.string.dashboard_chart_summary_7d else R.string.dashboard_chart_summary_today,
        numberFormatter.format(totalQueries),
        numberFormatter.format(blockedQueries)
    )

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
                text = "Today's DNS Traffic",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNavigateToActivity)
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
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = summaryDesc
            }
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
                Column {
                    Text(
                        text = stringResource(
                            if (is7d) R.string.dashboard_home_dns_traffic_7d
                            else R.string.dashboard_home_dns_traffic_today
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val traffic = uiState.trafficSeries
                    if (traffic != null && (!uiState.isBoxReachable || traffic.isStale(System.currentTimeMillis()))) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.dashboard_network_cached,
                                NetNestTimeFormat.formatClock(traffic.generatedAtMillis)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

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
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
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
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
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

            // Traffic Range Switcher & Activity Headline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (is7d) R.string.dashboard_network_range_7d_headline
                        else R.string.dashboard_network_range_today_headline
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TrafficRangePill(
                        label = stringResource(R.string.dashboard_network_range_today),
                        isSelected = !is7d,
                        onClick = { onSelectTrafficRange(TrafficRange.TODAY) }
                    )
                    TrafficRangePill(
                        label = stringResource(R.string.dashboard_network_range_7d),
                        isSelected = is7d,
                        onClick = { onSelectTrafficRange(TrafficRange.SEVEN_DAYS) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Real Time Distribution Chart from Room TrafficSeries
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { }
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
                                    text = trafficBarLabel(bucket.startLocal, uiState.trafficRange),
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
                            text = stringResource(
                                if (is7d) R.string.dashboard_network_empty_7d
                                else R.string.dashboard_network_empty
                            ),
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
    onGrantBonusTime: (Int, Int) -> Unit = { _, _ -> },
    onResumeSchedule: (Int) -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_active_schedules_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (uiState.activeSchedules.isNotEmpty()) {
                uiState.activeSchedules.forEachIndexed { index, schedule ->
                    val isOperating = uiState.isPausingScheduleId == schedule.id
                    val pausedTime = remember(schedule.pausedUntil) {
                        schedule.pausedUntil?.let {
                            NetNestTimeFormat.formatClock(it)
                        }
                    }

                    Surface(
                        shape = groupedCornerShape(index, uiState.activeSchedules.size),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            // Header Row: Schedule Icon + Info Column (left) & Switch (right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (schedule.isEnabled) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule),
                                        contentDescription = null,
                                        tint = if (schedule.isEnabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = schedule.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (schedule.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = schedule.windowLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (schedule.isEnabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )

                                    if (schedule.daysSummary.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = schedule.daysSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Child Profile Attribution Chip (chip with child profile picture and name)
                                if (!schedule.childName.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(
                                            alpha = 0.55f
                                        ),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(
                                                start = 4.dp,
                                                end = 8.dp,
                                                top = 4.dp,
                                                bottom = 4.dp
                                            )
                                        ) {
                                            val avatar = KidAvatarHelper.getAvatarForProfile(
                                                schedule.childId ?: schedule.id,
                                                schedule.childAvatarUrl
                                            )
                                            Image(
                                                painter = painterResource(avatar.drawableResId),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = schedule.childName.trim()
                                                    .substringBefore(' '),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }


                            // Bonus Time Active Alert Banner (Layer 3)
                            if (schedule.isPaused) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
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
                                                imageVector = Icons.Rounded.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = stringResource(R.string.dashboard_schedule_bonus_time_active),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                                if (pausedTime != null) {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.dashboard_schedule_paused_until,
                                                            pausedTime
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(
                                                            alpha = 0.8f
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = { onResumeSchedule(schedule.id) },
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.tertiary,
                                            enabled = !isOperating,
                                            modifier = Modifier.clip(RoundedCornerShape(50))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(
                                                    horizontal = 12.dp,
                                                    vertical = 6.dp
                                                )
                                            ) {
                                                if (isOperating) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(12.dp),
                                                        color = MaterialTheme.colorScheme.onTertiary,
                                                        strokeWidth = 1.5.dp
                                                    )
                                                } else {
                                                    Text(
                                                        text = stringResource(R.string.dashboard_schedule_resume),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onTertiary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (schedule.isEnabled) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { onGrantBonusTime(schedule.id, 30) },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        enabled = !isOperating,
                                        modifier = Modifier.clip(RoundedCornerShape(50))
                                    ) {
                                        Text(
                                            text = stringResource(R.string.dashboard_schedule_bonus_time_30m),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 5.dp
                                            )
                                        )
                                    }
                                    Surface(
                                        onClick = { onGrantBonusTime(schedule.id, 60) },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        enabled = !isOperating,
                                        modifier = Modifier.clip(RoundedCornerShape(50))
                                    ) {
                                        Text(
                                            text = stringResource(R.string.dashboard_schedule_bonus_time_1h),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 5.dp
                                            )
                                        )
                                    }
                                    if (isOperating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Real Empty State when no schedules are active
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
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

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNavigateToActivity)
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

        if (uiState.recentDnsRequests.isNotEmpty()) {
            uiState.recentDnsRequests.take(4).forEach { request ->
                val reqStatus = if (request.isBlocked) {
                    stringResource(R.string.dashboard_home_status_blocked)
                } else {
                    stringResource(R.string.dashboard_home_status_allowed)
                }
                val clientName = request.clientOrProfile
                val reqDesc = stringResource(
                    R.string.dashboard_recent_request_desc,
                    request.domain,
                    reqStatus,
                    clientName,
                    request.formattedTime
                )
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription = reqDesc
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Block Status Emblem (40dp circular container with subtle error/tertiary tint)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (request.isBlocked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (request.isBlocked) com.vibedevs3.netnest.core.ui.R.drawable.ic_block
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                                ),
                                contentDescription = null,
                                tint = if (request.isBlocked) MaterialTheme.colorScheme.error
                                       else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        // Main Info Column
                        Column(modifier = Modifier.weight(1f)) {
                            // Domain Name
                            Text(
                                text = request.domain,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            // Client Info • Relative Timestamp
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = request.clientOrProfile,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = request.formattedTime,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Category Tag (if present and non-blank)
                            val detailText = request.categoryOrRule?.takeIf { it.isNotBlank() }
                            if (detailText != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (request.isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                           else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Trailing Status Pill Badge
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (request.isBlocked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            contentColor = if (request.isBlocked) MaterialTheme.colorScheme.error
                                           else MaterialTheme.colorScheme.tertiary
                        ) {
                            Text(
                                text = if (request.isBlocked) stringResource(R.string.dashboard_home_status_blocked_caps)
                                       else stringResource(R.string.dashboard_home_status_allowed_caps),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Real Empty State when no recent requests exist
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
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
        parsed.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
    }
} catch (_: Exception) {
    ""
}

@Composable
private fun TrafficRangePill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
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
    boxName: String?,
    boxModel: String?,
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
                        text = boxName?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.dashboard_home_box_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = boxModel?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.dashboard_home_box_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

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
    modifier: Modifier = Modifier,
    report: com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport?,
    onFixLeak: () -> Unit,
    onRecheck: () -> Unit = {}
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
