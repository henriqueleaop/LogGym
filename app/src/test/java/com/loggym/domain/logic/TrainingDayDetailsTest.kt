package com.loggym.domain.logic

import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.WorkoutColors
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class TrainingDayDetailsTest {
    private val zone = ZoneOffset.UTC
    private fun day(n: Int) = LocalDate.of(2026, 12, n)
    private fun session(id: Long, d: Int, name: String, volume: Double?, sets: Int = 10, partial: Boolean = false, color: Int? = null) =
        SessionSummary(id, "Plano", name, Instant.parse("2026-12-%02dT10:%02d:00Z".format(d, id % 60)), null, partial,
            completedSetCount = sets, volumeKg = volume, workoutColor = WorkoutColors.resolve(color, name))

    @Test fun mainWorkoutIsTheHighestVolumeOfTheDay() {
        val details = TrainingDays.details(listOf(session(1, 1, "Push", 3000.0, color = 2), session(2, 1, "Core", null, 20)), zone)
        assertEquals("Push", details.getValue(day(1)).workoutName)
        assertEquals(2, details.getValue(day(1)).color)
    }

    @Test fun dayIsPartialOnlyWhenEverySessionIs() {
        val details = TrainingDays.details(listOf(session(1, 1, "Push", 100.0), session(2, 1, "Core", 10.0, partial = true),
            session(3, 2, "Pull", 9000.0, partial = true)), zone)
        assertEquals(TrainingDayStatus.COMPLETE, details.getValue(day(1)).status)
        assertEquals(TrainingDayStatus.PARTIAL, details.getValue(day(2)).status)
    }

    @Test fun automaticColorIsStableByNameAndExplicitColorWins() {
        assertEquals(WorkoutColors.resolve(null, "Push"), WorkoutColors.resolve(null, "  push "))
        assertEquals(5, WorkoutColors.resolve(5, "Push"))
        assertTrue(WorkoutColors.resolve(99, "Push") in 0 until WorkoutColors.COUNT)
        // 0.6.1: automática pela posição no plano — divisões vizinhas nunca repetem cor.
        assertEquals(listOf(0, 1, 2), (0..2).map { WorkoutColors.resolve(null, it, "x") })
        assertEquals(7, WorkoutColors.resolve(7, 0, "x"))
        assertEquals(WorkoutColors.resolve(null, "Push"), WorkoutColors.resolve(null, null, "Push"))
        // S18: a paleta tem 20 cores, mas a automática segue nas 16 publicadas, para nada mudar sozinho.
        assertEquals(19, WorkoutColors.resolve(19, 0, "x"))
        assertEquals(0, WorkoutColors.resolve(null, 16, "x"))
        assertEquals(Math.floorMod("push".hashCode().toLong() * 2_654_435_761L, 16L).toInt(), WorkoutColors.resolve(null, "Push"))
        assertEquals((0 until WorkoutColors.COUNT).toList(), WorkoutColors.displayOrder.sorted())
        assertEquals(20, WorkoutColors.COUNT)
    }
}
