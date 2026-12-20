package com.loggym.e2e

import android.content.Context
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.loggym.TestViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.FakeUserPreferences
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.history.ExerciseHistoryViewModel
import com.loggym.ui.session.SessionScreen
import com.loggym.ui.session.SessionViewModel
import com.loggym.ui.theme.LogGymTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/** Cobertura ponta a ponta dos refinamentos da tela de execução: reordenação, long press e ações do cabeçalho. */
@RunWith(AndroidJUnit4::class)
class SessionGesturesAndActionsTest {
    private val models = TestViewModelStore()

    @get:Rule val compose = createComposeRule()
    private lateinit var db: LogGymDatabase
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var preferences: FakeUserPreferences
    private lateinit var vm: SessionViewModel
    private val clock = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneOffset.UTC)
    private var planId = 0L
    private var ex1Id = 0L
    private var ex2Id = 0L
    private var ex3Id = 0L
    private var ex1Set1Id = 0L
    private val dark = mutableStateOf(false)

    @Before fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        preferences = FakeUserPreferences()
        preferences.setAutoCompleteEnabled(true)
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences)

        planId = plans.createPlan("Plano A")
        plans.setActivePlan(planId)
        val workout = plans.addWorkout(planId, "Treino Superior")
        val supino = (exercises.createCustom(ExerciseDraft("Supino reto")) as SaveExerciseResult.Saved).exerciseId
        val remada = (exercises.createCustom(ExerciseDraft("Remada curvada")) as SaveExerciseResult.Saved).exerciseId
        val prancha = (exercises.createCustom(ExerciseDraft("Prancha", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(workout, supino, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(60)))
        plans.addExerciseToWorkout(workout, remada, ExerciseTarget.Repetitions(2, 8, 10, Duration.ofSeconds(60)))
        plans.addExerciseToWorkout(workout, prancha, ExerciseTarget.Timed(2, 45, Duration.ofSeconds(30)))

        sessions.startSession(workout)
        val draft = sessions.observeDraft().first()!!
        ex1Id = draft.exercises[0].id
        ex2Id = draft.exercises[1].id
        ex3Id = draft.exercises[2].id
        ex1Set1Id = draft.exercises[0].sets[0].id
        // Pré-preenche valores válidos sem concluir a série 1 do Supino
        sessions.updateSetValues(ex1Set1Id, SetValues(24.0, 10))
        sessions.updateSetValues(draft.exercises[1].sets[0].id, SetValues(32.0, 8))
        sessions.updateSetValues(draft.exercises[2].sets[0].id, SetValues(durationSeconds = 45))

        vm = models.retain(SessionViewModel(sessions, clock, preferences = preferences))
        val historyVm = models.retain(ExerciseHistoryViewModel(sessions, java.time.Clock.systemUTC(), java.time.ZoneOffset.UTC))
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            LogGymTheme(darkTheme = dark.value) {
                if (open) SessionScreen(onBack = { open = false }, viewModel = vm, historyViewModel = historyVm)
                else Button(onClick = {
                    vm = models.retain(SessionViewModel(sessions, clock, preferences = preferences))
                    open = true
                }) { Text("Retomar teste") }
            }
        }
    }

    @After fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        db.close()
    }

    private fun waitForScreen() = compose.waitUntil(10_000) {
        compose.onAllNodesWithTag("exercise-header-$ex1Id").fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun longPressOnPrimaryTileOpensEditorBeforeReleaseWithoutCompletingOrStartingRest() {
        waitForScreen()

        // Long press no bloco de repetições/meta abre o SetEditorSheet imediatamente ao atingir o tempo, ANTES de soltar (UP)
        compose.onNodeWithTag("set-$ex1Set1Id-primary").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 50L)
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Concluir série").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("set-editor-$ex1Set1Id").assertIsDisplayed()
        compose.onNodeWithText("Salvar").assertIsDisplayed()
        compose.onNodeWithTag("rest-banner").assertDoesNotExist()
        runBlocking {
            assertFalse(sessions.observeDraft().first()!!.exercises[0].sets[0].isCompleted)
        }

        // Soltar o dedo após o editor abrir não dispara toque simples nem conclui a série
        compose.onNodeWithTag("set-$ex1Set1Id-primary").performTouchInput { up() }
        compose.waitForIdle()
        compose.onNodeWithTag("rest-banner").assertDoesNotExist()
        runBlocking {
            assertFalse(sessions.observeDraft().first()!!.exercises[0].sets[0].isCompleted)
        }

        // Fechar via Salvar sem alterar mantém a série pendente e sem descanso
        compose.onNodeWithText("Salvar").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("rest-banner").assertDoesNotExist()
        runBlocking {
            assertFalse(sessions.observeDraft().first()!!.exercises[0].sets[0].isCompleted)
        }

        // Toque simples na parte inferior (carga) continua abrindo o mesmo editor
        compose.onNodeWithTag("set-$ex1Set1Id-edit").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Concluir série").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Salvar").performClick()
        compose.waitForIdle()

        // Toque simples no bloco de repetições/meta preserva o comportamento S11: conclui e inicia descanso
        compose.onNodeWithTag("set-$ex1Set1Id-primary").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("rest-banner").fetchSemanticsNodes().isNotEmpty()
        }
        runBlocking {
            assertTrue(sessions.observeDraft().first()!!.exercises[0].sets[0].isCompleted)
        }
    }

    @Test fun dragHandleAndMenuReorderPersistAcrossResumeWithoutChangingPlan() {
        waitForScreen()

        // Alças de arraste visíveis com alvo mínimo de 48 dp
        compose.onNodeWithTag("exercise-drag-$ex1Id")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        // Arrasta o 1º exercício (Supino reto) para baixo além do 2º (Remada curvada),
        // considerando padding vertical (24 dp) + histerese (8 dp) + margem (20 dp) independente de densidade.
        val header1TopBefore = compose.onNodeWithTag("exercise-header-$ex1Id").fetchSemanticsNode().boundsInRoot.top
        val footer1BottomBefore = compose.onNodeWithTag("exercise-footer-$ex1Id").fetchSemanticsNode().boundsInRoot.bottom
        val ex1Height = footer1BottomBefore - header1TopBefore
        val header2TopBefore = compose.onNodeWithTag("exercise-header-$ex2Id").fetchSemanticsNode().boundsInRoot.top
        val ex2Height = compose.onAllNodesWithTag("exercise-footer-$ex2Id").fetchSemanticsNodes()
            .firstOrNull()?.let { it.boundsInRoot.bottom - header2TopBefore } ?: ex1Height
        val distanceY = (ex1Height + ex2Height) / 2f + with(compose.density) { 52.dp.toPx() }

        compose.onNodeWithTag("exercise-drag-$ex1Id").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
            val steps = 8
            val stepY = distanceY / steps
            repeat(steps) {
                moveBy(Offset(0f, stepY))
                advanceEventTime(50L)
            }
            up()
        }

        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.map { it.id } == listOf(ex2Id, ex1Id, ex3Id) }
        }
        compose.waitForIdle()
        val header2TopAfter = compose.onNodeWithTag("exercise-header-$ex2Id").fetchSemanticsNode().boundsInRoot.top
        val header1TopAfter = compose.onNodeWithTag("exercise-header-$ex1Id").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Remada curvada deve aparecer acima de Supino reto após o arraste", header2TopAfter < header1TopAfter)

        // Menu de três pontos não exibe mais Mover para cima/baixo; reordenação segue via arraste.
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("exercise-header-$ex3Id"))
        compose.onNodeWithContentDescription("Mais opções de Prancha").performClick()
        assertTrue(compose.onAllNodesWithText("Mover para cima").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Mover para baixo").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Remover exercício").assertIsDisplayed()
        compose.onNodeWithText("Limpar exercício").assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()

        // Arrasta o 3º exercício (Prancha) para cima além de Supino reto.
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag("exercise-header-$ex3Id"))
        val dragUpDistance = ex1Height + with(compose.density) { 52.dp.toPx() }
        compose.onNodeWithTag("exercise-drag-$ex3Id").performTouchInput {
            down(center)
            val steps = 8
            val stepY = -dragUpDistance / steps
            repeat(steps) {
                moveBy(Offset(0f, stepY))
                advanceEventTime(50L)
            }
            up()
        }
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.map { it.id } == listOf(ex2Id, ex3Id, ex1Id) }
        }

        // Volta e retoma o rascunho: ordem e valores das séries permanecem intactos
        compose.onNodeWithContentDescription("Voltar e salvar").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Retomar teste").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Retomar teste").performClick()
        waitForScreen()

        runBlocking {
            val resumed = sessions.observeDraft().first()!!
            assertEquals(listOf("Remada curvada", "Prancha", "Supino reto"), resumed.exercises.map { it.name })
            assertEquals(32.0, resumed.exercises[0].sets[0].weightKg!!, 0.0)
            assertEquals(45, resumed.exercises[1].sets[0].durationSeconds)
            assertEquals(24.0, resumed.exercises[2].sets[0].weightKg!!, 0.0)
            assertEquals(10, resumed.exercises[2].sets[0].reps)

            // Plano original mantém a ordem inicial
            val planOrder = plans.observePlan(planId).first()!!.workouts.single().exercises.map { it.exercise.name }
            assertEquals(listOf("Supino reto", "Remada curvada", "Prancha"), planOrder)
        }
    }

    @Test fun historySheetClearExerciseAndThemesWorkAfterRefinements() {
        waitForScreen()

        for (isDark in listOf(false, true)) {
            compose.runOnIdle { dark.value = isDark }
            compose.onNodeWithTag("exercise-header-$ex1Id").assertIsDisplayed()
            compose.onNodeWithTag("exercise-drag-$ex1Id").assertIsDisplayed()
            compose.onNodeWithContentDescription("Ver histórico de Supino reto").assertIsDisplayed()
        }

        // Histórico individual continua abrindo corretamente
        compose.onNodeWithContentDescription("Ver histórico de Supino reto").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Nenhum treino anterior para este exercício.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Fechar histórico").performClick()
        compose.waitForIdle()

        // Limpar exercício via menu e diálogo de confirmação limpa apenas o selecionado
        compose.onNodeWithContentDescription("Mais opções de Supino reto").performClick()
        compose.onNodeWithText("Limpar exercício").performClick()
        compose.onNodeWithText("Limpar").performClick()
        compose.waitUntil(10_000) {
            runBlocking { sessions.observeDraft().first()?.exercises?.first()?.sets?.first()?.weightKg == null }
        }
        runBlocking {
            val draft = sessions.observeDraft().first()!!
            assertNull(draft.exercises[0].sets[0].weightKg)
            assertEquals(32.0, draft.exercises[1].sets[0].weightKg!!, 0.0)
        }
    }
}
