package com.example.app_donation_blood.ui.admin

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.example.app_donation_blood.data.model.BloodBank
import com.example.app_donation_blood.databinding.DialogAdminAddBloodBankBinding
import com.example.app_donation_blood.databinding.FragmentAdminBloodBanksBinding
import com.example.app_donation_blood.utils.AppLocations
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AdminBloodBanksFragment : Fragment() {

    private var _binding: FragmentAdminBloodBanksBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminBloodBanksViewModel by viewModels()
    private lateinit var adapter: AdminBloodBankAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminBloodBanksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeUiState()
    }

    private fun setupRecyclerView() {
        adapter = AdminBloodBankAdapter(
            onEdit = { bank -> showBloodBankDialog(bank) },
            onDelete = { bank -> confirmDeleteBloodBank(bank) }
        )
        binding.rvAdminBloodBanks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdminBloodBanks.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackBloodBanks.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnOpenOsmMap.setOnClickListener {
            findNavController().navigate(R.id.action_global_to_bloodBanksMap)
        }

        binding.btnAddBankTop.setOnClickListener {
            showBloodBankDialog(null)
        }

        binding.etSearchBank.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun showBloodBankDialog(existing: BloodBank?) {
        val dialogBinding = DialogAdminAddBloodBankBinding.inflate(layoutInflater)
        val isEdit = existing != null

        AppLocations.setupCityAndHospitalSpinners(
            context = requireContext(),
            actvCity = dialogBinding.etBankCity,
            actvHospital = dialogBinding.etBankName,
            isAdmin = true
        )

        if (isEdit) {
            dialogBinding.tvDialogBloodBankTitle.text = "Edit Blood Center"
            dialogBinding.etBankName.setText(existing!!.name, false)
            dialogBinding.etBankCity.setText(existing.city, false)
            dialogBinding.etBankAddress.setText(existing.address)
            dialogBinding.etBankPhone.setText(existing.phone)
            dialogBinding.etBankHours.setText(existing.operatingHours)
            dialogBinding.etBankLat.setText(existing.latitude.toString())
            dialogBinding.etBankLng.setText(existing.longitude.toString())
            dialogBinding.etBankNotes.setText(existing.notes)
            dialogBinding.cbBankVerified.isChecked = existing.isVerified
        }

        var dialog: AlertDialog? = null

        dialogBinding.btnCancelDialogBank.setOnClickListener {
            dialog?.dismiss()
        }

        dialogBinding.btnSaveDialogBank.setOnClickListener {
            val name = dialogBinding.etBankName.text?.toString()?.trim() ?: ""
            val city = dialogBinding.etBankCity.text?.toString()?.trim() ?: ""
            val address = dialogBinding.etBankAddress.text?.toString()?.trim() ?: ""
            val phone = dialogBinding.etBankPhone.text?.toString()?.trim() ?: ""
            val hours = dialogBinding.etBankHours.text?.toString()?.trim() ?: "Open 24/7"
            val lat = dialogBinding.etBankLat.text?.toString()?.toDoubleOrNull() ?: 31.5204
            val lng = dialogBinding.etBankLng.text?.toString()?.toDoubleOrNull() ?: 74.3587
            val notes = dialogBinding.etBankNotes.text?.toString()?.trim() ?: ""
            val verified = dialogBinding.cbBankVerified.isChecked

            if (name.isBlank() || city.isBlank() || address.isBlank() || phone.isBlank()) {
                Toast.makeText(requireContext(), "Please fill in all required fields (*)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val bloodBankToSave = BloodBank(
                id = existing?.id ?: "",
                name = name,
                address = address,
                city = city,
                phone = phone,
                latitude = lat,
                longitude = lng,
                operatingHours = hours,
                isVerified = verified,
                availableBloodGroups = existing?.availableBloodGroups ?: listOf("A+", "B+", "O+", "AB+", "O-", "A-", "B-", "AB-"),
                notes = notes
            )

            viewModel.saveBloodBank(bloodBankToSave)
            dialog?.dismiss()
        }

        dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialog.show()
    }

    private fun confirmDeleteBloodBank(bank: BloodBank) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Blood Center?")
            .setMessage("Are you sure you want to remove '${bank.name}' from the registry?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteBloodBank(bank)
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
                            is AdminBloodBanksUiState.Loading -> {
                                binding.progressBarBloodBanks.visibility = View.VISIBLE
                                binding.layoutEmptyBloodBanks.visibility = View.GONE
                            }
                            is AdminBloodBanksUiState.Error -> {
                                binding.progressBarBloodBanks.visibility = View.GONE
                                Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                            }
                            is AdminBloodBanksUiState.Success -> {
                                binding.progressBarBloodBanks.visibility = View.GONE
                                adapter.submitList(state.bloodBanks)
                                binding.tvBankCountBadge.text = "${state.filteredCount} of ${state.totalCount} registered centers"

                                if (state.bloodBanks.isEmpty()) {
                                    binding.layoutEmptyBloodBanks.visibility = View.VISIBLE
                                    binding.rvAdminBloodBanks.visibility = View.GONE
                                } else {
                                    binding.layoutEmptyBloodBanks.visibility = View.GONE
                                    binding.rvAdminBloodBanks.visibility = View.VISIBLE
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

