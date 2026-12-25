package com.loggym.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.ExerciseNames
import com.loggym.ui.theme.LogGymSpacing

/** Filtro fechado em um botão: mostra o que está escolhido e abre as opções. */
@Composable
internal fun FilterButton(tag: String, title: String, value: String?, onClick: () -> Unit) {
    FilterChip(selected = value != null, onClick = onClick,
        label = { Text(value ?: title, Modifier.widthIn(max = 200.dp), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(18.dp)) },
        modifier = Modifier.testTag(tag)
            .then(if (value == null) Modifier else Modifier.semantics { contentDescription = "$title: $value" }))
}

/** Escolha única; "Todos" remove o filtro. Listas longas ganham busca. */
@Composable
internal fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T?, onDismiss: () -> Unit, onPick: (T?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val key = ExerciseNames.searchKey(query)
    val visible = if (key.isEmpty()) options else options.filter { ExerciseNames.searchKey(it.second).contains(key) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("history-filter-dialog"),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                if (options.size > 15) OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.history_filter_search)) }, singleLine = true)
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    if (key.isEmpty()) item { ChoiceRow(stringResource(R.string.history_filter_any), selected == null) { onPick(null) } }
                    items(visible) { (value, label) -> ChoiceRow(label, value == selected) { onPick(value) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } },
    )
}

@Composable
internal fun ChoiceRow(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        RadioButton(selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Ordem da lista em um menu: ocupa só um botão com a escolha atual. */
@Composable
internal fun <T> SortMenu(options: List<Pair<T, String>>, selected: T, tag: String, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = options.first { it.first == selected }.second
    val description = stringResource(R.string.sort_by, current)
    Box(modifier) {
        TextButton({ open = true }, Modifier.testTag(tag).semantics { contentDescription = description },
            contentPadding = PaddingValues(start = LogGymSpacing.small)) {
            Text(current, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem({ Text(label) }, { open = false; onSelect(value) }, Modifier.testTag("$tag-$value").semantics { this.selected = value == selected },
                    trailingIcon = if (value != selected) null else ({ Icon(Icons.Filled.Check, contentDescription = null) }))
            }
        }
    }
}
