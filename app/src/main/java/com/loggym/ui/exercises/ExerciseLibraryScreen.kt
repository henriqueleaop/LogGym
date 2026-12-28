package com.loggym.ui.exercises

import com.loggym.ui.components.EmptyArt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.MuscleGroupFilterRow
import com.loggym.ui.exercises.picker.BaseRow
import com.loggym.ui.exercises.picker.ResetScroll
import com.loggym.ui.theme.LogGymSpacing

/** Biblioteca: só exercícios pai (UX-FB-30). As variações ficam na tela de cada um. */
@Composable
internal fun ExerciseLibraryContent(viewModel: ExerciseLibraryViewModel, listState: LazyListState, onOpenBase: (String) -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(modifier) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text(stringResource(R.string.ui_buscar_exercicio)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        MuscleGroupFilterRow(state.groupFilter, viewModel::onGroupFilterChange, state.usedGroups)
        HorizontalDivider()
        if (state.isLoading) LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen))
        if (state.failed) Box(Modifier.padding(horizontal = LogGymSpacing.screen)) { LoadError(viewModel::retry) }
        if (!state.isLoading && !state.failed && state.matches.isEmpty())
            EmptyState(stringResource(R.string.ui_nenhum_exercicio_encontrado), Modifier.padding(horizontal = LogGymSpacing.screen), EmptyArt.SEARCH)
        // Busca ou filtro novos mostram o começo do resultado; abrir a tela de novo mantém a posição.
        if (!state.isLoading) ResetScroll(listState, state.query to state.groupFilter)
        LazyColumn(Modifier.fillMaxSize().testTag("exercise-library-list"), state = listState, contentPadding = PaddingValues(bottom = 96.dp)) {
            items(state.matches, key = { it.base.key }) { match -> BaseRow(match, state.library, Modifier.clickable { onOpenBase(match.base.key) }) }
        }
    }
}
