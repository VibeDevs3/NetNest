package com.vibedevs3.netnest.feature.dashboard.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.AsyncImage
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarPickerContent
import com.vibedevs3.netnest.feature.dashboard.R
import com.vibedevs3.netnest.feature.dashboard.model.AssignableDeviceUiModel

enum class ChildAgeStage(
    val titleResId: Int,
    val rangeResId: Int,
    val descResId: Int,
    val identifier: String
) {
    TODDLER(
        titleResId = R.string.dashboard_add_child_age_toddler,
        rangeResId = R.string.dashboard_add_child_age_toddler_range,
        descResId = R.string.dashboard_add_child_age_toddler_desc,
        identifier = "Toddler (0-5)"
    ),
    KID(
        titleResId = R.string.dashboard_add_child_age_kid,
        rangeResId = R.string.dashboard_add_child_age_kid_range,
        descResId = R.string.dashboard_add_child_age_kid_desc,
        identifier = "Kid (6-12)"
    ),
    TEEN(
        titleResId = R.string.dashboard_add_child_age_teen,
        rangeResId = R.string.dashboard_add_child_age_teen_range,
        descResId = R.string.dashboard_add_child_age_teen_desc,
        identifier = "Teen (13-17)"
    )
}

/**
 * Sub-views within the Add Child Profile full-screen dialog container.
 * Smoothly transitions sub-flows (avatar picker, device assignment) in-place without nesting dialogs or sheets.
 */
private enum class AddChildSubView {
    FORM,
    AVATAR_PICKER,
    ASSIGN_DEVICES
}

/**
 * Material 3 Full-Screen Dialog for Add Child Profile.
 *
 * Implements Full-Screen Dialog pattern per Material Design and Apple HIG guidelines:
 * 1. Task Focus & Mental Clarity: Takes over the entire display for complex, multi-decision workflows
 *    (age stages, rules, 145 kids avatars, device filtering & assignment).
 * 2. Zero Sheet Conflicts: Eliminates bottom sheet drag gestures, scrim stacking, and nested sheet anti-patterns.
 * 3. In-Place Sub-View Navigation: Seamlessly transitions between FORM, AVATAR_PICKER, and ASSIGN_DEVICES
 *    using animated horizontal slides while preserving all user-entered state.
 * 4. Native Back Handling: Intercepts system back gestures/buttons to step back to FORM from sub-views,
 *    and dismisses the dialog when already on the main form.
 */
