package com.vibedevs3.netnest.feature.activity.model

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.ui.text.UiText

@Immutable
data class ActivityUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isBoxConnected: Boolean = false,
    val isBoxReachable: Boolean = false,
    val isClearing: Boolean = false,
    val summary: ActivitySummaryUiModel? = null,
    val events: List<ActivityEventUiModel> = emptyList(),
    val selectedFilter: ActivityFilterType = ActivityFilterType.ALL,
    val selectedCategory: String? = null,
    val availableCategories: List<String> = emptyList(),
    val childrenOptions: List<ChildFilterOption> = emptyList(),
    val selectedChildId: Long? = null,
    val deviceOptions: List<DeviceFilterOption> = emptyList(),
    val selectedDeviceId: Long? = null,
    val showClearDialog: Boolean = false,
    val clearTargetScope: ClearActivityScope = ClearActivityScope.All,
    val errorMessage: UiText? = null,
    val userMessage: UiText? = null
) {

    val filteredEvents: List<ActivityEventUiModel>
        get() = events.filter { event ->
            // Option A: Strictly stream BLOCKED protection events only
            val matchesFilter = when (selectedFilter) {
                ActivityFilterType.ALL -> true
                ActivityFilterType.BLOCKED_ONLY -> event.isBlocked
                ActivityFilterType.ALLOWED_ONLY -> !event.isBlocked
            }
            val matchesCategory = selectedCategory == null || event.category.equals(selectedCategory, ignoreCase = true)

            event.isBlocked && matchesFilter && matchesCategory
        }

    val isFiltered: Boolean
        get() = selectedChildId != null || selectedDeviceId != null || selectedCategory != null

    val isContentEmpty: Boolean
        get() = events.isEmpty() && !isLoading && isBoxConnected && errorMessage == null

    val isUnfilteredEmpty: Boolean
        get() = events.isEmpty() && !isFiltered && !isLoading && isBoxConnected && errorMessage == null

    val isFilteredEmpty: Boolean
        get() = filteredEvents.isEmpty() && isFiltered && !isLoading && isBoxConnected && errorMessage == null

}
