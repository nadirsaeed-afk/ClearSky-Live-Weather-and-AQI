package com.example

import android.app.Application
import com.example.data.local.AtmosphereDatabase
import com.example.data.local.UnitPreferencesStore
import com.example.data.remote.OpenMeteoAirQualityApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.repository.WeatherRepository
import com.example.data.system.ConnectivityObserver
import com.example.data.system.LocationTracker
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    private val moshi: Moshi = Moshi.Builder().build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                )
            }
        }
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val airQualityApi: OpenMeteoAirQualityApi = Retrofit.Builder()
        .baseUrl("https://air-quality-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoAirQualityApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    private val database: AtmosphereDatabase = AtmosphereDatabase.getInstance(application)
    private val weatherCacheStore: com.example.data.local.WeatherCacheStore =
        com.example.data.local.WeatherCacheStore(application, moshi)

    val weatherRepository: WeatherRepository = WeatherRepository(
        forecastApi = forecastApi,
        airQualityApi = airQualityApi,
        geocodingApi = geocodingApi,
        savedLocationDao = database.savedLocationDao(),
        weatherCacheStore = weatherCacheStore,
    )

    val unitPreferencesStore: UnitPreferencesStore = UnitPreferencesStore(application)
    val locationTracker: LocationTracker = LocationTracker(application)
    val connectivityObserver: ConnectivityObserver = ConnectivityObserver(application)
}

class AtmosphereApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
