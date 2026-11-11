package com.vibedevs3.netnest.feature.activity.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.common.network.meansBoxOffline
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.activity.model.QueryAction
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
import com.vibedevs3.netnest.feature.activity.model.toAggregatedUiModels
import com.vibedevs3.netnest.core.ui.avatar.KidAvatarHelper
import com.vibedevs3.netnest.domain.activity.model.ActivityEvent
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.feature.activity.model.ActivityUiState
import com.vibedevs3.netnest.feature.activity.R
import com.vibedevs3.netnest.feature.activity.model.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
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

    private var currentDevices: List<Device> = emptyList()
    private var rawBlockedEvents: List<ActivityEvent> = emptyList()

    private fun resolveDeviceName(deviceId: Long?, clientIp: String?): String? {
        if (deviceId != null && deviceId > 0) {
            val dev = currentDevices.firstOrNull { it.id.toLong() == deviceId }
            if (dev != null) {
                return dev.customName?.takeIf { it.isNotBlank() } ?: dev.name.takeIf { it.isNotBlank() }
            }
        }
        if (!clientIp.isNullOrBlank()) {
            val trimmedIp = clientIp.trim()
            val dev = currentDevices.firstOrNull {
                it.ipAddress?.trim() == trimmedIp || it.networkIdentifier.trim().equals(trimmedIp, ignoreCase = true)
            }
            if (dev != null) {
                return dev.customName?.takeIf { it.isNotBlank() } ?: dev.name.takeIf { it.isNotBlank() }
            }
        }
        return null
    }

    init {
        observeBoxConnection()
        observeProfilesAndDevices()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConnected = !configuredUrl.isNullOrBlank()
                _uiState.update {
                    it.copy(
                        isBoxConnected = isConnected,
                        isBoxReachable = if (isConnected) it.isBoxReachable else false,
                        isLoading = isConnected && it.events.isEmpty()
                    )
                }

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
                    ChildFilterOption(id = null, name = "All Children", avatarResId = null)
                ) + profiles.map {
                    val avatarRes = KidAvatarHelper.getAvatarForProfile(it.id, it.description).drawableResId
                    ChildFilterOption(id = it.id.toLong(), name = it.name, avatarResId = avatarRes)
                }
                _uiState.update { it.copy(childrenOptions = childOptions) }
            }
        }

        viewModelScope.launch {
            observeDevicesUseCase().collect { devices ->
                currentDevices = devices
                val assignedDevices = devices.filter { (it.profileId ?: 0) > 0 }
                val devOptions = listOf(
                    DeviceFilterOption(id = null, name = "All Devices")
                ) + assignedDevices.map {
                    val label = it.customName?.takeIf { n -> n.isNotBlank() } ?: it.name
                    DeviceFilterOption(id = it.id.toLong(), name = label, category = it.deviceCategory)
                }
                val reAggregatedEvents = if (rawBlockedEvents.isNotEmpty()) {
                    rawBlockedEvents.toAggregatedUiModels(::resolveDeviceName)
                } else null

                _uiState.update { current ->
                    val newSelectedDeviceId = current.selectedDeviceId?.takeIf { selId ->
                        assignedDevices.any { it.id.toLong() == selId }
                    }
                    current.copy(
                        deviceOptions = devOptions,
                        selectedDeviceId = newSelectedDeviceId,
                        events = reAggregatedEvents ?: current.events
                    )
                }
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
            // Option A: Only fetch and stream BLOCKED protection events into RAM (zero storage overhead)
            val eventsResult = getActivityEventsUseCase(
                limit = 200,
                deviceId = currentDeviceId,
                profileId = currentChildId,
                action = QueryAction.BLOCK
            )

            if (eventsResult.isSuccess) {
                val rawEvents = eventsResult.getOrNull().orEmpty()
                    .filter { it.action == QueryAction.BLOCK }
                rawBlockedEvents = rawEvents
                val uiEvents = rawEvents.toAggregatedUiModels(::resolveDeviceName)
                val summaryUi = summaryResult.getOrNull()?.toUiModel()

                val distinctCategories = rawEvents.mapNotNull { it.category }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isBoxReachable = true,
                        events = uiEvents,
                        summary = summaryUi,
                        availableCategories = distinctCategories,
                        errorMessage = null
                    )
                }
            } else {
                val errorThrowable = eventsResult.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isBoxReachable = !errorThrowable.meansBoxOffline(),
                        errorMessage = errorThrowable.toUserFriendlyError()
                    )
                }
            }
        }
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
        if (_uiState.value.selectedChildId == childId && _uiState.value.selectedDeviceId == null) return
        _uiState.update { it.copy(selectedChildId = childId, selectedDeviceId = null) }
        loadActivityData(isPullToRefresh = false)
    }

    fun onDeviceFilterSelected(deviceId: Long?) {
        if (_uiState.value.selectedDeviceId == deviceId && _uiState.value.selectedChildId == null) return
        _uiState.update { it.copy(selectedDeviceId = deviceId, selectedChildId = null) }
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
                rawBlockedEvents = emptyList()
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
                val errorThrowable = result.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isClearing = false,
                        showClearDialog = false,
                        errorMessage = errorThrowable.toUserFriendlyError()
                    )
                }
            }
        }
    }

    fun dismissUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun dismissErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun retry() {
        loadActivityData(isPullToRefresh = false)
    }

    private fun Throwable?.toUserFriendlyError(): UiText {
        if (this == null) return UiText.StringResource(R.string.activity_error_generic)
        val name = this::class.java.name
        val message = this.message.orEmpty()
        return when {
            this is ConnectException ||
            this is UnknownHostException ||
            name.contains("ConnectException") ||
            name.contains("UnknownHostException") ||
            message.contains("Failed to connect", ignoreCase = true) ||
            message.contains("Connection refused", ignoreCase = true) -> {
                UiText.StringResource(R.string.activity_error_box_unreachable)
            }
            this is SocketTimeoutException ||
            this is InterruptedIOException ||
            name.contains("SocketTimeoutException") ||
            message.contains("timeout", ignoreCase = true) -> {
                UiText.StringResource(R.string.activity_error_timeout)
            }
            message.contains("401", ignoreCase = true) ||
            message.contains("403", ignoreCase = true) ||
            message.contains("Unauthorized", ignoreCase = true) -> {
                UiText.StringResource(R.string.activity_error_auth_failed)
            }
            message.contains("500", ignoreCase = true) ||
            message.contains("502", ignoreCase = true) ||
            message.contains("503", ignoreCase = true) -> {
                UiText.StringResource(R.string.activity_error_server)
            }
            message.isNotBlank() && !message.contains("Exception") && !message.contains("error", ignoreCase = true) -> {
                UiText.DynamicString(message)
            }
            else -> {
                UiText.StringResource(R.string.activity_error_generic)
            }
        }
    }
}

