package com.vibedevs3.netnest.feature.profiles.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.feature.profiles.model.AssignableDeviceUiModel
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.feature.profiles.model.ChildShortcutUiModel
import com.vibedevs3.netnest.feature.profiles.model.ShortcutType
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.usecase.CreateProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.DeleteProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.SyncProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.UpdateProfileUseCase
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.AssignedDeviceChipUiModel
import com.vibedevs3.netnest.feature.profiles.model.ChildrenEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildrenUiState
import com.vibedevs3.netnest.feature.profiles.model.PolicyUiOption
import com.vibedevs3.netnest.feature.profiles.model.ProfileUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class ChildrenViewModel @Inject constructor(
    private val observeProfilesUseCase: ObserveProfilesUseCase,
    private val syncProfilesUseCase: SyncProfilesUseCase,
    private val createProfileUseCase: CreateProfileUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val deleteProfileUseCase: DeleteProfileUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val syncDevicesUseCase: SyncDevicesUseCase,
    private val updateDeviceUseCase: UpdateDeviceUseCase,
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val observeSchedulesUseCase: ObserveSchedulesUseCase,
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChildrenUiState())
    val uiState: StateFlow<ChildrenUiState> = _uiState.asStateFlow()

    private val _events = Channel<ChildrenEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeBoxConnection()
        observePersistedData()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConfigured = !configuredUrl.isNullOrBlank()
                _uiState.update {
                    it.copy(
                        isBoxConfigured = isConfigured,
                        isBoxConnected = if (isConfigured) it.isBoxConnected else false,
                        isBoxReachable = if (isConfigured) it.isBoxReachable else false
                    )
                }

                if (isConfigured) {
                    refreshProfiles(isInitial = true)
                }
            }
        }
    }

    private fun observePersistedData() {
        viewModelScope.launch {
            combine(
                observeProfilesUseCase(),
                observeDevicesUseCase(),
                observePoliciesUseCase(),
                observeSchedulesUseCase()
            ) { profiles, devices, policies, schedules ->
                val policyMap = policies.associateBy { it.id }
                val uiModels = mapToUiModels(profiles, devices, policyMap, schedules)
                val policyOptions = policies.map { PolicyUiOption(it.id, it.name) }
                val clientDevices = devices.filter { device ->
                    val cat = device.deviceCategory?.lowercase().orEmpty()
                    val name = device.name.lowercase()
                    cat !in setOf("router", "gateway", "access_point") &&
                        !name.contains("router") &&
                        !name.contains("gateway") &&
                        !name.contains("netnest") &&
                        !name.contains("linux appliance") &&
                        !device.networkIdentifier.startsWith("ip-") &&
                        name != "none"
                }
                val assignable = clientDevices.map { device ->
                    val assignedProfile = profiles.find { it.id == device.profileId }
                    AssignableDeviceUiModel(
                        id = device.id,
                        name = device.customName?.ifBlank { null } ?: device.name,
                        ipAddress = device.ipAddress ?: "Unknown IP",
                        macAddress = device.networkIdentifier,
                        category = device.deviceCategory,
                        connectedTime = (device.presenceUpdatedAt ?: device.lastSeen)?.let {
                            NetNestTimeFormat.formatIsoDateTime(it)
                        }.orEmpty(),
                        isConnected = device.isOnline,
                        assignedProfileId = device.profileId,
                        currentProfileName = assignedProfile?.name,
                        isAssignedToCurrentProfile = false,
                        isProtectionEnabled = device.enabled,
                        isSelected = false
                    )
                }
                Triple(uiModels, policyOptions, assignable)
            }.collect { (uiModels, policyOptions, assignable) ->
                _uiState.update { current ->
                    val updatedDetail = current.selectedProfileForDetail?.let { selected ->
                        uiModels.find { it.id == selected.id }
                    }
                    val preservedSelections = current.assignableDevices.filter { it.isSelected }.map { it.id }.toSet()
                    val mergedAssignable = assignable.map { dev ->
                        if (preservedSelections.contains(dev.id)) dev.copy(isSelected = true) else dev
                    }
                    current.copy(
                        profiles = uiModels,
                        availablePolicies = policyOptions,
                        assignableDevices = mergedAssignable,
                        isLoading = false,
                        selectedProfileForDetail = updatedDetail
                    )
                }
            }
        }
    }

    fun refreshProfiles(isInitial: Boolean = false) {
        if (!_uiState.value.isBoxConfigured) return

        viewModelScope.launch {
            _uiState.update {
                if (isInitial && it.profiles.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }

            val syncResult = syncProfilesUseCase()
            val reachable = syncResult.isSuccess
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isBoxConnected = reachable,
                    isBoxReachable = reachable,
                    errorMessage = if (!reachable && !isInitial) {
                        UiText.StringResource(R.string.profiles_error_sync_failed)
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun onConnectBoxClicked() {
        viewModelScope.launch {
            _events.send(ChildrenEvent.NavigateToConnectBox)
        }
    }

    fun onShowCreateClicked() {
        _uiState.update { current ->
            val resetDevices = current.assignableDevices.map { it.copy(isSelected = false) }
            current.copy(
                showCreateDialog = true,
                createNameInput = "",
                createDescInput = "",
                createPolicyIdInput = current.availablePolicies.firstOrNull()?.id,
                assignableDevices = resetDevices,
                isCreating = false
            )
        }
        // Scan before the dialog can be used so the list is never stale.
        if (_uiState.value.isBoxConfigured) {
            refreshAssignableDevices()
        }
    }

    fun onDismissCreateDialog() {
        _uiState.update {
            it.copy(
                showCreateDialog = false,
                isCreating = false,
                createNameInput = "",
                createDescInput = "",
                createPolicyIdInput = null
            )
        }
    }

    fun onToggleAssignableDevice(deviceId: Int) {
        _uiState.update { current ->
            val updated = current.assignableDevices.map { dev ->
                if (dev.id == deviceId) dev.copy(isSelected = !dev.isSelected) else dev
            }
            current.copy(assignableDevices = updated)
        }
    }

    fun onClearAllAssignableDevices() {
        _uiState.update { current ->
            val updated = current.assignableDevices.map { it.copy(isSelected = false) }
            current.copy(assignableDevices = updated)
        }
    }

    fun refreshAssignableDevices() {
        if (!_uiState.value.isBoxConfigured) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingDevices = true) }
            val result = try {
                syncDevicesUseCase(forceDiscovery = true)
            } catch (e: Exception) {
                Result.failure(e)
            }
            val reachable = result.isSuccess
            _uiState.update { current ->
                current.copy(
                    isSyncingDevices = false,
                    isBoxConnected = reachable,
                    isBoxReachable = reachable,
                    isDeviceListFresh = reachable,
                    assignableDevices = if (reachable) {
                        current.assignableDevices
                    } else {
                        current.assignableDevices.map { it.copy(isConnected = false) }
                    }
                )
            }
        }
    }

    fun createChildProfile(
        name: String,
        ageStage: String,
        selectedDeviceIds: List<Int>,
        avatarKey: String? = null
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true) }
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
                        isCreating = false,
                        showCreateDialog = false,
                        createNameInput = "",
                        createDescInput = ""
                    )
                }
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_success_created)))
            } else {
                _uiState.update {
                    it.copy(
                        isCreating = false,
                        errorMessage = UiText.StringResource(R.string.profiles_error_create_failed)
                    )
                }
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_create_failed)))
            }
        }
    }

    fun onCreateNameChanged(name: String) {
        _uiState.update { it.copy(createNameInput = name) }
    }

    fun onCreateDescChanged(desc: String) {
        _uiState.update { it.copy(createDescInput = desc) }
    }

    fun onCreatePolicySelected(policyId: Int?) {
        _uiState.update { it.copy(createPolicyIdInput = policyId) }
    }

    fun onConfirmCreate() {
        val name = _uiState.value.createNameInput.trim()
        if (name.isBlank()) return
        val desc = _uiState.value.createDescInput.trim().ifBlank { null }
        val policyId = _uiState.value.createPolicyIdInput

        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true) }
            val result = createProfileUseCase(name = name, description = desc, policyId = policyId)
            _uiState.update {
                it.copy(
                    isCreating = false,
                    showCreateDialog = false,
                    createNameInput = "",
                    createDescInput = "",
                    createPolicyIdInput = null
                )
            }
            if (result.isSuccess) {
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_success_created)))
            } else {
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_create_failed)))
            }
        }
    }

    fun onEditClicked(profile: ProfileUiModel) {
        _uiState.update {
            it.copy(
                selectedProfileForEdit = profile,
                editNameInput = profile.name,
                editDescInput = profile.description.orEmpty(),
                editPolicyIdInput = profile.policyId,
                isEditing = false
            )
        }
    }

    fun onEditNameChanged(name: String) {
        _uiState.update { it.copy(editNameInput = name) }
    }

    fun onEditDescChanged(desc: String) {
        _uiState.update { it.copy(editDescInput = desc) }
    }

    fun onEditPolicySelected(policyId: Int?) {
        _uiState.update { it.copy(editPolicyIdInput = policyId) }
    }

    fun onConfirmEdit() {
        val profile = _uiState.value.selectedProfileForEdit ?: return
        val newName = _uiState.value.editNameInput.trim()
        if (newName.isBlank()) return
        val newDesc = _uiState.value.editDescInput.trim().ifBlank { null }
        val policyId = _uiState.value.editPolicyIdInput

        viewModelScope.launch {
            _uiState.update { it.copy(isEditing = true) }
            val result = updateProfileUseCase(id = profile.id, name = newName, description = newDesc, policyId = policyId)
            _uiState.update {
                it.copy(
                    isEditing = false,
                    selectedProfileForEdit = null,
                    editNameInput = "",
                    editDescInput = "",
                    editPolicyIdInput = null
                )
            }
            if (result.isSuccess) {
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_success_updated)))
            } else {
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_update_failed)))
            }
        }
    }

    fun onToggleProtection(profile: ProfileUiModel, isProtected: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(updatingProfileId = profile.id) }
            val result = updateProfileUseCase(id = profile.id, enabled = isProtected)
            _uiState.update { it.copy(updatingProfileId = null) }
            if (result.isFailure) {
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_update_failed)))
            }
        }
    }

    fun onDeleteClicked(profile: ProfileUiModel) {
        _uiState.update {
            it.copy(
                selectedProfileForDelete = profile,
                isDeleting = false
            )
        }
    }

    fun onConfirmDelete() {
        val profile = _uiState.value.selectedProfileForDelete ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            val result = deleteProfileUseCase(id = profile.id)
            _uiState.update {
                it.copy(
                    isDeleting = false,
                    selectedProfileForDelete = null
                )
            }
            if (result.isSuccess) {
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_success_deleted)))
            } else {
                _events.send(ChildrenEvent.ShowMessage(UiText.StringResource(R.string.profiles_error_delete_failed)))
            }
        }
    }

    fun onProfileClicked(profile: ProfileUiModel) {
        _uiState.update { it.copy(selectedProfileForDetail = profile) }
    }

    private fun mapToUiModels(
        profiles: List<Profile>,
        devices: List<Device>,
        policyMap: Map<Int, Policy>,
        schedules: List<Schedule>
    ): List<ProfileUiModel> {
        val devicesCountByProfile = devices.groupBy { it.profileId }
        return profiles.map { profile ->
            val assignedDevices = devicesCountByProfile[profile.id] ?: emptyList()
            val deviceCount = assignedDevices.size
            val deviceChips = assignedDevices.map { dev ->
                AssignedDeviceChipUiModel(
                    id = dev.id,
                    name = dev.customName?.ifBlank { null } ?: dev.name.ifBlank { dev.networkIdentifier },
                    category = dev.deviceCategory
                )
            }
            val deviceNames = deviceChips.map { it.name }
            val initial = profile.name.trim().take(1).uppercase().ifBlank { "?" }
            val colorIndex = abs(profile.id) % 4
            val childPolicy = profile.policyId?.let { policyMap[it] }
            val policyName = childPolicy?.name

            val childSchedules = schedules.filter {
                (profile.policyId != null && it.policyId == profile.policyId) ||
                    (childPolicy != null && it.policyId == childPolicy.id)
            }
            val shortcuts = buildShortcuts(childPolicy, childSchedules)

            ProfileUiModel(
                id = profile.id,
                name = profile.name.ifBlank { "Child Profile" },
                description = profile.description,
                isProtected = profile.enabled,
                policyId = profile.policyId,
                policyName = policyName,
                linkedDeviceCount = deviceCount,
                linkedDeviceNames = deviceNames,
                linkedDevices = deviceChips,
                shortcuts = shortcuts,
                avatarInitial = initial,
                avatarColorIndex = colorIndex
            )
        }
    }

    private fun buildShortcuts(
        policy: Policy?,
        schedules: List<Schedule>
    ): List<ChildShortcutUiModel> {
        val shortcuts = mutableListOf<ChildShortcutUiModel>()

        // 1. Internet Schedules
        val enabledSchedules = schedules.filter { it.enabled }
        enabledSchedules.forEach { schedule ->
            val timeRange = NetNestTimeFormat.formatWallClockRange(schedule.startTime, schedule.endTime)
            val scheduleLabel = if (schedule.name.isNotBlank()) {
                "${schedule.name} ($timeRange)"
            } else {
                timeRange
            }
            shortcuts.add(
                ChildShortcutUiModel(
                    id = "schedule_${schedule.id}",
                    label = scheduleLabel,
                    type = ShortcutType.SCHEDULE,
                    isHighlighted = schedule.isCurrentlyActive(),
                    isPaused = schedule.isPaused
                )
            )
        }

        // 2. Apps & Games (Blocked services and categories)
        if (policy != null) {
            val blockedServices = policy.rules
                .filter { it.type.equals("SERVICE", ignoreCase = true) && it.action.equals("BLOCK", ignoreCase = true) && it.enabled }
                .map { formatServiceName(it.target) }

            val isGamingBlocked = policy.rules.any {
                it.type.equals("CATEGORY", ignoreCase = true) &&
                    it.target.equals("gaming", ignoreCase = true) &&
                    it.action.equals("BLOCK", ignoreCase = true) &&
                    it.enabled
            }

            val isSocialBlocked = policy.rules.any {
                it.type.equals("CATEGORY", ignoreCase = true) &&
                    it.target.equals("social", ignoreCase = true) &&
                    it.action.equals("BLOCK", ignoreCase = true) &&
                    it.enabled
            }

            val allBlockedApps = mutableListOf<String>()
            if (isGamingBlocked) allBlockedApps.add("Gaming")
            if (isSocialBlocked) allBlockedApps.add("Social Media")
            allBlockedApps.addAll(blockedServices)

            if (allBlockedApps.isNotEmpty()) {
                val label = if (allBlockedApps.size <= 2) {
                    allBlockedApps.joinToString(", ")
                } else {
                    "${allBlockedApps.take(2).joinToString(", ")} +${allBlockedApps.size - 2}"
                }
                shortcuts.add(
                    ChildShortcutUiModel(
                        id = "blocked_apps",
                        label = label,
                        type = ShortcutType.BLOCKED_APPS
                    )
                )
            }

            // 3. Others: Web filtering & content shields
            if (policy.safeSearchEnabled) {
                shortcuts.add(
                    ChildShortcutUiModel(
                        id = "web_safesearch",
                        label = "SafeSearch",
                        type = ShortcutType.WEB_FILTER
                    )
                )
            }
            if (policy.safeBrowsingEnabled) {
                shortcuts.add(
                    ChildShortcutUiModel(
                        id = "web_safebrowsing",
                        label = "Web Shield",
                        type = ShortcutType.WEB_FILTER
                    )
                )
            }
            val isAdultBlocked = policy.rules.any {
                it.type.equals("CATEGORY", ignoreCase = true) &&
                    it.target.equals("adult", ignoreCase = true) &&
                    it.action.equals("BLOCK", ignoreCase = true) &&
                    it.enabled
            }
            if (isAdultBlocked) {
                shortcuts.add(
                    ChildShortcutUiModel(
                        id = "web_adult",
                        label = "Adult Blocked",
                        type = ShortcutType.WEB_FILTER
                    )
                )
            }
        }

        // 4. Quick setup nudge if no restrictions configured yet
        if (shortcuts.isEmpty()) {
            shortcuts.add(
                ChildShortcutUiModel(
                    id = "quick_setup",
                    label = "Set Schedules or Limits",
                    type = ShortcutType.QUICK_SETUP
                )
            )
        }

        return shortcuts
    }

    private fun formatServiceName(target: String): String {
        return when (target.lowercase()) {
            "youtube" -> "YouTube"
            "tiktok" -> "TikTok"
            "instagram" -> "Instagram"
            "facebook" -> "Facebook"
            "discord" -> "Discord"
            "roblox" -> "Roblox"
            "pubg" -> "PUBG"
            "freefire" -> "Free Fire"
            "fcmobile" -> "FC Mobile"
            "efootball" -> "eFootball"
            else -> target.replaceFirstChar { it.uppercase() }
        }
    }
}
