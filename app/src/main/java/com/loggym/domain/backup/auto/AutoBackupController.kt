package com.loggym.domain.backup.auto

import com.loggym.domain.backup.BackupFileFormat
import kotlinx.coroutines.flow.Flow

data class AutoBackupOverview(val state: AutoBackupState = AutoBackupState(), val status: AutoBackupStatus = AutoBackupStatus.DISABLED)

enum class ManualBackupResult { WRITTEN, INVALID_INPUT, BUSY, FAILED }

enum class DestinationChoice {
    ADOPTED,
    /** Não permite gravar, ler de volta e regravar. */
    REFUSED,
    /** O nome dado no seletor não termina com a extensão escolhida. */
    WRONG_EXTENSION,
}

/** O que as telas podem observar e pedir. */
interface AutoBackupController {
    val overview: Flow<AutoBackupOverview>
    suspend fun configure(change: (AutoBackupConfig) -> AutoBackupConfig)
    /** Testa e adota, juntos, o destino vindo do seletor do sistema e o tipo do arquivo. Nada muda quando ele não serve. */
    suspend fun chooseDestination(kind: DestinationKind, uri: String, enable: Boolean, format: BackupFileFormat): DestinationChoice
    suspend fun backupNow(): ManualBackupResult
    /** Autoriza gravar no destino os dados que vieram de uma restauração. */
    suspend fun confirmRestored(): ManualBackupResult
    /** Autoriza substituir o arquivo de mesmo nome que já estava na pasta; ele passa a ser uma cópia anterior. */
    suspend fun replaceExisting(): ManualBackupResult
}
