package com.example.app_donation_blood.ui.patient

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
import com.example.app_donation_blood.databinding.FragmentPatientProfileBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class PatientProfileFragment : Fragment() {

    private var _binding: FragmentPatientProfileBinding? = null
    private val binding get() = _binding!!

    private val profileRepository = ProfileRepository()
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPatientProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        loadPatientData()

        binding.btnSwitchToDonor.setOnClickListener {
            switchToDonorMode()
        }

        binding.btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            sessionManager.clearSession()
            requireActivity().findNavController(R.id.navHostFragment)
                .navigate(R.id.action_global_to_roleChooser)
        }
    }

    private fun loadPatientData() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            // 1. Fetch Patient Profile
            val patientResult = profileRepository.getPatientProfile(uid)
            patientResult.getOrNull()?.let { profile ->
                binding.tvProfileName.text = profile.name
                binding.tvProfilePhone.text = profile.phone
                binding.tvProfileCity.text = profile.city
            }

            // 2. Fetch User Account to display dual-role status
            val accountResult = profileRepository.getUserAccount(uid)
            val userAccount = accountResult.getOrNull()
            val hasDonor = userAccount?.hasDonorProfile == true

            if (hasDonor) {
                val donorResult = profileRepository.getDonorProfile(uid)
                val donorBlood = donorResult.getOrNull()?.bloodGroup ?: ""
                binding.ivDonorStatusIcon.setImageResource(R.drawable.ic_check)
                binding.ivDonorStatusIcon.setColorFilter(
                    ContextCompat.getColor(requireContext(), R.color.status_fulfilled_text)
                )
                binding.tvDonorRoleStatus.text = if (donorBlood.isNotBlank()) {
                    getString(R.string.role_donor_status_active, donorBlood)
                } else {
                    "Donor Profile: Active"
                }
                binding.badgeDonorRoleStatus.text = "Active"
                binding.badgeDonorRoleStatus.setBackgroundResource(R.drawable.bg_badge_fulfilled)
                binding.badgeDonorRoleStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.status_fulfilled_text)
                )
            } else {
                binding.ivDonorStatusIcon.setImageResource(R.drawable.ic_blood_drop)
                binding.ivDonorStatusIcon.setColorFilter(
                    ContextCompat.getColor(requireContext(), R.color.text_secondary)
                )
                binding.tvDonorRoleStatus.text = getString(R.string.role_donor_status_none)
                binding.badgeDonorRoleStatus.text = "Not Set Up"
                binding.badgeDonorRoleStatus.setBackgroundResource(R.drawable.bg_badge_open)
                binding.badgeDonorRoleStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.status_open_text)
                )
            }
        }
    }

    private fun switchToDonorMode() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        binding.btnSwitchToDonor.isEnabled = false
        binding.progressBarSwitchMode.visibility = View.VISIBLE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val snapshot = FirebaseDatabase.getInstance().reference
                    .child("users").child(uid).child("hasDonorProfile").get().await()
                val hasDonor = snapshot.getValue(Boolean::class.java) ?: false

                sessionManager.saveActiveRole(UserRole.DONOR)

                if (isAdded) {
                    Toast.makeText(requireContext(), getString(R.string.mode_switched_to_donor), Toast.LENGTH_SHORT).show()
                    val mainNavController = requireActivity().findNavController(R.id.navHostFragment)
                    if (hasDonor) {
                        mainNavController.navigate(R.id.action_global_to_donorContainer)
                    } else {
                        mainNavController.navigate(R.id.action_global_to_donorSetup)
                    }
                }
            } catch (e: Exception) {
                if (isAdded) {
                    binding.btnSwitchToDonor.isEnabled = true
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
