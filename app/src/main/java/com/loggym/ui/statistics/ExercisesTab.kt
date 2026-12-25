package com.loggym.ui.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.loggym.R
import com.loggym.domain.logic.ExerciseStanding
import com.loggym.ui.components.EmptyState
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import com.loggym.ui.util.recordValue

internal fun LazyListScope.exerciseItems(state: StatisticsUiState, query: String, onQuery: (String) -> Unit, onOrder: (ExerciseOrder) -> Unit,
    onOpen: (ExerciseStanding) -> Unit) {
    val rows = state.exercises ?: return
    item(key = "search") {
        OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().testTag("statistics-search"), label = { Text(stringResource(R.string.history_filter_search)) },
            singleLine = true, trailingIcon = if (query.isEmpty()) null else ({
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.statistics_clear_search)) }
            }))
    }
    item(key = "order") {
        ChoiceChips(listOf(ExerciseOrder.RECENT to stringResource(R.string.exercises_order_recent),
            ExerciseOrder.LONGEST_WITHOUT_RECORD to stringResource(R.string.exercises_order_stale)), state.order, "statistics-order", onOrder)
    }
    if (rows.isEmpty()) item(key = "exercises-empty") {
        EmptyState(stringResource(if (state.query.isBlank()) R.string.records_empty else R.string.exercises_not_found))
    }
    items(rows, key = { "exercise-${it.exerciseId}-${it.trackingType}" }) { row -> ExerciseRow(row) { onOpen(row) } }
    if (rows.isNotEmpty()) item(key = "exercises-hint") { Hint(stringResource(R.string.records_hint)) }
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
