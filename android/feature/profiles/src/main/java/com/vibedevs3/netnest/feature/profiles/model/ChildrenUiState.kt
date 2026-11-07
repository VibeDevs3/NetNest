package com.vibedevs3.netnest.feature.profiles.model

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.ui.text.UiText

@Immutable
data class ChildrenUiState(
    val isBoxConnected: Boolean = false,
    val isBoxConfigured: Boolean = false,
    val isBoxReachable: Boolean = false,
    val isDeviceListFresh: Boolean = false,
    val profiles: List<ProfileUiModel> = emptyList(),
    val availablePolicies: List<PolicyUiOption> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: UiText? = null,
    val updatingProfileId: Int? = null,
    val showCreateDialog: Boolean = false,
    val createNameInput: String = "",
    val createDescInput: String = "",
    val createPolicyIdInput: Int? = null,
    val isCreating: Boolean = false,
    val assignableDevices: List<AssignableDeviceUiModel> = emptyList(),
    val isSyncingDevices: Boolean = false,
    val selectedProfileForEdit: ProfileUiModel? = null,
    val editNameInput: String = "",
    val editDescInput: String = "",
    val editPolicyIdInput: Int? = null,
    val isEditing: Boolean = false,
    val selectedProfileForDelete: ProfileUiModel? = null,
    val isDeleting: Boolean = false,
    val selectedProfileForDetail: ProfileUiModel? = null
)
