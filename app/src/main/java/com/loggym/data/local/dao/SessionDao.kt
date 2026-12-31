package com.loggym.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.loggym.data.local.entity.SessionEntity
import com.loggym.data.local.entity.SessionExerciseEntity
import com.loggym.data.local.entity.SessionPlannedExerciseEntity
import com.loggym.data.local.entity.SessionSetEntity
import com.loggym.data.local.relation.SessionWithExercises
import com.loggym.domain.model.MuscleGroupId
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Volume de uma série de carga/repetições, com a mesma regra de [com.loggym.domain.logic.SetVolume]; nulo se não contribui.
 * Quem usa deve restringir a séries concluídas.
 */
private const val SET_VOLUME_SQL = """CASE
    WHEN se.tracking_type <> 'WEIGHT_REPS' OR se.load_mode IN ('assistance', 'not_kg') THEN NULL
    WHEN ss.sides_split = 1 THEN ss.weight_kg * ss.reps + ss.weight_kg_right * ss.reps_right
    WHEN se.load_mode = 'per_side' OR se.is_unilateral = 1 THEN ss.weight_kg * ss.reps * 2
    WHEN se.equipment IN ('dumbbells', 'cables', 'machine_independent', 'machine_stack_independent', 'machine_plates_independent')
        THEN ss.weight_kg * ss.reps * (CASE WHEN se.load_mode = 'total' THEN 1 ELSE 2 END)
    WHEN se.is_alternating = 1 THEN ss.weight_kg * ss.reps * 2
    ELSE ss.weight_kg * ss.reps END"""

private const val PERFORMED_SETS_SQL = """SELECT ss.*, s.id AS sessionId, s.started_at AS startedAt, s.is_partial AS isPartial,
    se.exercise_id AS exerciseId, se.exercise_name AS exerciseName, se.muscle_groups AS muscleGroups, se.primary_group AS primaryGroup,
    e.muscle_groups AS currentGroups, e.primary_group AS currentPrimary, se.tracking_type AS trackingType,
    se.load_mode AS loadMode, se.target_sets AS targetSets, se.rep_max AS repMax, se.planned_id AS plannedId, s.source_plan_id AS planId, s.plan_name AS planName,
    s.source_workout_id AS workoutId, s.workout_name AS workoutName, s.workout_color AS workoutColor
    FROM session_sets ss INNER JOIN session_exercises se ON se.id = ss.session_exercise_id
    INNER JOIN sessions s ON s.id = se.session_id LEFT JOIN exercises e ON e.id = se.exercise_id
    WHERE s.status = 'COMPLETED' AND ss.is_completed = 1"""

/**
 * As alterações de séries só atingem rascunhos: o histórico concluído é somente leitura (RF-128).
 */
data class LastCompletedWorkoutRow(val workoutId: Long, val startedAt: Instant)

@Dao
interface SessionDao {
    @Query("""
        SELECT DISTINCT s.* FROM sessions s
        INNER JOIN session_exercises se ON se.session_id=s.id
        WHERE s.status='COMPLETED' AND se.exercise_id=:exerciseId AND se.tracking_type=:trackingType
        AND (:beforeStartedAt IS NULL OR s.started_at<:beforeStartedAt OR (s.started_at=:beforeStartedAt AND s.id<:beforeId))
        ORDER BY s.started_at DESC, s.id DESC LIMIT 26
    """)
    suspend fun getExerciseHistorySessions(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType,
        beforeStartedAt: Instant?, beforeId: Long?): List<SessionEntity>

    /** UX-FB-24: anotações não vazias da identidade em treinos concluídos, depois do cursor. */
    @Query("""
        SELECT se.id AS sessionExerciseId, s.id AS sessionId, s.started_at AS startedAt, s.workout_name AS workoutName,
            se.note AS note FROM session_exercises se
        INNER JOIN sessions s ON s.id=se.session_id
        WHERE s.status='COMPLETED' AND se.exercise_id=:exerciseId AND se.note IS NOT NULL AND TRIM(se.note)<>''
        AND (:beforeStartedAt IS NULL OR s.started_at<:beforeStartedAt
            OR (s.started_at=:beforeStartedAt AND (s.id<:beforeSessionId
                OR (s.id=:beforeSessionId AND se.id<:beforeSessionExerciseId))))
        ORDER BY s.started_at DESC, s.id DESC, se.id DESC LIMIT :limit
    """)
    suspend fun getExerciseNotes(exerciseId: Long, beforeStartedAt: Instant?, beforeSessionId: Long?,
        beforeSessionExerciseId: Long?, limit: Int): List<com.loggym.domain.model.ExerciseNote>

