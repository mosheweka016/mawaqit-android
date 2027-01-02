package com.mstudio.mawaqit.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A Hijri occasion and the Gregorian day it falls on, as the app shows it. */
data class Occasion(val title: String, val date: LocalDate, val hijriDay: Int, val hijriMonth: Int) {
    fun hijriLabel(): String = "${hijriDay} ${Hijri.monthName(hijriMonth)}"
    fun daysLeft(from: LocalDate): Long = ChronoUnit.DAYS.between(from, date)
}

/**
 * The occasions the app reminds him about. They are worked out from the Hijri date the app already
 * uses, so a moved moon sighting (Store.hijriOffset) moves them too.
 */
object Occasions {

    /** Every occasion in the coming year, soonest first. */
    fun upcoming(from: LocalDate, withinDays: Long = 400): List<Occasion> {
        val out = ArrayList<Occasion>()
        var d = from
        val end = from.plusDays(withinDays)
        while (!d.isAfter(end)) {
            val (day, month, _) = Hijri.parts(d)
            if (month in 1..12 && day in 1..30) {
                Hijri.events(month, day).forEach { title ->
                    // عيد الفطر spans three days in practice; the first day is the one we remind about.
                    out.add(Occasion(title, d, day, month))
                }
            }
            d = d.plusDays(1)
        }
        return out.sortedBy { it.date }
    }

    /** The first occasion still to come. */
    fun next(from: LocalDate): Occasion? = upcoming(from, 400).firstOrNull { !it.date.isBefore(from) }

    /** The occasions that need a reminder on this day, given how many days ahead he asked for. */
    fun dueOn(day: LocalDate, daysBefore: Int): List<Occasion> =
        upcoming(day, 400).filter { it.date.minusDays(daysBefore.toLong()) == day }
}
