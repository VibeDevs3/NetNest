package com.vibedevs3.netnest.feature.schedules

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.HelpBulletPoint
import com.vibedevs3.netnest.core.ui.components.NetNestCard
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestHelpSheet
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.components.NetNestTopAppBar
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.policy.model.Policy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulesScreen(
    onNavigateToConnectBox: () -> Unit,
    viewModel: SchedulesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var isHelpOpen by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { event ->
            when (event) {
                is SchedulesEvent.NavigateToConnectBox -> onNavigateToConnectBox()
                is SchedulesEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            NetNestTopAppBar(
                title = stringResource(R.string.schedules_title),
                actions = {
                    IconButton(
                        onClick = { isHelpOpen = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(R.string.schedules_help_title)
                        )
                    }
                    if (uiState.isBoxConnected) {
                        IconButton(
                            onClick = { viewModel.refreshSchedules() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.schedules_title)
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when {
            !uiState.isBoxConnected -> {
                NetNestEmptyState(
                    illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_box,
                    title = stringResource(R.string.schedules_unconnected_title),
                    subtitle = stringResource(R.string.schedules_unconnected_desc),
                    action = {
                        Button(
                            onClick = onNavigateToConnectBox,
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.schedules_unconnected_action),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
            uiState.isLoading && uiState.schedules.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { viewModel.refreshSchedules() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Offline Warning Banner
                        AnimatedVisibility(
                            visible = uiState.isOffline,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            NetNestCard(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.schedules_box_offline_banner_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.schedules_box_offline_banner_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Error Banner
                        AnimatedVisibility(
                            visible = uiState.errorMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            NetNestCard(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = uiState.errorMessage?.asString(context) ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        // Hero Downtime Summary Card
                        SchedulesHeroCard(
                            activeCount = uiState.schedules.count { it.enabled },
                            onAddScheduleClick = { viewModel.openCreateDialog() }
                        )

                        // Empty State or List of Schedules
                        if (uiState.schedules.isEmpty()) {
                            SchedulesEmptySection(
                                onApplyPreset = { preset -> viewModel.applyPreset(preset) },
                                onAddCustom = { viewModel.openCreateDialog() }
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.schedules_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            uiState.schedules.forEach { schedule ->
                                ScheduleItemCard(
                                    schedule = schedule,
                                    isToggling = uiState.togglingScheduleId == schedule.id,
                                    onToggle = { enabled -> viewModel.toggleSchedule(schedule, enabled) },
                                    onEdit = { viewModel.openEditDialog(schedule) },
                                    onDelete = { viewModel.requestDeleteSchedule(schedule) },
                                    onPause = { viewModel.openPauseDialog(schedule) },
                                    onResume = { viewModel.resumeSchedule(schedule.id) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Schedule Form Bottom Sheet (Create / Edit)
    if (uiState.isFormOpen) {
        ScheduleFormBottomSheet(
            isEditing = uiState.isEditing,
            name = uiState.formName,
            nameError = uiState.formNameError?.asString(context),
            selectedPolicyId = uiState.formPolicyId,
            availablePolicies = uiState.availablePolicies,
            selectedDays = uiState.formDays,
            startTime = uiState.formStartTime,
            endTime = uiState.formEndTime,
            isCrossMidnight = uiState.isFormCrossMidnight,
            isSubmitting = uiState.isSubmitting,
            onNameChange = { viewModel.onFormNameChange(it) },
            onPolicyChange = { viewModel.onFormPolicyChange(it) },
            onDayToggle = { viewModel.onFormDayToggle(it) },
            onDaysSelect = { viewModel.onFormDaysSelect(it) },
            onStartTimeChange = { viewModel.onFormStartTimeChange(it) },
            onEndTimeChange = { viewModel.onFormEndTimeChange(it) },
            onApplyPreset = { presetName, days, start, end ->
                viewModel.applyPresetToForm(presetName, days, start, end)
            },
            onDismiss = { viewModel.closeFormDialog() },
            onSubmit = { viewModel.submitForm() }
        )
    }

    // Help Sheet
    if (isHelpOpen) {
        NetNestHelpSheet(
            title = stringResource(R.string.schedules_help_title),
            description = stringResource(R.string.schedules_help_desc),
            bulletPoints = listOf(
                HelpBulletPoint(
                    title = stringResource(R.string.schedules_help_bullet1_title),
                    description = stringResource(R.string.schedules_help_bullet1_desc)
                ),
                HelpBulletPoint(
                    title = stringResource(R.string.schedules_help_bullet2_title),
                    description = stringResource(R.string.schedules_help_bullet2_desc)
                ),
                HelpBulletPoint(
                    title = stringResource(R.string.schedules_help_bullet3_title),
                    description = stringResource(R.string.schedules_help_bullet3_desc)
                ),
                HelpBulletPoint(
                    title = stringResource(R.string.schedules_help_bullet4_title),
                    description = stringResource(R.string.schedules_help_bullet4_desc)
                )
            ),
            onDismiss = { isHelpOpen = false }
        )
    }

    // Delete Confirmation Dialog
    if (uiState.scheduleToDelete != null) {
        val schedule = uiState.scheduleToDelete!!
        AlertDialog(
            onDismissRequest = { viewModel.dismissDeleteSchedule() },
            title = {
                Text(
                    text = stringResource(R.string.schedules_dialog_delete_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.schedules_dialog_delete_consequence, schedule.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteSchedule() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.schedules_dialog_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissDeleteSchedule() },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.schedules_dialog_cancel))
                }
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    // Pause Schedule Dialog
    if (uiState.scheduleToPause != null) {
        val schedule = uiState.scheduleToPause!!
        PauseScheduleDialog(
            scheduleName = schedule.name,
            isSubmitting = uiState.isPausingSchedule,
            onDismiss = { viewModel.dismissPauseDialog() },
            onConfirm = { duration -> viewModel.confirmPauseSchedule(schedule.id, duration) }
        )
    }
}

@Composable
private fun SchedulesHeroCard(
    activeCount: Int,
    onAddScheduleClick: () -> Unit
) {
    NetNestCard(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (activeCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = stringResource(R.string.schedules_badge_active_count, activeCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (activeCount > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.schedules_hero_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.schedules_hero_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onAddScheduleClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.schedules_add_button),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun ScheduleItemCard(
    schedule: ScheduleUiModel,
    isToggling: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit
) {
    NetNestCard(
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row: Name, Status Pill & Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = schedule.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        when {
                            !schedule.enabled -> NetNestStatusPill(
                                label = stringResource(R.string.schedules_status_disabled),
                                level = NetNestStatusLevel.OFFLINE
                            )
                            schedule.isPaused -> NetNestStatusPill(
                                label = stringResource(R.string.schedules_status_paused_until, schedule.formattedPausedUntil ?: ""),
                                level = NetNestStatusLevel.WARNING
                            )
                            schedule.isCurrentlyActive -> NetNestStatusPill(
                                label = stringResource(R.string.schedules_status_active_now),
                                level = NetNestStatusLevel.ONLINE
                            )
                            else -> NetNestStatusPill(
                                label = stringResource(R.string.schedules_status_scheduled),
                                level = NetNestStatusLevel.NEUTRAL
                            )
                        }
                    }
                }

                if (isToggling) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Switch(
                        checked = schedule.enabled,
                        onCheckedChange = onToggle
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Time Window & Overnight Badge
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = schedule.formattedTimeWindow,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                if (schedule.isCrossMidnight) {
                    NetNestStatusPill(
                        label = stringResource(R.string.schedules_cross_midnight_badge),
                        level = NetNestStatusLevel.WARNING
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Plain-language timing explanation
            Text(
                text = if (schedule.isCrossMidnight) {
                    stringResource(
                        R.string.schedules_overnight_explanation,
                        schedule.formattedStartTime,
                        schedule.formattedEndTime
                    )
                } else {
                    stringResource(
                        R.string.schedules_daytime_explanation,
                        schedule.formattedStartTime,
                        schedule.formattedEndTime
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Policy consequence description
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (schedule.policyName != null) {
                        stringResource(R.string.schedules_consequence_policy, schedule.policyName)
                    } else {
                        stringResource(R.string.schedules_consequence_block)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active Days Indicator with summary text
            val daysSummaryText = when (schedule.activeDaysType) {
                ActiveDaysType.EVERY_DAY -> stringResource(R.string.schedules_days_summary_all)
                ActiveDaysType.WEEKDAYS -> stringResource(R.string.schedules_days_summary_weekdays)
                ActiveDaysType.WEEKENDS -> stringResource(R.string.schedules_days_summary_weekends)
                ActiveDaysType.CUSTOM -> stringResource(R.string.schedules_days_summary_custom, schedule.activeDays.size)
            }

            Text(
                text = daysSummaryText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val dayLabels = listOf(
                    stringResource(R.string.schedules_day_mon),
                    stringResource(R.string.schedules_day_tue),
                    stringResource(R.string.schedules_day_wed),
                    stringResource(R.string.schedules_day_thu),
                    stringResource(R.string.schedules_day_fri),
                    stringResource(R.string.schedules_day_sat),
                    stringResource(R.string.schedules_day_sun)
                )

                dayLabels.forEachIndexed { index, label ->
                    val isActive = schedule.activeDays.contains(index)
                    Surface(
                        shape = CircleShape,
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal),
                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Actions Row: Pause/Resume, Edit and Delete with >= 48dp touch targets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (schedule.isPaused) {
                    TextButton(
                        onClick = onResume,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.schedules_action_resume),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (schedule.enabled) {
                    TextButton(
                        onClick = onPause,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.schedules_action_pause),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                TextButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.schedules_edit_button),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                TextButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.schedules_delete_button),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun SchedulesEmptySection(
    onApplyPreset: (String) -> Unit,
    onAddCustom: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NetNestCard(
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.schedules_empty_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.schedules_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        // Quick Preset 1: Bedtime
        PresetCard(
            title = stringResource(R.string.schedules_preset_bedtime),
            subtitle = stringResource(R.string.schedules_preset_bedtime_desc),
            onClick = { onApplyPreset("bedtime") }
        )

        // Quick Preset 2: Study
        PresetCard(
            title = stringResource(R.string.schedules_preset_study),
            subtitle = stringResource(R.string.schedules_preset_study_desc),
            onClick = { onApplyPreset("study") }
        )
    }
}

@Composable
private fun PresetCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    NetNestCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PauseScheduleDialog(
    scheduleName: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(30) }

    val options = listOf(
        15 to stringResource(R.string.schedules_dialog_pause_15m),
        30 to stringResource(R.string.schedules_dialog_pause_30m),
        60 to stringResource(R.string.schedules_dialog_pause_1h),
        120 to stringResource(R.string.schedules_dialog_pause_2h)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.schedules_dialog_pause_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.schedules_dialog_pause_desc, scheduleName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { (minutes, label) ->
                        FilterChip(
                            selected = selectedMinutes == minutes,
                            onClick = { selectedMinutes = minutes },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMinutes) },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.schedules_dialog_pause_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp)
            ) {
                Text(stringResource(R.string.schedules_dialog_cancel))
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}
