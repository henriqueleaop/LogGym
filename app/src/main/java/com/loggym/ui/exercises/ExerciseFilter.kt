package com.loggym.ui.exercises

import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy

/**
 * Busca de [ExerciseSearch], já em ordem de relevância, dentro do grupo escolhido.
 * O grupo considera só a classificação principal ([Exercise.browseGroup]): um composto não se repete nos grupos coadjuvantes.
 */
fun filterExercises(exercises: List<Exercise>, query: String, group: MuscleGroupId?,
    hierarchy: MuscleHierarchy = MuscleHierarchy.NATIVE): List<Exercise> =
    ExerciseSearch.search(if (group == null) exercises else exercises.filter { hierarchy.matches(it, group) }, query)
