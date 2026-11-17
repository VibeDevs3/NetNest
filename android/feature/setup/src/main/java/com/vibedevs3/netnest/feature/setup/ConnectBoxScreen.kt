package com.vibedevs3.netnest.feature.setup

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import com.vibedevs3.netnest.core.ui.components.NetNestAttentionBanner
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.components.NetNestStatusLevel
import com.vibedevs3.netnest.core.ui.theme.NetNestHeroShape
import com.vibedevs3.netnest.core.ui.theme.NetNestPillShape
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
    pairAnother: Boolean = false,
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
        if (isGranted && pairAnother) {
            viewModel.startDiscoveryForAnotherBox()
        } else {
            viewModel.onNearbyPermissionResult(isGranted)
        }
    }

    val startPairAnother: () -> Unit = {
        val isGranted = ContextCompat.checkSelfPermission(
            context,
            permissionToRequest
        ) == PackageManager.PERMISSION_GRANTED
        if (isGranted) {
            viewModel.startDiscoveryForAnotherBox()
        } else {
            permissionLauncher.launch(permissionToRequest)
        }
    }

    LaunchedEffect(pairAnother) {
        if (pairAnother) {
            startPairAnother()
        } else if (uiState.configuredBoxUrl == null) {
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

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ConnectBoxEvent.ConnectionSaved -> onNavigateBack()
                is ConnectBoxEvent.ShowMessage -> {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(event.message.asString(context))
                    }
                }
            }
        }
    }

    ConnectBoxContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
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
        onDismissAdminAuth = viewModel::dismissAdminAuthSheet,
        onAdminPasswordChanged = viewModel::onAdminPasswordChanged,
        onAdminPasswordConfirmChanged = viewModel::onAdminPasswordConfirmChanged,
        onToggleAdminAuthMode = viewModel::toggleAdminAuthMode,
        onSubmitAdminAuth = viewModel::submitAdminAuth,
        onPasscodeChanged = viewModel::onAdminPasswordChanged,
        onPasscodeConfirmChanged = viewModel::onAdminPasswordConfirmChanged,
        onSubmitCreatePasscode = viewModel::submitCreatePasscode,
        onSubmitEnterPasscode = viewModel::submitEnterPasscode,
        onBackFromPasscode = viewModel::backFromPasscodeSetup,
        onDismissChangePasscode = viewModel::dismissChangePasscodeDialog,
        onCurrentPasswordChanged = viewModel::onCurrentPasswordChanged,
        onNewPasswordChanged = viewModel::onNewPasswordChanged,
        onNewPasswordConfirmChanged = viewModel::onNewPasswordConfirmChanged,
        onSubmitChangePasscode = viewModel::submitChangePasscode,
        onSelectHardwareTab = viewModel::setHardwareTab,
        onOpenLiteSetup = viewModel::openLiteWifiSetupModal,
        onDismissLiteSetup = viewModel::dismissLiteWifiSetupModal,
        onScanWifi = viewModel::fetchAvailableWifiNetworks,
        onSelectedWifiSsidChanged = viewModel::onSelectedWifiSsidChanged,
        onWifiPasswordChanged = viewModel::onWifiPasswordChanged,
        onLiteAdminPasscodeChanged = viewModel::onLiteAdminPasscodeChanged,
        onLiteAdminPasscodeConfirmChanged = viewModel::onLiteAdminPasscodeConfirmChanged,
        onSubmitProvisionWifi = viewModel::provisionLiteWifiAndPasscode,
        onRetryLiteHandOff = viewModel::retryLiteHandOff,
        modifier = modifier
    )
}

