package com.loggym.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.data.local.LogGymDatabase
import com.loggym.domain.logic.SetValues
import com.loggym.domain.logic.SideValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

/** UX-FB-35, etapa 1: o que estava previsto fica guardado como era no início do treino. */
@RunWith(AndroidJUnit4::class)
class PlannedWorkoutTest {
    private lateinit var db: LogGymDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private var now = Instant.parse("2026-10-22T12:00:00Z")
    private val clock = object : Clock() {
        override fun instant() = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }
    private var workout = 0L
    private var press = 0L; private var row = 0L; private var plank = 0L; private var other = 0L

    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java).build()
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, FakeUserPreferences())
        val plan = plans.createPlan("Plano"); plans.setActivePlan(plan)
        workout = plans.addWorkout(plan, "A")
        press = create("Supino", MuscleParticipations(mapOf(MuscleGroup.CHEST to 100, MuscleGroup.TRICEPS to 30), MuscleGroup.CHEST))
        row = create("Remada", MuscleParticipations.of(MuscleGroup.BACK), unilateral = true)
        plank = create("Prancha", MuscleParticipations.NONE, TrackingType.TIME)
        other = create("Outro", MuscleParticipations.of(MuscleGroup.CHEST))
        plans.addExerciseToWorkout(workout, press, reps(3, 8, 12))
        plans.addExerciseToWorkout(workout, row, reps(2, 10, 10))
        plans.addExerciseToWorkout(workout, plank, ExerciseTarget.Timed(2, 45, Duration.ofSeconds(60)))
        Unit
    }
    @After fun close() = db.close()

    private fun reps(sets: Int, min: Int, max: Int) = ExerciseTarget.Repetitions(sets, min, max, Duration.ofSeconds(60))
    private suspend fun create(name: String, muscles: MuscleParticipations, type: TrackingType = TrackingType.WEIGHT_REPS, unilateral: Boolean = false) =
        (exercises.createCustom(ExerciseDraft(name, muscles, trackingType = type, isUnilateral = unilateral)) as SaveExerciseResult.Saved).exerciseId
    private suspend fun start(): Session { assertTrue(sessions.startSession(workout) is StartSessionResult.Started); return draft() }
    private suspend fun draft() = sessions.observeDraft().first()!!
    private suspend fun done(set: SessionSet) = sessions.saveSetAndSetCompleted(set.id, SetValues(50.0, 10), true)
    private fun plannedRows() = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM session_planned_exercises").use { it.moveToFirst(); it.getInt(0) }

    @Test fun startingCopiesThePrescriptionInOrderAndLinksEachExercise() = runBlocking {
        val session = start()
        val planned = sessions.getPlannedExercises(session.id)
        assertEquals(listOf(press, row, plank), planned.map { it.exerciseId })
        assertEquals(planned.map { it.id }, session.exercises.map { it.plannedId })
        val first = planned.first()
        assertEquals(PlannedExercise(first.id, press, "Supino", MuscleParticipations(mapOf(MuscleGroup.CHEST to 100, MuscleGroup.TRICEPS to 30), MuscleGroup.CHEST),
            0, TrackingType.WEIGHT_REPS, 3, 8, 12, null), first)
        assertEquals(listOf(null, null, 45), planned.last().let { listOf(it.repMin, it.repMax, it.targetDurationSeconds) })
        assertEquals(TrackingType.TIME to 2, planned.last().let { it.trackingType to it.targetSets })
    }

    /** Pulado continua previsto depois de concluir, embora o app apague do treino o exercício sem séries. */
    @Test fun skippedExerciseStaysPlannedAfterFinishing() = runBlocking {
        val session = start()
        done(session.exercises[0].sets[0])
        sessions.finishSession(session.id)
        assertEquals(listOf(press), sessions.observeSession(session.id).first()!!.exercises.map { it.exerciseId })
        assertEquals(listOf(press to 3, row to 2, plank to 2), sessions.getPlannedExercises(session.id).map { it.exerciseId to it.targetSets })
    }

    @Test fun changesDuringOrAfterTheWorkoutNeverTouchThePlannedCopy() = runBlocking {
        val session = start()
        val before = sessions.getPlannedExercises(session.id)
        sessions.updateExerciseTargetInDraft(session.id, press, reps(5, 3, 5))
        sessions.removeSessionExercise(session.id, session.exercises[1].id)
        sessions.addSet(session.exercises[0].id)
        plans.addExerciseToWorkout(workout, other, reps(4, 6, 6))
        exercises.update(press, ExerciseDraft("Supino novo", MuscleParticipations.of(MuscleGroup.TRICEPS)))
        assertEquals(before, sessions.getPlannedExercises(session.id))
        done(draft().exercises[0].sets[0]); sessions.finishSession(session.id)
        assertEquals(before, sessions.getPlannedExercises(session.id))
        // O treino seguinte já copia o plano como ele está.
        assertEquals(listOf(press, row, plank, other), sessions.getPlannedExercises(start().id).map { it.exerciseId })
    }

    @Test fun substituteKeepsTheLinkWithAndWithoutCompletedSets() = runBlocking {
        val session = start()
        val (first, second) = sessions.getPlannedExercises(session.id)
        // Sem série feita, o original sai; com série feita, os dois ficam ligados ao mesmo item.
        sessions.replaceSessionExercise(session.id, session.exercises[1].id, other, reps(2, 10, 10))
        assertEquals(second.id, draft().exercises.single { it.exerciseId == other }.plannedId)
        done(session.exercises[0].sets[0])
        sessions.replaceSessionExercise(session.id, session.exercises[0].id, row, reps(2, 10, 10))
        assertEquals(setOf(press, row), draft().exercises.filter { it.plannedId == first.id }.map { it.exerciseId }.toSet())
    }

    /** Acrescentado não estava previsto; o previsto que foi retirado e volta retoma o próprio lugar. */
    @Test fun addedExerciseHasNoLinkUnlessItIsTheRemovedPlannedOne() = runBlocking {
        val session = start()
        sessions.addExerciseToSession(session.id, other, reps(2, 10, 10))
        assertNull(draft().exercises.single { it.exerciseId == other }.plannedId)
        sessions.addExerciseToSession(session.id, press, reps(2, 10, 10))
        assertEquals(1, draft().exercises.count { it.plannedId == session.exercises[0].plannedId })
        sessions.removeSessionExercise(session.id, session.exercises[1].id)
        sessions.addExerciseToSession(session.id, row, reps(2, 10, 10))
        assertEquals(session.exercises[1].plannedId, draft().exercises.single { it.exerciseId == row }.plannedId)
    }

    @Test fun discardingLeavesNothingBehind() = runBlocking {
        val session = start(); assertEquals(3, plannedRows())
        assertTrue(sessions.discardSession(session.id))
        assertEquals(0, plannedRows())
    }

    @Test fun deletedWorkoutIsRestoredWithThePlannedCopyAndTimes() = runBlocking {
        val session = start()
        done(session.exercises[0].sets[0]); sessions.finishSession(session.id)
        val before = sessions.observeSession(session.id).first(); val planned = sessions.getPlannedExercises(session.id)
        assertTrue(sessions.deleteCompletedSession(session.id)); assertEquals(0, plannedRows())
        assertTrue(sessions.undoDeleteCompletedSession())
        assertEquals(before, sessions.observeSession(session.id).first())
        assertEquals(planned, sessions.getPlannedExercises(session.id))
        assertEquals(now, before!!.exercises.single().sets.single().completedAt)
    }

    /** Hora do toque que concluiu a série: editar valores não muda, desmarcar apaga, os dois lados contam juntos. */
    @Test fun completionTimeFollowsTheConfirmation() = runBlocking {
        val session = start(); val first = now
        val set = session.exercises[0].sets[0]
        suspend fun time(exercise: Int, index: Int = 0) = draft().exercises[exercise].sets[index].completedAt
        assertNull(time(0))
        done(set); now = now.plusSeconds(40)
        sessions.saveSetAndSetCompleted(set.id, SetValues(55.0, 9), true)
        assertEquals(first, time(0))
        sessions.saveSetAndSetCompleted(set.id, SetValues(55.0, 9), false); assertNull(time(0))
        done(set); assertEquals(now, time(0))

        val side = session.exercises[1].sets[0].id
        sessions.confirmSide(side, SetSide.LEFT, SideValues(20.0, 10)); assertNull(time(1))
        now = now.plusSeconds(30)
        sessions.confirmSide(side, SetSide.RIGHT, SideValues(20.0, 10)); assertEquals(now, time(1))
        sessions.unconfirmSide(side, SetSide.LEFT); assertNull(time(1))

        val timed = session.exercises[2].sets[0].id
        sessions.startSetTimer(timed); now = now.plusSeconds(33); sessions.stopSetTimer(session.id)
        assertEquals(now, time(2))
        sessions.clearExerciseSets(session.exercises[0].id); assertNull(time(0))
    }

    /** Séries acrescentadas pelo histórico não têm hora: ninguém as marcou durante o treino. */
    @Test fun setsAddedThroughHistoryHaveNoTime() = runBlocking {
        val session = start(); done(session.exercises[0].sets[0]); sessions.finishSession(session.id)
        sessions.addCompletedSet(session.exercises[0].id)
        assertEquals(listOf(now, null), sessions.observeSession(session.id).first()!!.exercises[0].sets.map { it.completedAt })
        // Um previsto pulado que se acrescenta depois retoma o vínculo.
        sessions.addCompletedExercise(session.id, row); sessions.addCompletedExercise(session.id, other)
        assertEquals(listOf(session.exercises[0].plannedId, session.exercises[1].plannedId, null),
            sessions.observeSession(session.id).first()!!.exercises.map { it.plannedId })
    }
}
