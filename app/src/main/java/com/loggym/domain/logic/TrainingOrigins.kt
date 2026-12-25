package com.loggym.domain.logic

import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.PlanSummary
import com.loggym.domain.model.WorkoutOrigin
import java.text.Collator
import java.util.Locale

enum class PlanStatus { ACTIVE, INACTIVE, DELETED }

data class WorkoutOption(val key: String, val name: String)

/** Um plano com treino concluído e as divisões feitas nele. */
data class PlanOption(val key: String, val name: String, val status: PlanStatus, val workouts: List<WorkoutOption>)

/**
 * De qual plano e divisão veio cada treino. Vale a identidade gravada ao iniciar o treino, e não o plano atual: um plano
 * inativo ou excluído continua no histórico, e duas divisões de mesmo nome em planos diferentes não se misturam. Só
 * registros sem a identidade são reunidos pelo nome.
 */
object TrainingOrigins {
    fun planKey(origin: WorkoutOrigin): String = key(origin.planId, origin.planName)
    fun workoutKey(origin: WorkoutOrigin): String = key(origin.workoutId, origin.workoutName)
    private fun key(id: Long?, name: String) = if (id != null) "id:$id" else "name:${name.trim()}"

    /** Ativo primeiro, depois inativos e excluídos, em ordem alfabética. O nome é o atual ou, se não existe mais, o último usado. */
    fun options(performed: List<PerformedExercise>, plans: List<PlanSummary>): List<PlanOption> {
        val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR"))
        val known = plans.associateBy { it.id }
        return performed.groupBy { planKey(it.origin) }.map { (key, rows) ->
            val last = rows.maxBy { it.startedAt }.origin
            val plan = last.planId?.let(known::get)
            PlanOption(key, (plan?.name ?: last.planName).trim(),
                when { plan == null -> PlanStatus.DELETED; plan.isActive -> PlanStatus.ACTIVE; else -> PlanStatus.INACTIVE },
                rows.groupBy { workoutKey(it.origin) }.map { (workout, same) -> WorkoutOption(workout, same.maxBy { it.startedAt }.origin.workoutName.trim()) }
                    .sortedWith(compareBy(collator) { it.name }))
        }.sortedWith(compareBy<PlanOption> { it.status }.thenBy(collator) { it.name })
    }

    /** Só o que foi feito no plano e, se escolhida, na divisão; nulos não restringem. */
    fun filter(performed: List<PerformedExercise>, plan: String?, workout: String?): List<PerformedExercise> = performed.filter {
        (plan == null || planKey(it.origin) == plan) && (workout == null || workoutKey(it.origin) == workout)
    }
}
