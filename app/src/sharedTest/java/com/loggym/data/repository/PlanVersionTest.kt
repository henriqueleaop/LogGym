package com.loggym.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.PlanVersionBaseline
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

/** UX-FB-40: quando uma versão do plano nasce, é ajustada no lugar, reaberta ou encerrada. */
@RunWith(AndroidJUnit4::class)
class PlanVersionTest {
    private lateinit var db: LogGymDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private val start = Instant.parse("2026-12-01T12:00:00Z")
    private var now = start
    private val clock = object : Clock() {
        override fun instant() = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }
    private var plan = 0L; private var workout = 0L; private var row = 0L; private var press = 0L; private var item = 0L

    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java).build()
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), clock = clock)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, FakeUserPreferences())
        row = create("Remada", MuscleGroup.BACK); press = create("Supino", MuscleGroup.CHEST)
        plan = plans.createPlan("Plano"); workout = plans.addWorkout(plan, "A")
        item = plans.addExerciseToWorkout(workout, row, reps(10))
    }
    @After fun close() = db.close()

    private fun reps(sets: Int, min: Int = 8, rest: Long = 60) = ExerciseTarget.Repetitions(sets, min, 12, Duration.ofSeconds(rest))
    private suspend fun create(name: String, group: MuscleGroupId) =
        (exercises.createCustom(ExerciseDraft(name, MuscleParticipations.of(group))) as SaveExerciseResult.Saved).exerciseId
    private suspend fun versions() = plans.observePlanVersions().first().sortedBy { it.id }
    private suspend fun sets() = versions().map { v -> v.exercises.map { it.targetSets }.sorted() }
    private fun later(days: Long) { now = now.plus(Duration.ofDays(days)) }
    private suspend fun train() {
        assertTrue(sessions.startSession(workout) is StartSessionResult.Started)
        val draft = sessions.observeDraft().first()!!
        sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, com.loggym.domain.logic.SetValues(50.0, 10), true)
        sessions.finishSession(draft.id)
    }

    @Test fun onlyTheActivePlanIsRecorded() = runBlocking {
        assertTrue(versions().isEmpty())
        plans.setActivePlan(plan)
        val only = versions().single()
        assertEquals(listOf(plan, "Plano", start, null), listOf(only.planId, only.planName, only.startedAt, only.endedAt))
        assertEquals(listOf(PlanVersionExercise(row, "Remada", MuscleParticipations.of(MuscleGroup.BACK), 10)), only.exercises)
        val other = plans.createPlan("Outro"); plans.addExerciseToWorkout(plans.addWorkout(other, "X"), press, reps(4))
        assertEquals(listOf(only), versions())
    }

    @Test fun changeAfterTrainingStartsAVersionAndKeepsTheOldOne() = runBlocking {
        plans.setActivePlan(plan); later(1); train(); later(1)
        plans.updateWorkoutExercise(item, reps(15))
        assertEquals(listOf(listOf(10), listOf(15)), sets())
        val (old, new) = versions()
        assertEquals(now, old.endedAt); assertEquals(now, new.startedAt); assertNull(new.endedAt)
    }

    /** Montar o plano em vários toques é uma mudança só. */
    @Test fun consecutiveEditsWithoutTrainingAdjustTheSameVersion() = runBlocking {
        plans.setActivePlan(plan); train(); later(1)
        plans.updateWorkoutExercise(item, reps(11)); later(1); plans.updateWorkoutExercise(item, reps(12)); plans.addExerciseToWorkout(workout, press, reps(4))
        assertEquals(listOf(listOf(10), listOf(4, 12)), sets())
        assertEquals(start.plus(Duration.ofDays(1)), versions().last().startedAt)
    }

    @Test fun undoingTheChangeReopensThePreviousVersion() = runBlocking {
        plans.setActivePlan(plan); train(); val before = versions(); later(1)
        plans.updateWorkoutExercise(item, reps(15)); later(1); plans.updateWorkoutExercise(item, reps(10))
        assertEquals(before, versions())
        // Com um treino no meio, a volta é uma terceira versão.
        plans.updateWorkoutExercise(item, reps(15)); later(1); train(); later(1); plans.updateWorkoutExercise(item, reps(10))
        assertEquals(listOf(listOf(10), listOf(15), listOf(10)), sets())
    }

    @Test fun changesThatDoNotAffectTheVolumeCreateNothing() = runBlocking {
        plans.setActivePlan(plan); train(); later(1); val before = versions()
        plans.updateWorkoutExercise(item, reps(10, min = 5, rest = 120)); plans.renameWorkout(workout, "B"); plans.setWorkoutColor(workout, 0x123456)
        val second = plans.addWorkout(plan, "C"); plans.reorderWorkouts(listOf(second, workout)); plans.moveExerciseToWorkout(item, second, 0)
        assertEquals(before, versions())
        plans.renamePlan(plan, "Novo nome"); assertEquals(before.map { it.copy(planName = "Novo nome") }, versions())
    }

    /** O mesmo exercício em duas divisões soma as séries. */
    @Test fun repeatedExerciseIsStoredOnceWithTheSum() = runBlocking {
        plans.addExerciseToWorkout(plans.addWorkout(plan, "B"), row, reps(3)); plans.setActivePlan(plan)
        assertEquals(listOf(listOf(13)), sets()); assertEquals(13, versions().single().totalSets)
    }

    @Test fun switchingAndDeletingPlansClosesAndKeepsTheVersions() = runBlocking {
        val other = plans.createPlan("Outro"); plans.addExerciseToWorkout(plans.addWorkout(other, "X"), press, reps(4))
        plans.setActivePlan(plan); train(); later(2); plans.setActivePlan(other)
        assertEquals(listOf("Plano" to now, "Outro" to null), versions().map { it.planName to it.endedAt })
        // Trocar e voltar no mesmo intervalo, sem treinar, não deixa rastro.
        plans.setActivePlan(plan); assertEquals(listOf("Plano" to null), versions().map { it.planName to it.endedAt })
        later(1); plans.deletePlan(plan)
        val kept = versions().single(); assertEquals("Plano" to now, kept.planName to kept.endedAt); assertEquals(10, kept.totalSets)
        later(3); plans.setActivePlan(other); assertEquals(listOf(kept.endedAt, null), versions().map { it.endedAt })
        assertEquals(now, versions().last().startedAt)
    }

    @Test fun workoutAndExerciseRemovalsAreChanges() = runBlocking {
        val second = plans.addWorkout(plan, "B"); val extra = plans.addExerciseToWorkout(second, press, reps(4))
        plans.setActivePlan(plan); train(); later(1)
        plans.replaceExercise(extra, create("Crucifixo", MuscleGroup.CHEST), reps(4)); assertEquals(2, versions().size); train(); later(1)
        plans.deleteWorkout(second); assertEquals(listOf(10), sets().last()); train(); later(1)
        plans.removeExerciseFromWorkout(item); assertEquals(emptyList<Int>(), sets().last()); assertEquals(4, versions().size)
    }

    /** Excluir o exercício muda o plano, e a versão antiga mantém nome e classificação. */
    @Test fun deletedExerciseStaysInTheOldVersionWithItsMuscles() = runBlocking {
        plans.addExerciseToWorkout(workout, press, reps(4)); plans.setActivePlan(plan); train(); later(1)
        exercises.update(press, ExerciseDraft("Supino novo", MuscleParticipations.of(MuscleGroup.TRICEPS)))
        assertEquals(MuscleGroup.TRICEPS, versions().single().exercises.single { it.exerciseId == press }.muscles.primary)
        exercises.deleteCustom(press)
        assertEquals(listOf(listOf(4, 10), listOf(10)), sets())
        assertEquals(MuscleGroup.TRICEPS, versions().first().exercises.single { it.exerciseId == press }.muscles.primary)
    }

    /** A versão inicial já valia antes do registro: qualquer treino anterior impede que a primeira edição a sobrescreva. */
    @Test fun baselineCountsAsTrainedWhenThereIsAnyWorkout() = runBlocking {
        plans.setActivePlan(plan); train(); later(5)
        db.openHelper.writableDatabase.apply { execSQL("DELETE FROM plan_versions"); PlanVersionBaseline.create(this, now.toEpochMilli()) }
        assertEquals(listOf(listOf(10)), sets()); assertEquals(now, versions().single().startedAt)
        plans.updateWorkoutExercise(item, reps(15)); assertEquals(listOf(listOf(10), listOf(15)), sets())
    }
    @Test fun baselineWithoutWorkoutsIsAdjusted() = runBlocking {
        plans.setActivePlan(plan)
        db.openHelper.writableDatabase.apply { execSQL("DELETE FROM plan_versions"); PlanVersionBaseline.create(this, now.toEpochMilli()) }
        plans.updateWorkoutExercise(item, reps(15)); assertEquals(listOf(listOf(15)), sets())
    }

    @Test fun clockMovedBackNeverEndsAVersionBeforeItsStart() = runBlocking {
        plans.setActivePlan(plan); train(); now = now.minus(Duration.ofDays(3))
        plans.updateWorkoutExercise(item, reps(15))
        assertTrue(versions().all { v -> v.endedAt == null || !v.endedAt!!.isBefore(v.startedAt) }); assertEquals(start, versions().last().startedAt)
    }

    @Test fun failedEditLeavesNeitherPlanNorVersionChanged() = runBlocking {
        plans.setActivePlan(plan); train(); later(1); val before = versions(); val active = plans.observeActivePlan().first()
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER falha BEFORE INSERT ON plan_version_exercises BEGIN SELECT RAISE(ABORT, 'falha simulada'); END")
        assertThrows(android.database.sqlite.SQLiteConstraintException::class.java) { runBlocking { plans.updateWorkoutExercise(item, reps(15)) } }
        assertEquals(before, versions()); assertEquals(active, plans.observeActivePlan().first())
    }
}
