package com.loggym.data.mapper

import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.data.local.entity.PlanEntity
import com.loggym.data.local.entity.SessionEntity
import com.loggym.data.local.entity.SessionSetEntity
import com.loggym.data.local.relation.PlanWithWorkouts
import com.loggym.data.local.relation.SessionExerciseWithSets
import com.loggym.data.local.relation.SessionWithExercises
import com.loggym.data.local.relation.WorkoutWithExercises
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.Plan
import com.loggym.domain.model.PlanSummary
import com.loggym.domain.model.Session
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.Workout
import com.loggym.domain.model.WorkoutExercise
import java.time.Duration

fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    muscles = muscles,
    description = description,
    userNote = userNote,
    isCustom = isCustom,
    trackingType = trackingType,
    isUnilateral = isUnilateral,
    equipment = equipment,
    isAlternating = isAlternating,
    prefillOverride = prefillOverride,
    catalog = nativeKey?.let { com.loggym.data.seed.NativeExercises.byKey[it]?.catalog },
    overrides = overrides,
    baseKey = baseKey,
    type = com.loggym.domain.model.VariationType(variationKey, variationName
        ?: variationKey?.let { com.loggym.data.seed.NativeExercises.typeName(baseKey, it) }),
    inLibrary = inLibrary,
    traits = traits,
    shortTitle = com.loggym.data.seed.NativeExercises.shortTitle(this),
    loadMode = loadMode,
)

fun PlanEntity.toSummary() = PlanSummary(id = id, name = name, isActive = isActive)

fun PlanWithWorkouts.toDomain() = Plan(
    id = plan.id,
    name = plan.name,
    isActive = plan.isActive,
    workouts = workouts.map { it.toDomain() }.sortedBy { it.position },
)

fun WorkoutWithExercises.toDomain() = Workout(
    id = workout.id,
    planId = workout.planId,
    name = workout.name,
    position = workout.position,
    color = workout.color ?: com.loggym.domain.model.LegacyWorkoutColors.toRgb(null, workout.position, workout.name),
    exercises = exercises
        .map { item ->
            val prescription = item.workoutExercise
            WorkoutExercise(
                id = prescription.id,
                exercise = item.exercise.toDomain(),
                position = prescription.position,
                target = prescription.target(),
            )
        }
        .sortedBy { it.position },
)

fun SessionEntity.toSummary() = SessionSummary(
    id = id,
    planName = planName,
    workoutName = workoutName,
    startedAt = startedAt,
    finishedAt = finishedAt,
    isPartial = isPartial,
    workoutColor = workoutColor ?: com.loggym.domain.model.LegacyWorkoutColors.toRgb(null, null, workoutName),
)

fun com.loggym.data.local.dao.SessionHistoryRow.toSummary() = SessionSummary(
    id = id,
    planName = planName,
    workoutName = workoutName,
    startedAt = startedAt,
    finishedAt = finishedAt,
    isPartial = isPartial,
    exerciseCount = exerciseCount,
    completedSetCount = completedSets,
    volumeKg = volumeKg?.let { java.math.BigDecimal.valueOf(it).setScale(2, java.math.RoundingMode.HALF_UP).toDouble() },
    workoutColor = workoutColor ?: com.loggym.domain.model.LegacyWorkoutColors.toRgb(null, workoutPosition, workoutName),
)

/** Vale a classificação atual do cadastro; a do treino só quando o exercício não existe mais. */
private fun currentMuscles(currentGroups: Map<com.loggym.domain.model.MuscleGroupId, Int>?, currentPrimary: com.loggym.domain.model.MuscleGroupId?,
    groups: Map<com.loggym.domain.model.MuscleGroupId, Int>, primary: com.loggym.domain.model.MuscleGroupId?): MuscleParticipations =
    if (currentGroups != null) MuscleParticipations.resolve(currentGroups, currentPrimary) else MuscleParticipations.resolve(groups, primary)

/** Reúne as linhas de cada ocorrência, mantendo a ordem da consulta. */
internal fun List<com.loggym.data.local.dao.PerformedSetRow>.toPerformedExercises(): List<com.loggym.domain.model.PerformedExercise> =
    groupBy { it.set.sessionExerciseId }.values.map { rows ->
        val row = rows.first()
        com.loggym.domain.model.PerformedExercise(row.sessionId, row.startedAt, row.isPartial, row.exerciseId, row.exerciseName,
            currentMuscles(row.currentGroups, row.currentPrimary, row.muscleGroups, row.primaryGroup), row.trackingType,
            row.targetSets, row.repMax, row.plannedId, rows.map { it.set.toDomain() },
            com.loggym.domain.model.WorkoutOrigin(row.planId, row.planName, row.workoutId, row.workoutName,
                row.workoutColor ?: com.loggym.domain.model.LegacyWorkoutColors.toRgb(null, null, row.workoutName)),
            recordedMuscles = MuscleParticipations.resolve(row.muscleGroups, row.primaryGroup), loadMode = row.loadMode)
    }

internal fun com.loggym.data.local.dao.PlannedExerciseRow.toDomain() = com.loggym.domain.model.SessionPlannedExercise(planned.sessionId,
    planned.toDomain().copy(muscles = currentMuscles(currentGroups, currentPrimary, planned.muscleGroups, planned.primaryGroup)),
    recordedMuscles = MuscleParticipations.resolve(planned.muscleGroups, planned.primaryGroup))

