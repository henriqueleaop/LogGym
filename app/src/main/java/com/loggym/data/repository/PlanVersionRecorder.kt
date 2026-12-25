package com.loggym.data.repository

import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.dao.PlanContentRow
import com.loggym.data.local.entity.PlanEntity
import com.loggym.data.local.entity.PlanVersionEntity
import com.loggym.data.local.entity.PlanVersionExerciseEntity
import java.time.Clock

/**
 * UX-FB-40: mantém as versões em dia com o plano ativo. Só exercícios e séries contam; nome, cor, ordem, divisão, repetições
 * e descanso não mudam o volume. Deve ser chamado dentro da transação da edição, para as duas gravações valerem juntas.
 */
internal class PlanVersionRecorder(database: LogGymDatabase, private val clock: Clock) {
    private val plans = database.planDao()
    private val versions = database.planVersionDao()

    suspend fun record() {
        val plan = plans.getActivePlan()
        val current = versions.getCurrent()
        // Um relógio atrasado não pode encerrar uma versão antes de ela começar.
        val now = maxOf(clock.instant(), current?.startedAt ?: java.time.Instant.MIN)
        if (plan == null) { current?.let { versions.setEnd(it.id, now) }; return }
        val content = versions.getPlanContent(plan.id)
        if (current != null && current.has(plan, content)) return
        if (current == null || current.wasTrained()) {
            current?.let { versions.setEnd(it.id, now) }
            save(versions.insert(PlanVersionEntity(planId = plan.id, planName = plan.name, startedAt = now)), content)
            return
        }
        // Ninguém treinou com ela: os ajustes seguidos são uma mudança só, e desfazer a mudança não deixa rastro.
        val previous = versions.getPrevious(current.id, current.startedAt)
        if (previous != null && previous.has(plan, content)) {
            versions.delete(current.id)
            versions.setEnd(previous.id, null)
        } else {
            versions.setPlan(current.id, plan.id, plan.name)
            versions.deleteExercises(current.id)
            save(current.id, content)
        }
    }

    private suspend fun PlanVersionEntity.has(plan: PlanEntity, content: List<PlanContentRow>): Boolean = planId == plan.id &&
        versions.getExercises(id).associate { it.exerciseId to it.targetSets } == content.associate { it.exerciseId to it.targetSets }

    /** A versão inicial já valia antes de ser registrada; por isso qualquer treino anterior conta. */
    private suspend fun PlanVersionEntity.wasTrained() = if (isBaseline) versions.hasSessions() else versions.hasSessionsSince(startedAt)

    private suspend fun save(versionId: Long, content: List<PlanContentRow>) = versions.insertExercises(content.map {
        PlanVersionExerciseEntity(versionId = versionId, exerciseId = it.exerciseId, exerciseName = it.name, muscleGroups = it.muscleGroups,
            primaryGroup = it.primaryGroup, targetSets = it.targetSets)
    })
}
