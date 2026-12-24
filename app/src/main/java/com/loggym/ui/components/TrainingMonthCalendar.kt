package com.loggym.ui.components

import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.TrainingDayStatus
import com.loggym.domain.model.WeekStart
import com.loggym.ui.theme.LogGymSpacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
/** Altura de 48 dp mantém o alvo de toque mínimo do app; o círculo visível é menor. */
private val CellHeight = 48.dp
private val DotSize = 36.dp

/** "Dezembro 2026" no padrão pt-BR, com inicial maiúscula. */
fun YearMonth.monthTitle(): String =
    month.getDisplayName(TextStyle.FULL_STANDALONE, PtBr).replaceFirstChar { it.titlecase(PtBr) } + " " + year

/**
 * S15: calendário mensal compacto do histórico. A semana começa em [weekStart]. Dias com treino
 * completo ficam preenchidos; dias só com registro parcial ficam contornados (o estado também é anunciado
 * em texto ao TalkBack). Apenas dias com treino são tocáveis. Arrastar na horizontal troca o mês.
 */
@Composable
fun TrainingMonthCalendar(
    month: YearMonth,
    days: Map<LocalDate, TrainingDayStatus>,
    today: LocalDate,
    selected: LocalDate?,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTitleClick: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    /** S16: cor (índice) da divisão principal de cada dia treinado. */
    dayColors: Map<LocalDate, Int> = emptyMap(),
    weekStart: WeekStart = WeekStart.DEFAULT,
) {
    val swipeThreshold = with(LocalDensity.current) { 56.dp.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { dragged += it }
    Column(modifier.fillMaxWidth().testTag("history-calendar")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = canGoBack, modifier = Modifier.testTag("calendar-previous")) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous_month))
            }
            val todayLabel = stringResource(R.string.calendar_go_today)
            TextButton(onClick = onTitleClick, modifier = Modifier.weight(1f).testTag("calendar-title")
                .semantics { onClick(label = todayLabel) { onTitleClick(); true } }) {
                Text(month.monthTitle(), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
            }
            IconButton(onClick = onNext, enabled = canGoForward, modifier = Modifier.testTag("calendar-next")) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next_month))
            }
        }
        Row(Modifier.fillMaxWidth().testTag("calendar-weekdays").clearAndSetSemantics {}) {
            weekStart.days.forEach { weekday ->
                Text(weekday.getDisplayName(TextStyle.NARROW_STANDALONE, PtBr).uppercase(PtBr),
                    Modifier.weight(1f).padding(vertical = LogGymSpacing.extraSmall),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Column(
            Modifier.fillMaxWidth().draggable(dragState, Orientation.Horizontal,
                onDragStarted = { dragged = 0f },
                onDragStopped = {
                    if (abs(dragged) > swipeThreshold) { if (dragged > 0 && canGoBack) onPrevious() else if (dragged < 0 && canGoForward) onNext() }
                    dragged = 0f
                }),
        ) {
            val leading = weekStart.days.indexOf(month.atDay(1).dayOfWeek)
            val cells = List(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        Box(Modifier.weight(1f).height(CellHeight), contentAlignment = Alignment.Center) {
                            if (date != null) DayCell(date, days[date], dayColors[date], date == today, date == selected, onSelect)
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private val DayDescription: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr)

@Composable
private fun DayCell(date: LocalDate, status: TrainingDayStatus?, colorIndex: Int?, isToday: Boolean, isSelected: Boolean,
    onSelect: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    // S16: cor da divisão principal do dia; texto claro/escuro conforme a luminância.
    val dayColor = colorIndex?.let { com.loggym.ui.theme.WorkoutPalette.color(it) } ?: colors.primary
    val onDayColor = if (dayColor.luminance() > 0.4f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
    val statusText = when (status) {
        TrainingDayStatus.COMPLETE -> stringResource(R.string.calendar_day_trained)
        TrainingDayStatus.PARTIAL -> stringResource(R.string.calendar_day_partial)
        null -> null
    }
    val selectedText = stringResource(R.string.calendar_day_selected)
    val description = listOfNotNull(DayDescription.format(date), statusText, selectedText.takeIf { isSelected }).joinToString(", ")
    val background = when {
        status == TrainingDayStatus.COMPLETE -> dayColor
        isSelected -> colors.secondaryContainer
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val border = when {
        isSelected && status == TrainingDayStatus.COMPLETE -> BorderStroke(2.dp, colors.onSurface)
        status == TrainingDayStatus.PARTIAL -> BorderStroke(1.5.dp, dayColor)
        isToday -> BorderStroke(1.dp, colors.outline)
        else -> null
    }
    val textColor = when (status) {
        TrainingDayStatus.COMPLETE -> onDayColor
        TrainingDayStatus.PARTIAL -> colors.onSurface
        null -> colors.onSurface
    }
    Box(
        Modifier.fillMaxSize()
            .then(if (status != null) Modifier.clickable { onSelect(date) } else Modifier)
            .testTag("calendar-day-$date")
            .clearAndSetSemantics {
                contentDescription = description
                if (status != null) { role = Role.Button; selected = isSelected }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(DotSize).clip(CircleShape).background(background, CircleShape)
                .then(if (border != null) Modifier.border(border, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(date.dayOfMonth.toString(), color = textColor, style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || status != null) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}
