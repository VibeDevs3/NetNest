package com.vibedevs3.netnest.feature.settings.diagnostics

import com.vibedevs3.netnest.feature.settings.model.BoxHealthUiModel

data class DiagnosticsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isBoxConnected: Boolean = false,
    val isBoxReachable: Boolean = false,
    val configuredBoxUrl: String? = null,
    val health: BoxHealthUiModel? = null,
    val errorMessage: String? = null
)
