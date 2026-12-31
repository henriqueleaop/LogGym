package com.loggym.data.repository

import com.loggym.assertRejects
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.local.*
import com.loggym.domain.logic.SetValues
import com.loggym.domain.logic.SideValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

@RunWith(AndroidJUnit4::class)
class SessionRepositoryTest {
    private lateinit var db: LogGymDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private val clock = MutableClock()
    private var workoutId = 0L
    private var planId = 0L
    private val preferences = com.loggym.FakeUserPreferences()

    @Before fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).build()
        repositories()
        planId = plans.createPlan("Plano")
        plans.setActivePlan(planId)
        workoutId = plans.addWorkout(planId, "Treino A")
        val weight = exercises.createCustom(ExerciseDraft("Halter")) as SaveExerciseResult.Saved
        val time = exercises.createCustom(ExerciseDraft("Prancha", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved
        plans.addExerciseToWorkout(workoutId, weight.exerciseId, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(30)))
        plans.addExerciseToWorkout(workoutId, time.exerciseId, ExerciseTarget.Timed(2, 30, Duration.ofSeconds(60)))
        Unit
    }
    private fun repositories() {
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences)
    }
    @After fun close() { db.close() }
    private suspend fun start(): Session {
        assertTrue(sessions.startSession(workoutId) is StartSessionResult.Started)
        return sessions.observeDraft().first()!!
    }
    private suspend fun draft() = sessions.observeDraft().first()!!

    @Test fun completingTheLastPendingSetDoesNotStartRest() = runBlocking {
        val session = start()
        val all = session.exercises.flatMap { e -> e.sets.map { e to it } }
        all.dropLast(1).forEach { (exercise, set) ->
            val values = if (exercise.trackingType == com.loggym.domain.model.TrackingType.TIME) SetValues(durationSeconds = 30)
                else SetValues(10.0, 8)
            sessions.saveSetAndSetCompleted(set.id, values, true)
        }
        if (all.size > 1) assertTrue(draft().restTimer != null)
        val (lastExercise, lastSet) = all.last()
        val lastValues = if (lastExercise.trackingType == com.loggym.domain.model.TrackingType.TIME) SetValues(durationSeconds = 30)
            else SetValues(10.0, 8)
        sessions.saveSetAndSetCompleted(lastSet.id, lastValues, true)
        assertNull(draft().restTimer)
        assertEquals(0, draft().pendingSetCount)
    }

    @Test fun setTimerCountsFromPreparationAndStopRecordsRealDurationThenRests() = runBlocking {
        val session = start()
        val weight = session.exercises[0].sets.first()
        val timed = session.exercises[1].sets.first()
        sessions.saveSetAndSetCompleted(weight.id, SetValues(10.0, 8), true)
        assertTrue(draft().restTimer != null)
        assertFalse(sessions.startSetTimer(weight.id))
        assertTrue(sessions.startSetTimer(timed.id))
        val timer = draft().setTimer!!
        assertNull(draft().restTimer)
        assertEquals(timed.id, timer.setId)
        assertEquals(30, timer.targetSeconds)
        assertEquals(clock.instant().plusSeconds(3), timer.startedAt)
        clock.now = clock.now.plusSeconds(3 + 37)
        sessions.stopSetTimer(session.id)
        val after = draft()
        assertNull(after.setTimer)
        val recorded = after.exercises[1].sets.first()
        assertTrue(recorded.isCompleted)
        assertEquals(37, recorded.durationSeconds)
        assertEquals(clock.instant().plusSeconds(60), after.restTimer!!.endsAt)
    }

    @Test fun cancelledOrPreparationOnlySetTimerRecordsNothing() = runBlocking {
        val session = start()
        val timed = session.exercises[1].sets.first()
        assertTrue(sessions.startSetTimer(timed.id))
        sessions.cancelSetTimer(session.id)
        assertNull(draft().setTimer)
        assertFalse(draft().exercises[1].sets.first().isCompleted)
        assertTrue(sessions.startSetTimer(timed.id))
        clock.now = clock.now.plusSeconds(2)
        sessions.stopSetTimer(session.id)
        assertNull(draft().setTimer)
        assertFalse(draft().exercises[1].sets.first().isCompleted)
        sessions.saveSetAndSetCompleted(session.exercises[0].sets.first().id, SetValues(10.0, 8), true)
        assertTrue(sessions.startSetTimer(timed.id))
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id, partial = true))
        assertNull(db.sessionDao().getSessionEntity(session.id)!!.setTimerSetId)
        assertNull(sessions.observeSession(session.id).first()!!.setTimer)
    }

    /** S16: unilateral — snapshot na sessão, volume por lado com paridade SQL × Kotlin e pré-preenchimento dos lados. */
    @Test fun unilateralVolumeMatchesBetweenSqlAndKotlinAndPrefillKeepsSides() = runBlocking {
        val uni = exercises.createCustom(ExerciseDraft("Remada unilateral", isUnilateral = true)) as SaveExerciseResult.Saved
        plans.addExerciseToWorkout(workoutId, uni.exerciseId, ExerciseTarget.Repetitions(2, 10, 10, Duration.ofSeconds(30)))
        val session = start()
        val unilateral = session.exercises.single { it.name == "Remada unilateral" }
        assertTrue(unilateral.isUnilateral)
        assertFalse(session.exercises[0].isUnilateral)
        sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(60.0, 10), true)
        sessions.saveSetAndSetCompleted(unilateral.sets[0].id, SetValues(20.0, 10), true)
        sessions.saveSetAndSetCompleted(unilateral.sets[1].id,
            SetValues(20.0, 10, sidesSplit = true, weightKgRight = 20.0, repsRight = 8), true)
        sessions.saveSetAndSetCompleted(session.exercises[1].sets[0].id, SetValues(weightKg = 20.0, durationSeconds = 45), true)
        // Divisão em exercício bilateral é rejeitada.
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { sessions.updateSetValues(session.exercises[0].sets[1].id, SetValues(10.0, 1, sidesSplit = true, weightKgRight = 1.0, repsRight = 1)) }
        }
        val kotlin = com.loggym.domain.logic.SessionMetrics.totalVolumeKg(draft())
        assertEquals(600.0 + 400.0 + 360.0, kotlin!!, 0.0)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id, partial = true))
        val row = sessions.observeHistory().first().single { it.id == session.id }
        assertEquals(kotlin, row.volumeKg!!, 0.0)
        val next = start()
        val prefilled = next.exercises.single { it.name == "Remada unilateral" }.sets
        assertEquals(listOf(false, true), prefilled.map { it.sidesSplit })
        assertEquals(8, prefilled[1].repsRight)
    }

    /** UX-FB-14: SQL e Kotlin concordam em todas as variações, inclusive depois de editar o cadastro. */
    @Test fun variationVolumeMatchesBetweenSqlAndKotlinAndFollowsTheExercise() = runBlocking {
        val drafts = listOf(
            ExerciseDraft("V barra", equipment = Equipment.BARBELL) to 200.0,
            ExerciseDraft("V halteres", equipment = Equipment.DUMBBELLS) to 400.0,
            ExerciseDraft("V um halter", equipment = Equipment.DUMBBELL) to 200.0,
            ExerciseDraft("V alternada", equipment = Equipment.DUMBBELLS, isAlternating = true) to 400.0,
            ExerciseDraft("V unilateral", equipment = Equipment.DUMBBELLS, isUnilateral = true) to 400.0,
            ExerciseDraft("V polia", equipment = Equipment.CABLE) to 200.0,
            ExerciseDraft("V duas polias", equipment = Equipment.CABLES) to 400.0,
            ExerciseDraft("V duas polias unilateral", equipment = Equipment.CABLES, isUnilateral = true) to 400.0) +
            // UX-FB-42: placas ou anilhas não mudam a conta; lados independentes contam os dois, sem acumular com a execução.
            Equipment.entries.filter { it.isMachine }.flatMap { machine ->
                listOf(ExerciseDraft("V ${machine.key}", equipment = machine) to if (machine.hasIndependentSides) 400.0 else 200.0,
                    ExerciseDraft("V ${machine.key} unilateral", equipment = machine, isUnilateral = true) to 400.0) }
        for ((draft, expected) in drafts) {
            val id = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId
            val session = start()
            val added = sessions.addExerciseToSession(session.id, id, ExerciseTarget.Repetitions(1, 10, 10, Duration.ZERO))!!
            val item = draft().exercises.single { it.id == added }
            sessions.saveSetAndSetCompleted(item.sets.single().id, SetValues(20.0, 10), true)
            assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id))
            suspend fun check(volume: Double) {
                assertEquals(draft.name, volume, com.loggym.domain.logic.SessionMetrics.totalVolumeKg(sessions.observeSession(session.id).first()!!)!!, 0.0)
                assertEquals(draft.name, volume, sessions.observeHistory().first().single { it.id == session.id }.volumeKg!!, 0.0)
            }
            check(expected)
            // UX-FB-60: corrigir o cadastro só refaz os treinos feitos quando a pessoa pede.
            assertEquals(1, exercises.countCompletedSessions(id))
            val corrected = draft.copy(equipment = Equipment.MACHINE, isAlternating = false, isUnilateral = false)
            exercises.update(id, corrected)
            check(expected)
            exercises.update(id, corrected, recalculateHistory = true)
            check(200.0)
            exercises.update(id, draft)
            check(200.0)
            exercises.update(id, draft, recalculateHistory = true)
            check(expected)
        }
    }

    /** Séries já divididas por lado continuam íntegras e editáveis se o exercício deixa de ser unilateral. */
    @Test fun splitSetsSurviveWhenExerciseStopsBeingUnilateral() = runBlocking {
        val id = (exercises.createCustom(ExerciseDraft("Remada serrote", isUnilateral = true)) as SaveExerciseResult.Saved).exerciseId
        val session = start()
        val added = sessions.addExerciseToSession(session.id, id, ExerciseTarget.Repetitions(1, 10, 10, Duration.ZERO))!!
        val set = draft().exercises.single { it.id == added }.sets.single()
        val values = SetValues(20.0, 10, sidesSplit = true, weightKgRight = 18.0, repsRight = 8)
        sessions.saveSetAndSetCompleted(set.id, values, true)
        exercises.update(id, ExerciseDraft("Remada serrote", isAlternating = true))
        sessions.saveSetAndSetCompleted(set.id, values, false)
        sessions.saveSetAndSetCompleted(set.id, values, true)
        assertEquals(20.0 * 10 + 18.0 * 8, com.loggym.domain.logic.SessionMetrics.totalVolumeKg(draft())!!, 0.0)
    }

    /** Pré-preenchimento por exercício prevalece sobre a preferência geral, nos dois sentidos. */
    @Test fun prefillOverridePrevailsOverTheGeneralSetting() = runBlocking {
        val session = start()
        val id = session.exercises[0].exerciseId!!
        sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(42.0, 7), true)
        sessions.finishSession(session.id)
        suspend fun firstWeight(): Double? {
            val started = start()
            return started.exercises[0].sets[0].weightKg.also { sessions.discardSession(started.id) }
        }
        assertEquals(42.0, firstWeight()!!, 0.0)
        exercises.updatePrefillOverride(id, false)
        assertNull(firstWeight())
        preferences.setPrefillEnabled(false)
        exercises.updatePrefillOverride(id, null)
        assertNull(firstWeight())
        exercises.updatePrefillOverride(id, true)
        assertEquals(42.0, firstWeight()!!, 0.0)
    }

    /** UX-FB-08/09: agregados por exercício com grupo principal atual, lado maior, parciais e exercício excluído. */
    @Test fun historyTotalsAndProgressAggregateByExercise() = runBlocking {
        val id = (exercises.createCustom(ExerciseDraft("Panturrilha P", muscles = MuscleParticipations.of(MuscleGroup.QUADS, MuscleGroup.CALVES, primary = MuscleGroup.CALVES),
            isUnilateral = true)) as SaveExerciseResult.Saved).exerciseId
        suspend fun train(partial: Boolean, vararg values: SetValues): Long {
            clock.now = clock.now.plusSeconds(86_400)
            val session = start()
            val added = sessions.addExerciseToSession(session.id, id, ExerciseTarget.Repetitions(values.size, 10, 10, Duration.ZERO))!!
            draft().exercises.single { it.id == added }.sets.forEachIndexed { i, set -> sessions.saveSetAndSetCompleted(set.id, values[i], true) }
            assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id, partial))
            return session.id
        }
        val split = SetValues(20.0, 10, sidesSplit = true, weightKgRight = 25.0, repsRight = 8)
        val first = train(false, SetValues(22.0, 10), split)
        val partial = train(true, SetValues(90.0, 1))
        val empty = train(false, SetValues(null, 12))
        suspend fun totals(session: Long) = sessions.observeHistoryExercises().first().single { it.sessionId == session && it.exerciseId == id }
        totals(first).let { row ->
            assertEquals(MuscleGroup.CALVES, row.muscles.primary)
            assertEquals(2, row.completedSets)
            assertEquals(440.0 + 400.0, row.volumeKg!!, 0.0)
            assertEquals(sessions.observeHistory().first().single { it.id == first }.volumeKg!!, row.volumeKg, 0.0)
        }
        assertEquals(1, totals(partial).completedSets)
        assertNull(totals(empty).volumeKg)
        val points = sessions.getExerciseProgress(id, TrackingType.WEIGHT_REPS)
        assertEquals(listOf(first, empty), points.map { it.sessionId })
        assertEquals(25.0, points[0].maxWeightKg!!, 0.0)
        assertEquals(840.0, points[0].volumeKg!!, 0.0)
        assertNull(points[1].maxWeightKg)
        assertTrue(sessions.getExerciseProgress(id, TrackingType.TIME).isEmpty())
        exercises.deleteCustom(id)
        // Sem cadastro, vale o grupo registrado no treino.
        val orphan = sessions.observeHistoryExercises().first().single { it.sessionId == first }
        assertEquals(2, orphan.completedSets)
        assertEquals(MuscleGroup.CALVES, orphan.muscles.primary)
    }

    /** Exercício unilateral adicionado ao treino em andamento. */
    private suspend fun addUnilateral(session: Session, target: ExerciseTarget, name: String = "Serrote"): SessionExercise {
        val id = (exercises.createCustom(ExerciseDraft(name, trackingType = target.trackingType, isUnilateral = true)) as SaveExerciseResult.Saved).exerciseId
        val added = sessions.addExerciseToSession(session.id, id, target)!!
        return draft().exercises.single { it.id == added }
    }
    private suspend fun set(id: Long) = draft().exercises.flatMap { it.sets }.single { it.id == id }
    private fun weighted(sets: Int, side: Int?, rest: Long = 90) = ExerciseTarget.Repetitions(sets, 8, 12, Duration.ofSeconds(rest), side)
    private fun Session.restSeconds() = restTimer?.let { Duration.between(it.startedAt, it.endsAt).seconds }

    /** S18: cada lado é confirmado sozinho; o primeiro descansa entre lados e o segundo conclui a série uma única vez. */
    @Test fun confirmingSidesRestsBetweenThemAndCompletesTheSetOnce() = runBlocking {
        val session = start()
        val item = addUnilateral(session, weighted(2, side = 20))
        val id = item.sets[0].id
        assertTrue(sessions.confirmSide(id, SetSide.LEFT, SideValues(15.0, 10)))
        val half = draft()
        assertEquals(SetSide.LEFT, set(id).confirmedSide)
        assertFalse(set(id).isCompleted)
        assertEquals(1, half.halfDoneSetCount)
        assertEquals(listOf(true, 20L, id), listOf(half.restBetweenSides, half.restSeconds(), half.restSetId))
        // Toque repetido não reinicia o descanso nem conclui.
        clock.now = clock.now.plusSeconds(4)
        assertFalse(sessions.confirmSide(id, SetSide.LEFT, SideValues(99.0, 1)))
        assertEquals(half, draft())

        assertTrue(sessions.confirmSide(id, SetSide.RIGHT, SideValues(12.0, 8)))
        val done = draft()
        assertTrue(set(id).isCompleted)
        assertNull(set(id).confirmedSide)
        assertEquals(SetValues(15.0, 10, sidesSplit = true, weightKgRight = 12.0, repsRight = 8),
            set(id).let { SetValues(it.weightKg, it.reps, it.durationSeconds, it.sidesSplit, it.weightKgRight, it.repsRight) })
        assertEquals(listOf(false, 90L, id), listOf(done.restBetweenSides, done.restSeconds(), done.restSetId))
        clock.now = clock.now.plusSeconds(4)
        assertFalse(sessions.confirmSide(id, SetSide.RIGHT, SideValues(12.0, 8)))
        assertEquals(done, draft())
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id))
        val history = sessions.observeHistory().first().single()
        assertEquals(1, sessions.observeSession(session.id).first()!!.completedSetCount)
        assertEquals(15.0 * 10 + 12.0 * 8, history.volumeKg!!, 0.0)
        assertEquals(history.volumeKg, com.loggym.domain.logic.SessionMetrics.totalVolumeKg(sessions.observeSession(session.id).first()!!)!!.toDouble(), 0.0)
    }

    @Test fun rightSideMayBeConfirmedFirstAndSideRestIsOptional() = runBlocking {
        val session = start()
        for (off in listOf(null, 0)) {
            val id = addUnilateral(session, weighted(1, off), "Sem descanso $off").sets[0].id
            assertTrue(sessions.confirmSide(id, SetSide.RIGHT, SideValues(10.0, 9)))
            assertEquals(SetSide.RIGHT, set(id).confirmedSide)
            assertNull(draft().restTimer)
            assertTrue(sessions.confirmSide(id, SetSide.LEFT, SideValues(10.0, 8)))
            assertEquals(90L, draft().restSeconds())
            sessions.skipRest(session.id)
        }
        // Bilateral não tem lados.
        val bilateral = session.exercises[0].sets[0].id
        assertFalse(sessions.confirmSide(bilateral, SetSide.LEFT, SideValues(10.0, 8)))
        assertNull(set(bilateral).weightKg)
    }

    /** S18, V12: pular encerra só o descanso; com intervalo normal zero, o segundo lado conclui sem iniciar descanso. */
    @Test fun skippingEitherRestKeepsTheConfirmationsAndZeroNormalRestStartsNothing() = runBlocking {
        val session = start()
        val sets = addUnilateral(session, weighted(2, side = 30)).sets.map { it.id }
        sessions.confirmSide(sets[0], SetSide.LEFT, SideValues(15.0, 10))
        sessions.skipRest(session.id)
        assertNull(draft().restTimer)
        assertEquals(listOf(SetSide.LEFT, false), set(sets[0]).let { listOf(it.confirmedSide, it.isCompleted) })
        // O segundo lado substitui o descanso entre lados ainda ativo pelo normal.
        sessions.confirmSide(sets[1], SetSide.LEFT, SideValues(15.0, 10))
        assertEquals(30L, draft().restSeconds())
        clock.now = clock.now.plusSeconds(5)
        sessions.confirmSide(sets[1], SetSide.RIGHT, SideValues(15.0, 10))
        assertEquals(listOf(false, 90L, clock.now), draft().let { listOf(it.restBetweenSides, it.restSeconds(), it.restTimer!!.startedAt) })
        sessions.skipRest(session.id)
        assertNull(draft().restTimer)
        assertTrue(set(sets[1]).isCompleted)

        val noRest = addUnilateral(session, ExerciseTarget.Repetitions(1, 8, 12, Duration.ZERO, sideRestSeconds = 30), "Sem normal").sets[0].id
        sessions.confirmSide(noRest, SetSide.LEFT, SideValues(10.0, 8))
        assertEquals(30L, draft().restSeconds())
        sessions.confirmSide(noRest, SetSide.RIGHT, SideValues(10.0, 8))
        assertTrue(set(noRest).isCompleted)
        assertNull(draft().restTimer)
    }

    @Test fun lastSetOfTheWorkoutRestsBetweenSidesButNotAfterTheSecond() = runBlocking {
        val session = start()
        val id = addUnilateral(session, weighted(1, side = 20)).sets[0].id
        session.exercises.flatMap { e -> e.sets.map { e to it } }.forEach { (exercise, set) ->
            sessions.saveSetAndSetCompleted(set.id, if (exercise.trackingType == TrackingType.TIME) SetValues(durationSeconds = 30) else SetValues(10.0, 8), true)
        }
        sessions.confirmSide(id, SetSide.LEFT, SideValues(10.0, 8))
        assertTrue(draft().restBetweenSides)
        sessions.confirmSide(id, SetSide.RIGHT, SideValues(10.0, 8))
        assertNull(draft().restTimer)
        assertEquals(0, draft().pendingSetCount)
    }

    /** S18: a carga vai ao mesmo lado das próximas pendentes, inclusive zero; repetições e lados confirmados não mudam. */
    @Test fun confirmingASidePropagatesOnlyTheWeightAndOnlyWhenAsked() = runBlocking {
        val session = start()
        val sets = addUnilateral(session, weighted(4, side = null)).sets.map { it.id }
        sessions.confirmSide(sets[0], SetSide.LEFT, SideValues(15.0, 10))
        // No próprio par, o lado sem carga recebe a sugestão; as outras séries ficam como estavam.
        assertEquals(15.0, set(sets[0]).weightKgRight!!, 0.0)
        assertNull(set(sets[0]).repsRight)
        assertNull(set(sets[1]).weightKg)
        sessions.confirmSide(sets[2], SetSide.LEFT, SideValues(7.0, 5))
        sessions.updateSetValues(sets[3], SetValues(9.0, 6, sidesSplit = true, weightKgRight = 8.0, repsRight = 4))

        sessions.confirmSide(sets[1], SetSide.LEFT, SideValues(0.0, 11), propagateWeight = true)
        assertEquals(SideValues(7.0, 5), set(sets[2]).let { SideValues(it.weightKg, it.reps) })
        set(sets[3]).let {
            assertEquals(listOf(0.0, 6, 8.0, 4), listOf(it.weightKg, it.reps, it.weightKgRight, it.repsRight))
            assertNull(it.confirmedSide)
        }
        sessions.confirmSide(sets[1], SetSide.RIGHT, SideValues(12.0, 8), propagateWeight = true)
        assertEquals(7.0 to 12.0, set(sets[2]).let { it.weightKg to it.weightKgRight })
        assertEquals(0.0 to 12.0, set(sets[3]).let { it.weightKg to it.weightKgRight })
        assertEquals(SetSide.LEFT, set(sets[2]).confirmedSide)

        // Séries anteriores, mesmo pendentes, não recebem a carga das seguintes.
        val earlier = addUnilateral(session, weighted(2, side = null), "Fora de ordem").sets.map { it.id }
        sessions.confirmSide(earlier[1], SetSide.LEFT, SideValues(20.0, 8), propagateWeight = true)
        assertNull(set(earlier[0]).weightKg)
    }

    /** S18: com outra série sendo cronometrada, confirmar um lado conta, mas nenhum descanso disputa com o cronômetro. */
    @Test fun confirmingWhileAnotherSetIsTimedStartsNoRest() = runBlocking {
        val session = start()
        val lifted = addUnilateral(session, weighted(2, side = 20)).sets[0].id
        val timed = session.exercises.single { it.trackingType == TrackingType.TIME }.sets[0].id
        sessions.startSetTimer(timed)
        val timer = draft().setTimer
        assertNotNull(timer)
        for (side in SetSide.entries) {
            assertTrue(sessions.confirmSide(lifted, side, SideValues(15.0, 10)))
            assertNull(draft().restTimer)
            assertEquals(timer, draft().setTimer)
        }
        assertTrue(set(lifted).isCompleted)
    }

    @Test fun typingInThePendingSideNeverChangesTheConfirmedOne() = runBlocking {
        val id = addUnilateral(start(), weighted(1, side = null)).sets[0].id
        sessions.confirmSide(id, SetSide.LEFT, SideValues(15.0, 10))
        sessions.updateSetValues(id, SetValues(99.0, 1, sidesSplit = true, weightKgRight = 12.0, repsRight = 8))
        assertEquals(listOf(15.0, 10, 12.0, 8), set(id).let { listOf(it.weightKg, it.reps, it.weightKgRight, it.repsRight) })
    }

    /** S18: corrigir um lado mantém o outro, e só o descanso nascido naquela série é encerrado. */
    @Test fun uncheckingASideKeepsTheOtherAndOnlyStopsItsOwnRest() = runBlocking {
        val session = start()
        val (first, second) = addUnilateral(session, weighted(2, side = 20)).sets.map { it.id }
        for (side in SetSide.entries) sessions.confirmSide(first, side, SideValues(15.0, 10))
        sessions.confirmSide(second, SetSide.LEFT, SideValues(15.0, 10))
        val rest = draft().restTimer
        assertTrue(sessions.unconfirmSide(first, SetSide.LEFT))
        assertEquals(SetSide.RIGHT to false, set(first).let { it.confirmedSide to it.isCompleted })
        assertEquals(15.0 to 10, set(first).let { it.weightKg to it.reps })
        assertEquals(rest, draft().restTimer)
        // O lado que não está confirmado não tem o que desfazer.
        assertFalse(sessions.unconfirmSide(first, SetSide.LEFT))
        assertTrue(sessions.unconfirmSide(second, SetSide.LEFT))
        assertNull(set(second).confirmedSide)
        assertNull(draft().restTimer)
        assertFalse(draft().restBetweenSides)
        // Refazer o lado que faltava conclui de novo.
        sessions.confirmSide(first, SetSide.LEFT, SideValues(16.0, 9))
        assertTrue(set(first).isCompleted)
        assertNotNull(draft().restTimer)
        sessions.confirmSide(second, SetSide.LEFT, SideValues(1.0, 1))
        assertTrue(sessions.removeSet(second))
        assertNull(draft().restTimer)
    }

    @Test fun halfDoneSetIsDiscardedWhenFinishingAndDoesNotCountAsExecuted() = runBlocking {
        val session = start()
        val (first, second) = addUnilateral(session, weighted(2, side = null)).sets.map { it.id }
        sessions.confirmSide(first, SetSide.LEFT, SideValues(15.0, 10))
        assertEquals(FinishSessionResult.NoCompletedSets, sessions.finishSession(session.id))
        assertEquals(SetSide.LEFT, set(first).confirmedSide)
        for (side in SetSide.entries) sessions.confirmSide(second, side, SideValues(10.0, 10))
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id))
        val recorded = sessions.observeSession(session.id).first()!!
        assertEquals(listOf(second), recorded.exercises.flatMap { it.sets }.map { it.id })
        assertNull(recorded.restSetId)
        assertNull(db.sessionDao().getSessionEntity(session.id)!!.setTimerSide)
    }

    /** UX-FB-62: carga e repetições vão só ao outro lado da mesma série, que continua por confirmar. */
    @Test fun confirmingASideMirrorsItOnlyWhenAskedAndOnlyToThePendingSideOfTheSet() = runBlocking {
        val session = start()
        val sets = addUnilateral(session, weighted(4, side = 20)).sets.map { it.id }
        suspend fun sides(index: Int) = set(sets[index]).let { SetValues(it.weightKg, it.reps, it.durationSeconds, it.sidesSplit, it.weightKgRight, it.repsRight) }
            .let { v -> SetSide.entries.map { side -> v.side(side).let { it.weightKg to it.reps } } }
        sessions.confirmSide(sets[0], SetSide.LEFT, SideValues(15.0, 10), mirror = true)
        assertEquals(listOf(15.0 to 10, 15.0 to 10), sides(0))
        assertEquals(listOf(SetSide.LEFT, false), set(sets[0]).let { listOf(it.confirmedSide, it.isCompleted) })
        assertEquals(listOf(true, 20L), draft().let { listOf(it.restBetweenSides, it.restSeconds()) })
        assertEquals(listOf(null to null, null to null), sides(1))
        // Ao confirmar o segundo lado, o primeiro já está confirmado e não muda.
        sessions.confirmSide(sets[0], SetSide.RIGHT, SideValues(14.0, 7), mirror = true)
        assertEquals(listOf(15.0 to 10, 14.0 to 7), sides(0)); assertTrue(set(sets[0]).isCompleted)
        // Substitui o que havia, também do direito para o esquerdo e com zero.
        sessions.updateSetValues(sets[1], SetValues(9.0, 6, sidesSplit = true, weightKgRight = 8.0, repsRight = 4))
        sessions.confirmSide(sets[1], SetSide.RIGHT, SideValues(0.0, 0), mirror = true)
        assertEquals(listOf(0.0 to 0, 0.0 to 0), sides(1))
        // O que falta no lado marcado não apaga o outro; sem a opção, ele fica como está.
        sessions.updateSetValues(sets[2], SetValues(9.0, 6, sidesSplit = true, weightKgRight = 8.0, repsRight = 4))
        sessions.confirmSide(sets[2], SetSide.LEFT, SideValues(null, null), mirror = true)
        assertEquals(listOf(null to null, 8.0 to 4), sides(2))
        sessions.confirmSide(sets[3], SetSide.LEFT, SideValues(9.0, 5))
        assertEquals(listOf(9.0 to 5, 9.0 to null), sides(3))
        // No tempo, a carga acompanha; a duração é medida em cada lado.
        val timed = addUnilateral(session, ExerciseTarget.Timed(1, 30, Duration.ofSeconds(60), 20), "Prancha lateral").sets[0].id
        assertTrue(sessions.confirmSide(timed, SetSide.LEFT, SideValues(weightKg = 5.0, durationSeconds = 30), mirror = true))
        assertEquals(listOf(5.0, null, null), set(timed).let { listOf(it.weightKgRight, it.repsRight, it.durationSecondsRight) })
    }

    /** UX-FB-63: muda só aquela ocorrência do treino; plano, séries feitas e o previsto do dia ficam. */
    @Test fun editingTheTargetInTheWorkoutTouchesOnlyThatOccurrence() = runBlocking {
        val session = start()
        val first = session.exercises[0]
        val twin = sessions.addExerciseToSession(session.id, first.exerciseId!!, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(30)))!!
        sessions.saveSetAndSetCompleted(first.sets[0].id, SetValues(30.0, 10), true)
        sessions.updateSetValues(first.sets[1].id, SetValues(32.5, 9))
        sessions.skipRest(session.id)
        val planned = plans.observePlan(planId).first()
        val target = ExerciseTarget.Repetitions(4, 6, 8, Duration.ofSeconds(120))
        assertTrue(sessions.updateSessionExerciseTarget(first.id, target))
        val after = draft().exercises.single { it.id == first.id }
        assertEquals(target, after.target)
        assertEquals(listOf(true, false, false, false), after.sets.map { it.isCompleted })
        // Sem treino anterior, as novas repetem a última série, como no botão de adicionar.
        assertEquals(listOf(30.0 to 10, 32.5 to 9, 32.5 to 9, 32.5 to 9), after.sets.map { it.weightKg to it.reps })
        assertEquals(listOf(30L to 2, 30L to 2), draft().exercises.single { it.id == twin }.let { listOf(it.target.rest.seconds to it.sets.size, 30L to it.target.targetSets) })
        assertEquals(planned, plans.observePlan(planId).first())
        // Menos séries que as feitas: nenhuma feita sai.
        sessions.saveSetAndSetCompleted(after.sets[1].id, SetValues(32.5, 9), true)
        assertTrue(sessions.updateSessionExerciseTarget(first.id, ExerciseTarget.Repetitions(1, 6, 8, Duration.ofSeconds(120))))
        assertEquals(listOf(true, true), draft().exercises.single { it.id == first.id }.sets.map { it.isCompleted })
        // Outro tipo, outro id ou treino concluído: nada muda.
        val before = draft()
        assertFalse(sessions.updateSessionExerciseTarget(first.id, ExerciseTarget.Timed(1, 30, Duration.ofSeconds(60))))
        assertFalse(sessions.updateSessionExerciseTarget(9_999, target)); assertEquals(before, draft())
        sessions.finishSession(session.id, partial = true)
        assertFalse(sessions.updateSessionExerciseTarget(first.id, target))
    }

    /** Uma série com um lado feito não sai, mesmo sendo a última. */
    @Test fun fewerSetsNeverRemoveTheOneWithASideDone() = runBlocking {
        val uni = addUnilateral(start(), weighted(3, side = 20))
        assertTrue(sessions.confirmSide(uni.sets[2].id, SetSide.LEFT, SideValues(15.0, 10)))
        assertTrue(sessions.updateSessionExerciseTarget(uni.id, weighted(1, side = 20)))
        assertEquals(listOf(uni.sets[2].id to SetSide.LEFT), draft().exercises.single { it.id == uni.id }.sets.map { it.id to it.confirmedSide })
    }

    @Test fun editingTheRestAdjustsTheOneThatIsRunning() = runBlocking {
        val session = start()
        val (first, other) = session.exercises
        sessions.saveSetAndSetCompleted(first.sets[0].id, SetValues(30.0, 10), true)
        val startedAt = draft().restTimer!!.startedAt
        fun target(rest: Long) = ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(rest))
        clock.now = clock.now.plusSeconds(10)
        // O descanso é de outro exercício, ou a mudança foi só na faixa: o relógio não mexe.
        sessions.updateSessionExerciseTarget(other.id, ExerciseTarget.Timed(2, 30, Duration.ofSeconds(200)))
        sessions.updateSessionExerciseTarget(first.id, ExerciseTarget.Repetitions(2, 5, 6, Duration.ofSeconds(30)))
        assertEquals(startedAt.plusSeconds(30), draft().restTimer!!.endsAt)
        sessions.updateSessionExerciseTarget(first.id, target(90))
        assertEquals(startedAt to startedAt.plusSeconds(90), draft().restTimer!!.let { it.startedAt to it.endsAt })
        // Um tempo que já passou encerra o descanso.
        sessions.updateSessionExerciseTarget(first.id, target(10)); assertNull(draft().restTimer); assertNull(draft().restSetId)
        // Entre os lados vale o tempo entre lados, e não o descanso normal.
        val uni = addUnilateral(session, weighted(1, side = 20))
        sessions.confirmSide(uni.sets[0].id, SetSide.LEFT, SideValues(15.0, 10))
        val between = draft().restTimer!!.startedAt
        sessions.updateSessionExerciseTarget(uni.id, weighted(1, side = 20, rest = 180)); assertEquals(20L, draft().restSeconds())
        sessions.updateSessionExerciseTarget(uni.id, weighted(1, side = 45)); assertEquals(between.plusSeconds(45), draft().restTimer!!.endsAt)
        assertTrue(draft().restBetweenSides)
    }

    @Test fun failingToConfirmASideChangesNothing() = runBlocking {
        val id = addUnilateral(start(), weighted(2, side = 20)).sets[0].id
        val before = draft()
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_rest BEFORE UPDATE OF rest_started_at ON sessions BEGIN SELECT RAISE(ABORT, 'injected failure'); END")
        assertRejects<android.database.SQLException> { sessions.confirmSide(id, SetSide.LEFT, SideValues(15.0, 10), propagateWeight = true, mirror = true) }
        assertEquals(before, draft())
    }

    /** S18: no tempo, cada lado pode ser cronometrado sozinho; parar antes do direito confirma só o esquerdo e descansa. */
    @Test fun timedSidesCanBeRecordedSeparately() = runBlocking {
        val session = start()
        val (first, second) = addUnilateral(session, ExerciseTarget.Timed(2, 30, Duration.ofSeconds(60), 20)).sets.map { it.id }
        assertTrue(sessions.startSetTimer(first, SetSide.LEFT))
        assertEquals(2, draft().setTimer!!.sides)
        clock.now = clock.now.plusSeconds(3 + 12)
        sessions.stopSetTimer(session.id)
        assertEquals(SetSide.LEFT to 12, set(first).let { it.confirmedSide to it.durationSeconds })
        assertNull(draft().setTimer)
        assertTrue(draft().restBetweenSides)
        assertEquals(clock.instant().plusSeconds(20), draft().restTimer!!.endsAt)

        assertFalse(sessions.startSetTimer(first, SetSide.LEFT))
        assertTrue(sessions.startSetTimer(first, SetSide.RIGHT))
        assertEquals(SetSide.RIGHT to 1, draft().setTimer!!.let { it.side to it.sides })
        clock.now = clock.now.plusSeconds(3 + 33)
        sessions.stopSetTimer(session.id)
        assertEquals(listOf(true, 12, 33), set(first).let { listOf(it.isCompleted, it.durationSeconds, it.durationSecondsRight) })
        assertEquals(60L, draft().restSeconds())

        sessions.startSetTimer(second, SetSide.RIGHT)
        clock.now = clock.now.plusSeconds(3 + 25)
        sessions.stopSetTimer(session.id)
        assertEquals(SetSide.RIGHT to 25, set(second).let { it.confirmedSide to it.durationSecondsRight })
    }

    /** UX-FB-15: em tempo, o valor substitui a troca de 5 s; zero passa direto ao outro lado. */
    @Test fun sideRestReplacesTheSwitchOfTheSetTimer() = runBlocking {
        val id = (exercises.createCustom(ExerciseDraft("Lateral", trackingType = TrackingType.TIME, isUnilateral = true)) as SaveExerciseResult.Saved).exerciseId
        val session = start()
        for ((side, total) in listOf<Pair<Int?, Long>>(null to 65, 0 to 60, 20 to 80)) {
            val added = sessions.addExerciseToSession(session.id, id, ExerciseTarget.Timed(1, 30, Duration.ZERO, side))!!
            val set = draft().exercises.single { it.id == added }.sets.single()
            assertTrue(sessions.startSetTimer(set.id))
            val timer = draft().setTimer!!
            assertEquals(total, Duration.between(timer.startedAt, timer.targetReachedAt).seconds)
            clock.now = timer.targetReachedAt
            sessions.stopSetTimer(session.id)
            val done = draft().exercises.single { it.id == added }.sets.single()
            assertTrue(done.isCompleted)
            for (one in SetSide.entries) assertEquals(30, (if (done.sidesSplit && one == SetSide.RIGHT) done.durationSecondsRight else done.durationSeconds))
        }
    }

    /** Série extra repete os dois lados da anterior, no rascunho e no treino concluído. */
    @Test fun extraSetCopiesBothSides() = runBlocking {
        val uni = exercises.createCustom(ExerciseDraft("Remada unilateral", isUnilateral = true)) as SaveExerciseResult.Saved
        plans.addExerciseToWorkout(workoutId, uni.exerciseId, ExerciseTarget.Repetitions(1, 10, 10, Duration.ofSeconds(30)))
        val session = start()
        val item = session.exercises.single { it.name == "Remada unilateral" }
        val values = SetValues(20.0, 10, sidesSplit = true, weightKgRight = 18.0, repsRight = 8)
        sessions.saveSetAndSetCompleted(item.sets.single().id, values, true)
        sessions.addSet(item.id)
        val added = draft().exercises.single { it.id == item.id }.sets.last()
        assertFalse(added.isCompleted)
        assertEquals(values, SetValues(added.weightKg, added.reps, added.durationSeconds, added.sidesSplit, added.weightKgRight, added.repsRight, added.durationSecondsRight))
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id))
        val id = sessions.addCompletedSet(item.id)!!
        val recorded = sessions.observeSession(session.id).first()!!.exercises.single().sets.single { it.id == id }
        assertTrue(recorded.sidesSplit)
        assertEquals(18.0, recorded.weightKgRight!!, 0.0)
        assertEquals(8, recorded.repsRight)
    }

    /** UX-FB-17 */
    @Test fun replacingUntouchedExerciseTakesItsPlaceAndKeepsThePlan() = runBlocking {
        val other = exercises.createCustom(ExerciseDraft("Crucifixo novo")) as SaveExerciseResult.Saved
        val session = start()
        val original = session.exercises[0]
        sessions.setExerciseNote(original.id, "pegada aberta")
        val newId = sessions.replaceSessionExercise(session.id, original.id, other.exerciseId, original.target)!!
        val after = draft().exercises
        assertEquals(listOf("Crucifixo novo", "Prancha"), after.map { it.name })
        assertEquals(listOf(0, 1), after.map { it.position })
        assertEquals(newId, after[0].id)
        assertEquals(2, after[0].sets.size)
        assertEquals("pegada aberta", after[0].note)
        assertEquals("Halter", plans.observePlan(planId).first()!!.workouts.single().exercises[0].exercise.name)
    }

    @Test fun replacingWithCompletedSetsKeepsThemInTheOriginalAndAddsTheRest() = runBlocking {
        val other = exercises.createCustom(ExerciseDraft("Crucifixo novo")) as SaveExerciseResult.Saved
        val session = start()
        val original = session.exercises[0]
        sessions.saveSetAndSetCompleted(original.sets[0].id, SetValues(30.0, 9), true)
        val rest = draft().restTimer
        assertNotNull(sessions.replaceSessionExercise(session.id, original.id, other.exerciseId, original.target))
        val after = draft()
        assertEquals(listOf("Halter", "Crucifixo novo", "Prancha"), after.exercises.map { it.name })
        assertEquals(listOf(0, 1, 2), after.exercises.map { it.position })
        assertEquals(listOf(30.0 to 9), after.exercises[0].sets.map { it.weightKg to it.reps })
        assertTrue(after.exercises[0].isCompleted)
        assertEquals(1, after.exercises[1].sets.size)
        assertFalse(after.exercises[1].sets.single().isCompleted)
        assertEquals(rest, after.restTimer)
        // Todas concluídas: o novo ainda entra com uma série.
        sessions.saveSetAndSetCompleted(after.exercises[1].sets.single().id, SetValues(10.0, 10), true)
        val third = exercises.createCustom(ExerciseDraft("Peck deck novo")) as SaveExerciseResult.Saved
        sessions.replaceSessionExercise(session.id, after.exercises[1].id, third.exerciseId, after.exercises[1].target)
        assertEquals(1, draft().exercises.single { it.name == "Peck deck novo" }.sets.size)
    }

    @Test fun replacingStopsTheTimerOfTheRemovedSetAndRejectsWrongTypeOrCompletedSession() = runBlocking {
        val timed = exercises.createCustom(ExerciseDraft("Ponte", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved
        val session = start()
        val plank = session.exercises[1]
        assertTrue(sessions.startSetTimer(plank.sets[0].id))
        assertRejects<IllegalArgumentException> { sessions.replaceSessionExercise(session.id, plank.id, timed.exerciseId, session.exercises[0].target) }
        assertEquals(listOf("Halter", "Prancha"), draft().exercises.map { it.name })
        assertNotNull(draft().setTimer)
        sessions.replaceSessionExercise(session.id, plank.id, timed.exerciseId, plank.target)
        assertNull(draft().setTimer)
        assertNull(db.sessionDao().getSessionEntity(session.id)!!.setTimerSetId)
        val weight = draft().exercises[0]
        sessions.saveSetAndSetCompleted(weight.sets[0].id, SetValues(10.0, 8), true)
        sessions.finishSession(session.id)
        assertNull(sessions.replaceSessionExercise(session.id, weight.id, weight.exerciseId!!, weight.target))
    }

    /** S16: prancha lateral — esquerda, 5 s de troca, direita; Parar grava cada lado. */
    @Test fun unilateralTimedSetRecordsEachSide() = runBlocking {
        val side = exercises.createCustom(ExerciseDraft("Prancha lateral X", trackingType = TrackingType.TIME, isUnilateral = true)) as SaveExerciseResult.Saved
        plans.addExerciseToWorkout(workoutId, side.exerciseId, ExerciseTarget.Timed(1, 30, Duration.ofSeconds(30)))
        val session = start()
        val set = session.exercises.single { it.name == "Prancha lateral X" }.sets.single()
        assertTrue(sessions.startSetTimer(set.id))
        assertEquals(2, draft().setTimer!!.sides)
        clock.now = clock.now.plusSeconds(3 + 30 + 5 + 28)
        sessions.stopSetTimer(session.id)
        val recorded = draft().exercises.single { it.name == "Prancha lateral X" }.sets.single()
        assertTrue(recorded.isCompleted)
        assertTrue(recorded.sidesSplit)
        assertEquals(30, recorded.durationSeconds)
        assertEquals(28, recorded.durationSecondsRight)
    }

    /** 0.6.1: trocar a cor da divisão atualiza os treinos já feitos (histórico e estatísticas). */
    @Test fun changingWorkoutColorUpdatesItsSessions(): Unit = runBlocking {
        val first = start()
        sessions.saveSetAndSetCompleted(first.exercises[0].sets[0].id, SetValues(10.0, 8), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(first.id, partial = true))
        plans.setWorkoutColor(workoutId, 0x123456)
        assertEquals(0x123456, sessions.observeHistory().first().single().workoutColor)
        val draft = start()
        assertEquals(0x123456, db.sessionDao().getSessionEntity(draft.id)!!.workoutColor)
        plans.setWorkoutColor(workoutId, 0xC0479A)
        assertEquals(0xC0479A, sessions.observeHistory().first().single().workoutColor)
        assertEquals(0xC0479A, db.sessionDao().getSessionEntity(draft.id)!!.workoutColor)
        assertRejects<IllegalArgumentException>("Cor inválida") { plans.setWorkoutColor(workoutId, 0x1000000) }
    }

    /** UX-FB-25: divisão nova e divisões de modelo recebem a primeira cor da paleta ainda livre no plano. */
    @Test fun newWorkoutsGetTheFirstFreePaletteColor(): Unit = runBlocking {
        val palette = com.loggym.domain.model.WorkoutColors.palette
        val template = plans.templates().first { it.workouts.size >= 3 }
        val fromTemplate = plans.observePlan(plans.createFromTemplate(template.key, activate = false)).first()!!.workouts
        assertEquals(palette.take(fromTemplate.size), fromTemplate.map { it.color })
        val plan = plans.createPlan("Cores")
        val a = plans.addWorkout(plan, "A")
        val b = plans.addWorkout(plan, "B")
        plans.setWorkoutColor(a, palette[1])
        val c = plans.addWorkout(plan, "C")
        assertEquals(listOf(palette[1], palette[1], palette[0]), listOf(a, b, c).map { id -> plans.observePlan(plan).first()!!.workouts.single { it.id == id }.color })
    }

    @Test fun changingExerciseToUnilateralUpdatesPastSessionsOnlyWhenAsked() = runBlocking {
        val first = start()
        val exercise = first.exercises[0]
        sessions.saveSetAndSetCompleted(exercise.sets[0].id, SetValues(20.0, 10), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(first.id, partial = true))
        fun volume(session: Session) = com.loggym.domain.logic.SessionMetrics.totalVolumeKg(session)!!.toDouble()
        assertEquals(200.0, volume(sessions.observeSession(first.id).first()!!), 0.0)
        val before = sessions.observeSession(first.id).first()!!
        assertTrue(exercises.update(exercise.exerciseId!!, ExerciseDraft("Halter", isUnilateral = true)) is SaveExerciseResult.Saved)
        assertEquals(before, sessions.observeSession(first.id).first()!!)
        assertTrue(exercises.update(exercise.exerciseId!!, ExerciseDraft("Halter", isUnilateral = true), recalculateHistory = true) is SaveExerciseResult.Saved)
        val updated = sessions.observeSession(first.id).first()!!
        assertTrue(updated.exercises[0].isUnilateral)
        assertEquals(400.0, volume(updated), 0.0)
        assertEquals(400.0, sessions.observeHistory().first().single().volumeKg!!.toDouble(), 0.0)
        exercises.update(exercise.exerciseId!!, ExerciseDraft("Halter", isUnilateral = false), recalculateHistory = true)
        assertEquals(200.0, volume(sessions.observeSession(first.id).first()!!), 0.0)
    }

    @Test fun exerciseNoteIsSavedTrimmedAndClearedInDraftAndHistory(): Unit = runBlocking {
        val session = start()
        val id = session.exercises[0].id
        assertTrue(sessions.setExerciseNote(id, "  Falhei na 1ª e reduzi a carga  "))
        assertEquals("Falhei na 1ª e reduzi a carga", draft().exercises[0].note)
        sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(10.0, 8), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id, partial = true))
        assertEquals("Falhei na 1ª e reduzi a carga", sessions.observeSession(session.id).first()!!.exercises[0].note)
        assertTrue(sessions.setExerciseNote(id, "   "))
        assertNull(sessions.observeSession(session.id).first()!!.exercises[0].note)
        assertNull(start().exercises[0].note) // o próximo treino começa sem anotação
        assertFalse(sessions.setExerciseNote(9_999, "x"))
        assertRejects<IllegalArgumentException> { sessions.setExerciseNote(id, "x".repeat(com.loggym.domain.model.InputRules.SESSION_NOTE_MAX_LENGTH + 1)) }
    }

    @Test fun mixedSessionFinishesAndPrefillsOnlyCompletedValues() = runBlocking {
        val before = start()
        val weight = before.exercises[0].sets.first()
        val timed = before.exercises[1].sets.first()
        sessions.saveSetAndSetCompleted(weight.id, SetValues(22.5, 0), true)
        sessions.saveSetAndSetCompleted(timed.id, SetValues(durationSeconds = 45), true)
        assertEquals(clock.instant().plusSeconds(60), draft().restTimer!!.endsAt)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(before.id))
        assertNull(sessions.observeDraft().first())
        val completed = sessions.observeSession(before.id).first()!!
        assertEquals(SessionStatus.COMPLETED, completed.status)
        assertEquals(2, completed.completedSetCount)
        assertEquals(clock.instant(), completed.finishedAt)
        assertNull(completed.restTimer)
        val next = start()
        assertEquals(22.5, next.exercises[0].sets[0].weightKg!!, 0.0)
        assertEquals(0, next.exercises[0].sets[0].reps)
        assertEquals(45, next.exercises[1].sets[0].durationSeconds)
        assertNull(next.exercises[1].sets[1].durationSeconds)
        assertFalse(next.exercises[1].sets[0].isCompleted)
        preferences.setPrefillEnabled(false)
        assertEquals(next, draft())
        sessions.discardSession(next.id)
        val empty = start()
        assertTrue(empty.exercises.flatMap { it.sets }.all { it.weightKg == null && it.reps == null && it.durationSeconds == null && !it.isCompleted })
        preferences.setPrefillEnabled(true)
        assertEquals(empty, draft())
        sessions.discardSession(empty.id)
        assertEquals(45, start().exercises[1].sets[0].durationSeconds)
    }

    @Test fun preferenceReadFailureDoesNotCreatePartialDraft() = runBlocking {
        val broken = object : UserPreferencesRepository by preferences {
            override val settings = kotlinx.coroutines.flow.flow<com.loggym.domain.model.UserSettings> { throw java.io.IOException() }
        }
        val repository = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, broken)
        assertRejects<java.io.IOException> { repository.startSession(workoutId) }
        assertNull(sessions.observeDraft().first())
        val existing = start()
        assertEquals(StartSessionResult.DraftAlreadyExists(existing.id), repository.startSession(workoutId))
    }

    @Test fun incompleteSetsStayNullAndEmptySessionsCannotFinish() = runBlocking {
        val session = start()
        assertEquals(FinishSessionResult.NoCompletedSets, sessions.finishSession(session.id))
        sessions.saveSetAndSetCompleted(session.exercises[1].sets[0].id, SetValues(), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id))
        val completed = sessions.observeSession(session.id).first()!!
        assertEquals(1, completed.exercises.size)
        assertNull(completed.exercises.single().sets.single().durationSeconds)
        assertTrue(completed.exercises.single().sets.single().isCompleted)
    }

    /** S18: o tempo do cronômetro define a duração salva, sem passar do horário atual. */
    @Test fun finishingWithTheTimerDurationSetsTheSavedDuration() = runBlocking {
        for ((recorded, expected) in listOf(700L to 700L, 99_999L to 3_600L, null to 3_600L)) {
            val session = start()
            val (exercise, set) = session.exercises.map { it to it.sets[0] }.first { it.first.trackingType == TrackingType.WEIGHT_REPS }
            sessions.saveSetAndSetCompleted(set.id, SetValues(10.0, 8), true)
            assertFalse(exercise.isUnilateral)
            clock.now = session.startedAt.plusSeconds(3_600)
            assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id, durationSeconds = recorded))
            val saved = sessions.observeSession(session.id).first()!!
            assertEquals(expected, Duration.between(saved.startedAt, saved.finishedAt!!).seconds)
        }
    }

    @Test fun snapshotAndExtraSetsDoNotChangePlanAndDiscardIsNotHistory() = runBlocking {
        val session = start()
        val exercise = session.exercises[1]
        sessions.updateSetValues(exercise.sets.last().id, SetValues(durationSeconds = 40))
        sessions.addSet(exercise.id)
        assertEquals(40, draft().exercises[1].sets.last().durationSeconds)
        assertEquals(2, plans.observePlan(planId).first()!!.workouts.single().exercises[1].target.targetSets)
        sessions.saveSetAndSetCompleted(exercise.sets[0].id, SetValues(), true)
        assertFalse(sessions.removeSet(exercise.sets[0].id))
        assertTrue(sessions.removeSet(exercise.sets[1].id))
        plans.renamePlan(planId, "Renomeado")
        plans.deletePlan(planId)
        assertEquals("Plano", draft().planName)
        assertEquals(TrackingType.TIME, draft().exercises[1].trackingType)
        assertTrue(sessions.discardSession(session.id))
        assertTrue(sessions.observeHistory().first().isEmpty())
        assertNull(sessions.observeDraft().first())
    }

    @Test fun duplicateCheckDoesNotRestartAndUncheckStopsItsRest() = runBlocking {
        val session = start()
        val set = session.exercises[0].sets[0]
        sessions.saveSetAndSetCompleted(set.id, SetValues(0.0, 8), true)
        val timer = draft().restTimer
        clock.now = clock.now.plusSeconds(10)
        sessions.saveSetAndSetCompleted(set.id, SetValues(0.0, 8), true)
        assertEquals(timer, draft().restTimer)
        // S18: sem a série de origem, o descanso dela não faz mais sentido.
        sessions.saveSetAndSetCompleted(set.id, SetValues(0.0, 8), false)
        assertNull(draft().restTimer)
        sessions.saveSetAndSetCompleted(set.id, SetValues(0.0, 8), true)
        assertNotNull(draft().restTimer)
        sessions.skipRest(session.id)
        assertNull(draft().restTimer)
        val prescribed = plans.observePlan(planId).first()!!.workouts.single().exercises.first()
        plans.updateWorkoutExercise(prescribed.id, ExerciseTarget.Repetitions(2, 8, 12, Duration.ZERO))
        sessions.discardSession(session.id)
        val next = start()
        sessions.saveSetAndSetCompleted(next.exercises[1].sets[0].id, SetValues(), true)
        sessions.saveSetAndSetCompleted(next.exercises[0].sets[0].id, SetValues(), true)
        assertNull(draft().restTimer)
    }

    @Test fun failingRestWriteRollsBackValuesAndCheck() = runBlocking {
        val session = start()
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_rest BEFORE UPDATE OF rest_started_at ON sessions BEGIN SELECT RAISE(ABORT, 'injected failure'); END")
        try {
            sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(20.0, 8), true)
            fail("Expected rollback")
        } catch (_: android.database.SQLException) { }
        val set = draft().exercises[0].sets[0]
        assertNull(set.weightKg)
        assertFalse(set.isCompleted)
        assertNull(draft().restTimer)
    }

    @Test fun failingFinishRollsBackDeletionsAndStatus() = runBlocking {
        val session = start()
        sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(), true)
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_finish BEFORE UPDATE OF status ON sessions BEGIN SELECT RAISE(ABORT, 'injected failure'); END")
        try { sessions.finishSession(session.id); fail("Expected rollback") }
        catch (_: android.database.SQLException) { }
        assertEquals(2, draft().exercises.size)
        assertEquals(4, draft().exercises.sumOf { it.sets.size })
        assertTrue(sessions.observeHistory().first().isEmpty())
    }

    @Test fun concurrentStartsCreateOneDraft() = runBlocking {
        val results = coroutineScope {
            listOf(async(Dispatchers.Default) { sessions.startSession(workoutId) },
                async(Dispatchers.Default) { sessions.startSession(workoutId) }).awaitAll()
        }
        assertEquals(1, results.count { it is StartSessionResult.Started })
        assertEquals(1, results.count { it is StartSessionResult.DraftAlreadyExists })
    }

    @Test fun rejectsInvalidValuesAndTypeChangesAndProtectsCompletedSessions() = runBlocking {
        val session = start()
        val exercise = session.exercises[1]
        try { sessions.updateSetValues(exercise.sets[0].id, SetValues(durationSeconds = 0)); fail() }
        catch (_: IllegalArgumentException) { }
        try { sessions.updateSetValues(exercise.sets[0].id, SetValues(1.0, 1)); fail() }
        catch (_: IllegalArgumentException) { }
        try { sessions.updateSetValues(session.exercises[0].sets[0].id, SetValues(Double.NaN, 1)); fail() }
        catch (_: IllegalArgumentException) { }
        assertEquals(SaveExerciseResult.NotEditable, exercises.update(exercise.exerciseId!!, ExerciseDraft("Prancha")))
        sessions.saveSetAndSetCompleted(exercise.sets[0].id, SetValues(durationSeconds = 30), true)
        sessions.finishSession(session.id)
        try { sessions.updateSetValues(exercise.sets[0].id, SetValues(durationSeconds = 99)); fail() }
        catch (_: IllegalStateException) { }
        assertFalse(sessions.removeSet(exercise.sets[0].id))
        assertEquals(30, sessions.observeSession(session.id).first()!!.exercises.single().sets.single().durationSeconds)
    }

    @Test fun fileDatabaseSurvivesClosingAndReopening() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "sprint2-reopen-test.db"
        context.deleteDatabase(name)
        db.close()
        db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_1_2).build()
        repositories()
        try {
            planId = plans.createPlan("Persistido")
            plans.setActivePlan(planId)
            workoutId = plans.addWorkout(planId, "A")
            val id = (exercises.createCustom(ExerciseDraft("Tempo", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId
            plans.addExerciseToWorkout(workoutId, id, ExerciseTarget.Timed(2, 30, Duration.ofSeconds(60)))
            val session = start()
            sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(durationSeconds = 50), true)
            val timer = draft().restTimer
            val half = addUnilateral(session, weighted(1, side = 45)).sets[0].id
            sessions.confirmSide(half, SetSide.LEFT, SideValues(15.0, 10))
            val sideRest = draft()
            assertNotEquals(timer, sideRest.restTimer)
            db.close()
            db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_1_2).build()
            repositories()
            assertEquals(session.id, draft().id)
            assertEquals(50, draft().exercises[0].sets[0].durationSeconds)
            assertEquals(sideRest, draft())
            assertEquals(SetSide.LEFT, set(half).confirmedSide)
            assertTrue(draft().restBetweenSides)
            assertEquals(SessionStatus.DRAFT, draft().status)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun completedMixedSnapshotSurvivesPrescriptionEditsAndSourceDeletion() = runBlocking {
        val draft = start()
        sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, SetValues(0.0, 0), true)
        sessions.saveSetAndSetCompleted(draft.exercises[0].sets[1].id, SetValues(), true)
        sessions.saveSetAndSetCompleted(draft.exercises[1].sets[0].id, SetValues(durationSeconds = 45), true)
        clock.now = clock.now.plusSeconds(125)
        sessions.finishSession(draft.id)
        val snapshot = sessions.observeSession(draft.id).first()!!
        val plan = plans.observePlan(planId).first()!!
        plans.renamePlan(planId, "Plano novo")
        plans.renameWorkout(workoutId, "Divisão nova")
        for (item in plan.workouts.single().exercises) {
            val target = if (item.exercise.trackingType == TrackingType.TIME)
                ExerciseTarget.Timed(4, 90, Duration.ZERO)
            else ExerciseTarget.Repetitions(4, 10, 20, Duration.ZERO)
            plans.updateWorkoutExercise(item.id, target)
            exercises.update(item.exercise.id, ExerciseDraft("Novo ${item.exercise.id}", trackingType = item.exercise.trackingType))
        }
        assertEquals(snapshot, sessions.observeSession(draft.id).first())
        plan.workouts.single().exercises.forEach { exercises.deleteCustom(it.exercise.id) }
        plans.deletePlan(planId)
        assertEquals(snapshot, sessions.observeSession(draft.id).first())
        assertEquals("Halter", snapshot.exercises[0].name)
        assertEquals(0.0, snapshot.exercises[0].sets[0].weightKg!!, 0.0)
        assertNull(snapshot.exercises[0].sets[1].weightKg)
        assertEquals(45, snapshot.exercises[1].sets.single().durationSeconds)
        assertEquals(30, snapshot.exercises[1].target.durationSeconds)
    }

    @Test fun historyExcludesDraftsAndDiscardsAndOrdersCompletedSessionsNewestFirst() = runBlocking {
        val first = start()
        sessions.saveSetAndSetCompleted(first.exercises[0].sets[0].id, SetValues(1.0, 1), true)
        sessions.finishSession(first.id)
        clock.now = clock.now.plusSeconds(60)
        val discarded = start()
        assertEquals(listOf(first.id), sessions.observeHistory().first().map { it.id })
        sessions.discardSession(discarded.id)
        assertEquals(listOf(first.id), sessions.observeHistory().first().map { it.id })
        val last = start()
        sessions.saveSetAndSetCompleted(last.exercises[1].sets[0].id, SetValues(durationSeconds = 45), true)
        sessions.finishSession(last.id)
        assertEquals(listOf(last.id, first.id), sessions.observeHistory().first().map { it.id })
    }

    /** S15: agregados da linha do histórico distinguem volume nulo de zero e carregam a marcação parcial. */
    @Test fun historyRowsAggregateCompletedSetsVolumeAndPartialFlag() = runBlocking {
        val first = start()
        sessions.saveSetAndSetCompleted(first.exercises[0].sets[0].id, SetValues(20.0, 10), true)
        sessions.saveSetAndSetCompleted(first.exercises[0].sets[1].id, SetValues(null, 8), true)
        sessions.saveSetAndSetCompleted(first.exercises[1].sets[0].id, SetValues(durationSeconds = 45), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(first.id, partial = true))
        clock.now = clock.now.plusSeconds(3_600)
        val timedOnly = start()
        sessions.saveSetAndSetCompleted(timedOnly.exercises[1].sets[0].id, SetValues(durationSeconds = 30), true)
        sessions.finishSession(timedOnly.id)
        val (latest, older) = sessions.observeHistory().first()
        assertEquals(timedOnly.id, latest.id)
        assertFalse(latest.isPartial)
        assertEquals(1, latest.exerciseCount); assertEquals(1, latest.completedSetCount)
        assertNull(latest.volumeKg)
        assertTrue(older.isPartial)
        assertEquals(2, older.exerciseCount); assertEquals(3, older.completedSetCount)
        assertEquals(200.0, older.volumeKg!!, 0.0)
        assertTrue(sessions.observeSession(first.id).first()!!.isPartial)
    }

    /** S15: exclusão e marcação parcial só atingem sessões concluídas; o pré-preenchimento recua ao treino anterior. */
    @Test fun deletingCompletedSessionFallsBackPrefillAndNeverTouchesDrafts() = runBlocking {
        val first = start()
        sessions.saveSetAndSetCompleted(first.exercises[0].sets[0].id, SetValues(20.0, 10), true)
        sessions.finishSession(first.id)
        clock.now = clock.now.plusSeconds(60)
        val second = start()
        assertEquals(20.0, second.exercises[0].sets[0].weightKg!!, 0.0)
        sessions.saveSetAndSetCompleted(second.exercises[0].sets[0].id, SetValues(30.0, 5), true)
        sessions.finishSession(second.id)
        clock.now = clock.now.plusSeconds(60)
        val draft = start()
        assertEquals(30.0, draft.exercises[0].sets[0].weightKg!!, 0.0)
        assertFalse(sessions.deleteCompletedSession(draft.id))
        assertFalse(sessions.setSessionPartial(draft.id, true))
        assertFalse(draft().isPartial)
        sessions.discardSession(draft.id)
        assertTrue(sessions.setSessionPartial(second.id, true))
        assertTrue(sessions.deleteCompletedSession(second.id))
        assertFalse(sessions.deleteCompletedSession(second.id))
        assertNull(sessions.observeSession(second.id).first())
        assertEquals(listOf(first.id), sessions.observeHistory().first().map { it.id })
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM session_sets").use { it.moveToFirst(); assertEquals(1, it.getInt(0)) }
        assertEquals(20.0, start().exercises[0].sets[0].weightKg!!, 0.0)
    }

    /** Desfazer devolve o treino idêntico (ids, lados, anotação); depois de descartado, a exclusão é definitiva. */
    @Test fun deletedSessionCanBeRestoredIdenticallyUntilForgotten() = runBlocking {
        val session = start()
        sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(20.0, 10), true)
        sessions.saveSetAndSetCompleted(session.exercises[1].sets[0].id, SetValues(durationSeconds = 40), true)
        sessions.setExerciseNote(session.exercises[0].id, "banco 3")
        sessions.finishSession(session.id, partial = true)
        val before = sessions.observeSession(session.id).first()!!
        assertTrue(sessions.deleteCompletedSession(session.id))
        assertNull(sessions.observeSession(session.id).first())
        assertTrue(sessions.undoDeleteCompletedSession())
        assertEquals(before, sessions.observeSession(session.id).first())
        assertFalse(sessions.undoDeleteCompletedSession())
        assertTrue(sessions.deleteCompletedSession(session.id))
        sessions.forgetDeletedSession()
        assertFalse(sessions.undoDeleteCompletedSession())
        assertTrue(sessions.observeHistory().first().isEmpty())
    }

    @Test fun completedSessionExercisesCanBeAddedReplacedAndReorderedWithoutTouchingDrafts() = runBlocking {
        val other = (exercises.createCustom(ExerciseDraft("Trocado", muscles = MuscleParticipations.of(MuscleGroup.CALVES),
            equipment = Equipment.DUMBBELLS)) as SaveExerciseResult.Saved).exerciseId
        val timed = (exercises.createCustom(ExerciseDraft("Tempo", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId
        val session = start()
        sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(20.0, 10), true)
        sessions.setExerciseNote(session.exercises[0].id, "fica")
        assertNull(sessions.addCompletedExercise(session.id, other))
        assertFalse(sessions.replaceCompletedExercise(session.exercises[0].id, other))
        assertFalse(sessions.reorderCompletedExercises(session.id, session.exercises.map { it.id }.reversed()))
        sessions.finishSession(session.id)
        suspend fun done() = sessions.observeSession(session.id).first()!!
        val original = done().exercises.single()

        assertFalse(sessions.replaceCompletedExercise(original.id, timed))
        assertTrue(sessions.replaceCompletedExercise(original.id, other))
        val replaced = done().exercises.single()
        assertEquals(listOf(other, "Trocado", setOf(MuscleGroup.CALVES), Equipment.DUMBBELLS),
            listOf(replaced.exerciseId, replaced.name, replaced.muscles.groups, replaced.equipment))
        assertEquals(original.sets, replaced.sets)
        assertEquals("fica", replaced.note)
        assertEquals(400.0, sessions.observeHistory().first().single().volumeKg!!, 0.0)

        val setId = sessions.addCompletedExercise(session.id, timed)!!
        val added = done().exercises[1]
        assertEquals(setId, added.sets.single().id)
        assertTrue(added.sets.single().isCompleted)
        assertNull(added.sets.single().durationSeconds)
        assertTrue(sessions.updateCompletedSet(setId, SetValues(durationSeconds = 45)))
        assertFalse(sessions.reorderCompletedExercises(session.id, listOf(added.id)))
        assertTrue(sessions.reorderCompletedExercises(session.id, listOf(added.id, original.id)))
        assertEquals(listOf("Tempo", "Trocado"), done().exercises.map { it.name })
    }

    @Test fun completedSessionTimesAndSetsCanBeEditedButNeverEmptiedOrDraftsTouched() = runBlocking {
        val done = start()
        val firstSet = done.exercises[0].sets[0].id
        sessions.saveSetAndSetCompleted(firstSet, SetValues(20.0, 10), true)
        sessions.finishSession(done.id)
        // Horários: término antes do início é rejeitado; o válido é gravado.
        val newStart = clock.now.minusSeconds(7_200); val newEnd = clock.now.minusSeconds(3_600)
        assertRejects<IllegalArgumentException>("O término não pode anteceder o início") { sessions.updateCompletedSessionTimes(done.id, newEnd, newStart) }
        assertTrue(sessions.updateCompletedSessionTimes(done.id, newStart, newEnd))
        sessions.observeSession(done.id).first()!!.let { assertEquals(newStart, it.startedAt); assertEquals(newEnd, it.finishedAt) }
        // Séries: edição mantém concluída; adicionar copia a última; não remove a única restante.
        assertTrue(sessions.updateCompletedSet(firstSet, SetValues(22.5, 8)))
        assertFalse(sessions.removeCompletedSet(firstSet))
        val added = sessions.addCompletedSet(done.exercises[0].id)!!
        sessions.observeSession(done.id).first()!!.exercises[0].sets.let { sets ->
            assertEquals(listOf(22.5, 22.5), sets.filter { it.isCompleted }.map { it.weightKg })
            assertTrue(sets.first { it.id == added }.isCompleted)
        }
        assertTrue(sessions.removeCompletedSet(added))
        assertEquals(1, sessions.observeHistory().first().single().completedSetCount)
        // Rascunho nunca é alterado por estas operações.
        clock.now = clock.now.plusSeconds(60)
        val draft = start()
        assertFalse(sessions.updateCompletedSessionTimes(draft.id, newStart, newEnd))
        assertFalse(sessions.updateCompletedSet(draft.exercises[0].sets[0].id, SetValues(1.0, 1)))
        assertNull(sessions.addCompletedSet(draft.exercises[0].id))
        assertFalse(sessions.removeCompletedSet(draft.exercises[0].sets[0].id))
    }

    @Test fun clearAffectsOnlySelectedOccurrenceAndPreservesRestPlanAndHistory() = runBlocking {
        val before = start()
        val weight = before.exercises[0]
        sessions.saveSetAndSetCompleted(weight.sets[0].id, SetValues(0.0, 0), true)
        sessions.addSet(weight.id)
        sessions.saveSetAndSetCompleted(before.exercises[1].sets[0].id, SetValues(durationSeconds = 45), true)
        val populated = draft()
        val plan = plans.observePlan(planId).first()
        assertTrue(sessions.clearExerciseSets(weight.id))
        assertTrue(sessions.clearExerciseSets(weight.id))
        val cleared = draft()
        assertEquals(populated.restTimer, cleared.restTimer)
        assertEquals(populated.exercises[0].sets.map { it.id }, cleared.exercises[0].sets.map { it.id })
        assertEquals(populated.exercises[1], cleared.exercises[1])
        assertTrue(cleared.exercises[0].sets.all { it.weightKg == null && it.reps == null && !it.isCompleted })
        assertEquals(plan, plans.observePlan(planId).first())
        sessions.finishSession(before.id)
        val completed = sessions.observeSession(before.id).first()
        assertFalse(sessions.clearExerciseSets(before.exercises[1].id))
        assertFalse(sessions.clearExerciseSets(Long.MAX_VALUE))
        assertEquals(completed, sessions.observeSession(before.id).first())
    }

    @Test fun clearingTimedOccurrenceDoesNotClearAnotherOccurrenceOfSameExercise() = runBlocking {
        val timedPrescription = plans.observePlan(planId).first()!!.workouts.single().exercises[1]
        plans.addExerciseToWorkout(workoutId, timedPrescription.exercise.id,
            ExerciseTarget.Timed(2, 30, Duration.ofSeconds(37)))
        val before = start()
        val timed = before.exercises[1]
        val repeated = before.exercises[2]
        sessions.saveSetAndSetCompleted(timed.sets[0].id, SetValues(durationSeconds = 45), true)
        sessions.addSet(timed.id)
        sessions.saveSetAndSetCompleted(repeated.sets[0].id, SetValues(durationSeconds = 60), true)
        val populated = draft()
        assertTrue(sessions.clearExerciseSets(timed.id))
        val cleared = draft()
        assertEquals(populated.restTimer, cleared.restTimer)
        assertEquals(populated.exercises[2], cleared.exercises[2])
        assertEquals(populated.exercises[1].sets.map { it.id }, cleared.exercises[1].sets.map { it.id })
        assertTrue(cleared.exercises[1].sets.all {
            it.durationSeconds == null && it.weightKg == null && it.reps == null && !it.isCompleted
        })
        // Nova instância do repositório lê a limpeza persistida, sem reaplicar histórico.
        repositories()
        assertEquals(cleared, draft())
    }

    @Test fun failedClearRollsBackAllSets() = runBlocking {
        val before = start()
        val exercise = before.exercises[0]
        exercise.sets.forEach { sessions.updateSetValues(it.id, SetValues(12.5, 0)) }
        val snapshot = draft()
        db.openHelper.writableDatabase.execSQL("""CREATE TRIGGER fail_clear BEFORE UPDATE ON session_sets
            WHEN OLD.session_exercise_id = ${exercise.id} AND OLD.position = 1
            BEGIN SELECT RAISE(ABORT, 'clear failure'); END""")
        assertRejects<android.database.SQLException>("clear failure") { sessions.clearExerciseSets(exercise.id) }
        assertEquals(snapshot, draft())
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_clear")
        assertTrue(sessions.clearExerciseSets(exercise.id))
    }

    @Test fun newPrescriptionsDoNotModifyAlreadyStartedSnapshots() = runBlocking {
        val snapshot = start()
        val prescription = plans.observePlan(planId).first()!!.workouts.single().exercises[0]
        plans.updateWorkoutExercise(prescription.id, ExerciseTarget.Repetitions(3, 0, 10, Duration.ofSeconds(37)))
        assertEquals(snapshot, draft())
        sessions.discardSession(snapshot.id)
        val next = start()
        assertEquals(0, next.exercises[0].target.repMin)
        assertEquals(37L, next.exercises[0].target.rest.seconds)
    }

    @Test fun reorderingDraftExercisesPreservesSetsRestAndDoesNotAlterPlan() = runBlocking {
        val row = exercises.createCustom(ExerciseDraft("Remada")) as SaveExerciseResult.Saved
        plans.addExerciseToWorkout(workoutId, row.exerciseId, ExerciseTarget.Repetitions(2, 10, 12, Duration.ofSeconds(45)))
        val planBefore = plans.observePlan(planId).first()!!
        val initial = start()
        val first = initial.exercises[0]
        val second = initial.exercises[1]
        val third = initial.exercises[2]

        sessions.saveSetAndSetCompleted(first.sets[0].id, SetValues(22.5, 0), true)
        sessions.updateSetValues(second.sets[0].id, SetValues(durationSeconds = 45))
        sessions.saveSetAndSetCompleted(third.sets[0].id, SetValues(40.0, 10), true)
        val restBefore = draft().restTimer
        assertNotNull(restBefore)

        // Troca inicial entre dois exercícios (2º com 1º)
        assertTrue(sessions.reorderExercises(initial.id, listOf(second.id, first.id, third.id)))
        assertEquals(listOf(second.id, first.id, third.id), draft().exercises.map { it.id })

        // Reordenação envolvendo 3 exercícios
        val targetOrder = listOf(third.id, first.id, second.id)
        assertTrue(sessions.reorderExercises(initial.id, targetOrder))
        val reordered = draft()
        assertEquals(targetOrder, reordered.exercises.map { it.id })
        assertEquals(listOf(0, 1, 2), reordered.exercises.map { it.position })
        assertEquals(restBefore, reordered.restTimer)

        // Valores, nulos, zeros e marcações permanecem ligados aos exercícios corretos
        assertEquals(40.0, reordered.exercises[0].sets[0].weightKg!!, 0.0)
        assertEquals(10, reordered.exercises[0].sets[0].reps)
        assertTrue(reordered.exercises[0].sets[0].isCompleted)
        assertNull(reordered.exercises[0].sets[1].weightKg)

        assertEquals(22.5, reordered.exercises[1].sets[0].weightKg!!, 0.0)
        assertEquals(0, reordered.exercises[1].sets[0].reps)
        assertTrue(reordered.exercises[1].sets[0].isCompleted)

        assertEquals(45, reordered.exercises[2].sets[0].durationSeconds)
        assertFalse(reordered.exercises[2].sets[0].isCompleted)

        // Nova instância do repositório recupera exatamente a ordem salva
        repositories()
        assertEquals(targetOrder, draft().exercises.map { it.id })

        // Ordem original do plano não é alterada
        assertEquals(planBefore.workouts.single().exercises.map { it.exercise.name },
            plans.observePlan(planId).first()!!.workouts.single().exercises.map { it.exercise.name })

        // Listas inválidas não alteram a ordem
        assertFalse(sessions.reorderExercises(initial.id, listOf(third.id, first.id)))
        assertFalse(sessions.reorderExercises(initial.id, listOf(third.id, third.id, second.id)))
        assertFalse(sessions.reorderExercises(initial.id, listOf(third.id, first.id, Long.MAX_VALUE)))
        assertEquals(targetOrder, draft().exercises.map { it.id })

        // Após finalizar, ordem é mantida no histórico e novas reordenações são bloqueadas
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(initial.id))
        val finished = sessions.observeSession(initial.id).first()!!
        assertEquals(listOf("Remada", "Halter"), finished.exercises.map { it.name })
        assertFalse(sessions.reorderExercises(initial.id, listOf(first.id, third.id)))
    }

    @Test fun addingFreeExerciseToDraftUsesSnapshotPrefillAndDoesNotAlterPlan() = runBlocking {
        // Cria um exercício fora do plano atual e registra uma sessão concluída com ele para testar pré-preenchimento.
        val freeRep = exercises.createCustom(ExerciseDraft("Rosca direta")) as SaveExerciseResult.Saved
        val freeTimed = exercises.createCustom(
            ExerciseDraft("Isometria parede", trackingType = TrackingType.TIME),
        ) as SaveExerciseResult.Saved

        val firstDraft = start()
        val addedFirst = sessions.addExerciseToSession(
            firstDraft.id,
            freeRep.exerciseId,
            ExerciseTarget.Repetitions(2, 10, 12, Duration.ofSeconds(60)),
        )
        assertNotNull(addedFirst)
        val firstExercise = draft().exercises.first { it.id == addedFirst }
        assertEquals("Rosca direta", firstExercise.name)
        assertEquals(2, firstExercise.sets.size)
        assertEquals(2, firstExercise.position)
        sessions.saveSetAndSetCompleted(firstExercise.sets[0].id, SetValues(16.0, 11), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(firstDraft.id))

        // Não pode adicionar exercício a sessão já finalizada.
        assertNull(
            sessions.addExerciseToSession(
                firstDraft.id,
                freeTimed.exerciseId,
                ExerciseTarget.Timed(2, 40, Duration.ofSeconds(45)),
            ),
        )

        // O plano original não foi alterado pela adição livre.
        assertEquals(listOf("Halter", "Prancha"), plans.observePlan(planId).first()!!.workouts.single().exercises.map { it.exercise.name })

        // Novo rascunho recebe pré-preenchimento do histórico quando ativado, e suporta exercício por tempo.
        val secondDraft = start()
        val addedWithPrefill = sessions.addExerciseToSession(
            secondDraft.id,
            freeRep.exerciseId,
            ExerciseTarget.Repetitions(2, 8, 10, Duration.ofSeconds(90)),
        )!!
        val prefilled = draft().exercises.first { it.id == addedWithPrefill }
        assertEquals(16.0, prefilled.sets[0].weightKg!!, 0.0)
        assertEquals(11, prefilled.sets[0].reps)
        assertFalse(prefilled.sets[0].isCompleted)

        val addedTimed = sessions.addExerciseToSession(
            secondDraft.id,
            freeTimed.exerciseId,
            ExerciseTarget.Timed(2, 45, Duration.ofSeconds(30)),
        )!!
        val timedExercise = draft().exercises.first { it.id == addedTimed }
        assertEquals(TrackingType.TIME, timedExercise.trackingType)
        assertEquals(2, timedExercise.sets.size)
        sessions.saveSetAndSetCompleted(timedExercise.sets[0].id, SetValues(durationSeconds = 45), true)

        // Desabilitar pré-preenchimento impede autopreenchimento em nova adição.
        preferences.setPrefillEnabled(false)
        val addedNoPrefill = sessions.addExerciseToSession(
            secondDraft.id,
            freeRep.exerciseId,
            ExerciseTarget.Repetitions(1, 12, 15, Duration.ofSeconds(45)),
        )!!
        val noPrefill = draft().exercises.first { it.id == addedNoPrefill }
        assertNull(noPrefill.sets[0].weightKg)
        assertNull(noPrefill.sets[0].reps)

        // Ao finalizar, exercício livre concluído entra no histórico.
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(secondDraft.id))
        val finishedSecond = sessions.observeSession(secondDraft.id).first()!!
        assertEquals(listOf("Isometria parede"), finishedSecond.exercises.map { it.name })
    }

    @Test fun syncingDraftFromPlanUpdatesTargetPreservingCompletedSetsRemovesReordersAndRenames() = runBlocking {
        val free = exercises.createCustom(ExerciseDraft("Livre extra")) as SaveExerciseResult.Saved
        val initial = start()
        val repExercise = initial.exercises[0]
        val timedExercise = initial.exercises[1]
        // Adiciona um exercício livre ao final para verificar que reordenar pela divisão o preserva no final.
        sessions.addExerciseToSession(
            initial.id,
            free.exerciseId,
            ExerciseTarget.Repetitions(1, 10, 12, Duration.ofSeconds(45)),
        )

        // Conclui as 2 séries iniciais do primeiro exercício (Halter).
        sessions.saveSetAndSetCompleted(repExercise.sets[0].id, SetValues(30.0, 10), true)
        sessions.saveSetAndSetCompleted(repExercise.sets[1].id, SetValues(32.5, 8), true)

        // Aumentar meta de 2 -> 4 séries preserva as 2 concluídas e acrescenta 2 não concluídas.
        assertTrue(
            sessions.updateExerciseTargetInDraft(
                initial.id,
                repExercise.exerciseId!!,
                ExerciseTarget.Repetitions(4, 6, 8, Duration.ofSeconds(120)),
            ),
        )
        val afterIncrease = draft().exercises.first { it.id == repExercise.id }
        assertEquals(4, afterIncrease.target.targetSets)
        assertEquals(120L, afterIncrease.target.rest.seconds)
        assertEquals(4, afterIncrease.sets.size)
        assertTrue(afterIncrease.sets[0].isCompleted)
        assertTrue(afterIncrease.sets[1].isCompleted)
        assertFalse(afterIncrease.sets[2].isCompleted)
        assertFalse(afterIncrease.sets[3].isCompleted)

        val repExerciseId = requireNotNull(repExercise.exerciseId)
        val timedExerciseId = requireNotNull(timedExercise.exerciseId)

        // Reduzir meta de 4 -> 1 série remove apenas as 2 não concluídas e NUNCA apaga as concluídas.
        assertTrue(
            sessions.updateExerciseTargetInDraft(
                initial.id,
                repExerciseId,
                ExerciseTarget.Repetitions(1, 6, 8, Duration.ofSeconds(90)),
            ),
        )
        val afterDecrease = draft().exercises.first { it.id == repExercise.id }
        assertEquals(1, afterDecrease.target.targetSets)
        assertEquals(2, afterDecrease.sets.size)
        assertTrue(afterDecrease.sets.all { it.isCompleted })

        // Reordenar pela divisão coloca Prancha antes de Halter e preserva Livre extra ao final.
        assertTrue(
            sessions.reorderDraftExercisesByExerciseIds(
                initial.id,
                listOf(timedExerciseId, repExerciseId),
            ),
        )
        assertEquals(listOf("Prancha", "Halter", "Livre extra"), draft().exercises.map { it.name })

        // Renomear divisão no rascunho.
        assertTrue(sessions.renameDraftWorkout(initial.id, "  Treino Push  "))
        assertEquals("Treino Push", draft().workoutName)

        // Remover exercício do rascunho.
        assertTrue(sessions.removeExerciseFromDraft(initial.id, timedExerciseId))
        assertEquals(listOf("Halter", "Livre extra"), draft().exercises.map { it.name })

        // Após finalizar, nenhuma mutação de sincronização pode alterar o histórico.
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(initial.id))
        assertFalse(
            sessions.updateExerciseTargetInDraft(
                initial.id,
                repExerciseId,
                ExerciseTarget.Repetitions(5, 8, 12, Duration.ofSeconds(60)),
            ),
        )
        assertFalse(sessions.removeExerciseFromDraft(initial.id, repExerciseId))
        assertFalse(sessions.reorderDraftExercisesByExerciseIds(initial.id, listOf(free.exerciseId, repExerciseId)))
        assertFalse(sessions.renameDraftWorkout(initial.id, "Outro nome"))
    }

    @Test
    fun removeSessionExerciseAffectsOnlyDraftRestoresFromPlanOnRestartAndClearsRestWhenEmpty() = runBlocking {
        val free = exercises.createCustom(ExerciseDraft("Rosca martelo")) as SaveExerciseResult.Saved
        val initial = start()
        val addedFreeSessionExerciseId = sessions.addExerciseToSession(
            initial.id,
            free.exerciseId,
            ExerciseTarget.Repetitions(2, 10, 12, Duration.ofSeconds(60)),
        )!!
        val draftBefore = draft()
        assertEquals(listOf("Halter", "Prancha", "Rosca martelo"), draftBefore.exercises.map { it.name })

        // Conclui uma série para ativar o descanso antes de esvaziar a sessão.
        sessions.saveSetAndSetCompleted(draftBefore.exercises[0].sets[0].id, SetValues(20.0, 10), true)
        assertNotNull(draft().restTimer)

        // Remove exercício livre: plano segue intacto e posições são normalizadas.
        assertTrue(sessions.removeSessionExercise(initial.id, addedFreeSessionExerciseId))
        assertEquals(listOf("Halter", "Prancha"), draft().exercises.map { it.name })
        assertEquals(listOf(0, 1), draft().exercises.map { it.position })

        // Remove os exercícios vindos do plano até deixar o rascunho vazio.
        val remainingIds = draft().exercises.map { it.id }
        assertTrue(sessions.removeSessionExercise(initial.id, remainingIds[0]))
        assertEquals(listOf("Prancha"), draft().exercises.map { it.name })
        assertEquals(listOf(0), draft().exercises.map { it.position })

        assertTrue(sessions.removeSessionExercise(initial.id, remainingIds[1]))
        val emptyDraft = draft()
        assertTrue(emptyDraft.exercises.isEmpty())
        assertNull(emptyDraft.restTimer)

        // O plano original não foi alterado.
        val planNames = plans.observePlan(planId).first()!!.workouts.single().exercises.map { it.exercise.name }
        assertEquals(listOf("Halter", "Prancha"), planNames)

        // Descartar e iniciar novamente recupera os exercícios originais do plano.
        assertTrue(sessions.discardSession(initial.id))
        val restarted = start()
        assertEquals(listOf("Halter", "Prancha"), draft().exercises.map { it.name })

        // Após finalizar, removeSessionExercise não pode alterar sessão concluída.
        val firstSet = draft().exercises[0].sets[0]
        sessions.saveSetAndSetCompleted(firstSet.id, SetValues(22.0, 10), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(restarted.id))
        val completed = sessions.observeSession(restarted.id).first()!!
        assertFalse(sessions.removeSessionExercise(completed.id, completed.exercises.first().id))
        assertEquals(1, sessions.observeSession(restarted.id).first()!!.exercises.size)
    }

    private class MutableClock(var now: Instant = Instant.parse("2026-10-22T12:00:00Z")) : Clock() {
        override fun instant() = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = Clock.fixed(now, zone)
    }

    /** Limpar histórico: saem só os treinos concluídos, e a cópia automática completa espera a confirmação da pessoa. */
    @Test fun clearHistoryKeepsPlansExercisesAndTheDraftAndHoldsTheAutomaticBackup() = runBlocking {
        val store = com.loggym.data.backup.auto.InMemoryAutoBackupStore()
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences, autoBackup = store)
        fun configure(mode: com.loggym.domain.backup.BackupMode) { store.value.value = com.loggym.domain.backup.auto.AutoBackupState(
            com.loggym.domain.backup.auto.AutoBackupConfig(enabled = true, mode = mode, destination = com.loggym.domain.backup.auto.AutoBackupDestination(
                com.loggym.domain.backup.auto.DestinationKind.FILE, "content://destino", "Destino", "", remote = false))) }
        suspend fun finished() { val session = start(); sessions.saveSetAndSetCompleted(session.exercises[0].sets[0].id, SetValues(10.0, 8), true); sessions.finishSession(session.id) }

        configure(com.loggym.domain.backup.BackupMode.FULL)
        val epoch = store.value.value.epoch
        assertEquals("sem treinos, nada muda", 0, sessions.clearHistory()); assertFalse(store.value.value.onHold)
        repeat(3) { finished() }
        assertTrue(sessions.deleteCompletedSession(sessions.observeHistory().first().first().id))
        val open = start()
        sessions.saveSetAndSetCompleted(open.exercises[0].sets[0].id, SetValues(12.5, 9), true)
        val draft = draft(); val plan = plans.observePlan(planId).first(); val library = exercises.observeAll().first()

        assertEquals(2, sessions.clearHistory())
        assertTrue(sessions.observeHistory().first().isEmpty()); assertTrue(sessions.observeLastCompletedWorkouts().first().isEmpty())
        assertEquals(draft, draft()); assertEquals(plan, plans.observePlan(planId).first()); assertEquals(library, exercises.observeAll().first())
        assertFalse("um treino excluído antes também não volta", sessions.undoDeleteCompletedSession())
        assertTrue(store.value.value.confirmRestored); assertFalse(store.value.value.restoring); assertTrue(store.value.value.epoch > epoch)
        for ((table, parent) in listOf("session_exercises" to "sessions s ON s.id = c.session_id", "session_sets" to "session_exercises s ON s.id = c.session_exercise_id"))
            db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table c LEFT JOIN $parent WHERE s.id IS NULL").use { it.moveToFirst(); assertEquals(table, 0, it.getInt(0)) }

        sessions.finishSession(draft.id)
        configure(com.loggym.domain.backup.BackupMode.WITHOUT_HISTORY)
        assertEquals(1, sessions.clearHistory()); assertFalse("a cópia sem histórico não perde nada", store.value.value.onHold)
    }

    /** UX-FB-60: SQL e Kotlin concordam em todo jeito de anotar a carga, e mudar o jeito não refaz o que já foi feito. */
    @Test fun loadModeVolumeMatchesBetweenSqlAndKotlinAndPastSessionsKeepTheirs() = runBlocking {
        val cases = listOf(null, *LoadMode.entries.toTypedArray()).flatMap { mode ->
            listOf(Equipment.BARBELL, Equipment.DUMBBELLS, Equipment.MACHINE_PLATES).flatMap { equipment -> listOf(false to false, true to false, false to true).map { Triple(mode, equipment, it) } } }
        for ((index, case) in cases.withIndex()) {
            val (mode, equipment, execution) = case
            val draft = ExerciseDraft("Carga $index", equipment = equipment, isUnilateral = execution.first, isAlternating = execution.second, loadMode = mode)
            val id = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId
            val session = start()
            val added = sessions.addExerciseToSession(session.id, id, ExerciseTarget.Repetitions(1, 10, 10, Duration.ZERO))!!
            sessions.saveSetAndSetCompleted(draft().exercises.single { it.id == added }.sets.single().id, SetValues(20.0, 10), true)
            assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id, partial = true))
            suspend fun volumes() = com.loggym.domain.logic.SessionMetrics.totalVolumeKg(sessions.observeSession(session.id).first()!!)?.toDouble() to
                sessions.observeHistory().first().single { it.id == session.id }.volumeKg
            val (kotlin, sql) = volumes()
            assertEquals("$case", kotlin, sql)
            assertEquals("$case", if (mode?.isLiftedWeight == false) null else if (com.loggym.domain.logic.SetVolume.doubles(execution.first, execution.second, equipment, mode)) 400.0 else 200.0, sql)
            exercises.update(id, draft.copy(loadMode = LoadMode.NOT_KG))
            assertEquals("$case", kotlin to sql, volumes())
            exercises.update(id, draft.copy(loadMode = LoadMode.NOT_KG), recalculateHistory = true)
            assertEquals("$case", null to null, volumes())
        }
    }

    /** UX-FB-73: a marca de cada treino é a menor ajuda, também entre os lados; a de peso levantado continua sendo a maior. */
    @Test fun progressOfAnAssistedExerciseUsesTheLeastHelp() = runBlocking {
        suspend fun hardest(mode: LoadMode?): com.loggym.domain.logic.ExerciseProgressPoint {
            val id = (exercises.createCustom(ExerciseDraft("Assistido $mode", equipment = Equipment.MACHINE, isUnilateral = true, loadMode = mode)) as SaveExerciseResult.Saved).exerciseId
            clock.now = clock.now.plusSeconds(86_400)
            val session = start()
            val added = sessions.addExerciseToSession(session.id, id, ExerciseTarget.Repetitions(3, 10, 10, Duration.ZERO))!!
            val values = listOf(SetValues(50.0, 8), SetValues(48.0, 8, sidesSplit = true, weightKgRight = 45.0, repsRight = 6), SetValues(null, 8))
            draft().exercises.single { it.id == added }.sets.forEachIndexed { i, set -> sessions.saveSetAndSetCompleted(set.id, values[i], true) }
            assertEquals(FinishSessionResult.Finished, sessions.finishSession(session.id, partial = false))
            return sessions.getExerciseProgress(id, TrackingType.WEIGHT_REPS).single()
        }
        hardest(LoadMode.ASSISTANCE).let { assertEquals(45.0, it.maxWeightKg!!, 0.0); assertNull(it.volumeKg) }
        assertEquals(50.0, hardest(null).maxWeightKg!!, 0.0)
        assertNull(hardest(LoadMode.NOT_KG).maxWeightKg)
    }

    /** UX-FB-60: 40 kg somados não viram 40 kg de cada lado no treino seguinte. */
    @Test fun changingHowTheLoadIsWrittenPrefillsOnlyRepetitions() = runBlocking {
        val draft = ExerciseDraft("Remada com halteres", equipment = Equipment.DUMBBELLS)
        val id = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(workoutId, id, ExerciseTarget.Repetitions(1, 10, 10, Duration.ofSeconds(30)))
        suspend fun values() = draft().exercises.single { it.exerciseId == id }.sets.single()
        start(); sessions.saveSetAndSetCompleted(values().id, SetValues(40.0, 9), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(draft().id, partial = true))
        start(); assertEquals(40.0 to 9, values().let { it.weightKg to it.reps }); sessions.discardSession(draft().id)
        exercises.update(id, draft.copy(loadMode = LoadMode.TOTAL))
        start(); assertEquals(null to 9, values().let { it.weightKg to it.reps })
        assertEquals("O treino em andamento segue o cadastro", LoadMode.TOTAL, draft().exercises.single { it.exerciseId == id }.loadMode)
        // Cada jeito de anotar tem a própria maior carga.
        sessions.saveSetAndSetCompleted(values().id, SetValues(30.0, 9), true); sessions.finishSession(draft().id, partial = false)
        assertEquals(listOf(null, LoadMode.TOTAL).toSet(), sessions.observeHistory().first().mapNotNull { s -> sessions.observeSession(s.id).first()!!.exercises.single { it.exerciseId == id } }.map { it.loadMode }.toSet())
    }
}
