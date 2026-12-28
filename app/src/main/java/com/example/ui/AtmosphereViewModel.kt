package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SavedLocationEntity
import com.example.data.local.UnitPreferencesStore
import com.example.data.model.AqiReport
import com.example.data.model.AtmosphericState
import com.example.data.model.GeocodingResult
import com.example.data.model.PressureUnit
import com.example.data.model.TemperatureUnit
import com.example.data.model.UnitPreferences
import com.example.data.model.WeatherDashboardData
import com.example.data.model.WindSpeedUnit
import com.example.data.repository.WeatherRepository
import com.example.data.system.ConnectivityObserver
import com.example.data.system.GpsCoordinates
import com.example.data.system.LocationTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface LocationWeatherState {
    data object Loading : LocationWeatherState
    data class Success(val data: WeatherDashboardData, val isSyncing: Boolean = false) : LocationWeatherState
    data class Error(val message: String) : LocationWeatherState
}

data class ExpandedAqiContext(
    val cityName: String,
    val report: AqiReport,
)

data class AtmosphereUiState(
    val isOnline: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val isLocating: Boolean = false,
    val gpsCoordinates: GpsCoordinates? = null,
    val myLocationState: LocationWeatherState = LocationWeatherState.Loading,
    val savedLocations: List<SavedLocationEntity> = emptyList(),
    val savedWeatherMap: Map<Long, LocationWeatherState> = emptyMap(),
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<GeocodingResult> = emptyList(),
    val searchError: String? = null,
    val debugStateOverride: AtmosphericState? = null,
    val effectsIntensity: Float = 1.0f,
    val isSettingsOpen: Boolean = false,
    val isLocationManagerOpen: Boolean = false,
    val expandedAqi: ExpandedAqiContext? = null,
    val isRefreshing: Boolean = false,
    val activeSyncCount: Int = 0,
    val lastAddedCityMessage: String? = null,
) {
    val isSyncingTelemetry: Boolean
        get() = activeSyncCount > 0 || isRefreshing
}

