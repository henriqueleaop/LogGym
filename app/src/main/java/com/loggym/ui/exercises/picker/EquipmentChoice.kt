package com.loggym.ui.exercises.picker

import androidx.compose.ui.platform.LocalResources
import com.loggym.domain.logic.sortedByLabel
import com.loggym.ui.util.sortedByEquipment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

/** UX-FB-42: a lista completa. Os grupos e o que há em cada um aparecem em ordem alfabética. */
internal val equipmentGroups: List<Pair<Int, List<Equipment>>> = listOf(
    R.string.equipment_group_free to listOf(Equipment.BARBELL, Equipment.EZ_BAR, Equipment.DUMBBELLS, Equipment.DUMBBELL, Equipment.KETTLEBELL, Equipment.PLATE,
        Equipment.TRAP_BAR, Equipment.MULTI_GRIP_BAR, Equipment.SAFETY_BAR, Equipment.LANDMINE),
    R.string.equipment_group_machines to listOf(Equipment.MACHINE, Equipment.SMITH, Equipment.CABLE, Equipment.CABLES),
    R.string.equipment_group_body to listOf(Equipment.BODYWEIGHT, Equipment.BAND, Equipment.ANKLE_WEIGHT, Equipment.SUSPENSION),
)

@Composable
private fun Iterable<Equipment>.alphabetical(): List<Equipment> = LocalResources.current.let { resources -> sortedByEquipment { resources.getString(it.labelRes()) } }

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
                MachineLoad.entries.map { it to stringResource(if (it == MachineLoad.STACK) R.string.machine_stack else R.string.machine_plates) }.sortedByLabel { it.second }.forEach { (load, label) ->
                    val chosen = machine.machineLoad == load
                    ChoiceChip(chosen, { onSelect(Equipment.machine(load.takeUnless { chosen }, machine.hasIndependentSides)) },
                        label = { Text(label) },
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
            EquipmentSketch(equipment)
            Text(stringResource(equipment?.labelRes() ?: R.string.picker_no_equipment), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Column(Modifier.selectableGroup()) {
            if (allowsNone) option(null)
            val groups = listOf(stringResource(R.string.equipment_group_suggested) to suggested) +
                equipmentGroups.map { (title, equipments) -> stringResource(title) to equipments - suggested.toSet() }.sortedByLabel { it.first }
            groups.filter { it.second.isNotEmpty() }.forEach { (title, equipments) ->
                Text(title, Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() }, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                equipments.alphabetical().forEach { option(it) }
            }
        }
    }
