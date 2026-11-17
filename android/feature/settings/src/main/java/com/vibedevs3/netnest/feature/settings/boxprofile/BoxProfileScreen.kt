package com.vibedevs3.netnest.feature.settings.boxprofile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestBoxOfflineState
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.feature.settings.R


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoxProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: BoxProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToRouterGuide: () -> Unit,
    onNavigateToConnectBox: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()

    // Handle session termination navigation
    LaunchedEffect(uiState.sessionTerminated) {
        if (uiState.sessionTerminated) {
            onNavigateToConnectBox()
        }
    }

    // Handle user/error feedback messages
    val userMessage = uiState.userMessage
    LaunchedEffect(userMessage) {
        if (userMessage != null) {
            snackbarHostState.showSnackbar(userMessage)
            viewModel.clearUserMessage()
        }
    }

    val errorMessage = uiState.errorMessage
    LaunchedEffect(errorMessage, uiState.isBoxReachable, uiState.isChangePasscodeDialogOpen) {
        if (errorMessage != null &&
            !uiState.isChangePasscodeDialogOpen &&
            uiState.isBoxReachable
        ) {
            snackbarHostState.showSnackbar(errorMessage)
            viewModel.clearErrorMessage()
        }
    }

    Scaffold(
        topBar = {
            NetNestSecondaryTopAppBar(
                title = uiState.boxName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.box_profile_title),
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.loadBoxProfile(isPullToRefresh = true) },
            contentAlignment = Alignment.TopCenter,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = uiState.isRefreshing,
                    containerColor = MaterialTheme.colorScheme.primary,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isBoxConnected && !uiState.isBoxReachable && !uiState.isLoading -> {
                    NetNestBoxOfflineState(
                        onRetry = { viewModel.loadBoxProfile(isPullToRefresh = true) },
                        isRetrying = uiState.isRefreshing,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                !uiState.isBoxConnected && !uiState.isLoading -> {
                    NetNestEmptyState(
                        iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_netnest_box,
                        title = stringResource(R.string.diagnostics_unconnected_title),
                        subtitle = stringResource(R.string.diagnostics_unconnected_desc),
                        action = {
                            Button(
                                onClick = onNavigateToConnectBox,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                shape = PillShape
                            ) {
                                Text(stringResource(R.string.diagnostics_connect_button))
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                uiState.isLoading && uiState.health == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        BoxIdentityHero(
                            uiState = uiState,
                            onCheckRouter = onNavigateToRouterGuide
                        )
                        BoxDetailsGroup(uiState = uiState)
                        BoxToolsGroup(
                            onNavigateToRouterGuide = onNavigateToRouterGuide,
                            onChangePasscode = { viewModel.openChangePasscodeDialog() }
                        )
                        BoxSessionActions(
                            isDisconnecting = uiState.isDisconnecting,
                            onDisconnect = { viewModel.disconnectSession() }
                        )
                        BoxDangerActions(
                            isUnpairing = uiState.isUnpairing,
                            isDisconnecting = uiState.isDisconnecting,
                            isFactoryResetting = uiState.isFactoryResetting,
                            onUnpair = { viewModel.openUnpairDialog() },
                            onFactoryReset = { viewModel.openFactoryResetDialog() }
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }

        if (uiState.isChangePasscodeDialogOpen) {
            ChangePasscodeSheet(
                isChanging = uiState.isChangingPasscode,
                errorMessage = uiState.errorMessage,
                onDismiss = { viewModel.dismissChangePasscodeDialog() },
                onSubmit = { current, new, confirm ->
                    viewModel.changePasscode(
                        current = current,
                        new = new,
                        confirm = confirm,
                        successMessage = "Passcode updated successfully"
                    )
                }
            )
        }

        // Unpair Confirmation Dialog
        if (uiState.isUnpairDialogOpen) {
            UnpairConfirmationDialog(
                isUnpairing = uiState.isUnpairing,
                onDismiss = { viewModel.dismissUnpairDialog() },
                onConfirm = { viewModel.unpairBox() }
            )
        }

        // Factory Reset Confirmation Dialog
        if (uiState.isFactoryResetDialogOpen) {
            FactoryResetConfirmationDialog(
                isFactoryResetting = uiState.isFactoryResetting,
                onDismiss = { viewModel.dismissFactoryResetDialog() },
                onConfirm = { viewModel.factoryResetBox() }
            )
        }
    }
}

private val PillShape = RoundedCornerShape(percent = 50)
private val CardShape = RoundedCornerShape(24.dp)

@Composable
private fun SectionLabel(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = color,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun BoxIdentityHero(
    uiState: BoxProfileUiState,
    onCheckRouter: () -> Unit
) {
    val model = uiState.boxName?.takeIf { it.isNotBlank() }
        ?: uiState.boxModel?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.box_profile_model_value)
    val healthy = uiState.health?.isHealthy != false && uiState.health != null
    val unknown = uiState.health == null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                contentDescription = model,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(width = 160.dp, height = 112.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = model,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    unknown -> stringResource(R.string.box_profile_value_unavailable)
                    healthy -> stringResource(R.string.box_profile_status_online)
                    else -> stringResource(R.string.box_profile_status_needs_attention)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    unknown -> MaterialTheme.colorScheme.onSurfaceVariant
                    healthy -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.error
                },
                textAlign = TextAlign.Center
            )
            if (!unknown && !healthy) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.box_profile_attention_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onCheckRouter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = PillShape
                ) {
                    Text(stringResource(R.string.box_profile_attention_action))
                }
            }
        }
    }
}

