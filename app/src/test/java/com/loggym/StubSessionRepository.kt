package com.loggym

import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.SessionRepository
import kotlinx.coroutines.flow.flowOf

/** Falha em operações não previstas: testes de consulta nunca devem produzir escritas. */
open class StubSessionRepository : SessionRepository {
    override fun observeDraft() = flowOf<Session?>(null)
    override fun observeSession(sessionId: Long) = flowOf<Session?>(null)
    override fun observeHistory() = flowOf(emptyList<SessionSummary>())
    override suspend fun getExerciseHistoryPage(exerciseId: Long, trackingType: TrackingType, cursor: ExerciseHistoryCursor?): ExerciseHistoryPage = error("Consulta não configurada")
    override suspend fun getExerciseNotesPage(exerciseId: Long, cursor: ExerciseNotesCursor?): ExerciseNotesPage = ExerciseNotesPage(emptyList(), null)
    /** Leitura neutra: painéis que não configuram estatísticas recebem um resumo vazio. */
    override suspend fun getExerciseHistoryStats(exerciseId: Long, trackingType: TrackingType) = ExerciseHistoryStats(0, null)
    override suspend fun startSession(workoutId: Long): StartSessionResult = error("Escrita inesperada")
    override suspend fun updateSetValues(setId: Long, values: SetValues): Unit = error("Escrita inesperada")
    override suspend fun saveSetAndSetCompleted(setId: Long, values: SetValues, completed: Boolean): Unit = error("Escrita inesperada")
    override suspend fun addSet(sessionExerciseId: Long): Unit = error("Escrita inesperada")
    override suspend fun removeSet(setId: Long): Boolean = error("Escrita inesperada")
    override suspend fun clearExerciseSets(sessionExerciseId: Long): Boolean = error("Escrita inesperada")
    override suspend fun setExerciseNote(sessionExerciseId: Long, note: String?): Boolean = error("Escrita inesperada")
    override suspend fun reorderExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>): Boolean = error("Escrita inesperada")
    override suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long, target: ExerciseTarget): Long? = error("Escrita inesperada")
    override suspend fun updateExerciseTargetInDraft(sessionId: Long, exerciseId: Long, target: ExerciseTarget): Boolean = error("Escrita inesperada")
    override suspend fun removeExerciseFromDraft(sessionId: Long, exerciseId: Long): Boolean = error("Escrita inesperada")
    override suspend fun removeSessionExercise(sessionId: Long, sessionExerciseId: Long): Boolean = error("Escrita inesperada")
    override suspend fun reorderDraftExercisesByExerciseIds(sessionId: Long, orderedExerciseIds: List<Long>): Boolean = error("Escrita inesperada")
    override suspend fun renameDraftWorkout(sessionId: Long, workoutName: String): Boolean = error("Escrita inesperada")
    override suspend fun skipRest(sessionId: Long): Unit = error("Escrita inesperada")
    override suspend fun finishSession(sessionId: Long, partial: Boolean, durationSeconds: Long?): FinishSessionResult = error("Escrita inesperada")
    override suspend fun deleteCompletedSession(sessionId: Long): Boolean = error("Escrita inesperada")
    override suspend fun setSessionPartial(sessionId: Long, partial: Boolean): Boolean = error("Escrita inesperada")
    override suspend fun updateCompletedSessionTimes(sessionId: Long, startedAt: java.time.Instant, finishedAt: java.time.Instant): Boolean = error("Escrita inesperada")
    override suspend fun updateCompletedSet(setId: Long, values: com.loggym.domain.logic.SetValues): Boolean = error("Escrita inesperada")
    override suspend fun addCompletedSet(sessionExerciseId: Long): Long? = error("Escrita inesperada")
    override suspend fun removeCompletedSet(setId: Long): Boolean = error("Escrita inesperada")
    override suspend fun discardSession(sessionId: Long): Boolean = error("Escrita inesperada")
}
