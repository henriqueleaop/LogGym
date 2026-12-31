package com.loggym.ui.exercises.picker

import androidx.compose.ui.platform.LocalResources
import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.logic.ResolvedVariation
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.RuleConfidence
import com.loggym.domain.model.SuggestedMuscles
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait
import com.loggym.ui.components.*
import com.loggym.ui.exercises.MuscleFields
import com.loggym.ui.theme.LogGymSpacing

/**
 * Quanto de cada série conta para cada músculo, sempre à vista porque muda com a combinação. Na troca, [before] é a participação
 * da variação que sai, e só o que ficou diferente a mostra. Editar vale para uma variação nova e para uma existente.
 */
@Composable
internal fun ParticipationGroup(selection: VariationSelection, resolved: ResolvedVariation, before: MuscleParticipations?, optionsOf: (TraitKind) -> List<VariationTrait> = { emptyList() },
    onTrait: (VariationTrait) -> Unit = {}, onChange: ((EditedMuscles) -> EditedMuscles?) -> Unit) {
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
        val suggestion = resolved.suggestion ?: return@FormGroup
        ParticipationSuggestion(suggestion, editor.toMuscles(), optionsOf, onTrait) { onChange { EditedMuscles.from(suggestion.muscles).copy(exerciseId = owner) } }
    }
}

/** O que o app sugere para a combinação: como voltar a ela se [current] difere, o que falta saber e por quê. Igual na escolha e no cadastro. */
@Composable
internal fun ColumnScope.ParticipationSuggestion(suggestion: SuggestedMuscles, current: MuscleParticipations?, optionsOf: (TraitKind) -> List<VariationTrait>,
    onTrait: (VariationTrait) -> Unit, onUse: () -> Unit) {
    val differs = current != suggestion.muscles
    if (differs) FormActionRow(stringResource(R.string.participation_use_suggested), enabled = true, onUse, Modifier.testTag("variation-muscles-suggested"), icon = Icons.Filled.Refresh) {
        FormHelp(stringResource(R.string.participation_adjusted))
    }
    else suggestion.asks.firstOrNull()?.let { kind -> ParticipationQuestion(kind, optionsOf(kind), onTrait) }
    ParticipationReasons(suggestion, differs)
}

/** A característica que decide a participação, enquanto ninguém a informou. "Não sei" mantém a conta e não pergunta de novo aqui. */
@Composable
private fun ParticipationQuestion(kind: TraitKind, options: List<VariationTrait>, onTrait: (VariationTrait) -> Unit) {
    var dismissed by rememberSaveable(kind) { mutableStateOf(false) }
    if (dismissed || options.isEmpty()) return
    val question = kind.questionRes() ?: return
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Column(Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).testTag("participation-question")) {
        Text(stringResource(question), style = MaterialTheme.typography.bodyLarge)
        FormHelp(stringResource(R.string.participation_question_hint))
        FlowRow(Modifier.padding(top = LogGymSpacing.small), Arrangement.spacedBy(LogGymSpacing.small), Arrangement.spacedBy(LogGymSpacing.small)) {
            options.ordered(kind).forEach { option ->
                Surface({ onTrait(option) }, Modifier.testTag("participation-answer-${option.code}").semantics { role = Role.Button }, shape = MaterialTheme.shapes.small, color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.heightIn(min = LogGymSpacing.touchTarget).padding(horizontal = LogGymSpacing.medium, vertical = LogGymSpacing.extraSmall),
                        Arrangement.spacedBy(LogGymSpacing.small), Alignment.CenterVertically) {
                        if (kind.hasSketch) TraitSketch(kind, option)
                        Text(stringResource(option.labelRes()), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            TextButton({ dismissed = true }, Modifier.testTag("participation-unknown")) { Text(stringResource(R.string.participation_unknown)) }
        }
    }
}

/** Por que cada músculo conta quanto conta, e quanto se sabe a respeito. */
@Composable
private fun ParticipationReasons(suggestion: SuggestedMuscles, differs: Boolean) {
    var open by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (open) R.string.family_expanded else R.string.family_collapsed)
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    // UX-FB-78: a mesma linha abre e recolhe.
    FormActionRow(stringResource(if (differs) R.string.participation_why_suggested else R.string.participation_why), enabled = true, { open = !open },
        Modifier.testTag("participation-why").semantics { stateDescription = state }, icon = if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown)
    if (open) Column(Modifier.fillMaxWidth().padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, bottom = LogGymSpacing.medium).testTag("participation-reasons"),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        suggestion.reasons.forEach { reason ->
            Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                Box(Modifier.padding(top = 7.dp).size(6.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                Text(reason, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Evidence(suggestion.confidence)
    }
}

/** O quanto se sabe: três traços, um por nível, com o nome dele ao lado e o que ele quer dizer embaixo. */
@Composable
private fun Evidence(confidence: RuleConfidence) = Surface(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("participation-evidence"),
    shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainer) {
    val (title, text) = when (confidence) {
        RuleConfidence.HIGH -> R.string.participation_evidence_high to R.string.participation_confidence_high
        RuleConfidence.MEDIUM -> R.string.participation_evidence_medium to R.string.participation_confidence_medium
        RuleConfidence.LOW -> R.string.participation_evidence_low to R.string.participation_confidence_low
    }
    Column(Modifier.padding(LogGymSpacing.medium), Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                RuleConfidence.entries.forEach { level ->
                    Box(Modifier.size(14.dp, 6.dp).background(if (level <= confidence) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape))
                }
            }
            Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
        }
        FormHelp(stringResource(text))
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
