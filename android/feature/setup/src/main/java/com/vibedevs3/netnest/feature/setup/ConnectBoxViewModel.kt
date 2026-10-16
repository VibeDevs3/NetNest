package com.vibedevs3.netnest.feature.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.repository.DiscoveryState
import com.vibedevs3.netnest.domain.health.usecase.DiscoverBoxesUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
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
    private val appSettingsRepository: AppSettingsRepository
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
                    val newState = state.copy(
                        configuredBoxUrl = configuredUrl,
                        connectionState = newConnectionState,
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
                } else if (!hasInitiatedInitialDiscovery) {
                    hasInitiatedInitialDiscovery = true
                    startDiscovery()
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

    fun startDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    hasScanned = false,
                    discoveryStatus = BoxDiscoveryStatus.SCANNING,
                    discoveryErrorMessage = null,
                    errorMessage = null
                )
            }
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
                                    isVerified = box.isVerified
                                )
                            }
                        val status = if (boxUiModels.isNotEmpty()) {
                            BoxDiscoveryStatus.COMPLETED_WITH_RESULTS
                        } else {
                            BoxDiscoveryStatus.COMPLETED_NO_RESULTS
                        }
                        _uiState.update {
                            it.copy(
                                isScanning = false,
                                hasScanned = true,
                                discoveryStatus = status,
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
                                discoveryErrorMessage = UiText.DynamicString(state.message)
                            )
                        }
                    }
                }
            }
        }
    }

    fun startDiscoveryForAnotherBox() {
        _uiState.update {
            it.copy(
                discoveredBoxes = emptyList(),
                discoveryErrorMessage = null
            )
        }
        startDiscovery()
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        _uiState.update {
            it.copy(
                isScanning = false,
                hasScanned = true,
                discoveryStatus = BoxDiscoveryStatus.CANCELLED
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
            // Real health probe before persisting connection
            val probeResult = probeBoxHealthUseCase(box.baseUrl)
            if (probeResult.isFailure || !(probeResult.getOrThrow().isHealthy)) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        selectedBox = null,
                        errorMessage = UiText.StringResource(R.string.connect_box_error_unreachable)
                    )
                }
                return@launch
            }

            val health = probeResult.getOrThrow()
            val saveResult = appSettingsRepository.setBoxBaseUrl(box.baseUrl)
            if (saveResult.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        selectedBox = null,
                        configuredBoxUrl = box.baseUrl,
                        connectionState = BoxConnectionState.REACHABLE,
                        probeResult = health.toUiModel(),
                        discoveredBoxes = current.discoveredBoxes.filterNot { isSameEndpoint(it.baseUrl, box.baseUrl) },
                        successMessage = UiText.StringResource(R.string.connect_box_status_healthy)
                    )
                }
                _events.send(ConnectBoxEvent.ConnectionSaved)
            } else {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        selectedBox = null,
                        errorMessage = UiText.DynamicString(
                            saveResult.exceptionOrNull()?.message ?: "Failed to save Box connection"
                        )
                    )
                }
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
            val saveResult = appSettingsRepository.setBoxBaseUrl(candidateUrl)
            if (saveResult.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        isSaving = false,
                        configuredBoxUrl = candidateUrl,
                        connectionState = BoxConnectionState.REACHABLE,
                        probeResult = health.toUiModel(),
                        discoveredBoxes = current.discoveredBoxes.filterNot { isSameEndpoint(it.baseUrl, candidateUrl) },
                        successMessage = UiText.StringResource(R.string.connect_box_status_healthy)
                    )
                }
                _events.send(ConnectBoxEvent.ConnectionSaved)
            } else {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = UiText.DynamicString(
                            saveResult.exceptionOrNull()?.message ?: "Failed to save Box connection"
                        )
                    )
                }
            }
        }
    }

    fun disconnectBox() {
        stopDiscovery()
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            val clearResult = appSettingsRepository.clearBoxBaseUrl()
            if (clearResult.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        configuredBoxUrl = null,
                        connectionState = BoxConnectionState.NOT_CONFIGURED,
                        probeResult = null,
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
}
