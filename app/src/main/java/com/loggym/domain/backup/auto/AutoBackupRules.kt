package com.loggym.domain.backup.auto

import com.loggym.domain.backup.BackupMode

/** Regras puras do backup automático: o que está pendente e o que muda quando a configuração muda. */
object AutoBackupRules {
    /** Há algo que o modo escolhido ainda precisa gravar. Uma gravação interrompida sempre precisa ser concluída. */
    fun isPending(state: AutoBackupState, current: BackupRevision): Boolean = when {
        !canRunAlone(state) -> false
        state.publishing != null || state.republish -> true
        state.config.frequency == AutoBackupFrequency.AFTER_WORKOUT -> current.finished != state.finishedSeen
        else -> differs(state, current)
    }

    /** O automático pode agir sem a pessoa: ligado, com destino, sem restauração a confirmar nem problema a resolver. */
    fun canRunAlone(state: AutoBackupState) = state.config.enabled && state.config.destination != null &&
        !state.onHold && state.failure?.needsUser != true

    /** O arquivo do destino não corresponde aos dados atuais. Sem histórico, treinos não contam. */
    fun differs(state: AutoBackupState, current: BackupRevision): Boolean {
        val published = state.published ?: return true
        return state.publishedMode != state.config.mode || published.catalog != current.catalog ||
            published.preferences != current.preferences ||
            (state.config.mode == BackupMode.FULL && published.history != current.history)
    }

    /**
     * Aplica uma mudança de configuração. Trocar o destino descarta tudo o que se sabia do anterior (os arquivos de lá
     * ficam intactos) e, como ligar/desligar, invalida os trabalhos em andamento. Trocar o tipo do arquivo também
     * invalida e pede uma nova gravação; em arquivo único, só vale junto com um novo destino.
     */
    fun reconfigure(state: AutoBackupState, requested: AutoBackupConfig, current: BackupRevision): AutoBackupState {
        val old = state.config
        val moved = old.destination?.uri != requested.destination?.uri || old.destination?.kind != requested.destination?.kind
        val config = if (!moved && old.destination?.kind == DestinationKind.FILE) requested.copy(format = old.format) else requested
        val reformatted = old.format != config.format && old.destination != null && config.destination != null
        val toggled = old.enabled != config.enabled
        var next = state.copy(config = config)
        if (moved) next = next.copy(published = null, publishedMode = null, publishing = null, currentDocument = null,
            previousDocuments = emptyList(), failure = null, lastAttemptAt = null, lastSuccessAt = null,
            confirmRestored = false, republish = false, unavailableSince = null, unavailableAttempts = 0, problem = null)
        if (moved || toggled || reformatted) next = next.copy(epoch = state.epoch + 1)
        // Treinos finalizados enquanto o modo não estava valendo não disparam envio ao ligá-lo.
        val starts = config.enabled && config.frequency == AutoBackupFrequency.AFTER_WORKOUT &&
            (toggled || old.frequency != AutoBackupFrequency.AFTER_WORKOUT)
        if (starts) next = next.copy(finishedSeen = current.finished)
        if (reformatted) next = next.copy(republish = true)
        if ((old.fileName != config.fileName || reformatted) && config.destination?.kind == DestinationKind.FOLDER)
            next = next.copy(published = null, failure = next.failure.takeIf { it != AutoBackupFailure.NAME_TAKEN })
        return next
    }

    /** Indisponível há um dia inteiro, em mais de uma tentativa: deixa de ser um tropeço da rede ou da conta. */
    fun isUnavailableForLong(state: AutoBackupState): Boolean = state.unavailableSince != null &&
        state.unavailableAttempts >= CONFIRM_ATTEMPTS && (state.lastAttemptAt ?: 0) - state.unavailableSince >= CONFIRM_MILLIS

