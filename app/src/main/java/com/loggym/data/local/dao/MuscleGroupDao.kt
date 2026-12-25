package com.loggym.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.loggym.data.local.entity.CustomMuscleGroupEntity
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.SessionStatus
import kotlinx.coroutines.flow.Flow

/** Classificação como está gravada. */
data class MusclesRow(@ColumnInfo(name = "muscle_groups") val groups: Map<MuscleGroupId, Int>,
    @ColumnInfo(name = "primary_group") val primary: MuscleGroupId?) {
    val muscles: MuscleParticipations get() = MuscleParticipations.resolve(groups, primary)
}

data class PlanUsageRow(val exerciseId: Long, val planName: String)

data class SessionUsageRow(val exerciseId: Long?, val name: String, val sessionId: Long, val status: SessionStatus, @Embedded val muscles: MusclesRow)

@Dao
interface MuscleGroupDao {
    @Query("SELECT * FROM custom_muscle_groups ORDER BY id")
    fun observeAll(): Flow<List<CustomMuscleGroupEntity>>

    @Query("SELECT * FROM custom_muscle_groups ORDER BY id")
    suspend fun getAll(): List<CustomMuscleGroupEntity>

    @Insert
    suspend fun insert(group: CustomMuscleGroupEntity): Long

    @Query("UPDATE custom_muscle_groups SET name = :name, parent_key = :parentKey WHERE `key` = :key")
    suspend fun update(key: String, name: String, parentKey: String?): Int

    @Query("UPDATE custom_muscle_groups SET is_archived = :archived WHERE `key` = :key")
    suspend fun setArchived(key: String, archived: Boolean): Int

    /** Cadastro, treino em andamento, histórico, planejado e versões do plano: todos guardam `chave=fator` na mesma coluna. */
    @Query("""
        SELECT EXISTS (SELECT 1 FROM exercises WHERE instr(',' || muscle_groups, ',' || :key || '=') > 0)
            OR EXISTS (SELECT 1 FROM session_exercises WHERE instr(',' || muscle_groups, ',' || :key || '=') > 0)
            OR EXISTS (SELECT 1 FROM session_planned_exercises WHERE instr(',' || muscle_groups, ',' || :key || '=') > 0)
            OR EXISTS (SELECT 1 FROM plan_version_exercises WHERE instr(',' || muscle_groups, ',' || :key || '=') > 0)
    """)
    suspend fun isReferenced(key: String): Boolean

    /** Um nome por plano, mesmo com o exercício em mais de uma divisão. */
    @Query("""
        SELECT DISTINCT we.exercise_id AS exerciseId, p.name AS planName, p.id FROM workout_exercises we
        INNER JOIN workouts w ON w.id = we.workout_id INNER JOIN plans p ON p.id = w.plan_id ORDER BY p.id
    """)
    @androidx.room.RewriteQueriesToDropUnusedColumns
    suspend fun planUsages(): List<PlanUsageRow>

    /** Do treino mais recente ao mais antigo. */
    @Query("""
        SELECT se.exercise_id AS exerciseId, se.exercise_name AS name, s.id AS sessionId, s.status AS status, se.muscle_groups, se.primary_group
        FROM session_exercises se INNER JOIN sessions s ON s.id = se.session_id ORDER BY s.started_at DESC, s.id DESC, se.position
    """)
    suspend fun sessionUsages(): List<SessionUsageRow>

    // Reclassificação ao excluir um grupo: uma escrita por combinação distinta.
    @Query("SELECT DISTINCT muscle_groups, primary_group FROM exercises")
    suspend fun exerciseMuscles(): List<MusclesRow>

    @Query("SELECT DISTINCT muscle_groups, primary_group FROM session_exercises")
    suspend fun sessionMuscles(): List<MusclesRow>

    @Query("SELECT DISTINCT muscle_groups, primary_group FROM session_planned_exercises")
    suspend fun plannedMuscles(): List<MusclesRow>

    @Query("SELECT DISTINCT muscle_groups, primary_group FROM plan_version_exercises")
    suspend fun planVersionMuscles(): List<MusclesRow>

    @Query("UPDATE exercises SET muscle_groups = :groups, primary_group = :primary WHERE muscle_groups = :oldGroups AND primary_group IS :oldPrimary")
    suspend fun setExerciseMuscles(oldGroups: Map<MuscleGroupId, Int>, oldPrimary: MuscleGroupId?, groups: Map<MuscleGroupId, Int>, primary: MuscleGroupId?)

    @Query("UPDATE session_exercises SET muscle_groups = :groups, primary_group = :primary WHERE muscle_groups = :oldGroups AND primary_group IS :oldPrimary")
    suspend fun setSessionMuscles(oldGroups: Map<MuscleGroupId, Int>, oldPrimary: MuscleGroupId?, groups: Map<MuscleGroupId, Int>, primary: MuscleGroupId?)

    @Query("UPDATE session_planned_exercises SET muscle_groups = :groups, primary_group = :primary WHERE muscle_groups = :oldGroups AND primary_group IS :oldPrimary")
    suspend fun setPlannedMuscles(oldGroups: Map<MuscleGroupId, Int>, oldPrimary: MuscleGroupId?, groups: Map<MuscleGroupId, Int>, primary: MuscleGroupId?)

    @Query("UPDATE plan_version_exercises SET muscle_groups = :groups, primary_group = :primary WHERE muscle_groups = :oldGroups AND primary_group IS :oldPrimary")
    suspend fun setPlanVersionMuscles(oldGroups: Map<MuscleGroupId, Int>, oldPrimary: MuscleGroupId?, groups: Map<MuscleGroupId, Int>, primary: MuscleGroupId?)

    @Query("SELECT EXISTS (SELECT 1 FROM custom_muscle_groups WHERE parent_key = :key)")
    suspend fun hasSubgroups(key: String): Boolean

    @Query("DELETE FROM custom_muscle_groups WHERE `key` = :key")
    suspend fun delete(key: String): Int
}
