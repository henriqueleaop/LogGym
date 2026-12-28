package com.loggym.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.theme.LogGymSpacing

/** O grupo filtrado foi excluído em outra tela: sem isto, a lista ficaria vazia por um filtro que não aparece mais. */
@Composable
internal fun ClearMissingGroup(selected: MuscleGroupId?, onClear: () -> Unit) {
    val catalog = LocalMuscleGroups.current
    LaunchedEffect(selected, catalog) { if (selected != null && catalog.loaded && !catalog.exists(selected)) onClear() }
}

/** Filtros em uma linha só, que rola de lado quando não cabe. */
@Composable
internal fun FilterRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = LogGymSpacing.screen), Arrangement.spacedBy(LogGymSpacing.small), Alignment.CenterVertically, content)

/** Grupo muscular e, só depois de escolhido um grupo que os tenha, o subgrupo. Cada um tem o próprio "X". */
@Composable
internal fun MuscleGroupFilters(tag: String, selected: MuscleGroupId?, used: Set<MuscleGroupId>, onSelect: (MuscleGroupId?) -> Unit) {
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val options = rememberMuscleGroupOptions(used)
    val root = selected?.let(hierarchy::rootOf)
    // Só subgrupos com algum exercício: um vazio não teria o que mostrar.
    val subgroups = options.firstOrNull { it.group == root }?.subgroups.orEmpty().filter { it in used || it == selected }
    val groupTitle = stringResource(R.string.filter_muscle)
    val subgroupTitle = stringResource(R.string.exercises_filter_subgroup)
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val close = { open = null }
    ClearableFilterChip("$tag-group", groupTitle, root?.label(), stringResource(R.string.filter_clear, groupTitle), { open = "group" }, { onSelect(null) })
    if (root != null && subgroups.isNotEmpty()) ClearableFilterChip("$tag-subgroup", subgroupTitle, selected.takeIf { it != root }?.label(),
        stringResource(R.string.filter_clear, subgroupTitle), { open = "subgroup" }, { onSelect(root) })
    when (open) {
        "group" -> ChoiceDialog(groupTitle, options.map { it.group }.filter { it in used || it == root }.map { it to it.optionLabel() }, root, close) { close(); onSelect(it) }
        "subgroup" -> ChoiceDialog(subgroupTitle, subgroups.map { it to it.optionLabel() }, selected.takeIf { it != root }, close) { close(); onSelect(it ?: root) }
    }
}
