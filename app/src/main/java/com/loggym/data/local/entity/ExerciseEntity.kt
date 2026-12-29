package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.LoadMode
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.NativeField
import com.loggym.domain.model.VariationKey
import com.loggym.domain.model.VariationTraits
import com.loggym.domain.model.VariationType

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
    /** UX-FB-30: exercício pai, nativo ou personalizado, pela chave estável; sem chave estrangeira, como os grupos. */
    @ColumnInfo(name = "base_key", defaultValue = "''") val baseKey: String = "",
    /** Tipo do catálogo ("Martelo"); exclusivo com [variationName]. Os dois nulos = a forma única do pai. */
    @ColumnInfo(name = "variation_key") val variationKey: String? = null,
    /** Tipo criado pelo usuário. */
    @ColumnInfo(name = "variation_name") val variationName: String? = null,
    /** Salva entre as variações do pai. Fora dela, continua valendo no plano, no treino e no histórico. */
    @ColumnInfo(name = "in_library", defaultValue = "0") val inLibrary: Boolean = false,
    /** UX-FB-48: `grip=semi_pronated,width=wide`; vazio é não informado. Faz parte da identidade da variação. */
    @ColumnInfo(defaultValue = "''") val traits: VariationTraits = VariationTraits.NONE,
    /** UX-FB-60: o que a pessoa anota como carga; nulo segue equipamento e execução. Fora da identidade e do catálogo. */
    @ColumnInfo(name = "load_mode") val loadMode: LoadMode? = null,
) {
    val combination: VariationKey get() = VariationKey(baseKey, VariationType(variationKey, variationName).id, equipment, isUnilateral, isAlternating, traits)

    /** O que o treino guarda como [SessionExerciseEntity.loadMode]. */
    val effectiveLoadMode: LoadMode? get() = LoadMode.effective(loadMode, traits)

    val muscles: MuscleParticipations get() = MuscleParticipations.resolve(muscleGroups, primaryGroup)
}
