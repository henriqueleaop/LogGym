package com.loggym.ui.exercises

import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.ui.exercises.picker.ExerciseLibrary
import kotlinx.serialization.Serializable

/** Sem busca; com texto, a ordem é sempre a da melhor correspondência. */
enum class LibrarySort { NAME, RECENT, MOST_TRAINED }

/** Recortes da lista; mais de um exige todos. Os dois últimos olham o exercício pai: quantas articulações se movem, não quais músculos contam. */
enum class LibraryUse { TRAINED, SAVED, MINE, COMPOUND, ISOLATED;
    /** Um exercício não é os dois. */
    val opposite: LibraryUse? get() = when (this) { COMPOUND -> ISOLATED; ISOLATED -> COMPOUND; else -> null }
}

/** UX-FB-49: filtros e ordem da tela de Exercícios, além da busca e do grupo muscular. */
@Serializable
data class LibraryFilter(val sort: LibrarySort = LibrarySort.NAME, val uses: Set<LibraryUse> = emptySet(), val equipment: Equipment? = null,
    /** Mostra as variações da pessoa debaixo de cada exercício pai. Como a ordem, é um jeito de ver e não um filtro. */
    val byVariation: Boolean = false) {
    /** A ordem não esconde nada, então não conta como filtro. */
    val isActive: Boolean get() = uses.isNotEmpty() || equipment != null

    fun toggled(use: LibraryUse) = copy(uses = if (use in uses) uses - use else uses - setOfNotNull(use.opposite) + use)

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

    /**
     * As variações gravadas de cada pai de [matches], na mesma ordem dele. Aqui os recortes valem para a própria variação, e um
     * pai sem nenhuma que sirva não aparece. Quando a busca é só o nome do pai, entram todas as dele.
     */
    fun groups(library: ExerciseLibrary, matches: List<ExerciseSearch.BaseMatch>, query: String, group: MuscleGroupId?, hierarchy: MuscleHierarchy): List<VariationGroup> {
        val found = if (query.isBlank()) null else ExerciseSearch.search(library.exercises, query).mapTo(HashSet()) { it.id }
        val order = library.byLastTrained { exercise -> uses.all { fits(exercise, it, library) } && (equipment == null || exercise.equipment?.family == equipment) &&
            (group == null || hierarchy.matches(exercise, group)) }.groupBy { it.baseKey }
        return matches.mapNotNull { match ->
            val own = order[match.base.key].orEmpty().filter { found == null || match.variation == null || it.id in found }
            if (own.isEmpty()) null else VariationGroup(match.base, own)
        }
    }

    private fun fits(base: ExerciseBase, use: LibraryUse, library: ExerciseLibrary): Boolean = when (use) {
        LibraryUse.COMPOUND -> base.isCompound == true
        LibraryUse.ISOLATED -> base.isCompound == false
        else -> library.variationsOf(base.key).any { fits(it, use, library) }
    }

    private fun fits(exercise: Exercise, use: LibraryUse, library: ExerciseLibrary): Boolean = when (use) {
        LibraryUse.TRAINED -> exercise.id in library.training
        LibraryUse.SAVED -> exercise.inLibrary
        LibraryUse.MINE -> exercise.isCustom
        // Já conferido no pai, que chega em [groups] filtrado.
        LibraryUse.COMPOUND, LibraryUse.ISOLATED -> true
    }
}

/** Um exercício pai com as variações da pessoa que servem ao filtro, das treinadas há menos tempo às nunca treinadas. */
data class VariationGroup(val base: ExerciseBase, val variations: List<Exercise>)
