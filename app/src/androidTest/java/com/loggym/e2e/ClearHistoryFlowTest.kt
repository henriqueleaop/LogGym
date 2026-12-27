package com.loggym.e2e

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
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
import javax.inject.Inject

/** Limpar histórico: só depois de digitar a palavra, com backup oferecido antes, e sem tocar em planos ou no treino em andamento. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ClearHistoryFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository
    private var ids = emptyList<Long>()

    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Escolha seu plano")
        runBlocking {
            val plan = plans.createPlan("Plano"); plans.setActivePlan(plan)
            val exercise = nativeChoice("Supino reto com barra")
            ids = listOf("Push", "Pull", "Braços").map { name -> plans.addWorkout(plan, name).also { plans.addExerciseToWorkout(it, exercise, InputRules.DEFAULT_TARGET) } }
            sessions.startSession(ids[0]); val draft = sessions.observeDraft().first()!!
            sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, SetValues(20.0, 10), true); sessions.finishSession(draft.id)
        }
        compose.clickNode("Pular"); compose.awaitTag("home-order")
    }

    @Test fun historyIsErasedOnlyAfterTypingTheWord() {
        runBlocking { sessions.startSession(ids[1]) }
        val draft = runBlocking { sessions.observeDraft().first() }; val plan = runBlocking { plans.observeActivePlan().first() }
        compose.onNodeWithTag("tab-settings").performClick(); open()
        val confirm = compose.onNodeWithTag("clear-history-confirm")
        confirm.assertIsNotEnabled(); type("LIMPA"); confirm.assertIsNotEnabled()
        // Girar não apaga nada nem fecha a janela.
        compose.activityRule.scenario.recreate(); compose.awaitTag("clear-history-word"); assertEquals(1, history())
        type("limpar"); compose.onNodeWithTag("clear-history-confirm").assertIsEnabled()
        // Desistir com a palavra digitada não apaga, e a próxima abertura começa do zero.
        compose.onNodeWithText("Cancelar").performClick(); compose.waitUntil(10_000) { compose.onAllNodesWithTag("clear-history-word").fetchSemanticsNodes().isEmpty() }
        assertEquals(1, history()); open(); compose.onNodeWithTag("clear-history-confirm").assertIsNotEnabled()

        type("LIMPAR"); compose.onNodeWithTag("clear-history-confirm").performClick()
        compose.waitUntil(10_000) { history() == 0 }
        compose.waitForNode("Histórico limpo: 1 treino apagado"); compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("settings-clear-history").assertIsDisplayed() }.isSuccess }
        compose.onNodeWithTag("settings-clear-history").assertIsNotEnabled()
        assertEquals(draft, runBlocking { sessions.observeDraft().first() }); assertEquals(plan, runBlocking { plans.observeActivePlan().first() })
        compose.onNodeWithTag("tab-home").performClick(); compose.awaitTag("home-list")
    }

    private fun history() = runBlocking { sessions.observeHistory().first().size }
    private fun open() {
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("settings-clear-history") and hasText("1 treino concluído")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("settings-clear-history").performScrollTo().performClick(); compose.awaitTag("clear-history-word")
    }
    private fun type(text: String) = compose.onNodeWithTag("clear-history-word").performScrollTo().performTextReplacement(text)
}
