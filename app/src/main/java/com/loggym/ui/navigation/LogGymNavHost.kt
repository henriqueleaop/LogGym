package com.loggym.ui.navigation

import kotlinx.coroutines.flow.first
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavBackStackEntry
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.loggym.R
import com.loggym.domain.model.TrackingType
import com.loggym.ui.exercises.ExerciseEditorScreen
import com.loggym.ui.plans.PlanEditorViewModel
import com.loggym.ui.history.ExerciseHistoryScreen
import com.loggym.ui.history.HistoryDetailScreen
import com.loggym.ui.history.HistoryScreen
import com.loggym.ui.home.HomeScreen
import com.loggym.ui.home.HomeViewModel
import com.loggym.ui.onboarding.OnboardingScreen
import com.loggym.ui.plans.PlanEditorScreen
import com.loggym.ui.plans.PlansScreen
import com.loggym.ui.session.SessionExitOutcome
import com.loggym.ui.session.SessionScreen
import com.loggym.ui.session.SessionViewModel
import com.loggym.ui.settings.AutoBackupScreen
import com.loggym.ui.settings.SettingsScreen
import com.loggym.ui.statistics.StatisticsScreen

private const val KEY_HOME_FEEDBACK = "homeFeedbackMessage"
private const val KEY_HISTORY_DATE = "historyOpenDate"
private const val KEY_HISTORY_FEEDBACK = "historyFeedbackMessage"

