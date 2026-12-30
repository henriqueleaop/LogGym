package com.loggym.ui.plans

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.loggym.R
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.logic.PlanVolume
import com.loggym.domain.logic.PlanVolumeGroup
import com.loggym.domain.logic.PlanVolumeItem
import com.loggym.domain.logic.PlanVolumeRow
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.sortedByLabel
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.Plan
import com.loggym.domain.model.Workout
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.label
import com.loggym.ui.statistics.Hint
import com.loggym.ui.statistics.SetsLegend
import com.loggym.ui.statistics.StatisticsBar
import com.loggym.ui.statistics.StatisticsCard
import com.loggym.ui.theme.LogGymSpacing

/** UX-FB-53: quantas séries o plano prevê para cada músculo, sem depender de treinos feitos. */
@Composable
internal fun PlanVolumeContent(plan: Plan, modifier: Modifier = Modifier) {
    var bySubgroup by rememberSaveable { mutableStateOf(true) }
    var workoutId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openRow by rememberSaveable { mutableStateOf<String?>(null) }
    // Um treino excluído enquanto era mostrado devolve a tela ao plano inteiro.
    val workout = plan.workouts.firstOrNull { it.id == workoutId }
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val volume = remember(plan.workouts, workout, hierarchy) { PlanVolume.of(workout?.let(::listOf) ?: plan.workouts, hierarchy) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(LogGymSpacing.screen).testTag("plan-volume"),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(false to R.string.plan_volume_groups, true to R.string.plan_volume_subgroups).forEachIndexed { index, (value, label) ->
                SegmentedButton(bySubgroup == value, { bySubgroup = value; openRow = null }, SegmentedButtonDefaults.itemShape(index, 2),
                    Modifier.heightIn(min = LogGymSpacing.touchTarget).testTag(if (value) "plan-volume-subgroups" else "plan-volume-groups"), icon = {},
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer)) { Text(stringResource(label), maxLines = 1) }
            }
        }
        WorkoutField(plan.workouts, workout) { workoutId = it; openRow = null }
        StatisticsCard(stringResource(R.string.plan_volume_title), Modifier.testTag("plan-volume-card"), action = {
            Hint(pluralStringResource(if (workout == null) R.plurals.plan_volume_total_plan else R.plurals.plan_volume_total_workout, volume.totalSets, volume.totalSets),
                Modifier.testTag("plan-volume-total"))
        }) {
            if (volume.groups.isEmpty()) {
                Text(stringResource(if (volume.totalSets == 0) R.string.plan_volume_empty else R.string.plan_volume_no_muscles), style = MaterialTheme.typography.bodyMedium)
                return@StatisticsCard
            }
            SetsLegend(withPlan = false)
            val groups = volume.groups.map { it to it.group.label() }.largestFirst { it.row }
            val max = groups.first().first.row.sets.total.toFloat()
            Column {
                groups.forEachIndexed { index, (group, name) ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    GroupRows(group, name, max, showsParts = bySubgroup, showsWorkout = workout == null, openRow) { key -> openRow = key.takeIf { it != openRow } }
                }
            }
            if (bySubgroup && groups.any { it.first.parts.isNotEmpty() }) Hint(stringResource(R.string.muscles_parts_hint))
        }
    }
}

/** Do maior para o menor; empates em ordem alfabética. */
private fun <T> List<Pair<T, String>>.largestFirst(row: (T) -> PlanVolumeRow) = sortedByLabel { it.second }.sortedByDescending { row(it.first).sets.total }

@Composable
private fun GroupRows(group: PlanVolumeGroup, name: String, max: Float, showsParts: Boolean, showsWorkout: Boolean, openRow: String?, onToggle: (String) -> Unit) {
    val key = group.group.key
    if (!showsParts || group.parts.isEmpty()) return MuscleRow(key, name, group.row, max, false, showsWorkout, openRow == key) { onToggle(key) }
    Row(Modifier.fillMaxWidth().padding(top = LogGymSpacing.medium).testTag("plan-volume-header-$key").semantics(mergeDescendants = true) { heading() },
        Arrangement.spacedBy(LogGymSpacing.medium)) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Text(SessionMetrics.formatSets(group.row.sets.total), style = MaterialTheme.typography.titleSmall)
    }
    Column(Modifier.padding(start = LogGymSpacing.screen, bottom = LogGymSpacing.extraSmall)) {
        val none = stringResource(R.string.muscle_group_no_subgroup, name)
        // O que não tem subgrupo fica por último.
        val (parts, rest) = group.parts.partition { it.group != null }
        val rows: List<Triple<MuscleGroupId?, String, PlanVolumeRow>> =
            parts.map { it to it.group!!.label() }.largestFirst { it.row }.map { (part, label) -> Triple(part.group, label, part.row) } +
                rest.map { Triple(null, none, it.row) }
        rows.forEach { (part, label, row) ->
            val partKey = part?.key ?: "$key-none"
            MuscleRow(partKey, label, row, max, true, showsWorkout, openRow == partKey) { onToggle(partKey) }
        }
    }
}

