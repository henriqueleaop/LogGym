package com.loggym.ui.components

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import java.text.Collator
import java.util.Locale

@StringRes
fun MuscleGroup.labelRes(): Int = when (this) {
    MuscleGroup.CHEST -> R.string.muscle_group_chest
    MuscleGroup.BACK -> R.string.muscle_group_back
    MuscleGroup.TRAPS -> R.string.muscle_group_traps
    MuscleGroup.SHOULDERS -> R.string.muscle_group_shoulders
    MuscleGroup.BICEPS -> R.string.muscle_group_biceps
    MuscleGroup.TRICEPS -> R.string.muscle_group_triceps
    MuscleGroup.FOREARMS -> R.string.muscle_group_forearms
    MuscleGroup.ABS -> R.string.muscle_group_abs
    MuscleGroup.QUADS -> R.string.muscle_group_quads
    MuscleGroup.HAMSTRINGS -> R.string.muscle_group_hamstrings
    MuscleGroup.GLUTES -> R.string.muscle_group_glutes
    MuscleGroup.CALVES -> R.string.muscle_group_calves
    MuscleGroup.ADDUCTORS -> R.string.muscle_group_adductors
    MuscleGroup.ABDUCTORS -> R.string.muscle_group_abductors
}

/** Grupos personalizados cadastrados, com os arquivados. [loaded] distingue "ainda lendo" de "nenhum". */
class MuscleGroupCatalog(val custom: List<CustomMuscleGroup> = emptyList(), val loaded: Boolean = false) {
    private val byId = custom.associateBy { it.id }
    operator fun get(id: MuscleGroupId): CustomMuscleGroup? = byId[id]
    fun isArchived(id: MuscleGroupId): Boolean = byId[id]?.isArchived == true
    fun exists(id: MuscleGroupId): Boolean = id is MuscleGroup || id in byId
}

/** UX-FB-22: preenchido na raiz do app; renomear ou arquivar um grupo atualiza todas as telas de uma vez. */
val LocalMuscleGroups = compositionLocalOf { MuscleGroupCatalog() }

private fun MuscleGroupId.name(resources: Resources, catalog: MuscleGroupCatalog): String =
    if (this is MuscleGroup) resources.getString(labelRes()) else catalog[this]?.name.orEmpty()

@Composable
fun MuscleGroupId.label(): String = name(LocalResources.current, LocalMuscleGroups.current)

/** Rótulo dos seletores: um grupo arquivado só aparece onde ainda é usado, e identificado. */
@Composable
fun MuscleGroupId.optionLabel(): String =
    if (LocalMuscleGroups.current.isArchived(this)) stringResource(R.string.muscle_group_archived_label, label()) else label()

/** Ordem alfabética do rótulo em português (acentos não mudam a posição), para filtros e seletores. */
fun sortedMuscleGroups(groups: Collection<MuscleGroupId> = MuscleGroup.entries, label: (MuscleGroupId) -> String): List<MuscleGroupId> {
    val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR"))
    return groups.sortedWith { a, b -> collator.compare(label(a), label(b)) }
}

/** Nativos, personalizados ativos e os arquivados que estejam em [used]. */
@Composable
fun rememberSortedMuscleGroups(used: Set<MuscleGroupId> = emptySet()): List<MuscleGroupId> {
    val resources = LocalResources.current
    val catalog = LocalMuscleGroups.current
    return remember(resources, catalog, used) {
        val groups = MuscleGroup.entries + catalog.custom.filter { !it.isArchived || it.id in used }.map { it.id }
        sortedMuscleGroups(groups) { it.name(resources, catalog) }
    }
}

private fun MuscleParticipations.ordered() =
    groups.sortedWith(compareBy<MuscleGroupId> { it != primary }.then(MuscleGroupId.order))

/** Rótulos separados por vírgula, com o principal primeiro. */
@Composable
fun MuscleParticipations.labels(): String = ordered().map { it.label() }.joinToString(", ")

/** "Costas 1 · Bíceps 0,5", com o principal primeiro. */
@Composable
fun MuscleParticipations.factorLabels(): String =
    ordered().map { "${it.label()} ${MuscleFactors.format(factors.getValue(it))}" }.joinToString(" · ")
