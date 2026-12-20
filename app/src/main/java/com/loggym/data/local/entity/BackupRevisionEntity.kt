package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * S19: contadores locais do que já foi salvo, usados só para saber se o backup automático está em dia. Linha única,
 * mantida pelos gatilhos de [com.loggym.data.local.BackupRevisionTriggers] na mesma transação do dado; nunca é exportada.
 */
@Entity(tableName = "backup_revision")
data class BackupRevisionEntity(
    @PrimaryKey val id: Int = 1,
    /** Exercícios, planos, divisões e prescrições. */
    @ColumnInfo(defaultValue = "0") val catalog: Long = 0,
    /** Sessões, ocorrências e séries, inclusive do rascunho. */
    @ColumnInfo(defaultValue = "0") val history: Long = 0,
    /** Treinos que passaram de rascunho a concluído. */
    @ColumnInfo(defaultValue = "0") val finished: Long = 0,
)
