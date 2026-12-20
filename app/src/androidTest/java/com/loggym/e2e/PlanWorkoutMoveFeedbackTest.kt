package com.loggym.e2e

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.TestViewModelStore
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.domain.model.InputRules
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.ui.plans.PlanEditorScreen
import com.loggym.ui.plans.PlanEditorViewModel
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
import java.time.Instant
import java.time.ZoneOffset

/** UX-FB-26: mover uma divisão pelas setas anima, destaca por instantes e mantém a divisão visível. */
@RunWith(AndroidJUnit4::class)
class PlanWorkoutMoveFeedbackTest {

    private val models = TestViewModelStore()

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: LogGymDatabase
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
    }

    @After
    fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        db.close()
    }

    @Test
    fun movedDivisionIsFollowedHighlightedAndPersisted() {
        val names = listOf("Push", "Pull", "Legs")
        val (planId, ids) = runBlocking {
            val planId = plans.createPlan("Plano longo")
            val ids = names.map { name ->
                plans.addWorkout(planId, name).also { workoutId ->
                    repeat(4) { index ->
                        val exercise = (exercises.createCustom(ExerciseDraft("$name exercício ${index + 1}")) as SaveExerciseResult.Saved).exerciseId
                        plans.addExerciseToWorkout(workoutId, exercise, InputRules.DEFAULT_TARGET)
                    }
                }
            }
            planId to ids
        }
        val viewModel = models.retain(PlanEditorViewModel(SavedStateHandle(mapOf("planId" to planId)), plans, exercises))
        compose.setContent { LogGymTheme { PlanEditorScreen(onBack = {}, onCreateExercise = {}, viewModel = viewModel) } }
        compose.awaitTag("plan-editor-workout-${ids[0]}")
        val pushId = ids[0]

        // Push desce até a última posição; a cada passo ele precisa continuar visível e destacado.
        listOf(2, 3).forEach { position ->
            compose.onNodeWithContentDescription("Mover Push para baixo").performClick()
            compose.waitUntil(10_000) {
                runBlocking { plans.observePlan(planId).first()!!.workouts.map { it.id }.indexOf(pushId) } == position - 1 &&
                    compose.onAllNodesWithTag("plan-editor-workout-highlighted-$pushId").fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            compose.onNodeWithTag("plan-editor-workout-$pushId").assertIsDisplayed()
            compose.onNodeWithTag("plan-editor-workout-$pushId")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Movida para a posição $position"))
        }
        // A divisão ficou inteira na tela, ou ao menos com o topo e as ações à vista em telas pequenas.
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val card = compose.onNodeWithTag("plan-editor-workout-$pushId").fetchSemanticsNode().boundsInRoot
        assertTrue("topo da divisão movida fora da tela: $card em $root", card.top >= root.top && card.top < root.bottom)
        compose.onNodeWithContentDescription("Mover Push para cima").assertIsDisplayed()

        // O destaque some sozinho; a ordem continua gravada.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("plan-editor-workout-highlighted-$pushId").fetchSemanticsNodes().isEmpty()
        }
        assertEquals(listOf("Pull", "Legs", "Push"), runBlocking { plans.observePlan(planId).first()!!.workouts.map { it.name } })
    }
}
