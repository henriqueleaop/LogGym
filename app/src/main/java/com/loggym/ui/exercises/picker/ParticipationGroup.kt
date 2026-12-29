package com.loggym.ui.exercises.picker

import androidx.compose.ui.platform.LocalResources
import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.logic.ResolvedVariation
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.ui.components.*
import com.loggym.ui.exercises.MuscleFields
import com.loggym.ui.theme.LogGymSpacing

/**
 * Quanto de cada série conta para cada músculo, sempre à vista porque muda com a combinação. Na troca, [before] é a participação
 * da variação que sai, e só o que ficou diferente a mostra. Editar vale para uma variação nova e para uma existente.
 */
@Composable
internal fun ParticipationGroup(selection: VariationSelection, resolved: ResolvedVariation, before: MuscleParticipations?, onChange: ((EditedMuscles) -> EditedMuscles?) -> Unit) {
    val owner = resolved.existing?.id
    val title = stringResource(R.string.picker_participation)
    val stored = EditedMuscles.from(resolved.muscles).copy(exerciseId = owner)
    val editor = (selection.muscles ?: stored).toEditor()
    // Outra variação gravada abre fechada; ajustar uma nova mantém a edição aberta.
    var editing by rememberSaveable(owner) { mutableStateOf(false) }
    if (editing || editor.hasInvalidFactor) MuscleFields(editor, { transform -> onChange { EditedMuscles.from(transform(it.toEditor())).copy(exerciseId = owner) } }, onManageGroups = null, title = title,
        action = { TextButton({ editing = false }, Modifier.testTag("variation-muscles-done"), enabled = !editor.hasInvalidFactor) { Text(stringResource(R.string.exercise_muscles_done)) } }) {
        if (selection.muscles != null) FormActionRow(stringResource(if (owner == null) R.string.picker_participation_suggested else R.string.picker_participation_undo), enabled = true,
            { onChange { null }; editing = false }, Modifier.testTag("variation-muscles-reset"))
        if (owner != null) FormHelp(stringResource(R.string.picker_participation_everywhere), Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small))
    }
    else FormGroup(title, action = { TextButton({ editing = true }, Modifier.testTag("variation-muscles-edit")) { Text(stringResource(R.string.ui_editar)) } }) {
        Column(Modifier.testTag("variation-muscles").padding(vertical = LogGymSpacing.extraSmall)) { ParticipationRows(editor.toMuscles(), before) }
    }
}

/** O principal primeiro e os demais do maior para o menor; no fim, os que deixam de contar. */
@Composable
private fun ParticipationRows(muscles: MuscleParticipations, before: MuscleParticipations?) {
    val resources = LocalResources.current
    val catalog = LocalMuscleGroups.current
    val groups = (muscles.groups + before?.groups.orEmpty()).sortedByLabel { it.name(resources, catalog) }
        .sortedWith(compareBy<MuscleGroupId> { it != muscles.primary }.thenByDescending { muscles.factors[it] ?: -1 })
    if (groups.isEmpty()) FormHelp(stringResource(R.string.picker_no_participation), Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small))
    groups.forEach { group ->
        val now = muscles.factors[group]
        val old = before?.factors?.get(group)
        Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(horizontal = LogGymSpacing.screen, vertical = 2.dp).semantics(mergeDescendants = true) {}.testTag("variation-muscle-${group.key}"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Column(Modifier.weight(1f)) {
                Text(group.label(), style = MaterialTheme.typography.bodyLarge, color = if (now == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                if (group == muscles.primary) Text(stringResource(R.string.exercise_primary_group), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                if (before != null && old != now) FormHelp(old?.let { stringResource(R.string.picker_participation_before, MuscleFactors.format(it)) } ?: stringResource(R.string.picker_participation_added))
            }
            Text(now?.let { MuscleFactors.format(it) } ?: stringResource(R.string.picker_participation_removed),
                style = if (now == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                color = if (now == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        }
    }
}
