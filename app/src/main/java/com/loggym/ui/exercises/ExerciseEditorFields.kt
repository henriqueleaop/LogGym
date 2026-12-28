package com.loggym.ui.exercises

import com.loggym.ui.components.NameField
import com.loggym.ui.util.sortedByLabel
import com.loggym.ui.components.SupportedField
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.exercises.picker.BaseRow
import com.loggym.ui.exercises.picker.ExerciseLibrary
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.VariationOptions
import com.loggym.ui.components.CompactNumberField
import com.loggym.ui.components.FormActionRow
import com.loggym.ui.components.FormDropdownRow
import com.loggym.ui.components.FormGroup
import com.loggym.ui.components.FormHelp
import com.loggym.ui.components.FormValueRow
import com.loggym.ui.components.InfoTip
import com.loggym.ui.components.MuscleGroupOption
import com.loggym.ui.components.labelRes
import com.loggym.ui.exercises.picker.EquipmentDialog
import com.loggym.ui.exercises.picker.MachineDetails
import com.loggym.ui.exercises.picker.labelRes
import com.loggym.ui.theme.LogGymSpacing
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import com.loggym.ui.components.UserNoteField
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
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

/** Sugestões de um exercício que ainda não tem pai. */
private val usualEquipments = listOf(Equipment.BARBELL, Equipment.DUMBBELLS, Equipment.MACHINE, Equipment.CABLE, Equipment.BODYWEIGHT)

internal fun SaveExerciseResult.editorError(): EditorError? = when (this) {
    is SaveExerciseResult.Saved -> null
    SaveExerciseResult.BlankName -> EditorError.BLANK_NAME
    SaveExerciseResult.DuplicateName -> EditorError.DUPLICATE_NAME
    SaveExerciseResult.InvalidGroup -> EditorError.INVALID_GROUP
    SaveExerciseResult.NotEditable -> EditorError.NOT_EDITABLE
    SaveExerciseResult.DuplicateBase -> EditorError.DUPLICATE_BASE
    is SaveExerciseResult.DuplicateVariation -> EditorError.DUPLICATE_VARIATION
}

/**
 * Formulário do cadastro: cada escolha é uma linha com o valor atual, que abre as opções. As anotações e os grupos
 * musculares ocupam espaço só depois de informados.
 */
@Composable
internal fun ExerciseEditorFields(editor: ExerciseEditorState,
    onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit, modifier: Modifier = Modifier,
    isNative: Boolean = false, onManageGroups: () -> Unit = {}, onRestoreOriginal: (() -> Unit)? = null,
    library: ExerciseLibrary = ExerciseLibrary(), conflict: Exercise? = null, onBase: (ExerciseSearch.BaseMatch?) -> Unit = {}) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.screen)) {
        if (isNative) FormHelp(stringResource(R.string.exercise_native_hint))
        ExerciseNameField(editor, onChange)
        FormGroup(stringResource(R.string.exercise_section_setup)) {
            BaseFields(editor, library, isNative, conflict, onChange, onBase)
            FormDropdownRow(stringResource(R.string.exercise_tracking),
                TrackingType.entries.map { it to stringResource(if (it == TrackingType.TIME) R.string.ui_tempo_segundos else R.string.ui_carga_e_repeticoes) },
                editor.trackingType, enabled = editor.editingId == null, "exercise-tracking", { "exercise-tracking-${it.key}" },
                stringResource(R.string.exercise_tracking_help)) { type -> onChange { it.copy(trackingType = type) } }
            FormDropdownRow(stringResource(R.string.exercise_execution), Execution.entries.map { it to stringResource(it.labelRes()) }, editor.execution, enabled = true,
                "exercise-execution", { "exercise-${it.name.lowercase()}" }, when (editor.execution) {
                    Execution.BILATERAL -> null
                    Execution.UNILATERAL -> stringResource(R.string.exercise_unilateral_hint)
                    Execution.ALTERNATING -> stringResource(R.string.exercise_alternating_hint)
                }) { execution -> onChange { it.copy(isUnilateral = execution.isUnilateral, isAlternating = execution.isAlternating) } }
            EquipmentField(editor, library) { equipment -> onChange { it.copy(equipment = equipment, traits = it.traits.fitting(equipment)) } }
            TraitFields(editor, library, onChange)
        }
        MuscleFields(editor, onChange, onManageGroups)
        NoteFields(editor, onChange)
        if (onRestoreOriginal != null) Column {
            OutlinedButton(onClick = onRestoreOriginal, modifier = Modifier.fillMaxWidth().testTag("exercise-restore")) {
                Text(stringResource(R.string.exercise_restore_original))
            }
            if (editor.error == EditorError.ORIGINAL_NAME_TAKEN) ErrorText(R.string.exercise_restore_name_taken)
        }
    }
}

