package com.example

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AtmosphericState
import com.example.ui.AtmosphereViewModel
import com.example.ui.LocationWeatherState
import com.example.ui.components.AqiDetailSheet
import com.example.ui.components.OfflineOverlay
import com.example.ui.engine.AtmosphericBackground
import com.example.ui.screens.AddCityPortalPage
import com.example.ui.screens.LocationManagerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherDashboardPage
import com.example.ui.screens.WeatherEffectsPage
import com.example.ui.theme.AtmosphereTheme
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private const val PAGE_KEY_EFFECTS = "effects"
private const val PAGE_KEY_MY_LOCATION = "my_location"
private const val PAGE_KEY_PORTAL = "portal"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val container = (application as AtmosphereApplication).container

        setContent {
            AtmosphereTheme {
                val viewModel: AtmosphereViewModel = viewModel(
                    factory = AtmosphereViewModel.Factory(
                        weatherRepository = container.weatherRepository,
                        unitPreferencesStore = container.unitPreferencesStore,
                        locationTracker = container.locationTracker,
                        connectivityObserver = container.connectivityObserver,
                    )
                )
                AtmosphereRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AtmosphereRoot(viewModel: AtmosphereViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val units by viewModel.unitPreferences.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    var askedInitialPermission by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!askedInitialPermission && !uiState.hasLocationPermission) {
            askedInitialPermission = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    // Strict page key list guarantees logical active-city preservation across add/delete/reorder:
    // Page 0 = Weather Effects
    // Page 1 = My Location (GPS) — DEFAULT launch screen
    // Pages 2..(savedCount + 1) = Added cities in Room sort order
    // Page savedCount + 2 = Deep navy Add City Portal
    val pageKeys = remember(uiState.savedLocations) {
        buildList {
            add(PAGE_KEY_EFFECTS)
            add(PAGE_KEY_MY_LOCATION)
            uiState.savedLocations.forEach { add("city_${it.id}") }
            add(PAGE_KEY_PORTAL)
        }
    }
    val myLocationPageIndex = 1
    val portalPageIndex = pageKeys.lastIndex
    val totalPages = pageKeys.size

    val pagerState = rememberPagerState(
        initialPage = myLocationPageIndex,
        pageCount = { totalPages },
    )

    // Track logical page key so reordering, deleting, or adding cities never jumps unexpectedly
    var activePageKey by rememberSaveable { mutableStateOf(PAGE_KEY_MY_LOCATION) }
    var initializedHaptic by remember { mutableStateOf(false) }
    var lastSettledKey by remember { mutableStateOf(PAGE_KEY_MY_LOCATION) }
    var lastPageKeys by remember { mutableStateOf(pageKeys) }

    // Only update activePageKey when the user actually swipes and settles onto a new page
    // (skip when pageKeys just mutated so reorder/add/delete never reassigns to another city).
    LaunchedEffect(pagerState.settledPage) {
        if (lastPageKeys == pageKeys) {
            val settledIdx = pagerState.settledPage.coerceIn(0, pageKeys.lastIndex)
            val settledKey = pageKeys.getOrElse(settledIdx) { PAGE_KEY_MY_LOCATION }
            if (settledKey != activePageKey) {
                activePageKey = settledKey
            }
            if (initializedHaptic && settledKey != lastSettledKey) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastSettledKey = settledKey
            initializedHaptic = true
        }
    }

    // Re-align pager index whenever savedLocations list changes (add, delete, reorder)
    LaunchedEffect(pageKeys) {
        val desiredIndex = pageKeys.indexOf(activePageKey)
        when {
            desiredIndex >= 0 && pagerState.currentPage != desiredIndex -> {
                pagerState.scrollToPage(desiredIndex)
            }
            desiredIndex < 0 -> {
                val fallback = pagerState.currentPage
                    .coerceIn(myLocationPageIndex, (portalPageIndex - 1).coerceAtLeast(myLocationPageIndex))
                activePageKey = pageKeys.getOrElse(fallback) { PAGE_KEY_MY_LOCATION }
                pagerState.scrollToPage(fallback)
            }
        }
        lastSettledKey = activePageKey
        lastPageKeys = pageKeys
    }

    val currentPage = pagerState.currentPage.coerceIn(0, pageKeys.lastIndex)
    val isOnEffectsPage = currentPage == 0
    val isOnPortalPage = currentPage == portalPageIndex

    // Automatically reset any previewed weather effect whenever user swipes back to a real city screen
    LaunchedEffect(currentPage) {
        if (currentPage != 0 && uiState.debugStateOverride != null) {
            viewModel.setDebugWeatherOverride(null)
        }
    }

    // Determine atmospheric background state strictly per page
    val pageWeatherState: LocationWeatherState? = when {
        currentPage == myLocationPageIndex -> uiState.myLocationState
        currentPage in (myLocationPageIndex + 1) until portalPageIndex -> {
            val entity = uiState.savedLocations.getOrNull(currentPage - 2)
            entity?.let { uiState.savedWeatherMap[it.id] }
        }
        else -> null
    }
    val liveMyLocationAtmosphere: AtmosphericState? =
        (uiState.myLocationState as? LocationWeatherState.Success)?.data?.atmosphericState

    val effectsSelectedState: AtmosphericState = uiState.debugStateOverride
        ?: liveMyLocationAtmosphere
        ?: AtmosphericState.CLEAR_DAY

    val activeAtmosphere: AtmosphericState = if (isOnEffectsPage) {
        effectsSelectedState
    } else {
        (pageWeatherState as? LocationWeatherState.Success)?.data?.atmosphericState
            ?: AtmosphericState.CLEAR_NIGHT
    }

    val activeCityData = (pageWeatherState as? LocationWeatherState.Success)?.data
        ?: (uiState.myLocationState as? LocationWeatherState.Success)?.data

    // Compact, tappable header label for the active page
    val indicatorTitle = when {
        isOnEffectsPage -> stringResource(R.string.weather_effects_title)
        isOnPortalPage -> stringResource(R.string.add_location_cta)
        currentPage == myLocationPageIndex -> {
            (uiState.myLocationState as? LocationWeatherState.Success)?.data?.cityName
                ?: stringResource(R.string.my_location)
        }
        else -> uiState.savedLocations.getOrNull(currentPage - 2)?.name ?: "City"
    }

    val showNonBlockingSyncPill = !isOnEffectsPage &&
        !isOnPortalPage &&
        uiState.isOnline &&
        uiState.isSyncingTelemetry &&
        pageWeatherState is LocationWeatherState.Success

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headerHeight = 60.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavy),
    ) {
        // 60FPS procedural atmospheric background (strictly hidden on final navy portal)
        if (!isOnPortalPage) {
            AtmosphericBackground(
                state = activeAtmosphere,
                intensity = if (isOnEffectsPage) uiState.effectsIntensity else 1.0f,
            )
        }

        // Main Horizontal Carousel Pager keyed by stable logical page keys
        HorizontalPager(
            state = pagerState,
            key = { index -> pageKeys.getOrElse(index) { "page_$index" } },
            overscrollEffect = null,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .testTag("weather_horizontal_pager"),
        ) { page ->
            when {
                page == 0 -> {
                    WeatherEffectsPage(
                        selectedState = effectsSelectedState,
                        liveState = liveMyLocationAtmosphere,
                        intensity = uiState.effectsIntensity,
                        isOverridingLive = uiState.debugStateOverride != null,
                        onSelectState = { state -> viewModel.setDebugWeatherOverride(state) },
                        onResetToLive = { viewModel.setDebugWeatherOverride(null) },
                        onIntensityChange = viewModel::setEffectsIntensity,
                        contentTopPadding = statusBarTop + headerHeight,
                        contentBottomPadding = navBarBottom,
                    )
                }
                page == myLocationPageIndex -> {
                    WeatherDashboardPage(
                        weatherState = uiState.myLocationState,
                        units = units,
                        isMyLocationPage = true,
                        hasLocationPermission = uiState.hasLocationPermission,
                        onRequestLocationPermission = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                )
                            )
                        },
                        onOpenAqiDetails = viewModel::openAqiDetails,
                        onRetry = { viewModel.refreshAll() },
                        contentTopPadding = statusBarTop + headerHeight,
                        contentBottomPadding = navBarBottom,
                    )
                }
                page in (myLocationPageIndex + 1) until portalPageIndex -> {
                    val entity = uiState.savedLocations.getOrNull(page - 2)
                    val cityWeather = entity?.let { uiState.savedWeatherMap[it.id] }
                        ?: LocationWeatherState.Loading
                    WeatherDashboardPage(
                        weatherState = cityWeather,
                        units = units,
                        isMyLocationPage = false,
                        hasLocationPermission = true,
                        onRequestLocationPermission = {},
                        onOpenAqiDetails = viewModel::openAqiDetails,
                        onRetry = { viewModel.refreshAll() },
                        contentTopPadding = statusBarTop + headerHeight,
                        contentBottomPadding = navBarBottom,
                    )
                }
                else -> {
                    AddCityPortalPage(
                        onAddClick = { viewModel.openLocationManager() },
                    )
                }
            }
        }

        // Static Top Header Bar + non-blocking sync indicator
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarTop + 6.dp, start = 10.dp, end = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(0.8.dp, GlassCardBorder),
                ) {
                    IconButton(
                        onClick = { viewModel.openSettings() },
                        modifier = Modifier.testTag("top_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.open_settings),
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Compact tappable city/page indicator pill (replaces tiny multi-dot pager row)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.30f),
                    border = BorderStroke(0.8.dp, GlassCardBorder),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 8.dp)
                        .widthIn(max = 220.dp)
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.openLocationManager()
                        }
                        .testTag("top_city_indicator_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        when {
                            isOnEffectsPage -> Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = SkyAzure,
                                modifier = Modifier.size(15.dp),
                            )
                            currentPage == myLocationPageIndex -> Icon(
                                imageVector = Icons.Rounded.NearMe,
                                contentDescription = null,
                                tint = SkyAzure,
                                modifier = Modifier.size(14.dp),
                            )
                            isOnPortalPage -> Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = SkyAzure,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        if (isOnEffectsPage || currentPage == myLocationPageIndex || isOnPortalPage) {
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = indicatorTitle,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${currentPage + 1}/$totalPages",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.open_locations),
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(0.8.dp, GlassCardBorder),
                ) {
                    IconButton(
                        onClick = { viewModel.openLocationManager() },
                        modifier = Modifier.testTag("top_add_location_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.open_locations),
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Subtle non-blocking live telemetry sync pill over cached weather data
            AnimatedVisibility(
                visible = showNonBlockingSyncPill,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC0C172E),
                    border = BorderStroke(0.8.dp, SkyAzure.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("syncing_telemetry_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 1.8.dp,
                            color = SkyAzure,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Syncing live telemetry...",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        // Expanded AQI Breakdown Sheet (opaque dark modal)
        AnimatedVisibility(
            visible = uiState.expandedAqi != null,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            uiState.expandedAqi?.let { context ->
                AqiDetailSheet(
                    cityName = context.cityName,
                    report = context.report,
                    onClose = viewModel::closeAqiDetails,
                )
            }
        }

        // Location Manager Full-Screen Modal
        AnimatedVisibility(
            visible = uiState.isLocationManagerOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            LocationManagerScreen(
                myLocationState = uiState.myLocationState,
                savedLocations = uiState.savedLocations,
                savedWeatherMap = uiState.savedWeatherMap,
                searchQuery = uiState.searchQuery,
                isSearching = uiState.isSearching,
                searchResults = uiState.searchResults,
                searchError = uiState.searchError,
                units = units,
                addedMessage = uiState.lastAddedCityMessage,
                onDismissAddedMessage = viewModel::clearAddedMessage,
                onSearchQueryChange = viewModel::onSearchQueryChanged,
                onClearSearch = viewModel::clearSearch,
                onAddCity = { result ->
                    viewModel.addCity(result)
                },
                onDeleteCity = viewModel::deleteCity,
                onReorderCities = viewModel::reorderCities,
                onSelectPage = { targetPage ->
                    val clamped = targetPage.coerceIn(0, pageKeys.lastIndex)
                    activePageKey = pageKeys.getOrElse(clamped) { PAGE_KEY_MY_LOCATION }
                    scope.launch {
                        pagerState.animateScrollToPage(clamped)
                    }
                },
                onClose = viewModel::closeLocationManager,
            )
        }

        // Global Settings Sheet Modal (opaque scrim + live unit preview)
        AnimatedVisibility(
            visible = uiState.isSettingsOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            SettingsScreen(
                units = units,
                previewWeather = activeCityData,
                onSelectTemperature = viewModel::setTemperatureUnit,
                onSelectPressure = viewModel::setPressureUnit,
                onSelectWindSpeed = viewModel::setWindSpeedUnit,
                onClose = viewModel::closeSettings,
            )
        }

        // Offline Interruption Interceptor Overlay (highest z-layer)
        AnimatedVisibility(
            visible = !uiState.isOnline,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            OfflineOverlay(onRetry = viewModel::refreshAll)
        }
    }
}
