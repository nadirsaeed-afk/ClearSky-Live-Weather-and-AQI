package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HourlyForecastItem
import com.example.data.model.MeteorologyCalculator
import com.example.data.model.UnitFormatter
import com.example.data.model.UnitPreferences
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.roundToInt

/**
 * Interactive 24-hour forecast strip with tap-to-inspect tiles and a draggable scrubber slider
 * revealing feels-like, dew point, precipitation probability, wind speed/gusts, and direction.
 */
@Composable
fun HourlyScrubberCard(
    items: List<HourlyForecastItem>,
    units: UnitPreferences,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    var selectedIndex by remember(items.size) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val selectedItem = items[safeIndex]

    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        GlassSectionHeader(
            icon = Icons.Outlined.Schedule,
            title = stringResource(R.string.hourly_forecast_title),
            trailing = {
                Text(
                    text = "Tap or scrub · ${selectedItem.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyAzure,
                )
            },
        )
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("hourly_forecast_strip"),
        ) {
            itemsIndexed(items) { index, item ->
                val isSelected = index == safeIndex
                val (icon, tint) = weatherIconForCode(item.weatherCode, item.isDay)
                val precipText = MeteorologyCalculator.formatPrecipitationLabel(item.precipitationProbability)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) SkyAzure.copy(alpha = 0.22f) else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, SkyAzure.copy(alpha = 0.85f)) else null,
                    modifier = Modifier
                        .widthIn(min = 52.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (selectedIndex != index) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIndex = index
                            }
                        }
                        .testTag("hourly_item_$index"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected || item.label == "Now") FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected || item.label == "Now") TextPrimary else TextTertiary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Icon(
                            imageVector = icon,
                            contentDescription = MeteorologyCalculator.wmoConditionLabel(item.weatherCode),
                            tint = tint,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = precipText.ifEmpty { " " },
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyAzure,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = UnitFormatter.formatTemperature(item.tempCelsius, units.temperature),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        if (items.size > 1) {
            Spacer(modifier = Modifier.height(4.dp))
            Slider(
                value = safeIndex.toFloat(),
                onValueChange = { raw ->
                    val next = raw.roundToInt().coerceIn(0, items.lastIndex)
                    if (next != selectedIndex) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIndex = next
                    }
                },
                valueRange = 0f..items.lastIndex.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = SkyAzure,
                    activeTrackColor = SkyAzure,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
                modifier = Modifier
                    .height(28.dp)
                    .testTag("hourly_scrubber_slider"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Expanded inspector readout for selected hour
        val gustsText = selectedItem.windGustsKmh?.let { g ->
            " (gusts ${UnitFormatter.formatWindSpeed(g, units.windSpeed)})"
        }.orEmpty()
        val dewText = selectedItem.dewPointCelsius?.let { dp ->
            " · Dew ${UnitFormatter.formatTemperature(dp, units.temperature, includeUnit = true)}"
        }.orEmpty()
        val cardinal = UnitFormatter.cardinalDirection(selectedItem.windDirectionDegrees)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${selectedItem.label} · ${MeteorologyCalculator.wmoConditionLabel(selectedItem.weatherCode)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "${selectedItem.precipitationProbability}% precip",
                    style = MaterialTheme.typography.labelMedium,
                    color = SkyAzure,
                )
            }
            InspectorLine(
                icon = Icons.Outlined.Thermostat,
                text = "Feels ${UnitFormatter.formatTemperature(selectedItem.feelsLikeCelsius, units.temperature, includeUnit = true)}$dewText",
            )
            InspectorLine(
                icon = Icons.Outlined.Air,
                text = "Wind ${UnitFormatter.formatWindSpeed(selectedItem.windSpeedKmh, units.windSpeed)} $cardinal$gustsText",
            )
        }
    }
}

@Composable
private fun InspectorLine(
    icon: ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}
