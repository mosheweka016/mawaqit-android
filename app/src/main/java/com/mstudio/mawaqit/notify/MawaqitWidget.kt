package com.mstudio.mawaqit.notify

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.mstudio.mawaqit.MainActivity
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.PrayerTimes
import com.mstudio.mawaqit.data.Store
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Home-screen widget: the next prayer, its time, and how long is left. */
class MawaqitWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) manager.updateAppWidget(id, build(context, id))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            try {
                Store.init(context)
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, MawaqitWidget::class.java))
                for (id in ids) manager.updateAppWidget(id, build(context, id))
            } catch (t: Throwable) {
            }
        }
    }

    /**
     * The widget comes in three sizes: the small one is just the coming prayer and its time, the
     * medium one adds the city and the countdown, and the large one lists all five prayers.
     */
    private fun build(context: Context, id: Int = AppWidgetManager.INVALID_APPWIDGET_ID): RemoteViews {
        val options = try {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(id)
        } catch (t: Throwable) {
            android.os.Bundle()
        }
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        val layout = when {
            minW < 180 || minH < 100 -> R.layout.widget_mawaqit_small
            minW >= 250 && minH >= 150 -> R.layout.widget_mawaqit_large
            else -> R.layout.widget_mawaqit
        }
        val views = RemoteViews(context.packageName, layout)
        try {
            Store.init(context)
            val now = Store.nowLocal()
            val set = Store.todaySet(LocalDate.now(Store.cityZone()))
            val next = Store.nextPrayer(now)
            val name = next.first
            val hour = next.second
            val time = if (hour.isNaN()) "--:--" else PrayerTimes.format12(hour)
            val minutes = if (hour.isNaN()) 0L else {
                // next.third is the day of the coming prayer: after Isha it is tomorrow, and
                // using today's date here made the widget say "باقي 0 دقيقة" all night.
                val target = next.third.atStartOfDay().plusMinutes(Math.round(hour * 60))
                ChronoUnit.MINUTES.between(now, target).coerceAtLeast(0)
            }
            val left = when {
                hour.isNaN() -> "افتح التطبيق لتحديث المواقيت"
                minutes >= 60 -> "باقي ${minutes / 60} ساعة و${minutes % 60} دقيقة"
                else -> "باقي $minutes دقيقة"
            }
            if (layout != R.layout.widget_mawaqit_small) views.setTextViewText(R.id.w_city, Store.cityLabel)
            views.setTextViewText(R.id.w_prayer, name)
            views.setTextViewText(R.id.w_time, time)
            views.setTextViewText(R.id.w_left, left)
            if (layout == R.layout.widget_mawaqit_large) {
                val ordered = set.ordered()
                val names = intArrayOf(R.id.w_p1n, R.id.w_p2n, R.id.w_p3n, R.id.w_p4n, R.id.w_p5n)
                val times = intArrayOf(R.id.w_p1t, R.id.w_p2t, R.id.w_p3t, R.id.w_p4t, R.id.w_p5t)
                ordered.forEachIndexed { i, pair ->
                    if (i < names.size) {
                        views.setTextViewText(names[i], pair.first)
                        views.setTextViewText(times[i], PrayerTimes.format12(pair.second))
                    }
                }
            }
            // On Android 12+ the widget takes the phone's own colours instead of the app's.
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                try {
                    views.setTextColor(R.id.w_prayer, context.getColor(android.R.color.system_accent1_200))
                    views.setInt(R.id.w_root, "setBackgroundColor", context.getColor(android.R.color.system_neutral1_900))
                } catch (t: Throwable) {
                }
            }
        } catch (t: Throwable) {
            if (layout != R.layout.widget_mawaqit_small) views.setTextViewText(R.id.w_city, "مواقيت")
            views.setTextViewText(R.id.w_prayer, "افتح التطبيق")
            views.setTextViewText(R.id.w_time, "--:--")
            views.setTextViewText(R.id.w_left, "")
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.w_prayer, open)
        views.setOnClickPendingIntent(R.id.w_time, open)
        return views
    }
}

/** Asks every home-screen widget to refresh, e.g. after a settings change. */
fun refreshWidgets(context: Context) {
    try {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MawaqitWidget::class.java))
        if (ids.isEmpty()) return
        val intent = Intent(context, MawaqitWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        context.sendBroadcast(intent)
    } catch (t: Throwable) {
    }
}
