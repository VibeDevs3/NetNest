package com.vibedevs3.netnest.feature.profiles.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.ChildrenEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildrenUiState
import com.vibedevs3.netnest.feature.profiles.model.ChildShortcutUiModel
import com.vibedevs3.netnest.feature.profiles.model.ShortcutType
import com.vibedevs3.netnest.feature.profiles.model.ProfileUiModel
import com.vibedevs3.netnest.feature.profiles.viewmodel.ChildrenViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChildrenScreen(
    onNavigateToConnectBox: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToChildDetail: ((Int) -> Unit)? = null,
    viewModel: ChildrenViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pullToRefreshState = rememberPullToRefreshState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var hasSeenFirstResume by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasSeenFirstResume) {
            viewModel.refreshProfiles(isInitial = false)
        } else {
            hasSeenFirstResume = true
        }
    }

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
                onRetry = { viewModel.refreshProfiles(isInitial = false) },
                onShowCreate = viewModel::onShowCreateClicked,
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
                title = stringResource(R.string.profiles_title)
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (uiState.isBoxConnected && uiState.profiles.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::onShowCreateClicked,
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
            isBoxConfigured = uiState.isBoxConfigured,
            isBoxReachable = uiState.isBoxReachable,
            onConnectBox = onNavigateToConnectBox
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChildrenContent(
    uiState: ChildrenUiState,
    onConnectBox: () -> Unit,
    onRetry: () -> Unit,
    onShowCreate: () -> Unit,
    onProfileClicked: (ProfileUiModel) -> Unit,
    onToggleProtection: (ProfileUiModel, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        // State 1: Box is not configured
        !uiState.isBoxConfigured -> {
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

        // State 2: Box configured but not reachable right now
        !uiState.isBoxReachable && !uiState.isLoading -> {
            NetNestEmptyState(
                illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_box,
                title = stringResource(R.string.profiles_empty_offline_title),
                subtitle = stringResource(R.string.profiles_empty_offline_desc),
                action = {
                    Button(onClick = onRetry) {
                        Text(stringResource(R.string.profiles_empty_offline_action))
                    }
                },
                modifier = modifier
            )
        }

        // State 3: Initial loading with empty list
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
                    Button(onClick = onShowCreate) {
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
        shape = RoundedCornerShape(24.dp),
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

            Spacer(modifier = Modifier.height(12.dp))

            // Row 2: Assigned Devices (directly under child details, no noisy headers)
            val hasLinkedDevices = profile.linkedDevices.isNotEmpty() || profile.linkedDeviceNames.isNotEmpty()
            if (hasLinkedDevices) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (profile.linkedDevices.isNotEmpty()) {
                        profile.linkedDevices.forEach { device ->
                            val iconRes = DeviceIconHelper.getDeviceIconRes(device.category)
                            AssignedDeviceChip(
                                name = device.name,
                                iconRes = iconRes
                            )
                        }
                    } else {
                        profile.linkedDeviceNames.forEach { deviceName ->
                            AssignedDeviceChip(
                                name = deviceName,
                                iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic
                            )
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Icon(
                        painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.profiles_assigned_devices_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            // Row 2.5: Active Shortcuts & Quick Look (Schedules, Apps & Games, Web Filtering)
            if (profile.shortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    profile.shortcuts.forEach { shortcut ->
                        ChildShortcutChip(
                            shortcut = shortcut,
                            onClick = onProfileClicked
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 3: DNS Protection (Anchored at the bottom)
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
                                id = if (profile.isProtected) {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                                } else {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_shield
                                }
                            ),
                            contentDescription = null,
                            tint = if (profile.isProtected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profiles_dns_protection),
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
        }
    }
}

@Composable
private fun AssignedDeviceChip(
    name: String,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChildShortcutChip(
    shortcut: ChildShortcutUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor, iconTint) = when (shortcut.type) {
        ShortcutType.SCHEDULE -> when {
            shortcut.isPaused -> Triple(
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                MaterialTheme.colorScheme.onTertiaryContainer,
                MaterialTheme.colorScheme.tertiary
            )
            shortcut.isHighlighted -> Triple(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                MaterialTheme.colorScheme.onPrimaryContainer,
                MaterialTheme.colorScheme.primary
            )
            else -> Triple(
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.onSurface,
                MaterialTheme.colorScheme.primary
            )
        }
        ShortcutType.BLOCKED_APPS -> Triple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error
        )
        ShortcutType.WEB_FILTER -> Triple(
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.secondary
        )
        ShortcutType.QUICK_SETUP -> Triple(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary
        )
    }

    val iconRes = when (shortcut.type) {
        ShortcutType.SCHEDULE -> R.drawable.ic_schedule
        ShortcutType.BLOCKED_APPS -> R.drawable.ic_block
        ShortcutType.WEB_FILTER -> com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
        ShortcutType.QUICK_SETUP -> null
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Text(
                text = shortcut.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (shortcut.type == ShortcutType.SCHEDULE && shortcut.isHighlighted && !shortcut.isPaused) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            } else if (shortcut.type == ShortcutType.SCHEDULE && shortcut.isPaused) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }
        }
    }
}
