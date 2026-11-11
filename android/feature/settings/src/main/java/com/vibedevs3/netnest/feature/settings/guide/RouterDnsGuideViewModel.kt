package com.vibedevs3.netnest.feature.settings.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.domain.health.usecase.DiagnoseDnsHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RouterDnsGuideUiState(
    val boxIpAddress: String = "",
    val gatewayIp: String = "",
    val routerBrand: String? = null,
    val dnsPort: Int = 53,
    val isBoxConfigured: Boolean = false,
    val completedSteps: Set<Int> = emptySet(),
    val isVerifyingDns: Boolean = false,
    val isDnsActive: Boolean? = null,
    val verificationErrorMessage: String? = null
)

@HiltViewModel
class RouterDnsGuideViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val probeBoxHealthUseCase: ProbeBoxHealthUseCase,
    private val diagnoseDnsHealthUseCase: DiagnoseDnsHealthUseCase,
    private val getSystemInfoUseCase: GetSystemInfoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RouterDnsGuideUiState())
    val uiState: StateFlow<RouterDnsGuideUiState> = _uiState.asStateFlow()

    init {
        observeBoxConnection()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val url = result.getOrNull()
                if (!url.isNullOrBlank()) {
                    val info = getSystemInfoUseCase().getOrNull()
                    val extractedIp = info?.lanIp?.takeIf { it.isNotBlank() }
                        ?: BoxUrlValidator.hostOnly(url).orEmpty()
                    _uiState.update {
                        it.copy(
                            boxIpAddress = extractedIp,
                            dnsPort = info?.dnsPort ?: 53,
                            isBoxConfigured = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            boxIpAddress = "",
                            isBoxConfigured = false
                        )
                    }
                }
                detectGateway(url)
            }
        }
    }

    private suspend fun detectGateway(expectedBoxUrl: String?) {
        try {
            val report = diagnoseDnsHealthUseCase(expectedBoxUrl)
            _uiState.update { current ->
                current.copy(
                    gatewayIp = report.gatewayIp.orEmpty(),
                    routerBrand = if (report.detectedRouterBrand != RouterBrand.GENERIC) {
                        report.detectedRouterBrand.displayName
                    } else null
                )
            }
        } catch (_: Exception) {
            // Non-fatal, retain default gateway
        }
    }

    fun toggleStepCompleted(stepNumber: Int) {
        _uiState.update { current ->
            val updated = if (current.completedSteps.contains(stepNumber)) {
                current.completedSteps - stepNumber
            } else {
                current.completedSteps + stepNumber
            }
            current.copy(completedSteps = updated)
        }
    }

    fun verifyDnsEnforcement() {
        val boxIp = _uiState.value.boxIpAddress
        if (boxIp.isBlank()) {
            _uiState.update {
                it.copy(
                    isVerifyingDns = false,
                    isDnsActive = false,
                    verificationErrorMessage = "No NetNest Box connected to verify"
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isVerifyingDns = true,
                    verificationErrorMessage = null
                )
            }

            val probeUrl = "http://$boxIp:8000"
            val result = probeBoxHealthUseCase(probeUrl)

            if (result.isSuccess) {
                val health = result.getOrThrow()
                val isDnsOk = health.isDnsEngineActive
                _uiState.update {
                    it.copy(
                        isVerifyingDns = false,
                        isDnsActive = isDnsOk,
                        verificationErrorMessage = if (!isDnsOk) {
                            "DNS Engine reported inactive status: ${health.dnsEngine}"
                        } else null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isVerifyingDns = false,
                        isDnsActive = false,
                        verificationErrorMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Could not reach NetNest DNS engine"
                    )
                }
            }
        }
    }
}
