package com.vibedevs3.netnest.feature.dashboard.viewmodel

import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.feature.dashboard.model.DashboardTab
import com.vibedevs3.netnest.feature.dashboard.model.FamilyGlanceUiModel
import com.vibedevs3.netnest.feature.dashboard.model.FamilySegment
import com.vibedevs3.netnest.feature.dashboard.model.RecentBlockedThreatUiModel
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
    val selectedTab: DashboardTab = DashboardTab.HOME,
    val familySegment: FamilySegment = FamilySegment.CHILDREN,
    // Layer 3 Schedule State
    val isScheduleActive: Boolean = false,
    val activeScheduleName: String? = null,
    val activeScheduleEndTime: String? = null,
    val isSchedulePaused: Boolean = false,
    val schedulePausedUntil: String? = null,
    val activeScheduleId: Int? = null,
    val isPausingSchedule: Boolean = false,
    // Network Activity & Device Metrics (Layer 1-2-3 telemetry)
    val totalQueriesToday: Long = 0,
    val blockedQueriesToday: Long = 0,
    val blockRatePercentage: Int = 0,
    val totalDevicesCount: Int = 0,
    val protectedDevicesCount: Int = 0,
    val unassignedDevicesCount: Int = 0,
    // Family & Security Glance (Parents-First)
    val familyGlance: List<FamilyGlanceUiModel> = emptyList(),
    val recentBlockedThreats: List<RecentBlockedThreatUiModel> = emptyList()
)

sealed interface DashboardNavigationEvent {
    data object NavigateToAuth : DashboardNavigationEvent
}
