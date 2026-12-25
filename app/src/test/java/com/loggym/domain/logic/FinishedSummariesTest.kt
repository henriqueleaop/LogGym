package com.loggym.domain.logic

import com.loggym.domain.model.SessionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class FinishedSummariesTest {
    private fun s(id: Long, name: String, day: Int, volume: Double?, partial: Boolean = false) = SessionSummary(
        id = id, planName = "P", workoutName = name, startedAt = Instant.parse("2026-12-%02dT12:00:00Z".format(day)),
        finishedAt = Instant.parse("2026-12-%02dT13:00:00Z".format(day)), isPartial = partial, volumeKg = volume)

    @Test fun comparesWithLatestNonPartialSameWorkout() {
        val history = listOf(s(5, "Push", 10, 5300.0), s(4, "Pull", 9, 9000.0), s(3, "Push", 8, 4000.0, partial = true),
            s(2, "push ", 6, 5000.0), s(1, "Push", 2, 100.0))
        assertEquals(6, FinishedSummaries.of(history, 5)!!.volumeDeltaPercent)
    }

    @Test fun noDeltaWithoutBaseOrWhenPartialOrMissingVolume() {
        assertNull(FinishedSummaries.of(listOf(s(1, "Push", 2, 100.0)), 1)!!.volumeDeltaPercent)
        assertNull(FinishedSummaries.of(listOf(s(2, "Push", 3, 120.0, partial = true), s(1, "Push", 2, 100.0)), 2)!!.volumeDeltaPercent)
        assertNull(FinishedSummaries.of(listOf(s(2, "Push", 3, null), s(1, "Push", 2, 100.0)), 2)!!.volumeDeltaPercent)
        assertNull(FinishedSummaries.of(emptyList(), 9))
    }

    /** UX-FB-35. */
    @Test fun recordsOfTheFinishedWorkoutAndNoneWhenPartial() {
        fun done(id: Long, day: Int, kg: Double, partial: Boolean = false) =
            StatisticsFixtures.done(id, "12-%02d".format(day), 7, listOf(StatisticsFixtures.set(kg, 8)), partial = partial)
        val history = listOf(s(2, "Push", 3, null), s(1, "Push", 2, null))
        assertEquals(listOf(SetMark(30.0, 8)), FinishedSummaries.of(history, 2, listOf(done(2, 3, 30.0), done(1, 2, 25.0)))!!.records.map { it.mark })
        assertEquals(emptyList<ExerciseRecord>(), FinishedSummaries.of(history, 2, listOf(done(2, 3, 30.0, partial = true), done(1, 2, 25.0)))!!.records)
    }
}
