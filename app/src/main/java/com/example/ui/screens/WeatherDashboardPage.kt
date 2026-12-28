package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AqiReport
import com.example.data.model.DailyForecastItem
import com.example.data.model.MeteorologyCalculator
import com.example.data.model.UnitFormatter
import com.example.data.model.UnitPreferences
import com.example.data.model.WeatherDashboardData
import com.example.ui.LocationWeatherState
import com.example.ui.components.AqiCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.HourlyScrubberCard
import com.example.ui.components.SolarLunarArcCard
import com.example.ui.components.weatherIconForCode
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun WeatherDashboardPage(
    weatherState: LocationWeatherState,
    units: UnitPreferences,
    isMyLocationPage: Boolean,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onOpenAqiDetails: (cityName: String, report: AqiReport) -> Unit,
    onRetry: () -> Unit,
    contentTopPadding: Dp,
    contentBottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when {
            isMyLocationPage && !hasLocationPermission -> {
                LocationPermissionPrompt(
                    onGrantClick = onRequestLocationPermission,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = contentTopPadding, bottom = contentBottomPadding),
                )
            }
            weatherState is LocationWeatherState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(
                        color = SkyAzure,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.loading_weather),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
            weatherState is LocationWeatherState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    GlassCard(modifier = Modifier.widthIn(max = 400.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Unable to sync forecast",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = weatherState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkyAzure,
                                    contentColor = DeepNavy,
                                ),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Try Again", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            weatherState is LocationWeatherState.Success -> {
                DashboardContent(
                    data = weatherState.data,
                    units = units,
                    onOpenAqiDetails = onOpenAqiDetails,
                    contentTopPadding = contentTopPadding,
                    contentBottomPadding = contentBottomPadding,
                )
            }
        }
    }
}

@Composable
private fun LocationPermissionPrompt(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(modifier = Modifier.widthIn(max = 420.dp), contentPadding = 28.dp) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SkyAzure.copy(alpha = 0.16f),
                    modifier = Modifier.size(60.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = SkyAzure,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.location_permission_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.location_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onGrantClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyAzure,
                        contentColor = DeepNavy,
                    ),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.grant_location),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(
    data: WeatherDashboardData,
    units: UnitPreferences,
    onOpenAqiDetails: (cityName: String, report: AqiReport) -> Unit,
    contentTopPadding: Dp,
    contentBottomPadding: Dp,
) {
    val weekMin = data.daily.minOfOrNull { it.minTempCelsius } ?: data.lowTempCelsius
    val weekMax = data.daily.maxOfOrNull { it.maxTempCelsius } ?: data.highTempCelsius

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentTopPadding + 4.dp,
            bottom = contentBottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Tightened Hero Header + Feels like + Condition Pill + High/Low
        item(key = "hero") {
            HeroWeatherHeader(data = data, units = units)
        }

        // 2. Concise actionable 1-line local takeaway
        item(key = "takeaway") {
            LocalTakeawayBanner(
                text = data.localTakeaway,
                accentColor = if (data.aqi.score >= 101) data.aqi.tier.color else SkyAzure,
            )
        }

        // 3. Interactive 24-Hour Hourly Scrubber
        item(key = "hourly") {
            HourlyScrubberCard(items = data.hourly, units = units)
        }

        // 4. 7-Day Weekly Outlook with Today emphasis & scale caption
        item(key = "daily") {
            DailyForecastCard(
                items = data.daily,
                weekMin = weekMin,
                weekMax = weekMax,
                units = units,
            )
        }

        // 5. Dynamic Astronomical Solar / Lunar Arc Widget
        item(key = "solar_lunar") {
            SolarLunarArcCard(cycle = data.solarLunar)
        }

        // 6. Prominent Expandable Air Quality Index Card (0–500 US EPA Scale)
        item(key = "aqi") {
            AqiCard(
                aqi = data.aqi,
                onExpand = { onOpenAqiDetails(data.cityName, data.aqi) },
            )
        }

        // 7. Advanced Meteorological Grid (2-Column Glassmorphic Cards)
        item(key = "grid_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HumidityMetricCard(
                    humidityPercent = data.humidityPercent,
                    dewPointCelsius = data.dewPointCelsius,
                    units = units,
                    modifier = Modifier.weight(1f),
                )
                WindMetricCard(
                    windSpeedKmh = data.windSpeedKmh,
                    windGustsKmh = data.windGustsKmh,
                    directionDegrees = data.windDirectionDegrees,
                    units = units,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item(key = "grid_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UvMetricCard(
                    uvIndex = data.uvIndex,
                    modifier = Modifier.weight(1f),
                )
                PressureMetricCard(
                    pressureHpa = data.pressureHpa,
                    trend = data.pressureTrend,
                    units = units,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroWeatherHeader(
    data: WeatherDashboardData,
    units: UnitPreferences,
) {
    val (condIcon, condTint) = weatherIconForCode(data.weatherCode, data.isDay)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (data.isMyLocation) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 2.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = SkyAzure,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "CURRENT GPS LOCATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }

        Text(
            text = data.cityName,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        if (data.regionLabel.isNotBlank()) {
            Text(
                text = data.regionLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = TextTertiary,
                textAlign = TextAlign.Center,
            )
        }

        Text(
            text = UnitFormatter.formatTemperature(data.currentTempCelsius, units.temperature),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 76.sp, lineHeight = 80.sp),
            color = TextPrimary,
        )

        // Condition pill + Feels like + High/Low tightly grouped for clean rhythm
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.24f),
            border = BorderStroke(0.8.dp, GlassCardBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = condIcon,
                    contentDescription = null,
                    tint = condTint,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = data.conditionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Feels ${UnitFormatter.formatTemperature(data.feelsLikeCelsius, units.temperature)}   ·   " +
                "H:${UnitFormatter.formatTemperature(data.highTempCelsius, units.temperature)}   " +
                "L:${UnitFormatter.formatTemperature(data.lowTempCelsius, units.temperature)}",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
        )
    }
}

@Composable
private fun LocalTakeawayBanner(
    text: String,
    accentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0x990A1128),
        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
            )
        }
    }
}

