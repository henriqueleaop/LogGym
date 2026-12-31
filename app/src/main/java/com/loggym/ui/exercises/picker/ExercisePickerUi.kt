package com.loggym.ui.exercises.picker

import androidx.compose.material.icons.filled.Add
import com.loggym.ui.util.historySetValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.filled.Clear
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.*
import com.loggym.ui.components.*
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay

/** UX-FB-30: escolha de exercício, com a lista de pais e a folha da variação, que tem a meta como segunda etapa. */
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
        if (library.bases.isNotEmpty()) LaunchedEffect(selection.baseKey) { picker.leave() }
        return
    }
    val options = remember(library, base) { VariationOptions(base, library.variationsOf(base.key)) }
    VariationSheet(picker, selection, state.direct, options, library, rules, busy, onConfirm)
}

@Composable
private fun BaseListDialog(picker: ExercisePicker, state: ExercisePickerState, library: ExerciseLibrary, rules: PickerRules,
    failed: Boolean, onRetry: () -> Unit, onCreate: (() -> Unit)?) {
    val hierarchy = LocalMuscleGroups.current.hierarchy
    val group = state.group?.let(MuscleGroupId::parse)
    val matches = remember(library, state.query, group, hierarchy, rules.requiredType) { library.search(state.query, group, hierarchy, rules.requiredType) }
    val used = remember(library) { library.bases.flatMapTo(HashSet(), library::groupsOf) }
    ClearMissingGroup(group) { picker.onGroup(null) }
    val listState = rememberLazyListState(picker.index, picker.offset)
    ResetScroll(listState, state.query to state.group)
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.collect { (index, offset) -> picker.rememberPosition(index, offset) }
    }
    val alternatives = remember(library, rules, hierarchy) { rules.replacedExerciseId?.let { library.alternativesTo(it, hierarchy, rules.excluded, rules.requiredType) } }
        .takeIf { state.query.isBlank() && group == null }
    val creating: LazyListScope.() -> Unit = {
        if (onCreate != null) item(key = "create") {
            TextButton(onClick = onCreate, Modifier.padding(horizontal = LogGymSpacing.small)) { Text(stringResource(R.string.create_exercise)) }
        }
    }
    LogGymSheet(picker::close, Modifier.testTag("exercise-picker")) {
        LogGymSheetHeader(stringResource(if (rules.replacedName == null) R.string.ui_adicionar_exercicio else R.string.replace_exercise_menu), stringResource(R.string.ui_fechar), picker::close,
            subtitle = rules.replacedName?.let { stringResource(R.string.picker_replacing, it) })
        SearchField(state.query, picker::onQuery, R.string.ui_buscar_exercicio, "exercise-picker-search",
            Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small))
        FilterRow { MuscleGroupFilters("exercise-picker", group, used, picker::onGroup) }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("exercise-picker-list"), state = listState, contentPadding = PaddingValues(bottom = LogGymSpacing.screen)) {
            fun choices(bases: List<ExerciseSearch.BaseMatch>) = items(bases, key = { it.base.key }) { match ->
                BaseRow(match, library, Modifier.clickable(role = Role.Button) { picker.pick(match, library, rules.excluded) })
            }
            if (failed) item(key = "failed") { Box(Modifier.padding(LogGymSpacing.screen)) { LoadError(onRetry) } }
            else if (alternatives != null) {
                if (alternatives.trained.isNotEmpty()) {
                    item(key = "trained-title") { ListTitle(stringResource(R.string.picker_trained_same_muscle, alternatives.group.label())) }
                    items(alternatives.trained, key = { it.id }) { exercise ->
                        TrainedRow(exercise, library, Modifier.clickable(role = Role.Button) {
                            library.base(exercise.baseKey)?.let { picker.pick(ExerciseSearch.BaseMatch(it, exercise.combination), library, rules.excluded) } })
                    }
                }
                if (alternatives.sameMuscle.isNotEmpty()) {
                    item(key = "same-title") { ListTitle(stringResource(R.string.picker_same_muscle, alternatives.group.label())) }
                    choices(alternatives.sameMuscle.map { ExerciseSearch.BaseMatch(it) })
                }
                creating()
                if (alternatives.others.isNotEmpty()) {
                    item(key = "others-title") { ListTitle(stringResource(R.string.picker_other_exercises)) }
                    choices(alternatives.others.map { ExerciseSearch.BaseMatch(it) })
                }
            } else {
                if (matches.isEmpty() && library.bases.isNotEmpty()) item(key = "empty") {
                    EmptyState(stringResource(R.string.ui_nenhum_exercicio_encontrado), Modifier.padding(horizontal = LogGymSpacing.screen), EmptyArt.SEARCH)
                }
                creating()
                choices(matches)
            }
        }
    }
}

