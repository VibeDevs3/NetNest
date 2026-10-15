package com.vibedevs3.netnest.feature.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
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
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConnectBoxUiState())
    val uiState: StateFlow<ConnectBoxUiState> = _uiState.asStateFlow()

    private val _events = Channel<ConnectBoxEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeConfiguredBox()
    }

    private fun observeConfiguredBox() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                _uiState.update { state ->
                    val newState = state.copy(configuredBoxUrl = configuredUrl)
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
            }
        }
    }

    private fun extractHostAndPort(url: String): Pair<String, String>? {
        return try {
            val uri = URI(if (url.contains("://")) url else "http://$url")
            val host = uri.host ?: return null
            val port = if (uri.port != -1) uri.port.toString() else "8000"
            Pair(host, port)
        } catch (e: Exception) {
            null
        }
    }

    fun onHostChanged(host: String) {
        _uiState.update { it.copy(hostInput = host, errorMessage = null, successMessage = null) }
    }

    fun onPortChanged(port: String) {
        _uiState.update { it.copy(portInput = port, errorMessage = null, successMessage = null) }
    }

    fun testConnection() {
        val candidate = buildCandidateUrl() ?: return

        _uiState.update {
            it.copy(
                isTesting = true,
                errorMessage = null,
                successMessage = null,
                probeResult = null
            )
        }

        viewModelScope.launch {
            val result = probeBoxHealthUseCase(candidate)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { health ->
                        val probeUi = mapToUiModel(health)
                        val successRes = if (health.isHealthy) {
                            R.string.connect_box_status_healthy
                        } else {
                            R.string.connect_box_status_degraded
                        }
                        state.copy(
                            isTesting = false,
                            probeResult = probeUi,
                            successMessage = UiText.StringResource(successRes)
                        )
                    },
                    onFailure = { error ->
                        state.copy(
                            isTesting = false,
                            errorMessage = UiText.StringResource(R.string.connect_box_error_unreachable)
                        )
                    }
                )
            }
        }
    }

    fun saveAndConnect() {
        val candidate = buildCandidateUrl() ?: return

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            // Validate and probe reachability before persisting
            val probeResult = probeBoxHealthUseCase(candidate)
            if (probeResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = UiText.StringResource(R.string.connect_box_error_unreachable)
                    )
                }
                return@launch
            }

            // Save candidate URL to DataStore
            val normalizedUrl = BoxUrlValidator.normalizeAndValidate(candidate).getOrThrow()
            val saveResult = appSettingsRepository.setBoxBaseUrl(normalizedUrl)

            _uiState.update { state ->
                saveResult.fold(
                    onSuccess = {
                        state.copy(
                            isSaving = false,
                            configuredBoxUrl = normalizedUrl,
                            successMessage = UiText.StringResource(R.string.connect_box_status_healthy)
                        )
                    },
                    onFailure = { error ->
                        state.copy(
                            isSaving = false,
                            errorMessage = UiText.DynamicString(error.localizedMessage ?: "Failed to save configuration")
                        )
                    }
                )
            }

            if (saveResult.isSuccess) {
                _events.send(ConnectBoxEvent.ConnectionSaved)
            }
        }
    }

    fun disconnectBox() {
        viewModelScope.launch {
            appSettingsRepository.clearBoxBaseUrl()
            _uiState.update {
                it.copy(
                    configuredBoxUrl = null,
                    probeResult = null,
                    successMessage = null
                )
            }
        }
    }

    private fun buildCandidateUrl(): String? {
        val host = _uiState.value.hostInput.trim()
        val port = _uiState.value.portInput.trim()

        if (host.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = UiText.StringResource(R.string.connect_box_error_invalid_url))
            }
            return null
        }

        val raw = if (port.isNotBlank()) "$host:$port" else host
        val validation = BoxUrlValidator.normalizeAndValidate(raw)
        if (validation.isFailure) {
            _uiState.update {
                it.copy(errorMessage = UiText.StringResource(R.string.connect_box_error_invalid_url))
            }
            return null
        }
        return validation.getOrNull()
    }

    private fun mapToUiModel(health: BoxHealth): ConnectionProbeUiModel {
        return ConnectionProbeUiModel(
            isHealthy = health.isHealthy,
            isDnsActive = health.isDnsEngineActive,
            statusText = health.status,
            apiStatus = health.api,
            dnsEngineStatus = health.dnsEngine
        )
    }
}
