package com.vibedevs3.netnest.feature.profiles

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.util.DeviceIconHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChildrenScreen(
    onNavigateToConnectBox: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToChildDetail: ((Int) -> Unit)? = null,
    onAddChildProfile: (() -> Unit)? = null,
    viewModel: ChildrenViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pullToRefreshState = rememberPullToRefreshState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ChildrenEvent.NavigateToConnectBox -> onNavigateToConnectBox()
                is ChildrenEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    val childrenContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refreshProfiles(isInitial = false) },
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
            ChildrenContent(
                uiState = uiState,
                onConnectBox = viewModel::onConnectBoxClicked,
                onShowCreate = viewModel::onShowCreateClicked,
                onAddChildProfile = onAddChildProfile,
                onProfileClicked = { profile ->
                    if (onNavigateToChildDetail != null) {
                        onNavigateToChildDetail(profile.id)
                    } else {
                        viewModel.onProfileClicked(profile)
                    }
                },
                onToggleProtection = viewModel::onToggleProtection,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    Scaffold(
        topBar = {
            NetNestTopAppBar(
                title = stringResource(R.string.profiles_title),
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshProfiles(isInitial = false) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.profiles_refresh)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (uiState.isBoxConnected && uiState.profiles.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { onAddChildProfile?.invoke() ?: viewModel.onShowCreateClicked() },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.profiles_add_child_fab_label)) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        childrenContent(innerPadding)
    }

    if (uiState.showCreateDialog) {
        AddChildProfileDialog(
            assignableDevices = uiState.assignableDevices,
            isSubmitting = uiState.isCreating,
            onToggleDevice = viewModel::onToggleAssignableDevice,
            onClearAllDevices = viewModel::onClearAllAssignableDevices,
            onSubmit = { name, ageStage, selectedDeviceIds, avatarKey ->
                viewModel.createChildProfile(name, ageStage, selectedDeviceIds, avatarKey)
            },
            onDismiss = viewModel::onDismissCreateDialog,
            errorMessage = uiState.errorMessage?.asString(context),
            isSyncingDevices = uiState.isSyncingDevices,
            onRefreshDevices = viewModel::refreshAssignableDevices,
            isBoxConfigured = uiState.isBoxConnected,
            isBoxReachable = uiState.isBoxConnected,
            onConnectBox = onNavigateToConnectBox
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChildrenContent(
    uiState: ChildrenUiState,
    onConnectBox: () -> Unit,
    onShowCreate: () -> Unit,
    onAddChildProfile: (() -> Unit)?,
    onProfileClicked: (ProfileUiModel) -> Unit,
    onToggleProtection: (ProfileUiModel, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        // State 1: Box is not connected
        !uiState.isBoxConnected -> {
            NetNestEmptyState(
                illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_box,
                title = stringResource(R.string.profiles_empty_unconnected_title),
                subtitle = stringResource(R.string.profiles_empty_unconnected_desc),
                action = {
                    Button(onClick = onConnectBox) {
                        Text(stringResource(R.string.profiles_empty_unconnected_action))
                    }
                },
                modifier = modifier
            )
        }

        // State 2: Initial loading with empty list
        uiState.isLoading && uiState.profiles.isEmpty() -> {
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
                        text = stringResource(R.string.profiles_syncing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // State 3: Connected, but zero profiles
        uiState.profiles.isEmpty() -> {
            NetNestEmptyState(
                illustrationResId = R.drawable.no_child_empty_state,
                title = stringResource(R.string.profiles_empty_no_profiles_title),
                subtitle = stringResource(R.string.profiles_empty_no_profiles_desc),
                action = {
                    Button(onClick = { onAddChildProfile?.invoke() ?: onShowCreate() }) {
                        Text(stringResource(R.string.profiles_empty_no_profiles_action))
                    }
                },
                modifier = modifier
            )
        }

        // State 4: Content with child profiles list
        else -> {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.profiles,
                    key = { it.id }
                ) { profile ->
                    ChildProfileCard(
                        profile = profile,
                        isUpdating = uiState.updatingProfileId == profile.id,
                        onToggleProtection = { isProtected -> onToggleProtection(profile, isProtected) },
                        onProfileClicked = { onProfileClicked(profile) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChildProfileCard(
    profile: ProfileUiModel,
    isUpdating: Boolean,
    onToggleProtection: (Boolean) -> Unit,
    onProfileClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    NetNestCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        onClick = onProfileClicked,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Row 1: Profile picture, Name & Age, Right Arrow Icon Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Profile Avatar (Kid Avatar)
                val kidAvatar = KidAvatarHelper.getAvatarForProfile(profile.id, profile.description)
                Image(
                    painter = painterResource(kidAvatar.drawableResId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )

                Spacer(modifier = Modifier.width(14.dp))

                // Name and Age
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val displayAgeStage = KidAvatarHelper.parseAgeStage(profile.description) ?: profile.description
                    if (!displayAgeStage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayAgeStage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Right Arrow Action Button: height 36dp, width 30dp, bg MaterialTheme.colorScheme.background
                IconButton(
                    onClick = onProfileClicked,
                    modifier = Modifier
                        .height(36.dp)
                        .width(30.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.profiles_view_child_details, profile.name),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 2: DNS Protection (Shield Icon + "DNS Protection" + On/Off Switch)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.background,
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
                            painter = painterResource(
                                id = if (profile.isProtected) {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                                } else {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
                                }
                            ),
                            contentDescription = null,
                            tint = if (profile.isProtected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profiles_dns_protection),
                            style = MaterialTheme.typography.bodyMedium,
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
                            Switch(
                                checked = profile.isProtected,
                                onCheckedChange = onToggleProtection,
                                modifier = Modifier.semantics {
                                    contentDescription = "DNS Protection for ${profile.name}"
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 3: Assigned Devices List
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.profiles_assigned_devices),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (profile.linkedDeviceCount > 0) {
                        Text(
                            text = " (${profile.linkedDeviceCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val hasLinkedDevices = profile.linkedDevices.isNotEmpty() || profile.linkedDeviceNames.isNotEmpty()
                if (hasLinkedDevices) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (profile.linkedDevices.isNotEmpty()) {
                            profile.linkedDevices.forEach { device ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        val iconRes = DeviceIconHelper.getDeviceIconRes(device.category)
                                        Icon(
                                            painter = painterResource(id = iconRes),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = device.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        } else {
                            profile.linkedDeviceNames.forEach { deviceName ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = deviceName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.profiles_assigned_devices_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}