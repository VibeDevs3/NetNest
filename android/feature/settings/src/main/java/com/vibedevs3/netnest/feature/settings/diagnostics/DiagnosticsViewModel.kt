package com.vibedevs3.netnest.feature.settings.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.feature.settings.model.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val probeBoxHealthUseCase: ProbeBoxHealthUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    init {
        observeBoxConnection()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val url = result.getOrNull()
                val isConnected = !url.isNullOrBlank()
                _uiState.update { current ->
                    current.copy(
                        isBoxConnected = isConnected,
                        isBoxReachable = if (isConnected) current.isBoxReachable else false,
                        configuredBoxUrl = url
                    )
                }
                if (isConnected) {
                    loadDiagnostics(isPullToRefresh = false)
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun loadDiagnostics(isPullToRefresh: Boolean = false) {
        val url = _uiState.value.configuredBoxUrl ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isPullToRefresh && it.health == null,
                    isRefreshing = isPullToRefresh,
                    errorMessage = null
                )
            }

            val startTime = System.currentTimeMillis()
            val result = probeBoxHealthUseCase(url)
            val latencyMs = System.currentTimeMillis() - startTime
            val now = System.currentTimeMillis()

            if (result.isSuccess) {
                val domainHealth = result.getOrThrow()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isBoxReachable = true,
                        health = domainHealth.toUiModel(
                            boxBaseUrl = url,
                            latencyMs = latencyMs,
                            timestampMillis = now
                        ),
                        errorMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isBoxReachable = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to connect to NetNest Box"
                    )
                }
            }
        }
    }
}
