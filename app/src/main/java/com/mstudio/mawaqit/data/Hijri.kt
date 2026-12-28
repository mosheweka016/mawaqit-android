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

    fun of(date: LocalDate): String = try {
        val h = HijrahDate.from(date)
        "${h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)} ${monthNames[h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(java.time.temporal.ChronoField.YEAR)}"
    } catch (t: Throwable) {
        ""
    }

    fun weekday(date: LocalDate): String = dayNames[date.dayOfWeek.value - 1]

    fun gregorian(date: LocalDate): String {
        val f = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar"))
        return date.format(f)
    }
}
