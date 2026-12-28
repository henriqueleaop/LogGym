package com.loggym.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.Equipment
import com.loggym.ui.components.EmptyArt
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.MuscleGroupFilterRow
import com.loggym.ui.components.labelRes
import com.loggym.ui.exercises.picker.BaseRow
import com.loggym.ui.exercises.picker.ResetScroll
import com.loggym.ui.exercises.picker.SearchField
import com.loggym.ui.theme.LogGymSpacing

/** Biblioteca: só exercícios pai (UX-FB-30). As variações ficam na tela de cada um. */
@Composable
internal fun ExerciseLibraryContent(viewModel: ExerciseLibraryViewModel, listState: LazyListState, onOpenBase: (String) -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(modifier) {
        SearchField(state.query, viewModel::onQueryChange, R.string.library_search, "exercise-library-search", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        MuscleGroupFilterRow(state.groupFilter, viewModel::onGroupFilterChange, state.usedGroups, PaddingValues(horizontal = 16.dp))
        LibraryFilterRow(state, viewModel::onFilterChange)
        HorizontalDivider()
        if (state.isLoading) LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen))
        if (state.failed) Box(Modifier.padding(horizontal = LogGymSpacing.screen)) { LoadError(viewModel::retry) }
        if (!state.isLoading && !state.failed && state.matches.isEmpty())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyState(stringResource(R.string.ui_nenhum_exercicio_encontrado), Modifier.padding(horizontal = LogGymSpacing.screen), EmptyArt.SEARCH)
                if (state.isFiltered) TextButton(viewModel::clearFilters, Modifier.testTag("library-clear")) { Text(stringResource(R.string.library_clear)) }
            }
        // Busca ou filtro novos mostram o começo do resultado; abrir a tela de novo mantém a posição.
        if (!state.isLoading) ResetScroll(listState, Triple(state.query, state.groupFilter, state.filter))
        LazyColumn(Modifier.fillMaxSize().testTag("exercise-library-list"), state = listState, contentPadding = PaddingValues(bottom = 96.dp)) {
            if (state.matches.isNotEmpty()) item(key = "count") {
                Row(Modifier.fillMaxWidth().padding(start = LogGymSpacing.screen, end = LogGymSpacing.small).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(pluralStringResource(R.plurals.library_count, state.matches.size, state.matches.size), Modifier.weight(1f).testTag("library-count")
                        .semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (state.isFiltered) TextButton(viewModel::clearFilters, Modifier.testTag("library-clear")) { Text(stringResource(R.string.library_clear)) }
                }
            }
            items(state.matches, key = { it.base.key }) { match -> BaseRow(match, state.library, Modifier.clickable { onOpenBase(match.base.key) }) }
        }
    }
}

/** Ordem e recortes numa linha só, que rola de lado; o que está em uso fica marcado. */
@Composable
private fun LibraryFilterRow(state: ExerciseLibraryUiState, onChange: (LibraryFilter) -> Unit) {
    val filter = state.filter
    LazyRow(Modifier.testTag("library-filters"), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        // Com texto, a ordem é a da busca.
        if (state.query.isBlank()) item(key = "sort") {
            val name = stringResource(filter.sort.labelRes())
            MenuChip(name, selected = filter.sort != LibrarySort.NAME, stringResource(R.string.sort_by, name), "library-sort", LibrarySort.entries, filter.sort,
                { it.name.lowercase() }, { stringResource(it.labelRes()) }) { onChange(filter.copy(sort = it)) }
        }
        item(key = "equipment") {
            val title = stringResource(R.string.library_equipment)
            val name = filter.equipment?.let { stringResource(it.labelRes()) }
            MenuChip(name ?: title, selected = name != null, listOfNotNull(title, name).joinToString(": "), "library-equipment",
                listOf<Equipment?>(null) + Equipment.families.filter { it in state.usedEquipments || it == filter.equipment }, filter.equipment,
                { it?.key ?: "all" }, { stringResource(it?.labelRes() ?: R.string.library_all_equipment) }) { onChange(filter.copy(equipment = it)) }
        }
        items(LibraryUse.entries, key = { it.name }) { use ->
            FilterChip(use in filter.uses, { onChange(filter.toggled(use)) }, label = { Text(stringResource(use.labelRes())) }, modifier = Modifier.testTag("library-use-${use.name.lowercase()}"))
        }
    }
}

/** Opção de um menu, com o valor atual à vista na própria caixinha. */
@Composable
private fun <T> MenuChip(label: String, selected: Boolean, description: String, tag: String, options: List<T>, current: T, key: (T) -> String,
    text: @Composable (T) -> String, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(selected, { open = true }, label = { Text(label, Modifier.semantics { contentDescription = description }) },
            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }, modifier = Modifier.testTag(tag))
        DropdownMenu(open, { open = false }) {
            options.forEach { option ->
                DropdownMenuItem({ Text(text(option)) }, { open = false; onSelect(option) }, Modifier.testTag("$tag-${key(option)}").semantics { this.selected = option == current },
                    trailingIcon = if (option == current) ({ Icon(Icons.Filled.Check, contentDescription = null) }) else null)
            }
        }
    }
}

private fun LibrarySort.labelRes() = when (this) {
    LibrarySort.NAME -> R.string.library_sort_name
    LibrarySort.RECENT -> R.string.library_sort_recent
    LibrarySort.MOST_TRAINED -> R.string.library_sort_most
}

private fun LibraryUse.labelRes() = when (this) {
    LibraryUse.TRAINED -> R.string.library_use_trained
    LibraryUse.SAVED -> R.string.library_use_saved
    LibraryUse.MINE -> R.string.library_use_mine
}
