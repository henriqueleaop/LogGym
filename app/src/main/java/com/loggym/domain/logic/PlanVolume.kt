package com.loggym.domain.logic

import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.Workout
import java.math.BigDecimal

/** Um exercício do plano que conta para o músculo, com a conta que levou ao valor. */
data class PlanVolumeItem(val itemId: Long, val exercise: Exercise, val workoutName: String, val sets: Int, val factor: Int, val isDirect: Boolean) {
    val equivalentSets: BigDecimal get() = equivalent(sets, factor)
}

/** Séries de um músculo, com os exercícios na ordem do plano. */
data class PlanVolumeRow(val items: List<PlanVolumeItem>) {
    val sets: MuscleSets = items.fold(MuscleSets.ZERO) { sum, item ->
        sum + if (item.isDirect) MuscleSets(item.equivalentSets, BigDecimal.ZERO) else MuscleSets(BigDecimal.ZERO, item.equivalentSets)
    }
}

/** Parte do grupo; [group] nulo reúne o que foi marcado só no principal ("sem subgrupo"). */
data class PlanVolumePart(val group: MuscleGroupId?, val row: PlanVolumeRow)

/** [parts] vazio quando nenhum exercício usa um subgrupo. As partes não somam o total do grupo. */
data class PlanVolumeGroup(val group: MuscleGroupId, val row: PlanVolumeRow, val parts: List<PlanVolumePart>)

/**
 * UX-FB-53: séries previstas por músculo em uma volta pelas divisões recebidas, com a mesma conta das Estatísticas. Vale para
 * qualquer plano, ativo ou não, e não depende de treinos feitos.
 */
data class PlanVolume(val totalSets: Int, val groups: List<PlanVolumeGroup>) {
    companion object {
        fun of(workouts: List<Workout>, hierarchy: MuscleHierarchy): PlanVolume {
            val items = workouts.flatMap { workout -> workout.exercises.map { workout.name to it } }
            fun row(isDirect: (MuscleParticipations) -> Boolean, factor: (MuscleParticipations) -> Int?) = PlanVolumeRow(items.mapNotNull { (workout, item) ->
                val muscles = item.exercise.muscles
                factor(muscles)?.let { PlanVolumeItem(item.id, item.exercise, workout, item.target.targetSets, it, isDirect(muscles)) }
            })
            fun rowOf(group: MuscleGroupId) = row({ hierarchy.isDirect(it, group) }) { hierarchy.contribution(it, group) }
            val counting = items.flatMapTo(LinkedHashSet()) { (_, item) -> hierarchy.contributing(item.exercise.muscles) }
            return PlanVolume(items.sumOf { (_, item) -> item.target.targetSets }, counting.filter { hierarchy.parentOf(it) == null }.map { group ->
                val parts = counting.filter { hierarchy.parentOf(it) == group }.map { PlanVolumePart(it, rowOf(it)) }
                val none = row({ it.primary == group || it.contribution(group) == MuscleParticipations.FULL }) { it.contribution(group) }
                PlanVolumeGroup(group, rowOf(group), if (parts.isEmpty()) parts else parts + listOfNotNull(PlanVolumePart(null, none).takeIf { none.items.isNotEmpty() }))
            })
        }
    }
}
