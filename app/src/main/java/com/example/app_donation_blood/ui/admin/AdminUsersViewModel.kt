package com.example.app_donation_blood.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.UserAccount
import com.example.app_donation_blood.data.repository.AdminRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class UserFilter {
    ALL, ACTIVE, BLOCKED, DONORS, PATIENTS, ADMINS
}

sealed interface AdminUsersUiState {
    object Loading : AdminUsersUiState
    data class Success(
        val users: List<UserAccount>,
        val totalCount: Int,
        val filteredCount: Int
    ) : AdminUsersUiState
    data class Error(val message: String) : AdminUsersUiState
}

class AdminUsersViewModel(
    private val adminRepository: AdminRepository = AdminRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    val currentAdminUid: String get() = auth.currentUser?.uid ?: ""

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(UserFilter.ALL)
    val selectedFilter = _selectedFilter.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback = _actionFeedback.asStateFlow()

    val uiState: StateFlow<AdminUsersUiState> = combine(
        adminRepository.getAllUsers(),
        _searchQuery,
        _selectedFilter
    ) { allUsers, query, filter ->
        try {
            val filtered = allUsers.filter { user ->
                // Search match (email or UID)
                val matchesQuery = query.isBlank() ||
                        user.email.contains(query, ignoreCase = true) ||
                        user.uid.contains(query, ignoreCase = true)

                // Category filter match
                val matchesFilter = when (filter) {
                    UserFilter.ALL -> true
                    UserFilter.ACTIVE -> !user.isBlocked
                    UserFilter.BLOCKED -> user.isBlocked
                    UserFilter.DONORS -> user.hasDonorProfile
                    UserFilter.PATIENTS -> user.hasPatientProfile
                    UserFilter.ADMINS -> user.isAdmin
                }

                matchesQuery && matchesFilter
            }

            AdminUsersUiState.Success(
                users = filtered,
                totalCount = allUsers.size,
                filteredCount = filtered.size
            )
        } catch (e: Exception) {
            AdminUsersUiState.Error(e.message ?: "Failed to load users")
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminUsersUiState.Loading
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query.trim()
    }

    fun setFilter(filter: UserFilter) {
        _selectedFilter.value = filter
    }

    fun clearActionFeedback() {
        _actionFeedback.value = null
    }

    fun toggleUserBlock(user: UserAccount) {
        if (user.uid == currentAdminUid) return
        val newBlockedState = !user.isBlocked
        viewModelScope.launch {
            val result = adminRepository.setUserBlocked(user.uid, newBlockedState)
            if (result.isSuccess) {
                _actionFeedback.value = if (newBlockedState) {
                    "User ${user.email} suspended successfully"
                } else {
                    "User ${user.email} unblocked successfully"
                }
            } else {
                _actionFeedback.value = "Failed to update block state: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun toggleUserAdmin(user: UserAccount) {
        if (user.uid == currentAdminUid) return
        val newAdminState = !user.isAdmin
        viewModelScope.launch {
            val result = adminRepository.setUserAdmin(user.uid, newAdminState)
            if (result.isSuccess) {
                _actionFeedback.value = if (newAdminState) {
                    "Granted Administrator privileges to ${user.email}"
                } else {
                    "Revoked Administrator privileges from ${user.email}"
                }
            } else {
                _actionFeedback.value = "Failed to update admin role: ${result.exceptionOrNull()?.message}"
            }
        }
    }
}

