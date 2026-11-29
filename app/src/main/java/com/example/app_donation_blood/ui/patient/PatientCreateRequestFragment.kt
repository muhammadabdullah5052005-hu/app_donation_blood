package com.example.app_donation_blood.ui.patient

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.FragmentPatientCreateRequestBinding
import com.example.app_donation_blood.utils.AppLocations
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PatientCreateRequestFragment : Fragment() {

    private var _binding: FragmentPatientCreateRequestBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PatientRequestViewModel by viewModels()

    private var selectedBloodGroup: String = "A+"
    private var selectedUrgency: String = BloodRequest.URGENCY_NORMAL
    private var unitsCount: Int = 1
    private var selectedNeededByDate: Long = 0L
    private var selectedNeededByDateFormatted: String = ""

    private lateinit var bloodChips: List<TextView>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPatientCreateRequestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardCreateRequest.startAnimation(fadeIn)

        setupBloodChips()
        setupUrgencySelector()
        setupUnitsCounter()
        setupDatePicker()
        setupCityAndHospitalSpinners()
        setupSubmitButton()
        observeViewModel()
    }

    private fun setupBloodChips() {
        bloodChips = listOf(
            binding.chipAPos, binding.chipOPos,
            binding.chipBPos, binding.chipABPos,
            binding.chipANeg, binding.chipONeg,
            binding.chipBNeg, binding.chipABNeg
        )

        // Default: A+
        selectBloodChip(binding.chipAPos)

        bloodChips.forEach { chip ->
            chip.setOnClickListener {
                selectBloodChip(chip)
            }
        }
    }

    private fun selectBloodChip(selected: TextView) {
        bloodChips.forEach { chip ->
            if (chip == selected) {
                chip.setBackgroundResource(R.drawable.bg_patient_chip_selected)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
                selectedBloodGroup = chip.text.toString()
            } else {
                chip.setBackgroundResource(R.drawable.bg_blood_chip_unselected)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.blood_chip_unselected_text))
            }
        }
    }

    private fun setupUrgencySelector() {
        updateUrgencyUi(BloodRequest.URGENCY_NORMAL)

        binding.btnUrgencyNormal.setOnClickListener {
            updateUrgencyUi(BloodRequest.URGENCY_NORMAL)
        }

        binding.btnUrgencyEmergency.setOnClickListener {
            updateUrgencyUi(BloodRequest.URGENCY_EMERGENCY)
        }
    }

    private fun updateUrgencyUi(urgency: String) {
        selectedUrgency = urgency
        if (urgency == BloodRequest.URGENCY_EMERGENCY) {
            binding.btnUrgencyEmergency.setBackgroundResource(R.drawable.bg_urgency_chip_emergency)
            binding.btnUrgencyEmergency.setTextColor(ContextCompat.getColor(requireContext(), R.color.emergency_red))

            binding.btnUrgencyNormal.setBackgroundResource(R.drawable.bg_urgency_chip_normal)
            binding.btnUrgencyNormal.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))

            // Pulse animation for emergency
            val pulse = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_pulse)
            binding.btnUrgencyEmergency.startAnimation(pulse)
        } else {
            binding.btnUrgencyNormal.setBackgroundResource(R.drawable.bg_patient_chip_selected)
            binding.btnUrgencyNormal.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))

            binding.btnUrgencyEmergency.setBackgroundResource(R.drawable.bg_urgency_chip_normal)
            binding.btnUrgencyEmergency.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            binding.btnUrgencyEmergency.clearAnimation()
        }
    }

    private fun setupUnitsCounter() {
        unitsCount = 1
        binding.tvUnitsCount.text = unitsCount.toString()

        binding.btnUnitsDecrement.setOnClickListener {
            if (unitsCount > 1) {
                unitsCount--
                binding.tvUnitsCount.text = unitsCount.toString()
            }
        }

        binding.btnUnitsIncrement.setOnClickListener {
            if (unitsCount < 10) {
                unitsCount++
                binding.tvUnitsCount.text = unitsCount.toString()
            }
        }
    }

    private fun setupDatePicker() {
        // Default to today if not picked
        val today = System.currentTimeMillis()
        val defaultDateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        selectedNeededByDate = today
        selectedNeededByDateFormatted = defaultDateFormat.format(Date(today))
        binding.etNeededByDate.setText(selectedNeededByDateFormatted)

        binding.etNeededByDate.setOnClickListener {
            showDatePicker()
        }
        binding.tilNeededByDate.setOnClickListener {
            showDatePicker()
        }
    }

    private fun showDatePicker() {
        val constraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointForward.now())
            .build()

        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Needed-By Date")
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .setCalendarConstraints(constraints)
            .build()

        datePicker.addOnPositiveButtonClickListener { selection ->
            selectedNeededByDate = selection
            val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            selectedNeededByDateFormatted = formatter.format(Date(selection))
            binding.etNeededByDate.setText(selectedNeededByDateFormatted)
        }

        datePicker.show(parentFragmentManager, "NEEDED_BY_DATE_PICKER")
    }

    private fun setupCityAndHospitalSpinners() {
        AppLocations.setupCityAndHospitalSpinners(
            context = requireContext(),
            actvCity = binding.etCity,
            actvHospital = binding.etHospital
        )
    }

    private fun setupSubmitButton() {
        binding.btnSubmitRequest.setOnClickListener {
            val hospital = binding.etHospital.text?.toString().orEmpty()
            val city = binding.etCity.text?.toString().orEmpty()
            val phone = binding.etPhone.text?.toString().orEmpty()
            val notes = binding.etNotes.text?.toString().orEmpty()

            viewModel.submitRequest(
                hospital = hospital,
                city = city,
                contactPhone = phone,
                bloodGroup = selectedBloodGroup,
                unitsNeeded = unitsCount,
                urgency = selectedUrgency,
                neededByDate = selectedNeededByDate,
                neededByDateFormatted = selectedNeededByDateFormatted,
                additionalNotes = notes
            )
        }
    }

    private fun observeViewModel() {
        // Observe patient profile to prefill city and phone
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.patientProfile.collect { profile ->
                    if (profile != null) {
                        if (binding.etCity.text.isNullOrBlank()) {
                            binding.etCity.setText(profile.city, false)
                        }
                        if (binding.etPhone.text.isNullOrBlank()) {
                            binding.etPhone.setText(profile.phone)
                        }
                    }
                }
            }
        }

        // Observe submit state
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is CreateRequestUiState.Idle -> {
                            binding.progressBarCreateRequest.visibility = View.GONE
                            binding.btnSubmitRequest.isEnabled = true
                        }
                        is CreateRequestUiState.Loading -> {
                            binding.progressBarCreateRequest.visibility = View.VISIBLE
                            binding.btnSubmitRequest.isEnabled = false
                        }
                        is CreateRequestUiState.Error -> {
                            binding.progressBarCreateRequest.visibility = View.GONE
                            binding.btnSubmitRequest.isEnabled = true
                            showSnackbar(state.message, isError = true)
                        }
                        is CreateRequestUiState.Success -> {
                            binding.progressBarCreateRequest.visibility = View.GONE
                            binding.btnSubmitRequest.isEnabled = true
                            showSnackbar(state.message, isError = false)

                            // Clear inputs
                            binding.etHospital.text?.clear()
                            binding.etNotes.text?.clear()
                            unitsCount = 1
                            binding.tvUnitsCount.text = "1"
                            viewModel.resetState()

                            // Navigate to My Requests tab if in PatientContainerFragment
                            delay(1000)
                            (parentFragment as? PatientContainerFragment)?.selectTab(R.id.nav_patient_home)
                        }
                    }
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
}

