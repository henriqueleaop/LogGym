package com.loggym.ui.exercises.picker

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
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.*
import com.loggym.ui.components.*
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.sortedByLabel

/*
 * O que define uma variação, em linhas com o valor atual que abrem as opções. São as mesmas no cadastro ([tag] "exercise") e na
 * escolha ("variation"), para a pessoa aprender um jeito só.
 */

/** Os tipos do pai e, no fim, "Nova", que abre o nome livre ([newType]) abaixo da linha. */
@Composable
internal fun TypeRows(options: VariationOptions, selected: VariationType, newType: String?, enabled: Boolean, rowTag: String,
    onNewType: (String) -> Unit, onMovement: (Movement) -> Unit, onDetail: (VariationType) -> Unit) {
    val standard = stringResource(R.string.picker_standard_type)
    val movements = remember(options, selected, newType == null) { options.movements(selected.takeIf { newType == null }) }
    val current = movements.firstOrNull { newType == null && selected in it }
    FormDropdownRow(stringResource(R.string.picker_type), movements.map { it to (it.name ?: standard) } + (null to stringResource(R.string.picker_new_type)),
        current, enabled, rowTag, { "variation-type-${it?.id ?: "new"}" }, isAction = { it == null }) { if (it == null) onNewType("") else onMovement(it) }
    if (current != null && current.types.size > 1) FormDropdownRow(stringResource(R.string.detail_support),
        current.types.map { it to (options.detailOf(it)?.name ?: it.name.orEmpty()) }.sortedByLabel { it.second }, current.types.first { it.id == selected.id }, enabled,
        "$rowTag-detail", { "variation-detail-${it.id}" }, onSelect = onDetail)
    if (newType != null) SupportedField(stringResource(R.string.picker_new_type_hint), Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small)) {
        NameField(newType, { onNewType(it.take(VariationType.MAX_LENGTH)) }, Modifier.testTag("variation-type-name"), label = stringResource(R.string.picker_new_type_name))
    }
}

/** Todas opcionais. As de [main] ficam à vista; as outras de [kinds], em "Mais características". */
@Composable
internal fun TraitRows(traits: VariationTraits, kinds: List<TraitKind>, main: List<TraitKind>, tag: String, optionsOf: (TraitKind) -> List<VariationTrait>,
    onChange: (VariationTraits) -> Unit) {
    var all by rememberSaveable { mutableStateOf(false) }
    val none = stringResource(R.string.trait_none)
    (if (all) kinds else main).forEach { kind ->
        FormDropdownRow(stringResource(kind.labelRes()), listOf<Pair<VariationTrait?, String>>(null to none) + optionsOf(kind).map { it to stringResource(it.labelRes()) },
            traits[kind], enabled = true, "$tag-trait-${kind.key}", { "variation-trait-${it?.code ?: "none"}" },
            help = if (kind == TraitKind.ELBOW) stringResource(R.string.trait_elbow_hint) else null) { onChange(traits.with(kind, it)) }
    }
    if (!all && kinds.size > main.size) FormActionRow(stringResource(R.string.trait_more), enabled = true, { all = true }, Modifier.testTag("$tag-traits-more"), icon = Icons.Filled.Add)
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

@Composable
internal fun ExecutionRow(selected: Execution, tag: String, onSelect: (Execution) -> Unit) =
    FormDropdownRow(stringResource(R.string.exercise_execution), Execution.entries.map { it to stringResource(it.labelRes()) }, selected, enabled = true,
        "$tag-execution", { "$tag-${it.name.lowercase()}" }, when (selected) {
            Execution.BILATERAL -> null
            Execution.UNILATERAL -> stringResource(R.string.exercise_unilateral_hint)
            Execution.ALTERNATING -> stringResource(R.string.exercise_alternating_hint)
        }, onSelect = onSelect)