/** Tocar mostra os exercícios que somaram ali. O leitor de tela ouve uma frase só, com os nomes no lugar das cores. */
@Composable
private fun MuscleRow(key: String, name: String, row: PlanVolumeRow, max: Float, isPart: Boolean, showsWorkout: Boolean, isOpen: Boolean, onToggle: () -> Unit) {
    val style = if (isPart) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall
    val spoken = stringResource(R.string.plan_volume_row, name, SessionMetrics.formatSets(row.sets.total),
        SessionMetrics.formatSets(row.sets.direct), SessionMetrics.formatSets(row.sets.indirect))
    val state = stringResource(if (isOpen) R.string.plan_volume_open else R.string.plan_volume_closed)
    Column(Modifier.fillMaxWidth().testTag("plan-volume-$key")
        .clickable(onClickLabel = stringResource(if (isOpen) R.string.plan_volume_hide else R.string.plan_volume_show), role = Role.Button, onClick = onToggle)
        .semantics { contentDescription = spoken; stateDescription = state }) {
        Column(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).padding(vertical = LogGymSpacing.small).clearAndSetSemantics {},
            Arrangement.spacedBy(LogGymSpacing.extraSmall, Alignment.CenterVertically)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(LogGymSpacing.medium)) {
                Text(name, Modifier.weight(1f), style = style)
                Text(SessionMetrics.formatSets(row.sets.total), style = style)
            }
            StatisticsBar(row.sets.direct.toFloat(), row.sets.indirect.toFloat(), null, max)
        }
    }
    if (isOpen) Column(Modifier.fillMaxWidth().padding(bottom = LogGymSpacing.small).testTag("plan-volume-items-$key"), Arrangement.spacedBy(LogGymSpacing.small)) {
        row.items.forEach { item -> ItemLine(item, showsWorkout) }
    }
}

@Composable
private fun ItemLine(item: PlanVolumeItem, showsWorkout: Boolean) =
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(LogGymSpacing.medium)) {
        val style = MaterialTheme.typography.bodySmall
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Text(if (showsWorkout) "${item.exercise.name} · ${item.workoutName}" else item.exercise.name, Modifier.weight(1f), style = style, color = color)
        val total = SessionMetrics.formatSets(item.equivalentSets)
        // Com participação total, séries previstas e contadas são o mesmo número.
        Text(if (item.factor == MuscleParticipations.FULL) total else stringResource(R.string.plan_volume_math, item.sets, MuscleFactors.format(item.factor), total),
            style = style, color = color, softWrap = false)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutField(workouts: List<Workout>, selected: Workout?, onSelect: (Long?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val whole = stringResource(R.string.plan_volume_whole)
    ExposedDropdownMenuBox(open, { open = it }) {
        OutlinedTextField(selected?.let { stringResource(R.string.plan_volume_only, it.name) } ?: whole, {}, readOnly = true, singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).testTag("plan-volume-workout"),
            label = { Text(stringResource(R.string.plan_volume_show_label)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) })
        ExposedDropdownMenu(open, { open = false }) {
            // Na ordem do plano, a mesma da aba Treinos.
            (listOf<Workout?>(null) + workouts).forEach { workout ->
                DropdownMenuItem({ Text(workout?.let { stringResource(R.string.plan_volume_only, it.name) } ?: whole) }, { open = false; onSelect(workout?.id) },
                    Modifier.testTag("plan-volume-workout-${workout?.id ?: "all"}").semantics { this.selected = workout?.id == selected?.id })
            }
        }
    }
}