class AtmosphereViewModel(
    private val weatherRepository: WeatherRepository,
    private val unitPreferencesStore: UnitPreferencesStore,
    private val locationTracker: LocationTracker,
    private val connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AtmosphereUiState(
            isOnline = connectivityObserver.isCurrentlyConnected(),
            hasLocationPermission = locationTracker.hasLocationPermission(),
        )
    )
    val uiState: StateFlow<AtmosphereUiState> = _uiState.asStateFlow()

    val unitPreferences: StateFlow<UnitPreferences> = unitPreferencesStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UnitPreferences(),
        )

    private var locationJob: Job? = null
    private var searchJob: Job? = null
    private var lastFetchedGps: Pair<Double, Double>? = null

    init {
        loadMyLocationCache()
        observeConnectivity()
        observeSavedLocations()
        if (locationTracker.hasLocationPermission()) {
            startLiveLocationTracking()
        }
    }

    private fun loadMyLocationCache() {
        viewModelScope.launch {
            val cached = weatherRepository.loadCachedDashboard("my_location", isMyLocation = true)
            if (cached != null && _uiState.value.myLocationState !is LocationWeatherState.Success) {
                _uiState.update {
                    it.copy(myLocationState = LocationWeatherState.Success(cached, isSyncing = true))
                }
            }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityObserver.isConnectedFlow.collect { connected ->
                val wasOffline = !_uiState.value.isOnline
                _uiState.update { it.copy(isOnline = connected) }
                if (connected && wasOffline) {
                    refreshAll()
                }
            }
        }
    }

    private fun observeSavedLocations() {
        viewModelScope.launch {
            weatherRepository.savedLocationsFlow.collect { locations ->
                _uiState.update { state ->
                    val keptIds = locations.map { it.id }.toSet()
                    val filteredWeather = state.savedWeatherMap.filterKeys { it in keptIds }
                    state.copy(
                        savedLocations = locations,
                        savedWeatherMap = filteredWeather,
                    )
                }
                locations.forEach { entity ->
                    if (_uiState.value.savedWeatherMap[entity.id] == null) {
                        loadSavedCityCacheThenFetch(entity)
                    }
                }
            }
        }
    }

    private fun loadSavedCityCacheThenFetch(entity: SavedLocationEntity) {
        viewModelScope.launch {
            val cached = weatherRepository.loadCachedDashboard(
                locationKey = "city_${entity.id}",
                isMyLocation = false,
            )
            if (cached != null) {
                _uiState.update { state ->
                    if (state.savedWeatherMap[entity.id] !is LocationWeatherState.Success) {
                        state.copy(
                            savedWeatherMap = state.savedWeatherMap + (
                                entity.id to LocationWeatherState.Success(cached, isSyncing = true)
                            )
                        )
                    } else state
                }
            }
            if (_uiState.value.isOnline) {
                fetchSavedCityWeather(entity)
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
        if (granted) {
            startLiveLocationTracking()
        }
    }

    fun startLiveLocationTracking() {
        if (!locationTracker.hasLocationPermission()) {
            _uiState.update { it.copy(hasLocationPermission = false, isLocating = false) }
            return
        }
        locationJob?.cancel()
        _uiState.update { it.copy(hasLocationPermission = true, isLocating = true) }
        locationJob = viewModelScope.launch {
            locationTracker.observeLocationUpdates().collect { coords ->
                val prev = lastFetchedGps
                val movedSignificantly = prev == null ||
                    kotlin.math.abs(prev.first - coords.latitude) > 0.005 ||
                    kotlin.math.abs(prev.second - coords.longitude) > 0.005

                val resolvedCoords = if (coords.placeName == "My Location" && prev != null && movedSignificantly) {
                    val (city, region) = locationTracker.reverseGeocode(coords.latitude, coords.longitude)
                    coords.copy(placeName = city, regionLabel = region)
                } else {
                    coords
                }

                _uiState.update {
                    it.copy(
                        gpsCoordinates = resolvedCoords,
                        isLocating = false,
                    )
                }
                if (movedSignificantly && _uiState.value.isOnline) {
                    lastFetchedGps = resolvedCoords.latitude to resolvedCoords.longitude
                    fetchMyLocationWeather(resolvedCoords)
                }
            }
        }
    }

    private fun fetchMyLocationWeather(coords: GpsCoordinates) {
        viewModelScope.launch {
            _uiState.update { state ->
                val updated = when (val cur = state.myLocationState) {
                    is LocationWeatherState.Success -> cur.copy(isSyncing = true)
                    else -> LocationWeatherState.Loading
                }
                state.copy(
                    myLocationState = updated,
                    activeSyncCount = state.activeSyncCount + 1,
                )
            }
            val result = weatherRepository.fetchWeatherDashboard(
                locationKey = "my_location",
                cityName = coords.placeName,
                regionLabel = coords.regionLabel,
                latitude = coords.latitude,
                longitude = coords.longitude,
                isMyLocation = true,
            )
            _uiState.update { state ->
                val newState = result.fold(
                    onSuccess = { data -> LocationWeatherState.Success(data, isSyncing = false) },
                    onFailure = { e ->
                        val existing = state.myLocationState as? LocationWeatherState.Success
                        existing?.copy(isSyncing = false)
                            ?: LocationWeatherState.Error(e.message ?: "Unable to fetch local weather")
                    },
                )
                state.copy(
                    myLocationState = newState,
                    activeSyncCount = (state.activeSyncCount - 1).coerceAtLeast(0),
                )
            }
        }
    }

    private fun fetchSavedCityWeather(entity: SavedLocationEntity) {
        viewModelScope.launch {
            _uiState.update { state ->
                val existing = state.savedWeatherMap[entity.id]
                val next = if (existing is LocationWeatherState.Success) {
                    existing.copy(isSyncing = true)
                } else {
                    LocationWeatherState.Loading
                }
                state.copy(
                    savedWeatherMap = state.savedWeatherMap + (entity.id to next),
                    activeSyncCount = state.activeSyncCount + 1,
                )
            }
            val result = weatherRepository.fetchWeatherDashboard(
                locationKey = "city_${entity.id}",
                cityName = entity.name,
                regionLabel = entity.regionLabel,
                latitude = entity.latitude,
                longitude = entity.longitude,
                isMyLocation = false,
            )
            _uiState.update { state ->
                val newState = result.fold(
                    onSuccess = { data -> LocationWeatherState.Success(data, isSyncing = false) },
                    onFailure = { e ->
                        val existing = state.savedWeatherMap[entity.id] as? LocationWeatherState.Success
                        existing?.copy(isSyncing = false)
                            ?: LocationWeatherState.Error(e.message ?: "Unable to load forecast")
                    },
                )
                state.copy(
                    savedWeatherMap = state.savedWeatherMap + (entity.id to newState),
                    activeSyncCount = (state.activeSyncCount - 1).coerceAtLeast(0),
                )
            }
        }
    }

    fun refreshAll() {
        val online = connectivityObserver.isCurrentlyConnected()
        _uiState.update { it.copy(isOnline = online) }
        if (!online) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val currentCoords = _uiState.value.gpsCoordinates
                ?: if (locationTracker.hasLocationPermission()) {
                    locationTracker.getCurrentCoordinatesOnce()?.also { c ->
                        _uiState.update { it.copy(gpsCoordinates = c) }
                    }
                } else null

            if (currentCoords != null) {
                lastFetchedGps = currentCoords.latitude to currentCoords.longitude
                fetchMyLocationWeather(currentCoords)
            }
            _uiState.value.savedLocations.forEach { entity ->
                fetchSavedCityWeather(entity)
            }
            delay(450L)
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(260L)
            _uiState.update { it.copy(isSearching = true) }
            val result = weatherRepository.searchCities(query)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { list ->
                        state.copy(
                            searchResults = list,
                            isSearching = false,
                            searchError = null,
                        )
                    },
                    onFailure = { e ->
                        state.copy(
                            searchResults = emptyList(),
                            isSearching = false,
                            searchError = e.message ?: "Search unavailable",
                        )
                    },
                )
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchResults = emptyList(),
                isSearching = false,
                searchError = null,
            )
        }
    }

    fun addCity(result: GeocodingResult, onAdded: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val insertedId = weatherRepository.addLocation(result)
            clearSearch()
            if (insertedId != null) {
                _uiState.update { it.copy(lastAddedCityMessage = "Added ${result.name}") }
                onAdded?.invoke(insertedId)
            }
        }
    }

    fun clearAddedMessage() {
        _uiState.update { it.copy(lastAddedCityMessage = null) }
    }

    fun deleteCity(id: Long) {
        viewModelScope.launch {
            weatherRepository.deleteLocation(id)
        }
    }

    fun reorderCities(newOrderedList: List<SavedLocationEntity>) {
        _uiState.update { it.copy(savedLocations = newOrderedList) }
        viewModelScope.launch {
            weatherRepository.reorderLocations(newOrderedList.map { it.id })
        }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { unitPreferencesStore.setTemperatureUnit(unit) }
    }

    fun setPressureUnit(unit: PressureUnit) {
        viewModelScope.launch { unitPreferencesStore.setPressureUnit(unit) }
    }

    fun setWindSpeedUnit(unit: WindSpeedUnit) {
        viewModelScope.launch { unitPreferencesStore.setWindSpeedUnit(unit) }
    }

    fun setDebugWeatherOverride(state: AtmosphericState?) {
        _uiState.update { it.copy(debugStateOverride = state) }
    }

    fun setEffectsIntensity(intensity: Float) {
        _uiState.update { it.copy(effectsIntensity = intensity.coerceIn(0.4f, 1.6f)) }
    }

    fun openSettings() = _uiState.update { it.copy(isSettingsOpen = true) }
    fun closeSettings() = _uiState.update { it.copy(isSettingsOpen = false) }
    fun openLocationManager() = _uiState.update { it.copy(isLocationManagerOpen = true) }
    fun closeLocationManager() {
        clearSearch()
        _uiState.update { it.copy(isLocationManagerOpen = false) }
    }

    fun openAqiDetails(cityName: String, report: AqiReport) {
        _uiState.update { it.copy(expandedAqi = ExpandedAqiContext(cityName, report)) }
    }

    fun closeAqiDetails() {
        _uiState.update { it.copy(expandedAqi = null) }
    }

    class Factory(
        private val weatherRepository: WeatherRepository,
        private val unitPreferencesStore: UnitPreferencesStore,
        private val locationTracker: LocationTracker,
        private val connectivityObserver: ConnectivityObserver,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AtmosphereViewModel(
                weatherRepository = weatherRepository,
                unitPreferencesStore = unitPreferencesStore,
                locationTracker = locationTracker,
                connectivityObserver = connectivityObserver,
            ) as T
        }
    }
}
