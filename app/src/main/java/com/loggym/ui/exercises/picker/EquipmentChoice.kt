package com.loggym.ui.exercises.picker

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import com.loggym.ui.util.sortedByEquipment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.MachineLoad
import com.loggym.ui.components.ChoiceChip
import com.loggym.ui.components.InfoTip
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.components.labelRes
import com.loggym.ui.theme.LogGymSpacing

/** UX-FB-42: a lista completa. Dentro de cada grupo, a tela usa a ordem alfabética. */
internal val equipmentGroups: List<Pair<Int, List<Equipment>>> = listOf(
    R.string.equipment_group_free to listOf(Equipment.BARBELL, Equipment.EZ_BAR, Equipment.DUMBBELLS, Equipment.DUMBBELL, Equipment.KETTLEBELL, Equipment.PLATE),
    R.string.equipment_group_machines to listOf(Equipment.MACHINE, Equipment.SMITH, Equipment.CABLE, Equipment.CABLES),
    R.string.equipment_group_body to listOf(Equipment.BODYWEIGHT, Equipment.BAND, Equipment.ANKLE_WEIGHT),
)

@Composable
private fun Iterable<Equipment>.alphabetical(): List<Equipment> = LocalResources.current.let { resources -> sortedByEquipment { resources.getString(it.labelRes()) } }

/** Título de um grupo de opções, com a ação dele na mesma linha: o que é ação nunca se mistura com o que é escolha. Sem largura para os dois, a ação desce. */
@Composable
internal fun ChoiceHeader(title: Int, action: Int? = null, actionTag: String = "", info: String? = null, actionIcon: ImageVector? = null, onAction: () -> Unit = {}) =
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), Modifier.weight(1f, fill = false).semantics { heading() }, style = MaterialTheme.typography.labelLarge)
            if (info != null) InfoTip(stringResource(title), info)
        }
        if (action != null) TextButton(onAction, Modifier.testTag(actionTag), contentPadding = PaddingValues(horizontal = 8.dp)) {
            if (actionIcon != null) { Icon(actionIcon, contentDescription = null, Modifier.size(18.dp)); Spacer(Modifier.width(LogGymSpacing.extraSmall)) }
            Text(stringResource(action))
        }
    }

/**
 * Equipamentos sugeridos em [common], mais o escolhido, e a lista completa em "Ver todos". Uma máquina abre os detalhes dela.
 */
@Composable
internal fun EquipmentChoice(selected: Equipment?, common: List<Equipment?>, tag: String, loaded: Boolean, bilateral: Boolean,
    onSelect: (Equipment?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val family = selected?.family
    // Quem foi escolhido em "Ver todos" continua à mão depois de desmarcado.
    val shown = remember(common) { LinkedHashSet(common) }.apply { if (family != null) add(family) }.toList()
    Column {
        ChoiceHeader(R.string.equipment_title, R.string.equipment_all, "$tag-all", info = when (selected.takeIf { loaded }) {
            Equipment.DUMBBELLS -> stringResource(R.string.equipment_dumbbells_hint)
            Equipment.CABLES -> stringResource(R.string.equipment_cables_hint)
            else -> null
        }) { choosing = true }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // "Não informado" não é um equipamento: fica no fim.
            (shown.filterNotNull().alphabetical() + shown.filter { it == null }).forEach { option ->
                ChoiceChip(option == family, { if (option != family) onSelect(option) },
                    label = { Text(stringResource(option?.labelRes() ?: R.string.picker_no_equipment)) }, modifier = Modifier.testTag("$tag-${option?.key ?: "none"}"))
            }
        }
        // Num exercício de tempo não há carga a detalhar; o que já foi informado continua visível.
        if (selected != null && selected.isMachine && (loaded || selected != Equipment.MACHINE)) MachineDetails(selected, tag, bilateral, onSelect)
    }
    if (choosing) EquipmentDialog(family, tag, allowsNone = null in common, onDismiss = { choosing = false }) { option ->
        choosing = false
        if (option != family) onSelect(option)
    }
}

/** Chave com a explicação no "i", para a linha ter só o nome. */
@Composable
internal fun InfoSwitchRow(title: String, info: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange).testTag(tag),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge)
            InfoTip(title, info)
        }
        Switch(checked, onCheckedChange = null)
    }

@Composable
internal fun MachineDetails(machine: Equipment, tag: String, bilateral: Boolean, onSelect: (Equipment) -> Unit) =
    Surface(Modifier.fillMaxWidth().padding(top = 4.dp).testTag("$tag-machine-details"), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.machine_details), Modifier.padding(top = 4.dp).semantics { heading() }, style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MachineLoad.entries.forEach { load ->
                    val chosen = machine.machineLoad == load
                    ChoiceChip(chosen, { onSelect(Equipment.machine(load.takeUnless { chosen }, machine.hasIndependentSides)) },
                        label = { Text(stringResource(if (load == MachineLoad.STACK) R.string.machine_stack else R.string.machine_plates)) },
                        modifier = Modifier.testTag("$tag-load-${load.name.lowercase()}"))
                }
            }
            InfoSwitchRow(stringResource(R.string.machine_independent), stringResource(if (bilateral) R.string.machine_independent_info else R.string.machine_independent_hint),
                machine.hasIndependentSides, "$tag-independent") { onSelect(Equipment.machine(machine.machineLoad, it)) }
        }
    }

/** A lista completa. As [suggested] vêm antes e não se repetem adiante. */
@Composable
internal fun EquipmentDialog(selected: Equipment?, tag: String, allowsNone: Boolean, suggested: List<Equipment> = emptyList(), onDismiss: () -> Unit, onSelect: (Equipment?) -> Unit) =
    LogGymDialog(onDismiss, stringResource(R.string.equipment_title), confirmButton = {}, spacing = 0.dp,
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) }) {
        @Composable
        fun option(equipment: Equipment?) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected == equipment, role = Role.RadioButton) { onSelect(equipment) }.testTag("$tag-option-${equipment?.key ?: "none"}"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioButton(selected == equipment, onClick = null)
            Text(stringResource(equipment?.labelRes() ?: R.string.picker_no_equipment), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Column(Modifier.selectableGroup()) {
            if (allowsNone) option(null)
            val groups = listOf(R.string.equipment_group_suggested to suggested) + equipmentGroups.map { (title, equipments) -> title to equipments - suggested.toSet() }
            groups.filter { it.second.isNotEmpty() }.forEach { (title, equipments) ->
                Text(stringResource(title), Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() }, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                equipments.alphabetical().forEach { option(it) }
            }
        }
    }

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
