package com.vibedevs3.netnest.feature.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar

@Composable
fun ManualConnectBoxScreen(
    onNavigateBack: () -> Unit,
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

    ManualConnectBoxContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onHostChanged = viewModel::onHostInputChanged,
        onPortChanged = viewModel::onPortInputChanged,
        onSaveAndConnect = viewModel::saveConnection,
        onPasscodeChanged = viewModel::onAdminPasswordChanged,
        onPasscodeConfirmChanged = viewModel::onAdminPasswordConfirmChanged,
        onSubmitCreatePasscode = viewModel::submitCreatePasscode,
        onSubmitEnterPasscode = viewModel::submitEnterPasscode,
        onBackFromPasscode = viewModel::backFromPasscodeSetup,
        modifier = modifier
    )
}

@Composable
fun ManualConnectBoxContent(
    uiState: ConnectBoxUiState,
    onNavigateBack: () -> Unit,
    onHostChanged: (String) -> Unit,
    onPortChanged: (String) -> Unit,
    onSaveAndConnect: () -> Unit,
    onPasscodeChanged: (String) -> Unit = {},
    onPasscodeConfirmChanged: (String) -> Unit = {},
    onSubmitCreatePasscode: () -> Unit = {},
    onSubmitEnterPasscode: () -> Unit = {},
    onBackFromPasscode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            NetNestSecondaryTopAppBar(
                title = stringResource(
                    when (uiState.wizardStep) {
                        SetupWizardStep.SECURE_NEW_BOX -> R.string.connect_box_secure_title
                        SetupWizardStep.ENTER_BOX_PASSCODE -> R.string.connect_box_enter_passcode_title
                        else -> R.string.connect_box_manual_title
                    }
                ),
                onNavigateBack = {
                    if (uiState.wizardStep == SetupWizardStep.SECURE_NEW_BOX ||
                        uiState.wizardStep == SetupWizardStep.ENTER_BOX_PASSCODE
                    ) {
                        onBackFromPasscode()
                    } else {
                        onNavigateBack()
                    }
                }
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            when (uiState.wizardStep) {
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

                else -> {
                    // 1. Hero Graphic Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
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
                        .height(130.dp)
                )
            }

            Text(
                text = stringResource(R.string.connect_box_manual_hero_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.connect_box_manual_hero_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 2. Input Fields in Sleek Card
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
                        value = uiState.hostInput,
                        onValueChange = onHostChanged,
                        label = { Text(stringResource(R.string.connect_box_ip_label)) },
                        placeholder = { Text(stringResource(R.string.connect_box_ip_placeholder)) },
                        supportingText = { Text(stringResource(R.string.connect_box_manual_ip_hint)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.portInput,
                        onValueChange = onPortChanged,
                        label = { Text(stringResource(R.string.connect_box_port_label)) },
                        placeholder = { Text(stringResource(R.string.connect_box_port_placeholder)) },
                        supportingText = { Text(stringResource(R.string.connect_box_manual_port_hint)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = com.vibedevs3.netnest.core.ui.R.drawable.ic_power),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Error Banner
            if (uiState.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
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

            Spacer(modifier = Modifier.height(8.dp))

            // Primary Connect CTA Button
            Button(
                onClick = onSaveAndConnect,
                enabled = uiState.hostInput.isNotBlank() && !uiState.isSaving,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.connect_box_verifying),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.connect_box_manual_connect_button),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}
