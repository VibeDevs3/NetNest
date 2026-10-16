package com.vibedevs3.netnest.feature.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar

@Composable
fun ConnectBoxScreen(
    onNavigateBack: () -> Unit,
    onNavigateToManualConnect: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConnectBoxViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ConnectBoxEvent.ConnectionSaved -> onNavigateBack()
                is ConnectBoxEvent.ShowMessage -> { /* handled inline in state */ }
            }
        }
    }

    ConnectBoxContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToManualConnect = onNavigateToManualConnect,
        onStartDiscovery = viewModel::startDiscovery,
        onStartDiscoveryForAnotherBox = viewModel::startDiscoveryForAnotherBox,
        onStopDiscovery = viewModel::stopDiscovery,
        onRetryConfiguredBox = viewModel::retryConfiguredBoxConnection,
        onConnectToDiscoveredBox = viewModel::connectToDiscoveredBox,
        onDisconnect = viewModel::disconnectBox,
        onOpenAdminAuth = viewModel::openAdminAuthSheet,
        onDismissAdminAuth = viewModel::dismissAdminAuthSheet,
        onAdminPasswordChanged = viewModel::onAdminPasswordChanged,
        onAdminPasswordConfirmChanged = viewModel::onAdminPasswordConfirmChanged,
        onToggleAdminAuthMode = viewModel::toggleAdminAuthMode,
        onSubmitAdminAuth = viewModel::submitAdminAuth,
        onLogoutAdmin = viewModel::logoutAdmin,
        modifier = modifier
    )
}

