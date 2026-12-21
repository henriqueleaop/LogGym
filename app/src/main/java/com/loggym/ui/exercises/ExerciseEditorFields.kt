package com.loggym.ui.exercises

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.*
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.components.label
import com.loggym.ui.components.labelRes

internal fun SaveExerciseResult.editorError(): EditorError? = when (this) {
    is SaveExerciseResult.Saved -> null
    SaveExerciseResult.BlankName -> EditorError.BLANK_NAME
    SaveExerciseResult.DuplicateName -> EditorError.DUPLICATE_NAME
    SaveExerciseResult.NotEditable -> EditorError.NOT_EDITABLE
}

@Composable
internal fun ExerciseEditorFields(editor: ExerciseEditorState,
    onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = editor.name,
            onValueChange = { value -> onChange { it.copy(name = value) } },
            label = { Text(resources.getString(R.string.ui_nome)) },
            singleLine = true,
            isError = editor.error != null,
            supportingText = {
                when (editor.error) {
                    EditorError.BLANK_NAME -> Text(resources.getString(R.string.ui_informe_um_nome))
                    EditorError.DUPLICATE_NAME -> Text(resources.getString(R.string.ui_ja_existe_um_exercicio_com_esse_nome))
                    EditorError.NOT_EDITABLE -> Text(resources.getString(R.string.ui_este_exercicio_nao_pode_ser_editado))
                    null -> Text(resources.getString(R.string.ui_ex_movimento_variacao_equipamento))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        // 0.6.1: tipo de registro e execução como chips, no mesmo padrão dos grupos musculares.
        Text(resources.getString(R.string.ui_tipo_de_registro_fixo_apos_criar), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrackingType.entries.forEach { type ->
                FilterChip(
                    selected = editor.trackingType == type,
                    enabled = editor.editingId == null,
                    onClick = { onChange { it.copy(trackingType = type) } },
                    label = { Text(if (type == TrackingType.TIME) resources.getString(R.string.ui_tempo_segundos) else resources.getString(R.string.ui_carga_e_repeticoes)) },
                )
            }
        }
        Text(resources.getString(R.string.exercise_execution), style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable
                fun option(label: Int, tag: String, unilateral: Boolean, alternating: Boolean) = FilterChip(
                    selected = editor.isUnilateral == unilateral && editor.isAlternating == alternating,
                    onClick = { onChange { it.copy(isUnilateral = unilateral, isAlternating = alternating) } },
                    label = { Text(resources.getString(label)) },
                    modifier = Modifier.testTag(tag),
                )
                option(R.string.exercise_bilateral, "exercise-bilateral", unilateral = false, alternating = false)
                option(R.string.exercise_unilateral, "exercise-unilateral", unilateral = true, alternating = false)
                option(R.string.exercise_alternating, "exercise-alternating", unilateral = false, alternating = true)
            }
            if (editor.isUnilateral) Hint(R.string.exercise_unilateral_hint)
            if (editor.isAlternating) Hint(R.string.exercise_alternating_hint)
        }
        Text(resources.getString(R.string.equipment_title), style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (listOf<Equipment?>(null) + Equipment.entries).forEach { equipment ->
                    FilterChip(
                        selected = editor.equipment == equipment,
                        onClick = { onChange { it.copy(equipment = equipment) } },
                        label = { Text(resources.getString(equipment.labelRes())) },
                        modifier = Modifier.testTag("exercise-equipment-${equipment?.key ?: "none"}"),
                    )
                }
            }
            if (editor.trackingType == TrackingType.WEIGHT_REPS) when (editor.equipment) {
                Equipment.DUMBBELLS -> Hint(R.string.equipment_dumbbells_hint)
                Equipment.CABLES -> Hint(R.string.equipment_cables_hint)
                else -> Unit
            }
        }
        Text(resources.getString(R.string.ui_grupos_musculares_opcional), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            com.loggym.ui.components.rememberSortedMuscleGroups().forEach { group ->
                val selected = group in editor.muscleGroups
                FilterChip(
                    selected = selected,
                    onClick = { onChange { it.toggleGroup(group) } },
                    label = { Text(group.label()) },
                )
            }
        }
        if (editor.muscleGroups.size > 1) {
            Text(resources.getString(R.string.exercise_primary_group), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                com.loggym.ui.components.rememberSortedMuscleGroups().filter { it in editor.muscleGroups }.forEach { group ->
                    FilterChip(selected = editor.primaryGroup == group, onClick = { onChange { it.copy(primaryGroup = group) } },
                        label = { Text(group.label()) }, modifier = Modifier.testTag("exercise-primary-${group.key}"))
                }
            }
        }
        OutlinedTextField(
            value = editor.description,
            onValueChange = { value -> onChange { it.copy(description = value) } },
            label = { Text(resources.getString(R.string.ui_descricao_ou_instrucao_opcional)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Hint(text: Int) = Text(androidx.compose.ui.res.stringResource(text), style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant)
