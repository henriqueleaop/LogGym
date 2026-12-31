package com.loggym.domain.logic

import com.loggym.domain.model.HistoryOverview
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.TrainingDurations
import com.loggym.domain.model.WorkoutDuration
import java.time.Duration
import java.time.Instant

/** Regras do resumo geral do histórico (RF-169), puras e independentes de relógio do sistema. */
object HistoryStatistics {
    val SEVEN_DAYS: Duration = Duration.ofDays(7)
    val THIRTY_DAYS: Duration = Duration.ofDays(30)

    /**
     * [sessions] deve conter apenas sessões finalizadas. As janelas são móveis: incluem sessões
     * iniciadas no intervalo fechado [now − janela, now]; início futuro (relógio ajustado) não conta.
     * S15: registros parciais contam presença (total, janelas, último treino), mas não entram na duração média.
     */
    fun overview(sessions: List<SessionSummary>, now: Instant): HistoryOverview {
        val durations = sessions.filterNot { it.isPartial }.mapNotNull { session ->
            session.finishedAt?.let { Duration.between(session.startedAt, it) }?.takeUnless { it.isNegative }?.seconds
        }
        return HistoryOverview(
            completedCount = sessions.size,
            lastSevenDays = sessions.count { it.startedAt.isWithin(SEVEN_DAYS, now) },
            lastThirtyDays = sessions.count { it.startedAt.isWithin(THIRTY_DAYS, now) },
            averageDurationSeconds = if (durations.isEmpty()) null else durations.sum() / durations.size,
            lastSession = sessions.maxWithOrNull(compareBy<SessionSummary> { it.startedAt }.thenBy { it.id }),
        )
    }

    private fun Instant.isWithin(window: Duration, now: Instant): Boolean =
        !isBefore(now.minus(window)) && !isAfter(now)

    /**
     * UX-FB-35: tempo de treino nos últimos 30 dias, no total e na média de cada divisão. Parciais não entram, como na
     * duração média. Divisões são reunidas pelo nome, sem diferenciar maiúsculas; vale o nome mais recente.
     */
    fun durations(sessions: List<SessionSummary>, now: Instant): TrainingDurations? {
        val timed = sessions.filter { !it.isPartial && it.startedAt.isWithin(THIRTY_DAYS, now) }.mapNotNull { session ->
            session.finishedAt?.let { Duration.between(session.startedAt, it) }?.takeUnless { it.isNegative }?.let { session to it.seconds }
        }
        if (timed.isEmpty()) return null
        return TrainingDurations(timed.sumOf { it.second }, timed.groupBy { it.first.workoutName.trim().lowercase() }.values.map { rows ->
            WorkoutDuration(rows.maxBy { it.first.startedAt }.first.workoutName.trim(), rows.sumOf { it.second } / rows.size, rows.size)
        }.sortedWith(compareByDescending<WorkoutDuration> { it.count }.thenBy(alphabetical()) { it.workoutName }))
    }
}