@Composable
private fun ExerciseNameField(editor: ExerciseEditorState, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit) {
    val error = when (editor.error) {
        EditorError.BLANK_NAME -> R.string.ui_informe_um_nome
        EditorError.DUPLICATE_NAME -> R.string.ui_ja_existe_um_exercicio_com_esse_nome
        EditorError.DUPLICATE_BASE -> R.string.editor_base_taken
        EditorError.NOT_EDITABLE -> R.string.ui_este_exercicio_nao_pode_ser_editado
        else -> null
    }
    SupportedField(error?.let { stringResource(it) }, isError = true) {
        NameField(editor.name, { value -> onChange { it.copy(name = value) } }, label = stringResource(R.string.ui_nome),
            placeholder = stringResource(R.string.exercise_name_example), isError = error != null)
    }
}

/** UX-FB-30: de qual exercício pai é esta variação e qual o tipo dela. Num nativo, os dois são os do catálogo. */
@Composable
private fun BaseFields(editor: ExerciseEditorState, library: ExerciseLibrary, isNative: Boolean, conflict: Exercise?,
    onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit, onBase: (ExerciseSearch.BaseMatch?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val options = remember(library, editor.baseKey) { editor.baseKey?.let(library::options) }
    FormValueRow(stringResource(R.string.editor_base_title), options?.base?.name ?: stringResource(R.string.editor_base_new), enabled = !isNative, "exercise-base",
        if (editor.baseKey == null) stringResource(R.string.editor_base_new_hint) else null) { choosing = true }
    if (options != null) VariationField(options, editor, enabled = !isNative, onChange)
    if (conflict != null) Text(stringResource(R.string.editor_variation_exists, conflict.name),
        Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.extraSmall).testTag("exercise-conflict").semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    else if (editor.error == EditorError.DUPLICATE_VARIATION) ErrorText(R.string.editor_variation_duplicate, Modifier.padding(horizontal = LogGymSpacing.screen))
    if (choosing) BaseChoiceDialog(library, onPick = { choosing = false; onBase(it) }, onDismiss = { choosing = false })
}

/** Os tipos do pai e, no fim, "Nova", que abre o nome livre abaixo da linha. */
@Composable
private fun VariationField(options: VariationOptions, editor: ExerciseEditorState, enabled: Boolean, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit) {
    val selected = editor.form(options).type
    val standard = stringResource(R.string.picker_standard_type)
    val movements = options.movements(selected.takeIf { editor.newType == null })
    val current = movements.firstOrNull { editor.newType == null && selected in it }
    FormDropdownRow(stringResource(R.string.picker_type), movements.map { it to (it.name ?: standard) } + (null to stringResource(R.string.picker_new_type)),
        current, enabled, "exercise-variation", { "variation-type-${it?.id ?: "new"}" }, isAction = { it == null }) { movement ->
        onChange { when (movement) {
            null -> it.copy(newType = "")
            current -> it
            // Só uma variação nova acompanha o que é comum no tipo; numa existente, muda apenas o que a pessoa tocou.
            else -> options.withMovement(it.form(options), movement).let { next ->
                it.copy(type = next.type, traits = if (it.editingId == null) next.traits else it.traits, newType = null) }
        } }
    }
    if (current != null && current.types.size > 1) FormDropdownRow(stringResource(R.string.detail_support),
        current.types.map { it to (options.detailOf(it)?.name ?: it.name.orEmpty()) }.sortedByLabel { it.second }, current.types.first { it.id == selected.id }, enabled,
        "exercise-variation-detail", { "variation-detail-${it.id}" }) { type -> onChange { it.copy(type = type) } }
    editor.newType?.let { text ->
        SupportedField(stringResource(R.string.picker_new_type_hint), Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small)) {
            NameField(text, { value -> onChange { it.copy(newType = value.take(VariationType.MAX_LENGTH)) } }, Modifier.testTag("variation-type-name"),
                label = stringResource(R.string.picker_new_type_name))
        }
    }
}

