package com.example.app_donation_blood.ui.donor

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
import androidx.navigation.findNavController
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.repository.NotificationRepository
import com.example.app_donation_blood.databinding.FragmentDonorHomeBinding
import com.example.app_donation_blood.ui.notifications.NotificationsBottomSheetFragment
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class DonorHomeFragment : Fragment() {

    private var _binding: FragmentDonorHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DonorHomeViewModel by viewModels()
    private val notificationRepository = NotificationRepository()
    private val auth = FirebaseAuth.getInstance()
    private var isUserInteractingWithSwitch = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardAvailability.startAnimation(fadeIn)
        binding.cardEligibility.startAnimation(fadeIn)

        binding.switchDonorAvailability.setOnCheckedChangeListener { _, isChecked ->
            if (isUserInteractingWithSwitch) {
                viewModel.toggleAvailability(isChecked)
            }
        }

        binding.btnViewRequests.setOnClickListener {
            // Communicate with parent container to switch tab to Requests
            (parentFragment as? DonorContainerFragment)?.selectTab(R.id.nav_donor_requests)
        }

        binding.cardFindBloodBanks.setOnClickListener {
            requireActivity().findNavController(R.id.navHostFragment)
                .navigate(R.id.action_global_to_bloodBanksMap)
        }

        binding.btnLogDonationHome.setOnClickListener {
            val bottomSheet = LogDonationBottomSheetFragment(
                onDonationLogged = {
                    showSnackbar("Donation logged! 90-day recovery countdown started.", isError = false)
                    viewModel.loadDonorProfile()
                }
            )
            bottomSheet.show(childFragmentManager, LogDonationBottomSheetFragment.TAG)
        }

        binding.btnDonorNotifications.setOnClickListener {
            NotificationsBottomSheetFragment.newInstance().show(childFragmentManager, NotificationsBottomSheetFragment.TAG)
        }

        observeUiState()
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observe Notifications unread count
                val currentUid = auth.currentUser?.uid ?: ""
                if (currentUid.isNotBlank()) {
                    launch {
                        notificationRepository.getUnreadCount(currentUid).collect { unreadCount ->
                            if (unreadCount > 0) {
                                binding.tvDonorNotifCount.visibility = View.VISIBLE
                                binding.tvDonorNotifCount.text = if (unreadCount > 9) "9+" else unreadCount.toString()
                            } else {
                                binding.tvDonorNotifCount.visibility = View.GONE
                            }
                        }
                    }
                }

                launch {
                    viewModel.uiState.collect { state ->
                    val profile = state.donorProfile

                    if (profile != null) {
                        binding.tvDonorGreeting.text = getString(R.string.donor_greeting, profile.name)
                        binding.tvDonorSubtitle.text = getString(R.string.donor_subtitle, profile.city, profile.bloodGroup)
                        binding.badgeBloodGroup.text = profile.bloodGroup
                        binding.tvStatBloodGroup.text = profile.bloodGroup
                        binding.tvStatDonationsCount.text = state.donationCount.toString()

                        // Update Availability Switch & Text
                        isUserInteractingWithSwitch = false
                        if (state.isEligible) {
                            binding.switchDonorAvailability.isEnabled = true
                            binding.switchDonorAvailability.isChecked = profile.isAvailable
                            binding.tvAvailabilityLockedHint.visibility = View.GONE

                            if (profile.isAvailable) {
                                binding.tvAvailabilityStatus.text = getString(R.string.donor_status_available)
                                binding.tvAvailabilityStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_fulfilled_text))
                                binding.tvAvailabilityDesc.text = getString(R.string.donor_switch_available_desc)
                            } else {
                                binding.tvAvailabilityStatus.text = getString(R.string.donor_status_unavailable)
                                binding.tvAvailabilityStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                                binding.tvAvailabilityDesc.text = getString(R.string.donor_switch_unavailable_desc)
                            }

                            // Eligibility UI - Eligible today
                            binding.tvEligibilityTitle.text = getString(R.string.donor_eligible_today)
                            binding.tvEligibilitySubtitle.text = getString(R.string.donor_countdown_progress, state.totalEligibilityDays, state.totalEligibilityDays)
                            binding.progressEligibility.progress = state.totalEligibilityDays.toInt()
                            binding.progressEligibility.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.status_fulfilled_text))
                        } else {
                            // Recovery countdown active - lock switch
                            binding.switchDonorAvailability.isEnabled = false
                            binding.switchDonorAvailability.isChecked = false
                            binding.tvAvailabilityLockedHint.visibility = View.VISIBLE

                            binding.tvAvailabilityStatus.text = getString(R.string.donor_status_unavailable)
                            binding.tvAvailabilityStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.emergency_red))
                            binding.tvAvailabilityDesc.text = getString(R.string.donor_countdown_days, state.daysRemaining)

                            // Eligibility countdown ring
                            binding.tvEligibilityTitle.text = getString(R.string.donor_countdown_days, state.daysRemaining)
                            binding.tvEligibilitySubtitle.text = getString(R.string.donor_countdown_progress, state.daysElapsed, state.totalEligibilityDays)
                            binding.progressEligibility.progress = state.daysElapsed.toInt()
                            binding.progressEligibility.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.donor_primary))
                        }
                        isUserInteractingWithSwitch = true
                    }

                    state.userFeedbackMessage?.let { msg ->
                        showSnackbar(msg, isError = false)
                        viewModel.clearFeedback()
                    }

                    state.errorMessage?.let { err ->
                        showSnackbar(err, isError = true)
                        viewModel.clearFeedback()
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

