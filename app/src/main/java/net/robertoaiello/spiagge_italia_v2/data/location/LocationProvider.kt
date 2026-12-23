package net.robertoaiello.spiagge_italia_v2.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
)

class LocationProvider(private val context: Context) {

    private val _location = MutableStateFlow<UserLocation?>(null)
    val location: StateFlow<UserLocation?> = _location.asStateFlow()

    private val _hasPermission = MutableStateFlow(checkPermission())
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    fun checkPermission(): Boolean {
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

    fun refreshLocation() {
        val permitted = checkPermission()
        _hasPermission.value = permitted
        if (!permitted) return

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return

        val bestLastKnown = readBestLastKnownLocation(manager)
        if (bestLastKnown != null) {
            _location.value = UserLocation(bestLastKnown.latitude, bestLastKnown.longitude)
        }

        requestFreshLocation(manager)
    }

    private fun readBestLastKnownLocation(manager: LocationManager): Location? {
        val providers = listOfNotNull(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER else null,
        )
        var best: Location? = null
        for (provider in providers) {
            val candidate = try {
                if (manager.isProviderEnabled(provider)) {
                    manager.getLastKnownLocation(provider)
                } else {
                    null
                }
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
            if (candidate != null && (best == null || candidate.time > best.time)) {
                best = candidate
            }
        }
        return best
    }

    private fun requestFreshLocation(manager: LocationManager) {
        val provider = when {
            isProviderReady(manager, LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            isProviderReady(manager, LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                isProviderReady(manager, LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
            else -> return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                manager.getCurrentLocation(
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context),
                ) { fresh ->
                    if (fresh != null) {
                        _location.value = UserLocation(fresh.latitude, fresh.longitude)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(
                    provider,
                    object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            _location.value = UserLocation(location.latitude, location.longitude)
                        }

                        @Deprecated("Deprecated in Android API 29")
                        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
                        override fun onProviderEnabled(provider: String) = Unit
                        override fun onProviderDisabled(provider: String) = Unit
                    },
                    Looper.getMainLooper(),
                )
            }
        } catch (_: SecurityException) {
            // Permission revoked mid-call; keep existing state safely.
        } catch (_: IllegalArgumentException) {
            // Provider unavailable on this device.
        }
    }

    private fun isProviderReady(manager: LocationManager, provider: String): Boolean =
        try {
            manager.isProviderEnabled(provider)
        } catch (_: IllegalArgumentException) {
            false
        }
}
