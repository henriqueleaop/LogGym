package com.loggym.ui.exercises.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.ResolvedVariation
import com.loggym.domain.logic.VariationForm
import com.loggym.domain.logic.VariationNames
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.*
import com.loggym.ui.components.*
import com.loggym.ui.exercises.MuscleFields
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay

/** UX-FB-30: escolha de exercício em dois passos, a lista de pais e a folha da variação. */
@Composable
internal fun ExercisePickerHost(picker: ExercisePicker, state: ExercisePickerState, library: ExerciseLibrary, rules: PickerRules,
    busy: Boolean, failed: Boolean, onRetry: () -> Unit, onConfirm: () -> Unit, onCreate: (() -> Unit)?) {
    if (state.suspended) return
    val selection = state.selection
    if (selection == null) {
        BaseListDialog(picker, state, library, rules, failed, onRetry, onCreate)
        return
    }
    val base = library.base(selection.baseKey)
    // Processo recriado: a biblioteca ainda está carregando. Se o pai sumiu, volta à lista.
    if (base == null) {
        if (library.bases.isNotEmpty()) LaunchedEffect(selection.baseKey) { picker.back() }
        return
    }
    val options = remember(library, base) { VariationOptions(base, library.variationsOf(base.key)) }
    VariationSheet(picker, selection, options, library, rules, busy, onConfirm)
}

@Composable
private fun BaseListDialog(picker: ExercisePicker, state: ExercisePickerState, library: ExerciseLibrary, rules: PickerRules,
    failed: Boolean, onRetry: () -> Unit, onCreate: (() -> Unit)?) {
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val group = state.group?.let(MuscleGroupId::parse)
    val matches = remember(library, state.query, group, hierarchy, rules.requiredType) { library.search(state.query, group, hierarchy, rules.requiredType) }
    val used = remember(library) { library.bases.flatMapTo(HashSet(), library::groupsOf) }
    val listState = rememberLazyListState(picker.index, picker.offset)
    ResetScroll(listState, state.query to state.group)
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.collect { (index, offset) -> picker.rememberPosition(index, offset) }
    }
    LogGymDialog(
        onDismissRequest = picker::close,
        title = rules.replacedName?.let { stringResource(R.string.replace_exercise_title, it) } ?: stringResource(R.string.ui_adicionar_exercicio),
        confirmButton = {},
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), picker::close) },
        scrollable = false,
    ) {
        OutlinedTextField(state.query, picker::onQuery, Modifier.fillMaxWidth().testTag("exercise-picker-search"),
            placeholder = { Text(stringResource(R.string.ui_buscar_exercicio)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }, singleLine = true)
        MuscleGroupFilterRow(group, picker::onGroup, used, PaddingValues())
        if (failed) LoadError(onRetry)
        else if (matches.isEmpty() && library.bases.isNotEmpty()) Text(stringResource(R.string.ui_nenhum_exercicio_encontrado))
        if (onCreate != null) TextButton(onClick = onCreate) { Text(stringResource(R.string.create_exercise)) }
        LazyColumn(Modifier.heightIn(max = 360.dp).testTag("exercise-picker-list"), state = listState) {
            items(matches, key = { it.base.key }) { match ->
                BaseRow(match, library, Modifier.clickable { picker.pick(match, library, rules.excluded) })
            }
        }
    }
}

/** Nova busca ou filtro volta ao topo; abrir de novo mantém a posição. */
@Composable
internal fun ResetScroll(listState: androidx.compose.foundation.lazy.LazyListState, filter: Any) {
    var previous by remember { mutableStateOf(filter) }
    LaunchedEffect(filter) { if (previous != filter) { listState.scrollToItem(0); previous = filter } }
}

/** Linha de um exercício pai: grupo, quantas variações a pessoa salvou e, na busca, a variação encontrada. */
@Composable
internal fun BaseRow(match: ExerciseSearch.BaseMatch, library: ExerciseLibrary, modifier: Modifier = Modifier) {
    val (base, variation) = match
    val own = library.variationsOf(base.key)
    val saved = own.count { it.inLibrary }
    val found = variation?.let { key -> remember(base, own, key) { VariationOptions(base, own).find(key) } }?.label()
    val group = (base.mainGroup ?: own.firstOrNull()?.mainGroup)?.label()
    val details = listOfNotNull(group, if (saved > 0) pluralStringResource(R.plurals.base_saved_variations, saved, saved) else null).joinToString(" · ")
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(base.name) },
        supportingContent = if (details.isEmpty() && found.isNullOrEmpty()) null else ({
            Column {
                if (!found.isNullOrEmpty()) Text(found, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                if (details.isNotEmpty()) Text(details)
            }
        }),
        modifier = modifier.testTag("base-${base.key}"),
    )
}

/** "Martelo · Dois halteres · Alternada". */
@Composable
internal fun VariationForm.label(): String = listOfNotNull(type.name, equipment?.let { stringResource(it.labelRes()) },
    if (execution == Execution.BILATERAL) null else stringResource(execution.labelRes())).joinToString(" · ")

