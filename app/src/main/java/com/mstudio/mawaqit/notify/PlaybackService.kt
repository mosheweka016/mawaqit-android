package com.mstudio.mawaqit.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.QuranPlayer
import com.mstudio.mawaqit.data.QuranRepo
import com.mstudio.mawaqit.data.Reciters

/**
 * Keeps recitation alive while the screen is off or the app is in the background, and gives the
 * user a notification with play/pause and stop. Without a foreground service Android is free to
 * kill the process the moment the app leaves the screen.
 */
class PlaybackService : Service() {

    companion object {
        private const val CHANNEL = "playback"
        private const val NOTIF_ID = 4242
        private const val ACTION_SYNC = "mawaqit.playback.SYNC"
        private const val ACTION_TOGGLE = "mawaqit.playback.TOGGLE"
        private const val ACTION_STOP = "mawaqit.playback.STOP"

        /** Starts (or refreshes) the foreground notification. Safe to call from anywhere. */
        fun start(context: Context?) {
            val ctx = context ?: return
            try {
                val i = Intent(ctx, PlaybackService::class.java).setAction(ACTION_SYNC)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i) else ctx.startService(i)
            } catch (t: Throwable) {
                // Android can refuse a background start; playback then simply keeps running without it.
            }
        }

        fun update(context: Context?) = start(context)

        fun stop(context: Context?) {
            val ctx = context ?: return
            try {
                ctx.stopService(Intent(ctx, PlaybackService::class.java))
            } catch (t: Throwable) {
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> QuranPlayer.resumeOrPlay()
            ACTION_STOP -> {
                QuranPlayer.stop()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        if (QuranPlayer.surah <= 0) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIF_ID, build())
            }
        } catch (t: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "التشغيل", NotificationManager.IMPORTANCE_LOW)
        ch.description = "أزرار التشغيل والإيقاف للتلاوة"
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)
    }

    private fun build(): Notification {
        ensureChannel()
        val surahName = try {
            QuranRepo.surah(this, QuranPlayer.surah)?.name ?: "القرآن"
        } catch (t: Throwable) {
            "القرآن"
        }
        val reciterName = try {
            Reciters.byId(QuranPlayer.reciterId).name
        } catch (t: Throwable) {
            ""
        }
        val state = when {
            QuranPlayer.buffering -> "بيحمّل…"
            QuranPlayer.playing && QuranPlayer.ayah > 0 -> "آية ${QuranPlayer.ayah}"
            QuranPlayer.playing -> "بيشتغل"
            else -> "متوقف"
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggle = PendingIntent.getService(
            this, 1, Intent(this, PlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val close = PendingIntent.getService(
            this, 2, Intent(this, PlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle("سورة $surahName")
            .setContentText(if (reciterName.isBlank()) state else "$state · $reciterName")
            .setContentIntent(open)
            .setOngoing(QuranPlayer.playing)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, if (QuranPlayer.playing) "إيقاف مؤقت" else "تشغيل", toggle)
            .addAction(0, "إغلاق", close)
            .build()
    }
}