@Composable
fun ConnectBoxContent(
    uiState: ConnectBoxUiState,
    onNavigateBack: () -> Unit,
    onNavigateToManualConnect: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStartDiscoveryForAnotherBox: () -> Unit,
    onStopDiscovery: () -> Unit,
    onRetryConfiguredBox: () -> Unit,
    onConnectToDiscoveredBox: (DiscoveredBoxUiModel) -> Unit,
    onDisconnect: () -> Unit,
    onOpenAdminAuth: (AdminAuthMode) -> Unit,
    onDismissAdminAuth: () -> Unit,
    onAdminPasswordChanged: (String) -> Unit,
    onAdminPasswordConfirmChanged: (String) -> Unit,
    onToggleAdminAuthMode: () -> Unit,
    onSubmitAdminAuth: () -> Unit,
    onLogoutAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            NetNestSecondaryTopAppBar(
                title = stringResource(R.string.connect_box_title),
                onNavigateBack = onNavigateBack
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 1. Configured Box Section (if configured)
            if (uiState.configuredBoxUrl != null) {
                when (uiState.connectionState) {
                    BoxConnectionState.REACHABLE -> {
                        ActiveConnectionCard(
                            configuredUrl = uiState.configuredBoxUrl,
                            probeResult = uiState.probeResult,
                            isAdminAuthenticated = uiState.isAdminAuthenticated,
                            adminUsername = uiState.adminUsername,
                            onOpenAdminAuth = onOpenAdminAuth,
                            onLogoutAdmin = onLogoutAdmin,
                            onDisconnect = onDisconnect,
                            onSwitchBox = onStartDiscoveryForAnotherBox
                        )
                    }
                    BoxConnectionState.UNREACHABLE -> {
                        UnreachableConnectionCard(
                            configuredUrl = uiState.configuredBoxUrl,
                            isChecking = false,
                            onRetry = onRetryConfiguredBox,
                            onDisconnect = onDisconnect,
                            onSwitchBox = onStartDiscoveryForAnotherBox
                        )
                    }
                    BoxConnectionState.CHECKING -> {
                        UnreachableConnectionCard(
                            configuredUrl = uiState.configuredBoxUrl,
                            isChecking = true,
                            onRetry = onRetryConfiguredBox,
                            onDisconnect = onDisconnect,
                            onSwitchBox = onStartDiscoveryForAnotherBox
                        )
                    }
                    BoxConnectionState.NOT_CONFIGURED -> { /* Handled below */ }
                }
            }

            // 2. Feedback Banners (Error or Success)
            if (uiState.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.errorMessage.asString(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (uiState.successMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.successMessage.asString(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // 3. Dynamic Discovery Flow (Only show if not configured, or if discovery actively initiated)
            val shouldShowDiscovery = uiState.configuredBoxUrl == null ||
                uiState.isScanning ||
                uiState.discoveredBoxes.isNotEmpty() ||
                (uiState.hasScanned && uiState.discoveryStatus != BoxDiscoveryStatus.CANCELLED)

            if (shouldShowDiscovery) {
                when {
                    uiState.isScanning -> {
                        // Scanning State
                        DiscoveryScanningSection(
                            onStopDiscovery = onStopDiscovery,
                            onNavigateToManualConnect = onNavigateToManualConnect
                        )
                    }

                    uiState.discoveredBoxes.isNotEmpty() -> {
                        // Candidates Found State
                        DiscoveredCandidatesSection(
                            boxes = uiState.discoveredBoxes,
                            selectedBox = uiState.selectedBox,
                            isSaving = uiState.isSaving,
                            onConnectBox = onConnectToDiscoveredBox,
                            onScanAgain = onStartDiscoveryForAnotherBox,
                            onNavigateToManualConnect = onNavigateToManualConnect
                        )
                    }

                    uiState.hasScanned && uiState.discoveredBoxes.isEmpty() -> {
                        // Empty Discovery State (No box found)
                        DiscoveryEmptySection(
                            onScanAgain = onStartDiscoveryForAnotherBox,
                            onNavigateToManualConnect = onNavigateToManualConnect
                        )
                    }

                    uiState.configuredBoxUrl == null -> {
                        // Initial First-Run State when no box is configured
                        DiscoveryHeroSection(
                            onStartDiscovery = onStartDiscovery,
                            onNavigateToManualConnect = onNavigateToManualConnect
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        if (uiState.showAdminAuthSheet) {
            AdminAuthBottomSheet(
                uiState = uiState,
                onDismiss = onDismissAdminAuth,
                onPasswordChanged = onAdminPasswordChanged,
                onPasswordConfirmChanged = onAdminPasswordConfirmChanged,
                onToggleAuthMode = onToggleAdminAuthMode,
                onSubmit = onSubmitAdminAuth
            )
        }
    }
}

@Composable
private fun DiscoveryHeroSection(
    onStartDiscovery: () -> Unit,
    onNavigateToManualConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Image(
            painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_connect_box_hero),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(180.dp)
        )

        Text(
            text = stringResource(R.string.connect_box_hero_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.connect_box_hero_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onStartDiscovery,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_start_scan_button),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        OutlinedButton(
            onClick = onNavigateToManualConnect,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_action_manual),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
private fun DiscoveryScanningSection(
    onStopDiscovery: () -> Unit,
    onNavigateToManualConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(56.dp),
            strokeWidth = 4.dp,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = stringResource(R.string.connect_box_auto_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.connect_box_auto_scanning),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onStopDiscovery,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_cancel_scan),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        TextButton(onClick = onNavigateToManualConnect) {
            Text(stringResource(R.string.connect_box_action_manual))
        }
    }
}

@Composable
private fun DiscoveredCandidatesSection(
    boxes: List<DiscoveredBoxUiModel>,
    selectedBox: DiscoveredBoxUiModel?,
    isSaving: Boolean,
    onConnectBox: (DiscoveredBoxUiModel) -> Unit,
    onScanAgain: () -> Unit,
    onNavigateToManualConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.connect_box_auto_found_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        boxes.forEach { box ->
            val isCurrentCandidateSelected = isSaving && selectedBox == box

            OutlinedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.connect_box_discovered_item_title, box.serviceName),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.connect_box_discovered_item_subtitle,
                                box.hostAddress,
                                box.port
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { onConnectBox(box) },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        if (isCurrentCandidateSelected) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.connect_box_verifying))
                        } else {
                            Text(stringResource(R.string.connect_box_connect_this_box))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onScanAgain,
            enabled = !isSaving,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_scan_again),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        TextButton(
            onClick = onNavigateToManualConnect,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(R.string.connect_box_action_manual))
        }
    }
}

@Composable
private fun DiscoveryEmptySection(
    onScanAgain: () -> Unit,
    onNavigateToManualConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NetNestEmptyState(
            illustrationResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_box,
            title = stringResource(R.string.connect_box_auto_empty_title),
            subtitle = stringResource(R.string.connect_box_auto_empty_desc),
            action = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScanAgain,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.connect_box_scan_again),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToManualConnect,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.connect_box_action_manual),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ActiveConnectionCard(
    configuredUrl: String,
    probeResult: ConnectionProbeUiModel?,
    isAdminAuthenticated: Boolean,
    adminUsername: String?,
    onOpenAdminAuth: (AdminAuthMode) -> Unit,
    onLogoutAdmin: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchBox: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.connect_box_connected_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            val displayHost = configuredUrl
                .removePrefix("http://").removePrefix("https://").trimEnd('/')
            Text(
                text = stringResource(R.string.connect_box_connected_desc, displayHost),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            if (probeResult != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(stringResource(R.string.connect_box_chip_api, probeResult.apiStatus))
                        }
                    )
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(stringResource(R.string.connect_box_chip_dns, probeResult.dnsEngineStatus))
                        }
                    )
                }
            }

            // Box Admin Authentication Status
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isAdminAuthenticated) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (isAdminAuthenticated) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_auth_status_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = if (isAdminAuthenticated) Icons.Default.CheckCircle else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isAdminAuthenticated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isAdminAuthenticated) {
                                    stringResource(R.string.connect_box_admin_status_authenticated, adminUsername ?: "admin")
                                } else {
                                    stringResource(R.string.connect_box_admin_status_required)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            if (!isAdminAuthenticated) {
                                Text(
                                    text = stringResource(R.string.connect_box_admin_status_required_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (isAdminAuthenticated) {
                        TextButton(
                            onClick = onLogoutAdmin,
                            modifier = Modifier.testTag("admin_logout_button")
                        ) {
                            Text(stringResource(R.string.connect_box_admin_action_logout))
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { onOpenAdminAuth(AdminAuthMode.LOGIN) },
                            modifier = Modifier.testTag("open_admin_login_button")
                        ) {
                            Text(stringResource(R.string.connect_box_admin_action_login))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onSwitchBox) {
                    Text(stringResource(R.string.connect_box_switch_button))
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = onDisconnect) {
                    Text(stringResource(R.string.connect_box_disconnect_button))
                }
            }
        }
    }
}

@Composable
private fun UnreachableConnectionCard(
    configuredUrl: String,
    isChecking: Boolean,
    onRetry: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchBox: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.connect_box_unreachable_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            val displayHost = configuredUrl
                .removePrefix("http://").removePrefix("https://").trimEnd('/')
            Text(
                text = stringResource(R.string.connect_box_unreachable_desc, displayHost),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRetry,
                    enabled = !isChecking,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.connect_box_checking))
                    } else {
                        Text(stringResource(R.string.connect_box_retry_button))
                    }
                }

                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.connect_box_disconnect_button))
                }
            }

            TextButton(
                onClick = onSwitchBox,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(stringResource(R.string.connect_box_switch_button))
            }
        }
    }
}
