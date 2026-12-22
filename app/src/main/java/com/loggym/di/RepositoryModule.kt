package com.loggym.di

import com.loggym.data.preferences.DataStoreDraftTimerStore
import com.loggym.data.preferences.DataStoreUserPreferencesRepository
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.data.rest.AndroidRestNotificationBridge
import com.loggym.data.rest.AndroidRestSoundPlayer
import com.loggym.data.rest.AppForegroundTracker
import com.loggym.data.rest.AppVisibilityState
import com.loggym.data.rest.RestNotificationBridge
import com.loggym.data.rest.RestTimerCoordinator
import com.loggym.domain.repository.DraftTimerStore
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.PlanRepository
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import com.loggym.domain.rest.RestSoundPlayer
import com.loggym.domain.rest.RestTimerController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: com.loggym.data.backup.BackupRepositoryImpl): com.loggym.domain.backup.BackupRepository

    @Binds
    @Singleton
    abstract fun bindDraftTimerStore(impl: DataStoreDraftTimerStore): DraftTimerStore

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindMuscleGroupRepository(impl: com.loggym.data.repository.MuscleGroupRepositoryImpl): com.loggym.domain.repository.MuscleGroupRepository

    @Binds
    @Singleton
    abstract fun bindPlanRepository(impl: PlanRepositoryImpl): PlanRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindRestSoundPlayer(impl: AndroidRestSoundPlayer): RestSoundPlayer

    @Binds
    @Singleton
    abstract fun bindRestNotificationBridge(impl: AndroidRestNotificationBridge): RestNotificationBridge

    @Binds
    @Singleton
    abstract fun bindAppVisibilityState(impl: AppForegroundTracker): AppVisibilityState

    @Binds
    @Singleton
    abstract fun bindRestTimerController(impl: RestTimerCoordinator): RestTimerController
}
