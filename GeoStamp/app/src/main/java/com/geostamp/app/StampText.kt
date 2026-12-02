package com.geostamp.app

import android.location.Location
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** Builds the lines of text used both for the live preview overlay and the saved photo. */
object StampText {

    fun lines(p: Prefs, loc: Location?, address: String?, time: Long = System.currentTimeMillis()): List<String> {
        val out = mutableListOf<String>()
        if (p.showAddress) {
            out += when {
                address != null -> address
                loc != null -> "Address unavailable"
                else -> "Waiting for location…"
            }
        }
        if (p.showCoords) {
            out += if (loc != null) coords(loc, p.dms) else "Location unavailable"
        }
        if (p.showAltitude && loc != null && loc.hasAltitude()) {
            out += String.format(Locale.US, "Altitude %.0f m", loc.altitude)
        }
        if (p.showTime) {
            out += SimpleDateFormat("dd MMM yyyy, hh:mm:ss a zzz", Locale.getDefault()).format(Date(time))
        }
        if (p.note.isNotBlank()) out += p.note.trim()
        return out
    }

    private fun coords(l: Location, dms: Boolean): String =
        if (dms) "Lat ${toDms(l.latitude, true)}  Long ${toDms(l.longitude, false)}"
        else String.format(Locale.US, "Lat %.6f°  Long %.6f°", l.latitude, l.longitude)

    private fun toDms(v: Double, isLat: Boolean): String {
        val a = abs(v)
        val d = a.toInt()
        val mFull = (a - d) * 60
        val m = mFull.toInt()
        val s = (mFull - m) * 60
        val hemi = if (isLat) (if (v >= 0) "N" else "S") else (if (v >= 0) "E" else "W")
        return String.format(Locale.US, "%d°%02d'%05.2f\"%s", d, m, s, hemi)
    }
}
