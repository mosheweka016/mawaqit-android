package com.mstudio.mawaqit.data

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Hijri {
    private val monthNames = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val dayNames = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

    fun monthName(month: Int): String = monthNames[(month - 1).coerceIn(0, 11)]

    /** The Hijri date can sit a day off the local moon sighting; the user moves it here. */
    private fun shift(date: LocalDate): LocalDate = date.plusDays(Store.hijriOffset.toLong())

    fun of(date: LocalDate): String = try {
        val h = HijrahDate.from(shift(date))
        "${h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)} ${monthNames[h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(java.time.temporal.ChronoField.YEAR)}"
    } catch (t: Throwable) {
        ""
    }

    fun weekday(date: LocalDate): String = dayNames[date.dayOfWeek.value - 1]

    fun parts(date: LocalDate): Triple<Int, Int, Int> = try {
        val h = HijrahDate.from(shift(date))
        Triple(
            h.get(java.time.temporal.ChronoField.DAY_OF_MONTH),
            h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR),
            h.get(java.time.temporal.ChronoField.YEAR)
        )
    } catch (t: Throwable) {
        Triple(0, 0, 0)
    }

    fun monthName(month: Int): String = monthNames.getOrNull(month - 1) ?: ""

    /** First day of a Hijri month, before the user's offset. */
    fun rawFirstOfMonth(year: Int, month: Int): LocalDate = try {
        LocalDate.from(HijrahDate.of(year, month, 1))
    } catch (t: Throwable) {
        LocalDate.now()
    }

    fun rawMonthLength(year: Int, month: Int): Int = try {
        HijrahDate.of(year, month, 1).lengthOfMonth()
    } catch (t: Throwable) {
        29
    }

    /** First day of the month as the app shows it (moved by the user's offset). */
    fun firstOfMonth(year: Int, month: Int): LocalDate =
        rawFirstOfMonth(year, month).minusDays(Store.hijriOffset.toLong())

    fun monthLength(year: Int, month: Int): Int = rawMonthLength(year, month)

    /** Well-known Islamic dates, by Hijri month and day. */
    fun events(month: Int, day: Int): List<String> = when (month to day) {
        1 to 1 -> listOf("رأس السنة الهجرية")
        1 to 10 -> listOf("يوم عاشوراء")
        3 to 12 -> listOf("المولد النبوي")
        7 to 27 -> listOf("الإسراء والمعراج")
        8 to 15 -> listOf("ليلة النصف من شعبان")
        9 to 1 -> listOf("أول رمضان")
        9 to 27 -> listOf("ليلة القدر (المرجّحة)")
        10 to 1 -> listOf("عيد الفطر")
        12 to 9 -> listOf("يوم عرفة")
        12 to 10 -> listOf("عيد الأضحى")
        else -> emptyList()
    }

    fun eventsInMonth(year: Int, month: Int): List<Pair<Int, String>> {
        val out = ArrayList<Pair<Int, String>>()
        for (d in 1..monthLength(year, month)) {
            events(month, d).forEach { out.add(d to it) }
        }
        return out
    }

    fun gregorian(date: LocalDate): String {
        // Arabic month names with Latin digits, so it matches the rest of the screens.
        val f = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ar-EG-u-nu-latn"))
        return date.format(f)
    }
}
