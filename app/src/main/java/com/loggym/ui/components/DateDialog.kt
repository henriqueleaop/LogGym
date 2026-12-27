package com.loggym.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.loggym.R
import com.loggym.domain.model.WeekStart
import com.loggym.ui.theme.LogGymSpacing
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val ShortFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")
private val FieldFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", PtBr)
private val LineFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", PtBr)
private val DayDescription: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", PtBr)

/** Os mesmos limites do calendário do Material, que o app usava. */
private val EarliestDate: LocalDate = LocalDate.of(1900, 1, 1)
private val LatestDate: LocalDate = LocalDate.of(2100, 12, 31)

private val DayHeight = 48.dp
private val DayCircle = 40.dp

/** Mais estreito que o padrão, para as três ações caberem em uma linha com letra grande. */
private val ActionPadding = PaddingValues(horizontal = LogGymSpacing.small)

/** "01/11/26 a 30/11/26" ou, em um dia só, "01/11/26". */
@Composable
internal fun rangeLabel(from: LocalDate, to: LocalDate): String =
    if (from == to) ShortFormat.format(from) else stringResource(R.string.history_filter_range, ShortFormat.format(from), ShortFormat.format(to))

/**
 * Escolha de um período. [from] e [to] são o que está aplicado; dias depois de [latest] não podem ser escolhidos. "Limpar"
 * esvazia a escolha e, se havia um período aplicado, chama [onClear] na hora, sem depender de outra confirmação.
 */
@Composable
internal fun DateRangeDialog(from: LocalDate?, to: LocalDate?, today: LocalDate, weekStart: WeekStart, latest: LocalDate? = null, onDismiss: () -> Unit,
    onClear: () -> Unit, onApply: (LocalDate, LocalDate) -> Unit) =
    DateDialog(DateSelection(from, to), today, weekStart, latest, onDismiss, onClear) { onApply(it.start, it.endInclusive) }

/** Escolha de um dia. Sem [onClear], a data é obrigatória e "Limpar" não aparece. */
@Composable
internal fun SingleDateDialog(date: LocalDate?, today: LocalDate, weekStart: WeekStart, latest: LocalDate? = null, onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null, onApply: (LocalDate) -> Unit) =
    DateDialog(DateSelection(date, isRange = false), today, weekStart, latest, onDismiss, onClear) { onApply(it.start) }

