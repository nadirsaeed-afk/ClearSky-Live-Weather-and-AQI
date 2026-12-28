package com.example.data.repository

import com.example.data.local.CachedWeatherPayload
import com.example.data.local.SavedLocationDao
import com.example.data.local.SavedLocationEntity
import com.example.data.local.WeatherCacheStore
import com.example.data.model.AqiTrendPoint
import com.example.data.model.DailyForecastItem
import com.example.data.model.GeocodingResult
import com.example.data.model.HourlyForecastItem
import com.example.data.model.MeteorologyCalculator
import com.example.data.model.SolarLunarCycle
import com.example.data.model.WeatherDashboardData
import com.example.data.remote.AirQualityResponse
import com.example.data.remote.ForecastResponse
import com.example.data.remote.OpenMeteoAirQualityApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

class WeatherRepository(
    private val forecastApi: OpenMeteoForecastApi,
    private val airQualityApi: OpenMeteoAirQualityApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val savedLocationDao: SavedLocationDao,
    private val weatherCacheStore: WeatherCacheStore,
) {
    val savedLocationsFlow: Flow<List<SavedLocationEntity>> = savedLocationDao.observeAll()

    suspend fun loadCachedDashboard(
        locationKey: String,
        isMyLocation: Boolean,
    ): WeatherDashboardData? = withContext(Dispatchers.IO) {
        val cached = weatherCacheStore.read(locationKey) ?: return@withContext null
        runCatching {
            mapToDashboard(
                locationKey = locationKey,
                cityName = cached.cityName,
                regionLabel = cached.regionLabel,
                latitude = cached.latitude,
                longitude = cached.longitude,
                isMyLocation = isMyLocation,
                forecast = cached.forecast,
                airQuality = cached.airQuality,
                updatedAtMs = cached.savedAtEpochMs,
            )
        }.getOrNull()
    }

    suspend fun fetchWeatherDashboard(
        locationKey: String,
        cityName: String,
        regionLabel: String,
        latitude: Double,
        longitude: Double,
        isMyLocation: Boolean,
    ): Result<WeatherDashboardData> = withContext(Dispatchers.IO) {
        runCatching {
            val (forecast, airQuality) = coroutineScope {
                val forecastDeferred = async { forecastApi.getForecast(latitude, longitude) }
                val aqiDeferred = async {
                    runCatching { airQualityApi.getAirQuality(latitude, longitude) }.getOrNull()
                }
                forecastDeferred.await() to aqiDeferred.await()
            }
            val nowMs = System.currentTimeMillis()
            weatherCacheStore.save(
                locationKey,
                CachedWeatherPayload(
                    cityName = cityName,
                    regionLabel = regionLabel,
                    latitude = latitude,
                    longitude = longitude,
                    forecast = forecast,
                    airQuality = airQuality,
                    savedAtEpochMs = nowMs,
                ),
            )
            mapToDashboard(
                locationKey = locationKey,
                cityName = cityName,
                regionLabel = regionLabel,
                latitude = latitude,
                longitude = longitude,
                isMyLocation = isMyLocation,
                forecast = forecast,
                airQuality = airQuality,
                updatedAtMs = nowMs,
            )
        }
    }

    /**
     * Searches global geocoding API, deduplicates exact identical entries, keeps all legitimate
     * localities (including smaller towns sharing names like Islamabad in Punjab/KPK), and ranks
     * capitals, exact matches, administrative centers, and larger populations first.
     */
    suspend fun searchCities(query: String): Result<List<GeocodingResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())
        val normalizedQuery = trimmed.lowercase(Locale.US)
        runCatching {
            val response = geocodingApi.searchLocations(query = trimmed)
            val mapped = response.results.orEmpty().map { dto ->
                GeocodingResult(
                    id = dto.id,
                    name = dto.name.trim(),
                    admin1 = dto.admin1?.trim(),
                    admin2 = dto.admin2?.trim(),
                    country = dto.country?.trim(),
                    countryCode = dto.countryCode?.trim(),
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                    timezone = dto.timezone,
                    population = dto.population,
                    featureCode = dto.featureCode,
                )
            }

            // Deduplicate only exact identical entries (same name, regions, country, & ~100m coords)
            val deduped = mapped.distinctBy { item ->
                listOf(
                    item.name.lowercase(Locale.US),
                    item.admin2.orEmpty().lowercase(Locale.US),
                    item.admin1.orEmpty().lowercase(Locale.US),
                    item.country.orEmpty().lowercase(Locale.US),
                    (item.latitude * 1000).roundToInt(),
                    (item.longitude * 1000).roundToInt(),
                ).joinToString("|")
            }

            deduped.sortedWith(
                compareByDescending<GeocodingResult> { it.isCapital }
                    .thenByDescending { it.name.equals(normalizedQuery, ignoreCase = true) }
                    .thenByDescending { it.isMajorAdminSeat }
                    .thenByDescending { it.population ?: 0L }
                    .thenByDescending { it.name.lowercase(Locale.US).startsWith(normalizedQuery) }
            )
        }
    }

    suspend fun addLocation(result: GeocodingResult): Long? = withContext(Dispatchers.IO) {
        if (savedLocationDao.existsByCoordinates(result.latitude, result.longitude)) {
            return@withContext null
        }
        val nextOrder = savedLocationDao.getMaxSortOrder() + 1
        savedLocationDao.insert(
            SavedLocationEntity(
                name = result.name,
                regionLabel = result.subtitle,
                latitude = result.latitude,
                longitude = result.longitude,
                timezoneId = result.timezone ?: "UTC",
                sortOrder = nextOrder,
            )
        )
    }

    suspend fun deleteLocation(id: Long) = withContext(Dispatchers.IO) {
        savedLocationDao.deleteById(id)
        weatherCacheStore.delete("city_$id")
    }

    suspend fun reorderLocations(orderedIds: List<Long>) = withContext(Dispatchers.IO) {
        savedLocationDao.reorder(orderedIds)
    }

    private fun mapToDashboard(
        locationKey: String,
        cityName: String,
        regionLabel: String,
        latitude: Double,
        longitude: Double,
        isMyLocation: Boolean,
        forecast: ForecastResponse,
        airQuality: AirQualityResponse?,
        updatedAtMs: Long,
    ): WeatherDashboardData {
        val timezoneId = forecast.timezone?.takeIf { it.isNotBlank() } ?: "UTC"
        val tz = TimeZone.getTimeZone(timezoneId)
        val current = forecast.current
        val hourly = forecast.hourly
        val daily = forecast.daily

        val currentCode = current?.weatherCode ?: 0
        val currentIsDay = (current?.isDay ?: 1) == 1
        val currentTemp = current?.temperature2m ?: 0.0
        val currentFeelsLike = current?.apparentTemperature ?: currentTemp
        val currentTimeIso = current?.time ?: ""

        val currentHourPrefix = currentTimeIso.take(13) // "yyyy-MM-ddTHH"
        val startIndex = hourly?.time?.indexOfFirst { it.startsWith(currentHourPrefix) }
            ?.takeIf { it >= 0 } ?: 0

        val dewPoint = hourly?.dewPoint2m?.getOrNull(startIndex) ?: (currentTemp - 4.0)
        val currentUv = hourly?.uvIndex?.getOrNull(startIndex)
            ?: daily?.uvIndexMax?.firstOrNull()
            ?: 0.0
        val currentPressure = current?.pressureMsl
            ?: hourly?.pressureMsl?.getOrNull(startIndex)
            ?: 1013.25
        val pastPressure = hourly?.pressureMsl?.getOrNull((startIndex - 3).coerceAtLeast(0))
            ?: currentPressure
        val pressureDelta = currentPressure - pastPressure
        val pressureTrend = when {
            pressureDelta > 0.8 -> "Rising"
            pressureDelta < -0.8 -> "Falling"
            else -> "Steady"
        }

        val currentWindSpeed = current?.windSpeed10m ?: 0.0
        val currentWindGusts = current?.windGusts10m ?: hourly?.windGusts10m?.getOrNull(startIndex)
        val currentWindDir = current?.windDirection10m ?: 0

        val hourlyItems = buildList {
            if (hourly != null && hourly.time.isNotEmpty()) {
                val endIndex = (startIndex + 24).coerceAtMost(hourly.time.size)
                for (i in startIndex until endIndex) {
                    val rawTime = hourly.time[i]
                    val hourPart = rawTime.substringAfter("T", "00:00").take(5)
                    val tempVal = hourly.temperature2m.getOrNull(i) ?: currentTemp
                    // Keep valid 0–100% values intact
                    val precipVal = (hourly.precipitationProbability.getOrNull(i) ?: 0).coerceIn(0, 100)
                    add(
                        HourlyForecastItem(
                            label = if (i == startIndex) "Now" else hourPart,
                            tempCelsius = tempVal,
                            feelsLikeCelsius = hourly.apparentTemperature.getOrNull(i) ?: tempVal,
                            dewPointCelsius = hourly.dewPoint2m.getOrNull(i),
                            weatherCode = hourly.weatherCode.getOrNull(i) ?: currentCode,
                            precipitationProbability = precipVal,
                            windSpeedKmh = hourly.windSpeed10m.getOrNull(i) ?: currentWindSpeed,
                            windGustsKmh = hourly.windGusts10m.getOrNull(i),
                            windDirectionDegrees = hourly.windDirection10m.getOrNull(i) ?: currentWindDir,
                            isDay = (hourly.isDay.getOrNull(i) ?: 1) == 1,
                        )
                    )
                }
            }
        }

        val dayInputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val dayNameFormat = SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = tz }

        val dailyItems = buildList {
            if (daily != null && daily.time.isNotEmpty()) {
                val count = daily.time.size.coerceAtMost(7)
                for (i in 0 until count) {
                    val dateStr = daily.time[i]
                    val dayLabel = if (i == 0) {
                        "Today"
                    } else {
                        runCatching {
                            val parsed = dayInputFormat.parse(dateStr)
                            if (parsed != null) dayNameFormat.format(parsed) else dateStr
                        }.getOrDefault(dateStr)
                    }
                    // Keep legitimate 0–100% values (such as 100%) strictly untouched
                    val precipVal = (daily.precipitationProbabilityMax.getOrNull(i) ?: 0).coerceIn(0, 100)
                    add(
                        DailyForecastItem(
                            dayLabel = dayLabel,
                            weatherCode = daily.weatherCode.getOrNull(i) ?: currentCode,
                            precipitationProbability = precipVal,
                            minTempCelsius = daily.temperature2mMin.getOrNull(i) ?: currentTemp,
                            maxTempCelsius = daily.temperature2mMax.getOrNull(i) ?: currentTemp,
                        )
                    )
                }
            }
        }

        val todayHigh = daily?.temperature2mMax?.firstOrNull() ?: currentTemp
        val todayLow = daily?.temperature2mMin?.firstOrNull() ?: currentTemp

        val solarLunar = computeSolarLunarCycle(
            tz = tz,
            todaySunriseIso = daily?.sunrise?.getOrNull(0),
            todaySunsetIso = daily?.sunset?.getOrNull(0),
            tomorrowSunriseIso = daily?.sunrise?.getOrNull(1),
            yesterdaySunsetIso = null,
            fallbackIsDay = currentIsDay,
        )

        val aqCurrent = airQuality?.current
        val pm25 = aqCurrent?.pm25 ?: 0.0
        val pm10 = aqCurrent?.pm10 ?: 0.0
        val aqiTrendPoints = buildAqiTrend(airQuality)
        val aqiTrendLabel = computeAqiTrendLabel(aqiTrendPoints)
        val aqiReport = MeteorologyCalculator.calculateUsEpaAqi(
            pm25Raw = pm25,
            pm10Raw = pm10,
            ozone = aqCurrent?.ozone,
            nitrogenDioxide = aqCurrent?.nitrogenDioxide,
            sulphurDioxide = aqCurrent?.sulphurDioxide,
            carbonMonoxide = aqCurrent?.carbonMonoxide,
            trendLabel = aqiTrendLabel,
            trendPoints = aqiTrendPoints,
        )

        val takeaway = MeteorologyCalculator.buildLocalTakeaway(
            weatherCode = currentCode,
            aqi = aqiReport,
            uvIndex = currentUv,
            windGustsKmh = currentWindGusts,
            hourly = hourlyItems,
        )

        return WeatherDashboardData(
            locationKey = locationKey,
            cityName = cityName,
            regionLabel = regionLabel,
            latitude = latitude,
            longitude = longitude,
            timezoneId = timezoneId,
            isMyLocation = isMyLocation,
            currentTempCelsius = currentTemp,
            feelsLikeCelsius = currentFeelsLike,
            highTempCelsius = todayHigh,
            lowTempCelsius = todayLow,
            weatherCode = currentCode,
            conditionLabel = MeteorologyCalculator.wmoConditionLabel(currentCode),
            isDay = currentIsDay,
            atmosphericState = MeteorologyCalculator.mapToAtmosphericState(currentCode, currentIsDay),
            humidityPercent = current?.relativeHumidity2m ?: 50,
            dewPointCelsius = dewPoint,
            windSpeedKmh = currentWindSpeed,
            windGustsKmh = currentWindGusts,
            windDirectionDegrees = currentWindDir,
            uvIndex = currentUv,
            pressureHpa = currentPressure,
            pressureTrend = pressureTrend,
            localTakeaway = takeaway,
            hourly = hourlyItems,
            daily = dailyItems,
            solarLunar = solarLunar,
            aqi = aqiReport,
            lastUpdatedEpochMs = updatedAtMs,
        )
    }

    private fun buildAqiTrend(airQuality: AirQualityResponse?): List<AqiTrendPoint> {
        val hourly = airQuality?.hourly ?: return emptyList()
        if (hourly.time.isEmpty()) return emptyList()
        val points = mutableListOf<AqiTrendPoint>()
        for (i in hourly.time.indices) {
            val score = hourly.usAqi.getOrNull(i)
                ?: hourly.pm25.getOrNull(i)?.let { MeteorologyCalculator.calculateUsEpaAqi(it, 0.0).score }
                ?: continue
            val hour = hourly.time[i].substringAfter("T", "00:00").take(5)
            points.add(AqiTrendPoint(hourLabel = hour, score = score.coerceIn(0, 500)))
        }
        return if (points.size > 14) points.takeLast(14) else points
    }

    private fun computeAqiTrendLabel(points: List<AqiTrendPoint>): String {
        if (points.size < 4) return "Steady"
        val earlyAvg = points.take(3).map { it.score }.average()
        val lateAvg = points.takeLast(3).map { it.score }.average()
        val delta = lateAvg - earlyAvg
        return when {
            delta <= -8.0 -> "Improving"
            delta >= 8.0 -> "Worsening"
            else -> "Steady"
        }
    }

    private fun computeSolarLunarCycle(
        tz: TimeZone,
        todaySunriseIso: String?,
        todaySunsetIso: String?,
        tomorrowSunriseIso: String?,
        yesterdaySunsetIso: String?,
        fallbackIsDay: Boolean,
    ): SolarLunarCycle {
        val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply { timeZone = tz }
        val displayFormatter = SimpleDateFormat("h:mm a", Locale.getDefault()).apply { timeZone = tz }
        val nowMs = System.currentTimeMillis()
        val nowDate = Date(nowMs)

        val sunriseMs = todaySunriseIso?.let { runCatching { isoParser.parse(it)?.time }.getOrNull() }
        val sunsetMs = todaySunsetIso?.let { runCatching { isoParser.parse(it)?.time }.getOrNull() }
        val tomorrowSunriseMs = tomorrowSunriseIso?.let { runCatching { isoParser.parse(it)?.time }.getOrNull() }

        val sunriseLabel = sunriseMs?.let { displayFormatter.format(Date(it)) } ?: "6:30 AM"
        val sunsetLabel = sunsetMs?.let { displayFormatter.format(Date(it)) } ?: "6:30 PM"
        val localTimeLabel = displayFormatter.format(nowDate)

        if (sunriseMs == null || sunsetMs == null || sunsetMs <= sunriseMs) {
            val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }
            val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val progress = if (fallbackIsDay) {
                ((minutes - 360f) / 720f).coerceIn(0f, 1f)
            } else {
                val nightMin = if (minutes >= 1080) minutes - 1080 else minutes + 360
                (nightMin / 720f).coerceIn(0f, 1f)
            }
            return SolarLunarCycle(
                isDaytime = fallbackIsDay,
                progress = progress,
                sunriseLabel = sunriseLabel,
                sunsetLabel = sunsetLabel,
                localTimeLabel = localTimeLabel,
            )
        }

        return when {
            nowMs in sunriseMs..sunsetMs -> {
                val progress = ((nowMs - sunriseMs).toFloat() / (sunsetMs - sunriseMs).toFloat())
                    .coerceIn(0f, 1f)
                SolarLunarCycle(
                    isDaytime = true,
                    progress = progress,
                    sunriseLabel = sunriseLabel,
                    sunsetLabel = sunsetLabel,
                    localTimeLabel = localTimeLabel,
                )
            }
            nowMs > sunsetMs -> {
                val nextSunrise = tomorrowSunriseMs ?: (sunriseMs + 86_400_000L)
                val duration = (nextSunrise - sunsetMs).coerceAtLeast(3_600_000L)
                val progress = ((nowMs - sunsetMs).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                SolarLunarCycle(
                    isDaytime = false,
                    progress = progress,
                    sunriseLabel = sunriseLabel,
                    sunsetLabel = sunsetLabel,
                    localTimeLabel = localTimeLabel,
                )
            }
            else -> {
                val prevSunset = yesterdaySunsetIso?.let { runCatching { isoParser.parse(it)?.time }.getOrNull() }
                    ?: (sunsetMs - 86_400_000L)
                val duration = (sunriseMs - prevSunset).coerceAtLeast(3_600_000L)
                val progress = ((nowMs - prevSunset).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                SolarLunarCycle(
                    isDaytime = false,
                    progress = progress,
                    sunriseLabel = sunriseLabel,
                    sunsetLabel = sunsetLabel,
                    localTimeLabel = localTimeLabel,
                )
            }
        }
    }
}
