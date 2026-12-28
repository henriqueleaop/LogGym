package com.loggym.data.backup.auto

import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.auto.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class WorkDecision { DONE, RETRY }

/**
 * S19: decide quando gravar. Observa o que está salvo e a configuração, sem depender de quem alterou os dados, e
 * transforma isso em trabalhos duráveis. A gravação em si é do [AutoBackupPublisher].
 */
@Singleton
class AutoBackupManager(
    private val store: AutoBackupStore,
    private val revisions: BackupRevisionSource,
    private val publisher: AutoBackupPublisher,
    private val scheduler: AutoBackupScheduler,
    private val resolver: DestinationResolver,
    private val documents: DocumentStore,
    conditions: Flow<DeviceConditions>,
    private val scope: CoroutineScope,
) : AutoBackupController {
    @Inject constructor(store: AutoBackupStore, revisions: BackupRevisionSource, publisher: AutoBackupPublisher,
        scheduler: AutoBackupScheduler, resolver: DestinationResolver, documents: DocumentStore, monitor: DeviceConditionsMonitor,
    ) : this(store, revisions, publisher, scheduler, resolver, documents, monitor.conditions,
        CoroutineScope(SupervisorJob() + Dispatchers.Default))

    private var watching: Job? = null

    override val overview: Flow<AutoBackupOverview> =
        combine(store.state, revisions.revision, publisher.running, conditions) { state, current, running, device ->
            AutoBackupOverview(state, AutoBackupStatusRules.of(state, current, running, device))
        }.distinctUntilChanged()

    /** O que interessa ao agendamento. Tentativas e sucessos ficam de fora para não reiniciar a espera após uma falha. */
    private data class Trigger(val config: AutoBackupConfig, val epoch: Long, val allowed: Boolean, val revision: BackupRevision)

    /** Chamado uma vez por processo, com ou sem tela. */
    fun start() {
        if (watching != null) return
        watching = scope.launch {
            var opening = true
            combine(store.state, revisions.revision) { state, revision ->
                Trigger(state.config, state.epoch, AutoBackupRules.canRunAlone(state), revision)
            }.distinctUntilChanged()
                // Sem leitura do banco ou da configuração não há o que agendar; o app não pode parar por causa do backup.
                .catch { }
                .collectLatest { trigger ->
                    val first = opening.also { opening = false }
                    // Uma falha aqui não encerra a observação: a próxima alteração e a reconciliação tentam de novo.
                    try { schedule(trigger.revision, first) } catch (error: CancellationException) { throw error } catch (_: Exception) { }
                }
        }
    }

    private suspend fun schedule(revision: BackupRevision, opening: Boolean) {
        val state = recoverAccess()
        if (!AutoBackupRules.canRunAlone(state)) {
            scheduler.cancelPublish(); scheduler.cancelPeriodic(); scheduler.cancelReconcile()
            return
        }
        scheduler.reconcile()
        if (state.config.frequency == AutoBackupFrequency.PERIODIC) {
            scheduler.cancelPublish()
            scheduler.periodic(state)
            return
        }
        scheduler.cancelPeriodic()
        if (!AutoBackupRules.isPending(state, revision)) return
        when {
            opening -> scheduler.publish(state, 0, ScheduleMode.KEEP)
            state.config.frequency == AutoBackupFrequency.AFTER_WORKOUT -> scheduler.publish(state, 0, now())
            else -> {
                // Agendado já na primeira mudança, com a espera máxima: sobrevive ao fechamento do app.
                scheduler.publish(state, MAX_WAIT_MILLIS, if (publisher.running.value) ScheduleMode.AFTER_CURRENT else ScheduleMode.KEEP)
                // Cada nova mudança cancela esta espera (collectLatest); a primeira pausa antecipa a gravação.
                delay(QUIET_MILLIS)
                scheduler.publish(state, 0, now())
            }
        }
    }

    /**
     * Com a permissão ainda guardada, um acesso dado como perdido foi uma recusa passageira do destino. O mesmo vale para um
     * destino de nuvem dado como removido sem a confirmação de [AutoBackupRules.failed], como fazia a 1.0.0. Volta a tentar.
     */
    private suspend fun recoverAccess(): AutoBackupState {
        val state = store.state.first()
        val destination = state.config.destination
        if (destination == null || !isHasty(state) || !documents.hasPermission(destination.uri)) return state
        return store.update { if (isHasty(it) && it.config.destination?.uri == destination.uri) it.copy(failure = null) else it }
    }

    private fun isHasty(state: AutoBackupState) = state.failure == AutoBackupFailure.ACCESS_LOST ||
        state.failure == AutoBackupFailure.DESTINATION_MISSING && state.config.destination?.remote == true && state.unavailableSince == null

    private fun now() = if (publisher.running.value) ScheduleMode.AFTER_CURRENT else ScheduleMode.REPLACE

    /** Compara o publicado com o atual e repõe o agendamento que faltar. */
    suspend fun reconcile() = schedule(revisions.current(), opening = true)

    suspend fun runScheduled(epoch: Long): WorkDecision = when (val outcome = publisher.publish(epoch)) {
        PublishOutcome.NotNeeded -> WorkDecision.DONE
        PublishOutcome.Published, PublishOutcome.Stale -> { continueIfPending(); WorkDecision.DONE }
        PublishOutcome.Busy -> WorkDecision.RETRY
        is PublishOutcome.Failed -> if (outcome.failure.needsUser) WorkDecision.DONE else WorkDecision.RETRY
    }

    /** Alterações salvas durante a gravação não estão no arquivo: outro trabalho vem em seguida. */
    private suspend fun continueIfPending() {
        val state = store.state.first()
        if (state.config.frequency == AutoBackupFrequency.PERIODIC || !AutoBackupRules.isPending(state, revisions.current())) return
        scheduler.publish(state, if (state.config.frequency == AutoBackupFrequency.EVERY_CHANGE) QUIET_MILLIS else 0, ScheduleMode.AFTER_CURRENT)
    }

    override suspend fun configure(change: (AutoBackupConfig) -> AutoBackupConfig) {
        val current = revisions.current()
        store.update { AutoBackupRules.reconfigure(it, change(it.config), current) }
    }

    override suspend fun chooseDestination(kind: DestinationKind, uri: String, enable: Boolean, format: BackupFileFormat): DestinationChoice {
        val destination = when (val resolved = resolver.resolve(kind, uri, format)) {
            is ResolvedDestination.Usable -> resolved.destination
            ResolvedDestination.Refused -> return DestinationChoice.REFUSED
            ResolvedDestination.WrongExtension -> return DestinationChoice.WRONG_EXTENSION
            ResolvedDestination.DifferentFile -> return DestinationChoice.DIFFERENT_FILE
        }
        val current = revisions.current()
        var previous: AutoBackupDestination? = null
        store.update { state ->
            previous = state.config.destination
            val next = AutoBackupRules.reconfigure(state,
                state.config.copy(destination = destination, format = format, enabled = state.config.enabled || enable), current)
            // Escolher de novo o mesmo lugar é a forma de devolver o acesso perdido.
            if (next.failure == AutoBackupFailure.ACCESS_LOST || next.failure == AutoBackupFailure.DESTINATION_MISSING) next.copy(failure = null, unavailableSince = null, unavailableAttempts = 0) else next
        }
        previous?.let { if (it.uri != uri) resolver.release(it.uri) }
        return DestinationChoice.ADOPTED
    }

    override suspend fun reconnect(uri: String): DestinationChoice {
        val previous = store.state.first().config.destination?.takeIf { it.kind == DestinationKind.FILE } ?: return DestinationChoice.REFUSED
        val destination = when (val resolved = resolver.reconnect(previous, uri)) {
            is ResolvedDestination.Usable -> resolved.destination
            ResolvedDestination.DifferentFile, ResolvedDestination.WrongExtension -> return DestinationChoice.DIFFERENT_FILE
            ResolvedDestination.Refused -> return DestinationChoice.REFUSED
        }
        val current = revisions.current()
        var adopted = false
        store.update { state ->
            adopted = state.config.destination?.uri == previous.uri
            if (adopted) AutoBackupRules.reconnected(state, destination, current) else state
        }
        if (!adopted) { if (previous.uri != uri) resolver.release(uri); return DestinationChoice.REFUSED }
        if (previous.uri != uri) resolver.release(previous.uri)
        return DestinationChoice.ADOPTED
    }

    /** Continua mesmo se a tela for fechada. */
    override suspend fun backupNow(): ManualBackupResult = scope.async {
        when (val outcome = publisher.publish(manual = true)) {
            PublishOutcome.Published -> ManualBackupResult.WRITTEN
            PublishOutcome.Busy, PublishOutcome.Stale -> ManualBackupResult.BUSY
            PublishOutcome.NotNeeded -> ManualBackupResult.FAILED
            is PublishOutcome.Failed -> when (outcome.failure) {
                AutoBackupFailure.INVALID_INPUT -> ManualBackupResult.INVALID_INPUT
                AutoBackupFailure.UNAVAILABLE -> ManualBackupResult.UNAVAILABLE
                AutoBackupFailure.DESTINATION_MISSING -> ManualBackupResult.NOT_FOUND
                else -> ManualBackupResult.FAILED
            }
        }
    }.await()

    override suspend fun confirmRestored(): ManualBackupResult {
        store.update { it.copy(confirmRestored = false, published = null) }
        return backupNow()
    }

    override suspend fun replaceExisting(): ManualBackupResult {
        val state = store.state.first()
        val destination = state.config.destination ?: return ManualBackupResult.FAILED
        val children = try { documents.children(destination.uri) }
            catch (error: CancellationException) { throw error } catch (_: Exception) { return ManualBackupResult.FAILED }
        val existing = children.firstOrNull { it.name == state.config.fullName }?.uri
        store.update {
            if (it.epoch != state.epoch || it.failure != AutoBackupFailure.NAME_TAKEN) it
            else if (existing == null) it.copy(failure = null)
            else {
                // O arquivo que era o atual continua sendo do app: sem isto, ficaria esquecido na pasta.
                val replaced = it.currentDocument?.takeIf { uri -> uri != existing && children.any { child -> child.uri == uri } }
                it.copy(currentDocument = existing, previousDocuments = (it.previousDocuments - existing) + listOfNotNull(replaced), failure = null)
            }
        }
        return backupNow()
    }

    companion object {
        const val QUIET_MILLIS = 15_000L
        const val MAX_WAIT_MILLIS = 90_000L
    }
}
