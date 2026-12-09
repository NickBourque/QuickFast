package com.quickfast

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** Draws the 24-hour bar (fasting background, eating segment(s), "now" marker). Shared by the widget and the settings screen. */
object TimelineDrawer {

    data class Palette(
        val fasting: Int,
        val eating: Int,
        val tick: Int,
        val now: Int,
        val nowOutline: Int,
        /** Colour of the drag grip drawn in the middle of the eating window; null = no grip. */
        val grip: Int? = null,
    )

    val WIDGET_PALETTE = Palette(
        fasting = 0x40000000,
        eating = 0xD9FFFFFF.toInt(),
        tick = 0x33000000,
        now = 0xFF212121.toInt(),
        nowOutline = 0xFFFFFFFF.toInt(),
    )

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val clip = Path()

    fun xFor(bar: RectF, minute: Int): Float =
        bar.left + bar.width() * minute / FastingSchedule.DAY_MINUTES.toFloat()

    fun drawBar(c: Canvas, bar: RectF, schedule: FastingSchedule, nowMinute: Int?, p: Palette, density: Float) {
        val radius = bar.height() / 2f

        c.save()
        clip.reset()
        clip.addRoundRect(bar, radius, radius, Path.Direction.CW)
        c.clipPath(clip)

        fill.color = p.fasting
        c.drawRect(bar, fill)

        fill.color = p.eating
        for ((a, b) in schedule.eatingSegments()) {
            c.drawRect(xFor(bar, a), bar.top, xFor(bar, b), bar.bottom, fill)
        }

        stroke.color = p.tick
        stroke.strokeWidth = 1f * density
        for (h in 3..21 step 3) {
            val x = xFor(bar, h * 60)
            val inset = if (h % 6 == 0) bar.height() * 0.2f else bar.height() * 0.35f
            c.drawLine(x, bar.top + inset, x, bar.bottom - inset, stroke)
        }
        c.restore()

        p.grip?.let { gripColor ->
            val mid = (schedule.eatStartMinute + schedule.eatMinutes / 2) % FastingSchedule.DAY_MINUTES
            val cx = xFor(bar, mid)
            stroke.color = gripColor
            stroke.strokeWidth = 2f * density
            val half = bar.height() * 0.22f
            for (i in -1..1) {
                val x = cx + i * 4f * density
                c.drawLine(x, bar.centerY() - half, x, bar.centerY() + half, stroke)
            }
        }

        if (nowMinute != null) {
            val x = xFor(bar, nowMinute)
            val over = 3f * density
            stroke.color = p.nowOutline
            stroke.strokeWidth = 4.5f * density
            c.drawLine(x, bar.top - over, x, bar.bottom + over, stroke)
            stroke.color = p.now
            stroke.strokeWidth = 2f * density
            c.drawLine(x, bar.top - over, x, bar.bottom + over, stroke)
        }
    }

    /** Bitmap for the home-screen widget, sized to the widget's width so it isn't stretched. */
    fun renderWidgetBitmap(ctx: Context, schedule: FastingSchedule, nowMinute: Int, widthDp: Int): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val w = (widthDp.coerceIn(80, 600) * d).toInt()
        val h = (18 * d).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val bar = RectF(3 * d, 4 * d, w - 3 * d, h - 4 * d)
        drawBar(Canvas(bmp), bar, schedule, nowMinute, WIDGET_PALETTE, d)
        return bmp
    }
}
