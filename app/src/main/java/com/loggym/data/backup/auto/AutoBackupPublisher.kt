package com.loggym.data.backup.auto

import android.content.Context
import com.loggym.data.backup.BackupEngine
import com.loggym.data.backup.BackupFormat
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.PersistenceBusyException
import com.loggym.domain.backup.PreparationException
import com.loggym.domain.backup.auto.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/** O armazenamento do Android acrescenta `.txt` a um documento de texto cujo nome não termina assim. */
internal fun temporaryName(fileName: String, format: BackupFileFormat) = when (format) {
    BackupFileFormat.LOGGYM -> fileName + format.extension + TEMPORARY
    BackupFileFormat.TXT -> fileName + TEMPORARY + format.extension
}

private const val TEMPORARY = ".tmp"

/** Nome principal reservado pela gravação; nulo em arquivo único. */
private val PendingPublication.target get() = finalName ?: temporaryName?.removeSuffix(TEMPORARY)

sealed interface PublishOutcome {
    data object Published : PublishOutcome
    /** Nada a fazer: em dia, desligado ou suspenso. */
    data object NotNeeded : PublishOutcome
    /** O destino mudou, o automático foi desligado ou houve restauração depois que o trabalho foi criado. */
    data object Stale : PublishOutcome
    data class Failed(val failure: AutoBackupFailure) : PublishOutcome
    /** Persistência ocupada (restauração, recuperação): tentar de novo. */
    data object Busy : PublishOutcome
}

/**
 * S19: grava uma cópia completa no destino, uma por vez. A época é conferida antes de capturar, ao reservar a gravação,
 * antes de promover o arquivo e ao registrar o sucesso. Depois que uma regravação começa, ela termina mesmo se a época
 * mudar (o conteúdo é íntegro, e parar no meio estragaria o arquivo), mas não é registrada como sucesso.
 */
