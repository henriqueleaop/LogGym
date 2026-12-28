package com.loggym.ui.plans

import com.loggym.ui.components.EmptyScreen
import com.loggym.ui.components.EmptyArt
import com.loggym.ui.components.EmptyAction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.ui.components.LogGymSheet
import com.loggym.ui.components.LogGymSheetHeader
import com.loggym.ui.components.PlanTemplateChoice
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.ui.res.stringResource
import com.loggym.ui.components.NameDialog
import com.loggym.ui.navigation.RootNavigationLock

import com.loggym.ui.components.LoadError
import com.loggym.ui.components.OperationError
import com.loggym.R
import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.components.LoadingState
import com.loggym.ui.exercises.ExerciseLibraryContent
import com.loggym.ui.exercises.ExerciseLibraryViewModel
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.domain.model.PlanSummary
import com.loggym.domain.model.PlanTemplate

internal enum class PlansSection { PLANS, EXERCISES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    onOpenPlan: (Long) -> Unit,
    onCreateExercise: () -> Unit = {},
    onOpenBase: (String, Long?) -> Unit = { _, _ -> },
    onManageGroups: () -> Unit = {},
    openPlansSignal: Int = 0,
    viewModel: PlansViewModel = hiltViewModel(),
    exerciseViewModel: ExerciseLibraryViewModel = hiltViewModel(),
) {
    val resources = LocalResources.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val operationFailed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()


    var section by rememberSaveable { mutableStateOf(PlansSection.PLANS) }
    var handledOpenPlansSignal by rememberSaveable { mutableIntStateOf(openPlansSignal) }
    LaunchedEffect(openPlansSignal) {
        if (openPlansSignal != handledOpenPlansSignal) {
            handledOpenPlansSignal = openPlansSignal
            section = PlansSection.PLANS
        }
    }
    val plansListState = rememberLazyListState()
    val exercisesListState = rememberLazyListState()

    val hasActiveWorkOrDialog = busy || dialog != null
    // Bloqueia apenas enquanto há trabalho, diálogo ou erro visível na sub-aba atual.
    RootNavigationLock(hasActiveWorkOrDialog || (section == PlansSection.PLANS && operationFailed))

    fun selectSection(target: PlansSection) {
        if (target == section || hasActiveWorkOrDialog) return
        if (section == PlansSection.PLANS && operationFailed) viewModel.dismissError()
        section = target
    }

    val noPlans = section == PlansSection.PLANS && !state.isLoading && !state.failed && state.plans.isEmpty()
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(resources.getString(R.string.ui_planos)) },
                    actions = {
                        // Rótulo curto: com fonte grande, o completo espremia o título até quebrar letra a letra.
                        val manageGroups = resources.getString(R.string.muscle_groups_title)
                        if (section == PlansSection.EXERCISES) TextButton(onClick = onManageGroups, enabled = !hasActiveWorkOrDialog,
                            modifier = Modifier.testTag("muscle-groups-open").semantics { contentDescription = manageGroups }) { Text(resources.getString(R.string.muscle_groups_short)) }
                    },
                )
                PrimaryTabRow(
                    selectedTabIndex = section.ordinal,
                    containerColor = MaterialTheme.colorScheme.background,
                ) {
                    Tab(
                        selected = section == PlansSection.PLANS,
                        enabled = !hasActiveWorkOrDialog,
                        onClick = { selectSection(PlansSection.PLANS) },
                        text = { Text(resources.getString(R.string.ui_planos)) },
                        modifier = Modifier.testTag("plans-subtab-plans"),
                    )
                    Tab(
                        selected = section == PlansSection.EXERCISES,
                        enabled = !hasActiveWorkOrDialog,
                        onClick = { selectSection(PlansSection.EXERCISES) },
                        text = { Text(resources.getString(R.string.ui_exercicios)) },
                        modifier = Modifier.testTag("plans-subtab-exercises"),
                    )
                }
            }
        },
        floatingActionButton = {
            val fabLabel = resources.getString(
                if (section == PlansSection.PLANS) R.string.ui_novo_plano else R.string.ui_novo_exercicio,
            )
            // Sem planos, a própria tela traz a ação.
            if (!noPlans) ExtendedFloatingActionButton(
                onClick = {
                    if (section == PlansSection.PLANS) viewModel.openCreatePlan() else onCreateExercise()
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(fabLabel) },
                // O FAB estendido limpa a semântica do rótulo; sem isto o leitor de tela não anuncia a ação.
                modifier = Modifier.semantics { contentDescription = fabLabel },
            )
        },
    ) { padding ->
        when (section) {
            PlansSection.PLANS -> if (noPlans) EmptyScreen(EmptyArt.PLANS, stringResource(R.string.plans_empty_title), stringResource(R.string.plans_empty), Modifier.padding(padding),
                EmptyAction(stringResource(R.string.ui_novo_plano), onClick = viewModel::openCreatePlan),
                EmptyAction(stringResource(R.string.ui_usar_um_plano_pronto), onClick = viewModel::openTemplates))
            else LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .testTag("plans-list"),
                state = plansListState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
            ) {
                if (operationFailed) item { OperationError(viewModel::dismissError) }
                if (state.isLoading) item { LoadingState() }
                if (state.failed) item { LoadError(viewModel::retry) }
                item(key = "templates") {
                    OutlinedButton(onClick = viewModel::openTemplates, modifier = Modifier.fillMaxWidth()) {
                        Text(resources.getString(R.string.ui_usar_um_plano_pronto))
                    }
                }
                items(state.plans, key = { it.id }) { plan ->
                    PlanCard(
                        plan = plan,
                        onOpen = { onOpenPlan(plan.id) },
                        onActivate = { viewModel.activate(plan.id) },
                        onDelete = { viewModel.requestDelete(plan) },
                    )
                }
            }

            PlansSection.EXERCISES -> ExerciseLibraryContent(
                viewModel = exerciseViewModel,
                listState = exercisesListState,
                onOpenBase = onOpenBase,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        }
    }

    when (val current = dialog) {
        is PlansDialog.CreatePlan -> NameDialog(
            title = resources.getString(R.string.ui_novo_plano),
            label = resources.getString(R.string.ui_nome_do_plano),
            name = current.name,
            showBlankError = current.showBlankError,
            onNameChange = viewModel::onPlanNameChange,
            onConfirm = { viewModel.createPlan(onCreated = onOpenPlan) },
            onDismiss = viewModel::dismissDialog,
            confirmLabel = resources.getString(R.string.ui_criar),
        )
        PlansDialog.ChooseTemplate -> ChooseTemplateSheet(viewModel.templates, enabled = !busy, onUse = viewModel::createFromTemplate, onDismiss = viewModel::dismissDialog)
        is PlansDialog.AskActivate -> LogGymDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = resources.getString(R.string.ui_plano_criado),
            confirmButton = { DialogAction(resources.getString(R.string.ui_ativar), { viewModel.activate(current.planId) }) },
            dismissButton = { DialogAction(resources.getString(R.string.ui_agora_nao), viewModel::dismissDialog) },
        ) {
            Text(resources.getString(R.string.ui_ativar_agora_o_plano_ativo_e_o_usado_para_iniciar_treinos))
        }
        is PlansDialog.ConfirmDelete -> LogGymDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = resources.getString(R.string.ui_excluir_1_s, current.plan.name),
            confirmButton = { DialogAction(resources.getString(R.string.ui_excluir), viewModel::confirmDelete, destructive = true) },
            dismissButton = { DialogAction(resources.getString(R.string.ui_cancelar), viewModel::dismissDialog) },
        ) {
            val activeWarning = if (current.plan.isActive) {
                resources.getString(R.string.ui_este_e_o_plano_ativo_voce_ficara_sem_plano_ativo_ate_escolher_outro)
            } else {
                ""
            }
            Text(resources.getString(R.string.ui_1_sos_treinos_ja_registrados_no_historico_nao_mudam, activeWarning))
        }
        null -> Unit
    }
}

