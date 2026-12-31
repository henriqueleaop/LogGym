package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.MuscleGroupId

/**
 * Snapshot do exercício e da prescrição no momento da sessão (RF-61, RF-129).
 * [exerciseId] é uma referência fraca, sem chave estrangeira: serve para buscar o
 * histórico pela identidade do exercício (RF-68) e sobrevive à sua exclusão (RF-125).
 */
@Entity(
    tableName = "session_exercises",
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
data class SessionExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long?,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "muscle_groups") val muscleGroups: Map<MuscleGroupId, Int>,
    val position: Int,
    @ColumnInfo(name = "target_sets") val targetSets: Int,
    @ColumnInfo(name = "rep_min") val repMin: Int?,
    @ColumnInfo(name = "rep_max") val repMax: Int?,
    @ColumnInfo(name = "target_duration_seconds") val targetDurationSeconds: Int? = null,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
    @ColumnInfo(name = "tracking_type", defaultValue = "'WEIGHT_REPS'") val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    /** S16: snapshot de "unilateral" no momento da sessão. */
    @ColumnInfo(name = "is_unilateral", defaultValue = "0") val isUnilateral: Boolean = false,
    /** 0.6.1: anotação livre do usuário sobre o exercício neste treino (nula = sem anotação). */
    val note: String? = null,
    /** UX-FB-14: com [isUnilateral], a variação do treino. Acompanha o cadastro só no treino em andamento (UX-FB-60). */
    val equipment: com.loggym.domain.model.Equipment? = null,
    @ColumnInfo(name = "is_alternating", defaultValue = "0") val isAlternating: Boolean = false,
    @ColumnInfo(name = "side_rest_seconds") val sideRestSeconds: Int? = null,
    /** UX-FB-23: com [muscleGroups], a classificação usada quando o exercício não existe mais no cadastro. */
    @ColumnInfo(name = "primary_group") val primaryGroup: MuscleGroupId? = null,
    /**
     * UX-FB-35: item de [SessionPlannedExerciseEntity] que originou este exercício, inclusive quando é um substituto.
     * Nulo se foi acrescentado ou se o treino não tem o planejado. Referência fraca, do mesmo treino.
     */
    @ColumnInfo(name = "planned_id") val plannedId: Long? = null,
    /** UX-FB-60: como a carga deste treino foi anotada; nulo segue equipamento e execução. */
    @ColumnInfo(name = "load_mode") val loadMode: com.loggym.domain.model.LoadMode? = null,
)
