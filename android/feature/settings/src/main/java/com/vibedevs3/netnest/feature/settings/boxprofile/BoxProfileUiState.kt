package com.vibedevs3.netnest.feature.settings.boxprofile

import com.vibedevs3.netnest.feature.settings.model.BoxHealthUiModel

/**
 * UI state representing the NetNest Box Profile screen (FR-BOX-07).
 */
data class BoxProfileUiState(
    val isBoxConnected: Boolean = false,
    val isBoxReachable: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val boxBaseUrl: String? = null,
    val boxName: String? = null,
    val boxModel: String? = null,
    val firmwareVersion: String? = null,
    val lanIp: String? = null,
    val dnsPort: Int? = null,
    val health: BoxHealthUiModel? = null,
    val isFilteringEnabled: Boolean = true,
    val isTogglingFiltering: Boolean = false,
    val isSmartDhcpEnabled: Boolean = false,
    val isTogglingDhcp: Boolean = false,
    val isChangePasscodeDialogOpen: Boolean = false,
    val isChangingPasscode: Boolean = false,
    val isUnpairDialogOpen: Boolean = false,
    val isUnpairing: Boolean = false,
    val isFactoryResetDialogOpen: Boolean = false,
    val isFactoryResetting: Boolean = false,
    val isDisconnecting: Boolean = false,
    val userMessage: String? = null,
    val errorMessage: String? = null,
    val sessionTerminated: Boolean = false
)
