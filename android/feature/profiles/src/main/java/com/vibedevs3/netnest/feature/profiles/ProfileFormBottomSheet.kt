package com.vibedevs3.netnest.feature.profiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProfileBottomSheet(
    nameInput: String,
    descInput: String,
    selectedPolicyId: Int?,
    availablePolicies: List<PolicyUiOption>,
    isCreating: Boolean,
    onNameChange: (String) -> Unit,
    onDescChange: (String) -> Unit,
    onPolicyChange: (Int?) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hasAttemptedSubmit by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isCreating) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = modifier.testTag("create_profile_bottom_sheet")
    ) {
        ProfileFormContent(
            title = stringResource(R.string.profiles_create_sheet_title),
            subtitle = stringResource(R.string.profiles_create_sheet_subtitle),
            confirmButtonText = stringResource(R.string.profiles_create_dialog_confirm),
            nameInput = nameInput,
            descInput = descInput,
            selectedPolicyId = selectedPolicyId,
            availablePolicies = availablePolicies,
            isSubmitting = isCreating,
            showAgeChips = true,
            hasAttemptedSubmit = hasAttemptedSubmit,
            onNameChange = onNameChange,
            onDescChange = onDescChange,
            onPolicyChange = onPolicyChange,
            onConfirm = {
                hasAttemptedSubmit = true
                if (nameInput.isNotBlank()) {
                    onConfirm()
                }
            },
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileBottomSheet(
    nameInput: String,
    descInput: String,
    selectedPolicyId: Int?,
    availablePolicies: List<PolicyUiOption>,
    isEditing: Boolean,
    onNameChange: (String) -> Unit,
    onDescChange: (String) -> Unit,
    onPolicyChange: (Int?) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hasAttemptedSubmit by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isEditing) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = modifier.testTag("edit_profile_bottom_sheet")
    ) {
        ProfileFormContent(
            title = stringResource(R.string.profiles_edit_sheet_title),
            subtitle = stringResource(R.string.profiles_edit_sheet_subtitle),
            confirmButtonText = stringResource(R.string.profiles_edit_dialog_save),
            nameInput = nameInput,
            descInput = descInput,
            selectedPolicyId = selectedPolicyId,
            availablePolicies = availablePolicies,
            isSubmitting = isEditing,
            showAgeChips = false,
            hasAttemptedSubmit = hasAttemptedSubmit,
            onNameChange = onNameChange,
            onDescChange = onDescChange,
            onPolicyChange = onPolicyChange,
            onConfirm = {
                hasAttemptedSubmit = true
                if (nameInput.isNotBlank()) {
                    onConfirm()
                }
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun ProfileFormContent(
    title: String,
    subtitle: String,
    confirmButtonText: String,
    nameInput: String,
    descInput: String,
    selectedPolicyId: Int?,
    availablePolicies: List<PolicyUiOption>,
    isSubmitting: Boolean,
    showAgeChips: Boolean,
    hasAttemptedSubmit: Boolean,
    onNameChange: (String) -> Unit,
    onDescChange: (String) -> Unit,
    onPolicyChange: (Int?) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isNameError = hasAttemptedSubmit && nameInput.isBlank()
    val initialLetter = nameInput.trim().take(1).uppercase().ifBlank { "" }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Fixed Header (Pattern 1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.profiles_create_dialog_cancel),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), thickness = 0.5.dp)

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dynamic Avatar Preview
            val avatarKey = KidAvatarHelper.parseAvatarKey(descInput)
            val kidAvatar = avatarKey?.let { KidAvatarHelper.getAvatarByKey(it) }
            if (kidAvatar != null) {
                Image(
                    painter = painterResource(kidAvatar.drawableResId),
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (initialLetter.isNotBlank()) {
                        Text(
                            text = initialLetter,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Name TextField
        OutlinedTextField(
            value = nameInput,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.profiles_create_dialog_name_label)) },
            singleLine = true,
            isError = isNameError,
            supportingText = if (isNameError) {
                { Text(stringResource(R.string.profiles_name_error_required)) }
            } else null,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            enabled = !isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_form_name_input")
        )

        // Age Group Chips (Quick suggestion)
        if (showAgeChips) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.profiles_age_group_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val toddlerText = stringResource(R.string.profiles_age_group_toddler)
                    val kidsText = stringResource(R.string.profiles_age_group_kids)
                    val teensText = stringResource(R.string.profiles_age_group_teens)

                    AgeChip(
                        label = toddlerText,
                        isSelected = descInput.contains(toddlerText),
                        onClick = { onDescChange(toddlerText) }
                    )
                    AgeChip(
                        label = kidsText,
                        isSelected = descInput.contains(kidsText),
                        onClick = { onDescChange(kidsText) }
                    )
                    AgeChip(
                        label = teensText,
                        isSelected = descInput.contains(teensText),
                        onClick = { onDescChange(teensText) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Description / Notes TextField
        OutlinedTextField(
            value = descInput,
            onValueChange = onDescChange,
            label = { Text(stringResource(R.string.profiles_create_dialog_desc_label)) },
            placeholder = { Text(stringResource(R.string.profiles_notes_placeholder)) },
            singleLine = false,
            maxLines = 3,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            enabled = !isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_form_desc_input")
        )

        // Policy Selection Section
        if (availablePolicies.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.profiles_select_policy_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPolicyId == null,
                        onClick = { onPolicyChange(null) },
                        label = {
                            Text(
                                text = stringResource(R.string.profiles_policy_none),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("policy_chip_none")
                    )

                    availablePolicies.forEach { policy ->
                        FilterChip(
                            selected = selectedPolicyId == policy.id,
                            onClick = { onPolicyChange(policy.id) },
                            label = {
                                Text(
                                    text = policy.name,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("policy_chip_${policy.id}")
                        )
                    }
                }
            }
        }

        }

        // Sticky Footer / CTA (Pattern 1)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), thickness = 0.5.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onConfirm,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_form_confirm_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = confirmButtonText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("profile_form_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.profiles_create_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun AgeChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        shape = RoundedCornerShape(8.dp)
    )
}
