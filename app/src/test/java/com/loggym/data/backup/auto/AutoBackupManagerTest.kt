package com.loggym.data.backup.auto

import com.loggym.FakeUserPreferences
import com.loggym.data.backup.BackupEngine
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.inMemoryDatabase
import com.loggym.data.local.testContext
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.backup.auto.*
import com.loggym.domain.repository.ExerciseDraft
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.ZoneOffset

/** S19: cada modo agenda só o que lhe cabe. As esperas usam tempo virtual; o banco responde em tempo real. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AutoBackupManagerTest {
    private class FakeScheduler : AutoBackupScheduler {
        val calls = mutableListOf<String>()
        override fun publish(state: AutoBackupState, delayMillis: Long, mode: ScheduleMode) { calls += "publish ${delayMillis / 1000} $mode e${state.epoch}" }
        override fun cancelPublish() { calls += "cancelPublish" }
        override suspend fun periodic(state: AutoBackupState) { calls += "periodic ${state.config.intervalHours} e${state.epoch}" }
        override fun cancelPeriodic() { calls += "cancelPeriodic" }
        override fun reconcile() { calls += "reconcile" }
        override fun cancelReconcile() { calls += "cancelReconcile" }
        val published get() = calls.filter { it.startsWith("publish") }
    }
    private class FakeResolver : DestinationResolver {
        var usable = true
        val released = mutableListOf<String>()
        var wrongExtension = false
        override suspend fun resolve(kind: DestinationKind, uri: String, format: BackupFileFormat) = when {
            wrongExtension -> ResolvedDestination.WrongExtension
            usable -> ResolvedDestination.Usable(AutoBackupDestination(kind, uri, "Destino", "", false))
            else -> ResolvedDestination.Refused
        }
        var reconnected: ResolvedDestination? = null
        override suspend fun reconnect(previous: AutoBackupDestination, uri: String) = reconnected ?: ResolvedDestination.Usable(previous.copy(uri = uri))
        override fun release(uri: String) { released += uri }
    }
    private val time = TestCoroutineScheduler()
    private val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(time))
    private val store = InMemoryAutoBackupStore()
    private val preferences = FakeUserPreferences()
    private val scheduler = FakeScheduler()
    private val documents = FakeDocumentStore()
    private val resolver = FakeResolver()
    private lateinit var db: LogGymDatabase
    private lateinit var revisions: BackupRevisionSource
    private lateinit var exercises: ExerciseRepositoryImpl
    private lateinit var publisher: AutoBackupPublisher
    private lateinit var manager: AutoBackupManager
    private val state get() = store.value.value

    @Before fun setup() {
        db = inMemoryDatabase(); revisions = BackupRevisionSource(db, preferences)
        val coordinator = PersistenceCoordinator()
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator)
        val engine = BackupEngine(testContext, db, preferences, coordinator, Clock.systemUTC(), autoBackup = store)
        publisher = AutoBackupPublisher(testContext, store, engine, revisions, documents, Clock.systemUTC(), ZoneOffset.UTC)
        manager = AutoBackupManager(store, revisions, publisher, scheduler, resolver, documents, flowOf(DeviceConditions(true, true, true)), scope)
    }
    @After fun close() { scope.cancel(); db.close(); java.io.File(testContext.noBackupFilesDir, "auto-backup").deleteRecursively() }

    private var created = 0
    private suspend fun edit() { exercises.createCustom(ExerciseDraft("Exercício ${++created}")) }
    private suspend fun enable(frequency: AutoBackupFrequency) {
        assertEquals(DestinationChoice.ADOPTED, manager.chooseDestination(DestinationKind.FOLDER, FakeDocumentStore.FOLDER, enable = false, BackupFileFormat.LOGGYM))
        manager.configure { it.copy(enabled = true, frequency = frequency) }
    }
    /** Deixa o banco avisar e as corrotinas do gerenciador reagirem, sem avançar as esperas. */
    private suspend fun settle(condition: () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(5_000) { while (true) { time.runCurrent(); if (condition()) break; delay(5) } }
    }
    /** Pedidos manuais rodam no escopo do gerenciador, para sobreviver à tela. */
    private suspend fun <T> manual(request: suspend () -> T): T = coroutineScope {
        val result = async(Dispatchers.Default) { request() }
        settle { result.isCompleted }; result.await()
    }
    private suspend fun quiet() = withContext(Dispatchers.Default) { repeat(30) { time.runCurrent(); delay(5) } }

    @Test fun disabledInstallationSchedulesNothing() = runBlocking {
        manager.start(); settle { "cancelReconcile" in scheduler.calls }
        edit(); preferences.setPrefillEnabled(false); quiet()
        assertTrue(scheduler.published.isEmpty()); assertFalse("reconcile" in scheduler.calls)
        assertTrue(documents.log.isEmpty())
    }

    @Test fun wronglyLostAccessRecoversOnOpeningAndRevokedAccessWaitsForThePerson() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE); publisher.publish(state.epoch); edit()
        store.update { it.copy(failure = AutoBackupFailure.ACCESS_LOST) }
        documents.granted = false; manager.reconcile()
        assertEquals(AutoBackupFailure.ACCESS_LOST, state.failure); assertTrue(scheduler.published.isEmpty())
        documents.granted = true; manager.start(); settle { scheduler.published.isNotEmpty() }
        assertNull(state.failure); assertNotNull("o destino continua", state.config.destination)
        assertEquals(PublishOutcome.Published, publisher.publish(state.epoch))
    }

    /** UX-FB-44: a 1.0.0 dava o destino como removido na primeira resposta vazia, e a pessoa escolhia outro. */
    @Test fun aHastilyMissingCloudDestinationIsTriedAgainOnOpening() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE); publisher.publish(state.epoch); edit()
        suspend fun reopened(remote: Boolean, since: Long?): AutoBackupFailure? {
            store.update { it.copy(failure = AutoBackupFailure.DESTINATION_MISSING, unavailableSince = since,
                config = it.config.copy(destination = it.config.destination!!.copy(remote = remote))) }
            manager.reconcile(); return state.failure
        }
        assertNull(reopened(remote = true, since = null)); assertTrue(scheduler.published.isNotEmpty())
        assertEquals("já confirmado", AutoBackupFailure.DESTINATION_MISSING, reopened(remote = true, since = 1))
        assertEquals("pasta do aparelho", AutoBackupFailure.DESTINATION_MISSING, reopened(remote = false, since = null))
    }

    @Test fun reconnectingKeepsEveryOptionAndWritesAgain() = runBlocking {
        documents.files["content://a"] = FakeDocumentStore.Content("meu.txt", ByteArray(0))
        manager.chooseDestination(DestinationKind.FILE, "content://a", enable = true, BackupFileFormat.TXT)
        manager.configure { it.copy(frequency = AutoBackupFrequency.EVERY_CHANGE, unmeteredOnly = true) }
        assertEquals(ManualBackupResult.WRITTEN, manual { manager.backupNow() })
        store.update { it.copy(failure = AutoBackupFailure.ACCESS_LOST, unavailableSince = 1, unavailableAttempts = 9) }
        val before = state
        for (refusal in listOf(ResolvedDestination.DifferentFile to DestinationChoice.DIFFERENT_FILE, ResolvedDestination.Refused to DestinationChoice.REFUSED)) {
            resolver.reconnected = refusal.first; assertEquals(refusal.second, manager.reconnect("content://a")); assertEquals(before, state)
        }
        resolver.reconnected = null
        for (uri in listOf("content://a", "content://b")) {
            store.update { before.copy(epoch = it.epoch, config = it.config) }; val epoch = state.epoch
            assertEquals(DestinationChoice.ADOPTED, manager.reconnect(uri))
            assertEquals(before.config.copy(destination = before.config.destination!!.copy(uri = uri)), state.config)
            assertNull(state.failure); assertNull(state.unavailableSince); assertEquals(before.lastSuccessAt, state.lastSuccessAt)
            assertTrue("uma gravação confirma o acesso", AutoBackupRules.isPending(state, revisions.current())); assertEquals(epoch + 1, state.epoch)
        }
        assertEquals(listOf("content://a"), resolver.released)
        // Dados restaurados continuam esperando a autorização da pessoa.
        store.update { it.copy(confirmRestored = true) }; manager.reconnect("content://c"); assertTrue(state.confirmRestored)
        enable(AutoBackupFrequency.EVERY_CHANGE); assertEquals("só para arquivo único", DestinationChoice.REFUSED, manager.reconnect("content://a"))
    }

    @Test fun aRefusedWriteIsTriedAgainWithoutThePerson() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE)
        documents.before = { if (it == "access") throw DestinationException(AutoBackupFailure.UNAVAILABLE) }
        assertEquals(WorkDecision.RETRY, manager.runScheduled(state.epoch)); assertTrue(AutoBackupRules.canRunAlone(state))
        documents.before = {}
        assertEquals(WorkDecision.DONE, manager.runScheduled(state.epoch)); assertNull(state.failure)
    }

    @Test fun changesAreGroupedByAPauseButAlreadyDurableFromTheFirstOne() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE); publisher.publish(state.epoch)
        manager.start(); settle { "reconcile" in scheduler.calls }; quiet()
        assertTrue("em dia ao abrir", scheduler.published.isEmpty())
        repeat(3) { index ->
            edit(); settle { scheduler.published.size == index + 1 }
            assertEquals("publish 90 KEEP e${state.epoch}", scheduler.published.last())
            time.advanceTimeBy(AutoBackupManager.QUIET_MILLIS - 1_000)
        }
        quiet(); assertEquals(3, scheduler.published.size)
        time.advanceTimeBy(1_001); quiet()
        assertEquals("publish 0 REPLACE e${state.epoch}", scheduler.published.last()); assertEquals(4, scheduler.published.size)
    }

    @Test fun afterWorkoutReactsOnlyToFinishing() = runBlocking {
        enable(AutoBackupFrequency.AFTER_WORKOUT); manager.start(); settle { "reconcile" in scheduler.calls }
        edit(); preferences.setPrefillEnabled(false); quiet(); time.advanceTimeBy(100_000); quiet()
        assertTrue(scheduler.published.isEmpty())
        db.openHelper.writableDatabase.execSQL("UPDATE backup_revision SET finished = finished + 1")
        db.invalidationTracker.refreshAsync()
        settle { scheduler.published.isNotEmpty() }
        assertEquals(listOf("publish 0 REPLACE e${state.epoch}"), scheduler.published)
    }

    @Test fun periodicModeLeavesOnlyTheIntervalAndSwitchingReplacesSchedules() = runBlocking {
        enable(AutoBackupFrequency.PERIODIC); manager.configure { it.copy(intervalHours = 6) }
        manager.start(); settle { "periodic 6 e${state.epoch}" in scheduler.calls }
        edit(); quiet(); time.advanceTimeBy(100_000); quiet()
        assertTrue(scheduler.published.isEmpty())
        scheduler.calls.clear()
        manager.configure { it.copy(frequency = AutoBackupFrequency.EVERY_CHANGE) }
        settle { scheduler.published.isNotEmpty() }; assertTrue("cancelPeriodic" in scheduler.calls)
        scheduler.calls.clear()
        manager.configure { it.copy(frequency = AutoBackupFrequency.PERIODIC) }
        settle { scheduler.calls.any { it.startsWith("periodic") } }
        assertTrue("o envio por alteração deixa de valer", "cancelPublish" in scheduler.calls)
        scheduler.calls.clear()
        manager.configure { it.copy(enabled = false) }; settle { scheduler.calls.size >= 3 }
        assertEquals(listOf("cancelPublish", "cancelPeriodic", "cancelReconcile"), scheduler.calls)
        time.advanceTimeBy(100_000); edit(); quiet(); assertTrue("a espera em curso também foi cancelada", scheduler.published.isEmpty())
    }

    @Test fun reopeningOrReconcilingRestoresALostScheduleWithoutResettingBackoff() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE); edit()
        manager.start(); settle { scheduler.published.isNotEmpty() }
        assertEquals(listOf("publish 0 KEEP e${state.epoch}"), scheduler.published)
        scheduler.calls.clear(); manager.reconcile()
        assertEquals(listOf("publish 0 KEEP e${state.epoch}"), scheduler.published)
        assertEquals(WorkDecision.DONE, manager.runScheduled(state.epoch))
        scheduler.calls.clear(); manager.reconcile()
        assertTrue("em dia não regrava", scheduler.published.isEmpty())
    }

    @Test fun failuresRetryWithoutBeingRescheduledAndUserProblemsStop() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE); publisher.publish(state.epoch)
        manager.start(); settle { "reconcile" in scheduler.calls }
        edit(); settle { scheduler.published.isNotEmpty() }; time.advanceTimeBy(20_000); quiet(); scheduler.calls.clear()
        documents.before = { if (it == "create") throw java.io.IOException("simulada") }
        assertEquals(WorkDecision.RETRY, manager.runScheduled(state.epoch)); quiet()
        assertTrue("a espera crescente é do WorkManager", scheduler.published.isEmpty())
        documents.before = {}; documents.granted = false
        assertEquals(WorkDecision.DONE, manager.runScheduled(state.epoch))
        settle { "cancelReconcile" in scheduler.calls }
    }

    @Test fun changeDuringPublicationAndStaleWorkBothLeadToANewOne() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE)
        var once = true
        documents.before = { if (it == "write" && once) { once = false; edit() } }
        assertEquals(WorkDecision.DONE, manager.runScheduled(state.epoch))
        assertEquals(listOf("publish 15 AFTER_CURRENT e${state.epoch}"), scheduler.published)
        scheduler.calls.clear(); documents.log.clear()
        assertEquals(WorkDecision.DONE, manager.runScheduled(state.epoch - 1))
        assertTrue("trabalho antigo não toca no destino", documents.log.isEmpty())
        assertEquals(listOf("publish 15 AFTER_CURRENT e${state.epoch}"), scheduler.published)
    }

    @Test fun refusedDestinationChangesNothingAndReplacingReleasesTheOldPermission() = runBlocking {
        resolver.usable = false
        assertEquals(DestinationChoice.REFUSED, manager.chooseDestination(DestinationKind.FILE, "content://x", enable = true, BackupFileFormat.LOGGYM))
        assertEquals(AutoBackupState(), state)
        resolver.usable = true
        assertEquals(DestinationChoice.ADOPTED, manager.chooseDestination(DestinationKind.FOLDER, "content://x", enable = true, BackupFileFormat.LOGGYM)); assertTrue(state.config.enabled)
        assertEquals(DestinationChoice.ADOPTED, manager.chooseDestination(DestinationKind.FOLDER, "content://x", enable = false, BackupFileFormat.LOGGYM)); assertTrue(resolver.released.isEmpty())
        assertEquals(DestinationChoice.ADOPTED, manager.chooseDestination(DestinationKind.FOLDER, "content://y", enable = false, BackupFileFormat.LOGGYM)); assertEquals(listOf("content://x"), resolver.released)
        assertTrue(state.config.enabled)
    }

    @Test fun existingFileIsReplacedOnlyByExplicitChoiceAndStaysAsPreviousCopy() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE)
        val other = "outro".toByteArray(); documents.files["${FakeDocumentStore.FOLDER}/LogGym-backup.loggym"] = FakeDocumentStore.Content("LogGym-backup.loggym", other)
        assertEquals(ManualBackupResult.FAILED, manual { manager.backupNow() }); assertEquals(AutoBackupFailure.NAME_TAKEN, state.failure)
        assertArrayEquals(other, documents.named("LogGym-backup.loggym"))
        assertEquals(ManualBackupResult.WRITTEN, manual { manager.replaceExisting() })
        assertEquals(1, documents.files.values.count { it.bytes.contentEquals(other) }); assertEquals(1, state.previousDocuments.size)
    }

    /** UX-FB-27: na pasta, a troca do tipo agenda uma gravação mesmo sem dado novo e em qualquer frequência. */
    @Test fun changingTheFormatSchedulesAPublicationInEveryFrequency() = runBlocking {
        enable(AutoBackupFrequency.AFTER_WORKOUT); manual { manager.backupNow() }
        manager.start(); settle { "reconcile" in scheduler.calls }; quiet(); assertTrue(scheduler.published.isEmpty())
        val epoch = state.epoch
        manager.configure { it.copy(format = BackupFileFormat.TXT) }
        settle { scheduler.published.isNotEmpty() }; assertEquals("publish 0 REPLACE e${epoch + 1}", scheduler.published.single())
        assertEquals(WorkDecision.DONE, manager.runScheduled(state.epoch)); assertNotNull(documents.named("LogGym-backup.txt"))
        manager.configure { it.copy(frequency = AutoBackupFrequency.PERIODIC) }; quiet(); scheduler.calls.clear()
        manager.configure { it.copy(format = BackupFileFormat.LOGGYM) }
        // A época nova recria o trabalho periódico, cuja primeira execução é imediata.
        settle { "periodic 24 e${state.epoch}" in scheduler.calls }; assertTrue(AutoBackupRules.isPending(state, revisions.current()))
        // Desligado, nada roda sozinho: a troca espera o pedido manual.
        manager.configure { it.copy(enabled = false) }; assertFalse(AutoBackupRules.isPending(state, revisions.current())); assertTrue(state.republish)
        assertEquals(ManualBackupResult.WRITTEN, manual { manager.backupNow() }); assertFalse(state.republish)
    }

    @Test fun fixedFileChangesFormatOnlyTogetherWithTheNewDestination() = runBlocking {
        manager.chooseDestination(DestinationKind.FILE, "content://a", enable = true, BackupFileFormat.LOGGYM)
        val before = state
        manager.configure { it.copy(format = BackupFileFormat.TXT) }; assertEquals("não vale sem o arquivo novo", before, state)
        resolver.wrongExtension = true
        assertEquals(DestinationChoice.WRONG_EXTENSION, manager.chooseDestination(DestinationKind.FILE, "content://b", enable = false, BackupFileFormat.TXT))
        resolver.wrongExtension = false; resolver.usable = false
        assertEquals(DestinationChoice.REFUSED, manager.chooseDestination(DestinationKind.FILE, "content://b", enable = false, BackupFileFormat.TXT))
        assertEquals(before, state); assertTrue(resolver.released.isEmpty())
        resolver.usable = true
        assertEquals(DestinationChoice.ADOPTED, manager.chooseDestination(DestinationKind.FILE, "content://b", enable = false, BackupFileFormat.TXT))
        assertEquals(BackupFileFormat.TXT, state.config.format); assertEquals("content://b", state.config.destination!!.uri)
        assertTrue(state.republish); assertTrue(state.config.enabled); assertEquals(before.epoch + 1, state.epoch)
        assertTrue(AutoBackupRules.isPending(state, revisions.current())); assertEquals(listOf("content://a"), resolver.released)
    }

    /** O nome novo já é de outro arquivo: ao autorizar a substituição, o que era o atual continua conhecido pelo app. */
    @Test fun replacingAHomonymKeepsTheFormerCurrentFileAsAPreviousCopy() = runBlocking {
        enable(AutoBackupFrequency.EVERY_CHANGE); edit(); manual { manager.backupNow() }
        val former = state.currentDocument!!
        val other = "outro".toByteArray(); documents.files["${FakeDocumentStore.FOLDER}/LogGym-backup.txt"] = FakeDocumentStore.Content("LogGym-backup.txt", other)
        manager.configure { it.copy(format = BackupFileFormat.TXT) }
        assertEquals(ManualBackupResult.FAILED, manual { manager.backupNow() }); assertEquals(AutoBackupFailure.NAME_TAKEN, state.failure)
        assertArrayEquals(other, documents.named("LogGym-backup.txt")); assertTrue(state.republish)
        assertEquals(ManualBackupResult.WRITTEN, manual { manager.replaceExisting() })
        assertEquals(former, state.previousDocuments.first()); assertEquals(2, state.previousDocuments.size); assertEquals(3, documents.files.size)
        // De volta ao primeiro tipo: a cópia do próprio app não é tratada como arquivo de outra pessoa.
        manager.configure { it.copy(format = BackupFileFormat.LOGGYM) }
        assertEquals(ManualBackupResult.WRITTEN, manual { manager.backupNow() }); assertNull(state.failure)
        assertEquals(documents.files.keys, (state.previousDocuments + state.currentDocument).toSet())
    }

    @Test fun confirmingARestorePublishesTheRestoredData() = runBlocking {
        enable(AutoBackupFrequency.AFTER_WORKOUT)
        store.update { AutoBackupRules.restoreFinished(AutoBackupRules.restoreStarted(it), true) }
        assertEquals(ManualBackupResult.FAILED, manual { manager.backupNow() }); assertTrue(documents.files.isEmpty())
        assertEquals(ManualBackupResult.WRITTEN, manual { manager.confirmRestored() })
        assertFalse(state.onHold); assertEquals(listOf("LogGym-backup.loggym"), documents.names)
        assertEquals(AutoBackupStatus.UP_TO_DATE, manager.overview.first().status)
    }
}
