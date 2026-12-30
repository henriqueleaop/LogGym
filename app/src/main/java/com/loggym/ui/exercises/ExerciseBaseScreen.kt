package com.loggym.ui.exercises

import com.loggym.domain.logic.sortedByLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.CatalogVariation
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.ExerciseTraining
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType
import com.loggym.ui.components.*
import com.loggym.ui.exercises.picker.label
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import java.time.Instant

/** UX-FB-30: um exercício pai, com as variações salvas, as que ficaram fora da biblioteca e a criação de outra. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseBaseScreen(onBack: () -> Unit, onEditExercise: (Long) -> Unit, onCreateVariation: () -> Unit, onOpenStatistics: (Exercise) -> Unit,
    viewModel: ExerciseBaseViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    var historyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showOthers by rememberSaveable { mutableStateOf(false) }
    // Sem nada salvo, as comuns são o que há para ver.
    var openCommon by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val showCommon = openCommon ?: (state.saved.isEmpty() && state.others.isEmpty())
    val base = state.base
    LaunchedEffect(state.isLoading, state.failed, base == null) { if (!state.isLoading && !state.failed && base == null) onBack() }
    Scaffold(topBar = {
        TopAppBar(title = { Text(base?.name.orEmpty()) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            actions = {
                if (base?.isCustom == true) IconButton(onClick = viewModel::openRename, enabled = !busy, modifier = Modifier.testTag("base-rename")) {
                    Icon(Icons.Filled.Edit, stringResource(R.string.base_rename))
                }
            })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("exercise-base-list"), contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.screen)) {
            if (operationFailed) item(key = "error") { OperationError(viewModel::dismissError) }
            if (state.isLoading) item(key = "loading") { LoadingState() }
            if (state.failed) item(key = "failed") { LoadError(viewModel::retry) }
            if (base == null) return@LazyColumn
            item(key = "summary") {
                BaseSummary(base, base.mainGroup ?: (state.saved + state.others).firstOrNull()?.mainGroup, state.training.filterKeys { state.find(it) != null }.values.maxOfOrNull { it.last }, !busy, viewModel::openBaseNote)
            }
            item(key = "saved") {
                val create = stringResource(R.string.base_create_variation)
                FormGroup(stringResource(R.string.base_saved_title), action = {
                    TextButton(onCreateVariation, Modifier.heightIn(min = LogGymSpacing.touchTarget).testTag("base-create-variation").semantics { contentDescription = create }, enabled = !busy) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.base_create), Modifier.padding(start = LogGymSpacing.extraSmall))
                    }
                }) {
                    if (state.saved.isEmpty()) Text(stringResource(R.string.base_saved_empty), Modifier.padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.medium),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    VariationRows(state.saved, base, state.training, viewModel::openDetails)
                }
            }
            if (state.others.isNotEmpty()) item(key = "others") {
                CollapsibleCard(stringResource(R.string.base_others_title, state.others.size), stringResource(R.string.base_others_hint), showOthers, "base-others", { showOthers = !showOthers }) {
                    VariationRows(state.others, base, state.training, viewModel::openDetails)
                }
            }
            if (state.common.isNotEmpty()) item(key = "common") {
                CollapsibleCard(stringResource(R.string.base_common_title, state.common.size), stringResource(R.string.base_common_hint), showCommon, "base-common", { openCommon = !showCommon }) {
                    CommonVariations(state.common, base, !busy, viewModel::saveCommon)
                }
            }
        }
    }
    historyId?.let { id -> state.find(id)?.let { com.loggym.ui.history.ExerciseHistoryHost(it.id, it.name, it.trackingType, onClose = { historyId = null }, onOpenFull = { onOpenStatistics(it) }) } }
    // A folha continua aberta por baixo da observação.
    val details = dialog.let { (it as? ExerciseDialog.Details)?.exerciseId ?: (it as? ExerciseDialog.Note)?.exerciseId }?.let(state::find)
    if (details != null) ExerciseDetailsSheet(
        exercise = details,
        lastTrained = state.training[details.id]?.last,
        onHistory = { viewModel.dismissDialog(); historyId = details.id },
        onNote = { viewModel.openNote(details) },
        onPrefillChange = { viewModel.setPrefillOverride(details.id, it) },
        onLibraryChange = { viewModel.setInLibrary(details.id, it) },
        onEdit = { viewModel.dismissDialog(); onEditExercise(details.id) },
        onDelete = { viewModel.requestDelete(details) },
        onDismiss = viewModel::dismissDialog,
    )
    when (val current = dialog) {
        is ExerciseDialog.Details -> Unit
        is ExerciseDialog.ConfirmDelete -> ConfirmDeleteDialog(current, viewModel::confirmDelete, viewModel::dismissDialog)
        is ExerciseDialog.Note -> UserNoteDialog(
            hint = if (current.exerciseId == null) stringResource(R.string.base_note_hint, base?.name.orEmpty()) else stringResource(R.string.variation_note_hint, details?.name.orEmpty()),
            note = current.text, original = current.original, busy = busy, onChange = viewModel::onNoteChange, onSave = viewModel::saveNote, onDelete = viewModel::deleteNote, onDismiss = viewModel::dismissDialog)
        is ExerciseDialog.RenameBase -> LogGymDialog(onDismissRequest = viewModel::dismissDialog, title = stringResource(R.string.base_rename),
            confirmButton = { DialogAction(stringResource(R.string.ui_salvar), viewModel::saveBaseName, enabled = !busy) },
            dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), viewModel::dismissDialog) }, withKeyboard = true) {
            SupportedField(current.error?.let { stringResource(if (it == ExerciseDialog.RenameBase.Error.BLANK) R.string.ui_informe_um_nome else R.string.base_name_taken) }, isError = true) {
                NameField(current.name, viewModel::onBaseNameChange, Modifier.testTag("base-name"), label = stringResource(R.string.ui_nome),
                    isError = current.error != null, onDone = { if (!busy) viewModel.saveBaseName() })
            }
        }
        null -> Unit
    }
}

/** O músculo, o último treino de qualquer variação e a observação que vale para todas. */
@Composable
private fun BaseSummary(base: ExerciseBase, group: MuscleGroupId?, last: Instant?, enabled: Boolean, onNote: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
    val facts = listOfNotNull(group?.label(), last?.let { stringResource(R.string.base_last_trained, it.formatDay()) })
    if (facts.isNotEmpty()) Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val note = base.note
    if (note == null) TextButton(onNote, Modifier.heightIn(min = LogGymSpacing.touchTarget).testTag("base-note"), enabled, contentPadding = PaddingValues(end = LogGymSpacing.medium)) {
        Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.user_note_add), Modifier.padding(start = LogGymSpacing.small))
    }
    else Surface(onNote, Modifier.fillMaxWidth().testTag("base-note"), enabled, MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.heightIn(min = LogGymSpacing.touchTarget).padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.medium), Arrangement.spacedBy(LogGymSpacing.medium), Alignment.CenterVertically) {
            Text(note, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.Filled.Edit, stringResource(R.string.base_note_edit), Modifier.size(18.dp))
        }
    }
}