@Composable
internal fun ListTitle(text: String, modifier: Modifier = Modifier) = Text(text, modifier.fillMaxWidth()
    .padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, top = LogGymSpacing.medium, bottom = LogGymSpacing.extraSmall).semantics { heading() },
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

/** Busca com um toque para limpar. */
@Composable
internal fun SearchField(query: String, onQuery: (String) -> Unit, placeholder: Int, tag: String, modifier: Modifier = Modifier) =
    OutlinedTextField(query, onQuery, modifier.fillMaxWidth().testTag(tag), placeholder = { Text(stringResource(placeholder)) }, singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) null else ({ IconButton({ onQuery("") }, Modifier.testTag("$tag-clear")) { Icon(Icons.Filled.Clear, stringResource(R.string.search_clear)) } }))

/** Variação já treinada: o que ela é e a melhor série da última vez. */
@Composable
internal fun TrainedRow(exercise: Exercise, library: ExerciseLibrary, modifier: Modifier = Modifier) = ListItem(
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    headlineContent = { ExerciseTitle(exercise, style = MaterialTheme.typography.bodyLarge) },
    supportingContent = { Text(library.training[exercise.id].label(exercise)) },
    modifier = modifier.testTag("trained-${exercise.id}"),
)

/** "60 kg × 10 em 16/12/2026", só a data quando a série não tem valores, ou "Ainda sem treinos". */
@Composable
internal fun ExerciseTraining?.label(exercise: Exercise): String = when {
    this == null -> stringResource(R.string.picker_never_trained)
    best == null -> stringResource(R.string.picker_trained, last.formatDay())
    else -> stringResource(R.string.training_last, best.label(exercise), last.formatDay())
}

@Composable
internal fun LastSet.label(exercise: Exercise): String = historySetValue(weightKg, reps, durationSeconds, exercise.trackingType, exercise.effectiveLoadMode).let {
    if (exercise.isUnilateral) stringResource(R.string.training_per_side, it) else it }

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
    val found = variation?.let { key -> remember(base, own, key) { VariationOptions(base, own).find(key) } }?.label(base)
    val group = (base.mainGroup ?: own.firstOrNull()?.mainGroup)?.label()
    val last = own.mapNotNull { library.training[it.id]?.last }.maxOrNull()
    val details = listOfNotNull(group, if (saved > 0) pluralStringResource(R.plurals.base_saved_variations, saved, saved) else null,
        last?.let { stringResource(R.string.base_trained_on, it.formatDay()) }).joinToString(" · ")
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

/** "Baixa · Aberta · Supinada · Polia · Unilateral". */
@Composable
internal fun VariationForm.label(base: ExerciseBase?): String = listOfNotNull(if (base == null) type.name else base.typeLabel(type, traits), details().ifEmpty { null }).joinToString(" · ")

/** O que diferencia a variação além do tipo. */
@Composable
internal fun VariationForm.details(): String = variationLabel(traits, equipment, execution.isUnilateral, execution.isAlternating)

/** Numa lista de variações do mesmo pai; sem nada que a diferencie, vale o nome. */
@Composable
internal fun Exercise.labelInBase(base: ExerciseBase?): String = VariationOptions.formOf(this).label(base).ifEmpty { name }

internal fun Execution.labelRes(): Int = when (this) {
    Execution.BILATERAL -> R.string.exercise_bilateral
    Execution.UNILATERAL -> R.string.exercise_unilateral
    Execution.ALTERNATING -> R.string.exercise_alternating
}

