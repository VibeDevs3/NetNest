package com.vibedevs3.netnest.feature.settings.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RouterDnsGuideUiState(
    val boxIpAddress: String = "192.168.0.171",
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
    private val probeBoxHealthUseCase: ProbeBoxHealthUseCase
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
                    val extractedIp = url
                        .removePrefix("http://")
                        .removePrefix("https://")
                        .substringBefore(":")
                        .trimEnd('/')
                    _uiState.update {
                        it.copy(
                            boxIpAddress = extractedIp,
                            isBoxConfigured = true
                        )
                    }
                } else {
                    _uiState.update { it.copy(isBoxConfigured = false) }
                }
            }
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
        val url = _uiState.value.boxIpAddress
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isVerifyingDns = true,
                    verificationErrorMessage = null
                )
            }

            val probeUrl = "http://${_uiState.value.boxIpAddress}:8000"
            val result = probeBoxHealthUseCase(probeUrl)

            if (result.isSuccess) {
                val health = result.getOrThrow()
                val isDnsOk = health.isDnsEngineActive
                _uiState.update {
                    it.copy(
                        isVerifyingDns = false,
                        isDnsActive = isDnsOk,
                        verificationErrorMessage = if (!isDnsOk) "DNS Engine reported inactive status: ${health.dnsEngine}" else null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isVerifyingDns = false,
                        isDnsActive = false,
                        verificationErrorMessage = result.exceptionOrNull()?.localizedMessage ?: "Could not reach NetNest DNS engine"
                    )
                }
            }
        }
    }
}
