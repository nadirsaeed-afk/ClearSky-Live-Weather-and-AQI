package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiHazardous
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.AqiVeryUnhealthy
import com.example.ui.theme.UvExtreme
import com.example.ui.theme.UvHigh
import com.example.ui.theme.UvLow
import com.example.ui.theme.UvModerate
import com.example.ui.theme.UvVeryHigh
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared precipitation probability threshold used identically across 24-hour and 7-day forecasts.
 * Legitimate 0–100% values (including 100%) are always preserved without clamping down.
 */
const val PRECIPITATION_DISPLAY_THRESHOLD: Int = 10

/**
 * All 12 procedural atmospheric visual states (8 daytime + 4 nighttime).
 */
enum class AtmosphericState(val displayName: String, val isNight: Boolean) {
    CLEAR_DAY("Clear Sky", false),
    PARTLY_CLOUDY_DAY("Partly Cloudy", false),
    OVERCAST_DAY("Overcast", false),
    LIGHT_RAIN_DAY("Light Rain", false),
    HEAVY_RAIN_DAY("Heavy Rain", false),
    THUNDERSTORM("Thunderstorm", false),
    FOG_MIST("Fog / Mist", false),
    BLIZZARD_SNOW("Blizzard / Snow", false),
    CLEAR_NIGHT("Clear Night", true),
    CLOUDY_NIGHT("Night Clouds", true),
    RAIN_NIGHT("Night Rain", true),
    SNOW_NIGHT("Night Snow", true);

    /** Returns the closest matching day or night counterpart for the quick Day/Night toggle. */
    fun pairedForNight(night: Boolean): AtmosphericState {
        if (this.isNight == night) return this
        return if (night) {
            when (this) {
                CLEAR_DAY -> CLEAR_NIGHT
                PARTLY_CLOUDY_DAY, OVERCAST_DAY -> CLOUDY_NIGHT
                LIGHT_RAIN_DAY, HEAVY_RAIN_DAY -> RAIN_NIGHT
                BLIZZARD_SNOW -> SNOW_NIGHT
                THUNDERSTORM, FOG_MIST -> this
                else -> CLEAR_NIGHT
            }
        } else {
            when (this) {
                CLEAR_NIGHT -> CLEAR_DAY
                CLOUDY_NIGHT -> PARTLY_CLOUDY_DAY
                RAIN_NIGHT -> HEAVY_RAIN_DAY
                SNOW_NIGHT -> BLIZZARD_SNOW
                THUNDERSTORM, FOG_MIST -> this
                else -> CLEAR_DAY
            }
        }
    }
}

enum class AqiTier(
    val label: String,
    val emoji: String,
    val color: Color,
    val guidance: String,
) {
    GOOD(
        label = "Good",
        emoji = "🟢",
        color = AqiGood,
        guidance = "Air quality is satisfactory. Air pollution poses little or no risk.",
    ),
    MODERATE(
        label = "Moderate",
        emoji = "🟡",
        color = AqiModerate,
        guidance = "Air quality is acceptable. There may be a risk for a very small number of individuals who are unusually sensitive to air pollution.",
    ),
    SENSITIVE(
        label = "Unhealthy for Sensitive Groups",
        emoji = "🟠",
        color = AqiSensitive,
        guidance = "Members of sensitive groups (asthmatics, children, elderly) may experience health effects. The general public is less likely to be affected.",
    ),
    UNHEALTHY(
        label = "Unhealthy",
        emoji = "🔴",
        color = AqiUnhealthy,
        guidance = "Everyone may begin to experience health effects. Sensitive groups may experience more serious health effects.",
    ),
    VERY_UNHEALTHY(
        label = "Very Unhealthy",
        emoji = "🟣",
        color = AqiVeryUnhealthy,
        guidance = "Health alert. Everyone may experience more serious health effects.",
    ),
    HAZARDOUS(
        label = "Hazardous",
        emoji = "🟤",
        color = AqiHazardous,
        guidance = "Health warning of emergency conditions. The entire population is highly likely to be affected.",
    ),
}

