package com.quickfast

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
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
        /** Below this height (dp) only the compact icon + countdown layout fits. */
        private const val FULL_MIN_HEIGHT_DP = 100

        fun updateAll(ctx: Context, snap: QuickFastSync.Snapshot) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, QuickFastWidget::class.java))
            for (id in ids) {
                val options = mgr.getAppWidgetOptions(id)
                val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val full = build(ctx, snap, R.layout.widget_quickfast, timelineWidthDp = widthDp - 32)
                val small = build(ctx, snap, R.layout.widget_quickfast_small, timelineWidthDp = null)

                val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // The launcher picks the largest layout that fits, and swaps on resize.
                    RemoteViews(
                        mapOf(
                            SizeF(110f, 40f) to small,
                            SizeF(150f, FULL_MIN_HEIGHT_DP.toFloat()) to full,
                        )
                    )
                } else {
                    val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                    if (heightDp < FULL_MIN_HEIGHT_DP) small else full
                }
                mgr.updateAppWidget(id, views)
            }
        }

        private fun build(
            ctx: Context,
            snap: QuickFastSync.Snapshot,
            layout: Int,
            timelineWidthDp: Int?,
        ): RemoteViews {
            val s = snap.schedule
            val rv = RemoteViews(ctx.packageName, layout)
            val root = android.R.id.background

            if (snap.eating) {
                rv.setInt(root, "setBackgroundResource", R.drawable.bg_widget_eating)
                rv.setImageViewResource(R.id.widget_icon, R.drawable.ic_broccoli)
                rv.setContentDescription(R.id.widget_icon, ctx.getString(R.string.cd_eating))
                rv.setTextViewText(R.id.widget_title, ctx.getString(R.string.widget_eat))
            } else {
                rv.setInt(root, "setBackgroundResource", R.drawable.bg_widget_fasting)
                rv.setImageViewResource(R.id.widget_icon, R.drawable.ic_stop)
                rv.setContentDescription(R.id.widget_icon, ctx.getString(R.string.cd_fasting))
                rv.setTextViewText(R.id.widget_title, ctx.getString(R.string.widget_fast))
            }

            // The Chronometer ticks on its own in the launcher; no per-second updates needed.
            val base = SystemClock.elapsedRealtime() + snap.remainingMillis
            rv.setChronometer(R.id.widget_countdown, base, ctx.getString(R.string.countdown_format), true)
            rv.setChronometerCountDown(R.id.widget_countdown, true)

            if (timelineWidthDp != null) {
                rv.setTextViewText(
                    R.id.widget_subtitle,
                    if (snap.eating) ctx.getString(R.string.widget_eat_subtitle, Fmt.clock(ctx, s.eatEndMinute))
                    else ctx.getString(R.string.widget_fast_subtitle, Fmt.clock(ctx, s.eatStartMinute)),
                )
                rv.setImageViewBitmap(
                    R.id.widget_timeline,
                    TimelineDrawer.renderWidgetBitmap(ctx, s, snap.nowMinuteOfDay, timelineWidthDp),
                )
            }

            val open = PendingIntent.getActivity(
                ctx, 0,
                Intent(ctx, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            rv.setOnClickPendingIntent(root, open)
            return rv
        }
    }
}
