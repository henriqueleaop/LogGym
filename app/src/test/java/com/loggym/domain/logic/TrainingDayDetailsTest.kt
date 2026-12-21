package com.loggym.domain.logic

import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.LegacyWorkoutColors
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
            completedSetCount = sets, volumeKg = volume, workoutColor = color ?: LegacyWorkoutColors.toRgb(null, null, name))

    @Test fun mainWorkoutIsTheHighestVolumeOfTheDay() {
        val details = TrainingDays.details(listOf(session(1, 1, "Push", 3000.0, color = 0x2E7D32), session(2, 1, "Core", null, 20)), zone)
        assertEquals("Push", details.getValue(day(1)).workoutName)
        assertEquals(0x2E7D32, details.getValue(day(1)).color)
    }

    @Test fun dayIsPartialOnlyWhenEverySessionIs() {
        val details = TrainingDays.details(listOf(session(1, 1, "Push", 100.0), session(2, 1, "Core", 10.0, partial = true),
            session(3, 2, "Pull", 9000.0, partial = true)), zone)
        assertEquals(TrainingDayStatus.COMPLETE, details.getValue(day(1)).status)
        assertEquals(TrainingDayStatus.PARTIAL, details.getValue(day(2)).status)
    }

    /** Regra congelada da cor anterior à S20, usada só para converter bases e backups antigos. */
    @Test fun legacyAutomaticColorIsStableByNameAndExplicitColorWins() {
        assertEquals(LegacyWorkoutColors.index(null, null, "Push"), LegacyWorkoutColors.index(null, null, "  push "))
        assertEquals(5, LegacyWorkoutColors.index(5, null, "Push"))
        assertTrue(LegacyWorkoutColors.index(99, null, "Push") in 0 until LegacyWorkoutColors.COUNT)
        // 0.6.1: automática pela posição no plano — divisões vizinhas nunca repetem cor.
        assertEquals(listOf(0, 1, 2), (0..2).map { LegacyWorkoutColors.index(null, it, "x") })
        assertEquals(7, LegacyWorkoutColors.index(7, 0, "x"))
        // S18: a paleta tinha 20 cores, mas a automática seguia nas 16 publicadas.
        assertEquals(19, LegacyWorkoutColors.index(19, 0, "x"))
        assertEquals(0, LegacyWorkoutColors.index(null, 16, "x"))
        assertEquals(Math.floorMod("push".hashCode().toLong() * 2_654_435_761L, 16L).toInt(), LegacyWorkoutColors.index(null, null, "Push"))
        assertEquals(20, LegacyWorkoutColors.light.distinct().size)
        assertEquals(20, LegacyWorkoutColors.dark.distinct().size)
        assertEquals(0x3F51B5, LegacyWorkoutColors.toRgb(null, 0, "x"))
        assertEquals(0x9FA8DA, LegacyWorkoutColors.darkOf(0x3F51B5))
    }

    /** UX-FB-25: divisão nova recebe a primeira cor livre; com todas em uso, o ciclo recomeça. */
    @Test fun newWorkoutColorIsFirstFreeAndHexRoundTrips() {
        assertEquals(WorkoutColors.palette[0], WorkoutColors.firstFree(emptyList()))
        assertEquals(WorkoutColors.palette[2], WorkoutColors.firstFree(listOf(WorkoutColors.palette[0], WorkoutColors.palette[1], 0x123456)))
        assertEquals(WorkoutColors.palette[1], WorkoutColors.firstFree(WorkoutColors.palette + 0x123456))
        assertEquals(24, WorkoutColors.palette.distinct().size)
        assertTrue(WorkoutColors.palette.none { it in LegacyWorkoutColors.light })
        assertEquals("#0781B3", WorkoutColors.toHex(0x0781B3))
        assertEquals(0x0781B3, WorkoutColors.parseHex("#0781b3"))
        assertEquals(0x0781B3, WorkoutColors.parseHex(" 0781B3 "))
        listOf("", "#", "#12345", "#1234567", "#12345G", "12 345", "+12345").forEach { assertEquals(it, null, WorkoutColors.parseHex(it)) }
        assertTrue(WorkoutColors.isValid(0) && WorkoutColors.isValid(0xFFFFFF) && !WorkoutColors.isValid(-1) && !WorkoutColors.isValid(0x1000000))
    }
}
