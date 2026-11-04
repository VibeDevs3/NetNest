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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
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
                onToggleProtection = viewModel::onToggleProtection,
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
                        text = { Text(stringResource(R.string.profiles_add_child_fab_label)) },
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
            profilesContent(PaddingValues(bottom = 80.dp))
            if (uiState.isBoxConnected && uiState.profiles.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { onAddChildProfile?.invoke() ?: viewModel.onShowCreateClicked() },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.profiles_add_child_fab_label)) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.profiles,
                    key = { it.id }
                ) { profile ->
                    ProfileCard(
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
private fun ProfileCard(
    profile: ProfileUiModel,
    isUpdating: Boolean,
    onToggleProtection: (Boolean) -> Unit,
    onProfileClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    NetNestCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Right Arrow Action Button: height 36dp, width 30dp, bg MaterialTheme.colorScheme.background
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.background,
                    onClick = onProfileClicked,
                    modifier = Modifier.size(width = 30.dp, height = 36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.profiles_view_child_details, profile.name),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 2: DNS Protection (Shield Icon + "DNS Protection" + Status Pill + On/Off Switch)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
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
                        Spacer(modifier = Modifier.width(8.dp))
                        NetNestStatusPill(
                            level = if (profile.isProtected) NetNestStatusLevel.ONLINE else NetNestStatusLevel.OFFLINE,
                            label = if (profile.isProtected) {
                                stringResource(R.string.profiles_status_protected)
                            } else {
                                stringResource(R.string.profiles_status_paused)
                            }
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

                if (profile.linkedDeviceNames.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = deviceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.profiles_assigned_devices_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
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
