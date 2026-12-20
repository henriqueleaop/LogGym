package com.loggym.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleGroup
import com.loggym.ui.theme.LogGymSpacing

/** UX-FB-13: exercícios sob o grupo principal, na ordem de [groups]; os sem grupo ficam por último. */
internal fun exerciseSections(exercises: List<Exercise>, groups: List<MuscleGroup>): List<Pair<MuscleGroup?, List<Exercise>>> {
    val byGroup = exercises.groupBy { it.mainGroup }
    return (groups + null).mapNotNull { group -> byGroup[group]?.let { group to it } }
}

/** Lista de exercícios com cabeçalhos fixos por grupo, ou simples quando [sections] é nulo (busca ou filtro ativos). */
@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.exerciseItems(exercises: List<Exercise>, sections: List<Pair<MuscleGroup?, List<Exercise>>>?,
    headerColor: Color, row: @Composable LazyItemScope.(Exercise) -> Unit) {
    if (sections == null) {
        items(exercises, key = { it.id }) { row(it) }
        return
    }
    sections.forEach { (group, items) ->
        stickyHeader(key = "group-${group?.key}") {
            Surface(color = headerColor, modifier = Modifier.fillMaxWidth().testTag("group-header-${group?.key}")) {
                Text(
                    stringResource(R.string.exercise_group_header, group?.label() ?: stringResource(R.string.muscle_group_none), items.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).semantics { heading() },
                )
            }
        }
        items(items, key = { it.id }) { row(it) }
    }
}

@Composable
internal fun MuscleGroupFilterRow(selected: MuscleGroup?, onSelect: (MuscleGroup?) -> Unit,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
    val sorted = rememberSortedMuscleGroups()
    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
        modifier = Modifier.testTag("muscle-filter-row"),
    ) {
        item {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(stringResource(R.string.ui_todos)) })
        }
        items(sorted, key = { it.key }) { group ->
            FilterChip(
                selected = selected == group,
                onClick = { onSelect(if (selected == group) null else group) },
                label = { Text(group.label()) },
            )
        }
    }
}
