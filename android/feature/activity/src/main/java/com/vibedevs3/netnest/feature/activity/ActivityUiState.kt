package com.vibedevs3.netnest.feature.activity

import androidx.compose.runtime.Immutable
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.feature.activity.model.ActivityEventUiModel
import com.vibedevs3.netnest.feature.activity.model.ActivityFilterType
import com.vibedevs3.netnest.feature.activity.model.ActivitySummaryUiModel

@Immutable
data class ActivityUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isBoxConnected: Boolean = true,
    val isClearing: Boolean = false,
    val summary: ActivitySummaryUiModel? = null,
    val events: List<ActivityEventUiModel> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: ActivityFilterType = ActivityFilterType.ALL,
    val selectedCategory: String? = null,
    val availableCategories: List<String> = emptyList(),
    val childrenOptions: List<com.vibedevs3.netnest.feature.activity.model.ChildFilterOption> = emptyList(),
    val selectedChildId: Long? = null,
    val deviceOptions: List<com.vibedevs3.netnest.feature.activity.model.DeviceFilterOption> = emptyList(),
    val selectedDeviceId: Long? = null,
    val showClearDialog: Boolean = false,
    val clearTargetScope: com.vibedevs3.netnest.feature.activity.model.ClearActivityScope = com.vibedevs3.netnest.feature.activity.model.ClearActivityScope.All,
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
            val matchesSearch = searchQuery.isBlank() ||
                event.domain.contains(searchQuery, ignoreCase = true) ||
                event.clientInfo.contains(searchQuery, ignoreCase = true)

            event.isBlocked && matchesFilter && matchesCategory && matchesSearch
        }

    val isFiltered: Boolean
        get() = selectedChildId != null || selectedDeviceId != null || selectedCategory != null || searchQuery.isNotBlank()

    val isContentEmpty: Boolean
        get() = events.isEmpty() && !isLoading && isBoxConnected && errorMessage == null

    val isUnfilteredEmpty: Boolean
        get() = events.isEmpty() && !isFiltered && !isLoading && isBoxConnected && errorMessage == null

    val isFilteredEmpty: Boolean
        get() = filteredEvents.isEmpty() && isFiltered && !isLoading && isBoxConnected && errorMessage == null

    val isSearchEmpty: Boolean
        get() = filteredEvents.isEmpty() && searchQuery.isNotBlank()
}
