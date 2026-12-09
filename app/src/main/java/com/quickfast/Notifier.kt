package com.quickfast

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Android fixes sound/vibration per notification channel, so each [NotifyMode] gets its own
 * channel and we post to whichever one the user picked.
 */
object Notifier {
    private const val CH_SOUND = "phase_sound"
    private const val CH_VIBRATE = "phase_vibrate"
    private const val CH_SILENT = "phase_silent"
    private const val NOTIFICATION_ID = 1

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val sound = NotificationChannel(
            CH_SOUND, ctx.getString(R.string.channel_sound), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = ctx.getString(R.string.channel_desc)
            enableVibration(true)
        }
        val vibrate = NotificationChannel(
            CH_VIBRATE, ctx.getString(R.string.channel_vibrate), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = ctx.getString(R.string.channel_desc)
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300, 200, 300)
        }
        val silent = NotificationChannel(
            CH_SILENT, ctx.getString(R.string.channel_silent), NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = ctx.getString(R.string.channel_desc)
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannels(listOf(sound, vibrate, silent))
    }

    fun hasPermission(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Posts (or replaces) the phase notification if the user has notifications switched on. */
    @SuppressLint("MissingPermission")
    fun notifyPhase(ctx: Context, snap: QuickFastSync.Snapshot): Boolean {
        if (!Prefs.notificationsEnabled(ctx) || !hasPermission(ctx)) return false
        val nmc = NotificationManagerCompat.from(ctx)
        if (!nmc.areNotificationsEnabled()) return false
        ensureChannels(ctx)

        val channel = when (Prefs.notifyMode(ctx)) {
            NotifyMode.SOUND -> CH_SOUND
            NotifyMode.VIBRATE -> CH_VIBRATE
            NotifyMode.SILENT -> CH_SILENT
        }
        val s = snap.schedule
        val title: String
        val text: String
        val icon: Int
        val color: Int
        if (snap.eating) {
            title = ctx.getString(R.string.notif_eat_title)
            text = ctx.getString(R.string.notif_eat_text, Fmt.clock(ctx, s.eatEndMinute))
            icon = R.drawable.ic_stat_eating
            color = ContextCompat.getColor(ctx, R.color.eat_green)
        } else {
            title = ctx.getString(R.string.notif_fast_title)
            text = ctx.getString(R.string.notif_fast_text, Fmt.clock(ctx, s.eatStartMinute))
            icon = R.drawable.ic_stat_fasting
            color = ContextCompat.getColor(ctx, R.color.fast_red)
        }

        val open = PendingIntent.getActivity(
            ctx, 1,
            Intent(ctx, SettingsActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(icon)
            .setColor(color)
            .setContentTitle(title)
            .setContentText(text)
            .setWhen(snap.endMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nmc.notify(NOTIFICATION_ID, n)
        return true
    }
}
