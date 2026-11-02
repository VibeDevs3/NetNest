package com.vibedevs3.netnest.feature.setup

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.text.UiText

@Composable
fun ConnectBoxScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConnectBoxViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.NEARBY_WIFI_DEVICES
    } else {
        Manifest.permission.ACCESS_FINE_LOCATION
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onNearbyPermissionResult(isGranted)
    }

    val onSearchClick: () -> Unit = {
        val isGranted = ContextCompat.checkSelfPermission(
            context,
            permissionToRequest
        ) == PackageManager.PERMISSION_GRANTED
        if (isGranted) {
            viewModel.startDiscovery()
        } else {
            permissionLauncher.launch(permissionToRequest)
        }
    }

    val onGrantPermissionClick: () -> Unit = {
        permissionLauncher.launch(permissionToRequest)
    }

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
        onStartDiscovery = onSearchClick,
        onGrantPermission = onGrantPermissionClick,
        onDismissPermissionRationale = viewModel::dismissPermissionRationale,
        onStartDiscoveryForAnotherBox = viewModel::startDiscoveryForAnotherBox,
        onStopDiscovery = viewModel::stopDiscovery,
        onBackToHardwareGuide = viewModel::backToHardwareGuide,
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
        onStartPasscodeAuth = viewModel::startPasscodeAuth,
        onPasscodeChanged = viewModel::onAdminPasswordChanged,
        onPasscodeConfirmChanged = viewModel::onAdminPasswordConfirmChanged,
        onSubmitCreatePasscode = viewModel::submitCreatePasscode,
        onSubmitEnterPasscode = viewModel::submitEnterPasscode,
        onBackFromPasscode = viewModel::backFromPasscodeSetup,
        onOpenChangePasscode = viewModel::openChangePasscodeDialog,
        onDismissChangePasscode = viewModel::dismissChangePasscodeDialog,
        onCurrentPasswordChanged = viewModel::onCurrentPasswordChanged,
        onNewPasswordChanged = viewModel::onNewPasswordChanged,
        onNewPasswordConfirmChanged = viewModel::onNewPasswordConfirmChanged,
        onSubmitChangePasscode = viewModel::submitChangePasscode,
        modifier = modifier
    )
}

