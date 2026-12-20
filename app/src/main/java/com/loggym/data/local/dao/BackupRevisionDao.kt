package com.loggym.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.loggym.data.local.entity.BackupRevisionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BackupRevisionDao {
    @Query("SELECT * FROM backup_revision WHERE id = 1")
    fun observe(): Flow<BackupRevisionEntity?>

    @Query("SELECT * FROM backup_revision WHERE id = 1")
    suspend fun get(): BackupRevisionEntity?
}
