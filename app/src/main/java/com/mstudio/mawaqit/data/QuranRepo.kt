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

/** One ayah as it sits on a mushaf page. */
data class AyahRef(val surah: Int, val ayah: Int, val text: String, val surahName: String)

object MushafPages {
    const val TOTAL = 604

    @Volatile
    private var index: Map<Int, List<AyahRef>>? = null

    /** page number -> its ayahs, in reading order. Built once from the surah data. */
    fun index(context: Context): Map<Int, List<AyahRef>> {
        index?.let { return it }
        synchronized(this) {
            index?.let { return it }
            val map = LinkedHashMap<Int, MutableList<AyahRef>>()
            QuranRepo.all(context).forEach { s ->
                s.ayahs.forEachIndexed { i, text ->
                    val page = s.pages.getOrNull(i) ?: return@forEachIndexed
                    map.getOrPut(page) { ArrayList() }.add(AyahRef(s.number, i + 1, text, s.name))
                }
            }
            val built = map.toSortedMap()
            index = built
            return built
        }
    }

    fun page(context: Context, page: Int): List<AyahRef> = index(context)[page].orEmpty()

    /** The page a given ayah is printed on, or 1 when it is unknown. */
    fun pageOf(context: Context, surah: Int, ayah: Int): Int {
        val s = QuranRepo.surah(context, surah) ?: return 1
        return s.pages.getOrNull(ayah - 1) ?: s.pages.firstOrNull() ?: 1
    }

    /** The first surah that starts on this page, for the page header. */
    fun heading(context: Context, page: Int): String {
        val first = page(context, page).firstOrNull() ?: return ""
        val s = QuranRepo.surah(context, first.surah)
        return s?.name ?: first.surahName
    }
}
