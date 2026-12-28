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
    private var loaded: List<Surah>? = null

    fun all(context: Context): List<Surah> {
        loaded?.let { return it }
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

    /** Simple in-memory search across surah names and ayah text. */
    fun search(context: Context, query: String, limit: Int = 40): List<Pair<Surah, Int>> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val out = ArrayList<Pair<Surah, Int>>()
        for (s in all(context)) {
            if (s.name.contains(q)) out.add(s to 0)
            s.ayahs.forEachIndexed { i, a ->
                if (out.size < limit && a.contains(q)) out.add(s to (i + 1))
            }
            if (out.size >= limit) break
        }
        return out
    }
}
