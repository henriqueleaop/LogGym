package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType

/**
 * UX-FB-35: o que a divisão previa quando o treino começou. É gravado uma vez e não acompanha trocas, remoções nem
 * mudanças de meta: o que foi feito fica em [SessionExerciseEntity]. Um treino sem nenhuma linha aqui não tem o dado
 * (anterior à v12), o que é diferente de não ter cumprido nada. Descartar o rascunho apaga estas linhas junto.
 *
 * [exerciseId] é referência fraca, como no exercício do treino; nome e grupos valem se ele sair do cadastro.
 */
@Entity(
    tableName = "session_planned_exercises",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["session_id"]), Index(value = ["exercise_id"])],
)
data class SessionPlannedExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "muscle_groups") val muscleGroups: Map<MuscleGroupId, Int>,
    @ColumnInfo(name = "primary_group") val primaryGroup: MuscleGroupId?,
    val position: Int,
    @ColumnInfo(name = "tracking_type") val trackingType: TrackingType,
    @ColumnInfo(name = "target_sets") val targetSets: Int,
    @ColumnInfo(name = "rep_min") val repMin: Int?,
    @ColumnInfo(name = "rep_max") val repMax: Int?,
    @ColumnInfo(name = "target_duration_seconds") val targetDurationSeconds: Int?,
)
