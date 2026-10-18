package com.vibedevs3.netnest.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.activity.usecase.ClearActivityUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import com.vibedevs3.netnest.feature.activity.model.ActivityFilterType
import com.vibedevs3.netnest.feature.activity.model.ChildFilterOption
import com.vibedevs3.netnest.feature.activity.model.ClearActivityScope
import com.vibedevs3.netnest.feature.activity.model.DeviceFilterOption
import com.vibedevs3.netnest.feature.activity.model.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val appSettingsRepository: AppSettingsRepository,
    private val getActivityEventsUseCase: GetActivityEventsUseCase,
    private val getActivitySummaryUseCase: GetActivitySummaryUseCase,
    private val clearActivityUseCase: ClearActivityUseCase,
    private val observeProfilesUseCase: ObserveProfilesUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityUiState())
    val uiState: StateFlow<ActivityUiState> = _uiState.asStateFlow()

    init {
        observeBoxConnection()
        observeProfilesAndDevices()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConnected = !configuredUrl.isNullOrBlank()
                _uiState.update { it.copy(isBoxConnected = isConnected) }

                if (isConnected) {
                    loadActivityData()
                }
            }
        }
    }

    private fun observeProfilesAndDevices() {
        viewModelScope.launch {
            observeProfilesUseCase().collect { profiles ->
                val childOptions = listOf(
                    ChildFilterOption(id = null, name = "All Children")
                ) + profiles.map { ChildFilterOption(id = it.id.toLong(), name = it.name) }
                _uiState.update { it.copy(childrenOptions = childOptions) }
            }
        }

        viewModelScope.launch {
            observeDevicesUseCase().collect { devices ->
                val devOptions = listOf(
                    DeviceFilterOption(id = null, name = "All Devices")
                ) + devices.map {
                    val label = it.customName?.takeIf { n -> n.isNotBlank() } ?: it.name
                    DeviceFilterOption(id = it.id.toLong(), name = label)
                }
                _uiState.update { it.copy(deviceOptions = devOptions) }
            }
        }
    }

    fun loadActivityData(isPullToRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (isPullToRefresh) it.copy(isRefreshing = true, errorMessage = null)
                else it.copy(isLoading = it.events.isEmpty(), errorMessage = null)
            }

            val currentChildId = _uiState.value.selectedChildId
            val currentDeviceId = _uiState.value.selectedDeviceId

            val summaryResult = getActivitySummaryUseCase(
                deviceId = currentDeviceId,
                profileId = currentChildId
            )
            val eventsResult = getActivityEventsUseCase(
                limit = 200,
                deviceId = currentDeviceId,
                profileId = currentChildId
            )

            if (eventsResult.isSuccess) {
                val rawEvents = eventsResult.getOrNull().orEmpty()
                val uiEvents = rawEvents.map { it.toUiModel() }
                val summaryUi = summaryResult.getOrNull()?.toUiModel()

                val distinctCategories = rawEvents.mapNotNull { it.category }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        events = uiEvents,
                        summary = summaryUi,
                        availableCategories = distinctCategories,
                        errorMessage = null
                    )
                }
            } else {
                val errorMsg = eventsResult.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = if (errorMsg != null) UiText.DynamicString(errorMsg)
                        else UiText.StringResource(R.string.activity_error_loading)
                    )
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterSelected(filter: ActivityFilterType) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun onCategorySelected(category: String?) {
        _uiState.update { current ->
            val newCategory = if (current.selectedCategory == category) null else category
            current.copy(selectedCategory = newCategory)
        }
    }

    fun onChildFilterSelected(childId: Long?) {
        if (_uiState.value.selectedChildId == childId) return
        _uiState.update { it.copy(selectedChildId = childId, selectedDeviceId = null) }
        loadActivityData(isPullToRefresh = false)
    }

    fun onDeviceFilterSelected(deviceId: Long?) {
        if (_uiState.value.selectedDeviceId == deviceId) return
        _uiState.update { it.copy(selectedDeviceId = deviceId) }
        loadActivityData(isPullToRefresh = false)
    }

    fun onShowClearDialog(scope: ClearActivityScope) {
        _uiState.update {
            it.copy(
                showClearDialog = true,
                clearTargetScope = scope
            )
        }
    }

    fun onDismissClearDialog() {
        _uiState.update { it.copy(showClearDialog = false) }
    }

    fun confirmClearActivity() {
        val scope = _uiState.value.clearTargetScope
        viewModelScope.launch {
            _uiState.update { it.copy(isClearing = true) }
            val (deviceId, profileId) = when (scope) {
                is ClearActivityScope.All -> Pair(null, null)
                is ClearActivityScope.Profile -> Pair(null, scope.profileId)
                is ClearActivityScope.Device -> Pair(scope.deviceId, null)
            }

            val result = clearActivityUseCase(deviceId = deviceId, profileId = profileId)
            if (result.isSuccess) {
                val count = result.getOrDefault(0)
                _uiState.update {
                    it.copy(
                        isClearing = false,
                        showClearDialog = false,
                        userMessage = UiText.StringResource(R.string.activity_clear_success, count)
                    )
                }
                loadActivityData(isPullToRefresh = true)
            } else {
                val errorMsg = result.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        isClearing = false,
                        showClearDialog = false,
                        errorMessage = if (errorMsg != null) UiText.DynamicString(errorMsg)
                        else UiText.StringResource(R.string.activity_clear_error)
                    )
                }
            }
        }
    }

    fun dismissUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun retry() {
        loadActivityData(isPullToRefresh = false)
    }
}

