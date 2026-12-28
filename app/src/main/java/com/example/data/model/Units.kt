package com.example.data.model

import kotlin.math.roundToInt

enum class TemperatureUnit(val symbol: String, val label: String) {
    CELSIUS("°C", "Celsius (°C)"),
    FAHRENHEIT("°F", "Fahrenheit (°F)"),
    KELVIN("K", "Kelvin (K)"),
}

enum class PressureUnit(val symbol: String, val label: String) {
    MBAR("mbar", "Millibars (mbar)"),
    HPA("hPa", "Hectopascals (hPa)"),
    INHG("inHg", "Inches of Mercury (inHg)"),
    MMHG("mmHg", "Millimeters of Mercury (mmHg)"),
}

enum class WindSpeedUnit(val symbol: String, val label: String) {
    KMH("km/h", "Kilometers per hour (km/h)"),
    MPH("mph", "Miles per hour (mph)"),
    MS("m/s", "Meters per second (m/s)"),
    KNOTS("kn", "Knots (kn)"),
}

data class UnitPreferences(
    val temperature: TemperatureUnit = TemperatureUnit.CELSIUS,
    val pressure: PressureUnit = PressureUnit.HPA,
    val windSpeed: WindSpeedUnit = WindSpeedUnit.KMH,
)

object UnitFormatter {

    fun formatTemperature(tempCelsius: Double, unit: TemperatureUnit, includeUnit: Boolean = false): String {
        val converted = when (unit) {
            TemperatureUnit.CELSIUS -> tempCelsius
            TemperatureUnit.FAHRENHEIT -> (tempCelsius * 9.0 / 5.0) + 32.0
            TemperatureUnit.KELVIN -> tempCelsius + 273.15
        }
        val rounded = converted.roundToInt()
        return when {
            unit == TemperatureUnit.KELVIN -> if (includeUnit) "$rounded K" else "${rounded}K"
            includeUnit -> "$rounded${unit.symbol}"
            else -> "$rounded°"
        }
    }

    fun formatPressure(pressureHpa: Double, unit: PressureUnit): String {
        return when (unit) {
            PressureUnit.MBAR -> "${pressureHpa.roundToInt()} mbar"
            PressureUnit.HPA -> "${pressureHpa.roundToInt()} hPa"
            PressureUnit.INHG -> String.format("%.2f inHg", pressureHpa * 0.029529983071445)
            PressureUnit.MMHG -> "${(pressureHpa * 0.75006156130264).roundToInt()} mmHg"
        }
    }

    fun formatPressureNumber(pressureHpa: Double, unit: PressureUnit): String {
        return when (unit) {
            PressureUnit.MBAR, PressureUnit.HPA -> "${pressureHpa.roundToInt()}"
            PressureUnit.INHG -> String.format("%.2f", pressureHpa * 0.029529983071445)
            PressureUnit.MMHG -> "${(pressureHpa * 0.75006156130264).roundToInt()}"
        }
    }

    fun formatWindSpeed(windKmh: Double, unit: WindSpeedUnit): String {
        return when (unit) {
            WindSpeedUnit.KMH -> "${windKmh.roundToInt()} km/h"
            WindSpeedUnit.MPH -> "${(windKmh * 0.621371).roundToInt()} mph"
            WindSpeedUnit.MS -> String.format("%.1f m/s", windKmh / 3.6)
            WindSpeedUnit.KNOTS -> "${(windKmh * 0.539957).roundToInt()} kn"
        }
    }

    fun formatWindNumber(windKmh: Double, unit: WindSpeedUnit): String {
        return when (unit) {
            WindSpeedUnit.KMH -> "${windKmh.roundToInt()}"
            WindSpeedUnit.MPH -> "${(windKmh * 0.621371).roundToInt()}"
            WindSpeedUnit.MS -> String.format("%.1f", windKmh / 3.6)
            WindSpeedUnit.KNOTS -> "${(windKmh * 0.539957).roundToInt()}"
        }
    }

    fun cardinalDirection(degrees: Int): String {
        val dirs = arrayOf(
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW",
            "W", "WNW", "NW", "NNW",
        )
        val normalized = ((degrees % 360) + 360) % 360
        val index = ((normalized + 11.25) / 22.5).toInt() % 16
        return dirs[index]
    }
}
