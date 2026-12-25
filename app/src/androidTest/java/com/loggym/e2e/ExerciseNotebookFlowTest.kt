package com.loggym.e2e

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.TestViewModelStore
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.InputRules
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.history.HistoryDetailScreen
import com.loggym.ui.history.HistoryDetailViewModel
import com.loggym.ui.session.SessionScreen
import com.loggym.ui.session.SessionViewModel
import com.loggym.ui.theme.LogGymTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** UX-FB-24: caderninho no treino e no detalhe do histórico; a anotação não aparece mais abaixo do nome. */
@RunWith(AndroidJUnit4::class)
class ExerciseNotebookFlowTest {
    private val models = TestViewModelStore()
    @get:Rule val compose = createComposeRule()
    private lateinit var db: LogGymDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private var clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC)
    private var workoutId = 0L
    private var firstSessionId = 0L

    @Before fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        val plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        val plan = plans.createPlan("Plano")
        plans.setActivePlan(plan)
        workoutId = plans.addWorkout(plan, "Treino A")
        val supino = (exercises.createCustom(ExerciseDraft("Supino")) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(workoutId, supino, InputRules.DEFAULT_TARGET)
        firstSessionId = completedSession("Ombro incomodou", Instant.parse("2026-12-01T12:00:00Z"))
    }

    @After fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        db.close()
    }

    private suspend fun repository(at: Instant) =
        SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), Clock.fixed(at, ZoneOffset.UTC), com.loggym.FakeUserPreferences())
            .also { sessions = it }

    private suspend fun completedSession(note: String?, at: Instant): Long {
        val repo = repository(at)
        repo.startSession(workoutId)
        val draft = repo.observeDraft().first()!!
        val exercise = draft.exercises.single()
        repo.saveSetAndSetCompleted(exercise.sets.first().id, SetValues(40.0, 10), true)
        if (note != null) repo.setExerciseNote(exercise.id, note)
        repo.finishSession(draft.id, partial = true)
        return draft.id
    }

    @Test fun sessionNotebookShowsPreviousNotesAndSavesWithoutTextUnderTheName() {
        val draftId = runBlocking {
            repository(Instant.parse("2026-12-08T12:00:00Z")).startSession(workoutId)
            sessions.observeDraft().first()!!.id
        }
        val vm = models.retain(SessionViewModel(sessions, clock))
        val historyVm = models.retain(com.loggym.ui.history.ExerciseHistoryViewModel(sessions, clock, ZoneOffset.UTC, com.loggym.FakeUserPreferences()))
        compose.setContent { LogGymTheme { SessionScreen(onBack = {}, viewModel = vm, historyViewModel = historyVm) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Anotações de Supino").fetchSemanticsNodes().isNotEmpty() }
        // RF-215: a alça começa na mesma borda esquerda do quadro da série 1 e mantém o alvo de 48 dp.
        val exercise = vm.uiState.value.session!!.exercises.single()
        val handle = compose.onNodeWithTag("exercise-drag-${exercise.id}").fetchSemanticsNode().boundsInRoot
        // positionInRoot não é recortada pelo pai, ao contrário de boundsInRoot.
        val icon = compose.onNodeWithTag("exercise-drag-icon-${exercise.id}", useUnmergedTree = true).fetchSemanticsNode().positionInRoot
        val firstSet = compose.onNodeWithTag("set-row-${exercise.sets.first().id}").fetchSemanticsNode().boundsInRoot
        with(compose.density) {
            val dots = icon.x + com.loggym.ui.session.DragDotsInset.toPx()
            assertTrue("pontos da alça $dots x série 1 ${firstSet.left}", kotlin.math.abs(dots - firstSet.left) <= 1.dp.toPx())
            assertTrue(handle.height >= 48.dp.toPx() - 1f)
        }
        compose.onNodeWithContentDescription("Anotações de Supino").assertIsDisplayed().performClick()

        compose.awaitTag("exercise-notebook")
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Ombro incomodou").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Anotações anteriores").assertIsDisplayed()
        // O contador alinha com a borda esquerda do campo.
        val field = compose.onNodeWithTag("exercise-note-field").fetchSemanticsNode().boundsInRoot
        val counter = compose.onNodeWithTag("exercise-note-counter").assertTextEquals("0/300").fetchSemanticsNode().boundsInRoot
        assertEquals(field.left, counter.left, 1f)
        compose.onNodeWithTag("exercise-note-field").performTextInput("Subir carga")
        compose.onNodeWithTag("exercise-note-counter").assertTextEquals("11/300")
        compose.onNodeWithTag("exercise-note-save").performClick()

        compose.waitUntil(10_000) { compose.onAllNodesWithTag("exercise-notebook").fetchSemanticsNodes().isEmpty() }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Anotações de Supino, com anotação").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("Subir carga", runBlocking { sessions.observeSession(draftId).first()!!.exercises.single().note })
        // A anotação fica só no caderninho, não abaixo do nome.
        assertEquals(0, compose.onAllNodesWithText("Subir carga").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithTag("exercise-note-${vm.uiState.value.session!!.exercises.single().id}").fetchSemanticsNodes().size)
    }

    @Test fun historyDetailNotebookIsReadOnlyAndListsOnlyEarlierSessions() {
        val secondId = runBlocking { completedSession("Subir carga", Instant.parse("2026-12-08T12:00:00Z")) }
        fun show(sessionId: Long) {
            val vm = models.retain(HistoryDetailViewModel(SavedStateHandle(mapOf("sessionId" to sessionId)), sessions, exercises,
                PersistenceCoordinator(), com.loggym.FakeUserPreferences(), java.time.Clock.systemUTC(), java.time.ZoneId.systemDefault()))
            compose.setContent { LogGymTheme { HistoryDetailScreen(onBack = {}, viewModel = vm) } }
        }
        show(secondId)
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Anotações de Supino, com anotação").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, compose.onAllNodesWithText("Subir carga").fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("Anotações de Supino, com anotação").performClick()
        compose.awaitTag("exercise-notebook")
        compose.onNodeWithTag("exercise-note-current").assertIsDisplayed()
        compose.onNode(hasText("Subir carga") and hasAnyAncestor(hasTestTag("exercise-notebook"))).assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithTag("exercise-note-field").fetchSemanticsNodes().size)
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Ombro incomodou").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Fechar anotações").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("exercise-notebook").fetchSemanticsNodes().isEmpty() }
    }

    @Test fun firstSessionHasNoEarlierNotes() {
        val vm = models.retain(HistoryDetailViewModel(SavedStateHandle(mapOf("sessionId" to firstSessionId)), sessions, exercises,
            PersistenceCoordinator(), com.loggym.FakeUserPreferences(), java.time.Clock.systemUTC(), java.time.ZoneId.systemDefault()))
        compose.setContent { LogGymTheme { HistoryDetailScreen(onBack = {}, viewModel = vm) } }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Anotações de Supino, com anotação").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Anotações de Supino, com anotação").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Nenhuma anotação em treinos anteriores.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Ombro incomodou").assertIsDisplayed()
    }
}
