package com.quickfast

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews

class QuickFastWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        QuickFastSync.refresh(context, fromAlarm = false)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        updateAll(context, QuickFastSync.snapshot(context))
    }

    companion object {

        fun updateAll(ctx: Context, snap: QuickFastSync.Snapshot) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, QuickFastWidget::class.java))
            for (id in ids) {
                val widthDp = mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                mgr.updateAppWidget(id, build(ctx, snap, widthDp - 24))
            }
        }

        private fun build(ctx: Context, snap: QuickFastSync.Snapshot, timelineWidthDp: Int): RemoteViews {
            val s = snap.schedule
            val rv = RemoteViews(ctx.packageName, R.layout.widget_quickfast)

            if (snap.eating) {
                rv.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.bg_widget_eating)
                rv.setImageViewResource(R.id.widget_icon, R.drawable.ic_broccoli)
                rv.setContentDescription(R.id.widget_icon, ctx.getString(R.string.cd_eating))
                rv.setTextViewText(R.id.widget_title, ctx.getString(R.string.widget_eat))
                rv.setTextViewText(
                    R.id.widget_subtitle,
                    ctx.getString(R.string.widget_eat_subtitle, Fmt.clock(ctx, s.eatEndMinute)),
                )
            } else {
                rv.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.bg_widget_fasting)
                rv.setImageViewResource(R.id.widget_icon, R.drawable.ic_stop)
                rv.setContentDescription(R.id.widget_icon, ctx.getString(R.string.cd_fasting))
                rv.setTextViewText(R.id.widget_title, ctx.getString(R.string.widget_fast))
                rv.setTextViewText(
                    R.id.widget_subtitle,
                    ctx.getString(R.string.widget_fast_subtitle, Fmt.clock(ctx, s.eatStartMinute)),
                )
            }

            // The Chronometer ticks on its own in the launcher; no per-second updates needed.
            val base = SystemClock.elapsedRealtime() + snap.remainingMillis
            rv.setChronometer(R.id.widget_countdown, base, ctx.getString(R.string.countdown_format), true)
            rv.setChronometerCountDown(R.id.widget_countdown, true)

            rv.setImageViewBitmap(
                R.id.widget_timeline,
                TimelineDrawer.renderWidgetBitmap(ctx, s, snap.nowMinuteOfDay, timelineWidthDp),
            )

            val open = PendingIntent.getActivity(
                ctx, 0,
                Intent(ctx, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            rv.setOnClickPendingIntent(R.id.widget_root, open)
            return rv
        }
    }
}
