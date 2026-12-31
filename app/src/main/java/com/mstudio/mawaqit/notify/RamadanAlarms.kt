package com.mstudio.mawaqit.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.PrayerTimes
import com.mstudio.mawaqit.data.Ramadan
import com.mstudio.mawaqit.data.Store
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * The Ramadan reminders: iftar, suhoor, the odd nights, i'tikaf and the daily sadaqah nudge.
 * Scheduled from the same city prayer times the app shows, and only inside the season.
 */
object RamadanAlarms {
    const val CHANNEL_ID = "ramadan"
    private const val BASE = 7000

    const val KIND_IFTAR = 1
    const val KIND_SUHOOR = 2
    const val KIND_QADR = 3
    const val KIND_ITIKAF = 4
    const val KIND_SADAQAH = 5

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val ch = NotificationChannel(CHANNEL_ID, "تنبيهات رمضان", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "الإفطار والسحور والليالي الوترية والاعتكاف وصدقة اليوم"
            enableVibration(true)
        }
        nm.createNotificationChannel(ch)
    }

    private fun intent(context: Context, kind: Int): Intent =
        Intent(context, RamadanReceiver::class.java).putExtra("kind", kind)

    private fun pending(context: Context, requestCode: Int, kind: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode, intent(context, kind),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun cancelAll(context: Context, days: Int = 12) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (i in 0 until days) {
            for (k in 1..5) {
                try {
                    am.cancel(pending(context, BASE + i * 10 + k, k))
                } catch (t: Throwable) {
                }
            }
        }
    }

    fun reschedule(context: Context, days: Int = 12) {
        cancelAll(context, days)
        if (!Store.ramadanNotifs) return
        val today = LocalDate.now(Store.cityZone())
        if (!Ramadan.inSeason(today)) return
        ensureChannel(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Store.nowLocal()
        for (i in 0 until days) {
            val date = today.plusDays(i.toLong())
            if (!Ramadan.inSeason(date)) continue
            if (Ramadan.isFastingDay(date)) {
                set(am, context, date, Ramadan.iftarHour(date) - Ramadan.IFTAR_REMINDER / 60.0, KIND_IFTAR, i, now)
                set(am, context, date, Ramadan.imsakHour(date) - Ramadan.SUHOOR_REMINDER / 60.0, KIND_SUHOOR, i, now)
                set(am, context, date, 12.0, KIND_SADAQAH, i, now)
            }
            if (Ramadan.isOddNight(date)) {
                set(am, context, date, 21.0, KIND_QADR, i, now)
            }
            if (Ramadan.inLastTen(date)) {
                set(am, context, date, 20.0, KIND_ITIKAF, i, now)
            }
        }
    }

    private fun set(
        am: AlarmManager, context: Context, date: LocalDate, hour: Double,
        kind: Int, index: Int, now: LocalDateTime
    ) {
        if (hour.isNaN()) return
        val at = date.atStartOfDay().plusSeconds(Math.round(hour * 3600.0))
        if (!at.isAfter(now)) return
        val millis = at.atZone(Store.cityZone()).toInstant().toEpochMilli()
        val pi = pending(context, BASE + index * 10 + kind, kind)
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } catch (t: Throwable) {
            try {
                am.set(AlarmManager.RTC_WAKEUP, millis, pi)
            } catch (t2: Throwable) {
            }
        }
    }
}

class RamadanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getIntExtra("kind", 0)
        try {
            Store.init(context)
        } catch (t: Throwable) {
        }
        if (!Store.ramadanNotifs) return
        val today = LocalDate.now(Store.cityZone())
        if (!Ramadan.inSeason(today)) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val (title, text) = when (kind) {
            RamadanAlarms.KIND_IFTAR -> "باقي ${Ramadan.IFTAR_REMINDER} دقيقة على الإفطار" to
                "الإفطار ${PrayerTimes.format12(Ramadan.iftarHour(today))} — ادعي قبل الفطار"
            RamadanAlarms.KIND_SUHOOR -> "وقت السحور" to
                "الإمساك ${PrayerTimes.format12(Ramadan.imsakHour(today))} — باقي ${Ramadan.SUHOOR_REMINDER} دقيقة"
            RamadanAlarms.KIND_QADR -> "الليلة ليلة وترية" to
                "من العشر الأواخر — «اللهم إنك عفو تحب العفو فاعف عني»"
            RamadanAlarms.KIND_ITIKAF -> "العشر الأواخر" to
                "وقت الاعتكاف — خصص ساعات في المسجد النهاردة"
            RamadanAlarms.KIND_SADAQAH -> "صدقة النهاردة" to
                Ramadan.sadaqahIdea(today)
            else -> return
        }
        RamadanAlarms.ensureChannel(context)
        val n = NotificationCompat.Builder(context, RamadanAlarms.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(9500 + kind, n)
        } catch (t: Throwable) {
        }
        // Keep the next days armed even if the app is never opened.
        try {
            RamadanAlarms.reschedule(context, 4)
        } catch (t: Throwable) {
        }
    }
}
