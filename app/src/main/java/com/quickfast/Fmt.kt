package com.quickfast

import android.content.Context
import android.text.format.DateFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    /** "8:00 PM" or "20:00" depending on the phone's 12/24h setting. */
    fun clock(ctx: Context, minuteOfDay: Int): String {
        val m = Math.floorMod(minuteOfDay, FastingSchedule.DAY_MINUTES)
        val pattern = if (DateFormat.is24HourFormat(ctx)) "H:mm" else "h:mm a"
        return LocalTime.of(m / 60, m % 60).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    /** Short axis labels for the timeline: 12a 6a 12p 6p 12a, or 0 6 12 18 24. */
    fun hourLabel(ctx: Context, hour: Int): String {
        if (DateFormat.is24HourFormat(ctx)) return hour.toString()
        val h = hour % 24
        return when {
            h == 0 -> "12a"
            h == 12 -> "12p"
            h < 12 -> "${h}a"
            else -> "${h - 12}p"
        }
    }

    /** "3:07:42" */
    fun countdown(millis: Long): String {
        val total = (millis.coerceAtLeast(0) + 999) / 1000
        return String.format(Locale.getDefault(), "%d:%02d:%02d", total / 3600, (total % 3600) / 60, total % 60)
    }

    /** "16h" or "7h 30m" */
    fun hoursMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
