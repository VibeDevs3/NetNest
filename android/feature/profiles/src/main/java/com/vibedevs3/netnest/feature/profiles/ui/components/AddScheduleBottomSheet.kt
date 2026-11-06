package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.theme.netnestExtendedColors
import com.vibedevs3.netnest.feature.profiles.R

/**
 * Schedule routine template.
 */
private enum class ScheduleRoutine {
    BEDTIME,
    STUDY,
    CUSTOM
}

/**
 * Meaningful, use-case focused Add Schedule bottom sheet:
 * - Clear routine selector using Compose Material 3 1.5 Expressive built-in ButtonGroup()
 * - Explicit curfew impact: "Pause internet at" (turns off) vs "Resume internet at" (turns on)
 * - Live impact preview card explaining schedule behavior
 * - Active days selection with quick ButtonGroup presets (Every Day, Weekdays, Weekends) + 7 individual day pills
 * - Zero borders on cards, buttons, or chips (borderless M3 Expressive design)
 * - Zero gradients or decorative badge icons; clean dismiss button
 * - 100% theme-driven colors (no hardcoded color literals)
 * - Big, clear section headers without subtitles
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddScheduleBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (name: String, start: String, end: String, days: String) -> Unit,
    isSubmitting: Boolean
) {
    var selectedRoutine by remember { mutableStateOf(ScheduleRoutine.BEDTIME) }
    var scheduleName by remember { mutableStateOf("Bedtime") }
    var startTime by remember { mutableStateOf("21:00") }
    var endTime by remember { mutableStateOf("07:00") }
    var selectedDays by remember { mutableStateOf(setOf(0, 1, 2, 3, 4, 5, 6)) }

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val daysLabels = listOf(
        "Mon" to 0, "Tue" to 1, "Wed" to 2, "Thu" to 3, "Fri" to 4, "Sat" to 5, "Sun" to 6
    )

    // Pre-resolve strings outside non-composable scopes
    val bedtimeLabel = stringResource(R.string.child_profile_schedule_preset_bedtime)
    val studyLabel = stringResource(R.string.child_profile_schedule_preset_study)
    val customLabel = stringResource(R.string.child_profile_schedule_preset_custom)

    val repeatAllLabel = stringResource(R.string.child_profile_schedule_days_all)
    val repeatWeekdaysLabel = stringResource(R.string.child_profile_schedule_days_weekdays)
    val repeatWeekendsLabel = stringResource(R.string.child_profile_schedule_days_weekends)

    // Material 3 Time Picker Dialogs
    if (showStartTimePicker) {
        val initialHour = startTime.substringBefore(":").toIntOrNull() ?: 21
        val initialMinute = startTime.substringAfter(":").toIntOrNull() ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )
        TimePickerDialog(
            title = stringResource(R.string.child_profile_schedule_pause_time_label),
            onDismiss = { showStartTimePicker = false },
            onConfirm = {
                startTime = String.format("%02d:%02d", timeState.hour, timeState.minute)
                selectedRoutine = ScheduleRoutine.CUSTOM
                showStartTimePicker = false
            }
        ) {
            TimePicker(state = timeState)
        }
    }

    if (showEndTimePicker) {
        val initialHour = endTime.substringBefore(":").toIntOrNull() ?: 7
        val initialMinute = endTime.substringAfter(":").toIntOrNull() ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )
        TimePickerDialog(
            title = stringResource(R.string.child_profile_schedule_resume_time_label),
            onDismiss = { showEndTimePicker = false },
            onConfirm = {
                endTime = String.format("%02d:%02d", timeState.hour, timeState.minute)
                selectedRoutine = ScheduleRoutine.CUSTOM
                showEndTimePicker = false
            }
        ) {
            TimePicker(state = timeState)
        }
    }

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // ── Clean Header (Title + Subtitle + Close Button, No Gradient, No Icon) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.child_profile_sheet_add_schedule_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.child_profile_sheet_add_schedule_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.child_profile_sheet_dismiss),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // ── Scrollable Form Body ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // ── 1. Select a routine (M3 Expressive ButtonGroup) ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.child_profile_sheet_section_routine)
                    )

                    ButtonGroup(
                        overflowIndicator = { _ -> },
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val routines = listOf(
                            Triple(ScheduleRoutine.BEDTIME, bedtimeLabel, "🌙"),
                            Triple(ScheduleRoutine.STUDY, studyLabel, "📚"),
                            Triple(ScheduleRoutine.CUSTOM, customLabel, "⚙️")
                        )

                        routines.forEachIndexed { index, (routine, label, emoji) ->
                            val isSelected = selectedRoutine == routine
                            customItem(
                                buttonGroupContent = {
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val shapes = when (index) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        routines.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }

                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                selectedRoutine = routine
                                                when (routine) {
                                                    ScheduleRoutine.BEDTIME -> {
                                                        scheduleName = "Bedtime"
                                                        startTime = "21:00"
                                                        endTime = "07:00"
                                                        selectedDays = setOf(0, 1, 2, 3, 4, 5, 6)
                                                    }
                                                    ScheduleRoutine.STUDY -> {
                                                        scheduleName = "Study Hours"
                                                        startTime = "16:00"
                                                        endTime = "18:30"
                                                        selectedDays = setOf(0, 1, 2, 3, 4)
                                                    }
                                                    ScheduleRoutine.CUSTOM -> {
                                                        if (scheduleName.isBlank() || scheduleName == "Bedtime" || scheduleName == "Study Hours") {
                                                            scheduleName = "Custom Schedule"
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        shapes = shapes,
                                        interactionSource = interactionSource,
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics { role = Role.RadioButton },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    ) {
                                        Text(
                                            text = "$emoji $label",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                },
                                menuContent = { _ -> }
                            )
                        }
                    }
                }

                // ── 2. Name your schedule ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.child_profile_sheet_section_schedule_name)
                    )

                    OutlinedTextField(
                        value = scheduleName,
                        onValueChange = {
                            scheduleName = it
                            selectedRoutine = ScheduleRoutine.CUSTOM
                        },
                        label = { Text(stringResource(R.string.child_profile_schedule_name_label)) },
                        placeholder = {
                            Text(
                                text = "e.g. Bedtime or Homework",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_schedule),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (scheduleName.isNotBlank()) {
                                IconButton(onClick = { scheduleName = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.child_profile_sheet_clear_input),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // ── 3. Set curfew time (Meaningful Cause & Effect) ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.child_profile_sheet_section_time_window)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Pause Time Card (Borderless)
                        Surface(
                            onClick = { showStartTimePicker = true },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.child_profile_schedule_pause_time_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatDisplayTime(startTime),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.child_profile_schedule_turns_off_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        // Resume Time Card (Borderless)
                        Surface(
                            onClick = { showEndTimePicker = true },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.child_profile_schedule_resume_time_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatDisplayTime(endTime),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.child_profile_schedule_turns_on_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.netnestExtendedColors.statusOnline
                                )
                            }
                        }
                    }
                }

                // ── Live Meaningful Impact Summary Card (Borderless) ──
                val isOvernight = isCrossMidnight(startTime, endTime)
                val daysSummary = when {
                    selectedDays.size == 7 -> repeatAllLabel
                    selectedDays == setOf(0, 1, 2, 3, 4) -> repeatWeekdaysLabel
                    selectedDays == setOf(5, 6) -> repeatWeekendsLabel
                    else -> "${selectedDays.size} days active"
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_schedule),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isOvernight) {
                                    stringResource(
                                        R.string.child_profile_schedule_impact_overnight,
                                        formatDisplayTime(startTime),
                                        formatDisplayTime(endTime)
                                    )
                                } else {
                                    stringResource(
                                        R.string.child_profile_schedule_impact_daytime,
                                        formatDisplayTime(startTime),
                                        formatDisplayTime(endTime)
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.child_profile_schedule_repeats_on, daysSummary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // ── 4. Select active days (ButtonGroup + Day Pills) ──
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.child_profile_sheet_section_repeating_days)
                    )

                    // Repeat Frequency ButtonGroup
                    val isAll = selectedDays.size == 7
                    val isWeekdays = selectedDays == setOf(0, 1, 2, 3, 4)
                    val isWeekends = selectedDays == setOf(5, 6)

                    ButtonGroup(
                        overflowIndicator = { _ -> },
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val frequencyOptions = listOf(
                            Triple(isAll, repeatAllLabel) { selectedDays = setOf(0, 1, 2, 3, 4, 5, 6) },
                            Triple(isWeekdays, repeatWeekdaysLabel) { selectedDays = setOf(0, 1, 2, 3, 4) },
                            Triple(isWeekends, repeatWeekendsLabel) { selectedDays = setOf(5, 6) }
                        )

                        frequencyOptions.forEachIndexed { index, (isSelected, label, onSelect) ->
                            customItem(
                                buttonGroupContent = {
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val shapes = when (index) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        frequencyOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }

                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                onSelect()
                                                selectedRoutine = ScheduleRoutine.CUSTOM
                                            }
                                        },
                                        shapes = shapes,
                                        interactionSource = interactionSource,
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics { role = Role.RadioButton },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                },
                                menuContent = { _ -> }
                            )
                        }
                    }

                    // 7 Individual Day Pills (Borderless)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        daysLabels.forEach { (label, dayIndex) ->
                            val isSelected = dayIndex in selectedDays
                            val dayBg by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                label = "dayBg_$dayIndex"
                            )
                            val dayColor by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                label = "dayColor_$dayIndex"
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = dayBg,
                                border = null,
                                modifier = Modifier
                                    .size(width = 42.dp, height = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedRoutine = ScheduleRoutine.CUSTOM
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
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = dayColor
                                    )
                                }
                            }
                        }
                    }
                }

                // ── 5. Primary Save Button (Borderless Pill) ──
                Button(
                    onClick = {
                        val daysString = selectedDays.sorted().joinToString(",")
                        onConfirm(scheduleName, startTime, endTime, daysString)
                    },
                    enabled = scheduleName.isNotBlank() && selectedDays.isNotEmpty() && !isSubmitting,
                    shape = RoundedCornerShape(26.dp),
                    border = null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_schedule),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.child_profile_sheet_add_schedule_cta),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Big, clear section header without subtitles.
 */
