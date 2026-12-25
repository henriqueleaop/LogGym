package com.loggym.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.R
import com.loggym.domain.logic.HistoryFilter
import com.loggym.domain.logic.HistoryFilterResult
import com.loggym.domain.logic.HistoryPeriod
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.ChoiceDialog
import com.loggym.ui.components.ChoiceRow
import com.loggym.ui.components.ClearMissingGroup
import com.loggym.ui.components.DateFilterChip
import com.loggym.ui.components.DateRangeDialog
import com.loggym.ui.components.FilterButton
import com.loggym.ui.components.label
import com.loggym.ui.components.optionLabel
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.rangeLabel
import com.loggym.ui.components.rememberMuscleGroupOptions
import com.loggym.ui.theme.LogGymSpacing

private fun HistoryPeriod.labelRes(): Int = when (this) {
    HistoryPeriod.WEEK -> R.string.history_filter_week
    HistoryPeriod.MONTH -> R.string.history_filter_month
    HistoryPeriod.LAST_30_DAYS -> R.string.history_filter_30_days
    HistoryPeriod.CUSTOM -> R.string.history_filter_custom
}

/** UX-FB-09: uma linha de filtros combináveis; cada um abre a própria lista de opções. */
@Composable
internal fun HistoryFilterBar(state: HistoryUiState, onChange: (HistoryFilter) -> Unit, onClear: () -> Unit) {
    val filter = state.filter
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val range = filter.range(state.today, state.weekStart)
    val periodLabel = when {
        filter.period == null -> null
        filter.period == HistoryPeriod.CUSTOM && range != null ->
            rangeLabel(range.start, range.endInclusive)
        else -> stringResource(filter.period.labelRes())
    }
    val exerciseTitle = stringResource(R.string.history_filter_exercise)
    val exerciseLabel = filter.exerciseId?.let { id -> state.exerciseOptions.firstOrNull { it.first == id }?.second ?: exerciseTitle }
    ClearMissingGroup(filter.group) { onChange(filter.copy(group = null)) }
    val clearPeriod = { onChange(filter.copy(period = null, from = null, to = null)) }
    val scroll = rememberScrollState()
    LaunchedEffect(filter.isActive) { if (!filter.isActive) scroll.scrollTo(0) }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll).testTag("history-filters"),
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalAlignment = Alignment.CenterVertically) {
        DateFilterChip("history-filter-period", stringResource(R.string.history_filter_period), periodLabel, { open = "period" }, clearPeriod)
        FilterButton("history-filter-group", stringResource(R.string.history_filter_group), filter.group?.label()) { open = "group" }
        FilterButton("history-filter-exercise", exerciseTitle, exerciseLabel) { open = "exercise" }
        FilterButton("history-filter-workout", stringResource(R.string.history_filter_workout), filter.workoutName) { open = "workout" }
        if (filter.isActive) {
            FilterChip(selected = filter.includePartials, onClick = { onChange(filter.copy(includePartials = !filter.includePartials)) },
                label = { Text(stringResource(R.string.history_filter_partials)) }, modifier = Modifier.testTag("history-filter-partials"))
            TextButton(onClick = onClear, modifier = Modifier.testTag("history-filter-clear")) {
                Text(stringResource(R.string.history_filter_clear))
            }
        }
    }
    val close = { open = null }
    when (open) {
        "period" -> ChoiceDialog(stringResource(R.string.history_filter_period),
            HistoryPeriod.entries.map { it to stringResource(it.labelRes()) }, filter.period, close) {
            if (it == HistoryPeriod.CUSTOM) open = "range"
            else { onChange(filter.copy(period = it, from = null, to = null)); close() }
        }
        // Um período pronto abre com as datas dele, para ajustar a partir daí.
        "range" -> DateRangeDialog(range?.start, range?.endInclusive, state.today, state.weekStart, onDismiss = close, onClear = clearPeriod) { from, to ->
            onChange(filter.copy(period = HistoryPeriod.CUSTOM, from = from, to = to)); close()
        }
        "group" -> GroupDialog(state.usedGroups, filter.group, close) { onChange(filter.copy(group = it)); close() }
        "exercise" -> ChoiceDialog(exerciseTitle, state.exerciseOptions, filter.exerciseId, close) { onChange(filter.copy(exerciseId = it)); close() }
        "workout" -> ChoiceDialog(stringResource(R.string.history_filter_workout), state.workoutOptions.map { it to it },
            filter.workoutName, close) { onChange(filter.copy(workoutName = it)); close() }
    }
}