@Composable
fun AddChildProfileDialog(
    assignableDevices: List<AssignableDeviceUiModel>,
    isSubmitting: Boolean,
    onToggleDevice: (Int) -> Unit,
    onSelectAllUnassigned: () -> Unit,
    onClearAllDevices: () -> Unit,
    onSubmit: (name: String, ageStage: String, selectedDeviceIds: List<Int>, avatarKey: String?) -> Unit,
    onDismiss: () -> Unit,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var currentSubView by remember { mutableStateOf(AddChildSubView.FORM) }
    var nameInput by remember { mutableStateOf("") }
    var selectedAgeStage by remember { mutableStateOf(ChildAgeStage.KID) }
    var selectedAvatarKey by remember { mutableStateOf("avatar:1") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var hasAttemptedSubmit by remember { mutableStateOf(false) }

    val isNameError = hasAttemptedSubmit && nameInput.trim().isBlank()

    // Native back handling: Pressing Back inside Avatar Picker or Assign Devices returns to FORM
    BackHandler(enabled = currentSubView != AddChildSubView.FORM) {
        currentSubView = AddChildSubView.FORM
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUri = uri
        }
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        // Attach smooth slide-up and slide-down window animations to dialog window
        val view = LocalView.current
        SideEffect {
            var parent = view.parent
            while (parent != null && parent !is DialogWindowProvider) {
                parent = parent.parent
            }
            (parent as? DialogWindowProvider)?.window?.setWindowAnimations(R.style.DialogAnimation_SlideUp)
        }

        Surface(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            AnimatedContent(
                targetState = currentSubView,
                transitionSpec = {
                    if (targetState == AddChildSubView.FORM) {
                        (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                    } else {
                        (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                    }
                },
                label = "AddChildDialogSubViewTransition",
                modifier = Modifier.fillMaxSize()
            ) { subView ->
                when (subView) {
                    AddChildSubView.FORM -> {
                        AddChildFormContent(
                            nameInput = nameInput,
                            onNameChange = { nameInput = it },
                            isNameError = isNameError,
                            selectedAgeStage = selectedAgeStage,
                            onSelectAgeStage = { selectedAgeStage = it },
                            selectedAvatarKey = selectedAvatarKey,
                            selectedPhotoUri = selectedPhotoUri,
                            onSelectFeaturedAvatar = { key ->
                                selectedAvatarKey = key
                                selectedPhotoUri = null
                            },
                            onBrowseAllAvatars = { currentSubView = AddChildSubView.AVATAR_PICKER },
                            onUploadPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = { selectedPhotoUri = null },
                            assignableDevices = assignableDevices,
                            onOpenAssignDevices = { currentSubView = AddChildSubView.ASSIGN_DEVICES },
                            onToggleDevice = onToggleDevice,
                            isSubmitting = isSubmitting,
                            errorMessage = errorMessage,
                            onSubmit = {
                                hasAttemptedSubmit = true
                                if (nameInput.trim().isNotBlank()) {
                                    val finalAvatarKey = if (selectedPhotoUri != null) {
                                        "uri:${selectedPhotoUri}"
                                    } else {
                                        selectedAvatarKey
                                    }
                                    val selectedDeviceIds = assignableDevices.filter { it.isSelected }.map { it.id }
                                    onSubmit(
                                        nameInput.trim(),
                                        selectedAgeStage.identifier,
                                        selectedDeviceIds,
                                        finalAvatarKey
                                    )
                                }
                            },
                            onDismiss = onDismiss,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    AddChildSubView.AVATAR_PICKER -> {
                        KidAvatarPickerContent(
                            selectedAvatarKey = selectedAvatarKey,
                            onAvatarSelected = { key ->
                                selectedAvatarKey = key
                                selectedPhotoUri = null
                                currentSubView = AddChildSubView.FORM
                            },
                            onBack = { currentSubView = AddChildSubView.FORM },
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                        )
                    }

                    AddChildSubView.ASSIGN_DEVICES -> {
                        AssignDevicesContent(
                            devices = assignableDevices,
                            onToggleDevice = onToggleDevice,
                            onSelectAllUnassigned = onSelectAllUnassigned,
                            onClearAll = onClearAllDevices,
                            onConfirm = { currentSubView = AddChildSubView.FORM },
                            onBack = { currentSubView = AddChildSubView.FORM },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Backward-compatible alias forwarding to [AddChildProfileDialog].
 */
@Deprecated(
    message = "Use AddChildProfileDialog instead",
    replaceWith = ReplaceWith(
        "AddChildProfileDialog(assignableDevices, isSubmitting, onToggleDevice, onSelectAllUnassigned, onClearAllDevices, onSubmit, onDismiss, errorMessage, modifier)"
    )
)
@Composable
fun AddChildProfileBottomSheet(
    assignableDevices: List<AssignableDeviceUiModel>,
    isSubmitting: Boolean,
    onToggleDevice: (Int) -> Unit,
    onSelectAllUnassigned: () -> Unit,
    onClearAllDevices: () -> Unit,
    onSubmit: (name: String, ageStage: String, selectedDeviceIds: List<Int>, avatarKey: String?) -> Unit,
    onDismiss: () -> Unit,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    AddChildProfileDialog(
        assignableDevices = assignableDevices,
        isSubmitting = isSubmitting,
        onToggleDevice = onToggleDevice,
        onSelectAllUnassigned = onSelectAllUnassigned,
        onClearAllDevices = onClearAllDevices,
        onSubmit = onSubmit,
        onDismiss = onDismiss,
        errorMessage = errorMessage,
        modifier = modifier
    )
}

/**
 * Main form content for Add Child Profile.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddChildFormContent(
    nameInput: String,
    onNameChange: (String) -> Unit,
    isNameError: Boolean,
    selectedAgeStage: ChildAgeStage,
    onSelectAgeStage: (ChildAgeStage) -> Unit,
    selectedAvatarKey: String,
    selectedPhotoUri: Uri?,
    onSelectFeaturedAvatar: (String) -> Unit,
    onBrowseAllAvatars: () -> Unit,
    onUploadPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    assignableDevices: List<AssignableDeviceUiModel>,
    onOpenAssignDevices: () -> Unit,
    onToggleDevice: (Int) -> Unit,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    val selectedCount = remember(assignableDevices) {
        assignableDevices.count { it.isSelected }
    }
    val selectedDevices = remember(assignableDevices) {
        assignableDevices.filter { it.isSelected }
    }

    val currentAvatar = remember(selectedAvatarKey) {
        KidAvatarHelper.getAvatarByKey(selectedAvatarKey) ?: KidAvatarHelper.ALL_AVATARS[0]
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // 1. FIXED TOP APP BAR (Standard M3 Full-Screen Dialog Header)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_add_child_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(36.dp)
            ) {
                IconButton(
                    onClick = { if (!isSubmitting) onDismiss() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.dashboard_add_child_cancel),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
        )

        // 2. SCROLLABLE MIDDLE CONTENT (Fills remaining height)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section 1: Kids Avatar & Photo Upload
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_add_child_profile_picture_title),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Large Hero Avatar Preview with subtle edit badge
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clickable { onUploadPhoto() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(
                                    width = 3.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedPhotoUri != null) {
                                AsyncImage(
                                    model = selectedPhotoUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Image(
                                    painter = painterResource(currentAvatar.drawableResId),
                                    contentDescription = "Selected Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }

                        // Camera/Edit badge on the hero avatar bottom-right
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_camera),
                                    contentDescription = "Change photo",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Horizontal Carousel of Featured Kid Avatars + Plus Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KidAvatarHelper.FEATURED_AVATARS.forEach { avatar ->
                            val isSelected = selectedPhotoUri == null && selectedAvatarKey == avatar.key

                            Box(
                                modifier = Modifier.size(54.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 2.5.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = CircleShape
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            onSelectFeaturedAvatar(avatar.key)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(avatar.drawableResId),
                                        contentDescription = "Avatar ${avatar.id}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.BottomEnd)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Plus icon button at the end to browse all 145 avatars
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable(onClick = onBrowseAllAvatars)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(
                                            R.string.dashboard_add_child_browse_avatars,
                                            KidAvatarHelper.ALL_AVATARS.size
                                        ),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Redesigned Single Full-Width Action: Upload Custom Photo
                    if (selectedPhotoUri != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = selectedPhotoUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.dashboard_add_child_photo_selected),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                TextButton(onClick = onUploadPhoto) {
                                    Text(
                                        text = stringResource(R.string.dashboard_add_child_change_photo),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = onRemovePhoto,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.dashboard_add_child_remove_photo),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onUploadPhoto,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_camera),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.dashboard_add_child_upload_photo),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            // Section 2: Child Name Input Section
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_add_child_name_label),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = onNameChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.dashboard_add_child_name_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        isError = isNameError,
                        supportingText = if (isNameError) {
                            {
                                Text(
                                    text = stringResource(R.string.dashboard_add_child_name_error_required),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else null,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Section 3: Age Stage Selector Section
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_add_child_age_stage_title),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.dashboard_add_child_age_stage_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChildAgeStage.entries.forEach { stage ->
                            val isSelected = selectedAgeStage == stage
                            val bgAnim by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                label = "stageBg"
                            )
                            val textAnim by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                label = "stageText"
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bgAnim,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectAgeStage(stage) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(stage.titleResId),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = textAnim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(stage.rangeResId),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = textAnim.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "• " + stringResource(selectedAgeStage.descResId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Section 4: Assign Devices Card (Redesigned with Rich Previews)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Header Row: Icon + Title + Count Badge + Action CTA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.dashboard_assign_devices_summary_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (selectedCount > 0) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "$selectedCount",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (selectedCount > 0) {
                                    stringResource(R.string.dashboard_assign_devices_summary_subtitle_selected, selectedCount)
                                } else {
                                    stringResource(R.string.dashboard_assign_devices_summary_subtitle_none)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = onOpenAssignDevices,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedCount > 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                                contentColor = if (selectedCount > 0) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(
                                text = if (selectedCount > 0) {
                                    stringResource(R.string.dashboard_assign_devices_summary_cta_change)
                                } else {
                                    stringResource(R.string.dashboard_assign_devices_summary_cta_select)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    // Body: Educational note when 0 devices, or rich device list when > 0
                    if (selectedDevices.isEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAssignDevices() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (assignableDevices.isNotEmpty()) {
                                        stringResource(R.string.dashboard_assign_devices_tap_to_select, assignableDevices.size)
                                    } else {
                                        stringResource(R.string.dashboard_assign_devices_summary_desc)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            selectedDevices.forEach { device ->
                                val deviceIconRes = when (device.category.lowercase()) {
                                    "phone", "mobile", "smartphone" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone
                                    "pc", "laptop", "desktop", "computer" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_pc
                                    "tv", "smart_tv", "television" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_tv
                                    "router", "gateway" -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_router
                                    else -> com.vibedevs3.netnest.core.ui.R.drawable.ic_device_generic
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    painter = painterResource(deviceIconRes),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = device.ipAddress,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        IconButton(
                                            onClick = { onToggleDevice(device.id) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            TextButton(
                                onClick = onOpenAssignDevices,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_assign_devices_summary_add_more),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Section 5: Error Banner
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // 3. STICKY BOTTOM CTA CONTAINER
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier.padding(top = 4.dp)
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onSubmit,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.dashboard_add_child_create_cta),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
