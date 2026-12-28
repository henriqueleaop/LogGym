package com.loggym.ui.exercises.picker

import androidx.compose.material.icons.filled.Add
import com.loggym.ui.util.historySetValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.filled.Clear
import com.loggym.ui.util.sortedByLabel
import com.loggym.ui.components.SupportedField
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.Movement
import com.loggym.domain.logic.ResolvedVariation
import com.loggym.domain.logic.VariationForm
import com.loggym.domain.logic.VariationNames
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.*
import com.loggym.ui.components.*
import com.loggym.ui.exercises.MuscleFields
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
        MuscleGroupFilterRow(group, picker::onGroup, used, PaddingValues(horizontal = LogGymSpacing.screen))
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
internal fun LastSet.label(exercise: Exercise): String = historySetValue(weightKg, reps, durationSeconds, exercise.trackingType).let {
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
    val found = variation?.let { key -> remember(base, own, key) { VariationOptions(base, own).find(key) } }?.label()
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
internal fun VariationForm.label(): String = listOfNotNull(type.name, details().ifEmpty { null }).joinToString(" · ")

/** O que diferencia a variação além do tipo. */
@Composable
internal fun VariationForm.details(): String = variationLabel(traits, equipment, execution.isUnilateral, execution.isAlternating)

/** Numa lista de variações do mesmo pai; sem nada que a diferencie, vale o nome. */
@Composable
internal fun Exercise.labelInBase(): String = VariationOptions.formOf(this).label().ifEmpty { name }

internal fun Execution.labelRes(): Int = when (this) {
    Execution.BILATERAL -> R.string.exercise_bilateral
    Execution.UNILATERAL -> R.string.exercise_unilateral
    Execution.ALTERNATING -> R.string.exercise_alternating
}

/**
 * Uma decisão por vez: primeiro qual variação e, na segunda etapa, a meta. Sem meta a pedir, a primeira já confirma. O que é
 * explicação fica no "i" do assunto, e o que quase nunca muda fica em "Mais detalhes".
 */
@Composable
private fun VariationSheet(picker: ExercisePicker, selection: VariationSelection, direct: Boolean, options: VariationOptions, library: ExerciseLibrary,
    rules: PickerRules, busy: Boolean, onConfirm: () -> Unit) {
    val form = selection.form(options)
    val resolved = remember(options, form) { options.resolve(form) }
    val problem = selection.problem(resolved, rules)
    val asksTarget = rules.asksTarget(resolved.trackingType)
    // Um impedimento da variação é explicado na primeira etapa.
    val onTarget = selection.onTarget && asksTarget && problem == null
    val name = resolved.existing?.name ?: resolved.catalog?.name ?: VariationNames.suggest(options.base.name, VariationDraft("", resolved.form.type,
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
            rules.confirmLabel(), "variation-confirm", !busy, Modifier.weight(1f, fill = false), onConfirm)
        else {
            val space = Modifier.weight(1f, fill = false)
            // Com letra grande, o resumo fixo tomaria o lugar das opções: nesse caso ele rola junto.
            val pinned = LocalConfiguration.current.let { it.screenHeightDp / it.fontScale } >= PINNED_STATUS_HEIGHT
            val status: @Composable () -> Unit = { VariationStatus(resolved, options, library, problem) }
            steps.SaveableStateProvider("variation") {
                VariationStep(picker, selection, form, resolved, options, library, rules, keepsTarget = rules.withTarget && !asksTarget, status.takeUnless { pinned }, space)
            }
            if (pinned) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, top = LogGymSpacing.small)) { status() }
            }
        }
        if (!onTarget) StepButton(if (asksTarget) R.string.picker_next else rules.confirmLabel(), if (asksTarget) "variation-next" else "variation-confirm",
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
    library: ExerciseLibrary, rules: PickerRules, keepsTarget: Boolean, status: (@Composable () -> Unit)?, modifier: Modifier) {
    fun choose(next: VariationForm) = picker.change { it.with(next).aligned(options) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        ExerciseNoteText(options.base.note, Modifier.testTag("variation-base-note"))
        KnownVariations(options, resolved, library, rules, ::choose)
        var showForm by rememberSaveable(options.base.key) { mutableStateOf(!options.isSingle) }
        if (showForm) {
            if (rules.replacedExerciseId != null || options.own.isNotEmpty()) Text(stringResource(R.string.picker_adjust), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            VariationFields(selection, form, options, resolved.trackingType, { transform -> picker.change { transform(it).aligned(options) } }, ::choose)
        } else TextButton(onClick = { showForm = true }, contentPadding = PaddingValues(vertical = 8.dp), modifier = Modifier.testTag("variation-other")) {
            Text(stringResource(R.string.picker_other_variation))
        }
        if (keepsTarget) Hint(stringResource(R.string.picker_target_kept))
        Column {
            if (resolved.existing?.inLibrary != true) SaveSwitch(selection.save) { save -> picker.change { it.copy(save = save) } }
            VariationDetails(selection, resolved, { muscles -> picker.change { it.copy(muscles = muscles) } }) { note -> picker.change { it.copy(note = note) } }
        }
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
    Column(Modifier.selectableGroup()) {
        Text(stringResource(R.string.picker_your_variations), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        known.take(if (all) known.size else KNOWN_VARIATIONS).forEach { exercise ->
            val selected = resolved.existing?.id == exercise.id
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected, role = Role.RadioButton) { onChoose(VariationOptions.formOf(exercise)) }
                .testTag("saved-variation-${exercise.id}").padding(vertical = LogGymSpacing.extraSmall), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                RadioButton(selected, onClick = null)
                Column(Modifier.weight(1f)) {
                    Text(exercise.labelInBase(), style = MaterialTheme.typography.bodyLarge)
                    val training = library.training[exercise.id].label(exercise)
                    Text(if (exercise.id == rules.replacedExerciseId) stringResource(R.string.picker_current_row, training) else training,
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (!all && known.size > KNOWN_VARIATIONS) TextButton({ all = true }, Modifier.testTag("saved-variations-all"), contentPadding = PaddingValues(vertical = 8.dp)) {
            Text(stringResource(R.string.picker_all_variations, known.size))
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Movimentos do pai; "Nova" abre o campo para um nome livre ([newType]), e nulo desiste dele. */
@Composable
private fun TypeChoice(options: VariationOptions, form: VariationForm, newType: String?, onChoose: (VariationForm) -> Unit, onNewType: (String?) -> Unit) = Column {
    val movements = remember(options, form.type, newType == null) { options.movements(form.type.takeIf { newType == null }) }
    // No menu, "Nova" é a última opção dele; nas caixinhas, fica no título.
    val inMenu = movements.size > MAX_TYPE_CHIPS
    ChoiceHeader(R.string.picker_type, if (newType != null) R.string.ui_cancelar else if (inMenu) null else R.string.picker_new_type, "variation-type-new",
        info = stringResource(R.string.picker_type_info), actionIcon = Icons.Filled.Add.takeIf { newType == null }) { onNewType(if (newType == null) "" else null) }
    // Uma parede de opções esconderia o equipamento e a execução: com muitos movimentos, um menu com o atual à vista.
    if (inMenu) { if (newType == null) TypeMenu(movements, form.type, onNew = { onNewType("") }) { onChoose(options.withMovement(form, it)) } }
    else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        movements.forEach { movement ->
            val current = newType == null && form.type in movement
            ChoiceChip(current, { if (!current) onChoose(options.withMovement(form, movement)) },
                label = { Text(movement.name ?: stringResource(R.string.picker_standard_type)) }, modifier = Modifier.testTag("variation-type-${movement.id}"))
        }
    }
    if (newType != null) SupportedField(stringResource(R.string.picker_new_type_hint)) {
        NameField(newType, { onNewType(it.take(VariationType.MAX_LENGTH)) }, Modifier.testTag("variation-type-name"), label = stringResource(R.string.picker_new_type_name))
    }
}

private const val MAX_TYPE_CHIPS = 12

/** Onde o movimento é feito: só no que tem mais de uma opção. */
@Composable
private fun DetailChoice(options: VariationOptions, form: VariationForm, onChoose: (VariationForm) -> Unit) {
    val movement = remember(options, form.type) { options.movementOf(form.type) }
    if (movement.types.size < 2) return
    Choice(R.string.detail_support) {
        movement.types.sortedByLabel { options.detailOf(it)?.name ?: it.name.orEmpty() }.forEach { type ->
            ChoiceChip(type.id == form.type.id, { onChoose(options.withDetail(form, type)) },
                label = { Text(options.detailOf(type)?.name ?: type.name.orEmpty()) }, modifier = Modifier.testTag("variation-detail-${type.id}"))
        }
    }
}

@Composable
private fun TypeMenu(movements: List<Movement>, selected: VariationType, onNew: () -> Unit, onSelect: (Movement) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val standard = stringResource(R.string.picker_standard_type)
    val title = stringResource(R.string.picker_type)
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("variation-type-menu")
            .semantics { role = Role.DropdownList; contentDescription = title }, shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = LogGymSpacing.medium, vertical = LogGymSpacing.small)) {
            Text(movements.first { selected in it }.name ?: standard, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
        }
        DropdownMenu(open, { open = false }) {
            movements.forEach { movement ->
                val current = selected in movement
                DropdownMenuItem({ Text(movement.name ?: standard) }, { open = false; if (!current) onSelect(movement) },
                    Modifier.testTag("variation-type-${movement.id}").semantics { this.selected = current },
                    trailingIcon = if (current) ({ Icon(Icons.Filled.Check, contentDescription = null) }) else null)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DropdownMenuItem({ Text(stringResource(R.string.picker_new_type)) }, { open = false; onNew() }, Modifier.testTag("variation-type-new"),
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) })
        }
    }
}

/** Movimento, equipamento, características e execução; do equipamento aparecem os comuns, com o resto em "Ver todos". */
@Composable
private fun VariationFields(selection: VariationSelection, form: VariationForm, options: VariationOptions, trackingType: TrackingType,
    onChange: ((VariationSelection) -> VariationSelection) -> Unit, onChoose: (VariationForm) -> Unit) {
    TypeChoice(options, form, selection.newType, onChoose) { text -> onChange { it.copy(newType = text) } }
    if (selection.newType == null) DetailChoice(options, form, onChoose)
    EquipmentChoice(form.equipment, options.equipments(form.type), "variation-equipment", loaded = trackingType == TrackingType.WEIGHT_REPS,
        bilateral = form.execution == Execution.BILATERAL) { equipment ->
        onChange { it.with(options.withEquipment(it.form(options), equipment)).copy(newType = it.newType) }
    }
    TraitChoice(options, form) { traits -> onChange { it.copy(traits = traits.encode()) } }
    Choice(R.string.exercise_execution) {
        Execution.entries.forEach { execution ->
            ChoiceChip(execution == form.execution, { onChange { it.copy(execution = execution) } }, label = { Text(stringResource(execution.labelRes())) },
                modifier = Modifier.testTag("variation-execution-${execution.name.lowercase()}"))
        }
    }
}

/** O que será adicionado e se tem histórico: sempre à vista, porque muda a cada opção tocada. */
@Composable
private fun VariationStatus(resolved: ResolvedVariation, options: VariationOptions, library: ExerciseLibrary, problem: PickProblem?) {
    val existing = resolved.existing
    val title = existing?.title ?: resolved.catalog?.info?.title ?: options.base.titleOf(resolved.form.type)
    Column(Modifier.fillMaxWidth().testTag("variation-status-block").semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(title, Modifier.testTag("variation-name"), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val details = resolved.form.details()
        if (details.isNotEmpty()) Text(details, Modifier.testTag("variation-summary"), style = MaterialTheme.typography.bodyMedium)
        val training = existing?.let { library.training[it.id] }
        Text(when {
            training != null -> stringResource(R.string.picker_already_trained, training.label(existing))
            existing != null -> stringResource(R.string.picker_never_trained)
            else -> stringResource(R.string.picker_new_variation)
        }, Modifier.testTag("variation-status"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        problem?.message()?.let { Text(stringResource(it), Modifier.testTag("variation-problem"), style = MaterialTheme.typography.bodyMedium,
            // Abrir na atual não é um erro, só ainda não há troca a fazer.
            color = if (it == R.string.picker_current) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error) }
        ExerciseNoteText(existing?.userNote, Modifier.testTag("variation-note-saved"))
    }
}

@Composable
private fun SaveSwitch(save: Boolean, onSave: (Boolean) -> Unit) = InfoSwitchRow(stringResource(R.string.picker_save), stringResource(R.string.picker_save_hint), save, "variation-save", onSave)

private fun PickProblem.message(): Int? = when (this) {
    PickProblem.BLANK_TYPE, PickProblem.INVALID_MUSCLES -> null
    PickProblem.CURRENT -> R.string.picker_current
    PickProblem.ALREADY_THERE -> R.string.picker_already_there
    PickProblem.OTHER_TRACKING -> R.string.picker_other_tracking
}

/** Participação muscular e observação, que quase nunca mudam ao montar o treino. Um fator inválido impede continuar, então fica à vista. */
@Composable
private fun VariationDetails(selection: VariationSelection, resolved: ResolvedVariation, onMuscles: (EditedMuscles) -> Unit, onNote: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(selection.muscles != null || selection.note.isNotEmpty()) }
    val shown = open || (resolved.existing == null && selection.muscles?.toEditor()?.hasInvalidFactor == true)
    val state = stringResource(if (shown) R.string.family_expanded else R.string.family_collapsed)
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { open = !shown }.semantics { stateDescription = state }.testTag("variation-details"),
        verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.picker_details), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Icon(if (shown) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (!shown) return
    ParticipationSection(selection, resolved, onMuscles)
    if (resolved.existing == null) UserNoteField(selection.note, onNote, "variation-note", Modifier.padding(top = LogGymSpacing.small))
}

/** Só uma variação nova é editada aqui: mudar uma existente mexeria nas estatísticas dela. */
@Composable
private fun ParticipationSection(selection: VariationSelection, resolved: ResolvedVariation, onChange: (EditedMuscles) -> Unit) {
    val editor = selection.muscles?.toEditor()
    var editing by rememberSaveable { mutableStateOf(false) }
    val canEdit = resolved.existing == null
    val title = stringResource(R.string.picker_participation)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge)
                if (!canEdit) InfoTip(title, stringResource(R.string.picker_participation_locked))
            }
            Text((editor?.takeUnless { it.hasInvalidFactor }?.toMuscles() ?: resolved.muscles).factorLabels().ifEmpty { stringResource(R.string.picker_no_participation) },
                Modifier.testTag("variation-muscles"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
