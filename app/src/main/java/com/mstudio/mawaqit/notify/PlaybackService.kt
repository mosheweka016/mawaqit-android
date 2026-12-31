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
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.QuranPlayer
import com.mstudio.mawaqit.data.QuranRepo
import com.mstudio.mawaqit.data.Reciters

/**
 * Keeps recitation alive while the screen is off or the app is in the background, and gives the
 * user a notification with play/pause and stop. The MediaSession is what makes the buttons work
 * from the lock screen, a headset and Bluetooth, and what Android 13+ uses to show the player.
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

    private var session: MediaSession? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureSession()
    }

    override fun onDestroy() {
        try {
            session?.isActive = false
            session?.release()
        } catch (t: Throwable) {
        }
        session = null
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            // One button that really toggles: it used to resume only, so the "pause" action in the
            // notification did nothing while the recitation kept playing.
            ACTION_TOGGLE -> if (QuranPlayer.playing) QuranPlayer.pause() else QuranPlayer.resumeOrPlay()
            ACTION_STOP -> {
                QuranPlayer.stop()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        if (QuranPlayer.surah <= 0 && QuranPlayer.mode != "tawsheeh") {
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

    private fun ensureSession() {
        if (session != null) return
        try {
            val s = MediaSession(this, "MawaqitRecitation")
            s.setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    QuranPlayer.resumeOrPlay()
                }

                override fun onPause() {
                    QuranPlayer.pause()
                }

                override fun onStop() {
                    QuranPlayer.stop()
                }

                override fun onSkipToNext() {
                    QuranPlayer.nextAyah()
                }

                override fun onSkipToPrevious() {
                    QuranPlayer.prevAyah()
                }
            })
            s.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
            s.isActive = true
            session = s
        } catch (t: Throwable) {
            session = null
        }
    }

    private fun syncSession() {
        ensureSession()
        val s = session ?: return
        try {
            val state = when {
                QuranPlayer.buffering -> PlaybackState.STATE_BUFFERING
                QuranPlayer.playing -> PlaybackState.STATE_PLAYING
                else -> PlaybackState.STATE_PAUSED
            }
            s.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP or
                            PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    )
                    .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                    .build()
            )
        } catch (t: Throwable) {
        }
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
        syncSession()
        val tawsheeh = QuranPlayer.mode == "tawsheeh"
        val surahName = if (tawsheeh) {
            QuranPlayer.externalTitle
        } else try {
            QuranRepo.surah(this, QuranPlayer.surah)?.name ?: "القرآن"
        } catch (t: Throwable) {
            "القرآن"
        }
        val reciterName = if (tawsheeh) {
            QuranPlayer.externalSubtitle
        } else try {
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
        val icon = Icon.createWithResource(this, R.drawable.ic_stat_adhan)
        val toggleAction = Notification.Action.Builder(
            icon, if (QuranPlayer.playing) "إيقاف مؤقت" else "تشغيل", toggle
        ).build()
        val closeAction = Notification.Action.Builder(icon, "إغلاق", close).build()
        val style = Notification.MediaStyle().setShowActionsInCompactView(0, 1)
        session?.let { style.setMediaSession(it.sessionToken) }
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(if (tawsheeh) surahName else "سورة $surahName")
            .setContentText(if (reciterName.isBlank()) state else "$state · $reciterName")
            .setContentIntent(open)
            .setOngoing(QuranPlayer.playing)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setStyle(style)
            .addAction(toggleAction)
            .addAction(closeAction)
            .build()
    }
}
