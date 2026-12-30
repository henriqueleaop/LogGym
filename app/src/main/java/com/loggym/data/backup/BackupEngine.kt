package com.loggym.data.backup

import android.content.Context
import android.util.AtomicFile
import androidx.room.Room
import androidx.room.withTransaction
import com.loggym.data.local.LogGymDatabase
import com.loggym.domain.backup.*
import com.loggym.domain.backup.auto.AutoBackupRules
import com.loggym.domain.backup.auto.AutoBackupStore
import com.loggym.domain.backup.auto.BackupRevision
import com.loggym.domain.backup.auto.NoAutoBackupStore
import com.loggym.domain.logic.NativeMuscleGroupNames
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.UserSettings
import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder
import com.loggym.domain.repository.DraftTimerStore
import com.loggym.domain.repository.NoOpDraftTimerStore
import com.loggym.domain.repository.PersistedPreferences
import com.loggym.domain.repository.UserPreferencesRepository
import com.loggym.domain.rest.NoOpRestTimerController
import com.loggym.domain.rest.RestTimerController
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Leituras descartadas seguidas antes de desistir até a próxima tentativa do backup automático. */
private const val OPTIMISTIC_ATTEMPTS = 3


/** Apenas arquivos privados gerados localmente são usados pelo journal. Nunca caminhos do backup. */
@Singleton
class BackupEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: LogGymDatabase,
    private val preferences: UserPreferencesRepository,
    private val coordinator: PersistenceCoordinator,
    private val clock: Clock,
    private val draftTimerStore: DraftTimerStore = NoOpDraftTimerStore,
    private val restTimerController: RestTimerController = NoOpRestTimerController,
    private val autoBackup: AutoBackupStore = NoAutoBackupStore,
    private val nativeGroupNames: NativeMuscleGroupNames = NativeMuscleGroupNames { it.key },
) {
    private var bootstrapped = false
    private val recovery = Mutex()
    internal var checkpoint: (String) -> Unit = {}
    private val directory get() = File(context.noBackupFilesDir, "loggym-backup").apply { check(isDirectory || mkdirs()) }
    internal fun file(token: String, suffix: String): File {
        require(UUID.fromString(token).toString() == token)
        require(suffix in setOf("export", "import", "undo"))
        return File(directory, "$token.$suffix")
    }
    private val db get() = database.openHelper.writableDatabase
    internal fun hash(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) { val n = input.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
    /** Devolve a revisão lida na mesma transação dos dados gravados em [file]. */
    private suspend fun snapshot(file: File, mode: BackupMode, undo: Boolean = false): BackupRevision =
        database.withTransaction {
            val settings = preferences.snapshot()
            val revision = currentRevision(settings.settings)
            write(file, mode, settings, undo)
            revision
        }
    private fun write(file: File, mode: BackupMode, settings: com.loggym.domain.repository.PersistedPreferences, undo: Boolean) {
        val header = BackupHeader(magic = if (undo) "LOGGYM_UNDO" else "LOGGYM_BACKUP", mode = mode,
            createdAt = clock.millis(), catalog = BackupFormat.catalog, floors = BackupData.floors(db),
            preferences = BackupPreferences(settings.settings.themeMode.key, settings.settings.prefillEnabled,
                restSoundEnabled = settings.settings.restSoundEnabled, weekStart = settings.settings.weekStart.key,
                workoutOrder = settings.settings.workoutOrder.key, muscleClassification = settings.settings.muscleClassification.key,
                mirrorSidesEnabled = settings.settings.mirrorSidesEnabled),
            previousOnboarding = if (undo) settings.onboardingCompleted else null)
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try {
            BackupFormat.write(stream, header, BackupData.rows(db, mode))
            stream.fd.sync()
            atomic.finishWrite(stream)
        } catch (error: Throwable) { atomic.failWrite(stream); throw error }
    }
    /**
     * S19: cópia do que já está salvo sem segurar transação nem o mutex global, para não atrasar a edição. Os gatilhos
     * contam toda gravação nas tabelas exportadas: se a revisão (e a geração) for a mesma antes e depois da leitura,
     * nenhuma gravação foi confirmada no meio e o arquivo corresponde exatamente a ela. Se mudou, a leitura é descartada.
     */
    private suspend fun optimisticSnapshot(file: File, mode: BackupMode): BackupRevision {
        repeat(OPTIMISTIC_ATTEMPTS) {
            val (generation, settings, revision) = coordinator.readCommitted {
                val settings = preferences.snapshot()
                Triple(coordinator.generation.value, settings, currentRevision(settings.settings))
            }
            // Cada tentativa começa do zero: não depende de renomear por cima da anterior.
            withContext(Dispatchers.IO) { file.delete(); write(file, mode, settings, undo = false); checkpoint("optimistic_read") }
            val unchanged = coordinator.readCommitted {
                coordinator.generation.value == generation && currentRevision(preferences.snapshot().settings) == revision
            }
            if (unchanged) return revision
        }
        file.delete()
        // Sem uma pausa nas gravações, tenta mais tarde em vez de travar a edição.
        throw PersistenceBusyException()
    }
    private suspend fun currentRevision(settings: UserSettings): BackupRevision =
        (database.backupRevisionDao().get() ?: com.loggym.data.local.entity.BackupRevisionEntity()).toRevision(settings)
    /** Arquivo completo e conferido, com a revisão exata do que contém. */
    data class Captured(val file: File, val sha256: String, val revision: BackupRevision)
    /**
     * S19: captura para o destino automático. Sem [flushEditors], lê só o que já está salvo e não interrompe o treino;
     * com ele (backup manual), salva antes o que está na tela. A validação ocorre fora do bloqueio.
     */
    suspend fun captureForDestination(target: File, mode: BackupMode, flushEditors: Boolean): Captured {
        val revision = if (flushEditors) coordinator.capture { snapshot(target, mode) }
            else optimisticSnapshot(target, mode)
        try { validate(target, UUID.randomUUID().toString()) } catch (error: Throwable) { target.delete(); throw error }
        return Captured(target, hash(target), revision)
    }
    suspend fun export(token: String, mode: BackupMode): File = coordinator.capture {
        val destination = file(token, "export")
        try {
            snapshot(destination, mode)
            // A mesma validação usada na importação precede a publicação do arquivo.
            validate(destination, token)
            destination
        } catch (error: Throwable) { destination.delete(); throw error }
    }
    suspend fun validate(source: File, token: String): BackupSummary {
        val name = "validation-${UUID.randomUUID()}.db"
        val staging = Room.databaseBuilder(context, LogGymDatabase::class.java, name).build()
        try {
            return staging.withTransaction {
                val sql = staging.openHelper.writableDatabase
                val header = source.inputStream().use { input ->
                    BackupData.import(sql, input)
                }
                BackupData.validate(sql, header, token, nativeGroupNames)
            }
        } finally { staging.close(); context.deleteDatabase(name) }
    }
    /** Grava as preferências do arquivo e confere o resultado. Arquivo anterior à v8 mantém o som do descanso do aparelho; sem dia de início da semana ou ordem dos treinos, vale o padrão. */
    private suspend fun replacePreferences(header: BackupHeader, undo: Boolean) {
        val source = header.preferences
        val target = PersistedPreferences(
            UserSettings(ThemeMode.fromKey(source.theme), source.prefillEnabled,
                source.restSoundEnabled ?: preferences.snapshot().settings.restSoundEnabled,
                WeekStart.fromKey(source.weekStart), WorkoutOrder.fromKey(source.workoutOrder),
                com.loggym.domain.model.MuscleClassification.fromKey(source.muscleClassification), source.mirrorSidesEnabled ?: true),
            if (undo) requireNotNull(header.previousOnboarding) else true)
        preferences.replace(target)
        check(preferences.snapshot() == target)
    }

    /** Retorna false após reversão bem-sucedida; falha de recuperação mantém a aplicação bloqueada. */
    suspend fun restore(token: String): Boolean {
        val source = file(token, "import")
        validate(source, token)
        // Durável antes de tocar nos dados: nenhum envio automático em andamento pode publicar a base em troca.
        autoBackup.update(AutoBackupRules::restoreStarted)
        var replaced: Boolean? = null
        try {
            return replace(token, source).also { replaced = it }
        } finally {
            // Bloqueado = reversão incompleta: a suspensão continua até a recuperação decidir o resultado.
            if (coordinator.phase.value != PersistencePhase.BLOCKED) withContext(NonCancellable) {
                autoBackup.update { AutoBackupRules.restoreFinished(it, replaced == true) }
            }
        }
    }
    private suspend fun replace(token: String, source: File): Boolean {
        return coordinator.restore {
            check(journal() == null) { "Conclua a recuperação anterior antes de restaurar outro arquivo" }
            val undo = file(token, "undo")
            try {
                snapshot(undo, BackupMode.FULL, undo = true)
                val undoHash = hash(undo)
                checkpoint("undo_durable")
                val header = database.withTransaction {
                    check(journal() == null) { "Recuperação anterior pendente" }
                    val previous = BackupData.floors(db)
                    BackupData.clearBusiness(db)
                    val imported = source.inputStream().use { input ->
                        BackupData.import(db, input)
                    }
                    BackupData.startPlanVersions(db, imported)
                    BackupData.restoreFloors(db, imported.floors, previous)
                    // S16: backup de catálogo anterior recebe os nativos/metadados vigentes dentro da mesma transação.
                    com.loggym.data.local.NativeCatalogSync.sync(db)
                    db.execSQL("INSERT INTO restore_journal(id,operation_id,undo_sha256,phase,protocol_version) VALUES (1,?,?,?,1)",
                        arrayOf(token, undoHash, "APPLYING"))
                    imported
                }
                checkpoint("room_applied")
                replacePreferences(header, undo = false)
                checkpoint("preferences_applied")
                database.withTransaction { db.execSQL("UPDATE restore_journal SET phase='COMMITTED' WHERE id=1") }
                checkpoint("committed")
                cleanup()
                true
            } catch (error: Exception) {
                // Cancelamento também deve concluir a reversão antes de liberar o estado normal.
                withContext(NonCancellable) {
                    val entry = journal()
                    check(entry == null || entry.token == token) { "Outra recuperação está pendente" }
                    if (entry?.phase == "APPLYING") rollback(entry)
                    if (entry?.phase == "COMMITTED") { cleanup(); true }
                    else { cleanup(); undo.delete(); false }
                }
            }
        }
    }
    private data class Journal(val token: String, val hash: String, val phase: String)
    private fun journal(): Journal? = db.query("SELECT * FROM restore_journal WHERE id=1").use { c ->
        if (!c.moveToFirst()) null else {
            check(c.getInt(c.getColumnIndexOrThrow("protocol_version")) == 1)
            Journal(c.getString(c.getColumnIndexOrThrow("operation_id")), c.getString(c.getColumnIndexOrThrow("undo_sha256")), c.getString(c.getColumnIndexOrThrow("phase")))
        }
    }
    private suspend fun rollback(entry: Journal) {
        val previous = file(entry.token, "undo")
        check(previous.isFile && hash(previous) == entry.hash) { "Cópia de recuperação indisponível" }
        val header = database.withTransaction {
            val floors = BackupData.floors(db)
            BackupData.clearBusiness(db)
            val old = FileInputStream(previous).use { input ->
                BackupData.import(db, input, internal = true)
            }
            BackupData.startPlanVersions(db, old)
            BackupData.restoreFloors(db, old.floors, floors)
            old
        }
        checkpoint("rollback_room")
        replacePreferences(header, undo = true)
        checkpoint("rollback_preferences")
        database.withTransaction { db.execSQL("UPDATE restore_journal SET phase='ROLLED_BACK' WHERE id=1") }
        cleanup()
    }
    private suspend fun cleanup() {
        val entry = journal() ?: return
        check(entry.phase in setOf("COMMITTED", "ROLLED_BACK"))
        if (entry.phase == "COMMITTED") {
            // Invalida o cronômetro local do rascunho e qualquer notificação de descanso pendente após restauração.
            draftTimerStore.clearAll()
            restTimerController.onRestCleared(null)
        }
        // O estado final é durável; a falta do undo após esse ponto é segura.
        if (file(entry.token, "undo").exists() && !file(entry.token, "undo").delete()) return
        file(entry.token, "import").delete()
        database.withTransaction { db.execSQL("DELETE FROM restore_journal WHERE id=1") }
    }
    /**
     * Única por processo: a tela e o backup automático (que pode rodar sem tela) chamam aqui. Depois de concluída, só
     * repete se houver restauração pendente ou persistência bloqueada, para não interromper telas já abertas.
     */
    suspend fun recover() = recovery.withLock {
        val idle = coordinator.phase.value !in setOf(PersistencePhase.BLOCKED, PersistencePhase.RESTORING, PersistencePhase.RECOVERING)
        if (!bootstrapped || !idle || journal() != null) recoverNow()
    }
    private suspend fun recoverNow() {
        // Sem journal, uma restauração interrompida pode ter sido concluída: na dúvida, pede confirmação.
        var replaced = true
        coordinator.recover { replaced = recoverFiles() ?: true }
        autoBackup.update { if (it.restoring) AutoBackupRules.restoreFinished(it, replaced) else it }
    }
    /** Nulo quando não havia restauração pendente; senão, se os dados importados foram mantidos. */
    private suspend fun recoverFiles(): Boolean? {
        val pending = journal()
        pending?.let { entry -> when (entry.phase) {
            "APPLYING" -> rollback(entry)
            "COMMITTED", "ROLLED_BACK" -> cleanup()
            else -> error("Estado de recuperação desconhecido")
        } }
        if (!bootstrapped && journal() == null) {
            // Sem journal, nenhum arquivo antigo pode participar de uma recuperação.
            // A transferência externa é reiniciada após morte do processo, nunca retomada.
            directory.listFiles()?.forEach { candidate ->
                val base = candidate.name.substringBefore('.')
                if (runCatching { UUID.fromString(base).toString() == base }.getOrDefault(false)) candidate.delete()
            }
        }
        bootstrapped = true
        return pending?.let { it.phase == "COMMITTED" }
    }
}
