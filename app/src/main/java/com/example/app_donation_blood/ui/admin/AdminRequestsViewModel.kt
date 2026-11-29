package com.example.app_donation_blood.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RequestFilter {
    ALL, OPEN, ACCEPTED, FULFILLED, EMERGENCY, CANCELLED
}

sealed interface AdminRequestsUiState {
    object Loading : AdminRequestsUiState
    data class Success(
        val requests: List<BloodRequest>,
        val totalCount: Int,
        val filteredCount: Int
    ) : AdminRequestsUiState
    data class Error(val message: String) : AdminRequestsUiState
}

class AdminRequestsViewModel(
    private val adminRepository: AdminRepository = AdminRepository()
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(RequestFilter.ALL)
    val selectedFilter = _selectedFilter.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback = _actionFeedback.asStateFlow()

    val uiState: StateFlow<AdminRequestsUiState> = combine(
        adminRepository.getAllRequests(),
        _searchQuery,
        _selectedFilter
    ) { allRequests, query, filter ->
        try {
            val filtered = allRequests.filter { req ->
                val matchesQuery = query.isBlank() ||
                        req.patientName.contains(query, ignoreCase = true) ||
                        req.hospital.contains(query, ignoreCase = true) ||
                        req.city.contains(query, ignoreCase = true) ||
                        req.bloodGroup.contains(query, ignoreCase = true) ||
                        req.requestId.contains(query, ignoreCase = true)

                val matchesFilter = when (filter) {
                    RequestFilter.ALL -> true
                    RequestFilter.OPEN -> req.status == BloodRequest.STATUS_OPEN
                    RequestFilter.ACCEPTED -> req.status == BloodRequest.STATUS_ACCEPTED
                    RequestFilter.FULFILLED -> req.status == BloodRequest.STATUS_FULFILLED
                    RequestFilter.EMERGENCY -> req.urgency.equals(BloodRequest.URGENCY_EMERGENCY, ignoreCase = true)
                    RequestFilter.CANCELLED -> req.status == BloodRequest.STATUS_CANCELLED
                }

                matchesQuery && matchesFilter
            }

            AdminRequestsUiState.Success(
                requests = filtered,
                totalCount = allRequests.size,
                filteredCount = filtered.size
            )
        } catch (e: Exception) {
            AdminRequestsUiState.Error(e.message ?: "Failed to load requests")
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminRequestsUiState.Loading
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query.trim()
    }

    fun setFilter(filter: RequestFilter) {
        _selectedFilter.value = filter
    }

    fun clearActionFeedback() {
        _actionFeedback.value = null
    }

    fun forceFulfill(request: BloodRequest) {
        viewModelScope.launch {
            val result = adminRepository.updateRequestStatus(request.requestId, BloodRequest.STATUS_FULFILLED)
            if (result.isSuccess) {
                _actionFeedback.value = "Request marked as Fulfilled"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun cancelRequest(request: BloodRequest) {
        viewModelScope.launch {
            val result = adminRepository.updateRequestStatus(request.requestId, BloodRequest.STATUS_CANCELLED)
            if (result.isSuccess) {
                _actionFeedback.value = "Request closed / cancelled"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun deleteRequest(request: BloodRequest) {
        viewModelScope.launch {
            val result = adminRepository.deleteRequest(request.requestId)
            if (result.isSuccess) {
                _actionFeedback.value = "Request deleted from registry"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }
}

