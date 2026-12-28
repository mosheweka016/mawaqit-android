package com.mstudio.mawaqit.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.PI

object Qibla {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262
    private const val R = 6371.0

    /** Bearing from (lat,lng) to the Kaaba in degrees clockwise from true north. */
    fun bearing(lat: Double, lng: Double): Double {
        val phi1 = lat * PI / 180
        val phi2 = KAABA_LAT * PI / 180
        val dLng = (KAABA_LNG - lng) * PI / 180
        val y = sin(dLng) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLng)
        var deg = atan2(y, x) * 180 / PI
        if (deg < 0) deg += 360
        return deg
    }

    /** Great-circle distance in km to the Kaaba. */
    fun distanceKm(lat: Double, lng: Double): Int {
        val phi1 = lat * PI / 180
        val phi2 = KAABA_LAT * PI / 180
        val dPhi = (KAABA_LAT - lat) * PI / 180
        val dLng = (KAABA_LNG - lng) * PI / 180
        val a = sin(dPhi / 2) * sin(dPhi / 2) + cos(phi1) * cos(phi2) * sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return Math.round(R * c).toInt()
    }
}
