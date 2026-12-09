package com.quickfast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FastingScheduleTest {

    private fun at(day: Int, h: Int, m: Int = 0, s: Int = 0) = LocalDateTime.of(2026, 3, day, h, m, s)

    private val noonToEight = FastingSchedule(12 * 60, 8 * 60)
    private val tenPmToSixAm = FastingSchedule(22 * 60, 8 * 60)

    @Test
    fun eatingInsideSameDayWindow() {
        val st = noonToEight.stateAt(at(10, 13, 15, 30))
        assertEquals(Phase.EATING, st.phase)
        assertEquals(at(10, 20), st.endsAt)
    }

    @Test
    fun fastingAfterWindowEndsAtNextDayStart() {
        val st = noonToEight.stateAt(at(10, 21))
        assertEquals(Phase.FASTING, st.phase)
        assertEquals(at(11, 12), st.endsAt)
    }

    @Test
    fun boundariesAreStartInclusiveEndExclusive() {
        assertEquals(Phase.EATING, noonToEight.stateAt(at(10, 12)).phase)
        assertEquals(Phase.FASTING, noonToEight.stateAt(at(10, 20)).phase)
        assertEquals(at(11, 12), noonToEight.stateAt(at(10, 20)).endsAt)
    }

    @Test
    fun wrappingWindowBeforeMidnightEndsTomorrow() {
        assertTrue(tenPmToSixAm.wrapsMidnight)
        val st = tenPmToSixAm.stateAt(at(10, 23, 30))
        assertEquals(Phase.EATING, st.phase)
        assertEquals(at(11, 6), st.endsAt)
    }

    @Test
    fun wrappingWindowAfterMidnightEndsSameDay() {
        val st = tenPmToSixAm.stateAt(at(11, 1))
        assertEquals(Phase.EATING, st.phase)
        assertEquals(at(11, 6), st.endsAt)
    }

    @Test
    fun wrappingWindowFastingDuringDay() {
        val st = tenPmToSixAm.stateAt(at(11, 10))
        assertEquals(Phase.FASTING, st.phase)
        assertEquals(at(11, 22), st.endsAt)
    }

    @Test
    fun segmentsSplitAcrossMidnight() {
        assertEquals(listOf(720 to 1200), noonToEight.eatingSegments())
        assertEquals(listOf(1320 to 1440, 0 to 360), tenPmToSixAm.eatingSegments())
    }

    @Test
    fun windowEndingExactlyAtMidnightDoesNotWrap() {
        val s = FastingSchedule(16 * 60, 8 * 60)
        assertFalse(s.wrapsMidnight)
        assertEquals(0, s.eatEndMinute)
        assertEquals(at(11, 0), s.stateAt(at(10, 23, 59, 30)).endsAt)
    }

    @Test
    fun shiftingWrapsAroundTheClock() {
        assertEquals(15, FastingSchedule(23 * 60 + 45, 60).shiftedBy(30).eatStartMinute)
        assertEquals(23 * 60 + 45, FastingSchedule(15, 60).shiftedBy(-30).eatStartMinute)
    }

    @Test
    fun fastingHoursSetsEatingLength() {
        assertEquals(6 * 60, noonToEight.withFastingHours(18).eatMinutes)
        assertEquals(60, noonToEight.withFastingHours(23).eatMinutes)
    }

    @Test
    fun isEatingAtHandlesWrap() {
        assertTrue(tenPmToSixAm.isEatingAt(0))
        assertTrue(tenPmToSixAm.isEatingAt(22 * 60))
        assertFalse(tenPmToSixAm.isEatingAt(6 * 60))
        assertFalse(tenPmToSixAm.isEatingAt(12 * 60))
    }
}
