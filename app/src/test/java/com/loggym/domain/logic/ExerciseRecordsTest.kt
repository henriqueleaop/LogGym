package com.loggym.domain.logic

import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.set
import com.loggym.domain.logic.StatisticsFixtures.split
import com.loggym.domain.logic.StatisticsFixtures.timed
import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.TrackingType
import org.junit.Assert.*
import org.junit.Test

/** UX-FB-35: recordes de carga, repetições na mesma carga e tempo. */
class ExerciseRecordsTest {
    private fun outings(vararg sets: List<com.loggym.domain.model.SessionSet>) = sets.mapIndexed { i, s -> done(i + 1L, "12-%02d".format(i + 1), 7, s) }
    private fun records(rows: List<PerformedExercise>) = ExerciseRecords.all(rows).map { it.sessionId to it.kind }

    @Test fun firstWorkoutIsTheBaseline() {
        assertTrue(records(outings(listOf(set(25.0, 7)))).isEmpty())
        val standing = ExerciseRecords.standings(outings(listOf(set(25.0, 7)))).single()
        assertNull(standing.lastRecord); assertNull(standing.sessionsSinceRecord); assertEquals(SetMark(25.0, 7), standing.bestMark)
    }

    /** Caso real: Crucifixo inverso, 25 kg × 7 → 25 kg × 10. */
    @Test fun moreRepsAtTheSameLoadIsARecordAndRepeatingIsNot() {
        val rows = outings(listOf(set(25.0, 7)), listOf(set(25.0, 10)), listOf(set(25.0, 10)))
        assertEquals(listOf(2L to RecordKind.REPS), records(rows))
        assertEquals(SetMark(25.0, 10), ExerciseRecords.all(rows).single().mark)
        assertEquals(1, ExerciseRecords.standings(rows).single().sessionsSinceRecord)
    }

    @Test fun heavierLoadWinsOverRepsAndThereIsOnePerWorkout() {
        val rows = outings(listOf(set(25.0, 7)), listOf(set(25.0, 12), set(27.5, 5), set(30.0, 3)))
        val record = ExerciseRecords.all(rows).single()
        assertEquals(RecordKind.LOAD to SetMark(30.0, 3), record.kind to record.mark)
    }

    /** Baixar a carga e fazer mais repetições não é recorde, nem em carga inédita, nem se uma maior já teve mais. */
    @Test fun lighterLoadNeedsToBeKnownAndBeatHeavierOnes() {
        assertTrue(records(outings(listOf(set(25.0, 7)), listOf(set(20.0, 15)))).isEmpty())
        assertTrue(records(outings(listOf(set(20.0, 8), set(25.0, 10)), listOf(set(20.0, 9)))).isEmpty())
        assertEquals(listOf(2L to RecordKind.REPS), records(outings(listOf(set(20.0, 8), set(25.0, 10)), listOf(set(20.0, 11)))))
    }

    @Test fun eachSideIsAMarkAndTheBestOneCounts() {
        val rows = outings(listOf(split(10.0 to 8, 10.0 to 9)), listOf(split(10.0 to 9, 10.0 to 9)), listOf(split(10.0 to 7, 12.0 to 5)))
        assertEquals(listOf(3L to RecordKind.LOAD), records(rows))
        assertEquals(SetMark(12.0, 5), ExerciseRecords.standings(rows).single().bestMark)
    }

    @Test fun zeroLoadIsAValueAndMissingValuesAreNot() {
        assertEquals(listOf(2L to RecordKind.REPS), records(outings(listOf(set(0.0, 10)), listOf(set(0.0, 12)))))
        assertEquals(listOf(2L to RecordKind.REPS), records(outings(listOf(set(0.0, 10)), listOf(set(-0.0, 12)))))
        assertTrue(ExerciseRecords.marks(set(null, 10)).isEmpty() && ExerciseRecords.marks(set(10.0, null)).isEmpty() && ExerciseRecords.marks(set(10.0, 0)).isEmpty())
        // Um treino só com campos vazios não vira base nem recorde.
        assertTrue(records(outings(listOf(set(null, null)), listOf(set(50.0, 5)))).isEmpty())
    }

