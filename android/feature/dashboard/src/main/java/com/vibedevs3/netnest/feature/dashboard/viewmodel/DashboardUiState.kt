package com.vibedevs3.netnest.feature.dashboard.viewmodel

import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.model.TrafficSeries
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.feature.dashboard.model.ActiveScheduleUiModel
import com.vibedevs3.netnest.core.ui.navigation.AppTab
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.feature.dashboard.model.FamilyGlanceUiModel
import com.vibedevs3.netnest.feature.dashboard.model.RecentBlockedThreatUiModel
import com.vibedevs3.netnest.feature.dashboard.model.RecentDnsRequestUiModel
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
    /**
     * Instant at which a server-authoritative filtering pause expires, as returned
     * by the box. Non-null means protection is currently paused.
     */
    val filteringPausedUntil: String? = null,
    val isPausingFiltering: Boolean = false,
    val errorMessage: String? = null,
    val userMessage: String? = null,
    val profileSyncState: ProfileSyncState = ProfileSyncState.NotStarted,
    val selectedTab: AppTab = AppTab.HOME,
    // Layer 3 Schedule State
    val isScheduleActive: Boolean = false,
    val activeScheduleName: String? = null,
    val activeScheduleEndTime: String? = null,
    val isSchedulePaused: Boolean = false,
    val schedulePausedUntil: String? = null,
    val activeScheduleId: Int? = null,
    /** Schedules in effect or enabled, for the Home "Active schedules" section. */
    val activeSchedules: List<ActiveScheduleUiModel> = emptyList(),
    val isTogglingScheduleId: Int? = null,
    val isPausingScheduleId: Int? = null,
    // Network Activity & Device Metrics (Layer 1-2-3 telemetry)
    val totalQueriesToday: Long = 0,
    val blockedQueriesToday: Long = 0,
    val blockRatePercentage: Int = 0,
    val totalDevicesCount: Int = 0,
    val protectedDevicesCount: Int = 0,
    val unassignedDevicesCount: Int = 0,
    // Layer 2 Policy summary
    val totalPoliciesCount: Int = 0,
    val activePoliciesCount: Int = 0,
    // Appliance identity and DNS diagnostics
    val systemInfo: BoxSystemInfo? = null,
    // Cached query-volume series for the Home chart
    val trafficSeries: TrafficSeries? = null,
    val trafficRange: TrafficRange = TrafficRange.TODAY,
    val isLoadingTraffic: Boolean = false,
    // Family & Security Glance (Parents-First)
    val familyGlance: List<FamilyGlanceUiModel> = emptyList(),
    val recentBlockedThreats: List<RecentBlockedThreatUiModel> = emptyList(),
    val recentDnsRequests: List<RecentDnsRequestUiModel> = emptyList(),
    val peakProtectionTime: String? = null,
    val peakProtectionSubtitle: String? = null,
    val filteringEfficacyText: String = "100%",
    // DNS Health & Leak Diagnostic
    val dnsDiagnosticReport: com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport? = null,
    val showRouterAssistantSheet: Boolean = false,
    // Add Child Profile Sheet State
    val showAddChildProfileSheet: Boolean = false,
    val isCreatingProfile: Boolean = false,
    val isSyncingDevices: Boolean = false,
    val assignableDevices: List<com.vibedevs3.netnest.feature.profiles.model.AssignableDeviceUiModel> = emptyList(),
    // Box Session & Re-authentication State
    val isBoxSessionExpired: Boolean = false,
    val showReauthPasscodeSheet: Boolean = false,
    val isReauthenticating: Boolean = false,
    val reauthError: String? = null
)

sealed interface DashboardNavigationEvent {
    data object NavigateToAuth : DashboardNavigationEvent
}
