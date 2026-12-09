package com.quickfast

import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

enum class Phase { EATING, FASTING }

/** Where we are right now: the current phase and the wall-clock moment it ends. */
data class PhaseState(val phase: Phase, val endsAt: LocalDateTime)

/**
 * A daily eating window. Everything outside it is fasting.
 *
 * The window is defined by its start (minute of the day, 0..1439) and its length. If
 * start + length runs past midnight the window wraps: it starts late one day and ends
 * early the next.
 */
data class FastingSchedule(val eatStartMinute: Int, val eatMinutes: Int) {

    init {
        require(eatStartMinute in 0 until DAY_MINUTES) { "eatStartMinute out of range: $eatStartMinute" }
        require(eatMinutes in 1 until DAY_MINUTES) { "eatMinutes out of range: $eatMinutes" }
    }

    val fastMinutes: Int get() = DAY_MINUTES - eatMinutes

    /** Minute of day the eating window closes (may be "tomorrow" if [wrapsMidnight]). */
    val eatEndMinute: Int get() = (eatStartMinute + eatMinutes) % DAY_MINUTES

    val wrapsMidnight: Boolean get() = eatStartMinute + eatMinutes > DAY_MINUTES

    /** Eating spans on a 0..1440 timeline as [start, end) pairs; two of them when wrapping. */
    fun eatingSegments(): List<Pair<Int, Int>> =
        if (wrapsMidnight) listOf(eatStartMinute to DAY_MINUTES, 0 to eatEndMinute)
        else listOf(eatStartMinute to eatStartMinute + eatMinutes)

    fun isEatingAt(minuteOfDay: Int): Boolean =
        Math.floorMod(minuteOfDay - eatStartMinute, DAY_MINUTES) < eatMinutes

    fun stateAt(now: LocalDateTime): PhaseState {
        val t = now.truncatedTo(ChronoUnit.SECONDS)
        val offset = Math.floorMod(t.toLocalTime().toSecondOfDay() - eatStartMinute * 60, DAY_SECONDS)
        val eatSeconds = eatMinutes * 60
        return if (offset < eatSeconds) {
            PhaseState(Phase.EATING, t.plusSeconds((eatSeconds - offset).toLong()))
        } else {
            PhaseState(Phase.FASTING, t.plusSeconds((DAY_SECONDS - offset).toLong()))
        }
    }

    fun withStart(minute: Int): FastingSchedule =
        copy(eatStartMinute = Math.floorMod(minute, DAY_MINUTES))

    fun shiftedBy(deltaMinutes: Int): FastingSchedule = withStart(eatStartMinute + deltaMinutes)

    fun withFastingHours(hours: Int): FastingSchedule =
        copy(eatMinutes = DAY_MINUTES - hours.coerceIn(1, 23) * 60)

    companion object {
        const val DAY_MINUTES = 24 * 60
        const val DAY_SECONDS = DAY_MINUTES * 60

        /** 16:8, eating noon to 8 pm. */
        val DEFAULT = FastingSchedule(12 * 60, 8 * 60)
    }
}
