package com.loggym.di

import android.content.Context
import androidx.room.Room
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.NativeExerciseSeedCallback
import com.loggym.data.local.dao.ExerciseDao
import com.loggym.data.local.dao.PlanDao
import com.loggym.data.local.dao.SessionDao
import com.loggym.ui.components.labelRes
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LogGymDatabase =
        Room.databaseBuilder(context, LogGymDatabase::class.java, LogGymDatabase.NAME)
            .addMigrations(com.loggym.data.local.MIGRATION_1_2, com.loggym.data.local.MIGRATION_2_3, com.loggym.data.local.MIGRATION_3_4, com.loggym.data.local.MIGRATION_4_5, com.loggym.data.local.MIGRATION_5_6, com.loggym.data.local.MIGRATION_6_7, com.loggym.data.local.MIGRATION_7_8, com.loggym.data.local.MIGRATION_8_9, com.loggym.data.local.MIGRATION_9_10, com.loggym.data.local.MIGRATION_10_11, com.loggym.data.local.MIGRATION_11_12, com.loggym.data.local.MIGRATION_12_13, com.loggym.data.local.MIGRATION_13_14, com.loggym.data.local.MIGRATION_14_15, com.loggym.data.local.MIGRATION_15_16, com.loggym.data.local.MIGRATION_16_17)
            .addCallback(com.loggym.data.local.BackupRevisionCallback())
            .addCallback(NativeExerciseSeedCallback())
            .build()

    @Provides
    fun provideExerciseDao(database: LogGymDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun providePlanDao(database: LogGymDatabase): PlanDao = database.planDao()

    @Provides
    fun provideSessionDao(database: LogGymDatabase): SessionDao = database.sessionDao()

    @Provides
    fun provideNativeMuscleGroupNames(@ApplicationContext context: Context) =
        com.loggym.domain.logic.NativeMuscleGroupNames { context.getString(it.labelRes()) }

    /** Injetado para permitir testes determinísticos de horários e cronômetro. */
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemUTC()
}
