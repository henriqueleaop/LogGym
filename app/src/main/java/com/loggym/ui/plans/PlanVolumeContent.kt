package com.loggym.ui.plans

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.logic.PlanVolume
import com.loggym.domain.logic.PlanVolumeGroup
import com.loggym.domain.logic.PlanVolumeItem
import com.loggym.domain.logic.PlanVolumeRow
import com.loggym.domain.logic.PlanVolumeWorkout
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.sortedByLabel
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.Plan
import com.loggym.domain.model.Workout
import com.loggym.ui.components.LegendMark
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.cardTitles
import com.loggym.ui.components.label
import com.loggym.ui.statistics.Hint
import com.loggym.ui.statistics.SetsLegend
import com.loggym.ui.statistics.StatisticsBar
import com.loggym.ui.statistics.StatisticsCard
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.theme.WorkoutPalette

private val ArrowSize = 20.dp

/** UX-FB-53: quantas séries o plano prevê para cada músculo, sem depender de treinos feitos. */
@Composable
internal fun PlanVolumeContent(plan: Plan, modifier: Modifier = Modifier) {
    var bySubgroup by rememberSaveable { mutableStateOf(true) }
    // Vazio é o plano inteiro.
    var chosen by rememberSaveable { mutableStateOf<List<Long>>(emptyList()) }
    var openRow by rememberSaveable { mutableStateOf<String?>(null) }
    // Uma divisão excluída enquanto era mostrada sai da escolha; sem nenhuma, volta o plano inteiro.
    val workouts = plan.workouts.filter { it.id in chosen }.ifEmpty { plan.workouts }
    val isWhole = workouts.size == plan.workouts.size
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val volume = remember(workouts, hierarchy) { PlanVolume.of(workouts, hierarchy) }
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
        if (plan.workouts.size > 1) WorkoutField(plan.workouts, if (isWhole) emptySet() else workouts.mapTo(LinkedHashSet()) { it.id }) { chosen = it.toList(); openRow = null }
        StatisticsCard(stringResource(R.string.plan_volume_title), Modifier.testTag("plan-volume-card"), action = {
            Hint(when {
                isWhole -> pluralStringResource(R.plurals.plan_volume_total_plan, volume.totalSets, volume.totalSets)
                workouts.size == 1 -> pluralStringResource(R.plurals.plan_volume_total_workout, volume.totalSets, volume.totalSets)
                else -> pluralStringResource(R.plurals.plan_volume_total_some, volume.totalSets, volume.totalSets, workouts.size)
            }, Modifier.testTag("plan-volume-total"))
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
                    GroupRows(group, name, max, showsParts = bySubgroup, showsWorkout = workouts.size > 1, openRow) { key -> openRow = key.takeIf { it != openRow } }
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
        // Alinhado aos números das partes, que têm a seta depois.
        Text(SessionMetrics.formatSets(group.row.sets.total), Modifier.padding(end = ArrowSize + LogGymSpacing.extraSmall), style = MaterialTheme.typography.titleSmall)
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

/** Tocar mostra, logo abaixo, os exercícios que somaram ali. O leitor de tela ouve uma frase só, com os nomes no lugar das cores. */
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
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f).padding(end = LogGymSpacing.medium), style = style)
                Text(SessionMetrics.formatSets(row.sets.total), Modifier.padding(end = LogGymSpacing.extraSmall), style = style)
                Icon(if (isOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, Modifier.size(ArrowSize), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatisticsBar(row.sets.direct.toFloat(), row.sets.indirect.toFloat(), null, max)
        }
    }
    if (isOpen) MuscleItems(key, row, showsWorkout)
}

/**
 * UX-FB-75: de onde vêm as séries do músculo. Um bloco por divisão, na cor dela, e cada série do plano como um quadradinho, preenchido
 * na proporção do que ela conta: assim a conta se vê, sem fórmula.
 */