/** Uma decisão por vez: primeiro qual variação e, na segunda etapa, a meta. Sem meta a pedir, a primeira já confirma. */
@Composable
private fun VariationSheet(picker: ExercisePicker, selection: VariationSelection, direct: Boolean, options: VariationOptions, library: ExerciseLibrary,
    rules: PickerRules, busy: Boolean, onConfirm: () -> Unit) {
    val form = selection.form(options)
    val resolved = remember(options, form) { options.resolve(form) }
    val problem = selection.problem(resolved, rules)
    // Na atual, a única mudança possível é a participação.
    val onlyMuscles = resolved.existing != null && resolved.existing.id == rules.replacedExerciseId && selection.newMuscles(resolved) != null
    val confirmLabel = if (onlyMuscles) R.string.picker_save_participation else rules.confirmLabel()
    val asksTarget = rules.asksTarget(resolved.trackingType)
    // Um impedimento da variação é explicado na primeira etapa.
    val onTarget = selection.onTarget && asksTarget && problem == null
    val name = resolved.existing?.name ?: resolved.catalog?.name ?: options.base.suggestName(VariationDraft("", resolved.form.type,
        resolved.form.equipment, resolved.form.execution.isUnilateral, resolved.form.execution.isAlternating, traits = resolved.form.traits))
    // A rolagem e o que foi aberto na primeira etapa continuam lá ao voltar da meta.
    val steps = rememberSaveableStateHolder()
    val leaveLabel = stringResource(if (rules.replacedName == null) R.string.picker_back else R.string.ui_fechar)
    LogGymSheet({ if (!busy) picker.leave() }, Modifier.testTag("variation-sheet"), onBack = if (onTarget) ({ if (!busy) picker.back() }) else null) {
        if (onTarget) LogGymSheetHeader(stringResource(R.string.picker_target), leaveLabel, picker::leave, enabled = !busy, subtitle = name,
            backLabel = stringResource(R.string.picker_back_to_variation), onBack = picker::back)
        else LogGymSheetHeader(if (direct) stringResource(R.string.replace_variation_menu) else options.base.name, leaveLabel, picker::leave, enabled = !busy,
            subtitle = if (direct) options.base.name else rules.replacedName?.let { stringResource(R.string.picker_replacing, it) })
        if (onTarget) TargetStep(selection.target, selection.targetError, { transform -> picker.change { it.copy(target = transform(it.target), targetError = null) } },
            rules.confirmLabel(), "variation-confirm", !busy, Modifier.weight(1f, fill = false), onConfirm = onConfirm)
        else {
            val space = Modifier.weight(1f, fill = false)
            // Com letra grande, o resumo fixo tomaria o lugar das opções: nesse caso ele rola junto.
            val pinned = LocalConfiguration.current.let { it.screenHeightDp / it.fontScale } >= PINNED_STATUS_HEIGHT
            val status: @Composable () -> Unit = { VariationStatus(resolved, options, library, problem, onlyMuscles) }
            steps.SaveableStateProvider("variation") {
                VariationStep(picker, selection, form, resolved, options, library, rules, direct, status.takeUnless { pinned }, space)
            }
            if (pinned) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, top = LogGymSpacing.small)) { status() }
            }
        }
        if (!onTarget) StepButton(if (asksTarget) R.string.picker_next else confirmLabel, if (asksTarget) "variation-next" else "variation-confirm",
            enabled = !busy && problem == null, if (asksTarget) picker::toTarget else onConfirm)
    }
}

private fun PickerRules.confirmLabel() = if (replacedName == null) R.string.picker_add else R.string.picker_replace

@Composable
private fun StepButton(label: Int, tag: String, enabled: Boolean, onClick: () -> Unit) =
    Button(onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small)
        .heightIn(min = 48.dp).testTag(tag)) { Text(stringResource(label)) }

/** Abaixo desta altura útil, em dp de texto, o resumo da escolha rola com o conteúdo. */
private const val PINNED_STATUS_HEIGHT = 520f

