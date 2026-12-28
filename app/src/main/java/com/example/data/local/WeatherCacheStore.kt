package com.example.data.local

import android.content.Context
import com.example.data.remote.AirQualityResponse
import com.example.data.remote.ForecastResponse
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@JsonClass(generateAdapter = true)
data class CachedWeatherPayload(
    val cityName: String,
    val regionLabel: String,
    val latitude: Double,
    val longitude: Double,
    val forecast: ForecastResponse,
    val airQuality: AirQualityResponse? = null,
    val savedAtEpochMs: Long,
)

/**
 * Lightweight on-disk cache storing real Open-Meteo responses so saved cities and GPS weather
 * appear instantly on cold launch while live telemetry refreshes in the background.
 */
class WeatherCacheStore(
    context: Context,
    moshi: Moshi,
) {
    private val cacheDir: File = File(context.filesDir, "weather_cache").apply { mkdirs() }
    private val adapter = moshi.adapter(CachedWeatherPayload::class.java)

    private fun safeFile(key: String): File {
        val sanitized = key.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(cacheDir, "$sanitized.json")
        check(file.canonicalPath.startsWith(cacheDir.canonicalPath + File.separator)) {
            "Invalid cache key"
        }
        return file
    }

    suspend fun save(key: String, payload: CachedWeatherPayload) = withContext(Dispatchers.IO) {
        runCatching {
            safeFile(key).writeText(adapter.toJson(payload))
        }
    }

    suspend fun read(key: String): CachedWeatherPayload? = withContext(Dispatchers.IO) {
        runCatching {
            val file = safeFile(key)
            if (!file.exists()) return@runCatching null
            adapter.fromJson(file.readText())
        }.getOrNull()
    }

    suspend fun delete(key: String) = withContext(Dispatchers.IO) {
        runCatching {
            safeFile(key).delete()
        }
    }
}
