package com.example.app_donation_blood.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.BloodBank
import com.example.app_donation_blood.data.repository.BloodBankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdminBloodBanksUiState {
    object Loading : AdminBloodBanksUiState
    data class Success(
        val bloodBanks: List<BloodBank>,
        val totalCount: Int,
        val filteredCount: Int
    ) : AdminBloodBanksUiState
    data class Error(val message: String) : AdminBloodBanksUiState
}

class AdminBloodBanksViewModel(
    private val repository: BloodBankRepository = BloodBankRepository()
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback = _actionFeedback.asStateFlow()

    val uiState: StateFlow<AdminBloodBanksUiState> = combine(
        repository.getAllBloodBanks(),
        _searchQuery
    ) { allBanks, query ->
        try {
            val filtered = allBanks.filter { bank ->
                query.isBlank() ||
                        bank.name.contains(query, ignoreCase = true) ||
                        bank.city.contains(query, ignoreCase = true) ||
                        bank.address.contains(query, ignoreCase = true)
            }

            AdminBloodBanksUiState.Success(
                bloodBanks = filtered,
                totalCount = allBanks.size,
                filteredCount = filtered.size
            )
        } catch (e: Exception) {
            AdminBloodBanksUiState.Error(e.message ?: "Failed to load blood banks")
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminBloodBanksUiState.Loading
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query.trim()
    }

    fun clearActionFeedback() {
        _actionFeedback.value = null
    }

    fun saveBloodBank(bank: BloodBank) {
        viewModelScope.launch {
            val result = if (bank.id.isBlank()) {
                repository.addBloodBank(bank)
            } else {
                repository.updateBloodBank(bank)
            }

            if (result.isSuccess) {
                _actionFeedback.value = "Blood center saved successfully"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun deleteBloodBank(bank: BloodBank) {
        viewModelScope.launch {
            val result = repository.deleteBloodBank(bank.id)
            if (result.isSuccess) {
                _actionFeedback.value = "Blood center deleted"
            } else {
                _actionFeedback.value = "Error: ${result.exceptionOrNull()?.message}"
            }
        }
    }
}

