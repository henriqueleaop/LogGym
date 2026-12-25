package com.loggym.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.ExerciseProgress
import com.loggym.domain.logic.ExerciseRecords
import com.loggym.domain.logic.ProgressMetric
import com.loggym.domain.logic.ProgressPeriod
import com.loggym.domain.logic.ProgressValue
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.WeightFormat
import com.loggym.domain.model.TrackingType
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadingState
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import com.loggym.ui.util.formatSetDuration
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

private fun ProgressMetric.labelRes() = when (this) {
    ProgressMetric.MAX_WEIGHT -> R.string.progress_max_weight
    ProgressMetric.REPS_AT_LOAD -> R.string.progress_reps_at_load
    ProgressMetric.VOLUME -> R.string.progress_volume
    ProgressMetric.MAX_DURATION -> R.string.progress_max_duration
}

private fun ProgressPeriod.labelRes() = when (this) {
    ProgressPeriod.THREE_MONTHS -> R.string.progress_period_3
    ProgressPeriod.SIX_MONTHS -> R.string.progress_period_6
    ProgressPeriod.ONE_YEAR -> R.string.progress_period_12
    ProgressPeriod.ALL -> R.string.progress_period_all
}

private fun ProgressMetric.format(value: Double): String = when (this) {
    ProgressMetric.MAX_WEIGHT -> "${WeightFormat.format(value)} kg"
    ProgressMetric.REPS_AT_LOAD -> "${value.roundToInt()} rep."
    ProgressMetric.VOLUME -> SessionMetrics.formatVolumeKg(value)
    ProgressMetric.MAX_DURATION -> formatSetDuration(value.roundToInt())
}

