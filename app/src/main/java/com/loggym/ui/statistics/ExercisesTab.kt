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
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.components.ChoiceDialog
import com.loggym.ui.components.ClearMissingGroup
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.FilterButton
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.SortMenu
import com.loggym.ui.components.label
import com.loggym.ui.components.optionLabel
import com.loggym.ui.components.rememberMuscleGroupOptions
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import com.loggym.ui.util.recordValue

internal fun LazyListScope.exerciseItems(state: StatisticsUiState, query: String, onQuery: (String) -> Unit, onGroup: (MuscleGroupId?) -> Unit,
    onOrder: (ExerciseOrder) -> Unit, onClear: () -> Unit, onOpen: (ExerciseStanding) -> Unit) {
    val rows = state.exercises ?: return
    item(key = "search") {
        OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().testTag("statistics-search"), label = { Text(stringResource(R.string.history_filter_search)) },
            singleLine = true, trailingIcon = if (query.isEmpty()) null else ({
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.statistics_clear_search)) }
            }))
    }
    // Sem nenhum exercício feito não há o que filtrar.
    if (state.exerciseGroups.isNotEmpty() || state.group != null) item(key = "groups") { GroupFilter(state.group, state.exerciseGroups, onGroup) }
    if (rows.isEmpty()) item(key = "exercises-empty") {
        val filtered = state.query.isNotBlank() || state.group != null
        Column {
            EmptyState(stringResource(when {
                !filtered -> R.string.records_empty
                state.group == null -> R.string.exercises_not_found
                else -> R.string.exercises_filter_empty
            }))
            if (filtered) TextButton(onClear, Modifier.testTag("exercises-clear")) { Text(stringResource(R.string.history_filter_clear)) }
        }
    } else item(key = "order") {
        TitleWithAction(pluralStringResource(R.plurals.exercises_count, rows.size, rows.size)) {
            SortMenu(listOf(ExerciseOrder.RECENT to stringResource(R.string.exercises_order_recent),
                ExerciseOrder.LONGEST_WITHOUT_RECORD to stringResource(R.string.exercises_order_stale)), state.order, "statistics-order", onSelect = onOrder)
        }
    }
    items(rows, key = { "exercise-${it.exerciseId}-${it.trackingType}" }) { row -> ExerciseRow(row) { onOpen(row) } }
    if (rows.isNotEmpty()) item(key = "exercises-hint") { Hint(stringResource(R.string.records_hint)) }
}

/** Grupo e, depois de escolhido, os subgrupos dele; só os que têm exercício feito. A classificação é a da biblioteca. */
@Composable
private fun GroupFilter(selected: MuscleGroupId?, used: Set<MuscleGroupId>, onSelect: (MuscleGroupId?) -> Unit) {
    ClearMissingGroup(selected) { onSelect(null) }
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val options = rememberMuscleGroupOptions(used)
    val root = selected?.let(hierarchy::rootOf)
    val subgroups = options.firstOrNull { it.group == root }?.subgroups.orEmpty().filter { it in used || it == selected }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val close = { open = null }
    val groupTitle = stringResource(R.string.exercises_filter_group)
    val subgroupTitle = stringResource(R.string.exercises_filter_subgroup)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        FilterButton("statistics-group", groupTitle, root?.label()) { open = "group" }
        if (root != null && subgroups.isNotEmpty()) FilterButton("statistics-subgroup", subgroupTitle, selected.takeIf { it != root }?.label()) { open = "subgroup" }
    }
    when (open) {
        "group" -> ChoiceDialog(groupTitle, options.map { it.group }.filter { it in used }.map { it to it.optionLabel() }, root, close) { close(); onSelect(it) }
        "subgroup" -> ChoiceDialog(subgroupTitle, subgroups.map { it to it.optionLabel() }, selected.takeIf { it != root }, close) { close(); onSelect(it ?: root) }
    }
}

@Composable
private fun ExerciseRow(row: ExerciseStanding, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).testTag("standing-${row.exerciseId}")
        .clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Text(row.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(recordValue(row.bestMark, row.bestDurationSeconds), style = MaterialTheme.typography.titleMedium)
        }
        val since = row.sessionsSinceRecord
        val status = when {
            since == 0 -> stringResource(R.string.exercises_record_last)
            since != null -> pluralStringResource(R.plurals.exercises_record_ago, since, since)
            row.sessionCount == 1 -> stringResource(R.string.exercises_first_time)
            else -> pluralStringResource(R.plurals.exercises_no_record, row.sessionCount, row.sessionCount)
        }
        Hint("$status · ${row.lastStartedAt.formatDay()}")
        if (row.reachedTopOfTarget) Text(stringResource(R.string.records_top_of_target), Modifier.testTag("standing-top-${row.exerciseId}"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider(Modifier.padding(top = LogGymSpacing.extraSmall), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
