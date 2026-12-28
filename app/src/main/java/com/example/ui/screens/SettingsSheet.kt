package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PressureUnit
import com.example.data.model.TemperatureUnit
import com.example.data.model.UnitFormatter
import com.example.data.model.UnitPreferences
import com.example.data.model.WeatherDashboardData
import com.example.data.model.WindSpeedUnit
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

private val SettingsScrimColor = Color(0xF8050A17)
private val SettingsCardSurface = Color(0xFF0F1930)
private val SettingsCardBorder = Color(0x33FFFFFF)

@Composable
fun SettingsScreen(
    units: UnitPreferences,
    previewWeather: WeatherDashboardData? = null,
    onSelectTemperature: (TemperatureUnit) -> Unit,
    onSelectPressure: (PressureUnit) -> Unit,
    onSelectWindSpeed: (WindSpeedUnit) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsScrimColor)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("settings_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Applies instantly across all cities",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("settings_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.done_label),
                        tint = TextPrimary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LiveUnitPreviewCard(
                    units = units,
                    previewWeather = previewWeather,
                )

                UnitSelectionSection(
                    icon = Icons.Outlined.Thermostat,
                    title = stringResource(R.string.temperature_unit_label),
                    options = TemperatureUnit.entries.map { it to it.label },
                    selected = units.temperature,
                    onSelect = { unit ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTemperature(unit)
                    },
                    tagPrefix = "unit_temp",
                )

                UnitSelectionSection(
                    icon = Icons.Outlined.Speed,
                    title = stringResource(R.string.pressure_unit_label),
                    options = PressureUnit.entries.map { it to it.label },
                    selected = units.pressure,
                    onSelect = { unit ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPressure(unit)
                    },
                    tagPrefix = "unit_pressure",
                )

                UnitSelectionSection(
                    icon = Icons.Outlined.Air,
                    title = stringResource(R.string.wind_unit_label),
                    options = WindSpeedUnit.entries.map { it to it.label },
                    selected = units.windSpeed,
                    onSelect = { unit ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectWindSpeed(unit)
                    },
                    tagPrefix = "unit_wind",
                )

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyAzure,
                        contentColor = DeepNavy,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("settings_done_button"),
                ) {
                    Text(
                        text = stringResource(R.string.done_label),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = DeepNavy,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun LiveUnitPreviewCard(
    units: UnitPreferences,
    previewWeather: WeatherDashboardData?,
) {
    val tempSample = previewWeather?.currentTempCelsius ?: 22.0
    val windSample = previewWeather?.windSpeedKmh ?: 18.0
    val pressureSample = previewWeather?.pressureHpa ?: 1013.25
    val sourceLabel = previewWeather?.cityName ?: "Standard atmosphere reference"

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF132241),
        border = BorderStroke(1.dp, SkyAzure.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_live_preview_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = SkyAzure,
                )
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                PreviewMetric(
                    label = "Temperature",
                    value = UnitFormatter.formatTemperature(tempSample, units.temperature, includeUnit = true),
                    modifier = Modifier.weight(1f),
                )
                PreviewMetric(
                    label = "Wind",
                    value = UnitFormatter.formatWindSpeed(windSample, units.windSpeed),
                    modifier = Modifier.weight(1f),
                )
                PreviewMetric(
                    label = "Pressure",
                    value = UnitFormatter.formatPressure(pressureSample, units.pressure),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PreviewMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun <T> UnitSelectionSection(
    icon: ImageVector,
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SettingsCardSurface,
        border = BorderStroke(0.9.dp, SettingsCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SkyAzure,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                )
            }

            options.forEachIndexed { index, (value, label) ->
                val isSelected = value == selected
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) SkyAzure.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.03f),
                    border = if (isSelected) BorderStroke(1.dp, SkyAzure.copy(alpha = 0.85f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable { onSelect(value) }
                        .testTag("${tagPrefix}_$index"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSelected) Color.White else TextSecondary,
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = SkyAzure,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                if (index < options.lastIndex) {
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}
