package com.vibedevs3.netnest.feature.settings.boxprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.usecase.ChangeLocalAdminPasswordUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.domain.health.usecase.FactoryResetBoxUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetFilteringStatusUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.SetFilteringStatusUseCase
import com.vibedevs3.netnest.feature.settings.model.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BoxProfileViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val probeBoxHealthUseCase: ProbeBoxHealthUseCase,
    private val getSystemInfoUseCase: GetSystemInfoUseCase,
    private val getFilteringStatusUseCase: GetFilteringStatusUseCase,
    private val setFilteringStatusUseCase: SetFilteringStatusUseCase,
    private val changeLocalAdminPasswordUseCase: ChangeLocalAdminPasswordUseCase,
    private val logoutLocalAdminUseCase: LogoutLocalAdminUseCase,
    private val factoryResetBoxUseCase: FactoryResetBoxUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BoxProfileUiState())
    val uiState: StateFlow<BoxProfileUiState> = _uiState.asStateFlow()

    init {
        observeBoxBaseUrl()
    }

    private fun observeBoxBaseUrl() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val baseUrl = result.getOrNull()
                if (baseUrl.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isBoxConnected = false,
                            isBoxReachable = false,
                            isLoading = false,
                            isRefreshing = false,
                            boxBaseUrl = null,
                            boxName = null,
                            boxModel = null,
                            firmwareVersion = null,
                            lanIp = null,
                            dnsPort = null,
                            health = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isBoxConnected = true,
                            boxBaseUrl = baseUrl
                        )
                    }
                    probeHealth(baseUrl, isPullToRefresh = false)
                }
            }
        }
    }

    fun loadBoxProfile(isPullToRefresh: Boolean = false) {
        val currentUrl = _uiState.value.boxBaseUrl ?: return
        probeHealth(currentUrl, isPullToRefresh)
    }

    private fun probeHealth(baseUrl: String, isPullToRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                if (isPullToRefresh) it.copy(isRefreshing = true) else it.copy(isLoading = true)
            }
            val startTime = System.currentTimeMillis()
            val healthResult = probeBoxHealthUseCase(baseUrl)
            val latency = System.currentTimeMillis() - startTime

            healthResult.fold(
                onSuccess = { boxHealth ->
                    val systemInfo = getSystemInfoUseCase().getOrNull()
                    val uiModel = boxHealth.toUiModel(
                        boxBaseUrl = baseUrl,
                        latencyMs = latency,
                        timestampMillis = System.currentTimeMillis()
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isBoxConnected = true,
                            isBoxReachable = true,
                            health = uiModel,
                            isFilteringEnabled = boxHealth.filteringEnabled,
                            boxName = systemInfo?.boxName,
                            boxModel = systemInfo?.boxModel,
                            firmwareVersion = systemInfo?.firmwareVersion,
                            lanIp = systemInfo?.lanIp?.takeIf { ip -> ip.isNotBlank() }
                                ?: BoxUrlValidator.hostOnly(baseUrl),
                            dnsPort = systemInfo?.dnsPort,
                            errorMessage = null
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isBoxReachable = false,
                            errorMessage = null
                        )
                    }
                }
            )
        }
    }

    fun toggleGlobalFiltering(enabled: Boolean) {
        if (_uiState.value.isTogglingFiltering) return

        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingFiltering = true) }
            val result = setFilteringStatusUseCase(enabled)

            result.fold(
                onSuccess = { updatedStatus ->
                    _uiState.update {
                        it.copy(
                            isFilteringEnabled = updatedStatus,
                            isTogglingFiltering = false,
                            errorMessage = null
                        )
                    }
                    // Refresh health probe to keep diagnostics in sync
                    val currentUrl = _uiState.value.boxBaseUrl
                    if (currentUrl != null) {
                        probeHealth(currentUrl, isPullToRefresh = false)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isTogglingFiltering = false,
                            errorMessage = error.localizedMessage ?: "Failed to update global filtering"
                        )
                    }
                }
            )
        }
    }

    fun toggleSmartDhcp(enabled: Boolean) {
        if (_uiState.value.isTogglingDhcp) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingDhcp = true) }
            _uiState.update {
                it.copy(
                    isSmartDhcpEnabled = enabled,
                    isTogglingDhcp = false,
                    userMessage = if (enabled) "Smart DHCP Takeover activated" else "Smart DHCP disabled"
                )
            }
        }
    }

    fun openChangePasscodeDialog() {
        _uiState.update { it.copy(isChangePasscodeDialogOpen = true, errorMessage = null) }
    }

    fun dismissChangePasscodeDialog() {
        _uiState.update { it.copy(isChangePasscodeDialogOpen = false, isChangingPasscode = false) }
    }

    fun changePasscode(current: String, new: String, confirm: String, successMessage: String) {
        if (current.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Current passcode is required") }
            return
        }
        if (new.length < 8) {
            _uiState.update { it.copy(errorMessage = "New passcode must be at least 8 characters") }
            return
        }
        if (new != confirm) {
            _uiState.update { it.copy(errorMessage = "New passcodes do not match") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPasscode = true, errorMessage = null) }
            val result = changeLocalAdminPasswordUseCase(current, new)

            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isChangingPasscode = false,
                            isChangePasscodeDialogOpen = false,
                            userMessage = successMessage,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isChangingPasscode = false,
                            errorMessage = error.localizedMessage ?: "Failed to change passcode"
                        )
                    }
                }
            )
        }
    }

    fun openUnpairDialog() {
        _uiState.update { it.copy(isUnpairDialogOpen = true) }
    }

    fun dismissUnpairDialog() {
        _uiState.update { it.copy(isUnpairDialogOpen = false, isUnpairing = false) }
    }

    fun unpairBox() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUnpairing = true) }
            logoutLocalAdminUseCase()
            appSettingsRepository.clearBoxBaseUrl()
            _uiState.update {
                it.copy(
                    isUnpairing = false,
                    isUnpairDialogOpen = false,
                    isBoxConnected = false,
                    sessionTerminated = true
                )
            }
        }
    }

    fun disconnectSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDisconnecting = true) }
            logoutLocalAdminUseCase()
            _uiState.update {
                it.copy(
                    isDisconnecting = false,
                    sessionTerminated = true
                )
            }
        }
    }

    fun openFactoryResetDialog() {
        _uiState.update { it.copy(isFactoryResetDialogOpen = true) }
    }

    fun dismissFactoryResetDialog() {
        _uiState.update { it.copy(isFactoryResetDialogOpen = false, isFactoryResetting = false) }
    }

    fun factoryResetBox() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFactoryResetting = true) }
            val result = factoryResetBoxUseCase()
            result.fold(
                onSuccess = {
                    logoutLocalAdminUseCase()
                    appSettingsRepository.clearBoxBaseUrl()
                    _uiState.update {
                        it.copy(
                            isFactoryResetting = false,
                            isFactoryResetDialogOpen = false,
                            isBoxConnected = false,
                            sessionTerminated = true
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isFactoryResetting = false,
                            isFactoryResetDialogOpen = false,
                            errorMessage = error.localizedMessage ?: "Factory reset failed"
                        )
                    }
                }
            )
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
