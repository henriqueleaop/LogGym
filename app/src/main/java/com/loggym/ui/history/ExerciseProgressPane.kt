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
import androidx.compose.runtime.saveable.Saver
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
import com.loggym.domain.logic.CustomPeriod
import com.loggym.domain.logic.ExerciseProgress
import com.loggym.domain.logic.ExerciseRecords
import com.loggym.domain.logic.ProgressComparison
import com.loggym.domain.logic.ProgressMetric
import com.loggym.domain.logic.ProgressPeriod
import com.loggym.domain.logic.ProgressRange
import com.loggym.domain.logic.ProgressValue
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.WeightFormat
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.WorkoutOrigin
import com.loggym.ui.components.ChartCallout
import com.loggym.ui.components.InfoTip
import com.loggym.ui.components.LegendMark
import com.loggym.ui.components.WorkoutLegend
import com.loggym.ui.theme.WorkoutPalette
import com.loggym.ui.theme.logGymSuccessColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.loggym.domain.model.WeekStart
import com.loggym.ui.components.DateFilterChip
import com.loggym.ui.components.DateRangeDialog
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.rangeLabel
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import com.loggym.ui.util.formatSetDuration
import java.time.LocalDate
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
    var period by rememberSaveable(stateSaver = ProgressRangeSaver) { mutableStateOf(ProgressRange.DEFAULT) }
    val metric = metrics[metricIndex.coerceIn(metrics.indices)]
    // UX-FB-35: começa pela carga usada em mais treinos.
    val loads = remember(state.performed) { ExerciseRecords.loads(state.performed) }
    var chosenLoad by rememberSaveable { mutableStateOf<Double?>(null) }
    val load = chosenLoad?.takeIf { it in loads } ?: loads.firstOrNull()
    val byLoad = metric == ProgressMetric.REPS_AT_LOAD
    val all = remember(state.progress, state.performed, metric, load, state.today) {
        val zone = ZoneId.systemDefault()
        if (!byLoad) ExerciseProgress.series(state.progress, metric, ProgressPeriod.ALL, state.today, zone)
        else ExerciseProgress.inPeriod(load?.let { ExerciseRecords.repsAt(state.performed, it) }.orEmpty(), ProgressPeriod.ALL, state.today, zone)
    }
    val series = remember(all, period, state.today) { ExerciseProgress.inPeriod(all, period, state.today, ZoneId.systemDefault()) }
    val origins = remember(state.performed) { state.performed.associate { it.sessionId to it.origin } }
    var selectedId by rememberSaveable(metric, period, load) { mutableStateOf<Long?>(null) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
        // Um toque fora do gráfico, onde nada mais responde, fecha o ponto escolhido.
        .pointerInput(metric, period, load) { detectTapGestures { selectedId = null } }
        .padding(LogGymSpacing.screen).testTag("exercise-progress"),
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
        PeriodChips(period, state.today, state.weekStart) { period = it }
        if (metric == ProgressMetric.REPS_AT_LOAD && loads.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("progress-loads"),
            horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            loads.sorted().forEach { item ->
                FilterChip(item == load, { chosenLoad = item }, label = { Text("${WeightFormat.format(item)} kg") })
            }
        }
        if (series.isEmpty()) { EmptyState(stringResource(if (state.entries.isEmpty() && !state.failed) R.string.exercise_history_empty else R.string.progress_empty)); return@Column }
        val latest = series.last()
        Column {
            Text(metric.format(latest.value), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("progress-value"))
            val label = if (byLoad && load != null) stringResource(R.string.progress_reps_with, WeightFormat.format(load)) else stringResource(metric.labelRes())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (period is CustomPeriod) R.string.progress_latest_in_period else R.string.progress_latest, label, latest.startedAt.formatDay()), Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                InfoTip(label, stringResource(metric.infoRes()) + "\n\n" + stringResource(R.string.progress_info))
            }
        }
        ProgressSummary(ExerciseProgress.compare(all, series), metric, wholeHistory = period == ProgressPeriod.ALL)
        if (series.size < 2) { Text(stringResource(R.string.progress_single), style = MaterialTheme.typography.bodyMedium); return@Column }
        ProgressChart(series, metric, origins, series.firstOrNull { it.sessionId == selectedId }) { selectedId = it?.sessionId }
        WorkoutLegend(series.mapNotNull { origins[it.sessionId] }.groupingBy { it.color to it.workoutName.trim() }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }.filter { it.second.isNotEmpty() }, Modifier.testTag("progress-legend"))
    }
}

/** As janelas prontas e o mesmo seletor de datas das outras abas; limpar volta aos 6 meses. */
@Composable
private fun PeriodChips(selected: ProgressRange, today: LocalDate, weekStart: WeekStart, onSelect: (ProgressRange) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val custom = selected as? CustomPeriod
    val clear = { onSelect(ProgressRange.DEFAULT) }
    FlowRow(Modifier.testTag("progress-period"), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        ProgressPeriod.entries.forEach { item ->
            FilterChip(item == selected, { onSelect(item) }, label = { Text(stringResource(item.labelRes())) })
        }
        DateFilterChip("progress-custom-period", stringResource(R.string.history_filter_custom), custom?.let { rangeLabel(it.from, it.to) },
            onClick = { choosing = true }, onClear = clear)
    }
    if (choosing) DateRangeDialog(custom?.from, custom?.to, today, weekStart, latest = today, onDismiss = { choosing = false }, onClear = clear) { from, to ->
        choosing = false
        onSelect(CustomPeriod(from, to))
    }
}