data class AqiTrendPoint(
    val hourLabel: String,
    val score: Int,
)

data class AqiReport(
    val score: Int,
    val pm25: Double,
    val pm10: Double,
    val tier: AqiTier,
    val ozone: Double? = null,
    val nitrogenDioxide: Double? = null,
    val sulphurDioxide: Double? = null,
    val carbonMonoxide: Double? = null,
    val trendLabel: String = "Steady",
    val trendPoints: List<AqiTrendPoint> = emptyList(),
)

data class HourlyForecastItem(
    val label: String, // e.g., "Now", "14:00"
    val tempCelsius: Double,
    val feelsLikeCelsius: Double = tempCelsius,
    val dewPointCelsius: Double? = null,
    val weatherCode: Int,
    val precipitationProbability: Int,
    val windSpeedKmh: Double = 0.0,
    val windGustsKmh: Double? = null,
    val windDirectionDegrees: Int = 0,
    val isDay: Boolean,
)

data class DailyForecastItem(
    val dayLabel: String, // e.g., "Today", "Mon"
    val weatherCode: Int,
    val precipitationProbability: Int,
    val minTempCelsius: Double,
    val maxTempCelsius: Double,
)

data class SolarLunarCycle(
    val isDaytime: Boolean,
    val progress: Float, // 0f..1f along the current day or night arc
    val sunriseLabel: String,
    val sunsetLabel: String,
    val localTimeLabel: String,
)

data class WeatherDashboardData(
    val locationKey: String,
    val cityName: String,
    val regionLabel: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val isMyLocation: Boolean,
    val currentTempCelsius: Double,
    val feelsLikeCelsius: Double,
    val highTempCelsius: Double,
    val lowTempCelsius: Double,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean,
    val atmosphericState: AtmosphericState,
    val humidityPercent: Int,
    val dewPointCelsius: Double,
    val windSpeedKmh: Double,
    val windGustsKmh: Double? = null,
    val windDirectionDegrees: Int,
    val uvIndex: Double,
    val pressureHpa: Double,
    val pressureTrend: String, // "Rising", "Steady", "Falling"
    val localTakeaway: String,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
    val solarLunar: SolarLunarCycle,
    val aqi: AqiReport,
    val lastUpdatedEpochMs: Long,
)

data class GeocodingResult(
    val id: Long,
    val name: String,
    val admin1: String?,
    val admin2: String?,
    val country: String?,
    val countryCode: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String?,
    val population: Long? = null,
    val featureCode: String? = null,
) {
    val isCapital: Boolean
        get() = featureCode.equals("PPLC", ignoreCase = true)

    val isMajorAdminSeat: Boolean
        get() = featureCode.equals("PPLA", ignoreCase = true) ||
            featureCode.equals("PPLA2", ignoreCase = true)

    val subtitle: String
        get() = listOfNotNull(
            admin2?.takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) && !it.equals(admin1, ignoreCase = true) },
            admin1?.takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) },
            country?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(", ")

    val formattedPopulation: String?
        get() = population?.takeIf { it > 0L }?.let { pop ->
            when {
                pop >= 1_000_000L -> String.format("%.1fM", pop / 1_000_000.0)
                pop >= 1_000L -> "${(pop / 1_000.0).roundToInt()}K"
                else -> "$pop"
            }
        }
}

object MeteorologyCalculator {

    private data class Breakpoint(
        val cLow: Double,
        val cHigh: Double,
        val iLow: Int,
        val iHigh: Int,
    )

    private val pm25Breakpoints = listOf(
        Breakpoint(0.0, 9.0, 0, 50),
        Breakpoint(9.1, 35.4, 51, 100),
        Breakpoint(35.5, 55.4, 101, 150),
        Breakpoint(55.5, 125.4, 151, 200),
        Breakpoint(125.5, 225.4, 201, 300),
        Breakpoint(225.5, 325.4, 301, 400),
        Breakpoint(325.5, 500.4, 401, 500),
    )

