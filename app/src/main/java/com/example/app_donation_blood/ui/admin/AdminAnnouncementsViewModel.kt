package com.example.app_donation_blood.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.Announcement
import com.example.app_donation_blood.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AnnouncementFilter {
    ALL, ACTIVE, URGENT
}

sealed interface AdminAnnouncementsUiState {
    object Loading : AdminAnnouncementsUiState
    data class Success(
        val announcements: List<Announcement>,
        val totalCount: Int,
        val activeCount: Int
    ) : AdminAnnouncementsUiState
    data class Error(val message: String) : AdminAnnouncementsUiState
}

class AdminAnnouncementsViewModel(
    private val adminRepository: AdminRepository = AdminRepository()
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(AnnouncementFilter.ALL)
    val selectedFilter = _selectedFilter.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback = _actionFeedback.asStateFlow()

    val uiState: StateFlow<AdminAnnouncementsUiState> = combine(
        adminRepository.getAllAnnouncements(),
        _selectedFilter
    ) { allList, filter ->
        try {
            val activeCount = allList.count { it.isActive }

            val filtered = allList.filter { item ->
                when (filter) {
                    AnnouncementFilter.ALL -> true
                    AnnouncementFilter.ACTIVE -> item.isActive
                    AnnouncementFilter.URGENT -> item.urgency.equals(Announcement.URGENCY_URGENT, ignoreCase = true)
                }
            }

            AdminAnnouncementsUiState.Success(
                announcements = filtered,
                totalCount = allList.size,
                activeCount = activeCount
            )
        } catch (e: Exception) {
            AdminAnnouncementsUiState.Error(e.message ?: "Failed to load announcements")
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminAnnouncementsUiState.Loading
    )

    fun setFilter(filter: AnnouncementFilter) {
        _selectedFilter.value = filter
    }

    fun clearActionFeedback() {
        _actionFeedback.value = null
    }

    fun createAnnouncement(announcement: Announcement) {
        viewModelScope.launch {
            val result = adminRepository.createAnnouncement(announcement)
            if (result.isSuccess) {
                _actionFeedback.value = "Announcement broadcasted successfully"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun toggleActive(announcement: Announcement) {
        viewModelScope.launch {
            val newState = !announcement.isActive
            val result = adminRepository.toggleAnnouncementActive(announcement.id, newState)
            if (result.isSuccess) {
                _actionFeedback.value = if (newState) "Announcement reactivated" else "Announcement archived"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun deleteAnnouncement(announcement: Announcement) {
        viewModelScope.launch {
            val result = adminRepository.deleteAnnouncement(announcement.id)
            if (result.isSuccess) {
                _actionFeedback.value = "Announcement deleted"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }
}

