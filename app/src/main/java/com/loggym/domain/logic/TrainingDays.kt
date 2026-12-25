package com.loggym.domain.logic

import com.loggym.domain.model.SessionSummary
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** S15: presença diária derivada de treinos concluídos. Parcial só quando todos os treinos do dia são parciais. */
enum class TrainingDayStatus { COMPLETE, PARTIAL }

/** S16: dia treinado com a cor da divisão principal para o mapa e o calendário. */
data class TrainingDay(val status: TrainingDayStatus, val color: Int, val workoutName: String)

/** S15: regras puras de agrupamento por dia local, compartilhadas por histórico e estatísticas. */
object TrainingDays {
    fun dayOf(instant: Instant, zone: ZoneId): LocalDate = instant.atZone(zone).toLocalDate()

    fun statuses(sessions: List<SessionSummary>, zone: ZoneId): Map<LocalDate, TrainingDayStatus> =
        sessions.groupBy { dayOf(it.startedAt, zone) }.mapValues { (_, day) ->
            if (day.all { it.isPartial }) TrainingDayStatus.PARTIAL else TrainingDayStatus.COMPLETE
        }

    /**
     * S16: divisão principal do dia (maior volume; sem volume, mais séries; empate, a mais recente).
     */
    fun details(sessions: List<SessionSummary>, zone: ZoneId): Map<LocalDate, TrainingDay> =
        sessions.groupBy { dayOf(it.startedAt, zone) }.mapValues { (_, day) ->
            val main = day.sortedWith(compareByDescending<SessionSummary> { it.volumeKg ?: -1.0 }
                .thenByDescending { it.completedSetCount }.thenByDescending { it.startedAt }).first()
            val partial = day.all { it.isPartial }
            TrainingDay(if (partial) TrainingDayStatus.PARTIAL else TrainingDayStatus.COMPLETE, main.workoutColor,
                main.workoutName)
        }

    /** Cor e nome das divisões dos dias, da mais frequente para a menos. Cada nome aparece uma vez, com a cor mais usada. */
    fun legend(days: Collection<TrainingDay>): List<Pair<Int, String>> = days.groupBy { it.color to it.workoutName.trim() }
        .entries.sortedByDescending { it.value.size }.map { it.key }.distinctBy { it.second.lowercase() }

    fun inMonth(sessions: List<SessionSummary>, month: YearMonth, zone: ZoneId): List<SessionSummary> =
        sessions.filter { YearMonth.from(dayOf(it.startedAt, zone)) == month }

    fun onDay(sessions: List<SessionSummary>, day: LocalDate, zone: ZoneId): List<SessionSummary> =
        sessions.filter { dayOf(it.startedAt, zone) == day }

    /** Intervalo navegável: do mês do treino mais antigo até o mês atual (nunca meses futuros). */
    fun monthRange(sessions: List<SessionSummary>, today: LocalDate, zone: ZoneId): ClosedRange<YearMonth> {
        val current = YearMonth.from(today)
        val first = sessions.minOfOrNull { YearMonth.from(dayOf(it.startedAt, zone)) }?.coerceAtMost(current) ?: current
        return first..current
    }
}
