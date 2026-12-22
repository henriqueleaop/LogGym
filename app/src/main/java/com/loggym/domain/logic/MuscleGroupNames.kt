package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroup

/** Rótulos dos grupos nativos, que ficam nos recursos de texto; aqui servem para impedir nomes repetidos. */
fun interface NativeMuscleGroupNames {
    fun nameOf(group: MuscleGroup): String
}

/** UX-FB-22: nomes de grupo comparados sem diferenciar maiúsculas, acentos e espaços. */
object MuscleGroupNames {
    const val MAX_LENGTH = 60

    fun clean(name: String): String = ExerciseNames.clean(name)

    fun key(name: String): String = ExerciseNames.searchKey(name)
}
