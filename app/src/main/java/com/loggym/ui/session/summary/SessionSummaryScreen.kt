package com.loggym.ui.session.summary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.logic.*
import com.loggym.ui.components.ChartCallout
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.statistics.Metric
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.theme.logGymSuccessColor
import com.loggym.ui.util.formatDayMonth
import com.loggym.ui.util.formatSetDuration
import com.loggym.ui.util.recordValue
import com.loggym.ui.util.sessionDurationSeconds
import kotlin.math.abs

/** UX-FB-42: o que aconteceu no treino que acabou de terminar: números, volume, recordes e a evolução de cada exercício. */
@Composable
fun SessionSummaryScreen(onClose: () -> Unit, onOpenHistory: (Long) -> Unit, viewModel: SessionSummaryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state) { if (state == SessionSummaryUiState.Missing) onClose() }
    Scaffold(bottomBar = {
        Surface {
            FlowRow(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small, Alignment.End), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton({ onOpenHistory(viewModel.sessionId) }, Modifier.heightIn(min = 48.dp).testTag("summary-open-history")) { Text(stringResource(R.string.summary_open_history)) }
                Button(onClose, Modifier.heightIn(min = 48.dp).testTag("summary-close")) { Text(stringResource(R.string.summary_done)) }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(LogGymSpacing.screen).testTag("session-summary"),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.section)) {
            when (val current = state) {
                SessionSummaryUiState.Loading, SessionSummaryUiState.Missing -> LoadingState()
                SessionSummaryUiState.Failed -> LoadError(viewModel::retry)
                is SessionSummaryUiState.Ready -> Content(current)
            }
        }
    }
}

@Composable
private fun Content(state: SessionSummaryUiState.Ready) {
    val summary = state.summary
    val session = summary.session
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Filled.CheckCircle, null, Modifier.size(40.dp), tint = logGymSuccessColor())
        Column {
            Text(stringResource(R.string.session_finished_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            Text(listOf(session.workoutName.trim(), session.startedAt.formatDayMonth()).filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        sessionDurationSeconds(session.startedAt, session.finishedAt)?.let {
            Metric(SessionMetrics.formatElapsedDuration(it), stringResource(R.string.summary_duration), "summary-duration", Modifier)
        }
        Metric("${state.sets}", pluralStringResource(R.plurals.summary_sets, state.sets), "summary-sets", Modifier)
        session.volumeKg?.let { Metric(SessionMetrics.formatVolumeKg(it), stringResource(R.string.summary_volume), "summary-volume", Modifier) }
    }
    if (session.isPartial) Text(stringResource(R.string.summary_partial), Modifier.testTag("summary-partial"),
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (summary.volumes.isNotEmpty()) VolumeChart(summary.volumes, summary.volumeDeltaPercent)
    if (summary.records.isNotEmpty()) Records(summary.records)
    if (summary.exercises.isNotEmpty()) Exercises(summary.exercises)
}

@Composable
private fun Title(text: String) = Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)

/** Colunas do volume dos últimos treinos da divisão, com este em destaque. Tocar em uma mostra a data e o valor. */
@Composable
private fun VolumeChart(volumes: List<WorkoutVolume>, delta: Int?) = Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
    Title(stringResource(R.string.summary_volume_title))
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val open = selected?.takeIf { it in volumes.indices }
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val dates = remember(volumes, style) { volumes.map { measurer.measure(it.startedAt.formatDayMonth(), style) } }
    val strong = MaterialTheme.colorScheme.primary
    val soft = strong.copy(alpha = 0.4f)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val spoken = volumes.map { it.startedAt.formatDayMonth() + ": " + SessionMetrics.formatVolumeKg(it.volumeKg) }.joinToString(". ")
    ChartCallout(open?.let { index -> { width -> width / volumes.size * (index + 0.5f) } }, lines = 2, idle = { if (delta != null) VolumeDelta(delta) }) {
        open?.let { volumes[it] }?.let {
            Text(it.startedAt.formatDayMonth(), style = MaterialTheme.typography.labelMedium)
            Text(SessionMetrics.formatVolumeKg(it.volumeKg), style = MaterialTheme.typography.bodyMedium)
        }
    }
    Canvas(Modifier.fillMaxWidth().height(140.dp).testTag("summary-volume-chart").semantics { contentDescription = spoken }
        .pointerInput(volumes) {
            detectTapGestures { tap ->
                val index = (tap.x / size.width * volumes.size).toInt().coerceIn(volumes.indices)
                selected = index.takeIf { it != selected }
            }
        }) {
        val bottom = size.height - dates.maxOf { it.size.height } - 6.dp.toPx()
        val max = volumes.maxOf { it.volumeKg }.coerceAtLeast(1.0)
        val slot = size.width / volumes.size
        val width = minOf(slot * 0.6f, 40.dp.toPx())
        // Com fonte grande as datas não cabem todas: ficam as alternadas, sempre com a deste treino.
        val step = if (dates.maxOf { it.size.width } + 4.dp.toPx() > slot) 2 else 1
        volumes.forEachIndexed { index, volume ->
            val center = slot * (index + 0.5f)
            val top = (bottom - volume.volumeKg / max * bottom).toFloat()
            val radius = CornerRadius(4.dp.toPx())
            if (volume.volumeKg > 0.0) drawPath(Path().apply {
                addRoundRect(RoundRect(center - width / 2, minOf(top, bottom - 1.dp.toPx()), center + width / 2, bottom, topLeftCornerRadius = radius, topRightCornerRadius = radius))
            }, if (index == (open ?: volumes.lastIndex)) strong else soft)
            if ((volumes.lastIndex - index) % step == 0) drawText(dates[index],
                topLeft = Offset((center - dates[index].size.width / 2f).coerceIn(0f, size.width - dates[index].size.width), size.height - dates[index].size.height))
        }
        drawLine(grid, Offset(0f, bottom), Offset(size.width, bottom), 1.dp.toPx())
    }
}

@Composable
private fun VolumeDelta(delta: Int) = TrendText(if (delta > 0) Trend.UP else if (delta < 0) Trend.DOWN else Trend.SAME,
    if (delta == 0) stringResource(R.string.summary_volume_same) else stringResource(R.string.summary_volume_delta, abs(delta)),
    stringResource(when { delta > 0 -> R.string.summary_volume_up_a11y; delta < 0 -> R.string.summary_volume_down_a11y; else -> R.string.summary_volume_same }, abs(delta)),
    Modifier.testTag("summary-volume-delta"))

/** Seta e valor: o sentido nunca depende só da cor. Uma queda não é erro, então não usa a cor de erro. */
@Composable
private fun TrendText(trend: Trend, text: String, spoken: String, modifier: Modifier = Modifier) =
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically) {
        val color = if (trend == Trend.UP) logGymSuccessColor() else MaterialTheme.colorScheme.onSurfaceVariant
        if (trend != Trend.SAME) Icon(if (trend == Trend.UP) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, Modifier.size(20.dp), tint = color)
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }

@Composable
private fun Records(records: List<ExerciseRecord>) = Column(Modifier.testTag("summary-records"), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
    Title(pluralStringResource(R.plurals.records_count, records.size, records.size))
    records.forEach { record ->
        Card(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.Star, null)
                Column(Modifier.weight(1f)) {
                    com.loggym.ui.components.ExerciseTitle(record.name, record.exerciseId, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                        Text(record.change(), style = MaterialTheme.typography.bodyLarge)
                        record.gain()?.let { Text(it, style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterVertically)) }
                    }
                }
            }
        }
    }
}

/** "80 kg → 82,5 kg", "30 kg: 8 → 10 reps" ou "0:45 → 1:00". */
private fun ExerciseRecord.change(): String {
    val now = mark
    val before = previousMark
    return when (kind) {
        RecordKind.LOAD -> listOfNotNull(before?.let { kg(it.weightKg) }, now?.let { kg(it.weightKg) }).joinToString(" → ")
        RecordKind.REPS -> "${kg(now?.weightKg ?: 0.0)}: " + listOfNotNull(before?.reps, now?.reps).joinToString(" → ") + " reps"
        RecordKind.DURATION -> listOfNotNull(previousSeconds, durationSeconds).joinToString(" → ", transform = ::formatSetDuration)
    }
}

private fun ExerciseRecord.gain(): String? = when (kind) {
    RecordKind.LOAD -> previousMark?.let { (if (mark!!.weightKg < it.weightKg) "−" else "+") + kg(abs(mark.weightKg - it.weightKg)) }
    RecordKind.REPS -> previousMark?.let { "+" + reps(mark!!.reps - it.reps) }
    RecordKind.DURATION -> previousSeconds?.let { "+" + formatSetDuration(durationSeconds!! - it) }
}

private fun kg(value: Double) = WeightFormat.format(value) + " kg"
private fun reps(value: Int) = if (value == 1) "1 rep" else "$value reps"

@Composable
private fun Exercises(exercises: List<ExerciseEvolution>) = Column(Modifier.testTag("summary-exercises")) {
    Title(stringResource(R.string.summary_exercises))
    if (exercises.any { it.trend != null }) Text(stringResource(R.string.summary_exercises_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    exercises.forEachIndexed { index, exercise ->
        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).semantics(mergeDescendants = true) {}.testTag("summary-exercise-$index"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                com.loggym.ui.components.ExerciseTitle(exercise.name, exercise.exerciseId, style = MaterialTheme.typography.bodyLarge)
                if (exercise.mark != null || exercise.seconds != null) Text(recordValue(exercise.mark, exercise.seconds), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            exercise.trend?.let { trend ->
                // Com ajuda da máquina, a seta para cima é menos ajuda: sem dizer isso, "5 kg" pareceria mais carga.
                val less = exercise.assistanceDelta()
                val change = if (less == null) exercise.change() else stringResource(R.string.summary_assistance, (if (less < 0) "−" else "+") + kg(abs(less)))
                TrendText(trend, change ?: stringResource(R.string.summary_same), if (less != null) stringResource(if (less < 0) R.string.summary_less_assistance else R.string.summary_more_assistance, kg(abs(less))) else when (trend) {
                    Trend.UP -> stringResource(R.string.summary_up_a11y, change.orEmpty())
                    Trend.DOWN -> stringResource(R.string.summary_down_a11y, change.orEmpty())
                    Trend.SAME -> stringResource(R.string.summary_same_a11y)
                })
            }
        }
    }
}

/** Quanto a ajuda da máquina mudou; nulo se a carga é outra coisa ou se ela não mudou. */
private fun ExerciseEvolution.assistanceDelta(): Double? = if (loadMode?.lessIsHarder != true) null
    else previousMark?.let { before -> mark?.let { it.weightKg - before.weightKg } }?.takeIf { it != 0.0 }

/** Quanto mudou, sem sinal: a seta diz o sentido. Nulo quando está igual. */
private fun ExerciseEvolution.change(): String? {
    val now = mark
    val before = previousMark
    return when {
        trend == Trend.SAME -> null
        now != null && before != null -> if (now.weightKg != before.weightKg) kg(abs(now.weightKg - before.weightKg)) else reps(abs(now.reps - before.reps))
        else -> formatSetDuration(abs((seconds ?: 0) - (previousSeconds ?: 0)))
    }
}