    /** RF-170: sessões finalizadas com ao menos uma série concluída da identidade/tipo. */
    @Query("""
        SELECT COUNT(DISTINCT s.id) AS sessionCount, MAX(s.started_at) AS lastStartedAt FROM sessions s
        INNER JOIN session_exercises se ON se.session_id=s.id
        INNER JOIN session_sets ss ON ss.session_exercise_id=se.id
        WHERE s.status='COMPLETED' AND se.exercise_id=:exerciseId AND se.tracking_type=:trackingType AND ss.is_completed=1
    """)
    suspend fun getExerciseHistoryStats(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType): ExerciseHistoryStatsRow

    @Transaction
    @Query("""
        SELECT * FROM session_exercises WHERE session_id IN (:sessionIds)
        AND exercise_id=:exerciseId AND tracking_type=:trackingType ORDER BY position, id
    """)
    suspend fun getExerciseHistoryOccurrences(sessionIds: List<Long>, exerciseId: Long,
        trackingType: com.loggym.domain.model.TrackingType): List<com.loggym.data.local.relation.SessionExerciseWithSets>

    @Transaction
    @Query("SELECT * FROM sessions WHERE status = 'DRAFT' LIMIT 1")
    fun observeDraft(): Flow<SessionWithExercises?>

    @Query("SELECT id FROM sessions WHERE status = 'DRAFT' LIMIT 1")
    suspend fun getDraftId(): Long?

    @Query("SELECT * FROM sessions WHERE status = 'COMPLETED' ORDER BY started_at DESC")
    fun observeCompletedSessions(): Flow<List<SessionEntity>>

    /**
     * S15: linha do histórico com agregados. O volume soma apenas séries concluídas de carga/repetições
     * com ambos os valores preenchidos; SUM sem contribuições resulta em NULL (distinto de 0).
     */
    @Query("""
        SELECT s.id AS id, s.plan_name AS planName, s.workout_name AS workoutName, s.started_at AS startedAt,
            s.finished_at AS finishedAt, s.is_partial AS isPartial, s.workout_color AS workoutColor,
            (SELECT w.position FROM workouts w WHERE w.id = s.source_workout_id) AS workoutPosition,
            (SELECT COUNT(*) FROM session_exercises se WHERE se.session_id = s.id) AS exerciseCount,
            (SELECT COUNT(*) FROM session_sets ss INNER JOIN session_exercises se ON se.id = ss.session_exercise_id
                WHERE se.session_id = s.id AND ss.is_completed = 1) AS completedSets,
            (SELECT SUM($SET_VOLUME_SQL)
                FROM session_sets ss INNER JOIN session_exercises se ON se.id = ss.session_exercise_id
                WHERE se.session_id = s.id AND ss.is_completed = 1) AS volumeKg
        FROM sessions s WHERE s.status = 'COMPLETED' ORDER BY s.started_at DESC, s.id DESC
    """)
    fun observeHistoryRows(): Flow<List<SessionHistoryRow>>

    /** UX-FB-41: último treino completo de cada divisão. */
    @Query("""
        SELECT source_workout_id AS workoutId, MAX(started_at) AS startedAt FROM sessions
        WHERE status = 'COMPLETED' AND is_partial = 0 AND source_workout_id IS NOT NULL GROUP BY source_workout_id
    """)
    fun observeLastCompletedWorkouts(): Flow<List<LastCompletedWorkoutRow>>

    /** UX-FB-09: totais por ocorrência de exercício nos treinos concluídos; o exercício pode já ter sido excluído. */
    @Query("""
        SELECT se.session_id AS sessionId, se.exercise_id AS exerciseId, se.exercise_name AS exerciseName,
            se.muscle_groups AS muscleGroups, se.primary_group AS primaryGroup, e.muscle_groups AS currentGroups, e.primary_group AS currentPrimary,
            COALESCE(SUM(ss.is_completed), 0) AS completedSets,
            SUM(CASE WHEN ss.is_completed = 1 THEN $SET_VOLUME_SQL END) AS volumeKg
        FROM session_exercises se INNER JOIN sessions s ON s.id = se.session_id
        LEFT JOIN session_sets ss ON ss.session_exercise_id = se.id
        LEFT JOIN exercises e ON e.id = se.exercise_id
        WHERE s.status = 'COMPLETED' GROUP BY se.id ORDER BY s.started_at DESC, se.position
    """)
    fun observeHistoryExerciseRows(): Flow<List<HistoryExerciseRow>>