@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Material 3 Dialog wrapping an interactive TimePicker.
 */
@Composable
private fun TimePickerDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(50),
                border = null
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dashboard_add_child_cancel))
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}

/**
 * Formats a 24-hour "HH:mm" time string into standard 12-hour "hh:mm AM/PM" format.
 */
private fun formatDisplayTime(time24: String): String {
    val parts = time24.split(":")
    if (parts.size != 2) return time24
    val hour = parts[0].toIntOrNull() ?: return time24
    val minute = parts[1].toIntOrNull() ?: return time24
    val period = if (hour < 12) "AM" else "PM"
    val hour12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format("%02d:%02d %s", hour12, minute, period)
}

/**
 * Checks if the time range crosses midnight (e.g. 21:00 to 07:00).
 */
private fun isCrossMidnight(start: String, end: String): Boolean {
    val startMin = parseMinutes(start)
    val endMin = parseMinutes(end)
    return endMin <= startMin
}

/**
 * Parses "HH:mm" time string to minutes from start of day.
 */
private fun parseMinutes(time: String): Int {
    val parts = time.split(":")
    if (parts.size != 2) return 0
    val h = parts[0].toIntOrNull() ?: 0
    val m = parts[1].toIntOrNull() ?: 0
    return h * 60 + m
}
