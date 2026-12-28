package com.loggym.data.backup.auto

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.data.backup.BackupEngine
import com.loggym.data.backup.BackupFormat
import com.loggym.data.local.FullLibrary
import com.loggym.data.local.BackupRevisionCallback
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.NativeExerciseSeedCallback
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.domain.backup.*
import com.loggym.domain.backup.auto.*
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.time.*

/** S19: o que está no destino precisa ser sempre um backup íntegro, e o estado só pode afirmar o que foi conferido. */
@RunWith(AndroidJUnit4::class)
class AutoBackupPublisherTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "auto-backup-test.db"
    private var now = Instant.parse("2026-01-01T12:00:00Z")
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?) = this
        override fun instant() = now
    }
    private val documents = FakeDocumentStore()
    private val store = InMemoryAutoBackupStore()
    private val preferences = FakeUserPreferences()
    private val coordinator = PersistenceCoordinator()
    private lateinit var db: LogGymDatabase
    private lateinit var engine: BackupEngine
    private lateinit var exercises: ExerciseRepositoryImpl
    private lateinit var publisher: AutoBackupPublisher
    private val state get() = store.value.value

    @Before fun setup() {
        context.deleteDatabase(name); local.deleteRecursively()
        db = Room.databaseBuilder(context, LogGymDatabase::class.java, name)
            .addCallback(BackupRevisionCallback()).addCallback(FullLibrary.Callback()).addCallback(NativeExerciseSeedCallback()).build()
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator)
        process()
    }
    @After fun close() { db.close(); context.deleteDatabase(name); local.deleteRecursively() }

    private val local get() = File(context.noBackupFilesDir, "auto-backup")
    /** Objetos novos sobre os mesmos arquivos: equivale a reabrir o app. */
    private fun process() {
        engine = BackupEngine(context, db, preferences, coordinator, clock, autoBackup = store)
        publisher = AutoBackupPublisher(context, store, engine, BackupRevisionSource(db, preferences), documents, clock, ZoneOffset.UTC)
    }
    private class ProcessDeath : Error()

    private suspend fun configure(kind: DestinationKind, change: (AutoBackupConfig) -> AutoBackupConfig = { it }) {
        val uri = if (kind == DestinationKind.FOLDER) FakeDocumentStore.FOLDER else FILE
        if (kind == DestinationKind.FILE) documents.files[FILE] = FakeDocumentStore.Content("meu.loggym", ByteArray(0))
        val current = BackupRevisionSource(db, preferences).current()
        store.update { AutoBackupRules.reconfigure(it, change(AutoBackupConfig(enabled = true, frequency = AutoBackupFrequency.EVERY_CHANGE,
            destination = AutoBackupDestination(kind, uri, "Destino", "", remote = false), format = BackupFileFormat.LOGGYM)), current) }
    }
    private var created = 0
    private suspend fun edit(): Long = (exercises.createCustom(ExerciseDraft("Exercício ${++created}")) as SaveExerciseResult.Saved).exerciseId
    private suspend fun run(epoch: Long = state.epoch) = publisher.publish(epoch)
    private suspend fun pending() = AutoBackupRules.isPending(state, BackupRevisionSource(db, preferences).current())

    /** Nomes dos exercícios próprios em um arquivo, depois de validá-lo como em uma restauração. */
    private suspend fun contents(bytes: ByteArray?): Int {
        val file = File(context.cacheDir, "conferencia.loggym").apply { writeBytes(requireNotNull(bytes)) }
        return engine.validate(file, java.util.UUID.randomUUID().toString()).customExercises.toInt()
    }
    private val current get() = documents.named("LogGym-backup.loggym")

    @Test fun nothingIsWrittenWhileDisabledUpToDateOrWithoutDestination() = runBlocking {
        assertEquals(PublishOutcome.NotNeeded, run())
        configure(DestinationKind.FOLDER) { it.copy(enabled = false) }
        assertEquals(PublishOutcome.NotNeeded, run())
        assertTrue(documents.log.isEmpty())
        // Manual funciona com o automático desligado.
        assertEquals(PublishOutcome.Published, publisher.publish(manual = true))
        assertEquals(listOf("LogGym-backup.loggym"), documents.names)
        store.update { it.copy(config = it.config.copy(enabled = true)) }
        documents.log.clear()
        assertEquals(PublishOutcome.NotNeeded, run())
        assertTrue(documents.log.isEmpty())
    }

    @Test fun folderKeepsCurrentFileAndLimitedPreviousCopies() = runBlocking {
        configure(DestinationKind.FOLDER)
        repeat(6) { index ->
            now = Instant.parse("2026-01-0${index + 1}T12:00:00Z"); edit()
            assertEquals(PublishOutcome.Published, run())
            assertEquals(index + 1, contents(current))
        }
        assertEquals(listOf("LogGym-backup-2026-01-03-120000.loggym", "LogGym-backup-2026-01-04-120000.loggym",
            "LogGym-backup-2026-01-05-120000.loggym", "LogGym-backup.loggym"), documents.names)
        assertEquals(3, contents(documents.named("LogGym-backup-2026-01-03-120000.loggym")))
        assertEquals(now.toEpochMilli(), state.lastSuccessAt)
        assertFalse(pending()); assertNull(state.publishing)

        store.update { it.copy(config = it.config.copy(previousCopies = 0)) }; edit(); run()
        assertEquals(listOf("LogGym-backup.loggym"), documents.names)
        assertEquals(7, contents(current))
    }

    /** UX-FB-27: trocar o tipo grava de novo sem dado novo; a cópia que existia conserva a extensão e entra na retenção. */
    @Test fun changingTheFolderFormatPublishesAgainAndKeepsTheOldCopy() = runBlocking {
        for (frequency in AutoBackupFrequency.entries) {
            store.value.value = AutoBackupState(); documents.files.clear(); documents.mimeTypes.clear()
            now = Instant.parse("2026-01-01T12:00:00Z")
            configure(DestinationKind.FOLDER) { it.copy(frequency = frequency) }; edit(); publisher.publish(manual = true)
            val old = current; val epoch = state.epoch
            assertFalse("$frequency", pending())
            change(BackupFileFormat.TXT)
            assertTrue("$frequency", pending()); assertEquals(PublishOutcome.Stale, run(epoch))
            assertEquals(PublishOutcome.Published, run())
            assertEquals(listOf("LogGym-backup-2026-01-01-120000.loggym", "LogGym-backup.txt"), documents.names)
            assertArrayEquals(old, documents.named("LogGym-backup-2026-01-01-120000.loggym"))
            assertEquals(contents(old), contents(documents.named("LogGym-backup.txt")))
            assertEquals(listOf("application/octet-stream", "text/plain"), documents.mimeTypes)
            assertFalse("$frequency", pending()); assertFalse(state.republish)
        }
        // Sem cópias anteriores, a antiga só sai depois que a nova foi conferida.
        store.update { it.copy(config = it.config.copy(previousCopies = 0)) }
        change(BackupFileFormat.LOGGYM); documents.log.clear(); run()
        assertEquals(listOf("LogGym-backup.loggym"), documents.names)
        assertTrue(documents.log.indexOfFirst { it.startsWith("delete") } > documents.log.indexOfLast { it.startsWith("sha") })
    }
    private suspend fun change(format: BackupFileFormat) {
        val revision = BackupRevisionSource(db, preferences).current()
        store.update { AutoBackupRules.reconfigure(it, it.config.copy(format = format), revision) }
    }

    @Test fun formatChangeSurvivesFailureAndProcessDeathAtEveryStep() = runBlocking {
        var step = 0
        while (true) {
            store.value.value = AutoBackupState(); documents.files.clear(); documents.before = {}; configure(DestinationKind.FOLDER)
            edit(); run(); change(BackupFileFormat.TXT)
            var seen = 0; var dead = false
            documents.before = { if (dead || seen++ == step) { dead = true; throw ProcessDeath() } }
            val result = runCatching { run() }
            documents.before = {}
            if (!dead) { assertEquals(PublishOutcome.Published, result.getOrThrow()); break }
            assertTrue("passo $step", documents.files.values.any { runCatching { contents(it.bytes) }.getOrDefault(0) == created })
            process(); run()
            assertEquals("passo $step: ${documents.names}", listOf(BackupFileFormat.LOGGYM, BackupFileFormat.TXT),
                documents.names.map { BackupFileFormat.of(it) })
            assertEquals("passo $step", created, contents(documents.named("LogGym-backup.txt")))
            assertFalse("passo $step", pending()); assertFalse(state.republish); step++
        }
        assertTrue(step >= 6)
        for (operation in listOf("create", "write", "sha", "rename")) {
            store.value.value = AutoBackupState(); documents.files.clear(); documents.before = {}; configure(DestinationKind.FOLDER)
            edit(); run(); change(BackupFileFormat.TXT); fail(operation)
            assertEquals(operation, PublishOutcome.Failed(AutoBackupFailure.WRITE_FAILED), run()); documents.before = {}
            assertEquals(operation, created, contents(current)); assertNull(documents.named("LogGym-backup.txt")); assertTrue(operation, pending())
            assertEquals(operation, PublishOutcome.Published, run()); assertFalse(operation, pending()); assertEquals(operation, 2, documents.files.size)
        }
    }

    /** A marca de uma versão anterior não tem o nome final, e concluí-la não atende à troca do tipo. */
    @Test fun interruptedPublicationOfTheOldFormatDoesNotCountAsTheNewOne() = runBlocking {
        configure(DestinationKind.FOLDER); edit()
        documents.before = { if (it == "rename") throw ProcessDeath() }
        assertTrue(runCatching { run() }.exceptionOrNull() is ProcessDeath); documents.before = {}
        val temporary = documents.files.keys.single()
        documents.files["${FakeDocumentStore.FOLDER}/LogGym-backup.loggym"] = documents.files.remove(temporary)!!.copy(name = "LogGym-backup.loggym")
        store.update { it.copy(publishing = it.publishing!!.copy(finalName = null)) }
        change(BackupFileFormat.TXT); process()
        assertEquals(PublishOutcome.Published, run())
        assertEquals(listOf(BackupFileFormat.LOGGYM, BackupFileFormat.TXT), documents.names.map { BackupFileFormat.of(it) })
        assertFalse(state.republish)
    }

    @Test fun goingBackToTheFirstFormatDoesNotClashWithTheAppsOwnCopies() = runBlocking {
        configure(DestinationKind.FOLDER); edit(); run()
        // Uma cópia anterior do app ainda com o nome principal, como após substituir um homônimo.
        store.update { it.copy(previousDocuments = listOf(it.currentDocument!!), currentDocument = null) }
        assertEquals(PublishOutcome.Published, publisher.publish(manual = true))
        assertEquals(2, documents.files.size); assertNotNull(current)
        assertEquals(documents.files.keys, (state.previousDocuments + state.currentDocument).toSet())
    }

    @Test fun bothFormatsCarryTheSameContentAndAreValidatedByIt() = runBlocking {
        configure(DestinationKind.FOLDER); edit(); run(); val loggym = current!!
        change(BackupFileFormat.TXT); run()
        fun rows(bytes: ByteArray) = bytes.toString(Charsets.UTF_8).lines().drop(1).dropLast(2)
        assertEquals(rows(loggym), rows(documents.named("LogGym-backup.txt")!!))
        val text = documents.named("LogGym-backup.txt")!!
        assertTrue(runCatching { contents("texto qualquer".toByteArray()) }.isFailure)
        assertTrue("a extensão não afrouxa a conferência", runCatching { contents(text.copyOf().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }) }.isFailure)
    }

    @Test fun contentWithoutHistoryNeverCarriesWorkouts() = runBlocking {
        configure(DestinationKind.FILE) { it.copy(mode = BackupMode.WITHOUT_HISTORY) }
        edit(); run()
        val header = BackupFormat.read(documents.files.getValue(FILE).bytes.inputStream(), header = {}, row = { assertFalse(it.table.startsWith("session")) })
        assertEquals(BackupMode.WITHOUT_HISTORY, header.mode)
        assertEquals(BackupMode.WITHOUT_HISTORY, state.publishedMode)
    }

    @Test fun localConfigurationIsNeverExported() = runBlocking {
        configure(DestinationKind.FILE); edit(); run()
        val text = documents.files.getValue(FILE).bytes.toString(Charsets.UTF_8)
        listOf("content://", "Destino", "epoch", "backup_revision", "auto_backup").forEach { assertFalse(it, text.contains(it)) }
    }

    /** Uma mudança em qualquer ponto da gravação fica fora do arquivo e, por isso, precisa continuar pendente. */
    @Test fun changesSavedDuringPublicationStayPending() = runBlocking {
        for (kind in DestinationKind.entries) for (point in if (kind == DestinationKind.FILE) listOf("write", "sha") else listOf("create", "write", "rename")) {
            store.value.value = AutoBackupState(); documents.files.clear(); configure(kind); edit()
            val expected = BackupRevisionSource(db, preferences).current()
            var done = false
            documents.before = { if (it == point && !done) { done = true; edit() } }
            assertEquals(PublishOutcome.Published, run())
            assertTrue("$kind/$point", done)
            assertEquals("$kind/$point", expected, state.published)
            assertTrue("$kind/$point", pending())
            documents.before = {}
            assertEquals(PublishOutcome.Published, run())
            assertFalse("$kind/$point", pending())
        }
    }

    @Test fun preferenceChangedDuringPublicationStaysPending() = runBlocking {
        configure(DestinationKind.FILE); run()
        preferences.setRestSoundEnabled(false)
        assertTrue(pending())
        var done = false
        documents.before = { if (it == "write" && !done) { done = true; preferences.setRestSoundEnabled(true) } }
        assertEquals(PublishOutcome.Published, run())
        assertTrue(pending())
    }

    /** Falha comum: o arquivo único volta à última cópia íntegra, e a pendência continua. */
    @Test fun failedRewriteLeavesTheLastGoodCopyInTheFile() = runBlocking {
        configure(DestinationKind.FILE); edit(); run()
        val published = state.published
        edit()
        for (fault in listOf<() -> Unit>({ fail("write") }, { failMidWrite() }, { fail("sha") })) {
            fault()
            assertEquals(PublishOutcome.Failed(AutoBackupFailure.WRITE_FAILED), run())
            assertEquals(1, contents(documents.files.getValue(FILE).bytes))
            assertEquals(published, state.published)
            assertEquals(AutoBackupFailure.WRITE_FAILED, state.failure)
            assertTrue(pending())
        }
        assertEquals(PublishOutcome.Published, run())
        assertEquals(2, contents(documents.files.getValue(FILE).bytes)); assertNull(state.failure)
    }
    private fun fail(operation: String) { var once = true; documents.before = { if (it == operation && once) { once = false; throw IOException("simulada") } }
        // A conferência repete a leitura; para falhar de fato, o provedor precisa lançar exceção, como aqui.
        documents.during = {} }
    private fun failMidWrite() { var once = true; documents.before = {}; documents.during = { if (once) { once = false; throw IOException("simulada") } } }

    /** O destino fica fora do ar no meio da regravação: nada a fazer na hora, mas a próxima execução repara sozinha. */
    @Test fun unreachableDestinationIsRepairedLaterEvenAfterRestart() = runBlocking {
        configure(DestinationKind.FILE); edit(); run(); edit()
        documents.during = { documents.before = { if (it == "write") throw IOException("fora do ar") }; throw IOException("fora do ar") }
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.WRITE_FAILED), run())
        assertNotNull("a marca mantém a necessidade de reparo", state.publishing)
        documents.during = {}; documents.before = {}
        process()
        assertTrue(pending())
        assertEquals(PublishOutcome.Published, run())
        assertEquals(2, contents(documents.files.getValue(FILE).bytes)); assertNull(state.publishing)
    }

    @Test fun processDeathDuringRewriteIsRepairedFromTheLocalCopy() = runBlocking {
        configure(DestinationKind.FILE); edit(); run(); edit()
        documents.during = { documents.before = { throw ProcessDeath() }; throw ProcessDeath() }
        assertTrue(runCatching { run() }.exceptionOrNull() is ProcessDeath)
        assertNotNull(state.publishing)
        documents.during = {}; documents.before = {}
        // O reparo usa a cópia local íntegra antes mesmo de capturar de novo.
        process(); assertEquals(PublishOutcome.Published, run())
        assertEquals(2, contents(documents.files.getValue(FILE).bytes)); assertNull(state.publishing); assertFalse(pending())
    }

    /** Morte do processo em cada operação da pasta: sempre há uma cópia íntegra nela, e reabrir conclui sem sobras nem duplicatas. */
    @Test fun processDeathAtEveryFolderStepKeepsAnIntactCopyAndRecovers() = runBlocking {
        var step = 0
        while (true) {
            store.value.value = AutoBackupState(); documents.files.clear(); documents.before = {}; configure(DestinationKind.FOLDER)
            now = now.plusSeconds(60); edit(); run(); val first = contents(current)
            now = now.plusSeconds(60); edit()
            var seen = 0; var dead = false
            documents.before = { if (dead || seen++ == step) { dead = true; throw ProcessDeath() } }
            val result = runCatching { run() }
            documents.before = {}
            if (!dead) { assertEquals(PublishOutcome.Published, result.getOrThrow()); break }
            assertTrue("passo $step", documents.files.values.filter { it.bytes.isNotEmpty() }
                .any { runCatching { contents(it.bytes) }.getOrDefault(0) >= first })
            process()
            run()
            assertEquals("passo $step", first + 1, contents(current))
            assertFalse("passo $step", pending()); assertNull(state.publishing)
            assertEquals("passo $step: ${documents.names}", 2, documents.files.size)
            assertEquals("passo $step", documents.files.keys, (state.previousDocuments + state.currentDocument).toSet())
            step++
        }
        assertTrue("todas as operações foram exercitadas", step >= 6)
    }

    @Test fun handledFolderFailureAtEveryStepKeepsTheMainFile() = runBlocking {
        for (operation in listOf("create", "write", "sha", "rename")) {
            store.value.value = AutoBackupState(); documents.files.clear(); documents.before = {}; configure(DestinationKind.FOLDER)
            edit(); run(); val first = contents(current); edit(); fail(operation)
            assertEquals(operation, PublishOutcome.Failed(AutoBackupFailure.WRITE_FAILED), run())
            documents.before = {}
            assertEquals(operation, first, contents(current))
            assertEquals(operation, PublishOutcome.Published, run())
            assertEquals(operation, first + 1, contents(current)); assertEquals(2, documents.files.size)
        }
    }

    @Test fun failedPromotionPutsTheCurrentFileBack() = runBlocking {
        configure(DestinationKind.FOLDER); edit(); run(); edit()
        var renames = 0
        documents.before = { if (it == "rename" && ++renames == 2) throw IOException("simulada") }
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.WRITE_FAILED), run())
        assertEquals(1, contents(current)); assertTrue(state.previousDocuments.isEmpty())
        documents.before = {}
        assertEquals(PublishOutcome.Published, run()); assertEquals(2, contents(current)); assertEquals(2, documents.files.size)
    }

    @Test fun contentNotReturnedByTheDestinationIsNotSuccess() = runBlocking {
        configure(DestinationKind.FOLDER); edit(); documents.corrupt = true
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.WRITE_FAILED), run())
        assertNull(state.lastSuccessAt); assertNull(state.published); assertTrue(documents.files.isEmpty())
    }

    @Test fun filesFromOthersAreNeverTouchedWithoutConsent() = runBlocking {
        configure(DestinationKind.FOLDER) { it.copy(previousCopies = 0) }
        val other = "não é do app".toByteArray()
        documents.files["x"] = FakeDocumentStore.Content("LogGym-backup.loggym", other)
        documents.files["y"] = FakeDocumentStore.Content("LogGym-backup-2020-01-01-000000.loggym", other)
        edit()
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.NAME_TAKEN), run())
        assertEquals(2, documents.files.size); assertArrayEquals(other, documents.files.getValue("x").bytes)
        assertFalse("sem insistir até a pessoa decidir", pending())
        val revision = BackupRevisionSource(db, preferences).current()
        store.update { AutoBackupRules.reconfigure(it, it.config.copy(fileName = "Outro"), revision) }
        assertEquals(PublishOutcome.Published, run()); edit(); run()
        assertEquals(listOf("LogGym-backup-2020-01-01-000000.loggym", "LogGym-backup.loggym", "Outro.loggym"), documents.names)
    }

    @Test fun lostAccessStopsAndMissingDestinationIsReported() = runBlocking {
        configure(DestinationKind.FILE); edit(); documents.granted = false
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.ACCESS_LOST), run()); assertFalse(pending())
        assertEquals(AutoBackupStatus.ACCESS_LOST, AutoBackupStatusRules.of(state, null, false, DeviceConditions(true, true, true)))
        documents.granted = true; documents.files.clear(); store.update { it.copy(failure = null) }
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.DESTINATION_MISSING), run()); assertTrue(pending())
    }

    /** UX-FB-44: numa nuvem, "não encontrado" só vale depois de um dia e três tentativas automáticas; até lá, o destino continua. */
    @Test fun aCloudDestinationIsOnlyMissingWhenItStaysMissing() = runBlocking {
        configure(DestinationKind.FILE) { it.copy(destination = it.destination!!.copy(remote = true)) }; edit()
        assertEquals(PublishOutcome.Published, run()); edit()
        val saved = documents.files.toMap(); documents.files.clear()
        repeat(4) {
            assertEquals(PublishOutcome.Failed(AutoBackupFailure.DESTINATION_MISSING), run())
            assertEquals("tentativa $it", AutoBackupFailure.UNAVAILABLE, state.failure); assertTrue(pending()); now = now.plusSeconds(3600)
        }
        assertEquals(4, state.unavailableAttempts); assertFalse(AutoBackupRules.isUnavailableForLong(state))
        now = now.plusSeconds(20 * 3600 + 1); assertEquals(PublishOutcome.Failed(AutoBackupFailure.DESTINATION_MISSING), run())
        assertEquals(AutoBackupFailure.DESTINATION_MISSING, state.failure); assertTrue("continua tentando", pending())
        documents.files += saved
        assertEquals(PublishOutcome.Published, run()); assertNull(state.failure); assertNull(state.unavailableSince); assertEquals(0, state.unavailableAttempts)

        // Pedidos manuais, talvez sem internet, não contam para a confirmação.
        edit(); documents.files.clear()
        repeat(3) { publisher.publish(manual = true); now = now.plusSeconds(24 * 3600) }
        assertEquals(AutoBackupFailure.UNAVAILABLE, state.failure); assertNull(state.unavailableSince)
        // Um dia inteiro com uma tentativa só também não basta.
        run(); now = now.plusSeconds(25 * 3600); run(); assertEquals(AutoBackupFailure.UNAVAILABLE, state.failure)
        run(); assertEquals(AutoBackupFailure.DESTINATION_MISSING, state.failure)
    }

    @Test fun theLastProblemSaysTheCauseWithoutExposingTheDestination() = runBlocking {
        configure(DestinationKind.FILE); edit()
        documents.before = { if (it == "write") throw IOException("falha em $FILE") }
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.WRITE_FAILED), run())
        val problem = state.problem!!
        assertEquals(AutoBackupStep.WRITE, problem.step); assertEquals("IOException", problem.error); assertTrue(problem.hadPermission); assertEquals(now.toEpochMilli(), problem.at)
        assertFalse("$problem", FILE in problem.toString() || "meu.loggym" in problem.toString())
        documents.before = {}; documents.granted = false; run()
        assertEquals(AutoBackupStep.ACCESS to false, state.problem!!.let { it.step to it.hadPermission })
        documents.granted = true; store.update { it.copy(failure = null) }; assertEquals(PublishOutcome.Published, run())
        assertNotNull("continua disponível para relatar", state.problem)
    }

    /** Trocar destino, desligar ou restaurar com um trabalho parado em cada operação. */
    @Test fun staleWorkNeverRecordsSuccessNorStartsAnotherFile() = runBlocking {
        val changes = mapOf<String, (AutoBackupState) -> AutoBackupState>(
            "desligar" to { AutoBackupRules.reconfigure(it, it.config.copy(enabled = false), it.published ?: ZERO) },
            "trocar destino" to { AutoBackupRules.reconfigure(it, it.config.copy(destination = it.config.destination!!.copy(uri = "content://outro")), ZERO) },
            "restaurar" to { AutoBackupRules.restoreStarted(it) })
        for ((label, change) in changes) for (kind in DestinationKind.entries) for (point in listOf("access", "create", "write", "sha", "rename")) {
            if (kind == DestinationKind.FILE && point in setOf("create", "rename")) continue
            documents.before = {}; documents.files.clear(); store.value.value = AutoBackupState(); configure(kind); edit(); run(); edit()
            val published = state.published; val epoch = state.epoch
            val before = documents.files.mapValues { it.value.bytes.toList() }
            var done = false
            documents.before = { if (it == point && !done) { done = true; store.update(change) } }
            val where = "$label/$kind/$point"
            assertEquals(where, PublishOutcome.Stale, run(epoch))
            assertTrue(where, done)
            if (label == "trocar destino") assertNull(where, state.published) else assertEquals(where, published, state.published)
            assertNull(where, state.failure); assertNull(where, state.publishing)
            if (point == "access" || (kind == DestinationKind.FOLDER && point in setOf("create", "write", "sha")))
                assertEquals("$where não altera o destino", before, documents.files.mapValues { it.value.bytes.toList() })
            // Regravação já iniciada termina: parar no meio deixaria um arquivo inutilizável.
            documents.files.values.forEach { assertTrue(where, contents(it.bytes) > 0) }
            documents.before = {}
            assertEquals(where, PublishOutcome.Stale, run(epoch))
        }
    }

    @Test fun restoringPausesUntilConfirmedAndRollbackResumes() = runBlocking {
        configure(DestinationKind.FILE); edit(); run()
        val token = java.util.UUID.randomUUID().toString()
        suspend fun import() = engine.file(token, "import").writeBytes(documents.files.getValue(FILE).bytes)
        val published = documents.files.getValue(FILE).bytes

        edit(); import(); engine.checkpoint = { if (it == "room_applied") { assertTrue(state.restoring); throw IOException("simulada") } }
        assertFalse(engine.restore(token)); engine.checkpoint = {}
        assertFalse(state.onHold); assertTrue("a alteração anterior continua pendente", pending())

        import(); assertTrue(engine.restore(token))
        assertTrue(state.confirmRestored); assertFalse(pending())
        assertEquals(PublishOutcome.NotNeeded, run()); assertEquals(PublishOutcome.NotNeeded, publisher.publish(manual = true))
        assertArrayEquals(published, documents.files.getValue(FILE).bytes)
        // Uma segunda restauração desfeita não apaga a confirmação que faltava.
        import(); engine.checkpoint = { if (it == "room_applied") throw IOException("simulada") }
        assertFalse(engine.restore(token)); assertTrue(state.confirmRestored)
    }

    @Test fun interruptedRestoreIsDecidedByTheRecovery() = runBlocking {
        for ((point, replaced) in listOf("room_applied" to false, "committed" to true)) {
            store.value.value = AutoBackupState(); configure(DestinationKind.FILE); edit(); run()
            val token = java.util.UUID.randomUUID().toString()
            engine.file(token, "import").writeBytes(documents.files.getValue(FILE).bytes)
            engine.checkpoint = { if (it == point) throw ProcessDeath() }
            assertTrue(runCatching { engine.restore(token) }.exceptionOrNull() is ProcessDeath)
            assertTrue(state.restoring)
            process()
            // O próprio trabalho sem tela recupera antes de decidir se pode gravar.
            run()
            assertFalse(state.restoring); assertEquals(point, replaced, state.confirmRestored)
            assertEquals(PersistencePhase.READY, coordinator.phase.value)
        }
    }

    /** A leitura automática não segura as gravações: editar no meio dela termina na hora e só faz a leitura ser refeita. */
    @Test fun automaticCaptureNeverMakesAnEditWait() = runBlocking {
        configure(DestinationKind.FILE); edit()
        var reads = 0
        engine.checkpoint = { if (it == "optimistic_read" && ++reads == 1) runBlocking { withTimeout(2_000) { edit() } } }
        assertEquals(PublishOutcome.Published, run())
        assertEquals("a primeira leitura foi descartada", 2, reads)
        assertEquals(2, contents(documents.files.getValue(FILE).bytes)); assertFalse(pending())
    }

    @Test fun editsThatNeverStopPostponeInsteadOfBlocking() = runBlocking {
        configure(DestinationKind.FILE); edit(); run(); edit()
        val before = documents.files.getValue(FILE).bytes
        engine.checkpoint = { if (it == "optimistic_read") runBlocking { withTimeout(2_000) { edit() } } }
        assertEquals(PublishOutcome.Busy, run())
        assertArrayEquals(before, documents.files.getValue(FILE).bytes); assertTrue(pending()); assertNull(state.failure)
        engine.checkpoint = {}
        assertEquals(PublishOutcome.Published, run()); assertEquals(created, contents(documents.files.getValue(FILE).bytes))
    }

    /** O automático não pede que o editor salve nem muda a fase; o manual salva e recusa valor inválido. */
    @Test fun automaticCaptureDoesNotDisturbAnOpenEditor() = runBlocking {
        configure(DestinationKind.FILE); edit()
        engine.recover() // com a tela aberta, a recuperação já ocorreu
        var prepared = 0
        val editor = coordinator.register { prepared++; throw PreparationException(PreparationFailure.INVALID_INPUT) }
        val phases = mutableListOf<PersistencePhase>()
        val watcher = launch(Dispatchers.Unconfined) { coordinator.phase.collect { phases += it } }
        assertEquals(PublishOutcome.Published, run())
        assertEquals(0, prepared); assertEquals(listOf(PersistencePhase.READY), phases)
        assertEquals(PublishOutcome.Failed(AutoBackupFailure.INVALID_INPUT), publisher.publish(manual = true))
        assertEquals(1, prepared); assertNull("não é uma falha do destino", state.failure)
        watcher.cancel(); editor.close()
    }

    private companion object {
        const val FILE = "content://arquivo"
        val ZERO = BackupRevision(0, 0, 0, "")
    }

    /** Limpar histórico não pode trocar a última cópia por uma vazia sem a pessoa confirmar. */
    @Test fun clearedHistoryKeepsTheLastCopyUntilConfirmed() = runBlocking {
        val plans = com.loggym.data.repository.PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        val sessions = com.loggym.data.repository.SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences, coordinator, autoBackup = store)
        val plan = plans.createPlan("Plano"); plans.setActivePlan(plan); val workout = plans.addWorkout(plan, "A")
        plans.addExerciseToWorkout(workout, edit(), com.loggym.domain.model.InputRules.DEFAULT_TARGET)
        sessions.startSession(workout); val draft = sessions.observeDraft().first()!!
        sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, com.loggym.domain.logic.SetValues(10.0, 8), true); sessions.finishSession(draft.id)
        configure(DestinationKind.FILE); run()
        suspend fun workouts(): Long { val file = File(context.cacheDir, "conferencia.loggym").apply { writeBytes(documents.files.getValue(FILE).bytes) }
            return engine.validate(file, java.util.UUID.randomUUID().toString()).sessions }
        assertEquals(1L, workouts())

        assertEquals(1, sessions.clearHistory())
        assertEquals(PublishOutcome.NotNeeded, run()); assertEquals(PublishOutcome.NotNeeded, publisher.publish(manual = true)); assertEquals(1L, workouts())
        store.update { it.copy(confirmRestored = false, published = null) }
        run(); assertEquals(0L, workouts())
    }
}
