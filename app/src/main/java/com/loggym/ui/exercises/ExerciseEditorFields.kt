package com.loggym.ui.exercises

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.exercises.picker.BaseRow
import com.loggym.ui.exercises.picker.ExerciseLibrary
import com.loggym.ui.exercises.picker.TypeChoice
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.MuscleFactors
import com.loggym.domain.model.*
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.components.label
import com.loggym.ui.components.optionLabel
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.rememberMuscleGroupOptions
import com.loggym.ui.components.labelRes

internal fun SaveExerciseResult.editorError(): EditorError? = when (this) {
    is SaveExerciseResult.Saved -> null
    SaveExerciseResult.BlankName -> EditorError.BLANK_NAME
    SaveExerciseResult.DuplicateName -> EditorError.DUPLICATE_NAME
    SaveExerciseResult.InvalidGroup -> EditorError.INVALID_GROUP
    SaveExerciseResult.NotEditable -> EditorError.NOT_EDITABLE
    SaveExerciseResult.DuplicateBase -> EditorError.DUPLICATE_BASE
    is SaveExerciseResult.DuplicateVariation -> EditorError.DUPLICATE_VARIATION
}

@Composable
internal fun ExerciseEditorFields(editor: ExerciseEditorState,
    onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit, modifier: Modifier = Modifier,
    isNative: Boolean = false, onManageGroups: () -> Unit = {}, onRestoreOriginal: (() -> Unit)? = null,
    library: ExerciseLibrary = ExerciseLibrary(), conflict: Exercise? = null, onBase: (ExerciseSearch.BaseMatch?) -> Unit = {}) {
    val resources = LocalResources.current
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isNative) Hint(R.string.exercise_native_hint)
        BaseFields(editor, library, isNative, conflict, onChange, onBase)
        OutlinedTextField(
            value = editor.name,
            onValueChange = { value -> onChange { it.copy(name = value) } },
            label = { Text(resources.getString(R.string.ui_nome)) },
            singleLine = true,
            isError = editor.error in setOf(EditorError.BLANK_NAME, EditorError.DUPLICATE_NAME, EditorError.NOT_EDITABLE, EditorError.DUPLICATE_BASE),
            supportingText = {
                when (editor.error) {
                    EditorError.BLANK_NAME -> Text(resources.getString(R.string.ui_informe_um_nome))
                    EditorError.DUPLICATE_NAME -> Text(resources.getString(R.string.ui_ja_existe_um_exercicio_com_esse_nome))
                    EditorError.DUPLICATE_BASE -> Text(resources.getString(R.string.editor_base_taken))
                    EditorError.NOT_EDITABLE -> Text(resources.getString(R.string.ui_este_exercicio_nao_pode_ser_editado))
                    else -> Text(resources.getString(R.string.ui_ex_movimento_variacao_equipamento))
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
                // Campo não obrigatório: tocar no escolhido desmarca.
                Equipment.entries.forEach { equipment ->
                    FilterChip(
                        selected = editor.equipment == equipment,
                        onClick = { onChange { it.copy(equipment = equipment.takeUnless { chosen -> chosen == it.equipment }) } },
                        label = { Text(resources.getString(equipment.labelRes())) },
                        modifier = Modifier.testTag("exercise-equipment-${equipment.key}"),
                    )
                }
            }
            if (editor.trackingType == TrackingType.WEIGHT_REPS) when (editor.equipment) {
                Equipment.DUMBBELLS -> Hint(R.string.equipment_dumbbells_hint)
                Equipment.CABLES -> Hint(R.string.equipment_cables_hint)
                else -> Unit
            }
        }
        MuscleFields(editor, onChange, onManageGroups)
        OutlinedTextField(
            value = editor.description,
            onValueChange = { value -> onChange { it.copy(description = value) } },
            label = { Text(resources.getString(R.string.ui_descricao_ou_instrucao)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        if (onRestoreOriginal != null) {
            OutlinedButton(onClick = onRestoreOriginal, modifier = Modifier.fillMaxWidth().testTag("exercise-restore")) {
                Text(resources.getString(R.string.exercise_restore_original))
            }
            if (editor.error == EditorError.ORIGINAL_NAME_TAKEN) ErrorText(R.string.exercise_restore_name_taken)
        }
    }
}

/** UX-FB-30: de qual exercício pai é esta variação e qual o tipo dela. Num nativo, os dois são os do catálogo. */
@Composable
private fun BaseFields(editor: ExerciseEditorState, library: ExerciseLibrary, isNative: Boolean, conflict: Exercise?,
    onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit, onBase: (ExerciseSearch.BaseMatch?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val options = remember(library, editor.baseKey) { editor.baseKey?.let(library::options) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.editor_base_title), style = MaterialTheme.typography.labelLarge)
            Text(options?.base?.name ?: stringResource(R.string.editor_base_new), Modifier.testTag("exercise-base"), style = MaterialTheme.typography.bodyLarge)
            if (editor.baseKey == null) Hint(R.string.editor_base_new_hint)
        }
        if (!isNative) TextButton(onClick = { choosing = true }, modifier = Modifier.testTag("exercise-base-change")) { Text(stringResource(R.string.editor_base_change)) }
    }
    if (options != null && !isNative) TypeChoice(options, editor.form(options).type, editor.newType, { type -> onChange { it.copy(type = type, newType = null) } },
        { text -> onChange { it.copy(newType = text) } })
    if (isNative && editor.type.name != null) Text(stringResource(R.string.editor_native_type, editor.type.name), style = MaterialTheme.typography.bodyMedium)
    if (conflict != null) Text(stringResource(R.string.editor_variation_exists, conflict.name), Modifier.testTag("exercise-conflict").semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    else if (editor.error == EditorError.DUPLICATE_VARIATION) ErrorText(R.string.editor_variation_duplicate)
    if (choosing) BaseChoiceDialog(library, onPick = { choosing = false; onBase(it) }, onDismiss = { choosing = false })
}

@Composable
private fun BaseChoiceDialog(library: ExerciseLibrary, onPick: (ExerciseSearch.BaseMatch?) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(library, query) { library.search(query, null, MuscleHierarchy.NATIVE) }
    LogGymDialog(onDismissRequest = onDismiss, title = stringResource(R.string.editor_base_title), confirmButton = {},
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) }, scrollable = false) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("exercise-base-search"), placeholder = { Text(stringResource(R.string.ui_buscar_exercicio)) },
            leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true)
        LazyColumn(Modifier.heightIn(max = 360.dp).testTag("exercise-base-options")) {
            item(key = "new") {
                ListItem(headlineContent = { Text(stringResource(R.string.editor_base_new)) }, supportingContent = { Text(stringResource(R.string.editor_base_new_hint)) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent), modifier = Modifier.clickable { onPick(null) }.testTag("exercise-base-new"))
            }
            items(matches, key = { it.base.key }) { match -> BaseRow(match, library, Modifier.clickable { onPick(match) }) }
        }
    }
}

