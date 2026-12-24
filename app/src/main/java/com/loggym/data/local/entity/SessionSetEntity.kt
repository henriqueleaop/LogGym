package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "session_sets",
    foreignKeys = [
        ForeignKey(
            entity = SessionExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_exercise_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["session_exercise_id"])],
)
data class SessionSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_exercise_id") val sessionExerciseId: Long,
    val position: Int,
    /** RF-75/RF-76: aceita decimais e zero (sem carga externa). Unidade: kg. */
    @ColumnInfo(name = "weight_kg") val weightKg: Double?,
    val reps: Int?,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Int? = null,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean,
    /**
     * S16 (unilateral): sem divisão, os campos-base valem para cada lado; com divisão, os campos-base são
     * a esquerda e os `_right` a direita. Nulo continua distinto de zero.
     */
    @ColumnInfo(name = "sides_split", defaultValue = "0") val sidesSplit: Boolean = false,
    @ColumnInfo(name = "weight_kg_right") val weightKgRight: Double? = null,
    @ColumnInfo(name = "reps_right") val repsRight: Int? = null,
    @ColumnInfo(name = "duration_seconds_right") val durationSecondsRight: Int? = null,
    /**
     * S18: único lado já confirmado de uma série unilateral ainda pendente. Nulo = nenhum lado confirmado ou série
     * concluída ([isCompleted] já significa os dois lados). Nunca é deduzido dos valores digitados.
     */
    @ColumnInfo(name = "confirmed_side") val confirmedSide: com.loggym.domain.model.SetSide? = null,
    /**
     * UX-FB-35: quando a série foi marcada como concluída no treino. É a hora do toque, não o fim exato da execução.
     * Nulo se pendente, acrescentada pelo histórico ou anterior à v12.
     */
    @ColumnInfo(name = "completed_at") val completedAt: java.time.Instant? = null,
)