@Composable
private fun DailyForecastCard(
    items: List<DailyForecastItem>,
    weekMin: Double,
    weekMax: Double,
    units: UnitPreferences,
) {
    val span = (weekMax - weekMin).coerceAtLeast(1.0)

    GlassCard(contentPadding = 16.dp) {
        GlassSectionHeader(
            icon = Icons.Outlined.CalendarMonth,
            title = stringResource(R.string.weekly_forecast_title),
            trailing = {
                Text(
                    text = "7-day scale",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            },
        )
        Spacer(modifier = Modifier.height(8.dp))

        items.forEachIndexed { index, item ->
            val isToday = index == 0 || item.dayLabel == "Today"
            val (icon, tint) = weatherIconForCode(item.weatherCode, isDay = true)
            val precipLabel = MeteorologyCalculator.formatPrecipitationLabel(item.precipitationProbability)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isToday) Color.White.copy(alpha = 0.08f) else Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isToday) 8.dp else 4.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.dayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) Color.White else TextSecondary,
                        modifier = Modifier.width(56.dp),
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = MeteorologyCalculator.wmoConditionLabel(item.weatherCode),
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = precipLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (item.precipitationProbability >= 60) FontWeight.SemiBold else FontWeight.Normal,
                        color = SkyAzure,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(38.dp),
                    )
                    Text(
                        text = UnitFormatter.formatTemperature(item.minTempCelsius, units.temperature),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextTertiary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(38.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    val startFrac = ((item.minTempCelsius - weekMin) / span).toFloat().coerceIn(0f, 1f)
                    val endFrac = ((item.maxTempCelsius - weekMin) / span).toFloat().coerceIn(startFrac + 0.08f, 1f)
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp),
                    ) {
                        val corner = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.16f),
                            cornerRadius = corner,
                        )
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                0f to SkyAzure,
                                0.55f to Color(0xFF93C5FD),
                                1f to SolarAmber,
                            ),
                            topLeft = Offset(size.width * startFrac, 0f),
                            size = Size((size.width * (endFrac - startFrac)).coerceAtLeast(8f), size.height),
                            cornerRadius = corner,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = UnitFormatter.formatTemperature(item.maxTempCelsius, units.temperature),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium,
                        color = TextPrimary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(38.dp),
                    )
                }
            }
            if (index < items.lastIndex && !isToday) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.09f))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Range bars are relative to this 7-day min/max spread.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
    }
}

@Composable
private fun HumidityMetricCard(
    humidityPercent: Int,
    dewPointCelsius: Double,
    units: UnitPreferences,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        GlassSectionHeader(
            icon = Icons.Outlined.WaterDrop,
            title = stringResource(R.string.humidity_label),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "$humidityPercent%",
            style = MaterialTheme.typography.displayMedium,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((humidityPercent / 100f).coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(SkyAzure, Color(0xFF67E8F9)))),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(
                R.string.dew_point_format,
                UnitFormatter.formatTemperature(dewPointCelsius, units.temperature, includeUnit = true),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun WindMetricCard(
    windSpeedKmh: Double,
    windGustsKmh: Double?,
    directionDegrees: Int,
    units: UnitPreferences,
    modifier: Modifier = Modifier,
) {
    val cardinal = UnitFormatter.cardinalDirection(directionDegrees)
    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        GlassSectionHeader(
            icon = Icons.Outlined.Air,
            title = stringResource(R.string.wind_label),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = UnitFormatter.formatWindNumber(windSpeedKmh, units.windSpeed),
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary,
                )
                Text(
                    text = units.windSpeed.symbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Navigation,
                    contentDescription = "Wind direction $cardinal",
                    tint = SkyAzure,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(directionDegrees.toFloat()),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = windGustsKmh?.let {
                "$cardinal · Gusts ${UnitFormatter.formatWindSpeed(it, units.windSpeed)}"
            } ?: "$cardinal · $directionDegrees° bearing",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun UvMetricCard(
    uvIndex: Double,
    modifier: Modifier = Modifier,
) {
    val (advice, color) = MeteorologyCalculator.uvAdvice(uvIndex)
    val category = MeteorologyCalculator.uvCategory(uvIndex)
    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        GlassSectionHeader(
            icon = Icons.Outlined.WbSunny,
            title = stringResource(R.string.uv_label),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = String.format("%.0f", uvIndex),
                style = MaterialTheme.typography.displayMedium,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = category,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = advice,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun PressureMetricCard(
    pressureHpa: Double,
    trend: String,
    units: UnitPreferences,
    modifier: Modifier = Modifier,
) {
    val norm = ((pressureHpa - 970.0) / 80.0).toFloat().coerceIn(0f, 1f)
    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        GlassSectionHeader(
            icon = Icons.Outlined.Speed,
            title = stringResource(R.string.pressure_label),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text(
                    text = UnitFormatter.formatPressureNumber(pressureHpa, units.pressure),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Light,
                    color = TextPrimary,
                )
                Text(
                    text = units.pressure.symbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
            Canvas(modifier = Modifier.size(50.dp)) {
                val stroke = 5.dp.toPx()
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val tl = Offset(stroke / 2f, stroke / 2f)
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = SkyAzure,
                    startAngle = 140f,
                    sweepAngle = 260f * norm,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Barometric trend: $trend",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}
