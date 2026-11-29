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
import com.example.app_donation_blood.databinding.FragmentRegisterBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private var activeRole: UserRole = UserRole.DONOR

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        activeRole = sessionManager.getActiveRole()

        applyRoleStyling(activeRole)

        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardRegister.startAnimation(fadeIn)

        arguments?.getString("prefill_email")?.let { email ->
            if (email.isNotBlank()) {
                binding.etEmail.setText(email)
                binding.etPassword.requestFocus()
            }
        }

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.tvSignInLink.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnSignUp.setOnClickListener {
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()
            viewModel.register(email, password, confirmPassword, activeRole)
        }

        observeUiState()
    }

    private fun applyRoleStyling(role: UserRole) {
        when (role) {
            UserRole.PATIENT -> {
                binding.registerRoot.setBackgroundResource(R.drawable.bg_ambient_patient)
                binding.btnSignUp.setBackgroundResource(R.drawable.btn_gradient_patient)
            }
            else -> {
                binding.registerRoot.setBackgroundResource(R.drawable.bg_ambient_donor)
                binding.btnSignUp.setBackgroundResource(R.drawable.btn_gradient_donor)
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Idle -> {
                            binding.progressBarRegister.visibility = View.GONE
                            binding.btnSignUp.isEnabled = true
                        }
                        is AuthUiState.Loading -> {
                            binding.progressBarRegister.visibility = View.VISIBLE
                            binding.btnSignUp.isEnabled = false
                        }
                        is AuthUiState.Error -> {
                            binding.progressBarRegister.visibility = View.GONE
                            binding.btnSignUp.isEnabled = true
                            showSnackbar(state.message, isError = true)
                        }
                        is AuthUiState.NeedsEmailVerification -> {
                            binding.progressBarRegister.visibility = View.GONE
                            binding.btnSignUp.isEnabled = true
                            findNavController().navigate(R.id.action_registerFragment_to_emailVerificationFragment)
                        }
                        is AuthUiState.Success -> {
                            binding.progressBarRegister.visibility = View.GONE
                            binding.btnSignUp.isEnabled = true
                            if (!state.hasProfile) {
                                when (state.role) {
                                    UserRole.DONOR -> findNavController().navigate(R.id.action_global_to_donorSetup)
                                    UserRole.PATIENT -> findNavController().navigate(R.id.action_global_to_patientSetup)
                                    UserRole.ADMIN -> findNavController().navigate(R.id.action_global_to_adminDashboard)
                                }
                            } else {
                                when (state.role) {
                                    UserRole.DONOR -> findNavController().navigate(R.id.action_global_to_donorContainer)
                                    UserRole.PATIENT -> findNavController().navigate(R.id.action_global_to_patientContainer)
                                    UserRole.ADMIN -> findNavController().navigate(R.id.action_global_to_adminDashboard)
                                }
                            }
                        }
                        is AuthUiState.PasswordResetSent -> Unit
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

