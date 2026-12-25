package com.loggym.e2e

import android.graphics.Bitmap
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
import javax.inject.Inject

/** UX-FB-35 e UX-FB-36: abas das Estatísticas, caminho até o treino, recordes, séries previstas e legenda do calendário. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class StatisticsTabsFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var plans: PlanRepository
    @Inject lateinit var exercises: ExerciseRepository
    @Inject lateinit var sessions: SessionRepository
    @Inject lateinit var preferences: UserPreferencesRepository
    @Inject lateinit var database: LogGymDatabase
    private val arguments get() = InstrumentationRegistry.getArguments()
    private var push = 0L; private var pull = 0L; private var press = 0L; private var fly = 0L; private var row = 0L; private var pulldown = 0L
    private var lastPush = 0L

    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Bem-vindo ao LogGym")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            val plan = plans.createPlan("Plano S22"); plans.setActivePlan(plan)
            push = plans.addWorkout(plan, "Push"); pull = plans.addWorkout(plan, "Pull")
            press = create("Supino S22", MuscleGroup.CHEST_MID_LOWER to 100, MuscleGroup.TRICEPS to 50)
            fly = create("Crucifixo S22", MuscleGroup.CHEST to 100)
            row = create("Remada S22", MuscleGroup.UPPER_BACK to 100, MuscleGroup.BICEPS to 50)
            pulldown = create("Puxada S22", MuscleGroup.LATS to 100, MuscleGroup.BICEPS to 50)
            plans.addExerciseToWorkout(push, press, target(3)); plans.addExerciseToWorkout(push, fly, target(2))
            plans.addExerciseToWorkout(pull, row, target(3))
            // Mês passado: só Pull, um deles parcial. Hoje: dois Push e um Pull parcial com troca.
            val month = YearMonth.now().minusMonths(1)
            train(pull, month.atDay(10)) { row to List(3) { 40.0 to 8 } }
            train(pull, month.atDay(12), partial = true) { row to listOf(40.0 to 8) }
            train(push, null) { press to List(3) { 50.0 to 8 } }
            lastPush = train(push, null, skipFly = true) { press to List(3) { 50.0 to 10 } }
            train(pull, null, partial = true, swap = true) { pulldown to List(3) { 45.0 to 8 } }
        }
        compose.clickNode("Pular por enquanto")
    }

    private fun target(sets: Int) = ExerciseTarget.Repetitions(sets, 8, 10, Duration.ofSeconds(60))
    private suspend fun create(name: String, vararg muscles: Pair<MuscleGroupId, Int>) =
        (exercises.createCustom(ExerciseDraft(name, MuscleParticipations(muscles.toMap(), muscles.first().first))) as SaveExerciseResult.Saved).exerciseId

    private suspend fun train(workout: Long, day: LocalDate?, partial: Boolean = false, skipFly: Boolean = false, swap: Boolean = false,
        work: () -> Pair<Long, List<Pair<Double, Int>>>): Long {
        assertTrue(sessions.startSession(workout) is StartSessionResult.Started)
        val draft = sessions.observeDraft().first()!!
        if (swap) sessions.replaceSessionExercise(draft.id, draft.exercises[0].id, pulldown, target(3))
        val (exercise, sets) = work()
        val current = sessions.observeDraft().first()!!
        current.exercises.single { it.exerciseId == exercise }.sets.zip(sets).forEach { (set, value) ->
            sessions.saveSetAndSetCompleted(set.id, SetValues(value.first, value.second), true)
        }
        if (!skipFly) current.exercises.firstOrNull { it.exerciseId == fly }?.sets?.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(12.0, 10), true) }
        sessions.finishSession(draft.id, partial = partial)
        if (day != null) {
            val start = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            database.openHelper.writableDatabase.execSQL("UPDATE sessions SET started_at = $start, finished_at = ${start + 3_600_000} WHERE id = ${draft.id}")
        }
        return draft.id
    }

    @Test fun tabsLeadToTheWorkoutsBehindEachNumber() {
        tab("statistics")
        compose.awaitTag("week-card"); capture("01-geral")
        // Hoje: 3 + 2, 3 e 3 séries; um recorde de repetições; 11 das 13 previstas.
        compose.onNodeWithTag("week-sets").assert(hasText("11"))
        compose.onNodeWithTag("week-records").assert(hasText("1"))
        compose.onNodeWithTag("week-plan").assert(hasText("84%"))
        scrollTo("durations-card"); capture("02-geral-duracao")

        // Músculos → detalhe → Histórico filtrado com o mesmo número.
        scrollTo("week-sets"); compose.onNodeWithTag("week-sets").performClick()
        compose.awaitTag("muscles-card"); compose.onNodeWithTag("statistics-tab-MUSCLES").assertIsSelected()
        compose.onNode(hasText("7 dias") and hasClickAction()).performClick()
        capture("03-musculos")
        compose.onNodeWithTag("muscle-chest").performScrollTo().performClick()
        compose.awaitTag("muscle-volume")
        // Peito: 6 séries de supino e 2 de crucifixo, todas diretas, em uma semana.
        compose.onNodeWithTag("muscle-total", useUnmergedTree = true).assert(hasText("8")); capture("04-musculo")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-weeks")); capture("05-musculo-semanas")
        compose.waitForNode("Peito (sem subgrupo)"); capture("06-musculo-subgrupos")
        compose.waitForNode("Exercícios que contribuíram"); compose.waitForNode("Crucifixo S22"); capture("07-musculo-exercicios")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-open-history"))
        compose.onNodeWithTag("muscle-open-history").performScrollTo().performClick()
        compose.awaitTag("history-filter-summary"); capture("08-historico-filtrado")
        compose.onNodeWithTag("tab-history").assertIsSelected()
        compose.onNodeWithTag("history-filter-summary").assert(hasText("2 treinos", substring = true)).assert(hasText("8 séries", substring = true))

        // A aba volta como estava, no detalhe do músculo.
        tab("statistics"); compose.awaitTag("muscle-volume"); compose.pressBackWhenWindowFocused()
        compose.awaitTag("muscles-card")

        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick()
        compose.awaitTag("statistics-search"); capture("09-exercicios")
        compose.onNodeWithTag("statistics-search").performTextInput("supino s22"); compose.hideKeyboard()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("standing-$row").fetchSemanticsNodes().isEmpty() }
        compose.awaitTag("standing-$press"); capture("10-busca")
        compose.onNodeWithTag("standing-$press").assert(hasText("Topo da meta em todas as séries", substring = true)).assert(hasText("50 kg × 10", substring = true)).assert(hasText("Recorde no último treino", substring = true)).performClick()
        compose.awaitTag("exercise-records"); compose.onNodeWithTag("exercise-history-tab-2").assertIsSelected()
        compose.onNodeWithTag("records-best", useUnmergedTree = true).assert(hasText("50 kg × 10")); compose.onNodeWithTag("records-top").assertExists(); capture("11-recordes")
        compose.activityRule.scenario.recreate()
        compose.awaitTag("exercise-records")
        compose.onNodeWithTag("exercise-history-tab-1").performClick(); compose.awaitTag("progress-chart")
        compose.clickNode("Repetições na carga"); compose.awaitTag("progress-loads")
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("progress-value") and hasText("10 rep.")).fetchSemanticsNodes().isNotEmpty() }
        capture("12-repeticoes-na-carga")
        // A folha é uma janela própria: voltar fecha só ela.
        androidx.test.espresso.Espresso.pressBack()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("progress-chart").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("statistics-tab-PLAN").performScrollTo().performClick()
        compose.awaitTag("plan-total"); capture("13-plano")
        compose.onNodeWithTag("plan-total").assert(hasAnyDescendant(hasText("11 de 13 séries previstas", substring = true)))
        scrollTo("plan-skipped"); compose.onNodeWithTag("plan-skipped").assert(hasAnyDescendant(hasText("1 de 2 vezes")))
        scrollTo("plan-changes"); compose.waitForNode("Remada S22 → Puxada S22"); capture("14-plano-trocas")
        // Treinos de semanas anteriores entram em 12 semanas; todos foram feitos com o previsto guardado.
        scrollTo("statistics-period"); compose.onNode(hasText("12 semanas") and hasClickAction()).performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("15 de 19 séries previstas", substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodesWithTag("plan-without-data").fetchSemanticsNodes().isEmpty())
        scrollTo("plan-session-$lastPush"); compose.onNodeWithTag("plan-session-$lastPush").performScrollTo().performClick()
        compose.waitForNode("Detalhes do treino"); compose.awaitTag("history-detail-plan"); capture("15-treino")
        compose.onNodeWithTag("history-detail-plan").assert(hasText("3 de 5 séries previstas"))
        compose.onNodeWithTag("history-detail-plan-missing").assert(hasText("Faltou: Crucifixo S22 (0 de 2)"))
        // Voltar retorna ao Plano; excluir leva à lista, onde dá para desfazer.
        compose.pressBackWhenWindowFocused(); compose.awaitTag("plan-session-$lastPush")
        compose.onNodeWithTag("plan-session-$lastPush").performScrollTo().performClick(); compose.waitForNode("Detalhes do treino")
        compose.onNodeWithTag("history-detail-menu").performClick(); compose.onNodeWithTag("history-detail-delete").performClick()
        compose.onNodeWithTag("delete-session-confirm").performClick()
        compose.clickNode("Desfazer"); compose.awaitTag("history-list")
        compose.waitUntil(10_000) { runBlocking { sessions.observeSession(lastPush).first() } != null }
    }

    @Test fun calendarLegendFollowsTheVisibleMonth() {
        tab("history")
        // Em tela pequena a legenda fica abaixo da área visível e só existe depois de rolar.
        fun showLegend(name: String) = compose.waitUntil(15_000) {
            runCatching { compose.onNodeWithTag("history-list").performScrollToNode(hasTestTag("calendar-legend")) }
            compose.onAllNodes(hasText(name) and hasAnyAncestor(hasTestTag("calendar-legend"))).fetchSemanticsNodes().isNotEmpty()
        }
        showLegend("Push"); capture("20-legenda")
        fun legend(text: String) = compose.onAllNodes(hasText(text) and hasAnyAncestor(hasTestTag("calendar-legend"))).fetchSemanticsNodes().size
        assertEquals(listOf(1, 0, 0), listOf(legend("Push"), legend("Pull"), legend("Parcial")))
        compose.onNodeWithTag("history-list").performScrollToNode(hasTestTag("history-calendar"))
        compose.onNodeWithTag("calendar-previous").performScrollTo().performClick()
        showLegend("Pull")
        assertEquals(listOf(0, 1), listOf(legend("Push"), legend("Parcial"))); capture("21-legenda-anterior")
    }

    @Test fun finishingShowsTheRecordsOfTheWorkoutAtHome() {
        runBlocking {
            assertTrue(sessions.startSession(push) is StartSessionResult.Started)
            sessions.observeDraft().first()!!.exercises.forEach { exercise ->
                exercise.sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(if (exercise.exerciseId == press) 55.0 else 12.0, 8), true) }
            }
        }
        compose.clickNode("Retomar"); compose.clickNode("Finalizar")
        compose.awaitTag("home-finished-records"); capture("30-home")
        compose.onNodeWithTag("home-finished-records").assertIsDisplayed().assert(hasAnyDescendant(hasText("1 recorde")))
            .assert(hasAnyDescendant(hasText("Supino S22: 55 kg × 8"))).assert(!hasAnyDescendant(hasText("Crucifixo S22", substring = true)))
    }

    private fun scrollTo(tag: String) { compose.onNodeWithTag("statistics-list").performScrollToNode(hasTestTag(tag)); compose.waitForIdle() }
    private fun tab(name: String) { compose.awaitTag("tab-$name"); compose.onNodeWithTag("tab-$name").performClick(); compose.waitForIdle() }

    /** Capturas opcionais para conferência visual; nunca são asserções. */
    private fun capture(name: String) {
        val label = arguments.getString("evidenceTheme") ?: return
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val scale = instrumentation.targetContext.resources.configuration.fontScale
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "statistics-evidence/$label-$scale").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
