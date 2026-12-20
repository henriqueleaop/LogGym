package com.loggym.domain.model

import java.time.Instant

data class ExerciseHistoryCursor(val startedAt: Instant, val sessionId: Long)
data class ExerciseHistoryEntry(val session: SessionSummary, val occurrences: List<SessionExercise>)
data class ExerciseHistoryPage(val entries: List<ExerciseHistoryEntry>, val nextCursor: ExerciseHistoryCursor?)

/**
 * UX-FB-24: anotação de um treino concluído. A ordem é (início, treino, ocorrência) decrescente; o cursor
 * fica na última entregue, e um cursor inicial com [sessionExerciseId] 0 exclui o próprio treino [sessionId].
 */
data class ExerciseNotesCursor(val startedAt: Instant, val sessionId: Long, val sessionExerciseId: Long)
data class ExerciseNote(val sessionExerciseId: Long, val sessionId: Long, val startedAt: Instant, val workoutName: String, val note: String)
data class ExerciseNotesPage(val notes: List<ExerciseNote>, val nextCursor: ExerciseNotesCursor?)