@Composable
private fun BoxDetailsGroup(uiState: BoxProfileUiState) {
    val unavailable = stringResource(R.string.box_profile_value_unavailable)
    val rows = buildList {
        add(
            stringResource(R.string.box_profile_firmware_label) to
                (uiState.firmwareVersion?.takeIf { it.isNotBlank() } ?: unavailable)
        )
        add(
            stringResource(R.string.box_profile_ip_label) to
                (uiState.lanIp?.takeIf { it.isNotBlank() } ?: unavailable)
        )
        add(
            stringResource(R.string.box_profile_dns_port_label) to
                stringResource(R.string.box_profile_dns_port_value, uiState.dnsPort ?: 53)
        )
        uiState.health?.latencyMs?.let { latency ->
            val latencyText = when {
                latency < 25 -> stringResource(R.string.box_profile_latency_fast, latency)
                latency <= 60 -> stringResource(R.string.box_profile_latency_normal, latency)
                else -> stringResource(R.string.box_profile_latency_high, latency)
            }
            add(stringResource(R.string.box_profile_latency_label) to latencyText)
        }
        uiState.health?.lastCheckedFormatted?.let { checked ->
            add(stringResource(R.string.box_profile_last_verified_label) to checked)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = stringResource(R.string.box_profile_device_header))
        GroupedValueRows(rows)
    }
}

