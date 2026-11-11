package com.vibedevs3.netnest.feature.settings.boxprofile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.AlertDialog
import com.vibedevs3.netnest.core.ui.components.NetNestStatusPill
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.components.NetNestTopBarActionButton
import com.vibedevs3.netnest.feature.settings.R



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: BoxProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    onNavigateToRouterGuide: () -> Unit,
    onNavigateToConnectBox: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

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
    LaunchedEffect(errorMessage) {
        if (errorMessage != null && !uiState.isChangePasscodeDialogOpen) {
            snackbarHostState.showSnackbar(errorMessage)
            viewModel.clearErrorMessage()
        }
    }

    Scaffold(
        topBar = {
            NetNestSecondaryTopAppBar(
                title = stringResource(R.string.box_profile_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState.isBoxConnected) {
                        NetNestTopBarActionButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.box_profile_refresh_button),
                            onClick = { viewModel.loadBoxProfile(isPullToRefresh = false) }
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.loadBoxProfile(isPullToRefresh = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                !uiState.isBoxConnected && !uiState.isLoading -> {
                    NetNestEmptyState(
                        illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_devices,
                        title = stringResource(R.string.diagnostics_unconnected_title),
                        subtitle = stringResource(R.string.diagnostics_unconnected_desc),
                        action = {
                            Button(
                                onClick = onNavigateToConnectBox,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(16.dp)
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
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Hardware & Network Identity Card
                        HardwareIdentityCard(uiState = uiState)

                        // 2. Authoritative Global DNS Filtering Switch Card
                        GlobalFilteringCard(
                            isFilteringEnabled = uiState.isFilteringEnabled,
                            isToggling = uiState.isTogglingFiltering,
                            onToggle = { viewModel.toggleGlobalFiltering(it) }
                        )

                        // 3. Management & Diagnostic Tools Card
                        ManagementToolsCard(
                            onNavigateToDiagnostics = onNavigateToDiagnostics,
                            onNavigateToRouterGuide = onNavigateToRouterGuide,
                            onChangePasscode = { viewModel.openChangePasscodeDialog() }
                        )

                        // 4. Session Card
                        SessionManagementCard(
                            isDisconnecting = uiState.isDisconnecting,
                            onDisconnect = { viewModel.disconnectSession() }
                        )

                        // 5. Danger Zone Card (Separated hardware action)
                        DangerZoneCard(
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

        // Change Passcode Dialog
        if (uiState.isChangePasscodeDialogOpen) {
            ChangePasscodeDialog(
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

@Composable
private fun HardwareIdentityCard(
    uiState: BoxProfileUiState,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.box_profile_device_header),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Health status badge using design system token
                val isHealthy = uiState.health?.isHealthy == true
                NetNestStatusPill(
                    label = if (isHealthy) stringResource(R.string.diagnostics_status_healthy) else stringResource(R.string.diagnostics_status_degraded),
                    level = if (isHealthy) NetNestStatusLevel.ONLINE else NetNestStatusLevel.WARNING
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            DetailRow(
                label = stringResource(R.string.box_profile_name_label),
                value = uiState.boxName?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.box_profile_name_value)
            )

            DetailRow(
                label = stringResource(R.string.box_profile_model_label),
                value = uiState.boxModel?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.box_profile_model_value)
            )

            DetailRow(
                label = stringResource(R.string.box_profile_firmware_label),
                value = uiState.firmwareVersion?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.box_profile_value_unavailable)
            )

            DetailRow(
                label = stringResource(R.string.box_profile_ip_label),
                value = uiState.lanIp?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.box_profile_value_unavailable)
            )

            DetailRow(
                label = stringResource(R.string.box_profile_dns_port_label),
                value = stringResource(
                    R.string.box_profile_dns_port_value,
                    uiState.dnsPort ?: 53
                )
            )

            uiState.health?.latencyMs?.let { latency ->
                val latencyText = when {
                    latency < 25 -> stringResource(R.string.box_profile_latency_fast, latency)
                    latency <= 60 -> stringResource(R.string.box_profile_latency_normal, latency)
                    else -> stringResource(R.string.box_profile_latency_high, latency)
                }
                DetailRow(
                    label = stringResource(R.string.box_profile_latency_label),
                    value = latencyText
                )
            }

            uiState.health?.lastCheckedFormatted?.let { lastChecked ->
                DetailRow(
                    label = stringResource(R.string.box_profile_last_verified_label),
                    value = lastChecked
                )
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun GlobalFilteringCard(
    isFilteringEnabled: Boolean,
    isToggling: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.box_profile_filtering_card_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            if (isFilteringEnabled) R.string.box_profile_filtering_card_desc_active
                            else R.string.box_profile_filtering_card_desc_paused
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isToggling) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Switch(
                        checked = isFilteringEnabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagementToolsCard(
    onNavigateToDiagnostics: () -> Unit,
    onNavigateToRouterGuide: () -> Unit,
    onChangePasscode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.box_profile_actions_header),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            ActionRowItem(
                icon = Icons.Default.Settings,
                title = stringResource(R.string.box_profile_action_diagnostics),
                subtitle = stringResource(R.string.box_profile_action_diagnostics_desc),
                onClick = onNavigateToDiagnostics
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            )

            ActionRowItem(
                icon = Icons.Default.Info,
                title = stringResource(R.string.box_profile_action_router_guide),
                subtitle = stringResource(R.string.box_profile_action_router_guide_desc),
                onClick = onNavigateToRouterGuide
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            )

            ActionRowItem(
                icon = Icons.Default.Lock,
                title = stringResource(R.string.box_profile_action_change_passcode),
                subtitle = stringResource(R.string.box_profile_action_change_passcode_desc),
                onClick = onChangePasscode
            )
        }
    }
}

@Composable
private fun ActionRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SessionManagementCard(
    isDisconnecting: Boolean,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.box_profile_session_header),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Disconnect Session Button
            OutlinedButton(
                onClick = onDisconnect,
                enabled = !isDisconnecting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isDisconnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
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
}

@Composable
private fun DangerZoneCard(
    isUnpairing: Boolean,
    isFactoryResetting: Boolean,
    isDisconnecting: Boolean,
    onUnpair: () -> Unit,
    onFactoryReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.box_profile_danger_zone_header),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error
                )
            }

            Text(
                text = stringResource(R.string.box_profile_danger_zone_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Unpair Box Button (Phone disconnection)
            OutlinedButton(
                onClick = onUnpair,
                enabled = !isDisconnecting && !isUnpairing && !isFactoryResetting,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isUnpairing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.box_profile_action_unpair))
                }
            }

            // Factory Reset Box Button (Hardware Wipe)
            Button(
                onClick = onFactoryReset,
                enabled = !isDisconnecting && !isUnpairing && !isFactoryResetting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isFactoryResetting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.box_profile_action_factory_reset))
                }
            }
        }
    }
}

