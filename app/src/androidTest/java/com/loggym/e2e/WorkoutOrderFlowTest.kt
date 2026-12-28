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

/** UX-FB-41: a ordem escolhida na tela inicial é a mesma das Configurações e não mexe no plano. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class WorkoutOrderFlowTest {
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

    @Test fun orderChangesOnlyTheHomeAndIsChosenThere() {
        val (push, pull, arms) = ids
        awaitOrder(push, pull, arms); compose.onNodeWithTag("home-workout-done-$push", useUnmergedTree = true).assertDoesNotExist()
        choose("DONE_LAST"); awaitOrder(pull, arms, push)
        compose.onNodeWithTag("home-list").performScrollToNode(hasTestTag("home-workout-$push"))
        compose.onNodeWithTag("home-workout-done-$push", useUnmergedTree = true).assertExists()
        compose.activityRule.scenario.recreate(); compose.awaitTag("home-list"); awaitOrder(pull, arms, push)

        compose.onNodeWithTag("tab-settings").performClick(); compose.awaitTag("settings-prefill")
        compose.onNodeWithText("Ordem dos treinos").assertDoesNotExist()
        compose.onNodeWithTag("tab-home").performClick(); compose.awaitTag("home-list"); awaitOrder(pull, arms, push)
        choose("NAME"); awaitOrder(arms, pull, push)
        // O cartão traz a cor do treino e só o nome curto do exercício; quem ouve recebe o nome completo.
        compose.onNodeWithTag("home-workout-color-$push", useUnmergedTree = true).assertExists()
        compose.onNode(hasText("Supino reto") and hasContentDescription("Supino reto com barra") and hasAnyAncestor(hasTestTag("home-workout-$push"))).assertExists()
        assertEquals("o plano não muda", ids, runBlocking { plans.observeActivePlan().first()!!.workouts.map { it.id } })
        choose("QUEUE"); awaitOrder(pull, arms, push)
        compose.onNodeWithTag("home-list").performScrollToNode(hasTestTag("home-workout-$push"))
        compose.onNodeWithTag("home-workout-last-$push", useUnmergedTree = true).assertTextContains("Último treino em", substring = true)
        compose.onNodeWithTag("home-list").performScrollToNode(hasTestTag("home-workout-$pull"))
        compose.onNodeWithTag("home-workout-last-$pull", useUnmergedTree = true).assertTextEquals("Ainda não treinado")
        choose("PLAN"); awaitOrder(push, pull, arms)
    }

    private fun choose(order: String) {
        compose.onNodeWithTag("home-list").performScrollToNode(hasTestTag("home-order"))
        // Só um ícone: a escolha atual é anunciada, e não escrita.
        compose.onNodeWithTag("home-order").assert(hasContentDescription("Ordenar por:", substring = true)).assertTouchHeightIsEqualTo(48.dp).assertTouchWidthIsEqualTo(48.dp)
        compose.onNodeWithTag("home-order").performClick(); compose.awaitTag("home-order-$order"); compose.onNodeWithTag("home-order-$order").performClick()
    }

    /** Em tela pequena nem todos os cartões existem ao mesmo tempo; o índice na lista não depende disso. */
    private fun awaitOrder(vararg expected: Long) = compose.waitUntil(10_000) {
        val list = compose.onNodeWithTag("home-list")
        val indexes = expected.map { id ->
            list.performScrollToNode(hasTestTag("home-workout-$id"))
            list.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.IndexForKey](id)
        }
        indexes.all { it >= 0 } && indexes == indexes.sorted()
    }
}