/** RF-30: o plano ativo é destacado. */
@Composable
private fun PlanCard(plan: PlanSummary, onOpen: () -> Unit, onActivate: () -> Unit, onDelete: () -> Unit) {
    val resources = LocalResources.current
    var menuOpen by remember { mutableStateOf(false) }
    ElevatedCard(modifier = Modifier.fillMaxWidth(), colors = com.loggym.ui.components.LogGymCardDefaults.colors(plan.isActive),
        elevation = com.loggym.ui.components.LogGymCardDefaults.elevation()) {
        ListItem(
            headlineContent = { Text(plan.name) },
            supportingContent = { if (plan.isActive) Text(resources.getString(R.string.ui_plano_ativo)) },
            colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
            trailingContent = {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = resources.getString(R.string.ui_acoes_do_plano_1_s, plan.name))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (!plan.isActive) {
                        DropdownMenuItem(
                            text = { Text(resources.getString(R.string.ui_ativar)) },
                            onClick = {
                                menuOpen = false
                                onActivate()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(resources.getString(R.string.ui_excluir)) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            },
            modifier = Modifier.clickable(onClick = onOpen),
        )
    }
}

/** RF-146: a mesma escolha das boas-vindas; o plano só é criado pelo botão. */
@Composable
private fun ChooseTemplateSheet(templates: List<PlanTemplate>, enabled: Boolean, onUse: (String) -> Unit, onDismiss: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(templates.first().key) }
    LogGymSheet(onDismiss) {
        LogGymSheetHeader(stringResource(R.string.ui_planos_prontos), stringResource(R.string.sheet_close), onDismiss)
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(LogGymSpacing.screen)) {
            PlanTemplateChoice(templates, selected, enabled) { selected = it }
        }
        Button({ onUse(selected) }, Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).heightIn(min = 48.dp)
            .testTag("plan-template-use"), enabled = enabled) { Text(stringResource(R.string.onboarding_use_plan)) }
    }
}
