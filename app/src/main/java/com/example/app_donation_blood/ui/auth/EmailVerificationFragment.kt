package com.example.app_donation_blood.ui.auth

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
import com.example.app_donation_blood.databinding.FragmentEmailVerificationBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class EmailVerificationFragment : Fragment() {

    private var _binding: FragmentEmailVerificationBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private var activeRole: UserRole = UserRole.DONOR

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmailVerificationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        activeRole = sessionManager.getActiveRole()

        applyRoleStyling(activeRole)

        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardVerify.startAnimation(fadeIn)

        val currentUserEmail = FirebaseAuth.getInstance().currentUser?.email ?: "your email address"
        binding.tvVerifyDesc.text = getString(R.string.auth_verify_desc, currentUserEmail)

        binding.btnCheckVerified.setOnClickListener {
            binding.progressBarVerify.visibility = View.VISIBLE
            binding.btnCheckVerified.isEnabled = false
            viewModel.checkEmailVerification(activeRole)
        }

        binding.btnResendVerification.setOnClickListener {
            viewModel.resendVerificationEmail()
            showSnackbar(getString(R.string.auth_resend_success), isError = false)
        }

        binding.tvSignOutBack.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            findNavController().navigateUp()
        }

        observeUiState()
    }

    private fun applyRoleStyling(role: UserRole) {
        when (role) {
            UserRole.PATIENT -> {
                binding.verifyRoot.setBackgroundResource(R.drawable.bg_ambient_patient)
                binding.btnCheckVerified.setBackgroundResource(R.drawable.btn_gradient_patient)
                binding.layoutIconCircle.setBackgroundResource(R.drawable.bg_icon_circle_patient)
                binding.ivVerifyIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.patient_primary))
                binding.tvSignOutBack.setTextColor(ContextCompat.getColor(requireContext(), R.color.patient_primary))
            }
            UserRole.ADMIN -> {
                binding.verifyRoot.setBackgroundResource(R.drawable.bg_ambient_admin)
                binding.btnCheckVerified.setBackgroundResource(R.drawable.btn_gradient_admin)
                binding.layoutIconCircle.setBackgroundResource(R.drawable.bg_icon_circle_patient)
                binding.ivVerifyIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.admin_primary))
                binding.tvSignOutBack.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_primary))
            }
            else -> {
                binding.verifyRoot.setBackgroundResource(R.drawable.bg_ambient_donor)
                binding.btnCheckVerified.setBackgroundResource(R.drawable.btn_gradient_donor)
                binding.layoutIconCircle.setBackgroundResource(R.drawable.bg_icon_circle_donor)
                binding.ivVerifyIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.donor_primary))
                binding.tvSignOutBack.setTextColor(ContextCompat.getColor(requireContext(), R.color.donor_primary))
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Error -> {
                            binding.progressBarVerify.visibility = View.GONE
                            binding.btnCheckVerified.isEnabled = true
                            showSnackbar(state.message, isError = true)
                        }
                        is AuthUiState.Success -> {
                            binding.progressBarVerify.visibility = View.GONE
                            binding.btnCheckVerified.isEnabled = true
                            if (!state.hasProfile) {
                                when (state.role) {
                                    UserRole.DONOR -> findNavController().navigate(R.id.action_emailVerificationFragment_to_donorProfileSetupFragment)
                                    UserRole.PATIENT -> findNavController().navigate(R.id.action_emailVerificationFragment_to_patientProfileSetupFragment)
                                    UserRole.ADMIN -> showSnackbar("Admin signed in. Ready for Dashboard (Phase 13)", isError = false)
                                }
                            } else {
                                when (state.role) {
                                    UserRole.DONOR -> findNavController().navigate(R.id.action_emailVerificationFragment_to_donorContainerFragment)
                                    UserRole.PATIENT -> findNavController().navigate(R.id.action_emailVerificationFragment_to_patientContainerFragment)
                                    UserRole.ADMIN -> showSnackbar("Admin signed in. Ready for Dashboard (Phase 13)", isError = false)
                                }
                            }
                        }
                        else -> Unit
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
