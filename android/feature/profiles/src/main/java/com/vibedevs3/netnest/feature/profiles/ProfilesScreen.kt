package com.vibedevs3.netnest.feature.profiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    onNavigateToConnectBox: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
    onNavigateToChildDetail: ((Int) -> Unit)? = null,
    onAddChildProfile: (() -> Unit)? = null,
    viewModel: ProfilesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ProfilesEvent.NavigateToConnectBox -> onNavigateToConnectBox()
                is ProfilesEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    val profilesContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refreshProfiles(isInitial = false) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ProfilesContent(
                uiState = uiState,
                onRefresh = { viewModel.refreshProfiles(isInitial = false) },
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
                onEditClicked = viewModel::onEditClicked,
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
                        text = { Text(stringResource(R.string.profiles_add_profile)) },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            },
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            profilesContent(innerPadding)
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            profilesContent(PaddingValues(0.dp))
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

        // Child Detail Bottom Sheet
        uiState.selectedProfileForDetail?.let { profile ->
            ChildDetailBottomSheet(
                profile = profile,
                isUpdatingProtection = uiState.updatingProfileId == profile.id,
                onToggleProtection = { isProtected ->
                    viewModel.onToggleProtection(profile, isProtected)
                },
                onEditClicked = { viewModel.onEditClicked(profile) },
                onDeleteClicked = { viewModel.onDeleteClicked(profile) },
                onDismiss = viewModel::onDismissDetail
            )
        }

        // Create Profile Bottom Sheet
        if (uiState.showCreateDialog) {
            CreateProfileBottomSheet(
                nameInput = uiState.createNameInput,
                descInput = uiState.createDescInput,
                selectedPolicyId = uiState.createPolicyIdInput,
                availablePolicies = uiState.availablePolicies,
                onPolicyChange = viewModel::onCreatePolicySelected,
                isCreating = uiState.isCreating,
                onNameChange = viewModel::onCreateNameChanged,
                onDescChange = viewModel::onCreateDescChanged,
                onConfirm = viewModel::onConfirmCreate,
                onDismiss = viewModel::onDismissCreate
            )
        }

        // Edit Profile Bottom Sheet
        if (uiState.selectedProfileForEdit != null) {
            EditProfileBottomSheet(
                nameInput = uiState.editNameInput,
                descInput = uiState.editDescInput,
                selectedPolicyId = uiState.editPolicyIdInput,
                availablePolicies = uiState.availablePolicies,
                onPolicyChange = viewModel::onEditPolicySelected,
                isEditing = uiState.isEditing,
                onNameChange = viewModel::onEditNameChanged,
                onDescChange = viewModel::onEditDescChanged,
                onConfirm = viewModel::onConfirmEdit,
                onDismiss = viewModel::onDismissEdit
            )
        }

        // Delete Profile Dialog
        uiState.selectedProfileForDelete?.let { profile ->
            ProfileDeleteDialog(
                profileName = profile.name,
                isDeleting = uiState.isDeleting,
                onConfirm = viewModel::onConfirmDelete,
                onDismiss = viewModel::onDismissDelete
            )
        }
    }

@Composable
private fun ProfilesContent(
    uiState: ProfilesUiState,
    onRefresh: () -> Unit,
    onConnectBox: () -> Unit,
    onShowCreate: () -> Unit,
    onAddChildProfile: (() -> Unit)?,
    onProfileClicked: (ProfileUiModel) -> Unit,
    onEditClicked: (ProfileUiModel) -> Unit,
    onToggleProtection: (ProfileUiModel, Boolean) -> Unit,
    onDeleteClicked: (ProfileUiModel) -> Unit,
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
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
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
                illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_children,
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = modifier.fillMaxSize()
            ) {
                item {
                    NetNestCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.profiles_family_overview_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.profiles_family_overview_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(
                    items = uiState.profiles,
                    key = { it.id }
                ) { profile ->
                    ProfileCard(
                        profile = profile,
                        isUpdating = uiState.updatingProfileId == profile.id,
                        onToggleProtection = { isProtected -> onToggleProtection(profile, isProtected) },
                        onProfileClicked = { onProfileClicked(profile) },
                        onEditClicked = { onEditClicked(profile) },
                        onDeleteClicked = { onDeleteClicked(profile) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { onAddChildProfile?.invoke() ?: onShowCreate() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profiles_add_child_profile_button),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(
    profile: ProfileUiModel,
    isUpdating: Boolean,
    onToggleProtection: (Boolean) -> Unit,
    onProfileClicked: () -> Unit,
    onEditClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val (avatarContainerColor, avatarContentColor) = when (profile.avatarColorIndex) {
        0 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        1 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        2 -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    NetNestCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onProfileClicked)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top Row: Avatar + Name/Description + Controls (Switch & Overflow Menu)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Child Avatar: kid avatar resource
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

                // Profile info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val displayAgeStage = KidAvatarHelper.parseAgeStage(profile.description) ?: profile.description
                    if (!displayAgeStage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayAgeStage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Protection switch with accessible 48dp minimum touch target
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
                                contentDescription = profile.name
                            }
                        )
                    }
                }

                // 3-dots overflow menu
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.profiles_action_more, profile.name),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.profiles_card_manage_rules_schedules)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onProfileClicked()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.profiles_action_edit)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onEditClicked()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.profiles_action_delete),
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

            Spacer(modifier = Modifier.height(10.dp))

            // Badges row: spans full width of card so pills/labels never get squashed
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Protected status pill using centralized NetNestStatusPill
                NetNestStatusPill(
                    level = if (profile.isProtected) NetNestStatusLevel.ONLINE else NetNestStatusLevel.OFFLINE,
                    label = if (profile.isProtected) {
                        stringResource(R.string.profiles_status_protected)
                    } else {
                        stringResource(R.string.profiles_status_paused)
                    }
                )

                // Policy pill
                val policyText = profile.policyName ?: stringResource(R.string.profiles_default_policy)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = policyText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // Linked devices count badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (profile.linkedDeviceCount) {
                                0 -> stringResource(R.string.profiles_devices_count_zero)
                                1 -> stringResource(R.string.profiles_devices_count_singular)
                                else -> stringResource(R.string.profiles_devices_count_plural, profile.linkedDeviceCount)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Linked device name chips if any
            if (profile.linkedDeviceNames.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    profile.linkedDeviceNames.take(2).forEach { deviceName ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = deviceName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (profile.linkedDeviceNames.size > 2) {
                        Text(
                            text = "+${profile.linkedDeviceNames.size - 2}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onProfileClicked)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profiles_card_manage_rules_schedules),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}



@Composable
private fun ProfileDeleteDialog(
    profileName: String,
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = stringResource(R.string.profiles_delete_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.profiles_delete_dialog_desc, profileName),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isDeleting,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Text(stringResource(R.string.profiles_delete_dialog_confirm))
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.profiles_delete_dialog_cancel))
            }
        }
    )
}
