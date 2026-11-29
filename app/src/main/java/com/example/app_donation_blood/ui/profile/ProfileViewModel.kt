package com.example.app_donation_blood.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.DonorProfile
import com.example.app_donation_blood.data.model.PatientProfile
import com.example.app_donation_blood.data.model.UserRole
import com.example.app_donation_blood.data.repository.ProfileRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class ProfileUiState {
    object Idle : ProfileUiState()
    object Loading : ProfileUiState()
    data class Success(val message: String, val role: UserRole) : ProfileUiState()
    data class Error(val message: String) : ProfileUiState()
}

class ProfileViewModel(
    private val repository: ProfileRepository = ProfileRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Idle)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun resetState() {
        _uiState.value = ProfileUiState.Idle
    }

    fun saveDonorProfile(
        name: String,
        phone: String,
        city: String,
        bloodGroup: String,
        ageStr: String,
        weightStr: String,
        isAvailable: Boolean
    ) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        val trimmedCity = city.trim()
        val trimmedGroup = bloodGroup.trim()

        if (trimmedName.isEmpty()) {
            _uiState.value = ProfileUiState.Error("Please enter your full name")
            return
        }
        if (trimmedPhone.length < 10) {
            _uiState.value = ProfileUiState.Error("Please enter a valid contact phone number (at least 10 digits)")
            return
        }
        if (trimmedCity.isEmpty()) {
            _uiState.value = ProfileUiState.Error("Please enter your city")
            return
        }
        if (trimmedGroup.isEmpty()) {
            _uiState.value = ProfileUiState.Error("Please select your blood group")
            return
        }

        val age = ageStr.trim().toIntOrNull()
        if (age == null || age < 18 || age > 65) {
            _uiState.value = ProfileUiState.Error("Donors must be between 18 and 65 years old to donate blood")
            return
        }

        val weight = weightStr.trim().toDoubleOrNull()
        if (weight == null || weight < 50.0) {
            _uiState.value = ProfileUiState.Error("Donors must weigh at least 50 kg to donate blood safely")
            return
        }

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            _uiState.value = ProfileUiState.Error("Session expired. Please sign in again.")
            return
        }

        _uiState.value = ProfileUiState.Loading

        viewModelScope.launch {
            val profile = DonorProfile(
                uid = currentUid,
                name = trimmedName,
                phone = trimmedPhone,
                city = trimmedCity,
                bloodGroup = trimmedGroup,
                age = age,
                weightKg = weight,
                isAvailable = isAvailable,
                lastDonationTimestamp = 0L,
                createdAt = System.currentTimeMillis()
            )

            val result = repository.saveDonorProfile(profile)
            result.fold(
                onSuccess = {
                    _uiState.value = ProfileUiState.Success("Donor profile created successfully!", UserRole.DONOR)
                },
                onFailure = { error ->
                    _uiState.value = ProfileUiState.Error(error.localizedMessage ?: "Failed to save donor profile")
                }
            )
        }
    }

    fun savePatientProfile(
        name: String,
        phone: String,
        city: String
    ) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        val trimmedCity = city.trim()

        if (trimmedName.isEmpty()) {
            _uiState.value = ProfileUiState.Error("Please enter your full name")
            return
        }
        if (trimmedPhone.length < 10) {
            _uiState.value = ProfileUiState.Error("Please enter a valid contact phone number (at least 10 digits)")
            return
        }
        if (trimmedCity.isEmpty()) {
            _uiState.value = ProfileUiState.Error("Please enter your city")
            return
        }

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            _uiState.value = ProfileUiState.Error("Session expired. Please sign in again.")
            return
        }

        _uiState.value = ProfileUiState.Loading

        viewModelScope.launch {
            val profile = PatientProfile(
                uid = currentUid,
                name = trimmedName,
                phone = trimmedPhone,
                city = trimmedCity,
                createdAt = System.currentTimeMillis()
            )

            val result = repository.savePatientProfile(profile)
            result.fold(
                onSuccess = {
                    _uiState.value = ProfileUiState.Success("Patient profile created successfully!", UserRole.PATIENT)
                },
                onFailure = { error ->
                    _uiState.value = ProfileUiState.Error(error.localizedMessage ?: "Failed to save patient profile")
                }
            )
        }
    }
}

