package com.loggym.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.logic.ExerciseProgress
import com.loggym.domain.logic.MuscleChart
import com.loggym.domain.logic.MuscleDetail
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.logic.MuscleWeek
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.label
import com.loggym.ui.history.HistoryTopBar
import com.loggym.ui.theme.LogGymSpacing
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val DayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val MonthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/yy")

@Composable
fun StatisticsMuscleScreen(onBack: () -> Unit, onOpenHistory: (ClosedRange<LocalDate>) -> Unit, onOpenExercise: (Long, String, TrackingType) -> Unit,
    viewModel: StatisticsMuscleViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val title = viewModel.group?.label().orEmpty()
    Scaffold(topBar = { HistoryTopBar(title, onBack) }) { padding ->
        val list = rememberLazyListState()
        // Fora da lista: com um único item ela perderia a posição a que precisa voltar.
        if (state.isLoading) LoadingState(Modifier.padding(padding).padding(LogGymSpacing.screen))
        else LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("muscle-detail"), list, contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            val detail = state.detail
            when {
                state.failed || detail == null -> item(key = "error") { LoadError(viewModel::retry, stringResource(R.string.statistics_load_error)) }
                else -> {
                    item(key = "window") { PeriodChips(state.period, state.today, state.weekStart, viewModel::selectPeriod) }
                    item(key = "volume") { VolumeCard(detail, onHistory = { onOpenHistory(viewModel.historyRange()) }) }
                    item(key = "weeks") { WeeksCard(detail.chart, detail.weeks) }
                    if (detail.parts.isNotEmpty()) item(key = "parts") { PartsCard(viewModel.group!!, detail) }
                    item(key = "frequency") { FrequencyCard(detail, state.today) }
                    item(key = "contributors") {
                        ContributorsCard(detail) { id, name -> state.types[id]?.let { onOpenExercise(id, name, it) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun VolumeCard(detail: MuscleDetail, onHistory: () -> Unit) {
    StatisticsCard(stringResource(R.string.muscles_per_week), Modifier.testTag("muscle-volume")) {
        val sets = detail.overview.perWeek
        val planned = detail.overview.planned
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(average(sets.total), Modifier.testTag("muscle-total"), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.muscles_split, average(sets.direct), average(sets.indirect)), style = MaterialTheme.typography.bodyMedium)
            if (planned != null) Text(stringResource(R.string.muscles_plan_lap, average(planned)), style = MaterialTheme.typography.bodyMedium)
            detail.previousPerWeek?.let { before ->
                val change = sets.total - before
                val sign = if (change.signum() > 0) "+" else if (change.signum() < 0) "−" else ""
                Text(stringResource(R.string.muscles_change, sign + average(change.abs()), average(before)), Modifier.testTag("muscle-change"),
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        StatisticsBar(sets.direct.toFloat(), sets.indirect.toFloat(), planned?.toFloat(), maxOf(sets.total, planned ?: BigDecimal.ZERO).toFloat())
        MuscleLegend(planned != null)
        Hint(stringResource(R.string.muscles_period_total, SessionMetrics.formatSets(detail.total.total)))
        TextButton(onClick = onHistory, modifier = Modifier.testTag("muscle-open-history")) { Text(stringResource(R.string.muscles_open_history)) }
    }
}

/** Colunas por semana ou, em um período longo, por mês. O TalkBack lê os valores de todas. */
@Composable
private fun WeeksCard(chart: MuscleChart, weeks: List<MuscleWeek>) {
    val format = if (chart == MuscleChart.PERIOD_MONTHS) MonthYear else DayMonth
    StatisticsCard(stringResource(when (chart) {
        MuscleChart.LAST_WEEKS -> R.string.muscles_weeks
        MuscleChart.PERIOD_WEEKS -> R.string.muscles_period_weeks
        MuscleChart.PERIOD_MONTHS -> R.string.muscles_period_months
    }), Modifier.testTag("muscle-weeks")) {
        val max = weeks.maxOf { it.sets.total }.toDouble()
        if (max <= 0.0) { EmptyState(stringResource(if (chart == MuscleChart.LAST_WEEKS) R.string.muscles_weeks_empty else R.string.muscles_period_chart_empty)); return@StatisticsCard }
        val ticks = remember(max) { ExerciseProgress.ticks(0.0, max) }
        val description = if (chart == MuscleChart.PERIOD_MONTHS) R.string.muscles_month_description else R.string.muscles_week_description
        val spoken = weeks.map { stringResource(description, format.format(it.start), average(it.sets.total)) }.joinToString(". ")
        val color = MaterialTheme.colorScheme.primary
        val grid = MaterialTheme.colorScheme.outlineVariant
        val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        val measurer = rememberTextMeasurer()
        val tickLabels = remember(ticks, style) { ticks.map { measurer.measure(average(BigDecimal.valueOf(it)), style) } }
        val dates = remember(weeks, format, style) { listOf(weeks.first(), weeks.last()).map { measurer.measure(format.format(it.start), style) } }
        val gutter = tickLabels.maxOf { it.size.width }
        val dateHeight = dates.maxOf { it.size.height }
        Canvas(Modifier.fillMaxWidth().height(160.dp).testTag("muscle-weeks-chart").semantics { contentDescription = spoken }) {
            val left = gutter + 8.dp.toPx()
            val top = 8.dp.toPx()
            val bottom = size.height - dateHeight - 6.dp.toPx()
            fun y(value: Double) = (bottom - value / ticks.last() * (bottom - top)).toFloat()
            ticks.forEachIndexed { index, tick ->
                drawLine(grid, Offset(left, y(tick)), Offset(size.width, y(tick)), 1.dp.toPx())
                drawText(tickLabels[index], topLeft = Offset((gutter - tickLabels[index].size.width).toFloat(), y(tick) - tickLabels[index].size.height / 2f))
            }
            val slot = (size.width - left) / weeks.size
            // Poucas colunas não se alargam até virar blocos.
            val width = minOf(slot * 0.7f, 32.dp.toPx())
            val radius = CornerRadius(3.dp.toPx())
            weeks.forEachIndexed { index, week ->
                val x = left + slot * index + (slot - width) / 2
                val split = y(week.sets.direct.toDouble()).roundToInt().toFloat().coerceAtMost(bottom)
                composedBar(color, Rect(x, split, x + width, bottom), Rect(x, y(week.sets.total.toDouble()), x + width, split), radius)
            }
            drawText(dates[0], topLeft = Offset(left, size.height - dateHeight))
            if (weeks.size > 1) drawText(dates[1], topLeft = Offset(size.width - dates[1].size.width, size.height - dateHeight))
        }
        if (chart != MuscleChart.LAST_WEEKS) { Hint(stringResource(R.string.muscles_period_chart_hint)); return@StatisticsCard }
        val last = weeks.last()
        Text(stringResource(R.string.muscles_this_week, average(last.sets.total)), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PartsCard(group: MuscleGroupId, detail: MuscleDetail) {
    StatisticsCard(stringResource(R.string.muscles_parts), Modifier.testTag("muscle-parts")) {
        val max = detail.parts.maxOf { it.perWeek.total }.toFloat()
        detail.parts.forEach { part ->
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                    Text(part.group?.label() ?: stringResource(R.string.muscle_group_no_subgroup, group.label()), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(average(part.perWeek.total), style = MaterialTheme.typography.bodyLarge)
                }
                StatisticsBar(part.perWeek.direct.toFloat(), part.perWeek.indirect.toFloat(), null, max)
            }
        }
        Hint(stringResource(R.string.muscles_parts_hint))
    }
}

@Composable
private fun FrequencyCard(detail: MuscleDetail, today: LocalDate) {
    StatisticsCard(stringResource(R.string.muscles_frequency), Modifier.testTag("muscle-frequency")) {
        val last = detail.overview.lastDirect
        if (last == null) { Text(stringResource(R.string.muscles_never_direct), style = MaterialTheme.typography.bodyMedium); return@StatisticsCard }
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Metric(average(detail.directDaysPerWeek), stringResource(R.string.muscles_days_per_week), "muscle-days", Modifier.weight(1f))
            Metric(detail.averageInterval?.let { average(it) } ?: stringResource(R.string.history_summary_unavailable),
                stringResource(R.string.muscles_interval), "muscle-interval", Modifier.weight(1f))
            Metric(daysAgo(last, today), stringResource(R.string.muscles_last), "muscle-last", Modifier.weight(1f))
        }
        Hint(stringResource(R.string.muscles_frequency_hint))
    }
}

@Composable
private fun ContributorsCard(detail: MuscleDetail, onOpen: (Long, String) -> Unit) {
    StatisticsCard(stringResource(R.string.muscles_contributors), Modifier.testTag("muscle-contributors")) {
        if (detail.contributors.isEmpty()) { Text(stringResource(R.string.muscles_no_contributors), style = MaterialTheme.typography.bodyMedium); return@StatisticsCard }
        detail.contributors.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val id = row.exerciseId
            Row(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget)
                .then(if (id != null) Modifier.clickable(role = Role.Button) { onOpen(id, row.name) } else Modifier)
                .semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                Column(Modifier.weight(1f)) {
                    Text(row.name, style = MaterialTheme.typography.bodyLarge)
                    Hint(stringResource(if (row.isDirect) R.string.muscles_contributor_direct else R.string.muscles_contributor_indirect,
                        pluralStringResource(R.plurals.history_sets, row.setCount, row.setCount), MuscleFactors.format(row.factor)))
                }
                Text(SessionMetrics.formatSets(row.equivalentSets), style = MaterialTheme.typography.titleMedium)
            }
        }
        Hint(stringResource(R.string.muscles_contributors_hint))
    }
}
