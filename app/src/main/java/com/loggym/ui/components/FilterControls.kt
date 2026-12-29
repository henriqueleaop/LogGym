package com.loggym.ui.components

import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.CustomPeriod
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.WeekStart
import com.loggym.ui.theme.LogGymSpacing
import java.time.LocalDate

/** Filtro fechado em um botão: mostra o que está escolhido e abre as opções. */
@Composable
internal fun FilterButton(tag: String, title: String, value: String?, onClick: () -> Unit) {
    FilterChip(selected = value != null, onClick = onClick,
        label = { Text(value ?: title, Modifier.widthIn(max = 200.dp), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(18.dp)) },
        modifier = Modifier.testTag(tag)
            .then(if (value == null) Modifier else Modifier.semantics { contentDescription = "$title: $value" }))
}

/** Filtro de data: o mesmo campo dos outros filtros, com o ícone de calendário. */
@Composable
internal fun DateFilterChip(tag: String, title: String, value: String?, onClick: () -> Unit, onClear: () -> Unit) =
    ClearableFilterChip(tag, title, value, stringResource(R.string.date_filter_clear), onClick, onClear, icon = Icons.Filled.DateRange)

/**
 * Filtro com "X". Sem [value], abre as opções; com ele, mostra a escolha e um "X" que só remove este filtro. São dois alvos
 * lado a lado, para o "X" nunca abrir as opções. Sem [icon], o campo vazio mostra a seta de lista.
 */
