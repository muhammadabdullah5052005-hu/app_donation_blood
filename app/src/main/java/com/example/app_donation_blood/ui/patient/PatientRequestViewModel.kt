package com.example.app_donation_blood.ui.patient

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.PatientProfile
import com.example.app_donation_blood.data.repository.RequestRepository
import com.example.app_donation_blood.utils.AppLocations
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class CreateRequestUiState {
    object Idle : CreateRequestUiState()
    object Loading : CreateRequestUiState()
    data class Success(val requestId: String, val message: String) : CreateRequestUiState()
    data class Error(val message: String) : CreateRequestUiState()
}

class PatientRequestViewModel(
    private val requestRepository: RequestRepository = RequestRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow<CreateRequestUiState>(CreateRequestUiState.Idle)
    val uiState: StateFlow<CreateRequestUiState> = _uiState.asStateFlow()

    private val _patientProfile = MutableStateFlow<PatientProfile?>(null)
    val patientProfile: StateFlow<PatientProfile?> = _patientProfile.asStateFlow()

    init {
        loadPatientProfile()
    }

    fun loadPatientProfile() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            val result = requestRepository.getPatientProfile(uid)
            result.getOrNull()?.let { profile ->
                _patientProfile.value = profile
            }
        }
    }

    fun submitRequest(
        hospital: String,
        city: String,
        contactPhone: String,
        bloodGroup: String,
        unitsNeeded: Int,
        urgency: String,
        neededByDate: Long,
        neededByDateFormatted: String,
        additionalNotes: String
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _uiState.value = CreateRequestUiState.Error("User session not found. Please log in again.")
            return
        }

        val patientName = _patientProfile.value?.name.orEmpty().ifBlank { "Patient" }

        // Input Validations
        if (hospital.trim().length < 3) {
            _uiState.value = CreateRequestUiState.Error("Please enter a valid hospital name (at least 3 characters)")
            return
        }

        if (city.trim().isBlank()) {
            _uiState.value = CreateRequestUiState.Error("Please enter the city")
            return
        }

        val cleanPhone = contactPhone.filter { it.isDigit() || it == '+' }
        if (cleanPhone.length < 10) {
            _uiState.value = CreateRequestUiState.Error("Please enter a valid contact phone number (at least 10 digits)")
            return
        }

        if (bloodGroup.isBlank()) {
            _uiState.value = CreateRequestUiState.Error("Please select the required blood group")
            return
        }

        if (unitsNeeded < 1 || unitsNeeded > 10) {
            _uiState.value = CreateRequestUiState.Error("Units needed must be between 1 and 10")
            return
        }

        if (neededByDate <= 0L) {
            _uiState.value = CreateRequestUiState.Error("Please select the date blood is needed by")
            return
        }

        _uiState.value = CreateRequestUiState.Loading

        viewModelScope.launch {
            val profile = _patientProfile.value
            val (reqLat, reqLon) = if (profile != null && profile.latitude != 0.0 && profile.longitude != 0.0) {
                Pair(profile.latitude, profile.longitude)
            } else {
                AppLocations.getCoordinatesForCity(city)
            }

            val newRequest = BloodRequest(
                patientUid = uid,
                patientName = patientName,
                contactPhone = cleanPhone,
                city = city.trim(),
                hospital = hospital.trim(),
                bloodGroup = bloodGroup.trim(),
                unitsNeeded = unitsNeeded,
                urgency = urgency,
                neededByDate = neededByDate,
                neededByDateFormatted = neededByDateFormatted,
                additionalNotes = additionalNotes.trim(),
                status = BloodRequest.STATUS_OPEN,
                createdAt = System.currentTimeMillis(),
                latitude = reqLat,
                longitude = reqLon
            )

            val result = requestRepository.createRequest(newRequest)
            if (result.isSuccess) {
                val requestId = result.getOrNull().orEmpty()
                _uiState.value = CreateRequestUiState.Success(
                    requestId = requestId,
                    message = "Blood request posted successfully!"
                )
            } else {
                val errorMsg = result.exceptionOrNull()?.localizedMessage ?: "Failed to post request. Please check connection."
                _uiState.value = CreateRequestUiState.Error(errorMsg)
            }
        }
    }

    fun resetState() {
        _uiState.value = CreateRequestUiState.Idle
    }
}

