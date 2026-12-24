package com.loggym.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.assertRejects
import com.loggym.data.local.LogGymDatabase
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

/** UX-FB-32: mover um exercício entre divisões do mesmo plano. */
@RunWith(AndroidJUnit4::class)
class MoveExerciseToWorkoutTest {
    private lateinit var db: LogGymDatabase
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private var plan = 0L
    private var push = 0L
    private var pull = 0L
    private var empty = 0L

    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java).build()
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), java.time.Clock.systemUTC())
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        plan = plans.createPlan("Plano")
        push = plans.addWorkout(plan, "Push"); pull = plans.addWorkout(plan, "Pull"); empty = plans.addWorkout(plan, "Vazia")
        listOf("A", "B", "C").forEach { add(push, exercise(it)) }
        listOf("X", "Y").forEach { add(pull, exercise(it)) }
    }

    @After fun close() { db.close() }

    private suspend fun exercise(name: String, type: TrackingType = TrackingType.WEIGHT_REPS) =
        (exercises.createCustom(ExerciseDraft(name, trackingType = type)) as SaveExerciseResult.Saved).exerciseId
    private suspend fun add(workout: Long, exercise: Long, target: ExerciseTarget = ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(60))) =
        plans.addExerciseToWorkout(workout, exercise, target)
    private suspend fun snapshot() = plans.observePlan(plan).first()!!.workouts
    private suspend fun names(workout: Long) = snapshot().first { it.id == workout }.exercises.map { it.exercise.name }
    private suspend fun item(name: String) = snapshot().flatMap { it.exercises }.first { it.exercise.name == name }
    private fun positions(workout: Long) = db.openHelper.readableDatabase
        .query("SELECT position FROM workout_exercises WHERE workout_id = $workout ORDER BY position").use { c ->
            buildList { while (c.moveToNext()) add(c.getInt(0)) }
        }

    @Test fun movesToTheChosenPositionKeepingIdentityAndClosingTheGap() = runBlocking {
        val moved = item("A")
        plans.moveExerciseToWorkout(moved.id, pull, 1)
        assertEquals(listOf("B", "C"), names(push)); assertEquals(listOf("X", "A", "Y"), names(pull))
        assertEquals(moved.copy(position = 1), item("A"))
        assertEquals(listOf(0, 1), positions(push)); assertEquals(listOf(0, 1, 2), positions(pull))
        plans.moveExerciseToWorkout(item("B").id, pull, 0)
        plans.moveExerciseToWorkout(item("C").id, pull, Int.MAX_VALUE)
        assertEquals(emptyList<String>(), names(push))
        assertEquals(listOf("B", "X", "A", "Y", "C"), names(pull))
    }

    @Test fun emptyDivisionReceivesAndTheWholeTargetGoesAlong() = runBlocking {
        val timed = ExerciseTarget.Timed(4, 45, Duration.ofSeconds(75), sideRestSeconds = 20)
        val id = exercise("Prancha lateral", TrackingType.TIME)
        add(push, id, timed)
        plans.moveExerciseToWorkout(item("Prancha lateral").id, empty, 0)
        assertEquals(listOf("Prancha lateral"), names(empty))
        assertEquals(timed, item("Prancha lateral").target)
        assertEquals(listOf(0), positions(empty))
    }

    @Test fun rejectsRepeatedOtherPlanSameAndMissingWithoutChanges() = runBlocking {
        add(pull, item("A").exercise.id)
        val other = plans.addWorkout(plans.createPlan("Outro"), "Push")
        val before = snapshot()
        val moving = before.first { it.id == push }.exercises.first().id
        assertRejects<IllegalArgumentException>("A divisão já tem este exercício") { plans.moveExerciseToWorkout(moving, pull, 0) }
        assertRejects<IllegalArgumentException>("Divisão de outro plano") { plans.moveExerciseToWorkout(moving, other, 0) }
        assertRejects<IllegalArgumentException>("O exercício já está nesta divisão") { plans.moveExerciseToWorkout(moving, push, 2) }
        assertRejects<IllegalArgumentException>("Divisão inexistente") { plans.moveExerciseToWorkout(moving, 99_999, 0) }
        assertRejects<IllegalArgumentException>("Exercício fora do plano") { plans.moveExerciseToWorkout(99_999, pull, 0) }
        assertEquals(before, snapshot())
    }

    @Test fun failureInTheMiddleLeavesBothDivisionsAsTheyWere() = runBlocking {
        val before = snapshot()
        db.openHelper.writableDatabase.execSQL("CREATE TEMP TRIGGER fail_move BEFORE UPDATE OF workout_id ON workout_exercises " +
            "WHEN NEW.position = 2 BEGIN SELECT RAISE(ABORT, 'simulada'); END")
        // A origem já foi renumerada e parte do destino gravada quando a última linha falha.
        assertTrue(runCatching { plans.moveExerciseToWorkout(item("A").id, pull, 0) }.exceptionOrNull()?.message.orEmpty().contains("simulada"))
        assertEquals(before, snapshot())
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_move")
        plans.moveExerciseToWorkout(item("A").id, pull, 0)
        assertEquals(listOf("A", "X", "Y"), names(pull))
    }
}
