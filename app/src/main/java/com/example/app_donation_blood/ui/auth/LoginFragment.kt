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
import com.example.app_donation_blood.databinding.FragmentLoginBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private var activeRole: UserRole = UserRole.DONOR

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        activeRole = sessionManager.getActiveRole()

        applyRoleStyling(activeRole)

        // Animate card entrance
        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardLogin.startAnimation(fadeIn)

        // Event listeners
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnSignIn.setOnClickListener {
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            viewModel.login(email, password, activeRole)
        }

        binding.tvForgotPassword.setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_forgotPasswordFragment)
        }

        binding.tvSignUpLink.setOnClickListener {
            val bundle = Bundle().apply {
                putString("prefill_email", binding.etEmail.text?.toString()?.trim().orEmpty())
            }
            findNavController().navigate(R.id.action_loginFragment_to_registerFragment, bundle)
        }

        observeUiState()
    }

    private fun applyRoleStyling(role: UserRole) {
        val roleName = when (role) {
            UserRole.DONOR -> "Donor"
            UserRole.PATIENT -> "Patient"
            UserRole.ADMIN -> "Admin"
        }
        binding.tvLoginSubtitle.text = getString(R.string.auth_login_subtitle, roleName)

        when (role) {
            UserRole.DONOR -> {
                binding.loginRoot.setBackgroundResource(R.drawable.bg_ambient_donor)
                binding.btnSignIn.setBackgroundResource(R.drawable.btn_gradient_donor)
                binding.tvForgotPassword.setTextColor(ContextCompat.getColor(requireContext(), R.color.donor_primary))
                binding.tvSignUpLink.visibility = View.VISIBLE
                binding.tvAdminNotice.visibility = View.GONE
            }
            UserRole.PATIENT -> {
                binding.loginRoot.setBackgroundResource(R.drawable.bg_ambient_patient)
                binding.btnSignIn.setBackgroundResource(R.drawable.btn_gradient_patient)
                binding.tvForgotPassword.setTextColor(ContextCompat.getColor(requireContext(), R.color.patient_primary))
                binding.tvSignUpLink.visibility = View.VISIBLE
                binding.tvAdminNotice.visibility = View.GONE
            }
            UserRole.ADMIN -> {
                binding.loginRoot.setBackgroundResource(R.drawable.bg_ambient_admin)
                binding.btnSignIn.setBackgroundResource(R.drawable.btn_gradient_admin)
                binding.tvForgotPassword.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_primary))
                binding.tvSignUpLink.visibility = View.GONE
                binding.tvAdminNotice.visibility = View.VISIBLE
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Idle -> {
                            binding.progressBarLogin.visibility = View.GONE
                            binding.btnSignIn.isEnabled = true
                        }
                        is AuthUiState.Loading -> {
                            binding.progressBarLogin.visibility = View.VISIBLE
                            binding.btnSignIn.isEnabled = false
                        }
                        is AuthUiState.Error -> {
                            binding.progressBarLogin.visibility = View.GONE
                            binding.btnSignIn.isEnabled = true
                            showSnackbar(state.message, isError = true)
                        }
                        is AuthUiState.NeedsEmailVerification -> {
                            binding.progressBarLogin.visibility = View.GONE
                            binding.btnSignIn.isEnabled = true
                            findNavController().navigate(R.id.action_loginFragment_to_emailVerificationFragment)
                        }
                        is AuthUiState.Success -> {
                            binding.progressBarLogin.visibility = View.GONE
                            binding.btnSignIn.isEnabled = true
                            if (!state.hasProfile) {
                                when (state.role) {
                                    UserRole.DONOR -> findNavController().navigate(R.id.action_loginFragment_to_donorProfileSetupFragment)
                                    UserRole.PATIENT -> findNavController().navigate(R.id.action_loginFragment_to_patientProfileSetupFragment)
                                    UserRole.ADMIN -> findNavController().navigate(R.id.action_loginFragment_to_adminDashboardFragment)
                                }
                            } else {
                                when (state.role) {
                                    UserRole.DONOR -> findNavController().navigate(R.id.action_loginFragment_to_donorContainerFragment)
                                    UserRole.PATIENT -> findNavController().navigate(R.id.action_loginFragment_to_patientContainerFragment)
                                    UserRole.ADMIN -> findNavController().navigate(R.id.action_loginFragment_to_adminDashboardFragment)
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
            if (message.contains("Sign Up", ignoreCase = true) && activeRole != UserRole.ADMIN) {
                snackbar.setAction("Sign Up") {
                    val bundle = Bundle().apply {
                        putString("prefill_email", binding.etEmail.text?.toString()?.trim().orEmpty())
                    }
                    findNavController().navigate(R.id.action_loginFragment_to_registerFragment, bundle)
                }
                snackbar.setActionTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            }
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
