package com.loggym.domain.backup.auto

import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.BackupMode
import kotlinx.serialization.Serializable

/** Quando o backup automático grava. */
enum class AutoBackupFrequency { AFTER_WORKOUT, EVERY_CHANGE, PERIODIC }

/** Pasta: arquivo atual e cópias anteriores. Arquivo: um único documento regravado, para apps que não oferecem pastas. */
enum class DestinationKind { FOLDER, FILE }

@Serializable
data class AutoBackupDestination(
    val kind: DestinationKind,
    val uri: String,
    /** Nome da pasta ou do arquivo e do app que o guarda, só para exibição. */
    val name: String,
    val provider: String,
    /** Pode depender de internet para gravar. */
    val remote: Boolean,
)

@Serializable
data class AutoBackupConfig(
    val enabled: Boolean = false,
    val frequency: AutoBackupFrequency = AutoBackupFrequency.AFTER_WORKOUT,
    val intervalHours: Int = 24,
    val mode: BackupMode = BackupMode.FULL,
    val fileName: String = DEFAULT_NAME,
    /** Cópias anteriores mantidas além da atual; só em pasta. */
    val previousCopies: Int = 3,
    val unmeteredOnly: Boolean = false,
    val chargingOnly: Boolean = false,
    val destination: AutoBackupDestination? = null,
    /** Configurações anteriores à S21 não têm este campo; quem lê o estado salvo as mantém em `.loggym`. */
    val format: BackupFileFormat = BackupFileFormat.TXT,
) {
    /** Nome do arquivo atual na pasta, com extensão. */
    val fullName get() = fileName + format.extension

    companion object {
        const val DEFAULT_NAME = "LogGym-backup"
        val INTERVALS = listOf(1, 6, 12, 24)
        val PREVIOUS_COPIES = listOf(0, 3, 7)
        const val NAME_MAX_LENGTH = 60
        private val FORBIDDEN = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

        /** Nome sem extensão, ou nulo se não servir em todos os sistemas de arquivos. */
        fun cleanName(input: String): String? = BackupFileFormat.baseName(input)
            .takeIf { it.isNotEmpty() && it.length <= NAME_MAX_LENGTH && !it.startsWith('.') && !it.endsWith('.') && !FORBIDDEN.containsMatchIn(it) }
    }
}

/** Revisão exata de um conjunto de dados: contadores do banco e preferências exportadas. */
@Serializable
data class BackupRevision(val catalog: Long, val history: Long, val finished: Long, val preferences: String)

enum class AutoBackupFailure {
    /** O sistema não guarda mais a permissão de gravar no destino. */
    ACCESS_LOST,
    /**
     * Pasta ou arquivo removido. Num serviço de nuvem, só depois de confirmado ([AutoBackupRules.failed]): ele também
     * responde assim quando a conta ou a rede ainda não estão prontas.
     */
    DESTINATION_MISSING,
    /** UX-FB-44: o destino não respondeu ou não encontrou o arquivo agora; continua escolhido e é tentado de novo. */
    UNAVAILABLE,
    /** Há na pasta um arquivo com o nome escolhido que não foi criado pelo backup automático. */
    NAME_TAKEN,
    /** Há um valor inválido em edição; só no backup manual, que salva o que está na tela. */
    INVALID_INPUT,
    WRITE_FAILED;

    /** Repetir sozinho não resolve: depende de uma ação da pessoa. */
    val needsUser get() = this == ACCESS_LOST || this == NAME_TAKEN
}

/** Gravação iniciada e ainda não confirmada. Durável: se o processo morrer, a próxima execução conclui ou repara. */
@Serializable
data class PendingPublication(
    val sha256: String,
    val revision: BackupRevision,
    val mode: BackupMode,
    /** Só em pasta: nomes reservados por esta gravação. */
    val temporaryName: String? = null,
    val previousName: String? = null,
    /** Ausente em marcas anteriores à S21, cujo temporário era sempre o nome final com `.tmp`. */
    val finalName: String? = null,
)

/** O que o app fazia quando o destino falhou. */
enum class AutoBackupStep { ACCESS, REPAIR, PREPARE, WRITE }

/** UX-FB-44: causa da última falha, para diagnóstico. Só tipos de erro: nada de endereço, conta ou nome de arquivo. */
@Serializable
data class AutoBackupProblem(val at: Long, val step: AutoBackupStep, val failure: AutoBackupFailure, val error: String, val hadPermission: Boolean, val appVersion: String)

/** Estado local do aparelho: nunca entra em exportação, undo ou restauração. */
@Serializable
data class AutoBackupState(
    val config: AutoBackupConfig = AutoBackupConfig(),
    /** Aumenta ao trocar destino, ligar/desligar ou restaurar; trabalhos de épocas anteriores não gravam mais nada. */
    val epoch: Long = 0,
    /** Revisão exata do arquivo que está no destino, nunca a revisão do momento em que a gravação terminou. */
    val published: BackupRevision? = null,
    val publishedMode: BackupMode? = null,
    /** Finalizações já contempladas; ao ligar, começa pelas existentes. */
    val finishedSeen: Long = 0,
    val publishing: PendingPublication? = null,
    /** Documento atual e cópias anteriores (da mais antiga para a mais nova), criados ou adotados pelo app. */
    val currentDocument: String? = null,
    val previousDocuments: List<String> = emptyList(),
    val lastAttemptAt: Long? = null,
    val lastSuccessAt: Long? = null,
    val failure: AutoBackupFailure? = null,
    /** Restauração em andamento: nada pode ser gravado no destino. */
    val restoring: Boolean = false,
    /** Restauração concluída: falta a pessoa autorizar a troca do conteúdo do destino. */
    val confirmRestored: Boolean = false,
    /** O tipo do arquivo mudou: falta gravar com a nova extensão, mesmo sem dados novos e em qualquer frequência. */
    val republish: Boolean = false,
    /** Desde quando e em quantas tentativas automáticas seguidas o destino está indisponível. */
    val unavailableSince: Long? = null,
    val unavailableAttempts: Int = 0,
    /** Continua depois de resolvida, até a próxima falha ou a troca do destino. */
    val problem: AutoBackupProblem? = null,
) {
    val onHold get() = restoring || confirmRestored
}
