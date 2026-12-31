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

    /** UX-FB-42: até seis treinos completos da mesma divisão, em ordem, terminando neste. */
    @Test fun volumesOfTheLastWorkoutsEndInThisOne() {
        val history = (1..9).map { s(it.toLong(), "Push", it, it * 100.0) } + s(20, "Pull", 3, 1.0) + s(21, "Push", 4, 1.0, partial = true) + s(22, "Push", 5, null) + s(23, "Push", 28, 9.0)
        assertEquals(listOf(4L, 5L, 6L, 7L, 8L, 9L).map { it to it * 100.0 }, FinishedSummaries.of(history, 9)!!.volumes.map { it.sessionId to it.volumeKg })
        assertEquals("um só não é comparação", emptyList<WorkoutVolume>(), FinishedSummaries.of(history, 1)!!.volumes)
        assertEquals("parcial", emptyList<WorkoutVolume>(), FinishedSummaries.of(history, 21)!!.volumes)
        assertEquals("sem volume", emptyList<WorkoutVolume>(), FinishedSummaries.of(history, 22)!!.volumes)
    }

    @Test fun evolutionComparesTheBestSetWithThePreviousCompleteWorkout() {
        fun done(session: Long, day: Int, exercise: Long?, vararg sets: Pair<Double, Int>, partial: Boolean = false) =
            StatisticsFixtures.done(session, "12-%02d".format(day), exercise, sets.map { StatisticsFixtures.set(it.first, it.second) }, partial = partial)
        fun timed(session: Long, day: Int, seconds: Int) =
            StatisticsFixtures.done(session, "12-%02d".format(day), 5, listOf(StatisticsFixtures.timed(seconds)), type = com.loggym.domain.model.TrackingType.TIME)
        val rows = listOf(done(1, 2, 1, 80.0 to 8), done(1, 2, 2, 30.0 to 10), done(1, 2, 3, 50.0 to 8), done(1, 2, 4, 20.0 to 9), timed(1, 2, 60),
            // Entre os dois, só um parcial: não serve de comparação.
            done(2, 4, 1, 200.0 to 1, partial = true),
            done(3, 6, 1, 82.5 to 5, 60.0 to 12), done(3, 6, 2, 30.0 to 12), done(3, 6, 3, 50.0 to 8), done(3, 6, 4, 20.0 to 8), timed(3, 6, 45), done(3, 6, 9, 10.0 to 10), done(3, 6, null, 5.0 to 5))
        val history = listOf(s(3, "Push", 6, null), s(2, "Push", 4, null, partial = true), s(1, "Push", 2, null))
        val found = FinishedSummaries.of(history, 3, rows)!!.exercises
        assertEquals(listOf(Trend.UP, Trend.UP, Trend.SAME, Trend.DOWN, Trend.DOWN, null, null), found.map { it.trend })
        assertEquals(SetMark(82.5, 5) to SetMark(80.0, 8), found[0].mark to found[0].previousMark)
        assertEquals(45 to 60, found[4].seconds to found[4].previousSeconds)
        // Um treino parcial lista o que foi feito, sem comparar.
        assertEquals(listOf(null), FinishedSummaries.of(history, 2, rows)!!.exercises.map { it.trend })
    }

    /** UX-FB-73: baixar a ajuda da máquina é subir; com a mesma ajuda, valem as repetições. */
    @Test fun lessAssistanceIsAnImprovement() {
        fun trend(before: Pair<Double, Int>, now: Pair<Double, Int>, mode: com.loggym.domain.model.LoadMode?): Trend? {
            val rows = listOf(before, now).mapIndexed { i, (weight, reps) ->
                StatisticsFixtures.done(i + 1L, "12-0${i + 1}", 7, listOf(StatisticsFixtures.set(weight, reps))).copy(loadMode = mode) }
            return FinishedSummaries.of(listOf(s(2, "Push", 2, null), s(1, "Push", 1, null)), 2, rows)!!.exercises.single().trend
        }
        val help = com.loggym.domain.model.LoadMode.ASSISTANCE
        assertEquals(listOf(Trend.UP, Trend.DOWN, Trend.UP, Trend.SAME),
            listOf(45.0 to 6, 55.0 to 12, 50.0 to 9, 50.0 to 8).map { trend(50.0 to 8, it, help) })
        assertEquals(Trend.DOWN, trend(50.0 to 8, 45.0 to 6, null))
    }

    @Test fun recordsCarryWhatWasBeaten() {
        fun day(session: Long, day: Int, vararg sets: Pair<Double, Int>) = StatisticsFixtures.done(session, "12-%02d".format(day), 7, sets.map { StatisticsFixtures.set(it.first, it.second) })
        val rows = listOf(day(1, 2, 80.0 to 8, 60.0 to 9), day(2, 3, 82.5 to 6), day(3, 4, 60.0 to 11), day(4, 5, 80.0 to 9))
        fun record(id: Long) = ExerciseRecords.ofSession(rows, id).singleOrNull()
        assertEquals(RecordKind.LOAD to SetMark(80.0, 8), record(2)!!.let { it.kind to it.previousMark })
        // Com 60 kg, o que valia era o 9 já feito com ela; com 80 kg, o 8.
        assertEquals(RecordKind.REPS to SetMark(60.0, 9), record(3)!!.let { it.kind to it.previousMark })
        assertEquals(RecordKind.REPS to SetMark(80.0, 8), record(4)!!.let { it.kind to it.previousMark })
    }
}