/** Numa lista de variações do mesmo pai; sem nada que a diferencie, vale o nome. */
@Composable
internal fun Exercise.labelInBase(): String = VariationOptions.formOf(this).label().ifEmpty { name }

internal fun Execution.labelRes(): Int = when (this) {
    Execution.BILATERAL -> R.string.exercise_bilateral
    Execution.UNILATERAL -> R.string.exercise_unilateral
    Execution.ALTERNATING -> R.string.exercise_alternating
}

@Composable
private fun VariationSheet(picker: ExercisePicker, selection: VariationSelection, options: VariationOptions, library: ExerciseLibrary,
    rules: PickerRules, busy: Boolean, onConfirm: () -> Unit) {
    val form = selection.form(options)
    val resolved = remember(options, form) { options.resolve(form) }
    val problem = selection.problem(resolved, rules)
    val asksTarget = rules.asksTarget(resolved.trackingType)
    fun choose(next: VariationForm) = picker.change { it.with(next).aligned(options) }
    val scroll = rememberScrollState()
    var attempts by remember { mutableIntStateOf(0) }
    // A meta fica no fim da folha: o erro dela precisa entrar na área visível.
    LaunchedEffect(selection.targetError, attempts) { if (selection.targetError != null && attempts > 0) scroll.animateScrollTo(scroll.maxValue) }
    LogGymSheet({ if (!busy) picker.back() }, Modifier.testTag("variation-sheet")) {
        LogGymSheetHeader(options.base.name, stringResource(if (rules.replacedName == null) R.string.picker_back else R.string.ui_fechar), picker::back, enabled = !busy,
            subtitle = rules.replacedName?.let { stringResource(R.string.picker_replacing, it) })
        Column(Modifier.weight(1f, fill = false).verticalScroll(scroll).padding(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            ExerciseNoteText(options.base.note, Modifier.testTag("variation-base-note"))
            var showForm by rememberSaveable(options.base.key) { mutableStateOf(!options.isSingle) }
            if (showForm) {
                SavedVariations(options, resolved, ::choose)
                VariationFields(selection, form, options, resolved.trackingType, { transform -> picker.change { transform(it).aligned(options) } }, ::choose)
            } else TextButton(onClick = { showForm = true }, contentPadding = PaddingValues(vertical = 8.dp), modifier = Modifier.testTag("variation-other")) {
                Text(stringResource(R.string.picker_other_variation))
            }
            VariationStatus(selection, resolved, options.base.name, library, problem) { save -> picker.change { it.copy(save = save) } }
            VariationNote(selection, resolved.existing) { note -> picker.change { it.copy(note = note) } }
            ParticipationSection(selection, resolved) { muscles -> picker.change { it.copy(muscles = muscles) } }
            if (asksTarget) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(stringResource(R.string.picker_target), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                TargetFields(selection.target, selection.targetError) { transform ->
                    picker.change { it.copy(target = transform(it.target), targetError = null) }
                }
            } else if (rules.withTarget) Hint(stringResource(R.string.picker_target_kept))
        }
        Button(onClick = { attempts++; onConfirm() }, enabled = !busy && problem == null && (!asksTarget || !selection.target.unilateral || selection.target.sideRestValue != null),
            modifier = Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).heightIn(min = 48.dp).testTag("variation-confirm")) {
            Text(stringResource(if (rules.replacedName == null) R.string.picker_add else R.string.picker_replace))
        }
    }
}

@Composable
private fun SavedVariations(options: VariationOptions, resolved: ResolvedVariation, onChoose: (VariationForm) -> Unit) {
    if (options.saved.isEmpty()) return
    Choice(R.string.picker_your_variations) {
        options.saved.forEach { exercise ->
            ChoiceChip(resolved.existing?.id == exercise.id, { onChoose(VariationOptions.formOf(exercise)) },
                label = { Text(exercise.labelInBase()) }, modifier = Modifier.testTag("saved-variation-${exercise.id}"))
        }
    }
}

/** Tipos do pai; "Nova" abre o campo para um nome livre ([newType]), e nulo desiste dele. Usado também no cadastro. */
@Composable
internal fun TypeChoice(options: VariationOptions, selected: VariationType, newType: String?, onSelect: (VariationType) -> Unit, onNewType: (String?) -> Unit) = Column {
    ChoiceHeader(R.string.picker_type, if (newType == null) R.string.picker_new_type else R.string.ui_cancelar, "variation-type-new") { onNewType(if (newType == null) "" else null) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (if (newType == null) options.types + selected else options.types).distinctBy { it.id }.forEach { type ->
            ChoiceChip(newType == null && selected.id == type.id, { onSelect(type) },
                label = { Text(type.name ?: stringResource(R.string.picker_standard_type)) }, modifier = Modifier.testTag("variation-type-${type.id}"))
        }
    }
    if (newType != null) OutlinedTextField(newType, { onNewType(it.take(VariationType.MAX_LENGTH)) },
        Modifier.fillMaxWidth().testTag("variation-type-name"), label = { Text(stringResource(R.string.picker_new_type_name)) }, singleLine = true,
        supportingText = { Text(stringResource(R.string.picker_new_type_hint)) })
}