/** UX-FB-48: opcionais. Completar uma variação já treinada mantém o histórico nela. */
@Composable
private fun TraitFields(editor: ExerciseEditorState, library: ExerciseLibrary, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit) {
    val options = remember(library, editor.baseKey) { editor.baseKey?.let(library::options) }
    val form = editor.form(options)
    val kinds = options?.traitKinds(form) ?: TraitKind.entries.filter { it.fits(editor.equipment) }
    val main = options?.mainTraitKinds(form) ?: kinds.filter { editor.traits[it] != null }
    var all by rememberSaveable { mutableStateOf(false) }
    val none = stringResource(R.string.trait_none)
    (if (all) kinds else main).forEach { kind ->
        FormDropdownRow(stringResource(kind.labelRes()), listOf<Pair<VariationTrait?, String>>(null to none) +
            (options?.traitOptions(form, kind) ?: kind.options).map { it to stringResource(it.labelRes()) },
            editor.traits[kind], enabled = true, "exercise-trait-${kind.key}", { "variation-trait-${it?.code ?: "none"}" }) { trait ->
            onChange { it.copy(traits = it.traits.with(kind, trait)) } }
    }
    if (!all && kinds.size > main.size) FormActionRow(stringResource(R.string.trait_more), enabled = true, { all = true }, Modifier.testTag("exercise-traits-more"), icon = Icons.Filled.Add)
}

/** Opcional: "Não informado" é a primeira opção da lista. */
@Composable
private fun EquipmentField(editor: ExerciseEditorState, library: ExerciseLibrary, onSelect: (Equipment?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val selected = editor.equipment
    val family = selected?.family
    val loaded = editor.trackingType == TrackingType.WEIGHT_REPS
    val common = remember(library, editor.baseKey, editor.type) { editor.baseKey?.let(library::options)?.equipments(editor.type)?.filterNotNull() }
    FormValueRow(stringResource(R.string.equipment_title), stringResource(family?.labelRes() ?: R.string.picker_no_equipment), enabled = true, "exercise-equipment",
        when (selected.takeIf { loaded }) {
            Equipment.DUMBBELLS -> stringResource(R.string.equipment_dumbbells_hint)
            Equipment.CABLES -> stringResource(R.string.equipment_cables_hint)
            else -> null
        }) { choosing = true }
    // Num exercício de tempo não há carga a detalhar; o que já foi informado continua visível.
    if (selected != null && selected.isMachine && (loaded || selected != Equipment.MACHINE))
        Box(Modifier.padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, bottom = LogGymSpacing.small)) {
            MachineDetails(selected, "exercise-equipment", editor.execution == Execution.BILATERAL, onSelect)
        }
    if (choosing) EquipmentDialog(family, "exercise-equipment", allowsNone = true, suggested = common?.takeIf { it.isNotEmpty() } ?: usualEquipments,
        onDismiss = { choosing = false }) { option ->
        choosing = false
        if (option != family) onSelect(option)
    }
}

/** Descrição e observação, opcionais: vazias, são só uma linha cada. */
@Composable
private fun NoteFields(editor: ExerciseEditorState, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit) {
    var describing by rememberSaveable { mutableStateOf(editor.description.isNotEmpty()) }
    var noting by rememberSaveable { mutableStateOf(editor.note.isNotEmpty()) }
    val field = Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small)
    FormGroup(stringResource(R.string.exercise_section_notes)) {
        if (describing || editor.description.isNotEmpty()) OutlinedTextField(editor.description, { value -> onChange { it.copy(description = value) } },
            field.fillMaxWidth().testTag("exercise-description"), label = { Text(stringResource(R.string.ui_descricao_ou_instrucao)) }, minLines = 2)
        else FormActionRow(stringResource(R.string.exercise_description_add), enabled = true, { describing = true }, Modifier.testTag("exercise-description-add"), icon = Icons.Filled.Add)
        if (noting || editor.note.isNotEmpty()) UserNoteField(editor.note, { note -> onChange { it.copy(note = note) } }, "exercise-user-note", field)
        else FormActionRow(stringResource(R.string.user_note_add), enabled = true, { noting = true }, Modifier.testTag("exercise-user-note-add"), icon = Icons.Filled.Add)
    }
}

@Composable
private fun BaseChoiceDialog(library: ExerciseLibrary, onPick: (ExerciseSearch.BaseMatch?) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(library, query) { library.search(query, null, MuscleHierarchy.NATIVE) }
    LogGymDialog(onDismissRequest = onDismiss, title = stringResource(R.string.editor_base_title), confirmButton = {},
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss) }, scrollable = false) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("exercise-base-search"), placeholder = { Text(stringResource(R.string.ui_buscar_exercicio)) },
            leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true)
        LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 360.dp).testTag("exercise-base-options")) {
            items(matches, key = { it.base.key }) { match -> BaseRow(match, library, Modifier.clickable { onPick(match) }) }
        }
        // Fora da rolagem: com dezenas de exercícios, criar um no fim da lista não seria visto.
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ListItem(headlineContent = { Text(stringResource(R.string.editor_base_new)) }, supportingContent = { Text(stringResource(R.string.editor_base_new_hint)) },
                leadingContent = { Icon(Icons.Filled.Add, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent), modifier = Modifier.clickable { onPick(null) }.testTag("exercise-base-new"))
        }
    }
}