@Composable
private fun VariationRows(variations: List<Exercise>, base: ExerciseBase, training: Map<Long, ExerciseTraining>, onOpen: (Exercise) -> Unit) = variations.forEachIndexed { index, exercise ->
    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = LogGymSpacing.screen), color = MaterialTheme.colorScheme.outlineVariant)
    VariationRow(exercise, base, training[exercise.id]) { onOpen(exercise) }
}

/**
 * UX-FB-64: o que diferencia a variação e, à direita, a última carga. Histórico, observação, editar e excluir ficam nos detalhes, que
 * abrem com um toque na linha. Os músculos também: numa lista do mesmo exercício, quase sempre se repetem.
 */
@Composable
private fun VariationRow(exercise: Exercise, base: ExerciseBase, training: ExerciseTraining?, onOpen: () -> Unit) {
    val details = exercise.variationLabel()
    // O nome do exercício já está no topo; o que a pessoa escreveu aparece inteiro. Com um tipo só, dizer "Tradicional" em todas não ajuda.
    val name = if (exercise.shortTitle == null) exercise.name else base.typeLabel(exercise.type, exercise.traits)?.takeIf { base.types.size > 1 || details.isEmpty() } ?: details.ifEmpty { exercise.name }
    val last: @Composable (TextAlign) -> Unit = { align ->
        if (training == null) Text(stringResource(R.string.base_untrained), textAlign = align, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else {
            training.best?.let { Text(it.label(exercise), textAlign = align, style = MaterialTheme.typography.titleSmall) }
            Text(training.last.formatDay(), textAlign = align, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    // Com letra grande não há largura para duas colunas.
    val isStacked = LocalDensity.current.fontScale > 1.3f
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.exercise_details_open), role = Role.Button, onClick = onOpen).testTag("exercise-row-${exercise.id}")
        .heightIn(min = 64.dp).padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.medium), Arrangement.spacedBy(LogGymSpacing.medium), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            ExerciseNameText(name, style = MaterialTheme.typography.bodyLarge)
            if (details.isNotEmpty() && details != name) Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ExerciseNoteText(exercise.userNote)
            if (exercise.isEditedNative) Text(stringResource(R.string.exercise_native_edited), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (isStacked) Column(Modifier.padding(top = LogGymSpacing.extraSmall)) { last(TextAlign.Start) }
        }
        if (!isStacked) Column(Modifier.widthIn(max = 128.dp), horizontalAlignment = Alignment.End) { last(TextAlign.End) }
    }
}

