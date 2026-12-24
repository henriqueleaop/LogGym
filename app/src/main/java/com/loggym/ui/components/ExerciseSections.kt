package com.loggym.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.theme.LogGymSpacing
import java.text.Collator
import java.util.Locale

/** Exercício pai: organiza a navegação e nunca é executável; planos e sessões usam só as [variants]. */
internal data class ExerciseFamily(val key: String, val name: String, val variants: List<Exercise>)

/** Biblioteca por exercício pai, em ordem alfabética; personalizados ficam à parte, sem família deduzida pelo nome. */
internal data class ExerciseCatalogTree(val custom: List<Exercise>, val families: List<ExerciseFamily>) {
    /** Posição do cabeçalho na lista quando só esta família pode estar aberta. */
    fun headerIndex(key: String): Int = families.indexOfFirst { it.key == key }
        .let { if (it < 0) it else it + if (custom.isEmpty()) 0 else custom.size + 2 }
}

internal fun exerciseTree(exercises: List<Exercise>, searching: Boolean = false): ExerciseCatalogTree {
    val families = exercises.filter { it.catalog != null }.groupBy { it.catalog!!.parentKey }
        .map { (key, variants) -> ExerciseFamily(key, variants.first().catalog!!.parentName, variants) }
    val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR"))
    return ExerciseCatalogTree(exercises.filter { it.catalog == null },
        if (searching) families else families.sortedWith { a, b -> collator.compare(a.name, b.name) })
}

/**
 * Lista por exercício pai. Com [expanded] uma família por vez fica aberta; com [searching] todas mostram as variações
 * encontradas, dentro do respectivo pai.
 */
internal fun LazyListScope.exerciseTreeItems(tree: ExerciseCatalogTree, expanded: String?, searching: Boolean,
    onToggle: (String) -> Unit, row: @Composable LazyItemScope.(Exercise) -> Unit) {
    if (tree.custom.isNotEmpty()) {
        item(key = "custom-header") { SectionHeader(R.string.exercise_custom_header) }
        items(tree.custom, key = { it.id }) { row(it) }
        if (tree.families.isNotEmpty()) item(key = "catalog-header") { SectionHeader(R.string.exercise_catalog_header) }
    }
    tree.families.forEach { family ->
        val open = searching || expanded == family.key
        item(key = "family-${family.key}") { FamilyRow(family, open, if (searching) null else ({ onToggle(family.key) })) }
        if (open) items(family.variants, key = { it.id }) { exercise ->
            val scope = this
            Box(Modifier.padding(start = LogGymSpacing.medium)) { scope.row(exercise) }
        }
    }
}

@Composable
private fun SectionHeader(@StringRes title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).semantics { heading() },
    )
}

@Composable
private fun FamilyRow(family: ExerciseFamily, open: Boolean, onClick: (() -> Unit)?) {
    val state = stringResource(if (open) R.string.family_expanded else R.string.family_collapsed)
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(family.name, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(pluralStringResource(R.plurals.family_variations, family.variants.size, family.variants.size)) },
        trailingContent = if (onClick == null) null else ({
            Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null)
        }),
        modifier = Modifier.testTag("family-${family.key}")
            .then(if (onClick == null) Modifier.semantics { heading() }
                else Modifier.clickable(onClick = onClick).semantics { heading(); stateDescription = state }),
    )
}

/** Ao abrir ou recolher uma família, mantém o cabeçalho dela à vista: a anterior se fecha e muda a altura da lista. */
@Composable
internal fun KeepFamilyInView(listState: LazyListState, tree: ExerciseCatalogTree, expanded: String?) {
    var previous by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        val target = expanded ?: previous
        if (previous == expanded || target == null) return@LaunchedEffect
        previous = expanded
        val index = tree.headerIndex(target)
        if (index < 0) return@LaunchedEffect
        withFrameNanos { }
        val info = listState.layoutInfo
        val header = info.visibleItemsInfo.firstOrNull { it.key == "family-$target" }
        // Aberta na metade de baixo, as variações ficariam fora da tela: o cabeçalho sobe.
        val limit = if (expanded != null) info.viewportEndOffset / 2 else info.viewportEndOffset
        if (header == null || header.offset < 0 || header.offset + header.size > limit) listState.scrollToItem(index)
    }
}

/** O grupo filtrado foi excluído em outra tela: sem isto, a lista ficaria vazia por um filtro que não aparece mais. */
@Composable
internal fun ClearMissingGroup(selected: MuscleGroupId?, onClear: () -> Unit) {
    val catalog = LocalMuscleGroups.current
    LaunchedEffect(selected, catalog) { if (selected != null && catalog.loaded && !catalog.exists(selected)) onClear() }
}

@Composable
internal fun MuscleGroupFilterRow(selected: MuscleGroupId?, onSelect: (MuscleGroupId?) -> Unit, exercises: List<Exercise>,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val used = remember(exercises) { exercises.flatMapTo(HashSet()) { listOfNotNull(it.browseGroup, it.mainGroup) } }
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
