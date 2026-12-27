package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.SessionSummary
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import com.loggym.domain.model.WeekStart
import java.time.LocalDate
import java.time.ZoneId

class HistoryFilterTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    /** Sábado; a semana vai de 14 a 20/12. */
    private val today = LocalDate.of(2026, 12, 19)
    private fun session(id: Long, start: String, name: String = "A", partial: Boolean = false) =
        SessionSummary(id, "P", name, Instant.parse(start), null, partial, completedSetCount = 20, volumeKg = 5_000.0)
    private fun totals(session: Long, exercise: Long, group: MuscleGroup, sets: Int, volume: Double? = null) =
        HistoryExerciseTotals(session, exercise, "E$exercise", MuscleParticipations.of(group), sets, volume)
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
        assertEquals(listOf(3L), result.rows.map { it.session.id })
        assertEquals(7, result.setCount)
        assertEquals(300.5, result.volumeKg!!.toDouble(), 0.0)
        assertEquals(1, result.hiddenPartials)
        val all = apply(filter.copy(includePartials = true))
        assertEquals(12, all.setCount)
        assertEquals(0, all.hiddenPartials)
    }

    /** UX-FB-34: Costas reúne os subgrupos pela maior participação; o subgrupo mostra só quem o marca. */
    @Test fun `grupo principal inclui os subgrupos sem somar participacoes`() {
        fun row(exercise: Long, vararg factors: Pair<MuscleGroup, Int>) = HistoryExerciseTotals(3, exercise, "E$exercise",
            MuscleParticipations(mapOf(*factors), factors.first().first), 2, 100.0)
        val rows = listOf(row(1, MuscleGroup.LATS to 100, MuscleGroup.UPPER_BACK to 50), row(2, MuscleGroup.BACK to 100), row(3, MuscleGroup.QUADS to 100, MuscleGroup.LOWER_BACK to 50))
        fun of(group: MuscleGroup) = HistoryFilter(group = group).apply(sessions, rows, today, zone).let { it.equivalentSets.toDouble() to it.volumeKg!!.toDouble() }
        assertEquals(5.0 to 250.0, of(MuscleGroup.BACK))
        assertEquals(2.0 to 100.0, of(MuscleGroup.LATS)); assertEquals(1.0 to 50.0, of(MuscleGroup.UPPER_BACK)); assertEquals(1.0 to 50.0, of(MuscleGroup.LOWER_BACK))
    }

    @Test fun `periodos usam dia local e incluem as duas pontas`() {
        assertEquals(LocalDate.of(2026, 12, 14)..LocalDate.of(2026, 12, 20), HistoryFilter(period = HistoryPeriod.WEEK).range(today))
        assertEquals(LocalDate.of(2026, 12, 1)..LocalDate.of(2026, 12, 31), HistoryFilter(period = HistoryPeriod.MONTH).range(today))
        assertEquals(LocalDate.of(2026, 11, 20)..today, HistoryFilter(period = HistoryPeriod.LAST_30_DAYS).range(today))
        assertEquals(listOf(3L, 2L), apply(HistoryFilter(period = HistoryPeriod.LAST_30_DAYS)).rows.map { it.session.id })
        val day = HistoryFilter(period = HistoryPeriod.CUSTOM, from = LocalDate.of(2026, 12, 13), to = LocalDate.of(2026, 11, 19))
        assertEquals(listOf(2L, 1L), apply(day).rows.map { it.session.id })
    }

    @Test fun `divisao e exercicio combinam e volume sem contribuicao continua nulo`() {
        val both = apply(HistoryFilter(exerciseId = 10, workoutName = "B"))
        assertEquals(listOf(2L), both.rows.map { it.session.id })
        assertEquals(2, both.rows.single().setCount)
        assertEquals(20, both.rows.single().session.completedSetCount)
        assertNull(apply(HistoryFilter(exerciseId = 11)).volumeKg)
        assertNull(apply(HistoryFilter(exerciseId = 99)).volumeKg)
        // Só divisão: valem os totais do treino inteiro.
        assertEquals(40, apply(HistoryFilter(workoutName = "A")).setCount)
        assertFalse(HistoryFilter(includePartials = true).isActive)
    }

    /** UX-FB-23: puxada alta, 3 × 50 kg × 10. Costas 1 e bíceps 0,5; o total do treino continua o real. */
    @Test fun `series e volume do grupo seguem o fator e os reais nao mudam`() {
        val lat = MuscleParticipations(mapOf(MuscleGroup.BACK to 100, MuscleGroup.BICEPS to 50, MuscleGroup.FOREARMS to 0), MuscleGroup.BACK)
        val curl = MuscleParticipations(mapOf(MuscleGroup.BICEPS to 33), MuscleGroup.BICEPS)
        val rows = listOf(HistoryExerciseTotals(3, 1, "Puxada", lat, 3, 1_500.0), HistoryExerciseTotals(3, 2, "Rosca", curl, 1, 100.10),
            HistoryExerciseTotals(2, 1, "Puxada", lat, 0, null))
        fun by(filter: HistoryFilter) = filter.apply(sessions, rows, today, zone)
        by(HistoryFilter(group = MuscleGroup.BACK)).let {
            assertEquals(0, BigDecimal("3").compareTo(it.equivalentSets)); assertEquals(0, BigDecimal("1500").compareTo(it.volumeKg))
        }
        by(HistoryFilter(group = MuscleGroup.BICEPS, exerciseId = 1)).let {
            assertEquals(0, BigDecimal("1.5").compareTo(it.equivalentSets)); assertEquals(0, BigDecimal("750").compareTo(it.volumeKg))
            assertEquals(3, it.setCount)
        }
        // O treino entra uma vez e os exercícios somam sem arredondar: 1,5 + 0,33 e 750 + 33,033.
        by(HistoryFilter(group = MuscleGroup.BICEPS)).rows.single().let {
            assertEquals(3L, it.session.id); assertEquals(4, it.setCount)
            assertEquals(0, BigDecimal("1.83").compareTo(it.equivalentSets)); assertEquals(0, BigDecimal("783.033").compareTo(it.volumeKg))
            assertEquals(20, it.session.completedSetCount); assertEquals(5_000.0, it.session.volumeKg!!, 0.0)
        }
        // Fator zero e grupo ausente ficam fora; sem grupo, os números são os reais.
        assertTrue(by(HistoryFilter(group = MuscleGroup.FOREARMS)).rows.isEmpty())
        assertTrue(by(HistoryFilter(group = MuscleGroup.ABS)).rows.isEmpty())
        by(HistoryFilter(exerciseId = 1)).let {
            assertEquals(0, BigDecimal("3").compareTo(it.equivalentSets)); assertEquals(0, BigDecimal("1500").compareTo(it.volumeKg))
        }
    }

    @Test fun `tempo conta serie equivalente sem volume e zero continua diferente de nulo`() {
        val plank = MuscleParticipations.of(MuscleGroup.ABS, MuscleGroup.GLUTES)
        fun glutes(volume: Double?) = HistoryFilter(group = MuscleGroup.GLUTES)
            .apply(sessions, listOf(HistoryExerciseTotals(3, 1, "X", plank, 3, volume)), today, zone)
        assertNull(glutes(null).volumeKg); assertEquals(0, BigDecimal("1.5").compareTo(glutes(null).equivalentSets))
        assertEquals(0, BigDecimal.ZERO.compareTo(glutes(0.0).volumeKg))
        assertEquals("1,5", SessionMetrics.formatSets(glutes(null).equivalentSets))
        assertEquals("0,33", SessionMetrics.formatSets(BigDecimal("0.33"))); assertEquals("3", SessionMetrics.formatSets(BigDecimal("3.00")))
    }

    /** UX-FB-31. */
    @Test fun `esta semana segue o dia de inicio e o padrao e segunda`() {
        val week = HistoryFilter(period = HistoryPeriod.WEEK)
        assertEquals(LocalDate.of(2026, 12, 13)..LocalDate.of(2026, 12, 19), week.range(today, WeekStart.SUNDAY))
        assertEquals(LocalDate.of(2026, 12, 19)..LocalDate.of(2026, 12, 25), week.range(today, WeekStart.SATURDAY))
        assertEquals(week.range(today, WeekStart.MONDAY), week.range(today))
        // Qualquer dia inicia uma semana de sete dias que contém hoje.
        WeekStart.entries.forEach { start -> week.range(today, start)!!.let {
            assertEquals(start.day, it.start.dayOfWeek); assertEquals(it.start.plusDays(6), it.endInclusive); assertTrue(today in it)
        } }
        // O treino 2 é de domingo, 13/12, no fuso local.
        fun ids(start: WeekStart) = week.apply(sessions, rows, today, zone, start).rows.map { it.session.id }
        assertEquals(listOf(3L, 2L), ids(WeekStart.SUNDAY))
        assertEquals(listOf(3L), ids(WeekStart.MONDAY))
        val month = HistoryFilter(period = HistoryPeriod.MONTH)
        assertEquals(month.range(today), month.range(today, WeekStart.SUNDAY))
    }
}
