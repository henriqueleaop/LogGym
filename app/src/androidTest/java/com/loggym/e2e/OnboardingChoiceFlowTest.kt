package com.loggym.e2e

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainActivity
import com.loggym.domain.repository.PlanRepository
import dagger.hilt.android.testing.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import javax.inject.Inject

/** RF-04: tocar em um plano só o marca e mostra as divisões; ele é criado pelo botão, sempre à vista. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class OnboardingChoiceFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository

    @Before fun setup() { hilt.inject(); compose.awaitTag("onboarding-use-plan") }

    @Test fun choosingShowsThePlanAndOnlyTheButtonCreatesIt() {
        compose.onNodeWithTag("plan-template-full_body").assertIsSelected()
        compose.onNodeWithTag("onboarding-use-plan").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Peito").assertDoesNotExist()
        compose.onNodeWithTag("plan-template-bro_split").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("plan-template-full_body").assertIsNotSelected()
        compose.waitForNode("Peito")
        assertTrue("marcar não cria nada", runBlocking { plans.observePlans().first() }.isEmpty())

        compose.activityRule.scenario.recreate(); compose.awaitTag("plan-template-bro_split")
        compose.onNodeWithTag("plan-template-bro_split").assertIsSelected()
        compose.onNodeWithTag("onboarding-use-plan").assertIsDisplayed().performClick()
        compose.awaitTag("home-list")
        assertEquals(listOf("Peito", "Costas", "Ombros", "Braços", "Pernas"), runBlocking { plans.observeActivePlan().first()!!.workouts.map { it.name } })
        assertEquals(1, runBlocking { plans.observePlans().first() }.size)
    }

    /** A mesma escolha em Planos: fechar não cria, e o botão cria o plano marcado. */
    @Test fun readyMadePlanIsChosenInThePlansTab() {
        compose.clickNode("Pular"); compose.awaitTag("tab-plans"); compose.onNodeWithTag("tab-plans").performClick()
        compose.clickNode("Usar um plano pronto"); compose.awaitTag("plan-template-use")
        compose.onNodeWithTag("plan-template-ppl").performScrollTo().performClick().assertIsSelected(); compose.waitForNode("Legs")
        compose.onNodeWithTag("plan-template-use").assertIsDisplayed()
        compose.clickNode("Fechar"); compose.waitUntil(10_000) { compose.onAllNodesWithTag("plan-template-use").fetchSemanticsNodes().isEmpty() }
        assertTrue(runBlocking { plans.observePlans().first() }.isEmpty())
        compose.clickNode("Usar um plano pronto"); compose.awaitTag("plan-template-ppl")
        compose.onNodeWithTag("plan-template-ppl").performScrollTo().performClick(); compose.onNodeWithTag("plan-template-use").performClick()
        compose.clickNode("Ativar")
        compose.waitUntil(10_000) { runBlocking { plans.observeActivePlan().first() }?.workouts?.map { it.name } == listOf("Push", "Pull", "Legs") }
    }
}