/** UX-FB-22/23: quais grupos participam, qual é o principal e quanto de cada série conta para cada um. */
@Composable
internal fun MuscleFields(editor: ExerciseEditorState, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit,
    onManageGroups: (() -> Unit)?) {
    val options = rememberMuscleGroupOptions(editor.factors.keys)
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val marked = editor.factors.keys.mapTo(HashSet(), hierarchy::rootOf)
    Text(stringResource(R.string.ui_grupos_musculares), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (group) ->
            FilterChip(
                selected = group in marked,
                onClick = { onChange { it.toggleGroup(group, hierarchy) } },
                label = { Text(group.optionLabel()) },
                modifier = Modifier.testTag("exercise-group-${group.key}"),
            )
        }
    }
    // UX-FB-34: subgrupos só dos grupos marcados. Sem escolher nenhum, o exercício conta no grupo inteiro.
    options.filter { it.group in marked && it.subgroups.isNotEmpty() }.forEach { (group, subgroups) ->
        Text(stringResource(R.string.exercise_subgroups_of, group.label()), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            subgroups.forEach { subgroup ->
                FilterChip(selected = subgroup in editor.factors, onClick = { onChange { it.toggleGroup(subgroup, hierarchy) } },
                    label = { Text(subgroup.optionLabel()) }, modifier = Modifier.testTag("exercise-group-${subgroup.key}"))
            }
        }
    }
    if (editor.error == EditorError.INVALID_GROUP) ErrorText(R.string.exercise_group_invalid)
    // Sem margem lateral, o texto fica na mesma linha dos títulos e dos chips.
    if (onManageGroups != null) TextButton(onClick = onManageGroups, modifier = Modifier.testTag("exercise-manage-groups"),
        contentPadding = PaddingValues(vertical = 8.dp)) { Text(stringResource(R.string.muscle_groups_manage)) }
    if (editor.factors.isEmpty()) return
    Text(stringResource(R.string.exercise_factors_title), style = MaterialTheme.typography.labelLarge)
    Hint(R.string.exercise_factors_hint)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.flatMap { listOf(it.group) + it.subgroups }.filter { it in editor.factors }.forEach { group ->
            val text = editor.factors.getValue(group)
            val invalid = MuscleFactors.parse(text) == null
            val isPrimary = editor.primaryGroup == group
            val label = group.label()
            val fieldLabel = stringResource(R.string.exercise_factor_of, label)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.weight(1f).heightIn(min = 48.dp).selectable(isPrimary, role = Role.RadioButton) { onChange { it.withPrimary(group) } }
                    .testTag("exercise-primary-${group.key}"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RadioButton(isPrimary, onClick = null)
                    Column {
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                        if (isPrimary) Text(stringResource(R.string.exercise_primary_group), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                        // Ao lado do campo, e não abaixo, para o teclado não cobrir o motivo.
                        if (invalid) ErrorText(R.string.exercise_factor_invalid)
                    }
                }
                OutlinedTextField(text, { value -> onChange { it.withFactor(group, value) } },
                    Modifier.width(96.dp).testTag("exercise-factor-${group.key}").semantics { contentDescription = fieldLabel },
                    isError = invalid, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        }
    }
}

@Composable
private fun ErrorText(text: Int) = Text(stringResource(text), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

@Composable
private fun Hint(text: Int) = Text(stringResource(text), style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant)
