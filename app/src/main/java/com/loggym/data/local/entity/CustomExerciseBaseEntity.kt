package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** UX-FB-30: exercício pai criado pelo usuário. Existe enquanto tiver alguma variação. */
@Entity(tableName = "custom_exercise_bases", indices = [Index(value = ["key"], unique = true)])
data class CustomExerciseBaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "key") val key: String,
    val name: String,
)
