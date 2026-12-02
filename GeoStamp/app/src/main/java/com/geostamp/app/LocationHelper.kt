package com.geostamp.app

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper

/** Plain Android location (GPS + network). No Google Play services needed. */
class LocationHelper(ctx: Context, private val onUpdate: (Location) -> Unit) : LocationListener {

    private val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    var last: Location? = null
        private set

    @SuppressLint("MissingPermission")
    fun start() {
        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            try {
                if (lm.isProviderEnabled(p)) {
                    lm.requestLocationUpdates(p, 2000L, 1f, this, Looper.getMainLooper())
                    lm.getLastKnownLocation(p)?.let { consider(it) }
                }
            } catch (_: SecurityException) {
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    fun stop() {
        lm.removeUpdates(this)
    }

    private fun consider(l: Location) {
        val cur = last
        if (cur == null || l.time - cur.time > 30_000 || l.accuracy <= cur.accuracy) {
            last = l
            onUpdate(l)
        }
    }

    override fun onLocationChanged(location: Location) = consider(location)
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
}
