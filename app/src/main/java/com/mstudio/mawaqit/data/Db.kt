package com.mstudio.mawaqit.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

class Db(context: Context) : SQLiteOpenHelper(context, "mawaqit.db", null, 6) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE prayer_settings (id INTEGER PRIMARY KEY CHECK (id = 1), method TEXT, asr_method TEXT, high_lat_rule TEXT, offsets TEXT)")
        db.execSQL("CREATE TABLE locations (id INTEGER PRIMARY KEY AUTOINCREMENT, label TEXT, lat REAL, lng REAL, is_default INTEGER, source TEXT)")
        db.execSQL("CREATE TABLE reminders (prayer TEXT PRIMARY KEY, offset_min INTEGER, enabled INTEGER, sound TEXT, adhan_enabled INTEGER, reminder_enabled INTEGER)")
        db.execSQL("CREATE TABLE adhkar_progress (category_id TEXT, item_id TEXT, count INTEGER, day TEXT, PRIMARY KEY (category_id, item_id, day))")
        db.execSQL("CREATE TABLE bookmarks (surah INTEGER, ayah INTEGER, note TEXT, created_at TEXT, PRIMARY KEY (surah, ayah))")
        db.execSQL("CREATE TABLE reading_progress (surah INTEGER PRIMARY KEY, ayah INTEGER, updated_at TEXT)")
        db.execSQL("CREATE TABLE prayer_log (prayer TEXT, day TEXT, status TEXT, PRIMARY KEY (prayer, day))")
        db.execSQL("CREATE TABLE daily_cache (day TEXT PRIMARY KEY, prayer_times TEXT, fetched_at TEXT)")
        db.execSQL("CREATE TABLE activity (day TEXT PRIMARY KEY, pages INTEGER, adhkar INTEGER)")
        db.execSQL("CREATE TABLE read_pages (day TEXT, page INTEGER, PRIMARY KEY (day, page))")
        db.execSQL("CREATE TABLE adhkar_fav (item_id TEXT PRIMARY KEY)")
        db.execSQL("CREATE TABLE tafsir (surah INTEGER, ayah INTEGER, text TEXT, PRIMARY KEY (surah, ayah))")
        db.execSQL("CREATE TABLE quran_fav (surah INTEGER, ayah INTEGER, created_at TEXT, PRIMARY KEY (surah, ayah))")
        db.execSQL("CREATE TABLE playlists (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, created_at TEXT)")
        db.execSQL("CREATE TABLE playlist_items (playlist_id INTEGER, surah INTEGER, ayah INTEGER, position INTEGER)")
        db.execSQL("CREATE TABLE hifz (surah INTEGER, from_ayah INTEGER, to_ayah INTEGER, added_at TEXT, next_review TEXT, step INTEGER, PRIMARY KEY (surah, from_ayah))")
        db.execSQL("INSERT INTO prayer_settings (id, method, asr_method, high_lat_rule, offsets) VALUES (1, 'egypt', 'shafii', 'none', '{}')")
        db.execSQL("INSERT INTO locations (label, lat, lng, is_default, source) VALUES ('القاهرة، مصر', 30.0444, 31.2357, 1, 'manual')")
        for (p in listOf("fajr", "dhuhr", "asr", "maghrib", "isha")) {
            db.execSQL("INSERT INTO reminders (prayer, offset_min, enabled, sound, adhan_enabled, reminder_enabled) VALUES ('$p', 0, 1, 'adhan', 1, 1)")
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 6) {
            try {
                db.execSQL("CREATE TABLE IF NOT EXISTS hifz (surah INTEGER, from_ayah INTEGER, to_ayah INTEGER, added_at TEXT, next_review TEXT, step INTEGER, PRIMARY KEY (surah, from_ayah))")
            } catch (t: Throwable) {
            }
        }
        if (oldVersion < 5) {
            try {
                db.execSQL("CREATE TABLE IF NOT EXISTS quran_fav (surah INTEGER, ayah INTEGER, created_at TEXT, PRIMARY KEY (surah, ayah))")
                db.execSQL("CREATE TABLE IF NOT EXISTS playlists (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, created_at TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS playlist_items (playlist_id INTEGER, surah INTEGER, ayah INTEGER, position INTEGER)")
            } catch (t: Throwable) {
            }
        }
        if (oldVersion < 4) {
            try {
                db.execSQL("CREATE TABLE IF NOT EXISTS tafsir (surah INTEGER, ayah INTEGER, text TEXT, PRIMARY KEY (surah, ayah))")
            } catch (t: Throwable) {
            }
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE reminders ADD COLUMN adhan_enabled INTEGER DEFAULT 1")
            } catch (t: Throwable) {
            }
            try {
                db.execSQL("ALTER TABLE reminders ADD COLUMN reminder_enabled INTEGER DEFAULT 1")
            } catch (t: Throwable) {
            }
            for (p in listOf("fajr", "dhuhr", "asr", "maghrib", "isha")) {
                try {
                    db.execSQL("INSERT OR IGNORE INTO reminders (prayer, offset_min, enabled, sound, adhan_enabled, reminder_enabled) VALUES (?, 0, 1, 'adhan', 1, 1)", arrayOf(p))
                } catch (t: Throwable) {
                }
            }
        }
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS read_pages (day TEXT, page INTEGER, PRIMARY KEY (day, page))")
            db.execSQL("CREATE TABLE IF NOT EXISTS adhkar_fav (item_id TEXT PRIMARY KEY)")
        }
    }

    fun toggleFav(itemId: String): Boolean {
        val db = writableDatabase
        val exists = db.rawQuery("SELECT 1 FROM adhkar_fav WHERE item_id = ?", arrayOf(itemId)).use { it.count > 0 }
        if (exists) db.execSQL("DELETE FROM adhkar_fav WHERE item_id = ?", arrayOf(itemId))
        else db.execSQL("INSERT OR REPLACE INTO adhkar_fav (item_id) VALUES (?)", arrayOf(itemId))
        return !exists
    }

    fun isFav(itemId: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM adhkar_fav WHERE item_id = ?", arrayOf(itemId)).use { it.count > 0 }

    fun favIds(): Set<String> {
        val out = HashSet<String>()
        readableDatabase.rawQuery("SELECT item_id FROM adhkar_fav", null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    fun setting(key: String, def: String): String {
        readableDatabase.rawQuery("SELECT $key FROM prayer_settings WHERE id = 1", null).use { c ->
            return if (c.moveToFirst() && c.getString(0) != null) c.getString(0) else def
        }
    }

    fun setSetting(key: String, value: String) {
        writableDatabase.execSQL("UPDATE prayer_settings SET $key = ? WHERE id = 1", arrayOf(value))
    }

    fun defaultLocation(): Triple<String, Double, Double> {
        readableDatabase.rawQuery("SELECT label, lat, lng FROM locations WHERE is_default = 1 LIMIT 1", null).use { c ->
            if (c.moveToFirst()) return Triple(c.getString(0), c.getDouble(1), c.getDouble(2))
        }
        return Triple("القاهرة، مصر", 30.0444, 31.2357)
    }

    fun setDefaultLocation(label: String, lat: Double, lng: Double, source: String) {
        val db = writableDatabase
        db.execSQL("UPDATE locations SET is_default = 0")
        db.execSQL("DELETE FROM locations WHERE label = ?", arrayOf(label))
        db.execSQL("INSERT INTO locations (label, lat, lng, is_default, source) VALUES (?, ?, ?, 1, ?)", arrayOf(label, lat, lng, source))
        db.execSQL("DELETE FROM daily_cache")
    }

    fun addDhikr(categoryId: String, itemId: String, delta: Int, day: String) {
        // ON CONFLICT ... DO UPDATE needs SQLite 3.24 (API 29); minSdk is 26, so read then write.
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("category_id", categoryId)
            put("item_id", itemId)
            put("count", dhikrCount(categoryId, itemId, day) + delta)
            put("day", day)
        }
        db.insertWithOnConflict("adhkar_progress", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        bumpActivity(day, adhkar = delta)
    }

    fun dhikrCount(categoryId: String, itemId: String, day: String): Int {
        readableDatabase.rawQuery("SELECT count FROM adhkar_progress WHERE category_id = ? AND item_id = ? AND day = ?", arrayOf(categoryId, itemId, day)).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun dhikrDoneToday(categoryId: String, day: String): Int {
        readableDatabase.rawQuery("SELECT item_id FROM adhkar_progress WHERE category_id = ? AND day = ? AND count > 0", arrayOf(categoryId, day)).use { c ->
            return c.count
        }
    }

    fun dhikrTotalThisMonth(prefix: String): Int {
        readableDatabase.rawQuery("SELECT COALESCE(SUM(count),0) FROM adhkar_progress WHERE day LIKE ?", arrayOf("$prefix%")).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    private fun bumpActivity(day: String, pages: Int = 0, adhkar: Int = 0) {
        val db = writableDatabase
        var p = pages
        var a = adhkar
        db.rawQuery("SELECT pages, adhkar FROM activity WHERE day = ?", arrayOf(day)).use { c ->
            if (c.moveToFirst()) {
                p += c.getInt(0)
                a += c.getInt(1)
            }
        }
        val cv = ContentValues().apply {
            put("day", day)
            put("pages", p)
            put("adhkar", a)
        }
        db.insertWithOnConflict("activity", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun addPages(day: String, pages: Int) = bumpActivity(day, pages = pages)

    /** Records the mushaf pages of an opened surah; returns how many were new today. */
    fun markPages(day: String, pages: List<Int>): Int {
        var added = 0
        for (p in pages.distinct()) {
            try {
                val cv = ContentValues().apply {
                    put("day", day)
                    put("page", p)
                }
                // -1 means the page was already counted today, so it is not counted twice.
                if (writableDatabase.insertWithOnConflict("read_pages", null, cv, SQLiteDatabase.CONFLICT_IGNORE) != -1L) added++
            } catch (t: Throwable) {
            }
        }
        if (added > 0) bumpActivity(day, pages = added)
        return added
    }

    fun readingProgress(surah: Int): Int? =
        readableDatabase.rawQuery("SELECT ayah FROM reading_progress WHERE surah = ?", arrayOf(surah.toString())).use { c ->
            if (c.moveToFirst()) c.getInt(0) else null
        }

    fun clearTable(table: String) {
        try {
            writableDatabase.execSQL("DELETE FROM $table")
        } catch (t: Throwable) {
        }
    }

    fun pagesReadThisMonth(prefix: String): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM read_pages WHERE day LIKE ?", arrayOf("$prefix%")).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun allRows(table: String, columns: List<String>): List<List<String>> {
        val out = ArrayList<List<String>>()
        readableDatabase.rawQuery("SELECT ${columns.joinToString(",")} FROM $table", null).use { c ->
            while (c.moveToNext()) {
                out.add(columns.indices.map { i -> if (c.isNull(i)) "" else c.getString(i) })
            }
        }
        return out
    }

    fun insertRow(table: String, columns: List<String>, values: List<String>) {
        val placeholders = columns.joinToString(",") { "?" }
        writableDatabase.execSQL("INSERT OR REPLACE INTO $table (${columns.joinToString(",")}) VALUES ($placeholders)", values.toTypedArray())
    }

    fun pagesThisMonth(prefix: String): Int {
        readableDatabase.rawQuery("SELECT COALESCE(SUM(pages),0) FROM activity WHERE day LIKE ?", arrayOf("$prefix%")).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun activityMap(since: String): Map<String, Int> {
        val out = HashMap<String, Int>()
        readableDatabase.rawQuery("SELECT day, pages + adhkar FROM activity WHERE day >= ? ORDER BY day", arrayOf(since)).use { c ->
            while (c.moveToNext()) out[c.getString(0)] = c.getInt(1)
        }
        return out
    }

    fun streak(today: LocalDate): Int {
        val map = activityMap(today.minusDays(60).toString())
        var d = today
        var n = 0
        while (true) {
            val v = map[d.toString()] ?: 0
            if (v <= 0) break
            n++
            d = d.minusDays(1)
        }
        return n
    }

    fun toggleBookmark(surah: Int, ayah: Int): Boolean {
        val db = writableDatabase
        val exists = db.rawQuery("SELECT 1 FROM bookmarks WHERE surah = ? AND ayah = ?", arrayOf(surah.toString(), ayah.toString())).use { it.count > 0 }
        if (exists) db.execSQL("DELETE FROM bookmarks WHERE surah = ? AND ayah = ?", arrayOf(surah, ayah))
        else {
            val cv = ContentValues().apply {
                put("surah", surah); put("ayah", ayah); put("note", ""); put("created_at", LocalDate.now().toString())
            }
            db.insert("bookmarks", null, cv)
        }
        return !exists
    }

    fun setBookmarkNote(surah: Int, ayah: Int, note: String) {
        writableDatabase.execSQL("UPDATE bookmarks SET note = ? WHERE surah = ? AND ayah = ?", arrayOf(note, surah, ayah))
    }

    fun bookmarksWithNotes(): List<Triple<Int, Int, String>> {
        val out = ArrayList<Triple<Int, Int, String>>()
        readableDatabase.rawQuery("SELECT surah, ayah, COALESCE(note, '') FROM bookmarks ORDER BY created_at DESC, surah, ayah", null).use { c ->
            while (c.moveToNext()) out.add(Triple(c.getInt(0), c.getInt(1), c.getString(2) ?: ""))
        }
        return out
    }

    fun isBookmarked(surah: Int, ayah: Int): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM bookmarks WHERE surah = ? AND ayah = ?", arrayOf(surah.toString(), ayah.toString())).use { it.count > 0 }

    fun bookmarkCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM bookmarks", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    fun setReadingProgress(surah: Int, ayah: Int) {
        // REPLACE instead of ON CONFLICT ... DO UPDATE: the upsert syntax needs SQLite 3.24 (API 29)
        // and minSdk here is 26, so it failed silently on Android 8 and 9.
        val today = LocalDate.now().toString()
        val cv = ContentValues().apply {
            put("surah", surah)
            put("ayah", ayah)
            put("updated_at", today)
        }
        writableDatabase.insertWithOnConflict("reading_progress", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun adhanEnabled(prayer: String, def: Boolean = true): Boolean =
        readableDatabase.rawQuery("SELECT adhan_enabled FROM reminders WHERE prayer = ?", arrayOf(prayer)).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getInt(0) != 0 else def
        }

    fun reminderEnabled(prayer: String, def: Boolean = true): Boolean =
        readableDatabase.rawQuery("SELECT reminder_enabled FROM reminders WHERE prayer = ?", arrayOf(prayer)).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getInt(0) != 0 else def
        }

    fun setAdhanEnabled(prayer: String, on: Boolean) {
        writableDatabase.execSQL("UPDATE reminders SET adhan_enabled = ? WHERE prayer = ?", arrayOf(if (on) 1 else 0, prayer))
        writableDatabase.execSQL("INSERT OR IGNORE INTO reminders (prayer, offset_min, enabled, sound, adhan_enabled, reminder_enabled) VALUES (?, 0, 1, 'adhan', ?, 1)", arrayOf(prayer, if (on) 1 else 0))
    }

    fun setReminderEnabled(prayer: String, on: Boolean) {
        writableDatabase.execSQL("UPDATE reminders SET reminder_enabled = ? WHERE prayer = ?", arrayOf(if (on) 1 else 0, prayer))
        writableDatabase.execSQL("INSERT OR IGNORE INTO reminders (prayer, offset_min, enabled, sound, adhan_enabled, reminder_enabled) VALUES (?, 0, 1, 'adhan', 1, ?)", arrayOf(prayer, if (on) 1 else 0))
    }

    fun tafsir(surah: Int, ayah: Int): String? =
        readableDatabase.rawQuery("SELECT text FROM tafsir WHERE surah = ? AND ayah = ?", arrayOf(surah.toString(), ayah.toString())).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    fun saveTafsir(surah: Int, ayah: Int, text: String) {
        writableDatabase.execSQL("INSERT OR REPLACE INTO tafsir (surah, ayah, text) VALUES (?, ?, ?)", arrayOf(surah, ayah, text))
    }

    fun toggleQuranFav(surah: Int, ayah: Int): Boolean {
        val db = writableDatabase
        val exists = db.rawQuery("SELECT 1 FROM quran_fav WHERE surah = ? AND ayah = ?", arrayOf(surah.toString(), ayah.toString())).use { it.count > 0 }
        if (exists) db.execSQL("DELETE FROM quran_fav WHERE surah = ? AND ayah = ?", arrayOf(surah, ayah))
        else db.execSQL("INSERT OR REPLACE INTO quran_fav (surah, ayah, created_at) VALUES (?, ?, ?)", arrayOf(surah, ayah, LocalDate.now().toString()))
        return !exists
    }

    fun isQuranFav(surah: Int, ayah: Int): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM quran_fav WHERE surah = ? AND ayah = ?", arrayOf(surah.toString(), ayah.toString())).use { it.count > 0 }

    fun quranFavs(): List<Pair<Int, Int>> {
        val out = ArrayList<Pair<Int, Int>>()
        readableDatabase.rawQuery("SELECT surah, ayah FROM quran_fav ORDER BY created_at DESC, surah, ayah", null).use { c ->
            while (c.moveToNext()) out.add(c.getInt(0) to c.getInt(1))
        }
        return out
    }

    fun createPlaylist(name: String): Long =
        writableDatabase.insert("playlists", null, ContentValues().apply {
            put("name", name)
            put("created_at", LocalDate.now().toString())
        })

    fun playlists(): List<Pair<Long, String>> {
        val out = ArrayList<Pair<Long, String>>()
        readableDatabase.rawQuery("SELECT id, name FROM playlists ORDER BY id", null).use { c ->
            while (c.moveToNext()) out.add(c.getLong(0) to (c.getString(1) ?: "قائمة"))
        }
        return out
    }

    fun deletePlaylist(id: Long) {
        writableDatabase.execSQL("DELETE FROM playlists WHERE id = ?", arrayOf(id))
        writableDatabase.execSQL("DELETE FROM playlist_items WHERE playlist_id = ?", arrayOf(id))
    }

    fun addToPlaylist(playlistId: Long, surah: Int, ayah: Int) {
        val pos = readableDatabase.rawQuery("SELECT COALESCE(MAX(position), 0) + 1 FROM playlist_items WHERE playlist_id = ?", arrayOf(playlistId.toString())).use {
            if (it.moveToFirst()) it.getInt(0) else 1
        }
        writableDatabase.execSQL("INSERT INTO playlist_items (playlist_id, surah, ayah, position) VALUES (?, ?, ?, ?)", arrayOf(playlistId, surah, ayah, pos))
    }

    fun playlistItems(playlistId: Long): List<Pair<Int, Int>> {
        val out = ArrayList<Pair<Int, Int>>()
        readableDatabase.rawQuery("SELECT surah, ayah FROM playlist_items WHERE playlist_id = ? ORDER BY position", arrayOf(playlistId.toString())).use { c ->
            while (c.moveToNext()) out.add(c.getInt(0) to c.getInt(1))
        }
        return out
    }

    fun removeFromPlaylist(playlistId: Long, surah: Int, ayah: Int) {
        writableDatabase.execSQL("DELETE FROM playlist_items WHERE playlist_id = ? AND surah = ? AND ayah = ?", arrayOf(playlistId, surah, ayah))
    }


    // ---- Hifz: the ranges he is memorising, and when each one comes back for review. ----

    fun hifzAll(): List<HifzRange> {
        val out = ArrayList<HifzRange>()
        readableDatabase.rawQuery(
            "SELECT surah, from_ayah, to_ayah, next_review, step FROM hifz ORDER BY surah, from_ayah", null
        ).use { c ->
            while (c.moveToNext()) {
                out.add(HifzRange(c.getInt(0), c.getInt(1), c.getInt(2), c.getString(3) ?: "", c.getInt(4)))
            }
        }
        return out
    }

    fun hifzDue(today: String): List<HifzRange> = hifzAll().filter { it.nextReview <= today }

    fun addHifz(surah: Int, from: Int, to: Int, today: String) {
        writableDatabase.execSQL(
            "INSERT OR REPLACE INTO hifz (surah, from_ayah, to_ayah, added_at, next_review, step) VALUES (?, ?, ?, ?, ?, 0)",
            arrayOf(surah, from, to, today, today)
        )
    }

    fun removeHifz(surah: Int, from: Int) {
        writableDatabase.execSQL("DELETE FROM hifz WHERE surah = ? AND from_ayah = ?", arrayOf(surah, from))
    }

    /** A finished review moves the range along 1, 3, 7, 14, 30 days. */
    fun reviewHifz(surah: Int, from: Int, today: String): Int {
        val gaps = intArrayOf(1, 3, 7, 14, 30)
        val row = hifzAll().firstOrNull { it.surah == surah && it.from == from } ?: return 0
        val step = (row.step + 1).coerceAtMost(gaps.size)
        val next = LocalDate.parse(today).plusDays(gaps[(step - 1).coerceIn(0, gaps.size - 1)].toLong()).toString()
        writableDatabase.execSQL(
            "UPDATE hifz SET step = ?, next_review = ? WHERE surah = ? AND from_ayah = ?",
            arrayOf(step, next, surah, from)
        )
        return step
    }

    // ---- Wird / khatma: how many pages he has read since the plan started. ----

    fun pagesSince(day: String): Int =
        readableDatabase.rawQuery("SELECT COUNT(DISTINCT page) FROM read_pages WHERE day >= ?", arrayOf(day)).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    fun pagesOn(day: String): Int =
        readableDatabase.rawQuery("SELECT COUNT(DISTINCT page) FROM read_pages WHERE day = ?", arrayOf(day)).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }

    fun khatmaDays(days: Int, since: String): List<Pair<String, Int>> {
        val out = ArrayList<Pair<String, Int>>()
        readableDatabase.rawQuery(
            "SELECT day, COUNT(DISTINCT page) FROM read_pages WHERE day >= ? GROUP BY day ORDER BY day", arrayOf(since)
        ).use { c ->
            while (c.moveToNext()) out.add(c.getString(0) to c.getInt(1))
        }
        return out
    }

    fun clearAll() {
        val db = writableDatabase
        for (t in listOf(
            "adhkar_progress", "bookmarks", "reading_progress", "prayer_log", "daily_cache",
            "activity", "read_pages", "adhkar_fav", "quran_fav", "playlists", "playlist_items", "tafsir",
            // A real reset: the saved location, the per-prayer switches and the calculation settings
            // used to survive "مسح البيانات" and come back on the next launch.
            "locations", "reminders", "prayer_settings"
        )) {
            db.execSQL("DELETE FROM $t")
        }
    }
}

/** One memorised range and the day it next comes up for review. */
data class HifzRange(val surah: Int, val from: Int, val to: Int, val nextReview: String, val step: Int)
