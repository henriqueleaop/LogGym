package com.loggym.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.loggym.data.local.entity.PlanEntity
import com.loggym.data.local.entity.WorkoutEntity
import com.loggym.data.local.entity.WorkoutExerciseEntity
import com.loggym.data.local.relation.PlanWithWorkouts
import com.loggym.data.local.relation.WorkoutWithExercises
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanDao {
    @Query("SELECT * FROM plans ORDER BY is_active DESC, name COLLATE NOCASE")
    fun observePlans(): Flow<List<PlanEntity>>

    @Transaction
    @Query("SELECT * FROM plans WHERE is_active = 1 LIMIT 1")
    fun observeActivePlan(): Flow<PlanWithWorkouts?>

    @Query("SELECT * FROM plans WHERE is_active = 1 LIMIT 1")
    suspend fun getActivePlan(): PlanEntity?

    @Query("SELECT name FROM plans")
    suspend fun getPlanNames(): List<String>

    @Transaction
    @Query("SELECT * FROM plans WHERE id = :planId")
    fun observePlan(planId: Long): Flow<PlanWithWorkouts?>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :workoutId")
    suspend fun getWorkoutWithExercises(workoutId: Long): WorkoutWithExercises?

    @Insert
    suspend fun insertPlan(plan: PlanEntity): Long

    @Query("UPDATE plans SET name = :name WHERE id = :planId")
    suspend fun renamePlan(planId: Long, name: String)

    @Query("DELETE FROM plans WHERE id = :planId")
    suspend fun deletePlan(planId: Long)

    @Query("UPDATE plans SET is_active = 0 WHERE is_active = 1")
    suspend fun deactivateAll()

    @Query("UPDATE plans SET is_active = 1 WHERE id = :planId")
    suspend fun activate(planId: Long): Int

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Query("UPDATE workouts SET name = :name WHERE id = :workoutId")
    suspend fun renameWorkout(workoutId: Long, name: String)

    @Query("UPDATE workouts SET color = :color WHERE id = :workoutId")
    suspend fun setWorkoutColor(workoutId: Long, color: Int)

    /** 0.6.1: a cor escolhida vale para todos os treinos da divisão (histórico e estatísticas), inclusive rascunho. */
    @Query("UPDATE sessions SET workout_color = :color WHERE source_workout_id = :workoutId")
    suspend fun setSessionsWorkoutColor(workoutId: Long, color: Int)

    @Query("SELECT color FROM workouts WHERE plan_id = :planId AND color IS NOT NULL")
    suspend fun getWorkoutColors(planId: Long): List<Int>

    @Query("DELETE FROM workouts WHERE id = :workoutId")
    suspend fun deleteWorkout(workoutId: Long)

    @Query("UPDATE workouts SET position = :position WHERE id = :workoutId")
    suspend fun updateWorkoutPosition(workoutId: Long, position: Int)

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workouts WHERE plan_id = :planId")
    suspend fun nextWorkoutPosition(planId: Long): Int

    @Query("SELECT * FROM workout_exercises WHERE id = :id")
    suspend fun getWorkoutExercise(id: Long): WorkoutExerciseEntity?

    @Insert
    suspend fun insertWorkoutExercise(workoutExercise: WorkoutExerciseEntity): Long

    @Query(
        """
        UPDATE workout_exercises
        SET target_sets = :targetSets, rep_min = :repMin, rep_max = :repMax, rest_seconds = :restSeconds, target_duration_seconds = :durationSeconds,
            side_rest_seconds = :sideRestSeconds
        WHERE id = :workoutExerciseId
        """,
    )
    suspend fun updateWorkoutExerciseTarget(
        workoutExerciseId: Long,
        targetSets: Int,
        repMin: Int?,
        repMax: Int?,
        restSeconds: Int,
        durationSeconds: Int?,
        sideRestSeconds: Int?,
    )

    @Query("UPDATE workout_exercises SET exercise_id = :exerciseId WHERE id = :workoutExerciseId")
    suspend fun updateWorkoutExerciseIdentity(workoutExerciseId: Long, exerciseId: Long): Int

    @Query("DELETE FROM workout_exercises WHERE id = :workoutExerciseId")
    suspend fun deleteWorkoutExercise(workoutExerciseId: Long)

    @Query("UPDATE workout_exercises SET position = :position WHERE id = :workoutExerciseId")
    suspend fun updateWorkoutExercisePosition(workoutExerciseId: Long, position: Int)

    @Query("SELECT * FROM workout_exercises WHERE workout_id = :workoutId ORDER BY position, id")
    suspend fun getWorkoutExercises(workoutId: Long): List<WorkoutExerciseEntity>

    @Query("SELECT plan_id FROM workouts WHERE id = :workoutId")
    suspend fun getPlanIdOfWorkout(workoutId: Long): Long?

    @Query("UPDATE workout_exercises SET workout_id = :workoutId, position = :position WHERE id = :workoutExerciseId")
    suspend fun placeWorkoutExercise(workoutExerciseId: Long, workoutId: Long, position: Int): Int

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workout_exercises WHERE workout_id = :workoutId")
    suspend fun nextWorkoutExercisePosition(workoutId: Long): Int
}
