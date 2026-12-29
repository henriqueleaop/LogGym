package com.loggym.ui.statistics

import com.loggym.domain.logic.MusclePart
import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.logic.MuscleChart
import com.loggym.domain.logic.MuscleContributor
import com.loggym.domain.logic.MuscleDetail
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.logic.MuscleWeek
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.model.MuscleClassification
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

private val DayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val MonthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/yy")

@Composable
fun StatisticsMuscleScreen(onBack: () -> Unit, onOpenHistory: (ClosedRange<LocalDate>) -> Unit, onOpenExercise: (Long, String, TrackingType) -> Unit,
    viewModel: StatisticsMuscleViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val title = viewModel.group?.label().orEmpty()
    Scaffold(topBar = { HistoryTopBar(title, onBack) }) { padding ->
        val list = rememberLazyListState()
        var column by rememberSaveable(state.period) { mutableStateOf<Int?>(null) }
        // Fora da lista: com um único item ela perderia a posição a que precisa voltar.
        if (state.isLoading) LoadingState(Modifier.padding(padding).padding(LogGymSpacing.screen))
        else LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("muscle-detail")
            // Um toque fora do gráfico, onde nada mais responde, fecha a coluna escolhida.
            .pointerInput(Unit) { detectTapGestures { column = null } }, list, contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            val detail = state.detail
            when {
                state.failed || detail == null -> item(key = "error") { LoadError(viewModel::retry, stringResource(R.string.statistics_load_error)) }
                else -> {
                    item(key = "window") {
                        PeriodAndPlan(state.period, state.comparison, state.today, state.weekStart, viewModel::selectPeriod, viewModel::selectVersion)
                    }
                    if (state.classification == MuscleClassification.RECORDED) item(key = "classification") { Hint(stringResource(R.string.muscles_classification_recorded_hint)) }
                    item(key = "volume") { VolumeCard(detail, state.comparison, onHistory = { onOpenHistory(viewModel.historyRange()) }) }
                    item(key = "weeks") { WeeksCard(detail.chart, detail.weeks, column) { column = it } }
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
private fun VolumeCard(detail: MuscleDetail, comparison: PlanComparison, onHistory: () -> Unit) {
    StatisticsCard(stringResource(R.string.muscles_per_week), Modifier.testTag("muscle-volume"), stringResource(R.string.muscles_info)) {
        val sets = detail.overview.perWeek
        val planned = detail.overview.planned
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(average(sets.total), Modifier.testTag("muscle-total"), style = MaterialTheme.typography.headlineMedium)
            detail.previousPerWeek?.let { before ->
                val change = sets.total - before
                val sign = if (change.signum() > 0) "+" else if (change.signum() < 0) "−" else ""
                Text(stringResource(R.string.muscles_change, sign + average(change.abs()), average(before)), Modifier.testTag("muscle-change"),
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        StatisticsBar(sets.direct.toFloat(), sets.indirect.toFloat(), planned?.toFloat(), maxOf(sets.total, planned ?: BigDecimal.ZERO).toFloat())
        SetsLegend(planned != null) { series ->
            when (series) { SetsSeries.DIRECT -> sets.direct; SetsSeries.INDIRECT -> sets.indirect; SetsSeries.PLAN -> planned!! }
        }
        TargetsSinceHint(comparison)
        Hint(stringResource(R.string.muscles_period_total, SessionMetrics.formatSets(detail.total.total)))
        TextButton(onClick = onHistory, modifier = Modifier.testTag("muscle-open-history")) { Text(stringResource(R.string.muscles_open_history)) }
    }
}

/** Colunas por semana ou, em um período longo, por mês. */
@Composable
private fun WeeksCard(chart: MuscleChart, weeks: List<MuscleWeek>, selected: Int?, onSelect: (Int?) -> Unit) {
    val byMonth = chart == MuscleChart.PERIOD_MONTHS
    val format = if (byMonth) MonthYear else DayMonth
    val isEmpty = weeks.all { it.sets.total.signum() == 0 }
    StatisticsCard(stringResource(when (chart) {
        MuscleChart.LAST_WEEKS -> R.string.muscles_weeks
        MuscleChart.PERIOD_WEEKS -> R.string.muscles_period_weeks
        MuscleChart.PERIOD_MONTHS -> R.string.muscles_period_months
    }), Modifier.testTag("muscle-weeks"), if (isEmpty) null else stringResource(if (chart == MuscleChart.LAST_WEEKS) R.string.muscles_weeks_info else R.string.muscles_period_chart_info)) {
        if (isEmpty) { EmptyState(stringResource(if (chart == MuscleChart.LAST_WEEKS) R.string.muscles_weeks_empty else R.string.muscles_period_chart_empty)); return@StatisticsCard }
        if (weeks.any { it.planned != null }) SetsLegend(withPlan = true)
        SetsBarChart(weeks, selected, onSelect, label = { format.format(it.start) },
            name = { stringResource(if (byMonth) R.string.muscles_month_name else R.string.muscles_week_name, format.format(it.start)) }) {
            if (chart == MuscleChart.LAST_WEEKS) Text(stringResource(R.string.muscles_this_week, average(weeks.last().sets.total)), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PartsCard(group: MuscleGroupId, detail: MuscleDetail) {
    StatisticsCard(stringResource(R.string.muscles_parts), Modifier.testTag("muscle-parts"), stringResource(R.string.muscles_parts_hint)) {
        val max = detail.parts.maxOf { it.perWeek.total }.toFloat()
        val none = stringResource(R.string.muscle_group_no_subgroup, group.label())
        // Empates em ordem alfabética; o que não tem subgrupo fica por último.
        val parts = detail.parts.map { it to (it.group?.label() ?: none) }.sortedByLabel { it.second }
            .sortedWith(compareBy<Pair<MusclePart, String>> { it.first.group == null }.thenByDescending { it.first.perWeek.total })
        parts.forEach { (part, label) ->
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(average(part.perWeek.total), style = MaterialTheme.typography.bodyLarge)
                }
                StatisticsBar(part.perWeek.direct.toFloat(), part.perWeek.indirect.toFloat(), null, max)
                SetsValues(part.perWeek, planned = null)
            }
        }
    }
}

@Composable
private fun FrequencyCard(detail: MuscleDetail, today: LocalDate) {
    StatisticsCard(stringResource(R.string.muscles_frequency), Modifier.testTag("muscle-frequency"), stringResource(R.string.muscles_frequency_hint)) {
        val last = detail.overview.lastDirect
        if (last == null) { Text(stringResource(R.string.muscles_never_direct), style = MaterialTheme.typography.bodyMedium); return@StatisticsCard }
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Metric(average(detail.directDaysPerWeek), stringResource(R.string.muscles_days_per_week), "muscle-days", Modifier.weight(1f))
            Metric(detail.averageInterval?.let { average(it) } ?: stringResource(R.string.history_summary_unavailable),
                stringResource(R.string.muscles_interval), "muscle-interval", Modifier.weight(1f))
            Metric(daysAgo(last, today), stringResource(R.string.muscles_last), "muscle-last", Modifier.weight(1f))
        }
    }
}

/** Diretas e indiretas em partes separadas: o título de cada uma diz por que o exercício conta, e a linha, como chegou ao valor. */
@Composable
private fun ContributorsCard(detail: MuscleDetail, onOpen: (Long, String) -> Unit) {
    StatisticsCard(stringResource(R.string.muscles_contributors), Modifier.testTag("muscle-contributors")) {
        if (detail.contributors.isEmpty()) { Text(stringResource(R.string.muscles_no_contributors), style = MaterialTheme.typography.bodyMedium); return@StatisticsCard }
        val (direct, indirect) = detail.contributors.partition { it.isDirect }
        if (direct.isNotEmpty()) ContributorsSection(SetsSeries.DIRECT, R.string.muscles_contributors_direct, direct, onOpen)
        if (indirect.isNotEmpty()) ContributorsSection(SetsSeries.INDIRECT, R.string.muscles_contributors_indirect, indirect, onOpen)
    }
}

private const val FULL_PARTICIPATION = 100

@Composable
private fun ContributorsSection(series: SetsSeries, title: Int, rows: List<MuscleContributor>, onOpen: (Long, String) -> Unit) {
    Column(Modifier.testTag("contributors-${series.name}")) {
        Row(Modifier.fillMaxWidth().padding(vertical = LogGymSpacing.small).semantics(mergeDescendants = true) { heading() },
            Arrangement.spacedBy(LogGymSpacing.small), Alignment.CenterVertically) {
            SeriesMark(series)
            Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(SessionMetrics.formatSets(rows.sumOf { it.equivalentSets }), style = MaterialTheme.typography.titleMedium)
        }
        rows.forEach { row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val id = row.exerciseId
            Row(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget)
                .then(if (id != null) Modifier.clickable(role = Role.Button) { onOpen(id, row.name) } else Modifier)
                .padding(vertical = LogGymSpacing.small).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(LogGymSpacing.medium), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    com.loggym.ui.components.ExerciseTitle(row.name, row.exerciseId, style = MaterialTheme.typography.bodyLarge)
                    val sets = pluralStringResource(R.plurals.history_sets, row.setCount, row.setCount)
                    // Com participação total, séries feitas e contadas são o mesmo número.
                    Hint(if (row.factor == FULL_PARTICIPATION) sets else stringResource(R.string.muscles_contributor_factor, sets, MuscleFactors.format(row.factor)))
                }
                Text(SessionMetrics.formatSets(row.equivalentSets), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
