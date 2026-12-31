package com.loggym.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.loggym.data.local.entity.CustomExerciseBaseEntity
import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.LastSet
import com.loggym.domain.model.LoadMode
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    /** UX-FB-48: séries feitas no último treino concluído de cada variação e em quantos treinos ela já entrou. */
    @Query("""
        WITH trained AS (
            SELECT se.exercise_id AS exerciseId, MAX(s.started_at) AS startedAt, COUNT(DISTINCT s.id) AS workouts FROM sessions s
            INNER JOIN session_exercises se ON se.session_id = s.id
            WHERE s.status = 'COMPLETED' AND se.exercise_id IS NOT NULL
                AND EXISTS (SELECT 1 FROM session_sets ss WHERE ss.session_exercise_id = se.id AND ss.is_completed = 1)
            GROUP BY se.exercise_id
        )
        SELECT t.exerciseId, t.startedAt, t.workouts, ss.weight_kg AS weightKg, ss.reps, ss.duration_seconds AS durationSeconds,
            ss.weight_kg_right AS weightKgRight, ss.reps_right AS repsRight, ss.duration_seconds_right AS durationSecondsRight
        FROM trained t
        INNER JOIN sessions s ON s.started_at = t.startedAt AND s.status = 'COMPLETED'
        INNER JOIN session_exercises se ON se.session_id = s.id AND se.exercise_id = t.exerciseId
        INNER JOIN session_sets ss ON ss.session_exercise_id = se.id AND ss.is_completed = 1
    """)
    fun observeTraining(): Flow<List<TrainedSetRow>>

    @Query("SELECT * FROM exercises ORDER BY id")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY id")
    suspend fun getAll(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :exerciseId")
    suspend fun getById(exerciseId: Long): ExerciseEntity?

    @Query("SELECT * FROM exercises WHERE native_key IN (:keys)")
    suspend fun getByNativeKeys(keys: List<String>): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE base_key = :baseKey ORDER BY id")
    suspend fun getByBase(baseKey: String): List<ExerciseEntity>

    @Query("SELECT * FROM custom_exercise_bases ORDER BY id")
    fun observeCustomBases(): Flow<List<CustomExerciseBaseEntity>>

    @Query("SELECT * FROM custom_exercise_bases")
    suspend fun getCustomBases(): List<CustomExerciseBaseEntity>

    @Query("SELECT * FROM custom_exercise_bases WHERE `key` = :key")
    suspend fun getCustomBase(key: String): CustomExerciseBaseEntity?

    @Insert
    suspend fun insertBase(base: CustomExerciseBaseEntity): Long

    @Query("UPDATE custom_exercise_bases SET name = :name WHERE `key` = :key")
    suspend fun renameBase(key: String, name: String): Int

    /** Um pai criado pelo usuário existe enquanto tiver alguma variação. */
    @Query("DELETE FROM custom_exercise_bases WHERE `key` NOT IN (SELECT base_key FROM exercises)")
    suspend fun deleteEmptyBaseRows()

    @Query("DELETE FROM exercise_base_notes WHERE base_key LIKE 'base:%' AND base_key NOT IN (SELECT `key` FROM custom_exercise_bases)")
    suspend fun deleteOrphanBaseNotes()

    /** O pai vazio leva a observação dele junto. */
    @androidx.room.Transaction
    suspend fun deleteEmptyBases() { deleteEmptyBaseRows(); deleteOrphanBaseNotes() }

    @Query("SELECT * FROM exercise_base_notes")
    fun observeBaseNotes(): Flow<List<com.loggym.data.local.entity.ExerciseBaseNoteEntity>>

    @Query("SELECT note FROM exercise_base_notes WHERE base_key = :baseKey")
    suspend fun getBaseNote(baseKey: String): String?

    @Insert
    suspend fun insertBaseNote(note: com.loggym.data.local.entity.ExerciseBaseNoteEntity): Long

    @Query("UPDATE exercise_base_notes SET note = :note WHERE base_key = :baseKey AND note <> :note")
    suspend fun updateBaseNote(baseKey: String, note: String): Int

    @Query("DELETE FROM exercise_base_notes WHERE base_key = :baseKey")
    suspend fun deleteBaseNote(baseKey: String)

    /** Sem alterar quando já está assim. */
    @Query("UPDATE exercises SET in_library = :inLibrary WHERE id = :exerciseId AND in_library <> :inLibrary")
    suspend fun setInLibrary(exerciseId: Long, inLibrary: Boolean)

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @androidx.room.Update
    suspend fun update(exercise: ExerciseEntity): Int

    /**
     * O treino em andamento acompanha o cadastro. Os concluídos só mudam com [includeCompleted], que a pessoa escolhe ao corrigir o
     * exercício (UX-FB-60): o volume deles é refeito com o equipamento, a execução e o jeito de anotar a carga informados agora.
     */
    @Query("""
        UPDATE session_exercises SET is_unilateral = :isUnilateral, is_alternating = :isAlternating, equipment = :equipment, load_mode = :loadMode
        WHERE exercise_id = :exerciseId AND (:includeCompleted OR session_id IN (SELECT id FROM sessions WHERE status = 'DRAFT'))
    """)
    suspend fun setSessionsVariation(exerciseId: Long, isUnilateral: Boolean, isAlternating: Boolean, equipment: Equipment?, loadMode: LoadMode?, includeCompleted: Boolean)

    /** Treinos concluídos em que a variação entrou. */
    @Query("SELECT COUNT(DISTINCT s.id) FROM sessions s INNER JOIN session_exercises se ON se.session_id = s.id WHERE s.status = 'COMPLETED' AND se.exercise_id = :exerciseId")
    suspend fun countCompletedSessions(exerciseId: Long): Int

    @Query("UPDATE exercises SET prefill_override = :override WHERE id = :exerciseId")
    suspend fun updatePrefillOverride(exerciseId: Long, override: Boolean?): Int

    /** RF-133: a observação é do usuário, então vale também para nativos. */
    @Query("UPDATE exercises SET user_note = :note WHERE id = :exerciseId")
    suspend fun updateUserNote(exerciseId: Long, note: String?): Int

    /**
     * UX-FB-23: antes de excluir o exercício, os treinos guardam a classificação que valia para eles. Sem isso, o
     * histórico voltaria aos grupos e fatores do dia de cada treino.
     */
    @Query("""
        UPDATE session_exercises SET (muscle_groups, primary_group) = (SELECT e.muscle_groups, e.primary_group FROM exercises e WHERE e.id = :exerciseId)
        WHERE exercise_id = :exerciseId AND EXISTS (SELECT 1 FROM exercises e WHERE e.id = :exerciseId AND e.is_custom = 1)
    """)
    suspend fun freezeSessionsMuscles(exerciseId: Long)

    /** O mesmo para o que estava previsto nos treinos. */
    @Query("""
        UPDATE session_planned_exercises SET (muscle_groups, primary_group) = (SELECT e.muscle_groups, e.primary_group FROM exercises e WHERE e.id = :exerciseId)
        WHERE exercise_id = :exerciseId AND EXISTS (SELECT 1 FROM exercises e WHERE e.id = :exerciseId AND e.is_custom = 1)
    """)
    suspend fun freezePlannedMuscles(exerciseId: Long)

    /** O mesmo para as versões do plano. */
    @Query("""
        UPDATE plan_version_exercises SET (muscle_groups, primary_group) = (SELECT e.muscle_groups, e.primary_group FROM exercises e WHERE e.id = :exerciseId)
        WHERE exercise_id = :exerciseId AND EXISTS (SELECT 1 FROM exercises e WHERE e.id = :exerciseId AND e.is_custom = 1)
    """)
    suspend fun freezePlanVersionsMuscles(exerciseId: Long)

    /** O filtro `is_custom = 1` impede a exclusão de nativos (RF-19). */
    @Query("DELETE FROM exercises WHERE id = :exerciseId AND is_custom = 1")
    suspend fun deleteCustom(exerciseId: Long): Int

    @Query("SELECT COUNT(*) FROM workout_exercises WHERE exercise_id = :exerciseId")
    suspend fun countPlanUsages(exerciseId: Long): Int
}

/** Uma série feita no último treino da variação. */
data class TrainedSetRow(val exerciseId: Long, val startedAt: java.time.Instant, val workouts: Int, val weightKg: Double?, val reps: Int?, val durationSeconds: Int?,
    val weightKgRight: Double?, val repsRight: Int?, val durationSecondsRight: Int?) {
    /** Um valor por lado, quando a série foi dividida. */
    fun marks(): List<LastSet> = listOf(LastSet(weightKg, reps, durationSeconds), LastSet(weightKgRight, repsRight, durationSecondsRight)).filter { it != LastSet() }
}