@Composable
private fun VariationStep(picker: ExercisePicker, selection: VariationSelection, form: VariationForm, resolved: ResolvedVariation, options: VariationOptions,
    library: ExerciseLibrary, rules: PickerRules, direct: Boolean, status: (@Composable () -> Unit)?, modifier: Modifier) {
    fun choose(next: VariationForm) = picker.change { it.with(next).aligned(options) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.screen)) {
        listOfNotNull(options.base.note, resolved.existing?.userNote).takeIf { it.isNotEmpty() }?.let { ExerciseNoteText(it.joinToString(" · "), Modifier.testTag("variation-base-note")) }
        KnownVariations(options, resolved, library, rules, ::choose)
        var showForm by rememberSaveable(options.base.key) { mutableStateOf(!options.isSingle) }
        if (showForm) VariationFields(selection, form, options, resolved.trackingType, { transform -> picker.change { transform(it).aligned(options) } }, ::choose)
        else FormGroup(stringResource(R.string.exercise_section_setup)) {
            FormActionRow(stringResource(R.string.picker_other_variation), enabled = true, { showForm = true }, Modifier.testTag("variation-other"), icon = Icons.Filled.Add)
        }
        // Só faz sentido comparar com outra variação do mesmo exercício.
        val before = rules.replacedExerciseId.takeIf { direct && it != resolved.existing?.id }?.let { id -> library.exercises.firstOrNull { it.id == id } }?.muscles
        ParticipationGroup(selection, resolved, before, { options.traitOptions(form, it) },
            { trait -> picker.change { it.copy(traits = form.traits.with(trait.kind, trait).encode()) } }) { transform ->
            picker.change { it.copy(muscles = transform(it.muscles ?: EditedMuscles.from(resolved.muscles).copy(exerciseId = resolved.existing?.id))) }
        }
        OptionalFields(selection, resolved, picker)
        status?.invoke()
    }
}

private const val KNOWN_VARIATIONS = 4

/** A atual no topo e, depois, as já treinadas ou salvas do mesmo exercício, com a última carga. Tocar preenche o ajuste. */
@Composable
private fun KnownVariations(options: VariationOptions, resolved: ResolvedVariation, library: ExerciseLibrary, rules: PickerRules, onChoose: (VariationForm) -> Unit) {
    val known = remember(options, library, rules.replacedExerciseId) {
        library.byLastTrained { it.baseKey == options.base.key && (it.inLibrary || it.id in library.training || it.id == rules.replacedExerciseId) }
            .sortedBy { it.id != rules.replacedExerciseId }
    }
    if (known.isEmpty()) return
    var all by rememberSaveable(options.base.key) { mutableStateOf(false) }
    FormGroup(stringResource(R.string.picker_your_variations)) {
        Column(Modifier.selectableGroup()) {
            known.take(if (all) known.size else KNOWN_VARIATIONS).forEach { exercise ->
                val selected = resolved.existing?.id == exercise.id
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected, role = Role.RadioButton) { onChoose(VariationOptions.formOf(exercise)) }
                    .testTag("saved-variation-${exercise.id}").padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.extraSmall), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                    RadioButton(selected, onClick = null)
                    Column(Modifier.weight(1f)) {
                        Text(exercise.labelInBase(options.base), style = MaterialTheme.typography.bodyLarge)
                        val training = library.training[exercise.id].label(exercise)
                        FormHelp(if (exercise.id == rules.replacedExerciseId) stringResource(R.string.picker_current_row, training) else training)
                    }
                }
            }
        }
        if (!all && known.size > KNOWN_VARIATIONS) FormActionRow(stringResource(R.string.picker_all_variations, known.size), enabled = true, { all = true }, Modifier.testTag("saved-variations-all"),
            icon = Icons.Filled.KeyboardArrowDown)
    }
}

