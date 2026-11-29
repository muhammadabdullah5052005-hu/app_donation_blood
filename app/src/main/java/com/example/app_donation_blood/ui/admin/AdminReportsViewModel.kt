package com.example.app_donation_blood.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.Report
import com.example.app_donation_blood.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReportFilter {
    ALL, PENDING, RESOLVED
}

sealed interface AdminReportsUiState {
    object Loading : AdminReportsUiState
    data class Success(
        val reports: List<Report>,
        val totalCount: Int,
        val pendingCount: Int
    ) : AdminReportsUiState
    data class Error(val message: String) : AdminReportsUiState
}

class AdminReportsViewModel(
    private val adminRepository: AdminRepository = AdminRepository()
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(ReportFilter.ALL)
    val selectedFilter = _selectedFilter.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback = _actionFeedback.asStateFlow()

    val uiState: StateFlow<AdminReportsUiState> = combine(
        adminRepository.getAllReports(),
        _selectedFilter
    ) { allReports, filter ->
        try {
            val pendingCount = allReports.count {
                it.status.isBlank() || it.status.equals(Report.STATUS_PENDING, ignoreCase = true)
            }

            val filtered = allReports.filter { report ->
                val isPending = report.status.isBlank() || report.status.equals(Report.STATUS_PENDING, ignoreCase = true)
                when (filter) {
                    ReportFilter.ALL -> true
                    ReportFilter.PENDING -> isPending
                    ReportFilter.RESOLVED -> !isPending
                }
            }

            AdminReportsUiState.Success(
                reports = filtered,
                totalCount = allReports.size,
                pendingCount = pendingCount
            )
        } catch (e: Exception) {
            AdminReportsUiState.Error(e.message ?: "Failed to load reports")
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminReportsUiState.Loading
    )

    fun setFilter(filter: ReportFilter) {
        _selectedFilter.value = filter
    }

    fun clearActionFeedback() {
        _actionFeedback.value = null
    }

    fun resolveReport(report: Report) {
        viewModelScope.launch {
            val result = adminRepository.resolveReport(report.reportId, Report.STATUS_RESOLVED)
            if (result.isSuccess) {
                _actionFeedback.value = "Report marked as resolved"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun dismissReport(report: Report) {
        viewModelScope.launch {
            val result = adminRepository.dismissReport(report.reportId)
            if (result.isSuccess) {
                _actionFeedback.value = "Report dismissed and removed"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun takeActionAndResolve(report: Report) {
        viewModelScope.launch {
            if (report.targetType.equals(Report.TARGET_USER, ignoreCase = true)) {
                // Suspend user
                val blockResult = adminRepository.setUserBlocked(report.targetId, true)
                if (blockResult.isSuccess) {
                    adminRepository.resolveReport(report.reportId, Report.STATUS_RESOLVED)
                    _actionFeedback.value = "Target user suspended & report marked resolved"
                } else {
                    _actionFeedback.value = "Failed to suspend user: ${blockResult.exceptionOrNull()?.message}"
                }
            } else {
                // Delete request
                val deleteResult = adminRepository.deleteRequest(report.targetId)
                if (deleteResult.isSuccess) {
                    adminRepository.resolveReport(report.reportId, Report.STATUS_RESOLVED)
                    _actionFeedback.value = "Offending request removed & report resolved"
                } else {
                    _actionFeedback.value = "Failed to delete request: ${deleteResult.exceptionOrNull()?.message}"
                }
            }
        }
    }
}

