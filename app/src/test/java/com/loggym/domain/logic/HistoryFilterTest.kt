package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.SessionSummary
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HistoryFilterTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    /** Sábado; a semana vai de 14 a 20/12. */
    private val today = LocalDate.of(2026, 12, 19)
    private fun session(id: Long, start: String, name: String = "A", partial: Boolean = false) =
        SessionSummary(id, "P", name, Instant.parse(start), null, partial, completedSetCount = 20, volumeKg = 5_000.0)
    private fun totals(session: Long, exercise: Long, group: MuscleGroup, sets: Int, volume: Double? = null) =
        HistoryExerciseTotals(session, exercise, "E$exercise", group, sets, volume)
    private val sessions = listOf(
        session(4, "2026-12-17T12:00:00Z", "B", partial = true),
        session(3, "2026-12-15T12:00:00Z"),
        // 14/12 02:30Z ainda é domingo, 13/12, em São Paulo.
        session(2, "2026-12-14T02:30:00Z", "B"),
        session(1, "2026-11-19T12:00:00Z"))
    private val rows = listOf(
        totals(4, 10, MuscleGroup.CALVES, 5, 100.0),
        totals(3, 10, MuscleGroup.CALVES, 3, 300.5), totals(3, 11, MuscleGroup.CALVES, 4), totals(3, 12, MuscleGroup.QUADS, 6, 900.0),
        totals(2, 10, MuscleGroup.CALVES, 2, 50.0), totals(1, 12, MuscleGroup.QUADS, 1, 10.0))
    private fun apply(filter: HistoryFilter) = filter.apply(sessions, rows, today, zone)

    @Test fun `series de panturrilha nesta semana somam exercicios do grupo e deixam parciais fora`() {
        val filter = HistoryFilter(period = HistoryPeriod.WEEK, group = MuscleGroup.CALVES)
        val result = apply(filter)
        assertEquals(listOf(3L), result.sessions.map { it.id })
        assertEquals(7, result.setCount)
        assertEquals(300.5, result.volumeKg!!, 0.0)
        assertEquals(1, result.hiddenPartials)
        val all = apply(filter.copy(includePartials = true))
        assertEquals(12, all.setCount)
        assertEquals(0, all.hiddenPartials)
    }

    @Test fun `periodos usam dia local e incluem as duas pontas`() {
        assertEquals(LocalDate.of(2026, 12, 14)..LocalDate.of(2026, 12, 20), HistoryFilter(period = HistoryPeriod.WEEK).range(today))
        assertEquals(LocalDate.of(2026, 12, 1)..LocalDate.of(2026, 12, 31), HistoryFilter(period = HistoryPeriod.MONTH).range(today))
        assertEquals(LocalDate.of(2026, 11, 20)..today, HistoryFilter(period = HistoryPeriod.LAST_30_DAYS).range(today))
        assertEquals(listOf(3L, 2L), apply(HistoryFilter(period = HistoryPeriod.LAST_30_DAYS)).sessions.map { it.id })
        val day = HistoryFilter(period = HistoryPeriod.CUSTOM, from = LocalDate.of(2026, 12, 13), to = LocalDate.of(2026, 11, 19))
        assertEquals(listOf(2L, 1L), apply(day).sessions.map { it.id })
    }

    @Test fun `divisao e exercicio combinam e volume sem contribuicao continua nulo`() {
        val both = apply(HistoryFilter(exerciseId = 10, workoutName = "B"))
        assertEquals(listOf(2L), both.sessions.map { it.id })
        assertEquals(2, both.sessions.single().completedSetCount)
        assertNull(apply(HistoryFilter(exerciseId = 11)).volumeKg)
        assertNull(apply(HistoryFilter(exerciseId = 99)).volumeKg)
        // Só divisão: valem os totais do treino inteiro.
        assertEquals(40, apply(HistoryFilter(workoutName = "A")).setCount)
        assertFalse(HistoryFilter(includePartials = true).isActive)
    }
}
