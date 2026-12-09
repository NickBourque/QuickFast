package com.quickfast.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.quickfast.FastingSchedule
import com.quickfast.Fmt
import com.quickfast.R
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.roundToInt

const val SNAP_MINUTES = 15

private fun nowMinuteOfDay(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

/**
 * A 24-hour bar with the eating window in green. Drag anywhere on it to slide the window;
 * it snaps to 15 minutes and wraps past midnight.
 */
@Composable
fun DayTimeline(
    schedule: FastingSchedule,
    onDrag: (FastingSchedule) -> Unit,
    onCommit: (FastingSchedule) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val status = LocalStatusColors.current
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val haptics = LocalHapticFeedback.current

    val current by rememberUpdatedState(schedule)
    val drag by rememberUpdatedState(onDrag)
    val commit by rememberUpdatedState(onCommit)

    var nowMinute by remember { mutableIntStateOf(nowMinuteOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMinute = nowMinuteOfDay()
        }
    }
    val labels = remember { (0..24 step 6).map { Fmt.hourLabel(context, it) } }

    val description = context.getString(
        R.string.window_label,
        Fmt.clock(context, schedule.eatStartMinute),
        Fmt.clock(context, schedule.eatEndMinute),
    )
    val earlier = context.getString(R.string.shift_earlier)
    val later = context.getString(R.string.shift_later)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(92.dp)
            .semantics {
                contentDescription = description
                customActions = listOf(
                    CustomAccessibilityAction(earlier) { commit(current.shiftedBy(-SNAP_MINUTES)); true },
                    CustomAccessibilityAction(later) { commit(current.shiftedBy(SNAP_MINUTES)); true },
                )
            }
            .pointerInput(Unit) {
                var startX = 0f
                var startMinute = 0
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        startX = offset.x
                        startMinute = current.eatStartMinute
                    },
                    onDragEnd = { commit(current) },
                    onDragCancel = { commit(current) },
                ) { change, _ ->
                    change.consume()
                    val barWidth = size.width - 2 * 16.dp.toPx()
                    val delta = (change.position.x - startX) / barWidth * FastingSchedule.DAY_MINUTES
                    val snapped = ((startMinute + delta) / SNAP_MINUTES).roundToInt() * SNAP_MINUTES
                    val next = current.withStart(snapped)
                    if (next != current) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        drag(next)
                    }
                }
            },
    ) {
        val inset = 16.dp.toPx()
        val barTop = 10.dp.toPx()
        val barH = 44.dp.toPx()
        val left = inset
        val width = size.width - 2 * inset
        fun x(minute: Int) = left + width * minute / FastingSchedule.DAY_MINUTES.toFloat()

        val bar = Path().apply {
            addRoundRect(RoundRect(left, barTop, left + width, barTop + barH, CornerRadius(barH / 2)))
        }
        clipPath(bar) {
            drawRect(status.fastingTrack, Offset(left, barTop), Size(width, barH))
            for ((a, b) in schedule.eatingSegments()) {
                drawRect(status.eatingTrack, Offset(x(a), barTop), Size(x(b) - x(a), barH))
            }
            val tick = colors.onSurface.copy(alpha = 0.18f)
            for (h in 3..21 step 3) {
                val inner = if (h % 6 == 0) 0.25f else 0.38f
                drawLine(
                    tick,
                    Offset(x(h * 60), barTop + barH * inner),
                    Offset(x(h * 60), barTop + barH * (1 - inner)),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }

        // Drag grip in the middle of the eating window.
        val mid = x((schedule.eatStartMinute + schedule.eatMinutes / 2) % FastingSchedule.DAY_MINUTES)
        val half = barH * 0.2f
        for (i in -1..1) {
            val gx = mid + i * 5.dp.toPx()
            drawLine(
                status.onEating.copy(alpha = 0.85f),
                Offset(gx, barTop + barH / 2 - half),
                Offset(gx, barTop + barH / 2 + half),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // "Now" marker.
        val nx = x(nowMinute)
        val over = 5.dp.toPx()
        drawLine(colors.surface, Offset(nx, barTop - over), Offset(nx, barTop + barH + over), 6.dp.toPx(), StrokeCap.Round)
        drawLine(colors.onSurface, Offset(nx, barTop - over), Offset(nx, barTop + barH + over), 2.5.dp.toPx(), StrokeCap.Round)

        labels.forEachIndexed { i, text ->
            val layout = measurer.measure(text, labelStyle)
            drawText(
                layout,
                topLeft = Offset(x(i * 360) - layout.size.width / 2f, barTop + barH + 10.dp.toPx()),
            )
        }
    }
}
