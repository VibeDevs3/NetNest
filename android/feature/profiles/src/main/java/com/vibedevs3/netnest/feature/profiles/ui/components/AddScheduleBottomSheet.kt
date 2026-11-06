package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.feature.profiles.R

/**
 * Quick-pick preset template for common child internet curfews.
 */
private data class SchedulePreset(
    val id: String,
    val name: String,
    val emoji: String,
    val startTime: String,
    val endTime: String,
    val days: Set<Int>,
    val timingHint: String,
    val accentColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScheduleBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (name: String, start: String, end: String, days: String) -> Unit,
    isSubmitting: Boolean
) {
    var scheduleName by remember { mutableStateOf("Bedtime") }
    var startTime by remember { mutableStateOf("21:00") }
    var endTime by remember { mutableStateOf("07:00") }
    var selectedDays by remember { mutableStateOf(setOf(0, 1, 2, 3, 4, 5, 6)) }
    var selectedPreset by remember { mutableStateOf<String?>("bedtime") }

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val daysLabels = listOf(
        "Mon" to 0, "Tue" to 1, "Wed" to 2, "Thu" to 3, "Fri" to 4, "Sat" to 5, "Sun" to 6
    )

    val presets = remember {
        listOf(
            SchedulePreset(
                id = "bedtime",
                name = "Bedtime",
                emoji = "🌙",
                startTime = "21:00",
                endTime = "07:00",
                days = setOf(0, 1, 2, 3, 4, 5, 6),
                timingHint = "9:00 PM – 7:00 AM",
                accentColor = Color(0xFF5C6BC0)
            ),
            SchedulePreset(
                id = "study",
                name = "Study Hours",
                emoji = "📚",
                startTime = "16:00",
                endTime = "18:00",
                days = setOf(0, 1, 2, 3, 4),
                timingHint = "4:00 PM – 6:00 PM",
                accentColor = Color(0xFF26A69A)
            ),
            SchedulePreset(
                id = "school",
                name = "School Hours",
                emoji = "🎒",
                startTime = "08:00",
                endTime = "14:30",
                days = setOf(0, 1, 2, 3, 4),
                timingHint = "8:00 AM – 2:30 PM",
                accentColor = Color(0xFFFFA726)
            ),
            SchedulePreset(
                id = "dinner",
                name = "Dinner Time",
                emoji = "🍽️",
                startTime = "19:00",
                endTime = "20:30",
                days = setOf(0, 1, 2, 3, 4, 5, 6),
                timingHint = "7:00 PM – 8:30 PM",
                accentColor = Color(0xFFEF5350)
            ),
            SchedulePreset(
                id = "custom",
                name = "Custom",
                emoji = "⚙️",
                startTime = "22:00",
                endTime = "06:00",
                days = setOf(0, 1, 2, 3, 4, 5, 6),
                timingHint = "Customizable",
                accentColor = Color(0xFF78909C)
            )
        )
    }

    // Interactive Material 3 Time Picker Dialogs
    if (showStartTimePicker) {
        val initialHour = startTime.substringBefore(":").toIntOrNull() ?: 21
        val initialMinute = startTime.substringAfter(":").toIntOrNull() ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )
        TimePickerDialog(
            title = stringResource(R.string.child_profile_schedule_start_time_label),
            onDismiss = { showStartTimePicker = false },
            onConfirm = {
                startTime = String.format("%02d:%02d", timeState.hour, timeState.minute)
                selectedPreset = "custom"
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
            title = stringResource(R.string.child_profile_schedule_end_time_label),
            onDismiss = { showEndTimePicker = false },
            onConfirm = {
                endTime = String.format("%02d:%02d", timeState.hour, timeState.minute)
                selectedPreset = "custom"
                showEndTimePicker = false
            }
        ) {
            TimePicker(state = timeState)
        }
    }

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Header with Title, Subtitle, and Right-Aligned Dismiss Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.child_profile_sheet_add_schedule_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.child_profile_sheet_add_schedule_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.child_profile_sheet_dismiss),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2. Section: Quick Presets Carousel
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionHeader(
                    title = stringResource(R.string.child_profile_sheet_section_schedule_type)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(presets, key = { it.id }) { preset ->
                        val isSelected = selectedPreset == preset.id
                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            label = "presetCardContainer_${preset.id}"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            label = "presetCardText_${preset.id}"
                        )

                        Surface(
                            onClick = {
                                selectedPreset = preset.id
                                if (preset.id != "custom") {
                                    scheduleName = preset.name
                                    startTime = preset.startTime
                                    endTime = preset.endTime
                                    selectedDays = preset.days
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = containerColor,
                            modifier = Modifier.animateContentSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else preset.accentColor.copy(alpha = 0.16f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.emoji,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = textColor
                                    )
                                    Text(
                                        text = preset.timingHint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Section: Schedule Name
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionHeader(
                    title = stringResource(R.string.child_profile_sheet_section_schedule_name)
                )

                OutlinedTextField(
                    value = scheduleName,
                    onValueChange = {
                        scheduleName = it
                        selectedPreset = "custom"
                    },
                    label = { Text(stringResource(R.string.child_profile_schedule_name_label)) },
                    placeholder = { Text("e.g. Bedtime or Homework") },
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
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. Section: Time Window (Interactive Tap-to-Pick Cards)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionHeader(
                    title = stringResource(R.string.child_profile_sheet_section_time_window)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Start Time Card (Downtime starts)
                    Surface(
                        onClick = { showStartTimePicker = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_schedule),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.child_profile_schedule_start_time_label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = formatDisplayTime(startTime),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "($startTime 24h)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    // End Time Card (Internet resumes)
                    Surface(
                        onClick = { showEndTimePicker = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_schedule),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.child_profile_schedule_end_time_label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = formatDisplayTime(endTime),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "($endTime 24h)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }

            // 5. Section: Active Repeating Days
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetSectionHeader(
                    title = stringResource(R.string.child_profile_sheet_section_repeating_days)
                )

                // Quick Day Group Filters (All / Weekdays / Weekends)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isAll = selectedDays.size == 7
                    val isWeekdays = selectedDays == setOf(0, 1, 2, 3, 4)
                    val isWeekends = selectedDays == setOf(5, 6)

                    FilterChip(
                        selected = isAll,
                        onClick = {
                            selectedDays = setOf(0, 1, 2, 3, 4, 5, 6)
                            selectedPreset = "custom"
                        },
                        label = { Text(stringResource(R.string.child_profile_schedule_days_all)) },
                        shape = RoundedCornerShape(16.dp),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = isWeekdays,
                        onClick = {
                            selectedDays = setOf(0, 1, 2, 3, 4)
                            selectedPreset = "custom"
                        },
                        label = { Text(stringResource(R.string.child_profile_schedule_days_weekdays)) },
                        shape = RoundedCornerShape(16.dp),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = isWeekends,
                        onClick = {
                            selectedDays = setOf(5, 6)
                            selectedPreset = "custom"
                        },
                        label = { Text(stringResource(R.string.child_profile_schedule_days_weekends)) },
                        shape = RoundedCornerShape(16.dp),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }

                // Individual 7-Day Pill Buttons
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
                            shape = RoundedCornerShape(14.dp),
                            color = dayBg,
                            modifier = Modifier
                                .size(width = 42.dp, height = 44.dp)
                                .clip(RoundedCornerShape(14.dp))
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
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = dayColor
                                )
                            }
                        }
                    }
                }
            }

            // 6. Summary Preview Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                    Text(
                        text = stringResource(
                            R.string.child_profile_schedule_summary_format,
                            formatDisplayTime(startTime),
                            formatDisplayTime(endTime),
                            formatDaysSummary(selectedDays)
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 7. Save Schedule CTA Button
            Button(
                onClick = {
                    val daysString = selectedDays.sorted().joinToString(",")
                    onConfirm(scheduleName, startTime, endTime, daysString)
                },
                enabled = scheduleName.isNotBlank() && selectedDays.isNotEmpty() && !isSubmitting,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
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
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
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
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dashboard_add_child_cancel))
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}

/**
 * Reusable section header for modal sheets.
 */
@Composable
private fun SheetSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth()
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
 * Summarizes the selected day set into a concise human-readable phrase.
 */
private fun formatDaysSummary(selectedDays: Set<Int>): String {
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    return when {
        selectedDays.size == 7 -> "Every Day"
        selectedDays == setOf(0, 1, 2, 3, 4) -> "Weekdays"
        selectedDays == setOf(5, 6) -> "Weekends"
        else -> selectedDays.sorted().joinToString(", ") { dayNames.getOrElse(it) { "" } }
    }
}