private val ProgressRangeSaver = Saver<ProgressRange, String>({ it.key }, ProgressRange::parse)

private fun ProgressMetric.infoRes() = when (this) {
    ProgressMetric.MAX_WEIGHT -> R.string.progress_max_weight_info
    ProgressMetric.REPS_AT_LOAD -> R.string.progress_reps_info
    ProgressMetric.VOLUME -> R.string.progress_volume_info
    ProgressMetric.MAX_DURATION -> R.string.progress_max_duration_info
}

/** O treino mais recente contra o primeiro do período e o anterior. Cada diferença tem sinal e texto, além da cor. */
@Composable
private fun ProgressSummary(comparison: ProgressComparison, metric: ProgressMetric, wholeHistory: Boolean) {
    val byLoad = metric == ProgressMetric.REPS_AT_LOAD
    Column(Modifier.fillMaxWidth().testTag("progress-summary"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (comparison.sinceFirst == null && comparison.sincePrevious == null) Text(stringResource(R.string.progress_not_enough),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        comparison.sinceFirst?.let { ChangeLine(it, metric, when {
            byLoad && wholeHistory -> R.string.progress_since_first_load
            byLoad -> R.string.progress_since_first_load_period
            wholeHistory -> R.string.progress_since_first
            else -> R.string.progress_since_first_period
        }, "progress-since-first") }
        comparison.sincePrevious?.let { ChangeLine(it, metric, if (byLoad) R.string.progress_since_previous_load else R.string.progress_since_previous, "progress-since-previous") }
    }
}

@Composable
private fun ChangeLine(change: Double, metric: ProgressMetric, text: Int, tag: String) {
    val delta = when {
        change > 0 -> "+" + metric.format(change)
        change < 0 -> "−" + metric.format(-change)
        else -> stringResource(R.string.progress_no_change)
    }
    val color = when { change > 0 -> logGymSuccessColor(); change < 0 -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.onSurface }
    val full = stringResource(text, delta)
    val start = full.indexOf(delta)
    Text(buildAnnotatedString { append(full); addStyle(SpanStyle(color = color, fontWeight = FontWeight.Medium), start, start + delta.length) },
        Modifier.testTag(tag), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ProgressChart(series: List<ProgressValue>, metric: ProgressMetric, origins: Map<Long, WorkoutOrigin>, selected: ProgressValue?,
    onSelect: (ProgressValue?) -> Unit) {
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
    val current by rememberUpdatedState(selected)
    // Cada ponto tem a cor da divisão em que foi feito; sem ela, a da linha.
    val colors = series.map { point -> origins[point.sessionId]?.let { WorkoutPalette.color(it.color) } ?: line }
    val left = gutter + with(LocalDensity.current) { 14.dp.toPx() }
    val margin = with(LocalDensity.current) { 8.dp.toPx() }

    // Eixo X proporcional ao tempo; as posições servem ao desenho e ao toque.
    fun position(index: Int, left: Float, right: Float): Float {
        val span = (last.startedAt.epochSecond - first.startedAt.epochSecond).toFloat()
        return if (span <= 0f) left + (right - left) * index / (series.size - 1)
        else left + (right - left) * (series[index].startedAt.epochSecond - first.startedAt.epochSecond) / span
    }
    val point = selected?.let(series::indexOf)?.takeIf { it >= 0 }
    ChartCallout(point?.let { index -> { width -> position(index, left, width - margin) } }, lines = 2) {
        if (point != null) PointDetails(series[point], metric, origins[series[point].sessionId], colors[point])
    }
    Canvas(Modifier.fillMaxWidth().height(200.dp).testTag("progress-chart").semantics { contentDescription = description }
        .pointerInput(series, gutter) {
            detectTapGestures { tap ->
                val nearest = series[series.indices.minBy { abs(position(it, left, size.width - margin) - tap.x) }]
                currentSelect(nearest.takeIf { it != current })
            }
        }
        .pointerInput(series, gutter) {
            detectHorizontalDragGestures { change, _ ->
                change.consume()
                currentSelect(series[series.indices.minBy { abs(position(it, left, size.width - margin) - change.position.x) }])
            }
        }) {
        val right = size.width - margin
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
        if (point != null) drawLine(ink, Offset(points[point].x, 0f), Offset(points[point].x, bottom), 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
        val path = Path().apply { points.forEachIndexed { index, p -> if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        drawPath(path, if (colors.all { it == line }) line else line.copy(alpha = 0.5f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Com muitos treinos os marcadores encolhem, para não se fundirem.
        val radius = when { series.size <= 20 -> 4.dp; series.size <= 60 -> 3.dp; else -> 2.dp }.toPx()
        points.forEachIndexed { index, at -> drawCircle(surface, radius * 1.5f, at); drawCircle(colors[index], radius, at) }
        if (point != null) { drawCircle(surface, 9.dp.toPx(), points[point]); drawCircle(colors[point], 7.dp.toPx(), points[point]) }
    }
}

/** Valor, divisão, plano e dia do treino tocado. */
@Composable
private fun ColumnScope.PointDetails(value: ProgressValue, metric: ProgressMetric, origin: WorkoutOrigin?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LegendMark(color)
        Text(listOfNotNull(origin?.workoutName?.trim()?.ifEmpty { null }, metric.format(value.value)).joinToString(" · "), style = MaterialTheme.typography.labelLarge)
    }
    Text(listOfNotNull(value.startedAt.formatDay(), origin?.planName?.trim()?.ifEmpty { null }).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
