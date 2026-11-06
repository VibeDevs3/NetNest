package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.feature.profiles.R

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