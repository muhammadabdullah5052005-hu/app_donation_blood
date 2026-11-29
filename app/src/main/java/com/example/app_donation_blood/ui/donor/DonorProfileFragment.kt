package com.example.app_donation_blood.ui.donor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.findNavController
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.UserRole
import com.example.app_donation_blood.data.repository.ProfileRepository
import com.example.app_donation_blood.databinding.FragmentDonorProfileBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class DonorProfileFragment : Fragment() {

    private var _binding: FragmentDonorProfileBinding? = null
    private val binding get() = _binding!!

    private val profileRepository = ProfileRepository()
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        loadDonorData()

        binding.btnSwitchToPatient.setOnClickListener {
            switchToPatientMode()
        }

        binding.btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            sessionManager.clearSession()
            requireActivity().findNavController(R.id.navHostFragment)
                .navigate(R.id.action_global_to_roleChooser)
        }
    }

    private fun loadDonorData() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            // 1. Fetch Donor Profile
            val donorResult = profileRepository.getDonorProfile(uid)
            donorResult.getOrNull()?.let { profile ->
                binding.tvProfileName.text = profile.name
                binding.tvProfilePhone.text = profile.phone
                binding.tvProfileCity.text = profile.city
                binding.tvProfileBloodGroup.text = profile.bloodGroup
                binding.tvProfileAgeWeight.text = "${profile.age} yrs • ${profile.weightKg.toInt()} kg"
                binding.tvDonorRoleStatus.text = getString(R.string.role_donor_status_active, profile.bloodGroup)
            }

            // 2. Fetch User Account to display dual-role status
            val accountResult = profileRepository.getUserAccount(uid)
            val userAccount = accountResult.getOrNull()
            val hasPatient = userAccount?.hasPatientProfile == true

            if (hasPatient) {
                binding.ivPatientStatusIcon.setImageResource(R.drawable.ic_check)
                binding.ivPatientStatusIcon.setColorFilter(
                    ContextCompat.getColor(requireContext(), R.color.status_fulfilled_text)
                )
                binding.tvPatientRoleStatus.text = getString(R.string.role_patient_status_active)
                binding.badgePatientRoleStatus.text = "Active"
                binding.badgePatientRoleStatus.setBackgroundResource(R.drawable.bg_badge_fulfilled)
                binding.badgePatientRoleStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.status_fulfilled_text)
                )
            } else {
                binding.ivPatientStatusIcon.setImageResource(R.drawable.ic_person)
                binding.ivPatientStatusIcon.setColorFilter(
                    ContextCompat.getColor(requireContext(), R.color.text_secondary)
                )
                binding.tvPatientRoleStatus.text = getString(R.string.role_patient_status_none)
                binding.badgePatientRoleStatus.text = "Not Set Up"
                binding.badgePatientRoleStatus.setBackgroundResource(R.drawable.bg_badge_open)
                binding.badgePatientRoleStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.status_open_text)
                )
            }
        }
    }

    private fun switchToPatientMode() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        binding.btnSwitchToPatient.isEnabled = false
        binding.progressBarSwitchMode.visibility = View.VISIBLE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val snapshot = FirebaseDatabase.getInstance().reference
                    .child("users").child(uid).child("hasPatientProfile").get().await()
                val hasPatient = snapshot.getValue(Boolean::class.java) ?: false

                sessionManager.saveActiveRole(UserRole.PATIENT)

                if (isAdded) {
                    Toast.makeText(requireContext(), getString(R.string.mode_switched_to_patient), Toast.LENGTH_SHORT).show()
                    val mainNavController = requireActivity().findNavController(R.id.navHostFragment)
                    if (hasPatient) {
                        mainNavController.navigate(R.id.action_global_to_patientContainer)
                    } else {
                        mainNavController.navigate(R.id.action_global_to_patientSetup)
                    }
                }
            } catch (e: Exception) {
                if (isAdded) {
                    binding.btnSwitchToPatient.isEnabled = true
                    binding.progressBarSwitchMode.visibility = View.GONE
                    Toast.makeText(requireContext(), "Failed to switch mode: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
