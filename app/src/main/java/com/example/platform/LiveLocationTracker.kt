package com.example.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

data class GeoPointSample(val lat: Double, val lng: Double)

class LiveLocationTracker(private val context: Context) {
    private val appContext = context.applicationContext
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(appContext)
    }

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): GeoPointSample? {
        if (!hasLocationPermission()) return null
        return try {
            val tokenSource = CancellationTokenSource()
            val location = fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).await()
            if (location != null) {
                GeoPointSample(location.latitude, location.longitude)
            } else {
                val last = fusedClient.lastLocation.await()
                last?.let { GeoPointSample(it.latitude, it.longitude) }
            }
        } catch (_: Exception) {
            null
        }
    }
}
