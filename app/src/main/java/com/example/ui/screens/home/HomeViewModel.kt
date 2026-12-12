package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AttemptHistoryItem
import com.example.data.model.DashboardData
import com.example.data.model.PerformanceAnalyticsBundle
import com.example.data.model.SubjectCatalogItem
import com.example.data.model.TestListItem
import com.example.data.model.UiState
import com.example.data.repository.AnalyticsRevisionRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val dashboardRepository: DashboardRepository,
    private val catalogRepository: CatalogRepository,
    private val analyticsRepository: AnalyticsRevisionRepository,
) : ViewModel() {

    private val _dashboardState = MutableStateFlow<UiState<DashboardData>>(UiState.Loading)
    val dashboardState: StateFlow<UiState<DashboardData>> = _dashboardState.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private val _subjectsState = MutableStateFlow<UiState<List<SubjectCatalogItem>>>(UiState.Loading)
    val subjectsState: StateFlow<UiState<List<SubjectCatalogItem>>> = _subjectsState.asStateFlow()

    private val _myTestsState = MutableStateFlow<UiState<List<TestListItem>>>(UiState.Loading)
    val myTestsState: StateFlow<UiState<List<TestListItem>>> = _myTestsState.asStateFlow()

    private val _myResultsState = MutableStateFlow<UiState<List<AttemptHistoryItem>>>(UiState.Loading)
    val myResultsState: StateFlow<UiState<List<AttemptHistoryItem>>> = _myResultsState.asStateFlow()

    private val _analyticsState = MutableStateFlow<UiState<PerformanceAnalyticsBundle>>(UiState.Loading)
    val analyticsState: StateFlow<UiState<PerformanceAnalyticsBundle>> = _analyticsState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        loadDashboard()
        loadUnreadNotifications()
        loadSubjects()
        loadMyTests()
        loadMyResults()
        loadAnalytics()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _dashboardState.value = UiState.Loading
            _dashboardState.value = runCatching { dashboardRepository.loadDashboard() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Failed to load dashboard") },
                )
        }
    }

    fun loadUnreadNotifications() {
        viewModelScope.launch {
            runCatching {
                analyticsRepository.loadNotifications().count { it.isRead != true }
            }.onSuccess { count ->
                _unreadCount.value = count
            }
        }
    }

    fun loadSubjects() {
        viewModelScope.launch {
            _subjectsState.value = UiState.Loading
            _subjectsState.value = runCatching { catalogRepository.loadSubjects() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Failed to load subjects") },
                )
        }
    }

    fun loadMyTests() {
        viewModelScope.launch {
            _myTestsState.value = UiState.Loading
            _myTestsState.value = runCatching { catalogRepository.loadPublishedTests() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Failed to load tests") },
                )
        }
    }

    fun loadMyResults() {
        viewModelScope.launch {
            _myResultsState.value = UiState.Loading
            _myResultsState.value = runCatching { catalogRepository.loadMyResults() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Failed to load results") },
                )
        }
    }

    fun loadAnalytics() {
        viewModelScope.launch {
            _analyticsState.value = UiState.Loading
            _analyticsState.value = runCatching { analyticsRepository.loadPerformanceAnalytics() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Failed to load analytics") },
                )
        }
    }
}
