package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.SavedLocationEntity
import com.example.data.model.GeocodingResult
import com.example.data.model.UnitFormatter
import com.example.data.model.UnitPreferences
import com.example.ui.LocationWeatherState
import com.example.ui.components.weatherIconForCode
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassCardFillElevated
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LocationManagerScreen(
    myLocationState: LocationWeatherState,
    savedLocations: List<SavedLocationEntity>,
    savedWeatherMap: Map<Long, LocationWeatherState>,
    searchQuery: String,
    isSearching: Boolean,
    searchResults: List<GeocodingResult>,
    searchError: String?,
    units: UnitPreferences,
    addedMessage: String? = null,
    onDismissAddedMessage: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onAddCity: (GeocodingResult) -> Unit,
    onDeleteCity: (Long) -> Unit,
    onReorderCities: (List<SavedLocationEntity>) -> Unit,
    onSelectPage: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val haptic = LocalHapticFeedback.current

    // Auto-clear brief confirmation pill after adding a city
    LaunchedEffect(addedMessage) {
        if (addedMessage != null) {
            delay(2200L)
            onDismissAddedMessage()
        }
    }

    // Local reorderable state synced with Room list during active drag
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var workingList by remember(savedLocations) { mutableStateOf(savedLocations) }
    val itemHeightPx = with(LocalDensity.current) { 92.dp.toPx() }
    var currentIndex by remember { mutableIntStateOf(-1) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepNavy)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .testTag("location_manager_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("location_manager_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = TextPrimary,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.location_manager_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Drag handles to reorder · Swipe left to delete",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }

            // Global Autocomplete Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_cities_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextTertiary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                    )
                },
                trailingIcon = {
                    when {
                        isSearching -> {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = SkyAzure,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        searchQuery.isNotEmpty() -> {
                            IconButton(onClick = onClearSearch) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.clear_search),
                                    tint = TextSecondary,
                                )
                            }
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = SkyAzure,
                    unfocusedBorderColor = GlassCardBorder,
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                    cursorColor = SkyAzure,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("location_search_input"),
            )

            // Brief confirmation banner when a city is added
            AnimatedVisibility(
                visible = addedMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF14382E),
                    border = BorderStroke(0.8.dp, Color(0xFF34D399).copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = addedMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                    }
                }
            }

            if (searchQuery.trim().length >= 2) {
                // Live Geocoding Autocomplete Suggestions with disambiguation & ranking metadata
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (searchError != null) {
                        item {
                            Text(
                                text = searchError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFCA5A5),
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else if (!isSearching && searchResults.isEmpty()) {
                        item {
                            Text(
                                text = "No matching locations found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        items(searchResults, key = { it.id }) { result ->
                            SearchResultCard(
                                result = result,
                                onAdd = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddCity(result)
                                },
                            )
                        }
                    }
                }
            } else {
                // Two-Tier Chronological List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Section 1: My Location (Locked at absolute top)
                    item(key = "header_my_location") {
                        Text(
                            text = stringResource(R.string.my_location).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextTertiary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    item(key = "row_my_location") {
                        LocationSummaryCard(
                            title = if (myLocationState is LocationWeatherState.Success) {
                                myLocationState.data.cityName
                            } else {
                                stringResource(R.string.my_location)
                            },
                            subtitle = if (myLocationState is LocationWeatherState.Success) {
                                "Current GPS location · ${myLocationState.data.conditionLabel}"
                            } else {
                                "Real-time GPS tracking"
                            },
                            weatherState = myLocationState,
                            units = units,
                            isMyLocation = true,
                            onClick = {
                                onSelectPage(1)
                                onClose()
                            },
                        )
                    }

                    // Section 2: Added Locations (Drag-and-drop reorderable + Swipe-to-delete + Delete icon)
                    item(key = "header_added_locations") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.added_locations).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextTertiary,
                            )
                            if (workingList.isNotEmpty()) {
                                Text(
                                    text = "${workingList.size} saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary,
                                )
                            }
                        }
                    }

                    if (workingList.isEmpty()) {
                        item(key = "empty_saved") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(R.string.no_saved_cities),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextTertiary,
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = workingList,
                            key = { _, item -> item.id },
                        ) { index, entity ->
                            val isDragging = draggingId == entity.id
                            val elevation by animateDpAsState(
                                targetValue = if (isDragging) 12.dp else 0.dp,
                                label = "drag_elevation",
                            )
                            val wState = savedWeatherMap[entity.id] ?: LocationWeatherState.Loading

                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDeleteCity(entity.id)
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )

                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                enableDismissFromEndToStart = !isDragging,
                                backgroundContent = {
                                    val isSwiping = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                if (isSwiping) Color(0xFFB91C1C) else Color(0xFF7F1D1D),
                                            )
                                            .padding(horizontal = 22.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "Delete",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(R.string.remove_city),
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragging) dragOffsetY else 0f
                                        scaleX = if (isDragging) 1.02f else 1f
                                        scaleY = if (isDragging) 1.02f else 1f
                                    },
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isDragging) Color(0xFF1A2950) else Color(0xFF101D38),
                                    border = BorderStroke(
                                        if (isDragging) 1.2.dp else 0.8.dp,
                                        if (isDragging) SkyAzure else GlassCardBorder,
                                    ),
                                    shadowElevation = elevation,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectPage(index + 2)
                                            onClose()
                                        }
                                        .testTag("saved_city_row_${entity.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 6.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        // Drag-and-drop reorder handle (48dp touch target)
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .pointerInput(entity.id, workingList.size) {
                                                    detectVerticalDragGestures(
                                                        onDragStart = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            draggingId = entity.id
                                                            currentIndex = workingList.indexOfFirst { it.id == entity.id }
                                                            dragOffsetY = 0f
                                                        },
                                                        onVerticalDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffsetY += dragAmount
                                                            val moveDelta = (dragOffsetY / itemHeightPx).toInt()
                                                            if (moveDelta != 0 && currentIndex >= 0) {
                                                                val targetIdx = (currentIndex + moveDelta)
                                                                    .coerceIn(0, workingList.lastIndex)
                                                                if (targetIdx != currentIndex) {
                                                                    val mutable = workingList.toMutableList()
                                                                    val moved = mutable.removeAt(currentIndex)
                                                                    mutable.add(targetIdx, moved)
                                                                    workingList = mutable
                                                                    dragOffsetY -= (targetIdx - currentIndex) * itemHeightPx
                                                                    currentIndex = targetIdx
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            val finalList = workingList
                                                            draggingId = null
                                                            dragOffsetY = 0f
                                                            currentIndex = -1
                                                            onReorderCities(finalList)
                                                        },
                                                        onDragCancel = {
                                                            draggingId = null
                                                            dragOffsetY = 0f
                                                            currentIndex = -1
                                                            workingList = savedLocations
                                                        },
                                                    )
                                                }
                                                .testTag("drag_handle_${entity.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DragHandle,
                                                contentDescription = stringResource(R.string.drag_to_reorder),
                                                tint = if (isDragging) SkyAzure else TextTertiary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entity.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (wState is LocationWeatherState.Success) {
                                                    wState.data.conditionLabel
                                                } else {
                                                    entity.regionLabel
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        if (wState is LocationWeatherState.Success) {
                                            val (icon, tint) = weatherIconForCode(
                                                wState.data.weatherCode,
                                                wState.data.isDay,
                                            )
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = UnitFormatter.formatTemperature(
                                                    wState.data.currentTempCelsius,
                                                    units.temperature,
                                                ),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = TextPrimary,
                                            )
                                        } else {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = SkyAzure,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onDeleteCity(entity.id)
                                            },
                                            modifier = Modifier.testTag("delete_city_${entity.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.remove_city),
                                                tint = TextSecondary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchResultCard(
    result: GeocodingResult,
    onAdd: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCardFillElevated,
        border = BorderStroke(
            if (result.isCapital) 1.dp else 0.8.dp,
            if (result.isCapital) SolarAmber.copy(alpha = 0.55f) else GlassCardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAdd)
            .testTag("search_result_${result.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = result.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (result.isCapital) {
                        MetaPill(
                            text = "Capital",
                            container = SolarAmber.copy(alpha = 0.22f),
                            content = SolarAmber,
                        )
                    } else if (result.formattedPopulation != null) {
                        MetaPill(
                            text = "Pop ${result.formattedPopulation}",
                            container = SkyAzure.copy(alpha = 0.16f),
                            content = SkyAzure,
                        )
                    }
                }

                if (result.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = result.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (result.isCapital && result.formattedPopulation != null) {
                        MetaPill(
                            text = "Pop ${result.formattedPopulation}",
                            container = Color.White.copy(alpha = 0.08f),
                            content = TextSecondary,
                        )
                    }
                    result.timezone?.takeIf { it.isNotBlank() }?.let { tz ->
                        MetaPill(
                            text = tz,
                            container = Color.White.copy(alpha = 0.08f),
                            content = TextSecondary,
                        )
                    }
                    MetaPill(
                        text = String.format("%.2f°, %.2f°", result.latitude, result.longitude),
                        container = Color.White.copy(alpha = 0.06f),
                        content = TextTertiary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.add_location_cta),
                tint = SkyAzure,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun MetaPill(
    text: String,
    container: Color,
    content: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = container,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun LocationSummaryCard(
    title: String,
    subtitle: String,
    weatherState: LocationWeatherState,
    units: UnitPreferences,
    isMyLocation: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF15254D),
        border = BorderStroke(1.dp, SkyAzure.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("my_location_manager_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isMyLocation) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = SkyAzure,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isMyLocation) {
                        MetaPill(
                            text = "GPS",
                            container = SkyAzure.copy(alpha = 0.22f),
                            content = SkyAzure,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (weatherState is LocationWeatherState.Success) {
                val (icon, tint) = weatherIconForCode(
                    weatherState.data.weatherCode,
                    weatherState.data.isDay,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = UnitFormatter.formatTemperature(
                        weatherState.data.currentTempCelsius,
                        units.temperature,
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
            }
        }
    }
}