    private val pm10Breakpoints = listOf(
        Breakpoint(0.0, 54.0, 0, 50),
        Breakpoint(55.0, 154.0, 51, 100),
        Breakpoint(155.0, 254.0, 101, 150),
        Breakpoint(255.0, 354.0, 151, 200),
        Breakpoint(355.0, 424.0, 201, 300),
        Breakpoint(425.0, 504.0, 301, 400),
        Breakpoint(505.0, 604.0, 401, 500),
    )

    private fun interpolate(value: Double, breakpoints: List<Breakpoint>): Int {
        val clamped = value.coerceAtLeast(0.0)
        for (bp in breakpoints) {
            if (clamped <= bp.cHigh) {
                val ratio = (clamped - bp.cLow) / (bp.cHigh - bp.cLow)
                return ((bp.iHigh - bp.iLow) * ratio + bp.iLow).roundToInt().coerceIn(0, 500)
            }
        }
        return 500
    }

    fun calculateUsEpaAqi(
        pm25Raw: Double,
        pm10Raw: Double,
        ozone: Double? = null,
        nitrogenDioxide: Double? = null,
        sulphurDioxide: Double? = null,
        carbonMonoxide: Double? = null,
        trendLabel: String = "Steady",
        trendPoints: List<AqiTrendPoint> = emptyList(),
    ): AqiReport {
        val pm25 = max(0.0, pm25Raw)
        val pm10 = max(0.0, pm10Raw)
        val pm25Truncated = floor(pm25 * 10.0) / 10.0
        val pm10Truncated = floor(pm10)
        val aqi25 = interpolate(pm25Truncated, pm25Breakpoints)
        val aqi10 = interpolate(pm10Truncated, pm10Breakpoints)
        val score = max(aqi25, aqi10).coerceIn(0, 500)
        val tier = when (score) {
            in 0..50 -> AqiTier.GOOD
            in 51..100 -> AqiTier.MODERATE
            in 101..150 -> AqiTier.SENSITIVE
            in 151..200 -> AqiTier.UNHEALTHY
            in 201..300 -> AqiTier.VERY_UNHEALTHY
            else -> AqiTier.HAZARDOUS
        }
        return AqiReport(
            score = score,
            pm25 = pm25,
            pm10 = pm10,
            tier = tier,
            ozone = ozone,
            nitrogenDioxide = nitrogenDioxide,
            sulphurDioxide = sulphurDioxide,
            carbonMonoxide = carbonMonoxide,
            trendLabel = trendLabel,
            trendPoints = trendPoints,
        )
    }

    fun buildLocalTakeaway(
        weatherCode: Int,
        aqi: AqiReport,
        uvIndex: Double,
        windGustsKmh: Double?,
        hourly: List<HourlyForecastItem>,
    ): String {
        val nextWetHour = hourly.drop(1).take(12).firstOrNull {
            it.precipitationProbability >= 45 || it.weatherCode in 51..99
        }
        return when {
            aqi.score >= 201 -> "Hazy alert (AQI ${aqi.score}) — limit outdoor exertion and keep windows closed."
            aqi.score >= 151 -> "Unhealthy air (AQI ${aqi.score}) — wear a mask outdoors and reduce heavy exercise."
            weatherCode in 95..99 -> "Thunderstorm activity nearby — stay indoors until lightning passes."
            weatherCode in 71..77 || weatherCode in 85..86 -> "Snowfall underway — allow extra travel time for slick roads."
            weatherCode in 55..67 || weatherCode in 81..82 -> "Active rainfall — bring waterproof layers if heading out."
            weatherCode in 45..48 -> "Low-visibility fog — drive with fog lights and extra following distance."
            aqi.score >= 101 -> "Sensitive air quality (AQI ${aqi.score}) — asthmatics and children should pace outdoor time."
            nextWetHour != null -> {
                val isSnow = nextWetHour.weatherCode in 71..77 || nextWetHour.weatherCode in 85..86
                val precipType = if (isSnow) "Snow" else "Rain"
                "$precipType likely around ${nextWetHour.label} (${nextWetHour.precipitationProbability}% chance)."
            }
            (windGustsKmh ?: 0.0) >= 45.0 -> "Gusty winds today — secure loose items outdoors."
            uvIndex >= 8.0 -> "Very high UV right now — apply SPF 30+ and favor shade."
            uvIndex >= 6.0 -> "Strong sun — sunglasses and SPF 30+ recommended."
            else -> "Calm conditions ahead with clean, comfortable skies."
        }
    }

