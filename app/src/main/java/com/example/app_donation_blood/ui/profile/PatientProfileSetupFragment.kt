package com.example.app_donation_blood.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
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
import com.example.app_donation_blood.databinding.FragmentPatientProfileSetupBinding
import com.example.app_donation_blood.utils.AppLocations
import com.example.app_donation_blood.utils.SessionManager
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PatientProfileSetupFragment : Fragment() {

    private var _binding: FragmentPatientProfileSetupBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()
    private val profileRepository = ProfileRepository()
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPatientProfileSetupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardPatientSetup.startAnimation(fadeIn)

        AppLocations.setupCitySpinner(requireContext(), binding.etCity)
        checkAndPrefillFromDonorProfile()

        binding.btnSavePatientProfile.setOnClickListener {
            val name = binding.etFullName.text?.toString().orEmpty()
            val phone = binding.etPhone.text?.toString().orEmpty()
            val city = binding.etCity.text?.toString().orEmpty()

            viewModel.savePatientProfile(name, phone, city)
        }

        binding.btnCancelSetup.setOnClickListener {
            sessionManager.saveActiveRole(UserRole.DONOR)
            findNavController().navigate(R.id.action_global_to_donorContainer)
        }

        observeUiState()
    }

    private fun checkAndPrefillFromDonorProfile() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val donorResult = profileRepository.getDonorProfile(uid)
            val donor = donorResult.getOrNull()
            if (donor != null && isAdded) {
                // Prefill details
                if (binding.etFullName.text.isNullOrBlank()) {
                    binding.etFullName.setText(donor.name)
                }
                if (binding.etPhone.text.isNullOrBlank()) {
                    binding.etPhone.setText(donor.phone)
                }
                if (binding.etCity.text.isNullOrBlank()) {
                    binding.etCity.setText(donor.city, false)
                }

                // Show prefilled notice and cancel button
                binding.cardPrefillNotice.visibility = View.VISIBLE
                binding.btnCancelSetup.visibility = View.VISIBLE
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is ProfileUiState.Idle -> {
                            binding.progressBarPatientSetup.visibility = View.GONE
                            binding.btnSavePatientProfile.isEnabled = true
                        }
                        is ProfileUiState.Loading -> {
                            binding.progressBarPatientSetup.visibility = View.VISIBLE
                            binding.btnSavePatientProfile.isEnabled = false
                        }
                        is ProfileUiState.Error -> {
                            binding.progressBarPatientSetup.visibility = View.GONE
                            binding.btnSavePatientProfile.isEnabled = true
                            showSnackbar(state.message, isError = true)
                        }
                        is ProfileUiState.Success -> {
                            binding.progressBarPatientSetup.visibility = View.GONE
                            binding.btnSavePatientProfile.isEnabled = true
                            showSnackbar(state.message, isError = false)
                            sessionManager.saveActiveRole(UserRole.PATIENT)
                            viewLifecycleOwner.lifecycleScope.launch {
                                delay(800)
                                if (isAdded) {
                                    findNavController().navigate(R.id.action_patientProfileSetupFragment_to_patientContainerFragment)
                                }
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
