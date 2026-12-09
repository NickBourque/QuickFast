package com.quickfast

import android.content.Context
import android.content.SharedPreferences

enum class NotifyMode { SOUND, VIBRATE, SILENT }

object Prefs {
    private const val FILE = "quickfast"
    private const val KEY_EAT_START = "eat_start_minute"
    private const val KEY_EAT_MINUTES = "eat_minutes"
    private const val KEY_NOTIFY_ON = "notify_enabled"
    private const val KEY_NOTIFY_MODE = "notify_mode"
    private const val KEY_LAST_PHASE = "last_phase"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun schedule(ctx: Context): FastingSchedule {
        val p = sp(ctx)
        val d = FastingSchedule.DEFAULT
        return runCatching {
            FastingSchedule(p.getInt(KEY_EAT_START, d.eatStartMinute), p.getInt(KEY_EAT_MINUTES, d.eatMinutes))
        }.getOrDefault(d)
    }

    fun saveSchedule(ctx: Context, s: FastingSchedule) {
        sp(ctx).edit().putInt(KEY_EAT_START, s.eatStartMinute).putInt(KEY_EAT_MINUTES, s.eatMinutes).apply()
    }

    fun notificationsEnabled(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_NOTIFY_ON, true)

    fun setNotificationsEnabled(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean(KEY_NOTIFY_ON, on).apply()
    }

    fun notifyMode(ctx: Context): NotifyMode =
        runCatching { NotifyMode.valueOf(sp(ctx).getString(KEY_NOTIFY_MODE, null)!!) }.getOrDefault(NotifyMode.SOUND)

    fun setNotifyMode(ctx: Context, mode: NotifyMode) {
        sp(ctx).edit().putString(KEY_NOTIFY_MODE, mode.name).apply()
    }

    fun lastPhase(ctx: Context): Phase? =
        sp(ctx).getString(KEY_LAST_PHASE, null)?.let { runCatching { Phase.valueOf(it) }.getOrNull() }

    fun setLastPhase(ctx: Context, phase: Phase) {
        sp(ctx).edit().putString(KEY_LAST_PHASE, phase.name).apply()
    }
}
