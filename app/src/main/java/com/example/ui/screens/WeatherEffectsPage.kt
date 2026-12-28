package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AtmosphericState
import com.example.ui.components.GlassCard
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.LunarSilver
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun WeatherEffectsPage(
    selectedState: AtmosphericState,
    liveState: AtmosphericState?,
    intensity: Float,
    isOverridingLive: Boolean,
    onSelectState: (AtmosphericState) -> Unit,
    onResetToLive: () -> Unit,
    onIntensityChange: (Float) -> Unit,
    contentTopPadding: Dp,
    contentBottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentTopPadding + 8.dp,
                bottom = contentBottomPadding + 14.dp,
            )
            .testTag("weather_effects_page"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.weather_effects_title),
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.weather_effects_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )

        // Open sky canvas window to admire live atmospheric motion
        Spacer(modifier = Modifier.weight(1f))

        // Active state + Reset to Live chip row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC070D1D),
                border = BorderStroke(0.8.dp, GlassCardBorder),
            ) {
                val (activeIcon, activeTint) = iconForAtmosphericState(selectedState)
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = activeIcon,
                        contentDescription = null,
                        tint = activeTint,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${selectedState.displayName} · ${if (selectedState.isNight) "Night" else "Day"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                }
            }

            if (liveState != null) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onResetToLive()
                    },
                    shape = RoundedCornerShape(50),
                    color = if (isOverridingLive) SkyAzure.copy(alpha = 0.24f) else Color(0xB3070D1D),
                    border = BorderStroke(
                        0.9.dp,
                        if (isOverridingLive) SkyAzure else GlassCardBorder,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_to_live_weather_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reset to Live Weather",
                            tint = if (isOverridingLive) Color.White else SkyAzure,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOverridingLive) "Reset to Live" else "Live Sky",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        // Control Drawer: Day / Night toggle, Intensity slider, and 12-effect selector grid
        GlassCard(
            cornerRadius = 26.dp,
            containerColor = Color(0xC2070D1E),
            contentPadding = 12.dp,
        ) {
            // Quick Day / Night + Intensity row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Day / Night segmented pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    QuickModeChip(
                        label = "Day",
                        selected = !selectedState.isNight,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectState(selectedState.pairedForNight(night = false))
                        },
                    )
                    QuickModeChip(
                        label = "Night",
                        selected = selectedState.isNight,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectState(selectedState.pairedForNight(night = true))
                        },
                    )
                }

                // Intensity slider
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Intensity",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = "${(intensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }
                    Slider(
                        value = intensity,
                        onValueChange = onIntensityChange,
                        valueRange = 0.4f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = SkyAzure,
                            activeTrackColor = SkyAzure,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("weather_effects_intensity_slider"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 350.dp),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = AtmosphericState.entries,
                    key = { it.name },
                ) { state ->
                    WeatherEffectTile(
                        state = state,
                        selected = state == selectedState,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectState(state)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) SkyAzure.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(0.9.dp, if (selected) SkyAzure else Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else TextSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun WeatherEffectTile(
    state: AtmosphericState,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            SkyAzure.copy(alpha = 0.30f)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(220),
        label = "effect_tile_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) SkyAzure else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(220),
        label = "effect_tile_border",
    )
    val (icon, tint) = iconForAtmosphericState(state)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.2.dp else 0.8.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("weather_effect_tile_${state.name}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else tint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) Color.White else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (state.isNight) "Night" else "Day",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White.copy(alpha = 0.86f) else TextTertiary,
                )
            }
        }
    }
}

private fun iconForAtmosphericState(state: AtmosphericState): Pair<ImageVector, Color> = when (state) {
    AtmosphericState.CLEAR_DAY -> Icons.Outlined.WbSunny to SolarAmber
    AtmosphericState.PARTLY_CLOUDY_DAY -> Icons.Outlined.WbCloudy to Color(0xFFFDE68A)
    AtmosphericState.OVERCAST_DAY -> Icons.Outlined.Cloud to Color(0xFFCBD5E1)
    AtmosphericState.LIGHT_RAIN_DAY -> Icons.Outlined.WaterDrop to Color(0xFF7DD3FC)
    AtmosphericState.HEAVY_RAIN_DAY -> Icons.Outlined.WaterDrop to Color(0xFF38BDF8)
    AtmosphericState.THUNDERSTORM -> Icons.Outlined.Thunderstorm to Color(0xFFC4B5FD)
    AtmosphericState.FOG_MIST -> Icons.Outlined.Air to Color(0xFF94A3B8)
    AtmosphericState.BLIZZARD_SNOW -> Icons.Rounded.AcUnit to Color(0xFFE0F2FE)
    AtmosphericState.CLEAR_NIGHT -> Icons.Outlined.NightsStay to LunarSilver
    AtmosphericState.CLOUDY_NIGHT -> Icons.Outlined.Cloud to Color(0xFF94A3B8)
    AtmosphericState.RAIN_NIGHT -> Icons.Outlined.WaterDrop to Color(0xFF93C5FD)
    AtmosphericState.SNOW_NIGHT -> Icons.Rounded.AcUnit to Color(0xFFDBEAFE)
}
