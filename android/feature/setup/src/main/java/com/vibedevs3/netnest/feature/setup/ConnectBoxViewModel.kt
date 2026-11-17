package com.vibedevs3.netnest.feature.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.exception.AdminAlreadyExistsException
import com.vibedevs3.netnest.domain.auth.exception.BoxUnreachableException
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetLocalAdminSessionUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LoginLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SetupLocalAdminUseCase
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.repository.DiscoveryState
import com.vibedevs3.netnest.domain.health.repository.LiteBoxLocator
import com.vibedevs3.netnest.domain.health.repository.LiteSetupNetworkController
import com.vibedevs3.netnest.domain.health.repository.isLiteSetupAccessPointUrl
import com.vibedevs3.netnest.domain.health.usecase.ConfigureWifiUseCase
import com.vibedevs3.netnest.domain.health.usecase.DiscoverBoxesUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.ScanWifiUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URI
import javax.inject.Inject

@HiltViewModel
class ConnectBoxViewModel @Inject constructor(
    private val probeBoxHealthUseCase: ProbeBoxHealthUseCase,
    private val discoverBoxesUseCase: DiscoverBoxesUseCase,
    private val appSettingsRepository: AppSettingsRepository,
    private val getLocalAdminSessionUseCase: GetLocalAdminSessionUseCase,
    private val loginLocalAdminUseCase: LoginLocalAdminUseCase,
    private val setupLocalAdminUseCase: SetupLocalAdminUseCase,
    private val logoutLocalAdminUseCase: LogoutLocalAdminUseCase,
    private val checkBoxInitializedUseCase: com.vibedevs3.netnest.domain.auth.usecase.CheckBoxInitializedUseCase,
    private val changeLocalAdminPasswordUseCase: com.vibedevs3.netnest.domain.auth.usecase.ChangeLocalAdminPasswordUseCase,
    private val scanWifiUseCase: ScanWifiUseCase,
    private val configureWifiUseCase: ConfigureWifiUseCase,
    private val liteSetupNetworkController: LiteSetupNetworkController,
    private val liteBoxLocator: LiteBoxLocator
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConnectBoxUiState())
    val uiState: StateFlow<ConnectBoxUiState> = _uiState.asStateFlow()

    private val _events = Channel<ConnectBoxEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var discoveryJob: Job? = null
    private var probeJob: Job? = null
    private var hasInitiatedInitialDiscovery = false

    init {
        observeConfiguredBox()
        observeAdminSession()
    }

    private fun observeConfiguredBox() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConfigured = !configuredUrl.isNullOrBlank()
                _uiState.update { state ->
                    val filteredDiscovered = if (configuredUrl.isNullOrBlank()) {
                        state.discoveredBoxes
                    } else {
                        state.discoveredBoxes.filterNot { isSameEndpoint(it.baseUrl, configuredUrl) }
                    }
                    val newConnectionState = if (!isConfigured) {
                        BoxConnectionState.NOT_CONFIGURED
                    } else {
                        state.connectionState
                    }
                    val newWizardStep = if (isConfigured) {
                        if (state.wizardStep == SetupWizardStep.SECURE_NEW_BOX ||
                            state.wizardStep == SetupWizardStep.ENTER_BOX_PASSCODE ||
                            state.wizardStep == SetupWizardStep.CANDIDATES_DISCOVERED ||
                            state.wizardStep == SetupWizardStep.RADAR_SCANNING ||
                            state.isSaving ||
                            state.selectedBox != null
                        ) {
                            state.wizardStep
                        } else {
                            SetupWizardStep.ACTIVE_CONNECTED
                        }
                    } else if (state.wizardStep == SetupWizardStep.ACTIVE_CONNECTED) {
                        SetupWizardStep.RADAR_SCANNING
                    } else {
                        state.wizardStep
                    }
                    val newState = state.copy(
                        configuredBoxUrl = configuredUrl,
                        connectionState = newConnectionState,
                        wizardStep = newWizardStep,
                        discoveredBoxes = filteredDiscovered,
                        probeResult = if (!isConfigured) null else state.probeResult
                    )
                    if (state.hostInput.isBlank() && !configuredUrl.isNullOrBlank()) {
                        val parsed = extractHostAndPort(configuredUrl)
                        if (parsed != null) {
                            newState.copy(
                                hostInput = parsed.first,
                                portInput = parsed.second
                            )
                        } else {
                            newState
                        }
                    } else {
                        newState
                    }
                }
                if (!configuredUrl.isNullOrBlank()) {
                    probeConfiguredBox(configuredUrl)
                }
            }
        }
    }

    private fun observeAdminSession() {
        viewModelScope.launch {
            getLocalAdminSessionUseCase().collect { status ->
                when (status) {
                    is LocalAdminSessionStatus.Authenticated -> {
                        _uiState.update {
                            it.copy(
                                isAdminAuthenticated = true,
                                adminUsername = status.admin.username
                            )
                        }
                    }
                    is LocalAdminSessionStatus.Unauthenticated -> {
                        _uiState.update {
                            it.copy(
                                isAdminAuthenticated = false,
                                adminUsername = null
                            )
                        }
                    }
                }
            }
        }
    }

    fun validateCurrentAdminSession() {
        viewModelScope.launch {
            val sessionResult = getLocalAdminSessionUseCase.validateSession()
            if (sessionResult.isFailure) {
                // Device is not authenticated on this box. Check if box is initialized
                val initResult = checkBoxInitializedUseCase()
                if (initResult.isSuccess && !initResult.getOrThrow()) {
                    // Box has never been secured -> ask parent to CREATE a new passcode
                    _uiState.update {
                        it.copy(
                            wizardStep = SetupWizardStep.SECURE_NEW_BOX,
                            adminPasswordInput = "",
                            adminPasswordConfirmInput = "",
                            adminAuthError = null
                        )
                    }
                }
            }
        }
    }

    fun probeConfiguredBox(url: String? = null) {
        val targetUrl = url ?: _uiState.value.configuredBoxUrl ?: return
        probeJob?.cancel()
        probeJob = viewModelScope.launch {
            _uiState.update { it.copy(connectionState = BoxConnectionState.CHECKING) }
            val result = probeBoxHealthUseCase(targetUrl)
            result.onSuccess { health ->
                if (health.isHealthy) {
                    _uiState.update {
                        it.copy(
                            connectionState = BoxConnectionState.REACHABLE,
                            probeResult = health.toUiModel(),
                            errorMessage = null
                        )
                    }
                    validateCurrentAdminSession()
                } else {
                    _uiState.update {
                        it.copy(
                            connectionState = BoxConnectionState.UNREACHABLE,
                            probeResult = health.toUiModel(),
                            errorMessage = null
                        )
                    }
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        connectionState = BoxConnectionState.UNREACHABLE,
                        probeResult = null
                    )
                }
            }
        }
    }

    fun retryConfiguredBoxConnection() {
        val url = _uiState.value.configuredBoxUrl ?: return
        probeConfiguredBox(url)
    }

    fun onNearbyPermissionResult(isGranted: Boolean) {
        _uiState.update { it.copy(isNearbyPermissionGranted = isGranted) }
        if (isGranted) {
            _uiState.update { it.copy(showPermissionRationale = false) }
            startDiscovery()
        } else {
            _uiState.update { it.copy(showPermissionRationale = true) }
        }
    }

    fun dismissPermissionRationale() {
        _uiState.update { it.copy(showPermissionRationale = false) }
    }

    fun backToHardwareGuide() {
        stopDiscovery()
        liteSetupNetworkController.releaseSetupAccessPoint()
        _uiState.update {
            it.copy(
                wizardStep = SetupWizardStep.HARDWARE_GUIDE,
                isSetupAccessPointJoined = false,
                isJoiningSetupAccessPoint = false
            )
        }
    }

    fun startDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    hasScanned = false,
                    discoveryStatus = BoxDiscoveryStatus.SCANNING,
                    wizardStep = SetupWizardStep.RADAR_SCANNING,
                    discoveryErrorMessage = null,
                    errorMessage = null
                )
            }
            // Give the previous NSD session a moment to tear down; starting a new
            // discovery while the old one is still stopping fails with
            // FAILURE_ALREADY_ACTIVE on many devices.
            delay(350)
            discoverBoxesUseCase().collect { state ->
                when (state) {
                    is DiscoveryState.Idle -> {
                        _uiState.update {
                            it.copy(
                                isScanning = false,
                                discoveryStatus = if (it.hasScanned) it.discoveryStatus else BoxDiscoveryStatus.IDLE
                            )
                        }
                    }
                    is DiscoveryState.Scanning -> {
                        _uiState.update {
                            it.copy(
                                isScanning = true,
                                discoveryStatus = BoxDiscoveryStatus.SCANNING,
                                wizardStep = SetupWizardStep.RADAR_SCANNING,
                                discoveryErrorMessage = null
                            )
                        }
                    }
                    is DiscoveryState.Results -> {
                        val configuredUrl = _uiState.value.configuredBoxUrl
                        val boxUiModels = state.boxes
                            .filterNot { isSameEndpoint(it.baseUrl, configuredUrl) }
                            .map { box ->
                                DiscoveredBoxUiModel(
                                    serviceName = box.serviceName,
                                    hostAddress = box.hostAddress,
                                    port = box.port,
                                    baseUrl = box.baseUrl,
                                    isVerified = box.isVerified,
                                    model = box.model
                                )
                            }
                        val status = if (boxUiModels.isNotEmpty()) {
                            BoxDiscoveryStatus.COMPLETED_WITH_RESULTS
                        } else {
                            BoxDiscoveryStatus.COMPLETED_NO_RESULTS
                        }
                        val nextStep = if (boxUiModels.isNotEmpty()) {
                            SetupWizardStep.CANDIDATES_DISCOVERED
                        } else {
                            SetupWizardStep.NO_BOX_FOUND
                        }
                        _uiState.update {
                            it.copy(
                                isScanning = false,
                                hasScanned = true,
                                discoveryStatus = status,
                                wizardStep = nextStep,
                                discoveredBoxes = boxUiModels
                            )
                        }
                    }
                    is DiscoveryState.Error -> {
                        _uiState.update {
                            it.copy(
                                isScanning = false,
                                hasScanned = true,
                                discoveryStatus = BoxDiscoveryStatus.ERROR,
                                wizardStep = SetupWizardStep.NO_BOX_FOUND,
                                discoveryErrorMessage = UiText.DynamicString(state.message)
                            )
                        }
                    }
                }
            }
        }
    }

    fun startDiscoveryForAnotherBox() {
        stopDiscovery()
        _uiState.update {
            it.copy(
                wizardStep = SetupWizardStep.RADAR_SCANNING,
                discoveredBoxes = emptyList(),
                discoveryErrorMessage = null,
                selectedBox = null
            )
        }
        startDiscovery()
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        _uiState.update {
            val targetStep = when {
                it.configuredBoxUrl != null -> SetupWizardStep.ACTIVE_CONNECTED
                it.discoveredBoxes.isNotEmpty() -> SetupWizardStep.CANDIDATES_DISCOVERED
                it.hasScanned -> SetupWizardStep.NO_BOX_FOUND
                else -> SetupWizardStep.RADAR_SCANNING
            }
            it.copy(
                isScanning = false,
                discoveryStatus = BoxDiscoveryStatus.CANCELLED,
                wizardStep = targetStep
            )
        }
    }

    fun onHostInputChanged(newHost: String) {
        _uiState.update {
            it.copy(
                hostInput = newHost.trim(),
                errorMessage = null,
                probeResult = null
            )
        }
    }

    fun onHostChanged(newHost: String) = onHostInputChanged(newHost)

    fun onPortInputChanged(newPort: String) {
        _uiState.update {
            it.copy(
                portInput = newPort.trim(),
                errorMessage = null,
                probeResult = null
            )
        }
    }

    fun onPortChanged(newPort: String) = onPortInputChanged(newPort)

    fun connectToDiscoveredBox(box: DiscoveredBoxUiModel) {
        // A Lite box that is still broadcasting its own setup hotspot is unreachable
        // from the home network: join that hotspot first, then provision.
        if (box.baseUrl.isLiteSetupAccessPointUrl()) {
            stopDiscovery()
            startLiteSetup()
            return
        }
        val candidateUrl = box.baseUrl
        stopDiscovery()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    selectedBox = box,
                    errorMessage = null,
                    successMessage = null
                )
            }
            val isLiteHint = box.model?.contains("Lite", ignoreCase = true) == true ||
                box.serviceName.contains("Lite", ignoreCase = true) ||
                candidateUrl.isLiteSetupAccessPointUrl()

            // Real health probe before persisting connection
            val probeResult = probeBoxHealthUseCase(box.baseUrl)
            if (probeResult.isFailure || !(probeResult.getOrThrow().isHealthy)) {
                val errorMsg = if (isLiteHint && candidateUrl.isLiteSetupAccessPointUrl()) {
                    UiText.StringResource(R.string.connect_box_lite_connect_wifi_prompt)
                } else {
                    UiText.StringResource(R.string.connect_box_error_unreachable)
                }
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        selectedBox = null,
                        errorMessage = errorMsg
                    )
                }
                return@launch
            }

            val health = probeResult.getOrThrow()
            val isLite = isLiteHint || health.isLiteAppliance
            val flavor = if (isLite) "esp32" else "linux"

            // Set candidate base URL for Retrofit so subsequent init/auth calls reach this box
            appSettingsRepository.setCandidateBaseUrl(box.baseUrl)

            // Check if box is initialized FIRST
            val initResult = checkBoxInitializedUseCase()
            if (initResult.isFailure) {
                appSettingsRepository.setCandidateBaseUrl(null)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        selectedBox = null,
                        errorMessage = UiText.StringResource(R.string.connect_box_admin_error_unreachable)
                    )
                }
                return@launch
            }
            val isInitialized = initResult.getOrThrow()
            val isLiteHotspot = candidateUrl.isLiteSetupAccessPointUrl() || health.isSetupMode

            if (isLiteHotspot) {
                // NetNest Lite in SoftAP setup mode -> Must provision Home Wi-Fi & Passcode!
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        selectedBox = null,
                        candidateBaseUrl = candidateUrl,
                        candidateServiceName = current.selectedBox?.serviceName ?: "NetNest Lite",
                        candidateModel = current.selectedBox?.model ?: "NetNest Lite",
                        candidateFlavor = "esp32",
                        connectionState = BoxConnectionState.REACHABLE,
                        probeResult = health.toUiModel(),
                        wizardStep = SetupWizardStep.PROVISION_LITE_WIFI,
                        selectedWifiSsid = "",
                        wifiPasswordInput = "",
                        liteAdminPasscode = "",
                        liteAdminPasscodeConfirm = "",
                        wifiProvisioningError = null,
                        wifiProvisioningSuccess = false
                    )
                }
                fetchAvailableWifiNetworks()
                return@launch
            }

            if (!isInitialized) {
                // Box has never been initialized -> MUST set new passcode!
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        selectedBox = null,
                        candidateBaseUrl = box.baseUrl,
                        candidateServiceName = box.serviceName,
                        candidateModel = box.model,
                        candidateFlavor = flavor,
                        connectionState = BoxConnectionState.REACHABLE,
                        probeResult = health.toUiModel(),
                        wizardStep = SetupWizardStep.SECURE_NEW_BOX,
                        adminPasswordInput = "",
                        adminPasswordConfirmInput = "",
                        adminAuthError = null
                    )
                }
                return@launch
            }

            // Box IS initialized -> Check if this device already holds a valid session
            val isSessionValid = getLocalAdminSessionUseCase.validateSession().isSuccess
            if (isSessionValid) {
                val saveResult = appSettingsRepository.setBoxBaseUrl(box.baseUrl)
                if (!saveResult.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            selectedBox = null,
                            errorMessage = UiText.DynamicString(
                                saveResult.exceptionOrNull()?.message ?: "Failed to save Box connection"
                            )
                        )
                    }
                    return@launch
                }
                appSettingsRepository.setBoxFlavor(flavor)
                appSettingsRepository.setCandidateBaseUrl(null)
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        selectedBox = null,
                        configuredBoxUrl = box.baseUrl,
                        connectionState = BoxConnectionState.REACHABLE,
                        wizardStep = SetupWizardStep.ACTIVE_CONNECTED,
                        probeResult = health.toUiModel(),
                        discoveredBoxes = current.discoveredBoxes.filterNot { isSameEndpoint(it.baseUrl, box.baseUrl) },
                        successMessage = UiText.StringResource(R.string.connect_box_status_healthy)
                    )
                }
                _events.send(ConnectBoxEvent.ConnectionSaved)
                return@launch
            }

            // Box is initialized but unauthenticated on this device -> Prompt for existing passcode
            _uiState.update { current ->
                current.copy(
                    isSaving = false,
                    selectedBox = null,
                    candidateBaseUrl = box.baseUrl,
                    candidateServiceName = box.serviceName,
                    candidateModel = box.model,
                    candidateFlavor = flavor,
                    connectionState = BoxConnectionState.REACHABLE,
                    probeResult = health.toUiModel(),
                    wizardStep = SetupWizardStep.ENTER_BOX_PASSCODE,
                    adminPasswordInput = "",
                    adminPasswordConfirmInput = "",
                    adminAuthError = null
                )
            }
        }
    }

    fun testConnection() {
        val currentState = _uiState.value
        val candidateUrl = buildCandidateUrl(currentState.hostInput, currentState.portInput)
        if (candidateUrl == null) {
            _uiState.update {
                it.copy(
                    errorMessage = UiText.StringResource(R.string.connect_box_error_invalid_url),
                    probeResult = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true, errorMessage = null, successMessage = null) }
            val result = probeBoxHealthUseCase(candidateUrl)
            result.fold(
                onSuccess = { health ->
                    _uiState.update {
                        it.copy(
                            isTesting = false,
                            probeResult = health.toUiModel(),
                            successMessage = if (health.isHealthy) {
                                UiText.StringResource(R.string.connect_box_status_healthy)
                            } else {
                                UiText.StringResource(R.string.connect_box_status_degraded)
                            }
                        )
                    }
                    val msg = if (health.isHealthy) {
                        UiText.StringResource(R.string.connect_box_status_healthy)
                    } else {
                        UiText.StringResource(R.string.connect_box_status_degraded)
                    }
                    _events.send(ConnectBoxEvent.ShowMessage(msg))
                },
                onFailure = { _ ->
                    _uiState.update {
                        it.copy(
                            isTesting = false,
                            errorMessage = UiText.StringResource(R.string.connect_box_error_unreachable),
                            probeResult = null
                        )
                    }
                }
            )
        }
    }

    fun saveAndConnect() = saveConnection()

    fun saveConnection() {
        stopDiscovery()
        val currentState = _uiState.value
        val candidateUrl = buildCandidateUrl(currentState.hostInput, currentState.portInput)
        if (candidateUrl == null) {
            _uiState.update {
                it.copy(errorMessage = UiText.StringResource(R.string.connect_box_error_invalid_url))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            val probeResult = probeBoxHealthUseCase(candidateUrl)
            if (probeResult.isFailure || !(probeResult.getOrThrow().isHealthy)) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = UiText.StringResource(R.string.connect_box_error_unreachable),
                        probeResult = null
                    )
                }
                return@launch
            }

            val health = probeResult.getOrThrow()
            val isLite = candidateUrl.isLiteSetupAccessPointUrl() || health.isLiteAppliance
            val flavor = if (isLite) "esp32" else "linux"

            appSettingsRepository.setCandidateBaseUrl(candidateUrl)

            // Check if box is initialized FIRST
            val initResult = checkBoxInitializedUseCase()
            if (initResult.isFailure) {
                appSettingsRepository.setCandidateBaseUrl(null)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = UiText.StringResource(R.string.connect_box_admin_error_unreachable)
                    )
                }
                return@launch
            }
            val isInitialized = initResult.getOrThrow()
            val isLiteHotspot = candidateUrl.isLiteSetupAccessPointUrl() || health.isSetupMode

            if (isLiteHotspot) {
                // NetNest Lite in SoftAP setup mode -> Must provision Home Wi-Fi & Passcode!
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        selectedBox = null,
                        candidateBaseUrl = candidateUrl,
                        candidateServiceName = current.selectedBox?.serviceName ?: "NetNest Lite",
                        candidateModel = current.selectedBox?.model ?: "NetNest Lite",
                        candidateFlavor = "esp32",
                        connectionState = BoxConnectionState.REACHABLE,
                        probeResult = health.toUiModel(),
                        wizardStep = SetupWizardStep.PROVISION_LITE_WIFI,
                        selectedWifiSsid = "",
                        wifiPasswordInput = "",
                        liteAdminPasscode = "",
                        liteAdminPasscodeConfirm = "",
                        wifiProvisioningError = null,
                        wifiProvisioningSuccess = false
                    )
                }
                fetchAvailableWifiNetworks()
                return@launch
            }

            if (!isInitialized) {
                // Box has never been initialized -> MUST set new passcode!
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        candidateBaseUrl = candidateUrl,
                        candidateFlavor = flavor,
                        candidateServiceName = current.selectedBox?.serviceName
                            ?: current.discoveredBoxes.firstOrNull { isSameEndpoint(it.baseUrl, candidateUrl) }?.serviceName
                            ?: current.candidateServiceName,
                        candidateModel = current.selectedBox?.model
                            ?: current.discoveredBoxes.firstOrNull { isSameEndpoint(it.baseUrl, candidateUrl) }?.model
                            ?: current.candidateModel,
                        connectionState = BoxConnectionState.REACHABLE,
                        probeResult = health.toUiModel(),
                        wizardStep = SetupWizardStep.SECURE_NEW_BOX,
                        adminPasswordInput = "",
                        adminPasswordConfirmInput = "",
                        adminAuthError = null
                    )
                }
                return@launch
            }

            // Box IS initialized -> Check if this device already holds a valid session
            val isSessionValid = getLocalAdminSessionUseCase.validateSession().isSuccess
            if (isSessionValid) {
                val saveResult = appSettingsRepository.setBoxBaseUrl(candidateUrl)
                if (!saveResult.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = UiText.DynamicString(
                                saveResult.exceptionOrNull()?.message ?: "Failed to save Box connection"
                            )
                        )
                    }
                    return@launch
                }
                appSettingsRepository.setBoxFlavor(flavor)
                appSettingsRepository.setCandidateBaseUrl(null)
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        configuredBoxUrl = candidateUrl,
                        connectionState = BoxConnectionState.REACHABLE,
                        wizardStep = SetupWizardStep.ACTIVE_CONNECTED,
                        probeResult = health.toUiModel(),
                        discoveredBoxes = current.discoveredBoxes.filterNot { isSameEndpoint(it.baseUrl, candidateUrl) },
                        successMessage = UiText.StringResource(R.string.connect_box_status_healthy)
                    )
                }
                _events.send(ConnectBoxEvent.ConnectionSaved)
                return@launch
            }

            // Box is initialized but unauthenticated on this device -> Prompt for existing passcode
            _uiState.update { current ->
                current.copy(
                    isSaving = false,
                    candidateBaseUrl = candidateUrl,
                    candidateFlavor = flavor,
                    candidateServiceName = current.selectedBox?.serviceName
                        ?: current.discoveredBoxes.firstOrNull { isSameEndpoint(it.baseUrl, candidateUrl) }?.serviceName
                        ?: current.candidateServiceName,
                    candidateModel = current.selectedBox?.model
                        ?: current.discoveredBoxes.firstOrNull { isSameEndpoint(it.baseUrl, candidateUrl) }?.model
                        ?: current.candidateModel,
                    connectionState = BoxConnectionState.REACHABLE,
                    probeResult = health.toUiModel(),
                    wizardStep = SetupWizardStep.ENTER_BOX_PASSCODE,
                    adminPasswordInput = "",
                    adminPasswordConfirmInput = "",
                    adminAuthError = null
                )
            }
        }
    }

    fun startPasscodeAuth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val initResult = checkBoxInitializedUseCase()
            _uiState.update { it.copy(isSaving = false) }
            if (initResult.isFailure) {
                _uiState.update {
                    it.copy(errorMessage = UiText.StringResource(R.string.connect_box_admin_error_unreachable))
                }
                return@launch
            }
            val isInitialized = initResult.getOrThrow()
            val nextStep = if (!isInitialized) SetupWizardStep.SECURE_NEW_BOX else SetupWizardStep.ENTER_BOX_PASSCODE
            _uiState.update {
                it.copy(
                    wizardStep = nextStep,
                    adminPasswordInput = "",
                    adminPasswordConfirmInput = "",
                    adminAuthError = null
                )
            }
        }
    }

    fun submitCreatePasscode() {
        val password = _uiState.value.adminPasswordInput.trim()
        val confirm = _uiState.value.adminPasswordConfirmInput.trim()
        if (password.length < 8) {
            _uiState.update {
                it.copy(adminAuthError = UiText.StringResource(R.string.connect_box_admin_error_password_length))
            }
            return
        }
        if (password != confirm) {
            _uiState.update {
                it.copy(adminAuthError = UiText.StringResource(R.string.connect_box_admin_error_password_mismatch))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAdminAuthenticating = true, adminAuthError = null) }
            val setupResult = setupLocalAdminUseCase(LocalAdminCredentials(password = password))
            if (setupResult.isFailure) {
                val error = setupResult.exceptionOrNull()
                val errorUiText = when (error) {
                    is AdminAlreadyExistsException -> UiText.StringResource(R.string.connect_box_admin_error_already_exists)
                    is BoxUnreachableException -> UiText.StringResource(R.string.connect_box_admin_error_unreachable)
                    is IllegalArgumentException -> UiText.StringResource(R.string.connect_box_admin_error_password_length)
                    else -> UiText.DynamicString(error?.message ?: "Admin setup failed")
                }
                _uiState.update {
                    it.copy(
                        isAdminAuthenticating = false,
                        adminAuthError = errorUiText
                    )
                }
                return@launch
            }

            // Immediately authenticate to save token and establish active session
            val loginResult = loginLocalAdminUseCase(LocalAdminCredentials(password = password))
            if (loginResult.isFailure) {
                val error = loginResult.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isAdminAuthenticating = false,
                        adminAuthError = UiText.DynamicString(error?.message ?: "Authentication failed")
                    )
                }
                return@launch
            }

            // Commit candidate URL and flavor to DataStore now that authentication succeeded!
            val candidateUrl = _uiState.value.candidateBaseUrl
            if (candidateUrl != null) {
                appSettingsRepository.setBoxBaseUrl(candidateUrl)
                val flavor = _uiState.value.candidateFlavor
                    ?: if (_uiState.value.candidateModel?.contains("Lite", ignoreCase = true) == true ||
                        _uiState.value.candidateServiceName?.contains("Lite", ignoreCase = true) == true) "esp32" else "linux"
                appSettingsRepository.setBoxFlavor(flavor)
                appSettingsRepository.setCandidateBaseUrl(null)
            }

            _uiState.update { current ->
                current.copy(
                    isAdminAuthenticating = false,
                    isAdminAuthenticated = true,
                    adminUsername = "admin",
                    adminPasswordInput = "",
                    adminPasswordConfirmInput = "",
                    adminAuthError = null,
                    configuredBoxUrl = candidateUrl ?: current.configuredBoxUrl,
                    candidateBaseUrl = null,
                    candidateFlavor = null,
                    wizardStep = SetupWizardStep.ACTIVE_CONNECTED,
                    successMessage = UiText.StringResource(R.string.connect_box_passcode_setup_success)
                )
            }
            _events.send(ConnectBoxEvent.ConnectionSaved)
            _events.send(ConnectBoxEvent.ShowMessage(UiText.StringResource(R.string.connect_box_passcode_setup_success)))
        }
    }

    fun submitEnterPasscode() {
        val password = _uiState.value.adminPasswordInput.trim()
        if (password.isBlank()) {
            _uiState.update {
                it.copy(adminAuthError = UiText.StringResource(R.string.connect_box_admin_error_invalid_credentials))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAdminAuthenticating = true, adminAuthError = null) }
            val result = loginLocalAdminUseCase(LocalAdminCredentials(password = password))
            result.onSuccess {
                // Commit candidate URL and flavor to DataStore now that authentication succeeded!
                val candidateUrl = _uiState.value.candidateBaseUrl
                if (candidateUrl != null) {
                    appSettingsRepository.setBoxBaseUrl(candidateUrl)
                    val flavor = _uiState.value.candidateFlavor
                        ?: if (_uiState.value.candidateModel?.contains("Lite", ignoreCase = true) == true ||
                            _uiState.value.candidateServiceName?.contains("Lite", ignoreCase = true) == true) "esp32" else "linux"
                    appSettingsRepository.setBoxFlavor(flavor)
                    appSettingsRepository.setCandidateBaseUrl(null)
                }

                _uiState.update { current ->
                    current.copy(
                        isAdminAuthenticating = false,
                        isAdminAuthenticated = true,
                        adminUsername = "admin",
                        adminPasswordInput = "",
                        adminPasswordConfirmInput = "",
                        adminAuthError = null,
                        configuredBoxUrl = candidateUrl ?: current.configuredBoxUrl,
                        candidateBaseUrl = null,
                        candidateFlavor = null,
                        wizardStep = SetupWizardStep.ACTIVE_CONNECTED,
                        successMessage = UiText.StringResource(R.string.connect_box_passcode_login_success)
                    )
                }
                _events.send(ConnectBoxEvent.ConnectionSaved)
                _events.send(ConnectBoxEvent.ShowMessage(UiText.StringResource(R.string.connect_box_passcode_login_success)))
            }.onFailure { error ->
                val errorUiText = when (error) {
                    is InvalidCredentialsException -> UiText.StringResource(R.string.connect_box_passcode_incorrect)
                    is RateLimitedException -> UiText.StringResource(R.string.connect_box_admin_error_rate_limited)
                    is BoxUnreachableException -> UiText.StringResource(R.string.connect_box_admin_error_unreachable)
                    else -> UiText.DynamicString(error.message ?: "Authentication failed")
                }
                _uiState.update {
                    it.copy(
                        isAdminAuthenticating = false,
                        adminAuthError = errorUiText
                    )
                }
            }
        }
    }

    fun backFromPasscodeSetup() {
        appSettingsRepository.setCandidateBaseUrl(null)
        _uiState.update {
            it.copy(
                candidateBaseUrl = null,
                candidateServiceName = null,
                candidateModel = null,
                candidateFlavor = null,
                adminPasswordInput = "",
                adminPasswordConfirmInput = "",
                adminAuthError = null,
                wizardStep = if (it.discoveredBoxes.isNotEmpty()) {
                    SetupWizardStep.CANDIDATES_DISCOVERED
                } else if (it.configuredBoxUrl != null) {
                    SetupWizardStep.ACTIVE_CONNECTED
                } else {
                    SetupWizardStep.HARDWARE_GUIDE
                }
            )
        }
    }

    fun openChangePasscodeDialog() {
        _uiState.update {
            it.copy(
                showChangePasscodeDialog = true,
                currentPasswordInput = "",
                newPasswordInput = "",
                newPasswordConfirmInput = "",
                changePasscodeError = null,
                isChangingPasscode = false
            )
        }
    }

    fun dismissChangePasscodeDialog() {
        _uiState.update {
            it.copy(
                showChangePasscodeDialog = false,
                currentPasswordInput = "",
                newPasswordInput = "",
                newPasswordConfirmInput = "",
                changePasscodeError = null,
                isChangingPasscode = false
            )
        }
    }

    fun onCurrentPasswordChanged(value: String) {
        _uiState.update { it.copy(currentPasswordInput = value, changePasscodeError = null) }
    }

    fun onNewPasswordChanged(value: String) {
        _uiState.update { it.copy(newPasswordInput = value, changePasscodeError = null) }
    }

    fun onNewPasswordConfirmChanged(value: String) {
        _uiState.update { it.copy(newPasswordConfirmInput = value, changePasscodeError = null) }
    }

    fun submitChangePasscode() {
        val current = _uiState.value.currentPasswordInput.trim()
        val newPass = _uiState.value.newPasswordInput.trim()
        val confirm = _uiState.value.newPasswordConfirmInput.trim()

        if (current.isBlank()) {
            _uiState.update { it.copy(changePasscodeError = UiText.StringResource(R.string.connect_box_passcode_current_incorrect)) }
            return
        }
        if (newPass.length < 8) {
            _uiState.update { it.copy(changePasscodeError = UiText.StringResource(R.string.connect_box_admin_error_password_length)) }
            return
        }
        if (newPass != confirm) {
            _uiState.update { it.copy(changePasscodeError = UiText.StringResource(R.string.connect_box_admin_error_password_mismatch)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPasscode = true, changePasscodeError = null) }
            val result = changeLocalAdminPasswordUseCase(current, newPass)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isChangingPasscode = false,
                        showChangePasscodeDialog = false,
                        currentPasswordInput = "",
                        newPasswordInput = "",
                        newPasswordConfirmInput = "",
                        successMessage = UiText.StringResource(R.string.connect_box_passcode_change_success)
                    )
                }
                _events.send(ConnectBoxEvent.ShowMessage(UiText.StringResource(R.string.connect_box_passcode_change_success)))
            }.onFailure { error ->
                val errorUiText = when (error) {
                    is InvalidCredentialsException -> UiText.StringResource(R.string.connect_box_passcode_current_incorrect)
                    is com.vibedevs3.netnest.domain.auth.exception.UnauthorizedException -> UiText.StringResource(R.string.connect_box_admin_error_unauthorized)
                    is BoxUnreachableException -> UiText.StringResource(R.string.connect_box_admin_error_unreachable)
                    is IllegalArgumentException -> UiText.StringResource(R.string.connect_box_admin_error_password_length)
                    else -> UiText.DynamicString(error.message ?: "Failed to update passcode")
                }
                _uiState.update {
                    it.copy(
                        isChangingPasscode = false,
                        changePasscodeError = errorUiText
                    )
                }
            }
        }
    }

    fun disconnectBox() {
        stopDiscovery()
        viewModelScope.launch {
            logoutLocalAdminUseCase()
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            val clearResult = appSettingsRepository.clearBoxBaseUrl()
            if (clearResult.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        configuredBoxUrl = null,
                        connectionState = BoxConnectionState.NOT_CONFIGURED,
                        discoveryStatus = BoxDiscoveryStatus.IDLE,
                        wizardStep = SetupWizardStep.HARDWARE_GUIDE,
                        probeResult = null,
                        isAdminAuthenticated = false,
                        adminUsername = null,
                        showAdminAuthSheet = false,
                        successMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = UiText.DynamicString(
                            clearResult.exceptionOrNull()?.message ?: "Failed to disconnect Box"
                        )
                    )
                }
            }
        }
    }

    fun openAdminAuthSheet(mode: AdminAuthMode = AdminAuthMode.LOGIN) {
        _uiState.update {
            it.copy(
                showAdminAuthSheet = true,
                adminAuthMode = mode,
                adminPasswordInput = "",
                adminPasswordConfirmInput = "",
                adminAuthError = null
            )
        }
    }

    fun dismissAdminAuthSheet() {
        _uiState.update {
            it.copy(
                showAdminAuthSheet = false,
                adminPasswordInput = "",
                adminPasswordConfirmInput = "",
                adminAuthError = null,
                isAdminAuthenticating = false
            )
        }
    }

    fun toggleAdminAuthMode() {
        _uiState.update { current ->
            val nextMode = if (current.adminAuthMode == AdminAuthMode.LOGIN) {
                AdminAuthMode.SETUP
            } else {
                AdminAuthMode.LOGIN
            }
            current.copy(
                adminAuthMode = nextMode,
                adminPasswordInput = "",
                adminPasswordConfirmInput = "",
                adminAuthError = null
            )
        }
    }

    fun onAdminPasswordChanged(password: String) {
        _uiState.update {
            it.copy(
                adminPasswordInput = password,
                adminAuthError = null
            )
        }
    }

    fun onAdminPasswordConfirmChanged(confirm: String) {
        _uiState.update {
            it.copy(
                adminPasswordConfirmInput = confirm,
                adminAuthError = null
            )
        }
    }

    fun submitAdminAuth() {
        val currentState = _uiState.value
        val password = currentState.adminPasswordInput.trim()

        if (currentState.adminAuthMode == AdminAuthMode.SETUP) {
            val confirm = currentState.adminPasswordConfirmInput.trim()
            if (password.length < 8) {
                _uiState.update {
                    it.copy(adminAuthError = UiText.StringResource(R.string.connect_box_admin_error_password_length))
                }
                return
            }
            if (password != confirm) {
                _uiState.update {
                    it.copy(adminAuthError = UiText.StringResource(R.string.connect_box_admin_error_password_mismatch))
                }
                return
            }

            viewModelScope.launch {
                _uiState.update { it.copy(isAdminAuthenticating = true, adminAuthError = null) }
                val result = setupLocalAdminUseCase(LocalAdminCredentials(password = password))
                result.onSuccess { adminUser ->
                    _uiState.update {
                        it.copy(
                            isAdminAuthenticating = false,
                            showAdminAuthSheet = false,
                            isAdminAuthenticated = true,
                            adminUsername = adminUser.username,
                            adminPasswordInput = "",
                            adminPasswordConfirmInput = "",
                            adminAuthError = null,
                            successMessage = UiText.StringResource(R.string.connect_box_admin_success_setup)
                        )
                    }
                    _events.send(ConnectBoxEvent.ShowMessage(UiText.StringResource(R.string.connect_box_admin_success_setup)))
                }.onFailure { error ->
                    val errorUiText = when (error) {
                        is AdminAlreadyExistsException -> UiText.StringResource(R.string.connect_box_admin_error_already_exists)
                        is BoxUnreachableException -> UiText.StringResource(R.string.connect_box_admin_error_unreachable)
                        is IllegalArgumentException -> UiText.StringResource(R.string.connect_box_admin_error_password_length)
                        else -> UiText.DynamicString(error.message ?: "Admin setup failed")
                    }
                    _uiState.update {
                        it.copy(
                            isAdminAuthenticating = false,
                            adminAuthError = errorUiText
                        )
                    }
                }
            }
        } else {
            if (password.isBlank()) {
                _uiState.update {
                    it.copy(adminAuthError = UiText.StringResource(R.string.connect_box_admin_error_invalid_credentials))
                }
                return
            }

            viewModelScope.launch {
                _uiState.update { it.copy(isAdminAuthenticating = true, adminAuthError = null) }
                val result = loginLocalAdminUseCase(LocalAdminCredentials(password = password))
                result.onSuccess {
                    _uiState.update {
                        it.copy(
                            isAdminAuthenticating = false,
                            showAdminAuthSheet = false,
                            isAdminAuthenticated = true,
                            adminUsername = "admin",
                            adminPasswordInput = "",
                            adminPasswordConfirmInput = "",
                            adminAuthError = null,
                            successMessage = UiText.StringResource(R.string.connect_box_admin_success_login)
                        )
                    }
                    _events.send(ConnectBoxEvent.ShowMessage(UiText.StringResource(R.string.connect_box_admin_success_login)))
                }.onFailure { error ->
                    val errorUiText = when (error) {
                        is InvalidCredentialsException -> UiText.StringResource(R.string.connect_box_admin_error_invalid_credentials)
                        is RateLimitedException -> UiText.StringResource(R.string.connect_box_admin_error_rate_limited)
                        is BoxUnreachableException -> UiText.StringResource(R.string.connect_box_admin_error_unreachable)
                        else -> UiText.DynamicString(error.message ?: "Authentication failed")
                    }
                    _uiState.update {
                        it.copy(
                            isAdminAuthenticating = false,
                            adminAuthError = errorUiText
                        )
                    }
                }
            }
        }
    }

    fun logoutAdmin() {
        viewModelScope.launch {
            logoutLocalAdminUseCase()
            _uiState.update {
                it.copy(
                    isAdminAuthenticated = false,
                    adminUsername = null,
                    successMessage = UiText.StringResource(R.string.connect_box_admin_success_logout)
                )
            }
            _events.send(ConnectBoxEvent.ShowMessage(UiText.StringResource(R.string.connect_box_admin_success_logout)))
        }
    }

    private fun buildCandidateUrl(host: String, portStr: String): String? {
        if (host.isBlank()) return null
        val port = portStr.toIntOrNull() ?: 8000
        val rawCandidate = "http://$host:$port/api/v1/"
        return BoxUrlValidator.normalizeAndValidate(rawCandidate).getOrNull()
    }

    private fun extractHostAndPort(url: String): Pair<String, String>? {
        return try {
            val uri = URI(url)
            val host = uri.host ?: return null
            val port = if (uri.port != -1) uri.port.toString() else "8000"
            Pair(host, port)
        } catch (_: Exception) {
            null
        }
    }

    private fun isSameEndpoint(url1: String?, url2: String?): Boolean {
        if (url1.isNullOrBlank() || url2.isNullOrBlank()) return false
        val u1 = url1.trim().trimEnd('/')
        val u2 = url2.trim().trimEnd('/')
        if (u1.equals(u2, ignoreCase = true)) return true
        val p1 = extractHostAndPort(url1)
        val p2 = extractHostAndPort(url2)
        return p1 != null && p2 != null && p1.first.equals(p2.first, ignoreCase = true) && p1.second == p2.second
    }

    private fun BoxHealth.toUiModel(): ConnectionProbeUiModel {
        val isApiUp = api.equals("up", ignoreCase = true) || api.equals("ok", ignoreCase = true) || api.equals("healthy", ignoreCase = true)
        val isDnsUp = isDnsEngineActive
        return ConnectionProbeUiModel(
            isHealthy = isHealthy,
            isDnsActive = isDnsUp,
            statusText = if (isHealthy) "Ready & Protected" else "Degraded",
            apiStatus = if (isApiUp) "Operational" else "Unreachable",
            dnsEngineStatus = if (isDnsUp) "Filtering Active" else "Engine Offline"
        )
    }

    fun setHardwareTab(tab: ApplianceHardwareTab) {
        _uiState.update { it.copy(selectedHardwareTab = tab) }
    }

    /**
     * Starts the NetNest Lite setup flow: joins the appliance's setup hotspot,
     * verifies the box answers there, then presents the home Wi-Fi + parent
     * passcode form.
     *
     * Joining the hotspot in-app is what makes the Lite reachable at all — a
     * box that has never been provisioned only exists as an isolated access
     * point that is invisible from the home network.
     */
    fun startLiteSetup() {
        stopDiscovery()
        val apBaseUrl = liteSetupNetworkController.setupAccessPointBaseUrl()
        _uiState.update {
            it.copy(
                wizardStep = SetupWizardStep.PROVISION_LITE_WIFI,
                showLiteWifiModal = false,
                candidateBaseUrl = apBaseUrl,
                candidateFlavor = "esp32",
                candidateServiceName = "NetNest Lite",
                candidateModel = "NetNest Lite",
                selectedWifiSsid = "",
                wifiPasswordInput = "",
                liteAdminPasscode = "",
                liteAdminPasscodeConfirm = "",
                wifiProvisioningError = null,
                wifiProvisioningSuccess = false,
                liteHandOffError = null,
                liteHandOffStep = 1,
                liteHandOffElapsedSec = 0,
                isJoiningSetupAccessPoint = true,
                isSetupAccessPointJoined = false
            )
        }

        viewModelScope.launch {
            val joinResult = liteSetupNetworkController.joinSetupAccessPoint()
            if (joinResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isJoiningSetupAccessPoint = false,
                        isSetupAccessPointJoined = false,
                        wifiProvisioningError = UiText.StringResource(R.string.connect_box_lite_error_setup_network)
                    )
                }
                return@launch
            }

            appSettingsRepository.setCandidateBaseUrl(apBaseUrl)
            val probe = probeBoxHealthUseCase(apBaseUrl)
            _uiState.update {
                it.copy(
                    isJoiningSetupAccessPoint = false,
                    isSetupAccessPointJoined = probe.isSuccess,
                    wifiProvisioningError = if (probe.isSuccess) {
                        null
                    } else {
                        UiText.StringResource(R.string.connect_box_lite_error_setup_network)
                    },
                    connectionState = if (probe.isSuccess) {
                        BoxConnectionState.REACHABLE
                    } else {
                        BoxConnectionState.UNREACHABLE
                    },
                    probeResult = probe.getOrNull()?.toUiModel()
                )
            }
            if (probe.isSuccess) {
                fetchAvailableWifiNetworks()
            }
        }
    }

    fun dismissLiteWifiSetupModal() {
        handOffJob?.cancel()
        handOffJob = null
        if (!_uiState.value.isProvisioningWifi) {
            liteSetupNetworkController.releaseSetupAccessPoint()
            appSettingsRepository.setCandidateBaseUrl(null)
            _uiState.update {
                it.copy(
                    wizardStep = SetupWizardStep.HARDWARE_GUIDE,
                    showLiteWifiModal = false,
                    candidateBaseUrl = null,
                    candidateFlavor = null,
                    isJoiningSetupAccessPoint = false,
                    isSetupAccessPointJoined = false,
                    wifiProvisioningError = null,
                    liteHandOffError = null
                )
            }
        }
    }

    fun fetchAvailableWifiNetworks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningWifi = true, wifiProvisioningError = null) }
            val result = scanWifiUseCase()
            result.onSuccess { networks ->
                _uiState.update {
                    it.copy(
                        isScanningWifi = false,
                        availableWifiNetworks = networks,
                        selectedWifiSsid = it.selectedWifiSsid.ifBlank { networks.firstOrNull()?.ssid.orEmpty() }
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isScanningWifi = false,
                        wifiProvisioningError = UiText.DynamicString(error.message ?: "Failed to scan Wi-Fi")
                    )
                }
            }
        }
    }

    fun onSelectedWifiSsidChanged(ssid: String) {
        _uiState.update { it.copy(selectedWifiSsid = ssid, wifiProvisioningError = null) }
    }

    fun onWifiPasswordChanged(password: String) {
        _uiState.update { it.copy(wifiPasswordInput = password, wifiProvisioningError = null) }
    }

    fun onLiteAdminPasscodeChanged(passcode: String) {
        _uiState.update { it.copy(liteAdminPasscode = passcode, wifiProvisioningError = null) }
    }

    fun onLiteAdminPasscodeConfirmChanged(confirm: String) {
        _uiState.update { it.copy(liteAdminPasscodeConfirm = confirm, wifiProvisioningError = null) }
    }

    private var handOffJob: Job? = null

    fun provisionLiteWifiAndPasscode() {
        val currentState = _uiState.value
        val ssid = currentState.selectedWifiSsid.trim()
        val wifiPassword = currentState.wifiPasswordInput
        val passcode = currentState.liteAdminPasscode.trim()
        val passcodeConfirm = currentState.liteAdminPasscodeConfirm.trim()

        if (!currentState.isSetupAccessPointJoined) {
            // The appliance is only reachable through its own hotspot.
            _uiState.update {
                it.copy(wifiProvisioningError = UiText.StringResource(R.string.connect_box_lite_error_setup_network))
            }
            return
        }
        if (ssid.isBlank()) {
            _uiState.update {
                it.copy(wifiProvisioningError = UiText.StringResource(R.string.connect_box_lite_error_select_wifi))
            }
            return
        }
        if (passcode.length < 8) {
            _uiState.update {
                it.copy(wifiProvisioningError = UiText.StringResource(R.string.connect_box_admin_error_password_length))
            }
            return
        }
        if (passcode != passcodeConfirm) {
            _uiState.update {
                it.copy(wifiProvisioningError = UiText.StringResource(R.string.connect_box_admin_error_password_mismatch))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isProvisioningWifi = true, wifiProvisioningError = null) }

            // 1. Setup local admin passcode on the appliance
            val setupResult = setupLocalAdminUseCase(LocalAdminCredentials(password = passcode))
            if (setupResult.isFailure && setupResult.exceptionOrNull() !is AdminAlreadyExistsException) {
                val error = setupResult.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isProvisioningWifi = false,
                        wifiProvisioningError = UiText.DynamicString(error?.message ?: "Failed to secure appliance")
                    )
                }
                return@launch
            }

            // 2. Provision target Wi-Fi credentials to ESP32
            val wifiResult = configureWifiUseCase(ssid, wifiPassword)
            if (wifiResult.isFailure) {
                val error = wifiResult.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isProvisioningWifi = false,
                        wifiProvisioningError = UiText.DynamicString(error?.message ?: "Failed to save Wi-Fi credentials")
                    )
                }
                return@launch
            }

            // 3. The appliance now reboots onto the home network. Hand the phone
            //    back as well, and remember the home network so Android re-joins it
            //    automatically instead of stranding the parent on the setup hotspot.
            liteSetupNetworkController.suggestHomeNetwork(ssid, wifiPassword)
            appSettingsRepository.setCandidateBaseUrl(null)
            liteSetupNetworkController.releaseSetupAccessPoint()

            // 4. Launch Network Hand-Off to find NetNest Lite on the home LAN
            startLiteHandOff(targetSsid = ssid, passcode = passcode)
        }
    }

    fun retryLiteHandOff() {
        val currentState = _uiState.value
        val ssid = currentState.selectedWifiSsid.trim()
        val passcode = currentState.liteAdminPasscode.trim()
        if (ssid.isNotBlank() && passcode.isNotBlank()) {
            startLiteHandOff(targetSsid = ssid, passcode = passcode)
        }
    }

    fun startLiteHandOff(targetSsid: String, passcode: String) {
        handOffJob?.cancel()
        _uiState.update {
            it.copy(
                wizardStep = SetupWizardStep.LITE_CONNECTING_WAIT,
                isProvisioningWifi = false,
                wifiProvisioningSuccess = true,
                liteHandOffStep = 1,
                liteHandOffElapsedSec = 0,
                liteHandOffError = null
            )
        }

        handOffJob = viewModelScope.launch {
            val ticker = launch {
                for (second in 1..MAX_HANDOFF_TICK_SECONDS) {
                    delay(1_000)
                    _uiState.update { it.copy(liteHandOffElapsedSec = second) }
                }
            }

            try {
                // Step 1: the phone has to leave the setup hotspot and return home.
                _uiState.update { it.copy(liteHandOffStep = 1) }
                val onHomeNetwork = liteSetupNetworkController.awaitHomeNetwork(HOME_NETWORK_WAIT_MS)
                if (!onHomeNetwork) {
                    _uiState.update {
                        it.copy(
                            liteHandOffError = UiText.StringResource(
                                R.string.connect_box_lite_handoff_no_home_wifi
                            )
                        )
                    }
                    return@launch
                }

                // Step 2: the appliance is rebooting onto the home network.
                _uiState.update { it.copy(liteHandOffStep = 2) }
                delay(3_000)

                // Step 3: locate the freshly provisioned box on the LAN. This does
                // not trust mDNS alone: the locator verifies /system/info reports an
                // ESP32 appliance that is no longer in setup mode.
                val excluded = _uiState.value.configuredBoxUrl?.let { setOf(it) } ?: emptySet()
                val located = liteBoxLocator.locateProvisionedLite(
                    excludeBaseUrls = excluded,
                    timeoutMs = LITE_HANDOFF_TIMEOUT_MS
                )
                val box = located.getOrNull()
                if (box == null) {
                    _uiState.update {
                        it.copy(
                            liteHandOffError = UiText.StringResource(
                                R.string.connect_box_lite_handoff_timeout
                            )
                        )
                    }
                    return@launch
                }

                _uiState.update { it.copy(liteHandOffStep = 3, liteHandOffError = null) }
                appSettingsRepository.setCandidateBaseUrl(box.baseUrl)

                // The box may still be settling; retry the login a few times.
                var loginResult = loginLocalAdminUseCase(LocalAdminCredentials(password = passcode))
                var attempts = 1
                while (loginResult.isFailure && attempts < LOGIN_RETRY_ATTEMPTS) {
                    delay(LOGIN_RETRY_DELAY_MS)
                    attempts += 1
                    loginResult = loginLocalAdminUseCase(LocalAdminCredentials(password = passcode))
                }

                if (loginResult.isFailure) {
                    // The box is reachable but the passcode was rejected. Let the
                    // parent enter it manually rather than failing the whole setup.
                    val error = loginResult.exceptionOrNull()
                    _uiState.update { current ->
                        current.copy(
                            candidateBaseUrl = box.baseUrl,
                            candidateServiceName = box.serviceName,
                            candidateModel = box.model,
                            candidateFlavor = "esp32",
                            connectionState = BoxConnectionState.REACHABLE,
                            wizardStep = SetupWizardStep.ENTER_BOX_PASSCODE,
                            adminPasswordInput = "",
                            adminPasswordConfirmInput = "",
                            adminAuthError = when (error) {
                                is InvalidCredentialsException -> UiText.StringResource(
                                    R.string.connect_box_admin_error_invalid_credentials
                                )
                                is RateLimitedException -> UiText.StringResource(
                                    R.string.connect_box_admin_error_rate_limited
                                )
                                is BoxUnreachableException -> UiText.StringResource(
                                    R.string.connect_box_admin_error_unreachable
                                )
                                else -> UiText.StringResource(R.string.connect_box_lite_handoff_timeout)
                            }
                        )
                    }
                    return@launch
                }

                val saveResult = appSettingsRepository.setBoxBaseUrl(box.baseUrl)
                if (saveResult.isFailure) {
                    _uiState.update {
                        it.copy(
                            liteHandOffError = UiText.DynamicString(
                                saveResult.exceptionOrNull()?.message
                                    ?: "Failed to save the NetNest Lite connection"
                            )
                        )
                    }
                    return@launch
                }

                appSettingsRepository.setBoxFlavor("esp32")
                appSettingsRepository.setCandidateBaseUrl(null)
                _uiState.update { current ->
                    current.copy(
                        configuredBoxUrl = box.baseUrl,
                        candidateBaseUrl = null,
                        candidateFlavor = null,
                        isSetupAccessPointJoined = false,
                        connectionState = BoxConnectionState.REACHABLE,
                        wizardStep = SetupWizardStep.ACTIVE_CONNECTED,
                        successMessage = UiText.StringResource(R.string.connect_box_passcode_setup_success)
                    )
                }
                _events.send(ConnectBoxEvent.ConnectionSaved)
                _events.send(
                    ConnectBoxEvent.ShowMessage(
                        UiText.StringResource(R.string.connect_box_passcode_setup_success)
                    )
                )
            } finally {
                ticker.cancel()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        appSettingsRepository.setCandidateBaseUrl(null)
        liteSetupNetworkController.releaseSetupAccessPoint()
        discoveryJob?.cancel()
        probeJob?.cancel()
        handOffJob?.cancel()
    }

    private companion object {
        const val HOME_NETWORK_WAIT_MS = 30_000L
        const val LITE_HANDOFF_TIMEOUT_MS = 60_000L
        const val LOGIN_RETRY_ATTEMPTS = 3
        const val LOGIN_RETRY_DELAY_MS = 2_000L
        const val MAX_HANDOFF_TICK_SECONDS = 95
    }
}
