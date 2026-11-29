package com.example.app_donation_blood.ui.donor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.FragmentDonorHistoryBinding
import com.example.app_donation_blood.ui.patient.HistoryFilter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class DonorHistoryFragment : Fragment() {

    private var _binding: FragmentDonorHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DonorHistoryViewModel by viewModels()
    private lateinit var commitmentsAdapter: DonorHistoryAdapter
    private lateinit var loggedDonationAdapter: LoggedDonationAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupTabSwitcher()
        setupFilterChips()
        setupLogDonationButton()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadHistory()
        viewModel.loadLoggedDonations()
    }

    private fun setupRecyclerViews() {
        commitmentsAdapter = DonorHistoryAdapter(
            onCancelCommitment = { request -> confirmCancelCommitment(request) },
            onCompleteCommitment = { request -> openLogDonationForRequest(request) }
        )
        binding.rvDonorHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDonorHistory.adapter = commitmentsAdapter

        loggedDonationAdapter = LoggedDonationAdapter()
        binding.rvLoggedDonations.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLoggedDonations.adapter = loggedDonationAdapter
    }

    private fun openLogDonationForRequest(request: BloodRequest) {
        val bottomSheet = LogDonationBottomSheetFragment(
            linkedRequest = request,
            onDonationLogged = {
                showSnackbar("Donation recorded! Request fulfilled and 90-day countdown started.", isError = false)
                viewModel.loadHistory()
                viewModel.loadLoggedDonations()
            }
        )
        bottomSheet.show(childFragmentManager, LogDonationBottomSheetFragment.TAG)
    }

    private fun setupTabSwitcher() {
        binding.tabLoggedDonations.setOnClickListener {
            viewModel.setTabMode(HistoryTabMode.DONATIONS)
            updateTabUi(HistoryTabMode.DONATIONS)
        }

        binding.tabPatientRequests.setOnClickListener {
            viewModel.setTabMode(HistoryTabMode.COMMITMENTS)
            updateTabUi(HistoryTabMode.COMMITMENTS)
        }
    }

    private fun updateTabUi(mode: HistoryTabMode) {
        val context = requireContext()
        if (mode == HistoryTabMode.DONATIONS) {
            binding.tabLoggedDonations.setBackgroundResource(R.drawable.bg_filter_chip_donor_selected)
            binding.tabLoggedDonations.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.tabPatientRequests.setBackgroundColor(ContextCompat.getColor(context, R.color.transparent))
            binding.tabPatientRequests.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))

            binding.layoutDonationsStats.visibility = View.VISIBLE
            binding.layoutCommitmentsStats.visibility = View.GONE
            binding.layoutDonorFilterRow.visibility = View.GONE

            binding.rvLoggedDonations.visibility = View.VISIBLE
            binding.rvDonorHistory.visibility = View.GONE
        } else {
            binding.tabPatientRequests.setBackgroundResource(R.drawable.bg_filter_chip_donor_selected)
            binding.tabPatientRequests.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.tabLoggedDonations.setBackgroundColor(ContextCompat.getColor(context, R.color.transparent))
            binding.tabLoggedDonations.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))

            binding.layoutDonationsStats.visibility = View.GONE
            binding.layoutCommitmentsStats.visibility = View.VISIBLE
            binding.layoutDonorFilterRow.visibility = View.VISIBLE

            binding.rvLoggedDonations.visibility = View.GONE
            binding.rvDonorHistory.visibility = View.VISIBLE
        }
    }

    private fun setupFilterChips() {
        binding.chipDonorFilterLast30Days.setOnClickListener {
            viewModel.setFilter(HistoryFilter.LAST_30_DAYS)
            updateFilterChipUi(HistoryFilter.LAST_30_DAYS)
        }

        binding.chipDonorFilterAllTime.setOnClickListener {
            viewModel.setFilter(HistoryFilter.ALL_TIME)
            updateFilterChipUi(HistoryFilter.ALL_TIME)
        }
    }

    private fun updateFilterChipUi(filter: HistoryFilter) {
        val context = requireContext()
        if (filter == HistoryFilter.LAST_30_DAYS) {
            binding.chipDonorFilterLast30Days.setBackgroundResource(R.drawable.bg_filter_chip_donor_selected)
            binding.chipDonorFilterLast30Days.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.chipDonorFilterAllTime.setBackgroundResource(R.drawable.bg_filter_chip_unselected)
            binding.chipDonorFilterAllTime.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        } else {
            binding.chipDonorFilterAllTime.setBackgroundResource(R.drawable.bg_filter_chip_donor_selected)
            binding.chipDonorFilterAllTime.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.chipDonorFilterLast30Days.setBackgroundResource(R.drawable.bg_filter_chip_unselected)
            binding.chipDonorFilterLast30Days.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }
    }

    private fun setupLogDonationButton() {
        binding.btnLogDonation.setOnClickListener {
            val bottomSheet = LogDonationBottomSheetFragment(
                onDonationLogged = {
                    showSnackbar("Donation logged! 90-day recovery countdown started.", isError = false)
                    viewModel.loadLoggedDonations()
                }
            )
            bottomSheet.show(childFragmentManager, LogDonationBottomSheetFragment.TAG)
        }
    }

    private fun confirmCancelCommitment(request: BloodRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Cancel Donation Commitment?")
            .setMessage("Are you sure you can no longer donate for this patient? The request will return to Open status so other donors can step in.")
            .setPositiveButton("Yes, Cancel") { _, _ ->
                viewModel.cancelCommitment(request)
            }
            .setNegativeButton("Keep Commitment", null)
            .show()
    }

    private fun observeViewModel() {
        // Observe Tab Mode
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentTabMode.collect { mode ->
                    updateTabUi(mode)
                }
            }
        }

        // Observe Donations Summary Stats (Total, Units, Lives Saved)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.donationsSummary.collect { summary ->
                    binding.tvDonationsStatTotal.text = summary.totalDonations.toString()
                    binding.tvDonationsStatUnits.text = summary.totalUnits.toString()
                    binding.tvDonationsStatLives.text = summary.livesSaved.toString()
                }
            }
        }

        // Observe Logged Donations Feed
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.loggedDonationsState.collect { state ->
                    if (viewModel.currentTabMode.value == HistoryTabMode.DONATIONS) {
                        when (state) {
                            is LoggedDonationsUiState.Loading -> {
                                binding.progressBarDonorHistory.visibility = View.VISIBLE
                                binding.cardEmptyDonorHistory.visibility = View.GONE
                            }
                            is LoggedDonationsUiState.Empty -> {
                                binding.progressBarDonorHistory.visibility = View.GONE
                                binding.cardEmptyDonorHistory.visibility = View.VISIBLE
                                binding.tvEmptyTitle.text = "No Donations Logged Yet"
                                binding.tvEmptyDonorHistoryMessage.text = state.message
                                loggedDonationAdapter.submitList(emptyList())
                            }
                            is LoggedDonationsUiState.Success -> {
                                binding.progressBarDonorHistory.visibility = View.GONE
                                binding.cardEmptyDonorHistory.visibility = View.GONE
                                loggedDonationAdapter.submitList(state.donations)
                            }
                            is LoggedDonationsUiState.Error -> {
                                binding.progressBarDonorHistory.visibility = View.GONE
                                showSnackbar(state.message, isError = true)
                            }
                        }
                    }
                }
            }
        }

        // Observe Commitments Summary Stats
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.summary.collect { summary ->
                    binding.tvDonorStatTotal.text = summary.totalAccepted.toString()
                    binding.tvDonorStatFulfilled.text = summary.fulfilledCount.toString()
                    binding.tvDonorStatActive.text = summary.activeCount.toString()
                }
            }
        }

        // Observe Commitments Feed
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (viewModel.currentTabMode.value == HistoryTabMode.COMMITMENTS) {
                        when (state) {
                            is DonorHistoryUiState.Loading -> {
                                binding.progressBarDonorHistory.visibility = View.VISIBLE
                                binding.cardEmptyDonorHistory.visibility = View.GONE
                            }
                            is DonorHistoryUiState.Empty -> {
                                binding.progressBarDonorHistory.visibility = View.GONE
                                binding.cardEmptyDonorHistory.visibility = View.VISIBLE
                                binding.tvEmptyTitle.text = "No Commitments Found"
                                binding.tvEmptyDonorHistoryMessage.text = state.message
                                commitmentsAdapter.submitList(emptyList())
                            }
                            is DonorHistoryUiState.Success -> {
                                binding.progressBarDonorHistory.visibility = View.GONE
                                binding.cardEmptyDonorHistory.visibility = View.GONE
                                commitmentsAdapter.submitList(state.requests)
                            }
                            is DonorHistoryUiState.Error -> {
                                binding.progressBarDonorHistory.visibility = View.GONE
                                showSnackbar(state.message, isError = true)
                            }
                        }
                    }
                }
            }
        }

        // Observe Action messages
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.actionMessage.collect { message ->
                    if (!message.isNullOrBlank()) {
                        showSnackbar(message, isError = false)
                        viewModel.clearActionMessage()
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
