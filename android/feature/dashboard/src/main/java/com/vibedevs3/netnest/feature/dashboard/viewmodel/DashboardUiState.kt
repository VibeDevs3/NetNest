package com.vibedevs3.netnest.feature.dashboard.viewmodel

import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.feature.dashboard.model.DashboardTab
import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel

data class DashboardUiState(
    val user: UserUiModel? = null,
    val isLoading: Boolean = false,
    val isBoxConfigured: Boolean = false,
    val isBoxReachable: Boolean = false,
    val configuredBoxUrl: String? = null,
    val isCheckingReachability: Boolean = false,
    val isRefreshing: Boolean = false,
    val lastCheckedTimestamp: Long? = null,
    val isBoxConnected: Boolean = false,
    val protectionStatus: BoxProtectionStatus = BoxProtectionStatus.UNAVAILABLE,
    val isFilteringEnabled: Boolean = true,
    val isTogglingFiltering: Boolean = false,
    val errorMessage: String? = null,
    val profileSyncState: ProfileSyncState = ProfileSyncState.NotStarted,
    val selectedTab: DashboardTab = DashboardTab.HOME
)

sealed interface DashboardNavigationEvent {
    data object NavigateToAuth : DashboardNavigationEvent
}
