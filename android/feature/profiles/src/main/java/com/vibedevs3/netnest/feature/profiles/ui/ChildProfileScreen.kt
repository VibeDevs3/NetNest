package com.vibedevs3.netnest.feature.profiles.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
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
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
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
                onToggleService = viewModel::toggleService,
                onToggleCategory = viewModel::toggleCategory,
                onOpenAddRule = viewModel::openAddDomainRuleDialog,
                onDeleteRule = viewModel::deleteRule,
                onOpenAddSchedule = viewModel::openAddScheduleDialog,
                onToggleSchedule = viewModel::toggleSchedule,
                onDeleteSchedule = viewModel::deleteSchedule,
                onGrantBonusTime = viewModel::grantBonusTime,
                onResumeSchedule = viewModel::resumeScheduleProtection,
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

        // Add domain rule modal bottom sheet
        if (uiState.showAddDomainRuleDialog) {
            AddDomainRuleBottomSheet(
                onDismiss = viewModel::dismissAddDomainRuleDialog,
                onConfirm = { domain, isBlock -> viewModel.addDomainRule(domain, isBlock) },
                isSubmitting = uiState.isSavingRule
            )
        }

        // Add schedule modal bottom sheet
        if (uiState.showAddScheduleDialog) {
            AddScheduleBottomSheet(
                onDismiss = viewModel::dismissAddScheduleDialog,
                onConfirm = { name, start, end, days -> viewModel.addSchedule(name, start, end, days) },
                isSubmitting = uiState.isSavingSchedule
            )
        }

        // Delete confirm modal bottom sheet
        if (uiState.showDeleteDialog) {
            DeleteProfileConfirmationBottomSheet(
                childName = uiState.childName,
                onDismiss = viewModel::dismissDeleteDialog,
                onConfirm = viewModel::confirmDelete,
                isDeleting = uiState.isDeleting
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
    onToggleService: (serviceKey: String, shouldBlock: Boolean) -> Unit,
    onToggleCategory: (category: String, shouldBlock: Boolean) -> Unit,
    onOpenAddRule: () -> Unit,
    onDeleteRule: (Int) -> Unit,
    onOpenAddSchedule: () -> Unit,
    onToggleSchedule: (id: Int, enabled: Boolean) -> Unit,
    onDeleteSchedule: (Int) -> Unit,
    onGrantBonusTime: (id: Int, durationMinutes: Int) -> Unit,
    onResumeSchedule: (id: Int) -> Unit,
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

        // 3. Blocked Apps & Services (Layer 2)
        SectionHeaderRow(
            title = stringResource(R.string.child_profile_services_title)
        )
        Spacer(modifier = Modifier.height(8.dp))
        BlockedServicesGroup(
            uiState = uiState,
            onToggleService = onToggleService
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Content filtering (Layer 2)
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

        // 5. Internet schedules (Layer 3)
        SectionHeaderRow(
            title = stringResource(R.string.child_profile_internet_schedules_title)
        )
        Spacer(modifier = Modifier.height(8.dp))
        SchedulesGroup(
            schedules = uiState.schedules,
            isTogglingId = uiState.isTogglingScheduleId,
            isPausingScheduleId = uiState.isPausingScheduleId,
            onToggleSchedule = onToggleSchedule,
            onDeleteSchedule = onDeleteSchedule,
            onGrantBonusTime = onGrantBonusTime,
            onResumeSchedule = onResumeSchedule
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

        // 6. Delete child (last)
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
// Blocked apps & services (Layer 2)
// ---------------------------------------------------------------------------

private data class ServiceItem(
    val key: String,
    val nameRes: Int,
    val brandColor: Color,
    val abbreviation: String
)

@Composable
private fun BlockedServicesGroup(
    uiState: ChildProfileUiState,
    onToggleService: (serviceKey: String, shouldBlock: Boolean) -> Unit
) {
    val services = remember {
        listOf(
            ServiceItem("youtube", R.string.child_profile_service_youtube, Color(0xFFFF0000), "YT"),
            ServiceItem("tiktok", R.string.child_profile_service_tiktok, Color(0xFF111111), "TT"),
            ServiceItem("instagram", R.string.child_profile_service_instagram, Color(0xFFE1306C), "IG"),
            ServiceItem("facebook", R.string.child_profile_service_facebook, Color(0xFF1877F2), "FB"),
            ServiceItem("roblox", R.string.child_profile_service_roblox, Color(0xFFE2231A), "RB"),
            ServiceItem("discord", R.string.child_profile_service_discord, Color(0xFF5865F2), "DC")
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        services.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { svc ->
                    val isBlocked = uiState.isServiceBlocked(svc.key)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isBlocked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.surface,
                        border = if (isBlocked) BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                                 else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = svc.brandColor,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = svc.abbreviation,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(svc.nameRes),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = isBlocked,
                                onCheckedChange = { onToggleService(svc.key, it) },
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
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
        stringResource(R.string.child_profile_category_streaming) to "streaming",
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
// Internet schedules grouped list (Layer 3)
// ---------------------------------------------------------------------------

@Composable
private fun SchedulesGroup(
    schedules: List<Schedule>,
    isTogglingId: Int?,
    isPausingScheduleId: Int?,
    onToggleSchedule: (id: Int, enabled: Boolean) -> Unit,
    onDeleteSchedule: (Int) -> Unit,
    onGrantBonusTime: (id: Int, durationMinutes: Int) -> Unit,
    onResumeSchedule: (id: Int) -> Unit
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
            val isPaused = schedule.isPaused
            val isOperating = isPausingScheduleId == schedule.id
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
                                enabled = isTogglingId != schedule.id && !isOperating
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

                    // Bonus Time UI (Layer 3)
                    if (isPaused) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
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
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.child_profile_bonus_time_active),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Surface(
                                    onClick = { onResumeSchedule(schedule.id) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiary,
                                    enabled = !isOperating
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        if (isOperating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                color = MaterialTheme.colorScheme.onTertiary,
                                                strokeWidth = 1.5.dp
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(R.string.child_profile_resume_protection),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onTertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (schedule.enabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { onGrantBonusTime(schedule.id, 30) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                enabled = !isOperating
                            ) {
                                Text(
                                    text = stringResource(R.string.child_profile_bonus_time_30m),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = { onGrantBonusTime(schedule.id, 60) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                enabled = !isOperating
                            ) {
                                Text(
                                    text = stringResource(R.string.child_profile_bonus_time_1h),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
            if (index < schedules.size - 1) Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Modal Bottom Sheets (Replacing Rigid Dialogs)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDomainRuleBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (domain: String, isBlock: Boolean) -> Unit,
    isSubmitting: Boolean
) {
    var domainInput by remember { mutableStateOf("") }
    var isBlock by remember { mutableStateOf(true) }

    val cleanDomain = remember(domainInput) {
        domainInput.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .trim()
    }

    val popularPresets = remember {
        listOf(
            "youtube.com",
            "tiktok.com",
            "roblox.com",
            "discord.com",
            "instagram.com",
            "reddit.com"
        )
    }

    val isDark = isSystemInDarkTheme()
    val emeraldGreen = if (isDark) Color(0xFF4CAF50) else Color(0xFF2E7D32)
    val emeraldContainer = if (isDark) Color(0xFF132F20) else Color(0xFFE8F5E9)

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Artwork Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF0C101A)
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_domain_rule_hero),
                        contentDescription = stringResource(R.string.child_profile_sheet_add_rule_title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // 2. Header Text
            Column {
                Text(
                    text = stringResource(R.string.child_profile_sheet_add_rule_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.child_profile_sheet_add_rule_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Action Decision Cards (Block vs Allow)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Block Action Card
                val blockContainerColor by animateColorAsState(
                    targetValue = if (isBlock) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.6f else 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    label = "blockCardContainer"
                )
                val blockBorderColor by animateColorAsState(
                    targetValue = if (isBlock) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    },
                    label = "blockCardBorder"
                )

                Surface(
                    onClick = { isBlock = true },
                    shape = RoundedCornerShape(20.dp),
                    color = blockContainerColor,
                    border = BorderStroke(if (isBlock) 2.dp else 1.dp, blockBorderColor),
                    modifier = Modifier.weight(1f)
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
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isBlock) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_block),
                                    contentDescription = null,
                                    tint = if (isBlock) MaterialTheme.colorScheme.onError
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (isBlock) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_block_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isBlock) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_block_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Allow Action Card
                val allowContainerColor by animateColorAsState(
                    targetValue = if (!isBlock) {
                        emeraldContainer.copy(alpha = if (isDark) 0.6f else 0.9f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    label = "allowCardContainer"
                )
                val allowBorderColor by animateColorAsState(
                    targetValue = if (!isBlock) {
                        emeraldGreen
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    },
                    label = "allowCardBorder"
                )

                Surface(
                    onClick = { isBlock = false },
                    shape = RoundedCornerShape(20.dp),
                    color = allowContainerColor,
                    border = BorderStroke(if (!isBlock) 2.dp else 1.dp, allowBorderColor),
                    modifier = Modifier.weight(1f)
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
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (!isBlock) emeraldGreen
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (!isBlock) Color.White
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (!isBlock) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(emeraldGreen)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_allow_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (!isBlock) emeraldGreen
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.child_profile_sheet_allow_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. Domain URL Input Field
            OutlinedTextField(
                value = domainInput,
                onValueChange = { domainInput = it },
                label = { Text(stringResource(R.string.child_profile_sheet_domain_label)) },
                placeholder = { Text(stringResource(R.string.child_profile_domain_placeholder)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_globe),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (domainInput.isNotBlank()) {
                        IconButton(onClick = { domainInput = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.child_profile_sheet_clear_input),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (cleanDomain.isNotBlank() && !isSubmitting) {
                            onConfirm(cleanDomain, isBlock)
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 5. Popular Presets Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.child_profile_sheet_popular_suggestions),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(popularPresets) { preset ->
                        val isSelectedPreset = cleanDomain == preset
                        FilterChip(
                            selected = isSelectedPreset,
                            onClick = { domainInput = preset },
                            label = { Text(preset) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // 6. Live Sanitized Preview
            AnimatedVisibility(
                visible = cleanDomain.isNotBlank(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isBlock) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    } else {
                        emeraldContainer.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isBlock) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                        else emeraldGreen.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isBlock) R.drawable.ic_shield
                                else R.drawable.ic_shield_check
                            ),
                            contentDescription = null,
                            tint = if (isBlock) MaterialTheme.colorScheme.error else emeraldGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isBlock) {
                                stringResource(R.string.child_profile_sheet_preview_blocking, cleanDomain)
                            } else {
                                stringResource(R.string.child_profile_sheet_preview_allowing, cleanDomain)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isBlock) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)
                            }
                        )
                    }
                }
            }

            // 7. Confirm Button
            Button(
                onClick = { onConfirm(cleanDomain, isBlock) },
                enabled = cleanDomain.isNotBlank() && !isSubmitting,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBlock) MaterialTheme.colorScheme.error else emeraldGreen,
                    contentColor = if (isBlock) MaterialTheme.colorScheme.onError else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = if (isBlock) R.drawable.ic_block else R.drawable.ic_shield_check),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isBlock) {
                                stringResource(R.string.child_profile_sheet_cta_block)
                            } else {
                                stringResource(R.string.child_profile_sheet_cta_allow)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddScheduleBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (name: String, start: String, end: String, days: String) -> Unit,
    isSubmitting: Boolean
) {
    var scheduleName by remember { mutableStateOf("Bedtime") }
    var startTime by remember { mutableStateOf("21:00") }
    var endTime by remember { mutableStateOf("07:00") }
    var selectedDays by remember { mutableStateOf(setOf(0, 1, 2, 3, 4, 5, 6)) }
    var selectedPreset by remember { mutableStateOf<String?>("bedtime") }

    val daysLabels = listOf(
        "M" to 0, "T" to 1, "W" to 2, "T" to 3, "F" to 4, "S" to 5, "S" to 6
    )

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.child_profile_sheet_add_schedule_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.child_profile_sheet_add_schedule_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Presets
            Text(
                text = stringResource(R.string.child_profile_schedule_preset_label),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedPreset == "bedtime",
                    onClick = {
                        selectedPreset = "bedtime"
                        scheduleName = "Bedtime"
                        startTime = "21:00"
                        endTime = "07:00"
                        selectedDays = setOf(0, 1, 2, 3, 4, 5, 6)
                    },
                    label = { Text("🌙 " + stringResource(R.string.child_profile_schedule_preset_bedtime)) }
                )
                FilterChip(
                    selected = selectedPreset == "study",
                    onClick = {
                        selectedPreset = "study"
                        scheduleName = "Study Hours"
                        startTime = "16:00"
                        endTime = "18:00"
                        selectedDays = setOf(0, 1, 2, 3, 4)
                    },
                    label = { Text("📚 " + stringResource(R.string.child_profile_schedule_preset_study)) }
                )
                FilterChip(
                    selected = selectedPreset == "custom",
                    onClick = {
                        selectedPreset = "custom"
                    },
                    label = { Text("⚙️ " + stringResource(R.string.child_profile_schedule_preset_custom)) }
                )
            }

            OutlinedTextField(
                value = scheduleName,
                onValueChange = {
                    scheduleName = it
                    selectedPreset = "custom"
                },
                label = { Text(stringResource(R.string.child_profile_schedule_name_label)) },
                placeholder = { Text("e.g. Bedtime") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = startTime,
                    onValueChange = {
                        startTime = it
                        selectedPreset = "custom"
                    },
                    label = { Text(stringResource(R.string.child_profile_schedule_start_time)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endTime,
                    onValueChange = {
                        endTime = it
                        selectedPreset = "custom"
                    },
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable {
                                selectedPreset = "custom"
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

            Button(
                onClick = {
                    val daysString = selectedDays.sorted().joinToString(",")
                    onConfirm(scheduleName, startTime, endTime, daysString)
                },
                enabled = scheduleName.isNotBlank() && selectedDays.isNotEmpty() && !isSubmitting,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.child_profile_sheet_add_schedule_cta),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteProfileConfirmationBottomSheet(
    childName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isDeleting: Boolean
) {
    NetNestModalBottomSheet(
        onDismissRequest = { if (!isDeleting) onDismiss() }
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
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.child_profile_delete_confirm_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.child_profile_delete_confirm_desc, childName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onConfirm,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onError,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.child_profile_delete_confirm_action),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = stringResource(R.string.profiles_create_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
