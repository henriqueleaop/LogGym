package com.loggym.ui.exercises

import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.ui.exercises.picker.ExerciseLibrary
import kotlinx.serialization.Serializable

/** Sem busca; com texto, a ordem é sempre a da melhor correspondência. */
enum class LibrarySort { NAME, RECENT, MOST_TRAINED }

/** Recortes pelo uso que a pessoa faz; mais de um exige todos. */
enum class LibraryUse { TRAINED, SAVED, MINE }

/** UX-FB-49: filtros e ordem da tela de Exercícios, além da busca e do grupo muscular. */
@Serializable
data class LibraryFilter(val sort: LibrarySort = LibrarySort.NAME, val uses: Set<LibraryUse> = emptySet(), val equipment: Equipment? = null) {
    /** A ordem não esconde nada, então não conta como filtro. */
    val isActive: Boolean get() = uses.isNotEmpty() || equipment != null

    fun toggled(use: LibraryUse) = copy(uses = if (use in uses) uses - use else uses + use)

    fun apply(library: ExerciseLibrary, query: String, group: MuscleGroupId?, hierarchy: MuscleHierarchy): List<ExerciseSearch.BaseMatch> {
        val found = library.search(query, group, hierarchy).filter { (base) -> uses.all { fits(base, it, library) } && (equipment == null || equipment in library.equipmentsOf(base)) }
        if (query.isNotBlank()) return found
        // A ordenação é estável: quem empata, inclusive quem nunca foi treinado, continua na ordem alfabética.
        return when (sort) {
            LibrarySort.NAME -> found
            LibrarySort.RECENT -> found.sortedByDescending { library.lastTrainedIn(it.base.key)?.toEpochMilli() ?: Long.MIN_VALUE }
            LibrarySort.MOST_TRAINED -> found.sortedByDescending { library.workoutsOf(it.base.key) }
        }
    }

    private fun fits(base: ExerciseBase, use: LibraryUse, library: ExerciseLibrary): Boolean = library.variationsOf(base.key).any {
        when (use) {
            LibraryUse.TRAINED -> it.id in library.training
            LibraryUse.SAVED -> it.inLibrary
            LibraryUse.MINE -> it.isCustom
        }
    }
}
