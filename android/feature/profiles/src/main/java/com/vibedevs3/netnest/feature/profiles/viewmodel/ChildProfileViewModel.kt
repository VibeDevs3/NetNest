package com.vibedevs3.netnest.feature.profiles.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.common.network.meansBoxOffline
import com.vibedevs3.netnest.core.common.time.NetNestTimeFormat
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.feature.profiles.model.AssignableDeviceUiModel
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.model.PROFILE_ID_NONE
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.CreatePolicyUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.SyncPoliciesUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.repository.CompanionPairingRepository
import com.vibedevs3.netnest.domain.profile.usecase.DeleteProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfileUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.UpdateProfileUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.usecase.CreateScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.DeleteScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.SyncSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileEvent
import com.vibedevs3.netnest.feature.profiles.model.ChildProfileUiState
import com.vibedevs3.netnest.feature.profiles.model.CompanionPairingStep
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class ChildCombinedData(
    val profile: Profile?,
    val assigned: List<Device>,
    val allDevices: List<Device>,
    val allProfiles: List<Profile>,
    val policy: Policy?,
    val schedules: List<Schedule>
)

@HiltViewModel
class ChildProfileViewModel @Inject constructor(
    private val observeProfileUseCase: ObserveProfileUseCase,
    private val observeProfilesUseCase: ObserveProfilesUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val observeSchedulesUseCase: ObserveSchedulesUseCase,
    private val syncPoliciesUseCase: SyncPoliciesUseCase,
    private val syncSchedulesUseCase: SyncSchedulesUseCase,
    private val syncDevicesUseCase: SyncDevicesUseCase,
    private val appSettingsRepository: AppSettingsRepository,
    private val createPolicyUseCase: CreatePolicyUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val deleteProfileUseCase: DeleteProfileUseCase,
    private val updateDeviceUseCase: UpdateDeviceUseCase,
    private val addPolicyRuleUseCase: AddPolicyRuleUseCase,
    private val deletePolicyRuleUseCase: DeletePolicyRuleUseCase,
    private val createScheduleUseCase: CreateScheduleUseCase,
    private val deleteScheduleUseCase: DeleteScheduleUseCase,
    private val toggleScheduleUseCase: ToggleScheduleUseCase,
    private val pauseScheduleUseCase: PauseScheduleUseCase,
    private val resumeScheduleUseCase: ResumeScheduleUseCase,
    private val companionPairingRepository: CompanionPairingRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private var activeProfileId: Int = savedStateHandle.get<Int>("profileId") ?: 0

    private var isCompanionPairedPref: Boolean
        get() = companionPairingRepository.isCompanionPaired(activeProfileId)
        set(value) {
            companionPairingRepository.setCompanionPaired(activeProfileId, value)
            savedStateHandle["companion_paired_$activeProfileId"] = value
        }

    private var savedCompanionPinPref: String
        get() = companionPairingRepository.getCompanionPin(activeProfileId).ifBlank {
            savedStateHandle.get<String>("companion_pin_$activeProfileId") ?: ""
        }
        set(value) {
            companionPairingRepository.setCompanionPin(activeProfileId, value)
            savedStateHandle["companion_pin_$activeProfileId"] = value
        }

    private val _uiState = MutableStateFlow(ChildProfileUiState(profileId = activeProfileId))
    val uiState: StateFlow<ChildProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ChildProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var pairingObservationJob: kotlinx.coroutines.Job? = null

    /** Tracks whether the parent has changed the assignment selection since the dialog opened. */
    private var assignmentsTouched = false

    init {
        val initialPin = savedCompanionPinPref
        _uiState.update {
            it.copy(
                isCompanionPaired = isCompanionPairedPref,
                pairCompanionPin = initialPin
            )
        }
        observeBoxConnection()
        syncInitialData()
        if (activeProfileId > 0) {
            observeChildData(activeProfileId)
            observeCompanionPairingState(activeProfileId)
        }
    }

    private fun observeCompanionPairingState(id: Int) {
        pairingObservationJob?.cancel()
        pairingObservationJob = viewModelScope.launch {
            launch {
                companionPairingRepository.observeCompanionPaired(id).collect { paired ->
                    _uiState.update { it.copy(isCompanionPaired = paired) }
                }
            }
            launch {
                companionPairingRepository.observeCompanionPin(id).collect { pin ->
                    if (pin.length == 4) {
                        _uiState.update { it.copy(pairCompanionPin = pin) }
                    }
                }
            }
        }
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val url = result.getOrNull()
                val configured = !url.isNullOrBlank()
                val ip = url
                    ?.removePrefix("http://")
                    ?.removePrefix("https://")
                    ?.substringBefore(":")
                    ?.trimEnd('/')
                    .orEmpty()
                _uiState.update {
                    it.copy(
                        isBoxConfigured = configured,
                        isBoxReachable = configured,
                        pairBoxIp = ip
                    )
                }
            }
        }
    }

    private fun syncInitialData() {
        viewModelScope.launch {
            try {
                syncPoliciesUseCase()
            } catch (_: Exception) {}
            try {
                syncSchedulesUseCase()
            } catch (_: Exception) {}
        }
    }

    fun initProfileId(id: Int) {
        if (id <= 0) return
        activeProfileId = id
        val isPaired = companionPairingRepository.isCompanionPaired(id)
        val pin = companionPairingRepository.getCompanionPin(id).ifBlank {
            savedStateHandle.get<String>("companion_pin_$id") ?: ""
        }
        val deviceName = companionPairingRepository.getCompanionDeviceName(id) ?: "Child Phone"
        _uiState.update {
            it.copy(
                profileId = id,
                isCompanionPaired = isPaired,
                pairCompanionPin = pin.ifBlank { it.pairCompanionPin },
                companionDeviceName = deviceName
            )
        }
        syncInitialData()
        observeChildData(id)
        observeCompanionPairingState(id)
    }

    private fun observeChildData(id: Int) {
        viewModelScope.launch {
            combine(
                observeProfileUseCase(id),
                observeDevicesUseCase(),
                observeProfilesUseCase(),
                observePoliciesUseCase(),
                observeSchedulesUseCase()
            ) { profile, devices, allProfiles, policies, schedules ->
                val assigned = devices.filter { it.profileId == id }
                val childPolicy = if (profile?.policyId != null) {
                    policies.find { it.id == profile.policyId }
                } else {
                    policies.firstOrNull()
                }
                val childSchedules = schedules.filter {
                    (profile?.policyId != null && it.policyId == profile.policyId) ||
                            (childPolicy != null && it.policyId == childPolicy.id)
                }
                ChildCombinedData(profile, assigned, devices, allProfiles, childPolicy, childSchedules)
            }.collect { data ->
                _uiState.update { current ->
                    val preservedSelections = current.assignableDevices
                        .filter { it.isSelected }.map { it.id }.toSet()
                    val profileMap = data.allProfiles.associateBy { it.id }
                    val clientDevices = data.allDevices.filter { dev ->
                        val cat = dev.deviceCategory?.lowercase().orEmpty()
                        val name = dev.name.lowercase()
                        cat !in setOf("router", "gateway", "access_point") &&
                            !name.contains("router") &&
                            !name.contains("gateway") &&
                            !name.contains("netnest") &&
                            !name.contains("linux appliance") &&
                            !dev.networkIdentifier.startsWith("ip-") &&
                            name != "none"
                    }
                    val assignable = clientDevices.map { dev ->
                        val assignedProfile = profileMap[dev.profileId]
                        AssignableDeviceUiModel(
                            id = dev.id,
                            name = dev.customName?.ifBlank { null } ?: dev.name,
                            ipAddress = dev.ipAddress ?: "Unknown IP",
                            macAddress = dev.networkIdentifier,
                            category = dev.deviceCategory,
                            connectedTime = (dev.presenceUpdatedAt ?: dev.lastSeen)?.let {
                                NetNestTimeFormat.formatIsoDateTime(it)
                            }.orEmpty(),
                            isConnected = dev.isOnline,
                            assignedProfileId = dev.profileId,
                            currentProfileName = assignedProfile?.name,
                            isAssignedToCurrentProfile = dev.profileId == id,
                            isProtectionEnabled = dev.enabled,
                            isSelected = if (assignmentsTouched) {
                                dev.id in preservedSelections
                            } else {
                                dev.profileId == data.profile?.id
                            }
                        )
                    }
                    val resolvedPolicy = when {
                        current.isSavingRule && current.policy != null -> current.policy
                        data.policy != null -> {
                            if (current.policy != null && current.policy.id == data.policy.id &&
                                data.policy.rules.isEmpty() && current.policy.rules.isNotEmpty()
                            ) {
                                data.policy.copy(rules = current.policy.rules)
                            } else {
                                data.policy
                            }
                        }
                        current.policy != null && (data.profile == null || data.profile.policyId == null || data.profile.policyId == current.policy.id) -> current.policy
                        else -> null
                    }
                    current.copy(
                        profileId = id,
                        profile = data.profile,
                        assignedDevices = data.assigned,
                        policy = resolvedPolicy,
                        schedules = data.schedules,
                        assignableDevices = assignable,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun toggleProtection(isProtected: Boolean) {
        val currentProfile = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingProtection = true) }
            val result = updateProfileUseCase(
                id = currentProfile.id,
                enabled = isProtected
            )
            if (result.isFailure) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to update protection status")))
            }
            _uiState.update { it.copy(isUpdatingProtection = false) }
        }
    }

    // --- Edit profile & Companion Pairing ---

    fun openPairCompanionSheet() {
        val existingPin = savedCompanionPinPref.ifBlank { _uiState.value.pairCompanionPin }
        if (existingPin.length == 4) {
            // Established child profile PIN already exists! Jump straight to waiting/session active.
            _uiState.update {
                it.copy(
                    showPairCompanionSheet = true,
                    pairCompanionStep = CompanionPairingStep.WAITING_FOR_CHILD,
                    pairCompanionPin = existingPin,
                    isPairingActive = true
                )
            }
        } else {
            // First device pairing: prompt parent to create their 4-digit PIN
            _uiState.update {
                it.copy(
                    showPairCompanionSheet = true,
                    pairCompanionStep = CompanionPairingStep.CREATE_PIN,
                    pairCompanionPin = "",
                    isPairingActive = false
                )
            }
        }
    }

    fun updateCompanionPin(pin: String) {
        val sanitized = pin.filter { it.isDigit() }.take(4)
        _uiState.update { it.copy(pairCompanionPin = sanitized) }
    }

    fun startPairingSession(pin: String) {
        val sanitized = pin.filter { it.isDigit() }.take(4)
        savedCompanionPinPref = sanitized
        _uiState.update {
            it.copy(
                pairCompanionPin = sanitized,
                pairCompanionStep = CompanionPairingStep.WAITING_FOR_CHILD,
                isPairingActive = true
            )
        }
    }

    fun editPairingPin() {
        _uiState.update {
            it.copy(
                pairCompanionStep = CompanionPairingStep.CREATE_PIN,
                isPairingActive = false
            )
        }
    }

    fun onCompanionPairedSuccess() {
        isCompanionPairedPref = true
        _uiState.update {
            it.copy(
                isCompanionPaired = true,
                pairCompanionStep = CompanionPairingStep.PAIRED_SUCCESS,
                isPairingActive = false
            )
        }
    }

    fun finishPairingAndDismiss() {
        isCompanionPairedPref = true
        val existingPin = savedCompanionPinPref.ifBlank { _uiState.value.pairCompanionPin }
        _uiState.update {
            it.copy(
                isCompanionPaired = true,
                showPairCompanionSheet = false,
                pairCompanionStep = if (existingPin.length == 4) CompanionPairingStep.WAITING_FOR_CHILD else CompanionPairingStep.CREATE_PIN,
                isPairingActive = false
            )
        }
    }

    fun onCompanionPinChangedFromChild(newPin: String) {
        val sanitized = newPin.filter { it.isDigit() }.take(4)
        if (sanitized.length == 4) {
            savedCompanionPinPref = sanitized
            isCompanionPairedPref = true
            _uiState.update {
                it.copy(
                    pairCompanionPin = sanitized,
                    isCompanionPaired = true
                )
            }
        }
    }

    fun cancelPairingSession() {
        dismissPairCompanionSheet()
    }

    fun dismissPairCompanionSheet() {
        val existingPin = savedCompanionPinPref.ifBlank { _uiState.value.pairCompanionPin }
        _uiState.update {
            it.copy(
                showPairCompanionSheet = false,
                pairCompanionStep = if (existingPin.length == 4) CompanionPairingStep.WAITING_FOR_CHILD else CompanionPairingStep.CREATE_PIN,
                isPairingActive = false
            )
        }
    }

    // --- Companion Device Management ---

    fun openManageCompanionSheet() {
        _uiState.update { it.copy(showManageCompanionSheet = true) }
    }

    fun dismissManageCompanionSheet() {
        _uiState.update { it.copy(showManageCompanionSheet = false) }
    }

    fun openUnpairCompanionDialog() {
        _uiState.update { it.copy(showUnpairCompanionDialog = true) }
    }

    fun dismissUnpairCompanionDialog() {
        _uiState.update { it.copy(showUnpairCompanionDialog = false) }
    }

    fun unpairCompanionDevice() {
        companionPairingRepository.clearPairing(activeProfileId)
        isCompanionPairedPref = false
        _uiState.update {
            it.copy(
                isCompanionPaired = false,
                showManageCompanionSheet = false,
                showUnpairCompanionDialog = false
            )
        }
    }

    fun openEditDialog() {
        _uiState.update { it.copy(showEditDialog = true) }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(showEditDialog = false) }
    }

    fun openAssignDevicesDialog() {
        assignmentsTouched = false
        val assignedIds = _uiState.value.assignedDevices.map { it.id }.toSet()
        _uiState.update { current ->
            val updated = current.assignableDevices.map { dev ->
                dev.copy(isSelected = dev.id in assignedIds)
            }
            current.copy(
                assignableDevices = updated,
                showAssignDevicesDialog = true
            )
        }
        refreshAssignableDevices()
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
            val reachable = !result.exceptionOrNull().meansBoxOffline()
            _uiState.update { current ->
                current.copy(
                    isSyncingDevices = false,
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

    fun dismissAssignDevicesDialog() {
        _uiState.update { it.copy(showAssignDevicesDialog = false) }
    }

    fun saveDeviceAssignments() {
        val currentProfile = _uiState.value.profile ?: return
        val newlySelected = _uiState.value.assignableDevices
            .filter { it.isSelected }
            .map { it.id }
            .toSet()
        val previouslyAssigned = _uiState.value.assignedDevices
            .map { it.id }
            .toSet()

        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingDevices = true) }
            var hasFailure = false
            (previouslyAssigned - newlySelected).forEach { devId ->
                val res = updateDeviceUseCase(id = devId, profileId = PROFILE_ID_NONE)
                if (res.isFailure) hasFailure = true
            }
            (newlySelected - previouslyAssigned).forEach { devId ->
                val res = updateDeviceUseCase(id = devId, profileId = currentProfile.id)
                if (res.isFailure) hasFailure = true
            }
            _uiState.update { it.copy(isSyncingDevices = false, showAssignDevicesDialog = false) }
            if (hasFailure) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to update some device assignments")))
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Devices updated successfully")))
            }
        }
    }

    fun onToggleAssignableDevice(deviceId: Int) {
        assignmentsTouched = true
        _uiState.update { current ->
            val updated = current.assignableDevices.map { dev ->
                if (dev.id == deviceId) dev.copy(isSelected = !dev.isSelected) else dev
            }
            current.copy(assignableDevices = updated)
        }
    }

    fun onClearAllAssignableDevices() {
        assignmentsTouched = true
        _uiState.update { current ->
            val updated = current.assignableDevices.map { it.copy(isSelected = false) }
            current.copy(assignableDevices = updated)
        }
    }

    fun updateProfile(name: String, ageStage: String, selectedDeviceIds: List<Int>, avatarKey: String?) {
        val currentProfile = _uiState.value.profile ?: return
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingProfile = true) }
            val descriptionWithAvatar = KidAvatarHelper.buildDescription(avatarKey, ageStage)
            val result = updateProfileUseCase(
                id = currentProfile.id,
                name = trimmedName,
                description = descriptionWithAvatar
            )
            if (result.isSuccess) {
                // Update device assignments: unassign old, assign new
                val previouslyAssigned = _uiState.value.assignedDevices.map { it.id }.toSet()
                val newlySelected = selectedDeviceIds.toSet()
                (previouslyAssigned - newlySelected).forEach { updateDeviceUseCase(id = it, profileId = PROFILE_ID_NONE) }
                (newlySelected - previouslyAssigned).forEach { updateDeviceUseCase(id = it, profileId = currentProfile.id) }
                _uiState.update { it.copy(isUpdatingProfile = false, showEditDialog = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Profile updated successfully")))
            } else {
                _uiState.update { it.copy(isUpdatingProfile = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to update profile")))
            }
        }
    }

    // --- Delete profile ---

    fun openDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        val currentProfile = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            val result = deleteProfileUseCase(id = currentProfile.id)
            _uiState.update { it.copy(isDeleting = false, showDeleteDialog = false) }
            if (result.isSuccess) {
                _events.send(ChildProfileEvent.NavigateBack)
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to delete profile")))
            }
        }
    }

    // --- Policy rules ---

    private suspend fun ensurePolicy(): Policy? {
        val currentProfile = _uiState.value.profile
        val targetProfileId = currentProfile?.id ?: activeProfileId

        val existingPolicy = _uiState.value.policy
        if (existingPolicy != null) {
            if (currentProfile != null && currentProfile.policyId == null && targetProfileId > 0) {
                updateProfileUseCase(id = targetProfileId, policyId = existingPolicy.id)
            }
            return existingPolicy
        }

        try {
            syncPoliciesUseCase()
        } catch (_: Exception) {}

        // Query policies from repository
        val profileName = currentProfile?.name?.ifBlank { null }
            ?: _uiState.value.childName.ifBlank { "Child" }
        val policies = observePoliciesUseCase().first()
        val matchingPolicy = if (currentProfile?.policyId != null) {
            policies.find { it.id == currentProfile.policyId }
        } else {
            policies.find { it.name.equals("$profileName Policy", ignoreCase = true) }
                ?: policies.firstOrNull()
        }
        if (matchingPolicy != null) {
            if (currentProfile != null && currentProfile.policyId != matchingPolicy.id && targetProfileId > 0) {
                updateProfileUseCase(id = targetProfileId, policyId = matchingPolicy.id)
            }
            _uiState.update { it.copy(policy = matchingPolicy) }
            return matchingPolicy
        }

        val createResult = createPolicyUseCase(
            name = "$profileName Policy",
            safeSearch = false,
            safeBrowsing = false,
            parentalControl = true
        )

        val createdPolicy = createResult.getOrNull()
        if (createdPolicy != null) {
            if (targetProfileId > 0) {
                updateProfileUseCase(id = targetProfileId, policyId = createdPolicy.id)
            }
            _uiState.update { it.copy(policy = createdPolicy) }
            return createdPolicy
        }

        return null
    }

    fun toggleCategory(category: String, shouldBlock: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingRule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy")))
                return@launch
            }
            val target = category.lowercase()
            val existingRule = currentPolicy.rules.find {
                it.type.equals("CATEGORY", ignoreCase = true) &&
                        it.target.equals(target, ignoreCase = true)
            }

            if (shouldBlock) {
                val optimisticRule = PolicyRule(
                    id = existingRule?.id ?: 0,
                    policyId = currentPolicy.id,
                    type = "CATEGORY",
                    target = target,
                    action = "BLOCK",
                    enabled = true
                )
                val updatedRules = currentPolicy.rules.filterNot {
                    it.type.equals("CATEGORY", ignoreCase = true) &&
                            it.target.equals(target, ignoreCase = true)
                } + optimisticRule
                _uiState.update { it.copy(policy = currentPolicy.copy(rules = updatedRules)) }

                if (existingRule != null && existingRule.id > 0) {
                    deletePolicyRuleUseCase(existingRule.id)
                }
                val result = addPolicyRuleUseCase(currentPolicy.id, "CATEGORY", target, "BLOCK")
                if (result.isSuccess) {
                    val savedRule = result.getOrNull() ?: optimisticRule
                    val confirmedRules = _uiState.value.policy?.rules.orEmpty().filterNot {
                        it.type.equals("CATEGORY", ignoreCase = true) &&
                                it.target.equals(target, ignoreCase = true)
                    } + savedRule
                    _uiState.update { it.copy(policy = it.policy?.copy(rules = confirmedRules), isSavingRule = false) }
                } else {
                    _uiState.update { it.copy(policy = currentPolicy, isSavingRule = false) }
                    _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to update category rule")))
                }
            } else {
                val updatedRules = currentPolicy.rules.filterNot {
                    it.type.equals("CATEGORY", ignoreCase = true) &&
                            it.target.equals(target, ignoreCase = true)
                }
                _uiState.update { it.copy(policy = currentPolicy.copy(rules = updatedRules)) }

                if (existingRule != null && existingRule.id > 0) {
                    val result = deletePolicyRuleUseCase(existingRule.id)
                    if (result.isFailure) {
                        _uiState.update { it.copy(policy = currentPolicy, isSavingRule = false) }
                        _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to remove category rule")))
                    } else {
                        _uiState.update { it.copy(isSavingRule = false) }
                    }
                } else {
                    _uiState.update { it.copy(isSavingRule = false) }
                }
            }
        }
    }

    fun toggleService(serviceKey: String, shouldBlock: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingRule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy")))
                return@launch
            }
            val target = serviceKey.lowercase()
            val existingRule = currentPolicy.rules.find {
                it.type.equals("SERVICE", ignoreCase = true) &&
                        it.target.equals(target, ignoreCase = true)
            }

            if (shouldBlock) {
                val optimisticRule = PolicyRule(
                    id = existingRule?.id ?: 0,
                    policyId = currentPolicy.id,
                    type = "SERVICE",
                    target = target,
                    action = "BLOCK",
                    enabled = true
                )
                val updatedRules = currentPolicy.rules.filterNot {
                    it.type.equals("SERVICE", ignoreCase = true) &&
                            it.target.equals(target, ignoreCase = true)
                } + optimisticRule
                _uiState.update { it.copy(policy = currentPolicy.copy(rules = updatedRules)) }

                if (existingRule != null && existingRule.id > 0) {
                    deletePolicyRuleUseCase(existingRule.id)
                }
                val result = addPolicyRuleUseCase(currentPolicy.id, "SERVICE", target, "BLOCK")
                if (result.isSuccess) {
                    val savedRule = result.getOrNull() ?: optimisticRule
                    val confirmedRules = _uiState.value.policy?.rules.orEmpty().filterNot {
                        it.type.equals("SERVICE", ignoreCase = true) &&
                                it.target.equals(target, ignoreCase = true)
                    } + savedRule
                    _uiState.update { it.copy(policy = it.policy?.copy(rules = confirmedRules), isSavingRule = false) }
                } else {
                    _uiState.update { it.copy(policy = currentPolicy, isSavingRule = false) }
                    _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to update service rule")))
                }
            } else {
                val updatedRules = currentPolicy.rules.filterNot {
                    it.type.equals("SERVICE", ignoreCase = true) &&
                            it.target.equals(target, ignoreCase = true)
                }
                _uiState.update { it.copy(policy = currentPolicy.copy(rules = updatedRules)) }

                if (existingRule != null && existingRule.id > 0) {
                    val result = deletePolicyRuleUseCase(existingRule.id)
                    if (result.isFailure) {
                        _uiState.update { it.copy(policy = currentPolicy, isSavingRule = false) }
                        _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to remove service rule")))
                    } else {
                        _uiState.update { it.copy(isSavingRule = false) }
                    }
                } else {
                    _uiState.update { it.copy(isSavingRule = false) }
                }
            }
        }
    }

    fun openAddDomainRuleDialog() {
        _uiState.update { it.copy(showAddDomainRuleDialog = true) }
    }

    fun dismissAddDomainRuleDialog() {
        _uiState.update { it.copy(showAddDomainRuleDialog = false) }
    }

    fun addDomainRule(domain: String, isBlock: Boolean) {
        val normalized = domain.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .trim()
        if (normalized.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingRule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy for this profile")))
                return@launch
            }
            val action = if (isBlock) "BLOCK" else "ALLOW"
            val result = addPolicyRuleUseCase(currentPolicy.id, "DOMAIN", normalized, action)
            if (result.isSuccess) {
                val newRule = result.getOrNull()
                if (newRule != null) {
                    val confirmedRules = _uiState.value.policy?.rules.orEmpty().filterNot {
                        it.type.equals("DOMAIN", ignoreCase = true) &&
                                it.target.equals(normalized, ignoreCase = true)
                    } + newRule
                    _uiState.update { it.copy(policy = it.policy?.copy(rules = confirmedRules), isSavingRule = false, showAddDomainRuleDialog = false) }
                } else {
                    _uiState.update { it.copy(isSavingRule = false, showAddDomainRuleDialog = false) }
                }
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to add rule")))
                _uiState.update { it.copy(isSavingRule = false, showAddDomainRuleDialog = false) }
            }
        }
    }

    fun deleteRule(ruleId: Int) {
        viewModelScope.launch {
            val currentPolicy = _uiState.value.policy
            if (currentPolicy != null) {
                val updatedRules = currentPolicy.rules.filterNot { it.id == ruleId }
                _uiState.update { it.copy(policy = currentPolicy.copy(rules = updatedRules)) }
            }
            deletePolicyRuleUseCase(ruleId)
        }
    }

    // --- Schedules ---

    fun openAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = true) }
    }

    fun dismissAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = false) }
    }

    fun addSchedule(name: String, startTime: String, endTime: String, days: String) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return
        val currentProfileId = _uiState.value.profileId
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSchedule = true) }
            val currentPolicy = ensurePolicy()
            if (currentPolicy == null) {
                _uiState.update { it.copy(isSavingSchedule = false) }
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Failed to configure policy for schedule")))
                return@launch
            }
            val result = createScheduleUseCase(
                name = trimmedName,
                policyId = currentPolicy.id,
                days = days,
                startTime = startTime,
                endTime = endTime,
                targetProfileId = currentProfileId
            )
            if (result.isFailure) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to create schedule")))
            }
            _uiState.update { it.copy(isSavingSchedule = false, showAddScheduleDialog = false) }
        }
    }

    fun toggleSchedule(scheduleId: Int, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingScheduleId = scheduleId) }
            toggleScheduleUseCase(scheduleId, enabled)
            _uiState.update { it.copy(isTogglingScheduleId = null) }
        }
    }

    fun deleteSchedule(scheduleId: Int) {
        viewModelScope.launch {
            deleteScheduleUseCase(scheduleId)
        }
    }

    fun grantBonusTime(scheduleId: Int, durationMinutes: Int = 30) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPausingScheduleId = scheduleId) }
            val result = pauseScheduleUseCase(scheduleId, durationMinutes)
            _uiState.update { it.copy(isPausingScheduleId = null) }
            if (result.isSuccess) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Allowed $durationMinutes min extra internet")))
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to allow extra internet")))
            }
        }
    }

    fun resumeScheduleProtection(scheduleId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPausingScheduleId = scheduleId) }
            val result = resumeScheduleUseCase(scheduleId)
            _uiState.update { it.copy(isPausingScheduleId = null) }
            if (result.isSuccess) {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString("Schedule protection resumed")))
            } else {
                _events.send(ChildProfileEvent.ShowMessage(UiText.DynamicString(result.exceptionOrNull()?.message ?: "Failed to resume schedule")))
            }
        }
    }
}