/** UX-FB-08: evolução por treino. A aba Treinos é a versão em tabela dos mesmos dados. */
@Composable
internal fun ExerciseProgressPane(state: ExerciseHistoryUiState, type: TrackingType, onRetry: () -> Unit) {
    val metrics = ProgressMetric.available(type)
    var metricIndex by rememberSaveable(type) { mutableIntStateOf(0) }
    var period by rememberSaveable { mutableStateOf(ProgressPeriod.SIX_MONTHS) }
    val metric = metrics[metricIndex.coerceIn(metrics.indices)]
    // UX-FB-35: começa pela carga usada em mais treinos.
    val loads = remember(state.performed) { ExerciseRecords.loads(state.performed) }
    var chosenLoad by rememberSaveable { mutableStateOf<Double?>(null) }
    val load = chosenLoad?.takeIf { it in loads } ?: loads.firstOrNull()
    val series = remember(state.progress, state.performed, metric, period, load, state.today) {
        val zone = ZoneId.systemDefault()
        if (metric != ProgressMetric.REPS_AT_LOAD) ExerciseProgress.series(state.progress, metric, period, state.today, zone)
        else ExerciseProgress.inPeriod(load?.let { ExerciseRecords.repsAt(state.performed, it) }.orEmpty(), period, state.today, zone)
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(LogGymSpacing.screen).testTag("exercise-progress"),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        when {
            state.stats == null && state.loading -> { LoadingState(); return@Column }
            state.stats == null && state.failed -> { HistoryError(onRetry); return@Column }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            if (metrics.size > 1) metrics.forEachIndexed { index, item ->
                FilterChip(item == metric, { metricIndex = index }, label = { Text(stringResource(item.labelRes())) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            ProgressPeriod.entries.forEach { item ->
                FilterChip(item == period, { period = item }, label = { Text(stringResource(item.labelRes())) })
            }
        }
        if (metric == ProgressMetric.REPS_AT_LOAD && loads.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("progress-loads"),
            horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            loads.sorted().forEach { item ->
                FilterChip(item == load, { chosenLoad = item }, label = { Text("${WeightFormat.format(item)} kg") })
            }
        }
        if (series.isEmpty()) { EmptyState(stringResource(R.string.progress_empty)); return@Column }
        var selectedId by rememberSaveable(metric, period, load) { mutableStateOf<Long?>(null) }
        val selected = series.firstOrNull { it.sessionId == selectedId } ?: series.last()
        Column {
            Text(metric.format(selected.value), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("progress-value"))
            val label = if (metric == ProgressMetric.REPS_AT_LOAD && load != null) stringResource(R.string.progress_reps_with, WeightFormat.format(load))
                else stringResource(metric.labelRes())
            Text("$label · ${selected.startedAt.formatDay()}", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (series.size < 2) { Text(stringResource(R.string.progress_single), style = MaterialTheme.typography.bodyMedium); return@Column }
        val change = series.last().value - series.first().value
        val sign = if (change > 0) "+" else if (change < 0) "−" else ""
        Text(stringResource(R.string.progress_change, sign + metric.format(abs(change))), style = MaterialTheme.typography.bodyMedium)
        ProgressChart(series, metric, selected) { selectedId = it.sessionId }
        Text(stringResource(R.string.progress_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProgressChart(series: List<ProgressValue>, metric: ProgressMetric, selected: ProgressValue, onSelect: (ProgressValue) -> Unit) {
    val first = series.first()
    val last = series.last()
    val description = stringResource(R.string.progress_description, stringResource(metric.labelRes()), series.size, metric.format(first.value),
        first.startedAt.formatDay(), metric.format(last.value), last.startedAt.formatDay(), metric.format(series.maxOf { it.value }))
    val line = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val grid = MaterialTheme.colorScheme.outlineVariant
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.labelSmall.copy(color = ink)
    val measurer = rememberTextMeasurer()
    val ticks = remember(series) { ExerciseProgress.ticks(series.minOf { it.value }, series.maxOf { it.value }, minStep = if (metric == ProgressMetric.REPS_AT_LOAD) 1.0 else 0.0) }
    val tickLabels = remember(ticks, metric, style) { ticks.map { measurer.measure(metric.format(it), style) } }
    val dates = remember(series, style) { listOf(first, last).map { measurer.measure(it.startedAt.formatDay(), style) } }
    val gutter = tickLabels.maxOf { it.size.width }
    val dateHeight = dates.maxOf { it.size.height }
    val currentSelect by rememberUpdatedState(onSelect)

    // Eixo X proporcional ao tempo; as posições servem ao desenho e ao toque.
    fun position(index: Int, left: Float, right: Float): Float {
        val span = (last.startedAt.epochSecond - first.startedAt.epochSecond).toFloat()
        return if (span <= 0f) left + (right - left) * index / (series.size - 1)
        else left + (right - left) * (series[index].startedAt.epochSecond - first.startedAt.epochSecond) / span
    }
    Canvas(Modifier.fillMaxWidth().height(220.dp).testTag("progress-chart").semantics { contentDescription = description }
        .pointerInput(series, gutter) {
            val left = gutter + 14.dp.toPx()
            fun pick(x: Float) = currentSelect(series[series.indices.minBy { abs(position(it, left, size.width - 8.dp.toPx()) - x) }])
            detectTapGestures { pick(it.x) }
        }
        .pointerInput(series, gutter) {
            val left = gutter + 14.dp.toPx()
            detectHorizontalDragGestures { change, _ ->
                change.consume()
                currentSelect(series[series.indices.minBy { abs(position(it, left, size.width - 8.dp.toPx()) - change.position.x) }])
            }
        }) {
        val left = gutter + 14.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val top = 10.dp.toPx()
        val bottom = size.height - dateHeight - 10.dp.toPx()
        fun y(value: Double) = (bottom - (value - ticks.first()) / (ticks.last() - ticks.first()) * (bottom - top)).toFloat()
        ticks.forEachIndexed { index, tick ->
            drawLine(grid, Offset(gutter + 6.dp.toPx(), y(tick)), Offset(size.width, y(tick)), 1.dp.toPx())
            val label = tickLabels[index]
            drawText(label, topLeft = Offset((gutter - label.size.width).toFloat(), y(tick) - label.size.height / 2f))
        }
        val dateY = size.height - dateHeight
        drawText(dates[0], topLeft = Offset(gutter + 6.dp.toPx(), dateY))
        drawText(dates[1], topLeft = Offset(size.width - dates[1].size.width, dateY))
        val points = series.mapIndexed { index, item -> Offset(position(index, left, right), y(item.value)) }
        val focus = points[series.indexOf(selected)]
        drawLine(ink, Offset(focus.x, top), Offset(focus.x, bottom), 1.dp.toPx())
        val path = Path().apply { points.forEachIndexed { index, p -> if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        drawPath(path, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Muitos treinos: só a linha e o ponto escolhido, para os marcadores não se fundirem.
        if (series.size <= 20) points.forEach { drawCircle(surface, 6.dp.toPx(), it); drawCircle(line, 4.dp.toPx(), it) }
        drawCircle(surface, 8.dp.toPx(), focus)
        drawCircle(line, 6.dp.toPx(), focus)
    }
}
