package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.NativeField

@Entity(
    tableName = "exercises",
    indices = [Index(value = ["native_key"], unique = true)],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** RF-130 e UX-FB-23: grupo e fator em centésimos, pelas chaves estáveis (`back=100,biceps=50`). */
    @ColumnInfo(name = "muscle_groups") val muscleGroups: Map<MuscleGroupId, Int> = emptyMap(),
    /** RF-134: fixa nos nativos, livre nos personalizados. */
    val description: String? = null,
    /** RF-133: observação do usuário, editável inclusive nos nativos. */
    @ColumnInfo(name = "user_note") val userNote: String? = null,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean,
    /** Chave estável dos exercícios nativos (usada pelos templates); nula nos personalizados. */
    @ColumnInfo(name = "native_key") val nativeKey: String?,
    @ColumnInfo(name = "tracking_type", defaultValue = "'WEIGHT_REPS'") val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    /** S16: um lado por vez (valores registrados por lado). */
    @ColumnInfo(name = "is_unilateral", defaultValue = "0") val isUnilateral: Boolean = false,
    /** UX-FB-14: variação usada no volume. Alternada e unilateral não coexistem. */
    val equipment: com.loggym.domain.model.Equipment? = null,
    @ColumnInfo(name = "is_alternating", defaultValue = "0") val isAlternating: Boolean = false,
    /** UX-FB-13: [muscleGroups] é gravado em ordem fixa, então o principal fica à parte. */
    @ColumnInfo(name = "primary_group") val primaryGroup: MuscleGroupId? = null,
    /** Pré-preenchimento: nulo segue a preferência geral. */
    @ColumnInfo(name = "prefill_override") val prefillOverride: Boolean? = null,
    /** UX-FB-21: campos de um nativo que não acompanham mais o catálogo; vazio nos personalizados. */
    @ColumnInfo(defaultValue = "''") val overrides: Set<NativeField> = emptySet(),
) {
    val muscles: MuscleParticipations get() = MuscleParticipations.resolve(muscleGroups, primaryGroup)
}
