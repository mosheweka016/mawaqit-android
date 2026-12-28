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
import java.time.ZoneId

object Adhan {
    const val CHANNEL_ID = "adhan"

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

    fun reschedule(context: Context, days: Int = 7) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        for (i in 0 until days) {
            val date = LocalDate.now().plusDays(i.toLong())
            val set = Store.todaySet(date)
            set.ordered().forEachIndexed { idx, pair ->
                if (idx == 1) return@forEachIndexed
                val hours = pair.second
                if (hours.isNaN()) return@forEachIndexed
                val at = date.atStartOfDay().plusMinutes(Math.round(hours * 60))
                if (at.isBefore(now)) return@forEachIndexed
                val intent = Intent(context, AdhanReceiver::class.java).apply { putExtra("prayer", pair.first) }
                val pi = PendingIntent.getBroadcast(
                    context, date.dayOfYear * 10 + idx, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                try {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
                } catch (t: Throwable) {
                    am.set(AlarmManager.RTC_WAKEUP, millis, pi)
                }
            }
        }
    }
}

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra("prayer") ?: "الصلاة"
        try {
            Store.init(context)
        } catch (t: Throwable) {
        }
        if (!Store.notifications) return
        Adhan.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, Adhan.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle("حان الآن وقت صلاة $prayer")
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

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Store.init(context)
            Adhan.reschedule(context)
        }
    }
}
