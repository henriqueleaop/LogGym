package com.loggym.domain.model

import java.time.Instant

/**
 * Resumo geral do histórico (RF-169). Derivado apenas de sessões finalizadas; somente leitura.
 * [averageDurationSeconds] é nulo quando nenhuma sessão possui duração válida.
 */
data class HistoryOverview(
    val completedCount: Int,
    val lastSevenDays: Int,
    val lastThirtyDays: Int,
    val averageDurationSeconds: Long?,
    val lastSession: SessionSummary?,
)

/**
 * Resumo do exercício por identidade/tipo (RF-170): sessões finalizadas com ao menos uma
 * série concluída. [lastStartedAt] é nulo quando [sessionCount] é zero.
 */
data class ExerciseHistoryStats(val sessionCount: Int, val lastStartedAt: Instant?)

/** UX-FB-35: tempo de treino em um período, só com treinos completos. */
data class TrainingDurations(val totalSeconds: Long, val workouts: List<WorkoutDuration>)

data class WorkoutDuration(val workoutName: String, val averageSeconds: Long, val count: Int)
