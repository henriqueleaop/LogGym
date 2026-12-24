package com.loggym.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.loggym.data.local.entity.CustomMuscleGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MuscleGroupDao {
    @Query("SELECT * FROM custom_muscle_groups ORDER BY id")
    fun observeAll(): Flow<List<CustomMuscleGroupEntity>>

    @Query("SELECT * FROM custom_muscle_groups ORDER BY id")
    suspend fun getAll(): List<CustomMuscleGroupEntity>

    @Insert
    suspend fun insert(group: CustomMuscleGroupEntity): Long

    @Query("UPDATE custom_muscle_groups SET name = :name WHERE `key` = :key")
    suspend fun rename(key: String, name: String): Int

    @Query("UPDATE custom_muscle_groups SET is_archived = :archived WHERE `key` = :key")
    suspend fun setArchived(key: String, archived: Boolean): Int

    /** Cadastro, treino em andamento, histórico e planejado: todos guardam `chave=fator` na mesma coluna. */
    @Query("""
        SELECT EXISTS (SELECT 1 FROM exercises WHERE instr(',' || muscle_groups, ',' || :key || '=') > 0)
            OR EXISTS (SELECT 1 FROM session_exercises WHERE instr(',' || muscle_groups, ',' || :key || '=') > 0)
            OR EXISTS (SELECT 1 FROM session_planned_exercises WHERE instr(',' || muscle_groups, ',' || :key || '=') > 0)
    """)
    suspend fun isReferenced(key: String): Boolean

    @Query("DELETE FROM custom_muscle_groups WHERE `key` = :key")
    suspend fun delete(key: String): Int
}