/** Movimento, equipamento, características e execução, nas mesmas linhas do cadastro. */
@Composable
private fun VariationFields(selection: VariationSelection, form: VariationForm, options: VariationOptions, trackingType: TrackingType,
    onChange: ((VariationSelection) -> VariationSelection) -> Unit, onChoose: (VariationForm) -> Unit) {
    val title = stringResource(R.string.exercise_section_setup)
    FormGroup(title, action = { InfoTip(title, stringResource(R.string.picker_type_info)) }) {
        TypeRows(options, form, selection.newType, enabled = true, "variation-type", onNewType = { text -> onChange { it.copy(newType = text) } },
            onMovement = { onChoose(options.withMovement(form, it)) }, onPlace = { movement, place -> onChoose(options.withPlace(form, movement, place)) })
        val equipments = options.equipments(form)
        EquipmentRow(form.equipment, equipments.filterNotNull(), allowsNone = null in equipments || form.equipment == null, loaded = trackingType == TrackingType.WEIGHT_REPS,
            bilateral = form.execution == Execution.BILATERAL, "variation") { equipment -> onChange { it.with(options.withEquipment(it.form(options), equipment)).copy(newType = it.newType) } }
        TraitRows(form.traits, options.traitKinds(form), options.mainTraitKinds(form), "variation", { options.traitOptions(form, it) },
            remember(options, form) { options.resolve(form).suggestion?.presumed.orEmpty() }) { traits -> onChange { it.copy(traits = traits.encode()) } }
        ExecutionRow(form.execution, "variation") { execution -> onChange { it.with(options.withExecution(it.form(options), execution)).copy(newType = it.newType) } }
    }
}

/** O nome do que será usado e se já tem histórico, ou o que falta para continuar. As opções em si estão logo acima. */
@Composable
private fun VariationStatus(resolved: ResolvedVariation, options: VariationOptions, library: ExerciseLibrary, problem: PickProblem?, onlyMuscles: Boolean) =
    Column(Modifier.fillMaxWidth().testTag("variation-status-block").semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        val existing = resolved.existing
        Text(existing?.title ?: resolved.catalog?.info?.title ?: options.base.titleOf(resolved.form.type, resolved.form.traits), Modifier.testTag("variation-name"),
            style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val training = existing?.let { library.training[it.id] }
        val message = problem?.message()
        Text(when {
            message != null -> stringResource(message)
            onlyMuscles -> stringResource(R.string.picker_only_participation)
            training != null -> stringResource(R.string.picker_already_trained, training.label(existing))
            existing != null -> stringResource(R.string.picker_never_trained)
            else -> stringResource(R.string.picker_new_variation)
        }, Modifier.testTag("variation-status"), style = MaterialTheme.typography.bodyMedium,
            // Abrir na atual não é um erro, só ainda não há troca a fazer.
            color = if (message == null || problem == PickProblem.CURRENT) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
    }

private fun PickProblem.message(): Int? = when (this) {
    PickProblem.BLANK_TYPE -> R.string.picker_blank_type
    PickProblem.INVALID_MUSCLES -> R.string.picker_invalid_participation
    PickProblem.CURRENT -> R.string.picker_current
    PickProblem.ALREADY_THERE -> R.string.picker_already_there
    PickProblem.OTHER_TRACKING -> R.string.picker_other_tracking
}

/** Só para o que ainda não está na biblioteca: guardar para as próximas vezes e, numa variação nova, uma observação. */
@Composable
private fun OptionalFields(selection: VariationSelection, resolved: ResolvedVariation, picker: ExercisePicker) {
    if (resolved.existing?.inLibrary == true) return
    var noting by rememberSaveable { mutableStateOf(selection.note.isNotEmpty()) }
    FormGroup(stringResource(R.string.picker_optional)) {
        FormSwitchRow(stringResource(R.string.picker_save), stringResource(R.string.picker_save_hint), selection.save, enabled = true, "variation-save") { save -> picker.change { it.copy(save = save) } }
        if (resolved.existing != null) return@FormGroup
        if (noting || selection.note.isNotEmpty()) UserNoteField(selection.note, { note -> picker.change { it.copy(note = note) } }, "variation-note",
            Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small))
        else FormActionRow(stringResource(R.string.user_note_add), enabled = true, { noting = true }, Modifier.testTag("variation-note-add"), icon = Icons.Filled.Add)
    }
}
