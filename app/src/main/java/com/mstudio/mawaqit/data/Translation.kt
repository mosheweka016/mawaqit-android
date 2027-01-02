package com.mstudio.mawaqit.data

import android.content.Context

/**
 * English meaning of every ayah, bundled in the APK so it works with no connection.
 * The text is Abdullah Yusuf Ali's translation, which is in the public domain; it is stored one
 * line per surah, ayahs separated by U+241E, the same way quran.txt holds the Arabic.
 */
object Translation {
    const val LABEL = "الإنجليزية — يوسف علي"

    @Volatile
    private var loaded: Map<Int, List<String>>? = null

    private fun load(context: Context): Map<Int, List<String>> {
        loaded?.let { return it }
        synchronized(this) {
            loaded?.let { return it }
            val map = HashMap<Int, List<String>>()
            try {
                context.assets.open("quran_en.txt").bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        if (line.isBlank()) return@forEach
                        val bar = line.indexOf('|')
                        if (bar <= 0) return@forEach
                        val n = line.substring(0, bar).toIntOrNull() ?: return@forEach
                        map[n] = line.substring(bar + 1).split('\u241E')
                    }
                }
            } catch (t: Throwable) {
            }
            loaded = map
            return map
        }
    }

    fun ayah(context: Context, surah: Int, ayah: Int): String =
        load(context)[surah]?.getOrNull(ayah - 1)?.trim().orEmpty()

    fun available(context: Context): Boolean = load(context).isNotEmpty()
}
