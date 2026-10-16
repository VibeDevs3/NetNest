package com.vibedevs3.netnest.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.activity.usecase.GetActivityEventsUseCase
import com.vibedevs3.netnest.domain.activity.usecase.GetActivitySummaryUseCase
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.feature.activity.model.ActivityFilterType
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
    private val getActivitySummaryUseCase: GetActivitySummaryUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityUiState())
    val uiState: StateFlow<ActivityUiState> = _uiState.asStateFlow()

    init {
        observeBoxConnection()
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

    fun loadActivityData(isPullToRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (isPullToRefresh) it.copy(isRefreshing = true, errorMessage = null)
                else it.copy(isLoading = it.events.isEmpty(), errorMessage = null)
            }

            val summaryResult = getActivitySummaryUseCase()
            val eventsResult = getActivityEventsUseCase(limit = 200)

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

    fun retry() {
        loadActivityData(isPullToRefresh = false)
    }
}
