package com.vibedevs3.netnest.feature.dashboard.viewmodel

import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel

/**
 * Filter categories for NetNest Lite device list.
 */
enum class LiteDeviceFilter {
    ALL,
    ACTIVE,
    OFFLINE
}

/**
 * Lightweight UI model representing a blocked domain in NetNest Lite.
 */
data class LiteBlockedDomain(
    val id: Int,
    val domain: String
)

/**
 * Lightweight UI model representing a LAN client device connected to NetNest Lite.
 */
data class LiteDeviceUiModel(
    val id: String,
    val name: String,
    val ip: String,
    val mac: String,
    val isOnline: Boolean,
    val isBlocked: Boolean,
    val deviceCategory: String = "generic",
    val isToggling: Boolean = false
)

/**
 * UI State for the dedicated NetNest Lite Dashboard screen.
 */
data class LiteDashboardUiState(
    val user: UserUiModel? = null,
    val isBoxConfigured: Boolean = false,
    val configuredBoxUrl: String? = null,
    val isBoxReachable: Boolean = false,
    val isCheckingReachability: Boolean = false,
    val lastCheckedTimestamp: Long? = null,
    val boxName: String? = null,
    val boxModel: String? = null,
    val isFilteringEnabled: Boolean = true,
    val filteringPausedUntil: String? = null,
    val isTogglingFiltering: Boolean = false,
    val isPausingFiltering: Boolean = false,
    val blockedDomains: List<LiteBlockedDomain> = emptyList(),
    val showBlockedDomainsSheet: Boolean = false,
    val isAddingDomain: Boolean = false,
    val newDomainInput: String = "",
    val isSavingDomain: Boolean = false,
    val domainActionError: String? = null,
    val devices: List<LiteDeviceUiModel> = emptyList(),
    val deviceFilter: LiteDeviceFilter = LiteDeviceFilter.ACTIVE,
    val isSyncingDevices: Boolean = false,
    val selectedDeviceForRename: LiteDeviceUiModel? = null,
    val renameInput: String = "",
    val isRenamingDevice: Boolean = false,
    val selectedDeviceForDetail: LiteDeviceUiModel? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val userMessage: String? = null,
    // Box Session & Re-authentication State
    val isBoxSessionExpired: Boolean = false,
    val showReauthPasscodeSheet: Boolean = false,
    val isReauthenticating: Boolean = false,
    val reauthError: String? = null
) {
    val filteredDevices: List<LiteDeviceUiModel>
        get() = when (deviceFilter) {
            LiteDeviceFilter.ALL -> devices
            LiteDeviceFilter.ACTIVE -> devices.filter { it.isOnline }
            LiteDeviceFilter.OFFLINE -> devices.filter { !it.isOnline }
        }

    val boxTitle: String
        get() = boxName?.takeIf { it.isNotBlank() }
            ?: boxModel?.takeIf { it.isNotBlank() }
            ?: "NetNest Lite"

    val activeDeviceCount: Int get() = devices.count { it.isOnline }
    val offlineDeviceCount: Int get() = devices.count { !it.isOnline }
}