/** UX-FB-34: grupos principais; os subgrupos que aparecem nos treinos abrem na seta do grupo. */
@Composable
private fun GroupDialog(used: Set<MuscleGroupId>, selected: MuscleGroupId?, onDismiss: () -> Unit, onPick: (MuscleGroupId?) -> Unit) {
    val options = rememberMuscleGroupOptions(used)
    val hierarchy = LocalMuscleGroups.current.hierarchy
    var expanded by rememberSaveable { mutableStateOf(selected?.takeIf { hierarchy.parentOf(it) != null }?.let { hierarchy.rootOf(it).key }) }
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.history_filter_group),
        modifier = Modifier.testTag("history-filter-dialog"),
        confirmButton = {},
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) },
        scrollable = false,
    ) {
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            item { ChoiceRow(stringResource(R.string.history_filter_any), selected == null) { onPick(null) } }
            options.forEach { (group, all) ->
                val subgroups = all.filter { it in used }
                val open = expanded == group.key
                item(key = group.key) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChoiceRow(group.optionLabel(), selected == group, Modifier.weight(1f)) { onPick(group) }
                        if (subgroups.isNotEmpty()) IconButton(onClick = { expanded = group.key.takeUnless { open } },
                            modifier = Modifier.size(LogGymSpacing.touchTarget).testTag("history-group-expand-${group.key}")) {
                            Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                stringResource(if (open) R.string.muscle_groups_collapse else R.string.muscle_groups_expand, group.label()))
                        }
                    }
                }
                if (open) items(subgroups, key = { it.key }) { subgroup ->
                    ChoiceRow(subgroup.optionLabel(), selected == subgroup, Modifier.padding(start = LogGymSpacing.screen)) { onPick(subgroup) }
                }
            }
        }
    }
}

/**
 * Resposta direta ("quantas séries de panturrilha fiz esta semana"): séries em destaque, depois treinos e volume.
 * Com grupo, o destaque são as séries equivalentes; as feitas de fato continuam à vista (UX-FB-23).
 */
@Composable
internal fun HistoryFilterSummary(filter: HistoryFilter, result: HistoryFilterResult) {
    OutlinedCard(Modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors()) {
        Column(Modifier.fillMaxWidth().testTag("history-filter-summary").padding(LogGymSpacing.screen).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
            val sets = pluralStringResource(R.plurals.history_sets, result.setCount, result.setCount)
            val sessions = pluralStringResource(R.plurals.history_month_count, result.rows.size, result.rows.size)
            val volume = result.volumeKg?.let { SessionMetrics.formatVolumeKg(it.toDouble()) }
            if (filter.group != null) {
                Text(stringResource(R.string.history_equivalent_sets), style = MaterialTheme.typography.labelLarge)
                Text(SessionMetrics.formatSets(result.equivalentSets), style = MaterialTheme.typography.headlineMedium)
                if (volume != null) Text(stringResource(R.string.history_attributed_volume, volume), style = MaterialTheme.typography.bodyLarge)
                Text("$sets · $sessions", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(sets, style = MaterialTheme.typography.headlineMedium)
                Text(listOfNotNull(sessions, volume).joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
            }
            val notes = listOfNotNull(
                if (filter.group != null) stringResource(R.string.history_filter_group_hint) else null,
                if (result.hiddenPartials > 0) pluralStringResource(R.plurals.history_filter_hidden_partials, result.hiddenPartials, result.hiddenPartials) else null)
            if (notes.isNotEmpty()) Text(notes.joinToString(" "), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
