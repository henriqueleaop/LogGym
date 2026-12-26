package com.loggym.ui.exercises.picker

import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.ui.plans.TargetForm

/** Como tocar no pai e na variação [exercise] já gravada. */
internal fun ExercisePicker.choose(exercise: Exercise, library: ExerciseLibrary) =
    pick(ExerciseSearch.BaseMatch(checkNotNull(library.base(exercise.baseKey)), exercise.combination), library)

internal fun ExercisePicker.target(transform: (TargetForm) -> TargetForm) = change { it.copy(target = transform(it.target), targetError = null) }

/** Biblioteca com um pai próprio para cada exercício. */
internal fun libraryOf(vararg exercises: Exercise) = exercises.map { it.copy(baseKey = "base-${it.id}") }.let { own ->
    ExerciseLibrary(own.map { ExerciseBase(it.baseKey, it.name, it.mainGroup, isCustom = true) }, own)
}
