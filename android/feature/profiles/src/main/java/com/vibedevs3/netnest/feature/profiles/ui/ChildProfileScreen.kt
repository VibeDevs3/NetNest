package com.vibedevs3.netnest.feature.profiles.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.components.rememberOfflineAction
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.core.ui.util.DeviceIconHelper
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileUiState
import com.vibedevs3.netnest.feature.profiles.ui.components.AddDomainRuleBottomSheet
import com.vibedevs3.netnest.feature.profiles.ui.components.AddScheduleBottomSheet
import com.vibedevs3.netnest.feature.profiles.ui.components.CompanionDeviceDetailsBottomSheet
import com.vibedevs3.netnest.feature.profiles.ui.components.PairCompanionBottomSheet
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
    modifier: Modifier = Modifier,
    profileId: Int,
    onNavigateBack: () -> Unit,
    onNavigateToConnectBox: () -> Unit = {},
    onNavigateToPairKidsApp: (profileId: Int, childName: String) -> Unit = { _, _ -> },
    viewModel: ChildProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val runOnline = rememberOfflineAction(uiState.isBoxReachable, snackbarHostState)

    LaunchedEffect(profileId) {
        viewModel.initProfileId(profileId)
        try {
            val queryIntent = Intent("com.vibedevs3.netnest.kids.ACTION_QUERY_KIDS_STATUS").apply {
                putExtra("profileId", profileId)
                setPackage("com.vibedevs3.netnest.kids")
            }
            context.sendBroadcast(queryIntent)
        } catch (_: Exception) {}
    }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { event ->
            when (event) {
                is ChildProfileEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message.asString(context))
                ChildProfileEvent.NavigateBack -> onNavigateBack()
            }
        }
    }

    DisposableEffect(profileId) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    "com.vibedevs3.netnest.ACTION_COMPANION_PAIRED" -> {
                        val pairedProfileId = intent.getIntExtra("profileId", 0)
                        if (pairedProfileId == 0 || pairedProfileId == profileId) {
                            viewModel.onCompanionPairedSuccess()
                        }
                    }
                    "com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED" -> {
                        val changedProfileId = intent.getIntExtra("profileId", 0)
                        val newPin = intent.getStringExtra("newPin")
                        if ((changedProfileId == 0 || changedProfileId == profileId) && !newPin.isNullOrBlank()) {
                            viewModel.onCompanionPinChangedFromChild(newPin)
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction("com.vibedevs3.netnest.ACTION_COMPANION_PAIRED")
            addAction("com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED")
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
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
                onToggleProtection = { enabled -> runOnline { viewModel.toggleProtection(enabled) } },
                onToggleService = { key, block -> runOnline { viewModel.toggleService(key, block) } },
                onToggleCategory = { category, block -> runOnline { viewModel.toggleCategory(category, block) } },
                onOpenAddRule = { runOnline { viewModel.openAddDomainRuleDialog() } },
                onDeleteRule = { id -> runOnline { viewModel.deleteRule(id) } },
                onOpenAddSchedule = { runOnline { viewModel.openAddScheduleDialog() } },
                onToggleSchedule = { id, enabled -> runOnline { viewModel.toggleSchedule(id, enabled) } },
                onDeleteSchedule = { id -> runOnline { viewModel.deleteSchedule(id) } },
                onGrantBonusTime = { id, minutes -> runOnline { viewModel.grantBonusTime(id, minutes) } },
                onResumeSchedule = { id -> runOnline { viewModel.resumeScheduleProtection(id) } },
                onOpenDeleteDialog = { runOnline { viewModel.openDeleteDialog() } },
                onOpenAssignDevices = { runOnline { viewModel.openAssignDevicesDialog() } },
                onOpenPairCompanion = {
                    runOnline { onNavigateToPairKidsApp(profileId, uiState.childName) }
                },
                onOpenManageCompanion = { runOnline { viewModel.openManageCompanionSheet() } },
                onEdit = { runOnline { viewModel.openEditDialog() } }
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
                isSyncingDevices = uiState.isSyncingDevices,
                onRefreshDevices = viewModel::refreshAssignableDevices,
                isBoxConfigured = uiState.isBoxConfigured,
                isBoxReachable = uiState.isBoxReachable,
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
                        onRefresh = viewModel::refreshAssignableDevices,
                        isBoxConfigured = uiState.isBoxConfigured,
                        isBoxReachable = uiState.isBoxReachable,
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

        // Pair NetNest Kids companion modal bottom sheet
        if (uiState.showPairCompanionSheet) {
            PairCompanionBottomSheet(
                childName = uiState.childName,
                pin = uiState.pairCompanionPin,
                pairingStep = uiState.pairCompanionStep,
                isAdditionalDevice = uiState.isCompanionPaired,
                onPinChange = viewModel::updateCompanionPin,
                onStartPairing = { pin ->
                    viewModel.startPairingSession(pin)
                    try {
                        val pinIntent = Intent("com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED").apply {
                            putExtra("profileId", profileId)
                            putExtra("newPin", pin)
                            setPackage("com.vibedevs3.netnest.kids")
                        }
                        context.sendBroadcast(pinIntent)
                    } catch (_: Exception) {}
                },
                onChangePin = viewModel::editPairingPin,
                onCancelPairing = viewModel::cancelPairingSession,
                onPairingSuccess = viewModel::onCompanionPairedSuccess,
                onDismiss = if (uiState.pairCompanionStep == com.vibedevs3.netnest.feature.profiles.model.CompanionPairingStep.PAIRED_SUCCESS) {
                    viewModel::finishPairingAndDismiss
                } else {
                    viewModel::dismissPairCompanionSheet
                }
            )
        }

        // Manage Paired Companion Device Modal Bottom Sheet
        if (uiState.showManageCompanionSheet) {
            CompanionDeviceDetailsBottomSheet(
                childName = uiState.childName,
                deviceName = uiState.companionDeviceName,
                onRePairClick = {
                    viewModel.dismissManageCompanionSheet()
                    viewModel.openPairCompanionSheet()
                },
                onUnpairClick = viewModel::openUnpairCompanionDialog,
                onDismiss = viewModel::dismissManageCompanionSheet
            )
        }

        // Unpair Companion Confirmation Dialog
        if (uiState.showUnpairCompanionDialog) {
            val dialogShape = RoundedCornerShape(24.dp)
            AlertDialog(
                onDismissRequest = viewModel::dismissUnpairCompanionDialog,
                shape = dialogShape,
                icon = {
                    val alertIconShape = CircleShape
                    Surface(
                        shape = alertIconShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(alertIconShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = stringResource(
                            R.string.child_profile_manage_unpair_confirm_title,
                            uiState.childName.ifBlank { "Child" }
                        ),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(stringResource(R.string.child_profile_manage_unpair_confirm_desc))
                },
                confirmButton = {
                    val unpairBtnShape = RoundedCornerShape(percent = 50)
                    Button(
                        onClick = {
                            viewModel.unpairCompanionDevice()
                            try {
                                val unpairIntent = Intent("com.vibedevs3.netnest.kids.ACTION_PARENT_UNPAIRED").apply {
                                    putExtra("profileId", profileId)
                                    setPackage("com.vibedevs3.netnest.kids")
                                }
                                context.sendBroadcast(unpairIntent)
                            } catch (_: Exception) {}
                        },
                        shape = unpairBtnShape,
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.clip(unpairBtnShape)
                    ) {
                        Text(
                            text = stringResource(R.string.child_profile_manage_unpair_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    val cancelBtnShape = RoundedCornerShape(percent = 50)
                    TextButton(
                        onClick = viewModel::dismissUnpairCompanionDialog,
                        shape = cancelBtnShape,
                        modifier = Modifier.clip(cancelBtnShape)
                    ) {
                        Text(stringResource(R.string.profiles_create_dialog_cancel))
                    }
                }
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
    onOpenPairCompanion: () -> Unit,
    onOpenManageCompanion: () -> Unit,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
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

        Spacer(modifier = Modifier.height(14.dp))

        // 2.1 NetNest Kids Companion Device (State-Aware: Paired vs Unpaired)
        SectionHeaderRow(
            title = stringResource(R.string.child_profile_pair_companion_section_header)
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (uiState.isCompanionPaired) {
            PairedCompanionCard(
                deviceName = uiState.companionDeviceName,
                onManageClick = onOpenManageCompanion,
                onPairAnotherClick = onOpenPairCompanion
            )
        } else {
            PairCompanionCard(
                onPairClick = onOpenPairCompanion
            )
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
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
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
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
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

        Spacer(modifier = Modifier.height(48.dp))

        // 6. Delete child (last)
        OutlinedButton(
            onClick = onOpenDeleteDialog,
            enabled = !uiState.isDeleting,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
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
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(RoundedCornerShape(24.dp))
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
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .toggleable(
                        value = isProtected,
                        enabled = !isUpdatingProtection,
                        role = Role.Switch,
                        onValueChange = onToggleProtection
                    )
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
                        onCheckedChange = null,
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
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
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
            shape = RoundedCornerShape(24.dp),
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
                    modifier = Modifier.clip(RoundedCornerShape(50)),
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
    val iconResId: Int
)

private data class ServiceCategory(
    val labelRes: Int,
    val items: List<ServiceItem>
)

@Composable
private fun BlockedServicesGroup(
    uiState: ChildProfileUiState,
    onToggleService: (serviceKey: String, shouldBlock: Boolean) -> Unit
) {
    val categories = remember {
        listOf(
            ServiceCategory(
                labelRes = R.string.child_profile_service_category_social,
                items = listOf(
                    ServiceItem("youtube",   R.string.child_profile_service_youtube,   R.drawable.ic_logo_youtube),
                    ServiceItem("tiktok",    R.string.child_profile_service_tiktok,    R.drawable.ic_logo_tiktok),
                    ServiceItem("instagram", R.string.child_profile_service_instagram, R.drawable.ic_logo_instagram),
                    ServiceItem("facebook",  R.string.child_profile_service_facebook,  R.drawable.ic_logo_facebook),
                    ServiceItem("discord",   R.string.child_profile_service_discord,   R.drawable.ic_logo_discord),
                )
            ),
            ServiceCategory(
                labelRes = R.string.child_profile_service_category_gaming,
                items = listOf(
                    ServiceItem("roblox",    R.string.child_profile_service_roblox,    R.drawable.ic_logo_roblox),
                    ServiceItem("pubg",      R.string.child_profile_service_pubg,      R.drawable.ic_logo_pubg_mobile),
                    ServiceItem("freefire",  R.string.child_profile_service_freefire,  R.drawable.ic_logo_freefire),
                    ServiceItem("fcmobile",  R.string.child_profile_service_fcmobile,  R.drawable.ic_logo_fc_mobile),
                    ServiceItem("efootball", R.string.child_profile_service_efootball, R.drawable.ic_logo_efootball),
                )
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        categories.forEach { category ->
            ServiceCategoryCard(
                category = category,
                uiState = uiState,
                onToggleService = onToggleService
            )
        }
    }
}

@Composable
private fun ServiceCategoryCard(
    category: ServiceCategory,
    uiState: ChildProfileUiState,
    onToggleService: (serviceKey: String, shouldBlock: Boolean) -> Unit
) {
    val total = category.items.size

    // Category label
    Text(
        text = stringResource(category.labelRes),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        category.items.forEachIndexed { index, svc ->
            val isBlocked = uiState.isServiceBlocked(svc.key)
            val rowShape = groupedCornerShape(index = index, totalCount = total)

            Surface(
                shape = rowShape,
                color = if (isBlocked)
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f)
                else
                    MaterialTheme.colorScheme.surface,
                border = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .toggleable(
                        value = isBlocked,
                        role = Role.Switch,
                        onValueChange = { onToggleService(svc.key, it) }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(40.dp),
                            border = null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = svc.iconResId),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(svc.nameRes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (isBlocked)
                                    MaterialTheme.colorScheme.error
                                else
                                    MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isBlocked) {
                                Text(
                                    text = stringResource(R.string.child_profile_service_blocked_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                    Switch(
                        checked = isBlocked,
                        onCheckedChange = null,
                        modifier = Modifier.padding(start = 8.dp)
                    )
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
            val isBlocked = uiState.isCategoryBlocked(key)
            Surface(
                shape = groupedCornerShape(i, categories.size),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedCornerShape(i, categories.size))
                    .toggleable(
                        value = isBlocked,
                        role = Role.Switch,
                        onValueChange = { onToggleCategory(key, it) }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isBlocked,
                        onCheckedChange = null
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isBlock) MaterialTheme.colorScheme.errorContainer
                        else Color(0xFF04DE5B)
            ) {
                Text(
                    text = if (isBlock) stringResource(R.string.child_profile_rule_blocked)
                           else stringResource(R.string.child_profile_rule_allowed),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isBlock) MaterialTheme.colorScheme.onErrorContainer
                            else Color(0xFF0C4721),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = rule.target,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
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
                    imageVector = Icons.Rounded.Close,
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
            shape = RoundedCornerShape(24.dp),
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

    var scheduleToDelete by remember { mutableStateOf<Schedule?>(null) }

    if (scheduleToDelete != null) {
        val targetSchedule = scheduleToDelete!!
        DeleteScheduleConfirmationBottomSheet(
            scheduleName = targetSchedule.name,
            onDismiss = { scheduleToDelete = null },
            onConfirm = {
                val id = targetSchedule.id
                scheduleToDelete = null
                onDeleteSchedule(id)
            }
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        val allDaysLabel = stringResource(R.string.child_profile_schedule_days_all)
        val weekdaysLabel = stringResource(R.string.child_profile_schedule_days_weekdays)
        val weekendsLabel = stringResource(R.string.child_profile_schedule_days_weekends)

        schedules.forEachIndexed { index, schedule ->
            val isPaused = schedule.isPaused
            val isOperating = isPausingScheduleId == schedule.id
            val isToggling = isTogglingId == schedule.id

            val daysSummary = remember(schedule.days, allDaysLabel, weekdaysLabel, weekendsLabel) {
                val activeDays = schedule.activeDaysSet
                when {
                    activeDays.size == 7 -> allDaysLabel
                    activeDays == setOf(0, 1, 2, 3, 4) -> weekdaysLabel
                    activeDays == setOf(5, 6) -> weekendsLabel
                    activeDays.isEmpty() -> ""
                    else -> {
                        val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        activeDays.sorted().mapNotNull { dayNames.getOrNull(it) }.joinToString(", ")
                    }
                }
            }

            val timeRange = remember(schedule.startTime, schedule.endTime) {
                com.vibedevs3.netnest.core.common.time.NetNestTimeFormat.formatWallClockRange(
                    schedule.startTime,
                    schedule.endTime
                )
            }

            val pausedTime = remember(schedule.pausedUntil) {
                schedule.pausedUntil?.let {
                    com.vibedevs3.netnest.core.common.time.NetNestTimeFormat.formatClock(it)
                }
            }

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
                    // Header Row: Schedule Icon + Info Column (left) & Delete Button + Switch (right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (schedule.enabled) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_schedule),
                                contentDescription = null,
                                tint = if (schedule.enabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = schedule.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (schedule.enabled) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = timeRange,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (schedule.enabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )

                            if (daysSummary.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = daysSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Switch(
                                checked = schedule.enabled,
                                onCheckedChange = { onToggleSchedule(schedule.id, it) },
                                enabled = !isToggling && !isOperating
                            )
                            IconButton(
                                onClick = { scheduleToDelete = schedule },
                                modifier = Modifier
                                    .height(36.dp)
                                    .width(30.dp),
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.profiles_action_delete),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Bonus Time Active Alert Banner (Layer 3)
                    if (isPaused) {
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
                                            text = stringResource(R.string.child_profile_bonus_time_active),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        if (pausedTime != null) {
                                            Text(
                                                text = stringResource(R.string.child_profile_schedule_paused_until, pausedTime),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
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
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                        Spacer(modifier = Modifier.height(8.dp))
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
                                    text = stringResource(R.string.child_profile_bonus_time_30m),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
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
                                    text = stringResource(R.string.child_profile_bonus_time_1h),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteScheduleConfirmationBottomSheet(
    scheduleName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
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
                text = stringResource(R.string.child_profile_schedule_delete_confirm_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.child_profile_schedule_delete_confirm_desc, scheduleName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                Text(
                    text = stringResource(R.string.child_profile_schedule_delete_confirm_action),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                Text(
                    text = stringResource(R.string.profiles_create_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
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
                    .clip(RoundedCornerShape(50))
            ) {
                Text(
                    text = stringResource(R.string.profiles_create_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Composable
private fun PairCompanionCard(
    onPairClick: () -> Unit
) {
    val cardShape = groupedCornerShape(index = 0, totalCount = 1)
    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onPairClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconShape = CircleShape
            Surface(
                shape = iconShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(44.dp)
                    .clip(iconShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.child_profile_pair_companion_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.child_profile_pair_companion_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Commercial Paired Companion Device Card.
 * Clean, distraction-free layout:
 * - Title: "NetNest Kids app Paired"
 * - Subtitle: Device name (e.g. "Pixel 8", "Galaxy S23")
 * - Clicking the card row opens companion management
 * - Full-width pill Button for "Link Another Device", matching the Manage button style
 */
@Composable
private fun PairedCompanionCard(
    deviceName: String,
    onManageClick: () -> Unit,
    onPairAnotherClick: () -> Unit
) {
    val rawDevices = deviceName.split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
    val deviceList = rawDevices.ifEmpty {
        listOf(deviceName.ifBlank { "Child Phone" })
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        deviceList.forEachIndexed { index, name ->
            val cardShape = groupedCornerShape(index = index, totalCount = deviceList.size)
            Surface(
                shape = cardShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .clickable(onClick = onManageClick)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone),
                            contentDescription = null,
                            tint = Color(0xFF047857),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.child_profile_paired_companion_title_clean),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (index < deviceList.size - 1) {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onPairAnotherClick,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.child_profile_pair_another_title_generic),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