@Composable
private fun ChangePasscodeDialog(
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

    AlertDialog(
        onDismissRequest = { if (!isChanging) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.box_profile_passcode_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.box_profile_passcode_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text(stringResource(R.string.box_profile_current_passcode_label)) },
                    singleLine = true,
                    enabled = !isChanging,
                    visualTransformation = if (isCurrentPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isCurrentPasswordVisible = !isCurrentPasswordVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (isCurrentPasswordVisible)
                                        com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else
                                        com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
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
                    visualTransformation = if (isNewPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isNewPasswordVisible = !isNewPasswordVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (isNewPasswordVisible)
                                        com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else
                                        com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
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
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(currentPassword, newPassword, confirmPassword) },
                enabled = !isChanging && currentPassword.isNotBlank() && newPassword.isNotBlank() && confirmPassword.isNotBlank(),
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                if (isChanging) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.box_profile_passcode_submit_button))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isChanging,
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.box_profile_passcode_cancel_button))
            }
        }
    )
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
                shape = RoundedCornerShape(50),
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
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.box_profile_unpair_cancel_button))
            }
        }
    )
}


@Composable
private fun SmartDhcpCard(
    isDhcpEnabled: Boolean,
    isToggling: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Smart DHCP Takeover",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isDhcpEnabled)
                            "Active · NetNest Box automatically assigns protected DNS to all devices without needing router configuration."
                        else
                            "ISP Lock Breaker · Enable if your router DNS settings are password-locked by your ISP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isToggling) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Switch(
                        checked = isDhcpEnabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    }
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
                shape = RoundedCornerShape(50),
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
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.box_profile_factory_reset_cancel_button))
            }
        }
    )
}