    /**
     * Registra uma falha. Uma nuvem que não encontra o arquivo só é dada como sem ele quando isso persiste; até lá, o destino
     * está indisponível. [counts] é falso num pedido manual, que pode ter sido feito sem internet.
     */
    fun failed(state: AutoBackupState, problem: AutoBackupProblem, counts: Boolean): AutoBackupState {
        val next = state.copy(problem = problem, lastAttemptAt = problem.at)
        if (problem.failure != AutoBackupFailure.UNAVAILABLE && problem.failure != AutoBackupFailure.DESTINATION_MISSING) return next.copy(failure = problem.failure)
        val waiting = if (counts) next.copy(unavailableSince = state.unavailableSince ?: problem.at, unavailableAttempts = state.unavailableAttempts + 1) else next
        val confirmed = problem.failure == AutoBackupFailure.DESTINATION_MISSING &&
            (state.config.destination?.remote == false || isUnavailableForLong(waiting))
        return waiting.copy(failure = if (confirmed) AutoBackupFailure.DESTINATION_MISSING else AutoBackupFailure.UNAVAILABLE)
    }

    /** O mesmo arquivo, autorizado de novo: nada se perde da configuração, e uma gravação confirma o acesso. */
    fun reconnected(state: AutoBackupState, destination: AutoBackupDestination, current: BackupRevision): AutoBackupState =
        reconfigure(state, state.config.copy(destination = destination), current).copy(epoch = state.epoch + 1, failure = null, unavailableSince = null, unavailableAttempts = 0,
            republish = true, confirmRestored = state.confirmRestored, lastSuccessAt = state.lastSuccessAt)

    const val CONFIRM_MILLIS = 24 * 60 * 60 * 1000L
    const val CONFIRM_ATTEMPTS = 3

    /** Antes de restaurar: suspende e invalida o que estiver em andamento. */
    fun restoreStarted(state: AutoBackupState) = state.copy(epoch = state.epoch + 1, restoring = true)

    /** Depois: dados trocados esperam confirmação; revertidos voltam ao que era. Sem destino, não há o que confirmar. */
    fun restoreFinished(state: AutoBackupState, replaced: Boolean) = state.copy(restoring = false,
        confirmRestored = state.config.destination != null && (state.confirmRestored || replaced))
}

enum class AutoBackupStatus {
    DISABLED, NO_DESTINATION, RUNNING, RESTORE_CONFIRMATION, ACCESS_LOST, DESTINATION_MISSING, NAME_TAKEN,
    FAILED, UNAVAILABLE, WAITING_CONNECTION, WAITING_UNMETERED, WAITING_CHARGER, PENDING, UP_TO_DATE,
    /** Ligado, mas nenhum arquivo foi gravado neste destino ainda. */
    NOT_YET,
}

/** Condições do aparelho que podem adiar a gravação. */
data class DeviceConditions(val connected: Boolean, val unmetered: Boolean, val charging: Boolean)

object AutoBackupStatusRules {
    fun of(state: AutoBackupState, current: BackupRevision?, running: Boolean, device: DeviceConditions): AutoBackupStatus {
        val config = state.config
        val destination = config.destination
        val failed = if (state.failure == AutoBackupFailure.UNAVAILABLE) AutoBackupStatus.UNAVAILABLE else AutoBackupStatus.FAILED
        return when {
            running -> AutoBackupStatus.RUNNING
            destination == null -> if (config.enabled) AutoBackupStatus.NO_DESTINATION else AutoBackupStatus.DISABLED
            state.confirmRestored -> AutoBackupStatus.RESTORE_CONFIRMATION
            state.failure == AutoBackupFailure.ACCESS_LOST -> AutoBackupStatus.ACCESS_LOST
            state.failure == AutoBackupFailure.DESTINATION_MISSING -> AutoBackupStatus.DESTINATION_MISSING
            state.failure == AutoBackupFailure.NAME_TAKEN -> AutoBackupStatus.NAME_TAKEN
            !config.enabled -> if (state.failure != null) failed else AutoBackupStatus.DISABLED
            current != null && AutoBackupRules.isPending(state, current) -> when {
                destination.remote && !device.connected -> AutoBackupStatus.WAITING_CONNECTION
                destination.remote && config.unmeteredOnly && !device.unmetered -> AutoBackupStatus.WAITING_UNMETERED
                config.chargingOnly && !device.charging -> AutoBackupStatus.WAITING_CHARGER
                state.failure != null -> failed
                else -> AutoBackupStatus.PENDING
            }
            state.failure != null -> failed
            state.lastSuccessAt == null -> AutoBackupStatus.NOT_YET
            else -> AutoBackupStatus.UP_TO_DATE
        }
    }
}
