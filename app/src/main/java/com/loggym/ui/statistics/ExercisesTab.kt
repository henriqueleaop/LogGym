package com.loggym.ui.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.loggym.R
import com.loggym.domain.logic.ExerciseStanding
import com.loggym.domain.logic.PlanOption
import com.loggym.domain.logic.PlanStatus
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.components.ChoiceDialog
import com.loggym.ui.components.ClearMissingGroup
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.ClearableFilterChip
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.SortMenu
import com.loggym.ui.components.label
import com.loggym.ui.components.optionLabel
import com.loggym.ui.components.rememberMuscleGroupOptions
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import com.loggym.ui.util.recordValue

internal fun LazyListScope.exerciseItems(state: StatisticsUiState, query: String, onQuery: (String) -> Unit, onGroup: (MuscleGroupId?) -> Unit,
    onPlan: (String?) -> Unit, onWorkout: (String?) -> Unit, onOrder: (ExerciseOrder) -> Unit, onClear: () -> Unit, onOpen: (ExerciseStanding) -> Unit) {
    val rows = state.exercises ?: return
    item(key = "search") {
        OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().testTag("statistics-search"), label = { Text(stringResource(R.string.history_filter_search)) },
            singleLine = true, trailingIcon = if (query.isEmpty()) null else ({
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.statistics_clear_search)) }
            }))
    }
    // Sem nenhum exercício feito não há o que filtrar.
    if (state.exerciseGroups.isNotEmpty() || state.planOptions.isNotEmpty() || state.group != null) item(key = "groups") { ExerciseFilters(state, onGroup, onPlan, onWorkout) }
    if (rows.isEmpty()) item(key = "exercises-empty") {
        val filtered = state.query.isNotBlank() || state.group != null || state.planFilter != null
        Column {
            EmptyState(stringResource(when {
                !filtered -> R.string.records_empty
                state.group == null && state.planFilter == null -> R.string.exercises_not_found
                else -> R.string.exercises_filter_empty
            }))
            if (filtered) TextButton(onClear, Modifier.testTag("exercises-clear")) { Text(stringResource(R.string.history_filter_clear)) }
        }
    } else item(key = "order") {
        TitleWithAction(pluralStringResource(R.plurals.exercises_count, rows.size, rows.size), stringResource(R.string.exercises_info)) {
            SortMenu(listOf(ExerciseOrder.RECENT to stringResource(R.string.exercises_order_recent),
                ExerciseOrder.LONGEST_WITHOUT_RECORD to stringResource(R.string.exercises_order_stale),
                ExerciseOrder.NAME to stringResource(R.string.exercises_order_name)), state.order, "statistics-order", onSelect = onOrder)
        }
    }
    items(rows, key = { "exercise-${it.exerciseId}-${it.trackingType}" }) { row -> ExerciseRow(row) { onOpen(row) } }
}

/**
 * Grupo e plano. O subgrupo e o treino só aparecem depois deles, com as opções do que foi escolhido, para a tela começar com
 * dois botões. Só há opções com exercício feito, e cada escolha tem o próprio "X".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseFilters(state: StatisticsUiState, onGroup: (MuscleGroupId?) -> Unit, onPlan: (String?) -> Unit, onWorkout: (String?) -> Unit) {
    val selected = state.group
    val used = state.exerciseGroups
    ClearMissingGroup(selected) { onGroup(null) }
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val options = rememberMuscleGroupOptions(used)
    val root = selected?.let(hierarchy::rootOf)
    val subgroups = options.firstOrNull { it.group == root }?.subgroups.orEmpty().filter { it in used || it == selected }
    val plan = state.planFilter
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val close = { open = null }
    val groupTitle = stringResource(R.string.exercises_filter_group)
    val subgroupTitle = stringResource(R.string.exercises_filter_subgroup)
    val planTitle = stringResource(R.string.exercises_filter_plan)
    val workoutTitle = stringResource(R.string.history_filter_workout)
    @Composable fun chip(name: String, title: String, value: String?, onClear: () -> Unit) =
        ClearableFilterChip("statistics-$name", title, value, stringResource(R.string.filter_clear, title), { open = name }, onClear)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        chip("group", groupTitle, root?.label()) { onGroup(null) }
        if (root != null && subgroups.isNotEmpty()) chip("subgroup", subgroupTitle, selected.takeIf { it != root }?.label()) { onGroup(root) }
        if (state.planOptions.isNotEmpty()) chip("plan", planTitle, plan?.label()) { onPlan(null) }
        if (plan != null) chip("workout", workoutTitle, state.workoutFilter?.name?.ifEmpty { stringResource(R.string.exercises_workout_unnamed) }) { onWorkout(null) }
    }
    when (open) {
        "group" -> ChoiceDialog(groupTitle, options.map { it.group }.filter { it in used }.map { it to it.optionLabel() }, root, close) { close(); onGroup(it) }
        "subgroup" -> ChoiceDialog(subgroupTitle, subgroups.map { it to it.optionLabel() }, selected.takeIf { it != root }, close) { close(); onGroup(it ?: root) }
        "plan" -> ChoiceDialog(planTitle, state.planOptions.map { it.key to it.optionLabel() }, plan?.key, close) { close(); onPlan(it) }
        "workout" -> ChoiceDialog(workoutTitle, plan?.workouts.orEmpty().map { it.key to it.name.ifEmpty { stringResource(R.string.exercises_workout_unnamed) } },
            state.workoutFilter?.key, close) { close(); onWorkout(it) }
    }
}

@Composable
private fun PlanOption.label() = name.ifEmpty { stringResource(R.string.exercises_plan_unnamed) }

@Composable
private fun PlanOption.optionLabel() = when (status) {
    PlanStatus.ACTIVE -> stringResource(R.string.exercises_plan_active, label())
    PlanStatus.INACTIVE -> label()
    PlanStatus.DELETED -> stringResource(R.string.exercises_plan_deleted, label())
}

@Composable
private fun ExerciseRow(row: ExerciseStanding, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).testTag("standing-${row.exerciseId}")
        .clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            com.loggym.ui.components.ExerciseTitle(row.name, row.exerciseId, Modifier.weight(1f))
            Text(recordValue(row.bestMark, row.bestDurationSeconds), style = MaterialTheme.typography.titleMedium)
        }
        val since = row.sessionsSinceRecord
        val status = when {
            since == 0 -> stringResource(R.string.exercises_record_last)
            since != null -> pluralStringResource(R.plurals.exercises_record_ago, since, since)
            row.sessionCount == 0 -> stringResource(R.string.exercises_only_partial)
            row.sessionCount == 1 -> stringResource(R.string.exercises_first_time)
            else -> pluralStringResource(R.plurals.exercises_no_record, row.sessionCount, row.sessionCount)
        }
        Hint("$status · ${row.lastStartedAt.formatDay()}")
        if (row.reachedTopOfTarget) Text(stringResource(R.string.records_top_of_target), Modifier.testTag("standing-top-${row.exerciseId}"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider(Modifier.padding(top = LogGymSpacing.extraSmall), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
