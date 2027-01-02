package com.mstudio.mawaqit.data

import android.content.Context
import java.time.LocalDate

/**
 * آية اليوم: one ayah a day, the same one for everyone on the same date, walking through the
 * mushaf in order so a reader who opens the app daily covers the whole book in about 17 years.
 */
object DailyAyah {
    @Volatile
    private var flat: List<AyahRef>? = null

    private fun list(context: Context): List<AyahRef> {
        flat?.let { return it }
        synchronized(this) {
            flat?.let { return it }
            val out = ArrayList<AyahRef>(6236)
            QuranRepo.all(context).forEach { s ->
                s.ayahs.forEachIndexed { i, text -> out.add(AyahRef(s.number, i + 1, text, s.name)) }
            }
            flat = out
            return out
        }
    }

    fun of(context: Context, date: LocalDate): AyahRef? {
        val all = list(context)
        if (all.isEmpty()) return null
        val idx = Math.floorMod(date.toEpochDay(), all.size.toLong()).toInt()
        return all[idx]
    }
}
