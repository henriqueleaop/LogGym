package com.loggym.ui.exercises.picker

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.Movement
import com.loggym.domain.logic.Place
import com.loggym.domain.logic.VariationForm
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.*
import com.loggym.ui.components.*
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.domain.logic.sortedByLabel

/*
 * O que define uma variação, em linhas com o valor atual que abrem as opções. São as mesmas no cadastro ([tag] "exercise") e na
 * escolha ("variation"), para a pessoa aprender um jeito só.
 */

/** As opções de uma característica como aparecem na tela: em escala, a ordem dela; se não, alfabética pelo nome mostrado. */
internal fun List<VariationTrait>.ordered(kind: TraitKind, label: (VariationTrait) -> String): List<VariationTrait> = if (kind.isScale) this else sortedByLabel(label)

@Composable
internal fun List<VariationTrait>.ordered(kind: TraitKind): List<VariationTrait> = LocalResources.current.let { resources -> ordered(kind) { resources.getString(it.labelRes()) } }

/** O tipo padrão, os outros em ordem alfabética e, no fim, "Nova", que abre o nome livre ([newType]) abaixo da linha. */
@Composable
internal fun TypeRows(options: VariationOptions, selected: VariationForm, newType: String?, enabled: Boolean, rowTag: String,
    onNewType: (String) -> Unit, onMovement: (Movement) -> Unit, onPlace: (Movement, Place) -> Unit) {
    val standard = stringResource(R.string.picker_standard_type)
    val movements = remember(options, selected, newType == null) { options.movements(selected.type.takeIf { newType == null }).sortedByLabel { it.name.orEmpty() } }
    val current = movements.firstOrNull { newType == null && options.isIn(selected, it) }
    FormDropdownRow(stringResource(R.string.picker_type), movements.map { it to (it.name ?: standard) } + (null to stringResource(R.string.picker_new_type)),
        current, enabled, rowTag, { "variation-type-${it?.id ?: "new"}" }, isAction = { it == null }) { if (it == null) onNewType("") else onMovement(it) }
    if (current != null && current.places.size > 1) FormDropdownRow(stringResource(R.string.detail_support),
        current.places.map { it to (it.name ?: it.type.name.orEmpty()) }.sortedByLabel { it.second }, current.places.first { it.type.id == selected.type.id }, enabled,
        "$rowTag-detail", { "variation-detail-${it.type.id}" }) { onPlace(current, it) }
    if (newType != null) SupportedField(stringResource(R.string.picker_new_type_hint), Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small)) {
        NameField(newType, { onNewType(it.take(VariationType.MAX_LENGTH)) }, Modifier.testTag("variation-type-name"), label = stringResource(R.string.picker_new_type_name))
    }
}

/** Todas opcionais. Em [presumed], o que as outras já dizem, no lugar de "Não informado". As de [main] ficam à vista; as outras de [kinds], em "Mais características", depois delas e em ordem alfabética. */
@Composable
internal fun TraitRows(traits: VariationTraits, kinds: List<TraitKind>, main: List<TraitKind>, tag: String, optionsOf: (TraitKind) -> List<VariationTrait>,
    presumed: Map<TraitKind, VariationTrait> = emptyMap(), onChange: (VariationTraits) -> Unit) {
    // As que estavam à vista ao abrir o resto: informar uma das outras não a tira do lugar.
    var opened by rememberSaveable { mutableStateOf<List<String>?>(null) }
    val none = stringResource(R.string.trait_none)
    val resources = LocalResources.current
    val shown = opened?.let { first -> kinds.partition { it.key in first }.let { (before, rest) -> before + rest.sortedByLabel { resources.getString(it.labelRes()) } } } ?: main
    shown.forEach { kind ->
        val guess = presumed[kind]
        val unset = guess?.let { stringResource(R.string.trait_presumed_by_grip, stringResource(it.labelRes())) } ?: none
        FormDropdownRow(stringResource(kind.labelRes()), listOf<Pair<VariationTrait?, String>>(null to unset) + optionsOf(kind).ordered(kind).map { it to stringResource(it.labelRes()) },
            traits[kind], enabled = true, "$tag-trait-${kind.key}", { "variation-trait-${it?.code ?: "none"}" },
            help = kind.hintRes()?.let { stringResource(it) },
            sketch = if (kind.hasSketch) ({ TraitSketch(kind, it ?: guess) }) else null) { onChange(traits.with(kind, it)) }
    }
    if (opened == null && kinds.size > main.size) FormActionRow(stringResource(R.string.trait_more), enabled = true, { opened = main.map { it.key } }, Modifier.testTag("$tag-traits-more"), icon = Icons.Filled.Add)
}

