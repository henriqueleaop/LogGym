package com.loggym.ui.components

import com.loggym.domain.logic.sortedByLabel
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
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations

@StringRes
fun MuscleGroup.labelRes(): Int = when (this) {
    MuscleGroup.CHEST -> R.string.muscle_group_chest
    MuscleGroup.CHEST_UPPER -> R.string.muscle_group_chest_upper
    MuscleGroup.CHEST_MID_LOWER -> R.string.muscle_group_chest_mid_lower
    MuscleGroup.BACK -> R.string.muscle_group_back
    MuscleGroup.LATS -> R.string.muscle_group_lats
    MuscleGroup.UPPER_BACK -> R.string.muscle_group_upper_back
    MuscleGroup.LOWER_BACK -> R.string.muscle_group_lower_back
    MuscleGroup.TRAPS -> R.string.muscle_group_traps
    MuscleGroup.SHOULDERS -> R.string.muscle_group_shoulders
    MuscleGroup.FRONT_DELTS -> R.string.muscle_group_front_delts
    MuscleGroup.SIDE_DELTS -> R.string.muscle_group_side_delts
    MuscleGroup.REAR_DELTS -> R.string.muscle_group_rear_delts
    MuscleGroup.ROTATOR_CUFF -> R.string.muscle_group_rotator_cuff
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
    MuscleGroup.TRAPS_UPPER -> R.string.muscle_group_traps_upper
    MuscleGroup.TRAPS_MID_LOWER -> R.string.muscle_group_traps_mid_lower
    MuscleGroup.BICEPS_LONG -> R.string.muscle_group_biceps_long
    MuscleGroup.BICEPS_SHORT -> R.string.muscle_group_biceps_short
    MuscleGroup.BRACHIALIS -> R.string.muscle_group_brachialis
    MuscleGroup.TRICEPS_LONG -> R.string.muscle_group_triceps_long
    MuscleGroup.TRICEPS_LATERAL_MEDIAL -> R.string.muscle_group_triceps_lateral_medial
    MuscleGroup.FOREARM_FLEXORS -> R.string.muscle_group_forearm_flexors
    MuscleGroup.FOREARM_EXTENSORS -> R.string.muscle_group_forearm_extensors
    MuscleGroup.BRACHIORADIALIS -> R.string.muscle_group_brachioradialis
    MuscleGroup.RECTUS_ABDOMINIS -> R.string.muscle_group_rectus_abdominis
    MuscleGroup.OBLIQUES -> R.string.muscle_group_obliques
    MuscleGroup.DEEP_CORE -> R.string.muscle_group_deep_core
    MuscleGroup.RECTUS_FEMORIS -> R.string.muscle_group_rectus_femoris
    MuscleGroup.VASTI -> R.string.muscle_group_vasti
    MuscleGroup.GLUTE_MAX -> R.string.muscle_group_glute_max
    MuscleGroup.GLUTE_MED_MIN -> R.string.muscle_group_glute_med_min
    MuscleGroup.GASTROCNEMIUS -> R.string.muscle_group_gastrocnemius
    MuscleGroup.SOLEUS -> R.string.muscle_group_soleus
    MuscleGroup.TIBIALIS -> R.string.muscle_group_tibialis
    MuscleGroup.RHOMBOIDS -> R.string.muscle_group_rhomboids
    MuscleGroup.EXTERNAL_ROTATORS -> R.string.muscle_group_external_rotators
    MuscleGroup.SUBSCAPULARIS -> R.string.muscle_group_subscapularis
    MuscleGroup.SERRATUS -> R.string.muscle_group_serratus
    MuscleGroup.PRONATORS -> R.string.muscle_group_pronators
    MuscleGroup.SUPINATOR -> R.string.muscle_group_supinator
    MuscleGroup.HIP_FLEXORS -> R.string.muscle_group_hip_flexors
    MuscleGroup.HAMSTRINGS_BIARTICULAR -> R.string.muscle_group_hamstrings_biarticular
    MuscleGroup.BICEPS_FEMORIS_SHORT -> R.string.muscle_group_biceps_femoris_short
    MuscleGroup.ADDUCTOR_MAGNUS -> R.string.muscle_group_adductor_magnus
    MuscleGroup.ADDUCTORS_OTHER -> R.string.muscle_group_adductors_other
}

