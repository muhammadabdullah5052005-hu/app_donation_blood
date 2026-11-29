package com.example.app_donation_blood.ui.donor

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.DialogReportRequestBinding
import com.example.app_donation_blood.databinding.FragmentDonorRequestsBinding
import com.example.app_donation_blood.utils.BloodCompatibility
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class DonorRequestsFragment : Fragment() {

    private var _binding: FragmentDonorRequestsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DonorRequestsViewModel by viewModels()
    private lateinit var adapter: DonorRequestAdapter
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            fetchDeviceLocation()
        } else {
            binding.tvLocationStatus.text = "📍 Location disabled • Tap to enable"
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        setupRecyclerView()
        setupFilterChips()
        updateFilterUi(DonorRequestFilter.ALL)
        setupLocationButton()
        checkLocationPermission()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadData()
    }

    private fun setupRecyclerView() {
        adapter = DonorRequestAdapter(
            onDetailsClick = { request -> openRequestDetails(request) },
            onReportClick = { request -> openReportDialog(request) }
        )
        binding.rvDonorRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDonorRequests.adapter = adapter
    }

    private fun setupFilterChips() {
        binding.chipFilterCompatible.setOnClickListener {
            viewModel.setFilterMode(DonorRequestFilter.COMPATIBLE)
            updateFilterUi(DonorRequestFilter.COMPATIBLE)
        }

        binding.chipFilterAllRequests.setOnClickListener {
            viewModel.setFilterMode(DonorRequestFilter.ALL)
            updateFilterUi(DonorRequestFilter.ALL)
        }
    }

    private fun updateFilterUi(mode: DonorRequestFilter) {
        val context = requireContext()
        if (mode == DonorRequestFilter.COMPATIBLE) {
            binding.chipFilterCompatible.setBackgroundResource(R.drawable.bg_filter_chip_donor_selected)
            binding.chipFilterCompatible.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.chipFilterAllRequests.setBackgroundResource(R.drawable.bg_filter_chip_unselected)
            binding.chipFilterAllRequests.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        } else {
            binding.chipFilterAllRequests.setBackgroundResource(R.drawable.bg_filter_chip_donor_selected)
            binding.chipFilterAllRequests.setTextColor(ContextCompat.getColor(context, R.color.white))

            binding.chipFilterCompatible.setBackgroundResource(R.drawable.bg_filter_chip_unselected)
            binding.chipFilterCompatible.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }
    }

    private fun setupLocationButton() {
        binding.tvLocationStatus.setOnClickListener {
            checkLocationPermission()
        }
    }

    private fun checkLocationPermission() {
        val fineGranted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            fetchDeviceLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchDeviceLocation() {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                viewModel.updateDonorLocation(location.latitude, location.longitude)
                binding.tvLocationStatus.text = "📍 Showing nearest requests first"
            } else {
                binding.tvLocationStatus.text = "📍 Location active"
            }
        }.addOnFailureListener {
            binding.tvLocationStatus.text = "📍 Location unavailable"
        }
    }

    private fun openRequestDetails(request: BloodRequest) {
        val currentItems = adapter.currentList
        val matchedItem = currentItems.find { it.request.requestId == request.requestId }
        val distanceFormatted = matchedItem?.distanceFormatted.orEmpty()
        val isCompatible = matchedItem?.isCompatible ?: true
        val donorBloodGroup = viewModel.donorProfile.value?.bloodGroup.orEmpty()

        val bottomSheet = RequestDetailBottomSheetFragment(
            request = request,
            distanceFormatted = distanceFormatted,
            isCompatible = isCompatible,
            donorBloodGroup = donorBloodGroup,
            onAccept = { req -> viewModel.acceptRequest(req) },
            onReport = { req -> openReportDialog(req) }
        )
        bottomSheet.show(childFragmentManager, RequestDetailBottomSheetFragment.TAG)
    }

    private fun openReportDialog(request: BloodRequest) {
        val dialogBinding = DialogReportRequestBinding.inflate(layoutInflater)

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton("Submit Report") { _, _ ->
                val selectedRadioId = dialogBinding.rgReportReason.checkedRadioButtonId
                val selectedRadio = dialogBinding.root.findViewById<RadioButton>(selectedRadioId)
                val reason = selectedRadio?.text?.toString() ?: "Other issue"
                val description = dialogBinding.etReportDetails.text?.toString().orEmpty()

                viewModel.reportRequest(request, reason, description)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is DonorRequestsUiState.Loading -> {
                            binding.progressBarDonorRequests.visibility = View.VISIBLE
                            binding.cardEmptyDonorRequests.visibility = View.GONE
                        }
                        is DonorRequestsUiState.Empty -> {
                            binding.progressBarDonorRequests.visibility = View.GONE
                            binding.cardEmptyDonorRequests.visibility = View.VISIBLE
                            binding.cardEmergencyBanner.visibility = View.GONE
                            binding.tvDonorBloodChip.text = state.donorBloodGroup.ifBlank { "ALL" }
                            binding.tvCompatibilityInfo.text = if (state.donorBloodGroup.isNotBlank()) {
                                BloodCompatibility.getCompatibilityDescription(state.donorBloodGroup)
                            } else {
                                "Viewing all open blood requests in your area"
                            }
                            binding.tvEmptyDonorMessage.text = state.message
                            binding.tvFilterCountBadge.text = "0 requests"
                            adapter.submitList(emptyList())
                        }
                        is DonorRequestsUiState.Success -> {
                            binding.progressBarDonorRequests.visibility = View.GONE
                            binding.cardEmptyDonorRequests.visibility = View.GONE
                            binding.tvDonorBloodChip.text = state.donorBloodGroup.ifBlank { "ALL" }
                            binding.tvCompatibilityInfo.text = if (state.donorBloodGroup.isNotBlank()) {
                                BloodCompatibility.getCompatibilityDescription(state.donorBloodGroup)
                            } else {
                                "Viewing all open blood requests in your area"
                            }

                            if (state.emergencyCount > 0) {
                                binding.cardEmergencyBanner.visibility = View.VISIBLE
                                binding.tvEmergencyBannerText.text = "${state.emergencyCount} Emergency Request(s) active! Immediate donation needed."
                            } else {
                                binding.cardEmergencyBanner.visibility = View.GONE
                            }

                            binding.tvFilterCountBadge.text = "${state.items.size} request(s)"
                            adapter.submitList(state.items)
                        }
                        is DonorRequestsUiState.Error -> {
                            binding.progressBarDonorRequests.visibility = View.GONE
                            showSnackbar(state.message, isError = true)
                        }
                    }
                }
            }
        }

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