    /**
     * UX-FB-35: séries concluídas dos treinos concluídos, uma por linha, com o exercício a que pertencem. Uma consulta só,
     * para que exercício e séries nunca venham de momentos diferentes.
     */
    @Query("$PERFORMED_SETS_SQL ORDER BY s.started_at DESC, s.id DESC, se.position, se.id, ss.position, ss.id")
    fun observePerformedSets(): Flow<List<PerformedSetRow>>

    @Query("$PERFORMED_SETS_SQL AND se.exercise_id = :exerciseId AND se.tracking_type = :trackingType ORDER BY s.started_at DESC, s.id DESC, se.position, se.id, ss.position, ss.id")
    suspend fun getPerformedSets(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType): List<PerformedSetRow>

    /** UX-FB-35: o previsto em cada treino concluído, com a classificação atual do exercício. */
    @Query("""
        SELECT p.*, e.muscle_groups AS currentGroups, e.primary_group AS currentPrimary
        FROM session_planned_exercises p INNER JOIN sessions s ON s.id = p.session_id
        LEFT JOIN exercises e ON e.id = p.exercise_id
        WHERE s.status = 'COMPLETED' ORDER BY s.started_at DESC, p.position, p.id
    """)
    fun observePlannedRows(): Flow<List<PlannedExerciseRow>>

    /** UX-FB-08: um ponto por treino completo. Em série dividida por lado vale o maior dos dois; na ajuda da máquina, o menor (UX-FB-73). */
    @Query("""
        SELECT s.id AS sessionId, s.started_at AS startedAt,
            CASE WHEN MAX(se.load_mode) = 'assistance' THEN
                MIN(CASE WHEN se.load_mode IS NOT 'assistance' THEN NULL WHEN ss.sides_split = 1 THEN MIN(COALESCE(ss.weight_kg, ss.weight_kg_right), COALESCE(ss.weight_kg_right, ss.weight_kg))
                    ELSE ss.weight_kg END)
            ELSE MAX(CASE WHEN se.load_mode IN ('assistance', 'not_kg') THEN NULL WHEN ss.sides_split = 1 THEN MAX(COALESCE(ss.weight_kg, ss.weight_kg_right), COALESCE(ss.weight_kg_right, ss.weight_kg))
                ELSE ss.weight_kg END) END AS maxWeightKg,
            SUM($SET_VOLUME_SQL) AS volumeKg,
            MAX(CASE WHEN ss.sides_split = 1 THEN MAX(COALESCE(ss.duration_seconds, ss.duration_seconds_right), COALESCE(ss.duration_seconds_right, ss.duration_seconds))
                ELSE ss.duration_seconds END) AS maxDurationSeconds, MAX(se.load_mode) AS loadMode
        FROM sessions s INNER JOIN session_exercises se ON se.session_id = s.id
        INNER JOIN session_sets ss ON ss.session_exercise_id = se.id
        WHERE s.status = 'COMPLETED' AND s.is_partial = 0 AND ss.is_completed = 1
            AND se.exercise_id = :exerciseId AND se.tracking_type = :trackingType
        GROUP BY s.id ORDER BY s.started_at, s.id
    """)
    suspend fun getExerciseProgress(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType): List<ExerciseProgressRow>

    /** S15: exclusão restrita a sessões concluídas; exercícios e séries saem por CASCADE. */
    @Query("DELETE FROM sessions WHERE id = :sessionId AND status = 'COMPLETED'")
    suspend fun deleteCompleted(sessionId: Long): Int

    @Query("DELETE FROM sessions WHERE status = 'COMPLETED'")
    suspend fun deleteAllCompleted(): Int

    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :sessionId AND status = 'COMPLETED'")
    suspend fun getCompletedWithExercises(sessionId: Long): SessionWithExercises?

    @Query("""
        UPDATE session_exercises SET position = :position
        WHERE id = :sessionExerciseId AND session_id IN (SELECT id FROM sessions WHERE status = 'COMPLETED')
    """)
    suspend fun updateCompletedExercisePosition(sessionExerciseId: Long, position: Int): Int

