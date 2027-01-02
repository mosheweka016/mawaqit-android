package com.mstudio.mawaqit.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.Store
import java.time.LocalDate
import java.time.LocalDateTime

object Adhan {
    const val CHANNEL_ID = "adhan"
    const val PRE_CHANNEL_ID = "pre_adhan"
    const val CHANNEL_ALT1 = "adhan_alt1"
    const val CHANNEL_ALT2 = "adhan_alt2"
    const val CHANNEL_HARAK = "adhan_harak"

    /** Maps the saved sound choice to its notification channel. */
    fun channelFor(context: Context, sound: String): String {
        val id = when (sound) {
            "alt1" -> CHANNEL_ALT1
            "alt2" -> CHANNEL_ALT2
            "harak" -> CHANNEL_HARAK
            else -> CHANNEL_ID
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(id) == null) {
                val res = when (id) {
                    CHANNEL_ALT1 -> R.raw.adhan_alt1
                    CHANNEL_ALT2 -> R.raw.adhan_alt2
                    CHANNEL_HARAK -> R.raw.muezzin_harak
                    else -> R.raw.adhan
                }
                val uri = Uri.parse("android.resource://${context.packageName}/$res")
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val name = when (id) {
                    CHANNEL_ALT1 -> "أذان — صوت بديل ١"
                    CHANNEL_ALT2 -> "أذان — صوت بديل ٢"
                    CHANNEL_HARAK -> "أذان — مؤذن مصري (عبد الناصر حرك)"
                    else -> "أذان الصلاة"
                }
                val ch = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه وقت كل صلاة بصوت الأذان"
                    setSound(uri, attrs)
                    enableVibration(true)
                }
                nm.createNotificationChannel(ch)
            }
        }
        return id
    }

    /** How many days ahead we keep alarms scheduled. */
    const val DAYS = 10

    fun ensureChannels(context: Context) {
        ensureChannel(context)
        ensurePreChannel(context)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val sound = Uri.parse("android.resource://${context.packageName}/${R.raw.adhan}")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val ch = NotificationChannel(CHANNEL_ID, "أذان الصلاة", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "تنبيه وقت كل صلاة بصوت الأذان"
            setSound(sound, attrs)
            enableVibration(true)
        }
        nm.createNotificationChannel(ch)
    }

    fun ensurePreChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(PRE_CHANNEL_ID) != null) return
        val sound = Uri.parse("android.resource://${context.packageName}/${R.raw.pre_adhan}")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val ch = NotificationChannel(PRE_CHANNEL_ID, "تنبيه قبل الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "تنبيه قصير قبل الأذان بالمدة اللي تختارها"
            setSound(sound, attrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 120, 90, 120)
        }
        nm.createNotificationChannel(ch)
    }

    private fun intentFor(context: Context, slot: AlarmSlot): Intent =
        Intent(context, AdhanReceiver::class.java).apply {
            action = if (slot.reminder) "mawaqit.REMINDER" else "mawaqit.ADHAN"
            putExtra("prayer", slot.prayer)
            putExtra("pre", slot.reminder)
        }

    /** Cancels every alarm we may have set in the coming days, for both kinds. */
    fun cancelAll(context: Context, days: Int = DAYS) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val today = LocalDate.now()
        for (i in 0 until days) {
            val doy = today.plusDays(i.toLong()).dayOfYear
            for (idx in 0 until 6) {
                am.cancel(pi(context, AlarmSlot("", false, LocalDateTime.MIN, doy * 10 + idx)))
                am.cancel(pi(context, AlarmSlot("", true, LocalDateTime.MIN, 5000 + doy * 10 + idx)))
            }
        }
    }

    private fun pi(context: Context, slot: AlarmSlot): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, slot.requestCode, intentFor(context, slot), flags)
    }

    fun reschedule(context: Context, days: Int = DAYS) {
        cancelAll(context, days)
        runCatching { NextPrayerNotification.refresh(context) }
        if (!Store.notifications) return
        ensureChannels(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Store.nowLocal()
        val pre = Store.preAdhanMinutes.coerceIn(0, 120)
        for (i in 0 until days) {
            val date = LocalDate.now().plusDays(i.toLong())
            val set = try {
                Store.todaySet(date)
            } catch (t: Throwable) {
                null
            }
            if (set == null) continue
            Reminders.slotsFor(date, set, pre, now).forEach { slot ->
                val allowed = if (slot.reminder) Store.isReminderOn(slot.prayer) else Store.isAdhanOn(slot.prayer)
                if (!allowed) return@forEach
                val millis = slot.at.atZone(Store.cityZone()).toInstant().toEpochMilli()
                val pending = pi(context, slot)
                try {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
                } catch (t: Throwable) {
                    try {
                        am.set(AlarmManager.RTC_WAKEUP, millis, pending)
                    } catch (t2: Throwable) {
                    }
                }
            }
        }
    }
}

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra("prayer") ?: "الصلاة"
        val reminder = intent.getBooleanExtra("pre", false)
        try {
            Store.init(context)
        } catch (t: Throwable) {
        }
        runCatching { NextPrayerNotification.refresh(context) }
        if (!Store.notifications) return
        val allowed = if (reminder) Store.isReminderOn(prayer) else Store.isAdhanOn(prayer)
        if (!allowed) return
        Adhan.ensureChannels(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val minutes = Store.preAdhanMinutes
        val title = if (reminder) "باقي $minutes دقيقة على صلاة $prayer" else "حان الآن وقت صلاة $prayer"
        if (reminder) {
            // The short reminder stays a notification sound.
            val n = NotificationCompat.Builder(context, Adhan.PRE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(title)
                .setContentText("استعد للصلاة · مواقيت")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            try {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(9000 + prayer.hashCode(), n)
            } catch (t: Throwable) {
            }
        } else {
            // The adhan itself is played as alarm audio by the service, which also posts the
            // notification with the stop button. If the system refuses the service, the service
            // falls back to the notification sound on its own.
            val started = AdhanPlayerService.start(context, Store.adhanSound, prayer)
            if (!started) {
                val channel = Adhan.channelFor(context, Store.adhanSound)
                val n = NotificationCompat.Builder(context, channel)
                    .setSmallIcon(R.drawable.ic_stat_adhan)
                    .setContentTitle(title)
                    .setContentText("الله أكبر · مواقيت")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setAutoCancel(true)
                    .setContentIntent(open)
                    .build()
                try {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(prayer.hashCode(), n)
                } catch (t: Throwable) {
                }
            }
        }
        // Re-arm the next days so the alarms keep coming even if the app is never opened again.
        try {
            Adhan.reschedule(context, 3)
        } catch (t: Throwable) {
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            try {
                Store.init(context)
                Adhan.reschedule(context)
                refreshWidgets(context)
                NextPrayerNotification.refresh(context)
                AdhkarReminders.schedule(context)
                OccasionReminders.schedule(context)
            } catch (t: Throwable) {
            }
        }
    }
}
