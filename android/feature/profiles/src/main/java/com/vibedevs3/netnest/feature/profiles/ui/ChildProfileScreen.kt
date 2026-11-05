package com.vibedevs3.netnest.feature.profiles.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.core.ui.util.DeviceIconHelper
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileUiState
import com.vibedevs3.netnest.feature.profiles.viewmodel.ChildProfileViewModel

// ---------------------------------------------------------------------------
// Private helpers — parse age stage + avatar key from description string
// KidAvatarHelper.buildDescription stores e.g. "avatar:3|Kid (6-12)"
// ---------------------------------------------------------------------------

private fun parseAgeStageFromDescription(description: String?): ChildAgeStage {
    return ChildAgeStage.entries.find {
        description?.contains(it.name, ignoreCase = true) == true
    } ?: ChildAgeStage.KID
}

private fun extractAvatarKeyFromDescription(description: String?): String {
    return KidAvatarHelper.parseAvatarKey(description) ?: "avatar:1"
}

// ---------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------

@Composable
fun ChildProfileScreen(
    profileId: Int,
    onNavigateBack: () -> Unit,
    onNavigateToConnectBox: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ChildProfileViewModel = hiltViewModel()
) {
    LaunchedEffect(profileId) {
        viewModel.initProfileId(profileId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { event ->
            when (event) {
                is ChildProfileEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message.asString(context))
                ChildProfileEvent.NavigateBack -> onNavigateBack()
            }
        }
    }

    Scaffold(
        topBar = {
            NetNestSecondaryTopAppBar(
                title = uiState.childName.ifBlank { stringResource(R.string.child_profile_title) },
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        if (uiState.isLoading && uiState.profile == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            ChildProfileContent(
                uiState = uiState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                onToggleProtection = viewModel::toggleProtection,
                onToggleCategory = viewModel::toggleCategory,
                onOpenAddRule = viewModel::openAddDomainRuleDialog,
                onDeleteRule = viewModel::deleteRule,
                onOpenAddSchedule = viewModel::openAddScheduleDialog,
                onToggleSchedule = viewModel::toggleSchedule,
                onDeleteSchedule = viewModel::deleteSchedule,
                onOpenDeleteDialog = viewModel::openDeleteDialog,
                onOpenAssignDevices = viewModel::openAssignDevicesDialog,
                onEdit = viewModel::openEditDialog
            )
        }

        // Edit child profile dialog
        if (uiState.showEditDialog) {
            AddChildProfileDialog(
                assignableDevices = uiState.assignableDevices,
                isSubmitting = uiState.isUpdatingProfile,
                onToggleDevice = viewModel::onToggleAssignableDevice,
                onClearAllDevices = viewModel::onClearAllAssignableDevices,
                onSubmit = { name, ageStage, selectedDeviceIds, avatarKey ->
                    viewModel.updateProfile(name, ageStage, selectedDeviceIds, avatarKey)
                },
                onDismiss = viewModel::dismissEditDialog,
                onConnectBox = onNavigateToConnectBox,
                initialName = uiState.childName,
                initialAgeStage = parseAgeStageFromDescription(uiState.childDescription),
                initialAvatarKey = extractAvatarKeyFromDescription(uiState.childDescription)
            )
        }

        // Assign devices full-screen dialog
        if (uiState.showAssignDevicesDialog) {
            Dialog(
                onDismissRequest = { if (!uiState.isSyncingDevices) viewModel.dismissAssignDevicesDialog() },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false
                )
            ) {
                val view = LocalView.current
                SideEffect {
                    var parent = view.parent
                    while (parent != null && parent !is DialogWindowProvider) {
                        parent = parent.parent
                    }
                    (parent as? DialogWindowProvider)?.window?.setWindowAnimations(R.style.DialogAnimation_SlideUp)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    AssignDevicesContent(
                        devices = uiState.assignableDevices,
                        inputedChildName = uiState.childName,
                        onToggleDevice = viewModel::onToggleAssignableDevice,
                        onClearAll = viewModel::onClearAllAssignableDevices,
                        onConfirm = viewModel::saveDeviceAssignments,
                        onBack = viewModel::dismissAssignDevicesDialog,
                        isSyncing = uiState.isSyncingDevices,
                        onConnectBox = onNavigateToConnectBox,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Add domain rule dialog
        if (uiState.showAddDomainRuleDialog) {
            AddDomainRuleDialog(
                onDismiss = viewModel::dismissAddDomainRuleDialog,
                onConfirm = { domain, isBlock -> viewModel.addDomainRule(domain, isBlock) },
                isSubmitting = uiState.isSavingRule
            )
        }

        // Add schedule dialog
        if (uiState.showAddScheduleDialog) {
            AddChildScheduleDialog(
                onDismiss = viewModel::dismissAddScheduleDialog,
                onConfirm = { name, start, end, days -> viewModel.addSchedule(name, start, end, days) },
                isSubmitting = uiState.isSavingSchedule
            )
        }

        // Delete confirm dialog
        if (uiState.showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { if (!uiState.isDeleting) viewModel.dismissDeleteDialog() },
                title = { Text(stringResource(R.string.child_profile_delete_confirm_title)) },
                text = {
                    Text(
                        text = stringResource(
                            R.string.child_profile_delete_confirm_desc,
                            uiState.childName
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmDelete,
                        enabled = !uiState.isDeleting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(50)
                    ) {
                        if (uiState.isDeleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onError,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(R.string.child_profile_delete_confirm_action))
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = viewModel::dismissDeleteDialog,
                        enabled = !uiState.isDeleting,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(stringResource(R.string.profiles_create_dialog_cancel))
                    }
                }
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Main content
// ---------------------------------------------------------------------------

@Composable
private fun ChildProfileContent(
    uiState: ChildProfileUiState,
    modifier: Modifier = Modifier,
    onToggleProtection: (Boolean) -> Unit,
    onToggleCategory: (category: String, shouldBlock: Boolean) -> Unit,
    onOpenAddRule: () -> Unit,
    onDeleteRule: (Int) -> Unit,
    onOpenAddSchedule: () -> Unit,
    onToggleSchedule: (id: Int, enabled: Boolean) -> Unit,
    onDeleteSchedule: (Int) -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onOpenAssignDevices: () -> Unit,
    onEdit: () -> Unit
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // 1. Header card
        ChildHeaderCard(
            profileId = uiState.profileId,
            childName = uiState.childName,
            childDescription = uiState.childDescription,
            isProtected = uiState.isProtected,
            isUpdatingProtection = uiState.isUpdatingProtection,
            onToggleProtection = onToggleProtection,
            onEdit = onEdit
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Linked devices
        SectionHeaderRow(
            title = stringResource(R.string.child_profile_linked_devices_title)
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinkedDevicesGroup(
            devices = uiState.assignedDevices,
            onAssignDevices = onOpenAssignDevices
        )
        if (uiState.assignedDevices.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpenAssignDevices,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.child_profile_manage_devices_action),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Content filtering (Layer 2)
        SectionHeaderRow(
            title = stringResource(R.string.child_profile_content_filtering_title)
        )
        Spacer(modifier = Modifier.height(8.dp))
        ContentFilteringGroup(
            uiState = uiState,
            onToggleCategory = onToggleCategory,
            onDeleteRule = onDeleteRule
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onOpenAddRule,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.child_profile_add_domain_rule),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Internet schedules (Layer 3)
        SectionHeaderRow(
            title = stringResource(R.string.child_profile_internet_schedules_title)
        )
        Spacer(modifier = Modifier.height(8.dp))
        SchedulesGroup(
            schedules = uiState.schedules,
            isTogglingId = uiState.isTogglingScheduleId,
            onToggleSchedule = onToggleSchedule,
            onDeleteSchedule = onDeleteSchedule
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onOpenAddSchedule,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.child_profile_add_schedule),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 5. Delete child (last)
        OutlinedButton(
            onClick = onOpenDeleteDialog,
            enabled = !uiState.isDeleting,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.child_profile_delete_button),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ---------------------------------------------------------------------------
// Header card
// ---------------------------------------------------------------------------

@Composable
private fun ChildHeaderCard(
    profileId: Int,
    childName: String,
    childDescription: String?,
    isProtected: Boolean,
    isUpdatingProtection: Boolean,
    onToggleProtection: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    NetNestCard(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val avatar = KidAvatarHelper.getAvatarForProfile(profileId, childDescription)
                Image(
                    painter = painterResource(avatar.drawableResId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = childName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val displayAge = KidAvatarHelper.parseAgeStage(childDescription) ?: childDescription
                    if (!displayAge.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayAge,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                   Row(
                       verticalAlignment = Alignment.CenterVertically,
                       horizontalArrangement = Arrangement.spacedBy(4.dp),
                       modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                   ) {
                       Icon(
                           imageVector = Icons.Rounded.Edit,
                           contentDescription = stringResource(R.string.profiles_edit_button),
                           tint = MaterialTheme.colorScheme.onPrimary,
                           modifier = Modifier.size(16.dp)
                       )
                       Text(
                           text = stringResource(R.string.profiles_edit_button),
                           style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                           color = MaterialTheme.colorScheme.onPrimary
                       )
                   }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profiles_dns_protection),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isProtected) stringResource(R.string.child_detail_protection_desc_enabled)
                                   else stringResource(R.string.child_detail_protection_desc_disabled),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isProtected,
                        onCheckedChange = onToggleProtection,
                        enabled = !isUpdatingProtection
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Section header row
// ---------------------------------------------------------------------------

@Composable
private fun SectionHeaderRow(
    title: String
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    )
}

// ---------------------------------------------------------------------------
// Linked devices grouped list
// ---------------------------------------------------------------------------

@Composable
private fun LinkedDevicesGroup(
    devices: List<com.vibedevs3.netnest.domain.device.model.Device>,
    onAssignDevices: () -> Unit
) {
    if (devices.isEmpty()) {
        NetNestCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.child_profile_no_devices_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.child_profile_no_devices_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAssignDevices,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.child_profile_assign_devices_cta),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        devices.forEachIndexed { index, device ->
            Surface(
                shape = groupedCornerShape(index, devices.size),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val iconRes = DeviceIconHelper.getDeviceIconRes(device.deviceCategory)
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.customName?.ifBlank { null } ?: device.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val ip = device.ipAddress
                        if (!ip.isNullOrBlank()) {
                            Text(
                                text = stringResource(R.string.dashboard_assign_device_ip_format, ip),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (device.networkIdentifier.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.dashboard_assign_device_mac_format, device.networkIdentifier),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (index < devices.size - 1) Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Content filtering (categories + custom domain rules)
// ---------------------------------------------------------------------------

@Composable
private fun ContentFilteringGroup(
    uiState: ChildProfileUiState,
    onToggleCategory: (category: String, shouldBlock: Boolean) -> Unit,
    onDeleteRule: (Int) -> Unit
) {
    val categories = listOf(
        stringResource(R.string.child_profile_category_adult) to "adult",
        stringResource(R.string.child_profile_category_gambling) to "gambling",
        stringResource(R.string.child_profile_category_social) to "social",
        stringResource(R.string.child_profile_category_gaming) to "gaming",
        stringResource(R.string.child_profile_category_p2p) to "p2p"
    )

    // Category toggles in a grouped list with groupedCornerShape
    Column(modifier = Modifier.fillMaxWidth()) {
        categories.forEachIndexed { i, (label, key) ->
            Surface(
                shape = groupedCornerShape(i, categories.size),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = uiState.isCategoryBlocked(key),
                        onCheckedChange = { onToggleCategory(key, it) }
                    )
                }
            }
            if (i < categories.size - 1) Spacer(modifier = Modifier.height(2.dp))
        }
    }

    // Custom domain rules (grouped list below categories)
    if (uiState.customDomainRules.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.child_profile_custom_rules_title),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            uiState.customDomainRules.forEachIndexed { i, rule ->
                DomainRuleRow(
                    rule = rule,
                    shape = groupedCornerShape(i, uiState.customDomainRules.size),
                    onDelete = { onDeleteRule(rule.id) }
                )
                if (i < uiState.customDomainRules.size - 1) Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun DomainRuleRow(
    rule: PolicyRule,
    shape: androidx.compose.ui.graphics.Shape,
    onDelete: () -> Unit
) {
    val isBlock = rule.action.equals("BLOCK", ignoreCase = true)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isBlock) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = if (isBlock) stringResource(R.string.child_profile_rule_blocked)
                           else stringResource(R.string.child_profile_rule_allowed),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isBlock) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = rule.target,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.profiles_action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Internet schedules grouped list
// ---------------------------------------------------------------------------

@Composable
private fun SchedulesGroup(
    schedules: List<Schedule>,
    isTogglingId: Int?,
    onToggleSchedule: (id: Int, enabled: Boolean) -> Unit,
    onDeleteSchedule: (Int) -> Unit
) {
    if (schedules.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.child_profile_no_schedules),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        schedules.forEachIndexed { index, schedule ->
            Surface(
                shape = groupedCornerShape(index, schedules.size),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = schedule.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${schedule.startTime} – ${schedule.endTime}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = schedule.enabled,
                                onCheckedChange = { onToggleSchedule(schedule.id, it) },
                                enabled = isTogglingId != schedule.id
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onDeleteSchedule(schedule.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.profiles_action_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (index < schedules.size - 1) Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Private dialogs
// ---------------------------------------------------------------------------

@Composable
private fun AddDomainRuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (domain: String, isBlock: Boolean) -> Unit,
    isSubmitting: Boolean
) {
    var domainInput by remember { mutableStateOf("") }
    var isBlock by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.child_profile_add_domain_rule)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    label = { Text("Domain") },
                    placeholder = { Text(stringResource(R.string.child_profile_domain_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isBlock,
                        onClick = { isBlock = true },
                        label = { Text(stringResource(R.string.child_profile_rule_blocked)) }
                    )
                    FilterChip(
                        selected = !isBlock,
                        onClick = { isBlock = false },
                        label = { Text(stringResource(R.string.child_profile_rule_allowed)) }
                    )
                }
            }
        },
        confirmButton = {
            val cleanDomain = domainInput.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/").trim()
            Button(
                onClick = { onConfirm(cleanDomain, isBlock) },
                enabled = cleanDomain.isNotBlank() && !isSubmitting,
                shape = RoundedCornerShape(50)
            ) { Text(stringResource(R.string.profiles_create_dialog_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                Text(stringResource(R.string.profiles_create_dialog_cancel))
            }
        }
    )
}

@Composable
private fun AddChildScheduleDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, start: String, end: String, days: String) -> Unit,
    isSubmitting: Boolean
) {
    var scheduleName by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("21:00") }
    var endTime by remember { mutableStateOf("07:00") }
    var selectedDays by remember { mutableStateOf(setOf(0, 1, 2, 3, 4, 5, 6)) }

    val daysLabels = listOf(
        "M" to 0, "T" to 1, "W" to 2, "T" to 3, "F" to 4, "S" to 5, "S" to 6
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.child_profile_schedule_create_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = scheduleName,
                    onValueChange = { scheduleName = it },
                    label = { Text(stringResource(R.string.child_profile_schedule_name_label)) },
                    placeholder = { Text("e.g. Bedtime") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text(stringResource(R.string.child_profile_schedule_start_time)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text(stringResource(R.string.child_profile_schedule_end_time)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = stringResource(R.string.child_profile_schedule_active_days),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    daysLabels.forEach { (label, dayIndex) ->
                        val isSelected = dayIndex in selectedDays
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    selectedDays = if (isSelected) {
                                        if (selectedDays.size > 1) selectedDays - dayIndex else selectedDays
                                    } else {
                                        selectedDays + dayIndex
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val daysString = selectedDays.sorted().joinToString(",")
                    onConfirm(scheduleName, startTime, endTime, daysString)
                },
                enabled = scheduleName.isNotBlank() && selectedDays.isNotEmpty() && !isSubmitting,
                shape = RoundedCornerShape(50)
            ) { Text(stringResource(R.string.profiles_create_dialog_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                Text(stringResource(R.string.profiles_create_dialog_cancel))
            }
        }
    )
}
