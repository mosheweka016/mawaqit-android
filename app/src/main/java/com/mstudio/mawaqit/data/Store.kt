package com.mstudio.mawaqit.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.LocalDateTime

object Store {
    lateinit var db: Db
        private set
    private lateinit var prefs: android.content.SharedPreferences
    lateinit var appContext: Context
        private set

    var method by mutableStateOf(CalcMethod.EGYPT)
    var asr by mutableStateOf(AsrMethod.SHAFII)
    var highLat by mutableStateOf(HighLatRule.NONE)
    var cityLabel by mutableStateOf("القاهرة، مصر")
    var lat by mutableStateOf(30.0444)
    var lng by mutableStateOf(31.2357)
    var themeMode by mutableStateOf("auto") // auto | light | dark
    var adhanSound by mutableStateOf("adhan")
    var notifications by mutableStateOf(true)
    var preAdhanMinutes by mutableStateOf(10)
    var guest by mutableStateOf(true)
    var userName by mutableStateOf("زائر")
    var systemDark by mutableStateOf(true)

    fun init(context: Context) {
        appContext = context.applicationContext
        db = Db(appContext)
        prefs = appContext.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
        method = CalcMethod.values().firstOrNull { it.id == db.setting("method", "egypt") } ?: CalcMethod.EGYPT
        asr = AsrMethod.values().firstOrNull { it.id == db.setting("asr_method", "shafii") } ?: AsrMethod.SHAFII
        highLat = HighLatRule.values().firstOrNull { it.id == db.setting("high_lat_rule", "none") } ?: HighLatRule.NONE
        val loc = db.defaultLocation()
        cityLabel = loc.first; lat = loc.second; lng = loc.third
        themeMode = prefs.getString("theme", "auto") ?: "auto"
        adhanSound = prefs.getString("adhan_sound", "adhan") ?: "adhan"
        notifications = prefs.getBoolean("notifications", true)
        preAdhanMinutes = prefs.getInt("pre_adhan", 10)
        guest = prefs.getBoolean("guest", true)
        userName = prefs.getString("name", "زائر") ?: "زائر"
    }

    val isDark: Boolean get() = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    fun applyTheme(mode: String) { themeMode = mode; prefs.edit().putString("theme", mode).apply() }
    fun updateNotifications(v: Boolean) { notifications = v; prefs.edit().putBoolean("notifications", v).apply(); rescheduleAlarms() }
    fun updatePreAdhan(v: Int) { preAdhanMinutes = v; prefs.edit().putInt("pre_adhan", v).apply(); rescheduleAlarms() }
    fun updateAdhanSound(v: String) { adhanSound = v; prefs.edit().putString("adhan_sound", v).apply(); rescheduleAlarms() }
    fun useMethod(m: CalcMethod) { method = m; db.setSetting("method", m.id); rescheduleAlarms() }
    fun useAsr(a: AsrMethod) { asr = a; db.setSetting("asr_method", a.id); rescheduleAlarms() }
    fun useHighLat(h: HighLatRule) { highLat = h; db.setSetting("high_lat_rule", h.id); rescheduleAlarms() }

    private fun rescheduleAlarms() {
        try {
            if (::appContext.isInitialized) com.mstudio.mawaqit.notify.Adhan.reschedule(appContext)
        } catch (t: Throwable) {
        }
    }
    fun useCity(c: City) {
        cityLabel = c.label; lat = c.lat; lng = c.lng
        db.setDefaultLocation(c.label, c.lat, c.lng, "manual")
        rescheduleAlarms()
    }
    fun useGuest(v: Boolean) { guest = v; prefs.edit().putBoolean("guest", v).apply() }
    fun setName(v: String) { userName = v; prefs.edit().putString("name", v).apply() }
    fun markEntered() { prefs.edit().putBoolean("entered", true).apply() }

    fun todaySet(date: LocalDate = LocalDate.now()): PrayerSet =
        PrayerTimes.compute(date.year, date.monthValue, date.dayOfMonth, lat, lng, cityTz(), method, asr, highLat)

    fun cityTz(): Double = Cities.all.firstOrNull { it.label == cityLabel }?.tz ?: 2.0

    fun nextPrayer(now: LocalDateTime = LocalDateTime.now()): Triple<String, Double, LocalDate> {
        val set = todaySet(now.toLocalDate())
        val list = set.ordered()
        val current = now.hour + now.minute / 60.0 + now.second / 3600.0
        for ((name, h) in list) {
            if (!h.isNaN() && h > current) return Triple(name, h, now.toLocalDate())
        }
        val tomorrow = now.toLocalDate().plusDays(1)
        val tset = todaySet(tomorrow)
        return Triple("الفجر", tset.fajr, tomorrow)
    }

    fun stats(): Stats {
        val today = LocalDate.now()
        val monthPrefix = today.toString().substring(0, 7)
        val pages = db.pagesReadThisMonth(monthPrefix)
        val adhkar = db.dhikrTotalThisMonth(monthPrefix)
        val streak = db.streak(today)
        val map = db.activityMap(today.minusDays(27).toString())
        val weekly = (0..6).map { i ->
            val d = today.minusDays((6 - i).toLong())
            (map[d.toString()] ?: 0)
        }
        val adherence = if (weekly.isEmpty()) 0 else {
            val active = weekly.count { it > 0 }
            (active * 100) / 7
        }
        val month = (0..27).map { i ->
            val d = today.minusDays((27 - i).toLong())
            map[d.toString()] ?: 0
        }
        return Stats(pages, adhkar, streak, weekly, adherence, month)
    }
}

data class Stats(
    val pages: Int,
    val adhkar: Int,
    val streak: Int,
    val weekly: List<Int>,
    val adherence: Int,
    val month: List<Int>
)
