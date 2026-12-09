package com.quickfast

import android.content.Context
import java.time.ZoneId
import java.time.ZonedDateTime

/** Single place that recomputes state and pushes it to widgets, notifications and the alarm. */
object QuickFastSync {

    data class Snapshot(
        val schedule: FastingSchedule,
        val state: PhaseState,
        val nowMinuteOfDay: Int,
        val endMillis: Long,
        val remainingMillis: Long,
    ) {
        val eating: Boolean get() = state.phase == Phase.EATING
    }

    fun snapshot(ctx: Context): Snapshot {
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val schedule = Prefs.schedule(ctx)
        val state = schedule.stateAt(now.toLocalDateTime())
        val endMillis = state.endsAt.atZone(zone).toInstant().toEpochMilli()
        return Snapshot(
            schedule = schedule,
            state = state,
            nowMinuteOfDay = now.hour * 60 + now.minute,
            endMillis = endMillis,
            remainingMillis = (endMillis - now.toInstant().toEpochMilli()).coerceAtLeast(0),
        )
    }

    /**
     * @param fromAlarm true when called because a phase boundary was reached. Only then do we
     * post a notification, and only if the phase actually changed since we last looked.
     */
    fun refresh(ctx: Context, fromAlarm: Boolean) {
        val app = ctx.applicationContext
        val snap = snapshot(app)

        QuickFastWidget.updateAll(app, snap)

        val last = Prefs.lastPhase(app)
        if (fromAlarm && last != null && last != snap.state.phase) {
            Notifier.notifyPhase(app, snap)
        }
        Prefs.setLastPhase(app, snap.state.phase)

        // One second past the boundary so the next computation lands cleanly in the new phase.
        AlarmScheduler.scheduleAt(app, snap.endMillis + 1_000)
    }
}
