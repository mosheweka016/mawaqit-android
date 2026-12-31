package com.mstudio.mawaqit.data

import android.content.Context

data class Surah(
    val number: Int,
    val name: String,
    val revelation: String,
    val ayahs: List<String>,
    val pages: List<Int> = emptyList(),
    val juz: List<Int> = emptyList()
) {
    val firstPage: Int get() = pages.firstOrNull() ?: 1
    val firstJuz: Int get() = juz.firstOrNull() ?: 1
    val pageCount: Int get() = pages.distinct().size
}

object QuranRepo {
    @Volatile
    private var loaded: List<Surah>? = null

    fun all(context: Context): List<Surah> {
        loaded?.let { return it }
        synchronized(this) {
            loaded?.let { return it }
            return load(context)
        }
    }

    private fun load(context: Context): List<Surah> {
        val list = ArrayList<Surah>()
        try {
            context.assets.open("quran.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    if (line.isBlank()) return@forEach
                    val parts = line.split("|")
                    if (parts.size < 7) return@forEach
                    val num = parts[0].toIntOrNull() ?: return@forEach
                    val pages = parts[4].split(",").mapNotNull { it.trim().toIntOrNull() }
                    val juz = parts[5].split(",").mapNotNull { it.trim().toIntOrNull() }
                    list.add(Surah(num, parts[1], parts[2], parts[6].split("\u241E"), pages, juz))
                }
            }
        } catch (t: Throwable) {
        }
        loaded = list
        return list
    }

    fun surah(context: Context, number: Int): Surah? = all(context).firstOrNull { it.number == number }

    /** Strips diacritics and unifies letter shapes so a plain-typed word matches the mushaf text. */
    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val code = ch.code
            val skip = (code in 0x064B..0x065F) || code == 0x0670 || code == 0x0640 ||
                (code in 0x06D6..0x06ED) || code == 0x0610 || (code in 0x0612..0x061A)
            if (skip) continue
            val out = when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ا' -> 'ا'
                'ى', 'ي' -> 'ي'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                'ة' -> 'ه'
                'ء' -> 'ء'
                else -> ch
            }
            sb.append(out)
        }
        return sb.toString()
    }

    /** Search by a word or phrase anywhere in the mushaf; returns surah + ayah pairs. */
    fun search(context: Context, query: String, limit: Int = 40): List<Pair<Surah, Int>> {
        val raw = query.trim()
        if (raw.length < 2) return emptyList()
        val q = normalize(raw)
        val out = ArrayList<Pair<Surah, Int>>()
        for (s in all(context)) {
            if (s.name.contains(raw) || normalize(s.name).contains(q)) out.add(s to 0)
            s.ayahs.forEachIndexed { i, a ->
                if (out.size < limit && normalize(a).contains(q)) out.add(s to (i + 1))
            }
            if (out.size >= limit) break
        }
        return out
    }
}
