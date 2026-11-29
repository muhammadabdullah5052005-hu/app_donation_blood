package com.example.app_donation_blood.ui.role

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.UserRole
import com.example.app_donation_blood.databinding.FragmentRoleChooserBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RoleChooserFragment : Fragment() {

    private var _binding: FragmentRoleChooserBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoleChooserBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        // Animate cards entering
        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardDonor.startAnimation(fadeIn)
        binding.cardPatient.startAnimation(fadeIn)

        // Donor Mode Selection
        val donorClickListener = View.OnClickListener {
            onRoleSelected(UserRole.DONOR)
        }
        binding.cardDonor.setOnClickListener(donorClickListener)
        binding.btnContinueDonor.setOnClickListener(donorClickListener)

        // Patient Mode Selection
        val patientClickListener = View.OnClickListener {
            onRoleSelected(UserRole.PATIENT)
        }
        binding.cardPatient.setOnClickListener(patientClickListener)
        binding.btnContinuePatient.setOnClickListener(patientClickListener)

        // Admin Mode Selection
        binding.layoutAdminLogin.setOnClickListener {
            onRoleSelected(UserRole.ADMIN)
        }
    }

    private fun onRoleSelected(role: UserRole) {
        sessionManager.saveActiveRole(role)
        val currentUser = FirebaseAuth.getInstance().currentUser

        if (currentUser != null) {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val uid = currentUser.uid
                    val snapshot = FirebaseDatabase.getInstance().reference
                        .child("users").child(uid).get().await()

                    val isBlocked = snapshot.child("isBlocked").getValue(Boolean::class.java) ?: false
                    if (isBlocked) {
                        FirebaseAuth.getInstance().signOut()
                        sessionManager.clearSession()
                        findNavController().navigate(R.id.action_roleChooserFragment_to_loginFragment)
                        return@launch
                    }

                    if (role == UserRole.DONOR) {
                        val hasDonor = snapshot.child("hasDonorProfile").getValue(Boolean::class.java) ?: false
                        if (hasDonor) {
                            findNavController().navigate(R.id.action_global_to_donorContainer)
                        } else {
                            findNavController().navigate(R.id.action_global_to_donorSetup)
                        }
                    } else if (role == UserRole.PATIENT) {
                        val hasPatient = snapshot.child("hasPatientProfile").getValue(Boolean::class.java) ?: false
                        if (hasPatient) {
                            findNavController().navigate(R.id.action_global_to_patientContainer)
                        } else {
                            findNavController().navigate(R.id.action_global_to_patientSetup)
                        }
                    } else if (role == UserRole.ADMIN) {
                        val isAdmin = snapshot.child("isAdmin").getValue(Boolean::class.java) ?: false
                        if (isAdmin) {
                            findNavController().navigate(R.id.action_global_to_adminDashboard)
                        } else {
                            findNavController().navigate(R.id.action_roleChooserFragment_to_loginFragment)
                        }
                    }
                } catch (_: Exception) {
                    findNavController().navigate(R.id.action_roleChooserFragment_to_loginFragment)
                }
            }
        } else {
            findNavController().navigate(R.id.action_roleChooserFragment_to_loginFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
