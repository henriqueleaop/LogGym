package com.loggym.ui.home

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainDispatcherRule
import com.loggym.R
import com.loggym.awaitFirst
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.fixedClock
import com.loggym.data.local.inMemoryDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.UserSettings
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var database: LogGymDatabase
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var viewModel: HomeViewModel
    private val preferences = com.loggym.FakeUserPreferences()
    private var now = fixedClock.instant()
    private val clock = object : java.time.Clock() {
        override fun instant() = now
        override fun getZone() = java.time.ZoneOffset.UTC
        override fun withZone(zone: java.time.ZoneId) = this
    }
    private val models = com.loggym.TestViewModelStore()

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        plans = PlanRepositoryImpl(database, database.planDao(), database.exerciseDao(), fixedClock)
        exercises = ExerciseRepositoryImpl(database, database.exerciseDao())
        sessions = SessionRepositoryImpl(database, database.sessionDao(), database.planDao(), clock, FakePreferences())
        viewModel = models.retain(HomeViewModel(plans, sessions, preferences, clock = clock, zone = java.time.ZoneOffset.UTC))
    }

    @After
    fun tearDown() {
        models.clearAndJoin()
        database.close()
    }

    @Test
    fun `plano ativo expoe exercicios na ordem de position com prescricoes distintas`() = runTest {
        val planId = plans.createPlan("Push Pull")
        plans.setActivePlan(planId)
        val workoutId = plans.addWorkout(planId, "Push")
        val first = (exercises.createCustom(ExerciseDraft("Supino reto B")) as SaveExerciseResult.Saved).exerciseId
        val second = (exercises.createCustom(ExerciseDraft("Desenvolvimento B")) as SaveExerciseResult.Saved).exerciseId
        val timed = (exercises.createCustom(ExerciseDraft("Prancha B", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId

        val we1 = plans.addExerciseToWorkout(workoutId, first, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
        val we2 = plans.addExerciseToWorkout(workoutId, second, ExerciseTarget.Repetitions(4, 10, 10, Duration.ofSeconds(60)))
        val we3 = plans.addExerciseToWorkout(workoutId, timed, ExerciseTarget.Timed(3, 45, Duration.ofSeconds(45)))
        plans.reorderWorkoutExercises(listOf(we3, we1, we2))

        val loaded = viewModel.uiState.awaitFirst { it.activePlan?.workouts?.firstOrNull()?.exercises?.size == 3 }
        val items = loaded.activePlan!!.workouts.single().exercises
        assertEquals(listOf("Prancha B", "Supino reto B", "Desenvolvimento B"), items.map { it.exercise.name })
        assertEquals(listOf(0, 1, 2), items.map { it.position })
        assertEquals(ExerciseTarget.Timed(3, 45, Duration.ofSeconds(45)), items[0].target)
        assertEquals(ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)), items[1].target)
        assertEquals(ExerciseTarget.Repetitions(4, 10, 10, Duration.ofSeconds(60)), items[2].target)
    }

    @Test
    fun `iniciar expoe sourceWorkoutId bloqueia segundo rascunho e descartar libera novo inicio`() = runTest {
        val planId = plans.createPlan("AB")
        plans.setActivePlan(planId)
        val pushId = plans.addWorkout(planId, "Push")
        val pullId = plans.addWorkout(planId, "Pull")
        val ex1 = (exercises.createCustom(ExerciseDraft("Supino B2")) as SaveExerciseResult.Saved).exerciseId
        val ex2 = (exercises.createCustom(ExerciseDraft("Remada B2")) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(pushId, ex1, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))
        plans.addExerciseToWorkout(pullId, ex2, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))

        var openedCount = 0
        viewModel.startWorkout(pushId) { openedCount++ }
        val withDraft = viewModel.uiState.awaitFirst { it.draft != null && !it.isBusy }
        assertEquals(1, openedCount)
        assertEquals(pushId, withDraft.draft!!.sourceWorkoutId)
        assertEquals("Push", withDraft.draft.workoutName)

        // RF-63/64: não pode iniciar outra divisão com rascunho ativo.
        viewModel.startWorkout(pullId) { openedCount++ }
        val blocked = viewModel.uiState.awaitFirst { it.message == R.string.draft_exists_warning && !it.isBusy }
        assertEquals(1, openedCount)
        assertEquals(pushId, blocked.draft!!.sourceWorkoutId)
        viewModel.onMessageShown()

        // Descartar libera iniciar outra divisão e emite feedback de treino descartado.
        viewModel.discardDraft(blocked.draft.id)
        val afterDiscard = viewModel.uiState.awaitFirst {
            !it.isLoading && it.draft == null && !it.isBusy && it.message == R.string.session_discarded_feedback
        }
        assertNull(afterDiscard.draft)
        assertEquals(R.string.session_discarded_feedback, afterDiscard.message)
        viewModel.onMessageShown()
        assertNull(viewModel.uiState.awaitFirst { it.message == null }.message)

        // Feedback de treino concluído também é exibido e limpo uma única vez.
        viewModel.showMessage(R.string.session_finished_feedback)
        assertEquals(R.string.session_finished_feedback, viewModel.uiState.awaitFirst { it.message != null }.message)
        viewModel.onMessageShown()
        assertNull(viewModel.uiState.awaitFirst { it.message == null }.message)

        viewModel.startWorkout(pullId) { openedCount++ }
        val pullDraft = viewModel.uiState.awaitFirst {
            it.draft?.sourceWorkoutId == pullId && !it.isBusy
        }
        assertEquals(2, openedCount)
        assertEquals("Pull", pullDraft.draft!!.workoutName)
    }

    @Test
    fun `editar plano ou divisao nao altera snapshot do rascunho nem do historico`() = runTest {
        val planId = plans.createPlan("Original")
        plans.setActivePlan(planId)
        val workoutId = plans.addWorkout(planId, "Treino A")
        val exId = (exercises.createCustom(ExerciseDraft("Agachamento B3")) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(workoutId, exId, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90)))

        // Cria uma sessão concluída no histórico e um rascunho ativo.
        sessions.startSession(workoutId)
        val firstDraft = sessions.observeDraft().first()!!
        sessions.saveSetAndSetCompleted(firstDraft.exercises.single().sets.first().id, SetValues(60.0, 10), true)
        sessions.finishSession(firstDraft.id)

        sessions.startSession(workoutId)
        val activeDraftBefore = viewModel.uiState.awaitFirst { it.draft != null }.draft!!
        val historyBefore = sessions.observeSession(firstDraft.id).first()!!

        // Edita plano e divisão (mesma operação disparada pelo atalho de edição na Home).
        plans.renamePlan(planId, "Renomeado")
        plans.renameWorkout(workoutId, "Treino A Editado")

        val stateAfter = viewModel.uiState.awaitFirst {
            it.activePlan?.name == "Renomeado" && it.activePlan.workouts.single().name == "Treino A Editado"
        }
        assertEquals(activeDraftBefore, stateAfter.draft)
        assertEquals("Original", stateAfter.draft!!.planName)
        assertEquals("Treino A", stateAfter.draft.workoutName)
        assertEquals(historyBefore, sessions.observeSession(firstDraft.id).first())
        assertTrue(stateAfter.draft.sourceWorkoutId == workoutId)
    }

    @Test
    fun `exercicios do rascunho refletem conclusao total para carga e tempo e atualizam ao concluir serie`() = runTest {
        val planId = plans.createPlan("Misto")
        plans.setActivePlan(planId)
        val workoutId = plans.addWorkout(planId, "Dia A")
        val exRepsId = (exercises.createCustom(ExerciseDraft("Supino B4")) as SaveExerciseResult.Saved).exerciseId
        val exPartialId = (exercises.createCustom(ExerciseDraft("Remada B4")) as SaveExerciseResult.Saved).exerciseId
        val exTimedId = (exercises.createCustom(ExerciseDraft("Prancha B4", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId

        plans.addExerciseToWorkout(workoutId, exRepsId, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(90)))
        plans.addExerciseToWorkout(workoutId, exPartialId, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(90)))
        plans.addExerciseToWorkout(workoutId, exTimedId, ExerciseTarget.Timed(2, 45, Duration.ofSeconds(45)))

        sessions.startSession(workoutId)
        val initial = viewModel.uiState.awaitFirst { it.draft?.exercises?.size == 3 }.draft!!
        // Nenhum exercício iniciado: nenhum concluído.
        assertTrue(initial.exercises.none { it.isCompleted })

        val repsEx = initial.exercises[0]
        val timedEx = initial.exercises[2]

        // Conclui 1 de 2 séries em Supino (parcial) e 1 de 2 em Prancha (tempo parcial).
        sessions.saveSetAndSetCompleted(repsEx.sets[0].id, SetValues(50.0, 10), true)
        sessions.saveSetAndSetCompleted(timedEx.sets[0].id, SetValues(durationSeconds = 45), true)
        val partialState = viewModel.uiState.awaitFirst { it.draft?.completedSetCount == 2 }.draft!!
        assertFalse(partialState.exercises[0].isCompleted)
        assertFalse(partialState.exercises[1].isCompleted)
        assertFalse(partialState.exercises[2].isCompleted)

        // Conclui a 2ª série de Supino e a 2ª série de Prancha -> ambos ficam concluídos; Remada segue 0/2.
        sessions.saveSetAndSetCompleted(repsEx.sets[1].id, SetValues(50.0, 10), true)
        sessions.saveSetAndSetCompleted(timedEx.sets[1].id, SetValues(durationSeconds = 45), true)
        val completedState = viewModel.uiState.awaitFirst { it.draft?.completedSetCount == 4 }.draft!!
        assertTrue(completedState.exercises[0].isCompleted)
        assertFalse(completedState.exercises[1].isCompleted)
        assertTrue(completedState.exercises[2].isCompleted)

        // Adicionar série extra pendente reverte a conclusão até ela também ser concluída.
        sessions.addSet(repsEx.id)
        val withExtraSet = viewModel.uiState.awaitFirst { it.draft?.exercises?.first()?.sets?.size == 3 }.draft!!
        assertFalse(withExtraSet.exercises[0].isCompleted)
        sessions.saveSetAndSetCompleted(withExtraSet.exercises[0].sets[2].id, SetValues(50.0, 9), true)
        val extraCompleted = viewModel.uiState.awaitFirst { it.draft?.completedSetCount == 5 }.draft!!
        assertTrue(extraCompleted.exercises[0].isCompleted)
        assertEquals(3, extraCompleted.exercises[0].completedSetCount)
        assertEquals(0, extraCompleted.exercises[1].completedSetCount)
        assertEquals(2, extraCompleted.exercises[2].completedSetCount)
    }

    @Test
    fun `inicio recusado informa o motivo e nao abre treino nem cria rascunho`() = runTest {
        val inactive = plans.createPlan("Inativo")
        val outsideId = plans.addWorkout(inactive, "Fora")
        var opened = 0
        viewModel.startWorkout(outsideId) { opened++ }
        viewModel.uiState.awaitFirst { it.message == R.string.no_active_plan_warning && !it.isBusy }
        viewModel.onMessageShown()

        plans.setActivePlan(plans.createPlan("Ativo"))
        viewModel.startWorkout(outsideId) { opened++ }
        viewModel.uiState.awaitFirst { it.message == R.string.wrong_workout_warning && !it.isBusy }

        assertEquals(0, opened)
        assertNull(sessions.observeDraft().first())
    }

    @Test
    fun `falha ao iniciar ou descartar e informada e libera a tela`() = runTest {
        val broken = object : com.loggym.StubSessionRepository() {
            override suspend fun startSession(workoutId: Long): com.loggym.domain.model.StartSessionResult = throw java.io.IOException()
            override suspend fun discardSession(sessionId: Long) = false
        }
        val vm = models.retain(HomeViewModel(plans, broken, preferences))
        vm.startWorkout(1) { error("não deve abrir") }
        vm.uiState.awaitFirst { it.message == R.string.session_start_error && !it.isBusy }
        vm.discardDraft(1)
        vm.uiState.awaitFirst { it.message == R.string.session_discard_error && !it.isBusy }
    }

    /** UX-FB-41: completo desce, parcial continua pendente, a virada da semana devolve todos e o plano não muda. */
    @Test
    fun `ordem dos treinos segue a preferencia e a semana sem alterar o plano`() = runTest {
        val planId = plans.createPlan("P"); plans.setActivePlan(planId)
        val exerciseId = (exercises.createCustom(ExerciseDraft("Supino B5")) as SaveExerciseResult.Saved).exerciseId
        val ids = listOf("Push", "Ômega", "Abdômen").map { name -> plans.addWorkout(planId, name).also {
            plans.addExerciseToWorkout(it, exerciseId, ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(90))) } }
        suspend fun train(id: Long, partial: Boolean = false) {
            sessions.startSession(id); val draft = sessions.observeDraft().first()!!
            sessions.saveSetAndSetCompleted(draft.exercises.single().sets.single().id, SetValues(60.0, 10), true); sessions.finishSession(draft.id, partial)
        }
        // O estado esperado é o conferido: `value` pode voltar a carregar por um instante quando a coleta recomeça.
        suspend fun names(vararg expected: String) = viewModel.uiState.awaitFirst { state -> state.workouts.map { it.name } == expected.toList() }
        // Quarta-feira.
        now = java.time.Instant.parse("2026-12-23T12:00:00Z")
        train(ids[0]); train(ids[1], partial = true)
        names("Push", "Ômega", "Abdômen")
        viewModel.selectOrder(com.loggym.domain.model.WorkoutOrder.NAME); names("Abdômen", "Ômega", "Push")
        viewModel.selectOrder(com.loggym.domain.model.WorkoutOrder.DONE_LAST); assertEquals(setOf(ids[0]), names("Ômega", "Abdômen", "Push").doneThisWeek)
        assertEquals(ids, plans.observeActivePlan().first()!!.workouts.map { it.id })
        // Com a semana começando na quinta, o treino de quarta já é da semana passada no dia seguinte.
        now = now.plus(Duration.ofDays(1)); preferences.setWeekStart(com.loggym.domain.model.WeekStart.THURSDAY)
        assertTrue(names("Push", "Ômega", "Abdômen").doneThisWeek.isEmpty())
    }

    /** UX-FB-41: fila contínua. Só um treino completo leva a divisão para o fim, e virar a semana não muda nada. */
    @Test
    fun `fila mostra primeiro o treino ha mais tempo sem concluir`() = runTest {
        val planId = plans.createPlan("P"); plans.setActivePlan(planId)
        val exerciseId = (exercises.createCustom(ExerciseDraft("Supino B5")) as SaveExerciseResult.Saved).exerciseId
        val (push, pull, legs) = listOf("Push", "Pull", "Legs").map { name -> plans.addWorkout(planId, name).also {
            plans.addExerciseToWorkout(it, exerciseId, ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(90))) } }
        suspend fun train(id: Long, partial: Boolean = false) {
            sessions.startSession(id); val draft = sessions.observeDraft().first()!!
            sessions.saveSetAndSetCompleted(draft.exercises.single().sets.single().id, SetValues(60.0, 10), true); sessions.finishSession(draft.id, partial)
        }
        suspend fun queue(vararg expected: String) = viewModel.uiState.awaitFirst { state -> state.workouts.map { it.name } == expected.toList() }
        viewModel.selectOrder(com.loggym.domain.model.WorkoutOrder.QUEUE); queue("Push", "Pull", "Legs")
        now = java.time.Instant.parse("2026-12-25T12:00:00Z"); train(push); queue("Pull", "Legs", "Push")
        now = now.plus(Duration.ofDays(1)); train(legs); queue("Pull", "Push", "Legs")
        now = now.plus(Duration.ofDays(1)); train(pull, partial = true); queue("Pull", "Push", "Legs")
        // Segunda-feira: a semana virou e a fila continua de onde parou.
        now = now.plus(Duration.ofDays(1)); train(pull); queue("Push", "Legs", "Pull")
        now = now.plus(Duration.ofDays(1)); train(push)
        assertEquals(setOf(push, pull, legs), queue("Legs", "Pull", "Push").lastCompleted.keys)
        assertEquals(listOf(push, pull, legs), plans.observeActivePlan().first()!!.workouts.map { it.id })
    }

    @Test
    fun `resumo do treino concluido traz series volume e fecha se ele nao existe`() = runTest {
        val planId = plans.createPlan("P"); plans.setActivePlan(planId)
        val workoutId = plans.addWorkout(planId, "Push")
        val exerciseId = (exercises.createCustom(ExerciseDraft("Supino B5")) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(workoutId, exerciseId, ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(90)))
        sessions.startSession(workoutId)
        val draft = sessions.observeDraft().first()!!
        sessions.saveSetAndSetCompleted(draft.exercises.single().sets.single().id, SetValues(60.0, 10), true)
        sessions.finishSession(draft.id)

        fun summary(id: Long) = models.retain(com.loggym.ui.session.summary.SessionSummaryViewModel(androidx.lifecycle.SavedStateHandle(mapOf("sessionId" to id)), sessions))
        val ready = summary(draft.id).uiState.awaitFirst { it is com.loggym.ui.session.summary.SessionSummaryUiState.Ready } as com.loggym.ui.session.summary.SessionSummaryUiState.Ready
        assertEquals(draft.id, ready.summary.session.id)
        assertEquals(600.0, ready.summary.session.volumeKg!!, 0.0)
        assertEquals(1, ready.sets)
        assertEquals(listOf("Supino B5"), ready.summary.exercises.map { it.name })
        summary(draft.id + 1).uiState.awaitFirst { it == com.loggym.ui.session.summary.SessionSummaryUiState.Missing }
    }

    private class FakePreferences : UserPreferencesRepository {
        override val onboardingCompleted: Flow<Boolean> = MutableStateFlow(true)
        override val settings: Flow<UserSettings> = MutableStateFlow(UserSettings())
        override suspend fun setOnboardingCompleted() = Unit
        override suspend fun setThemeMode(mode: com.loggym.domain.model.ThemeMode) = Unit
        override suspend fun setPrefillEnabled(enabled: Boolean) = Unit
        override suspend fun setMuscleClassification(classification: com.loggym.domain.model.MuscleClassification) = Unit
        override suspend fun setMirrorSidesEnabled(enabled: Boolean) = Unit
    }
}
