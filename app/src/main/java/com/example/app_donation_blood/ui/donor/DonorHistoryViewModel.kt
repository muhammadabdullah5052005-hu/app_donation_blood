package com.example.app_donation_blood.ui.donor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.DonationRecord
import com.example.app_donation_blood.data.repository.DonationRepository
import com.example.app_donation_blood.data.repository.RequestRepository
import com.example.app_donation_blood.ui.patient.HistoryFilter
import com.example.app_donation_blood.utils.PrivacyRuleHelper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

enum class HistoryTabMode {
    DONATIONS,
    COMMITMENTS
}

data class DonorHistorySummary(
    val totalAccepted: Int = 0,
    val fulfilledCount: Int = 0,
    val activeCount: Int = 0
)

data class DonationsSummary(
    val totalDonations: Int = 0,
    val totalUnits: Int = 0,
    val livesSaved: Int = 0
)

sealed class DonorHistoryUiState {
    object Loading : DonorHistoryUiState()
    data class Success(val requests: List<BloodRequest>) : DonorHistoryUiState()
    data class Empty(val message: String) : DonorHistoryUiState()
    data class Error(val message: String) : DonorHistoryUiState()
}

sealed class LoggedDonationsUiState {
    object Loading : LoggedDonationsUiState()
    data class Success(val donations: List<DonationRecord>) : LoggedDonationsUiState()
    data class Empty(val message: String) : LoggedDonationsUiState()
    data class Error(val message: String) : LoggedDonationsUiState()
}

class DonorHistoryViewModel(
    private val requestRepository: RequestRepository = RequestRepository(),
    private val donationRepository: DonationRepository = DonationRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _currentTabMode = MutableStateFlow(HistoryTabMode.DONATIONS)
    val currentTabMode: StateFlow<HistoryTabMode> = _currentTabMode.asStateFlow()

    private val _uiState = MutableStateFlow<DonorHistoryUiState>(DonorHistoryUiState.Loading)
    val uiState: StateFlow<DonorHistoryUiState> = _uiState.asStateFlow()

    private val _loggedDonationsState = MutableStateFlow<LoggedDonationsUiState>(LoggedDonationsUiState.Loading)
    val loggedDonationsState: StateFlow<LoggedDonationsUiState> = _loggedDonationsState.asStateFlow()

    private val _summary = MutableStateFlow(DonorHistorySummary())
    val summary: StateFlow<DonorHistorySummary> = _summary.asStateFlow()

    private val _donationsSummary = MutableStateFlow(DonationsSummary())
    val donationsSummary: StateFlow<DonationsSummary> = _donationsSummary.asStateFlow()

    private val _currentFilter = MutableStateFlow(HistoryFilter.LAST_30_DAYS)
    val currentFilter: StateFlow<HistoryFilter> = _currentFilter.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var allDonorRequests: List<BloodRequest> = emptyList()
    private var allLoggedDonations: List<DonationRecord> = emptyList()

    init {
        loadHistory()
        loadLoggedDonations()
    }

    fun loadHistory() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _uiState.value = DonorHistoryUiState.Loading
            requestRepository.getDonorCommitmentRequests(uid)
                .catch { e ->
                    _uiState.value = DonorHistoryUiState.Error(
                        e.localizedMessage ?: "Failed to load donation history"
                    )
                }
                .collect { list ->
                    allDonorRequests = list
                    computeSummary(list)
                    applyFilter()
                }
        }
    }

    fun loadLoggedDonations() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _loggedDonationsState.value = LoggedDonationsUiState.Loading
            donationRepository.getDonations(uid)
                .catch { e ->
                    _loggedDonationsState.value = LoggedDonationsUiState.Error(
                        e.localizedMessage ?: "Failed to load official donations"
                    )
                }
                .collect { list ->
                    allLoggedDonations = list
                    computeDonationsSummary(list)
                    if (list.isEmpty()) {
                        _loggedDonationsState.value = LoggedDonationsUiState.Empty("No logged blood donations found. Tap '+ Log Donation' to record your recent donation.")
                    } else {
                        _loggedDonationsState.value = LoggedDonationsUiState.Success(list)
                    }
                }
        }
    }

    fun setTabMode(mode: HistoryTabMode) {
        _currentTabMode.value = mode
    }

    fun setFilter(filter: HistoryFilter) {
        _currentFilter.value = filter
        applyFilter()
    }

    private fun computeSummary(list: List<BloodRequest>) {
        val total = list.size
        val fulfilled = list.count { it.status == BloodRequest.STATUS_FULFILLED }
        val active = list.count { it.status == BloodRequest.STATUS_ACCEPTED }
        _summary.value = DonorHistorySummary(
            totalAccepted = total,
            fulfilledCount = fulfilled,
            activeCount = active
        )
    }

    private fun computeDonationsSummary(list: List<DonationRecord>) {
        val totalDonations = list.size
        val totalUnits = list.sumOf { it.unitsDonated }
        val lives = totalUnits * 3
        _donationsSummary.value = DonationsSummary(
            totalDonations = totalDonations,
            totalUnits = totalUnits,
            livesSaved = lives
        )
    }

    private fun applyFilter() {
        if (allDonorRequests.isEmpty()) {
            _uiState.value = DonorHistoryUiState.Empty("You haven't accepted any patient requests yet.")
            return
        }

        val filteredList = when (_currentFilter.value) {
            HistoryFilter.LAST_30_DAYS -> {
                allDonorRequests.filter { req ->
                    val timestamp = req.completedAt ?: req.createdAt
                    PrivacyRuleHelper.isWithinLast30Days(timestamp) ||
                            req.status == BloodRequest.STATUS_ACCEPTED
                }
            }
            HistoryFilter.ALL_TIME -> allDonorRequests
        }

        if (filteredList.isEmpty()) {
            _uiState.value = DonorHistoryUiState.Empty(
                "No request commitments in the last 30 days. Tap 'All time' to view full history."
            )
        } else {
            _uiState.value = DonorHistoryUiState.Success(filteredList)
        }
    }

    fun cancelCommitment(request: BloodRequest) {
        viewModelScope.launch {
            val result = requestRepository.cancelDonorCommitment(request)
            if (result.isSuccess) {
                _actionMessage.value = "Commitment cancelled. Request has been returned to Open status for other donors."
            } else {
                _actionMessage.value = "Failed to cancel commitment. Please check your connection."
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
