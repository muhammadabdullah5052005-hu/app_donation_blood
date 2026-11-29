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
import com.example.app_donation_blood.databinding.FragmentForgotPasswordBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ForgotPasswordFragment : Fragment() {

    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        applyRoleStyling(sessionManager.getActiveRole())

        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardForgot.startAnimation(fadeIn)

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnSendReset.setOnClickListener {
            val email = binding.etEmail.text?.toString().orEmpty()
            viewModel.sendPasswordReset(email)
        }

        observeUiState()
    }

    private fun applyRoleStyling(role: UserRole) {
        when (role) {
            UserRole.PATIENT -> {
                binding.forgotRoot.setBackgroundResource(R.drawable.bg_ambient_patient)
                binding.btnSendReset.setBackgroundResource(R.drawable.btn_gradient_patient)
            }
            UserRole.ADMIN -> {
                binding.forgotRoot.setBackgroundResource(R.drawable.bg_ambient_admin)
                binding.btnSendReset.setBackgroundResource(R.drawable.btn_gradient_admin)
            }
            else -> {
                binding.forgotRoot.setBackgroundResource(R.drawable.bg_ambient_donor)
                binding.btnSendReset.setBackgroundResource(R.drawable.btn_gradient_donor)
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Idle -> {
                            binding.progressBarForgot.visibility = View.GONE
                            binding.btnSendReset.isEnabled = true
                        }
                        is AuthUiState.Loading -> {
                            binding.progressBarForgot.visibility = View.VISIBLE
                            binding.btnSendReset.isEnabled = false
                        }
                        is AuthUiState.Error -> {
                            binding.progressBarForgot.visibility = View.GONE
                            binding.btnSendReset.isEnabled = true
                            showSnackbar(state.message, isError = true)
                        }
                        is AuthUiState.PasswordResetSent -> {
                            binding.progressBarForgot.visibility = View.GONE
                            binding.btnSendReset.isEnabled = true
                            showSnackbar(state.message, isError = false)
                            delay(2000)
                            if (isAdded) {
                                findNavController().navigateUp()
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

