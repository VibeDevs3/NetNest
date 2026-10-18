package com.vibedevs3.netnest.feature.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.activity.model.QueryAction
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.ProfileSyncState
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LogoutLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.SetFilteringStatusUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase
import com.vibedevs3.netnest.feature.dashboard.model.BoxProtectionStatus
import com.vibedevs3.netnest.feature.dashboard.model.FamilyGlanceUiModel
import com.vibedevs3.netnest.feature.dashboard.model.RecentBlockedThreatUiModel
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
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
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
    private val getActivitySummaryUseCase: GetActivitySummaryUseCase,
    private val observeProfilesUseCase: ObserveProfilesUseCase? = null,
    private val getActivityEventsUseCase: GetActivityEventsUseCase? = null,
    private val pauseScheduleUseCase: PauseScheduleUseCase? = null,
    private val resumeScheduleUseCase: ResumeScheduleUseCase? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _navigationEvents = Channel<DashboardNavigationEvent>(Channel.BUFFERED)
    val navigationEvents = _navigationEvents.receiveAsFlow()

    private var currentUser: CloudUser? = null
    private var reachabilityJob: Job? = null
    private var cachedDevices: List<Device> = emptyList()
    private var cachedProfiles: List<Profile> = emptyList()

    init {
        observeCurrentUser()
        observeConfiguredBox()
        observeSchedules()
        observeDevices()
        observeProfiles()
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

    fun selectTab(tab: com.vibedevs3.netnest.feature.dashboard.model.DashboardTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectFamilySegment(segment: com.vibedevs3.netnest.feature.dashboard.model.FamilySegment) {
        _uiState.update { it.copy(familySegment = segment) }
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
                        isBoxReachable = if (!isConfigured) false else current.isBoxReachable,
                        isBoxConnected = if (!isConfigured) false else current.isBoxConnected,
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
                    isRefreshing = if (isPullToRefresh) true else it.isRefreshing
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
                        isTogglingFiltering = false,
                        protectionStatus = if (confirmed) BoxProtectionStatus.PROTECTED else BoxProtectionStatus.NOT_PROTECTED
                    )
                }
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
                val activeSchedule = schedules.firstOrNull { it.isCurrentlyActive() }
                val pausedSchedule = schedules.firstOrNull { it.isPaused }
                val firstSchedule = schedules.firstOrNull()

                _uiState.update { current ->
                    current.copy(
                        isScheduleActive = activeSchedule != null,
                        activeScheduleName = activeSchedule?.name,
                        activeScheduleEndTime = activeSchedule?.let { formatTime(it.endTime) },
                        isSchedulePaused = pausedSchedule != null,
                        schedulePausedUntil = pausedSchedule?.pausedUntil?.let { formatPausedTime(it) },
                        activeScheduleId = activeSchedule?.id ?: pausedSchedule?.id ?: firstSchedule?.id
                    )
                }
            }
        }
    }

    fun pauseProtection(durationMinutes: Int) {
        val scheduleId = _uiState.value.activeScheduleId ?: return
        if (_uiState.value.isPausingSchedule) return
        _uiState.update { it.copy(isPausingSchedule = true) }
        viewModelScope.launch {
            val result = pauseScheduleUseCase?.invoke(scheduleId, durationMinutes)
            _uiState.update { it.copy(isPausingSchedule = false) }
            if (result != null && result.isFailure) {
                _uiState.update { current ->
                    current.copy(errorMessage = result.exceptionOrNull()?.message ?: "Failed to pause schedule")
                }
            }
        }
    }

    fun resumeProtection() {
        val scheduleId = _uiState.value.activeScheduleId ?: return
        if (_uiState.value.isPausingSchedule) return
        _uiState.update { it.copy(isPausingSchedule = true) }
        viewModelScope.launch {
            val result = resumeScheduleUseCase?.invoke(scheduleId)
            _uiState.update { it.copy(isPausingSchedule = false) }
            if (result != null && result.isFailure) {
                _uiState.update { current ->
                    current.copy(errorMessage = result.exceptionOrNull()?.message ?: "Failed to resume schedule")
                }
            }
        }
    }

    private fun updateFamilyAndDeviceState() {
        val total = cachedDevices.size
        val protectedCount = cachedDevices.count { it.enabled }
        val unassigned = cachedDevices.count { it.profileId == null }
        val glanceList = cachedProfiles.map { p ->
            val assignedCount = cachedDevices.count { it.profileId == p.id }
            FamilyGlanceUiModel(
                id = p.id,
                name = p.name,
                initials = if (p.name.isNotBlank()) p.name.take(2).uppercase() else "CH",
                assignedDeviceCount = assignedCount,
                isProtected = p.enabled
            )
        }
        _uiState.update { current ->
            current.copy(
                totalDevicesCount = total,
                protectedDevicesCount = protectedCount,
                unassignedDevicesCount = unassigned,
                familyGlance = glanceList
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

    private fun observeProfiles() {
        val useCase = observeProfilesUseCase ?: return
        viewModelScope.launch {
            useCase().collect { profiles ->
                cachedProfiles = profiles
                updateFamilyAndDeviceState()
            }
        }
    }

    private fun fetchActivityMetrics() {
        viewModelScope.launch {
            val summaryResult = getActivitySummaryUseCase()
            if (summaryResult.isSuccess) {
                val summary = summaryResult.getOrNull()
                if (summary != null) {
                    _uiState.update { current ->
                        current.copy(
                            totalQueriesToday = summary.totalQueries,
                            blockedQueriesToday = summary.blockedQueries,
                            blockRatePercentage = summary.blockRatePercentage
                        )
                    }
                }
            }

            getActivityEventsUseCase?.let { getEvents ->
                val eventsResult = getEvents(limit = 3, action = QueryAction.BLOCK)
                if (eventsResult.isSuccess) {
                    val events = eventsResult.getOrNull().orEmpty()
                    val mappedThreats = events.map { event ->
                        RecentBlockedThreatUiModel(
                            id = event.id,
                            domain = event.domain,
                            category = event.category,
                            formattedTime = formatRelativeTime(event.timestamp)
                        )
                    }
                    _uiState.update { it.copy(recentBlockedThreats = mappedThreats) }
                }
            }
        }
    }

    private fun formatRelativeTime(iso: String): String {
        return try {
            val instant = Instant.parse(iso)
            val zdt = instant.atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(zdt)
        } catch (_: Exception) {
            iso
        }
    }

    private fun formatTime(raw: String): String {
        val parts = raw.split(':')
        return if (parts.size >= 2) "${parts[0]}:${parts[1]}" else raw
    }

    private fun formatPausedTime(pausedUntil: Long): String? {
        return try {
            val instant = java.time.Instant.ofEpochMilli(pausedUntil)
            val zdt = instant.atZone(java.time.ZoneId.systemDefault())
            java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(zdt)
        } catch (_: Exception) {
            null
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
}
