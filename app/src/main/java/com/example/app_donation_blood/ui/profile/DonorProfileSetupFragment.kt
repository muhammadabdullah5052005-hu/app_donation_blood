package com.example.app_donation_blood.ui.profile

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
import androidx.navigation.fragment.findNavController
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.UserRole
import com.example.app_donation_blood.data.repository.ProfileRepository
import com.example.app_donation_blood.databinding.FragmentDonorProfileSetupBinding
import com.example.app_donation_blood.utils.AppLocations
import com.example.app_donation_blood.utils.SessionManager
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DonorProfileSetupFragment : Fragment() {

    private var _binding: FragmentDonorProfileSetupBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()
    private val profileRepository = ProfileRepository()
    private lateinit var sessionManager: SessionManager

    private var selectedBloodGroup: String = ""
    private lateinit var bloodChips: List<TextView>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorProfileSetupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardDonorSetup.startAnimation(fadeIn)

        setupBloodChips()
        AppLocations.setupCitySpinner(requireContext(), binding.etCity)
        checkAndPrefillFromPatientProfile()

        binding.btnSaveDonorProfile.setOnClickListener {
            val name = binding.etFullName.text?.toString().orEmpty()
            val phone = binding.etPhone.text?.toString().orEmpty()
            val city = binding.etCity.text?.toString().orEmpty()
            val age = binding.etAge.text?.toString().orEmpty()
            val weight = binding.etWeight.text?.toString().orEmpty()
            val isAvailable = binding.switchAvailability.isChecked

            viewModel.saveDonorProfile(
                name = name,
                phone = phone,
                city = city,
                bloodGroup = selectedBloodGroup,
                ageStr = age,
                weightStr = weight,
                isAvailable = isAvailable
            )
        }

        binding.btnCancelSetup.setOnClickListener {
            sessionManager.saveActiveRole(UserRole.PATIENT)
            findNavController().navigate(R.id.action_global_to_patientContainer)
        }

        observeUiState()
    }

    private fun checkAndPrefillFromPatientProfile() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val patientResult = profileRepository.getPatientProfile(uid)
            val patient = patientResult.getOrNull()
            if (patient != null && isAdded) {
                // Prefill details
                if (binding.etFullName.text.isNullOrBlank()) {
                    binding.etFullName.setText(patient.name)
                }
                if (binding.etPhone.text.isNullOrBlank()) {
                    binding.etPhone.setText(patient.phone)
                }
                if (binding.etCity.text.isNullOrBlank()) {
                    binding.etCity.setText(patient.city, false)
                }

                // Show prefilled notice and cancel button
                binding.cardPrefillNotice.visibility = View.VISIBLE
                binding.btnCancelSetup.visibility = View.VISIBLE
            }
        }
    }

    private fun setupBloodChips() {
        bloodChips = listOf(
            binding.chipAPos, binding.chipANeg,
            binding.chipBPos, binding.chipBNeg,
            binding.chipABPos, binding.chipABNeg,
            binding.chipOPos, binding.chipONeg
        )

        // Default selection: A+
        selectChip(binding.chipAPos)

        bloodChips.forEach { chip ->
            chip.setOnClickListener {
                selectChip(chip)
            }
        }
    }

    private fun selectChip(selected: TextView) {
        bloodChips.forEach { chip ->
            if (chip == selected) {
                chip.setBackgroundResource(R.drawable.bg_blood_chip_selected)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.blood_chip_selected_text))
                selectedBloodGroup = chip.text.toString()
            } else {
                chip.setBackgroundResource(R.drawable.bg_blood_chip_unselected)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.blood_chip_unselected_text))
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is ProfileUiState.Idle -> {
                            binding.progressBarDonorSetup.visibility = View.GONE
                            binding.btnSaveDonorProfile.isEnabled = true
                        }
                        is ProfileUiState.Loading -> {
                            binding.progressBarDonorSetup.visibility = View.VISIBLE
                            binding.btnSaveDonorProfile.isEnabled = false
                        }
                        is ProfileUiState.Error -> {
                            binding.progressBarDonorSetup.visibility = View.GONE
                            binding.btnSaveDonorProfile.isEnabled = true
                            showSnackbar(state.message, isError = true)
                        }
                        is ProfileUiState.Success -> {
                            binding.progressBarDonorSetup.visibility = View.GONE
                            binding.btnSaveDonorProfile.isEnabled = true
                            showSnackbar(state.message, isError = false)
                            sessionManager.saveActiveRole(UserRole.DONOR)
                            delay(1200)
                            if (isAdded) {
                                findNavController().navigate(R.id.action_donorProfileSetupFragment_to_donorContainerFragment)
                            }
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