    /** Corrige a identidade do exercício em um treino concluído; meta, anotação e séries ficam. */
    @Query("""
        UPDATE session_exercises SET exercise_id = :exerciseId, exercise_name = :name, muscle_groups = :muscleGroups, primary_group = :primaryGroup,
            is_unilateral = :unilateral, is_alternating = :alternating, equipment = :equipment, load_mode = :loadMode
        WHERE id = :sessionExerciseId AND session_id IN (SELECT id FROM sessions WHERE status = 'COMPLETED')
    """)
    suspend fun updateCompletedExerciseIdentity(sessionExerciseId: Long, exerciseId: Long, name: String,
        muscleGroups: Map<MuscleGroupId, Int>, primaryGroup: MuscleGroupId?, unilateral: Boolean, alternating: Boolean,
        equipment: com.loggym.domain.model.Equipment?, loadMode: com.loggym.domain.model.LoadMode?): Int

    /** S15: correção de horários de um treino concluído. */
    @Query("UPDATE sessions SET started_at = :startedAt, finished_at = :finishedAt WHERE id = :sessionId AND status = 'COMPLETED'")
    suspend fun updateCompletedTimes(sessionId: Long, startedAt: Instant, finishedAt: Instant): Int

    @Query("""
        SELECT COUNT(*) FROM session_exercises se INNER JOIN sessions s ON s.id = se.session_id
        WHERE se.id = :sessionExerciseId AND s.status = 'COMPLETED'
    """)
    suspend fun countCompletedExercise(sessionExerciseId: Long): Int

    /** S15: edição de valores de série em treino concluído; a série continua concluída. */
    @Query("""
        UPDATE session_sets SET weight_kg = :weightKg, reps = :reps, duration_seconds = :durationSeconds,
            sides_split = :sidesSplit, weight_kg_right = :weightKgRight, reps_right = :repsRight, duration_seconds_right = :durationSecondsRight
        WHERE id = :setId AND session_exercise_id IN (
            SELECT se.id FROM session_exercises se INNER JOIN sessions s ON s.id = se.session_id WHERE s.status = 'COMPLETED'
        )
    """)
    suspend fun updateCompletedSetValues(setId: Long, weightKg: Double?, reps: Int?, durationSeconds: Int?, sidesSplit: Boolean,
        weightKgRight: Double?, repsRight: Int?, durationSecondsRight: Int?): Int

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM session_sets WHERE session_exercise_id = :sessionExerciseId")
    suspend fun nextSetPosition(sessionExerciseId: Long): Int

    @Query("SELECT COUNT(*) FROM session_sets WHERE session_exercise_id = :sessionExerciseId")
    suspend fun countSets(sessionExerciseId: Long): Int

    @Query("DELETE FROM session_sets WHERE id = :setId")
    suspend fun deleteSet(setId: Long): Int

    @Query("DELETE FROM session_exercises WHERE id = :sessionExerciseId")
    suspend fun deleteSessionExercise(sessionExerciseId: Long): Int

    /** S15: apenas o metadado muda; as séries do histórico permanecem imutáveis. */
    @Query("UPDATE sessions SET is_partial = :partial WHERE id = :sessionId AND status = 'COMPLETED'")
    suspend fun updatePartial(sessionId: Long, partial: Boolean): Int

    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :sessionId")
    fun observeSession(sessionId: Long): Flow<SessionWithExercises?>

    @Query("SELECT COUNT(*) FROM sessions WHERE id = :sessionId AND status = 'DRAFT'")
    suspend fun countDraft(sessionId: Long): Int

    @Query("SELECT workout_name FROM sessions WHERE id = :sessionId")
    suspend fun getWorkoutName(sessionId: Long): String?

    @Query(
        """
        SELECT COUNT(*) FROM session_exercises se
        INNER JOIN sessions s ON s.id = se.session_id
        WHERE se.id = :sessionExerciseId AND s.status = 'DRAFT'
        """,
    )
    suspend fun countDraftExercise(sessionExerciseId: Long): Int

    @Query("UPDATE session_exercises SET note = :note WHERE id = :sessionExerciseId")
    suspend fun setExerciseNote(sessionExerciseId: Long, note: String?): Int

