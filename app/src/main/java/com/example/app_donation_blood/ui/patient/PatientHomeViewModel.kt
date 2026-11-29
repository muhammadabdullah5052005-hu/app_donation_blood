package com.example.app_donation_blood.ui.patient

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.PatientProfile
import com.example.app_donation_blood.data.repository.RequestRepository
import com.example.app_donation_blood.utils.PrivacyRuleHelper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

enum class HistoryFilter {
    LAST_30_DAYS,
    ALL_TIME
}

data class PatientHistorySummary(
    val totalRequests: Int = 0,
    val fulfilledCount: Int = 0,
    val activeCount: Int = 0
)

sealed class PatientRequestsUiState {
    object Loading : PatientRequestsUiState()
    data class Success(val requests: List<BloodRequest>) : PatientRequestsUiState()
    data class Empty(val message: String) : PatientRequestsUiState()
    data class Error(val message: String) : PatientRequestsUiState()
}

class PatientHomeViewModel(
    private val requestRepository: RequestRepository = RequestRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _requestsState = MutableStateFlow<PatientRequestsUiState>(PatientRequestsUiState.Loading)
    val requestsState: StateFlow<PatientRequestsUiState> = _requestsState.asStateFlow()

    private val _patientProfile = MutableStateFlow<PatientProfile?>(null)
    val patientProfile: StateFlow<PatientProfile?> = _patientProfile.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _currentFilter = MutableStateFlow(HistoryFilter.LAST_30_DAYS)
    val currentFilter: StateFlow<HistoryFilter> = _currentFilter.asStateFlow()

    private val _historySummary = MutableStateFlow(PatientHistorySummary())
    val historySummary: StateFlow<PatientHistorySummary> = _historySummary.asStateFlow()

    private var allPatientRequests: List<BloodRequest> = emptyList()
    private var requestsJob: Job? = null

    init {
        loadData()
    }

    fun loadData() {
        val uid = auth.currentUser?.uid ?: return
        loadProfile(uid)
        observeRequests(uid)
    }

    private fun loadProfile(uid: String) {
        viewModelScope.launch {
            val result = requestRepository.getPatientProfile(uid)
            result.getOrNull()?.let { profile ->
                _patientProfile.value = profile
            }
        }
    }

    private fun observeRequests(uid: String) {
        requestsJob?.cancel()
        requestsJob = viewModelScope.launch {
            _requestsState.value = PatientRequestsUiState.Loading
            requestRepository.getPatientRequests(uid)
                .catch { e ->
                    _requestsState.value = PatientRequestsUiState.Error(
                        e.localizedMessage ?: "Failed to load requests"
                    )
                }
                .collect { list ->
                    allPatientRequests = list
                    computeSummary(list)
                    applyFilter()
                }
        }
    }

    fun setFilter(filter: HistoryFilter) {
        _currentFilter.value = filter
        applyFilter()
    }

    private fun computeSummary(list: List<BloodRequest>) {
        val total = list.size
        val fulfilled = list.count { it.status == BloodRequest.STATUS_FULFILLED }
        val active = list.count { it.status == BloodRequest.STATUS_OPEN || it.status == BloodRequest.STATUS_ACCEPTED }
        _historySummary.value = PatientHistorySummary(
            totalRequests = total,
            fulfilledCount = fulfilled,
            activeCount = active
        )
    }

    private fun applyFilter() {
        if (allPatientRequests.isEmpty()) {
            _requestsState.value = PatientRequestsUiState.Empty("No requests found")
            return
        }

        val filteredList = when (_currentFilter.value) {
            HistoryFilter.LAST_30_DAYS -> {
                allPatientRequests.filter { req ->
                    val timestamp = req.completedAt ?: req.createdAt
                    PrivacyRuleHelper.isWithinLast30Days(timestamp) ||
                            req.status == BloodRequest.STATUS_OPEN ||
                            req.status == BloodRequest.STATUS_ACCEPTED
                }
            }
            HistoryFilter.ALL_TIME -> allPatientRequests
        }

        if (filteredList.isEmpty()) {
            _requestsState.value = PatientRequestsUiState.Empty("No requests in the last 30 days. Switch to 'All time' to view older history.")
        } else {
            _requestsState.value = PatientRequestsUiState.Success(filteredList)
        }
    }

    fun cancelRequest(requestId: String) {
        viewModelScope.launch {
            val result = requestRepository.cancelRequest(requestId)
            if (result.isSuccess) {
                _actionMessage.value = "Request marked as Cancelled"
            } else {
                _actionMessage.value = "Failed to cancel request"
            }
        }
    }

    fun fulfillRequest(requestId: String) {
        viewModelScope.launch {
            val result = requestRepository.fulfillRequest(requestId)
            if (result.isSuccess) {
                _actionMessage.value = "Request marked as Fulfilled! Thank you."
            } else {
                _actionMessage.value = "Failed to fulfill request"
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
