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
    private var lastPush = 0L; private var planId = 0L

    @Before fun setup() {
        hilt.inject(); compose.waitForNode("Escolha seu plano")
        runBlocking {
            preferences.setThemeMode(if (arguments.getString("evidenceTheme") == "dark") ThemeMode.DARK else ThemeMode.LIGHT)
            val plan = plans.createPlan("Plano S22"); plans.setActivePlan(plan); planId = plan
            push = plans.addWorkout(plan, "Push"); pull = plans.addWorkout(plan, "Pull")
            press = create("Supino S22", MuscleGroup.CHEST_MID_LOWER to 100, MuscleGroup.TRICEPS to 50)
            fly = create("Crucifixo S22", MuscleGroup.CHEST to 100)
            row = create("Remada S22", MuscleGroup.RHOMBOIDS to 100, MuscleGroup.BICEPS to 50)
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
        compose.clickNode("Pular")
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
        compose.choosePeriod("statistics-window", "DAYS_7", "Últimos 7 dias")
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
        compose.onNodeWithTag("history-filter-summary").assert(hasText("2 treinos", substring = true)).assert(hasText("8 séries", substring = true))

        // Abrir um treino e voltar mantém o filtro; a seta volta ao músculo, no mesmo período e no mesmo ponto da tela.
        compose.openHistorySession("Push"); compose.waitForNode("Detalhes do treino"); compose.pressBackWhenWindowFocused()
        compose.awaitTag("history-list"); compose.onNodeWithTag("history-list").performScrollToNode(hasTestTag("history-filter-summary"))
        compose.onNodeWithTag("history-filter-summary").assert(hasText("2 treinos", substring = true))
        compose.clickNode("Voltar")
        compose.awaitTag("muscle-detail"); compose.onNodeWithTag("muscle-open-history").assertIsDisplayed()
        // O gesto do sistema faz o mesmo caminho, e o período continua em 7 dias.
        compose.onNodeWithTag("muscle-open-history").performClick(); compose.awaitTag("history-filter-summary")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("muscle-detail")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("statistics-window"))
        compose.awaitPeriod("statistics-window", "Últimos 7 dias")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("muscles-card")
        // A aba Histórico não recebeu o filtro.
        tab("history"); compose.awaitTag("history-calendar"); tab("statistics"); compose.awaitTag("muscles-card")

        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick()
        compose.awaitTag("statistics-search"); capture("09-exercicios")
        compose.onNodeWithTag("statistics-search").performTextInput("supino s22"); compose.hideKeyboard()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("standing-$row").fetchSemanticsNodes().isEmpty() }
        compose.awaitTag("standing-$press"); capture("10-busca")
        compose.onNodeWithTag("standing-$press").assert(hasText("Topo da meta em todas as séries", substring = true)).assert(hasText("50 kg × 10", substring = true)).assert(hasText("Recorde no último treino", substring = true)).performClick()
        // Abre na evolução; Recordes é a segunda aba.
        compose.awaitTag("exercise-progress"); compose.onNodeWithTag("exercise-history-tab-PROGRESS").assertIsSelected()
        compose.onNodeWithTag("exercise-history-tab-RECORDS").performClick(); compose.awaitTag("exercise-records")
        compose.onNodeWithTag("records-best", useUnmergedTree = true).assert(hasText("50 kg × 10")); compose.onNodeWithTag("records-top").assertExists(); capture("11-recordes")
        compose.activityRule.scenario.recreate()
        compose.awaitTag("exercise-records")
        compose.onNodeWithTag("exercise-history-tab-PROGRESS").performClick(); compose.awaitTag("progress-chart")
        compose.clickNode("Repetições na carga"); compose.awaitTag("progress-loads")
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("progress-value") and hasText("10 rep.")).fetchSemanticsNodes().isNotEmpty() }
        capture("12-repeticoes-na-carga")
        // Voltar pela seta mantém a busca.
        compose.clickNode("Voltar"); compose.awaitTag("statistics-search")
        compose.onNodeWithTag("statistics-search").assert(hasText("supino s22", substring = true))
        assertTrue(compose.onAllNodesWithTag("standing-$row").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("statistics-tab-PLAN").performScrollTo().performClick()
        compose.awaitTag("plan-total"); capture("13-plano")
        compose.onNodeWithTag("plan-total").assert(hasAnyDescendant(hasText("11 de 13 séries previstas", substring = true)))
        scrollTo("plan-skipped"); compose.onNodeWithTag("plan-skipped").assert(hasAnyDescendant(hasText("1 de 2 vezes")))
        scrollTo("plan-changes"); compose.waitForNode("Remada S22 → Puxada S22"); capture("14-plano-trocas")
        // Treinos de semanas anteriores entram em 12 semanas; todos foram feitos com o previsto guardado.
        scrollTo("statistics-period"); compose.choosePeriod("statistics-period", "TWELVE_WEEKS", "Últimas 12 semanas")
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

    @Test fun exercisesFilterByGroupAndKeepEverythingWhenComingBack() {
        // Uma divisão longa, para a lista rolar em qualquer tela.
        val extras = runBlocking {
            val workout = plans.addWorkout(plans.observeActivePlan().first()!!.id, "Pernas")
            val ids = List(12) { create("Agachamento ${it + 1} S22", MuscleGroup.QUADS to 100) }
            // A puxada entra aqui porque o outro treino dela é parcial, que fica fora dos recordes.
            (ids + pulldown).forEach { plans.addExerciseToWorkout(workout, it, target(1)) }
            assertTrue(sessions.startSession(workout) is StartSessionResult.Started)
            val draft = sessions.observeDraft().first()!!
            draft.exercises.forEach { sessions.saveSetAndSetCompleted(it.sets.single().id, SetValues(60.0, 8), true) }
            sessions.finishSession(draft.id, partial = false); ids
        }
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick(); compose.awaitTag("statistics-search")
        assertTrue(compose.onAllNodesWithTag("statistics-subgroup").fetchSemanticsNodes().isEmpty())

        choose("statistics-group", "Costas"); awaitRows(row to true, pulldown to true, press to false); capture("40-grupo")
        choose("statistics-subgroup", "Dorsais"); awaitRows(pulldown to true, row to false); capture("41-subgrupo")
        // Trocar de grupo desfaz o subgrupo; busca sem resultado oferece limpar tudo.
        choose("statistics-group", "Peito"); awaitRows(press to true, fly to true, pulldown to false)
        compose.onNodeWithTag("statistics-search").performTextInput("remada"); compose.hideKeyboard()
        compose.waitForNode("Nenhum exercício feito com estes filtros."); capture("42-sem-resultado")
        compose.onNodeWithTag("exercises-clear").performClick(); awaitRows(extras.first() to true)

        choose("statistics-group", "Quadríceps"); awaitRows(extras.first() to true, press to false)
        compose.onNodeWithTag("statistics-order").performClick(); compose.onNodeWithTag("statistics-order-LONGEST_WITHOUT_RECORD").performClick()
        val last = "standing-${extras.last()}"
        scrollTo(last); compose.onNodeWithTag(last).performClick()
        compose.awaitTag("exercise-screen"); compose.onNodeWithTag("exercise-history-tab-PROGRESS").assertIsSelected(); capture("43-exercicio")
        compose.onNodeWithTag("exercise-history-tab-SESSIONS").performClick(); compose.awaitTag("exercise-sessions"); capture("44-exercicio-treinos")
        compose.pressBackWhenWindowFocused()
        // A mesma linha continua à vista, com o grupo e a ordem escolhidos.
        compose.awaitTag(last); compose.onNodeWithTag(last).assertIsDisplayed()
        scrollTo("statistics-group"); compose.onNodeWithTag("statistics-group").assert(hasContentDescription("Músculo: Quadríceps"))
        scrollTo("statistics-order"); compose.onNodeWithTag("statistics-order").assert(hasContentDescription("Ordenar por: Há mais tempo sem recorde"))
        compose.activityRule.scenario.recreate()
        compose.awaitTag("statistics-group"); compose.onNodeWithTag("statistics-group").assert(hasContentDescription("Músculo: Quadríceps"))
    }

    /** UX-FB-56: glúteo do agachamento é direto, a martelo tem linha própria em Braquial, e a abdução conta só em Glúteos. */
    @Test fun fullParticipationIsDirectAndSplitMusclesHaveTheirOwnRow() {
        runBlocking {
            val legs = plans.addWorkout(plans.observeActivePlan().first()!!.id, "Legs")
            fun native(key: String) = com.loggym.data.seed.NativeExercises.byKey.getValue(key).let {
                ExerciseChoice.New(VariationDraft(it.catalog.parentKey, it.catalog.type, it.equipment, it.isUnilateral, it.isAlternating, muscles = it.muscles, traits = it.traits)) }
            listOf("agachamento_livre" to 4, "cadeira_abdutora" to 3, "rosca_martelo" to 3, "hiperextensao_lombar" to 2).forEach { (key, sets) -> plans.addExerciseToWorkout(legs, native(key), target(sets)) }
            assertTrue(sessions.startSession(legs) is StartSessionResult.Started)
            val draft = sessions.observeDraft().first()!!
            draft.exercises.flatMap { it.sets }.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(20.0, 10), true) }
            sessions.finishSession(draft.id)
        }
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-MUSCLES").performScrollTo().performClick(); compose.awaitTag("muscles-card")
        compose.choosePeriod("statistics-window", "DAYS_7", "Últimos 7 dias")
        compose.onNodeWithTag("muscle-brachialis").performScrollTo(); capture("60-braquial")
        compose.onNodeWithTag("muscle-abductors").assertDoesNotExist()
        compose.onNodeWithTag("muscle-glutes").performScrollTo().performClick(); compose.awaitTag("muscle-volume")
        compose.onNodeWithTag("muscle-total", useUnmergedTree = true).assert(hasText("8")); capture("61-gluteos")
        // Agachamento 4 e abdução 3 diretas; hiperextensão lombar 2 × 0,5 indireta.
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-parts")); capture("62-gluteos-partes")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-contributors"))
        fun sum(series: String, value: String) = compose.onNode(hasText(value) and hasText("Séries", substring = true) and hasAnyAncestor(hasTestTag("contributors-$series"))).assertExists()
        sum("DIRECT", "7"); sum("INDIRECT", "1")
        compose.waitForNode("Séries indiretas"); capture("63-gluteos-exercicios")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("muscles-card")
        val hammer = runBlocking { exercises.observeAll().first().single { it.name == "Rosca martelo com halteres" }.id }
        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick(); compose.awaitTag("statistics-search")
        choose("statistics-group", "Braquial"); awaitRows(hammer to true, press to false); capture("64-filtro-braquial")
    }

    @Test fun musclesAreSortedAndFollowTheChosenDates() {
        // Bíceps com séries diretas e indiretas, para a barra ter as duas partes.
        runBlocking {
            val arms = plans.addWorkout(plans.observeActivePlan().first()!!.id, "Braços"); val curl = create("Rosca S22", MuscleGroup.BICEPS to 100)
            plans.addExerciseToWorkout(arms, curl, target(2)); train(arms, null) { curl to List(2) { 12.0 to 10 } }
        }
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-MUSCLES").performScrollTo().performClick(); compose.awaitTag("muscles-card")
        fun top(group: String) = compose.onNodeWithTag("muscle-$group").fetchSemanticsNode().positionInRoot.y
        assertTrue("maior volume primeiro", top("chest") < top("back"))
        compose.onNodeWithTag("muscles-order").performScrollTo().performClick(); capture("50-ordem")
        compose.onNodeWithTag("muscles-order-NAME").performClick()
        compose.waitUntil(10_000) { top("biceps") < top("back") && top("back") < top("chest") && top("chest") < top("triceps") }
        compose.onNodeWithTag("muscles-order").assert(hasContentDescription("Ordenar por: Alfabética")); capture("51-alfabetica")

        compose.onNodeWithTag("muscle-biceps").performScrollTo().performClick(); compose.awaitTag("muscle-volume"); capture("51b-diretas-e-indiretas")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-weeks")); capture("51c-colunas")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("muscles-card")

        // Mês passado só teve Pull: 3 séries em um treino completo e 1 em um parcial.
        val month = YearMonth.now().minusMonths(1)
        scrollTo("statistics-window"); compose.choosePeriod("statistics-window", "custom")
        compose.awaitTag("date-dialog"); capture("52-calendario")
        compose.pickDates(month.atDay(1), month.atEndOfMonth())
        val label = month.atDay(1).label() + " a " + month.atEndOfMonth().label()
        awaitCustom(label)
        // Sem série de peito e sem meta registrada naquele mês, o grupo sai da lista em vez de aparecer com a meta de hoje.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("muscle-chest").fetchSemanticsNodes().isEmpty() && compose.onAllNodesWithTag("muscle-back").fetchSemanticsNodes().isNotEmpty() }
        capture("53-personalizado")
        compose.onNodeWithTag("muscle-back").performScrollTo().performClick(); compose.awaitTag("muscle-volume")
        awaitCustom(label)
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasText("Total no período: 4 séries equivalentes.")); capture("54-musculo-personalizado")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-weeks")); compose.waitForNode("Semanas do período"); capture("55-semanas-do-periodo")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-open-history"))
        compose.onNodeWithTag("muscle-open-history").performScrollTo().performClick(); compose.awaitTag("history-filter-summary")
        compose.onNodeWithTag("history-filter-period").assert(hasContentDescription("Período: $label"))
        compose.onNodeWithTag("history-filter-summary").assert(hasText("4 séries · 2 treinos")); capture("56-historico-do-periodo")
        // Excluir daqui volta para esta lista, com o filtro, e ainda dá para desfazer.
        compose.openHistorySession("Pull"); compose.waitForNode("Detalhes do treino")
        compose.onNodeWithTag("history-detail-menu").performClick(); compose.onNodeWithTag("history-detail-delete").performClick()
        compose.onNodeWithTag("delete-session-confirm").performClick()
        compose.clickNode("Desfazer"); compose.onNodeWithTag("history-list").performScrollToNode(hasTestTag("history-filter-summary"))
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("history-filter-summary") and hasText("4 séries · 2 treinos")).fetchSemanticsNodes().isNotEmpty() }

        // Do músculo ao exercício e de volta, no mesmo ponto; depois, à lista ordenada e com as datas.
        compose.clickNode("Voltar"); compose.awaitTag("muscle-detail"); compose.waitForNode("Remada S22")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-contributors"))
        compose.clickNode("Remada S22"); compose.awaitTag("exercise-screen"); compose.onNodeWithTag("exercise-history-tab-PROGRESS").assertIsSelected()
        compose.clickNode("Voltar"); compose.awaitTag("muscle-contributors"); compose.onNodeWithText("Remada S22").assertIsDisplayed()
        compose.pressBackWhenWindowFocused(); compose.awaitTag("muscles-card")
        compose.onNodeWithTag("muscles-order").assert(hasContentDescription("Ordenar por: Alfabética"))
        scrollTo("statistics-window"); awaitCustom(label)
        // Uma janela pronta substitui as datas sem abrir o seletor, e o detalhe tem o próprio período.
        compose.onNodeWithTag("muscle-back").performScrollTo().performClick(); compose.awaitTag("muscle-volume")
        compose.choosePeriod("statistics-window", "DAYS_30")
        compose.onNodeWithTag("date-dialog").assertDoesNotExist(); compose.awaitPeriod("statistics-window", "Últimos 30 dias")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("muscles-card")
        scrollTo("statistics-window"); awaitCustom(label); compose.choosePeriod("statistics-window", "custom")
        compose.awaitTag("date-dialog"); compose.onNodeWithTag("date-clear").performClick()
        compose.onNodeWithTag("date-cancel").assert(hasText("Fechar")).performClick()
        compose.awaitPeriod("statistics-window", "Últimos 30 dias")
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("muscle-chest") and !hasContentDescription("0 diretas", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    /** UX-FB-40: aumentar a meta hoje não muda o passado; escolher uma versão leva o período aos dias dela. */
    @Test fun planChangesKeepThePastTargetAndVersionsCanBeCompared() {
        val today = LocalDate.now()
        fun millis(day: LocalDate) = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val first = today.minusDays(40); val change = today.minusDays(10)
        runBlocking {
            val item = plans.observeActivePlan().first()!!.workouts.first { it.id == push }.exercises.first { it.exercise.id == press }
            plans.updateWorkoutExercise(item.id, target(6))
            val ids = plans.observePlanVersions().first().sortedBy { it.id }.map { it.id }; assertEquals(2, ids.size)
            database.openHelper.writableDatabase.apply {
                execSQL("UPDATE plan_versions SET started_at = ${millis(first)}, ended_at = ${millis(change)} WHERE id = ${ids[0]}")
                execSQL("UPDATE plan_versions SET started_at = ${millis(change)} WHERE id = ${ids[1]}")
            }
            // A consulta observada só é refeita com uma escrita pelo Room.
            plans.renamePlan(plans.observeActivePlan().first()!!.id, "Plano S22")
        }
        fun awaitPlan(value: String) = compose.waitUntil(10_000) {
            compose.onAllNodes(hasTestTag("muscle-chest") and hasContentDescription("plano $value", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-MUSCLES").performScrollTo().performClick(); compose.awaitTag("muscles-card")
        compose.choosePeriod("statistics-window", "DAYS_7", "Últimos 7 dias"); awaitPlan("8"); capture("70-meta-da-epoca")
        val old = first.label() + " a " + change.minusDays(1).label()
        compose.onNodeWithTag("muscles-compare").performScrollTo().performClick(); compose.awaitTag("history-filter-dialog"); capture("71-versoes")
        compose.onNode(hasText("Meta de cada época") and hasAnyAncestor(hasTestTag("history-filter-dialog"))).assertIsSelected()
        compose.onNode(hasText("Plano S22 · $old · 8 séries")).performClick()
        awaitPlan("5"); awaitCustom(old); capture("72-versao-antiga")
        // O detalhe herda a versão, e a escolha resiste à recriação e à volta.
        compose.onNodeWithTag("muscle-chest").performScrollTo().performClick(); compose.awaitTag("muscle-volume")
        compose.onNodeWithTag("muscles-compare").assert(hasContentDescription("Versão do plano: $old · Plano S22"))
        compose.activityRule.scenario.recreate(); compose.awaitTag("muscle-volume")
        compose.onNodeWithTag("muscles-compare-clear").performClick(); compose.awaitPeriod("statistics-window", "Últimos 30 dias")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-weeks-chart")); capture("73-meta-por-semana")
        val chart = compose.onNodeWithTag("muscle-weeks-chart").performScrollTo()
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 4f, height / 2f)) }; compose.awaitTag("chart-callout")
        compose.onNodeWithTag("chart-callout").assert(hasContentDescription("plano 8", substring = true)); capture("74-coluna-com-meta")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("muscles-card")
        scrollTo("statistics-window"); compose.onNodeWithTag("muscles-compare").assert(hasContentDescription("Versão do plano: $old · Plano S22"))
        // Outro período mantém a versão; o X volta à meta de cada época e deixa o período escolhido.
        compose.choosePeriod("statistics-window", "DAYS_7", "Últimos 7 dias"); awaitPlan("5")
        compose.onNodeWithTag("muscles-compare-clear").performClick(); awaitPlan("8")
        compose.awaitPeriod("statistics-window", "Últimos 7 dias")
    }

    private fun awaitCustom(text: String) = compose.awaitPeriod("statistics-window", text)
    private fun LocalDate.label() = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy").format(this)
    private fun choose(tag: String, option: String) {
        scrollTo("statistics-group"); compose.onNodeWithTag(tag).performClick(); compose.awaitTag("history-filter-dialog")
        val inDialog = hasAnyAncestor(hasTestTag("history-filter-dialog"))
        compose.onNode(hasScrollToNodeAction() and inDialog).performScrollToNode(hasText(option))
        compose.onNode(hasText(option) and inDialog).performClick(); compose.waitForIdle()
    }
    /** Em tela pequena só parte da lista existe: rola até quem deve aparecer antes de conferir quem não deve. */
    private fun awaitRows(vararg rows: Pair<Long, Boolean>) {
        rows.filter { it.second }.forEach { (id) ->
            compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("statistics-list").performScrollToNode(hasTestTag("standing-$id")) }.isSuccess }
        }
        rows.filterNot { it.second }.forEach { (id) ->
            assertTrue("standing-$id", runCatching { compose.onNodeWithTag("statistics-list").performScrollToNode(hasTestTag("standing-$id")) }.isFailure)
        }
        scrollTo("statistics-search")
    }

    /** RF-272 e RF-273: ícone, legenda e coluna respondem ao toque real, abrem perto do que explicam e fecham no segundo toque. */
    @Test fun explanationsAndColumnsOpenAndCloseWithTheSameTap() {
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-MUSCLES").performScrollTo().performClick(); compose.awaitTag("muscles-card")
        val title = "Séries por semana"
        val info = compose.onNodeWithTag("info-$title", useUnmergedTree = true); info.performScrollTo()
        info.assert(hasAnyDescendant(hasContentDescription("Explicação: $title")))
        assertTrue(compose.onAllNodesWithTag("tooltip").fetchSemanticsNodes().isEmpty())
        val at = info.center(); tap(at); compose.awaitTag("tooltip"); capture("60-explicacao")
        info.assert(hasAnyDescendant(hasContentDescription("Fechar explicação: $title")))
        val screen = compose.activity.resources.displayMetrics
        compose.onNodeWithTag("tooltip").fetchSemanticsNode().let {
            assertTrue("${it.positionOnScreen} ${it.size}", it.positionOnScreen.x >= 0 && it.positionOnScreen.x + it.size.width <= screen.widthPixels)
        }
        tap(at); awaitGone("tooltip"); info.assert(hasAnyDescendant(hasContentDescription("Explicação: $title")))
        for ((name, text) in listOf("DIRECT" to "é o principal", "INDIRECT" to "não é o principal", "PLAN" to "meta de cada época")) {
            val item = compose.onNodeWithTag("legend-$name").performScrollTo().center()
            tap(item); compose.awaitTag("tooltip"); compose.onNodeWithTag("tooltip").assert(hasText(text, substring = true) or hasAnyDescendant(hasText(text, substring = true)))
            capture("61-legenda-$name"); tap(item); awaitGone("tooltip")
        }

        // Tríceps: 6 séries indiretas de supino, cada uma valendo metade.
        compose.onNodeWithTag("muscle-triceps").performScrollTo().performClick(); compose.awaitTag("muscle-volume"); capture("62-triceps")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-weeks-chart"))
        val chart = compose.onNodeWithTag("muscle-weeks-chart").performScrollTo()
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 4f, height / 2f)) }
        compose.awaitTag("chart-callout"); capture("63-coluna")
        compose.onNodeWithTag("chart-callout").assert(hasText("Semana de", substring = true)).assert(hasContentDescription("0 diretas · 3 indiretas · plano 1,5"))
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 4f, height / 2f)) }; awaitGone("chart-callout")
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 4f, height / 2f)) }; compose.awaitTag("chart-callout")
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width / 2f, height / 2f)) }
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("chart-callout") and hasContentDescription("0 diretas · 0 indiretas")).fetchSemanticsNodes().isNotEmpty() }
        // Fora das colunas também fecha.
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(1f, height / 2f)) }; awaitGone("chart-callout")
        compose.onNodeWithTag("muscle-detail").performScrollToNode(hasTestTag("muscle-contributors"))
        compose.waitForNode("Séries indiretas"); capture("64-contribuiram")
        assertTrue(compose.onAllNodesWithText("Séries diretas").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Supino S22").assert(hasText("6 séries × fator 0,5")).assert(hasText("3"))
    }

    /** RF-274 e RF-275: plano, divisão, ordem por nome e o X de cada filtro. */
    @Test fun exercisesFollowThePlanAndTheWorkoutTheyWereDoneIn() {
        val (old, curl) = runBlocking {
            val active = plans.observeActivePlan().first()!!.id
            val old = plans.createPlan("Plano antigo"); val arms = plans.addWorkout(old, "Push"); val curl = create("Ábaco S22", MuscleGroup.BICEPS to 100)
            plans.addExerciseToWorkout(arms, curl, target(2)); plans.setActivePlan(old)
            train(arms, null) { curl to List(2) { 12.0 to 10 } }; plans.setActivePlan(active); old to curl
        }
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick(); compose.awaitTag("statistics-search")
        // A puxada só foi feita em treino parcial: aparece, sem marca.
        awaitRows(press to true, row to true, curl to true, pulldown to true)
        scrollTo("standing-$pulldown"); compose.onNodeWithTag("standing-$pulldown").assert(hasText("Só em treino parcial", substring = true)); scrollTo("statistics-search")
        compose.onNodeWithTag("statistics-workout").assertDoesNotExist(); compose.onNodeWithTag("statistics-plan-clear").assertDoesNotExist()
        compose.onNodeWithTag("statistics-order").performClick(); compose.onNodeWithTag("statistics-order-NAME").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("standing-$curl").fetchSemanticsNodes().isNotEmpty() }; capture("70-nome")

        choose("statistics-plan", "Plano S22 (ativo)"); awaitRows(press to true, row to true, curl to false)
        choose("statistics-workout", "Push"); awaitRows(press to true, fly to true, row to false, curl to false); capture("71-divisao")
        // Combina com o grupo; o X do grupo tira só ele.
        choose("statistics-group", "Costas"); compose.waitForNode("Nenhum exercício feito com estes filtros."); capture("72-vazio")
        scrollTo("statistics-group"); compose.onNodeWithTag("statistics-group-clear").performClick(); awaitRows(press to true, row to false)
        compose.onNodeWithTag("history-filter-dialog").assertDoesNotExist()
        compose.onNodeWithTag("statistics-group").assert(hasText("Músculo"))
        compose.onNodeWithTag("statistics-workout-clear").performClick(); awaitRows(row to true, curl to false)
        // O Push do plano inativo não se mistura com o do ativo.
        choose("statistics-plan", "Plano antigo"); awaitRows(curl to true, press to false)
        choose("statistics-workout", "Push"); awaitRows(curl to true, press to false)
        compose.onNodeWithTag("statistics-plan-clear").performClick(); awaitRows(curl to true, press to true); compose.onNodeWithTag("statistics-workout").assertDoesNotExist()
        runBlocking { plans.deletePlan(old) }
        choose("statistics-plan", "Plano antigo (excluído)"); awaitRows(curl to true, press to false); capture("73-excluido")
    }

    /** RF-276 e RF-277: comparação com o primeiro treino e o anterior, sem zero solto, e o treino de cada ponto. */
    @Test fun progressComparesWorkoutsAndNamesEachPoint() {
        val latest = runBlocking { train(push, null) { press to List(3) { 45.0 to 12 } } }
        // O gráfico posiciona por segundo: dois treinos criados no mesmo segundo cairiam no mesmo ponto.
        database.openHelper.writableDatabase.execSQL("UPDATE sessions SET started_at = started_at + 60000, finished_at = finished_at + 60000 WHERE id = $latest")
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick(); compose.awaitTag("statistics-search")
        scrollTo("standing-$press"); compose.onNodeWithTag("standing-$press").performClick(); compose.awaitTag("exercise-progress")
        // O painel aparece antes dos dados.
        compose.awaitTag("progress-since-first")
        compose.onNodeWithTag("progress-since-first").assert(hasText("−5 kg em relação ao primeiro treino do período"))
        compose.onNodeWithTag("progress-since-previous").assert(hasText("−5 kg em relação ao treino anterior")); capture("80-reducao")
        compose.onNodeWithTag("progress-legend").performScrollTo().assert(hasAnyDescendant(hasText("Push")))
        val chart = compose.onNodeWithTag("progress-chart").performScrollTo()
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 10f, height / 2f)) }
        compose.awaitTag("chart-callout"); capture("81-ponto")
        compose.onNodeWithTag("chart-callout").assert(hasText("Push · 45 kg")).assert(hasText("Plano S22", substring = true))
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 10f, height / 2f)) }; awaitGone("chart-callout")
        // Repetições e carga não se misturam; a carga mais usada tem dois treinos, com aumento.
        compose.clickNode("Repetições na carga"); compose.awaitTag("progress-loads"); compose.clickNode("50 kg")
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("progress-since-previous") and hasText("+2 rep. em relação ao treino anterior com esta carga")).fetchSemanticsNodes().isNotEmpty() }
        capture("82-aumento")
        compose.clickNode("45 kg")
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Dados insuficientes para comparação.").fetchSemanticsNodes().isNotEmpty() }; capture("83-insuficiente")
        compose.onNodeWithTag("progress-since-first").assertDoesNotExist()
        compose.pressBackWhenWindowFocused(); compose.awaitTag("statistics-list")
        scrollTo("standing-$fly"); compose.onNodeWithTag("standing-$fly").performClick(); compose.awaitTag("exercise-progress"); compose.awaitTag("progress-since-previous")
        compose.onNodeWithTag("progress-since-previous").assert(hasText("Sem alteração em relação ao treino anterior")); capture("84-sem-alteracao")
    }

    /** RF-280: datas escolhidas na evolução, com o mesmo seletor das outras abas. */
    @Test fun progressCanBeLimitedToChosenDates() {
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick(); compose.awaitTag("statistics-search")
        scrollTo("standing-$press"); compose.onNodeWithTag("standing-$press").performClick(); compose.awaitTag("progress-summary")
        val today = LocalDate.now()
        fun awaitChip(text: String) = compose.awaitPeriod("progress-period", text)
        compose.onNodeWithTag("progress-period").performScrollTo(); compose.choosePeriod("progress-period", "custom"); compose.awaitTag("date-dialog")
        compose.pickDates(today.minusYears(2), today); awaitChip(today.minusYears(2).label() + " a " + today.label())
        compose.onNode(hasText("no último treino do período", substring = true)).assertExists(); capture("85-evolucao-datas")
        // As datas sobrevivem à recriação da tela.
        compose.activityRule.scenario.recreate(); awaitChip(today.minusYears(2).label() + " a " + today.label())
        // Um período sem treinos fica vazio, com o filtro ainda à mão; uma janela pronta volta sem abrir o seletor.
        compose.onNodeWithTag("progress-period").performScrollTo(); compose.choosePeriod("progress-period", "custom"); compose.awaitTag("date-dialog")
        compose.pickDates(today.minusYears(2), today.minusYears(2).plusDays(1)); compose.waitForNode("Nenhum treino completo com este dado no período.")
        compose.onNodeWithTag("progress-period").performScrollTo(); compose.choosePeriod("progress-period", "SIX_MONTHS", "Últimos 6 meses")
        compose.onNodeWithTag("date-dialog").assertDoesNotExist()
        compose.awaitTag("progress-summary")
    }

    private fun SemanticsNodeInteraction.center() = fetchSemanticsNode().let { it.positionOnScreen + androidx.compose.ui.geometry.Offset(it.size.width / 2f, it.size.height / 2f) }
    /** Toque pelo sistema, que passa pela janela aberta por cima, como o do dedo. */
    private fun tap(at: androidx.compose.ui.geometry.Offset) {
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input tap ${at.x.toInt()} ${at.y.toInt()}")
            .let { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).use { stream -> stream.readBytes() } }
        compose.waitForIdle()
    }
    private fun awaitGone(tag: String) = compose.waitUntil(5_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() }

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

    @Test fun finishingOpensTheSummaryWithRecordsAndEvolution() {
        runBlocking {
            assertTrue(sessions.startSession(push) is StartSessionResult.Started)
            sessions.observeDraft().first()!!.exercises.forEach { exercise ->
                exercise.sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(if (exercise.exerciseId == press) 55.0 else 12.0, 8), true) }
            }
        }
        compose.clickNode("Retomar"); compose.clickNode("Finalizar")
        compose.awaitTag("summary-records"); capture("30-resumo")
        compose.onNodeWithTag("summary-records").performScrollTo().assert(hasAnyDescendant(hasText("1 recorde")))
            .assert(hasAnyDescendant(hasText("Supino S22"))).assert(!hasAnyDescendant(hasText("Crucifixo S22"))); capture("31-resumo-recordes")
        compose.onNode(hasText("50 kg → 55 kg", substring = true)).assertExists(); compose.onNode(hasText("+5 kg", substring = true)).assertExists()
        compose.onNodeWithTag("summary-exercises").performScrollTo(); compose.onNode(hasText("Crucifixo S22")).performScrollTo(); capture("32-resumo-exercicios")
        // Rotação mantém o resumo; o histórico abre no lugar dele e Voltar leva ao Início.
        compose.activityRule.scenario.recreate(); compose.awaitTag("summary-open-history")
        compose.onNodeWithTag("summary-open-history").performClick(); compose.waitForNode("Detalhes do treino")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("home-list"); compose.onNodeWithTag("session-summary").assertDoesNotExist()
    }

    /** UX-FB-73: no graviton, baixar a ajuda é evoluir em todas as telas que comparam cargas. */
    @Test fun lessAssistanceCountsAsProgress() {
        val dips = runBlocking {
            val id = (exercises.createCustom(ExerciseDraft("Mergulho S22", MuscleParticipations(mapOf(MuscleGroup.CHEST to 100), MuscleGroup.CHEST),
                loadMode = com.loggym.domain.model.LoadMode.ASSISTANCE)) as SaveExerciseResult.Saved).exerciseId
            val day = plans.addWorkout(planId, "Assistido"); plans.addExerciseToWorkout(day, id, target(2))
            train(day, LocalDate.now().minusDays(3)) { id to List(2) { 50.0 to 8 } }
            assertTrue(sessions.startSession(day) is StartSessionResult.Started)
            sessions.observeDraft().first()!!.exercises.single().sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(45.0, 8), true) }
            id
        }
        compose.clickNode("Retomar"); compose.clickNode("Finalizar"); compose.awaitTag("summary-records")
        compose.onNodeWithTag("summary-records").performScrollTo()
        compose.onNode(hasText("50 kg → 45 kg", substring = true)).assertExists(); compose.onNode(hasText("−5 kg")).assertExists(); capture("90-ajuda-recorde")
        compose.onNodeWithTag("summary-exercise-0").performScrollTo().assert(hasAnyDescendant(hasContentDescription("5 kg a menos de ajuda")))
        compose.onNodeWithText("−5 kg de ajuda", useUnmergedTree = true).assertExists(); capture("91-ajuda-resumo")
        compose.pressBackWhenWindowFocused(); compose.awaitTag("home-list")
        tab("statistics"); compose.awaitTag("week-card")
        compose.onNodeWithTag("statistics-tab-EXERCISES").performScrollTo().performClick(); compose.awaitTag("statistics-search")
        scrollTo("standing-$dips"); compose.onNodeWithTag("standing-$dips").assert(hasText("45 kg × 8")).performClick(); compose.awaitTag("exercise-progress")
        compose.waitForNode("Menor ajuda"); compose.onNode(hasText("Menor ajuda") and hasClickAction()).assertIsSelected(); compose.onNodeWithText("Volume").assertDoesNotExist()
        compose.onNodeWithTag("progress-since-previous").assert(hasText("−5 kg em relação ao treino anterior")); capture("92-ajuda-evolucao")
        compose.onNodeWithTag("exercise-history-tab-RECORDS").performClick(); compose.awaitTag("exercise-records")
        compose.onNodeWithTag("records-best", useUnmergedTree = true).assert(hasText("45 kg × 8"))
        compose.onNodeWithText("Mais repetições com cada ajuda").assertExists(); compose.onNodeWithText("Menos ajuda").performScrollTo().assertExists(); capture("93-ajuda-recordes")
    }

    private fun scrollTo(tag: String) { compose.onNodeWithTag("statistics-list").performScrollToNode(hasTestTag(tag)); compose.waitForIdle() }
    private fun tab(name: String) { compose.awaitTag("tab-$name"); compose.onNodeWithTag("tab-$name").performClick(); compose.waitForIdle() }

    /** Capturas opcionais para conferência visual; nunca são asserções. */
    private fun capture(name: String) {
        val label = arguments.getString("evidenceTheme") ?: return
        compose.waitForIdle(); android.os.SystemClock.sleep(300) // só na evidência: o quadro chega à tela depois do Compose
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val scale = instrumentation.targetContext.resources.configuration.fontScale
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "statistics-evidence/$label-$scale").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            assertTrue(requireNotNull(instrumentation.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
