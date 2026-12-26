package com.loggym.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.theme.LogGymSpacing

/** O grupo filtrado foi excluído em outra tela: sem isto, a lista ficaria vazia por um filtro que não aparece mais. */
@Composable
internal fun ClearMissingGroup(selected: MuscleGroupId?, onClear: () -> Unit) {
    val catalog = LocalMuscleGroups.current
    LaunchedEffect(selected, catalog) { if (selected != null && catalog.loaded && !catalog.exists(selected)) onClear() }
}

@Composable
internal fun MuscleGroupFilterRow(selected: MuscleGroupId?, onSelect: (MuscleGroupId?) -> Unit, used: Set<MuscleGroupId>,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val sorted = rememberMuscleGroupOptions(used)
    val root = selected?.let(hierarchy::rootOf)
    // Só subgrupos com algum exercício: um vazio não teria o que mostrar.
    val subgroups = sorted.firstOrNull { it.group == root }?.subgroups.orEmpty().filter { it in used }
    ClearMissingGroup(selected) { onSelect(null) }
    Column {
    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
        modifier = Modifier.testTag("muscle-filter-row"),
    ) {
        item {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(stringResource(R.string.ui_todos)) })
        }
        items(sorted, key = { it.group.key }) { (group) ->
            FilterChip(
                selected = root == group,
                onClick = { onSelect(if (root == group) null else group) },
                label = { Text(group.optionLabel()) },
                modifier = Modifier.testTag("muscle-filter-${group.key}"),
            )
        }
    }
    // UX-FB-34: os subgrupos aparecem depois de escolher o grupo; tocar de novo no subgrupo volta ao grupo inteiro.
    if (subgroups.isNotEmpty()) LazyRow(contentPadding = contentPadding, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
        modifier = Modifier.testTag("muscle-subfilter-row")) {
        items(subgroups, key = { it.key }) { group ->
            FilterChip(selected = selected == group, onClick = { onSelect(if (selected == group) root else group) },
                label = { Text(group.optionLabel()) }, modifier = Modifier.testTag("muscle-filter-${group.key}"))
        }
    }
    }
}
