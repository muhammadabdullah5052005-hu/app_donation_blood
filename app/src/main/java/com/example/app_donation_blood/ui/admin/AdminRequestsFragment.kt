package com.example.app_donation_blood.ui.admin

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.FragmentAdminRequestsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AdminRequestsFragment : Fragment() {

    private var _binding: FragmentAdminRequestsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminRequestsViewModel by viewModels()
    private lateinit var adapter: AdminRequestAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeUiState()
    }

    private fun setupRecyclerView() {
        adapter = AdminRequestAdapter(
            onForceFulfill = { req -> confirmForceFulfill(req) },
            onCancel = { req -> confirmCancelRequest(req) },
            onDelete = { req -> confirmDeleteRequest(req) }
        )
        binding.rvAdminRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdminRequests.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackRequests.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.etSearchRequest.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.chipGroupRequestFilters.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            when (checkedIds.first()) {
                R.id.chipFilterReqAll -> viewModel.setFilter(RequestFilter.ALL)
                R.id.chipFilterReqOpen -> viewModel.setFilter(RequestFilter.OPEN)
                R.id.chipFilterReqAccepted -> viewModel.setFilter(RequestFilter.ACCEPTED)
                R.id.chipFilterReqFulfilled -> viewModel.setFilter(RequestFilter.FULFILLED)
                R.id.chipFilterReqEmergency -> viewModel.setFilter(RequestFilter.EMERGENCY)
                R.id.chipFilterReqCancelled -> viewModel.setFilter(RequestFilter.CANCELLED)
            }
        }
    }

    private fun confirmForceFulfill(req: BloodRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Mark as Fulfilled?")
            .setMessage("This will update status to 'Fulfilled' for patient ${req.patientName}.")
            .setPositiveButton("Mark Fulfilled") { _, _ ->
                viewModel.forceFulfill(req)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmCancelRequest(req: BloodRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Close Request?")
            .setMessage("This will cancel the active request for ${req.bloodGroup} blood.")
            .setPositiveButton("Close Request") { _, _ ->
                viewModel.cancelRequest(req)
            }
            .setNegativeButton("Back", null)
            .show()
    }

    private fun confirmDeleteRequest(req: BloodRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Blood Request?")
            .setMessage("Are you sure you want to permanently delete this request from ${req.patientName}? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteRequest(req)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        when (state) {
                            is AdminRequestsUiState.Loading -> {
                                binding.progressBarRequests.visibility = View.VISIBLE
                                binding.layoutEmptyRequests.visibility = View.GONE
                            }
                            is AdminRequestsUiState.Error -> {
                                binding.progressBarRequests.visibility = View.GONE
                                Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                            }
                            is AdminRequestsUiState.Success -> {
                                binding.progressBarRequests.visibility = View.GONE
                                adapter.submitList(state.requests)
                                binding.tvRequestCountBadge.text = "${state.filteredCount} of ${state.totalCount} blood requests"

                                if (state.requests.isEmpty()) {
                                    binding.layoutEmptyRequests.visibility = View.VISIBLE
                                    binding.rvAdminRequests.visibility = View.GONE
                                } else {
                                    binding.layoutEmptyRequests.visibility = View.GONE
                                    binding.rvAdminRequests.visibility = View.VISIBLE
                                }
                            }
                        }
                    }
                }

                launch {
                    viewModel.actionFeedback.collect { message ->
                        if (!message.isNullOrBlank()) {
                            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
                                .setBackgroundTint(ContextCompat.getColor(requireContext(), R.color.admin_primary))
                                .setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
                                .show()
                            viewModel.clearActionFeedback()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

