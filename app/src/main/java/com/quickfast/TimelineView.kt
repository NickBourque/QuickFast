package com.quickfast

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A 24-hour linear timeline with the eating window drawn in green. Drag anywhere on it to
 * slide the window left or right; it wraps around midnight. Snaps to [SNAP_MINUTES].
 */
class TimelineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var schedule: FastingSchedule = FastingSchedule.DEFAULT
        set(value) {
            field = value
            invalidate()
        }

    /** Called continuously while dragging. */
    var onWindowDragged: ((FastingSchedule) -> Unit)? = null

    /** Called once when the finger lifts after a drag. */
    var onWindowCommitted: ((FastingSchedule) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val bar = RectF()
    private val palette = TimelineDrawer.Palette(
        fasting = ContextCompat.getColor(context, R.color.timeline_fasting),
        eating = ContextCompat.getColor(context, R.color.timeline_eating),
        tick = ContextCompat.getColor(context, R.color.timeline_tick),
        now = ContextCompat.getColor(context, R.color.timeline_now),
        nowOutline = ContextCompat.getColor(context, R.color.timeline_now_outline),
        grip = 0xCCFFFFFF.toInt(),
    )
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f, resources.displayMetrics)
        color = ContextCompat.getColor(context, R.color.timeline_label)
    }

    private var downX = 0f
    private var downStart = 0
    private var moved = false

    private val minuteTicker = object : Runnable {
        override fun run() {
            invalidate()
            postDelayed(this, 30_000)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(minuteTicker)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(minuteTicker)
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desired = (76 * density).toInt() + paddingTop + paddingBottom
        setMeasuredDimension(
            getDefaultSize(suggestedMinimumWidth, widthMeasureSpec),
            resolveSize(desired, heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        val sideInset = 14f * density
        val labelArea = 22f * density
        bar.set(
            paddingLeft + sideInset,
            paddingTop + 8f * density,
            width - paddingRight - sideInset,
            height - paddingBottom - labelArea,
        )
        val now = LocalTime.now()
        TimelineDrawer.drawBar(canvas, bar, schedule, now.hour * 60 + now.minute, palette, density)

        val baseline = height - paddingBottom - 4f * density
        for (h in 0..24 step 6) {
            canvas.drawText(Fmt.hourLabel(context, h), TimelineDrawer.xFor(bar, h * 60), baseline, labelPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled || bar.width() <= 0f) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downStart = schedule.eatStartMinute
                moved = false
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                if (!moved && abs(dx) < 4 * density) return true
                moved = true
                val deltaMinutes = dx / bar.width() * FastingSchedule.DAY_MINUTES
                val snapped = ((downStart + deltaMinutes) / SNAP_MINUTES).roundToInt() * SNAP_MINUTES
                val next = schedule.withStart(snapped)
                if (next != schedule) {
                    schedule = next
                    onWindowDragged?.invoke(next)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (moved) onWindowCommitted?.invoke(schedule) else performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (moved) onWindowCommitted?.invoke(schedule)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()

    companion object {
        const val SNAP_MINUTES = 15
    }
}
