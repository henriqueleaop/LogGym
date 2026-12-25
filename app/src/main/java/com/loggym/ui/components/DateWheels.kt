package com.loggym.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.ui.theme.LogGymSpacing
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val WheelRow = 64.dp

/** Acima disso, "2026" já não cabe em um terço da janela na tela de 320 dp. */
private const val WHEEL_MAX_FONT_SCALE = 1.5f

/** Mês visível entre as setas. Tocar no título troca o calendário pelas rodas e vice-versa; com elas abertas, as setas saem. */
@Composable
internal fun MonthHeader(month: YearMonth, wheels: Boolean, openLabel: String, canGoBack: Boolean, canGoForward: Boolean,
    onPrevious: () -> Unit, onNext: () -> Unit, onToggle: () -> Unit) {
    val label = if (wheels) stringResource(R.string.date_wheels_close) else openLabel
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (wheels) Spacer(Modifier.size(LogGymSpacing.touchTarget))
        else IconButton(onPrevious, Modifier.testTag("calendar-previous"), enabled = canGoBack) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous_month))
        }
        TextButton(onToggle, Modifier.weight(1f).testTag("calendar-title").semantics { onClick(label = label) { onToggle(); true } }) {
            Text(month.monthTitle(), Modifier.weight(1f, fill = false).semantics { heading() }, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.rotate(if (wheels) 180f else 0f), tint = MaterialTheme.colorScheme.onSurface)
        }
        if (wheels) Spacer(Modifier.size(LogGymSpacing.touchTarget))
        else IconButton(onNext, Modifier.testTag("calendar-next"), enabled = canGoForward) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next_month))
        }
    }
}

/**
 * Rodas de dia, mês e ano, para chegar a uma data distante sem passar mês a mês. A data do centro vale assim que aparece.
 * Só entram valores entre [min] e [max]; um dia que não existe no mês escolhido vira o último dele. [date] é o ponto de
 * partida: para recomeçar em outra data, use uma `key`.
 */
@Composable
internal fun DateWheels(date: LocalDate, min: LocalDate, max: LocalDate, modifier: Modifier = Modifier, withDay: Boolean = true, onChange: (LocalDate) -> Unit) {
    val latestDate by rememberUpdatedState(date)
    val latestOnChange by rememberUpdatedState(onChange)
    fun months(year: Int) = (if (year == min.year) min.monthValue else 1)..(if (year == max.year) max.monthValue else 12)
    fun days(month: YearMonth) = (if (month == YearMonth.from(min)) min.dayOfMonth else 1)..
        (if (month == YearMonth.from(max)) max.dayOfMonth else month.lengthOfMonth())
    // As opções de mês e dia só mudam com as rodas paradas: passar por fevereiro não troca 31 por 28.
    var settled by remember { mutableStateOf(YearMonth.from(date)) }
    val monthValues = months(settled.year)
    val dayValues = days(settled)
    // Cada conjunto de opções tem a própria roda, que começa na data vigente.
    val year = remember(min, max) { WheelState(min.year..max.year, latestDate.year) }
    val month = remember(monthValues) { WheelState(monthValues, latestDate.monthValue, full = 1..12) }
    val day = remember(dayValues) { WheelState(dayValues, latestDate.dayOfMonth, full = 1..settled.lengthOfMonth()) }
    fun shown(): LocalDate {
        val shownYear = year.value ?: latestDate.year
        val shownMonth = YearMonth.of(shownYear, (month.value ?: latestDate.monthValue).coerceIn(months(shownYear)))
        return shownMonth.atDay((day.value ?: latestDate.dayOfMonth).coerceIn(days(shownMonth)))
    }
    LaunchedEffect(year, month, day) { snapshotFlow { shown() }.collect { if (it != latestDate) latestOnChange(it) } }
    LaunchedEffect(year, month, day) {
        snapshotFlow { if (listOf(year, month, day).any { it.list.isScrollInProgress }) null else YearMonth.from(shown()) }.filterNotNull().collect { settled = it }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(WHEEL_MAX_FONT_SCALE))) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            if (withDay) Wheel(day, stringResource(R.string.date_wheel_day), "wheel-day", { "%02d".format(it) }, { "$it" })
            Wheel(month, stringResource(R.string.date_wheel_month), "wheel-month",
                { Month.of(it).getDisplayName(TextStyle.SHORT_STANDALONE, PtBr).removeSuffix(".").uppercase(PtBr) },
                { Month.of(it).getDisplayName(TextStyle.FULL_STANDALONE, PtBr) })
            Wheel(year, stringResource(R.string.date_wheel_year), "wheel-year", { "$it" }, { "$it" })
        }
    }
}

/** Uma roda com todas as opções ([full]) dá a volta, como DEZ para JAN; com parte delas, ou sem ciclo, para nas pontas. */
@Stable
private class WheelState(val values: IntRange, start: Int, full: IntRange? = null) {
    private val size = values.count()
    private val cycles = if (values == full) WHEEL_CYCLES else 1
    val itemCount = size * cycles
    val list = LazyListState(size * (cycles / 2) + start.coerceIn(values) - values.first)

    fun valueAt(index: Int) = values.first + index % size

    /** Valor mais perto do centro; nulo antes da primeira medida. As margens de um item fazem o deslocamento zero ser o centro. */
    val value: Int? get() = list.layoutInfo.visibleItemsInfo.minByOrNull { abs(it.offset) }?.let { valueAt(it.index) }

    suspend fun jumpTo(target: Int) = list.scrollToItem(list.firstVisibleItemIndex / size * size + target - values.first)
}

private const val WHEEL_CYCLES = 201

/** No fim da roda, o gesto não continua na tela de trás. */
private val KeepScroll = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = available
    override suspend fun onPostFling(consumed: Velocity, available: Velocity) = available
}

/** Três valores à vista, com o escolhido no centro. O leitor de tela a trata como um controle ajustável. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.Wheel(state: WheelState, label: String, tag: String, text: (Int) -> String, spoken: (Int) -> String) {
    val scope = rememberCoroutineScope()
    val values = state.values
    val current by remember(state) { derivedStateOf { state.value } }
    Box(Modifier.weight(1f).widthIn(max = 120.dp).height(WheelRow * 3).nestedScroll(KeepScroll).clearAndSetSemantics {
        testTag = tag
        contentDescription = label
        val value = current ?: return@clearAndSetSemantics
        stateDescription = spoken(value)
        progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), values.first.toFloat()..values.last.toFloat(), (values.last - values.first - 1).coerceAtLeast(0))
        setProgress { target ->
            val next = target.roundToInt().coerceIn(values)
            if (next == value) false else { scope.launch { state.jumpTo(next) }; true }
        }
    }) {
        LazyColumn(Modifier.fillMaxSize(), state.list, contentPadding = PaddingValues(vertical = WheelRow), flingBehavior = rememberSnapFlingBehavior(state.list)) {
            items(state.itemCount) { index ->
                val value = state.valueAt(index)
                val chosen = value == current
                Box(Modifier.fillMaxWidth().height(WheelRow).clickable(interactionSource = null, indication = null) {
                    scope.launch { state.list.animateScrollToItem(index) }
                }, contentAlignment = Alignment.Center) {
                    Text(text(value), style = MaterialTheme.typography.titleLarge, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
                        color = if (chosen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f))
                }
            }
        }
    }
}