    @Query("""
        UPDATE session_sets SET weight_kg = NULL, reps = NULL, duration_seconds = NULL, is_completed = 0,
            sides_split = 0, weight_kg_right = NULL, reps_right = NULL, duration_seconds_right = NULL, confirmed_side = NULL, completed_at = NULL
        WHERE session_exercise_id = :sessionExerciseId AND session_exercise_id IN (
            SELECT se.id FROM session_exercises se INNER JOIN sessions s ON s.id = se.session_id
            WHERE s.status = 'DRAFT'
        )
    """)
    suspend fun clearExerciseSets(sessionExerciseId: Long)

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM session_exercises WHERE session_id = :sessionId")
    suspend fun nextSessionExercisePosition(sessionId: Long): Int

    @Transaction
    @Query("SELECT * FROM session_exercises WHERE session_id = :sessionId ORDER BY position ASC, id ASC")
    suspend fun getSessionExercisesWithSets(sessionId: Long): List<com.loggym.data.local.relation.SessionExerciseWithSets>

    @Query("SELECT id FROM session_exercises WHERE session_id = :sessionId ORDER BY position ASC, id ASC")
    suspend fun getSessionExerciseIds(sessionId: Long): List<Long>

    @Query("""
        UPDATE session_exercises SET position = :position
        WHERE id = :sessionExerciseId AND session_id = :sessionId AND session_id IN (
            SELECT id FROM sessions WHERE status = 'DRAFT'
        )
    """)
    suspend fun updateSessionExercisePosition(sessionId: Long, sessionExerciseId: Long, position: Int): Int

    @Query("""
        UPDATE session_exercises
        SET target_sets = :targetSets,
            rep_min = :repMin,
            rep_max = :repMax,
            rest_seconds = :restSeconds,
            target_duration_seconds = :targetDurationSeconds,
            side_rest_seconds = :sideRestSeconds
        WHERE id = :sessionExerciseId AND session_id IN (
            SELECT id FROM sessions WHERE status = 'DRAFT'
        )
    """)
    suspend fun updateSessionExerciseTarget(
        sessionExerciseId: Long,
        targetSets: Int,
        repMin: Int?,
        repMax: Int?,
        restSeconds: Int,
        targetDurationSeconds: Int?,
        sideRestSeconds: Int?,
    ): Int

    @Query("""
        DELETE FROM session_exercises
        WHERE id = :sessionExerciseId AND session_id = :sessionId AND session_id IN (
            SELECT id FROM sessions WHERE status = 'DRAFT'
        )
    """)
    suspend fun deleteSessionExerciseInDraft(sessionId: Long, sessionExerciseId: Long): Int

    @Query("UPDATE sessions SET workout_name = :workoutName WHERE id = :sessionId AND status = 'DRAFT'")
    suspend fun updateDraftWorkoutName(sessionId: Long, workoutName: String): Int

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Insert
    suspend fun insertPlannedExercise(planned: SessionPlannedExerciseEntity): Long

    @Query("SELECT * FROM session_planned_exercises WHERE session_id = :sessionId ORDER BY position, id")
    suspend fun getPlannedExercises(sessionId: Long): List<SessionPlannedExerciseEntity>

    /** Item previsto deste exercício que nenhuma ocorrência do treino representa: retirado e colocado de volta, por exemplo. */
    @Query("""
        SELECT p.id FROM session_planned_exercises p
        WHERE p.session_id = :sessionId AND p.exercise_id = :exerciseId AND p.tracking_type = :trackingType
        AND NOT EXISTS (SELECT 1 FROM session_exercises se WHERE se.session_id = p.session_id AND se.planned_id = p.id)
        ORDER BY p.position, p.id LIMIT 1
    """)
    suspend fun getMissingPlannedId(sessionId: Long, exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType): Long?

    @Insert
    suspend fun insertSessionExercise(exercise: SessionExerciseEntity): Long

    @Insert
    suspend fun insertSet(set: SessionSetEntity): Long

    @Insert
    suspend fun insertSets(sets: List<SessionSetEntity>)

    /**
     * Séries executadas na sessão concluída mais recente que contém o exercício (RF-65 a RF-68).
     * Rascunhos são ignorados pelo filtro de status (RF-66, RF-67).
     */
    @Query(
        """
        SELECT * FROM session_sets
        WHERE session_exercise_id = (
            SELECT se.id FROM session_exercises se
            INNER JOIN sessions s ON s.id = se.session_id
            WHERE se.exercise_id = :exerciseId AND se.tracking_type = :trackingType AND s.status = 'COMPLETED'
            ORDER BY s.finished_at DESC, se.position ASC
            LIMIT 1
        )
        AND is_completed = 1
        ORDER BY position ASC
        """,
    )
    suspend fun getLastCompletedSets(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType): List<SessionSetEntity>

