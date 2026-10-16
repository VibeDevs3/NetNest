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
    val summary: ActivitySummaryUiModel? = null,
    val events: List<ActivityEventUiModel> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: ActivityFilterType = ActivityFilterType.ALL,
    val selectedCategory: String? = null,
    val availableCategories: List<String> = emptyList(),
    val errorMessage: UiText? = null
) {
    val filteredEvents: List<ActivityEventUiModel>
        get() = events.filter { event ->
            val matchesFilter = when (selectedFilter) {
                ActivityFilterType.ALL -> true
                ActivityFilterType.BLOCKED_ONLY -> event.isBlocked
                ActivityFilterType.ALLOWED_ONLY -> !event.isBlocked
            }
            val matchesCategory = selectedCategory == null || event.category.equals(selectedCategory, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                event.domain.contains(searchQuery, ignoreCase = true) ||
                event.clientInfo.contains(searchQuery, ignoreCase = true)

            matchesFilter && matchesCategory && matchesSearch
        }

    val isContentEmpty: Boolean
        get() = events.isEmpty() && !isLoading && isBoxConnected && errorMessage == null

    val isSearchEmpty: Boolean
        get() = events.isNotEmpty() && filteredEvents.isEmpty()
}
