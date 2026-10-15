package com.vibedevs3.netnest.feature.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DevicesViewModel @Inject constructor(
    private val deviceRepository: DeviceRepository,
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DevicesUiState())
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    private val _events = Channel<DevicesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeBoxConnection()
        observePersistedDevices()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConnected = !configuredUrl.isNullOrBlank()
                _uiState.update { it.copy(isBoxConnected = isConnected) }

                if (isConnected) {
                    refreshDevices(isInitial = true)
                }
            }
        }
    }

    private fun observePersistedDevices() {
        viewModelScope.launch {
            deviceRepository.observeDevices().collect { domainDevices ->
                val uiModels = domainDevices.map { it.toUiModel() }
                _uiState.update {
                    it.copy(
                        devices = uiModels,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun refreshDevices(isInitial: Boolean = false) {
        if (!_uiState.value.isBoxConnected) return

        viewModelScope.launch {
            _uiState.update {
                if (isInitial && it.devices.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }

            val syncResult = deviceRepository.syncDevices()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = if (syncResult.isFailure && !isInitial) {
                        UiText.StringResource(R.string.devices_error_sync_failed)
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun onConnectBoxClicked() {
        viewModelScope.launch {
            _events.send(DevicesEvent.NavigateToConnectBox)
        }
    }

    private fun Device.toUiModel(): DeviceUiModel {
        return DeviceUiModel(
            id = id,
            name = name.ifBlank { "Unknown Device" },
            ipAddress = ipAddress ?: "IP Pending",
            macAddress = networkIdentifier,
            isOnline = enabled,
            isBlocked = overridePolicyId != null,
            assignedProfileName = profileId?.let { "Profile #$it" }
        )
    }
}
