package com.weatheraqi.app.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.weatheraqi.app.data.model.GeoCoordinates
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed interface LocationResult {
    data class Success(val coords: GeoCoordinates) : LocationResult
    data object PermissionDenied : LocationResult
    data object Unavailable : LocationResult
}

interface LocationProvider {
    fun hasLocationPermission(): Boolean
    suspend fun getCurrentLocation(): LocationResult
}

class AndroidLocationProvider(
    context: Context
) : LocationProvider {

    private val appContext = context.applicationContext

    override fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): LocationResult {
        if (!hasLocationPermission()) {
            return LocationResult.PermissionDenied
        }
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LocationResult.Unavailable

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter { provider ->
            runCatching { lm.allProviders.contains(provider) }.getOrDefault(false)
        }

        val lastKnown = candidateProviders
            .mapNotNull { provider -> runCatching { lm.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

        val now = System.currentTimeMillis()
        if (lastKnown != null && now - lastKnown.time <= FRESH_LOCATION_MAX_AGE_MS) {
            return LocationResult.Success(lastKnown.toGeoCoordinates())
        }

        val activeProvider = candidateProviders.firstOrNull { provider ->
            provider != LocationManager.PASSIVE_PROVIDER &&
                runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        }

        val fresh = if (activeProvider != null) {
            requestSingleFix(lm, activeProvider)
        } else {
            null
        }

        val resolved = fresh ?: lastKnown
        return if (resolved != null) {
            LocationResult.Success(resolved.toGeoCoordinates())
        } else {
            LocationResult.Unavailable
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        lm: LocationManager,
        provider: String
    ): Location? = withTimeoutOrNull(FIX_TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            runCatching {
                LocationManagerCompat.getCurrentLocation(
                    lm,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(appContext)
                ) { location ->
                    if (cont.isActive) {
                        cont.resume(location)
                    }
                }
            }.onFailure {
                if (cont.isActive) {
                    cont.resume(null)
                }
            }
        }
    }

    private fun Location.toGeoCoordinates(): GeoCoordinates =
        GeoCoordinates(latitude = latitude, longitude = longitude)

    companion object {
        private const val FRESH_LOCATION_MAX_AGE_MS = 15 * 60 * 1000L
        private const val FIX_TIMEOUT_MS = 8_000L
    }
}
