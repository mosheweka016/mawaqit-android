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
    /** The permanent countdown to the next prayer. */
    var nextPrayerNotif by mutableStateOf(true)
    /** Morning and evening adhkar reminders, in minutes after midnight. */
    var adhkarReminders by mutableStateOf(false)
    var adhkarMorningMinutes by mutableStateOf(390)
    var adhkarEveningMinutes by mutableStateOf(1080)
    /** A reminder before each Hijri occasion, and how many days ahead. */
    var occasionReminders by mutableStateOf(false)
    var occasionDaysBefore by mutableStateOf(3)
    var preAdhanMinutes by mutableStateOf(10)
    var guest by mutableStateOf(true)
    var userName by mutableStateOf("زائر")
    var systemDark by mutableStateOf(true)
    var accountEmail by mutableStateOf<String?>(null)
    var consentDate by mutableStateOf<String?>(null)
    var reciterId by mutableStateOf("abdulbasit_murattal")
    var repeatTimes by mutableStateOf(1)
    var autoNext by mutableStateOf(true)
    var inlineTafsir by mutableStateOf(true)
    /** English meaning under every ayah in the reader. */
    var showTranslation by mutableStateOf(false)
    /** Khatma plan: 0 means no plan; otherwise the number of days he means to finish in. */
    var wirdDays by mutableStateOf(0)
    var wirdStart by mutableStateOf("")
    /** ±days the user moves the Hijri date (local moon sighting). */
    var hijriOffset by mutableStateOf(0)
    var ramadanTheme by mutableStateOf(true)
    var ramadanNotifs by mutableStateOf(true)
    /** Juz finished in this Ramadan's khatma. */
    var khatmaFinished by mutableStateOf(0)
    var kidsStart by mutableStateOf(0L)
    var kidsDay by mutableStateOf("")
    var sadaqahDay by mutableStateOf("")

    val adhanFlags = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
    val reminderFlags = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()

    fun init(context: Context) {
        appContext = context.applicationContext
        // One Db per process: receivers and the widget call init() on every alarm, and a new
        // SQLiteOpenHelper each time left hundreds of them behind.
        if (!::db.isInitialized) db = Db(appContext)
        prefs = appContext.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
        method = CalcMethod.values().firstOrNull { it.id == db.setting("method", "egypt") } ?: CalcMethod.EGYPT
        asr = AsrMethod.values().firstOrNull { it.id == db.setting("asr_method", "shafii") } ?: AsrMethod.SHAFII
        highLat = HighLatRule.values().firstOrNull { it.id == db.setting("high_lat_rule", "none") } ?: HighLatRule.NONE
        val loc = db.defaultLocation()
        cityLabel = loc.first; lat = loc.second; lng = loc.third
        themeMode = prefs.getString("theme", "auto") ?: "auto"
        adhanSound = prefs.getString("adhan_sound", "adhan") ?: "adhan"
        notifications = prefs.getBoolean("notifications", true)
        nextPrayerNotif = prefs.getBoolean("next_prayer_notif", true)
        adhkarReminders = prefs.getBoolean("adhkar_reminders", false)
        adhkarMorningMinutes = prefs.getInt("adhkar_morning", 390)
        adhkarEveningMinutes = prefs.getInt("adhkar_evening", 1080)
        occasionReminders = prefs.getBoolean("occasion_reminders", false)
        occasionDaysBefore = prefs.getInt("occasion_days_before", 3)
        preAdhanMinutes = prefs.getInt("pre_adhan", 10)
        guest = prefs.getBoolean("guest", true)
        userName = prefs.getString("name", "زائر") ?: "زائر"
        accountEmail = prefs.getString("drive_email", null)
        consentDate = prefs.getString("consent_date", null)
        reciterId = prefs.getString("reciter", "abdulbasit_murattal") ?: "abdulbasit_murattal"
        repeatTimes = prefs.getInt("repeat_times", 1)
        autoNext = prefs.getBoolean("auto_next", true)
        inlineTafsir = prefs.getBoolean("inline_tafsir", true)
        showTranslation = prefs.getBoolean("show_translation", false)
        wirdDays = prefs.getInt("wird_days", 0)
        wirdStart = prefs.getString("wird_start", "") ?: ""
        hijriOffset = prefs.getInt("hijri_offset", 0)
        ramadanTheme = prefs.getBoolean("ramadan_theme", true)
        ramadanNotifs = prefs.getBoolean("ramadan_notifs", true)
        khatmaFinished = prefs.getInt("khatma_finished", 0)
        kidsStart = prefs.getLong("kids_start", 0L)
        kidsDay = prefs.getString("kids_day", "") ?: ""
        sadaqahDay = prefs.getString("sadaqah_day", "") ?: ""
        loadPrayerFlags()
    }

    val isDark: Boolean get() = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val PRAYERS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    private fun loadPrayerFlags() {
        for (p in PRAYERS) {
            adhanFlags[p] = try { db.adhanEnabled(p) } catch (t: Throwable) { true }
            reminderFlags[p] = try { db.reminderEnabled(p) } catch (t: Throwable) { true }
        }
    }

    /** Arabic prayer label -> stored key. */
    fun prayerKey(arabic: String): String? = when (arabic) {
        "الفجر" -> "fajr"
        "الظهر" -> "dhuhr"
        "العصر" -> "asr"
        "المغرب" -> "maghrib"
        "العشاء" -> "isha"
        else -> null
    }

    fun prayerLabel(key: String): String = when (key) {
        "fajr" -> "الفجر"
        "dhuhr" -> "الظهر"
        "asr" -> "العصر"
        "maghrib" -> "المغرب"
        "isha" -> "العشاء"
        else -> key
    }

    fun isAdhanOn(arabicPrayer: String): Boolean {
        val key = prayerKey(arabicPrayer) ?: return false
        return adhanFlags[key] ?: true
    }

    fun isReminderOn(arabicPrayer: String): Boolean {
        val key = prayerKey(arabicPrayer) ?: return false
        return reminderFlags[key] ?: true
    }

    fun setAdhanOn(key: String, on: Boolean) {
        adhanFlags[key] = on
        try { db.setAdhanEnabled(key, on) } catch (t: Throwable) {}
        rescheduleAlarms()
    }

    fun setReminderOn(key: String, on: Boolean) {
        reminderFlags[key] = on
        try { db.setReminderEnabled(key, on) } catch (t: Throwable) {}
        rescheduleAlarms()
    }

    fun setAccount(email: String?) {
        accountEmail = email
        if (email == null) {
            prefs.edit().remove("drive_email").putBoolean("drive_linked", false).putBoolean("drive_restored", false).apply()
        } else {
            prefs.edit().putString("drive_email", email).putBoolean("drive_linked", true).apply()
        }
    }

    /** Signs the Google account out on this device. Local data stays as it is. */
    fun signOutAccount() {
        setAccount(null)
        guest = true
        userName = "زائر"
        prefs.edit().putBoolean("guest", true).putString("name", "زائر").apply()
    }

    /** Wipes everything this app stores on the device. */
    fun wipeLocalData() {
        try { db.clearAll() } catch (t: Throwable) {}
        prefs.edit().clear().apply()
        guest = true
        userName = "زائر"
        accountEmail = null
        consentDate = null
        cityLabel = "القاهرة، مصر"
        lat = 30.0444
        lng = 31.2357
        notifications = true
        preAdhanMinutes = 10
        themeMode = "auto"
        adhanSound = "adhan"
        reciterId = "abdulbasit_murattal"
        repeatTimes = 1
        autoNext = true
        inlineTafsir = true
        hijriOffset = 0
        ramadanTheme = true
        ramadanNotifs = true
        khatmaFinished = 0
        kidsStart = 0L
        kidsDay = ""
        sadaqahDay = ""
        try { db.setDefaultLocation("القاهرة، مصر", 30.0444, 31.2357, "manual") } catch (t: Throwable) {}
        loadPrayerFlags()
    }

    fun hasConsent(): Boolean = !consentDate.isNullOrBlank()

    fun acceptConsent() {
        if (consentDate.isNullOrBlank()) {
            val today = LocalDate.now().toString()
            consentDate = today
            prefs.edit().putString("consent_date", today).apply()
        }
    }

    fun setReciter(id: String) { reciterId = id; prefs.edit().putString("reciter", id).apply() }
    fun updateHijriOffset(v: Int) { hijriOffset = v; prefs.edit().putInt("hijri_offset", v).apply() }
    fun updateRamadanTheme(v: Boolean) { ramadanTheme = v; prefs.edit().putBoolean("ramadan_theme", v).apply() }
    fun updateRamadanNotifs(v: Boolean) { ramadanNotifs = v; prefs.edit().putBoolean("ramadan_notifs", v).apply() }
    fun updateKhatmaFinished(v: Int) { khatmaFinished = v; prefs.edit().putInt("khatma_finished", v).apply() }
    fun setKidsStart(v: Long, day: String) {
        kidsStart = v; kidsDay = day
        prefs.edit().putLong("kids_start", v).putString("kids_day", day).apply()
    }
    fun updateSadaqahDay(day: String) { sadaqahDay = day; prefs.edit().putString("sadaqah_day", day).apply() }
    /** The green/gold Ramadan palette, when the season is on and the user kept the theme. */
    fun ramadanPalette(): Boolean = ramadanTheme && Ramadan.inSeason(java.time.LocalDate.now(cityZone()))
    fun setRepeat(n: Int) { repeatTimes = n; prefs.edit().putInt("repeat_times", n).apply() }
    fun updateAutoNext(on: Boolean) { autoNext = on; prefs.edit().putBoolean("auto_next", on).apply() }
    fun updateInlineTafsir(on: Boolean) { inlineTafsir = on; prefs.edit().putBoolean("inline_tafsir", on).apply() }
    fun updateShowTranslation(on: Boolean) { showTranslation = on; prefs.edit().putBoolean("show_translation", on).apply() }

    /** Start or change the khatma plan; the day it starts counts from today. */
    fun updateWirdPlan(days: Int) {
        wirdDays = days
        wirdStart = if (days <= 0) "" else java.time.LocalDate.now().toString()
        prefs.edit().putInt("wird_days", days).putString("wird_start", wirdStart).apply()
    }

    fun applyTheme(mode: String) { themeMode = mode; prefs.edit().putString("theme", mode).apply() }
    fun updateAdhkarReminders(v: Boolean) {
        adhkarReminders = v
        prefs.edit().putBoolean("adhkar_reminders", v).apply()
    }

    fun updateAdhkarTime(morning: Boolean, minutes: Int) {
        if (morning) adhkarMorningMinutes = minutes else adhkarEveningMinutes = minutes
        prefs.edit().putInt(if (morning) "adhkar_morning" else "adhkar_evening", minutes).apply()
    }

    fun updateOccasionReminders(v: Boolean) {
        occasionReminders = v
        prefs.edit().putBoolean("occasion_reminders", v).apply()
        runCatching { com.mstudio.mawaqit.notify.OccasionReminders.schedule(appContext) }
    }

    fun updateOccasionDaysBefore(v: Int) {
        occasionDaysBefore = v
        prefs.edit().putInt("occasion_days_before", v).apply()
        runCatching { com.mstudio.mawaqit.notify.OccasionReminders.schedule(appContext) }
    }

    fun updateNextPrayerNotif(v: Boolean) {
        nextPrayerNotif = v
        prefs.edit().putBoolean("next_prayer_notif", v).apply()
    }

    fun updateNotifications(v: Boolean) { notifications = v; prefs.edit().putBoolean("notifications", v).apply(); rescheduleAlarms() }
    fun updatePreAdhan(v: Int) { preAdhanMinutes = v; prefs.edit().putInt("pre_adhan", v).apply(); rescheduleAlarms() }
    fun updateAdhanSound(v: String) { adhanSound = v; prefs.edit().putString("adhan_sound", v).apply(); rescheduleAlarms() }
    fun useMethod(m: CalcMethod) { method = m; db.setSetting("method", m.id); rescheduleAlarms() }
    fun useAsr(a: AsrMethod) { asr = a; db.setSetting("asr_method", a.id); rescheduleAlarms() }
    fun useHighLat(h: HighLatRule) { highLat = h; db.setSetting("high_lat_rule", h.id); rescheduleAlarms() }

    private fun rescheduleAlarms() {
        try {
            if (::appContext.isInitialized) {
                com.mstudio.mawaqit.notify.Adhan.reschedule(appContext)
                com.mstudio.mawaqit.notify.refreshWidgets(appContext)
            }
        } catch (t: Throwable) {
        }
    }
    fun useCity(c: City) {
        cityLabel = c.label; lat = c.lat; lng = c.lng
        db.setDefaultLocation(c.label, c.lat, c.lng, "manual")
        rescheduleAlarms()
    }
    fun useGpsLocation(lat: Double, lng: Double) {
        val label = "موقعي الحالي"
        cityLabel = label
        this.lat = lat
        this.lng = lng
        try { db.setDefaultLocation(label, lat, lng, "gps") } catch (t: Throwable) {}
        rescheduleAlarms()
    }

    fun useGuest(v: Boolean) { guest = v; prefs.edit().putBoolean("guest", v).apply() }
    fun setName(v: String) { userName = v; prefs.edit().putString("name", v).apply() }
    fun markEntered() { prefs.edit().putBoolean("entered", true).apply() }

    fun todaySet(date: LocalDate = LocalDate.now(cityZone())): PrayerSet =
        PrayerTimes.compute(date.year, date.monthValue, date.dayOfMonth, lat, lng, tzHoursFor(date), method, asr, highLat)

    /** The zone the times are computed in: the chosen city's zone, or the device's for a GPS fix. */
    fun cityZone(): java.time.ZoneId {
        val city = Cities.all.firstOrNull { it.label == cityLabel || it.name == cityLabel }
        return if (city != null) java.time.ZoneId.of(city.zone) else java.time.ZoneId.systemDefault()
    }

    /**
     * UTC offset in hours for that date. Read from the zone rules every time, so the Egyptian
     * summer time (and every other DST) is respected instead of a fixed +2.
     */
    fun tzHoursFor(date: LocalDate): Double =
        cityZone().rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0

    fun nowLocal(): LocalDateTime = LocalDateTime.now(cityZone())

    fun nextPrayer(now: LocalDateTime = nowLocal()): Triple<String, Double, LocalDate> {
        val set = todaySet(now.toLocalDate())
        val list = set.ordered()
        val current = now.hour + now.minute / 60.0 + now.second / 3600.0
        for ((name, h) in list) {
            if (!h.isNaN() && h > current) return Triple(name, h, now.toLocalDate())
        }
        val tomorrow = now.toLocalDate().plusDays(1)
        val tset = todaySet(tomorrow)
        // A field can be NaN at high latitude; fall back to the first prayer we could compute.
        val firstNext = tset.ordered().firstOrNull { !it.second.isNaN() }
        return Triple(firstNext?.first ?: "الفجر", firstNext?.second ?: Double.NaN, tomorrow)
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