/** Seletor de datas do app: calendário por mês e, ao tocar no título, rodas de dia, mês e ano. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DateDialog(applied: DateSelection, today: LocalDate, weekStart: WeekStart, latest: LocalDate?, onDismiss: () -> Unit, onClear: (() -> Unit)?,
    onApply: (ClosedRange<LocalDate>) -> Unit) {
    val max = latest ?: LatestDate
    var selection by rememberSaveable(stateSaver = DateSelection.Saver) { mutableStateOf(applied) }
    var wheels by rememberSaveable { mutableStateOf(false) }
    var removed by rememberSaveable { mutableStateOf(false) }
    val firstMonth = YearMonth.from(EarliestDate)
    fun page(date: LocalDate) = ChronoUnit.MONTHS.between(firstMonth, YearMonth.from(date.coerceIn(EarliestDate, max))).toInt()
    val pager = rememberPagerState(page(applied.start ?: today)) { page(max) + 1 }
    val scope = rememberCoroutineScope()
    val visibleMonth = firstMonth.plusMonths(pager.currentPage.toLong())

    /** As rodas sempre mostram uma data; sem nenhuma, partem do início escolhido ou do mês à vista. */
    fun withDate(target: DateSelection): DateSelection = if (target.active != null) target else target.set(
        (target.start ?: if (visibleMonth == YearMonth.from(today)) today else visibleMonth.atDay(1)).coerceIn(EarliestDate, max))
    fun toggle() {
        if (wheels) selection.active?.let { pager.requestScrollToPage(page(it)) } else selection = withDate(selection)
        wheels = !wheels
    }
    fun activate(field: DateField) {
        val target = selection.select(field)
        selection = if (wheels) withDate(target) else target
        if (!wheels) selection.active?.let { pager.requestScrollToPage(page(it)) }
    }

    val dates: @Composable () -> Unit = {
        DateFields(selection, ::activate)
        if (selection.isInverted) Text(stringResource(R.string.date_inverted), Modifier.fillMaxWidth().padding(top = LogGymSpacing.small)
            .testTag("date-error").semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
    }
    val header: @Composable () -> Unit = {
        MonthHeader(if (wheels) YearMonth.from(selection.active ?: today) else visibleMonth, wheels, stringResource(R.string.date_wheels_open),
            canGoBack = pager.currentPage > 0, canGoForward = pager.currentPage < pager.pageCount - 1,
            onPrevious = { scope.launch { pager.animateScrollToPage(pager.targetPage - 1) } },
            onNext = { scope.launch { pager.animateScrollToPage(pager.targetPage + 1) } }, onToggle = ::toggle)
    }
    /** [steady]: as rodas ocupam a altura do calendário, e a janela não muda de tamanho ao alternar. */
    val body: @Composable (Boolean) -> Unit = { steady ->
        val weekdays = with(LocalDensity.current) { MaterialTheme.typography.labelSmall.lineHeight.toDp() } + LogGymSpacing.small
        if (wheels) Box(Modifier.fillMaxWidth().then(if (steady) Modifier.height(weekdays + DayHeight * 6) else Modifier), contentAlignment = Alignment.Center) {
            key(selection.target) {
                DateWheels(selection.active ?: today, EarliestDate, max) { selection = selection.set(it) }
            }
        } else {
            Weekdays(weekStart, weekdays)
            HorizontalPager(pager, Modifier.fillMaxWidth().height(DayHeight * 6).testTag("date-pages")) { page ->
                MonthDays(firstMonth.plusMonths(page.toLong()), selection, today, max, weekStart) { day ->
                    selection = selection.tap(day)
                    scope.launch { pager.animateScrollToPage(page(day)) }
                }
            }
        }
    }
    val actions: @Composable () -> Unit = {
        FlowRow(Modifier.fillMaxWidth().padding(top = LogGymSpacing.extraSmall), horizontalArrangement = Arrangement.SpaceBetween) {
            if (onClear != null) TextButton({
                if (!applied.isEmpty) { onClear(); removed = true }
                selection = selection.cleared()
                wheels = false
            }, Modifier.testTag("date-clear"), enabled = !selection.isEmpty, contentPadding = ActionPadding,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                Text(stringResource(R.string.clear_action))
            } else Spacer(Modifier)
            Row {
                // Depois de limpar não há o que cancelar: o filtro já saiu.
                TextButton(onDismiss, Modifier.testTag("date-cancel"), contentPadding = ActionPadding) {
                    Text(stringResource(if (removed && selection.isEmpty) R.string.ui_fechar else R.string.ui_cancelar))
                }
                val result = selection.result
                TextButton({ result?.let(onApply) }, Modifier.testTag("date-apply"), enabled = result != null, contentPadding = ActionPadding) {
                    Text(stringResource(R.string.history_filter_apply))
                }
            }
        }
    }

    val window = LocalWindowInfo.current.containerDpSize
    val sideBySide = window.height < 480.dp && window.width >= 560.dp
    BasicAlertDialog(onDismissRequest = onDismiss, modifier = Modifier.padding(LogGymSpacing.small), properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = if (sideBySide) 680.dp else 400.dp).testTag("date-dialog"), shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor, tonalElevation = AlertDialogDefaults.TonalElevation) {
            // Com o celular deitado não há altura para tudo: as datas e as ações ficam ao lado do calendário.
            if (sideBySide) Row(Modifier.padding(LogGymSpacing.small), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                Column(Modifier.weight(0.42f).verticalScroll(rememberScrollState())) { dates(); actions() }
                Column(Modifier.weight(0.58f)) { header(); Column(Modifier.verticalScroll(rememberScrollState())) { body(false) } }
            } else Column(Modifier.padding(LogGymSpacing.small)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    dates()
                    HorizontalDivider(Modifier.padding(top = LogGymSpacing.small), color = MaterialTheme.colorScheme.outlineVariant)
                    header(); body(true)
                }
                actions()
            }
        }
    }
}