    fun formatPrecipitationLabel(probability: Int): String =
        if (probability >= PRECIPITATION_DISPLAY_THRESHOLD) "${probability.coerceIn(0, 100)}%" else ""

    fun uvAdvice(uvIndex: Double): Pair<String, Color> {
        return when {
            uvIndex < 3.0 -> "Low — No protection needed" to UvLow
            uvIndex < 6.0 -> "Moderate — Wear sunglasses and SPF 15+" to UvModerate
            uvIndex < 8.0 -> "High — Apply SPF 30+ and seek shade" to UvHigh
            uvIndex < 11.0 -> "Very High — Extra protection, avoid midday sun" to UvVeryHigh
            else -> "Extreme — Stay indoors during peak hours" to UvExtreme
        }
    }

    fun uvCategory(uvIndex: Double): String {
        return when {
            uvIndex < 3.0 -> "Low"
            uvIndex < 6.0 -> "Moderate"
            uvIndex < 8.0 -> "High"
            uvIndex < 11.0 -> "Very High"
            else -> "Extreme"
        }
    }

    fun wmoConditionLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mainly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45 -> "Foggy"
        48 -> "Depositing Rime Fog"
        51 -> "Light Drizzle"
        53 -> "Moderate Drizzle"
        55 -> "Dense Drizzle"
        56, 57 -> "Freezing Drizzle"
        61 -> "Light Rain"
        63 -> "Moderate Rain"
        65 -> "Heavy Rain"
        66, 67 -> "Freezing Rain"
        71 -> "Light Snow"
        73 -> "Moderate Snow"
        75 -> "Heavy Snow"
        77 -> "Snow Grains"
        80 -> "Light Rain Showers"
        81 -> "Moderate Showers"
        82 -> "Violent Rain Showers"
        85 -> "Light Snow Showers"
        86 -> "Heavy Snow Showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm & Hail"
        else -> "Partly Cloudy"
    }

    fun mapToAtmosphericState(code: Int, isDay: Boolean): AtmosphericState {
        return if (isDay) {
            when (code) {
                0, 1 -> AtmosphericState.CLEAR_DAY
                2 -> AtmosphericState.PARTLY_CLOUDY_DAY
                3 -> AtmosphericState.OVERCAST_DAY
                45, 48 -> AtmosphericState.FOG_MIST
                51, 53, 56, 61, 80 -> AtmosphericState.LIGHT_RAIN_DAY
                55, 57, 63, 65, 66, 67, 81, 82 -> AtmosphericState.HEAVY_RAIN_DAY
                71, 73, 75, 77, 85, 86 -> AtmosphericState.BLIZZARD_SNOW
                95, 96, 99 -> AtmosphericState.THUNDERSTORM
                else -> AtmosphericState.PARTLY_CLOUDY_DAY
            }
        } else {
            when (code) {
                0, 1 -> AtmosphericState.CLEAR_NIGHT
                2, 3 -> AtmosphericState.CLOUDY_NIGHT
                45, 48 -> AtmosphericState.FOG_MIST
                51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> AtmosphericState.RAIN_NIGHT
                71, 73, 75, 77, 85, 86 -> AtmosphericState.SNOW_NIGHT
                95, 96, 99 -> AtmosphericState.THUNDERSTORM
                else -> AtmosphericState.CLEAR_NIGHT
            }
        }
    }
}