/** Tipo, equipamento e execução; do equipamento aparecem os comuns, com o resto em "Ver todos". */
@Composable
private fun VariationFields(selection: VariationSelection, form: VariationForm, options: VariationOptions, trackingType: TrackingType,
    onChange: ((VariationSelection) -> VariationSelection) -> Unit, onChoose: (VariationForm) -> Unit) {
    TypeChoice(options, form.type, selection.newType, { onChoose(options.withType(form, it)) }) { text -> onChange { it.copy(newType = text) } }
    EquipmentChoice(form.equipment, options.equipments(form.type), "variation-equipment", loaded = trackingType == TrackingType.WEIGHT_REPS,
        bilateral = form.execution == Execution.BILATERAL, optional = false) { equipment ->
        onChange { it.with(options.withEquipment(it.form(options), equipment)).copy(newType = it.newType) }
    }
    Choice(R.string.exercise_execution) {
        Execution.entries.forEach { execution ->
            ChoiceChip(execution == form.execution, { onChange { it.copy(execution = execution) } }, label = { Text(stringResource(execution.labelRes())) },
                modifier = Modifier.testTag("variation-execution-${execution.name.lowercase()}"))
        }
    }
}

/** Observação da variação: a gravada só é lida aqui; a de uma nova é opcional e começa recolhida. */
@Composable
private fun VariationNote(selection: VariationSelection, existing: Exercise?, onChange: (String) -> Unit) {
    var writing by rememberSaveable { mutableStateOf(false) }
    when {
        existing != null -> ExerciseNoteText(existing.userNote, Modifier.testTag("variation-note-saved"))
        writing || selection.note.isNotEmpty() -> UserNoteField(selection.note, onChange, Modifier.testTag("variation-note"))
        else -> TextButton({ writing = true }, Modifier.testTag("variation-note-add"), contentPadding = PaddingValues(vertical = 8.dp)) { Text(stringResource(R.string.user_note_add)) }
    }
}

/** O nome, se já tem histórico e se fica salva na biblioteca. */
@Composable
private fun VariationStatus(selection: VariationSelection, resolved: ResolvedVariation, baseName: String, library: ExerciseLibrary,
    problem: PickProblem?, onSave: (Boolean) -> Unit) {
    val existing = resolved.existing
    val last = existing?.let { library.lastTrained[it.id] }
    val name = existing?.name ?: resolved.catalog?.name ?: VariationNames.suggest(baseName, VariationDraft("", resolved.form.type,
        resolved.form.equipment, resolved.form.execution.isUnilateral, resolved.form.execution.isAlternating))
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(name, Modifier.testTag("variation-name"), style = MaterialTheme.typography.titleMedium)
        Text(when {
            last != null -> stringResource(R.string.picker_trained, last.formatDay())
            existing != null -> stringResource(R.string.picker_never_trained)
            else -> stringResource(R.string.picker_new_variation)
        }, Modifier.testTag("variation-status"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        problem?.message()?.let { Text(stringResource(it), Modifier.testTag("variation-problem"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
    }
    if (existing?.inLibrary == true) return
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(selection.save, role = Role.Switch, onValueChange = onSave).testTag("variation-save"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.picker_save), style = MaterialTheme.typography.bodyLarge)
            Hint(stringResource(R.string.picker_save_hint))
        }
        Switch(selection.save, onCheckedChange = null)
    }
}

private fun PickProblem.message(): Int? = when (this) {
    PickProblem.BLANK_TYPE, PickProblem.INVALID_MUSCLES -> null
    PickProblem.CURRENT -> R.string.picker_current
    PickProblem.ALREADY_THERE -> R.string.picker_already_there
    PickProblem.OTHER_TRACKING -> R.string.picker_other_tracking
}

/** Só uma variação nova é editada aqui: mudar uma existente mexeria nas estatísticas dela. */
@Composable
private fun ParticipationSection(selection: VariationSelection, resolved: ResolvedVariation, onChange: (EditedMuscles) -> Unit) {
    val editor = selection.muscles?.toEditor()
    var editing by rememberSaveable { mutableStateOf(false) }
    val canEdit = resolved.existing == null
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.picker_participation), style = MaterialTheme.typography.labelLarge)
            Text((editor?.takeUnless { it.hasInvalidFactor }?.toMuscles() ?: resolved.muscles).factorLabels().ifEmpty { stringResource(R.string.picker_no_participation) },
                Modifier.testTag("variation-muscles"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!canEdit) Hint(stringResource(R.string.picker_participation_locked))
        }
        if (canEdit && !editing) TextButton(onClick = { editing = true }, modifier = Modifier.testTag("variation-muscles-edit")) { Text(stringResource(R.string.ui_editar)) }
    }
    if (canEdit && editing) MuscleFields(editor ?: EditedMuscles.from(resolved.muscles).toEditor(),
        { transform -> onChange(EditedMuscles.from(transform(editor ?: EditedMuscles.from(resolved.muscles).toEditor()))) }, onManageGroups = null)
}

/** Título junto das opções: a altura de toque das opções já separa um do outro. */
@Composable
private fun Choice(title: Int, options: @Composable FlowRowScope.() -> Unit) = Column {
    Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), content = options)
}
