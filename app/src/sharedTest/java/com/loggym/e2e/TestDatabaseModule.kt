package com.loggym.e2e

import android.content.Context
import androidx.room.Room
import com.loggym.data.backup.auto.*
import com.loggym.domain.backup.auto.*
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.NativeExerciseSeedCallback
import com.loggym.data.local.dao.ExerciseDao
import com.loggym.data.local.dao.PlanDao
import com.loggym.data.local.dao.SessionDao
import com.loggym.data.repository.*
import com.loggym.data.rest.AppVisibilityState
import com.loggym.data.rest.RestNotificationBridge
import com.loggym.data.rest.RestTimerCoordinator
import com.loggym.di.DatabaseModule
import com.loggym.di.RepositoryModule
import com.loggym.domain.repository.*
import com.loggym.domain.rest.ActiveRestTimer
import com.loggym.domain.rest.RestSoundPlayer
import com.loggym.domain.rest.RestTimerController
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.time.Clock
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Singleton

/** Bridge de teste para validar notificações de descanso sem interromper testes E2E com diálogos do SO. */
class RecordingRestNotificationBridge : RestNotificationBridge {
    val startedOngoing = CopyOnWriteArrayList<ActiveRestTimer>()
    val completedNotifications = CopyOnWriteArrayList<ActiveRestTimer>()
    val stopOngoingCount = AtomicInteger(0)
    val cancelCompletedCount = AtomicInteger(0)

    override fun startOrUpdateOngoing(rest: ActiveRestTimer) { startedOngoing.add(rest) }
    override fun stopOngoing() { stopOngoingCount.incrementAndGet() }
    override fun showCompletedNotification(rest: ActiveRestTimer) { completedNotifications.add(rest) }
    override fun cancelCompletedNotification() { cancelCompletedCount.incrementAndGet() }
    override fun hasNotificationPermission(): Boolean = true
    override fun canPromptNotificationPermission(): Boolean = false
}

class RecordingRestSoundPlayer : RestSoundPlayer {
    val playCount = AtomicInteger(0)
    override fun playRestComplete() { playCount.incrementAndGet() }
}

/** Mesmo grafo do app, com banco em memória e a mesma carga inicial. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class, RepositoryModule::class, com.loggym.di.AutoBackupModule::class])
object TestDatabaseModule {

    // Destino e agenda simulados: nenhum teste de tela grava fora do app nem deixa trabalho na fila do aparelho.
    @Provides @Singleton
    fun provideAutoBackupStore(): AutoBackupStore = InMemoryAutoBackupStore()

    @Provides @Singleton
    fun provideFakeDocuments(): FakeDocumentStore = FakeDocumentStore()

    @Provides @Singleton
    fun provideDocuments(impl: FakeDocumentStore): DocumentStore = impl

    @Provides @Singleton
    fun provideDestinationResolver(): DestinationResolver = object : DestinationResolver {
        override suspend fun resolve(kind: DestinationKind, uri: String, format: com.loggym.domain.backup.BackupFileFormat) =
            if (uri == FakeDocumentStore.FOLDER) ResolvedDestination.Usable(AutoBackupDestination(kind, uri, "Backups", "", remote = false)) else ResolvedDestination.Refused
        override suspend fun reconnect(previous: AutoBackupDestination, uri: String) =
            if (uri == previous.uri) ResolvedDestination.Usable(previous) else ResolvedDestination.DifferentFile
        override fun release(uri: String) = Unit
    }

    @Provides @Singleton
    fun provideAutoBackupScheduler(): AutoBackupScheduler = object : AutoBackupScheduler {
        override fun publish(state: AutoBackupState, delayMillis: Long, mode: ScheduleMode) = Unit
        override fun cancelPublish() = Unit
        override suspend fun periodic(state: AutoBackupState) = Unit
        override fun cancelPeriodic() = Unit
        override fun reconcile() = Unit
        override fun cancelReconcile() = Unit
    }

    @Provides @Singleton
    fun provideAutoBackupController(impl: AutoBackupManager): AutoBackupController = impl

    @Provides @Singleton
    fun provideBackup(impl: com.loggym.data.backup.BackupRepositoryImpl): com.loggym.domain.backup.BackupRepository = impl

    @Provides @Singleton
    fun provideExercises(impl: ExerciseRepositoryImpl): ExerciseRepository = impl

    @Provides @Singleton
    fun provideMuscleGroups(impl: MuscleGroupRepositoryImpl): MuscleGroupRepository = impl

    @Provides
    fun provideNativeMuscleGroupNames(): com.loggym.domain.logic.NativeMuscleGroupNames = com.loggym.nativeGroupNames

    @Provides @Singleton
    fun providePlans(impl: PlanRepositoryImpl): PlanRepository = impl

    @Provides @Singleton
    fun provideSessions(impl: SessionRepositoryImpl): SessionRepository = impl

    // Estado próprio de cada componente de teste: não apaga preferências do app real.
    @Provides @Singleton
    fun providePreferences(): UserPreferencesRepository = com.loggym.FakeUserPreferences()

    @Provides @Singleton
    fun provideDraftTimerStore(): DraftTimerStore = com.loggym.FakeDraftTimerStore()

    @Provides @Singleton
    fun provideRecordingRestBridge(): RecordingRestNotificationBridge = RecordingRestNotificationBridge()

    @Provides @Singleton
    fun provideRestNotificationBridge(impl: RecordingRestNotificationBridge): RestNotificationBridge = impl

    @Provides @Singleton
    fun provideRecordingRestSoundPlayer(): RecordingRestSoundPlayer = RecordingRestSoundPlayer()

    @Provides @Singleton
    fun provideRestSoundPlayer(impl: RecordingRestSoundPlayer): RestSoundPlayer = impl

    @Provides @Singleton
    fun provideAppVisibilityState(): AppVisibilityState = object : AppVisibilityState {
        override fun isAppInForeground(): Boolean = true
        override fun isScreenInteractive(): Boolean = true
    }

    @Provides @Singleton
    fun provideRestTimerController(impl: RestTimerCoordinator): RestTimerController = impl

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LogGymDatabase =
        Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java)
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
    @Singleton
    fun provideClock(): Clock = Clock.systemUTC()
}