    @Test fun durationAndTypeAreSeparate() {
        fun hold(id: Long, day: String, seconds: Int?) = done(id, day, 7, listOf(timed(seconds)), type = TrackingType.TIME, repMax = null)
        val rows = listOf(hold(1, "12-01", 45), hold(2, "12-02", 45), hold(3, "12-03", 60), done(4, "12-04", 7, listOf(set(10.0, 5))))
        assertEquals(listOf(3L to RecordKind.DURATION), records(rows))
        val standings = ExerciseRecords.standings(rows).associateBy { it.trackingType }
        assertEquals(60 to null, standings.getValue(TrackingType.TIME).let { it.bestDurationSeconds to it.bestMark })
        assertEquals(null to SetMark(10.0, 5), standings.getValue(TrackingType.WEIGHT_REPS).let { it.bestDurationSeconds to it.bestMark })
    }

    @Test fun partialWorkoutsAreIgnoredEverywhere() {
        val rows = listOf(done(1, "12-01", 7, listOf(set(20.0, 8))), done(2, "12-02", 7, listOf(set(40.0, 8)), partial = true), done(3, "12-03", 7, listOf(set(25.0, 8))))
        assertEquals(listOf(3L to RecordKind.LOAD), records(rows))
        assertTrue(ExerciseRecords.ofSession(rows, 2).isEmpty())
        assertEquals(listOf(25.0, 20.0), ExerciseRecords.bestByLoad(rows).map { it.weightKg })
        assertEquals(2, ExerciseRecords.standings(rows).single().sessionCount)
    }

    /** Feito só em treinos parciais: consta como feito, mas sem marca, recorde ou contagem inventados. */
    @Test fun exerciseDoneOnlyInPartialWorkoutsIsListedWithoutMarks() {
        val rows = listOf(done(1, "12-01", 7, listOf(set(20.0, 8)), partial = true), done(2, "12-02", 7, listOf(set(40.0, 8)), partial = true))
        val standing = ExerciseRecords.standings(rows).single()
        assertEquals(listOf(7L, 0, rows[1].startedAt), listOf(standing.exerciseId, standing.sessionCount, standing.lastStartedAt))
        assertTrue(listOf(standing.bestMark, standing.bestDurationSeconds, standing.lastRecord, standing.sessionsSinceRecord).all { it == null })
        assertFalse(standing.reachedTopOfTarget)
    }

    @Test fun orderOfInputDoesNotMatterAndUnknownExerciseIsSkipped() {
        val rows = outings(listOf(set(20.0, 8)), listOf(set(25.0, 8)), listOf(set(22.5, 8)))
        assertEquals(records(rows), records(rows.reversed()))
        assertTrue(ExerciseRecords.standings(listOf(done(1, "12-01", null, listOf(set(20.0, 8))))).isEmpty())
    }

    @Test fun sessionRecordsKeepTheWorkoutOrder() {
        val rows = listOf(done(1, "12-01", 1, listOf(set(10.0, 8))), done(1, "12-01", 2, listOf(set(10.0, 8))), done(1, "12-01", 3, listOf(set(10.0, 8))),
            done(2, "12-02", 3, listOf(set(12.0, 8))), done(2, "12-02", 2, listOf(set(10.0, 8))), done(2, "12-02", 1, listOf(set(10.0, 9))))
        assertEquals(listOf(3L, 1L), ExerciseRecords.ofSession(rows, 2).map { it.exerciseId })
    }

    @Test fun topOfTargetNeedsEverySetAndBothSides() {
        fun top(vararg sets: com.loggym.domain.model.SessionSet, target: Int = 2, repMax: Int? = 12) =
            ExerciseRecords.standings(listOf(done(1, "12-01", 7, sets.toList(), target = target, repMax = repMax))).single().reachedTopOfTarget
        assertTrue(top(set(20.0, 12), set(20.0, 13)))
        assertFalse(top(set(20.0, 12), set(20.0, 11)))
        assertFalse(top(set(20.0, 12)))
        assertFalse(top(set(20.0, 12), set(null, 12)))
        assertTrue(top(split(10.0 to 12, 10.0 to 12), target = 1)); assertFalse(top(split(10.0 to 12, 10.0 to 11), target = 1))
        assertFalse(top(split(10.0 to 12, null to null), target = 1))
        assertFalse(top(set(20.0, 12), set(20.0, 12), repMax = null))
    }

    /** Só o último treino vale para o aviso. */
    @Test fun topOfTargetFollowsTheLatestWorkout() {
        fun outing(id: Long, reps: Int) = done(id, "12-0$id", 7, listOf(set(20.0, reps)), target = 1)
        assertFalse(ExerciseRecords.standings(listOf(outing(1, 12), outing(2, 10))).single().reachedTopOfTarget)
        assertTrue(ExerciseRecords.standings(listOf(outing(1, 10), outing(2, 12))).single().reachedTopOfTarget)
    }

