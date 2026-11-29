package com.example.app_donation_blood.ui.bloodbanks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.BloodBank
import com.example.app_donation_blood.data.repository.BloodBankRepository
import com.example.app_donation_blood.utils.LocationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class BloodBankItem(
    val bank: BloodBank,
    val distanceKm: Double?,
    val distanceFormatted: String
)

sealed class BloodBanksUiState {
    object Loading : BloodBanksUiState()
    data class Success(
        val allItems: List<BloodBankItem>,
        val filteredItems: List<BloodBankItem>,
        val selectedBank: BloodBankItem?,
        val isMapView: Boolean,
        val availableCities: List<String>,
        val currentCityFilter: String
    ) : BloodBanksUiState()
    data class Empty(val message: String) : BloodBanksUiState()
    data class Error(val message: String) : BloodBanksUiState()
}

class BloodBanksViewModel(
    private val repository: BloodBankRepository = BloodBankRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<BloodBanksUiState>(BloodBanksUiState.Loading)
    val uiState: StateFlow<BloodBanksUiState> = _uiState.asStateFlow()

    private var rawBanks: List<BloodBank> = emptyList()
    private var userLat: Double? = null
    private var userLon: Double? = null
    private var currentCityFilter: String = "📍 Near Me"
    private var currentQuery: String = ""
    private var selectedBankItem: BloodBankItem? = null
    private var isMapView: Boolean = true

    init {
        loadBloodBanks()
    }

    fun loadBloodBanks() {
        viewModelScope.launch {
            _uiState.value = BloodBanksUiState.Loading

            // Ensure verified default banks across Pakistani cities are seeded
            repository.seedDefaultBloodBanksIfEmpty()

            repository.getAllBloodBanks()
                .catch { e ->
                    _uiState.value = BloodBanksUiState.Error(
                        e.localizedMessage ?: "Failed to load blood banks"
                    )
                }
                .collect { list ->
                    rawBanks = list
                    processItems()
                }
        }
    }

    fun updateUserLocation(lat: Double, lon: Double) {
        val wasLocationNull = (userLat == null)
        userLat = lat
        userLon = lon

        if (wasLocationNull && (currentCityFilter == "All" || currentCityFilter == "📍 Near Me")) {
            currentCityFilter = "📍 Near Me"
        }
        processItems()
    }

    fun setCityFilter(city: String) {
        currentCityFilter = city
        processItems()
    }

    fun setSearchQuery(query: String) {
        currentQuery = query.trim()
        processItems()
    }

    fun selectBank(item: BloodBankItem?) {
        selectedBankItem = item
        processItems()
    }

    fun toggleViewMode() {
        isMapView = !isMapView
        processItems()
    }

    fun getUserLocation(): Pair<Double, Double>? {
        return if (userLat != null && userLon != null) Pair(userLat!!, userLon!!) else null
    }

    private fun processItems() {
        if (rawBanks.isEmpty()) {
            _uiState.value = BloodBanksUiState.Empty("No verified blood banks registered yet.")
            return
        }

        // 1. Wrap each bank with distance calculation
        val items = rawBanks.map { bank ->
            val dist = if (userLat != null && userLon != null && bank.latitude != 0.0 && bank.longitude != 0.0) {
                LocationHelper.calculateDistanceKm(userLat!!, userLon!!, bank.latitude, bank.longitude)
            } else {
                null
            }
            BloodBankItem(
                bank = bank,
                distanceKm = dist,
                distanceFormatted = LocationHelper.formatDistance(dist)
            )
        }

        // 2. Sort by distance (nearest first) or name if distance unavailable
        val sortedItems = items.sortedWith(
            compareBy<BloodBankItem> { it.distanceKm ?: Double.MAX_VALUE }
                .thenBy { it.bank.name }
        )

        // 3. Extract unique cities & dynamic "Near Me" chip
        val cities = mutableListOf<String>()
        if (userLat != null && userLon != null) {
            cities.add("📍 Near Me")
        }
        cities.add("All")
        cities.addAll(rawBanks.map { it.city }.filter { it.isNotBlank() }.distinct().sorted())

        // If user location is not yet available, fallback filter away from "Near Me" to "All"
        if (userLat == null && currentCityFilter == "📍 Near Me") {
            currentCityFilter = "All"
        }

        // 4. Apply City and Proximity Filtering
        val initialFiltered = sortedItems.filter { item ->
            val matchesCity = when (currentCityFilter) {
                "📍 Near Me" -> {
                    // Show hospitals within reasonable driving range (up to 60km)
                    (item.distanceKm != null && item.distanceKm <= 60.0)
                }
                "All" -> true
                else -> item.bank.city.equals(currentCityFilter, ignoreCase = true)
            }
            val matchesQuery = currentQuery.isBlank() ||
                    item.bank.name.contains(currentQuery, ignoreCase = true) ||
                    item.bank.address.contains(currentQuery, ignoreCase = true) ||
                    item.bank.city.contains(currentQuery, ignoreCase = true)
            matchesCity && matchesQuery
        }

        // If "Near Me" filter has no centers within 60km, fall back to top 8 closest
        val effectiveFiltered = if (currentCityFilter == "📍 Near Me" && initialFiltered.isEmpty()) {
            sortedItems.take(8)
        } else {
            initialFiltered
        }

        if (effectiveFiltered.isEmpty()) {
            _uiState.value = BloodBanksUiState.Empty("No blood banks found matching your search or location.")
            return
        }

        // Maintain selection if still in filtered list, else default to first
        val currentSelected = effectiveFiltered.firstOrNull { it.bank.id == selectedBankItem?.bank?.id } ?: effectiveFiltered.firstOrNull()

        _uiState.value = BloodBanksUiState.Success(
            allItems = sortedItems,
            filteredItems = effectiveFiltered,
            selectedBank = currentSelected,
            isMapView = isMapView,
            availableCities = cities,
            currentCityFilter = currentCityFilter
        )
    }
}
