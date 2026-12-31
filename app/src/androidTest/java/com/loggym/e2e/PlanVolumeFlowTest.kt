package com.loggym.e2e

import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.MainActivity
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.time.Duration
import javax.inject.Inject

/** UX-FB-53: a aba Volume soma o plano por músculo, por grupo ou subgrupo, e acompanha as edições. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class PlanVolumeFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    private val arguments get() = InstrumentationRegistry.getArguments()
    private var plan = 0L
    private var pull = 0L
    private var upper = 0L
    private var pulldown = 0L

    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Escolha seu plano")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            // Plano inativo: o volume não depende de treinos nem de o plano estar em uso.
            plan = plans.createPlan("Plano volume")
            pull = plans.addWorkout(plan, "Pull"); upper = plans.addWorkout(plan, "Upper")
            val row = create("Remada V53", MuscleGroup.UPPER_BACK to 100, MuscleGroup.LATS to 50, MuscleGroup.BICEPS to 50)
            pulldown = create("Puxada V53", MuscleGroup.LATS to 100, MuscleGroup.UPPER_BACK to 50, MuscleGroup.BICEPS to 50)
            plans.addExerciseToWorkout(pull, row, target(3)); plans.addExerciseToWorkout(upper, pulldown, target(4))
            plans.addExerciseToWorkout(upper, create("Supino V53", MuscleGroup.CHEST_MID_LOWER to 100, MuscleGroup.TRICEPS to 50), target(3))
        }
        compose.clickNode("Pular")
        compose.awaitTag("tab-plans"); compose.onNodeWithTag("tab-plans").performClick(); compose.clickNode("Plano volume")
        compose.awaitTag("plan-tab-volume")
    }

    private fun target(sets: Int) = ExerciseTarget.Repetitions(sets, 8, 12, Duration.ofSeconds(60))
    private suspend fun create(name: String, vararg muscles: Pair<MuscleGroup, Int>) =
        (exercises.createCustom(ExerciseDraft(name, MuscleParticipations(mapOf(*muscles), muscles.first().first))) as SaveExerciseResult.Saved).exerciseId
    private fun row(key: String) = compose.onNodeWithTag("plan-volume-$key")
    private fun spoken(key: String) = row(key).performScrollTo().fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
    private fun awaitTotal(text: String) = compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("plan-volume-total") and hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun volumeAddsUpThePlanByGroupAndSubgroup() {
        compose.onNodeWithTag("plan-tab-volume").assertHeightIsAtLeast(48.dp).performClick(); awaitTotal("10 séries no plano"); capture("30-volume-subgrupos")
        compose.onNodeWithTag("plan-volume-subgroups").assertIsSelected()
        compose.onNodeWithTag("plan-volume-header-back").performScrollTo().assertTextContains("7").assertHasNoClickAction()
        assertEquals("Dorsais, 5,5 séries: 4 diretas e 1,5 indiretas", spoken("lats"))
        assertEquals("Bíceps, 3,5 séries: 0 diretas e 3,5 indiretas", spoken("biceps"))
        compose.onNodeWithText("Os subgrupos não somam o total", substring = true).performScrollTo().assertExists(); capture("31-volume-fim")

        // Tocar abre a conta de cada exercício; tocar de novo fecha.
        row("lats").performScrollTo().assertHeightIsAtLeast(48.dp).performClick(); compose.awaitTag("plan-volume-items-lats")
        compose.onNodeWithTag("plan-volume-items-lats").performScrollTo(); capture("32-volume-aberto")
        compose.onNode(hasText("Remada V53 · Pull") and hasText("3 × 0,5 = 1,5")).assertExists()
        compose.onNode(hasText("Puxada V53 · Upper") and hasText("4")).assertExists()
        row("lats").performClick(); compose.onNodeWithTag("plan-volume-items-lats").assertDoesNotExist()

        compose.onNodeWithTag("plan-volume-groups").performScrollTo().performClick().assertIsSelected()
        assertEquals("Costas, 7 séries: 7 diretas e 0 indiretas", spoken("back")); row("lats").assertDoesNotExist()
        assertTrue(compose.onAllNodesWithText("Os subgrupos não somam o total", substring = true).fetchSemanticsNodes().isEmpty()); capture("33-volume-grupos")

        // Só uma divisão: o nome dela sai das linhas, e a tela volta igual depois de girar.
        compose.onNodeWithTag("plan-volume-workout").performScrollTo().performClick(); compose.awaitTag("plan-volume-workout-$upper"); capture("34-volume-menu")
        compose.onNodeWithTag("plan-volume-workout-$upper").performClick(); awaitTotal("7 séries no treino")
        compose.activityRule.scenario.recreate(); awaitTotal("7 séries no treino")
        assertEquals("Costas, 4 séries: 4 diretas e 0 indiretas", spoken("back"))
        row("biceps").performScrollTo().performClick(); compose.awaitTag("plan-volume-items-biceps")
        compose.onNode(hasText("Puxada V53") and hasText("4 × 0,5 = 2")).performScrollTo().assertExists(); capture("35-volume-upper")
    }

    @Test fun volumeFollowsEditsAndExplainsAnEmptyWorkout() {
        compose.onNodeWithTag("plan-tab-volume").performClick(); awaitTotal("10 séries no plano")
        val item = runBlocking { plans.observePlan(plan).first()!!.workouts.single { it.id == upper }.exercises.single { it.exercise.id == pulldown }.id }
        runBlocking { plans.updateWorkoutExercise(item, target(1)) }
        awaitTotal("7 séries no plano")
        assertEquals("Dorsais, 2,5 séries: 1 diretas e 1,5 indiretas", spoken("lats"))
        runBlocking { plans.addWorkout(plan, "Vazio") }
        compose.onNodeWithTag("plan-volume-workout").performScrollTo().performClick(); compose.clickNode("Só Vazio"); awaitTotal("0 séries no treino")
        compose.onNodeWithText("Adicione exercícios em Treinos", substring = true).assertExists(); capture("36-volume-vazio")
        // A outra aba continua a mesma tela de antes.
        compose.onNodeWithTag("plan-tab-workouts").performClick(); compose.waitForNode("Pull")
    }

    /** Capturas opcionais para conferência visual; nunca são asserções. */
    private fun capture(name: String) {
        val label = arguments.getString("evidenceTheme") ?: return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.waitForIdle(300, 5_000)
        val config = instrumentation.targetContext.resources.configuration
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "s18-evidence/$label-${config.fontScale}-${config.screenWidthDp}dp").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
