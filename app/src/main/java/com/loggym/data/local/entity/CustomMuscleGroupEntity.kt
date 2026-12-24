package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * UX-FB-22. Exercícios e treinos citam a [key] sem chave estrangeira: a exclusão só é permitida sem referências e
 * nunca apaga nada em cascata.
 */
@Entity(tableName = "custom_muscle_groups", indices = [Index(value = ["key"], unique = true)])
data class CustomMuscleGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val name: String,
    @ColumnInfo(name = "is_archived", defaultValue = "0") val isArchived: Boolean = false,
    /** UX-FB-34: grupo principal de que este é subgrupo, nativo ou personalizado; nulo = é um grupo principal. */
    @ColumnInfo(name = "parent_key") val parentKey: String? = null,
)
