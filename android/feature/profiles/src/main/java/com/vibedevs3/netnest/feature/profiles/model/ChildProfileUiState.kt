package com.vibedevs3.netnest.feature.profiles.model

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.schedule.model.Schedule

enum class CompanionPairingStep {
    CREATE_PIN,
    WAITING_FOR_CHILD,
    PAIRED_SUCCESS
}

@Immutable
data class ChildProfileUiState(
    val profileId: Int = 0,
    val profile: Profile? = null,
    val assignedDevices: List<Device> = emptyList(),
    val policy: Policy? = null,
    val schedules: List<Schedule> = emptyList(),
    val isLoading: Boolean = true,
    val isUpdatingProtection: Boolean = false,
    val isTogglingScheduleId: Int? = null,
    val isPausingScheduleId: Int? = null,
    val isSavingRule: Boolean = false,
    val isSavingSchedule: Boolean = false,
    val errorMessage: UiText? = null,
    val showAddDomainRuleDialog: Boolean = false,
    val showAddScheduleDialog: Boolean = false,
    // Edit child profile
    val showEditDialog: Boolean = false,
    val showAssignDevicesDialog: Boolean = false,
    val assignableDevices: List<AssignableDeviceUiModel> = emptyList(),
    val isSyncingDevices: Boolean = false,
    val isBoxConfigured: Boolean = false,
    val isBoxReachable: Boolean = false,
    val isDeviceListFresh: Boolean = false,
    val isUpdatingProfile: Boolean = false,
    // Delete child profile
    val showDeleteDialog: Boolean = false,
    val isDeleting: Boolean = false,
    // Pair NetNest Kids Companion App
    val showPairCompanionSheet: Boolean = false,
    val pairCompanionStep: CompanionPairingStep = CompanionPairingStep.CREATE_PIN,
    val pairBoxIp: String = "192.168.0.171",
    val pairCompanionPin: String = "",
    val isPairingActive: Boolean = false,
    // Paired Companion Device Management
    val isCompanionPaired: Boolean = false,
    val companionDeviceName: String = "Child Phone",
    val showManageCompanionSheet: Boolean = false,
    val showUnpairCompanionDialog: Boolean = false
) {
    val pairPayloadUri: String
        get() = "netnest://pair?box=$pairBoxIp&profile=$profileId&name=${childName.replace(" ", "+")}&pin=$pairCompanionPin"

    val pairManualCode: String
        get() = "$pairBoxIp:$profileId:$pairCompanionPin"
    val isProtected: Boolean get() = profile?.enabled == true
    val childName: String get() = profile?.name.orEmpty()
    val childDescription: String? get() = profile?.description

    fun isCategoryBlocked(category: String): Boolean {
        val target = category.lowercase()
        return policy?.rules?.any {
            it.type.equals("CATEGORY", ignoreCase = true) &&
                    it.target.equals(target, ignoreCase = true) &&
                    it.action.equals("BLOCK", ignoreCase = true) &&
                    it.enabled
        } == true
    }

    fun isServiceBlocked(serviceKey: String): Boolean {
        val target = serviceKey.lowercase()
        return policy?.rules?.any {
            it.type.equals("SERVICE", ignoreCase = true) &&
                    it.target.equals(target, ignoreCase = true) &&
                    it.action.equals("BLOCK", ignoreCase = true) &&
                    it.enabled
        } == true
    }

    val blockedServices: List<String>
        get() = policy?.rules?.filter {
            it.type.equals("SERVICE", ignoreCase = true) &&
                    it.action.equals("BLOCK", ignoreCase = true) &&
                    it.enabled
        }?.map { it.target.lowercase() }.orEmpty()

    val customDomainRules: List<PolicyRule>
        get() = policy?.rules?.filter { it.type.equals("DOMAIN", ignoreCase = true) }.orEmpty()
}

sealed interface ChildProfileEvent {
    data class ShowMessage(val message: UiText) : ChildProfileEvent
    data object NavigateBack : ChildProfileEvent
}