@Singleton
class AutoBackupPublisher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: AutoBackupStore,
    private val engine: BackupEngine,
    private val revisions: BackupRevisionSource,
    private val documents: DocumentStore,
    private val clock: Clock,
    private val zone: ZoneId,
) {
    private class StaleWork : RuntimeException()

    /** Etapa em curso, só para o diagnóstico; muda dentro do [mutex]. */
    private var step = AutoBackupStep.ACCESS

    private val mutex = Mutex()
    private val active = MutableStateFlow(false)
    val running = active.asStateFlow()

    /** Fora da pasta da S5, cuja limpeza na inicialização apaga arquivos sem restauração pendente. */
    private val directory = File(context.noBackupFilesDir, "auto-backup")
    private val next get() = File(directory.apply { check(isDirectory || mkdirs()) }, "next.loggym")
    /** Última cópia conferida de um destino: permite refazer o arquivo se uma regravação falhar. */
    private fun last(destination: AutoBackupDestination) =
        File(directory, "last-${BackupFormat.sha(destination.uri.toByteArray()).take(16)}.loggym")

    /** [epoch] nula e [manual]: pedido direto da pessoa, que grava mesmo em dia e salva antes o que está na tela. */
    suspend fun publish(epoch: Long? = null, manual: Boolean = false): PublishOutcome = mutex.withLock {
        active.value = true
        try { attempt(epoch, manual) } finally { active.value = false }
    }

    private suspend fun attempt(requested: Long?, manual: Boolean): PublishOutcome {
        var epoch = requested ?: 0
        return try {
            engine.recover()
            val state = store.state.first()
            epoch = requested ?: state.epoch
            if (state.epoch != epoch) return PublishOutcome.Stale
            if (state.config.destination == null || state.onHold) return PublishOutcome.NotNeeded
            if (!manual && !AutoBackupRules.isPending(state, revisions.current())) return PublishOutcome.NotNeeded
            updateCurrent(epoch) { it.copy(lastAttemptAt = clock.millis()) }
            publishTo(state.config.destination, epoch, manual)
            PublishOutcome.Published
        } catch (_: StaleWork) {
            PublishOutcome.Stale
        } catch (_: PersistenceBusyException) {
            PublishOutcome.Busy
        } catch (_: PreparationException) {
            PublishOutcome.Failed(AutoBackupFailure.INVALID_INPUT)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            val failure = (error as? DestinationException)?.failure ?: AutoBackupFailure.WRITE_FAILED
            val problem = store.state.first().config.destination?.let { problem(it, failure, error) }
            store.update { if (it.epoch != epoch) it else if (problem == null) it.copy(failure = failure) else AutoBackupRules.failed(it, problem, counts = !manual) }
            PublishOutcome.Failed(failure)
        }
    }

    private fun problem(destination: AutoBackupDestination, failure: AutoBackupFailure, error: Exception) = AutoBackupProblem(clock.millis(), step, failure,
        generateSequence<Throwable>(error) { it.cause }.take(4).filterNot { it is DestinationException }.map { it.javaClass.simpleName }.distinct().joinToString(" < "),
        documents.hasPermission(destination.uri), context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty())

    private suspend fun publishTo(destination: AutoBackupDestination, epoch: Long, manual: Boolean) {
        step = AutoBackupStep.ACCESS
        documents.requireAccess(destination.kind, destination.uri)
        if (store.state.first().publishing != null) {
            step = AutoBackupStep.REPAIR
            when (destination.kind) {
                DestinationKind.FILE -> repairFile(destination, epoch)
                DestinationKind.FOLDER -> repairFolder(destination, epoch)
            }
            // A gravação interrompida pode já conter os dados atuais.
            if (!manual && !AutoBackupRules.isPending(current(epoch), revisions.current())) return
        }
        step = AutoBackupStep.PREPARE
        val mode = current(epoch).config.mode
        val captured = engine.captureForDestination(next, mode, flushEditors = manual)
        currentCoroutineContext().ensureActive()
        val pending = PendingPublication(captured.sha256, captured.revision, mode)
        step = AutoBackupStep.WRITE
        when (destination.kind) {
            DestinationKind.FILE -> publishFile(destination, epoch, pending)
            DestinationKind.FOLDER -> publishFolder(destination, epoch, pending)
        }
        cleanLocal(destination)
    }

    // Arquivo único

    private suspend fun publishFile(destination: AutoBackupDestination, epoch: Long, pending: PendingPublication) {
        updateCurrent(epoch) { it.copy(publishing = pending) }
        withContext(NonCancellable) {
            try { writeVerified(destination.uri, next, pending.sha256) } catch (error: Exception) {
                restoreLast(destination)
                throw error
            }
            keepAsLast(destination)
            complete(destination, epoch, pending)
        }
    }

    /** Devolve ao destino a última cópia íntegra. Se também falhar, a marca de gravação continua e a próxima execução repara. */
    private suspend fun restoreLast(destination: AutoBackupDestination) {
        val copy = last(destination).takeIf { it.isFile } ?: return
        val restored = try { writeVerified(destination.uri, copy, engine.hash(copy)); true }
            catch (error: CancellationException) { throw error } catch (_: Exception) { false }
        if (restored) updateSame(destination) { it.copy(publishing = null) }
    }

    /** A gravação anterior não terminou de ser confirmada: conclui se o arquivo está íntegro; senão, refaz com a cópia local. */
    private suspend fun repairFile(destination: AutoBackupDestination, epoch: Long) = withContext(NonCancellable) {
        val pending = current(epoch).publishing ?: return@withContext
        val stored = documents.sha256(destination.uri) ?: throw DestinationException(AutoBackupFailure.DESTINATION_MISSING)
        val copy = next.takeIf { it.isFile && engine.hash(it) == pending.sha256 }
        when {
            stored == pending.sha256 -> { if (copy != null) keepAsLast(destination); complete(destination, epoch, pending) }
            copy != null -> {
                writeVerified(destination.uri, copy, pending.sha256)
                keepAsLast(destination)
                complete(destination, epoch, pending)
            }
            else -> last(destination).takeIf { it.isFile }?.let { writeVerified(destination.uri, it, engine.hash(it)); updateSame(destination) { s -> s.copy(publishing = null) } }
        }
    }

    // Pasta

    private suspend fun publishFolder(destination: AutoBackupDestination, epoch: Long, captured: PendingPublication) {
        val folder = destination.uri
        val format = current(epoch).config.format
        val finalName = current(epoch).config.fullName
        val temporaryName = temporaryName(current(epoch).config.fileName, format)
        val children = releaseName(destination, epoch, finalName, documents.children(folder))
        val state = current(epoch)
        // Nome exclusivo do app: só pode ser sobra de uma gravação interrompida.
        children.filter { it.name == temporaryName }.forEach { documents.delete(it.uri) }
        val existing = children.firstOrNull { it.uri == state.currentDocument }
        if (children.any { it.name == finalName && it.uri != existing?.uri }) throw DestinationException(AutoBackupFailure.NAME_TAKEN)
        val pending = captured.copy(temporaryName = temporaryName, finalName = finalName,
            previousName = existing?.let { previousName(state, it.name, children.mapTo(HashSet()) { child -> child.name }) })
        updateCurrent(epoch) { it.copy(publishing = pending) }
        var temporary: StoredDocument? = null
        try {
            temporary = documents.create(folder, temporaryName, format.mimeType)
            writeVerified(temporary.uri, next, pending.sha256)
            currentCoroutineContext().ensureActive()
            current(epoch)
        } catch (error: Throwable) {
            // Nada foi promovido: o arquivo atual continua intacto.
            withContext(NonCancellable) {
                val removed = temporary == null || runCatching { documents.delete(temporary.uri) }.isSuccess
                if (removed) updateSame(destination) { it.copy(publishing = null) }
            }
            throw error
        }
        withContext(NonCancellable) {
            promote(destination, temporary, existing, finalName, pending)
            keepAsLast(destination)
            try { complete(destination, epoch, pending) } finally { prune(destination) }
        }
    }

    /** Uma cópia anterior do app pode ainda ter o nome principal, depois de idas e vindas entre os tipos: ganha o nome datado. */
    private suspend fun releaseName(destination: AutoBackupDestination, epoch: Long, finalName: String,
        children: List<StoredDocument>): List<StoredDocument> {
        val state = current(epoch)
        val holder = children.firstOrNull { it.name == finalName && it.uri in state.previousDocuments } ?: return children
        return withContext(NonCancellable) {
            val renamed = documents.rename(holder.uri, previousName(state, holder.name, children.mapTo(HashSet()) { it.name }))
            updateSame(destination) { it.copy(previousDocuments = it.previousDocuments.map { uri -> if (uri == holder.uri) renamed.uri else uri }) }
            children.map { if (it.uri == holder.uri) renamed else it }
        }
    }

    private suspend fun promote(destination: AutoBackupDestination, temporary: StoredDocument, existing: StoredDocument?,
        finalName: String, pending: PendingPublication) {
        val previous = existing?.let { documents.rename(it.uri, requireNotNull(pending.previousName)) }
        if (previous != null) updateSame(destination) { it.copy(currentDocument = null, previousDocuments = it.previousDocuments + previous.uri) }
        val promoted = try {
            documents.rename(temporary.uri, finalName).also { if (it.name != finalName) throw java.io.IOException("Nome recusado pelo destino") }
        } catch (error: Exception) {
            // Volta o arquivo anterior ao nome principal. Se não der, ele continua íntegro com o nome datado, e a marca permanece.
            if (previous != null) runCatching { documents.rename(previous.uri, existing.name) }.onSuccess { back ->
                updateSame(destination) { it.copy(currentDocument = back.uri, previousDocuments = it.previousDocuments - previous.uri) }
            }
            throw error
        }
        updateSame(destination) { it.copy(currentDocument = promoted.uri) }
    }

    /** Localiza pelos nomes reservados na marca, porque renomear pode mudar o endereço antes de ele ser registrado. */
    private suspend fun repairFolder(destination: AutoBackupDestination, epoch: Long) = withContext(NonCancellable) {
        val state = current(epoch)
        val pending = state.publishing ?: return@withContext
        val temporaryName = pending.temporaryName ?: return@withContext
        val finalName = requireNotNull(pending.target)
        val children = documents.children(destination.uri)
        val promoted = children.firstOrNull { it.name == finalName }
        val previous = children.firstOrNull { it.name == pending.previousName }
        val completed = promoted != null && documents.sha256(promoted.uri) == pending.sha256
        val known = state.previousDocuments.filter { uri -> children.any { it.uri == uri } }
        when {
            completed -> {
                val copies = if (previous != null && previous.uri !in known) known + previous.uri else known
                updateSame(destination) { it.copy(currentDocument = promoted.uri, previousDocuments = copies) }
            }
            promoted == null && previous != null -> {
                // Antes da promoção, este arquivo podia ser do outro tipo: volta com a extensão que tinha.
                val back = documents.rename(previous.uri, BackupFileFormat.baseName(finalName) + (BackupFileFormat.of(previous.name)?.extension ?: ""))
                updateSame(destination) { it.copy(currentDocument = back.uri, previousDocuments = known - previous.uri) }
            }
        }
        children.firstOrNull { it.name == temporaryName }?.let { documents.delete(it.uri) }
        if (completed) complete(destination, epoch, pending) else updateSame(destination) { it.copy(publishing = null) }
    }

    /** Remove só cópias criadas ou adotadas pelo app, começando pela mais antiga. O que não puder ser apagado fica para a próxima vez. */
    private suspend fun prune(destination: AutoBackupDestination) {
        val state = store.state.first()
        if (state.config.destination?.uri != destination.uri) return
        state.previousDocuments.dropLast(state.config.previousCopies).forEach { uri ->
            val gone = try { documents.delete(uri); true } catch (_: Exception) {
                runCatching { documents.children(destination.uri).none { it.uri == uri } }.getOrDefault(false)
            }
            if (gone) updateSame(destination) { it.copy(previousDocuments = it.previousDocuments - uri) }
        }
    }

    /** A data é a do conteúdo que está virando cópia anterior, que conserva a própria extensão. */
    private fun previousName(state: AutoBackupState, name: String, taken: Set<String>): String {
        val base = state.config.fileName + "-" + NAME_DATE.format(Instant.ofEpochMilli(state.lastSuccessAt ?: clock.millis()).atZone(zone))
        val extension = (BackupFileFormat.of(name) ?: state.config.format).extension
        return generateSequence(1) { it + 1 }.map { if (it == 1) base else "$base-$it" }.map { it + extension }.first { it !in taken }
    }

    // Comum

    private suspend fun writeVerified(document: String, source: File, sha256: String) {
        documents.write(document, source)
        // Alguns provedores concluem a gravação logo depois de fechar o arquivo.
        repeat(VERIFY_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(VERIFY_DELAY_MILLIS)
            if (documents.sha256(document) == sha256) return
        }
        throw java.io.IOException("O destino não devolveu o conteúdo gravado")
    }

    private fun keepAsLast(destination: AutoBackupDestination) {
        val target = last(destination)
        java.nio.file.Files.move(next.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE)
    }

    /** Cópias locais de destinos anteriores não servem mais e ocupariam espaço. */
    private fun cleanLocal(destination: AutoBackupDestination) {
        directory.listFiles()?.forEach { if (it.name.startsWith("last-") && it != last(destination)) it.delete() }
    }

    private suspend fun current(epoch: Long): AutoBackupState = store.state.first().also { if (it.epoch != epoch) throw StaleWork() }

    private suspend fun updateCurrent(epoch: Long, change: (AutoBackupState) -> AutoBackupState) {
        var stale = false
        store.update { state -> stale = state.epoch != epoch; if (stale) state else change(state) }
        if (stale) throw StaleWork()
    }

    /** Fatos sobre os arquivos valem mesmo para um trabalho antigo, desde que o destino ainda seja o mesmo. */
    private suspend fun updateSame(destination: AutoBackupDestination, change: (AutoBackupState) -> AutoBackupState) {
        store.update { state -> if (state.config.destination?.uri == destination.uri) change(state) else state }
    }

    private suspend fun complete(destination: AutoBackupDestination, epoch: Long, pending: PendingPublication) {
        updateSame(destination) { it.copy(publishing = null) }
        updateCurrent(epoch) {
            it.copy(published = pending.revision, publishedMode = pending.mode, finishedSeen = pending.revision.finished,
                lastSuccessAt = clock.millis(), failure = null, unavailableSince = null, unavailableAttempts = 0,
                // Concluir uma gravação interrompida com a extensão antiga não atende à troca do tipo.
                republish = it.republish && pending.target != null && pending.target != it.config.fullName)
        }
    }

    private companion object {
        const val VERIFY_ATTEMPTS = 4
        const val VERIFY_DELAY_MILLIS = 750L
        val NAME_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
    }
}