@Composable
fun ConnectBoxContent(
    uiState: ConnectBoxUiState,
    onNavigateBack: () -> Unit,
    onStartDiscovery: () -> Unit,
    onGrantPermission: () -> Unit,
    onDismissPermissionRationale: () -> Unit,
    onStartDiscoveryForAnotherBox: () -> Unit,
    onStopDiscovery: () -> Unit,
    onBackToHardwareGuide: () -> Unit,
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
    onStartPasscodeAuth: () -> Unit = {},
    onPasscodeChanged: (String) -> Unit = {},
    onPasscodeConfirmChanged: (String) -> Unit = {},
    onSubmitCreatePasscode: () -> Unit = {},
    onSubmitEnterPasscode: () -> Unit = {},
    onBackFromPasscode: () -> Unit = {},
    onOpenChangePasscode: () -> Unit = {},
    onDismissChangePasscode: () -> Unit = {},
    onCurrentPasswordChanged: (String) -> Unit = {},
    onNewPasswordChanged: (String) -> Unit = {},
    onNewPasswordConfirmChanged: (String) -> Unit = {},
    onSubmitChangePasscode: () -> Unit = {},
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
            Spacer(modifier = Modifier.height(4.dp))

            // Global Error Banner
            if (uiState.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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

            // Global Success Banner
            if (uiState.successMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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

            // Wizard Step Renderer
            when (uiState.wizardStep) {
                SetupWizardStep.HARDWARE_GUIDE -> {
                    HardwareSetupGuideSection(
                        showPermissionRationale = uiState.showPermissionRationale,
                        onStartDiscovery = onStartDiscovery,
                        onGrantPermission = onGrantPermission,
                        onDismissPermissionRationale = onDismissPermissionRationale
                    )
                }

                SetupWizardStep.RADAR_SCANNING -> {
                    RadarScanningSection(
                        onStopDiscovery = {
                            onStopDiscovery()
                            onBackToHardwareGuide()
                        }
                    )
                }

                SetupWizardStep.CANDIDATES_DISCOVERED -> {
                    DiscoveredCandidatesSection(
                        boxes = uiState.discoveredBoxes,
                        selectedBox = uiState.selectedBox,
                        isSaving = uiState.isSaving,
                        onConnectBox = onConnectToDiscoveredBox,
                        onScanAgain = onStartDiscovery
                    )
                }

                SetupWizardStep.NO_BOX_FOUND -> {
                    NoBoxFoundSection(
                        onScanAgain = onStartDiscovery,
                        onBackToHardwareGuide = onBackToHardwareGuide
                    )
                }

                SetupWizardStep.SECURE_NEW_BOX -> {
                    SecureNewBoxSection(
                        password = uiState.adminPasswordInput,
                        confirmPassword = uiState.adminPasswordConfirmInput,
                        isLoading = uiState.isAdminAuthenticating,
                        errorMessage = uiState.adminAuthError,
                        onPasswordChanged = onPasscodeChanged,
                        onConfirmPasswordChanged = onPasscodeConfirmChanged,
                        onSubmit = onSubmitCreatePasscode,
                        onBack = onBackFromPasscode
                    )
                }

                SetupWizardStep.ENTER_BOX_PASSCODE -> {
                    EnterBoxPasscodeSection(
                        password = uiState.adminPasswordInput,
                        isLoading = uiState.isAdminAuthenticating,
                        errorMessage = uiState.adminAuthError,
                        onPasswordChanged = onPasscodeChanged,
                        onSubmit = onSubmitEnterPasscode,
                        onBack = onBackFromPasscode
                    )
                }

                SetupWizardStep.ACTIVE_CONNECTED -> {
                    if (uiState.configuredBoxUrl != null) {
                        when (uiState.connectionState) {
                            BoxConnectionState.REACHABLE -> {
                                ActiveConnectionSection(
                                    configuredUrl = uiState.configuredBoxUrl,
                                    probeResult = uiState.probeResult,
                                    isAdminAuthenticated = uiState.isAdminAuthenticated,
                                    adminUsername = uiState.adminUsername,
                                    onStartPasscodeAuth = onStartPasscodeAuth,
                                    onOpenChangePasscode = onOpenChangePasscode,
                                    onLogoutAdmin = onLogoutAdmin,
                                    onDisconnect = onDisconnect,
                                    onSwitchBox = onStartDiscoveryForAnotherBox
                                )
                            }
                            BoxConnectionState.UNREACHABLE, BoxConnectionState.CHECKING -> {
                                UnreachableConnectionCard(
                                    configuredUrl = uiState.configuredBoxUrl,
                                    isChecking = uiState.connectionState == BoxConnectionState.CHECKING,
                                    onRetry = onRetryConfiguredBox,
                                    onDisconnect = onDisconnect,
                                    onSwitchBox = onStartDiscoveryForAnotherBox
                                )
                            }
                            BoxConnectionState.NOT_CONFIGURED -> {
                                HardwareSetupGuideSection(
                                    showPermissionRationale = uiState.showPermissionRationale,
                                    onStartDiscovery = onStartDiscovery,
                                    onGrantPermission = onGrantPermission,
                                    onDismissPermissionRationale = onDismissPermissionRationale
                                )
                            }
                        }
                    } else {
                        HardwareSetupGuideSection(
                            showPermissionRationale = uiState.showPermissionRationale,
                            onStartDiscovery = onStartDiscovery,
                            onGrantPermission = onGrantPermission,
                            onDismissPermissionRationale = onDismissPermissionRationale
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

        if (uiState.showChangePasscodeDialog) {
            ChangePasscodeBottomSheet(
                currentPassword = uiState.currentPasswordInput,
                newPassword = uiState.newPasswordInput,
                newPasswordConfirm = uiState.newPasswordConfirmInput,
                isLoading = uiState.isChangingPasscode,
                errorMessage = uiState.changePasscodeError,
                onCurrentPasswordChanged = onCurrentPasswordChanged,
                onNewPasswordChanged = onNewPasswordChanged,
                onNewPasswordConfirmChanged = onNewPasswordConfirmChanged,
                onSubmit = onSubmitChangePasscode,
                onDismiss = onDismissChangePasscode
            )
        }
    }
}

/**
 * 1. Hardware Setup Guide (Firewalla-style onboarding step 1).
 * Displays 3D NetNest Box hero graphic, numbered physical preparation cards, and discovery action.
 */
@Composable
private fun HardwareSetupGuideSection(
    showPermissionRationale: Boolean,
    onStartDiscovery: () -> Unit,
    onGrantPermission: () -> Unit,
    onDismissPermissionRationale: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Graphic Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(vertical = 20.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(140.dp)
            )
        }

        // Header Title & Subtitle
        Text(
            text = stringResource(R.string.connect_box_guide_header_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.connect_box_guide_header_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Numbered Setup Steps
        SetupStepItem(
            stepNumber = 1,
            iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_power,
            title = stringResource(R.string.connect_box_step_power_title),
            description = stringResource(R.string.connect_box_step_power_desc)
        )

        SetupStepItem(
            stepNumber = 2,
            iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_ethernet,
            title = stringResource(R.string.connect_box_step_lan_title),
            description = stringResource(R.string.connect_box_step_lan_desc)
        )

        SetupStepItem(
            stepNumber = 3,
            iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi,
            title = stringResource(R.string.connect_box_step_wifi_title),
            description = stringResource(R.string.connect_box_step_wifi_desc)
        )

        // Nearby Permission Rationale Card (shown if previously dismissed or denied)
        if (showPermissionRationale) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.connect_box_permission_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        text = stringResource(R.string.connect_box_permission_desc),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismissPermissionRationale) {
                            Text(stringResource(R.string.connect_box_permission_denied_hint).take(12))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onGrantPermission,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(stringResource(R.string.connect_box_permission_grant_button))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Primary Action: Search for NetNest Box
        Button(
            onClick = onStartDiscovery,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.connect_box_guide_start_scan),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

/**
 * Individual physical step card with step number, vector icon, title, and description.
 */
@Composable
private fun SetupStepItem(
    stepNumber: Int,
    iconResId: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconResId),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 2. Radar Scanning Step (Firewalla-style animated radar waves).
 * Renders concentric animated wave pulses radiating from the 3D NetNest Box graphic,
 * accompanied by live mDNS discovery ticker and cancel controls.
 */
@Composable
private fun RadarScanningSection(
    onStopDiscovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RadarWaveTransition")

    val pulse1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Pulse1"
    )

    val pulse2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, delayMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Pulse2"
    )

    val pulse3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, delayMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Pulse3"
    )

    val waveColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Concentric Radar Container with Centered Box Graphic
        Box(
            modifier = Modifier
                .size(240.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            // Animated Radar Rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxRadius = size.minDimension / 2f

                listOf(pulse1, pulse2, pulse3).forEach { progress ->
                    val radius = maxRadius * (0.45f + 0.55f * progress)
                    val alpha = ((1f - progress) * 0.45f).coerceIn(0f, 1f)
                    drawCircle(
                        color = waveColor.copy(alpha = alpha),
                        radius = radius,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            // Centered NetNest Box Appliance Graphic
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Live Scanning Text Ticker
        Text(
            text = stringResource(R.string.connect_box_radar_scanning_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.connect_box_radar_scanning_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Subnet Indicator Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(
                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.connect_box_radar_subnet_label),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons: Cancel Scan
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
    }
}

/**
 * 3. Candidates Discovered Step (Firewalla-style candidate pairing card).
 * Renders discovered candidate appliance with verified badge and prominent pair CTA.
 */
@Composable
private fun DiscoveredCandidatesSection(
    boxes: List<DiscoveredBoxUiModel>,
    selectedBox: DiscoveredBoxUiModel?,
    isSaving: Boolean,
    onConnectBox: (DiscoveredBoxUiModel) -> Unit,
    onScanAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.connect_box_auto_found_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        boxes.forEach { box ->
            val isCurrentCandidateSelected = isSaving && selectedBox == box

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = box.serviceName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = stringResource(R.string.connect_box_candidate_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.connect_box_candidate_ready),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Pair CTA Button - confident, full-width, production-grade
                    Button(
                        onClick = { onConnectBox(box) },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isCurrentCandidateSelected) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.connect_box_verifying))
                        } else {
                            Text(
                                text = stringResource(R.string.connect_box_candidate_pair_button),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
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
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.connect_box_scan_again),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

/**
 * 4. No Box Found Step (Firewalla-style troubleshooting checklist).
 * Displays friendly illustration, diagnosis checklist, and fallback action buttons.
 */
@Composable
private fun NoBoxFoundSection(
    onScanAgain: () -> Unit,
    onBackToHardwareGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Image(
            painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_empty_box),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(110.dp)
        )

        Text(
            text = stringResource(R.string.connect_box_auto_empty_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.connect_box_auto_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        // Troubleshooting Checklist Card
        OutlinedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.connect_box_troubleshoot_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TroubleshootItem(text = stringResource(R.string.connect_box_troubleshoot_1))
                TroubleshootItem(text = stringResource(R.string.connect_box_troubleshoot_2))
                TroubleshootItem(text = stringResource(R.string.connect_box_troubleshoot_3))
                TroubleshootItem(text = stringResource(R.string.connect_box_troubleshoot_4))
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Actions
        Button(
            onClick = onScanAgain,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.connect_box_scan_again),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        TextButton(onClick = onBackToHardwareGuide) {
            Text(stringResource(R.string.connect_box_troubleshoot_back_to_guide))
        }
    }
}

@Composable
private fun TroubleshootItem(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 5. Active Connected Section (Firewalla-style paired appliance dashboard).
 * Displays connected appliance image, hardware specs, and local admin authentication controls.
 */
@Composable
private fun ActiveConnectionSection(
    configuredUrl: String,
    probeResult: ConnectionProbeUiModel?,
    isAdminAuthenticated: Boolean,
    adminUsername: String?,
    onStartPasscodeAuth: () -> Unit,
    onOpenChangePasscode: () -> Unit,
    onLogoutAdmin: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchBox: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Showcase Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(vertical = 24.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(130.dp)
                )

                // Status Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.connect_box_connected_badge),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Text(
                    text = stringResource(R.string.connect_box_device_name),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.connect_box_connected_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Celebration & Guidance Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.connect_box_paired_celebration_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.connect_box_paired_celebration_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Hardware & Network Specs Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.connect_box_info_header),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                NetworkSpecRow(
                    label = stringResource(R.string.connect_box_info_connection),
                    value = stringResource(R.string.connect_box_info_connection_value)
                )
                NetworkSpecRow(
                    label = stringResource(R.string.connect_box_info_dns),
                    value = if (probeResult?.isDnsActive != false) {
                        stringResource(R.string.connect_box_info_dns_active)
                    } else {
                        stringResource(R.string.connect_box_info_dns_offline)
                    },
                    valueColor = if (probeResult?.isDnsActive != false) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                NetworkSpecRow(
                    label = stringResource(R.string.connect_box_info_status),
                    value = stringResource(R.string.connect_box_info_status_ready),
                    valueColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        // 3. Local Box Passcode Security Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_auth_status_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAdminAuthenticated) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isAdminAuthenticated) Icons.Default.CheckCircle else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isAdminAuthenticated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = if (isAdminAuthenticated) {
                                stringResource(R.string.connect_box_passcode_protected_title)
                            } else {
                                stringResource(R.string.connect_box_enter_passcode_title)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isAdminAuthenticated) {
                                stringResource(R.string.connect_box_passcode_protected_desc)
                            } else {
                                stringResource(R.string.connect_box_enter_passcode_subtitle)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                if (!isAdminAuthenticated) {
                    Button(
                        onClick = onStartPasscodeAuth,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("open_admin_login_button")
                    ) {
                        Text(stringResource(R.string.connect_box_btn_connect_passcode))
                    }
                }
            }

            // — Change Passcode settings row (authenticated only) —
            // Full-width tappable row following router app patterns (Firewalla, Eero, Circle):
            // leading icon tile, label + sublabel, trailing chevron → opens bottom sheet.
            if (isAdminAuthenticated) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenChangePasscode)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .testTag("change_passcode_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.connect_box_change_passcode_row_title),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.connect_box_change_passcode_row_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. Action Buttons
        OutlinedButton(
            onClick = onSwitchBox,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_switch_button),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        TextButton(
            onClick = onDisconnect,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                text = stringResource(R.string.connect_box_disconnect_button),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

/**
 * Card displayed when configured box is unreachable or currently checking.
 */
@Composable
private fun UnreachableConnectionCard(
    configuredUrl: String,
    isChecking: Boolean,
    onRetry: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchBox: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Graphic with Offline Badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(vertical = 24.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(130.dp)
                )

                // Status Badge (Offline)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.connect_box_status_offline),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }

                Text(
                    text = stringResource(R.string.connect_box_unreachable_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.connect_box_unreachable_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Troubleshooting Guidance Card
        OutlinedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.connect_box_unreachable_guide_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TroubleshootItem(text = stringResource(R.string.connect_box_unreachable_step_1))
                TroubleshootItem(text = stringResource(R.string.connect_box_unreachable_step_2))
                TroubleshootItem(text = stringResource(R.string.connect_box_unreachable_step_3))
            }
        }

        // Actions
        Button(
            onClick = onRetry,
            enabled = !isChecking,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.connect_box_checking))
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.connect_box_retry_button),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        OutlinedButton(
            onClick = onSwitchBox,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_switch_button),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        TextButton(
            onClick = onDisconnect,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                text = stringResource(R.string.connect_box_disconnect_button),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
private fun NetworkSpecRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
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
            color = valueColor
        )
    }
}

/**
 * Parent Passcode Setup Step (Option C First-time Setup Wizard).
 * Allows parent to secure the newly discovered NetNest Box with an 8+ character passcode.
 */
@Composable
internal fun SecureNewBoxSection(
    password: String,
    confirmPassword: String,
    isLoading: Boolean,
    errorMessage: UiText?,
    onPasswordChanged: (String) -> Unit,
    onConfirmPasswordChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Showcase
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(vertical = 24.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(130.dp)
            )
        }

        Text(
            text = stringResource(R.string.connect_box_secure_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.connect_box_secure_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        // Passcode Input Card
        OutlinedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChanged,
                    label = { Text(stringResource(R.string.connect_box_passcode_label)) },
                    placeholder = { Text(stringResource(R.string.connect_box_passcode_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (passwordVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                ),
                                contentDescription = stringResource(
                                    if (passwordVisible) R.string.connect_box_admin_password_hide
                                    else R.string.connect_box_admin_password_show
                                )
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_passcode_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = onConfirmPasswordChanged,
                    label = { Text(stringResource(R.string.connect_box_passcode_confirm_label)) },
                    placeholder = { Text(stringResource(R.string.connect_box_passcode_confirm_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (confirmPasswordVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                ),
                                contentDescription = stringResource(
                                    if (confirmPasswordVisible) R.string.connect_box_admin_password_hide
                                    else R.string.connect_box_admin_password_show
                                )
                            )
                        }
                    },
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_passcode_confirm_input")
                )
            }
        }

        // Inline Error Banner
        if (errorMessage != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("passcode_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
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
                        text = errorMessage.asString(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Primary Action
        Button(
            onClick = onSubmit,
            enabled = !isLoading && password.isNotBlank() && confirmPassword.isNotBlank(),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("secure_and_connect_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.connect_box_verifying))
            } else {
                Text(
                    text = stringResource(R.string.connect_box_btn_secure_and_connect),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(R.string.connect_box_cd_back))
        }
    }
}

/**
 * Parent Passcode Entry Step (Option C Connecting to an Already-Initialized Box, e.g. Second Phone).
 */
@Composable
internal fun EnterBoxPasscodeSection(
    password: String,
    isLoading: Boolean,
    errorMessage: UiText?,
    onPasswordChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Showcase
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(vertical = 24.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(130.dp)
            )
        }

        Text(
            text = stringResource(R.string.connect_box_enter_passcode_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.connect_box_enter_passcode_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        // Passcode Input Card
        OutlinedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChanged,
                    label = { Text(stringResource(R.string.connect_box_passcode_label)) },
                    placeholder = { Text(stringResource(R.string.connect_box_admin_password_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (passwordVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                ),
                                contentDescription = stringResource(
                                    if (passwordVisible) R.string.connect_box_admin_password_hide
                                    else R.string.connect_box_admin_password_show
                                )
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enter_passcode_input")
                )
            }
        }

        // Inline Error Banner
        if (errorMessage != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("passcode_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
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
                        text = errorMessage.asString(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Primary Action
        Button(
            onClick = onSubmit,
            enabled = !isLoading && password.isNotBlank(),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("connect_with_passcode_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.connect_box_verifying))
            } else {
                Text(
                    text = stringResource(R.string.connect_box_btn_connect_passcode),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(R.string.connect_box_cd_back))
        }
    }
}

/**
 * Change Passcode bottom sheet (accessible from Active Connection Card → settings row).
 * Uses ModalBottomSheet for a premium router-app feel — more breathing room than AlertDialog,
 * consistent with modern security-settings patterns (Firewalla, Eero, Circle).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangePasscodeBottomSheet(
    currentPassword: String,
    newPassword: String,
    newPasswordConfirm: String,
    isLoading: Boolean,
    errorMessage: UiText?,
    onCurrentPasswordChanged: (String) -> Unit,
    onNewPasswordChanged: (String) -> Unit,
    onNewPasswordConfirmChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentVisible by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keyboardController = LocalSoftwareKeyboardController.current

    ModalBottomSheet(
        onDismissRequest = {
            if (!isLoading) {
                keyboardController?.hide()
                onDismiss()
            }
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // — Sheet header: icon tile + title + description —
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
                Column {
                    Text(
                        text = stringResource(R.string.connect_box_change_passcode_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.connect_box_change_passcode_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // — Fields —
            OutlinedTextField(
                value = currentPassword,
                onValueChange = onCurrentPasswordChanged,
                label = { Text(stringResource(R.string.connect_box_current_passcode_label)) },
                trailingIcon = {
                    IconButton(onClick = { currentVisible = !currentVisible }) {
                        Icon(
                            painter = painterResource(
                                id = if (currentVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                            ),
                            contentDescription = null
                        )
                    }
                },
                visualTransformation = if (currentVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("change_passcode_current_input")
            )

            OutlinedTextField(
                value = newPassword,
                onValueChange = onNewPasswordChanged,
                label = { Text(stringResource(R.string.connect_box_new_passcode_label)) },
                trailingIcon = {
                    IconButton(onClick = { newVisible = !newVisible }) {
                        Icon(
                            painter = painterResource(
                                id = if (newVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                            ),
                            contentDescription = null
                        )
                    }
                },
                visualTransformation = if (newVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("change_passcode_new_input")
            )

            OutlinedTextField(
                value = newPasswordConfirm,
                onValueChange = onNewPasswordConfirmChanged,
                label = { Text(stringResource(R.string.connect_box_confirm_new_passcode_label)) },
                trailingIcon = {
                    IconButton(onClick = { confirmVisible = !confirmVisible }) {
                        Icon(
                            painter = painterResource(
                                id = if (confirmVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                            ),
                            contentDescription = null
                        )
                    }
                },
                visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("change_passcode_confirm_input")
            )

            // — Error banner —
            if (errorMessage != null) {
                Text(
                    text = errorMessage.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("change_passcode_error_banner")
                )
            }

            // — Submit button (full-width, loading state) —
            Button(
                onClick = onSubmit,
                enabled = !isLoading && currentPassword.isNotBlank() && newPassword.isNotBlank() && newPasswordConfirm.isNotBlank(),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_change_passcode_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.connect_box_btn_update_passcode),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
