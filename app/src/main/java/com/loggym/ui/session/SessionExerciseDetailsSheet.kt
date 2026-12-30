package com.loggym.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.SessionExercise
import com.loggym.ui.components.FormActionRow
import com.loggym.ui.components.LogGymSheet
import com.loggym.ui.components.LogGymSheetHeader
import com.loggym.ui.components.StandingNote
import com.loggym.ui.components.label
import com.loggym.ui.components.labelRes
import com.loggym.ui.components.ordered
import com.loggym.ui.components.source
import com.loggym.ui.exercises.picker.detailRes
import com.loggym.ui.exercises.picker.labelRes
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatRest

/** UX-FB-52: tudo o que o cabeçalho do treino resume, só para leitura. O que não foi informado não aparece. */
@Composable
internal fun SessionExerciseDetailsSheet(exercise: SessionExercise, standingNote: String?, onEditTarget: () -> Unit, onHistory: () -> Unit, onDismiss: () -> Unit) =
    LogGymSheet(onDismiss, Modifier.testTag("session-exercise-details")) {
        LogGymSheetHeader(exercise.source()?.title ?: exercise.name, stringResource(R.string.ui_fechar), onDismiss)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = LogGymSpacing.small, bottom = LogGymSpacing.small)) {
            Column(Modifier.padding(horizontal = LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.screen)) {
                Characteristics(exercise)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.picker_target), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                        val label = stringResource(R.string.session_target_edit)
                        TextButton(onEditTarget, Modifier.heightIn(min = LogGymSpacing.touchTarget).testTag("session-details-edit-target").semantics { contentDescription = label }) {
                            Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
                            Text(stringResource(R.string.ui_editar), Modifier.padding(start = LogGymSpacing.small))
                        }
                    }
                    Goal(exercise)
                }
                if (standingNote != null) StandingNote(standingNote)
                Muscles(exercise)
            }
            if (exercise.exerciseId != null) {
                HorizontalDivider(Modifier.padding(top = LogGymSpacing.screen), color = MaterialTheme.colorScheme.outlineVariant)
                FormActionRow(stringResource(R.string.exercise_history_details), enabled = true, onHistory, Modifier.testTag("session-details-history"),
                    leading = { Icon(painterResource(R.drawable.ic_history), null, tint = MaterialTheme.colorScheme.primary) })
            }
        }
    }

/** Uma etiqueta por característica. O leitor de tela ouve também o nome dela, porque "Média" sozinho não diz de quê. */
@Composable
private fun Characteristics(exercise: SessionExercise) {
    val equipment = exercise.equipment
    val labels = exercise.source()?.traits?.all.orEmpty().map { stringResource(it.kind.labelRes()) to stringResource(it.detailRes()) } + listOfNotNull(
        when {
            exercise.isUnilateral -> R.string.exercise_unilateral_badge
            exercise.isAlternating -> R.string.exercise_alternating
            else -> null
        }?.let { stringResource(R.string.exercise_execution) to stringResource(it) },
        // Os lados independentes ganham a própria etiqueta: o nome inteiro da máquina não caberia em uma.
        equipment?.let { stringResource(R.string.equipment_title) to
            stringResource((if (it.hasIndependentSides) Equipment.machine(it.machineLoad, independentSides = false) else it).labelRes()) },
        if (equipment?.hasIndependentSides == true) stringResource(R.string.equipment_title) to stringResource(R.string.machine_independent) else null,
    )
    if (labels.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        labels.forEach { (kind, value) ->
            val spoken = stringResource(R.string.session_details_named, kind, value)
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(value, Modifier.padding(horizontal = LogGymSpacing.medium, vertical = 6.dp).semantics { contentDescription = spoken },
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Goal(exercise: SessionExercise) {
    val target = exercise.target
    val numbers = listOfNotNull(
        target.targetSets.toString() to pluralStringResource(R.plurals.session_details_sets, target.targetSets),
        target.tileGoal() to stringResource(when (target) {
            is ExerciseTarget.Repetitions -> if (exercise.isPerSide) R.string.session_details_reps_side else R.string.session_details_reps
            is ExerciseTarget.Timed -> if (exercise.isPerSide) R.string.session_details_time_side else R.string.session_details_time
        }),
        if (target.isRestTimerEnabled) formatRest(target.rest.seconds) to stringResource(R.string.session_details_rest) else null,
    )
    // Com letra grande os três não cabem lado a lado sem partir palavras.
    if (isLargeFont()) Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        numbers.forEach { (value, label) ->
            Number(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(LogGymSpacing.medium), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    Text(value, Modifier.alignByBaseline(), style = NumberStyle)
                    Text(label, Modifier.alignByBaseline(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    } else Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        numbers.forEach { (value, label) ->
            Number(Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.padding(horizontal = LogGymSpacing.small, vertical = LogGymSpacing.medium), horizontalAlignment = Alignment.CenterHorizontally) {
                    FitSingleLineText(AnnotatedString(value), NumberStyle)
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private val NumberStyle @Composable get() = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)

@Composable
private fun isLargeFont() = LocalDensity.current.fontScale > LARGE_FONT

@Composable
private fun Number(modifier: Modifier, content: @Composable () -> Unit) =
    Surface(modifier.semantics(mergeDescendants = true) {}, MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerHigh, content = content)

/** A barra cheia é participação 1; a meia, 0,5. */
@Composable
private fun Muscles(exercise: SessionExercise) {
    val muscles = exercise.muscles.ordered()
    if (muscles.isEmpty()) return
    val columns = if (isLargeFont()) 1 else 2
    Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        Text(stringResource(R.string.ui_grupos_musculares), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        muscles.chunked(columns).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.screen), verticalAlignment = Alignment.Bottom) {
                line.forEach { Muscle(it, exercise.muscles.factors.getValue(it)) }
                repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun RowScope.Muscle(group: MuscleGroupId, factor: Int) {
    val spoken = "${group.label()}, ${MuscleFactors.format(factor)}"
    Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(group.label(), style = MaterialTheme.typography.bodyMedium)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(factor / MuscleParticipations.FULL.toFloat()).fillMaxHeight().clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.primary))
        }
    }
}
