package com.mstudio.mawaqit.notify

import com.mstudio.mawaqit.data.PrayerSet
import java.time.LocalDate
import java.time.LocalDateTime

/** One scheduled alarm: which prayer, whether it is the reminder or the adhan, and when. */
data class AlarmSlot(val prayer: String, val reminder: Boolean, val at: LocalDateTime, val requestCode: Int)

/**
 * Pure reminder maths: no Android calls, so it can be checked on its own.
 * Sunrise (index 1) never gets an alarm, and anything already in the past is skipped.
 */
object Reminders {
    fun slotsFor(date: LocalDate, set: PrayerSet, preMinutes: Int, now: LocalDateTime): List<AlarmSlot> {
        val out = ArrayList<AlarmSlot>()
        set.ordered().forEachIndexed { idx, pair ->
            if (idx == 1) return@forEachIndexed
            val hours = pair.second
            if (hours.isNaN()) return@forEachIndexed
            val at = date.atStartOfDay().plusMinutes(Math.round(hours * 60))
            if (at.isAfter(now)) out.add(AlarmSlot(pair.first, false, at, date.dayOfYear * 10 + idx))
            if (preMinutes > 0) {
                val reminder = at.minusMinutes(preMinutes.toLong())
                if (reminder.isAfter(now)) out.add(AlarmSlot(pair.first, true, reminder, 5000 + date.dayOfYear * 10 + idx))
            }
        }
        return out
    }
}
