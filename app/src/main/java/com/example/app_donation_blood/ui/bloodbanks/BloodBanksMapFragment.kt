package com.example.app_donation_blood.ui.bloodbanks

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_donation_blood.R
import com.example.app_donation_blood.databinding.FragmentBloodBanksMapBinding
import com.example.app_donation_blood.utils.AppLocations
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.overlay.Marker

class BloodBanksMapFragment : Fragment() {

    private var _binding: FragmentBloodBanksMapBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BloodBanksViewModel by viewModels()
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var bloodBankAdapter: BloodBankAdapter

    private var userLocationMarker: Marker? = null
    private val bankMarkers = mutableListOf<Marker>()
    private var currentUserLat: Double? = null
    private var currentUserLon: Double? = null

    private val requestLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            fetchUserLocation()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBloodBanksMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        setupMap()
        setupRecyclerView()
        setupListeners()
        observeUiState()

        checkLocationPermissions()
    }

    private fun setupMap() {
        binding.mapView.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.0

            // Initial center: Lahore (central geographic hub)
            val defaultCenter = GeoPoint(31.5204, 74.3587)
            controller.setZoom(12.5)
            controller.setCenter(defaultCenter)
        }
    }

    private fun setupRecyclerView() {
        bloodBankAdapter = BloodBankAdapter(
            onBankClicked = { item ->
                selectAndFocusBank(item)
            },
            onCallClicked = { item ->
                dialPhone(item.bank.phone)
            },
            onDirectionsClicked = { item ->
                openDirections(item.bank.latitude, item.bank.longitude, item.bank.name)
            }
        )

        binding.rvBloodBanksList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = bloodBankAdapter
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnToggleViewMode.setOnClickListener {
            viewModel.toggleViewMode()
        }

        binding.fabMyLocation.setOnClickListener {
            if (currentUserLat != null && currentUserLon != null) {
                val userGeo = GeoPoint(currentUserLat!!, currentUserLon!!)
                binding.mapView.controller.animateTo(userGeo, 14.0, 700L)
                viewModel.setCityFilter("📍 Near Me")
                Toast.makeText(requireContext(), "Centered on your location", Toast.LENGTH_SHORT).show()
            } else {
                checkLocationPermissions()
                Toast.makeText(requireContext(), "Acquiring your location...", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnPreviewClose.setOnClickListener {
            binding.cardSelectedBankPreview.visibility = View.GONE
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is BloodBanksUiState.Loading -> {
                            binding.progressBarMap.visibility = View.VISIBLE
                            binding.tvEmptyMessage.visibility = View.GONE
                        }
                        is BloodBanksUiState.Empty -> {
                            binding.progressBarMap.visibility = View.GONE
                            binding.tvEmptyMessage.text = state.message
                            binding.tvEmptyMessage.visibility = View.VISIBLE
                            binding.cardSelectedBankPreview.visibility = View.GONE
                            clearMapMarkers()
                            bloodBankAdapter.submitList(emptyList())
                        }
                        is BloodBanksUiState.Error -> {
                            binding.progressBarMap.visibility = View.GONE
                            binding.tvEmptyMessage.text = state.message
                            binding.tvEmptyMessage.visibility = View.VISIBLE
                        }
                        is BloodBanksUiState.Success -> {
                            binding.progressBarMap.visibility = View.GONE
                            binding.tvEmptyMessage.visibility = View.GONE

                            // View Mode Toggle (Map vs List)
                            if (state.isMapView) {
                                binding.mapView.visibility = View.VISIBLE
                                binding.rvBloodBanksList.visibility = View.GONE
                                binding.fabMyLocation.visibility = View.VISIBLE
                                binding.btnToggleViewMode.text = "List View"
                            } else {
                                binding.mapView.visibility = View.GONE
                                binding.rvBloodBanksList.visibility = View.VISIBLE
                                binding.fabMyLocation.visibility = View.GONE
                                binding.cardSelectedBankPreview.visibility = View.GONE
                                binding.btnToggleViewMode.text = "Map View"
                            }

                            // Update City Filter Chips
                            updateCityChips(state.availableCities, state.currentCityFilter)

                            // Update Map Markers
                            updateMapMarkers(state.filteredItems, state.selectedBank)

                            // Update List Adapter
                            bloodBankAdapter.submitList(state.filteredItems)
                            bloodBankAdapter.setSelectedId(state.selectedBank?.bank?.id)

                            // Update Bottom Preview Card
                            if (state.isMapView && state.selectedBank != null) {
                                bindPreviewCard(state.selectedBank)
                            } else {
                                binding.cardSelectedBankPreview.visibility = View.GONE
                            }
                        }
                    }
                }
            }
        }
    }

    private fun updateCityChips(cities: List<String>, selectedCity: String) {
        val needsRebuild = binding.chipGroupCities.childCount != cities.size ||
                (0 until binding.chipGroupCities.childCount).any { idx ->
                    (binding.chipGroupCities.getChildAt(idx) as? Chip)?.text?.toString() != cities[idx]
                }

        if (needsRebuild) {
            binding.chipGroupCities.removeAllViews()
            for (city in cities) {
                val chip = Chip(requireContext()).apply {
                    text = city
                    isCheckable = false
                    setOnClickListener {
                        onCityFilterSelected(city)
                    }
                }
                binding.chipGroupCities.addView(chip)
            }
        }

        // Dynamically style each chip to reflect current selection
        for (i in 0 until binding.chipGroupCities.childCount) {
            val chip = binding.chipGroupCities.getChildAt(i) as? Chip ?: continue
            val isSelected = chip.text.toString().equals(selectedCity, ignoreCase = true)
            chip.setChipBackgroundColorResource(
                if (isSelected) R.color.patient_primary else R.color.blood_chip_unselected
            )
            chip.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isSelected) R.color.white else R.color.text_primary
                )
            )
        }
    }

    private fun onCityFilterSelected(city: String) {
        viewModel.setCityFilter(city)
        when (city) {
            "📍 Near Me" -> {
                if (currentUserLat != null && currentUserLon != null) {
                    val userGeo = GeoPoint(currentUserLat!!, currentUserLon!!)
                    binding.mapView.controller.animateTo(userGeo, 13.5, 700L)
                } else {
                    fetchUserLocation()
                }
            }
            "All" -> {
                // Pakistan central national overview
                val pakistanCenter = GeoPoint(30.3753, 69.3451)
                binding.mapView.controller.animateTo(pakistanCenter, 6.0, 700L)
            }
            else -> {
                val coords = AppLocations.getCoordinatesForCity(city)
                val cityGeo = GeoPoint(coords.first, coords.second)
                binding.mapView.controller.animateTo(cityGeo, 12.5, 700L)
            }
        }
    }

    private fun updateMapMarkers(items: List<BloodBankItem>, selectedItem: BloodBankItem?) {
        clearMapMarkers()

        val pinDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_blood_bank_pin)

        for (item in items) {
            val bank = item.bank
            if (bank.latitude == 0.0 || bank.longitude == 0.0) continue

            val point = GeoPoint(bank.latitude, bank.longitude)
            val marker = Marker(binding.mapView).apply {
                position = point
                title = bank.name
                subDescription = bank.address
                icon = pinDrawable
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

                setOnMarkerClickListener { _, _ ->
                    selectAndFocusBank(item)
                    true
                }
            }

            binding.mapView.overlays.add(marker)
            bankMarkers.add(marker)
        }

        binding.mapView.invalidate()
    }

    private fun clearMapMarkers() {
        for (m in bankMarkers) {
            binding.mapView.overlays.remove(m)
        }
        bankMarkers.clear()
    }

    private fun selectAndFocusBank(item: BloodBankItem) {
        viewModel.selectBank(item)
        val point = GeoPoint(item.bank.latitude, item.bank.longitude)
        binding.mapView.controller.animateTo(point, 14.5, 600L)
        bindPreviewCard(item)
    }

    private fun bindPreviewCard(item: BloodBankItem) {
        val bank = item.bank
        binding.tvPreviewBankName.text = bank.name
        binding.tvPreviewAddress.text = "${bank.address}, ${bank.city}"
        binding.tvPreviewHours.text = bank.operatingHours

        if (item.distanceFormatted.isNotBlank()) {
            binding.tvPreviewDistance.text = item.distanceFormatted
            binding.tvPreviewDistance.visibility = View.VISIBLE
        } else {
            binding.tvPreviewDistance.visibility = View.GONE
        }

        binding.ivPreviewVerified.visibility = if (bank.isVerified) View.VISIBLE else View.GONE

        if (bank.availableBloodGroups.isNotEmpty()) {
            binding.tvPreviewStock.text = "In Stock: ${bank.availableBloodGroups.joinToString(", ")}"
            binding.tvPreviewStock.visibility = View.VISIBLE
        } else {
            binding.tvPreviewStock.visibility = View.GONE
        }

        binding.btnPreviewCall.setOnClickListener {
            dialPhone(bank.phone)
        }

        binding.btnPreviewDirections.setOnClickListener {
            openDirections(bank.latitude, bank.longitude, bank.name)
        }

        binding.cardSelectedBankPreview.visibility = View.VISIBLE
    }

    private fun checkLocationPermissions() {
        val finePermission = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        val coarsePermission = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (finePermission == PackageManager.PERMISSION_GRANTED || coarsePermission == PackageManager.PERMISSION_GRANTED) {
            fetchUserLocation()
        } else {
            requestLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchUserLocation() {
        val cancellationSource = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationSource.token
        ).addOnSuccessListener { location ->
            if (location != null && isAdded) {
                val isFirstLocation = (currentUserLat == null)
                currentUserLat = location.latitude
                currentUserLon = location.longitude

                viewModel.updateUserLocation(location.latitude, location.longitude)
                updateUserLocationMarker(location.latitude, location.longitude)

                if (isFirstLocation) {
                    val userGeo = GeoPoint(location.latitude, location.longitude)
                    binding.mapView.controller.animateTo(userGeo, 13.5, 800L)
                }
            }
        }.addOnFailureListener {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && isAdded) {
                    val isFirstLocation = (currentUserLat == null)
                    currentUserLat = loc.latitude
                    currentUserLon = loc.longitude

                    viewModel.updateUserLocation(loc.latitude, loc.longitude)
                    updateUserLocationMarker(loc.latitude, loc.longitude)

                    if (isFirstLocation) {
                        val userGeo = GeoPoint(loc.latitude, loc.longitude)
                        binding.mapView.controller.animateTo(userGeo, 13.5, 800L)
                    }
                }
            }
        }
    }

    private fun updateUserLocationMarker(lat: Double, lon: Double) {
        val userPoint = GeoPoint(lat, lon)
        if (userLocationMarker == null) {
            userLocationMarker = Marker(binding.mapView).apply {
                position = userPoint
                title = "Your Location"
                icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_user_location_pin)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
            binding.mapView.overlays.add(userLocationMarker)
        } else {
            userLocationMarker?.position = userPoint
        }
        binding.mapView.invalidate()
    }

    private fun dialPhone(phone: String) {
        val cleanPhone = phone.trim()
        if (cleanPhone.isNotBlank()) {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
            startActivity(intent)
        } else {
            Toast.makeText(requireContext(), "No contact phone available for this blood bank", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openDirections(lat: Double, lon: Double, name: String) {
        val encodedName = Uri.encode(name)
        val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedName)")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Fallback to web browser OSM / Google Maps URL
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")
            startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.mapView.onDetach()
        _binding = null
    }
}

