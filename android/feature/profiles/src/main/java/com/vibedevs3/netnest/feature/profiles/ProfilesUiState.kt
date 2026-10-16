package com.vibedevs3.netnest.feature.profiles

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.ui.text.UiText

@Immutable
data class ProfilesUiState(
    val isBoxConnected: Boolean = false,
    val profiles: List<ProfileUiModel> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: UiText? = null,
    val updatingProfileId: Int? = null,
    val showCreateDialog: Boolean = false,
    val createNameInput: String = "",
    val createDescInput: String = "",
    val isCreating: Boolean = false,
    val selectedProfileForEdit: ProfileUiModel? = null,
    val editNameInput: String = "",
    val editDescInput: String = "",
    val isEditing: Boolean = false,
    val selectedProfileForDelete: ProfileUiModel? = null,
    val isDeleting: Boolean = false
)
