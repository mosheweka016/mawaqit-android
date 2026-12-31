package com.mstudio.mawaqit.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R

/**
 * Plays the adhan itself as alarm audio instead of a notification sound: it is not silenced when
 * the phone is on silent or in Do Not Disturb, it is not cut short by Doze, and it stops on its own
 * when the file ends or when the user taps إيقاف.
 *
 * Audio focus is taken with USAGE_ALARM, so anything else playing (including the Quran player in
 * this app) is paused for the duration and comes back afterwards.
 */
class AdhanPlayerService : Service() {

    companion object {
        private const val CHANNEL = "adhan_playing"
        private const val NOTIF_ID = 5150
        private const val ACTION_STOP = "mawaqit.adhan.STOP"
        private const val EXTRA_SOUND = "sound"
        private const val EXTRA_PRAYER = "prayer"

        /** Returns false when the system refused to even start the service. */
        fun start(context: Context?, sound: String, prayer: String): Boolean {
            val ctx = context ?: return false
            return try {
                val i = Intent(ctx, AdhanPlayerService::class.java)
                    .putExtra(EXTRA_SOUND, sound)
                    .putExtra(EXTRA_PRAYER, prayer)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i) else ctx.startService(i)
                true
            } catch (t: Throwable) {
                false
            }
        }
    }

    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var prayerName: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        prayerName = intent?.getStringExtra(EXTRA_PRAYER) ?: ""
        val sound = intent?.getStringExtra(EXTRA_SOUND) ?: "adhan"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIF_ID, build())
            }
        } catch (t: Throwable) {
            // Android 12+ can refuse a background start. Fall back to the old notification sound so
            // the adhan is never lost.
            fallbackNotification(sound)
            stopSelf()
            return START_NOT_STICKY
        }
        play(sound)
        return START_NOT_STICKY
    }

    private fun play(sound: String) {
        stopPlayback()
        val res = when (sound) {
            "alt1" -> R.raw.adhan_alt1
            "alt2" -> R.raw.adhan_alt2
            "harak" -> R.raw.muezzin_harak
            else -> R.raw.adhan
        }
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val am = getSystemService(AudioManager::class.java)
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener { }
                .build()
            focus = req
            try {
                am?.requestAudioFocus(req)
            } catch (t: Throwable) {
            }
            val p = MediaPlayer()
            p.setAudioAttributes(attrs)
            try {
                p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            } catch (t: Throwable) {
            }
            resources.openRawResourceFd(res).use { afd ->
                p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            p.setOnCompletionListener { stopSelf() }
            p.setOnErrorListener { _, _, _ ->
                stopSelf()
                true
            }
            p.prepare()
            p.start()
            player = p
        } catch (t: Throwable) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    private fun stopPlayback() {
        val p = player
        player = null
        if (p != null) {
            try {
                p.setOnCompletionListener(null)
            } catch (t: Throwable) {
            }
            try {
                p.setOnErrorListener(null)
            } catch (t: Throwable) {
            }
            try {
                p.stop()
            } catch (t: Throwable) {
            }
            try {
                p.release()
            } catch (t: Throwable) {
            }
        }
        val req = focus
        focus = null
        if (req != null) {
            try {
                getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(req)
            } catch (t: Throwable) {
            }
        }
    }

    /** Last resort: the old notification on a channel that carries the sound. */
    private fun fallbackNotification(sound: String) {
        try {
            val channel = Adhan.channelFor(this, sound)
            val open = PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = Notification.Builder(this, channel)
                .setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(if (prayerName.isBlank()) "حان الآن وقت الصلاة" else "حان الآن وقت صلاة $prayerName")
                .setContentText("الله أكبر · مواقيت")
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(if (prayerName.isBlank()) 4242 else 4300 + prayerName.hashCode(), n)
        } catch (t: Throwable) {
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "الأذان شغال", NotificationManager.IMPORTANCE_LOW)
        ch.description = "إشعار فيه زرار إيقاف الأذان"
        ch.setSound(null, null)
        ch.enableVibration(false)
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)
    }

    private fun build(): Notification {
        ensureChannel()
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, AdhanPlayerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val icon = Icon.createWithResource(this, R.drawable.ic_stat_adhan)
        val b = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(if (prayerName.isBlank()) "الأذان" else "الأذان — $prayerName")
            .setContentText("دوس إيقاف لو عايز تسكته")
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(Notification.Action.Builder(icon, "إيقاف", stop).build())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return b.build()
    }
}