@Composable
fun ConnectBoxContent(
    uiState: ConnectBoxUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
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
    onDismissAdminAuth: () -> Unit,
    onAdminPasswordChanged: (String) -> Unit,
    onAdminPasswordConfirmChanged: (String) -> Unit,
    onToggleAdminAuthMode: () -> Unit,
    onSubmitAdminAuth: () -> Unit,
    onPasscodeChanged: (String) -> Unit = {},
    onPasscodeConfirmChanged: (String) -> Unit = {},
    onSubmitCreatePasscode: () -> Unit = {},
    onSubmitEnterPasscode: () -> Unit = {},
    onBackFromPasscode: () -> Unit = {},
    onDismissChangePasscode: () -> Unit = {},
    onCurrentPasswordChanged: (String) -> Unit = {},
    onNewPasswordChanged: (String) -> Unit = {},
    onNewPasswordConfirmChanged: (String) -> Unit = {},
    onSubmitChangePasscode: () -> Unit = {},
    onSelectHardwareTab: (ApplianceHardwareTab) -> Unit = {},
    onOpenLiteSetup: () -> Unit = {},
    onDismissLiteSetup: () -> Unit = {},
    onScanWifi: () -> Unit = {},
    onSelectedWifiSsidChanged: (String) -> Unit = {},
    onWifiPasswordChanged: (String) -> Unit = {},
    onLiteAdminPasscodeChanged: (String) -> Unit = {},
    onLiteAdminPasscodeConfirmChanged: (String) -> Unit = {},
    onSubmitProvisionWifi: () -> Unit = {},
    onRetryLiteHandOff: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NetNestSecondaryTopAppBar(
                title = stringResource(R.string.connect_box_title),
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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

            if (uiState.errorMessage != null) {
                NetNestAttentionBanner(
                    title = stringResource(R.string.connect_box_unreachable_title),
                    detail = uiState.errorMessage.asString(),
                    level = NetNestStatusLevel.OFFLINE
                )
            }



            val oneName = stringResource(R.string.connect_box_device_name)
            val boxName = uiState.candidateDisplayName(oneName)
            val showOneArt = uiState.candidateIsNetNestOne(oneName)

            when (uiState.wizardStep) {
                SetupWizardStep.HARDWARE_GUIDE -> {
                    HardwareSetupGuideSection(
                        selectedHardwareTab = uiState.selectedHardwareTab,
                        onSelectHardwareTab = onSelectHardwareTab,
                        onOpenLiteSetup = onOpenLiteSetup,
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
                        boxName = boxName,
                        showOneArt = showOneArt,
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
                        boxName = boxName,
                        showOneArt = showOneArt,
                        password = uiState.adminPasswordInput,
                        isLoading = uiState.isAdminAuthenticating,
                        errorMessage = uiState.adminAuthError,
                        onPasswordChanged = onPasscodeChanged,
                        onSubmit = onSubmitEnterPasscode,
                        onBack = onBackFromPasscode
                    )
                }

                SetupWizardStep.PROVISION_LITE_WIFI -> {
                    LiteProvisioningSection(
                        uiState = uiState,
                        onScanWifi = onScanWifi,
                        onSelectedWifiSsidChanged = onSelectedWifiSsidChanged,
                        onWifiPasswordChanged = onWifiPasswordChanged,
                        onLiteAdminPasscodeChanged = onLiteAdminPasscodeChanged,
                        onLiteAdminPasscodeConfirmChanged = onLiteAdminPasscodeConfirmChanged,
                        onSubmit = onSubmitProvisionWifi,
                        onBack = onBackToHardwareGuide
                    )
                }

                SetupWizardStep.LITE_CONNECTING_WAIT -> {
                    LiteConnectingWaitSection(
                        uiState = uiState,
                        onRetry = onRetryLiteHandOff,
                        onStartDiscovery = onStartDiscovery,
                        onBackToHardwareGuide = onBackToHardwareGuide
                    )
                }

                SetupWizardStep.ACTIVE_CONNECTED -> {
                    if (uiState.configuredBoxUrl != null) {
                        when (uiState.connectionState) {
                            BoxConnectionState.REACHABLE -> {
                                ActiveConnectionSection(
                                    boxName = boxName,
                                    onDisconnect = onDisconnect,
                                    onSwitchBox = onStartDiscoveryForAnotherBox
                                )
                            }
                            BoxConnectionState.UNREACHABLE, BoxConnectionState.CHECKING -> {
                                UnreachableConnectionCard(
                                    boxName = boxName,
                                    configuredUrl = uiState.configuredBoxUrl,
                                    isChecking = uiState.connectionState == BoxConnectionState.CHECKING,
                                    onRetry = onRetryConfiguredBox,
                                    onDisconnect = onDisconnect,
                                    onSwitchBox = onStartDiscoveryForAnotherBox
                                )
                            }
                            BoxConnectionState.NOT_CONFIGURED -> {
                                HardwareSetupGuideSection(
                                    selectedHardwareTab = uiState.selectedHardwareTab,
                                    onSelectHardwareTab = onSelectHardwareTab,
                                    onOpenLiteSetup = onOpenLiteSetup,
                                    showPermissionRationale = uiState.showPermissionRationale,
                                    onStartDiscovery = onStartDiscovery,
                                    onGrantPermission = onGrantPermission,
                                    onDismissPermissionRationale = onDismissPermissionRationale
                                )
                            }
                        }
                    } else {
                        HardwareSetupGuideSection(
                            selectedHardwareTab = uiState.selectedHardwareTab,
                            onSelectHardwareTab = onSelectHardwareTab,
                            onOpenLiteSetup = onOpenLiteSetup,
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

@Composable
private fun ConnectBoxHeroCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = NetNestHeroShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun NetNestBoxHeroIcon(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_netnest_box),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(80.dp).then(modifier)
    )
}

@Composable
private fun ConnectBoxIdentityArt(
    showOne: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (showOne) {
        Image(
            painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = if (compact) {
                modifier.size(80.dp)
            } else {
                modifier
                    .fillMaxWidth(0.7f)
                    .height(120.dp)
            }
        )
    } else {
        NetNestBoxHeroIcon(modifier)
    }
}

@Composable
private fun ConnectBoxPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: @Composable (() -> Unit)? = null
) {
    Button(
        onClick = { if (!isLoading) onClick() },
        enabled = enabled,
        shape = NetNestPillShape,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun ApplianceSelector(
    selectedTab: ApplianceHardwareTab,
    onSelectTab: (ApplianceHardwareTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = NetNestPillShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val oneSelected = selectedTab == ApplianceHardwareTab.NETNEST_ONE
            Surface(
                onClick = { onSelectTab(ApplianceHardwareTab.NETNEST_ONE) },
                shape = NetNestPillShape,
                color = if (oneSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.connect_box_tab_one),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (oneSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (oneSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val liteSelected = selectedTab == ApplianceHardwareTab.NETNEST_LITE
            Surface(
                onClick = { onSelectTab(ApplianceHardwareTab.NETNEST_LITE) },
                shape = NetNestPillShape,
                color = if (liteSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.connect_box_tab_lite),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (liteSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (liteSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * First-run hardware steps before mDNS search.
 */
@Composable
private fun HardwareSetupGuideSection(
    selectedHardwareTab: ApplianceHardwareTab,
    onSelectHardwareTab: (ApplianceHardwareTab) -> Unit,
    onOpenLiteSetup: () -> Unit,
    showPermissionRationale: Boolean,
    onStartDiscovery: () -> Unit,
    onGrantPermission: () -> Unit,
    onDismissPermissionRationale: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOne = selectedHardwareTab == ApplianceHardwareTab.NETNEST_ONE
    val steps = if (isOne) {
        listOf(
            Triple(
                com.vibedevs3.netnest.core.ui.R.drawable.ic_power,
                stringResource(R.string.connect_box_step_power_title),
                stringResource(R.string.connect_box_step_power_desc)
            ),
            Triple(
                com.vibedevs3.netnest.core.ui.R.drawable.ic_ethernet,
                stringResource(R.string.connect_box_step_lan_title),
                stringResource(R.string.connect_box_step_lan_desc)
            ),
            Triple(
                com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi,
                stringResource(R.string.connect_box_step_wifi_title),
                stringResource(R.string.connect_box_step_wifi_desc)
            )
        )
    } else {
        listOf(
            Triple(
                com.vibedevs3.netnest.core.ui.R.drawable.ic_power,
                stringResource(R.string.connect_box_lite_step_power_title),
                stringResource(R.string.connect_box_lite_step_power_desc)
            ),
            Triple(
                com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi,
                stringResource(R.string.connect_box_lite_step_ap_title),
                stringResource(R.string.connect_box_lite_step_ap_desc)
            ),
            Triple(
                com.vibedevs3.netnest.core.ui.R.drawable.ic_netnest_box,
                stringResource(R.string.connect_box_lite_step_setup_title),
                stringResource(R.string.connect_box_lite_step_setup_desc)
            )
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ApplianceSelector(
            selectedTab = selectedHardwareTab,
            onSelectTab = onSelectHardwareTab
        )

        ConnectBoxHeroCard(
            title = if (isOne) stringResource(R.string.connect_box_device_name) else stringResource(R.string.connect_box_lite_model_name),
            subtitle = if (isOne) stringResource(R.string.connect_box_guide_header_subtitle) else stringResource(R.string.connect_box_lite_guide_header_subtitle)
        ) {
            NetNestBoxHeroIcon()
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            steps.forEachIndexed { index, (icon, title, description) ->
                Surface(
                    shape = groupedCornerShape(index = index, totalCount = steps.size),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SetupStepItem(
                        iconResId = icon,
                        title = title,
                        description = description,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }
        }

        if (showPermissionRationale && isOne) {
            NetNestAttentionBanner(
                title = stringResource(R.string.connect_box_permission_title),
                detail = stringResource(R.string.connect_box_permission_desc),
                level = NetNestStatusLevel.WARNING,
                actionLabel = stringResource(R.string.connect_box_permission_grant_button),
                onAction = onGrantPermission
            )
            TextButton(
                onClick = onDismissPermissionRationale,
                shape = NetNestPillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.connect_box_btn_cancel))
            }
        }

        if (isOne) {
            ConnectBoxPillButton(
                text = stringResource(R.string.connect_box_guide_start_scan),
                onClick = onStartDiscovery,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        } else {
            ConnectBoxPillButton(
                text = stringResource(R.string.connect_box_lite_start_setup),
                onClick = onOpenLiteSetup,
                icon = {
                    Icon(
                        painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun SetupStepItem(
    iconResId: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconResId),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RadarScanningSection(
    onStopDiscovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ConnectBoxHeroCard(
            title = stringResource(R.string.connect_box_model_name),
            subtitle = stringResource(R.string.connect_box_radar_scanning_subtitle)
        ) {
            NetNestBoxHeroIcon()
        }

        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary
        )

        NetNestAttentionBanner(
            title = stringResource(R.string.connect_box_radar_scanning_title),
            detail = stringResource(R.string.connect_box_radar_subnet_label),
            level = NetNestStatusLevel.NEUTRAL
        )

        TextButton(
            onClick = onStopDiscovery,
            shape = NetNestPillShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_cancel_scan),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        boxes.forEach { box ->
            val isCurrentCandidateSelected = isSaving && selectedBox == box
            Surface(
                shape = NetNestHeroShape,
                color = MaterialTheme.colorScheme.surface,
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
                        val oneName = stringResource(R.string.connect_box_device_name)
                        ConnectBoxIdentityArt(
                            showOne = box.isNetNestOne(oneName),
                            compact = true
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = box.displayName(oneName),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = box.displayModel()
                                    ?: stringResource(R.string.connect_box_candidate_ready),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    ConnectBoxPillButton(
                        text = if (isCurrentCandidateSelected) {
                            stringResource(R.string.connect_box_verifying)
                        } else {
                            stringResource(R.string.connect_box_candidate_pair_button)
                        },
                        onClick = { onConnectBox(box) },
                        enabled = !isSaving,
                        isLoading = isCurrentCandidateSelected
                    )
                }
            }
        }

        TextButton(
            onClick = onScanAgain,
            enabled = !isSaving,
            shape = NetNestPillShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_scan_again),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
private fun NoBoxFoundSection(
    onScanAgain: () -> Unit,
    onBackToHardwareGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        stringResource(R.string.connect_box_troubleshoot_1),
        stringResource(R.string.connect_box_troubleshoot_2),
        stringResource(R.string.connect_box_troubleshoot_3),
        stringResource(R.string.connect_box_troubleshoot_4),
        stringResource(R.string.connect_box_troubleshoot_5)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ConnectBoxHeroCard(
            title = stringResource(R.string.connect_box_model_name),
            subtitle = stringResource(R.string.connect_box_auto_empty_desc)
        ) {
            NetNestBoxHeroIcon()
        }

        NetNestAttentionBanner(
            title = stringResource(R.string.connect_box_auto_empty_title),
            detail = stringResource(R.string.connect_box_troubleshoot_title),
            level = NetNestStatusLevel.WARNING
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            steps.forEachIndexed { index, step ->
                Surface(
                    shape = groupedCornerShape(index = index, totalCount = steps.size),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TroubleshootItem(
                        text = step,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        ConnectBoxPillButton(
            text = stringResource(R.string.connect_box_scan_again),
            onClick = onScanAgain,
            icon = {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        TextButton(
            onClick = onBackToHardwareGuide,
            shape = NetNestPillShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.connect_box_troubleshoot_back_to_guide),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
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
 * Active connected appliance: hero, status banner, actions.
 */
@Composable
private fun ActiveConnectionSection(
    boxName: String,
    onDisconnect: () -> Unit,
    onSwitchBox: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ConnectBoxHeroCard(title = boxName) {
            Image(
                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(120.dp)
            )
        }

        NetNestAttentionBanner(
            title = stringResource(R.string.connect_box_paired_celebration_title),
            detail = stringResource(R.string.connect_box_paired_celebration_desc),
            level = NetNestStatusLevel.ONLINE
        )

        ConnectBoxPillButton(
            text = stringResource(R.string.connect_box_switch_button),
            onClick = onSwitchBox
        )

        TextButton(
            onClick = onDisconnect,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = NetNestPillShape
        ) {
            Text(
                text = stringResource(R.string.connect_box_disconnect_button),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

/**
 * Unreachable configured box: hero, offline banner with retry, steps, actions.
 */
@Composable
private fun UnreachableConnectionCard(
    boxName: String,
    configuredUrl: String,
    isChecking: Boolean,
    onRetry: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchBox: () -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_PARAMETER")
    val unusedConfiguredUrl = configuredUrl

    val steps = listOf(
        stringResource(R.string.connect_box_unreachable_step_1),
        stringResource(R.string.connect_box_unreachable_step_2),
        stringResource(R.string.connect_box_unreachable_step_3)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ConnectBoxHeroCard(title = boxName) {
            Image(
                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_box_connected),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(120.dp)
            )
        }

        NetNestAttentionBanner(
            title = stringResource(R.string.connect_box_unreachable_title),
            detail = stringResource(R.string.connect_box_unreachable_desc),
            level = NetNestStatusLevel.OFFLINE,
            actionLabel = if (isChecking) {
                stringResource(R.string.connect_box_checking)
            } else {
                stringResource(R.string.connect_box_retry_button)
            },
            onAction = if (isChecking) null else onRetry
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.connect_box_unreachable_guide_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                steps.forEachIndexed { index, step ->
                    val shape = groupedCornerShape(index = index, totalCount = steps.size)
                    Surface(
                        shape = shape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TroubleshootItem(
                            text = step,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        ConnectBoxPillButton(
            text = stringResource(R.string.connect_box_switch_button),
            onClick = onSwitchBox
        )

        TextButton(
            onClick = onDisconnect,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = NetNestPillShape
        ) {
            Text(
                text = stringResource(R.string.connect_box_disconnect_button),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

/**
 * Parent Passcode Setup Step (Option C First-time Setup Wizard).
 * Allows parent to secure the newly discovered NetNest Box with an 8+ character passcode.
 */
@Composable
internal fun SecureNewBoxSection(
    boxName: String,
    showOneArt: Boolean,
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
        ConnectBoxHeroCard(
            title = boxName,
            subtitle = stringResource(R.string.connect_box_secure_subtitle)
        ) {
            ConnectBoxIdentityArt(showOne = showOneArt)
        }

        Surface(
            shape = NetNestHeroShape,
            color = MaterialTheme.colorScheme.surface,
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
                    shape = NetNestHeroShape,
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
                    shape = NetNestHeroShape,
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

        if (errorMessage != null) {
            NetNestAttentionBanner(
                title = stringResource(R.string.connect_box_passcode_incorrect),
                detail = errorMessage.asString(),
                level = NetNestStatusLevel.OFFLINE,
                modifier = Modifier.testTag("passcode_error_banner")
            )
        }

        ConnectBoxPillButton(
            text = if (isLoading) {
                stringResource(R.string.connect_box_verifying)
            } else {
                stringResource(R.string.connect_box_btn_secure_and_connect)
            },
            onClick = onSubmit,
            enabled = password.isNotBlank() && confirmPassword.isNotBlank(),
            isLoading = isLoading,
            modifier = Modifier.testTag("secure_and_connect_button")
        )

        TextButton(
            onClick = onBack,
            shape = NetNestPillShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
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
    boxName: String,
    showOneArt: Boolean,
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
        ConnectBoxHeroCard(
            title = boxName,
            subtitle = stringResource(R.string.connect_box_enter_passcode_subtitle)
        ) {
            ConnectBoxIdentityArt(showOne = showOneArt)
        }

        Surface(
            shape = NetNestHeroShape,
            color = MaterialTheme.colorScheme.surface,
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
                    shape = NetNestHeroShape,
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

        if (errorMessage != null) {
            NetNestAttentionBanner(
                title = stringResource(R.string.connect_box_passcode_incorrect),
                detail = errorMessage.asString(),
                level = NetNestStatusLevel.OFFLINE,
                modifier = Modifier.testTag("passcode_error_banner")
            )
        }

        ConnectBoxPillButton(
            text = if (isLoading) {
                stringResource(R.string.connect_box_verifying)
            } else {
                stringResource(R.string.connect_box_btn_connect_passcode)
            },
            onClick = onSubmit,
            enabled = password.isNotBlank(),
            isLoading = isLoading,
            modifier = Modifier.testTag("connect_with_passcode_button")
        )

        TextButton(
            onClick = onBack,
            shape = NetNestPillShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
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

    NetNestModalBottomSheet(
        onDismissRequest = {
            if (!isLoading) {
                keyboardController?.hide()
                onDismiss()
            }
        },
        sheetState = sheetState,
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
                shape = NetNestPillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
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

@Composable
internal fun LiteProvisioningSection(
    uiState: ConnectBoxUiState,
    onScanWifi: () -> Unit,
    onSelectedWifiSsidChanged: (String) -> Unit,
    onWifiPasswordChanged: (String) -> Unit,
    onLiteAdminPasscodeChanged: (String) -> Unit,
    onLiteAdminPasscodeConfirmChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var wifiPasswordVisible by remember { mutableStateOf(false) }
    var passcodeVisible by remember { mutableStateOf(false) }
    var confirmPasscodeVisible by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ConnectBoxHeroCard(
            title = stringResource(R.string.connect_box_lite_setup_title),
            subtitle = stringResource(R.string.connect_box_lite_setup_subtitle)
        ) {
            ConnectBoxIdentityArt(showOne = false)
        }

        if (uiState.wifiProvisioningError != null) {
            NetNestAttentionBanner(
                title = stringResource(R.string.connect_box_unreachable_guide_title),
                detail = uiState.wifiProvisioningError.asString(),
                level = NetNestStatusLevel.WARNING
            )
        }

        Surface(
            shape = NetNestHeroShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1: Home Wi-Fi Network
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.connect_box_lite_step1_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onScanWifi,
                        enabled = !uiState.isScanningWifi,
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (uiState.isScanningWifi) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.connect_box_lite_refresh_networks),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.selectedWifiSsid,
                    onValueChange = onSelectedWifiSsidChanged,
                    label = { Text(stringResource(R.string.connect_box_lite_select_network_placeholder)) },
                    placeholder = { Text("e.g. Home_Network_2.4G") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    shape = NetNestHeroShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lite_wifi_ssid_input")
                )

                if (uiState.availableWifiNetworks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.availableWifiNetworks.take(8).forEach { network ->
                            val isSelected = network.ssid == uiState.selectedWifiSsid
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectedWifiSsidChanged(network.ssid) },
                                label = {
                                    Text(
                                        text = network.ssid,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                shape = NetNestPillShape
                            )
                        }
                    }
                }

                // Section 2: Wi-Fi Password
                Text(
                    text = stringResource(R.string.connect_box_lite_step2_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )

                OutlinedTextField(
                    value = uiState.wifiPasswordInput,
                    onValueChange = onWifiPasswordChanged,
                    label = { Text(stringResource(R.string.connect_box_wifi_password_label)) },
                    placeholder = { Text(stringResource(R.string.connect_box_wifi_password_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { wifiPasswordVisible = !wifiPasswordVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (wifiPasswordVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                ),
                                contentDescription = null
                            )
                        }
                    },
                    visualTransformation = if (wifiPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = NetNestHeroShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lite_wifi_password_input")
                )

                // Section 3: Admin Passcode
                Text(
                    text = stringResource(R.string.connect_box_lite_step3_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )

                OutlinedTextField(
                    value = uiState.liteAdminPasscode,
                    onValueChange = onLiteAdminPasscodeChanged,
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
                        IconButton(onClick = { passcodeVisible = !passcodeVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (passcodeVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                ),
                                contentDescription = null
                            )
                        }
                    },
                    visualTransformation = if (passcodeVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = NetNestHeroShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lite_passcode_input")
                )

                OutlinedTextField(
                    value = uiState.liteAdminPasscodeConfirm,
                    onValueChange = onLiteAdminPasscodeConfirmChanged,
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
                        IconButton(onClick = { confirmPasscodeVisible = !confirmPasscodeVisible }) {
                            Icon(
                                painter = painterResource(
                                    id = if (confirmPasscodeVisible) com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility_off
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_visibility
                                ),
                                contentDescription = null
                            )
                        }
                    },
                    visualTransformation = if (confirmPasscodeVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = NetNestHeroShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        keyboardController?.hide()
                        onSubmit()
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lite_passcode_confirm_input")
                )

                Spacer(modifier = Modifier.height(4.dp))

                ConnectBoxPillButton(
                    text = stringResource(R.string.connect_box_lite_btn_connect),
                    onClick = {
                        keyboardController?.hide()
                        onSubmit()
                    },
                    enabled = !uiState.isProvisioningWifi && uiState.selectedWifiSsid.isNotBlank() && uiState.liteAdminPasscode.length >= 8,
                    isLoading = uiState.isProvisioningWifi
                )

                TextButton(
                    onClick = onBack,
                    enabled = !uiState.isProvisioningWifi,
                    shape = NetNestPillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.connect_box_btn_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiteConnectingWaitSection(
    uiState: ConnectBoxUiState,
    onRetry: () -> Unit,
    onStartDiscovery: () -> Unit,
    onBackToHardwareGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetSsid = uiState.selectedWifiSsid.ifBlank { "Home Wi-Fi" }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ConnectBoxHeroCard(
            title = stringResource(R.string.connect_box_lite_handoff_title),
            subtitle = stringResource(R.string.connect_box_lite_handoff_subtitle, targetSsid)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        NetNestAttentionBanner(
            title = "Action Required",
            detail = stringResource(R.string.connect_box_lite_handoff_phone_notice, targetSsid),
            level = NetNestStatusLevel.WARNING
        )

        Surface(
            shape = NetNestHeroShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HandoffStepRow(
                    stepNumber = 1,
                    title = stringResource(R.string.connect_box_lite_handoff_step1),
                    isDone = true,
                    isInProgress = false
                )

                HandoffStepRow(
                    stepNumber = 2,
                    title = stringResource(R.string.connect_box_lite_handoff_step2),
                    isDone = uiState.liteHandOffStep > 2,
                    isInProgress = uiState.liteHandOffStep == 2 && uiState.liteHandOffError == null
                )

                HandoffStepRow(
                    stepNumber = 3,
                    title = stringResource(R.string.connect_box_lite_handoff_step3),
                    isDone = uiState.liteHandOffStep > 3,
                    isInProgress = uiState.liteHandOffStep >= 3 && uiState.liteHandOffError == null
                )

                if (uiState.liteHandOffError == null) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    Text(
                        text = "Searching your home network (${uiState.liteHandOffElapsedSec}s / 45s)…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (uiState.liteHandOffError != null) {
            NetNestAttentionBanner(
                title = stringResource(R.string.connect_box_lite_handoff_timeout),
                detail = stringResource(R.string.connect_box_troubleshoot_title),
                level = NetNestStatusLevel.OFFLINE
            )

            val troubleshootItems = listOf(
                stringResource(R.string.connect_box_lite_handoff_troubleshoot_1, targetSsid),
                stringResource(R.string.connect_box_lite_handoff_troubleshoot_2),
                stringResource(R.string.connect_box_lite_handoff_troubleshoot_3)
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                troubleshootItems.forEachIndexed { index, item ->
                    Surface(
                        shape = groupedCornerShape(index = index, totalCount = troubleshootItems.size),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TroubleshootItem(
                            text = item,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            ConnectBoxPillButton(
                text = stringResource(R.string.connect_box_lite_btn_try_again),
                onClick = onRetry
            )

            OutlinedButton(
                onClick = onStartDiscovery,
                shape = NetNestPillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = stringResource(R.string.connect_box_lite_btn_radar_scan),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            TextButton(
                onClick = onBackToHardwareGuide,
                shape = NetNestPillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = stringResource(R.string.connect_box_btn_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun HandoffStepRow(
    stepNumber: Int,
    title: String,
    isDone: Boolean,
    isInProgress: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isDone -> MaterialTheme.colorScheme.primary
                        isInProgress -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                isDone -> Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
                isInProgress -> CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                else -> Text(
                    text = stepNumber.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isInProgress || isDone) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isInProgress || isDone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
