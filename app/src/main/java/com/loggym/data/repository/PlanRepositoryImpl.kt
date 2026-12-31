package com.loggym.data.repository

import com.loggym.domain.logic.alphabetical
import com.loggym.domain.backup.PersistenceCoordinator
import androidx.room.withTransaction
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.dao.ExerciseDao
import com.loggym.data.local.dao.PlanDao
import com.loggym.data.local.entity.PlanEntity
import com.loggym.data.local.entity.WorkoutEntity
import com.loggym.data.local.entity.WorkoutExerciseEntity
import com.loggym.data.mapper.toDomain
import com.loggym.data.mapper.toPlanVersions
import com.loggym.data.mapper.toSummary
import com.loggym.data.seed.PlanTemplates
import com.loggym.domain.model.ExerciseChoice
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.Plan
import com.loggym.domain.model.PlanSummary
import com.loggym.domain.model.PlanTemplate
import com.loggym.domain.model.PlanVersion
import com.loggym.domain.repository.PlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

class PlanRepositoryImpl @Inject constructor(
    private val database: LogGymDatabase,
    private val planDao: PlanDao,
    private val exerciseDao: ExerciseDao,
    private val clock: Clock,
    private val coordinator: PersistenceCoordinator = PersistenceCoordinator(),
) : PlanRepository {
    private val versions = PlanVersionRecorder(database, clock)
    private val variations = VariationStore(database)

    /** Edição que pode mudar as séries do plano ativo: a versão é atualizada na mesma transação. */
    private suspend fun <T> edit(block: suspend () -> T): T = coordinator.write { database.withTransaction { block().also { versions.record() } } }

    override fun templates(): List<PlanTemplate> = PlanTemplates.all

    override fun observePlans(): Flow<List<PlanSummary>> =
        planDao.observePlans().map { plans -> plans.map { it.toSummary() }.sortedWith(compareByDescending<PlanSummary> { it.isActive }.thenBy(alphabetical()) { it.name }) }

    override fun observeActivePlan(): Flow<Plan?> = planDao.observeActivePlan().map { it?.toDomain() }

    override fun observePlan(planId: Long): Flow<Plan?> = planDao.observePlan(planId).map { it?.toDomain() }

    override fun observePlanVersions(): Flow<List<PlanVersion>> = database.planVersionDao().observeRows().map { it.toPlanVersions() }

    override suspend fun createPlan(name: String): Long = coordinator.write {
        planDao.insertPlan(PlanEntity(name = requireName(name), createdAt = clock.instant()))
    }

    override suspend fun createFromTemplate(templateKey: String, activate: Boolean): Long = edit {
        val template = requireNotNull(PlanTemplates.byKey(templateKey)) { "Template desconhecido: $templateKey" }
        val nativeKeys = template.workouts.flatMap { workout -> workout.exercises.map { it.nativeKey } }.distinct()
        // UX-FB-30: o catálogo não fica gravado inteiro; o plano pronto grava as variações que usa.
        val exerciseIdsByKey = nativeKeys.associateWith { variations.native(it, inLibrary = true).id }

        val planId = planDao.insertPlan(
            PlanEntity(name = uniquePlanName(template.name), templateKey = template.key, createdAt = clock.instant()),
        )
        val colors = mutableListOf<Int>()
        for ((workoutPosition, workout) in template.workouts.withIndex()) {
            val color = com.loggym.domain.model.WorkoutColors.firstFree(colors).also(colors::add)
            val workoutId = planDao.insertWorkout(
                WorkoutEntity(planId = planId, name = workout.name, position = workoutPosition, color = color),
            )
            for ((exercisePosition, exercise) in workout.exercises.withIndex()) {
                val exerciseId = exerciseIdsByKey.getValue(exercise.nativeKey)
                planDao.insertWorkoutExercise(exercise.target.toEntity(workoutId, exerciseId, exercisePosition))
            }
        }
        if (activate) activatePlan(planId)
        planId
    }

    override suspend fun renamePlan(planId: Long, name: String) = edit {
        val cleaned = requireName(name)
        planDao.renamePlan(planId, cleaned)
        database.planVersionDao().renamePlan(planId, cleaned)
    }

    override suspend fun deletePlan(planId: Long) = edit { planDao.deletePlan(planId) }

    override suspend fun setActivePlan(planId: Long) = edit { activatePlan(planId) }

    override suspend fun addWorkout(planId: Long, name: String): Long = coordinator.write { database.withTransaction {
        // UX-FB-25: a divisão nova já nasce com a primeira cor da paleta livre no plano.
        val color = com.loggym.domain.model.WorkoutColors.firstFree(planDao.getWorkoutColors(planId))
        planDao.insertWorkout(
            WorkoutEntity(planId = planId, name = requireName(name), position = planDao.nextWorkoutPosition(planId), color = color),
        )
    }
    }

    override suspend fun renameWorkout(workoutId: Long, name: String) = coordinator.write {
        planDao.renameWorkout(workoutId, requireName(name))
    }

    override suspend fun setWorkoutColor(workoutId: Long, color: Int) = coordinator.write {
        require(com.loggym.domain.model.WorkoutColors.isValid(color)) { "Cor inválida" }
        database.withTransaction {
            planDao.setWorkoutColor(workoutId, color)
            planDao.setSessionsWorkoutColor(workoutId, color)
        }
    }

    override suspend fun deleteWorkout(workoutId: Long) = edit { planDao.deleteWorkout(workoutId) }

    override suspend fun reorderWorkouts(orderedWorkoutIds: List<Long>) = coordinator.write { database.withTransaction {
        orderedWorkoutIds.forEachIndexed { position, workoutId -> planDao.updateWorkoutPosition(workoutId, position) }
    }
    }

    override suspend fun addExerciseToWorkout(workoutId: Long, exerciseId: Long, target: ExerciseTarget): Long =
        addExerciseToWorkout(workoutId, ExerciseChoice.Existing(exerciseId), target)

    override suspend fun addExerciseToWorkout(workoutId: Long, choice: ExerciseChoice, target: ExerciseTarget): Long = edit {
        val exercise = requireNotNull(variations.resolve(choice)) { "Exercício inexistente" }
        require(exercise.trackingType == target.trackingType)
        val position = planDao.nextWorkoutExercisePosition(workoutId)
        planDao.insertWorkoutExercise(target.toEntity(workoutId, exercise.id, position))
    }

    override suspend fun updateWorkoutExercise(workoutExerciseId: Long, target: ExerciseTarget) = edit {
        val item = requireNotNull(planDao.getWorkoutExercise(workoutExerciseId))
        require(exerciseDao.getById(item.exerciseId)?.trackingType == target.trackingType)
        updateTarget(workoutExerciseId, target)
    }

    override suspend fun replaceExercise(workoutExerciseId: Long, exerciseId: Long, target: ExerciseTarget) =
        replaceExercise(workoutExerciseId, ExerciseChoice.Existing(exerciseId), target)

    override suspend fun replaceExercise(workoutExerciseId: Long, choice: ExerciseChoice, target: ExerciseTarget) = edit {
        val exercise = requireNotNull(variations.resolve(choice)) { "Exercício inexistente" }
        require(exercise.trackingType == target.trackingType)
        check(planDao.updateWorkoutExerciseIdentity(workoutExerciseId, exercise.id) == 1)
        updateTarget(workoutExerciseId, target)
    }

    private suspend fun updateTarget(workoutExerciseId: Long, target: ExerciseTarget) =
        planDao.updateWorkoutExerciseTarget(
            workoutExerciseId = workoutExerciseId,
            targetSets = target.targetSets,
            repMin = target.repMin,
            repMax = target.repMax,
            restSeconds = target.rest.seconds.toInt(),
            durationSeconds = target.durationSeconds,
            sideRestSeconds = target.sideRestSeconds,
        )

    override suspend fun removeExerciseFromWorkout(workoutExerciseId: Long) = edit {
        planDao.deleteWorkoutExercise(workoutExerciseId)
    }

    override suspend fun reorderWorkoutExercises(orderedWorkoutExerciseIds: List<Long>) = coordinator.write { database.withTransaction {
        orderedWorkoutExerciseIds.forEachIndexed { position, id -> planDao.updateWorkoutExercisePosition(id, position) }
    }
    }

    override suspend fun moveExerciseToWorkout(workoutExerciseId: Long, workoutId: Long, position: Int) = coordinator.write {
        database.withTransaction {
            val item = requireNotNull(planDao.getWorkoutExercise(workoutExerciseId)) { "Exercício fora do plano" }
            require(item.workoutId != workoutId) { "O exercício já está nesta divisão" }
            val planId = requireNotNull(planDao.getPlanIdOfWorkout(workoutId)) { "Divisão inexistente" }
            require(planDao.getPlanIdOfWorkout(item.workoutId) == planId) { "Divisão de outro plano" }
            val destination = planDao.getWorkoutExercises(workoutId)
            require(destination.none { it.exerciseId == item.exerciseId }) { "A divisão já tem este exercício" }
            val reordered = destination.toMutableList().apply { add(position.coerceIn(0, size), item) }
            planDao.getWorkoutExercises(item.workoutId).filter { it.id != item.id }
                .forEachIndexed { index, row -> planDao.updateWorkoutExercisePosition(row.id, index) }
            reordered.forEachIndexed { index, row -> check(planDao.placeWorkoutExercise(row.id, workoutId, index) == 1) }
        }
    }

    /** RF-145: "Nome", "Nome (2)", "Nome (3)"… para distinguir instâncias do mesmo template. */
    private suspend fun uniquePlanName(baseName: String): String {
        val taken = planDao.getPlanNames().toSet()
        if (baseName !in taken) return baseName
        return generateSequence(2) { it + 1 }.map { "$baseName ($it)" }.first { it !in taken }
    }

    /** RF-28/RF-29: deve ser chamada dentro de uma transação. */
    private suspend fun activatePlan(planId: Long) {
        planDao.deactivateAll()
        planDao.activate(planId)
    }

    private fun ExerciseTarget.toEntity(workoutId: Long, exerciseId: Long, position: Int) = WorkoutExerciseEntity(
        workoutId = workoutId,
        exerciseId = exerciseId,
        position = position,
        targetSets = targetSets,
        repMin = repMin,
        repMax = repMax,
        restSeconds = rest.seconds.toInt(),
        targetDurationSeconds = durationSeconds,
        sideRestSeconds = sideRestSeconds,
    )
}
