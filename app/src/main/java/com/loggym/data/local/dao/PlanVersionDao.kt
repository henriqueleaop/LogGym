package com.loggym.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.loggym.data.local.entity.PlanVersionEntity
import com.loggym.data.local.entity.PlanVersionExerciseEntity
import com.loggym.domain.model.MuscleGroupId
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** UX-FB-40: versões do plano ativo. Quem decide quando criar, atualizar ou encerrar é o `PlanVersionRecorder`. */
@Dao
interface PlanVersionDao {
    /** Uma linha por exercício, com a classificação atual dele; uma versão sem exercícios vem com o exercício nulo. */
    @Query("""
        SELECT v.id, v.plan_id AS planId, v.plan_name AS planName, v.started_at AS startedAt, v.ended_at AS endedAt, v.is_baseline AS isBaseline,
            x.exercise_id AS exerciseId, x.exercise_name AS exerciseName, x.target_sets AS targetSets,
            COALESCE(e.muscle_groups, x.muscle_groups) AS muscleGroups, CASE WHEN e.id IS NULL THEN x.primary_group ELSE e.primary_group END AS primaryGroup,
            x.muscle_groups AS recordedGroups, x.primary_group AS recordedPrimary
        FROM plan_versions v LEFT JOIN plan_version_exercises x ON x.version_id = v.id LEFT JOIN exercises e ON e.id = x.exercise_id
        ORDER BY v.started_at DESC, v.id DESC, x.id
    """)
    fun observeRows(): Flow<List<PlanVersionRow>>

    @Query("SELECT * FROM plan_versions WHERE ended_at IS NULL ORDER BY id DESC LIMIT 1")
    suspend fun getCurrent(): PlanVersionEntity?

    /** A que foi encerrada para [versionId] começar. */
    @Query("SELECT * FROM plan_versions WHERE id <> :versionId AND ended_at = :startedAt ORDER BY id DESC LIMIT 1")
    suspend fun getPrevious(versionId: Long, startedAt: Instant): PlanVersionEntity?

    @Query("SELECT * FROM plan_version_exercises WHERE version_id = :versionId ORDER BY id")
    suspend fun getExercises(versionId: Long): List<PlanVersionExerciseEntity>

    /** O conteúdo de hoje do plano, na ordem em que aparece nele. */
    @Query("""
        SELECT we.exercise_id AS exerciseId, e.name AS name, e.muscle_groups AS muscleGroups, e.primary_group AS primaryGroup, SUM(we.target_sets) AS targetSets
        FROM workouts w INNER JOIN workout_exercises we ON we.workout_id = w.id INNER JOIN exercises e ON e.id = we.exercise_id
        WHERE w.plan_id = :planId GROUP BY we.exercise_id ORDER BY MIN(w.position * 1000 + we.position), we.exercise_id
    """)
    suspend fun getPlanContent(planId: Long): List<PlanContentRow>

    /** Treinos feitos ou em andamento, de qualquer plano: um período com treino nunca é reescrito. */
    @Query("SELECT EXISTS (SELECT 1 FROM sessions WHERE started_at >= :since)")
    suspend fun hasSessionsSince(since: Instant): Boolean

    @Query("SELECT EXISTS (SELECT 1 FROM sessions)")
    suspend fun hasSessions(): Boolean

    @Insert
    suspend fun insert(version: PlanVersionEntity): Long

    @Insert
    suspend fun insertExercises(exercises: List<PlanVersionExerciseEntity>)

    @Query("UPDATE plan_versions SET ended_at = :endedAt WHERE id = :versionId")
    suspend fun setEnd(versionId: Long, endedAt: Instant?)

    @Query("UPDATE plan_versions SET plan_id = :planId, plan_name = :planName WHERE id = :versionId")
    suspend fun setPlan(versionId: Long, planId: Long, planName: String)

    @Query("UPDATE plan_versions SET plan_name = :name WHERE plan_id = :planId")
    suspend fun renamePlan(planId: Long, name: String)

    @Query("DELETE FROM plan_version_exercises WHERE version_id = :versionId")
    suspend fun deleteExercises(versionId: Long)

    @Query("DELETE FROM plan_versions WHERE id = :versionId")
    suspend fun delete(versionId: Long)
}

data class PlanVersionRow(val id: Long, val planId: Long, val planName: String, val startedAt: Instant, val endedAt: Instant?, val isBaseline: Boolean,
    val exerciseId: Long?, val exerciseName: String?, val targetSets: Int?, val muscleGroups: Map<MuscleGroupId, Int>?, val primaryGroup: MuscleGroupId?,
    val recordedGroups: Map<MuscleGroupId, Int>?, val recordedPrimary: MuscleGroupId?)

data class PlanContentRow(val exerciseId: Long, val name: String, val muscleGroups: Map<MuscleGroupId, Int>, val primaryGroup: MuscleGroupId?,
    val targetSets: Int)
