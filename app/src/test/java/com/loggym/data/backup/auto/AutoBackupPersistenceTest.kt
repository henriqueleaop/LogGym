package com.loggym.data.backup.auto

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.work.*
import androidx.work.testing.WorkManagerTestInitHelper
import com.loggym.data.local.testContext
import com.loggym.data.preferences.DataStoreUserPreferencesRepository
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.auto.*
import com.loggym.domain.model.UserSettings
import com.loggym.domain.repository.PersistedPreferences
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class AutoBackupPersistenceTest {
    private val drive = AutoBackupDestination(DestinationKind.FILE, "content://drive/1", "meu.loggym", "Google Drive", remote = true)
    private val full = AutoBackupState(
        AutoBackupConfig(true, AutoBackupFrequency.PERIODIC, 6, BackupMode.WITHOUT_HISTORY, "Meu", 7, true, true, drive, BackupFileFormat.LOGGYM), epoch = 4,
        published = BackupRevision(1, 2, 3, "dark|true"), publishedMode = BackupMode.WITHOUT_HISTORY, finishedSeen = 3,
        publishing = PendingPublication("abc", BackupRevision(2, 2, 3, "dark|true"), BackupMode.FULL, "Meu.loggym.tmp", "Meu-1.loggym"),
        currentDocument = "content://d", previousDocuments = listOf("content://p"), lastAttemptAt = 10, lastSuccessAt = 0,
        failure = AutoBackupFailure.WRITE_FAILED, confirmRestored = true)

    @Test fun stateSurvivesProcessAndPreferenceReplacementAndFallsBackToDisabled() = runBlocking {
        val file = File(testContext.filesDir, "auto-${System.nanoTime()}.preferences_pb")
        fun open(scope: CoroutineScope) = PreferenceDataStoreFactory.create(scope = scope) { file }
        var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        assertEquals(AutoBackupState(), DataStoreAutoBackupStore(open(scope)).state.first())
        scope.coroutineContext[Job]!!.cancelAndJoin(); scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        assertEquals(full, DataStoreAutoBackupStore(open(scope)).update { full })
        scope.coroutineContext[Job]!!.cancelAndJoin(); scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        // A restauração substitui as preferências do app inteiras; esta configuração mora em outro arquivo.
        val other = File(testContext.filesDir, "prefs-${System.nanoTime()}.preferences_pb")
        DataStoreUserPreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { other }).replace(PersistedPreferences(UserSettings(), true))
        other.delete()
        val store = open(scope)
        assertEquals(full, DataStoreAutoBackupStore(store).state.first())
        store.edit { it[stringPreferencesKey("state")] = "{quebrado" }
        assertEquals(AutoBackupState(), DataStoreAutoBackupStore(store).state.first())
        scope.cancel(); file.delete(); Unit
    }

    /** UX-FB-27: destino autorizado antes de existir a escolha continua em `.loggym`; instalação sem destino começa em `.txt`. */
    @Test fun formatIsInferredOnlyForAnAlreadyAuthorizedDestination() = runBlocking {
        val file = File(testContext.filesDir, "auto-${System.nanoTime()}.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val raw = PreferenceDataStoreFactory.create(scope = scope) { file }
        val store = DataStoreAutoBackupStore(raw); val key = stringPreferencesKey("state")
        val legacy = """{"config":{"enabled":true,"fileName":"Meu","destination":{"kind":"FOLDER","uri":"content://a","name":"A","provider":"","remote":false}},"epoch":4,"currentDocument":"content://d"}"""
        raw.edit { it[key] = legacy }
        val state = store.state.first()
        assertEquals(BackupFileFormat.LOGGYM, state.config.format); assertEquals("Meu.loggym", state.config.fullName)
        assertEquals(4L, state.epoch); assertEquals("content://d", state.currentDocument); assertFalse(state.republish)
        assertEquals("ler não grava", legacy, raw.data.first()[key])
        store.update { it.copy(lastAttemptAt = 1) }; assertEquals(BackupFileFormat.LOGGYM, store.state.first().config.format)
        store.update { it.copy(config = it.config.copy(format = BackupFileFormat.TXT)) }; assertEquals(BackupFileFormat.TXT, store.state.first().config.format)
        for (empty in listOf("""{"config":{"enabled":false,"fileName":"Meu"}}""", """{"config":{"destination":null}}""")) {
            raw.edit { it[key] = empty }; assertEquals(BackupFileFormat.TXT, store.state.first().config.format)
        }
        scope.cancel(); file.delete(); Unit
    }

    private val manager get() = WorkManager.getInstance(testContext)
    private fun infos(name: String) = manager.getWorkInfosForUniqueWork(name).get()
    private fun pending(name: String) = infos(name).filter { !it.state.isFinished }

    @Test fun workCarriesConditionsAndSwitchesWithoutDuplicates() = runBlocking {
        WorkManagerTestInitHelper.initializeTestWorkManager(testContext, Configuration.Builder().setExecutor { }.build())
        val scheduler = WorkManagerAutoBackupScheduler(testContext)
        scheduler.publish(full, 90_000, ScheduleMode.KEEP)
        val first = pending(WorkManagerAutoBackupScheduler.PUBLISH).single()
        assertEquals(NetworkType.UNMETERED, first.constraints.requiredNetworkType); assertTrue(first.constraints.requiresCharging())
        assertEquals(90_000L, first.initialDelayMillis)
        scheduler.publish(full, 0, ScheduleMode.KEEP)
        assertEquals("o primeiro continua valendo", first.id, pending(WorkManagerAutoBackupScheduler.PUBLISH).single().id)
        scheduler.publish(full, 0, ScheduleMode.REPLACE)
        assertNotEquals(first.id, pending(WorkManagerAutoBackupScheduler.PUBLISH).single().id)

        val local = full.copy(config = full.config.copy(destination = drive.copy(remote = false), chargingOnly = false))
        scheduler.publish(local, 0, ScheduleMode.REPLACE)
        pending(WorkManagerAutoBackupScheduler.PUBLISH).single().constraints.let { assertEquals(NetworkType.NOT_REQUIRED, it.requiredNetworkType); assertFalse(it.requiresCharging()) }
        scheduler.publish(full.copy(config = full.config.copy(unmeteredOnly = false)), 0, ScheduleMode.REPLACE)
        assertEquals(NetworkType.CONNECTED, pending(WorkManagerAutoBackupScheduler.PUBLISH).single().constraints.requiredNetworkType)

        scheduler.periodic(full); val periodic = pending(WorkManagerAutoBackupScheduler.PERIODIC).single()
        assertEquals(TimeUnit.HOURS.toMillis(6), periodic.periodicityInfo!!.repeatIntervalMillis)
        scheduler.periodic(full); assertEquals("reabrir não reinicia a contagem", periodic.id, pending(WorkManagerAutoBackupScheduler.PERIODIC).single().id)
        scheduler.periodic(full.copy(config = full.config.copy(intervalHours = 24)))
        pending(WorkManagerAutoBackupScheduler.PERIODIC).single().let { assertNotEquals(periodic.id, it.id); assertEquals(TimeUnit.HOURS.toMillis(24), it.periodicityInfo!!.repeatIntervalMillis) }

        scheduler.reconcile(); scheduler.reconcile()
        pending(WorkManagerAutoBackupScheduler.RECONCILE).single().let {
            assertEquals(TimeUnit.HOURS.toMillis(6), it.periodicityInfo!!.repeatIntervalMillis); assertEquals(NetworkType.NOT_REQUIRED, it.constraints.requiredNetworkType)
        }
        scheduler.cancelPublish(); scheduler.cancelPeriodic(); scheduler.cancelReconcile()
        listOf(WorkManagerAutoBackupScheduler.PUBLISH, WorkManagerAutoBackupScheduler.PERIODIC, WorkManagerAutoBackupScheduler.RECONCILE).forEach { assertTrue(it, pending(it).isEmpty()) }
    }
}
