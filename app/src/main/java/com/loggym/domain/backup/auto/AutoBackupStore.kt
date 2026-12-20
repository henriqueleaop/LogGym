package com.loggym.domain.backup.auto

import kotlinx.coroutines.flow.Flow

/** Configuração e estado do backup automático deste aparelho. Cada alteração é uma gravação única e durável. */
interface AutoBackupStore {
    val state: Flow<AutoBackupState>
    suspend fun update(change: (AutoBackupState) -> AutoBackupState): AutoBackupState
}

/** Sem backup automático: usado por componentes isolados. */
object NoAutoBackupStore : AutoBackupStore {
    override val state: Flow<AutoBackupState> = kotlinx.coroutines.flow.flowOf(AutoBackupState())
    override suspend fun update(change: (AutoBackupState) -> AutoBackupState) = AutoBackupState()
}