@Composable
internal fun ClearableFilterChip(tag: String, title: String, value: String?, clearLabel: String, onClick: () -> Unit, onClear: () -> Unit,
    icon: ImageVector? = null) {
    if (value == null) return if (icon == null) FilterButton(tag, title, null, onClick)
    else FilterChip(selected = false, onClick = onClick, label = { Text(title) }, modifier = Modifier.testTag(tag),
        leadingIcon = { Icon(icon, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) })
    val open = remember { MutableInteractionSource() }
    val clear = remember { MutableInteractionSource() }
    Box(contentAlignment = Alignment.CenterEnd) {
        Box(Modifier.heightIn(min = LogGymSpacing.touchTarget).clickable(open, indication = null, role = Role.Button, onClick = onClick)
            .testTag(tag).semantics { contentDescription = "$title: $value"; selected = true }, contentAlignment = Alignment.Center) {
            // Mesmo com um nome curto, sobra um alvo de 48 dp à esquerda do "X".
            Surface(Modifier.widthIn(min = 104.dp).heightIn(min = FilterChipDefaults.Height).clip(FilterChipDefaults.shape).indication(open, ripple()), FilterChipDefaults.shape,
                MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) {
                Row(Modifier.padding(start = if (icon == null) LogGymSpacing.screen else LogGymSpacing.small, end = 34.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    if (icon != null) Icon(icon, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize), tint = MaterialTheme.colorScheme.primary)
                    Text(value, Modifier.widthIn(max = 220.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Box(Modifier.size(LogGymSpacing.touchTarget).clickable(clear, indication = null, role = Role.Button, onClick = onClear).testTag("$tag-clear")
            .padding(end = LogGymSpacing.small), contentAlignment = Alignment.CenterEnd) {
            Icon(Icons.Filled.Close, clearLabel, Modifier.size(FilterChipDefaults.IconSize)
                .indication(clear, ripple(bounded = false, radius = 16.dp)), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

/** Escolha única; a primeira linha, [anyLabel], remove a escolha. Listas longas ganham busca. */
@Composable
internal fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T?, onDismiss: () -> Unit,
    anyLabel: String = stringResource(R.string.history_filter_any), onPick: (T?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val key = ExerciseNames.searchKey(query)
    val visible = if (key.isEmpty()) options else options.filter { ExerciseNames.searchKey(it.second).contains(key) }
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = title,
        modifier = Modifier.testTag("history-filter-dialog"),
        confirmButton = {},
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) },
        scrollable = false,
    ) {
        if (options.size > 15) OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.history_filter_search)) }, singleLine = true)
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            if (key.isEmpty()) item { ChoiceRow(anyLabel, selected == null) { onPick(null) } }
            items(visible) { (value, label) -> ChoiceRow(label, value == selected) { onPick(value) } }
        }
    }
}

@Composable
internal fun ChoiceRow(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = LogGymSpacing.small),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        RadioButton(selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** A primeira das [options] é a que já vem escolhida; as outras seguem em ordem alfabética. Ordem da lista em um menu: ocupa só um botão com a escolha atual ou, com [iconOnly], só um ícone. */
@Composable
internal fun <T> SortMenu(options: List<Pair<T, String>>, selected: T, tag: String, modifier: Modifier = Modifier, iconOnly: Boolean = false, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = options.first { it.first == selected }.second
    val description = stringResource(R.string.sort_by, current)
    Box(modifier) {
        if (iconOnly) IconButton({ open = true }, Modifier.testTag(tag)) {
            Icon(painterResource(R.drawable.ic_sort), description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else TextButton({ open = true }, Modifier.testTag(tag).semantics { contentDescription = description },
            contentPadding = PaddingValues(start = LogGymSpacing.small)) {
            Text(current, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(open, { open = false }) {
            (options.take(1) + options.drop(1).sortedByLabel { it.second }).forEach { (value, label) ->
                DropdownMenuItem({ Text(label) }, { open = false; onSelect(value) }, Modifier.testTag("$tag-$value").semantics { this.selected = value == selected },
                    trailingIcon = if (value != selected) null else ({ Icon(Icons.Filled.Check, contentDescription = null) }))
            }
        }
    }
}

/**
 * Período em um único botão, que sempre diz qual está valendo. O menu traz as janelas prontas e, no fim, a escolha de datas,
 * que ocupa o mesmo botão depois de aplicada. Sem [custom], só há janelas prontas.
 */
@Composable
internal fun <T : Any> PeriodMenu(options: List<Pair<T, String>>, selected: T, tag: String, onSelect: (T) -> Unit, custom: PeriodDates<T>? = null) {
    var open by remember { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    val dates = selected as? CustomPeriod
    val label = dates?.let { rangeLabel(it.from, it.to) } ?: options.first { it.first == selected }.second
    val title = stringResource(R.string.history_filter_period)
    Box {
        FilterChip(selected = false, onClick = { open = true }, label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) },
            modifier = Modifier.testTag(tag).semantics { contentDescription = "$title: $label"; role = Role.DropdownList })
        DropdownMenu(open, { open = false }) {
            @Composable fun option(text: String, key: String, isSelected: Boolean, onClick: () -> Unit) =
                DropdownMenuItem({ Text(text) }, { open = false; onClick() }, Modifier.testTag("$tag-$key").semantics { this.selected = isSelected },
                    trailingIcon = if (!isSelected) null else ({ Icon(Icons.Filled.Check, contentDescription = null) }))
            options.forEach { (value, text) -> option(text, value.toString(), value == selected) { onSelect(value) } }
            if (custom != null) {
                HorizontalDivider()
                option(stringResource(R.string.period_custom), "custom", dates != null) { choosing = true }
            }
        }
    }
    if (choosing && custom != null) DateRangeDialog(dates?.from, dates?.to, custom.today, custom.weekStart, latest = custom.today, onDismiss = { choosing = false },
        onClear = { onSelect(custom.default) }) { from, to ->
        choosing = false
        onSelect(custom.of(CustomPeriod(from, to)))
    }
}

/** O que o [PeriodMenu] precisa para oferecer datas; limpar volta a [default]. */
internal class PeriodDates<T>(val today: LocalDate, val weekStart: WeekStart, val default: T, val of: (CustomPeriod) -> T)