@Composable
private fun MuscleItems(key: String, row: PlanVolumeRow, showsWorkout: Boolean) = Surface(Modifier.fillMaxWidth().padding(bottom = LogGymSpacing.medium).testTag("plan-volume-items-$key"),
    shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainer) {
    Column(Modifier.padding(LogGymSpacing.medium), Arrangement.spacedBy(LogGymSpacing.screen)) {
        row.byWorkout.forEach { part ->
            Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                if (showsWorkout) WorkoutHeader(part)
                val names = cardTitles(part.items.map { it.exercise })
                part.items.forEachIndexed { index, item -> ItemLine(item, names[index]) }
            }
        }
    }
}

@Composable
private fun WorkoutHeader(part: PlanVolumeWorkout) = Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }.testTag("plan-volume-from-${part.workout.id}"),
    Arrangement.spacedBy(LogGymSpacing.small), Alignment.CenterVertically) {
    LegendMark(WorkoutPalette.color(part.workout.color), DpSize(10.dp, 10.dp), CircleShape)
    Text(part.workout.name, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
    // Com um exercício só, o número dele, logo abaixo, já é o da divisão.
    if (part.items.size > 1) Text(SessionMetrics.formatSets(part.total), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ItemLine(item: PlanVolumeItem, name: String) {
    val total = SessionMetrics.formatSets(item.equivalentSets)
    val factor = MuscleFactors.format(item.factor)
    val isFull = item.factor == MuscleParticipations.FULL
    val spoken = if (isFull) pluralStringResource(R.plurals.plan_volume_item_full, item.sets, name, item.sets)
        else pluralStringResource(R.plurals.plan_volume_item, item.sets, name, item.sets, factor, total)
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken; testTag = "plan-volume-item-${item.itemId}" }, Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(LogGymSpacing.medium)) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(total, style = MaterialTheme.typography.titleSmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall),
            itemVerticalAlignment = Alignment.CenterVertically) {
            repeat(item.sets) { SetBlock(item.factor / MuscleParticipations.FULL.toFloat()) }
            if (!isFull) Text(stringResource(R.string.plan_volume_factor, factor), Modifier.padding(start = LogGymSpacing.extraSmall),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Uma série: cheia quando conta inteira e, senão, só até onde ela conta. */
@Composable
private fun SetBlock(part: Float) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(14.dp)) {
        val stroke = 1.5.dp.toPx()
        val radius = CornerRadius(3.dp.toPx())
        clipRect(right = size.width * part) { drawRoundRect(color, cornerRadius = radius) }
        drawRoundRect(color, Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke), radius, Stroke(stroke))
    }
}

/** UX-FB-74: o plano inteiro ou só algumas divisões. O menu continua aberto para marcar mais de uma. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutField(workouts: List<Workout>, shown: Set<Long>, onChange: (Set<Long>) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val whole = stringResource(R.string.plan_volume_whole)
    val names = workouts.filter { it.id in shown }.map { it.name }
    val value = when (names.size) {
        0 -> whole
        1 -> names.single()
        else -> stringResource(R.string.plan_volume_and, names.dropLast(1).joinToString(", "), names.last())
    }
    @Composable fun option(tag: String, name: String, checked: Boolean, color: Int?, onClick: () -> Unit) = DropdownMenuItem({ Text(name) }, onClick,
        Modifier.testTag("plan-volume-workout-$tag").semantics { role = Role.Checkbox; toggleableState = ToggleableState(checked) },
        leadingIcon = { Checkbox(checked, onCheckedChange = null) },
        trailingIcon = color?.let { { LegendMark(WorkoutPalette.color(it), DpSize(12.dp, 12.dp), CircleShape) } })
    ExposedDropdownMenuBox(open, { open = it }) {
        OutlinedTextField(value, {}, readOnly = true, singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).testTag("plan-volume-workout"),
            label = { Text(stringResource(R.string.plan_volume_show_label)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) })
        ExposedDropdownMenu(open, { open = false }) {
            option("all", whole, names.isEmpty(), null) { open = false; onChange(emptySet()) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // Na ordem do plano, a mesma da aba Treinos.
            workouts.forEach { workout -> option("${workout.id}", workout.name, workout.id in shown, workout.color) {
                onChange(PlanVolume.toggled(shown, workout.id, workouts.map { it.id }))
            } }
        }
    }
}