/** Datas escolhidas. Em um período, o campo destacado é o que recebe a próxima data; tocar no outro passa a vez para ele. */
@Composable
private fun DateFields(selection: DateSelection, onActivate: (DateField) -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth().testTag("date-fields")) {
    if (!selection.isRange) return@BoxWithConstraints DateValue(null, selection.start, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
    // Com letra grande em tela estreita, uma linha para cada campo: lado a lado, as palavras quebrariam no meio.
    val stacked = maxWidth / LocalDensity.current.fontScale < 270.dp
    val start: @Composable (Modifier) -> Unit = {
        DateValue(stringResource(R.string.history_range_start), selection.start,
            it.field("date-start", selection.target == DateField.START, true) { onActivate(DateField.START) }, stacked)
    }
    val end: @Composable (Modifier) -> Unit = {
        DateValue(stringResource(R.string.history_range_end), selection.end,
            it.field("date-end", selection.target == DateField.END, selection.start != null) { onActivate(DateField.END) }, stacked)
    }
    if (stacked) Column { start(Modifier.fillMaxWidth()); end(Modifier.fillMaxWidth()) }
    else Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        start(Modifier.weight(1f).fillMaxHeight())
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, Modifier.padding(horizontal = LogGymSpacing.extraSmall).size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        end(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun Modifier.field(tag: String, active: Boolean, enabled: Boolean, onClick: () -> Unit): Modifier = clip(MaterialTheme.shapes.medium)
    .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
    .selectable(active, enabled = enabled, role = Role.Tab, onClick = onClick).testTag(tag)

@Composable
private fun DateValue(label: String?, date: LocalDate?, modifier: Modifier, inLine: Boolean = false) {
    val none = stringResource(R.string.history_range_none)
    val spoken = listOfNotNull(label, date?.let(DayDescription::format) ?: none).joinToString(": ")
    val padded = modifier.semantics { contentDescription = spoken }.heightIn(min = LogGymSpacing.touchTarget)
    val labelText: @Composable () -> Unit = {
        if (label != null) Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (inLine) Row(padded.padding(horizontal = LogGymSpacing.medium), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        labelText()
        Text(date?.let(LineFormat::format) ?: none, style = MaterialTheme.typography.titleMedium)
    } else Column(padded.padding(horizontal = LogGymSpacing.extraSmall, vertical = LogGymSpacing.small),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        labelText()
        Text(date?.let(FieldFormat::format) ?: none, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (date != null) Text(date.year.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Abreviações de três letras; com letra grande, só a inicial, como no calendário do Histórico. */
@Composable
private fun Weekdays(weekStart: WeekStart, height: Dp) {
    val style = if (LocalDensity.current.fontScale > 1.3f) TextStyle.NARROW_STANDALONE else TextStyle.SHORT_STANDALONE
    Row(Modifier.fillMaxWidth().height(height).testTag("date-weekdays").clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
        weekStart.days.forEach { day ->
            Text(day.getDisplayName(style, PtBr).removeSuffix(".").uppercase(PtBr), Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1,
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Seis semanas, para a janela não mudar de altura entre os meses. Os dias vizinhos aparecem apagados e também podem ser tocados. */
@Composable
private fun MonthDays(month: YearMonth, selection: DateSelection, today: LocalDate, max: LocalDate, weekStart: WeekStart, onTap: (LocalDate) -> Unit) {
    val first = weekStart.weekOf(month.atDay(1))
    Column {
        repeat(6) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val day = first.plusDays(week * 7L + weekday)
                    PickerDay(day, YearMonth.from(day) == month, day == today, day in EarliestDate..max, selection, onTap)
                }
            }
        }
    }
}

@Composable
private fun RowScope.PickerDay(day: LocalDate, inMonth: Boolean, isToday: Boolean, enabled: Boolean, selection: DateSelection, onTap: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isStart = day == selection.start
    val isEnd = day == selection.end
    val from = selection.start
    val to = selection.end
    val inBand = from != null && to != null && from.isBefore(to) && day in from..to
    val chosen = isStart || isEnd || inBand
    val fill = if (inMonth) colors.primary else colors.primary.copy(alpha = 0.4f).compositeOver(AlertDialogDefaults.containerColor)
    val ink = when {
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        chosen && inMonth -> colors.onPrimary
        inMonth -> colors.onSurface
        chosen -> colors.onSurface
        else -> colors.onSurfaceVariant.copy(alpha = 0.7f)
    }
    val description = listOfNotNull(DayDescription.format(day), stringResource(R.string.days_ago_today).takeIf { isToday },
        when {
            !selection.isRange -> null
            isStart && isEnd -> stringResource(R.string.date_day_only)
            isStart -> stringResource(R.string.date_day_start)
            isEnd -> stringResource(R.string.date_day_end)
            inBand -> stringResource(R.string.date_day_inside)
            else -> null
        }).joinToString(", ")
    Box(Modifier.weight(1f).height(DayHeight).drawBehind {
        if (!chosen) return@drawBehind
        // Faixa contínua: arredondada só no início e no fim, reta nas quebras de semana.
        val radius = DayCircle.toPx() / 2
        if (isStart || isEnd) drawCircle(fill, radius, center)
        if (inBand) {
            val left = if (isStart) center.x else 0f
            val right = if (isEnd) center.x else size.width
            drawRect(fill, Offset(left, center.y - radius), Size(right - left, 2 * radius))
        }
    }.then(if (enabled) Modifier.clickable { onTap(day) } else Modifier).testTag(if (inMonth) "date-day-$day" else "date-outside-$day").clearAndSetSemantics {
        contentDescription = description
        role = Role.Button
        selected = chosen
        if (!enabled) disabled()
    }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(DayCircle).then(if (isToday) Modifier.border(1.dp, if (chosen && inMonth) colors.onPrimary else colors.outline, CircleShape) else Modifier),
            contentAlignment = Alignment.Center) {
            Text(day.dayOfMonth.toString(), color = ink, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                fontWeight = if (chosen || isToday) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}