@Composable
private fun GroupedValueRows(rows: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        rows.forEachIndexed { index, (label, value) ->
            val shape = groupedCornerShape(index = index, totalCount = rows.size)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape),
                shape = shape,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxToolsGroup(
    onNavigateToRouterGuide: () -> Unit,
    onChangePasscode: () -> Unit
) {
    val items = listOf(
        BoxTool(
            icon = Icons.Default.Info,
            title = stringResource(R.string.box_profile_action_router_guide),
            subtitle = stringResource(R.string.box_profile_action_router_guide_desc),
            onClick = onNavigateToRouterGuide
        ),
        BoxTool(
            icon = Icons.Default.Lock,
            title = stringResource(R.string.box_profile_action_change_passcode),
            subtitle = stringResource(R.string.box_profile_action_change_passcode_desc),
            onClick = onChangePasscode
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = stringResource(R.string.box_profile_actions_header))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            items.forEachIndexed { index, item ->
                val shape = groupedCornerShape(index = index, totalCount = items.size)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(shape)
                        .clickable(onClick = item.onClick),
                    shape = shape,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class BoxTool(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit
)

@Composable
private fun BoxSessionActions(
    isDisconnecting: Boolean,
    onDisconnect: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = stringResource(R.string.box_profile_session_header))
        Text(
            text = stringResource(R.string.box_profile_action_disconnect_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        FilledTonalButton(
            onClick = onDisconnect,
            enabled = !isDisconnecting,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = PillShape
        ) {
            if (isDisconnecting) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.box_profile_action_disconnect))
            }
        }
    }
}

@Composable
private fun BoxDangerActions(
    isUnpairing: Boolean,
    isFactoryResetting: Boolean,
    isDisconnecting: Boolean,
    onUnpair: () -> Unit,
    onFactoryReset: () -> Unit
) {
    val busy = isDisconnecting || isUnpairing || isFactoryResetting
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(
            text = stringResource(R.string.box_profile_danger_zone_header),
            color = MaterialTheme.colorScheme.error
        )
        Text(
            text = stringResource(R.string.box_profile_danger_zone_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        FilledTonalButton(
            onClick = onUnpair,
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = PillShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        ) {
            if (isUnpairing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.box_profile_action_unpair))
            }
        }
        OutlinedButton(
            onClick = onFactoryReset,
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = PillShape,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        ) {
            if (isFactoryResetting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.box_profile_action_factory_reset))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangePasscodeSheet(
    isChanging: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (current: String, new: String, confirm: String) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isCurrentPasswordVisible by remember { mutableStateOf(false) }
    var isNewPasswordVisible by remember { mutableStateOf(false) }
    var isConfirmPasswordVisible by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val canSubmit = !isChanging &&
        currentPassword.isNotBlank() &&
        newPassword.isNotBlank() &&
        confirmPassword.isNotBlank()

    NetNestModalBottomSheet(
        onDismissRequest = {
            if (!isChanging) {
                keyboardController?.hide()
                onDismiss()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.box_profile_passcode_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.box_profile_passcode_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = { Text(stringResource(R.string.box_profile_current_passcode_label)) },
                singleLine = true,
                enabled = !isChanging,
                shape = RoundedCornerShape(12.dp),
                visualTransformation = if (isCurrentPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                trailingIcon = {
                    IconButton(onClick = { isCurrentPasswordVisible = !isCurrentPasswordVisible }) {
                        Icon(
                            painter = painterResource(
                                id = if (isCurrentPasswordVisible) {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                } else {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                }
                            ),
                            contentDescription = null
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text(stringResource(R.string.box_profile_new_passcode_label)) },
                singleLine = true,
                enabled = !isChanging,
                shape = RoundedCornerShape(12.dp),
                visualTransformation = if (isNewPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                trailingIcon = {
                    IconButton(onClick = { isNewPasswordVisible = !isNewPasswordVisible }) {
                        Icon(
                            painter = painterResource(
                                id = if (isNewPasswordVisible) {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                } else {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                }
                            ),
                            contentDescription = null
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text(stringResource(R.string.box_profile_confirm_passcode_label)) },
                singleLine = true,
                enabled = !isChanging,
                shape = RoundedCornerShape(12.dp),
                visualTransformation = if (isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canSubmit) onSubmit(currentPassword, newPassword, confirmPassword)
                    }
                ),
                trailingIcon = {
                    IconButton(onClick = { isConfirmPasswordVisible = !isConfirmPasswordVisible }) {
                        Icon(
                            painter = painterResource(
                                id = if (isConfirmPasswordVisible) {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                } else {
                                    com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                }
                            ),
                            contentDescription = null
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = { onSubmit(currentPassword, newPassword, confirmPassword) },
                enabled = canSubmit,
                shape = PillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                if (isChanging) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.box_profile_passcode_submit_button))
                }
            }
        }
    }
}

@Composable
private fun UnpairConfirmationDialog(
    isUnpairing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isUnpairing) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = stringResource(R.string.box_profile_unpair_dialog_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = stringResource(R.string.box_profile_unpair_dialog_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isUnpairing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = PillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                if (isUnpairing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Text(stringResource(R.string.box_profile_unpair_confirm_button))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUnpairing,
                shape = PillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.box_profile_unpair_cancel_button))
            }
        }
    )
}


@Composable
private fun FactoryResetConfirmationDialog(
    isFactoryResetting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isFactoryResetting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = stringResource(R.string.box_profile_factory_reset_dialog_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = stringResource(R.string.box_profile_factory_reset_dialog_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isFactoryResetting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = PillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                if (isFactoryResetting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Text(stringResource(R.string.box_profile_factory_reset_confirm_button))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isFactoryResetting,
                shape = PillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.box_profile_factory_reset_cancel_button))
            }
        }
    )
}
