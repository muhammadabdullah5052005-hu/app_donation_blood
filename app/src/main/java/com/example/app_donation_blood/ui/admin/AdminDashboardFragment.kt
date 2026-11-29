package com.example.app_donation_blood.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.app_donation_blood.R
import com.example.app_donation_blood.databinding.FragmentAdminDashboardBinding
import com.example.app_donation_blood.utils.SessionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminDashboardViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        // Entrance animation
        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.anim_fade_in)
        binding.cardSystemStatus.startAnimation(fadeIn)

        setupListeners()
        observeUiState()
    }

    private fun setupListeners() {
        // Sign Out Actions
        val logoutListener = View.OnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Out of Admin Console?")
                .setMessage("Are you sure you want to exit the administrator console?")
                .setPositiveButton("Log Out") { _, _ ->
                    viewModel.logout(sessionManager)
                    findNavController().navigate(R.id.action_global_to_roleChooser)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnTopLogout.setOnClickListener(logoutListener)
        binding.btnAdminLogout.setOnClickListener(logoutListener)

        // Management Module Navigation
        binding.btnManageUsers.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminUsersFragment)
        }
        binding.cardMetricUsers.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminUsersFragment)
        }
        binding.cardMetricDonors.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminUsersFragment)
        }

        binding.btnManageRequests.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminRequestsFragment)
        }
        binding.cardMetricPending.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminRequestsFragment)
        }
        binding.cardMetricFulfilled.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminRequestsFragment)
        }

        binding.btnManageBloodBanks.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminBloodBanksFragment)
        }
        binding.cardMetricBanks.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminBloodBanksFragment)
        }

        binding.btnManageReports.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminReportsFragment)
        }
        binding.cardMetricReports.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminReportsFragment)
        }

        binding.btnManageAnnouncements.setOnClickListener {
            findNavController().navigate(R.id.action_adminDashboardFragment_to_adminAnnouncementsFragment)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AdminDashboardUiState.Loading -> {
                            binding.progressBarAdmin.visibility = View.VISIBLE
                        }
                        is AdminDashboardUiState.AccessDenied -> {
                            binding.progressBarAdmin.visibility = View.GONE
                            Toast.makeText(
                                requireContext(),
                                "Access Denied: This account does not have administrator privileges.",
                                Toast.LENGTH_LONG
                            ).show()
                            findNavController().navigate(R.id.action_global_to_roleChooser)
                        }
                        is AdminDashboardUiState.Error -> {
                            binding.progressBarAdmin.visibility = View.GONE
                            showSnackbar(state.message, isError = true)
                        }
                        is AdminDashboardUiState.Success -> {
                            binding.progressBarAdmin.visibility = View.GONE
                            val stats = state.stats

                            // Header email
                            binding.tvAdminEmail.text = "Signed in as ${state.adminEmail}"

                            // Live metrics
                            binding.tvTotalUsers.text = stats.totalUsers.toString()
                            binding.tvBlockedUsers.text = if (stats.blockedUsers > 0) {
                                "${stats.blockedUsers} Blocked"
                            } else {
                                "0 Blocked"
                            }

                            binding.tvActiveDonors.text = stats.activeDonors.toString()
                            binding.tvPendingRequests.text = stats.pendingRequests.toString()
                            binding.tvFulfilledRequests.text = stats.fulfilledRequests.toString()
                            binding.tvFlaggedReports.text = stats.flaggedReports.toString()
                            binding.tvTotalBloodBanks.text = stats.totalBloodBanks.toString()

                            // Update live indicator
                            binding.tvSyncBadge.text = "Live Synced"
                        }
                    }
                }
            }
        }
    }

    private fun showModuleNotice(message: String) {
        val snackbar = Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
        snackbar.setBackgroundTint(ContextCompat.getColor(requireContext(), R.color.admin_primary))
        snackbar.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        snackbar.show()
    }

    private fun showSnackbar(message: String, isError: Boolean) {
        val snackbar = Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
        val bg = if (isError) R.color.emergency_red else R.color.status_fulfilled_text
        snackbar.setBackgroundTint(ContextCompat.getColor(requireContext(), bg))
        snackbar.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        snackbar.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

