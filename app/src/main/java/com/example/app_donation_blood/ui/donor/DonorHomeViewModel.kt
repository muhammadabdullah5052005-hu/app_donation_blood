package com.example.app_donation_blood.ui.donor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.DonorProfile
import com.example.app_donation_blood.data.repository.ProfileRepository
import com.example.app_donation_blood.utils.AppConstants
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DonorHomeUiState(
    val isLoading: Boolean = true,
    val donorProfile: DonorProfile? = null,
    val isEligible: Boolean = true,
    val daysRemaining: Long = 0L,
    val daysElapsed: Long = 0L,
    val totalEligibilityDays: Long = AppConstants.ELIGIBILITY_INTERVAL_DAYS,
    val donationCount: Int = 0,
    val userFeedbackMessage: String? = null,
    val errorMessage: String? = null
)

class DonorHomeViewModel(
    private val repository: ProfileRepository = ProfileRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DonorHomeUiState())
    val uiState: StateFlow<DonorHomeUiState> = _uiState.asStateFlow()

    private var donorListener: ValueEventListener? = null
    private var donationsListener: ValueEventListener? = null
    private var cachedDonationCount = 0

    init {
        loadDonorProfile()
        loadDonationsCount()
    }

    fun loadDonorProfile() {
        val currentUid = auth.currentUser?.uid ?: return
        val donorRef = database.reference.child("donors").child(currentUid)

        donorListener?.let { donorRef.removeEventListener(it) }

        donorListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val profile = snapshot.getValue(DonorProfile::class.java)
                if (profile != null) {
                    calculateEligibility(profile)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Donor profile not found"
                    )
                }
            }

            override fun onCancelled(error: DatabaseError) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = error.message
                )
            }
        }

        donorRef.addValueEventListener(donorListener as ValueEventListener)
    }

    private fun loadDonationsCount() {
        val currentUid = auth.currentUser?.uid ?: return
        val donationsRef = database.reference.child("donations").child(currentUid)

        donationsListener?.let { donationsRef.removeEventListener(it) }

        donationsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                cachedDonationCount = snapshot.childrenCount.toInt()
                _uiState.value = _uiState.value.copy(donationCount = cachedDonationCount)
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }

        donationsRef.addValueEventListener(donationsListener as ValueEventListener)
    }

    private fun calculateEligibility(profile: DonorProfile) {
        val lastDonation = profile.lastDonationTimestamp
        val totalInterval = AppConstants.ELIGIBILITY_INTERVAL_DAYS

        if (lastDonation > 0L) {
            val elapsedMillis = System.currentTimeMillis() - lastDonation
            val daysElapsed = (elapsedMillis / AppConstants.MILLIS_IN_A_DAY).coerceAtLeast(0L)

            if (daysElapsed < totalInterval) {
                val daysRemaining = totalInterval - daysElapsed
                // During countdown, the donor cannot be available for requests
                if (profile.isAvailable) {
                    viewModelScope.launch {
                        repository.updateDonorAvailability(profile.uid, false)
                    }
                }
                _uiState.value = DonorHomeUiState(
                    isLoading = false,
                    donorProfile = profile.copy(isAvailable = false),
                    isEligible = false,
                    daysRemaining = daysRemaining,
                    daysElapsed = daysElapsed,
                    totalEligibilityDays = totalInterval,
                    donationCount = cachedDonationCount
                )
                return
            }
        }

        // Fully eligible
        _uiState.value = DonorHomeUiState(
            isLoading = false,
            donorProfile = profile,
            isEligible = true,
            daysRemaining = 0L,
            daysElapsed = totalInterval,
            totalEligibilityDays = totalInterval,
            donationCount = cachedDonationCount
        )
    }

    fun toggleAvailability(newStatus: Boolean) {
        val currentUid = auth.currentUser?.uid ?: return
        val currentState = _uiState.value

        if (!currentState.isEligible && newStatus) {
            _uiState.value = currentState.copy(
                userFeedbackMessage = "The Available switch is locked during the 90-day recovery countdown."
            )
            return
        }

        viewModelScope.launch {
            val result = repository.updateDonorAvailability(currentUid, newStatus)
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    userFeedbackMessage = "Availability status updated."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to update availability"
                )
            }
        }
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(
            userFeedbackMessage = null,
            errorMessage = null
        )
    }

    override fun onCleared() {
        super.onCleared()
        val currentUid = auth.currentUser?.uid ?: return
        donorListener?.let { database.reference.child("donors").child(currentUid).removeEventListener(it) }
        donationsListener?.let { database.reference.child("donations").child(currentUid).removeEventListener(it) }
    }
}
