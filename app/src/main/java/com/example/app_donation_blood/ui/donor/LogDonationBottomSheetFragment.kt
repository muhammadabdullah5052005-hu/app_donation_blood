package com.example.app_donation_blood.ui.donor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.DonationRecord
import com.example.app_donation_blood.data.repository.DonationRepository
import com.example.app_donation_blood.data.repository.ProfileRepository
import com.example.app_donation_blood.data.repository.RequestRepository
import com.example.app_donation_blood.databinding.BottomSheetLogDonationBinding
import com.example.app_donation_blood.utils.AppLocations
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LogDonationBottomSheetFragment(
    private val linkedRequest: BloodRequest? = null,
    private val onDonationLogged: () -> Unit = {}
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetLogDonationBinding? = null
    private val binding get() = _binding!!

    private val donationRepository = DonationRepository()
    private val profileRepository = ProfileRepository()
    private val requestRepository = RequestRepository()
    private val auth = FirebaseAuth.getInstance()

    private var unitsCount = 1
    private var selectedDonationDate: Long = System.currentTimeMillis()
    private var selectedDonationDateFormatted: String = ""
    private var donorBloodGroup: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetLogDonationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDatePicker()
        setupUnitsCounter()
        setupCityAndHospitalSpinners()
        loadUserProfile()
        setupSubmitButton()
    }

    private fun setupCityAndHospitalSpinners() {
        AppLocations.setupCityAndHospitalSpinners(
            context = requireContext(),
            actvCity = binding.etCity,
            actvHospital = binding.etHospital
        )
    }

    private fun setupDatePicker() {
        val today = System.currentTimeMillis()
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        selectedDonationDate = today
        selectedDonationDateFormatted = sdf.format(Date(today))
        binding.etDonationDate.setText(selectedDonationDateFormatted)

        binding.etDonationDate.setOnClickListener { showDatePicker() }
        binding.tilDonationDate.setOnClickListener { showDatePicker() }
    }

    private fun showDatePicker() {
        // Allow past dates up to today, block future dates
        val constraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointBackward.now())
            .build()

        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Donation Date")
            .setSelection(selectedDonationDate)
            .setCalendarConstraints(constraints)
            .build()

        datePicker.addOnPositiveButtonClickListener { selection ->
            selectedDonationDate = selection
            val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            selectedDonationDateFormatted = sdf.format(Date(selection))
            binding.etDonationDate.setText(selectedDonationDateFormatted)
        }

        datePicker.show(parentFragmentManager, "DONATION_DATE_PICKER")
    }

    private fun setupUnitsCounter() {
        if (linkedRequest != null) {
            unitsCount = linkedRequest.unitsNeeded.coerceIn(1, 5)
        } else {
            unitsCount = 1
        }
        binding.tvLogUnitsCount.text = unitsCount.toString()

        binding.btnLogUnitsDecrement.setOnClickListener {
            if (unitsCount > 1) {
                unitsCount--
                binding.tvLogUnitsCount.text = unitsCount.toString()
            }
        }

        binding.btnLogUnitsIncrement.setOnClickListener {
            if (unitsCount < 5) {
                unitsCount++
                binding.tvLogUnitsCount.text = unitsCount.toString()
            }
        }
    }

    private fun loadUserProfile() {
        val uid = auth.currentUser?.uid ?: return

        // If this donation is directly fulfilling a patient request, pre-populate details
        if (linkedRequest != null) {
            binding.etHospital.setText(linkedRequest.hospital, false)
            binding.etCity.setText(linkedRequest.city, false)
            donorBloodGroup = linkedRequest.bloodGroup
            binding.tvLogBloodGroup.text = linkedRequest.bloodGroup
            binding.tvSheetTitle.text = "Complete Blood Donation"
            binding.tvSheetSubtitle.text = "Fulfilling request for ${linkedRequest.patientName.ifBlank { "patient" }} at ${linkedRequest.hospital}"
            return
        }

        // Otherwise load from Donor or Patient profile
        lifecycleScope.launch {
            val donorResult = profileRepository.getDonorProfile(uid)
            val donor = donorResult.getOrNull()

            if (donor != null && donor.bloodGroup.isNotBlank()) {
                donorBloodGroup = donor.bloodGroup
                binding.tvLogBloodGroup.text = donor.bloodGroup
                if (binding.etCity.text.isNullOrBlank()) {
                    binding.etCity.setText(donor.city, false)
                }
            } else {
                // Check patient profile fallback for city
                val patientResult = requestRepository.getPatientProfile(uid)
                val patient = patientResult.getOrNull()
                if (patient != null && binding.etCity.text.isNullOrBlank()) {
                    binding.etCity.setText(patient.city, false)
                }
                donorBloodGroup = "O+"
                binding.tvLogBloodGroup.text = "O+"
            }
        }
    }

    private fun setupSubmitButton() {
        binding.btnSaveDonation.setOnClickListener {
            val hospital = binding.etHospital.text?.toString().orEmpty().trim()
            val city = binding.etCity.text?.toString().orEmpty().trim()
            val notes = binding.etNotes.text?.toString().orEmpty().trim()
            val uid = auth.currentUser?.uid ?: return@setOnClickListener

            if (hospital.length < 3) {
                showSnackbar("Please enter a valid hospital or blood bank name", isError = true)
                return@setOnClickListener
            }

            if (city.isBlank()) {
                showSnackbar("Please enter the city", isError = true)
                return@setOnClickListener
            }

            binding.progressBarLogDonation.visibility = View.VISIBLE
            binding.btnSaveDonation.isEnabled = false

            val record = DonationRecord(
                donorUid = uid,
                requestId = linkedRequest?.requestId,
                hospital = hospital,
                city = city,
                bloodGroup = donorBloodGroup.ifBlank { "O+" },
                unitsDonated = unitsCount,
                donationDate = selectedDonationDate,
                donationDateFormatted = selectedDonationDateFormatted,
                notes = notes,
                createdAt = System.currentTimeMillis()
            )

            lifecycleScope.launch {
                val result = donationRepository.logDonation(record)
                binding.progressBarLogDonation.visibility = View.GONE
                binding.btnSaveDonation.isEnabled = true

                if (result.isSuccess) {
                    onDonationLogged()
                    dismiss()
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Failed to log donation"
                    showSnackbar(err, isError = true)
                }
            }
        }
    }

    private fun showSnackbar(message: String, isError: Boolean) {
        val snackbar = Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
        if (isError) {
            snackbar.setBackgroundTint(ContextCompat.getColor(requireContext(), R.color.emergency_red))
        } else {
            snackbar.setBackgroundTint(ContextCompat.getColor(requireContext(), R.color.status_fulfilled_text))
        }
        snackbar.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        snackbar.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "LogDonationBottomSheet"
    }
}
