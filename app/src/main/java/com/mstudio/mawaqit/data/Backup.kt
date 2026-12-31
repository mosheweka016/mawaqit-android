package com.mstudio.mawaqit.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object Backup {

    private val tables = mapOf(
        "adhkar_progress" to listOf("category_id", "item_id", "count", "day"),
        "bookmarks" to listOf("surah", "ayah", "note", "created_at"),
        "reading_progress" to listOf("surah", "ayah", "updated_at"),
        "activity" to listOf("day", "pages", "adhkar"),
        "read_pages" to listOf("day", "page"),
        "quran_fav" to listOf("surah", "ayah", "created_at"),
        "playlists" to listOf("id", "name", "created_at"),
        "playlist_items" to listOf("playlist_id", "surah", "ayah", "position")
    )

    fun snapshot(): String {
        val s = Store.stats()
        val root = JSONObject()
        root.put("app", "mawaqit")
        root.put("version", 1)
        root.put("exported_at", LocalDate.now().toString())
        val settings = JSONObject()
        settings.put("city", Store.cityLabel)
        settings.put("method", Store.method.id)
        settings.put("asr", Store.asr.id)
        settings.put("theme", Store.themeMode)
        settings.put("notifications", Store.notifications)
        settings.put("pre_adhan", Store.preAdhanMinutes)
        settings.put("name", Store.userName)
        settings.put("reciter", Store.reciterId)
        settings.put("repeat_times", Store.repeatTimes)
        settings.put("auto_next", Store.autoNext)
        settings.put("inline_tafsir", Store.inlineTafsir)
        settings.put("hijri_offset", Store.hijriOffset)
        settings.put("ramadan_theme", Store.ramadanTheme)
        settings.put("khatma_finished", Store.khatmaFinished)
        root.put("settings", settings)
        val stats = JSONObject()
        stats.put("pages_this_month", s.pages)
        stats.put("adhkar_this_month", s.adhkar)
        stats.put("streak_days", s.streak)
        stats.put("weekly_adherence", s.adherence)
        root.put("stats", stats)
        val data = JSONObject()
        tables.forEach { entry ->
            val name = entry.key
            val cols = entry.value
            val rows = try { Store.db.allRows(name, cols) } catch (t: Throwable) { emptyList() }
            val arr = JSONArray()
            rows.forEach { r -> arr.put(JSONArray(r)) }
            data.put(name, JSONObject().put("cols", JSONArray(cols)).put("rows", arr))
        }
        root.put("tables", data)
        return root.toString(2)
    }

    fun restore(text: String): Int {
        return try {
            val root = JSONObject(text)
            if (root.optString("app") != "mawaqit") return -1
            var count = 0
            val data = root.optJSONObject("tables")
            if (data != null) {
                tables.forEach { entry ->
                    val name = entry.key
                    val cols = entry.value
                    val t = data.optJSONObject(name) ?: return@forEach
                    val rows = t.optJSONArray("rows") ?: return@forEach
                    // These two carry their own ids, so a second restore would duplicate them.
                    if (name == "playlists" || name == "playlist_items") Store.db.clearTable(name)
                    for (i in 0 until rows.length()) {
                        val row = rows.optJSONArray(i) ?: continue
                        val values = ArrayList<String>()
                        for (j in cols.indices) values.add(row.optString(j, "0"))
                        try {
                            Store.db.insertRow(name, cols, values)
                            count++
                        } catch (e: Throwable) {
                        }
                    }
                }
            }
            val settings = root.optJSONObject("settings")
            if (settings != null) {
                val city = settings.optString("city", "")
                if (city.isNotEmpty()) {
                    // A GPS label ("موقعي الحالي") is not in the city list: keep the current location.
                    val match = Cities.all.firstOrNull { it.label == city || it.name == city }
                    if (match != null) Store.useCity(match)
                }
                CalcMethod.values().firstOrNull { it.id == settings.optString("method") }?.let { Store.useMethod(it) }
                AsrMethod.values().firstOrNull { it.id == settings.optString("asr") }?.let { Store.useAsr(it) }
                val theme = settings.optString("theme", "")
                if (theme.isNotEmpty()) Store.applyTheme(theme)
                if (settings.has("notifications")) Store.updateNotifications(settings.optBoolean("notifications"))
                if (settings.has("pre_adhan")) Store.updatePreAdhan(settings.optInt("pre_adhan", 10))
                val reciter = settings.optString("reciter", "")
                if (reciter.isNotEmpty() && Reciters.egypt.any { it.id == reciter }) Store.setReciter(reciter)
                if (settings.has("repeat_times")) Store.setRepeat(settings.optInt("repeat_times", 1))
                if (settings.has("auto_next")) Store.updateAutoNext(settings.optBoolean("auto_next", true))
                if (settings.has("inline_tafsir")) Store.updateInlineTafsir(settings.optBoolean("inline_tafsir", true))
                if (settings.has("hijri_offset")) Store.updateHijriOffset(settings.optInt("hijri_offset", 0))
                if (settings.has("ramadan_theme")) Store.updateRamadanTheme(settings.optBoolean("ramadan_theme", true))
                if (settings.has("khatma_finished")) Store.updateKhatmaFinished(settings.optInt("khatma_finished", 0))
            }
            count
        } catch (t: Throwable) {
            -1
        }
    }
}
