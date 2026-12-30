package com.loggym.e2e

import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsEnabled
import android.content.Context
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertNull
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.FakeDraftTimerStore
import com.loggym.FakeUserPreferences
import com.loggym.TestViewModelStore
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.FinishSessionResult
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.SessionStatus
import com.loggym.domain.model.StartSessionResult
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.history.ExerciseHistoryViewModel
import com.loggym.ui.plans.PlanEditorScreen
import com.loggym.ui.plans.PlanEditorViewModel
import com.loggym.ui.session.SessionScreen
import com.loggym.ui.session.SessionViewModel
import com.loggym.ui.theme.LogGymTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/**
 * Verificação E2E da reordenação de exercícios dentro de divisões do plano,
 * da adição de exercícios livres na sessão (UX-FB-04) e da sincronização
 * opcional de alterações da mesma divisão com o rascunho em andamento (UX-FB-05).
 */
@RunWith(AndroidJUnit4::class)
class PlanReorderFreeExerciseAndDraftSyncTest {

    private val models = TestViewModelStore()

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: LogGymDatabase
    private lateinit var exercisesRepo: ExerciseRepositoryImpl
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var preferences: FakeUserPreferences
    private lateinit var draftTimerStore: FakeDraftTimerStore
    private val clock: Clock = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        preferences = FakeUserPreferences()
        draftTimerStore = FakeDraftTimerStore()
        exercisesRepo = ExerciseRepositoryImpl(db, db.exerciseDao())
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences, draftTimerStore = draftTimerStore)
    }

    @After
    fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        db.close()
    }

    /** No plano, a alça só entra em reordenação depois do toque longo. */
    private fun TouchInjectionScope.holdHandle() { down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 50L) }

    private suspend fun addExercise(name: String): Long =
        (exercisesRepo.createCustom(ExerciseDraft(name)) as SaveExerciseResult.Saved).exerciseId

    @Test
    fun divisionDragReorderIsFluidContainedWithinDivisionAndPersists() {
        val (planId, workoutAId, workoutBId, itemIdsA, itemIdsB) = runBlocking {
            val planId = plans.createPlan("Plano Push Pull")
            val workoutAId = plans.addWorkout(planId, "Push")
            val workoutBId = plans.addWorkout(planId, "Pull")
            val idsA = listOf("Supino", "Desenvolvimento", "Tríceps", "Elevação").map { name ->
                val exId = addExercise(name)
                plans.addExerciseToWorkout(workoutAId, exId, InputRules.DEFAULT_TARGET)
            }
            val idsB = listOf("Barra fixa", "Remada").map { name ->
                val exId = addExercise(name)
                plans.addExerciseToWorkout(workoutBId, exId, InputRules.DEFAULT_TARGET)
            }
            val plan = plans.observePlan(planId).first()!!
            val persistedA = plan.workouts.first { it.id == workoutAId }.exercises.map { it.id }
            val persistedB = plan.workouts.first { it.id == workoutBId }.exercises.map { it.id }
            assertEquals(4, idsA.size)
            assertEquals(2, idsB.size)
            FiveTuple(planId, workoutAId, workoutBId, persistedA, persistedB)
        }

        fun createVm() = models.retain(
            PlanEditorViewModel(
                savedStateHandle = SavedStateHandle(mapOf("planId" to planId)),
                planRepository = plans,
                exerciseRepository = exercisesRepo,
                sessionRepository = sessions,
            ),
        )

        var editorVm = createVm()
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            LogGymTheme {
                if (open) {
                    PlanEditorScreen(
                        onBack = { open = false },
                        onCreateExercise = {},
                        viewModel = editorVm,
                    )
                } else {
                    Button(onClick = {
                        editorVm = createVm()
                        open = true
                    }) { Text("Reabrir plano") }
                }
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("plan-exercise-drag-${itemIdsA[0]}").fetchSemanticsNodes().isNotEmpty()
        }

        val containerBoundsBefore = compose.onNodeWithTag("plan-editor-workout-exercises-$workoutAId")
            .fetchSemanticsNode().boundsInRoot
        val rowHeight = compose.onNodeWithTag("plan-exercise-${itemIdsA[0]}")
            .fetchSemanticsNode().boundsInRoot.height

        // Quantidade de séries abaixo do nome da divisão: 4 e 2 exercícios com 3 séries.
        compose.onNodeWithText("12 séries").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("6 séries"))
        compose.onNodeWithText("6 séries").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToIndex(0)

        // Tocar e mover sem segurar não reordena; segurar parado já destaca o exercício, antes de qualquer movimento.
        val firstHandle = compose.onNodeWithTag("plan-exercise-drag-${itemIdsA[0]}")
        // Para cima, onde há o que rolar: puxar a lista além do topo com o dedo na tela nunca fica ocioso.
        firstHandle.performTouchInput { down(center); repeat(4) { advanceEventTime(16L); moveBy(Offset(0f, -rowHeight * 0.2f)) } }
        compose.onNodeWithTag("plan-exercise-drag-placeholder-${itemIdsA[0]}").assertDoesNotExist()
        firstHandle.performTouchInput { up() }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToIndex(0)
        assertEquals(itemIdsA, runBlocking { plans.observePlan(planId).first()!!.workouts.first { it.id == workoutAId }.exercises.map { it.id } })
        var hold = 0L
        firstHandle.performTouchInput { hold = viewConfiguration.longPressTimeoutMillis; down(center) }
        compose.mainClock.autoAdvance = false // O efeito do toque longo é uma animação: esperar a tela parar o completaria.
        compose.mainClock.advanceTimeBy(hold / 2)
        compose.onNodeWithTag("plan-exercise-drag-placeholder-${itemIdsA[0]}").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(hold)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithTag("plan-exercise-drag-placeholder-${itemIdsA[0]}").assertExists()
        firstHandle.performTouchInput { up() }
        compose.waitForIdle()
        compose.onNodeWithTag("plan-exercise-drag-placeholder-${itemIdsA[0]}").assertDoesNotExist()

        // 1) Arrasta primeiro item para cima além do topo da divisão: deve permanecer contido no limite superior.
        compose.onNodeWithTag("plan-exercise-drag-${itemIdsA[0]}").performTouchInput {
            holdHandle()
            moveBy(Offset(0f, -rowHeight * 2f))
        }
        compose.waitForIdle()
        val draggedTopBounds = compose.onNodeWithTag("plan-exercise-${itemIdsA[0]}")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "O item arrastado não pode ultrapassar o topo da divisão (${draggedTopBounds.top} < ${containerBoundsBefore.top})",
            draggedTopBounds.top >= containerBoundsBefore.top - 4f,
        )
        compose.onNodeWithTag("plan-exercise-drag-${itemIdsA[0]}").performTouchInput { up() }
        compose.waitForIdle()

        // 2) Arrasta o primeiro item (Supino) continuamente até o final da divisão, passando por 3 itens
        // sem perder o gesto e verificando placeholder + contenção estrita dentro da divisão A.
        // Em tela pequena a última linha ficaria na faixa que rola a lista: começa com a divisão no topo.
        compose.onNode(hasScrollAction()).performScrollToIndex(1)
        compose.waitForIdle()
        compose.onNodeWithTag("plan-exercise-drag-${itemIdsA[0]}").performTouchInput {
            holdHandle()
            // Até a última linha, ainda dentro do card: além dele o exercício iria para a divisão seguinte (UX-FB-32).
            repeat(9) {
                moveBy(Offset(0f, rowHeight * 0.35f))
            }
        }
        compose.waitForIdle()
        val placeholderSeen = compose.onAllNodesWithTag("plan-exercise-drag-placeholder-${itemIdsA[0]}")
            .fetchSemanticsNodes().isNotEmpty()
        val containerBoundsMid = compose.onNodeWithTag("plan-editor-workout-exercises-$workoutAId")
            .fetchSemanticsNode().boundsInRoot
        val maxBottomDuringOvershoot = compose.onNodeWithTag("plan-exercise-${itemIdsA[0]}")
            .fetchSemanticsNode().boundsInRoot.bottom
        compose.onNodeWithTag("plan-exercise-drag-${itemIdsA[0]}").performTouchInput { up() }
        compose.waitForIdle()

        assertTrue("Placeholder de destino deve aparecer durante o arraste na divisão", placeholderSeen)
        assertTrue(
            "Item arrastado não pode sair da base da própria divisão ($maxBottomDuringOvershoot > ${containerBoundsMid.bottom})",
            maxBottomDuringOvershoot <= containerBoundsMid.bottom + 4f,
        )

        val expectedOrderA = listOf(itemIdsA[1], itemIdsA[2], itemIdsA[3], itemIdsA[0])
        compose.waitUntil(5_000) {
            runBlocking {
                plans.observePlan(planId).first()!!
                    .workouts.first { it.id == workoutAId }
                    .exercises.map { it.id } == expectedOrderA
            }
        }

        // Divisão B não foi afetada pelo arraste em A.
        val persistedB = runBlocking {
            plans.observePlan(planId).first()!!.workouts.first { it.id == workoutBId }.exercises.map { it.id }
        }
        assertEquals(itemIdsB, persistedB)

        // Sai e reabre o editor com um novo ViewModel: a ordem persistida permanece na UI.
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.onNodeWithText("Reabrir plano").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("plan-exercise-${expectedOrderA.first()}").fetchSemanticsNodes().isNotEmpty()
        }
        val tops = expectedOrderA.map { id ->
            compose.onNodeWithTag("plan-exercise-$id").fetchSemanticsNode().boundsInRoot.top
        }
        assertTrue("A ordem visual após reabrir deve seguir a ordem persistida: $tops", tops.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun freeExerciseAddedDuringSessionLogsSetsAndEntersHistoryWithoutAlteringPlan() {
        val (planId, workoutId, sessionId) = runBlocking {
            val planId = plans.createPlan("Plano Base")
            plans.setActivePlan(planId)
            val workoutId = plans.addWorkout(planId, "Treino A")
            val supinoId = addExercise("Supino")
            addExercise("Rosca direta")
            plans.addExerciseToWorkout(workoutId, supinoId, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(60)))
            val started = sessions.startSession(workoutId) as StartSessionResult.Started
            Triple(planId, workoutId, started.sessionId)
        }

        val sessionVm = models.retain(
            SessionViewModel(
                repository = sessions,
                clock = clock,
                draftTimerStore = draftTimerStore,
                exerciseRepository = exercisesRepo,
            ),
        )
        val historyVm = models.retain(ExerciseHistoryViewModel(sessions, java.time.Clock.systemUTC(), java.time.ZoneOffset.UTC, com.loggym.FakeUserPreferences()))

        compose.setContent {
            LogGymTheme {
                SessionScreen(onBack = {}, viewModel = sessionVm, historyViewModel = historyVm)
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("session-add-exercise").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-add-exercise"))
        compose.onNodeWithTag("session-add-exercise").performClick()

        // A mesma escolha do plano: exercício pai e, na folha, a variação com a meta.
        compose.onNodeWithTag("exercise-picker-search").performTextInput("Rosca")
        compose.openBase("Rosca direta", "exercise-picker-list")
        compose.defineTarget()
        compose.onNodeWithTag("variation-confirm").performClick()

        compose.waitUntil(5_000) {
            runBlocking {
                sessions.observeDraft().first()?.exercises?.any { it.name == "Rosca direta" } == true
            }
        }
        compose.onNodeWithText("Rosca direta").assertIsDisplayed()

        // O plano original permanece inalterado (apenas Supino).
        val planExercises = runBlocking {
            plans.observePlan(planId).first()!!.workouts.first { it.id == workoutId }.exercises.map { it.exercise.name }
        }
        assertEquals(listOf("Supino"), planExercises)

        // Conclui uma série do exercício livre e finaliza o treino: entra no histórico.
        runBlocking {
            val freeExercise = sessions.observeDraft().first()!!.exercises.first { it.name == "Rosca direta" }
            assertEquals(3, freeExercise.sets.size)
            sessions.saveSetAndSetCompleted(freeExercise.sets[0].id, SetValues(18.0, 10), true)
            assertEquals(FinishSessionResult.Finished, sessions.finishSession(sessionId))
        }
        val completed = runBlocking { sessions.observeSession(sessionId).first()!! }
        assertEquals(SessionStatus.COMPLETED, completed.status)
        assertEquals(listOf("Rosca direta"), completed.exercises.map { it.name })
        assertEquals(18.0, completed.exercises.single().sets.single().weightKg!!, 0.0)
    }

    /** O teclado pode deslocar o diálogo entre a medida e o toque: aciona o botão em vez da coordenada. */
    private fun saveDialog() {
        compose.onNodeWithText("Salvar").assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    }

    @Test
    fun editingActiveDraftDivisionPromptsToApplyOrKeepPlanOnly() {
        val (planId, workoutAId, itemIdsA) = runBlocking {
            val planId = plans.createPlan("Plano ABC")
            plans.setActivePlan(planId)
            val workoutAId = plans.addWorkout(planId, "Push")
            val workoutBId = plans.addWorkout(planId, "Pull")
            val ex1 = addExercise("Supino reto")
            val ex2 = addExercise("Desenvolvimento")
            val ex3 = addExercise("Crucifixo")
            plans.addExerciseToWorkout(workoutAId, ex1, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
            plans.addExerciseToWorkout(workoutAId, ex2, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
            plans.addExerciseToWorkout(workoutBId, ex3, ExerciseTarget.Repetitions(3, 10, 12, Duration.ofSeconds(60)))
            val started = sessions.startSession(workoutAId) as StartSessionResult.Started
            val draft = sessions.observeDraft().first()!!
            assertEquals(started.sessionId, draft.id)
            // Conclui 1 série de Supino reto no rascunho.
            sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, SetValues(50.0, 10), true)
            val idsA = plans.observePlan(planId).first()!!.workouts.first { it.id == workoutAId }.exercises.map { it.id }
            Triple(planId, workoutAId, idsA)
        }

        val editorVm = models.retain(
            PlanEditorViewModel(
                savedStateHandle = SavedStateHandle(mapOf("planId" to planId)),
                planRepository = plans,
                exerciseRepository = exercisesRepo,
                sessionRepository = sessions,
            ),
        )

        compose.setContent {
            LogGymTheme {
                PlanEditorScreen(
                    onBack = {},
                    onCreateExercise = {},
                    viewModel = editorVm,
                )
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("plan-exercise-${itemIdsA[0]}").fetchSemanticsNodes().isNotEmpty()
        }

        // 1) Alterar OUTRA divisão (Pull) não mostra o diálogo de aplicar ao treino.
        compose.onNodeWithContentDescription("Editar Pull").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Costas")
        saveDialog()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithTag("apply-to-draft-confirm").fetchSemanticsNodes().isEmpty())
        assertEquals("Push", runBlocking { sessions.observeDraft().first()!!.workoutName })

        // 2) Editar Supino reto na mesma divisão (Push): escolhe "Só no plano" -> rascunho fica com 3 séries.
        compose.onNodeWithText("Supino reto").performClick()
        compose.awaitTag("target-sets-4"); compose.onNodeWithTag("target-sets-4").performClick()
        saveDialog()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("apply-to-draft-dismiss").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("apply-to-draft-dismiss").performClick()
        compose.waitForIdle()
        assertEquals(3, runBlocking { sessions.observeDraft().first()!!.exercises[0].sets.size })

        // 3) Editar novamente para 5 séries e escolher "Aplicar ao treino" -> rascunho atualiza preservando a série concluída.
        compose.onNodeWithText("Supino reto").performClick()
        compose.awaitTag("target-sets-5"); compose.onNodeWithTag("target-sets-5").performClick()
        saveDialog()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("apply-to-draft-confirm").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("apply-to-draft-confirm").performClick()
        compose.waitUntil(5_000) {
            runBlocking { sessions.observeDraft().first()!!.exercises[0].sets.size == 5 }
        }
        val draftAfterApply = runBlocking { sessions.observeDraft().first()!! }
        assertEquals(5, draftAfterApply.exercises[0].target.targetSets)
        assertTrue(draftAfterApply.exercises[0].sets[0].isCompleted)
        assertEquals(50.0, draftAfterApply.exercises[0].sets[0].weightKg!!, 0.0)

        // 4) Reordenar por arraste em Push pergunta -> "Aplicar ao treino" reordena o rascunho.
        val rowHeight = compose.onNodeWithTag("plan-exercise-${itemIdsA[0]}").fetchSemanticsNode().boundsInRoot.height
        compose.onNodeWithTag("plan-exercise-drag-${itemIdsA[0]}").performTouchInput {
            holdHandle()
            repeat(8) { moveBy(Offset(0f, rowHeight * 0.25f)) }
            up()
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("apply-to-draft-confirm").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("apply-to-draft-confirm").performClick()
        compose.waitUntil(5_000) {
            runBlocking {
                sessions.observeDraft().first()!!.exercises.map { it.name } == listOf("Desenvolvimento", "Supino reto")
            }
        }
        assertEquals(
            listOf("Desenvolvimento", "Supino reto"),
            runBlocking { plans.observePlan(planId).first()!!.workouts.first { it.id == workoutAId }.exercises.map { it.exercise.name } },
        )
    }

    @Test
    fun sessionRemovesExercisesShowsEmptyStateAllowsAddingOrDiscardingAndUsesDescansoLabel() {
        val (planId, workoutId) = runBlocking {
            val planId = plans.createPlan("Plano Sessão")
            plans.setActivePlan(planId)
            val workoutId = plans.addWorkout(planId, "Treino Único")
            val supinoId = addExercise("Supino")
            addExercise("Tríceps corda")
            plans.addExerciseToWorkout(workoutId, supinoId, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(90)))
            val started = sessions.startSession(workoutId) as StartSessionResult.Started
            assertTrue(started.sessionId > 0L)
            planId to workoutId
        }

        val sessionVm = models.retain(
            SessionViewModel(
                repository = sessions,
                clock = clock,
                draftTimerStore = draftTimerStore,
                exerciseRepository = exercisesRepo,
            ),
        )
        val historyVm = models.retain(ExerciseHistoryViewModel(sessions, java.time.Clock.systemUTC(), java.time.ZoneOffset.UTC, com.loggym.FakeUserPreferences()))
        var exited = false

        compose.setContent {
            LogGymTheme {
                SessionScreen(
                    onBack = { exited = true },
                    viewModel = sessionVm,
                    historyViewModel = historyVm,
                )
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Supino").fetchSemanticsNodes().isNotEmpty()
        }

        // UX-FB-52: a meta e o descanso ficam nos detalhes, abertos pelo nome.
        compose.onNodeWithContentDescription("Supino").performClick()
        compose.awaitTag("session-exercise-details")
        listOf("2" to "séries", "8–12" to "repetições", "1:30" to "descanso").forEach { (value, label) ->
            compose.onNode(hasText(value) and hasText(label)).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("Fechar").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("session-exercise-details").fetchSemanticsNodes().isEmpty() }

        // Adiciona um exercício livre e depois remove ambos pelo menu de três pontos.
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("session-add-exercise"))
        compose.onNodeWithTag("session-add-exercise").performClick()
        compose.openBase("Tríceps corda", "exercise-picker-list")
        compose.defineTarget()
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(5_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.size == 2 }
        }

        // Menu de três pontos não tem Mover para cima/baixo e possui Remover exercício.
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Mais opções de Tríceps corda"))
        compose.onNodeWithContentDescription("Mais opções de Tríceps corda").performClick()
        assertTrue(compose.onAllNodesWithText("Mover para cima").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Mover para baixo").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Remover exercício").performClick()
        compose.onNodeWithText("Remover Tríceps corda?").assertIsDisplayed()
        compose.onNodeWithText("Remover").performClick()
        compose.waitUntil(5_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.map { it.name } == listOf("Supino") }
        }

        // Remove o exercício vindo do plano: tela apresenta estado informativo de sessão sem exercícios.
        compose.onNodeWithContentDescription("Mais opções de Supino").performClick()
        compose.onNodeWithText("Remover exercício").performClick()
        compose.onNodeWithText("Remover Supino?").assertIsDisplayed()
        compose.onNodeWithText("Remover").performClick()

        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("session-empty-exercises-card").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Nenhum exercício neste treino").assertIsDisplayed()
        compose.onNodeWithTag("session-empty-add-exercise").assertIsDisplayed()
        compose.onNodeWithTag("session-empty-discard").assertIsDisplayed()
        compose.onNodeWithText("Finalizar").assertIsNotEnabled()

        // Adicionar um exercício a partir da sessão vazia restaura a lista ativa.
        compose.onNodeWithTag("session-empty-add-exercise").performClick()
        compose.openBase("Tríceps corda", "exercise-picker-list")
        compose.defineTarget()
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(5_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.map { it.name } == listOf("Tríceps corda") }
        }
        assertTrue(compose.onAllNodesWithTag("session-empty-exercises-card").fetchSemanticsNodes().isEmpty())

        // Remove novamente para testar descarte a partir do estado vazio e reinício com exercícios do plano.
        compose.onNodeWithContentDescription("Mais opções de Tríceps corda").performClick()
        compose.onNodeWithText("Remover exercício").performClick()
        compose.onNodeWithText("Remover").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("session-empty-discard").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("session-empty-discard").performClick()
        compose.onNodeWithText("Descartar").performClick()
        compose.waitUntil(5_000) { exited }

        runBlocking {
            assertNull(sessions.observeDraft().first())
            // Plano original permanece intacto (apenas Supino).
            val planNames = plans.observePlan(planId).first()!!.workouts.first { it.id == workoutId }.exercises.map { it.exercise.name }
            assertEquals(listOf("Supino"), planNames)
            // Iniciar novamente recupera os exercícios do plano.
            val restarted = sessions.startSession(workoutId) as StartSessionResult.Started
            assertTrue(restarted.sessionId > 0L)
            assertEquals(listOf("Supino"), sessions.observeDraft().first()!!.exercises.map { it.name })
        }
    }

    private data class FiveTuple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
}
