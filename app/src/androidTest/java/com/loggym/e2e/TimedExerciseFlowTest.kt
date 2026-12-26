package com.loggym.e2e

import android.content.Context
import com.loggym.TestViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.repository.*
import com.loggym.domain.model.*
import com.loggym.ui.exercises.*
import com.loggym.ui.plans.*
import com.loggym.ui.session.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.Clock

@RunWith(AndroidJUnit4::class)
class TimedExerciseFlowTest {
    private val models = TestViewModelStore()
    @get:Rule val compose = createComposeRule()
    private lateinit var db: LogGymDatabase
    @After fun close() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { models.clear() }
        if (::db.isInitialized) db.close()
    }

    @Test fun createTimedExercisePrescribeAndExecuteThroughInterface() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        val clock = Clock.systemUTC()
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        val plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        val sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, com.loggym.FakeUserPreferences())
        val (plan, workout) = runBlocking {
            val id = plans.createPlan("Plano S2")
            plans.setActivePlan(id)
            id to plans.addWorkout(id, "Tempo A")
        }
        val plansVm = models.retain(PlansViewModel(plans))
        val libraryVm = models.retain(ExerciseLibraryViewModel(exercises, savedState = androidx.lifecycle.SavedStateHandle(), muscleGroups = com.loggym.FakeMuscleGroups()))
        val createVm = models.retain(ExerciseEditorViewModel(SavedStateHandle(), exercises))
        val editorVm = models.retain(PlanEditorViewModel(SavedStateHandle(mapOf("planId" to plan)), plans, exercises))
        var sessionVm: SessionViewModel? = null
        var finished = false
        val historyVm = models.retain(com.loggym.ui.history.ExerciseHistoryViewModel(sessions, java.time.Clock.systemUTC(), java.time.ZoneOffset.UTC, com.loggym.FakeUserPreferences()))
        compose.setContent {
            var stage by remember { mutableStateOf(0) }
            MaterialTheme {
                when (stage) {
                    0 -> PlansScreen(
                        onOpenPlan = { stage = 1 },
                        onCreateExercise = { stage = 4 },
                        viewModel = plansVm,
                        exerciseViewModel = libraryVm,
                    )
                    1 -> PlanEditorScreen(onBack = {
                        runBlocking { sessions.startSession(workout) }
                        sessionVm = models.retain(SessionViewModel(sessions, clock))
                        stage = 2
                    }, onCreateExercise = { error("Cadastro contextual pertence ao PrescriptionClearAndPrefillFlowTest") }, viewModel = editorVm)
                    4 -> ExerciseEditorScreen(onBack = { stage = 0 }, onSaved = { stage = 0 }, viewModel = createVm)
                    2 -> SessionScreen(onBack = { finished = true; stage = 3 }, viewModel = sessionVm!!, historyViewModel = historyVm)
                }
            }
        }
        compose.onNodeWithTag("plans-subtab-exercises").performClick()
        compose.waitForIdle()
        compose.clickNode("Novo exercício")
        compose.onNodeWithText("Nome").performTextInput("Prancha S2")
        compose.chooseOption("exercise-tracking", "exercise-tracking-${TrackingType.TIME.key}")
        compose.clickNode("Salvar")
        compose.waitUntil(10_000) { runBlocking { exercises.observeAll().first().isNotEmpty() } }
        assertEquals(TrackingType.TIME, runBlocking { exercises.observeAll().first().single().trackingType })
        compose.onNodeWithTag("plans-subtab-exercises").performClick()
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("exercise-library-list").performScrollToNode(hasText("Prancha S2")) }.isSuccess }
        compose.onNodeWithText("Prancha S2").assertIsDisplayed()
        compose.onNodeWithTag("plans-subtab-plans").performClick()
        compose.waitForIdle()
        compose.clickNode("Plano S2")
        compose.clickNode("Adicionar exercício")
        compose.openBase("Prancha S2", "exercise-picker-list")
        compose.clickNode("Usar padrão (3 × 30 s, 1:30)")
        compose.onNodeWithTag("variation-confirm").performClick()
        compose.waitUntil(10_000) { runBlocking { plans.observePlan(plan).first()!!.workouts.single().exercises.isNotEmpty() } }
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.openSetTile(1, "Prancha S2")
        compose.typeInField("Duração da série 1, em segundos", "40")
        compose.clickNode("Concluir série")
        compose.waitUntil(10_000) { runBlocking { sessions.observeDraft().first()?.completedSetCount == 1 } }
        compose.clickNode("Finalizar")
        compose.clickNode("Finalizar")
        compose.waitUntil(10_000) { finished }
        runBlocking {
            val history = sessions.observeHistory().first().single()
            val session = sessions.observeSession(history.id).first()!!
            assertEquals(40, session.exercises.single().sets.single().durationSeconds)
            assertNull(sessions.observeDraft().first())
        }
    }
}