@Composable
fun LogGymNavHost(
    startDestination: Any,
    navController: NavHostController = rememberNavController(),
    openSettings: Boolean = false,
    onSettingsOpened: () -> Unit = {},
    openSessionSignal: Int = 0,
    onOpenSessionHandled: () -> Unit = {},
    navigationEnabled: Boolean = true,
) {
    val current by navController.currentBackStackEntryAsState()
    val selected = TopLevelDestination.from(current?.destination)
    val locks = remember { mutableStateMapOf<String, MutableState<Boolean>>() }
    val locked = !navigationEnabled || locks[current?.id]?.value == true
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val select: (TopLevelDestination) -> Unit = { if (!locked) navController.selectRoot(it) }
    var openPlansSignal by rememberSaveable { mutableIntStateOf(0) }
    var skipRestoredFade by remember(navController) { mutableStateOf(openSettings) }
    val navigateBack: () -> Unit = { navController.popBackStack() }

    LaunchedEffect(openSettings) {
        if (openSettings) {
            skipRestoredFade = true
            navController.selectRoot(TopLevelDestination.SETTINGS)
            onSettingsOpened()
        }
    }

    LaunchedEffect(openSessionSignal, navigationEnabled) {
        if (openSessionSignal > 0 && navigationEnabled) {
            val onSession = navController.currentBackStackEntry?.destination?.hasRoute<SessionRoute>() == true
            if (!onSession) {
                if (navController.currentBackStackEntry?.destination?.hasRoute<OnboardingRoute>() != true) {
                    navController.selectRoot(TopLevelDestination.HOME)
                    navController.navigate(SessionRoute) { launchSingleTop = true }
                }
            }
            onOpenSessionHandled()
        }
    }

    LaunchedEffect(current, skipRestoredFade) {
        val entry = current
        if (skipRestoredFade && selected == TopLevelDestination.SETTINGS && entry != null) {
            entry.lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
            skipRestoredFade = false
        }
    }
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
        if (selected != null && !keyboardOpen) RootNavigationBar(selected, !locked, select)
    }) { padding ->
    NavHost(navController = navController, startDestination = startDestination,
        modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
        enterTransition = {
            if (!skipRestoredFade && TopLevelDestination.from(initialState.destination) != null &&
                TopLevelDestination.from(targetState.destination) != null &&
                TopLevelDestination.from(initialState.destination) != TopLevelDestination.from(targetState.destination))
                fadeIn(tween(120)) else EnterTransition.None
        },
        exitTransition = {
            if (!skipRestoredFade && TopLevelDestination.from(initialState.destination) != null &&
                TopLevelDestination.from(targetState.destination) != null &&
                TopLevelDestination.from(initialState.destination) != TopLevelDestination.from(targetState.destination))
                fadeOut(tween(120)) else ExitTransition.None
        },
    ) {
        composable<OnboardingRoute> {
            val goHome: () -> Unit = {
                navController.navigate(HomeRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
            }
            OnboardingScreen(
                onPlanSelected = goHome,
                onCreateCustomPlan = {
                    goHome()
                    navController.selectRoot(TopLevelDestination.PLANS)
                },
                onSkip = goHome,
            )
        }
        composable<HomeRoute> { entry -> RootEntry(entry, locks) {
            val homeViewModel = hiltViewModel<HomeViewModel>(entry)
            val lifecycle by entry.lifecycle.currentStateFlow.collectAsState()
            val pendingFeedback by entry.savedStateHandle.getStateFlow<Int?>(KEY_HOME_FEEDBACK, null).collectAsState()
            LaunchedEffect(lifecycle, pendingFeedback) {
                val messageRes = pendingFeedback
                if (lifecycle == Lifecycle.State.RESUMED && messageRes != null) {
                    entry.savedStateHandle[KEY_HOME_FEEDBACK] = null
                    homeViewModel.showMessage(messageRes)
                }
            }
            HomeScreen(
                onOpenSession = { navController.navigate(SessionRoute) },
                onOpenPlans = {
                    if (!locked) {
                        openPlansSignal++
                        navController.selectRoot(TopLevelDestination.PLANS)
                    }
                },
                onEditWorkout = { planId, workoutId ->
                    if (!locked && navController.currentBackStackEntry == entry && entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        navController.navigate(PlanEditorRoute(planId = planId, focusWorkoutId = workoutId))
                    }
                },
                viewModel = homeViewModel,
            )
        } }
        composable<PlansRoute> { entry -> RootEntry(entry, locks) {
            PlansScreen(
                onOpenPlan = { planId -> navController.navigate(PlanEditorRoute(planId)) },
                onCreateExercise = {
                    if (navController.currentBackStackEntry == entry && entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        navController.navigate(ExerciseEditorRoute())
                    }
                },
                onOpenBase = { key, exerciseId ->
                    if (navController.currentBackStackEntry == entry && entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        navController.navigate(ExerciseBaseRoute(key, exerciseId)) { launchSingleTop = true }
                    }
                },
                onManageGroups = { navController.navigate(MuscleGroupsRoute) { launchSingleTop = true } },
                openPlansSignal = openPlansSignal,
            )
        } }
        composable<StatisticsRoute> { entry -> RootEntry(entry, locks) {
            StatisticsScreen(onOpenDay = { date ->
                if (!locked && navController.currentBackStackEntry == entry) {
                    navController.openHistoryList()?.savedStateHandle?.set(KEY_HISTORY_DATE, date.toString())
                }
            }, onOpenMuscle = { group, period, version ->
                if (!locked && navController.currentBackStackEntry == entry) {
                    navController.navigate(StatisticsMuscleRoute(group.key, period.key, version)) { launchSingleTop = true }
                }
            }, onOpenExercise = { exercise ->
                if (!locked && navController.currentBackStackEntry == entry) {
                    navController.navigate(ExerciseHistoryRoute(exercise.exerciseId, exercise.name, exercise.trackingType.name)) { launchSingleTop = true }
                }
            }, onOpenSession = { id ->
                if (!locked && navController.currentBackStackEntry == entry) {
                    navController.navigate(HistoryDetailRoute(id))
                }
            }, onGoHome = { select(TopLevelDestination.HOME) })
        } }
        composable<StatisticsMuscleRoute> { entry ->
            com.loggym.ui.statistics.StatisticsMuscleScreen(onBack = navigateBack, onOpenHistory = { range ->
                if (navController.currentBackStackEntry == entry) {
                    val group = entry.toRoute<StatisticsMuscleRoute>().groupKey
                    navController.navigate(MuscleHistoryRoute(group, range.start.toString(), range.endInclusive.toString())) { launchSingleTop = true }
                }
            }, onOpenExercise = { id, name, type ->
                if (navController.currentBackStackEntry == entry) navController.navigate(ExerciseHistoryRoute(id, name, type.name)) { launchSingleTop = true }
            })
        }
        composable<MuscleHistoryRoute> { entry ->
            HistoryScreen(
                onOpenSession = { if (navController.currentBackStackEntry == entry) navController.navigate(HistoryDetailRoute(it)) },
                feedback = entry.savedStateHandle.getStateFlow<Int?>(KEY_HISTORY_FEEDBACK, null).collectAsState().value,
                onFeedbackConsumed = { entry.savedStateHandle[KEY_HISTORY_FEEDBACK] = null },
                onBack = navigateBack,
            )
        }
        composable<ExerciseHistoryRoute> { entry ->
            val route = entry.toRoute<ExerciseHistoryRoute>()
            ExerciseHistoryScreen(route.exerciseId, route.name, TrackingType.valueOf(route.type), navigateBack)
        }
        composable<PlanEditorRoute> { entry ->
            val route = entry.toRoute<PlanEditorRoute>()
            val viewModel = hiltViewModel<PlanEditorViewModel>(entry)
            val lifecycle by entry.lifecycle.currentStateFlow.collectAsState()
            val created by entry.savedStateHandle.getStateFlow<Long?>("createdExerciseId", null).collectAsState()
            LaunchedEffect(lifecycle, created) {
                if (lifecycle == Lifecycle.State.RESUMED) {
                    viewModel.resumePicker(created)
                    entry.savedStateHandle["createdExerciseId"] = null
                }
            }
            PlanEditorScreen(
                onBack = navigateBack,
                focusWorkoutId = route.focusWorkoutId,
                onEditExercise = { id ->
                    if (navController.currentBackStackEntry == entry && entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        navController.navigate(ExerciseEditorRoute(id))
                    }
                },
                viewModel = viewModel,
                onCreateExercise = {
                    if (navController.currentBackStackEntry == entry && entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        viewModel.suspendPicker()
                        navController.navigate(ExerciseEditorRoute())
                    }
                },
            )
        }
        composable<ExerciseBaseRoute> { entry ->
            val open: (ExerciseEditorRoute) -> Unit = {
                if (navController.currentBackStackEntry == entry && entry.lifecycle.currentState == Lifecycle.State.RESUMED) navController.navigate(it)
            }
            com.loggym.ui.exercises.ExerciseBaseScreen(onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                onEditExercise = { open(ExerciseEditorRoute(it)) }, onCreateVariation = { open(ExerciseEditorRoute(baseKey = entry.toRoute<ExerciseBaseRoute>().baseKey)) },
                onOpenStatistics = { exercise ->
                    if (navController.currentBackStackEntry == entry) navController.navigate(ExerciseHistoryRoute(exercise.id, exercise.name, exercise.trackingType.name)) { launchSingleTop = true }
                })
        }
        composable<ExerciseEditorRoute> { entry ->
            ExerciseEditorScreen(onBack = navigateBack, onManageGroups = {
                if (navController.currentBackStackEntry == entry) navController.navigate(MuscleGroupsRoute) { launchSingleTop = true }
            }, onSaved = { id ->
                // O seletor de plano e o seletor de exercício livre da sessão consomem o exercício criado.
                if (navController.currentBackStackEntry == entry) {
                    if (entry.toRoute<ExerciseEditorRoute>().exerciseId == null) navController.previousBackStackEntry?.takeIf {
                        it.destination.hasRoute<PlanEditorRoute>() || it.destination.hasRoute<SessionRoute>()
                    }?.savedStateHandle?.set("createdExerciseId", id)
                    navController.popBackStack()
                }
            })
        }
        composable<SessionRoute> { entry ->
            val viewModel = hiltViewModel<SessionViewModel>(entry)
            val lifecycle by entry.lifecycle.currentStateFlow.collectAsState()
            val created by entry.savedStateHandle.getStateFlow<Long?>("createdExerciseId", null).collectAsState()
            LaunchedEffect(lifecycle, created) {
                if (lifecycle == Lifecycle.State.RESUMED) {
                    viewModel.resumePicker(created)
                    entry.savedStateHandle["createdExerciseId"] = null
                }
            }
            SessionScreen(
                onBack = navigateBack,
                onExitOutcome = { outcome ->
                    val finishedId = viewModel.uiState.value.finishedSessionId
                    if (outcome == SessionExitOutcome.FINISHED && finishedId != null) {
                        // O resumo toma o lugar do treino: voltar dele leva ao Início.
                        navController.navigate(SessionSummaryRoute(finishedId)) { popUpTo<SessionRoute> { inclusive = true } }
                        return@SessionScreen
                    }
                    val feedbackRes = when (outcome) {
                        SessionExitOutcome.FINISHED -> R.string.session_finished_feedback
                        SessionExitOutcome.DISCARDED -> R.string.session_discarded_feedback
                        SessionExitOutcome.BACK -> null
                    }
                    if (feedbackRes != null) {
                        runCatching { navController.getBackStackEntry<HomeRoute>() }
                            .getOrNull()
                            ?.savedStateHandle
                            ?.set(KEY_HOME_FEEDBACK, feedbackRes)
                    }
                    navController.popBackStack()
                },
                onCreateExercise = {
                    if (navController.currentBackStackEntry == entry && entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        viewModel.suspendPicker()
                        navController.navigate(ExerciseEditorRoute())
                    }
                },
                viewModel = viewModel,
            )
        }
        composable<SessionSummaryRoute> { entry ->
            com.loggym.ui.session.summary.SessionSummaryScreen(
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                onOpenHistory = { id ->
                    if (navController.currentBackStackEntry == entry) navController.navigate(HistoryDetailRoute(id)) { popUpTo<SessionSummaryRoute> { inclusive = true } }
                },
            )
        }
        composable<HistoryRoute> { entry -> RootEntry(entry, locks) {
            val feedback by entry.savedStateHandle.getStateFlow<Int?>(KEY_HISTORY_FEEDBACK, null).collectAsState()
            HistoryScreen(
                onOpenSession = { navController.navigate(HistoryDetailRoute(it)) },
                feedback = feedback,
                onFeedbackConsumed = { entry.savedStateHandle[KEY_HISTORY_FEEDBACK] = null },
                openDate = entry.savedStateHandle.getStateFlow<String?>(KEY_HISTORY_DATE, null).collectAsState().value,
                onOpenDateConsumed = { entry.savedStateHandle[KEY_HISTORY_DATE] = null },
                onGoHome = { select(TopLevelDestination.HOME) },
            )
        } }
        composable<HistoryDetailRoute> { entry ->
            HistoryDetailScreen(onBack = navigateBack, onDeleted = {
                // S15: após excluir, a lista confirma a ação; a rota de detalhe não pode reaparecer.
                if (navController.currentBackStackEntry == entry) {
                    // Aberto pelas Estatísticas, segue para a lista: é nela que dá para desfazer.
                    val list = if (navController.previousBackStackEntry?.destination?.hasRoute<StatisticsRoute>() == true) {
                        navController.popBackStack()
                        navController.openHistoryList()
                    } else navController.previousBackStackEntry.also { navController.popBackStack() }
                    list?.savedStateHandle?.set(KEY_HISTORY_FEEDBACK, R.string.history_deleted)
                }
            })
        }
        composable<SettingsRoute> { entry -> RootEntry(entry, locks) {
            SettingsScreen(onConfigureAutoBackup = { navController.navigate(AutoBackupRoute) { launchSingleTop = true } })
        } }
        composable<MuscleGroupsRoute> { com.loggym.ui.exercises.MuscleGroupsScreen(onBack = navigateBack) }
        composable<AutoBackupRoute> { AutoBackupScreen(onBack = navigateBack) }
    }
    // Composto depois do NavHost: Voltar das raízes salva estado em vez de usar o pop padrão.
    BackHandler(enabled = selected != null && !keyboardOpen && (selected != TopLevelDestination.HOME || locked)) {
        select(TopLevelDestination.HOME)
    }
    }
}


/** Abre a aba Histórico na lista: ela pode ter sido restaurada em um treino aberto. */
private fun NavHostController.openHistoryList(): NavBackStackEntry? {
    selectRoot(TopLevelDestination.HISTORY)
    popBackStack<HistoryRoute>(inclusive = false)
    return runCatching { getBackStackEntry<HistoryRoute>() }.getOrNull()
}

@Composable
private fun RootEntry(entry: NavBackStackEntry,
    locks: SnapshotStateMap<String, MutableState<Boolean>>, content: @Composable () -> Unit) {
    val lock = remember(entry) { mutableStateOf(false) }
    DisposableEffect(entry) {
        locks[entry.id] = lock
        onDispose { locks.remove(entry.id) }
    }
    CompositionLocalProvider(LocalRootNavigationLock provides lock, content = content)
}
