package com.mstudio.mawaqit.data

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class CalcMethod(val id: String, val label: String, val fajr: Double, val isha: Double, val ishaMinutes: Int = 0) {
    EGYPT("egypt", "الهيئة المصرية", 19.5, 17.5),
    MWL("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
    UMM_AL_QURA("umm", "أم القرى", 18.5, 0.0, 90),
    ISNA("isna", "أمريكا الشمالية", 15.0, 15.0),
    KARACHI("karachi", "كراتشي", 18.0, 18.0),
    DUBAI("dubai", "دبي", 18.2, 18.2)
}

enum class AsrMethod(val id: String, val label: String, val factor: Double) {
    SHAFII("shafii", "الشافعي", 1.0),
    HANAFI("hanafi", "الحنفي", 2.0)
}

enum class HighLatRule(val id: String, val label: String) {
    NONE("none", "بدون"),
    MIDDLE("middle", "منتصف الليل"),
    SEVENTH("seventh", "سبع الليل"),
    ANGLE("angle", "زاوية")
}

data class PrayerSet(
    val fajr: Double,
    val sunrise: Double,
    val dhuhr: Double,
    val asr: Double,
    val maghrib: Double,
    val isha: Double
) {
    fun ordered(): List<Pair<String, Double>> = listOf(
        "الفجر" to fajr, "الشروق" to sunrise, "الظهر" to dhuhr,
        "العصر" to asr, "المغرب" to maghrib, "العشاء" to isha
    )
}

object PrayerTimes {

    private const val DEG = Math.PI / 180.0

    private fun fixAngle(a: Double): Double {
        var x = a % 360.0
        if (x < 0) x += 360.0
        return x
    }

    private fun fixHour(a: Double): Double {
        var x = a % 24.0
        if (x < 0) x += 24.0
        return x
    }

    private fun dsin(d: Double) = sin(d * DEG)
    private fun dcos(d: Double) = cos(d * DEG)
    private fun dtan(d: Double) = tan(d * DEG)
    private fun darcsin(x: Double) = asin(x) / DEG
    private fun darccos(x: Double) = acos(x) / DEG
    private fun darctan2(y: Double, x: Double) = atan2(y, x) / DEG
    private fun darctan(x: Double) = atan(x) / DEG

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Triple<Double, Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0)
        val decl = darcsin(dsin(e) * dsin(l))
        val eqt = q / 15.0 - ra
        return Triple(decl, eqt, l)
    }

    /** Time in hours (local clock) for a sun angle below/above horizon. */
    private fun sunAngleTime(angle: Double, lat: Double, decl: Double, noon: Double, ccw: Boolean): Double {
        val numerator = -dsin(angle) - dsin(decl) * dsin(lat)
        val denominator = dcos(decl) * dcos(lat)
        val ratio = numerator / denominator
        if (ratio > 1.0 || ratio < -1.0) return Double.NaN
        val t = darccos(ratio) / 15.0
        return if (ccw) noon - t else noon + t
    }

    private fun asrTime(factor: Double, lat: Double, decl: Double, noon: Double): Double {
        val angle = -darctan(1.0 / (factor + dtan(abs(lat - decl))))
        return sunAngleTime(angle, lat, decl, noon, false)
    }

    fun compute(
        year: Int, month: Int, day: Int,
        lat: Double, lng: Double, tzHours: Double,
        method: CalcMethod = CalcMethod.EGYPT,
        asr: AsrMethod = AsrMethod.SHAFII,
        highLat: HighLatRule = HighLatRule.NONE
    ): PrayerSet {
        val jd = julian(year, month, day) - lng / (15.0 * 24.0)
        val (decl, eqt, _) = sunPosition(jd)
        val noon = fixHour(12.0 + tzHours - lng / 15.0 - eqt)

        var fajr = sunAngleTime(method.fajr, lat, decl, noon, true)
        val sunrise = sunAngleTime(0.833, lat, decl, noon, true)
        val dhuhr = noon
        val asrT = asrTime(asr.factor, lat, decl, noon)
        val maghrib = sunAngleTime(0.833, lat, decl, noon, false)
        var isha = if (method.ishaMinutes > 0) maghrib + method.ishaMinutes / 60.0
        else sunAngleTime(method.isha, lat, decl, noon, false)

        // high latitude fallback
        if (highLat != HighLatRule.NONE) {
            val night = fixHour(24.0 + sunrise - maghrib)
            when (highLat) {
                HighLatRule.MIDDLE -> {
                    if (fajr.isNaN()) fajr = sunrise - night / 2.0
                    if (isha.isNaN()) isha = maghrib + night / 2.0
                }
                HighLatRule.SEVENTH -> {
                    if (fajr.isNaN()) fajr = sunrise - night / 7.0
                    if (isha.isNaN()) isha = maghrib + night / 7.0
                }
                HighLatRule.ANGLE -> {
                    val fajrPart = night / 60.0 * method.fajr
                    val ishaPart = night / 60.0 * (if (method.isha > 0) method.isha else 18.0)
                    if (fajr.isNaN()) fajr = sunrise - fajrPart
                    if (isha.isNaN()) isha = maghrib + ishaPart
                }
                else -> {}
            }
        }
        if (fajr.isNaN() || isha.isNaN() || asrT.isNaN() || sunrise.isNaN() || maghrib.isNaN()) {
            return PrayerSet(Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN)
        }
        return PrayerSet(fixHour(fajr), fixHour(sunrise), fixHour(dhuhr), fixHour(asrT), fixHour(maghrib), fixHour(isha))
    }

    fun format(hours: Double): String {
        if (hours.isNaN()) return "--:--"
        val totalMinutes = Math.round(hours * 60.0).toInt()
        val h = ((totalMinutes / 60) % 24 + 24) % 24
        val m = ((totalMinutes % 60) + 60) % 60
        return String.format(java.util.Locale.US, "%02d:%02d", h, m)
    }

    fun format12(hours: Double): String {
        if (hours.isNaN()) return "--:--"
        val totalMinutes = Math.round(hours * 60.0).toInt()
        var h = ((totalMinutes / 60) % 24 + 24) % 24
        val m = ((totalMinutes % 60) + 60) % 60
        val suffix = if (h < 12) "ص" else "م"
        h = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(java.util.Locale.US, "%d:%02d %s", h, m, suffix)
    }
}
