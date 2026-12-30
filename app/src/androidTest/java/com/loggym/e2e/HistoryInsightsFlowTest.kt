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

/** S17: mapa → dia, filtros, desfazer exclusão, edição de exercícios concluídos, e evolução. */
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
        hilt.inject(); compose.waitForNode("Escolha seu plano")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            val plan = plans.createPlan("Plano S17"); plans.setActivePlan(plan)
            val workout = plans.addWorkout(plan, "Pernas")
            val calf = create(ExerciseDraft("Panturrilha S17", MuscleParticipations.of(MuscleGroup.CALVES)))
            val lunge = create(ExerciseDraft("Passada S17", MuscleParticipations.of(MuscleGroup.QUADS), isUnilateral = true, equipment = Equipment.DUMBBELLS))
            create(ExerciseDraft("Extra S17", MuscleParticipations.of(MuscleGroup.GLUTES)))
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
        compose.clickNode("Pular")
    }

    private suspend fun create(draft: ExerciseDraft) = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId

    @Test fun mapFilterUndoEditAndProgress() {
        tab("statistics"); compose.waitForNode("Resumo"); capture("01-estatisticas")
        // Em tela pequena, chegar ao resumo rola o mapa para fora.
        compose.onNodeWithTag("statistics-list").performScrollToNode(hasTestTag("activity-card"))
        // Última coluna, primeira linha: segunda-feira da semana atual.
        compose.onNodeWithTag("activity-map", useUnmergedTree = true).performTouchInput { click(Offset(width - 12f, 12f)) }
        waitTag("history-day-filter"); capture("02-dia-pelo-mapa")
        compose.onNodeWithTag("tab-history").assertIsSelected()

        pick("period", "Esta semana"); pick("group", "Panturrilhas")
        waitTag("history-filter-summary")
        compose.onNodeWithTag("history-filter-summary").assert(hasText("3 séries", substring = true)).assert(hasText("1 treino", substring = true))
        capture("03-filtro-semana")
        compose.activityRule.scenario.recreate()
        waitTag("history-filter-summary")
        compose.onNodeWithTag("history-filter-summary").assert(hasText("3 séries", substring = true))
        compose.onNodeWithTag("history-filters").performScrollToNode(hasTestTag("history-filter-clear"))
        compose.onNodeWithTag("history-filter-clear").performClick()

        val latest = runBlocking { sessions.observeHistory().first().first().id }
        // Em tela pequena a linha fica abaixo da área visível e só existe depois de rolar.
        compose.waitUntil(15_000) {
            runCatching { compose.onNodeWithTag("history-list").performScrollToNode(hasTestTag("history-row-$latest")) }.isSuccess
        }
        compose.onNodeWithTag("history-row-$latest").performClick()
        compose.waitForNode("Detalhes do treino")
        compose.onNodeWithTag("history-detail-menu").performClick(); compose.onNodeWithTag("history-detail-edit").performClick()
        val calf = runBlocking { sessions.observeSession(latest).first()!!.exercises[0].id }
        compose.onNodeWithTag("history-exercise-menu-$calf").performClick(); compose.clickNode("Mover para baixo")
        compose.waitUntil(10_000) { runBlocking { sessions.observeSession(latest).first()!!.exercises[1].id == calf } }
        capture("04-edicao")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("history-add-exercise"))
        compose.onNodeWithTag("history-add-exercise").performClick()
        waitTag("exercise-picker-list"); capture("05-seletor")
        // No histórico não há meta: a folha só confirma a variação.
        compose.addExercise("extra s17", "Extra S17", withTarget = false)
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
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("panturrilha s17"); compose.hideKeyboard()
        compose.openBase("Panturrilha S17"); compose.awaitTag("exercise-base-list")
        // UX-FB-64: a última carga fica na linha; o resto abre com um toque nela.
        compose.onNode(hasText("Panturrilha S17") and hasClickAction()).assert(hasText("60 kg", substring = true)); capture("08b-exercicio")
        compose.onNode(hasText("Panturrilha S17") and hasClickAction()).performClick()
        waitTag("exercise-details-history")
        compose.onNodeWithTag("exercise-details-history").performScrollTo().performClick()
        waitTag("exercise-history-quick"); compose.onNodeWithTag("exercise-history-tab-RECORDS").assertDoesNotExist()
        waitTag("progress-chart"); capture("09-evolucao")
        compose.onNodeWithTag("progress-value").assert(hasText("60 kg"))
        compose.onNodeWithTag("progress-chart").performScrollTo().performTouchInput { click(Offset(width * 0.2f, height / 2f)) }
        // O valor em destaque continua o do último treino; o ponto tocado mostra divisão, plano e dia.
        waitTag("chart-callout"); compose.onNodeWithTag("chart-callout").assert(!hasText("60 kg", substring = true)); capture("09b-ponto")
        compose.onNodeWithTag("progress-value").assert(hasText("60 kg"))
        compose.clickNode("Volume"); capture("10-evolucao-volume")

        // As estatísticas completas abrem em tela própria, e Voltar retorna à visão rápida.
        compose.onNodeWithTag("exercise-history-full").assertIsDisplayed().performClick()
        waitTag("exercise-screen"); compose.onNodeWithTag("exercise-history-quick").assertDoesNotExist()
        compose.onNodeWithTag("exercise-history-tab-PROGRESS").assertIsSelected(); capture("10b-completas")
        compose.onNodeWithTag("exercise-history-tab-SESSIONS").performClick(); waitTag("exercise-sessions")
        compose.onNodeWithContentDescription("Voltar").performClick()
        waitTag("exercise-history-quick"); compose.onNodeWithTag("exercise-screen").assertDoesNotExist()
        compose.onNodeWithContentDescription("Fechar histórico").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("exercise-history-quick").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("exercise-base-list").assertIsDisplayed()
    }

    /** RF-268 a RF-270: datas no Histórico e na edição de um treino, e as rodas do calendário mensal. */
    @Test fun datesAreChosenAndClearedInTheHistory() {
        val period = "history-filter-period"
        fun awaitPeriod(text: String) = compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag(period) and hasText(text)).fetchSemanticsNodes().isNotEmpty() }
        val format = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy")
        val old = monday.minusWeeks(3)
        tab("history"); waitTag(period)
        compose.onNodeWithTag("$period-clear").assertDoesNotExist()
        pick("period", "Personalizado"); waitTag("date-dialog"); compose.pickDates(old.minusDays(1), old)
        val label = "${format.format(old.minusDays(1))} a ${format.format(old)}"
        awaitPeriod(label); waitTag("history-filter-summary"); capture("20-periodo")
        compose.onNodeWithTag("history-filter-summary").assert(hasText("1 treino", substring = true))
        // Outro filtro continua quando só o período sai.
        pick("group", "Panturrilhas"); compose.onNodeWithTag(period).performScrollTo()
        compose.onNodeWithTag("$period-clear").performClick(); awaitPeriod("Período")
        compose.onNodeWithTag("date-dialog").assertDoesNotExist(); compose.onNodeWithTag("history-filter-dialog").assertDoesNotExist()
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("history-filter-summary") and hasText("7 treinos", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        // Um período pronto abre com as datas dele; limpar no seletor tira o filtro.
        pick("period", "Esta semana"); pick("period", "Personalizado"); waitTag("date-dialog")
        compose.onNodeWithTag("date-start").assert(hasContentDescription("Início: segunda-feira, ${monday.dayOfMonth} de ", substring = true))
        compose.onNodeWithTag("date-clear").performClick(); compose.onNodeWithTag("date-cancel").performClick(); awaitPeriod("Período")
        pick("group", "Todos"); waitTag("history-calendar")

        // Rodas do calendário mensal, só entre o primeiro treino e o mês atual.
        val first = YearMonth.from(monday.minusWeeks(6))
        compose.onNodeWithTag("calendar-title").performScrollTo().performClick(); waitTag("wheel-month"); capture("21-rodas-do-mes")
        compose.spinWheel("wheel-year", first.year); compose.spinWheel("wheel-month", first.monthValue)
        compose.onNodeWithTag("calendar-title").performClick(); waitTag("calendar-previous"); compose.onNodeWithTag("calendar-previous").assertIsNotEnabled()
        compose.onNodeWithTag("calendar-title").performClick(); waitTag("calendar-today")
        compose.onNodeWithTag("calendar-today").performScrollTo().performClick(); waitTag("calendar-next"); compose.onNodeWithTag("calendar-next").assertIsNotEnabled()

        // Data de um treino concluído: única e obrigatória.
        val latest = runBlocking { sessions.observeHistory().first().first() }
        compose.waitUntil(15_000) { runCatching { compose.onNodeWithTag("history-list").performScrollToNode(hasTestTag("history-row-${latest.id}")) }.isSuccess }
        compose.onNodeWithTag("history-row-${latest.id}").performClick(); compose.waitForNode("Detalhes do treino")
        compose.onNodeWithTag("history-detail-menu").performClick(); compose.onNodeWithTag("history-detail-edit").performClick()
        waitTag("history-edit-times"); compose.onNodeWithTag("history-edit-times").performClick(); waitTag("history-times-dialog"); compose.onNodeWithTag("history-times-date").performClick()
        waitTag("date-dialog"); compose.onNodeWithTag("date-clear").assertDoesNotExist(); capture("22-data-do-treino")
        compose.onNodeWithTag("date-day-$monday").assertIsSelected(); compose.pickDates(monday.minusDays(2)); compose.onNodeWithTag("history-times-save").performClick()
        fun LocalDate.at() = atTime(0, 5).atZone(ZoneId.systemDefault()).toInstant()
        compose.waitUntil(10_000) { runBlocking { sessions.observeSession(latest.id).first()!!.startedAt } == monday.minusDays(2).at() }
    }

    private fun pick(filter: String, option: String) {
        compose.onNodeWithTag("history-filter-$filter").performScrollTo().performClick()
        waitTag("history-filter-dialog")
        compose.onNode(hasScrollToNodeAction() and hasAnyAncestor(hasTestTag("history-filter-dialog"))).performScrollToNode(hasText(option))
        compose.onNode(hasText(option) and hasAnyAncestor(hasTestTag("history-filter-dialog"))).performClick()
        compose.waitForIdle()
    }
    private fun waitTag(tag: String) = compose.awaitTag(tag)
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
