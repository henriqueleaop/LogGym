package com.loggym.e2e

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import android.view.KeyEvent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainActivity
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.Duration
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SaveHistoryAndClearFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 2) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository
    @Before fun setup() {
        hilt.inject()
        waitFor("Pular")
        runBlocking {
            val plan = plans.createPlan("Plano S6"); plans.setActivePlan(plan)
            val workout = plans.addWorkout(plan, "Misto S6")
            val weight = (exercises.createCustom(ExerciseDraft("Halter S6")) as SaveExerciseResult.Saved).exerciseId
            val time = (exercises.createCustom(ExerciseDraft("Prancha S6", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId
            plans.addExerciseToWorkout(workout, weight, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(37)))
            plans.addExerciseToWorkout(workout, time, ExerciseTarget.Timed(1, 30, Duration.ofSeconds(60)))
            sessions.startSession(workout)
            val old = sessions.observeDraft().first()!!
            sessions.saveSetAndSetCompleted(old.exercises[0].sets[0].id, SetValues(0.0, 8), true)
            sessions.saveSetAndSetCompleted(old.exercises[1].sets[0].id, SetValues(durationSeconds = 45), true)
            sessions.finishSession(old.id)
            sessions.startSession(workout)
        }
    }
    private fun draft() = runBlocking { sessions.observeDraft().first()!! }
    @Test fun savingKeepsSetsPendingAndHistoryAndClearPreserveWorkoutAndRest() {
        click("Pular"); click("Retomar")
        // Salvar grava os valores e nunca conclui a série; só "Concluir série" conclui.
        openSet(1, "Halter S6"); click("Salvar")
        assertEquals(0, draft().completedSetCount)
        openSet(1, "Halter S6"); field("Carga (kg)", 0).performTextReplacement("22,5"); click("Salvar")
        compose.waitUntil(10000) { draft().exercises[0].sets[0].weightKg == 22.5 }
        assertEquals(0, draft().completedSetCount)
        openSet(1, "Halter S6"); click("Concluir série")
        awaitCount(1)
        // Fechar a folha (Voltar) guarda os valores sem o evento de conclusão.
        openSet(2, "Halter S6")
        field("Carga (kg)", 1).performTextReplacement("30")
        field("Repetições", 1).performTextReplacement("10")
        // O primeiro Voltar pode só fechar o teclado; o seguinte fecha a folha.
        repeat(2) {
            if (compose.onAllNodes(hasTestTag("set-editor-${draft().exercises[0].sets[1].id}")).fetchSemanticsNodes().isNotEmpty()) {
                InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK); compose.waitForIdle()
            }
        }
        compose.waitUntil(10000) { draft().exercises[0].sets[1].weightKg == 30.0 }
        val rest = draft().restTimer
        click("Mais opções de Halter S6"); click("Histórico e evolução")
        waitFor("Histórico de Halter S6"); compose.onNodeWithTag("exercise-history-tab-SESSIONS").performClick()
        compose.waitForDescriptionPart("Carga: 0 kg, Repetições: 8")
        compose.activityRule.scenario.recreate()
        waitFor("Histórico de Halter S6")
        compose.waitForDescriptionPart("Carga: 0 kg")
        click("Fechar histórico")
        waitFor("30 kg"); compose.onNodeWithText("10/8–12").assertExists()
        assertEquals(1, draft().completedSetCount); assertEquals(rest, draft().restTimer)
        compose.activityRule.scenario.recreate()
        openSet(2, "Halter S6"); field("Carga (kg)", 1).performTextReplacement("30,5"); click("Salvar")
        compose.waitUntil(10000) { draft().exercises[0].sets[1].weightKg == 30.5 }
        assertEquals(1, draft().completedSetCount)
        openSet(1, "Prancha S6"); field("Duração (s)", 0).performTextReplacement("46"); click("Concluir série")
        awaitCount(2)
        val beforeClear = draft()
        click("Mais opções de Halter S6"); click("Limpar exercício"); click("Limpar")
        compose.waitUntil(10000) { draft().exercises[0].sets.none { it.isCompleted } }
        assertEquals(beforeClear.restTimer, draft().restTimer)
        assertEquals(beforeClear.exercises[1], draft().exercises[1])
        compose.activityRule.scenario.recreate()
        openSet(1, "Halter S6")
        field("Carga (kg)", 0).performTextReplacement("0")
        field("Repetições", 0).performTextReplacement("0")
        click("Concluir série"); awaitCount(2)
        click("Finalizar"); click("Finalizar"); click("Concluir")
        click("Histórico"); compose.openHistorySession("Misto S6")
        compose.waitForDescriptionPart("Duração: 46 s")
        compose.waitForDescriptionPart("Carga: 0 kg")
    }
    private fun openSet(index: Int, exercise: String) = compose.openSetTile(index, exercise)
    private fun awaitCount(count: Int) { compose.waitUntil(10000) { draft().completedSetCount == count } }
    private fun field(label: String, index: Int): SemanticsNodeInteraction {
        val suffix = when (label) { "Carga (kg)" -> "weight"; "Repetições" -> "reps"; else -> "duration" }
        val exercise = draft().exercises.first { it.trackingType == if (suffix == "duration") TrackingType.TIME else TrackingType.WEIGHT_REPS }
        val tag = "set-${exercise.sets[index].id}-$suffix"
        compose.waitUntil(5000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNodeWithTag(tag)
    }
    private fun waitFor(text: String) = compose.waitForNode(text)
    private fun click(text: String) {
        waitFor(text)
        val node = compose.onAllNodes(textOrDescription(text) and hasClickAction() and isEnabled()).onFirst()
        runCatching { node.performScrollTo() }; node.performClick(); compose.waitForIdle()
    }
}
