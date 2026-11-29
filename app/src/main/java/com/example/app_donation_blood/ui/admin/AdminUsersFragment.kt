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
import com.example.app_donation_blood.data.model.UserAccount
import com.example.app_donation_blood.databinding.FragmentAdminUsersBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AdminUsersFragment : Fragment() {

    private var _binding: FragmentAdminUsersBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminUsersViewModel by viewModels()
    private lateinit var adapter: AdminUserAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeUiState()
    }

    private fun setupRecyclerView() {
        adapter = AdminUserAdapter(
            currentAdminUid = viewModel.currentAdminUid,
            onBlockToggle = { user -> confirmBlockToggle(user) },
            onAdminToggle = { user -> confirmAdminToggle(user) }
        )
        binding.rvAdminUsers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdminUsers.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackUsers.setOnClickListener {
            findNavController().navigateUp()
        }

        // Search text watcher
        binding.etSearchUser.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Chip group filter
        binding.chipGroupUserFilters.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            when (checkedIds.first()) {
                R.id.chipFilterAll -> viewModel.setFilter(UserFilter.ALL)
                R.id.chipFilterActive -> viewModel.setFilter(UserFilter.ACTIVE)
                R.id.chipFilterBlocked -> viewModel.setFilter(UserFilter.BLOCKED)
                R.id.chipFilterDonors -> viewModel.setFilter(UserFilter.DONORS)
                R.id.chipFilterPatients -> viewModel.setFilter(UserFilter.PATIENTS)
                R.id.chipFilterAdmins -> viewModel.setFilter(UserFilter.ADMINS)
            }
        }
    }

    private fun confirmBlockToggle(user: UserAccount) {
        val willBlock = !user.isBlocked
        val title = if (willBlock) "Suspend User Account?" else "Reactivate Account?"
        val msg = if (willBlock) {
            "Blocking ${user.email} will immediately deny login access and hide their active donor availability."
        } else {
            "Reactivating ${user.email} will restore normal access to login and make requests/donations."
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton(if (willBlock) "Suspend" else "Reactivate") { _, _ ->
                viewModel.toggleUserBlock(user)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmAdminToggle(user: UserAccount) {
        val willGrant = !user.isAdmin
        val title = if (willGrant) "Grant Administrator Role?" else "Revoke Administrator Role?"
        val msg = if (willGrant) {
            "Are you sure you want to promote ${user.email} to Administrator? They will receive full console control."
        } else {
            "Are you sure you want to demote ${user.email} back to standard user?"
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton("Confirm") { _, _ ->
                viewModel.toggleUserAdmin(user)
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
                            is AdminUsersUiState.Loading -> {
                                binding.progressBarUsers.visibility = View.VISIBLE
                                binding.layoutEmptyUsers.visibility = View.GONE
                            }
                            is AdminUsersUiState.Error -> {
                                binding.progressBarUsers.visibility = View.GONE
                                Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                            }
                            is AdminUsersUiState.Success -> {
                                binding.progressBarUsers.visibility = View.GONE
                                adapter.submitList(state.users)
                                binding.tvUserCountBadge.text = "${state.filteredCount} of ${state.totalCount} accounts"

                                if (state.users.isEmpty()) {
                                    binding.layoutEmptyUsers.visibility = View.VISIBLE
                                    binding.rvAdminUsers.visibility = View.GONE
                                } else {
                                    binding.layoutEmptyUsers.visibility = View.GONE
                                    binding.rvAdminUsers.visibility = View.VISIBLE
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

