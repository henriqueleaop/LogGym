package com.loggym.ui.statistics

import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.loggym.R
import com.loggym.domain.logic.PeriodAdherence
import com.loggym.domain.logic.PlanPeriod
import com.loggym.domain.logic.PlannedCount
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.PeriodMenu
import com.loggym.ui.components.label
import com.loggym.ui.history.PartialBadge
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay

private const val MAX_ROWS = 5

private fun PlanPeriod.labelRes() = when (this) {
    PlanPeriod.THIS_WEEK -> R.string.history_filter_week
    PlanPeriod.FOUR_WEEKS -> R.string.plan_period_4
    PlanPeriod.TWELVE_WEEKS -> R.string.plan_period_12
}

internal fun LazyListScope.planItems(state: StatisticsUiState, onPeriod: (PlanPeriod) -> Unit, onOpenSession: (Long) -> Unit) {
    val adherence = state.adherence ?: return
    item(key = "period") { PeriodMenu(PlanPeriod.entries.map { it to stringResource(it.labelRes()) }, state.period, "statistics-period", onPeriod) }
    val total = adherence.total
    if (total == null) {
        item(key = "plan-empty") {
            EmptyState(stringResource(if (adherence.sessionsWithoutData > 0) R.string.plan_no_data else R.string.plan_no_sessions), Modifier.testTag("plan-empty"))
        }
        return
    }
    item(key = "plan-total") { TotalCard(total, adherence) }
    item(key = "plan-muscles") {
        StatisticsCard(stringResource(R.string.plan_by_muscle), Modifier.testTag("plan-muscles"), stringResource(R.string.plan_by_muscle_hint)) {
            val max = adherence.muscles.maxOf { it.count.planned }.toFloat()
            // Do mais planejado para o menos, com os empates em ordem alfabética.
            adherence.muscles.map { it to (it.group?.label() ?: stringResource(R.string.statistics_no_group)) }.sortedByLabel { it.second }.sortedByDescending { it.first.count.planned }.forEach { (row, label) ->
                CountRow(label, row.count, max)
            }
        }
    }
    if (adherence.skipped.isNotEmpty()) item(key = "plan-skipped") {
        StatisticsCard(stringResource(R.string.plan_skipped), Modifier.testTag("plan-skipped")) {
            adherence.skipped.take(MAX_ROWS).forEach { StackedRow(it.name, pluralStringResource(R.plurals.plan_skipped_times, it.planned, it.skipped, it.planned)) }
        }
    }
    if (adherence.swaps.isNotEmpty() || adherence.added.isNotEmpty()) item(key = "plan-changes") {
        StatisticsCard(stringResource(R.string.plan_changes), Modifier.testTag("plan-changes")) {
            adherence.swaps.take(MAX_ROWS).forEach { StackedRow(stringResource(R.string.plan_swap, it.from, it.to), pluralStringResource(R.plurals.times, it.times, it.times)) }
            adherence.added.take(MAX_ROWS).forEach { StackedRow(stringResource(R.string.plan_added, it.name), pluralStringResource(R.plurals.times, it.times, it.times)) }
        }
    }
    item(key = "plan-sessions") {
        StatisticsCard(stringResource(R.string.exercise_history_tab_sessions), Modifier.testTag("plan-sessions"), stringResource(R.string.plan_sessions_hint)) {
            adherence.sessions.forEachIndexed { index, (session, result) ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).testTag("plan-session-${session.id}")
                    .clickable(role = Role.Button) { onOpenSession(session.id) }.semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    Column(Modifier.weight(1f)) {
                        Text(session.workoutName.trim(), style = MaterialTheme.typography.bodyLarge)
                        Hint(session.startedAt.formatDay())
                    }
                    if (session.isPartial) PartialBadge()
                    Text(stringResource(R.string.plan_count, result.done, result.planned), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun TotalCard(total: PlannedCount, adherence: PeriodAdherence) {
    StatisticsCard(stringResource(R.string.plan_total_title), Modifier.testTag("plan-total"), stringResource(R.string.plan_hint)) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(stringResource(R.string.percent, total.percent), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.plan_session_sets, total.done, total.planned), style = MaterialTheme.typography.bodyLarge)
        }
        StatisticsBar(total.done.toFloat(), 0f, null, total.planned.toFloat())
        if (adherence.sessionsWithoutData > 0) Hint(pluralStringResource(R.plurals.plan_without_data, adherence.sessionsWithoutData, adherence.sessionsWithoutData),
            Modifier.testTag("plan-without-data"))
    }
}

@Composable
private fun CountRow(name: String, count: PlannedCount, max: Float) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        ValueRow(name, stringResource(R.string.plan_count, count.done, count.planned))
        StatisticsBar(count.done.toFloat(), 0f, count.planned.toFloat(), max)
    }
}

/** Nome em cima e valor embaixo: nomes de exercício são longos para dividir a linha. */
@Composable
private fun StackedRow(name: String, value: String) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(name, style = MaterialTheme.typography.bodyLarge)
        Hint(value)
    }
}

@Composable
private fun ValueRow(name: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
