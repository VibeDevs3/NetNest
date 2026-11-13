package com.vibedevs3.netnest.feature.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.model.TrafficRange
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.activity.usecase.ObserveTrafficSeriesUseCase
import com.vibedevs3.netnest.domain.activity.usecase.RefreshTrafficSeriesUseCase
import com.vibedevs3.netnest.domain.auth.exception.BoxUnreachableException
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetLocalAdminSessionUseCase
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LoginLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.usecase.GetFilteringStateUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
import com.vibedevs3.netnest.domain.health.usecase.PauseFilteringUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.ResumeFilteringUseCase
import com.vibedevs3.netnest.domain.health.usecase.SetFilteringStatusUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.usecase.CreateProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase
import com.vibedevs3.netnest.core.ui.navigation.AppTab
import com.vibedevs3.netnest.feature.dashboard.model.ActiveScheduleUiModel
import com.vibedevs3.netnest.feature.profiles.model.AssignableDeviceUiModel
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.feature.dashboard.model.FamilyGlanceUiModel
import com.vibedevs3.netnest.feature.dashboard.model.RecentBlockedThreatUiModel
import com.vibedevs3.netnest.feature.dashboard.model.RecentDnsRequestUiModel
import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val syncUserProfileUseCase: SyncUserProfileUseCase,
    private val appSettingsRepository: AppSettingsRepository,
    private val probeBoxHealthUseCase: ProbeBoxHealthUseCase,
    private val logoutLocalAdminUseCase: LogoutLocalAdminUseCase,
    private val setFilteringStatusUseCase: SetFilteringStatusUseCase,
    private val observeSchedulesUseCase: ObserveSchedulesUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val syncDevicesUseCase: SyncDevicesUseCase,
    private val getActivitySummaryUseCase: GetActivitySummaryUseCase,
    private val createProfileUseCase: CreateProfileUseCase,
    private val updateDeviceUseCase: UpdateDeviceUseCase,
    private val observeProfilesUseCase: ObserveProfilesUseCase? = null,
    private val getActivityEventsUseCase: GetActivityEventsUseCase? = null,
    private val observeTrafficSeriesUseCase: ObserveTrafficSeriesUseCase? = null,
    private val refreshTrafficSeriesUseCase: RefreshTrafficSeriesUseCase? = null,
    private val getSystemInfoUseCase: GetSystemInfoUseCase? = null,
    private val getFilteringStateUseCase: GetFilteringStateUseCase? = null,
    private val pauseFilteringUseCase: PauseFilteringUseCase? = null,
    private val resumeFilteringUseCase: ResumeFilteringUseCase? = null,
    private val observePoliciesUseCase: ObservePoliciesUseCase? = null,
    private val toggleScheduleUseCase: ToggleScheduleUseCase? = null,
    private val pauseScheduleUseCase: PauseScheduleUseCase? = null,
    private val resumeScheduleUseCase: ResumeScheduleUseCase? = null,

    private val diagnoseDnsHealthUseCase: com.vibedevs3.netnest.domain.health.usecase.DiagnoseDnsHealthUseCase? = null,
    private val getLocalAdminSessionUseCase: GetLocalAdminSessionUseCase? = null,
    private val loginLocalAdminUseCase: LoginLocalAdminUseCase? = null

) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _navigationEvents = Channel<DashboardNavigationEvent>(Channel.BUFFERED)
    val navigationEvents = _navigationEvents.receiveAsFlow()

    private var currentUser: CloudUser? = null
    private var reachabilityJob: Job? = null
    private var trafficJob: Job? = null
    private var dnsWatchJob: Job? = null
    private var cachedDevices: List<Device> = emptyList()
    private var cachedProfiles: List<Profile> = emptyList()
    private var cachedSchedules: List<Schedule> = emptyList()

    init {
        observeCurrentUser()
        observeConfiguredBox()
        observeSchedules()
        observeDevices()
        observeProfiles()
        observeTraffic()
        observePolicies()
        observeBoxSessionExpiration()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            cloudAuthRepository.currentUser.collect { user ->
                currentUser = user
                _uiState.update { current ->
                    current.copy(
                        user = user?.toUiModel(current.user),
                        isLoading = false,
                        profileSyncState = if (user == null) ProfileSyncState.NotStarted else current.profileSyncState
                    )
                }
                if (user != null && (_uiState.value.profileSyncState is ProfileSyncState.NotStarted || _uiState.value.user?.role == null)) {
                    reconcileUserProfile(user)
                }
            }
        }
    }

    private fun reconcileUserProfile(user: CloudUser) {
        viewModelScope.launch {
            try {
                val profileResult = getUserProfileUseCase(user.uid)
                if (profileResult.isSuccess) {
                    val existing = profileResult.getOrNull()
                    if (existing != null) {
                        _uiState.update { current ->
                            val baseUser = current.user ?: user.toUiModel()
                            val updatedDisplayName = existing.displayName?.takeIf { it.isNotBlank() } ?: baseUser.displayName
                            val updatedInitials = when {
                                updatedDisplayName.isNotBlank() -> updatedDisplayName.take(2).uppercase()
                                baseUser.email.isNotBlank() -> baseUser.email.take(2).uppercase()
                                else -> "NN"
                            }
                            val updatedUser = baseUser.copy(
                                displayName = updatedDisplayName,
                                initials = updatedInitials,
                                role = existing.role ?: baseUser.role,
                                avatarUrl = existing.avatarUrl ?: baseUser.avatarUrl
                            )
                            current.copy(
                                profileSyncState = ProfileSyncState.Synced(existing),
                                user = updatedUser
                            )
                        }
                    } else {
                        // Profile missing in Supabase - lazy provision
                        val syncResult = syncUserProfileUseCase(user)
                        if (syncResult.isSuccess) {
                            val syncedProfile = syncResult.getOrThrow()
                            _uiState.update { current ->
                                val baseUser = current.user ?: user.toUiModel()
                                val updatedDisplayName = syncedProfile.displayName?.takeIf { it.isNotBlank() } ?: baseUser.displayName
                                val updatedInitials = when {
                                    updatedDisplayName.isNotBlank() -> updatedDisplayName.take(2).uppercase()
                                    baseUser.email.isNotBlank() -> baseUser.email.take(2).uppercase()
                                    else -> "NN"
                                }
                                val updatedUser = baseUser.copy(
                                    displayName = updatedDisplayName,
                                    initials = updatedInitials,
                                    role = syncedProfile.role ?: baseUser.role,
                                    avatarUrl = syncedProfile.avatarUrl ?: baseUser.avatarUrl
                                )
                                current.copy(
                                    profileSyncState = ProfileSyncState.Synced(syncedProfile),
                                    user = updatedUser
                                )
                            }
                        } else {
                            val err = syncResult.exceptionOrNull() ?: Exception("Failed to sync profile")
                            _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(err, canRetry = true)) }
                        }
                    }
                } else {
                    val err = profileResult.exceptionOrNull() ?: Exception("Failed to get profile")
                    _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(err, canRetry = true)) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(t, canRetry = true)) }
            }
        }
    }

    fun retryProfileSync() {
        val user = currentUser ?: return
        if (_uiState.value.profileSyncState is ProfileSyncState.InProgress) return

        _uiState.update { it.copy(profileSyncState = ProfileSyncState.InProgress) }
        viewModelScope.launch {
            try {
                val syncResult = syncUserProfileUseCase(user)
                if (syncResult.isSuccess) {
                    val syncedProfile = syncResult.getOrThrow()
                    _uiState.update { current ->
                        val baseUser = current.user ?: user.toUiModel()
                        val updatedDisplayName = syncedProfile.displayName?.takeIf { it.isNotBlank() } ?: baseUser.displayName
                        val updatedInitials = when {
                            updatedDisplayName.isNotBlank() -> updatedDisplayName.take(2).uppercase()
                            baseUser.email.isNotBlank() -> baseUser.email.take(2).uppercase()
                            else -> "NN"
                        }
                        val updatedUser = baseUser.copy(
                            displayName = updatedDisplayName,
                            initials = updatedInitials,
                            role = syncedProfile.role ?: baseUser.role,
                            avatarUrl = syncedProfile.avatarUrl ?: baseUser.avatarUrl
                        )
                        current.copy(
                            profileSyncState = ProfileSyncState.Synced(syncedProfile),
                            user = updatedUser
                        )
                    }
                } else {
                    val err = syncResult.exceptionOrNull() ?: Exception("Failed to sync profile")
                    _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(err, canRetry = true)) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(profileSyncState = ProfileSyncState.Failed(t, canRetry = true)) }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            logoutLocalAdminUseCase()
            val result = cloudAuthRepository.signOut()
            _uiState.update { it.copy(isLoading = false) }
            if (result.isSuccess) {
                _navigationEvents.send(DashboardNavigationEvent.NavigateToAuth)
            } else {
                _uiState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Sign out failed")
                }
            }
        }
    }

    private fun observeBoxSessionExpiration() {
        val sessionUseCase = getLocalAdminSessionUseCase ?: return
        viewModelScope.launch {
            sessionUseCase.sessionExpiredEvents.collect {
                _uiState.update { current ->
                    current.copy(
                        isBoxSessionExpired = true,
                        showReauthPasscodeSheet = true,
                        reauthError = null
                    )
                }
            }
        }
    }

    fun showReauthPasscodeSheet() {
        _uiState.update { it.copy(showReauthPasscodeSheet = true, reauthError = null) }
    }

    fun dismissReauthPasscodeSheet() {
        _uiState.update { it.copy(showReauthPasscodeSheet = false, reauthError = null) }
    }

    fun reauthenticateBox(passcode: String) {
        if (_uiState.value.isReauthenticating) return
        if (passcode.isBlank()) {
            _uiState.update { it.copy(reauthError = "Passcode cannot be empty") }
            return
        }
        _uiState.update { it.copy(isReauthenticating = true, reauthError = null) }
        viewModelScope.launch {
            val loginUseCase = loginLocalAdminUseCase
            if (loginUseCase != null) {
                val result = loginUseCase(passcode)
                if (result.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isReauthenticating = false,
                            isBoxSessionExpired = false,
                            showReauthPasscodeSheet = false,
                            reauthError = null,
                            userMessage = "Re-authenticated with NetNest Box successfully"
                        )
                    }
                    refreshDashboard(isPullToRefresh = false)
                } else {
                    val error = result.exceptionOrNull()
                    val message = when (error) {
                        is InvalidCredentialsException -> "Incorrect passcode"
                        is RateLimitedException -> "Too many failed attempts. Please wait 5 minutes."
                        is BoxUnreachableException -> "Cannot connect to NetNest Box"
                        else -> error?.localizedMessage ?: "Authentication failed"
                    }
                    _uiState.update { it.copy(isReauthenticating = false, reauthError = message) }
                }
            } else {
                _uiState.update { it.copy(isReauthenticating = false, reauthError = "Authentication service unavailable") }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onOpenAddChildProfile() {
        val isBoxReady = _uiState.value.isBoxConfigured && _uiState.value.isBoxReachable
        val assignable = if (isBoxReady) {
            val profileMap = cachedProfiles.associateBy { it.id }
            cachedDevices.map { device ->
                val formattedTime = (device.presenceUpdatedAt ?: device.lastSeen)?.let { NetNestTimeFormat.formatIsoDateTime(it) }
                    ?: if (device.updatedAt.isNotBlank()) NetNestTimeFormat.formatIsoDateTime(device.updatedAt)
                    else NetNestTimeFormat.formatDateTime(System.currentTimeMillis())
                val isConnected = device.isOnline
                AssignableDeviceUiModel(
                    id = device.id,
                    name = device.customName?.ifBlank { null } ?: device.name,
                    ipAddress = device.ipAddress ?: "Unknown IP",
                    macAddress = device.networkIdentifier,
                    category = device.deviceCategory,
                    connectedTime = formattedTime,
                    isConnected = isConnected,
                    assignedProfileId = device.profileId,
                    currentProfileName = device.profileId?.let { profileMap[it]?.name ?: "Assigned" },
                    isAssignedToCurrentProfile = false,
                    isProtectionEnabled = device.enabled,
                    isSelected = false
                )
            }
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                showAddChildProfileSheet = true,
                isCreatingProfile = false,
                isSyncingDevices = isBoxReady,
                assignableDevices = assignable
            )
        }
        if (_uiState.value.isBoxConfigured) {
            refreshAssignableDevices()
        }
    }

    /**
     * Actively queries the NetNest box for the latest connected devices via ARP/mDNS discovery,
     * updates Room persistence, and refreshes the assignable devices list for the parent.
     */
    fun refreshAssignableDevices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingDevices = true) }
            val syncResult = try {
                syncDevicesUseCase(forceDiscovery = true)
            } catch (e: Exception) {
                Result.failure(e)
            }
            if (syncResult.isSuccess) {
                val profileMap = cachedProfiles.associateBy { it.id }
                _uiState.update { current ->
                    val currentSelections = current.assignableDevices.filter { it.isSelected }.map { it.id }.toSet()
                    val updated = cachedDevices.map { device ->
                        val formattedTime = (device.presenceUpdatedAt ?: device.lastSeen)?.let { NetNestTimeFormat.formatIsoDateTime(it) }
                            ?: if (device.updatedAt.isNotBlank()) NetNestTimeFormat.formatIsoDateTime(device.updatedAt)
                            else NetNestTimeFormat.formatDateTime(System.currentTimeMillis())
                        val isConnected = device.isOnline
                        AssignableDeviceUiModel(
                            id = device.id,
                            name = device.customName?.ifBlank { null } ?: device.name,
                            ipAddress = device.ipAddress ?: "Unknown IP",
                            macAddress = device.networkIdentifier,
                            category = device.deviceCategory,
                            connectedTime = formattedTime,
                            isConnected = isConnected,
                            assignedProfileId = device.profileId,
                            currentProfileName = device.profileId?.let { profileMap[it]?.name ?: "Assigned" },
                            isAssignedToCurrentProfile = false,
                            isProtectionEnabled = device.enabled,
                            isSelected = currentSelections.contains(device.id)
                        )
                    }
                    current.copy(
                        isSyncingDevices = false,
                        isBoxReachable = true,
                        assignableDevices = updated
                    )
                }
            } else {
                // If NetNest Box is offline or discovery failed: strictly do NOT show stale/last known devices!
                _uiState.update { current ->
                    current.copy(
                        isSyncingDevices = false,
                        isBoxReachable = false,
                        assignableDevices = emptyList()
                    )
                }
            }
        }
    }

    fun onDismissAddChildProfile() {
        _uiState.update {
            it.copy(
                showAddChildProfileSheet = false,
                isCreatingProfile = false,
                isSyncingDevices = false,
                assignableDevices = it.assignableDevices.map { dev -> dev.copy(isSelected = false) }
            )
        }
    }

    fun toggleDeviceAssignment(deviceId: Int) {
        _uiState.update { state ->
            val updated = state.assignableDevices.map { dev ->
                if (dev.id == deviceId) dev.copy(isSelected = !dev.isSelected) else dev
            }
            state.copy(assignableDevices = updated)
        }
    }

    fun selectAllUnassignedDevices() {
        _uiState.update { state ->
            val updated = state.assignableDevices.map { dev ->
                if (dev.currentProfileName == null) dev.copy(isSelected = true) else dev
            }
            state.copy(assignableDevices = updated)
        }
    }

    fun clearDeviceAssignments() {
        _uiState.update { state ->
            val updated = state.assignableDevices.map { dev -> dev.copy(isSelected = false) }
            state.copy(assignableDevices = updated)
        }
    }

    fun createChildProfile(
        name: String,
        ageStage: String,
        selectedDeviceIds: List<Int>,
        avatarKey: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter a child's name") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingProfile = true) }
            val descriptionWithAvatar = KidAvatarHelper.buildDescription(avatarKey, ageStage)
            val result = createProfileUseCase(name = trimmedName, description = descriptionWithAvatar)
            if (result.isSuccess) {
                val createdProfile = result.getOrNull()
                if (createdProfile != null && selectedDeviceIds.isNotEmpty()) {
                    for (deviceId in selectedDeviceIds) {
                        updateDeviceUseCase(id = deviceId, profileId = createdProfile.id)
                    }
                }
                _uiState.update {
                    it.copy(
                        isCreatingProfile = false,
                        showAddChildProfileSheet = false
                    )
                }
                onSuccess()
            } else {
                _uiState.update {
                    it.copy(
                        isCreatingProfile = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to create profile"
                    )
                }
            }
        }
    }

    private fun observeConfiguredBox() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConfigured = !configuredUrl.isNullOrBlank()
                _uiState.update { current ->
                    current.copy(
                        isBoxConfigured = isConfigured,
                        configuredBoxUrl = configuredUrl,
                        isBoxReachable = isConfigured && current.isBoxReachable,
                        isBoxConnected = isConfigured && current.isBoxConnected,
                        protectionStatus = if (!isConfigured) BoxProtectionStatus.UNAVAILABLE else current.protectionStatus
                    )
                }
                if (!configuredUrl.isNullOrBlank()) {
                    checkBoxReachability(configuredUrl)
                }
            }
        }
    }

    fun retryBoxConnection() {
        val url = _uiState.value.configuredBoxUrl ?: return
        checkBoxReachability(url, isPullToRefresh = false)
    }

    fun refreshDashboard(isPullToRefresh: Boolean = true) {
        val url = _uiState.value.configuredBoxUrl
        if (!url.isNullOrBlank()) {
            checkBoxReachability(url, isPullToRefresh = isPullToRefresh)
        } else {
            if (isPullToRefresh) {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
        val user = currentUser
        if (user != null && _uiState.value.profileSyncState is ProfileSyncState.Failed) {
            retryProfileSync()
        }
    }

    fun onResumeRevalidate() {
        checkDnsDiagnostics()
        val url = _uiState.value.configuredBoxUrl ?: return
        val lastChecked = _uiState.value.lastCheckedTimestamp
        val now = System.currentTimeMillis()
        if (lastChecked == null || (now - lastChecked) > 5_000L || !_uiState.value.isBoxReachable) {
            checkBoxReachability(url, isPullToRefresh = false)
        }
    }

    fun updateProtectionStatus(status: BoxProtectionStatus) {
        _uiState.update { it.copy(protectionStatus = status) }
    }

    private fun checkBoxReachability(url: String, isPullToRefresh: Boolean = false) {
        reachabilityJob?.cancel()
        reachabilityJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingReachability = true,
                    isRefreshing = isPullToRefresh || it.isRefreshing
                )
            }
            val probeResult = probeBoxHealthUseCase(url)
            val boxHealth = probeResult.getOrNull()
            val isReachable = probeResult.isSuccess && (boxHealth?.isHealthy == true)
            val isFiltering = boxHealth?.filteringEnabled ?: true
            val now = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isBoxReachable = isReachable,
                    isBoxConnected = isReachable,
                    isCheckingReachability = false,
                    isRefreshing = false,
                    lastCheckedTimestamp = now,
                    isFilteringEnabled = if (isReachable) isFiltering else it.isFilteringEnabled,
                    protectionStatus = if (isReachable) {
                        if (isFiltering) BoxProtectionStatus.PROTECTED else BoxProtectionStatus.NOT_PROTECTED
                    } else {
                        BoxProtectionStatus.UNAVAILABLE
                    }
                )
            }
            if (isReachable) {
                fetchActivityMetrics()
                refreshSystemInfo()
                refreshFilteringState()
                refreshTraffic()
                syncDevices()

                checkDnsDiagnostics()

            }
        }
    }

    fun toggleGlobalFiltering(enabled: Boolean) {
        if (_uiState.value.isTogglingFiltering || !_uiState.value.isBoxReachable) return
        _uiState.update { it.copy(isTogglingFiltering = true) }
        viewModelScope.launch {
            val result = setFilteringStatusUseCase(enabled)
            if (result.isSuccess) {
                val confirmed = result.getOrThrow()
                _uiState.update { current ->
                    current.copy(
                        isFilteringEnabled = confirmed,
                        // Enabling filtering clears any pending pause on the box,
                        // so the client must not keep showing one.
                        filteringPausedUntil = if (confirmed) null else current.filteringPausedUntil,
                        isTogglingFiltering = false,
                        protectionStatus = if (confirmed) BoxProtectionStatus.PROTECTED else BoxProtectionStatus.NOT_PROTECTED
                    )
                }
                refreshFilteringState()
            } else {
                val error = result.exceptionOrNull()?.message ?: "Failed to update filtering status"
                _uiState.update { current ->
                    current.copy(
                        isTogglingFiltering = false,
                        errorMessage = error
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun observeSchedules() {
        viewModelScope.launch {
            observeSchedulesUseCase().collect { schedules ->
                cachedSchedules = schedules
                updateActiveSchedules()
            }
        }
    }

    private fun updateActiveSchedules() {
        val schedules = cachedSchedules
        val profiles = cachedProfiles
        val activeSchedule = schedules.firstOrNull { it.isCurrentlyActive() }
        val pausedSchedule = schedules.firstOrNull { it.isPaused }
        val firstSchedule = schedules.firstOrNull()
        val bedtimeSchedule = schedules.firstOrNull { it.isCurrentlyActive() && (it.name.contains("bed", ignoreCase = true) || it.isCrossMidnight) }
            ?: schedules.firstOrNull { it.isCurrentlyActive() }

        // Surface all schedules that are turned on (enabled == true), linked to their child profile.
        val enabledSchedules = schedules
            .filter { it.enabled }
            .map { schedule ->
                val isBedtime = schedule.name.contains("bed", ignoreCase = true) ||
                    schedule.name.contains("sleep", ignoreCase = true) ||
                    schedule.name.contains("night", ignoreCase = true) ||
                    schedule.isCrossMidnight
                // Link each schedule to the child profile that owns its policy.
                val matchedProfile = profiles.firstOrNull { it.policyId == schedule.policyId }
                val targetSummary = matchedProfile?.name ?: "All devices"
                val activeDays = schedule.activeDaysSet
                val daysSummary = when {
                    activeDays.size == 7 -> "Every day"
                    activeDays == setOf(0, 1, 2, 3, 4) -> "Weekdays"
                    activeDays == setOf(5, 6) -> "Weekends"
                    activeDays.isEmpty() -> ""
                    else -> {
                        val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        activeDays.sorted().mapNotNull { dayNames.getOrNull(it) }.joinToString(", ")
                    }
                }

                ActiveScheduleUiModel(
                    id = schedule.id,
                    name = schedule.name,
                    windowLabel = NetNestTimeFormat.formatWallClockRange(schedule.startTime, schedule.endTime),
                    timezone = schedule.timezone,
                    isCrossMidnight = schedule.isCrossMidnight,
                    targetSummary = targetSummary,
                    isBedtime = isBedtime,
                    isEnabled = schedule.enabled,
                    childName = matchedProfile?.name,
                    childId = matchedProfile?.id,
                    childAvatarUrl = matchedProfile?.description,
                    activeDaysSet = activeDays,
                    daysSummary = daysSummary,
                    startTime = schedule.startTime,
                    endTime = schedule.endTime,
                    isPaused = schedule.isPaused,
                    pausedUntil = schedule.pausedUntil
                )
            }

        _uiState.update { current ->
            current.copy(
                isScheduleActive = activeSchedule != null,
                activeScheduleName = activeSchedule?.name,
                activeScheduleEndTime = activeSchedule?.let { NetNestTimeFormat.formatWallClock(it.endTime) },
                isSchedulePaused = pausedSchedule != null,
                schedulePausedUntil = pausedSchedule?.pausedUntil?.let { NetNestTimeFormat.formatClock(it) },
                activeScheduleId = activeSchedule?.id ?: pausedSchedule?.id ?: firstSchedule?.id,
                activeSchedules = enabledSchedules,
                peakProtectionTime = bedtimeSchedule?.let { NetNestTimeFormat.formatWallClock(it.startTime) },
                peakProtectionSubtitle = bedtimeSchedule?.name
            )
        }
    }

    /**
     * Requests a server-authoritative filtering pause.
     *
     * The box stores the expiry and restores protection on its own, so the UI
     * reflects what the box reports back rather than assuming a local timer.
     */
    fun pauseProtection(durationMinutes: Int) {
        val useCase = pauseFilteringUseCase ?: return
        if (_uiState.value.isPausingFiltering || !_uiState.value.isBoxReachable) return
        _uiState.update { it.copy(isPausingFiltering = true) }
        viewModelScope.launch {
            val result = useCase(durationMinutes)
            val state = result.getOrNull()
            if (result.isSuccess && state != null) {
                _uiState.update { current ->
                    current.copy(
                        isPausingFiltering = false,
                        isFilteringEnabled = state.enabled,
                        filteringPausedUntil = state.pausedUntil,
                        protectionStatus = if (state.enabled) {
                            BoxProtectionStatus.PROTECTED
                        } else {
                            BoxProtectionStatus.NOT_PROTECTED
                        }
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(
                        isPausingFiltering = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to pause protection"
                    )
                }
            }
        }
    }

    fun resumeProtection() {
        val useCase = resumeFilteringUseCase ?: return
        if (_uiState.value.isPausingFiltering || !_uiState.value.isBoxReachable) return
        _uiState.update { it.copy(isPausingFiltering = true) }
        viewModelScope.launch {
            val result = useCase()
            val state = result.getOrNull()
            if (result.isSuccess && state != null) {
                _uiState.update { current ->
                    current.copy(
                        isPausingFiltering = false,
                        isFilteringEnabled = state.enabled,
                        filteringPausedUntil = state.pausedUntil,
                        protectionStatus = if (state.enabled) {
                            BoxProtectionStatus.PROTECTED
                        } else {
                            BoxProtectionStatus.NOT_PROTECTED
                        }
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(
                        isPausingFiltering = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to resume protection"
                    )
                }
            }
        }
    }

    fun toggleSchedule(scheduleId: Int, enabled: Boolean) {
        val useCase = toggleScheduleUseCase ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingScheduleId = scheduleId) }
            try {
                useCase(scheduleId, enabled)
            } finally {
                _uiState.update { it.copy(isTogglingScheduleId = null) }
            }
        }
    }

    fun grantBonusTime(scheduleId: Int, durationMinutes: Int = 30) {
        val useCase = pauseScheduleUseCase ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isPausingScheduleId = scheduleId) }
            try {
                useCase(scheduleId, durationMinutes)
            } finally {
                _uiState.update { it.copy(isPausingScheduleId = null) }
            }
        }
    }

    fun resumeScheduleProtection(scheduleId: Int) {
        val useCase = resumeScheduleUseCase ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isPausingScheduleId = scheduleId) }
            try {
                useCase(scheduleId)
            } finally {
                _uiState.update { it.copy(isPausingScheduleId = null) }
            }
        }
    }

    /**
     * Collects the persisted traffic series for the selected window.
     *
     * Room is the source of truth so the chart paints from cache first and keeps
     * its last truthful snapshot while the box is unreachable.
     */
    private fun observeTraffic() {
        val useCase = observeTrafficSeriesUseCase ?: return
        trafficJob?.cancel()
        trafficJob = viewModelScope.launch {
            useCase(_uiState.value.trafficRange).collect { series ->
                _uiState.update { current -> current.copy(trafficSeries = series) }
            }
        }
    }

    private fun refreshTraffic() {
        val useCase = refreshTrafficSeriesUseCase ?: return
        val range = _uiState.value.trafficRange
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTraffic = true) }
            val result = useCase(range, ZoneId.systemDefault().id)
            _uiState.update { current ->
                val failure = result.exceptionOrNull()?.message
                val authFailure = failure != null &&
                    (failure.contains("401") || failure.contains("Unauthorized", ignoreCase = true))
                current.copy(
                    isLoadingTraffic = false,
                    // A failed refresh keeps the cached series and only warns when
                    // there is nothing truthful to show instead. A 401 from a call
                    // that raced the passcode login is not a parent-facing error.
                    errorMessage = when {
                        authFailure -> current.errorMessage
                        result.isFailure && current.trafficSeries == null ->
                            failure ?: "Failed to load query history"
                        else -> current.errorMessage
                    }
                )
            }
        }
    }

    /**
     * Switches the active query volume window (Today 24h vs. Past 7 days).
     * Triggers a live Room subscription switch and kicks off an asynchronous fetch.
     */
    fun selectTrafficRange(range: TrafficRange) {
        if (_uiState.value.trafficRange == range) return
        _uiState.update { it.copy(trafficRange = range) }
        observeTraffic()
        refreshTraffic()
    }

    private fun refreshSystemInfo() {
        val useCase = getSystemInfoUseCase ?: return
        viewModelScope.launch {
            val info = useCase().getOrNull() ?: return@launch
            _uiState.update { current -> current.copy(systemInfo = info).withFiltering(info) }
        }
    }

    private fun refreshFilteringState() {
        val useCase = getFilteringStateUseCase ?: return
        viewModelScope.launch {
            val state = useCase().getOrNull() ?: return@launch
            _uiState.update { current ->
                current.copy(
                    isFilteringEnabled = state.enabled,
                    filteringPausedUntil = state.pausedUntil,
                    protectionStatus = if (state.enabled) {
                        BoxProtectionStatus.PROTECTED
                    } else {
                        BoxProtectionStatus.NOT_PROTECTED
                    }
                )
            }
        }
    }

    private fun observePolicies() {
        val useCase = observePoliciesUseCase ?: return
        viewModelScope.launch {
            useCase().collect { policies ->
                _uiState.update { current ->
                    current.copy(
                        totalPoliciesCount = policies.size,
                        activePoliciesCount = policies.count { it.enabled }
                    )
                }
            }
        }
    }

    private fun DashboardUiState.withFiltering(info: BoxSystemInfo): DashboardUiState =
        copy(
            isFilteringEnabled = info.filtering.enabled,
            filteringPausedUntil = info.filtering.pausedUntil,
            protectionStatus = if (info.filtering.enabled) {
                BoxProtectionStatus.PROTECTED
            } else {
                BoxProtectionStatus.NOT_PROTECTED
            }
        )

    private fun updateFamilyAndDeviceState() {
        val total = cachedDevices.size
        val protectedCount = cachedDevices.count { it.enabled }
        val unassigned = cachedDevices.count { it.profileId == null }
        val isBedtime = _uiState.value.isScheduleActive
        val glanceList = cachedProfiles.map { p ->
            val assignedCount = cachedDevices.count { it.profileId == p.id }
            // Show Protection ON / OFF based on the profile's enabled state.
            // Schedule activity is surfaced separately in HomeActiveSchedulesSection.
            val statusText = if (p.enabled) "Protection ON" else "Protection OFF"
            FamilyGlanceUiModel(
                id = p.id,
                name = p.name,
                initials = if (p.name.isNotBlank()) p.name.take(2).uppercase() else "CH",
                assignedDeviceCount = assignedCount,
                isProtected = p.enabled,
                statusText = statusText,
                avatarUrl = p.description,
                isBedtimeActive = isBedtime
            )
        }
        val profileMap = cachedProfiles.associateBy { it.id }
        _uiState.update { current ->
            val updatedAssignable = if (current.showAddChildProfileSheet) {
                if (!current.isBoxConfigured || !current.isBoxReachable) {
                    emptyList()
                } else {
                    val currentSelections = current.assignableDevices.filter { it.isSelected }.map { it.id }.toSet()
                    cachedDevices.map { device ->
                    val formattedTime = (device.presenceUpdatedAt ?: device.lastSeen)?.let { NetNestTimeFormat.formatIsoDateTime(it) }
                        ?: if (device.updatedAt.isNotBlank()) NetNestTimeFormat.formatIsoDateTime(device.updatedAt)
                        else NetNestTimeFormat.formatDateTime(System.currentTimeMillis())
                    val isConnected = device.isOnline
                    AssignableDeviceUiModel(
                        id = device.id,
                        name = device.customName?.ifBlank { null } ?: device.name,
                        ipAddress = device.ipAddress ?: "Unknown IP",
                        macAddress = device.networkIdentifier,
                        category = device.deviceCategory,
                        connectedTime = formattedTime,
                        isConnected = isConnected,
                        assignedProfileId = device.profileId,
                        currentProfileName = device.profileId?.let { profileMap[it]?.name ?: "Assigned" },
                        isAssignedToCurrentProfile = false,
                        isProtectionEnabled = device.enabled,
                        isSelected = currentSelections.contains(device.id)
                    )
                }
            }
        } else {
            current.assignableDevices
        }
            current.copy(
                totalDevicesCount = total,
                protectedDevicesCount = protectedCount,
                unassignedDevicesCount = unassigned,
                familyGlance = glanceList,
                assignableDevices = updatedAssignable
            )
        }
    }

    private fun observeDevices() {
        viewModelScope.launch {
            observeDevicesUseCase().collect { devices ->
                cachedDevices = devices
                updateFamilyAndDeviceState()
            }
        }
    }

    /**
     * Pulls the latest device list from the backend and persists it in Room.
     * Called automatically when the box becomes reachable so the Assign Devices
     * sheet always reflects current network state.
     */
    private fun syncDevices() {
        viewModelScope.launch {
            // Silently ignore sync errors — the UI observes Room which already
            // holds whatever was last successfully synced.
            syncDevicesUseCase()
        }
    }

    private fun observeProfiles() {
        val useCase = observeProfilesUseCase ?: return
        viewModelScope.launch {
            useCase().collect { profiles ->
                cachedProfiles = profiles
                updateFamilyAndDeviceState()
                updateActiveSchedules()
            }
        }
    }

    private fun fetchActivityMetrics() {
        viewModelScope.launch {
            val summaryResult = getActivitySummaryUseCase()
            if (summaryResult.isSuccess) {
                val summary = summaryResult.getOrNull()
                if (summary != null) {
                    val total = summary.totalQueries
                    val blocked = summary.blockedQueries
                    val efficacyStr = if (total > 0) {
                        val eff = (100.0 - (blocked.toDouble() * 100.0 / total.toDouble())).coerceIn(0.0, 100.0)
                        String.format(java.util.Locale.US, "%.1f%%", eff)
                    } else {
                        "100%"
                    }
                    _uiState.update { current ->
                        current.copy(
                            totalQueriesToday = total,
                            blockedQueriesToday = blocked,
                            blockRatePercentage = summary.blockRatePercentage,
                            filteringEfficacyText = efficacyStr
                        )
                    }
                }
            }

            getActivityEventsUseCase?.let { getEvents ->
                // Query recent DNS events
                val allEventsResult = getEvents(limit = RECENT_REQUEST_LIMIT, action = null)
                val events = if (allEventsResult.isSuccess && !allEventsResult.getOrNull().isNullOrEmpty()) {
                    allEventsResult.getOrNull().orEmpty()
                } else {
                    val fallback = getEvents(limit = RECENT_REQUEST_LIMIT, action = QueryAction.BLOCK)
                    fallback.getOrNull().orEmpty()
                }

                val mappedRequests = events.map { event ->
                    val deviceName = cachedDevices.firstOrNull { it.id.toLong() == event.deviceId }?.name
                    val ruleOrCat = event.category
                        ?: event.matchedRule
                        ?: event.ruleSource
                        ?: ""
                    RecentDnsRequestUiModel(
                        id = event.id,
                        domain = event.domain,
                        isBlocked = event.action == QueryAction.BLOCK,
                        clientOrProfile = deviceName ?: event.clientIp ?: "Household Device",
                        categoryOrRule = ruleOrCat,
                        formattedTime = NetNestTimeFormat.formatIsoClock(event.timestamp)
                    )
                }

                val mappedThreats = events.filter { it.action == QueryAction.BLOCK }.map { event ->
                    RecentBlockedThreatUiModel(
                        id = event.id,
                        domain = event.domain,
                        category = event.category,
                        formattedTime = NetNestTimeFormat.formatIsoClock(event.timestamp)
                    )
                }
                _uiState.update { 
                    it.copy(
                        recentDnsRequests = mappedRequests,
                        recentBlockedThreats = mappedThreats
                    ) 
                }
            }
        }
    }

    private fun CloudUser.toUiModel(existingUser: UserUiModel? = null): UserUiModel {
        val safeEmail = email ?: existingUser?.email ?: ""
        val safeName = existingUser?.displayName?.takeIf { it.isNotBlank() }
            ?: displayName?.takeIf { it.isNotBlank() }
            ?: safeEmail.substringBefore("@")
        val initials = when {
            safeName.isNotBlank() -> safeName.take(2).uppercase()
            safeEmail.isNotBlank() -> safeEmail.take(2).uppercase()
            else -> "NN"
        }
        return UserUiModel(
            email = safeEmail,
            displayName = safeName,
            initials = initials,
            role = existingUser?.role,
            avatarUrl = existingUser?.avatarUrl ?: avatarUrl
        )
    }

    private companion object {
        /** Number of recent blocked requests surfaced on Home. */
        const val RECENT_REQUEST_LIMIT = 4
    }

    fun dismissUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun checkDnsDiagnostics(userTriggered: Boolean = false) {
        viewModelScope.launch {
            val url = _uiState.value.configuredBoxUrl
            val report = diagnoseDnsHealthUseCase?.invoke(url)
            val isShielded = report?.status == com.vibedevs3.netnest.domain.health.model.DnsShieldStatus.SHIELDED
            _uiState.update { current ->
                current.copy(
                    dnsDiagnosticReport = report,
                    userMessage = if (userTriggered && isShielded) {
                        "DNS Shield verified! 100% protected."
                    } else current.userMessage
                )
            }
        }
    }

    fun setDnsAutoCheck(enabled: Boolean) {
        if (!enabled) {
            dnsWatchJob?.cancel()
            dnsWatchJob = null
            return
        }
        if (dnsWatchJob?.isActive == true) return
        dnsWatchJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000) // ponytail: fixed poll while the card is visible. Shorten if router saves need faster feedback.
                checkDnsDiagnostics()
            }
        }
    }

    fun openRouterAssistant() {
        _uiState.update { it.copy(showRouterAssistantSheet = true) }
    }

    fun dismissRouterAssistant() {
        _uiState.update { it.copy(showRouterAssistantSheet = false) }
        checkDnsDiagnostics(userTriggered = true)
    }

}
