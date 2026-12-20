package com.loggym.e2e

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loggym.MainActivity
import com.loggym.data.local.LogGymDatabase
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import dagger.hilt.android.testing.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.time.*
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/** S17: mapa → dia, filtros, desfazer exclusão, edição de exercícios concluídos, evolução e descanso entre lados. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class HistoryInsightsFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    @Inject lateinit var database: LogGymDatabase
    private val arguments get() = InstrumentationRegistry.getArguments()
    private val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Bem-vindo ao LogGym")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            val plan = plans.createPlan("Plano S17"); plans.setActivePlan(plan)
            val workout = plans.addWorkout(plan, "Pernas")
            val calf = create(ExerciseDraft("Panturrilha S17", setOf(MuscleGroup.CALVES)))
            val lunge = create(ExerciseDraft("Passada S17", setOf(MuscleGroup.QUADS), isUnilateral = true, equipment = Equipment.DUMBBELLS))
            create(ExerciseDraft("Extra S17", setOf(MuscleGroup.GLUTES)))
            plans.addExerciseToWorkout(workout, calf, ExerciseTarget.Repetitions(3, 12, 15, Duration.ofSeconds(60)))
            plans.addExerciseToWorkout(workout, lunge, ExerciseTarget.Repetitions(1, 10, 10, Duration.ofSeconds(60), sideRestSeconds = 45))
            // Sete semanas, sempre na segunda; a última é a da semana atual.
            for (week in 6 downTo 0) {
                sessions.startSession(workout)
                val draft = sessions.observeDraft().first()!!
                draft.exercises[0].sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(60.0 - week * 2.5 + week % 2, 12), true) }
                sessions.saveSetAndSetCompleted(draft.exercises[1].sets[0].id, SetValues(14.0, 10), true)
                sessions.finishSession(draft.id)
                val start = monday.minusWeeks(week.toLong()).atTime(0, 5).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                database.openHelper.writableDatabase.execSQL("UPDATE sessions SET started_at = $start, finished_at = ${start + 2_700_000} WHERE id = ${draft.id}")
            }
            // Recarrega as consultas observadas após o ajuste direto das datas.
            database.invalidationTracker.refreshVersionsAsync()
            val touched = sessions.observeHistory().first().first()
            sessions.setSessionPartial(touched.id, true); sessions.setSessionPartial(touched.id, false)
        }
        compose.clickNode("Pular por enquanto")
    }

    private suspend fun create(draft: ExerciseDraft) = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId

    @Test fun mapFilterUndoEditAndProgress() {
        tab("statistics"); compose.waitForNode("Resumo"); capture("01-estatisticas")
        // Última coluna, primeira linha: segunda-feira da semana atual.
        compose.onNodeWithTag("activity-map", useUnmergedTree = true).performTouchInput { click(Offset(width - 12f, 12f)) }
        waitTag("history-day-filter"); capture("02-dia-pelo-mapa")
        compose.onNodeWithTag("tab-history").assertIsSelected()

        pick("period", "Esta semana"); pick("group", "Panturrilhas")
        waitTag("history-filter-summary")
        compose.onNodeWithTag("history-filter-summary").assert(hasText("3 séries")).assert(hasText("1 treino", substring = true))
        capture("03-filtro-semana")
        compose.activityRule.scenario.recreate()
        waitTag("history-filter-summary")
        compose.onNodeWithTag("history-filter-summary").assert(hasText("3 séries"))
        compose.onNodeWithTag("history-filters").performScrollToNode(hasTestTag("history-filter-clear"))
        compose.onNodeWithTag("history-filter-clear").performClick()

        val latest = runBlocking { sessions.observeHistory().first().first().id }
        waitTag("history-row-$latest")
        compose.onNodeWithTag("history-list").performScrollToNode(hasTestTag("history-row-$latest"))
        compose.onNodeWithTag("history-row-$latest").performClick()
        compose.waitForNode("Detalhes do treino")
        compose.onNodeWithTag("history-detail-menu").performClick(); compose.onNodeWithTag("history-detail-edit").performClick()
        val calf = runBlocking { sessions.observeSession(latest).first()!!.exercises[0].id }
        compose.onNodeWithTag("history-exercise-menu-$calf").performClick(); compose.clickNode("Mover para baixo")
        compose.waitUntil(10_000) { runBlocking { sessions.observeSession(latest).first()!!.exercises[1].id == calf } }
        capture("04-edicao")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("history-add-exercise"))
        compose.onNodeWithTag("history-add-exercise").performClick()
        compose.waitForNode("Panturrilha S17"); capture("05-seletor")
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("extra s17"); compose.clickNode("Extra S17")
        compose.waitForNode("Salvar"); capture("06-serie-vazia")
        compose.clickNode("Salvar")
        assertEquals(listOf("Passada S17", "Panturrilha S17", "Extra S17"), runBlocking { sessions.observeSession(latest).first()!!.exercises.map { it.name } })
        compose.onNodeWithTag("history-edit-done").performClick()

        val before = runBlocking { sessions.observeSession(latest).first() }
        compose.onNodeWithTag("history-detail-menu").performClick(); compose.onNodeWithTag("history-detail-delete").performClick()
        compose.onNodeWithTag("delete-session-confirm").performClick()
        compose.waitForNode("Desfazer"); capture("07-desfazer")
        compose.clickNode("Desfazer")
        compose.waitUntil(10_000) { runBlocking { sessions.observeSession(latest).first() } == before }

        tab("plans"); compose.onNodeWithTag("plans-subtab-exercises").performClick(); compose.waitForNode("Novo exercício")
        capture("08-biblioteca")
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("panturrilha s17"); compose.clickNode("Panturrilha S17")
        compose.onNodeWithTag("exercise-details-history").performScrollTo().performClick()
        waitTag("exercise-history-tab-1"); compose.onNodeWithTag("exercise-history-tab-1").performClick()
        waitTag("progress-chart"); capture("09-evolucao")
        compose.onNodeWithTag("progress-value").assert(hasText("60 kg"))
        compose.onNodeWithTag("progress-chart").performTouchInput { click(Offset(width * 0.2f, height / 2f)) }
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("progress-value") and hasText("60 kg")).fetchSemanticsNodes().isEmpty() }
        compose.clickNode("Volume"); capture("10-evolucao-volume")
    }

    @Test fun sideRestStartsFromTheSetWithoutCompletingIt() {
        tab("home"); compose.clickNode("Iniciar")
        val lunge = compose.run { waitUntil(10_000) { runBlocking { sessions.observeDraft().first() } != null }
            runBlocking { sessions.observeDraft().first()!!.exercises[1] } }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("side-rest-${lunge.id}"))
        compose.onNodeWithTag("side-rest-${lunge.id}").performClick()
        waitTag("rest-banner"); capture("11-entre-lados")
        assertTrue(compose.onAllNodesWithText("ENTRE LADOS", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        val draft = runBlocking { sessions.observeDraft().first()!! }
        assertTrue(draft.restBetweenSides)
        assertEquals(0, draft.completedSetCount)
    }

    private fun pick(filter: String, option: String) {
        compose.onNodeWithTag("history-filter-$filter").performScrollTo().performClick()
        waitTag("history-filter-dialog")
        compose.onNode(hasScrollToNodeAction() and hasAnyAncestor(hasTestTag("history-filter-dialog"))).performScrollToNode(hasText(option))
        compose.onNode(hasText(option) and hasAnyAncestor(hasTestTag("history-filter-dialog"))).performClick()
        compose.waitForIdle()
    }
    private fun waitTag(tag: String) = compose.waitUntil(15_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun tab(name: String) {
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("tab-$name").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab-$name").performClick(); compose.waitForIdle()
    }

    /** Capturas opcionais para conferência visual; nunca são asserções. */
    private fun capture(name: String) {
        val label = arguments.getString("evidenceTheme") ?: return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val scale = instrumentation.targetContext.resources.configuration.fontScale
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "s17-evidence/$label-$scale").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
