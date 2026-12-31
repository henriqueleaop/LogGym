package com.loggym.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.ExerciseTraining
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.components.ChoiceDialog
import com.loggym.ui.components.ChoiceRow
import com.loggym.ui.components.ClearMissingGroup
import com.loggym.ui.components.FormHelp
import com.loggym.ui.components.ClearableFilterChip
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.FilterRow
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.components.MuscleGroupFilters
import com.loggym.ui.components.SortMenu
import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import com.loggym.ui.components.EmptyArt
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.ExerciseNameText
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.label
import com.loggym.ui.components.labelRes
import com.loggym.ui.exercises.picker.BaseRow
import com.loggym.ui.exercises.picker.ResetScroll
import com.loggym.ui.exercises.picker.SearchField
import com.loggym.ui.exercises.picker.label
import com.loggym.ui.exercises.picker.labelInBase
import com.loggym.ui.theme.LogGymSpacing

/** Biblioteca: só exercícios pai (UX-FB-30). As variações ficam na tela de cada um. */
@Composable
internal fun ExerciseLibraryContent(viewModel: ExerciseLibraryViewModel, listState: LazyListState, onOpenBase: (String, Long?) -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val grouped = state.filter.byVariation
    val empty = if (grouped) state.groups.isEmpty() else state.matches.isEmpty()
    Column(modifier) {
        SearchField(state.query, viewModel::onQueryChange, R.string.library_search, "exercise-library-search", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        ClearMissingGroup(state.groupFilter) { viewModel.onGroupFilterChange(null) }
        LibraryFilters(state, viewModel::onGroupFilterChange, viewModel::onFilterChange)
        if (state.isLoading) LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen))
        if (state.failed) Box(Modifier.padding(horizontal = LogGymSpacing.screen)) { LoadError(viewModel::retry) }
        if (!state.isLoading && !state.failed && empty)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyState(stringResource(if (grouped && !state.isFiltered) R.string.library_no_variations else R.string.ui_nenhum_exercicio_encontrado), Modifier.padding(horizontal = LogGymSpacing.screen), EmptyArt.SEARCH)
                if (state.isFiltered) TextButton(viewModel::clearFilters, Modifier.testTag("library-clear")) { Text(stringResource(R.string.library_clear)) }
            }
        // Busca ou filtro novos mostram o começo do resultado; abrir a tela de novo mantém a posição.
        if (!state.isLoading) ResetScroll(listState, Triple(state.query, state.groupFilter, state.filter))
        LazyColumn(Modifier.fillMaxSize().testTag("exercise-library-list"), state = listState, contentPadding = PaddingValues(bottom = 96.dp)) {
            if (!empty) item(key = "count") {
                FlowRow(Modifier.fillMaxWidth().padding(start = LogGymSpacing.screen, end = LogGymSpacing.small).heightIn(min = 48.dp), Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    val total = state.groups.sumOf { it.variations.size }
                    val bases = if (grouped) state.groups.size else state.matches.size
                    val count = pluralStringResource(R.plurals.library_count, bases, bases)
                    Text(if (grouped) pluralStringResource(R.plurals.library_variation_count, total, total, count) else count, Modifier.testTag("library-count")
                        .semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // Com texto, a ordem é a da busca.
                    if (state.query.isBlank()) SortMenu(LibrarySort.entries.map { it to stringResource(it.labelRes()) }, state.filter.sort, "library-sort") { viewModel.onFilterChange(state.filter.copy(sort = it)) }
                }
            }
            if (!grouped) items(state.matches, key = { it.base.key }) { match -> BaseRow(match, state.library, Modifier.clickable { onOpenBase(match.base.key, null) }) }
            else state.groups.forEach { (base, variations) ->
                // O pai fica no topo enquanto as variações dele passam.
                stickyHeader(key = "group-${base.key}") { GroupHeader(base, variations) { onOpenBase(base.key, null) } }
                items(variations, key = { it.id }) { VariationRow(it, base, state.library.training[it.id]) { onOpenBase(base.key, it.id) } }
            }
        }
    }
}