/** Grupos personalizados cadastrados, com os arquivados. [loaded] distingue "ainda lendo" de "nenhum". */
class MuscleGroupCatalog(val custom: List<CustomMuscleGroup> = emptyList(), val loaded: Boolean = false) {
    private val byId = custom.associateBy { it.id }
    operator fun get(id: MuscleGroupId): CustomMuscleGroup? = byId[id]
    val hierarchy = MuscleHierarchy(custom)

    /** Um principal arquivado leva os subgrupos junto. */
    fun isArchived(id: MuscleGroupId): Boolean = byId[id]?.let { it.isArchived || it.parent?.let(::isArchived) == true } == true
    fun exists(id: MuscleGroupId): Boolean = id is MuscleGroup || id in byId
}

/** UX-FB-22: preenchido na raiz do app; renomear ou arquivar um grupo atualiza todas as telas de uma vez. */
val LocalMuscleGroups = compositionLocalOf { MuscleGroupCatalog() }

internal fun MuscleGroupId.name(resources: Resources, catalog: MuscleGroupCatalog): String =
    if (this is MuscleGroup) resources.getString(labelRes()) else catalog[this]?.name.orEmpty()

@Composable
fun MuscleGroupId.label(): String = name(LocalResources.current, LocalMuscleGroups.current)

/** Rótulo dos seletores: um grupo arquivado só aparece onde ainda é usado, e identificado. */
@Composable
fun MuscleGroupId.optionLabel(): String =
    if (LocalMuscleGroups.current.isArchived(this)) stringResource(R.string.muscle_group_archived_label, label()) else label()

/** Ordem alfabética do rótulo em português (acentos não mudam a posição), para filtros e seletores. */
fun sortedMuscleGroups(groups: Collection<MuscleGroupId> = MuscleGroup.roots, label: (MuscleGroupId) -> String): List<MuscleGroupId> =
    groups.sortedByLabel(label)

/** Grupo principal com os subgrupos disponíveis para escolha. */
data class MuscleGroupOption(val group: MuscleGroupId, val subgroups: List<MuscleGroupId>)

/** Nativos, personalizados ativos e os que saíram das escolhas mas estão em [used], em dois níveis e em ordem alfabética. */
@Composable
fun rememberMuscleGroupOptions(used: Set<MuscleGroupId> = emptySet()): List<MuscleGroupOption> {
    val resources = LocalResources.current
    val catalog = LocalMuscleGroups.current
    return remember(resources, catalog, used) {
        val groups = MuscleGroup.entries.filter { it in MuscleGroup.offered || it in used } + catalog.custom.map { it.id }.filter { !catalog.isArchived(it) || it in used }
        val children = groups.filter { catalog.hierarchy.parentOf(it) != null }.groupBy { catalog.hierarchy.rootOf(it) }
        val roots = groups.filter { catalog.hierarchy.parentOf(it) == null } + children.keys
        sortedMuscleGroups(roots.distinct()) { it.name(resources, catalog) }.map { root ->
            MuscleGroupOption(root, sortedMuscleGroups(children[root].orEmpty()) { it.name(resources, catalog) })
        }
    }
}

/** O principal, os demais da maior para a menor participação e, no empate, em ordem alfabética. */
internal fun MuscleParticipations.ordered(name: (MuscleGroupId) -> String): List<MuscleGroupId> =
    groups.sortedByLabel(name).sortedWith(compareBy<MuscleGroupId> { it != primary }.thenByDescending { factors[it] })

@Composable
internal fun MuscleParticipations.ordered(): List<MuscleGroupId> {
    val resources = LocalResources.current
    val catalog = LocalMuscleGroups.current
    return remember(this, resources, catalog) { ordered { it.name(resources, catalog) } }
}

/** Grupos principais separados por vírgula, com o do exercício primeiro; os subgrupos ficam nos detalhes. */
@Composable
fun MuscleParticipations.labels(): String {
    val hierarchy = LocalMuscleGroups.current.hierarchy
    return ordered().map(hierarchy::rootOf).distinct().map { it.label() }.joinToString(", ")
}

/** "Dorsais 1 · Bíceps 0,5", com o principal primeiro. Só o grupo, onde há subgrupos, aparece como "Costas (sem subgrupo)". */
@Composable
fun MuscleParticipations.factorLabels(): String {
    val withSubgroups = rememberMuscleGroupOptions(groups).filter { it.subgroups.isNotEmpty() }.map { it.group }
    return ordered().map { group ->
        val label = if (group in withSubgroups) stringResource(R.string.muscle_group_no_subgroup, group.label()) else group.label()
        "$label ${MuscleFactors.format(factors.getValue(group))}"
    }.joinToString(" · ")
}
