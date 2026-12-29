package com.loggym.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.loggym.data.local.dao.ExerciseDao
import com.loggym.data.local.dao.PlanDao
import com.loggym.data.local.dao.SessionDao
import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.data.local.entity.PlanEntity
import com.loggym.data.local.entity.SessionEntity
import com.loggym.data.local.entity.SessionExerciseEntity
import com.loggym.data.local.entity.SessionSetEntity
import com.loggym.data.local.entity.WorkoutEntity
import com.loggym.data.local.entity.WorkoutExerciseEntity

@Database(
    entities = [
        com.loggym.data.local.entity.RestoreJournalEntity::class,
        com.loggym.data.local.entity.BackupRevisionEntity::class,
        ExerciseEntity::class,
        com.loggym.data.local.entity.CustomMuscleGroupEntity::class,
        com.loggym.data.local.entity.CustomExerciseBaseEntity::class,
        com.loggym.data.local.entity.ExerciseBaseNoteEntity::class,
        PlanEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        com.loggym.data.local.entity.PlanVersionEntity::class,
        com.loggym.data.local.entity.PlanVersionExerciseEntity::class,
        SessionEntity::class,
        com.loggym.data.local.entity.SessionPlannedExerciseEntity::class,
        SessionExerciseEntity::class,
        SessionSetEntity::class,
    ],
    version = 17,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class LogGymDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao

    abstract fun muscleGroupDao(): com.loggym.data.local.dao.MuscleGroupDao

    abstract fun planDao(): PlanDao

    abstract fun planVersionDao(): com.loggym.data.local.dao.PlanVersionDao

    abstract fun sessionDao(): SessionDao

    abstract fun backupRevisionDao(): com.loggym.data.local.dao.BackupRevisionDao

    companion object {
        const val NAME = "loggym.db"
    }
}
