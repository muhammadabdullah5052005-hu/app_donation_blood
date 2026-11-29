package com.example.app_donation_blood.ui.splash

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
import com.example.app_donation_blood.databinding.FragmentSplashBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Start gentle pulse animation on the logo
        val pulse = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_pulse)
        binding.layoutPulseContainer.startAnimation(pulse)

        viewLifecycleOwner.lifecycleScope.launch {
            delay(1200)
            if (!isAdded) return@launch

            val auth = FirebaseAuth.getInstance()
            val currentUser = auth.currentUser

            if (currentUser == null) {
                findNavController().navigate(R.id.action_splashFragment_to_roleChooserFragment)
                return@launch
            }

            try {
                val uid = currentUser.uid
                val snapshot = FirebaseDatabase.getInstance().reference
                    .child("users").child(uid).get().await()

                val isBlocked = snapshot.child("isBlocked").getValue(Boolean::class.java) ?: false
                if (isBlocked) {
                    auth.signOut()
                    SessionManager(requireContext()).clearSession()
                    findNavController().navigate(R.id.action_splashFragment_to_roleChooserFragment)
                    return@launch
                }

                val hasDonorProfile = snapshot.child("hasDonorProfile").getValue(Boolean::class.java) ?: false
                val hasPatientProfile = snapshot.child("hasPatientProfile").getValue(Boolean::class.java) ?: false

                val sessionManager = SessionManager(requireContext())
                val activeRole = sessionManager.getActiveRole()

                when (activeRole) {
                    UserRole.DONOR -> {
                        if (hasDonorProfile) {
                            findNavController().navigate(R.id.action_global_to_donorContainer)
                        } else {
                            findNavController().navigate(R.id.action_global_to_donorSetup)
                        }
                    }
                    UserRole.PATIENT -> {
                        if (hasPatientProfile) {
                            findNavController().navigate(R.id.action_global_to_patientContainer)
                        } else {
                            findNavController().navigate(R.id.action_global_to_patientSetup)
                        }
                    }
                    UserRole.ADMIN -> {
                        val isAdmin = snapshot.child("isAdmin").getValue(Boolean::class.java) ?: false
                        if (isAdmin) {
                            findNavController().navigate(R.id.action_global_to_adminDashboard)
                        } else {
                            auth.signOut()
                            sessionManager.clearSession()
                            findNavController().navigate(R.id.action_splashFragment_to_roleChooserFragment)
                        }
                    }
                }
            } catch (_: Exception) {
                // Network failure or offline fallback
                val sessionManager = SessionManager(requireContext())
                val activeRole = sessionManager.getActiveRole()
                if (activeRole == UserRole.PATIENT) {
                    findNavController().navigate(R.id.action_global_to_patientContainer)
                } else {
                    findNavController().navigate(R.id.action_global_to_donorContainer)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