@Composable
private fun CollapsibleCard(title: String, hint: String, isOpen: Boolean, tag: String, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val label = stringResource(if (isOpen) R.string.family_expanded else R.string.family_collapsed)
    OutlinedCard(Modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).semantics { heading(); stateDescription = label }.testTag(tag)
            .padding(LogGymSpacing.screen), Arrangement.spacedBy(LogGymSpacing.medium), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(if (isOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
        }
        if (isOpen) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.padding(vertical = LogGymSpacing.extraSmall), content = content)
        }
    }
}

/** As prontas ainda não salvas, por tipo; o "+" guarda a variação como está no catálogo. */
@Composable
private fun CommonVariations(common: List<CatalogVariation>, base: ExerciseBase, enabled: Boolean, onSave: (CatalogVariation) -> Unit) {
    val groups = common.groupBy { base.typeLabel(it.type, it.traits).orEmpty() }.toList().sortedByLabel { it.first }
    // Os músculos da maioria são ditos uma vez, no topo; o tipo ou a linha só diz os seus quando fogem deles.
    val muscles = common.associateWith { it.muscles.labels() }
    val shared = muscles.values.groupingBy { it }.eachCount().entries.maxByOrNull { it.value }?.takeIf { it.value * 2 > common.size }?.key
    if (shared != null) Text(shared, Modifier.padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, top = LogGymSpacing.medium), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    groups.forEachIndexed { index, (type, variations) ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = LogGymSpacing.screen), color = MaterialTheme.colorScheme.outlineVariant)
        if (groups.size > 1) Column(Modifier.fillMaxWidth().padding(start = LogGymSpacing.screen, end = LogGymSpacing.screen, top = LogGymSpacing.medium).semantics(mergeDescendants = true) { heading() }) {
            Text(type, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            variations.map(muscles::getValue).distinct().singleOrNull()?.takeIf { it != shared }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        val varies = variations.distinctBy(muscles::getValue).size > 1
        variations.map { it to variationLabel(it.traits, it.equipment, it.isUnilateral, it.isAlternating) }.sortedByLabel { it.second }.forEach { (variation, details) ->
            val full = listOf(type, details).filter { it.isNotEmpty() }.joinToString(" · ")
            Row(Modifier.fillMaxWidth().testTag("common-${variation.nativeKey}").padding(start = LogGymSpacing.screen, end = LogGymSpacing.small), Arrangement.spacedBy(LogGymSpacing.small), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = LogGymSpacing.small)) {
                    Text(details.ifEmpty { type }, style = MaterialTheme.typography.bodyLarge)
                    if (varies && muscles[variation] != shared) Text(muscles.getValue(variation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton({ onSave(variation) }, Modifier.size(LogGymSpacing.touchTarget), enabled) { Icon(Icons.Filled.Add, stringResource(R.string.base_common_save, full)) }
            }
        }
    }
}

/** Uma variação: o que ela é e, em linhas, o que dá para fazer com ela. */
@Composable
private fun ExerciseDetailsSheet(exercise: Exercise, lastTrained: Instant?, onHistory: () -> Unit, onNote: () -> Unit, onPrefillChange: (Boolean?) -> Unit,
    onLibraryChange: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) = LogGymSheet(onDismiss, Modifier.testTag("exercise-details")) {
    LogGymSheetHeader(exercise.name, stringResource(R.string.ui_fechar), onDismiss, subtitle = stringResource(when {
        exercise.isCustom -> R.string.ui_exercicio_personalizado
        exercise.isEditedNative -> R.string.exercise_native_edited_details
        else -> R.string.ui_exercicio_nativo
    }))
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = LogGymSpacing.small, bottom = LogGymSpacing.screen)) {
        Column(Modifier.padding(horizontal = LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            exercise.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            val muscles = exercise.muscles.factorLabels()
            if (muscles.isNotEmpty()) Fact(stringResource(R.string.ui_grupos_musculares), muscles)
            val variation = exercise.variationLabel()
            if (variation.isNotEmpty()) Fact(stringResource(R.string.exercise_details_equipment), variation)
            Fact(stringResource(R.string.exercise_details_tracking), stringResource(if (exercise.trackingType == TrackingType.TIME) R.string.ui_tempo_segundos else R.string.ui_carga_e_repeticoes))
        }
        HorizontalDivider(Modifier.padding(vertical = LogGymSpacing.small), color = MaterialTheme.colorScheme.outlineVariant)
        FormActionRow(stringResource(R.string.exercise_history_details), enabled = true, onHistory, Modifier.testTag("exercise-details-history")) {
            FormHelp(lastTrained?.let { stringResource(R.string.base_last_trained, it.formatDay()) } ?: stringResource(R.string.exercise_details_untrained))
        }
        FormActionRow(stringResource(R.string.ui_minha_observacao), enabled = true, onNote, Modifier.testTag("exercise-details-note"), icon = Icons.Filled.Edit) {
            FormHelp(exercise.userNote ?: stringResource(R.string.exercise_details_no_note))
        }
        FormDropdownRow(stringResource(R.string.exercise_prefill_title), listOf(null to stringResource(R.string.exercise_prefill_default),
            true to stringResource(R.string.exercise_prefill_always), false to stringResource(R.string.exercise_prefill_never)), exercise.prefillOverride,
            enabled = true, tag = "exercise-details-prefill", optionTag = { "exercise-prefill-${it ?: "default"}" }, onSelect = onPrefillChange)
        FormSwitchRow(stringResource(R.string.exercise_details_library), stringResource(R.string.exercise_details_library_hint), exercise.inLibrary, enabled = true,
            tag = "exercise-library-toggle", onChange = onLibraryChange)
        FilledTonalButton(onEdit, Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).heightIn(min = 48.dp).testTag("exercise-details-edit")) {
            Icon(Icons.Filled.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(LogGymSpacing.small)); Text(stringResource(R.string.ui_editar_exercicio))
        }
        // RF-19: nativos não podem ser excluídos.
        if (exercise.isCustom) FormActionRow(stringResource(R.string.exercise_details_delete), enabled = true, onDelete, Modifier.testTag("exercise-details-delete"),
            icon = Icons.Filled.Delete, destructive = true)
    }
}

@Composable
private fun Fact(label: String, value: String) = Column(Modifier.semantics(mergeDescendants = true) {}) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium)
}

/** RF-17 e RF-21: confirmação, com aviso quando o exercício está em planos. */
@Composable
private fun ConfirmDeleteDialog(
    confirm: ExerciseDialog.ConfirmDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resources = LocalResources.current
    val usage = if (confirm.planUsages == 0) "" else resources.getQuantityString(
        R.plurals.plan_usages, confirm.planUsages, confirm.planUsages)
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = resources.getString(R.string.ui_excluir_1_s, confirm.exercise.name),
        confirmButton = { DialogAction(resources.getString(R.string.ui_excluir), onConfirm, destructive = true) },
        dismissButton = { DialogAction(resources.getString(R.string.ui_cancelar), onDismiss) },
    ) {
        Text(resources.getString(R.string.ui_1_sos_treinos_ja_registrados_no_historico_nao_mudam, usage))
    }
}
