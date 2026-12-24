package com.loggym.ui.exercises

import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy

/**
 * Busca por nome, exercício pai, sinônimos e marcações, ignorando acentos e maiúsculas; todos os termos precisam bater.
 * O grupo considera só a classificação principal ([Exercise.browseGroup]): um composto não se repete nos grupos coadjuvantes.
 */
fun filterExercises(exercises: List<Exercise>, query: String, group: MuscleGroupId?,
    hierarchy: MuscleHierarchy = MuscleHierarchy.NATIVE): List<Exercise> {
    val terms = ExerciseNames.searchKey(query).split(' ').filter { it.isNotEmpty() }
    return exercises.filter { exercise ->
        (group == null || hierarchy.matches(exercise, group)) && (terms.isEmpty() || run {
            val name = ExerciseNames.searchKey(exercise.name)
            terms.all { it in name || exercise.catalog?.searchText?.contains(it) == true }
        })
    }
}