/** Nome do pai e músculo; o toque abre a tela dele. */
@Composable
private fun GroupHeader(base: ExerciseBase, variations: List<Exercise>, onOpen: () -> Unit) = Surface(color = MaterialTheme.colorScheme.background) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).semantics(mergeDescendants = true) { heading() }.heightIn(min = 48.dp)
        .padding(horizontal = LogGymSpacing.screen).testTag("group-${base.key}"), Arrangement.spacedBy(LogGymSpacing.small), Alignment.CenterVertically) {
        Text(base.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        (base.mainGroup ?: variations.first().mainGroup)?.let { Text(it.label(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun VariationRow(exercise: Exercise, base: ExerciseBase, training: ExerciseTraining?, onOpen: () -> Unit) = ListItem(
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    // O pai já está no cabeçalho; um nome dado pela pessoa aparece inteiro.
    headlineContent = { ExerciseNameText(if (exercise.shortTitle == null) exercise.name else exercise.labelInBase(base), style = MaterialTheme.typography.bodyLarge) },
    supportingContent = {
        Column {
            Text(training.label(exercise))
            if (!exercise.inLibrary) Text(stringResource(R.string.library_outside), style = MaterialTheme.typography.labelSmall)
        }
    },
    modifier = Modifier.clickable(onClick = onOpen).padding(start = LogGymSpacing.small).testTag("variation-row-${exercise.id}"),
)

/** Músculo, equipamento e o que a lista mostra: três campos que só dizem mais quando estão em uso. */
@Composable
private fun LibraryFilters(state: ExerciseLibraryUiState, onGroup: (MuscleGroupId?) -> Unit, onChange: (LibraryFilter) -> Unit) {
    val filter = state.filter
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val close = { open = null }
    val equipmentTitle = stringResource(R.string.library_equipment)
    val showTitle = stringResource(R.string.library_show)
    val shown = listOfNotNull(stringResource(R.string.library_view_variations).takeIf { filter.byVariation }) + sortedUses().filter { it.first in filter.uses }.map { it.second }
    val first = shown.firstOrNull()
    FilterRow(Modifier.testTag("library-filters")) {
        MuscleGroupFilters("library", state.groupFilter, state.usedGroups, onGroup)
        ClearableFilterChip("library-equipment", equipmentTitle, filter.equipment?.let { stringResource(it.labelRes()) }, stringResource(R.string.filter_clear, equipmentTitle),
            { open = "equipment" }, { onChange(filter.copy(equipment = null)) })
        ClearableFilterChip("library-show", showTitle, if (first == null || shown.size == 1) first else stringResource(R.string.library_show_more, first, shown.size - 1),
            stringResource(R.string.filter_clear, showTitle), { open = "show" }, { onChange(filter.copy(byVariation = false, uses = emptySet())) })
    }
    when (open) {
        "equipment" -> ChoiceDialog(equipmentTitle, Equipment.families.filter { it in state.usedEquipments || it == filter.equipment }.map { it to stringResource(it.labelRes()) }.sortedByLabel { it.second },
            filter.equipment, close) { close(); onChange(filter.copy(equipment = it)) }
        "show" -> ShowDialog(filter, onChange, close)
    }
}

@Composable
private fun sortedUses(): List<Pair<LibraryUse, String>> = LibraryUse.entries.map { it to stringResource(it.labelRes()) }.sortedByLabel { it.second }

/** Como ver a lista e quais entram nela. Cada toque já vale; a janela só fecha. */
@Composable
private fun ShowDialog(filter: LibraryFilter, onChange: (LibraryFilter) -> Unit, onDismiss: () -> Unit) = LogGymDialog(onDismiss, stringResource(R.string.library_show), spacing = 0.dp,
    confirmButton = { DialogAction(stringResource(R.string.exercise_muscles_done), onDismiss, Modifier.testTag("library-show-done")) }) {
    Column(Modifier.selectableGroup()) {
        ChoiceRow(stringResource(R.string.library_view_exercises), !filter.byVariation, Modifier.testTag("library-by-exercise")) { onChange(filter.copy(byVariation = false)) }
        ChoiceRow(stringResource(R.string.library_view_variations), filter.byVariation, Modifier.testTag("library-by-variation")) { onChange(filter.copy(byVariation = true)) }
    }
    Text(stringResource(R.string.library_only), Modifier.padding(top = LogGymSpacing.medium, bottom = LogGymSpacing.extraSmall).semantics { heading() },
        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    sortedUses().forEach { (use, label) ->
        Row(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).toggleable(use in filter.uses, role = Role.Checkbox) { onChange(filter.toggled(use)) }
            .testTag("library-use-${use.name.lowercase()}"), Arrangement.spacedBy(LogGymSpacing.medium), Alignment.CenterVertically) {
            Checkbox(use in filter.uses, onCheckedChange = null)
            Column {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                use.hintRes()?.let { FormHelp(stringResource(it)) }
            }
        }
    }
}

private fun LibrarySort.labelRes() = when (this) {
    LibrarySort.NAME -> R.string.sort_alphabetical
    LibrarySort.RECENT -> R.string.library_sort_recent
    LibrarySort.MOST_TRAINED -> R.string.library_sort_most
}

private fun LibraryUse.hintRes(): Int? = when (this) {
    LibraryUse.COMPOUND -> R.string.library_use_compound_hint
    LibraryUse.ISOLATED -> R.string.library_use_isolated_hint
    else -> null
}

private fun LibraryUse.labelRes() = when (this) {
    LibraryUse.TRAINED -> R.string.library_use_trained
    LibraryUse.SAVED -> R.string.library_use_saved
    LibraryUse.MINE -> R.string.library_use_mine
    LibraryUse.COMPOUND -> R.string.library_use_compound
    LibraryUse.ISOLATED -> R.string.library_use_isolated
}