    @Query("SELECT load_mode FROM session_exercises WHERE id = :sessionExerciseId")
    suspend fun getLoadMode(sessionExerciseId: Long): com.loggym.domain.model.LoadMode?

    @Query(
        """
        SELECT se.* FROM session_exercises se
        INNER JOIN session_sets ss ON ss.session_exercise_id = se.id
        WHERE ss.id = :setId
        """,
    )
    suspend fun getExerciseOfSet(setId: Long): SessionExerciseEntity?

    @Query("SELECT * FROM session_exercises WHERE id = :sessionExerciseId")
    suspend fun getSessionExercise(sessionExerciseId: Long): SessionExerciseEntity?

    @Query("SELECT * FROM session_sets WHERE id = :setId")
    suspend fun getSet(setId: Long): SessionSetEntity?

    @Query("SELECT * FROM session_sets WHERE session_exercise_id = :sessionExerciseId ORDER BY position DESC LIMIT 1")
    suspend fun getLastSet(sessionExerciseId: Long): SessionSetEntity?

    @Query(
        """
        UPDATE session_sets SET weight_kg = :weightKg, reps = :reps, duration_seconds = :durationSeconds,
            sides_split = :sidesSplit, weight_kg_right = :weightKgRight, reps_right = :repsRight, duration_seconds_right = :durationSecondsRight
        WHERE id = :setId AND session_exercise_id IN (
            SELECT se.id FROM session_exercises se
            INNER JOIN sessions s ON s.id = se.session_id
            WHERE s.status = 'DRAFT'
        )
        """,
    )
    suspend fun updateSetValues(setId: Long, weightKg: Double?, reps: Int?, durationSeconds: Int?, sidesSplit: Boolean,
        weightKgRight: Double?, repsRight: Int?, durationSecondsRight: Int?): Int

    /** Regravar uma série que já estava concluída não muda a hora em que ela foi concluída. */
    @Query(
        """
        UPDATE session_sets SET is_completed = :completed, confirmed_side = :confirmedSide,
            completed_at = CASE WHEN is_completed = 1 AND :completed = 1 THEN completed_at ELSE :completedAt END
        WHERE id = :setId AND session_exercise_id IN (
            SELECT se.id FROM session_exercises se
            INNER JOIN sessions s ON s.id = se.session_id
            WHERE s.status = 'DRAFT'
        )
        """,
    )
    suspend fun updateSetCompleted(setId: Long, completed: Boolean, completedAt: Instant?, confirmedSide: com.loggym.domain.model.SetSide? = null): Int

    @Query(
        """
        DELETE FROM session_sets
        WHERE id = :setId AND is_completed = 0 AND session_exercise_id IN (
            SELECT se.id FROM session_exercises se
            INNER JOIN sessions s ON s.id = se.session_id
            WHERE s.status = 'DRAFT'
        )
        """,
    )
    suspend fun deleteUncompletedSet(setId: Long): Int

    @Query("UPDATE sessions SET rest_started_at = :startedAt, rest_ends_at = :endsAt, rest_between_sides = :betweenSides, rest_set_id = :setId WHERE id = :sessionId AND status = 'DRAFT'")
    suspend fun updateRest(sessionId: Long, startedAt: Instant?, endsAt: Instant?, betweenSides: Boolean = false, setId: Long? = null)

    /** S16: cronômetro da série de tempo (um por treino); nulos encerram. */
    @Query("""
        UPDATE sessions SET set_timer_set_id = :setId, set_timer_started_at = :startedAt, set_timer_target_seconds = :targetSeconds,
            set_timer_switch_seconds = :switchSeconds, set_timer_side = :side
        WHERE id = :sessionId AND status = 'DRAFT'
    """)
    suspend fun updateSetTimer(sessionId: Long, setId: Long?, startedAt: Instant?, targetSeconds: Int?, switchSeconds: Int? = null,
        side: com.loggym.domain.model.SetSide? = null)

    @Query("SELECT * FROM sessions WHERE id = :sessionId")
    suspend fun getSessionEntity(sessionId: Long): SessionEntity?

