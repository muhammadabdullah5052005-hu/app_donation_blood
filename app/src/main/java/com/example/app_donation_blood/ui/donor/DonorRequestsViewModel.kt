package com.example.app_donation_blood.ui.donor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.DonorProfile
import com.example.app_donation_blood.data.model.Report
import com.example.app_donation_blood.data.repository.ProfileRepository
import com.example.app_donation_blood.data.repository.ReportRepository
import com.example.app_donation_blood.data.repository.RequestRepository
import com.example.app_donation_blood.utils.BloodCompatibility
import com.example.app_donation_blood.utils.LocationHelper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

enum class DonorRequestFilter {
    COMPATIBLE,
    ALL
}

data class DonorRequestItem(
    val request: BloodRequest,
    val distanceKm: Double?,
    val distanceFormatted: String,
    val isCompatible: Boolean = true,
    val isOwnRequest: Boolean = false
)

sealed class DonorRequestsUiState {
    object Loading : DonorRequestsUiState()
    data class Success(
        val items: List<DonorRequestItem>,
        val emergencyCount: Int,
        val donorBloodGroup: String
    ) : DonorRequestsUiState()
    data class Empty(val message: String, val donorBloodGroup: String) : DonorRequestsUiState()
    data class Error(val message: String) : DonorRequestsUiState()
}

