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
        for (id in ids) manager.updateAppWidget(id, build(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            try {
                Store.init(context)
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, MawaqitWidget::class.java))
                for (id in ids) manager.updateAppWidget(id, build(context))
            } catch (t: Throwable) {
            }
        }
    }

    private fun build(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_mawaqit)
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
            views.setTextViewText(R.id.w_city, Store.cityLabel)
            views.setTextViewText(R.id.w_prayer, name)
            views.setTextViewText(R.id.w_time, time)
            views.setTextViewText(R.id.w_left, left)
        } catch (t: Throwable) {
            views.setTextViewText(R.id.w_city, "مواقيت")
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
