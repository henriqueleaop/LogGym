package com.loggym.domain.logic

import com.loggym.domain.model.SessionSummary

/** S16: resumo mostrado na Home logo após finalizar, com comparação de volume com o último treino da mesma divisão. */
data class FinishedSummary(
    val session: SessionSummary,
    /** Variação percentual de volume (arredondada) vs. o último treino não parcial da mesma divisão; nulo sem base. */
    val volumeDeltaPercent: Int?,
    /** UX-FB-35: recordes deste treino, um por exercício. Vazio em treino parcial. */
    val records: List<ExerciseRecord> = emptyList(),
)

object FinishedSummaries {
    fun of(history: List<SessionSummary>, sessionId: Long,
        performed: List<com.loggym.domain.model.PerformedExercise> = emptyList()): FinishedSummary? {
        val session = history.firstOrNull { it.id == sessionId } ?: return null
        val previous = history
            .filter { it.id != session.id && !it.isPartial && it.workoutName.trim().equals(session.workoutName.trim(), ignoreCase = true) }
            .filter { it.startedAt.isBefore(session.startedAt) }
            .maxByOrNull { it.startedAt }
        val now = session.volumeKg
        val before = previous?.volumeKg
        val delta = if (!session.isPartial && now != null && before != null && before > 0.0)
            Math.round((now - before) / before * 100).toInt() else null
        return FinishedSummary(session, delta, ExerciseRecords.ofSession(performed, sessionId))
    }
}