/**
 * UX-FB-22/23: quais grupos participam, qual é o principal e quanto de cada série conta para cada um. Aqui ficam só os
 * marcados; a lista completa abre em uma janela.
 */
@Composable
internal fun MuscleFields(editor: ExerciseEditorState, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit,
    onManageGroups: (() -> Unit)?) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val options = rememberMuscleGroupOptions(editor.factors.keys)
    val title = stringResource(R.string.ui_grupos_musculares)
    FormGroup(title, action = if (editor.factors.isEmpty()) null else ({ InfoTip(title, stringResource(R.string.exercise_factors_hint)) })) {
        Column(Modifier.selectableGroup()) {
            options.flatMap { listOf(it.group) + it.subgroups }.filter { it in editor.factors }.forEach { group -> MuscleRow(group, editor, onChange) }
        }
        if (editor.error == EditorError.INVALID_GROUP) ErrorText(R.string.exercise_group_invalid, Modifier.padding(horizontal = LogGymSpacing.screen))
        FormActionRow(stringResource(R.string.exercise_muscles_choose), enabled = true, { choosing = true }, Modifier.testTag("exercise-muscles-choose")) {
            if (editor.factors.isEmpty()) FormHelp(stringResource(R.string.exercise_muscles_empty))
        }
    }
    if (choosing) MuscleDialog(editor, options, onChange, onManageGroups) { choosing = false }
}

/** A linha escolhida é a do grupo principal; o campo é a participação. */
@Composable
private fun MuscleRow(group: MuscleGroupId, editor: ExerciseEditorState, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit) {
    val focus = LocalFocusManager.current
    val text = editor.factors.getValue(group)
    val invalid = MuscleFactors.parse(text) == null
    val isPrimary = editor.primaryGroup == group
    Row(Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        Row(Modifier.weight(1f).heightIn(min = LogGymSpacing.touchTarget).selectable(isPrimary, role = Role.RadioButton) { onChange { it.withPrimary(group) } }
            .testTag("exercise-primary-${group.key}"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            RadioButton(isPrimary, onClick = null)
            Column {
                Text(group.label(), style = MaterialTheme.typography.bodyLarge)
                if (isPrimary) Text(stringResource(R.string.exercise_primary_group), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
                // Ao lado do campo, e não abaixo, para o teclado não cobrir o motivo.
                if (invalid) ErrorText(R.string.exercise_factor_invalid)
            }
        }
        CompactNumberField(text, { value -> onChange { it.withFactor(group, value) } }, stringResource(R.string.exercise_factor_of, group.label()),
            Modifier.width(72.dp).testTag("exercise-factor-${group.key}"), isError = invalid, keyboardType = KeyboardType.Decimal, onImeAction = focus::clearFocus)
    }
}

/** UX-FB-34: os subgrupos aparecem sob o grupo marcado. Cada toque já vale; a janela só fecha. */
@Composable
private fun MuscleDialog(editor: ExerciseEditorState, options: List<MuscleGroupOption>, onChange: ((ExerciseEditorState) -> ExerciseEditorState) -> Unit,
    onManageGroups: (() -> Unit)?, onDismiss: () -> Unit) {
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val marked = editor.factors.keys.mapTo(HashSet(), hierarchy::rootOf)
    LogGymDialog(onDismiss, stringResource(R.string.ui_grupos_musculares), spacing = 0.dp,
        confirmButton = { DialogAction(stringResource(R.string.exercise_muscles_done), onDismiss, Modifier.testTag("exercise-muscles-done")) },
        dismissButton = onManageGroups?.let { { DialogAction(stringResource(R.string.muscle_groups_manage), it, Modifier.testTag("exercise-manage-groups")) } }) {
        FormHelp(stringResource(R.string.exercise_muscles_dialog_hint), Modifier.padding(bottom = LogGymSpacing.small))
        @Composable
        fun option(group: MuscleGroupId, checked: Boolean, indent: Dp) = Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { onChange { it.toggleGroup(group, hierarchy) } }
            .testTag("exercise-group-${group.key}").heightIn(min = LogGymSpacing.touchTarget).padding(start = indent),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Checkbox(checked, onCheckedChange = null)
            Text(group.optionLabel(), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        options.forEach { (group, subgroups) ->
            option(group, group in marked, 0.dp)
            if (group in marked) subgroups.forEach { option(it, it in editor.factors, 36.dp) }
        }
    }
}

@Composable
private fun ErrorText(text: Int, modifier: Modifier = Modifier) = Text(stringResource(text), modifier.semantics { liveRegion = LiveRegionMode.Polite },
    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