    @Query(
        """
        SELECT COUNT(*) FROM session_sets ss
        INNER JOIN session_exercises se ON se.id = ss.session_exercise_id
        WHERE se.session_id = :sessionId AND ss.is_completed = 1
        """,
    )
    suspend fun countCompletedSets(sessionId: Long): Int

    /** S16: séries ainda não concluídas do treino; zero após concluir a última suprime o descanso. */
    @Query(
        """
        SELECT COUNT(*) FROM session_sets ss
        INNER JOIN session_exercises se ON se.id = ss.session_exercise_id
        WHERE se.session_id = :sessionId AND ss.is_completed = 0
        """,
    )
    suspend fun countPendingSets(sessionId: Long): Int

    /** RF-81: séries não marcadas não entram no registro final. */
    @Query(
        """
        DELETE FROM session_sets
        WHERE is_completed = 0
        AND session_exercise_id IN (SELECT id FROM session_exercises WHERE session_id = :sessionId)
        """,
    )
    suspend fun deleteUncompletedSets(sessionId: Long)

    @Query(
        """
        DELETE FROM session_exercises
        WHERE session_id = :sessionId
        AND id NOT IN (SELECT session_exercise_id FROM session_sets)
        """,
    )
    suspend fun deleteExercisesWithoutSets(sessionId: Long)

    @Query(
        """
        UPDATE sessions
        SET status = 'COMPLETED', finished_at = :finishedAt, rest_started_at = NULL, rest_ends_at = NULL, rest_between_sides = 0, rest_set_id = NULL, set_timer_side = NULL,
            set_timer_switch_seconds = NULL, is_partial = :partial, set_timer_set_id = NULL, set_timer_started_at = NULL, set_timer_target_seconds = NULL
        WHERE id = :sessionId AND status = 'DRAFT'
        """,
    )
    suspend fun markCompleted(sessionId: Long, finishedAt: Instant, partial: Boolean = false): Int

    @Query("DELETE FROM sessions WHERE id = :sessionId AND status = 'DRAFT'")
    suspend fun deleteDraft(sessionId: Long): Int
}

data class ExerciseHistoryStatsRow(val sessionCount: Int, val lastStartedAt: Instant?)

data class HistoryExerciseRow(
    val sessionId: Long,
    val exerciseId: Long?,
    val exerciseName: String,
    val muscleGroups: Map<MuscleGroupId, Int>,
    val primaryGroup: MuscleGroupId?,
    /** Nulo quando o exercício não está mais no cadastro. */
    val currentGroups: Map<MuscleGroupId, Int>?,
    val currentPrimary: MuscleGroupId?,
    val completedSets: Int,
    val volumeKg: Double?,
)

data class PerformedSetRow(
    @androidx.room.Embedded val set: SessionSetEntity,
    val sessionId: Long,
    val startedAt: Instant,
    val isPartial: Boolean,
    val exerciseId: Long?,
    val exerciseName: String,
    val muscleGroups: Map<MuscleGroupId, Int>,
    val primaryGroup: MuscleGroupId?,
    /** Nulo quando o exercício não está mais no cadastro. */
    val currentGroups: Map<MuscleGroupId, Int>?,
    val currentPrimary: MuscleGroupId?,
    val trackingType: com.loggym.domain.model.TrackingType,
    val loadMode: com.loggym.domain.model.LoadMode?,
    val targetSets: Int,
    val repMax: Int?,
    val plannedId: Long?,
    val planId: Long?,
    val planName: String,
    val workoutId: Long?,
    val workoutName: String,
    val workoutColor: Int?,
)

data class PlannedExerciseRow(
    @androidx.room.Embedded val planned: SessionPlannedExerciseEntity,
    val currentGroups: Map<MuscleGroupId, Int>?,
    val currentPrimary: MuscleGroupId?,
)

data class ExerciseProgressRow(val loadMode: com.loggym.domain.model.LoadMode?, val sessionId: Long, val startedAt: Instant, val maxWeightKg: Double?, val volumeKg: Double?,
    val maxDurationSeconds: Int?)

data class SessionHistoryRow(
    val id: Long,
    val planName: String,
    val workoutName: String,
    val startedAt: Instant,
    val finishedAt: Instant?,
    val isPartial: Boolean,
    val exerciseCount: Int,
    val completedSets: Int,
    val volumeKg: Double?,
    val workoutColor: Int? = null,
    /** 0.6.1: posição da divisão de origem no plano, para a cor automática (nula se a divisão não existe mais). */
    val workoutPosition: Int? = null,
)