/** Os de [common] vêm antes na lista completa. Uma máquina mostra os detalhes dela. */
@Composable
internal fun EquipmentRow(selected: Equipment?, common: List<Equipment>, allowsNone: Boolean, loaded: Boolean, bilateral: Boolean, tag: String, onSelect: (Equipment?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val family = selected?.family
    FormValueRow(stringResource(R.string.equipment_title), stringResource(family?.labelRes() ?: R.string.picker_no_equipment), enabled = true, "$tag-equipment",
        when (selected.takeIf { loaded }) {
            Equipment.DUMBBELLS -> stringResource(R.string.equipment_dumbbells_hint)
            Equipment.CABLES -> stringResource(R.string.equipment_cables_hint)
            else -> null
        }) { choosing = true }
    // Num exercício de tempo não há carga a detalhar; o que já foi informado continua visível.
    if (selected != null && selected.isMachine && (loaded || selected != Equipment.MACHINE))
        Box(Modifier.padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, bottom = LogGymSpacing.small)) { MachineDetails(selected, "$tag-equipment", bilateral, onSelect) }
    if (choosing) EquipmentDialog(family, "$tag-equipment", allowsNone, common, onDismiss = { choosing = false }) { option ->
        choosing = false
        if (option != family) onSelect(option)
    }
}

internal fun LoadMode.labelRes(): Int = when (this) {
    LoadMode.TOTAL -> R.string.load_mode_total
    LoadMode.PER_SIDE -> R.string.load_mode_per_side
    LoadMode.ASSISTANCE -> R.string.load_mode_assistance
    LoadMode.NOT_KG -> R.string.load_mode_not_kg
}

private fun LoadMode.hintRes(): Int = when (this) {
    LoadMode.TOTAL -> R.string.load_mode_total_hint
    LoadMode.PER_SIDE -> R.string.load_mode_per_side_hint
    LoadMode.ASSISTANCE -> R.string.load_mode_assistance_hint
    LoadMode.NOT_KG -> R.string.load_mode_not_kg_hint
}

/** UX-FB-60: o que a pessoa anota. Sem escolha, vale o que o equipamento e a execução pedem ([doubled]) ou a ajuda da máquina. */
@Composable
internal fun LoadModeRow(selected: LoadMode?, traits: VariationTraits, doubled: Boolean, tag: String, onSelect: (LoadMode?) -> Unit) {
    val effective = LoadMode.effective(selected, traits)
    FormDropdownRow(stringResource(R.string.load_mode_title), listOf<Pair<LoadMode?, String>>(null to stringResource(R.string.load_mode_default)) + LoadMode.entries.map { it to stringResource(it.labelRes()) }.sortedByLabel { it.second },
        selected, enabled = true, "$tag-load", { "$tag-load-${it?.key ?: "default"}" },
        stringResource(effective?.hintRes() ?: if (doubled) R.string.load_mode_default_doubled_hint else R.string.load_mode_default_single_hint), onSelect = onSelect)
}

@Composable
internal fun ExecutionRow(selected: Execution, tag: String, onSelect: (Execution) -> Unit) =
    FormDropdownRow(stringResource(R.string.exercise_execution), Execution.entries.map { it to stringResource(it.labelRes()) }.sortedByLabel { it.second }, selected, enabled = true,
        "$tag-execution", { "$tag-${it.name.lowercase()}" }, when (selected) {
            Execution.BILATERAL -> null
            Execution.UNILATERAL -> stringResource(R.string.exercise_unilateral_hint)
            Execution.ALTERNATING -> stringResource(R.string.exercise_alternating_hint)
        }, onSelect = onSelect)
