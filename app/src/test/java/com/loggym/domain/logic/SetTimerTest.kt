package com.loggym.domain.logic

import com.loggym.domain.logic.SetTimer.Phase
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SetTimerTest {
    private val t0 = Instant.parse("2026-12-19T12:00:00Z")
    private fun at(ms: Long) = t0.plusMillis(ms)

    @Test fun preparesCountsAndThenRunsOvertime() {
        val timer = SetTimer.start(1, t0, targetSeconds = 30)
        assertEquals(Phase.Preparing(3), timer.phase(at(0)))
        assertEquals(Phase.Preparing(1), timer.phase(at(2_500)))
        assertEquals(30L, (timer.phase(at(3_000)) as Phase.Counting).remainingSeconds)
        assertEquals(1L, (timer.phase(at(32_100)) as Phase.Counting).remainingSeconds)
        assertEquals(Phase.Overtime(0), timer.phase(at(33_000)))
        assertEquals(Phase.Overtime(12), timer.phase(at(45_400)))
        assertEquals(t0.plusSeconds(33), timer.targetReachedAt)
    }

    @Test fun recordsRealElapsedTimeRoundedToSecond() {
        val timer = SetTimer.start(1, t0, targetSeconds = 30)
        assertEquals(listOf(0), timer.sideDurations(at(1_000)))
        assertEquals(listOf(42), timer.sideDurations(at(3_000 + 41_600)))
    }

    @Test fun unilateralCountsLeftSwitchRightThenOvertime() {
        val timer = SetTimer.start(1, t0, targetSeconds = 20, sides = 2)
        assertEquals(0, (timer.phase(at(3_000 + 5_000)) as Phase.Counting).side)
        assertEquals(Phase.Switching(5), timer.phase(at(3_000 + 20_000)))
        val right = timer.phase(at(3_000 + 25_000)) as Phase.Counting
        assertEquals(1, right.side); assertEquals(20L, right.remainingSeconds)
        assertEquals(Phase.Overtime(3), timer.phase(at(3_000 + 48_000)))
        assertEquals(listOf(20, 23), timer.sideDurations(at(3_000 + 48_000)))
        assertEquals(listOf(10, 0), timer.sideDurations(at(3_000 + 10_000)))
    }

    @Test fun tickDelayAlignsToSecondBoundaries() {
        val timer = SetTimer.start(1, t0, targetSeconds = 30)
        assertEquals(1_000L, timer.nextTickDelayMillis(at(3_000)))
        assertEquals(700L, timer.nextTickDelayMillis(at(3_300)))
        assertEquals(300L, timer.nextTickDelayMillis(at(1_700)))
    }

    /** S18: cronometrar só o direito conta um lado, sem troca, e identifica o lado certo. */
    @Test fun singleSideCountsOnceAndReportsItsSide() {
        val timer = SetTimer.start(1, t0, targetSeconds = 20, side = com.loggym.domain.model.SetSide.RIGHT)
        assertEquals(timer.startedAt.plusSeconds(20), timer.targetReachedAt)
        assertEquals(1, (timer.phase(timer.startedAt.plusSeconds(5)) as SetTimer.Phase.Counting).side)
        assertEquals(listOf(23), timer.sideDurations(timer.startedAt.plusSeconds(23)))
    }
}
