package com.example.app_donation_blood.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.Announcement
import com.example.app_donation_blood.databinding.DialogAdminAddAnnouncementBinding
import com.example.app_donation_blood.databinding.FragmentAdminAnnouncementsBinding
import com.example.app_donation_blood.utils.AppLocations
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AdminAnnouncementsFragment : Fragment() {

    private var _binding: FragmentAdminAnnouncementsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminAnnouncementsViewModel by viewModels()
    private lateinit var adapter: AdminAnnouncementAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminAnnouncementsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeUiState()
    }

    private fun setupRecyclerView() {
        adapter = AdminAnnouncementAdapter(
            onToggleActive = { item -> viewModel.toggleActive(item) },
            onDelete = { item -> confirmDelete(item) }
        )
        binding.rvAdminAnnouncements.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdminAnnouncements.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackAnnouncements.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnNewAnnouncementTop.setOnClickListener {
            showCreateAnnouncementDialog()
        }

        binding.chipGroupAnnouncementFilters.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            when (checkedIds.first()) {
                R.id.chipFilterAnnAll -> viewModel.setFilter(AnnouncementFilter.ALL)
                R.id.chipFilterAnnActive -> viewModel.setFilter(AnnouncementFilter.ACTIVE)
                R.id.chipFilterAnnUrgent -> viewModel.setFilter(AnnouncementFilter.URGENT)
            }
        }
    }

    private fun showCreateAnnouncementDialog() {
        val dialogBinding = DialogAdminAddAnnouncementBinding.inflate(layoutInflater)
        var dialog: AlertDialog? = null

        val announcementCities = listOf("All Cities") + AppLocations.CITIES
        val cityAdapter = ArrayAdapter(requireContext(), R.layout.item_dropdown_spinner_admin, announcementCities)
        dialogBinding.etAnnouncementCity.setAdapter(cityAdapter)
        dialogBinding.etAnnouncementCity.threshold = 0
        dialogBinding.etAnnouncementCity.setOnClickListener { dialogBinding.etAnnouncementCity.showDropDown() }
        dialogBinding.etAnnouncementCity.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) dialogBinding.etAnnouncementCity.showDropDown() }

        var selectedUrgency = Announcement.URGENCY_NORMAL
        dialogBinding.chipGroupAnnouncementUrgency.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            selectedUrgency = when (checkedIds.first()) {
                R.id.chipUrgencyUrgent -> Announcement.URGENCY_URGENT
                R.id.chipUrgencyInfo -> Announcement.URGENCY_INFO
                else -> Announcement.URGENCY_NORMAL
            }
        }

        dialogBinding.btnCancelDialogAnnouncement.setOnClickListener {
            dialog?.dismiss()
        }

        dialogBinding.btnPublishAnnouncement.setOnClickListener {
            val title = dialogBinding.etAnnouncementTitle.text?.toString()?.trim() ?: ""
            val message = dialogBinding.etAnnouncementMessage.text?.toString()?.trim() ?: ""
            val city = dialogBinding.etAnnouncementCity.text?.toString()?.trim() ?: "All Cities"
            val group = dialogBinding.etAnnouncementBloodGroup.text?.toString()?.trim() ?: "All"

            if (title.isBlank() || message.isBlank()) {
                Toast.makeText(requireContext(), "Please provide both title and message details", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val announcement = Announcement(
                title = title,
                message = message,
                urgency = selectedUrgency,
                targetCity = if (city.isBlank()) "All Cities" else city,
                targetBloodGroup = if (group.isBlank()) "All" else group,
                author = "Administrator",
                createdAt = System.currentTimeMillis(),
                isActive = true
            )

            viewModel.createAnnouncement(announcement)
            dialog?.dismiss()
        }

        dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialog.show()
    }

    private fun confirmDelete(item: Announcement) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Announcement?")
            .setMessage("Are you sure you want to permanently delete this broadcast?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteAnnouncement(item)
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
                            is AdminAnnouncementsUiState.Loading -> {
                                binding.progressBarAnnouncements.visibility = View.VISIBLE
                                binding.layoutEmptyAnnouncements.visibility = View.GONE
                            }
                            is AdminAnnouncementsUiState.Error -> {
                                binding.progressBarAnnouncements.visibility = View.GONE
                                Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                            }
                            is AdminAnnouncementsUiState.Success -> {
                                binding.progressBarAnnouncements.visibility = View.GONE
                                adapter.submitList(state.announcements)
                                binding.tvAnnouncementCountBadge.text = "${state.activeCount} active • ${state.totalCount} total broadcasts"

                                if (state.announcements.isEmpty()) {
                                    binding.layoutEmptyAnnouncements.visibility = View.VISIBLE
                                    binding.rvAdminAnnouncements.visibility = View.GONE
                                } else {
                                    binding.layoutEmptyAnnouncements.visibility = View.GONE
                                    binding.rvAdminAnnouncements.visibility = View.VISIBLE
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

