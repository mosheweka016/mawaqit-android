package com.mstudio.mawaqit.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.PrayerTimes
import com.mstudio.mawaqit.data.Store
import java.time.ZoneId

/**
 * A permanent, quiet notification that counts down to the next prayer.
 *
 * The countdown is drawn by the system itself (setUsesChronometer + setWhen), so it keeps ticking
 * with no wake-ups and no background service. The text only has to change when a prayer passes,
 * which happens on app start, when an adhan fires, and after a reboot.
 */
object NextPrayerNotification {
    private const val CHANNEL = "next_prayer"
    private const val ID = 4343

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "الصلاة القادمة", NotificationManager.IMPORTANCE_LOW)
        ch.description = "عدّاد ثابت للصلاة القادمة"
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)
    }

    /** Posts (or refreshes) the countdown, or removes it when the user turned it off. */
    fun refresh(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!Store.nextPrayerNotif) {
            runCatching { nm.cancel(ID) }
            return
        }
        ensureChannel(context)
        val now = Store.nowLocal()
        val (name, hour, day) = Store.nextPrayer(now)
        if (hour.isNaN()) {
            runCatching { nm.cancel(ID) }
            return
        }
        val target = day.atStartOfDay()
            .plusMinutes(Math.round(hour * 60))
            .atZone(Store.cityZone()).toInstant().toEpochMilli()
        if (target <= System.currentTimeMillis()) {
            runCatching { nm.cancel(ID) }
            return
        }
        val open = PendingIntent.getActivity(
            context, 10, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hide = PendingIntent.getBroadcast(
            context, 11,
            Intent(context, NextPrayerReceiver::class.java).setAction(NextPrayerReceiver.ACTION_HIDE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle("الصلاة القادمة: $name")
            .setContentText("الأذان ${PrayerTimes.format12(hour)} · باقي")
            .setWhen(target)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(context, R.drawable.ic_stat_adhan), "إخفاء", hide).build())
            .build()
        runCatching { nm.notify(ID, n) }
    }

    /** Hides it until the next prayer (the countdown comes back on its own then). */
    fun hide(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.cancel(ID) }
    }
}

/** "إخفاء" on the countdown, and the refresh that runs when a prayer passes. */
class NextPrayerReceiver : android.content.BroadcastReceiver() {
    companion object {
        const val ACTION_HIDE = "mawaqit.nextprayer.HIDE"
        const val ACTION_REFRESH = "mawaqit.nextprayer.REFRESH"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        Store.init(context)
        when (intent?.action) {
            ACTION_HIDE -> NextPrayerNotification.hide(context)
            else -> NextPrayerNotification.refresh(context)
        }
    }
}
