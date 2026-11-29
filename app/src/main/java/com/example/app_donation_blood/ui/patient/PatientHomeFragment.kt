package com.example.app_donation_blood.ui.patient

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
import androidx.navigation.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.repository.NotificationRepository
import com.example.app_donation_blood.databinding.FragmentPatientHomeBinding
import com.example.app_donation_blood.ui.donor.LogDonationBottomSheetFragment
import com.example.app_donation_blood.ui.notifications.NotificationsBottomSheetFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class PatientHomeFragment : Fragment() {

    private var _binding: FragmentPatientHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PatientHomeViewModel by viewModels()
    private val notificationRepository = NotificationRepository()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var adapter: PatientRequestAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPatientHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        setupFilterChips()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadData()
    }

    private fun setupRecyclerView() {
        adapter = PatientRequestAdapter(
            onCancelClick = { request -> confirmCancel(request) },
            onFulfillClick = { request -> confirmFulfill(request) }
        )
        binding.rvPatientRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPatientRequests.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnQuickCreate.setOnClickListener {
            (parentFragment as? PatientContainerFragment)?.selectTab(R.id.nav_patient_create)
        }

        binding.btnPatientLogDonation.setOnClickListener {
            val bottomSheet = LogDonationBottomSheetFragment(
                onDonationLogged = {
                    showSnackbar("Donation logged successfully! Thank you for giving blood.", isError = false)
                    viewModel.loadData()
                }
            )
            bottomSheet.show(childFragmentManager, LogDonationBottomSheetFragment.TAG)
        }

        binding.btnFindBloodBanks.setOnClickListener {
            requireActivity().findNavController(R.id.navHostFragment)
                .navigate(R.id.action_global_to_bloodBanksMap)
        }

        binding.btnEmptyCreateRequest.setOnClickListener {
            (parentFragment as? PatientContainerFragment)?.selectTab(R.id.nav_patient_create)
        }

        binding.btnPatientNotifications.setOnClickListener {
            NotificationsBottomSheetFragment.newInstance().show(childFragmentManager, NotificationsBottomSheetFragment.TAG)
        }
    }

    private fun setupFilterChips() {
        binding.chipFilterLast30Days.setOnClickListener {
            viewModel.setFilter(HistoryFilter.LAST_30_DAYS)
            updateFilterUi(HistoryFilter.LAST_30_DAYS)
        }

        binding.chipFilterAllTime.setOnClickListener {
            viewModel.setFilter(HistoryFilter.ALL_TIME)
            updateFilterUi(HistoryFilter.ALL_TIME)
        }
    }

    private fun updateFilterUi(filter: HistoryFilter) {
        val context = requireContext()
        if (filter == HistoryFilter.LAST_30_DAYS) {
            binding.chipFilterLast30Days.setBackgroundResource(R.drawable.bg_filter_chip_patient_selected)
            binding.chipFilterLast30Days.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.chipFilterAllTime.setBackgroundResource(R.drawable.bg_filter_chip_unselected)
            binding.chipFilterAllTime.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        } else {
            binding.chipFilterAllTime.setBackgroundResource(R.drawable.bg_filter_chip_patient_selected)
            binding.chipFilterAllTime.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.chipFilterLast30Days.setBackgroundResource(R.drawable.bg_filter_chip_unselected)
            binding.chipFilterLast30Days.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }
    }

    private fun confirmCancel(request: BloodRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_cancel_title)
            .setMessage(R.string.dialog_cancel_message)
            .setPositiveButton(R.string.btn_cancel_request) { _, _ ->
                viewModel.cancelRequest(request.requestId)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmFulfill(request: BloodRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_fulfill_title)
            .setMessage(R.string.dialog_fulfill_message)
            .setPositiveButton(R.string.btn_mark_fulfilled) { _, _ ->
                viewModel.fulfillRequest(request.requestId)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun observeViewModel() {
        // Observe Notifications Unread Count
        val currentUid = auth.currentUser?.uid ?: ""
        if (currentUid.isNotBlank()) {
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    notificationRepository.getUnreadCount(currentUid).collect { count ->
                        if (count > 0) {
                            binding.tvPatientNotifCount.visibility = View.VISIBLE
                            binding.tvPatientNotifCount.text = if (count > 9) "9+" else count.toString()
                        } else {
                            binding.tvPatientNotifCount.visibility = View.GONE
                        }
                    }
                }
            }
        }

        // Observe Patient Profile
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.patientProfile.collect { profile ->
                    if (profile != null) {
                        binding.tvPatientGreeting.text = "Hello, ${profile.name} 👋"
                        binding.tvPatientSubtitle.text = "${profile.city} • Patient Portal"
                    }
                }
            }
        }

        // Observe Summary Stats (Spec: summary card at the top)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.historySummary.collect { summary ->
                    binding.tvStatTotalRequests.text = summary.totalRequests.toString()
                    binding.tvStatFulfilled.text = summary.fulfilledCount.toString()
                    binding.tvStatActive.text = summary.activeCount.toString()
                }
            }
        }

        // Observe Requests List with 30-Day Filter
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.requestsState.collect { state ->
                    when (state) {
                        is PatientRequestsUiState.Loading -> {
                            binding.progressBarPatientHome.visibility = View.VISIBLE
                            binding.cardEmptyRequests.visibility = View.GONE
                        }
                        is PatientRequestsUiState.Empty -> {
                            binding.progressBarPatientHome.visibility = View.GONE
                            binding.cardEmptyRequests.visibility = View.VISIBLE
                            binding.tvEmptyMessage.text = state.message
                            adapter.submitList(emptyList())
                        }
                        is PatientRequestsUiState.Success -> {
                            binding.progressBarPatientHome.visibility = View.GONE
                            binding.cardEmptyRequests.visibility = View.GONE
                            adapter.submitList(state.requests)
                        }
                        is PatientRequestsUiState.Error -> {
                            binding.progressBarPatientHome.visibility = View.GONE
                            showSnackbar(state.message, isError = true)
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
