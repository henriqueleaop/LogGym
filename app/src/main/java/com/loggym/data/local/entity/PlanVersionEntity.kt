package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.loggym.domain.model.MuscleGroupId
import java.time.Instant

/**
 * UX-FB-40: o plano ativo entre [startedAt] e [endedAt], para as estatísticas compararem cada período com a meta que valia
 * nele. [endedAt] nulo é a versão vigente, no máximo uma. [planId] é referência fraca: a versão sobrevive à exclusão do plano.
 *
 * [isBaseline] marca a versão criada na atualização do app ou ao restaurar um arquivo sem versões. Não se sabe desde quando
 * ela valia, então [startedAt] é só o início do registro.
 */
@Entity(tableName = "plan_versions", indices = [Index(value = ["started_at"])])
data class PlanVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "plan_id") val planId: Long,
    @ColumnInfo(name = "plan_name") val planName: String,
    @ColumnInfo(name = "started_at") val startedAt: Instant,
    @ColumnInfo(name = "ended_at") val endedAt: Instant? = null,
    @ColumnInfo(name = "is_baseline", defaultValue = "0") val isBaseline: Boolean = false,
)

/**
 * Séries de um exercício em uma volta do plano, somando as divisões em que ele está. [exerciseId] é referência fraca; nome
 * e grupos valem se o exercício sair do cadastro.
 */
@Entity(
    tableName = "plan_version_exercises",
    foreignKeys = [
        ForeignKey(
            entity = PlanVersionEntity::class,
            parentColumns = ["id"],
            childColumns = ["version_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["version_id", "exercise_id"], unique = true), Index(value = ["exercise_id"])],
)
data class PlanVersionExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "version_id") val versionId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "muscle_groups") val muscleGroups: Map<MuscleGroupId, Int>,
    @ColumnInfo(name = "primary_group") val primaryGroup: MuscleGroupId?,
    @ColumnInfo(name = "target_sets") val targetSets: Int,
)