    @Test fun repsAtLoadUsesTheBestSetOfEachWorkoutWithThatExactLoad() {
        val rows = outings(listOf(set(25.0, 7), set(25.0, 9)), listOf(set(30.0, 5)), listOf(set(25.0, 10), set(30.0, 6)))
        assertEquals(listOf(1L to 9.0, 3L to 10.0), ExerciseRecords.repsAt(rows, 25.0).map { it.sessionId to it.value })
        // Empate em dois treinos: a maior carga vem primeiro.
        assertEquals(listOf(30.0, 25.0), ExerciseRecords.loads(rows))
        assertEquals(listOf(Triple(30.0, 6, 3L), Triple(25.0, 10, 3L)), ExerciseRecords.bestByLoad(rows).map { Triple(it.weightKg, it.reps, it.sessionId) })
        assertTrue(ExerciseRecords.repsAt(rows, 27.5).isEmpty())
    }

    /** UX-FB-60: anotar de outro jeito não é ficar mais forte. */
    @Test fun loadIsOnlyComparedWithTheSameWayOfWritingIt() {
        fun rows(vararg items: Pair<Double, com.loggym.domain.model.LoadMode?>) = items.mapIndexed { i, (weight, mode) -> done(i + 1L, "12-%02d".format(i + 1), 7, listOf(set(weight, 10))).copy(loadMode = mode) }
        val total = com.loggym.domain.model.LoadMode.TOTAL
        val mixed = rows(20.0 to null, 40.0 to total, 22.0 to null, 44.0 to total)
        assertEquals(listOf(3L to RecordKind.LOAD, 4L to RecordKind.LOAD).toSet(), records(mixed).toSet())
        assertEquals("A melhor série é do jeito de hoje", SetMark(44.0, 10), ExerciseRecords.standings(mixed).single().bestMark)
        assertEquals(SetMark(22.0, 10), ExerciseRecords.standings(mixed.dropLast(1)).single().bestMark)
        val levels = com.loggym.domain.model.LoadMode.NOT_KG
        rows(20.0 to levels, 30.0 to levels).let { assertTrue(records(it).isEmpty()); assertNull(ExerciseRecords.standings(it).single().bestMark) }
    }

    private fun assisted(vararg sets: List<com.loggym.domain.model.SessionSet>) = outings(*sets).map { it.copy(loadMode = com.loggym.domain.model.LoadMode.ASSISTANCE) }

    /** UX-FB-73: no graviton, 45 kg de ajuda é mais difícil que 50. */
    @Test fun lessAssistanceIsTheHarderLoad() {
        val rows = assisted(listOf(set(50.0, 8), set(55.0, 12)), listOf(set(60.0, 15)), listOf(set(45.0, 6), set(50.0, 9)))
        val record = ExerciseRecords.all(rows).single()
        assertEquals(Triple(3L, RecordKind.LOAD, SetMark(45.0, 6)), Triple(record.sessionId, record.kind, record.mark))
        assertEquals("Supera a menor ajuda anterior", SetMark(50.0, 8), record.previousMark)
        assertEquals(SetMark(45.0, 6), ExerciseRecords.standings(rows).single().bestMark)
        assertEquals(SetMark(45.0, 6), ExerciseRecords.best(rows))
        assertEquals("Da mais difícil para a mais fácil", listOf(45.0, 50.0, 55.0, 60.0), ExerciseRecords.bestByLoad(rows).map { it.weightKg })
        assertEquals("Empate: a mais difícil primeiro", listOf(50.0, 45.0, 55.0, 60.0), ExerciseRecords.loads(rows))
        // Sem ajuda nenhuma é o mais difícil de todos, e não "sem carga".
        assertEquals(listOf(2L to RecordKind.LOAD), records(assisted(listOf(set(5.0, 8)), listOf(set(0.0, 3)))))
    }

    @Test fun moreRepsWithTheSameAssistanceCountUnlessLessAssistanceAlreadyHadMore() {
        assertEquals(listOf(2L to RecordKind.REPS), records(assisted(listOf(set(50.0, 8)), listOf(set(50.0, 9)))))
        assertTrue("Mais ajuda e mais repetições não é recorde", records(assisted(listOf(set(50.0, 8)), listOf(set(60.0, 15)))).isEmpty())
        assertTrue(records(assisted(listOf(set(50.0, 8), set(45.0, 10)), listOf(set(50.0, 9)))).isEmpty())
    }
}
