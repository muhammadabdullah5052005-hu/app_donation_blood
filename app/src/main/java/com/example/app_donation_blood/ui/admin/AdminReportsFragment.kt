package com.example.app_donation_blood.ui.admin

import android.os.Bundle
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
import com.example.app_donation_blood.data.model.Report
import com.example.app_donation_blood.databinding.FragmentAdminReportsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AdminReportsFragment : Fragment() {

    private var _binding: FragmentAdminReportsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminReportsViewModel by viewModels()
    private lateinit var adapter: AdminReportAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeUiState()
    }

    private fun setupRecyclerView() {
        adapter = AdminReportAdapter(
            onResolve = { report -> viewModel.resolveReport(report) },
            onActionModerate = { report -> confirmActionModerate(report) },
            onDismiss = { report -> confirmDismiss(report) }
        )
        binding.rvAdminReports.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdminReports.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackReports.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.chipGroupReportFilters.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            when (checkedIds.first()) {
                R.id.chipFilterRepAll -> viewModel.setFilter(ReportFilter.ALL)
                R.id.chipFilterRepPending -> viewModel.setFilter(ReportFilter.PENDING)
                R.id.chipFilterRepResolved -> viewModel.setFilter(ReportFilter.RESOLVED)
            }
        }
    }

    private fun confirmActionModerate(report: Report) {
        val isUser = report.targetType.equals(Report.TARGET_USER, ignoreCase = true)
        val title = if (isUser) "Suspend Reported User?" else "Delete Reported Blood Request?"
        val msg = if (isUser) {
            "This will immediately block user '${report.targetId}' from the application and mark this report as Resolved."
        } else {
            "This will delete blood request '${report.targetId}' from the public feed and mark this report as Resolved."
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton("Take Action & Resolve") { _, _ ->
                viewModel.takeActionAndResolve(report)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDismiss(report: Report) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Dismiss Report?")
            .setMessage("Dismissing will permanently delete this report entry without taking action against the target.")
            .setPositiveButton("Dismiss") { _, _ ->
                viewModel.dismissReport(report)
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
                            is AdminReportsUiState.Loading -> {
                                binding.progressBarReports.visibility = View.VISIBLE
                                binding.layoutEmptyReports.visibility = View.GONE
                            }
                            is AdminReportsUiState.Error -> {
                                binding.progressBarReports.visibility = View.GONE
                                Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                            }
                            is AdminReportsUiState.Success -> {
                                binding.progressBarReports.visibility = View.GONE
                                adapter.submitList(state.reports)
                                binding.tvReportCountBadge.text = "${state.pendingCount} pending • ${state.totalCount} total cases"

                                if (state.reports.isEmpty()) {
                                    binding.layoutEmptyReports.visibility = View.VISIBLE
                                    binding.rvAdminReports.visibility = View.GONE
                                } else {
                                    binding.layoutEmptyReports.visibility = View.GONE
                                    binding.rvAdminReports.visibility = View.VISIBLE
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

