package com.example.data.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class GpsCoordinates(
    val latitude: Double,
    val longitude: Double,
    val placeName: String,
    val regionLabel: String,
)

class LocationTracker(private val context: Context) {
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(): Flow<GpsCoordinates> = callbackFlow {
        if (!hasLocationPermission()) {
            close()
            return@callbackFlow
        }

        // First emit last known location or fresh single fix immediately
        val initialLoc = runCatching {
            fetchBestCurrentLocation()
        }.getOrNull()

        if (initialLoc != null) {
            val (city, region) = reverseGeocode(initialLoc.first, initialLoc.second)
            trySend(GpsCoordinates(initialLoc.first, initialLoc.second, city, region))
        }

        // Continuous significant-movement updates so weather shifts seamlessly as user travels
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 120_000L)
            .setMinUpdateIntervalMillis(30_000L)
            .setMinUpdateDistanceMeters(500f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(
                    GpsCoordinates(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        placeName = "My Location",
                        regionLabel = String.format(Locale.US, "%.2f°, %.2f°", loc.latitude, loc.longitude),
                    )
                )
            }
        }

        runCatching {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinatesOnce(): GpsCoordinates? {
        if (!hasLocationPermission()) return null
        val latLon = fetchBestCurrentLocation() ?: return null
        val (city, region) = reverseGeocode(latLon.first, latLon.second)
        return GpsCoordinates(
            latitude = latLon.first,
            longitude = latLon.second,
            placeName = city,
            regionLabel = region,
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchBestCurrentLocation(): Pair<Double, Double>? {
        val fresh = suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
            val tokenSource = CancellationTokenSource()
            cont.invokeOnCancellation { tokenSource.cancel() }
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        cont.resume(location.latitude to location.longitude)
                    } else {
                        cont.resume(null)
                    }
                }
                .addOnFailureListener {
                    cont.resume(null)
                }
        }
        if (fresh != null) return fresh

        return suspendCancellableCoroutine { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        cont.resume(location.latitude to location.longitude)
                    } else {
                        cont.resume(null)
                    }
                }
                .addOnFailureListener { cont.resume(null) }
        }
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): Pair<String, String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1) { list ->
                            cont.resume(list)
                        }
                    }
                } else {
                    geocoder.getFromLocation(latitude, longitude, 1)
                }
                val addr = addresses?.firstOrNull()
                val city = addr?.locality
                    ?: addr?.subAdminArea
                    ?: addr?.adminArea
                    ?: "My Location"
                val region = listOfNotNull(
                    addr?.adminArea?.takeIf { it != city },
                    addr?.countryName,
                ).joinToString(", ")
                city to region
            }.getOrDefault(
                "My Location" to String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude)
            )
        }
}