internal fun com.loggym.data.local.dao.HistoryExerciseRow.toDomain(): com.loggym.domain.logic.HistoryExerciseTotals {
    val muscles = currentMuscles(currentGroups, currentPrimary, muscleGroups, primaryGroup)
    return com.loggym.domain.logic.HistoryExerciseTotals(sessionId, exerciseId, exerciseName, muscles, completedSets, volumeKg)
}

fun SessionWithExercises.toDomain() = Session(
    id = session.id,
    status = session.status,
    planName = session.planName,
    workoutName = session.workoutName,
    startedAt = session.startedAt,
    finishedAt = session.finishedAt,
    restTimer = restTimerOf(session),
    exercises = exercises.map { it.toDomain() }.sortedBy { it.position },
    sourceWorkoutId = session.sourceWorkoutId,
    sourcePlanId = session.sourcePlanId,
    isPartial = session.isPartial,
    setTimer = setTimerOf(session, exercises),
    workoutColor = session.workoutColor,
    restBetweenSides = session.restBetweenSides,
    restSetId = session.restSetId,
)

internal fun SessionExerciseWithSets.toDomain() = SessionExercise(
    id = exercise.id,
    exerciseId = exercise.exerciseId,
    name = exercise.exerciseName,
    muscles = MuscleParticipations.resolve(exercise.muscleGroups, exercise.primaryGroup),
    position = exercise.position,
    trackingType = exercise.trackingType,
    isUnilateral = exercise.isUnilateral,
    note = exercise.note,
    equipment = exercise.equipment,
    isAlternating = exercise.isAlternating,
    target = exerciseTarget(exercise.targetSets, exercise.repMin, exercise.repMax, exercise.restSeconds, exercise.targetDurationSeconds, exercise.sideRestSeconds),
    plannedId = exercise.plannedId,
    loadMode = exercise.loadMode,
    sets = sets.map { it.toDomain() }.sortedBy { it.position },
)

internal fun com.loggym.data.local.entity.SessionPlannedExerciseEntity.toDomain() = com.loggym.domain.model.PlannedExercise(
    id = id,
    exerciseId = exerciseId,
    name = exerciseName,
    muscles = MuscleParticipations.resolve(muscleGroups, primaryGroup),
    position = position,
    trackingType = trackingType,
    targetSets = targetSets,
    repMin = repMin,
    repMax = repMax,
    targetDurationSeconds = targetDurationSeconds,
)

private fun SessionSetEntity.toDomain() = SessionSet(
    id = id,
    position = position,
    weightKg = weightKg,
    reps = reps,
    isCompleted = isCompleted,
    durationSeconds = durationSeconds,
    sidesSplit = sidesSplit,
    weightKgRight = weightKgRight,
    repsRight = repsRight,
    durationSecondsRight = durationSecondsRight,
    confirmedSide = confirmedSide.takeUnless { isCompleted },
    completedAt = completedAt,
)

/** Unilateral sem lado definido conta os dois em sequência; com lado definido, só ele. */
private fun setTimerOf(session: SessionEntity, exercises: List<SessionExerciseWithSets>): com.loggym.domain.logic.SetTimer? {
    val setId = session.setTimerSetId ?: return null
    val startedAt = session.setTimerStartedAt ?: return null
    val target = session.setTimerTargetSeconds ?: return null
    val owner = exercises.firstOrNull { e -> e.sets.any { it.id == setId && !it.isCompleted } } ?: return null
    return com.loggym.domain.logic.SetTimer(setId, startedAt, target,
        if (owner.exercise.isUnilateral && session.setTimerSide == null) 2 else 1,
        session.setTimerSwitchSeconds ?: com.loggym.domain.logic.SetTimer.SWITCH_SECONDS, session.setTimerSide)
}

private fun restTimerOf(session: SessionEntity): RestTimer? {
    val startedAt = session.restStartedAt ?: return null
    val endsAt = session.restEndsAt ?: return null
    return RestTimer(startedAt = startedAt, endsAt = endsAt)
}

internal fun com.loggym.data.local.entity.WorkoutExerciseEntity.target() =
    exerciseTarget(targetSets, repMin, repMax, restSeconds, targetDurationSeconds, sideRestSeconds)

private fun exerciseTarget(targetSets: Int, repMin: Int?, repMax: Int?, restSeconds: Int, duration: Int?, sideRest: Int?) =
    if (duration != null) ExerciseTarget.Timed(targetSets, duration, Duration.ofSeconds(restSeconds.toLong()), sideRest)
    else ExerciseTarget.Repetitions(targetSets, requireNotNull(repMin), requireNotNull(repMax), Duration.ofSeconds(restSeconds.toLong()), sideRest)

/** As linhas de uma versão vêm juntas, da versão mais recente à mais antiga. */
internal fun List<com.loggym.data.local.dao.PlanVersionRow>.toPlanVersions() = groupBy { it.id }.values.map { rows ->
    val version = rows.first()
    com.loggym.domain.model.PlanVersion(version.id, version.planId, version.planName, version.startedAt, version.endedAt, rows.mapNotNull { row ->
        row.exerciseId?.let { com.loggym.domain.model.PlanVersionExercise(it, row.exerciseName.orEmpty(),
            MuscleParticipations.resolve(row.muscleGroups.orEmpty(), row.primaryGroup), row.targetSets ?: 0,
            MuscleParticipations.resolve(row.recordedGroups.orEmpty(), row.recordedPrimary)) }
    })
}
