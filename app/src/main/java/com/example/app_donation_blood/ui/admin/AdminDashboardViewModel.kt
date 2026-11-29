package com.example.app_donation_blood.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.repository.AdminDashboardStats
import com.example.app_donation_blood.data.repository.AdminRepository
import com.example.app_donation_blood.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed class AdminDashboardUiState {
    object Loading : AdminDashboardUiState()
    data class Success(val stats: AdminDashboardStats, val adminEmail: String) : AdminDashboardUiState()
    object AccessDenied : AdminDashboardUiState()
    data class Error(val message: String) : AdminDashboardUiState()
}

class AdminDashboardViewModel(
    private val repository: AdminRepository = AdminRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AdminDashboardUiState>(AdminDashboardUiState.Loading)
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    init {
        verifyAndLoadDashboard()
    }

    fun verifyAndLoadDashboard() {
        val user = auth.currentUser
        if (user == null) {
            _uiState.value = AdminDashboardUiState.AccessDenied
            return
        }

        viewModelScope.launch {
            _uiState.value = AdminDashboardUiState.Loading

            // 1. Double check admin privilege in Firebase database
            val isAdmin = repository.verifyAdmin(user.uid)
            if (!isAdmin) {
                auth.signOut()
                _uiState.value = AdminDashboardUiState.AccessDenied
                return@launch
            }

            // 2. Observe real-time stats across all collections
            repository.getDashboardStats()
                .catch { e ->
                    _uiState.value = AdminDashboardUiState.Error(
                        e.localizedMessage ?: "Failed to stream live admin statistics"
                    )
                }
                .collect { stats ->
                    _uiState.value = AdminDashboardUiState.Success(
                        stats = stats,
                        adminEmail = user.email ?: "admin@system.local"
                    )
                }
        }
    }

    fun logout(sessionManager: SessionManager) {
        auth.signOut()
        sessionManager.clearSession()
    }
}

