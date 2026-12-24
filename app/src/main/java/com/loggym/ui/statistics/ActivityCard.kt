package com.loggym.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.ActivityCell
import com.loggym.domain.logic.ActivitySummary
import com.loggym.domain.logic.TrainingDayStatus
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.monthTitle
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.theme.WorkoutPalette
import java.time.YearMonth
import java.util.Locale

/**
 * Frequência: três números (semana atual, sequência, média) e o mapa das últimas semanas.
 * Colunas = semanas (o dia de início no topo). Completo = cor cheia da divisão; parcial = cor suave com contorno;
 * nenhum = superfície neutra. O TalkBack lê um resumo em texto em vez de 119 células.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ActivityCard(activity: ActivitySummary, modifier: Modifier = Modifier, onDayClick: ((java.time.LocalDate) -> Unit)? = null) {
    OutlinedCard(modifier.fillMaxWidth().testTag("activity-card"), colors = LogGymCardDefaults.colors()) {
        Column(Modifier.padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Text(stringResource(R.string.activity_title), Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                Metric(activity.thisWeekDays.toString(), stringResource(R.string.activity_this_week), "activity-week", Modifier.weight(1f))
                Metric(activity.weekStreak.toString(),
                    pluralStringResource(R.plurals.activity_streak_weeks, activity.weekStreak), "activity-streak", Modifier.weight(1f))
                Metric(String.format(Locale.forLanguageTag("pt-BR"), "%.1f", activity.averageDaysPerWeek),
                    stringResource(R.string.activity_average), "activity-average", Modifier.weight(1f))
            }
            val first = YearMonth.from(activity.weeks.first().first().date)
            val last = YearMonth.from(activity.weeks.last().last().date)
            val description = pluralStringResource(R.plurals.activity_grid_description, activity.trainedDaysInGrid,
                activity.trainedDaysInGrid, activity.weeks.size) +
                (activity.workouts.firstOrNull()?.let { ". " + stringResource(R.string.activity_top_workout, it.second) } ?: "")
            Column(Modifier.fillMaxWidth().testTag("activity-grid").clearAndSetSemantics { contentDescription = description },
                verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                ActivityGrid(activity.weeks, onDayClick)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(first.monthTitle(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    // Parcial com contorno (0.6.1: sem a escala menos/mais).
                    Legend(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f), stringResource(R.string.activity_legend_partial), outlined = true)
                    Spacer(Modifier.width(LogGymSpacing.small))
                    Text(last.monthTitle(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (activity.workouts.isNotEmpty()) FlowRow(Modifier.fillMaxWidth().testTag("activity-workouts"),
                    horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                    activity.workouts.forEach { (color, name) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(10.dp).background(WorkoutPalette.color(color), CircleShape))
                            Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** Mapa desenhado em pixels inteiros ([ActivityGridLayout]) para manter as células alinhadas em qualquer largura. */
@Composable
private fun ActivityGrid(weeks: List<List<ActivityCell>>, onDayClick: ((java.time.LocalDate) -> Unit)?) {
    val currentClick by androidx.compose.runtime.rememberUpdatedState(onDayClick)
    val neutral = MaterialTheme.colorScheme.surfaceVariant
    val fallback = MaterialTheme.colorScheme.primary
    val colors = weeks.map { week -> week.map { cell -> cell.day?.let { WorkoutPalette.color(it.color) } ?: fallback } }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val layout = ActivityGridLayout(constraints.maxWidth, with(density) { 3.dp.roundToPx() }, weeks.size)
        // Dias sem treino não abrem nada. No TalkBack, o calendário do Histórico oferece os mesmos dias com rótulo.
        val tap = if (onDayClick == null) Modifier else Modifier.pointerInput(weeks, layout) {
            detectTapGestures { offset ->
                layout.cellAt(offset.x, offset.y)?.let { (column, row) -> weeks[column][row] }
                    ?.takeIf { it.status != null }?.let { currentClick?.invoke(it.date) }
            }
        }
        Canvas(Modifier.fillMaxWidth().height(with(density) { layout.height.toDp() }).testTag("activity-map").then(tap)) {
            val radius = CornerRadius(3.dp.toPx())
            val stroke = 1.dp.toPx()
            weeks.forEachIndexed { column, week ->
                week.forEachIndexed { row, cell ->
                    if (cell.future) return@forEachIndexed
                    val topLeft = Offset(layout.left(column).toFloat(), layout.top(row).toFloat())
                    val size = Size(layout.side.toFloat(), layout.side.toFloat())
                    val color = colors[column][row]
                    when (cell.status) {
                        TrainingDayStatus.COMPLETE -> drawRoundRect(color, topLeft, size, radius)
                        TrainingDayStatus.PARTIAL -> {
                            drawRoundRect(color.copy(alpha = 0.35f), topLeft, size, radius)
                            drawRoundRect(color, topLeft + Offset(stroke / 2, stroke / 2),
                                Size(size.width - stroke, size.height - stroke), radius, Stroke(stroke))
                        }
                        null -> drawRoundRect(neutral, topLeft, size, radius)
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String, outlined: Boolean = false) {
    val shape = RoundedCornerShape(2.dp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(10.dp).background(color, shape).then(
            if (outlined) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, shape) else Modifier))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Metric(value: String, label: String, tag: String, modifier: Modifier) {
    Column(modifier.testTag(tag).semantics(mergeDescendants = true) {}) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
