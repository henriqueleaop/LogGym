package com.loggym.data.backup.auto

import com.loggym.data.backup.toRevision
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.entity.BackupRevisionEntity
import com.loggym.domain.backup.auto.BackupRevision
import com.loggym.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Revisão dos dados atuais: contadores do banco e preferências exportadas. */
class BackupRevisionSource @Inject constructor(
    private val database: LogGymDatabase,
    private val preferences: UserPreferencesRepository,
) {
    val revision: Flow<BackupRevision> = combine(database.backupRevisionDao().observe(), preferences.settings) { row, settings ->
        (row ?: BackupRevisionEntity()).toRevision(settings)
    }.distinctUntilChanged()

    suspend fun current(): BackupRevision =
        (database.backupRevisionDao().get() ?: BackupRevisionEntity()).toRevision(preferences.settings.first())
}
