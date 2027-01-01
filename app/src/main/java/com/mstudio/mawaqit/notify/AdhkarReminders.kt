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
import com.mstudio.mawaqit.data.Store

/**
 * Two daily reminders for the morning and evening adhkar. They are ordinary exact alarms, the same
 * mechanism the prayer reminders already use, and they reschedule themselves after firing.
 */
object AdhkarReminders {
    private const val CHANNEL = "adhkar_reminders"
    const val MORNING = "morning"
    const val EVENING = "evening"

    private fun id(kind: String) = if (kind == MORNING) 7101 else 7102

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "تذكير الأذكار", NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = "تذكير أذكار الصباح والمساء"
        nm.createNotificationChannel(ch)
    }

    fun schedule(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Store.nowLocal()
        listOf(MORNING to Store.adhkarMorningMinutes, EVENING to Store.adhkarEveningMinutes).forEach { (kind, minutes) ->
            val pending = pending(context, kind)
            am.cancel(pending)
            if (!Store.adhkarReminders) return@forEach
            var at = now.toLocalDate().atStartOfDay().plusMinutes(minutes.toLong())
            if (!at.isAfter(now)) at = at.plusDays(1)
            val millis = at.atZone(Store.cityZone()).toInstant().toEpochMilli()
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
            } catch (t: Throwable) {
                runCatching { am.set(AlarmManager.RTC_WAKEUP, millis, pending) }
            }
        }
    }

    private fun pending(context: Context, kind: String): PendingIntent {
        val i = Intent(context, AdhkarReminderReceiver::class.java).setAction("mawaqit.adhkar.$kind")
        return PendingIntent.getBroadcast(
            context, id(kind), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notifyNow(context: Context, kind: String) {
        ensureChannel(context)
        val morning = kind == MORNING
        val title = if (morning) "أذكار الصباح" else "أذكار المساء"
        val body = if (morning) "ابدأ يومك بالأذكار — دقيقة واحدة." else "اقفل يومك بالأذكار — دقيقة واحدة."
        val open = PendingIntent.getActivity(
            context, id(kind), Intent(context, MainActivity::class.java)
                .putExtra("adhkar", kind)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id(kind), n)
        }
    }
}

class AdhkarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        runCatching { Store.init(context) }
        val action = intent?.action ?: return
        val kind = if (action.endsWith(AdhkarReminders.MORNING)) AdhkarReminders.MORNING else AdhkarReminders.EVENING
        if (!Store.adhkarReminders) return
        AdhkarReminders.notifyNow(context, kind)
        // Tomorrow's alarm: the receiver is the only thing that runs on this device at that hour.
        AdhkarReminders.schedule(context)
    }
}
