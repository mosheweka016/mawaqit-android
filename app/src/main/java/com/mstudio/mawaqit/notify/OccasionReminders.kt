package com.mstudio.mawaqit.notify

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.Occasions
import com.mstudio.mawaqit.data.Store
import java.time.LocalDate

/**
 * A reminder a few days before each Hijri occasion. One exact alarm per occasion at nine in the
 * morning, the same mechanism the prayer reminders use, and the receiver puts them back afterwards.
 */
object OccasionReminders {
    private const val CHANNEL = "hijri_occasions"
    private const val HOUR = 9

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "المناسبات الهجرية", NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = "تنبيه قبل المناسبات الهجرية"
        nm.createNotificationChannel(ch)
    }

    private fun pending(context: Context, date: LocalDate): PendingIntent {
        val i = Intent(context, OccasionReceiver::class.java).setAction("mawaqit.occasion.$date")
        return PendingIntent.getBroadcast(
            context, date.toEpochDay().toInt(), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Re-plans every occasion reminder for the coming year; safe to call on every boot. */
    fun schedule(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val today = LocalDate.now(Store.cityZone())
        val now = Store.nowLocal()
        Occasions.upcoming(today, 400).forEach { occasion ->
            val pending = pending(context, occasion.date)
            am.cancel(pending)
            if (!Store.occasionReminders) return@forEach
            val day = occasion.date.minusDays(Store.occasionDaysBefore.toLong())
            if (day.isBefore(today)) return@forEach
            var at = day.atStartOfDay().plusHours(HOUR.toLong())
            if (!at.isAfter(now)) at = now.plusMinutes(2)
            val millis = at.atZone(Store.cityZone()).toInstant().toEpochMilli()
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
            } catch (t: Throwable) {
                runCatching { am.set(AlarmManager.RTC_WAKEUP, millis, pending) }
            }
        }
    }

    fun notifyFor(context: Context, date: LocalDate) {
        ensureChannel(context)
        val today = LocalDate.now(Store.cityZone())
        val due = Occasions.upcoming(today, 400).filter { it.date.minusDays(Store.occasionDaysBefore.toLong()) == today }
        val item = due.firstOrNull { it.date == date } ?: due.firstOrNull() ?: return
        val days = item.daysLeft(today).coerceAtLeast(0)
        val body = when (days) {
            0L -> "النهارده ${item.title}"
            1L -> "بكرة ${item.title}"
            2L -> "بعد بكرة ${item.title}"
            else -> "فاضل $days يوم على ${item.title}"
        }
        val open = PendingIntent.getActivity(
            context, 7200, Intent(context, MainActivity::class.java)
                .putExtra("route", "occasions")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(item.title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(7200, n)
        }
    }
}

class OccasionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        runCatching { Store.init(context) }
        if (!Store.occasionReminders) return
        val raw = intent?.action?.removePrefix("mawaqit.occasion.")
        val date = runCatching { LocalDate.parse(raw) }.getOrNull() ?: LocalDate.now(Store.cityZone())
        OccasionReminders.notifyFor(context, date)
        OccasionReminders.schedule(context)
    }
}