class DonorRequestsViewModel(
    private val requestRepository: RequestRepository = RequestRepository(),
    private val profileRepository: ProfileRepository = ProfileRepository(),
    private val reportRepository: ReportRepository = ReportRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow<DonorRequestsUiState>(DonorRequestsUiState.Loading)
    val uiState: StateFlow<DonorRequestsUiState> = _uiState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _donorProfile = MutableStateFlow<DonorProfile?>(null)
    val donorProfile: StateFlow<DonorProfile?> = _donorProfile.asStateFlow()

    private val _filterMode = MutableStateFlow(DonorRequestFilter.ALL)
    val filterMode: StateFlow<DonorRequestFilter> = _filterMode.asStateFlow()

    private var currentLatitude: Double? = null
    private var currentLongitude: Double? = null
    private var rawOpenRequests: List<BloodRequest> = emptyList()
    private var requestsJob: Job? = null

    init {
        loadData()
    }

    fun setFilterMode(mode: DonorRequestFilter) {
        _filterMode.value = mode
        processRequests()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.value = DonorRequestsUiState.Loading

            val uid = auth.currentUser?.uid.orEmpty()
            if (uid.isNotBlank()) {
                val donorResult = profileRepository.getDonorProfile(uid)
                var profile = donorResult.getOrNull()

                if (profile == null) {
                    val patientProfile = requestRepository.getPatientProfile(uid).getOrNull()
                    if (patientProfile != null) {
                        profile = DonorProfile(
                            uid = uid,
                            name = patientProfile.name,
                            phone = patientProfile.phone,
                            bloodGroup = "",
                            city = patientProfile.city,
                            latitude = patientProfile.latitude,
                            longitude = patientProfile.longitude
                        )
                    }
                }

                _donorProfile.value = profile

                if (profile != null && currentLatitude == null && profile.latitude != 0.0) {
                    currentLatitude = profile.latitude
                    currentLongitude = profile.longitude
                }
            }

            // Always observe all open requests in realtime database
            requestsJob?.cancel()
            requestsJob = viewModelScope.launch {
                requestRepository.getAllOpenRequests()
                    .catch { e ->
                        _uiState.value = DonorRequestsUiState.Error(
                            e.localizedMessage ?: "Failed to load requests"
                        )
                    }
                    .collect { list ->
                        rawOpenRequests = list
                        processRequests()
                    }
            }
        }
    }

    fun updateDonorLocation(lat: Double, lon: Double) {
        currentLatitude = lat
        currentLongitude = lon
        processRequests()
    }

    private fun processRequests() {
        val profile = _donorProfile.value
        val uid = auth.currentUser?.uid.orEmpty()
        val donorBlood = profile?.bloodGroup.orEmpty().trim().uppercase()

        if (rawOpenRequests.isEmpty()) {
            _uiState.value = DonorRequestsUiState.Empty(
                message = "No open blood requests found in the community right now.",
                donorBloodGroup = donorBlood
            )
            return
        }

        // 1. Calculate Distances, Compatibility, and Ownership for each request
        val allItems = rawOpenRequests.map { req ->
            val dist = if (currentLatitude != null && currentLongitude != null &&
                req.latitude != null && req.longitude != null &&
                req.latitude != 0.0 && req.longitude != 0.0) {
                LocationHelper.calculateDistanceKm(
                    currentLatitude!!,
                    currentLongitude!!,
                    req.latitude!!,
                    req.longitude!!
                )
            } else {
                null
            }

            val isCompatible = if (donorBlood.isNotBlank()) {
                BloodCompatibility.canDonate(donorBlood, req.bloodGroup)
            } else {
                true
            }

            val isOwn = (req.patientUid == uid)

            DonorRequestItem(
                request = req,
                distanceKm = dist,
                distanceFormatted = LocationHelper.formatDistance(dist),
                isCompatible = isCompatible,
                isOwnRequest = isOwn
            )
        }

        // 2. Filter according to user preference (Compatible vs All)
        val filteredItems = when (_filterMode.value) {
            DonorRequestFilter.COMPATIBLE -> {
                // In Compatible mode, show medically compatible requests PLUS the user's own requests
                allItems.filter { it.isCompatible || it.isOwnRequest }
            }
            DonorRequestFilter.ALL -> allItems
        }

        if (filteredItems.isEmpty()) {
            val emptyMsg = if (_filterMode.value == DonorRequestFilter.COMPATIBLE) {
                "No matching requests for your blood group ($donorBlood). Tap 'All Requests' to view all community requests."
            } else {
                "No open blood requests found at this time."
            }
            _uiState.value = DonorRequestsUiState.Empty(
                message = emptyMsg,
                donorBloodGroup = donorBlood
            )
            return
        }

        // 3. Sort: Emergency first, then nearest, then most recent
        val sortedItems = filteredItems.sortedWith(
            compareByDescending<DonorRequestItem> { it.request.urgency == BloodRequest.URGENCY_EMERGENCY }
                .thenBy { it.distanceKm ?: Double.MAX_VALUE }
                .thenByDescending { it.request.createdAt }
        )

        val emergencyCount = sortedItems.count { it.request.urgency == BloodRequest.URGENCY_EMERGENCY }

        _uiState.value = DonorRequestsUiState.Success(
            items = sortedItems,
            emergencyCount = emergencyCount,
            donorBloodGroup = donorBlood
        )
    }

    fun acceptRequest(request: BloodRequest) {
        val profile = _donorProfile.value
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            _actionMessage.value = "Please sign in to accept requests"
            return
        }

        val donorName = profile?.name?.ifBlank { null } ?: auth.currentUser?.displayName?.ifBlank { null } ?: "Registered Donor"
        val donorPhone = profile?.phone?.ifBlank { null } ?: "Not provided"

        viewModelScope.launch {
            val result = requestRepository.acceptRequest(
                request = request,
                donorUid = uid,
                donorName = donorName,
                donorPhone = donorPhone
            )
            if (result.isSuccess) {
                _actionMessage.value = "Request accepted! The patient has been notified with your contact details."
            } else {
                _actionMessage.value = "Failed to accept request. Please check your connection."
            }
        }
    }

    fun reportRequest(request: BloodRequest, reason: String, description: String) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            _actionMessage.value = "Please sign in to submit a report"
            return
        }
        val profile = _donorProfile.value
        val reporterName = profile?.name?.ifBlank { null } ?: auth.currentUser?.displayName?.ifBlank { null } ?: "Anonymous Donor"

        viewModelScope.launch {
            val report = Report(
                reporterUid = uid,
                reporterName = reporterName,
                targetType = Report.TARGET_REQUEST,
                targetId = request.requestId,
                targetSummary = "Hospital: ${request.hospital}, Blood: ${request.bloodGroup}, Patient: ${request.patientName}",
                reason = reason,
                description = description,
                status = Report.STATUS_PENDING,
                createdAt = System.currentTimeMillis()
            )

            val result = reportRepository.submitReport(report)
            if (result.isSuccess) {
                _actionMessage.value = "Report submitted to admin. Thank you for keeping our community safe."
            } else {
                _actionMessage.value = "Failed to submit report. Please try again."
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
