package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** UX-FB-42: observação do exercício pai, nativo ou criado pelo usuário. Vale para todas as variações dele. */
@Entity(tableName = "exercise_base_notes", indices = [Index(value = ["base_key"], unique = true)])
data class ExerciseBaseNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "base_key") val baseKey: String,
    val note: String,
)
