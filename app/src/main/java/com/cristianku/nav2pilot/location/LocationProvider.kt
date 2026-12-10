package com.cristianku.nav2pilot.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import com.cristianku.nav2pilot.model.CoordinateRules
import com.cristianku.nav2pilot.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeoutOrNull

/** The phone's position, used as the start of the route previews (the phone is normally in the car). */
interface LocationProvider {
    /** False until the user allowed location access; the screen asks for it. */
    fun hasPermission(): Boolean

    /** Null when there is no permission or no fix. */
    suspend fun currentLocation(): LatLng?

    /** Fresh phone positions while the foreground map is collecting. */
    fun locationUpdates(): Flow<LatLng> = emptyFlow()

    /** The last position the phone knows, of any age, without waiting for a new one; null without one. */
    fun lastKnownLocation(): LatLng?
}

/**
 * Foreground location through the platform LocationManager (no Google Play services needed).
 */
class AndroidLocationProvider(context: Context) : LocationProvider {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    override fun hasPermission(): Boolean {
        val coarse = appContext.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        val fine = appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        if (coarse == PackageManager.PERMISSION_GRANTED) {
            return true
        }
        if (fine == PackageManager.PERMISSION_GRANTED) {
            return true
        }
        return false
    }

    @SuppressLint("MissingPermission") // checked by hasPermission() first
    override suspend fun currentLocation(): LatLng? {
        if (!hasPermission()) {
            return null
        }
        return withTimeoutOrNull(FIX_TIMEOUT_MILLIS) { locationUpdates().firstOrNull() }
    }

    override fun lastKnownLocation(): LatLng? {
        if (!hasPermission()) {
            return null
        }
        val lastKnown = freshestLastKnown() ?: return null
        return toLatLng(lastKnown)
    }

    @SuppressLint("MissingPermission")
    private fun freshestLastKnown(): Location? {
        var best: Location? = null
        // all providers the app may use, enabled or not, passive included: any of them may hold a recent fix
        for (provider in manager.getProviders(false)) {
            val location: Location?
            try {
                location = manager.getLastKnownLocation(provider)
            } catch (notAllowed: SecurityException) {
                continue
            }
            if (location == null) {
                continue
            }
            val current = best
            if (current == null || location.elapsedRealtimeNanos > current.elapsedRealtimeNanos) {
                best = location
            }
        }
        return best
    }

    @SuppressLint("MissingPermission") // checked again for every collection
    override fun locationUpdates(): Flow<LatLng> = callbackFlow {
        if (!hasPermission()) {
            close()
            return@callbackFlow
        }

        var last: Location? = null
        fun accept(location: Location) {
            if (ageMillis(location) !in 0..MAX_AGE_MILLIS || !location.hasAccuracy() ||
                !CoordinateRules.isValid(location.latitude, location.longitude)
            ) return
            val previous = last
            if (previous != null) {
                if (location.elapsedRealtimeNanos <= previous.elapsedRealtimeNanos) return
                // A fresh network fix must not replace a still-current, much more precise GPS fix.
                if (ageMillis(previous) <= MAX_AGE_MILLIS &&
                    location.accuracy > maxOf(100f, previous.accuracy * 2)
                ) return
            }
            last = location
            trySend(toLatLng(location))
        }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) = accept(location)

            // needed on API < 30, where these are abstract
            override fun onProviderEnabled(provider: String) {}

            override fun onProviderDisabled(provider: String) {}

            @Suppress("OVERRIDE_DEPRECATION") // deprecated, but abstract before API 29
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
        }
        var requested = false
        // Subscribe even to a disabled provider so re-enabling location resumes updates.
        for (provider in manager.getProviders(false).filterNot { it == LocationManager.PASSIVE_PROVIDER }) {
            try {
                manager.requestLocationUpdates(provider, UPDATE_INTERVAL_MILLIS, 0f, listener, Looper.getMainLooper())
                requested = true
            } catch (_: SecurityException) {
                // e.g. GPS with only approximate location granted
            } catch (_: IllegalArgumentException) {
                // Provider vanished.
            }
        }
        if (!requested) close()
        awaitClose { manager.removeUpdates(listener) }
    }.flowOn(Dispatchers.Main.immediate)

    private fun ageMillis(location: Location): Long {
        return (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000
    }

    private fun toLatLng(location: Location): LatLng {
        return LatLng(location.latitude, location.longitude)
    }

    companion object {
        private const val UPDATE_INTERVAL_MILLIS = 1_000L
        private const val MAX_AGE_MILLIS = 3_000L
        private const val FIX_TIMEOUT_MILLIS = 15_000L
    }
}
